package com.laylatrip.pricing;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class CommissionTest {
 @Test void roundsByCurrency(){assertEquals(new BigDecimal("12.35"),Commission.calculate(new BigDecimal("123.45"),new BigDecimal("10"),"USD"));assertEquals(new BigDecimal("12"),Commission.calculate(new BigDecimal("123"),new BigDecimal("10"),"JPY"));}
 @Test void rejectsUnreviewedFee(){var db=mock(JdbcTemplate.class);when(db.queryForObject("SELECT flight_percent FROM commission_policy WHERE id=1",BigDecimal.class)).thenReturn(new BigDecimal("5"));assertThrows(ResponseStatusException.class,()->Commission.reviewed(db,"flight",new BigDecimal("100"),"USD","0"));assertEquals(new BigDecimal("5.00"),Commission.reviewed(db,"flight",new BigDecimal("100"),"USD","5"));}
}
