package com.laylatrip;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.sql.DriverManager;
import static org.junit.jupiter.api.Assertions.*;
@EnabledIfEnvironmentVariable(named="LAYLA_CI_POSTGRES", matches="jdbc:postgresql://localhost:5432/laylatrip_ci")
class PostgresMigrationTest {
 @Test void migratesAndValidatesFreshPostgres() throws Exception {
  String url=System.getenv("LAYLA_CI_POSTGRES");var flyway=Flyway.configure().dataSource(url,"laylatrip_ci","ci-only-password").load();flyway.migrate();flyway.validate();
  try(var connection=DriverManager.getConnection(url,"laylatrip_ci","ci-only-password");var statement=connection.createStatement()){
   for(String sql:new String[]{"SELECT service_fee FROM supplier_test_orders WHERE 1=0","SELECT service_fee FROM stay_test_orders WHERE 1=0","SELECT role FROM staff_roles WHERE 1=0","SELECT offer_id FROM checkout_resume WHERE 1=0"})try(var rows=statement.executeQuery(sql)){assertFalse(rows.next());}
  }
  var ds=new org.springframework.jdbc.datasource.DriverManagerDataSource(url,"laylatrip_ci","ci-only-password");var db=new org.springframework.jdbc.core.JdbcTemplate(ds);
  var owner=java.util.UUID.randomUUID();var staff=java.util.UUID.randomUUID();
  db.update("INSERT INTO app_users(id,first_name,last_name,email,password_hash) VALUES (?,?,?,?,?)",owner,"Demo","Owner","ci-owner@example.invalid","test-only");
  db.update("INSERT INTO app_users(id,first_name,last_name,email,password_hash) VALUES (?,?,?,?,?)",staff,"Demo","Staff","ci-staff@example.invalid","test-only");
  var ownerJwt=org.mockito.Mockito.mock(org.springframework.security.oauth2.jwt.Jwt.class);org.mockito.Mockito.when(ownerJwt.getSubject()).thenReturn(owner.toString());
  var staffJwt=org.mockito.Mockito.mock(org.springframework.security.oauth2.jwt.Jwt.class);org.mockito.Mockito.when(staffJwt.getSubject()).thenReturn(staff.toString());
  var admin=new com.laylatrip.admin.AdminController(db,"ci-owner@example.invalid");
  assertEquals("NONE",admin.currentRole(staffJwt).get("role"));assertThrows(org.springframework.web.server.ResponseStatusException.class,()->admin.overview(staffJwt));
  admin.setStaff(ownerJwt,java.util.Map.of("email","ci-staff@example.invalid","role","SUPPORT"));assertEquals("SUPPORT",admin.currentRole(staffJwt).get("role"));assertNotNull(admin.overview(staffJwt));assertThrows(org.springframework.web.server.ResponseStatusException.class,()->admin.report(staffJwt));
  admin.setStaff(ownerJwt,java.util.Map.of("email","ci-staff@example.invalid","role","FINANCE"));assertNotNull(admin.report(staffJwt));assertThrows(org.springframework.web.server.ResponseStatusException.class,()->admin.setCommission(staffJwt,java.util.Map.of()));
  admin.setStaff(ownerJwt,java.util.Map.of("email","ci-staff@example.invalid","role","NONE"));assertThrows(org.springframework.web.server.ResponseStatusException.class,()->admin.overview(staffJwt));
  var resumeId=java.util.UUID.randomUUID();db.update("INSERT INTO checkout_resume(id,user_id,offer_id,route,depart,expires_at) VALUES (?,?,?,?,?,?)",resumeId,owner,"off_test","CAI-DXB","2030-01-01",java.time.OffsetDateTime.now().plusDays(1));
  var reminders=new com.laylatrip.notification.ReminderController(db,org.mockito.Mockito.mock(com.laylatrip.notification.MailSupport.class),"https://example.invalid");
  assertEquals("off_test",reminders.resume(ownerJwt,resumeId).get("offer_id"));assertThrows(org.springframework.web.server.ResponseStatusException.class,()->reminders.resume(staffJwt,resumeId));
 }
}
