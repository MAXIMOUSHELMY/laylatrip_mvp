package LaylaTrip.ai.assistant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.*;
import java.time.*;

@Service
class AiBudget {
    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final boolean gemini;
    private final int dailyCalls;
    private final int userCalls;
    private final BigDecimal daily;
    private final BigDecimal account;
    private final BigDecimal inputRate;
    private final BigDecimal outputRate;

    AiBudget(JdbcTemplate jdbc, Clock clock,
             @Value("${app.ai.provider:openai}") String provider,
             @Value("${app.ai.gemini-daily-calls:100}") int dailyCalls,
             @Value("${app.ai.gemini-user-calls:20}") int userCalls,
             @Value("${app.ai.daily-usd:0}") BigDecimal daily,
             @Value("${app.ai.account-daily-usd:0}") BigDecimal account,
             @Value("${app.ai.input-usd-per-million:0}") BigDecimal inputRate,
             @Value("${app.ai.output-usd-per-million:0}") BigDecimal outputRate) {
        this.gemini="gemini".equalsIgnoreCase(provider);
        this.dailyCalls=dailyCalls;
        this.userCalls=userCalls;
        this.jdbc=jdbc;this.clock=clock;this.daily=daily;this.account=account;
        this.inputRate=inputRate;this.outputRate=outputRate;
    }

    record Reservation(LocalDate day,BigDecimal reserved,int inputLimit,int outputLimit) {}

    @Transactional
    public Reservation reserve(long user,int inputLimit,int outputLimit) {
        LocalDate day=LocalDate.now(clock.withZone(ZoneOffset.UTC));
        if (gemini) {
            // Count attempts, including failures and subsequent tool rounds. Never reset existing spend.
            reserveCalls(0,day,dailyCalls);
            reserveCalls(user,day,userCalls);
            return new Reservation(day,BigDecimal.ZERO,inputLimit,outputLimit);
        }
        if (daily.signum()<=0||account.signum()<=0||inputRate.signum()<=0||outputRate.signum()<=0)
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"AI budget is not configured");
        BigDecimal value=cost(inputLimit,outputLimit);
        reserveScope(0,day,value,daily,5000);
        reserveScope(user,day,value,account,60);
        return new Reservation(day,value,inputLimit,outputLimit);
    }

    private void reserveCalls(long scope, LocalDate day, int cap) {
        if (cap<=0 || jdbc.update("""
                INSERT INTO ai_usage_daily(scope_id,usage_day,calls) VALUES (?,?,1)
                ON CONFLICT(scope_id,usage_day) DO UPDATE SET calls=ai_usage_daily.calls+1
                WHERE ai_usage_daily.calls<?
                """,scope,day,cap)!=1)
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"AI daily limit reached");
    }

    private void reserveScope(long scope,LocalDate day,BigDecimal value,BigDecimal limit,int calls) {
        if (value.compareTo(limit)>0 || jdbc.update("""
                INSERT INTO ai_usage_daily(scope_id,usage_day,calls,reserved_usd) VALUES (?,?,1,?)
                ON CONFLICT(scope_id,usage_day) DO UPDATE SET calls=ai_usage_daily.calls+1,
                    reserved_usd=ai_usage_daily.reserved_usd+EXCLUDED.reserved_usd
                WHERE ai_usage_daily.calls<? AND ai_usage_daily.reserved_usd+EXCLUDED.reserved_usd<=?
                """,scope,day,value,calls,limit)!=1)
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"AI budget limit reached");
    }

    @Transactional
    public void record(long user,Reservation reservation,LanguageModel.Reply reply) {
        int input=reply.inputTokens(),output=reply.outputTokens();
        if (input<0||output<0||input>reservation.inputLimit()||output>reservation.outputLimit())
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"AI token usage exceeds reservation");
        BigDecimal release=gemini ? BigDecimal.ZERO : reservation.reserved().subtract(cost(input,output));
        for(long scope:new long[]{0,user}) jdbc.update("""
                UPDATE ai_usage_daily SET reserved_usd=reserved_usd-?,input_tokens=input_tokens+?,
                    output_tokens=output_tokens+? WHERE scope_id=? AND usage_day=?
                """,release,input,output,scope,reservation.day());
    }

    private BigDecimal cost(int input,int output) {
        return inputRate.multiply(BigDecimal.valueOf(input)).add(outputRate.multiply(BigDecimal.valueOf(output)))
                .movePointLeft(6).setScale(10,RoundingMode.UP);
    }
}
