"""Optional LLM tool-calling service for LaylaTrip.

Read-only tools query Spring Boot's sample offer catalog. This service cannot
create a booking, charge a card, or issue a ticket. All amounts are DEMO.
"""
from __future__ import annotations

import json
import os
from typing import Any
from fastapi import FastAPI, Header, HTTPException
from pydantic import BaseModel, Field
import httpx

app = FastAPI(title="LaylaTrip AI Service", version="0.2.0")
BACKEND_URL = os.getenv("BACKEND_URL", "http://127.0.0.1:8080").rstrip("/")
OPENAI_MODEL = os.getenv("OPENAI_MODEL", "gpt-4.1-mini")
SERVICE_TOKEN = os.getenv("AI_SERVICE_TOKEN", "")

class ChatRequest(BaseModel):
    message: str = Field(min_length=1, max_length=1000)
    context: dict[str, Any] | None = None
    quote: dict[str, Any] | None = None

TOOLS = [
    {"type": "function", "name": "search_flights", "description": "Search demo flight offers in the LaylaTrip backend. Prices per traveler, one-way; NOT bookable supplier inventory.",
     "parameters": {"type": "object", "properties": {"origin": {"type": "string", "description": "IATA code, e.g. CAI"},
              "destination": {"type": "string", "description": "Destination city or IATA code"}},
              "required": ["origin", "destination"], "additionalProperties": False}},
    {"type": "function", "name": "search_hotels", "description": "Search demo hotel offers. Rates are per night, not per stay.",
     "parameters": {"type": "object", "properties": {"destination": {"type": "string"}},
              "required": ["destination"], "additionalProperties": False}},
    {"type": "function", "name": "calculate_trip", "description": "Calculate verified arithmetic from catalog offer IDs, nightly rate, nights and travelers. Call before giving a package total.",
     "parameters": {"type": "object", "properties": {"flight_offer_id": {"type": "string"}, "hotel_offer_id": {"type": "string"},
              "nights": {"type": "integer", "minimum": 1, "maximum": 60}, "travelers": {"type": "integer", "minimum": 1, "maximum": 9},
              "budget_egp": {"type": ["integer", "null"], "minimum": 1}},
              "required": ["flight_offer_id", "hotel_offer_id", "nights", "travelers", "budget_egp"], "additionalProperties": False}}
]

INSTRUCTIONS = """You are Layla, a travel planning assistant. Answer in the user's language.
You have READ-ONLY tools for LaylaTrip's DEMO catalog; use them rather than inventing offers or prices.
If user requests a trip with flight and hotel, call both search tools. Ask for dates, origin,
number of travelers and nights when missing; do not assume hotel price covers the full stay.
If enough details and offer IDs are known, call calculate_trip before claiming a total or that a budget fits.
If the user says 5 days, clarify whether they mean 4 nights; state the assumption if used.
Never claim live availability, real prices, actual reservations, tickets, refunds, successful payments or bookings.
Never ask for card details, passwords, or passports in chat. Do not claim to execute payment or bookings.
For actions direct the user to confirm in secure booking UI. A flight may be one-way only.
"""

def _catalog(path: str, params: dict | None = None) -> dict:
    # Fixed host and fixed route: user cannot instruct requests to arbitrary URLs.
    with httpx.Client(timeout=8.0) as client:
        response = client.get(BACKEND_URL + path, params=params)
        response.raise_for_status()
        return response.json()

def perform_tool(name: str, args: dict) -> dict:
    if name == "search_flights":
        data = _catalog("/api/v1/catalog/offers", {"type": "FLIGHT", "origin": str(args["origin"])[:40],
            "destination": str(args["destination"])[:40], "sort": "price"})
        return {"mode": "DEMO", "offers": data.get("offers", [])[:10]}
    if name == "search_hotels":
        data = _catalog("/api/v1/catalog/offers", {"type": "HOTEL", "destination": str(args["destination"])[:40], "sort": "price"})
        return {"mode": "DEMO", "offers": data.get("offers", [])[:10]}
    if name == "calculate_trip":
        nights, travelers = int(args["nights"]), int(args["travelers"])
        if not 1 <= nights <= 60 or not 1 <= travelers <= 9:
            return {"error": "Out of range"}
        fid, hid = str(args["flight_offer_id"]), str(args["hotel_offer_id"])
        # Only catalog IDs: no arbitrary URL composition or resource proxying.
        if not fid.startswith("FL-") or not hid.startswith("HT-") or len(fid) > 50 or len(hid) > 50:
            return {"error": "Invalid offer IDs"}
        flight = _catalog("/api/v1/catalog/offers/" + fid)
        hotel = _catalog("/api/v1/catalog/offers/" + hid)
        if flight.get("type") != "FLIGHT" or hotel.get("type") != "HOTEL":
            return {"error": "Mismatched offer types"}
        if flight.get("destination", "").lower() not in {"dxb", "ist", "lhr", "cai"}:
            return {"error": "Unsupported flight destination"}
        destinations = {"dxb": "dubai", "ist": "istanbul", "lhr": "london", "cai": "cairo"}
        if hotel.get("destination", "").lower() != destinations[flight["destination"].lower()]:
            return {"error": "Flight and hotel are in different destinations"}
        # Decimal amounts in the API are transmitted as JSON numbers. Convert to cents
        # with Decimal rather than floating point for arithmetic.
        from decimal import Decimal
        ft = Decimal(str(flight["price"])) * travelers
        ht = Decimal(str(hotel["price"])) * nights
        total = ft + ht
        budget = args.get("budget_egp")
        diff = None if budget is None else Decimal(str(budget)) - total
        return {"flight": flight, "hotel": hotel, "nights": nights, "travelers": travelers,
                "budgetEgp": budget, "flightTotalEgp": int(ft), "hotelTotalEgp": int(ht),
                "totalEgp": int(total), "differenceToBudgetEgp": None if diff is None else int(diff),
                "withinBudget": budget is None or diff >= 0,
                "bookingNote": "DEMO ONLY: no real availability, taxes, reservations, payments or tickets verified."}
    return {"error": "Unknown tool"}

@app.get("/health")
def health():
    return {"status": "up", "llmConfigured": bool(os.getenv("OPENAI_API_KEY"))}

@app.post("/chat")
def chat(req: ChatRequest, x_ai_service_token: str = Header(default="")) -> dict[str, Any]:
    if SERVICE_TOKEN and x_ai_service_token != SERVICE_TOKEN:
        raise HTTPException(status_code=403, detail="Forbidden")
    if not os.getenv("OPENAI_API_KEY"):
        raise HTTPException(status_code=503, detail="LLM API key not configured")
    from openai import OpenAI
    client = OpenAI(timeout=40.0, max_retries=1)
    # The trusted Java service has already applied incremental slot changes and
    # calculated demo prices. Give that state to the LLM for natural dialogue;
    # the LLM's output NEVER replaces Java's canonical quote or budget checks.
    grounded = json.dumps({"currentTrip": req.context, "verifiedDemoQuote": req.quote}, ensure_ascii=False, default=str)
    instructions = INSTRUCTIONS + "\nAuthoritative server-side current trip and quote (DEMO): " + grounded + "\nNever override or invent a number in this quote. If insufficient information, ask a brief clarifying question. The user can change one detail without restating the whole trip."
    inputs: list[Any] = [{"role": "user", "content": req.message}]
    used_offers: dict[str, dict] = {}
    plan: dict | None = None
    try:
        for _ in range(5):
            response = client.responses.create(model=OPENAI_MODEL, instructions=instructions, input=inputs, tools=TOOLS)
            calls = [i for i in response.output if i.type == "function_call"]
            if not calls:
                return {"mode": "LLM_TOOL_CALLING_DEMO_CATALOG", "reply": response.output_text,
                        "offers": list(used_offers.values()), "plan": plan}
            inputs += response.output
            for call in calls:
                try:
                    output = perform_tool(call.name, json.loads(call.arguments))
                    for offer in output.get("offers", []):
                        used_offers[offer["id"]] = offer
                    if output.get("flight") and output.get("hotel"):
                        plan = output
                        used_offers[output["flight"]["id"]] = output["flight"]
                        used_offers[output["hotel"]["id"]] = output["hotel"]
                except (KeyError, ValueError, httpx.HTTPError) as exc:
                    output = {"error": f"Tool lookup unavailable ({type(exc).__name__})"}
                inputs.append({"type": "function_call_output", "call_id": call.call_id,
                               "output": json.dumps(output, ensure_ascii=False)})
        return {"mode": "LLM_TOOL_CALLING_DEMO_CATALOG", "reply": "Please narrow your request and try again.",
                "offers": list(used_offers.values()), "plan": plan}
    except Exception as exc:
        # Internal error stays on server, Java falls back to a clearly labeled demo planner.
        raise HTTPException(status_code=502, detail="LLM service unavailable") from exc
