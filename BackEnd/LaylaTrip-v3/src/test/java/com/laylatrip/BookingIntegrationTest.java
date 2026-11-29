package com.laylatrip;
import com.laylatrip.booking.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @Transactional class BookingIntegrationTest {
 @Autowired BookingService service;
 @Test void sameIdempotencyKeyReturnsSameBooking(){
 var user=UUID.randomUUID();var key=UUID.randomUUID().toString();
 var first=service.create(user,"HT-DXB-1",key);var retry=service.create(user,"HT-DXB-1",key);
 assertEquals(first.getId(),retry.getId());
 }
 @Test void demoPaymentChangesStatus(){
 var user=UUID.randomUUID();var b=service.create(user,"FL-CAI-DXB-A",UUID.randomUUID().toString());
 assertEquals("DEMO_PAID",service.pay(user,b.getId()).getStatus());
 }
}
