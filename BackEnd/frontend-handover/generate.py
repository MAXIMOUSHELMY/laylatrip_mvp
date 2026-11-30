"""Build the handover contract from the isolated suite's MVC inventory."""
import argparse
import base64
import struct
import copy
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent
METHODS = {"get", "post", "put", "patch", "delete"}
DATE = "2030-01-10"
STAMP = "2030-01-10T09:00:00Z"
PCM_SAMPLE = base64.b64encode(struct.pack('<4sI4s4sIHHIIHH4sIh',b'RIFF',38,b'WAVE',b'fmt ',16,1,1,24000,48000,2,16,b'data',2,0)).decode('ascii')
UUID = "00000000-0000-4000-8000-000000000001"
OPAQUE = "A" * 43
REF = "#/components/schemas/"

def ref(name):
    return {"$ref": REF + name}

def array(item):
    return {"type": "array", "items": item}

def shape(fields):
    """Use ? for nullable fields returned on the wire and * for optional keys."""
    properties, required = {}, []
    primitives = dict(s="string", i="integer", n="number", b="boolean")
    for pair in fields.split():
        name, typ = pair.split(":")
        nullable, optional = typ.endswith("?"), typ.endswith("*")
        typ = typ.rstrip("?*")
        if typ in primitives:
            schema = {"type": primitives[typ]}
        elif typ in {"date", "date-time", "uuid"}:
            schema = {"type": "string", "format": typ}
        elif typ == "any":
            schema = {}
        elif typ.endswith("[]"):
            schema = array(shape("field:" + typ[:-2])["properties"]["field"])
        else:
            schema = ref(typ)
        properties[name] = {"anyOf": [schema, {"type": "null"}]} if nullable else schema
        if not optional:
            required.append(name)
    return {"type": "object", "properties": properties, "required": required}

def enum(*values):
    return {"type": "string", "enum": list(values)}

def read_shapes():
    definitions = {
        "CreatedId": "id:i", "ReconciliationStatus": "status:s", "AdminApprovalState": "state:s",
        "Me": "id:s email:s roles:s[]", "PassportMigration": "processed:i",
        "Transcription": "text:s language:s", "AskPreferences": "language:s accessible_text:b",
        "AskMessage": "id:i role:s text:s", "AskProgress": "stage:s", "AskText": "text:s",
        "AskUnavailable": "status:i",
        "HotelPrebook": "sessionId:uuid prebookCreated:b status:s oldPrice:n currentPrice:n currency:s priceChanged:b expiresAt:date-time expirationType:s",
        "FlightRevalidation": "offerReference:s status:s oldPrice:n oldCurrency:s currentPrice:n currency:s priceChanged:b expiresAt:date-time",
        "AdminAudit": "id:i actor:i? action:s subject_type:s subject_id:i? created_at:date-time",
        "Employee": "user_id:i full_name:s role:s active:b department_id:i?",
        "Department": "id:i name:s active:b",
        "Customer": "id:i full_name:s account_state:s verified:b created_at:date-time",
        "CustomerDetail": "id:i full_name:s account_state:s verified:b created_at:date-time locale:s",
        "CustomerPayment": "id:i booking_id:i gateway:s currency:s amount:n status:s created_at:date-time",
        "CustomerRefund": "id:i payment_id:i currency:s amount:n status:s created_at:date-time",
        "AdminBooking": "id:i user_id:i booking_type:s status:s total_amount:n currency:s created_at:date-time",
        "AdminBookingDetail": "id:i user_id:i booking_type:s status:s total_amount:n currency:s created_at:date-time itinerary:s?",
        "AdminBookingEvent": "id:i status:s created_at:date-time",
        "ProviderAttempt": "id:i api_identifier:s attempt_type:s status:s requested_at:date-time completed_at:date-time?",
        "AdminNote": "id:i author:i body:s created_at:date-time",
        "AdminRequest": "id:i kind:s requested_by:i approved_by:i? amount:n? currency:s? state:s created_at:date-time",
        "FinancialReport": "currency:s simulatedCaptured:n simulatedRefunded:n simulatedNet:n estimatedMarginBeforeUnverifiedCosts:n estimatedGrossProfit:n? realRevenueRecognized:n realizedProfitRecognized:n",
        "Commission": "currency:s booking_type:s quote_count:i supplier_quote:n quoted_sales:n quoted_markup:n quoted_service_fee:n quoted_discount:n known_provider_commissions:i known_provider_commission_amount:n?",
        "FinancialRule": "id:i kind:s currency:s fixed_markup:n percentage:n fee:n discount:n state:s requested_by:i approved_by:i? created_at:date-time",
        "Metric": "label:s total:i verified:i* status:s* booking_type:s* gateway:s* attempt_type:s* context:s*",
        "WebhookEvent": "eventId:s bookingId:i reference:s amount:n currency:s outcome:s",
        "AskOffer": "id:s type:s reference:s amount:n currency:s stops:i stars:n? itinerary:any charges:any area:s? start:date? end:date?",
        "AskPackage": "flight:s hotel:s total:n currency:s overBudget:b connections:i hotelStars:n?",
        "AskComparison": "bestValue:AskPackage? comfort:AskPackage? comparablePackages:i scope:s",
        "AskTurn": "text:s language:s missing:s[] offers:AskOffer[] comparisons:AskComparison[] verifications:AskFlightVerification[] extractedIntent:ExtractedIntent source:s format:s",
        "AskFlightVerification": "id:s verified:VerifiedAskFlight",
        "VerifiedAskFlight": "status:s oldPrice:n oldCurrency:s currentPrice:n currency:s priceChanged:b expiresAt:date-time",
        "ExtractedIntent": "destination:s* departureDate:s* returnDate:s* currency:s* adults:i* budget:n*",
        "ChatCancellation": "booking:GetBookingDetailResponse terms:PostBookingQuoteResponse",
        "ChatConfirmation": "token:s expiresAt:date-time review:any",
    }
    schemas = {name: shape(fields) for name, fields in definitions.items()}
    schemas["AskMessage"]["properties"]["role"] = enum("user", "assistant")
    schemas["AskProgress"]["properties"]["stage"] = enum("model", "tool")
    schemas["WebhookEvent"]["properties"]["outcome"] = enum("SUCCEEDED", "FAILED", "UNKNOWN")
    schemas["WebhookEvent"]["properties"]["eventId"]["pattern"] = "^[A-Za-z0-9_-]{1,80}$"
    schemas["HotelPrebook"]["properties"]["expirationType"] = enum("LOCAL_REPLAY_DEADLINE")
    schemas["FlightRevalidation"]["properties"]["status"] = enum("VERIFIED", "PRICE_CHANGED")
    schemas["HotelPrebook"]["properties"]["status"] = enum("VERIFIED", "PRICE_CHANGED")
    schemas["AdminApprovalState"]["properties"]["state"] = enum("COMPLETED", "REJECTED", "UNKNOWN")
    return schemas

# Controller names come from operationId; map-backed projections come from the named services.
ADMIN_RESPONSES = {
    "metrics":"Metric[]", "audit":"AdminAudit[]", "employees":"Employee[]", "departments":"Department[]",
    "customers":"Customer[]", "customer":"CustomerDetail", "bookings":"AdminBooking[]", "booking":"AdminBookingDetail",
    "history":"AdminBookingEvent[]", "attempts":"ProviderAttempt[]", "requests":"AdminRequest[]", "notes":"AdminNote[]",
    "finance":"FinancialReport[]", "commissions":"Commission[]", "rules":"FinancialRule[]", "approve":"AdminApprovalState",
    "reconcile":"ReconciliationStatus", **dict.fromkeys(
        ("group","createDepartment","updateDepartment","refund","cancellation","propose"), "CreatedId"),
}

def typed(name):
    return array(ref(name[:-2])) if name.endswith("[]") else ref(name)

def overrides(controller, method, operation):
    if controller == "AdminController":
        if method == "customerFinance":
            return array({"anyOf": [ref("CustomerPayment"), ref("CustomerRefund")]})
        if method in ADMIN_RESPONSES:
            return typed(ADMIN_RESPONSES[method])
    if controller == "AskLaylaController":
        types = {"create":"CreatedId", "history":"AskMessage[]", "ask":"AskTurn", "preferences":"AskPreferences",
                 "prebook":"HotelPrebook", "prepare":"ChatConfirmation", "confirm":"GetBookingDetailResponse",
                 "bookings":"GetBookingListResponse", "quote":"ChatCancellation", "resume":"PostCheckoutReminderResumeResponse"}
        if method == "list":
            return array({"type":"integer"})
        if method in types:
            return typed(types[method])
    return {
        ("AuthController","me"): ref("Me"),
        ("FlightRevalidationController","revalidate"): ref("FlightRevalidation"),
        ("HotelPrebookController","prebook"): ref("HotelPrebook"),
        ("HotelPrebookController","reconcile"): ref("ReconciliationStatus"),
        ("PassportMaintenanceController","migrate"): ref("PassportMigration"),
        ("AccessibleController","transcribe"): ref("Transcription"),
        ("AccessibleController","preference"): ref("PutAccessibleUpdateRequest"),
    }.get((controller, method))

STATUSES = {
    "400":"Invalid payload, query, or service input. Validation may include field issues.",
    "401":"Missing, invalid, expired or revoked authentication, invalid credentials, or failed webhook authentication.",
    "403":"Permission, verification, consent or step-up requirement, or denied browser origin.",
    "404":"Resource unavailable, including owner-isolated resources.",
    "409":"Conflicting state, changed price, busy or uncertain operation, or different payload under the same idempotency key.",
    "410":"Expired or unavailable offer, session or confirmation.",
    "413":"Request body too large.",
    "415":"Unsupported request representation.",
    "429":"Rate or concurrency limit. Honor Retry-After when present.",
    "500":"Unexpected backend failure.",
    "502":"Upstream request failed or response was unusable.",
    "503":"Feature, provider or capacity configuration unavailable.",
}

ENUM_PARAMETERS = {
    "operation": ("authorize", "capture", "void", "refund"),
    "scope": ("customers","bookings"), "type": ("payments","refunds"),
    "metric": ("USERS","BOOKINGS","TRENDS","PAYMENTS","REFUNDS","SUPPLIERS","RECONCILIATION","EMAIL","SECURITY","EMPLOYEE_ACTIVITY"),
}

def schema_name(controller, action, verb, suffix):
    return verb.title() + controller.removesuffix("Controller") + action[0].upper() + action[1:] + suffix

def model(schema, direction):
    """Jackson writes all record fields. Constraint-free reference members may be null."""
    value = copy.deepcopy(schema)
    if value.get("type") == "array":
        value["items"] = model(value["items"], direction)
    if "properties" in value:
        required = set(value.get("required", []))
        for k, field in value["properties"].items():
            field = model(field, direction)
            if k not in required and direction == "response":
                field = {"anyOf":[field,{"type":"null"}]} if field else field
            value["properties"][k] = field
        if direction == "response":
            value["required"] = list(value["properties"])
    return value

def sample(schema, models, key="", response=False):
    if "$ref" in schema:
        return sample(models[schema["$ref"].removeprefix(REF)], models, key, response)
    if "const" in schema:
        return schema["const"]
    if "enum" in schema:
        return schema["enum"][0]
    if "anyOf" in schema or "oneOf" in schema:
        return sample(schema.get("anyOf", schema.get("oneOf"))[0], models, key, response)
    typ = schema.get("type")
    if typ == "object":
        properties = schema.get("properties", {})
        keys = properties if response else schema.get("required", [])
        return {k: sample(properties[k], models, k, response) for k in keys}
    if typ == "array":
        if key in {"minorAges","missing","comparisons","verifications","groupIds","permissions","offers","children"}:
            return []
        return [sample(schema["items"], models, key, response)] if schema["items"] else []
    if typ in {"number","integer"}:
        if key in {"amount","approvedAmount","totalPrice","currentPrice","oldPrice","suggestedSellingPrice","total_amount"}:
            return 125
        if key in {"realRevenueRecognized","realizedProfitRecognized","simulatedRefunded","percentage","discount","fixed","fee"}:
            return 0
        return max(1, schema.get("minimum", 0))
    if typ == "boolean":
        return key not in {"priceChanged","simulateFailure","suspended","passportSaved","voiceConsent","acceptPossibleHotelCharges","approved"}
    if typ == "null" or not schema:
        return None
    if schema.get("format") == "email":
        return "guest@example.test"
    if schema.get("format") == "date":
        return "2030-01-13" if key in {"to","checkOut","returnDate","end"} else "1990-01-10" if key=="dateOfBirth" else DATE
    if schema.get("format") == "date-time":
        return STAMP
    if schema.get("format") == "uuid":
        return UUID
    strings = {
        "adultsCount":"1","origin":"CAI","destination":"HRG","language":"ar-EG","locale":"ar",
        "currency":"USD","approvedCurrency":"USD","oldCurrency":"USD","countryCode":"EG","guestNationality":"EG",
        "nationality":"EG","cabinClass":"economy","city":"Hurghada","name":"Example Guest","fullName":"Example Guest",
        "full_name":"Example Guest","firstName":"Example","lastName":"Guest","text":"What dates would you like to travel?",
        "status":"CONFIRMED","account_state":"ACTIVE","state":"ACTIVE","type":"FLIGHT","kind":"FLIGHT","booking_type":"FLIGHT",
        "code":"0123456","role":"EMPLOYEE","roles":"USER","title":"mr","gender":"m","phone":"+12025550101",
        "providerOfferReference":"example-offer","reference":"example-offer","offerReference":"example-offer",
        "providerHotelReference":"example-hotel","imageUrl":"https://example.test/hotel.jpg","departureAt":"2030-01-10T09:00:00",
        "arrivalAt":"2030-01-10T10:00:00","token": OPAQUE if schema.get("minLength",0)==43 or "43" in schema.get("pattern","") else "<runtime-token>",
        "refreshToken":"<runtime-refresh-token>","quote":"example-quote","source":"OPENAI","format":"PLAIN_TEXT",
        "wavBase64":PCM_SAMPLE,"confirmationReference":"<sandbox-supplier-reference>","gateway":"SANDBOX",
        "policy":"<supplier-policy>","refundTo":"<supplier-method>","body":"Synthetic internal note",
        "itinerary":"{}","eventId":"example-event","label":"ACTIVE","id":"1",
    }
    if key in {"password","newPassword","replacement","current"}:
        return "<local-password>"
    return strings.get(key, "sample")

def patch_body(path, request, example):
    if path == "/api/flights/bookings/price":
        example.update(offerReference="example-flight-offer")
    if path == "/api/hotels/bookings/price":
        example.update(prebookSessionId=UUID)
    if path == "/api/flights/bookings":
        example.update(offerReference="example-flight-offer")
        example["travelers"] = [{"travelerId": 1, "title":"mr","gender":"m","phone":"+12025550101"}]
    if path == "/api/hotels/bookings":
        example.update(prebookSessionId=UUID, travelers=[{"travelerId":1,"room":1}])
    if path == "/api/ask-layla/conversations/{id}/prebook":
        example["reference"] = "example-hotel-offer"
    if path == "/api/hotels/search":
        example["occupancies"] = [{"adults":2,"children":[8]},{"adults":1,"children":[]}]
    if path.endswith("/cancel"):
        example.update(quote="example-cancellation-quote",acceptPossibleHotelCharges=False)
    if path == "/api/checkouts":
        example.update(kind="FLIGHT",offerReference="example-flight-offer")
    if path.endswith("/actions/prepare") or path.endswith("/actions/confirm"):
        action = {"operation":"CANCEL","bookingId":1,"quote":"example-cancellation-quote","acceptHotelCharges":False}
        if path.endswith("/prepare"):
            example.update(action)
        else:
            example.update(action=action,approved=True,token=OPAQUE)
    if path.endswith("/speech/synthesize") or path.endswith("/speech/transcribe"):
        example["consent"] = True
    if path in {"/api/flights/bookings/price","/api/hotels/bookings/price"}:
        request["description"] = "Send the owned flight offerReference or hotel prebookSessionId as appropriate."

def build(inventory):
    spec = copy.deepcopy(inventory)
    spec["info"].update(title="LaylaTrip backend", version="0.2.1", description="Current unversioned /api routes. Synthetic examples illustrate wire contracts; prices and confirmations come from approved workflows.")
    spec["servers"] = [{"url":"/","description":"Same-origin backend"}]
    models = read_shapes()
    spec["components"]["schemas"] = models
    models["ErrorResponse"] = shape("success:b status:i message:s timestamp:date-time code:s issues:FieldIssue[]")
    models["FieldIssue"] = shape("field:s code:s")
    models["BookingReview"] = shape("itinerary:any amount:n currency:s terms:any termsSource:s travelers:i[]")
    models["ChatConfirmation"]["properties"]["review"] = {"anyOf":[ref("BookingReview"),ref("PostBookingQuoteResponse")]}
    for path in ("/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness"):
        spec["paths"][path] = {"get":{"summary":"Health probe", "tags":["Operations"],"security":[],
            "operationId":"get_" + path.replace("/","_"),"responses":{"200":{"description":"Up",
            "content":{"application/json":{"schema":shape("status:s"),"example":{"status":"UP"}}}},
            "503":{"description":"Down or not ready","content":{"application/json":{"schema":shape("status:s"),"example":{"status":"DOWN"}}}}}}}
    examples = {}
    for path, operations in spec["paths"].items():
        if not path.startswith("/api/"):
            continue
        for verb, op in operations.items():
            _, controller, action, *_ = op["operationId"].split("_")
            op["summary"] = verb.upper() + " " + path
            for p in op.get("parameters",[]):
                if p["in"] == "path" and p["name"] in ENUM_PARAMETERS:
                    p["schema"].update(enum(*ENUM_PARAMETERS[p["name"]]))
                if p["name"] == "before":
                    p["description"] = "Exclusive keyset cursor. Omit for the first page."
                if p["name"] == "Idempotency-Key":
                    p["description"] = "Opaque unique key per logical mutation. Reuse only with the identical request."
            if path.startswith("/api/admin/"):
                op.setdefault("parameters", []).append({"name":"X-Layla-Step-Up","in":"header","required":False,
                    "schema":{"type":"string"},"description":"Required on admin mutations with the verifier configured, and on all admin operations in required mode."})
            if path == "/api/payments/webhooks/sandbox":
                op.update(description="Server-to-server sandbox webhook. Signed raw JSON, replay protected. Never sign from React.",
                          security=[{"sandboxSignature":[]}])
                spec["components"]["securitySchemes"]["sandboxSignature"] = {
                    "type":"apiKey","in":"header","name":"X-Sandbox-Signature",
                    "description":"Hex HMAC-SHA256 of timestamp + dot + raw body. X-Sandbox-Timestamp also required."}
            request = op.get("requestBody")
            if request:
                media = request["content"]["application/json"]
                name = schema_name(controller, action, verb, "Request")
                models[name] = ref("WebhookEvent") if path.endswith("/webhooks/sandbox") else model(media["schema"],"request")
                media["schema"] = ref(name)
            responses = op["responses"]
            success = next(k for k in responses if k.startswith("2"))
            if path == "/api/auth/register":
                responses["201"] = {"description":"Legacy-registration mode only.","content":
                    {"application/json":{"schema":ref("PostAuthLoginResponse")}}}
                responses["202"]["description"] = "Registration request accepted. Duplicate address gives the same response."
            if "content" in responses[success]:
                media_type, data = next(iter(responses[success]["content"].items()))
                if media_type == "application/json":
                    name = schema_name(controller, action, verb, "Response")
                    models[name] = overrides(controller,action,op) or model(data["schema"],"response")
                    data["schema"] = ref(name)
                elif media_type == "audio/wav":
                    data["schema"] = {"type":"string","format":"binary"}
                    data["example"] = "<binary WAV response>"
                else:
                    data["schema"] = {"type":"string"}
                    op["x-sse-events"] = {k: ref(v) for k,v in dict(progress="AskProgress",text="AskText",answer="AskTurn",unavailable="AskUnavailable").items()}
                    data["example"] = "event:progress\ndata:{\"stage\":\"model\"}\n\nevent:text\ndata:{\"text\":\"What dates would you like to travel?\"}\n\nevent:answer\ndata:{\"text\":\"What dates would you like to travel?\",\"language\":\"en\",\"missing\":[\"departureDate\"],\"offers\":[],\"comparisons\":[],\"verifications\":[],\"extractedIntent\":{},\"source\":\"OPENAI\",\"format\":\"PLAIN_TEXT\"}\n\n"
            responses["default"] = {"description":"Error responses can carry an empty body or a JSON error envelope.",
                "content":{"application/json":{"schema":{"anyOf":[ref("ErrorResponse"),{"type":"object","description":"Framework error envelope, when present."}]}}}}
            common = ["400","413","415"] if request else []
            if op.get("security") != []:
                common += ["401","403","404","429"]
            if verb in {"post","put","delete"}:
                common += ["409"]
            if any(word in path for word in ("flights","hotels","bookings","ask-layla","speech","webhooks")):
                common += ["410","502","503"]
            for status in dict.fromkeys(common):
                responses[status] = {"description":STATUSES[status]}
                if status == "400":
                    responses[status]["content"] = {"application/json":{"schema":{"anyOf":[ref("ErrorResponse"),{"type":"object"}]}}}
                if status == "429":
                    responses[status]["headers"] = {"Retry-After":{"schema":{"type":"string"},"description":"Delay in seconds when supplied."}}
    for path, operations in spec["paths"].items():
        for verb, op in operations.items():
            samples = {"description":"Synthetic example. Replace placeholders with values from your local workflow.","responses":{}}
            if request := op.get("requestBody"):
                data = request["content"]["application/json"]
                example = sample(data["schema"],models)
                patch_body(path,request,example)
                data["example"] = example
                samples["request"] = example
            for status, response in op["responses"].items():
                if status.startswith("2") or status == "503" and path.startswith("/actuator/"):
                    if content := response.get("content"):
                        for data in content.values():
                            data.setdefault("example", sample(data["schema"],models,response=True))
                            if path.startswith("/api/bookings/") and "/payments" in path:
                                example = data["example"]
                                if isinstance(example, dict):
                                    example.update(status="SIMULATED_PENDING" if path.endswith("/intent") else
                                                   "SIMULATED_AUTHORIZED" if path.endswith("/{operation}") else
                                                   "SIMULATED_CAPTURED",transactionReference="simulation-1")
                                elif example:
                                    example[0].update(operation="CAPTURE",outcome="SIMULATED_CAPTURED",reference="simulation-1")
                            if path == "/api/bookings/{id}/cancel":
                                data["example"].update(status="CANCELED",paymentStatus="SIMULATED_CANCELED")
                            if path == "/api/flights/bookings" or path == "/api/hotels/bookings":
                                data["example"].update(type="HOTEL" if "/hotels/" in path else "FLIGHT",
                                                       paymentStatus="SIMULATED_CAPTURED")
                            if path == "/api/hotels/prebook/reconcile":
                                data["example"]["status"] = "UNKNOWN"
                            if path == "/api/checkouts/resume" or path == "/api/ask-layla/checkout/resume":
                                data["example"]["availability"] = "RECHECKED_NOT_GUARANTEED"
                            if path == "/api/auth/me":
                                data["example"]["email"] = "guest@example.test"
                            if path == "/api/admin/dashboard/{metric}":
                                data["example"] = [{"label":"ACTIVE","total":1,"verified":1}]
                            if path == "/api/admin/customers/{id}/{type}":
                                data["example"] = sample(array(ref("CustomerPayment")),models,response=True)
                            if path == "/api/ask-layla/conversations/{id}/actions/prepare":
                                data["example"] = {"token":OPAQUE,"expiresAt":STAMP,"review":
                                    {"quote":"example-quote","refundAmount":125,"currency":"USD","refundTo":None,
                                     "expiresAt":STAMP,"policy":"Terms available for review"}}
                            samples["responses"][status] = data["example"]
                    else:
                        samples["responses"][status] = None
            examples[verb.upper() + " " + path] = samples
    spec["paths"] = dict(sorted(spec["paths"].items()))
    return spec, examples

def ts_type(schema):
    if "$ref" in schema:
        return schema["$ref"].removeprefix(REF)
    if "enum" in schema:
        return " | ".join(json.dumps(v) for v in schema["enum"])
    if "anyOf" in schema or "oneOf" in schema:
        return " | ".join(ts_type(s) for s in schema.get("anyOf", schema.get("oneOf")))
    kind = schema.get("type")
    if kind == "array":
        return f"Array<{ts_type(schema['items'])}>"
    if kind == "object":
        return "{ " + fields(schema) + " }" if "properties" in schema else "Record<string, JsonValue>"
    return {"integer":"number","number":"number","string":"string","boolean":"boolean","null":"null"}.get(kind, "JsonValue")

def fields(schema):
    return "; ".join(
        f"{json.dumps(k)}{'' if k in schema.get('required',[]) else '?'}: {ts_type(v)}"
        for k,v in schema["properties"].items())

def typescript(spec):
    lines = ["// Generated by generate.py.",
             "export type JsonValue = null | boolean | number | string | JsonValue[] | { [key: string]: JsonValue };",
             "export type WavResponse = Blob;", ""]
    for name,schema in sorted(spec["components"]["schemas"].items()):
        if "properties" in schema:
            lines.append(f"export interface {name} {{ {fields(schema)} }}")
        else:
            lines.append(f"export type {name} = {ts_type(schema)};")
    lines.extend(["", "export type AskLaylaEvent =", '  | { event: "progress"; data: AskProgress }',
                  '  | { event: "text"; data: AskText }', '  | { event: "answer"; data: AskTurn }',
                  '  | { event: "unavailable"; data: AskUnavailable };', "", "export interface Operations {"])
    for path, items in spec["paths"].items():
        for verb, op in items.items():
            lines.append(f"  {json.dumps(verb.upper()+' '+path)}: {{")
            for location in ["path","query","header"]:
                params = [p for p in op.get("parameters",[]) if p["in"] == location]
                if params:
                    rules = {"properties":{p["name"]:p["schema"] for p in params},
                             "required":[p["name"] for p in params if p["required"]]}
                    lines.append(f"    {location}{'' if rules['required'] else '?'}: {{ {fields(rules)} }};")
            if "requestBody" in op:
                lines.append("    body: " + ts_type(op["requestBody"]["content"]["application/json"]["schema"]) + ";")
            lines.append("    responses: {")
            for status,response in op["responses"].items():
                if status.startswith("2"):
                    content = response.get("content",{})
                    typ = ("WavResponse" if "audio/wav" in content else
                           "ReadableStream<Uint8Array>" if "text/event-stream" in content else "void")
                    if "application/json" in content:
                        typ = ts_type(content["application/json"]["schema"])
                    lines.append(f"      {status}: {typ};")
            lines.extend(["    };","  };"])
    return "\n".join(lines + ["}",""])

def postman(spec):
    groups = {}
    values = {"baseUrl":"http://localhost:8080","email":"guest@example.test"}
    public_keys = {"baseUrl","email","bookingId","travelerId","conversationId","prebookSessionId",
                   "flightOfferReference","hotelOfferReference","checkoutId","idempotencyKey","webhookTimestamp"}
    auth = {"type":"bearer","bearer":[{"key":"token","value":"{{accessToken}}","type":"string"}]}
    body_vars = {"email":"email","password":"password","current":"password","replacement":"newPassword",
                 "newPassword":"newPassword","refreshToken":"refreshToken","code":"otpCode",
                 "prebookSessionId":"prebookSessionId","quote":"cancellationQuote"}
    headers = {"Idempotency-Key":"idempotencyKey","X-Layla-Step-Up":"stepUpProof",
               "X-Sandbox-Signature":"webhookSignature","X-Sandbox-Timestamp":"webhookTimestamp"}
    for key in public_keys | set(body_vars.values()) | set(headers.values()) | {
            "accessToken","invitationToken","resumeToken","confirmationToken"}:
        values.setdefault(key,"")
    for path, operations in spec["paths"].items():
        for method, op in operations.items():
            query, header, variables = [], [], []
            raw_path = path
            for p in op.get("parameters",[]):
                name, schema = p["name"], p["schema"]
                value = sample(schema, spec["components"]["schemas"],name)
                if p["in"]=="query":
                    val = schema.get("default",value)
                    query.append({"key":name,"value":json.dumps(val) if isinstance(val,bool) else str(val),
                                  "disabled":not p["required"]})
                if p["in"]=="path":
                    key = ("flightOfferReference" if name=="reference" else "conversationId" if "/conversations/" in path and name=="id"
                           else "travelerId" if path.startswith("/api/travelers/") and name=="id"
                           else "checkoutId" if path=="/api/checkouts/{id}" else "bookingId"
                           if name=="id" and "/bookings/" in path else None)
                    raw_path = raw_path.replace("{"+name+"}",":"+name)
                    variables.append({"key":name,"value":"{{"+key+"}}" if key else str(value)})
                if p["in"]=="header":
                    header.append({"key":name,"value":"{{"+headers[name]+"}}","disabled":not p["required"]})
            enabled = [q["key"]+"="+q["value"] for q in query if not q["disabled"]]
            raw = "{{baseUrl}}" + raw_path + ("?"+"&".join(enabled) if enabled else "")
            request = {"method":method.upper(),"header":header,
                "url":{"raw":raw,"host":["{{baseUrl}}"],"path":raw_path.strip("/").split("/"),"query":query,"variable":variables},
                "description":op.get("description","See the integration guide for workflow prerequisites.")}
            if op.get("security")==[] or path.endswith("/webhooks/sandbox"):
                request["auth"] = {"type":"noauth"}
            if request_body := op.get("requestBody"):
                header.append({"key":"Content-Type","value":"application/json"})
                example = copy.deepcopy(request_body["content"]["application/json"]["example"])
                replacements = body_vars | {"offerReference":"hotelOfferReference" if "/hotels/" in path else "flightOfferReference",
                    "token":"invitationToken" if path=="/api/staff/accept" else "resumeToken" if path.endswith("/resume") else "confirmationToken"}
                for field,key in replacements.items():
                    if field in example:
                        if field == 'password' and path == '/api/auth/password-reset/confirm':
                            key = 'newPassword'
                        example[field] = "{{"+key+"}}"
                request["body"] = {"mode":"raw","raw":json.dumps(example,ensure_ascii=False,indent=2),
                                   "options":{"raw":{"language":"json"}}}
            if path.endswith("/stream"):
                header.append({"key":"Accept","value":"text/event-stream"})
            item = {"name":op["summary"],"request":request,"response":[]}
            if path in {"/api/auth/login","/api/auth/refresh"}:
                item["event"] = [{"listen":"test","script":{"type":"text/javascript","exec":[
                    "if (pm.response.code === 200) {",
                    "  const {token, refreshToken} = pm.response.json();",
                    "  if (token && refreshToken) {",
                    "    pm.environment.set('accessToken', token);",
                    "    pm.environment.set('refreshToken', refreshToken);",
                    "  }",
                    "}"]}}]
            for status,response in op["responses"].items():
                if not status.startswith("2"):
                    continue
                media, payload = next(iter(response.get("content",{}).items()),("",{}))
                body = payload.get("example")
                item["response"].append({"name":status+" example","originalRequest":request,"status":response["description"],
                    "code":int(status),"header":[{"key":"Content-Type","value":media}] if media else [],
                    "body":json.dumps(body,ensure_ascii=False,indent=2) if media=="application/json" else body or ""})
            groups.setdefault(op["tags"][0],[]).append(item)
    collection = {"info":{"name":"LaylaTrip backend","description":"Local and authorized sandbox only. Run individual requests in workflow order.",
                          "schema":"https://schema.getpostman.com/json/collection/v2.1.0/collection.json"},
                  "auth":auth,"item":[{"name":name,"item":items} for name,items in sorted(groups.items())]}
    env = {"name":"LaylaTrip Local","values":[{"key":k,"value":v,"type":"default" if k in public_keys else "secret",
                                             "enabled":True} for k,v in sorted(values.items())],"_postman_variable_scope":"environment"}
    return collection, env

def check(spec, examples, collection):
    models = spec["components"]["schemas"]
    def check_refs(value):
        if isinstance(value, dict):
            if "$ref" in value:
                assert value["$ref"].startswith(REF) and value["$ref"].removeprefix(REF) in models, value
            for child in value.values():
                check_refs(child)
        elif isinstance(value, list):
            for child in value:
                check_refs(child)
    check_refs(spec)
    assert sum(len(p) for p in spec["paths"].values()) == len(examples) == sum(len(f["item"]) for f in collection["item"])
    for path, operations in spec["paths"].items():
        for op in operations.values():
            variables = {p["name"] for p in op.get("parameters",[]) if p["in"]=="path" and p["required"]}
            assert variables == set(re.findall(r"{(\w+)}",path)), (path, variables)

def main():
    cli = argparse.ArgumentParser()
    cli.add_argument("--inventory",type=Path,default=ROOT.parent / "build/reports/openapi/laylatrip.json")
    cli.add_argument("--check",action="store_true",help="Fail if the generated artifacts differ.")
    opts = cli.parse_args()
    spec, examples = build(json.loads(opts.inventory.read_text(encoding="utf-8")))
    collection, env = postman(spec)
    check(spec, examples, collection)
    json_files = ("openapi.json","examples.json","LaylaTrip.postman_collection.json","Local.postman_environment.json")
    outputs = {name:json.dumps(v,ensure_ascii=False,indent=2,sort_keys=True)+"\n"
               for name,v in zip(json_files,(spec,examples,collection,env))}
    outputs["dtos.ts"] = typescript(spec)
    for name,value in outputs.items():
        path = ROOT / name
        if opts.check:
            assert path.read_text(encoding="utf-8")==value, f"{name} is stale"
        else:
            path.write_text(value,encoding="utf-8",newline="\n")
    print(f"{len(spec['paths'])} paths and {len(examples)} operations verified.")

if __name__ == "__main__":
    main()
