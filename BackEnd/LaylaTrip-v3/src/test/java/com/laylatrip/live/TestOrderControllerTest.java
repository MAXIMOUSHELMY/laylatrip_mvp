package com.laylatrip.live;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TestOrderControllerTest {
 private final ObjectMapper json=new ObjectMapper();
 private final DuffelGateway gateway=mock(DuffelGateway.class);
 private final JdbcTemplate db=mock(JdbcTemplate.class);
 private final Jwt jwt=mock(Jwt.class);
 private TestOrderController setup() throws Exception {
  when(jwt.getSubject()).thenReturn("d9d5c002-1ca5-467c-aabd-946f315a87c2");
  when(gateway.testMode()).thenReturn(true);
  when(gateway.get("/air/offers/off_test?return_available_services=true")).thenReturn(json.readTree("""
   {"data":{"live_mode":false,"total_amount":"100.00","total_currency":"USD","passengers":[{"id":"pas_test"}],"available_services":[{"id":"ase_test","type":"baggage","maximum_quantity":2,"total_amount":"15.00","total_currency":"USD"}]}}
   """));
  return new TestOrderController(gateway,db);
 }
 private com.fasterxml.jackson.databind.JsonNode body(String price) throws Exception {
  return json.readTree("""
   {"offerId":"off_test","amount":"100.00","currency":"USD","email":"demo@example.com","phone":"+201001234567","passengers":[{"given":"Demo","family":"Traveller","dob":"1990-01-01","gender":"m","title":"mr"}],"services":[{"id":"ase_test","quantity":2,"amount":"%s"}]}
   """.formatted(price));
 }
 @Test void baggageCostIncludedInSupplierPayment() throws Exception {
  var controller=setup();
  when(db.queryForObject("SELECT flight_percent FROM commission_policy WHERE id=1",java.math.BigDecimal.class)).thenReturn(java.math.BigDecimal.ZERO);
  when(gateway.post(eq("/air/orders"),any())).thenReturn(json.readTree("{\"data\":{\"id\":\"ord_test\",\"booking_reference\":\"ABC123\",\"live_mode\":false}}"));
  assertEquals("130.00",controller.create(jwt,body("15.00")).get("amount"));
  verify(gateway).post(eq("/air/orders"),argThat(value->value.toString().contains("130.00")&&value.toString().contains("ase_test")));
 }
 @Test void commissionIsReviewedButNotSentToSupplier() throws Exception {
  var controller=setup();when(db.queryForObject("SELECT flight_percent FROM commission_policy WHERE id=1",java.math.BigDecimal.class)).thenReturn(new java.math.BigDecimal("5"));
  var request=(com.fasterxml.jackson.databind.node.ObjectNode)body("15.00");request.put("serviceFee","5.00");
  when(gateway.post(eq("/air/orders"),any())).thenReturn(json.readTree("{\"data\":{\"id\":\"ord_test\",\"booking_reference\":\"ABC123\",\"live_mode\":false}}"));
  var result=controller.create(jwt,request);assertEquals("5.00",result.get("service_fee"));assertEquals("135.00",result.get("customer_total"));
  verify(gateway).post(eq("/air/orders"),argThat(value->value.toString().contains("130.00")&&!value.toString().contains("135.00")));
 }
 @Test void rejectsChangedServicePriceBeforeBooking() throws Exception {
  var controller=setup();
  assertThrows(ResponseStatusException.class,()->controller.create(jwt,body("14.00")));
  verify(gateway,never()).post(anyString(),any());
  verifyNoInteractions(db);
 }
 @Test void blocksLiveToken() throws Exception {
  var controller=setup();when(gateway.testMode()).thenReturn(false);
  assertThrows(ResponseStatusException.class,()->controller.create(jwt,body("15.00")));
  verify(gateway,never()).post(anyString(),any());
 }
 @Test void cancellationRequiresOwnershipAndExplicitConfirmation() throws Exception {
  var controller=setup();var user=java.util.UUID.fromString(jwt.getSubject());
  when(db.queryForList("SELECT order_id FROM supplier_test_orders WHERE user_id=? AND order_id=? AND status='TEST_ORDER_CREATED'",user,"ord_test")).thenReturn(java.util.List.of(Map.of("order_id","ord_test")));
  assertThrows(ResponseStatusException.class,()->controller.confirm(jwt,"ord_test","ore_test",json.readTree("{\"confirmed\":false}")));
  verify(gateway,never()).postEmpty(anyString());
  assertThrows(ResponseStatusException.class,()->controller.quote(jwt,"ord_other"));
  verify(gateway,never()).get("/air/orders/ord_other");
 }
 @Test void confirmsOnlySavedCancellationAndRecordsStatus() throws Exception {
  var controller=setup();var user=java.util.UUID.fromString(jwt.getSubject());
  when(db.queryForList("SELECT order_id FROM supplier_test_orders WHERE user_id=? AND order_id=? AND status='TEST_ORDER_CREATED'",user,"ord_test")).thenReturn(java.util.List.of(Map.of("order_id","ord_test")));
  when(db.queryForList("SELECT quote_id FROM supplier_cancel_quotes WHERE order_id=? AND user_id=? AND quote_id=?","ord_test",user,"ore_test")).thenReturn(java.util.List.of(Map.of("quote_id","ore_test")));
  when(db.update("UPDATE supplier_test_orders SET status='CANCEL_CHECK_SUPPLIER' WHERE user_id=? AND order_id=? AND status='TEST_ORDER_CREATED'",user,"ord_test")).thenReturn(1);
  when(gateway.postEmpty("/air/order_cancellations/ore_test/actions/confirm")).thenReturn(json.readTree("{\"data\":{\"confirmed_at\":\"2026-11-27T00:00:00Z\",\"order_id\":\"ord_test\",\"live_mode\":false}}"));
  assertTrue(controller.confirm(jwt,"ord_test","ore_test",json.readTree("{\"confirmed\":true}")).has("confirmed_at"));
  verify(db).update("UPDATE supplier_test_orders SET status='TEST_CANCELLED' WHERE user_id=? AND order_id=?",user,"ord_test");
 }
}
