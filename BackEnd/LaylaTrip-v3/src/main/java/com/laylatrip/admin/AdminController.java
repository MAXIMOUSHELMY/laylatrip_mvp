package com.laylatrip.admin;
import com.fasterxml.jackson.databind.JsonNode;
import com.laylatrip.live.DuffelGateway;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/v1/admin")
public class AdminController {
 private final JdbcTemplate db; private final String adminEmail;
 @Autowired(required = false) private DuffelGateway supplier;
 public AdminController(JdbcTemplate db,@Value("${app.admin.email:}") String adminEmail){this.db=db;this.adminEmail=adminEmail;}
 private void owner(Jwt jwt){if(adminEmail.isBlank()||jwt==null)throw new ResponseStatusException(HttpStatus.FORBIDDEN);Integer allowed=db.queryForObject("SELECT COUNT(*) FROM app_users WHERE id=? AND LOWER(email)=LOWER(?)",Integer.class,UUID.fromString(jwt.getSubject()),adminEmail);if(allowed==null||allowed!=1)throw new ResponseStatusException(HttpStatus.FORBIDDEN);}
 private UUID uid(Jwt jwt){if(jwt==null)throw new ResponseStatusException(HttpStatus.FORBIDDEN);return UUID.fromString(jwt.getSubject());}
 private String role(Jwt jwt){UUID id=uid(jwt);if(!adminEmail.isBlank() && db.queryForObject("SELECT COUNT(*) FROM app_users WHERE id=? AND LOWER(email)=LOWER(?)",Integer.class,id,adminEmail)==1)return "OWNER";return db.query("SELECT role FROM staff_roles WHERE user_id=?",(rs,n)->rs.getString(1),id).stream().findFirst().orElse("NONE");}
 private void check(Jwt jwt){if(!Set.of("OWNER","SUPPORT","FINANCE").contains(role(jwt)))throw new ResponseStatusException(HttpStatus.FORBIDDEN);}
 private void finance(Jwt jwt){if(!Set.of("OWNER","FINANCE").contains(role(jwt)))throw new ResponseStatusException(HttpStatus.FORBIDDEN);}
 @GetMapping("/role") public Map<String,String> currentRole(@AuthenticationPrincipal Jwt jwt){return Map.of("role",role(jwt));}
 @GetMapping("/staff") public List<Map<String,Object>> staff(@AuthenticationPrincipal Jwt jwt){owner(jwt);return db.queryForList("SELECT u.id,u.email,s.role FROM staff_roles s JOIN app_users u ON u.id=s.user_id ORDER BY u.email LIMIT 200");}
 @PutMapping("/staff") @org.springframework.transaction.annotation.Transactional public Map<String,String> setStaff(@AuthenticationPrincipal Jwt jwt,@RequestBody Map<String,String> body){owner(jwt);String email=body.getOrDefault("email","").strip(),r=body.getOrDefault("role","");if(!Set.of("SUPPORT","FINANCE","NONE").contains(r)||email.equalsIgnoreCase(adminEmail))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);var ids=db.query("SELECT id FROM app_users WHERE LOWER(email)=LOWER(?)",(rs,n)->rs.getObject(1,UUID.class),email);if(ids.size()!=1)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found");UUID id=ids.get(0);db.update("DELETE FROM staff_roles WHERE user_id=?",id);if(!r.equals("NONE"))db.update("INSERT INTO staff_roles(user_id,role) VALUES (?,?)",id,r);db.update("INSERT INTO staff_audit(id,actor_id,target_id,action) VALUES (?,?,?,?)",UUID.randomUUID(),uid(jwt),id,"ROLE_"+r);return Map.of("role",r);}
 @GetMapping("/finance") public Map<String,Object> report(@AuthenticationPrincipal Jwt jwt){finance(jwt);return Map.of("testOnly",true,"byCurrency",db.queryForList("SELECT currency, SUM(CAST(amount AS DECIMAL(22,6))) AS supplier_cost, SUM(service_fee) AS projected_fee, SUM(CAST(amount AS DECIMAL(22,6))+service_fee) AS projected_total, COUNT(*) AS orders FROM (SELECT currency,amount,service_fee FROM supplier_test_orders WHERE status='TEST_ORDER_CREATED' UNION ALL SELECT currency,amount,service_fee FROM stay_test_orders WHERE status='TEST_BOOKING_CONFIRMED') AS confirmed GROUP BY currency ORDER BY currency"));}
 @GetMapping("/overview") public Map<String,Object> overview(@AuthenticationPrincipal Jwt jwt){check(jwt);return Map.of("users",count("SELECT COUNT(*) FROM app_users"),"flightOrders",count("SELECT COUNT(*) FROM supplier_test_orders"),"stayOrders",count("SELECT COUNT(*) FROM stay_test_orders"));}
 @GetMapping("/orders") public Map<String,Object> orders(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="0") int page){check(jwt);if(page<0||page>10000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);int offset=page*25;return Map.of("flights",db.queryForList("SELECT booking_reference,route,amount,currency,status,created_at,service_fee FROM supplier_test_orders ORDER BY created_at DESC LIMIT 25 OFFSET ?",offset),"stays",db.queryForList("SELECT booking_reference,hotel,amount,currency,status,created_at,service_fee FROM stay_test_orders ORDER BY created_at DESC LIMIT 25 OFFSET ?",offset));}
 @GetMapping("/commission") public Map<String,Object> commission(@AuthenticationPrincipal Jwt jwt){finance(jwt);return db.queryForMap("SELECT flight_percent,stay_percent FROM commission_policy WHERE id=1");}
 @PutMapping("/commission") @org.springframework.transaction.annotation.Transactional public Map<String,Object> setCommission(@AuthenticationPrincipal Jwt jwt,@RequestBody Map<String,BigDecimal> body){owner(jwt);BigDecimal f=valid(body.get("flight_percent")),s=valid(body.get("stay_percent"));db.update("UPDATE commission_policy SET flight_percent=?,stay_percent=? WHERE id=1",f,s);db.update("INSERT INTO staff_audit(id,actor_id,action) VALUES (?,?,?)",UUID.randomUUID(),uid(jwt),"COMMISSION_UPDATED");return commission(jwt);}
 private BigDecimal valid(BigDecimal v){if(v==null||v.signum()<0||v.compareTo(BigDecimal.valueOf(100))>0||v.scale()>2)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Percent must be between 0 and 100 (two decimals)");return v;}
 private Long count(String sql){return db.queryForObject(sql,Long.class);}
}
