package com.laylatrip.auth;

import com.laylatrip.notification.MailSupport;
import com.laylatrip.user.UserRepository;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController @RequestMapping("/api/v1/auth/password-reset")
public class PasswordResetController {
 private final JdbcTemplate db; private final UserRepository users; private final MailSupport mail; private final PasswordEncoder encoder;
 private final SecureRandom rng=new SecureRandom();
 public PasswordResetController(JdbcTemplate db,UserRepository users,MailSupport mail,PasswordEncoder encoder){this.db=db;this.users=users;this.mail=mail;this.encoder=encoder;}
 private String email(Map<String,String> body){String e=Objects.toString(body.get("email"),"").strip().toLowerCase(Locale.ROOT);if(e.length()>254||!e.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid email");return e;}
 @PostMapping("/request") public synchronized Map<String,Boolean> request(@RequestBody Map<String,String> body){
  String e=email(body);if(!mail.ready())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Email delivery unavailable");
  var now=OffsetDateTime.now();db.update("DELETE FROM password_reset_codes WHERE expires_at<=?",now);
  var user=users.findByEmail(e);if(user.isEmpty())return Map.of("accepted",true);
  UUID id=user.get().getId();String code=String.format(Locale.ROOT,"%07d",rng.nextInt(10000000));
  try{db.update("INSERT INTO password_reset_codes(user_id,code_hash,expires_at,attempts) VALUES(?,?,?,0)",id,encoder.encode(code),now.plusSeconds(60));}catch(org.springframework.dao.DuplicateKeyException ex){return Map.of("accepted",true);}
  try{mail.send(e,"LaylaTrip password reset","Your password reset code: "+code+". Valid for 60 seconds. If you did not request this, ignore this message.");}catch(Exception ex){db.update("DELETE FROM password_reset_codes WHERE user_id=?",id);}
  return Map.of("accepted",true);
 }
 @PostMapping("/confirm") @Transactional public Map<String,Boolean> confirm(@RequestBody Map<String,String> body){
  String e=email(body),code=Objects.toString(body.get("code"),""),password=Objects.toString(body.get("password"),"");
  if(password.length()<8||password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72||!code.matches("[0-9]{7}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid code or password");
  var user=users.findByEmail(e);if(user.isEmpty())return Map.of("changed",false);UUID id=user.get().getId();
  var rows=db.queryForList("SELECT code_hash,attempts FROM password_reset_codes WHERE user_id=? AND expires_at>? FOR UPDATE",id,OffsetDateTime.now());
  if(rows.isEmpty()||((Number)rows.get(0).get("attempts")).intValue()>=3)return Map.of("changed",false);
  if(!encoder.matches(code,Objects.toString(rows.get(0).get("code_hash")))){db.update("UPDATE password_reset_codes SET attempts=attempts+1 WHERE user_id=?",id);return Map.of("changed",false);}
  db.update("UPDATE app_users SET password_hash=?, session_version=session_version+1 WHERE id=?",encoder.encode(password),id);
  db.update("DELETE FROM password_reset_codes WHERE user_id=?",id);return Map.of("changed",true);
 }
}
