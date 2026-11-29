package com.laylatrip.pricing;
import java.math.*;
import java.util.Currency;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
public final class Commission {
 private Commission() {}
 public static BigDecimal calculate(BigDecimal amount, BigDecimal percent, String currency){
  int digits=Currency.getInstance(currency).getDefaultFractionDigits();
  if(digits<0||amount.signum()<0||percent.signum()<0||percent.compareTo(BigDecimal.valueOf(100))>0) throw new IllegalArgumentException("Invalid pricing inputs");
  return amount.multiply(percent).movePointLeft(2).setScale(digits,RoundingMode.HALF_UP);
 }
 public static BigDecimal rate(JdbcTemplate db,String type){return db.queryForObject("SELECT "+("flight".equals(type)?"flight_percent":"stay_percent")+" FROM commission_policy WHERE id=1",BigDecimal.class);}
 public static BigDecimal reviewed(JdbcTemplate db,String type,BigDecimal amount,String currency,String reviewed){
  BigDecimal fee=calculate(amount,rate(db,type),currency);
  try{if(fee.compareTo(new BigDecimal(reviewed))==0)return fee;}catch(NumberFormatException ignored){}
  throw new ResponseStatusException(HttpStatus.CONFLICT,"Service fee changed. Reopen checkout and review the new total.");
 }
}
