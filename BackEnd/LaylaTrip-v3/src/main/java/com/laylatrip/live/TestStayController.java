package com.laylatrip.live;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;
import java.math.BigDecimal;
import com.laylatrip.pricing.Commission;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/test-stays")
public class TestStayController {
 private final DuffelGateway supplier; private final JdbcTemplate db;
 public TestStayController(DuffelGateway supplier,JdbcTemplate db){this.supplier=supplier;this.db=db;}
 private static ResponseStatusException bad(String s){return new ResponseStatusException(HttpStatus.BAD_REQUEST,s);}
 private static String req(JsonNode n,String k,String pattern){String v=n.path(k).asText("").strip();if(!v.matches(pattern))throw bad("Invalid "+k);return v;}
 @GetMapping public List<Map<String,Object>> list(@AuthenticationPrincipal Jwt jwt){return db.queryForList("SELECT quote_id,booking_id,booking_reference,hotel,amount,currency,status,created_at,service_fee FROM stay_test_orders WHERE user_id=? ORDER BY created_at DESC",UUID.fromString(jwt.getSubject()));}
 @PostMapping public Map<String,Object> book(@AuthenticationPrincipal Jwt jwt,@RequestBody JsonNode body){
  if(!supplier.testMode())throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Hotel booking requires a Duffel test token.");
  UUID user=UUID.fromString(jwt.getSubject());String id=req(body,"quoteId","quo_[A-Za-z0-9]{1,90}");
  JsonNode q=supplier.get("/stays/quotes/"+id).path("data");
  if(!id.equals(q.path("id").asText()))throw bad("Quote unavailable");
  String amount=req(q,"total_amount","[0-9]+(\\.[0-9]+)?"), currency=req(q,"total_currency","[A-Z]{3}");
  if(new BigDecimal(amount).compareTo(new BigDecimal(req(body,"amount","[0-9]+(\\.[0-9]+)?")))!=0||!currency.equals(body.path("currency").asText()))throw bad("Price changed. Request a new quote.");
  BigDecimal fee=Commission.reviewed(db,"stay",new BigDecimal(amount),currency,body.path("serviceFee").asText("0"));
  JsonNode guests=body.path("guests");if(!guests.isArray()||guests.isEmpty()||guests.size()>9||!q.path("guests").isArray()||guests.size()!=q.path("guests").size())throw bad("Guest count must match quote");
  List<Map<String,String>> names=new ArrayList<>();for(JsonNode g:guests)names.add(Map.of("given_name",req(g,"given","[A-Za-z][A-Za-z '\\-]{0,59}"),"family_name",req(g,"family","[A-Za-z][A-Za-z '\\-]{0,59}")));
  String email=req(body,"email","[^@\\s]{1,100}@[^@\\s]{1,100}\\.[^@\\s]{1,30}"),phone=req(body,"phone","\\+[1-9][0-9]{6,14}");
  String hotel=q.path("accommodation").path("name").asText("Hotel");if(hotel.length()>500)hotel=hotel.substring(0,500);
  try{db.update("INSERT INTO stay_test_orders(quote_id,user_id,hotel,amount,currency,status,service_fee) VALUES(?,?,?,?,?,?,?)",id,user,hotel,amount,currency,"SUBMITTED",fee);}catch(DuplicateKeyException e){throw new ResponseStatusException(HttpStatus.CONFLICT,"Booking already attempted. Check My trips.");}
  JsonNode booking;try{booking=supplier.post("/stays/bookings",Map.of("data",Map.of("quote_id",id,"guests",names,"email",email,"phone_number",phone))).path("data");}catch(RuntimeException e){db.update("UPDATE stay_test_orders SET status='CHECK_SUPPLIER' WHERE quote_id=?",id);throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Booking outcome uncertain. Check Duffel dashboard; do not retry.");}
  String bid=booking.path("id").asText(),ref=booking.path("reference").asText();String status=!bid.isBlank()&&!ref.isBlank()&&"confirmed".equals(booking.path("status").asText())?"TEST_BOOKING_CONFIRMED":"CHECK_SUPPLIER";
  db.update("UPDATE stay_test_orders SET booking_id=?,booking_reference=?,status=? WHERE quote_id=?",bid,ref,status,id);
  return Map.of("booking_id",bid,"booking_reference",ref,"status",status,"hotel",hotel,"amount",amount,"currency",currency,"service_fee",fee.toPlainString(),"customer_total",new BigDecimal(amount).add(fee).toPlainString());
 }

 @PostMapping("/{bookingId}/cancellation")
 public synchronized Map<String,Object> cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable String bookingId, @RequestBody(required = false) JsonNode body) {
  if(!supplier.testMode())throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Test mode only");
  if(body == null || !body.path("confirmed").asBoolean(false))throw bad("Explicit confirmation required to cancel stay booking");
  UUID user=UUID.fromString(jwt.getSubject());
  if(!bookingId.matches("bok_[A-Za-z0-9]{1,90}") || db.queryForList("SELECT booking_id FROM stay_test_orders WHERE user_id=? AND booking_id=? AND status='TEST_BOOKING_CONFIRMED'",user,bookingId).isEmpty()) {
   throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Stay test booking not available");
  }
  if(db.update("UPDATE stay_test_orders SET status='CANCEL_CHECK_SUPPLIER' WHERE user_id=? AND booking_id=? AND status='TEST_BOOKING_CONFIRMED'",user,bookingId)!=1) {
   throw bad("Cancellation already submitted");
  }
  JsonNode cancelled;
  try {
   cancelled = supplier.postEmpty("/stays/bookings/"+bookingId+"/actions/cancel").path("data");
  } catch(RuntimeException e) {
   throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Check supplier before retrying stay cancellation");
  }
  String status = "cancelled".equals(cancelled.path("status").asText()) ? "TEST_CANCELLED" : "CANCEL_CHECK_SUPPLIER";
  db.update("UPDATE stay_test_orders SET status=? WHERE user_id=? AND booking_id=?",status,user,bookingId);
  return Map.of("booking_id",bookingId,"status",status,"cancelled_at",cancelled.path("cancelled_at").asText(""));
 }
}
