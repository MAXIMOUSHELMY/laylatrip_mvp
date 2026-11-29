from app import perform_tool

def test_budget_arithmetic_uses_nights(monkeypatch):
    def fake_catalog(path, params=None):
        if path.endswith("FL-CAI-DXB-B"):
            return {"id": "FL-CAI-DXB-B", "type": "FLIGHT", "destination": "DXB", "price": 6100}
        if path.endswith("HT-DXB-2"):
            return {"id": "HT-DXB-2", "type": "HOTEL", "destination": "Dubai", "price": 2850}
        raise AssertionError("Unexpected catalog query")
    monkeypatch.setattr("app._catalog", fake_catalog)
    result = perform_tool("calculate_trip", {"flight_offer_id": "FL-CAI-DXB-B", "hotel_offer_id": "HT-DXB-2",
                                             "nights": 4, "travelers": 1, "budget_egp": 15000})
    assert result["totalEgp"] == 17500
    assert result["hotelTotalEgp"] == 11400
    assert result["withinBudget"] is False
    assert result["differenceToBudgetEgp"] == -2500

def test_rejects_invalid_offer_ids():
    result = perform_tool("calculate_trip", {"flight_offer_id": "https://x.test", "hotel_offer_id": "HT-DXB-2",
                                             "nights": 1, "travelers": 1, "budget_egp": None})
    assert "error" in result
