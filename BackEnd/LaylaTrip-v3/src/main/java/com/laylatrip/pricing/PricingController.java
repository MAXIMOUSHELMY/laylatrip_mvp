package com.laylatrip.pricing;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/v1/pricing")
public class PricingController {
 private final JdbcTemplate db;
 public PricingController(JdbcTemplate db){this.db=db;}
 @GetMapping public Map<String,String> quote(@RequestParam String type,@RequestParam String amount,@RequestParam String currency){
  if(!type.matches("flight|stay")||!amount.matches("[0-9]{1,12}(\\.[0-9]{1,6})?")||!currency.matches("[A-Z]{3}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
  try{var base=new BigDecimal(amount);var fee=Commission.calculate(base,Commission.rate(db,type),currency);return Map.of("fee",fee.toPlainString(),"total",base.add(fee).toPlainString(),"currency",currency);}catch(IllegalArgumentException ex){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid currency or price");}
 }
}
