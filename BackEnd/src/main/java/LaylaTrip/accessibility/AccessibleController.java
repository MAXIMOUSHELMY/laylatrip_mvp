package LaylaTrip.accessibility;

import LaylaTrip.booking.checkout.ChatBooking;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.util.*;

@RestController
@RequestMapping("/api/accessibility")
class AccessibleController {
    private static final String LANGUAGE="[A-Za-z]{2,8}(-[A-Za-z0-9]{1,8}){0,2}";
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final ChatBooking booking;
    private final ObjectProvider<SpeechProvider> providers;
    private final java.util.concurrent.Semaphore speechCapacity=new java.util.concurrent.Semaphore(4);

    AccessibleController(JdbcTemplate jdbc,ObjectMapper json,ChatBooking booking,ObjectProvider<SpeechProvider> providers) {
        this.jdbc=jdbc;this.json=json;this.booking=booking;this.providers=providers;
    }

    record Preferences(@NotNull @Pattern(regexp=LANGUAGE) String language,@NotNull Boolean screenReader,
                       @NotNull Boolean highContrast,@NotNull Boolean reducedMotion,
                       @NotNull @Min(100) @Max(200) Integer textSizePercent,@NotNull Boolean voiceEnabled) {}
    record Listen(@NotNull @Pattern(regexp=LANGUAGE) String language,@NotBlank @Size(max=1500) String text,
                  @NotNull Boolean consent) {
        @Override public String toString() { return "Listen[redacted]"; }
    }
    record Speak(@NotNull @Pattern(regexp=LANGUAGE) String language,@NotBlank @Size(max=200000) String wavBase64,
                 @NotNull Boolean consent) {
        @Override public String toString() { return "Speak[redacted]"; }
    }
    record AccessibleBooking(String heading,String status,String itineraryText,
                             LaylaTrip.booking.checkout.BookingResponse details) {}

    @GetMapping("/preferences")
    Object preference(@AuthenticationPrincipal Jwt jwt) {
        return json.readTree(jdbc.queryForObject("SELECT accessibility_preferences::text FROM users WHERE id=?",String.class,user(jwt)));
    }

    @PutMapping("/preferences") @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Preferences preferences) {
        jdbc.update("UPDATE users SET accessibility_preferences=CAST(? AS jsonb),ai_language=?,ai_accessible_text=? WHERE id=?",
                json.writeValueAsString(preferences),preferences.language(),preferences.screenReader(),user(jwt));
    }

    @GetMapping("/bookings/{id}/confirmation")
    AccessibleBooking confirmation(@AuthenticationPrincipal Jwt jwt,@PathVariable long id) {
        var details=booking.detail(user(jwt),id);
        boolean arabic=jdbc.queryForObject("SELECT locale FROM users WHERE id=?",String.class,user(jwt)).equals("ar");
        String heading="CONFIRMED".equals(details.status())
                ? (arabic?"تأكيد الحجز":"Booking confirmation") : (arabic?"حالة الحجز":"Booking status");
        var itinerary=details.itinerary();
        var lines=new ArrayList<String>();
        if(itinerary!=null) {
            for(var segment:itinerary.path("segments")) lines.add(
                    segment.path("origin").asText()+" → "+segment.path("destination").asText()+" "
                            +segment.path("departureAt").asText());
            if(itinerary.has("checkIn")) lines.add(itinerary.path("hotelName").asText()+" "
                    +itinerary.path("checkIn").asText()+" → "+itinerary.path("checkOut").asText());
        }
        return new AccessibleBooking(heading,details.status(),String.join("\n",lines),details);
    }

    @PostMapping("/speech/transcribe")
    ResponseEntity<?> transcribe(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Speak body) {
        var provider=provider(user(jwt),body.consent());
        byte[] wav;
        try { wav=Base64.getDecoder().decode(body.wavBase64()); }
        catch(IllegalArgumentException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST); }
        if(!WaveAudio.valid(wav,WaveAudio.REQUEST_MAX)) throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        String text=invoke(()->provider.transcribe(wav,body.language()));
        if(text==null||text.length()>2500) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("text",text,"language",body.language()));
    }

    @PostMapping(value="/speech/synthesize",produces="audio/wav")
    ResponseEntity<byte[]> synthesize(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Listen body) {
        var provider=provider(user(jwt),body.consent());
        byte[] result=invoke(()->provider.synthesize(body.text(),body.language()));
        if(!WaveAudio.valid(result,WaveAudio.RESPONSE_MAX)) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.parseMediaType("audio/wav")).body(result);
    }

    private SpeechProvider provider(long user,boolean consent) {
        if(!consent || !Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT COALESCE((accessibility_preferences->>'voiceEnabled')::boolean,false) FROM users WHERE id=?
                """,Boolean.class,user))) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        var provider=providers.getIfAvailable();
        if(provider==null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Speech provider unavailable");
        return provider;
    }

    private <T> T invoke(java.util.function.Supplier<T> operation) {
        if(!speechCapacity.tryAcquire()) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        try { return operation.get(); }
        catch(RuntimeException ex) { throw new ResponseStatusException(HttpStatus.BAD_GATEWAY); }
        finally { speechCapacity.release(); }
    }

    private static long user(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }
}
