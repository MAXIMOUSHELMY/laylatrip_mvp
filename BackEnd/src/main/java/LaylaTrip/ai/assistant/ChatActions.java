package LaylaTrip.ai.assistant;

import LaylaTrip.account.AccountTokens;
import LaylaTrip.booking.checkout.BookingRequest;
import LaylaTrip.booking.checkout.ChatBooking;
import LaylaTrip.booking.checkout.UnifiedBookingService;
import LaylaTrip.hotel.service.HotelPrebookService;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.time.*;
import java.util.*;

@Service
class ChatActions {
    enum Operation { BOOK_FLIGHT, BOOK_HOTEL, CANCEL }
    record Command(Operation operation,BookingRequest booking,Long bookingId,String quote,Boolean acceptHotelCharges) {
        @Override public String toString() { return "ChatAction[redacted]"; }
    }
    record Confirmation(String token,Instant expiresAt,Object review) {
        @Override public String toString() { return "Confirmation[redacted]"; }
    }

    private final JdbcTemplate jdbc;
    private final AskLayla chat;
    private final ChatBooking booking;
    private final HotelPrebookService hotels;
    private final Validator validator;
    private final ObjectMapper json;
    private final Clock clock;
    private final byte[] bindingKey;

    ChatActions(JdbcTemplate jdbc,AskLayla chat,ChatBooking booking,HotelPrebookService hotels,
                Validator validator,ObjectMapper json,Clock clock,@Value("${app.ai.confirmation-key:}") String key) {
        this.jdbc=jdbc;this.chat=chat;this.booking=booking;this.hotels=hotels;this.validator=validator;
        this.json=json;this.clock=clock;
        bindingKey=key.isBlank()?new byte[0]:Base64.getDecoder().decode(key);
        if (bindingKey.length!=0 && bindingKey.length<32) throw new IllegalStateException("Invalid AI confirmation key");
    }

    Confirmation prepare(long user,long conversation,Command command) {
        if (bindingKey.length==0) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Chat confirmations unavailable");
        chat.requireOwner(user,conversation);
        Object review=review(user,command);
        Instant expires=clock.instant().plusSeconds(180);
        String token=AccountTokens.token();
        jdbc.update("""
                INSERT INTO ai_action_confirmations(id,user_id,conversation_id,token_digest,binding,operation,expires_at)
                VALUES (?,?,?,?,?,?,?)
                """,UUID.randomUUID(),user,conversation,AccountTokens.digest(token),binding(command,review),
                command.operation.name(),expires.atOffset(ZoneOffset.UTC));
        return new Confirmation(token,expires,review);
    }

    Object confirm(long user,long conversation,String token,boolean approved,Command command) {
        if (!approved || !token.matches("[A-Za-z0-9_-]{43}")) throw conflict();
        chat.requireOwner(user,conversation);
        var digest=AccountTokens.digest(token);
        if (!Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM ai_action_confirmations WHERE user_id=? AND conversation_id=?
                AND token_digest=? AND used_at IS NULL AND expires_at>?)
                """,Boolean.class,user,conversation,digest,now()))) throw conflict();
        Object review=review(user,command);
        var claimed=jdbc.query("""
                UPDATE ai_action_confirmations SET used_at=? WHERE user_id=? AND conversation_id=? AND token_digest=?
                AND binding=? AND operation=? AND used_at IS NULL AND expires_at>? RETURNING id
                """,(rs,row)->rs.getObject(1,UUID.class),now(),user,conversation,digest,binding(command,review),
                command.operation.name(),now());
        if (claimed.isEmpty()) throw conflict();
        if (command.operation==Operation.CANCEL)
            return booking.cancel(user,command.bookingId,command.quote,Boolean.TRUE.equals(command.acceptHotelCharges));
        return booking.book(user,kind(command),"ask-layla-"+claimed.getFirst(),command.booking,
                (UnifiedBookingService.BookReview)review);
    }

    Object prebook(long user,long conversation,String reference) {
        chat.requireOwner(user,conversation);
        return hotels.prebook(reference,user);
    }

    private Object review(long user,Command cmd) {
        if (cmd==null||cmd.operation==null) throw conflict();
        if (cmd.operation==Operation.CANCEL) {
            if (cmd.booking!=null||cmd.bookingId==null||cmd.bookingId<=0||cmd.quote==null||cmd.quote.length()>200) throw conflict();
            Object review=booking.cancellation(user,cmd.bookingId);
            if (!cmd.quote.equals(json.valueToTree(review).path("terms").path("quote").asText())) throw conflict();
            return review;
        }
        if (cmd.booking==null||cmd.bookingId!=null||cmd.quote!=null||!validator.validate(cmd.booking).isEmpty()) throw conflict();
        var review=booking.review(user,kind(cmd),cmd.booking);
        if (!review.currency().equals(cmd.booking.approvedCurrency())||review.amount().compareTo(cmd.booking.approvedAmount())!=0)
            throw conflict();
        return review;
    }

    private byte[] binding(Command command,Object review) {
        if (bindingKey.length==0) throw conflict();
        try {
            var mac=javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(bindingKey,"HmacSHA256"));
            return mac.doFinal(json.writeValueAsBytes(canonical(json.valueToTree(List.of(command,review)))));
        } catch (java.security.GeneralSecurityException ex) { throw new IllegalStateException("Confirmation binding unavailable"); }
    }

    private static Object canonical(tools.jackson.databind.JsonNode node) {
        if (node.isObject()) {
            Map<String,Object> ordered=new TreeMap<>();
            node.properties().forEach(entry->ordered.put(entry.getKey(),canonical(entry.getValue())));
            return ordered;
        }
        if (node.isArray()) return node.valueStream().map(ChatActions::canonical).toList();
        return node;
    }

    private static String kind(Command cmd) { return cmd.operation==Operation.BOOK_FLIGHT?"FLIGHT":"HOTEL"; }
    private OffsetDateTime now() { return clock.instant().atOffset(ZoneOffset.UTC); }
    private static ResponseStatusException conflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT,"Confirmation unavailable or details changed");
    }
}
