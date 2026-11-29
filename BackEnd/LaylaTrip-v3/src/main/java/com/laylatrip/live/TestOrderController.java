package com.laylatrip.live;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;
import java.math.BigDecimal;
import com.laylatrip.pricing.Commission;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/test-orders")
public class TestOrderController {
 private final DuffelGateway supplier;
 private final JdbcTemplate db;
 public TestOrderController(DuffelGateway supplier, JdbcTemplate db){this.supplier=supplier;this.db=db;}
 private static ResponseStatusException bad(String s){return new ResponseStatusException(HttpStatus.BAD_REQUEST,s);}
 private static String required(JsonNode n,String key,String pattern){String v=n.path(key).asText("").strip();if(!v.matches(pattern))throw bad("Invalid "+key);return v;}
 @GetMapping public List<Map<String,Object>> list(@AuthenticationPrincipal Jwt jwt){return db.queryForList("SELECT offer_id, order_id, booking_reference, route, amount, currency, status, created_at, service_fee FROM supplier_test_orders WHERE user_id=? ORDER BY created_at DESC",UUID.fromString(jwt.getSubject()));}
 private void requireTest(){if(!supplier.testMode())throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Test mode only");}
 private void owned(UUID user,String order){if(!order.matches("ord_[A-Za-z0-9]{1,90}")||db.queryForList("SELECT order_id FROM supplier_test_orders WHERE user_id=? AND order_id=? AND status='TEST_ORDER_CREATED'",user,order).isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Test order not available");}
 @PostMapping("/{order}/cancellation") public synchronized JsonNode quote(@AuthenticationPrincipal Jwt jwt,@PathVariable String order){
  requireTest();UUID user=UUID.fromString(jwt.getSubject());owned(user,order);
  JsonNode current=supplier.get("/air/orders/"+order).path("data");boolean allowed=false;for(JsonNode action:current.path("available_actions"))if("cancel".equals(action.asText()))allowed=true;
  if(!allowed||!current.path("live_mode").isBoolean()||current.path("live_mode").asBoolean())throw bad("Cancellation is not available for this test order");
  JsonNode q=supplier.post("/air/order_cancellations",Map.of("data",Map.of("order_id",order))).path("data");
  String id=required(q,"id","ore_[A-Za-z0-9]{1,90}");if(!order.equals(q.path("order_id").asText())||!q.path("live_mode").isBoolean()||q.path("live_mode").asBoolean())throw bad("Unverified cancellation quote");
  db.update("DELETE FROM supplier_cancel_quotes WHERE order_id=?",order);db.update("INSERT INTO supplier_cancel_quotes(order_id,user_id,quote_id) VALUES(?,?,?)",order,user,id);return q;
 }
 @PostMapping("/{order}/cancellation/{quote}/confirm") public synchronized JsonNode confirm(@AuthenticationPrincipal Jwt jwt,@PathVariable String order,@PathVariable String quote,@RequestBody JsonNode body){
  requireTest();UUID user=UUID.fromString(jwt.getSubject());owned(user,order);
  if(!body.path("confirmed").asBoolean(false)||!quote.matches("ore_[A-Za-z0-9]{1,90}")||db.queryForList("SELECT quote_id FROM supplier_cancel_quotes WHERE order_id=? AND user_id=? AND quote_id=?",order,user,quote).isEmpty())throw bad("Review the latest cancellation quote first");
  if(db.update("UPDATE supplier_test_orders SET status='CANCEL_CHECK_SUPPLIER' WHERE user_id=? AND order_id=? AND status='TEST_ORDER_CREATED'",user,order)!=1)throw bad("Cancellation already submitted");
  JsonNode q=supplier.postEmpty("/air/order_cancellations/"+quote+"/actions/confirm").path("data");
  if(!q.path("confirmed_at").isTextual()||!order.equals(q.path("order_id").asText())||!q.path("live_mode").isBoolean()||q.path("live_mode").asBoolean())throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Check supplier before retrying cancellation");
  db.update("UPDATE supplier_test_orders SET status='TEST_CANCELLED' WHERE user_id=? AND order_id=?",user,order);db.update("DELETE FROM supplier_cancel_quotes WHERE order_id=?",order);return q;
 }
 @PostMapping public Map<String,Object> create(@AuthenticationPrincipal Jwt jwt,@RequestBody JsonNode body){
  if(!supplier.testMode())throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Test booking requires a Duffel test token.");
  UUID user=UUID.fromString(jwt.getSubject());
  String id=required(body,"offerId","off_[A-Za-z0-9]{1,90}");
  JsonNode offer=supplier.get("/air/offers/"+id+"?return_available_services=true").path("data");
  if(!offer.path("live_mode").isBoolean()||offer.path("live_mode").asBoolean())throw bad("Only verified test offers can be booked.");
  String amount=required(offer,"total_amount","[0-9]+(\\.[0-9]+)?"), currency=required(offer,"total_currency","[A-Z]{3}");
  try{if(new BigDecimal(amount).compareTo(new BigDecimal(body.path("amount").asText()))!=0||!currency.equals(body.path("currency").asText()))throw bad("Price changed. Return to results and review a fresh offer.");}catch(NumberFormatException e){throw bad("Invalid reviewed price");}
  List<Map<String,Object>> services=new ArrayList<>();
  BigDecimal total=new BigDecimal(amount);
  Set<String> used=new HashSet<>();
  JsonNode requested=body.path("services");
  if(!requested.isMissingNode()&&(!requested.isArray()||requested.size()>50))throw bad("Invalid baggage selection");
  for(JsonNode choice:requested){
   String serviceId=required(choice,"id","ase_[A-Za-z0-9]+|aso_[A-Za-z0-9]+");
   if(!used.add(serviceId))throw bad("Duplicate baggage selection");
   JsonNode match=null;for(JsonNode svc:offer.path("available_services"))if(serviceId.equals(svc.path("id").asText()))match=svc;
   if(match==null||!"baggage".equals(match.path("type").asText())||!currency.equals(match.path("total_currency").asText()))throw bad("Baggage availability changed. Return to results and review a fresh offer.");
   int qty=choice.path("quantity").asInt(0);
   if(!choice.path("quantity").isIntegralNumber()||qty<1||qty>match.path("maximum_quantity").asInt(0))throw bad("Invalid baggage quantity");
   BigDecimal unit=new BigDecimal(required(match,"total_amount","[0-9]+(\\.[0-9]+)?"));
   if(unit.compareTo(new BigDecimal(required(choice,"amount","[0-9]+(\\.[0-9]+)?")))!=0)throw bad("Baggage price changed. Review a fresh offer.");
   total=total.add(unit.multiply(BigDecimal.valueOf(qty)));services.add(Map.of("id",serviceId,"quantity",qty));
  }
  String payable=total.toPlainString();
  BigDecimal fee=Commission.reviewed(db,"flight",new BigDecimal(amount),currency,body.path("serviceFee").asText("0"));
  JsonNode passengers=body.path("passengers"), supplied=offer.path("passengers");
  if(!passengers.isArray()||!supplied.isArray()||passengers.size()!=supplied.size()||passengers.isEmpty()||passengers.size()>9)throw bad("Passenger count does not match the offer.");
  String email=required(body,"email","[^@\\s]{1,100}@[^@\\s]{1,100}\\.[^@\\s]{1,30}"),phone=required(body,"phone","\\+[1-9][0-9]{6,14}");
  List<Map<String,Object>> pax=new ArrayList<>();
  for(int i=0;i<passengers.size();i++){
   JsonNode p=passengers.get(i); String born=required(p,"dob","[0-9]{4}-[0-9]{2}-[0-9]{2}");
   try{if(!LocalDate.parse(born).isBefore(LocalDate.now()))throw bad("Invalid birth date");}catch(java.time.DateTimeException e){throw bad("Invalid birth date");}
   Map<String,Object> passenger=new HashMap<>(Map.of("id",required(supplied.get(i),"id","pas_[A-Za-z0-9]+"),"given_name",required(p,"given","[A-Za-z][A-Za-z '\\-]{0,39}"),"family_name",required(p,"family","[A-Za-z][A-Za-z '\\-]{0,39}"),"born_on",born,"gender",required(p,"gender","m|f"),"title",required(p,"title","mr|ms|mrs|miss"),"email",email,"phone_number",phone));
   if(offer.path("passenger_identity_documents_required").asBoolean(false)){
    String expiry=required(p,"expiry","[0-9]{4}-[0-9]{2}-[0-9]{2}");
    try{LocalDate end=LocalDate.parse(expiry);for(JsonNode slice:offer.path("slices"))for(JsonNode seg:slice.path("segments")){String arrival=seg.path("arriving_at").asText();if(arrival.length()>=10&&!end.isAfter(LocalDate.parse(arrival.substring(0,10))))throw bad("Passport expires before trip ends");}}catch(java.time.DateTimeException e){throw bad("Invalid passport expiry");}
    passenger.put("identity_documents",List.of(Map.of("type","passport","unique_identifier",required(p,"passport","[A-Z0-9]{6,12}"),"issuing_country_code",required(p,"issuingCountry","[A-Z]{2}"),"expires_on",expiry)));
   }
   pax.add(passenger);
  }
  List<String> routes=new ArrayList<>();for(JsonNode slice:offer.path("slices"))routes.add(slice.path("origin").path("iata_code").asText()+" → "+slice.path("destination").path("iata_code").asText());
  String route=String.join(" / ",routes);
  try{db.update("INSERT INTO supplier_test_orders(offer_id,user_id,route,amount,currency,status,service_fee) VALUES(?,?,?,?,?,?,?)",id,user,route,payable,currency,"SUBMITTED",fee);}catch(DuplicateKeyException e){throw new ResponseStatusException(HttpStatus.CONFLICT,"This offer already has a booking attempt. Check My trips before searching again.");}
  JsonNode order;
  try{order=supplier.post("/air/orders",Map.of("data",Map.of("type","instant","selected_offers",List.of(id),"passengers",pax,"services",services,"payments",List.of(Map.of("type","balance","amount",payable,"currency",currency))))).path("data");}
  catch(RuntimeException e){db.update("UPDATE supplier_test_orders SET status='CHECK_SUPPLIER' WHERE offer_id=?",id);throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Order not confirmed. Check the Duffel test dashboard before attempting another booking.");}
  String orderId=order.path("id").asText(),ref=order.path("booking_reference").asText();
  boolean confirmed=!orderId.isBlank()&&!ref.isBlank()&&order.path("live_mode").isBoolean()&&!order.path("live_mode").asBoolean();
  String status=confirmed?"TEST_ORDER_CREATED":"CHECK_SUPPLIER";
  db.update("UPDATE supplier_test_orders SET order_id=?,booking_reference=?,status=? WHERE offer_id=?",orderId,ref,status,id);
  if(confirmed){db.update("DELETE FROM checkout_reminders WHERE user_id=?",user);db.update("DELETE FROM checkout_resume WHERE user_id=?",user);}
  return Map.of("order_id",orderId,"booking_reference",ref,"status",status,"route",route,"amount",payable,"currency",currency,"service_fee",fee.toPlainString(),"customer_total",total.add(fee).toPlainString());
 }
}
