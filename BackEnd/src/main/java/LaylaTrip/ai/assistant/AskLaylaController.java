package LaylaTrip.ai.assistant;

import LaylaTrip.booking.checkout.ChatBooking;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/ask-layla")
class AskLaylaController {
    private final AskLayla service;
    private final ChatActions actions;
    private final ChatBooking booking;

    AskLaylaController(AskLayla service,ChatActions actions,ChatBooking booking) {
        this.service=service;this.actions=actions;this.booking=booking;
    }

    record Message(@NotBlank @Size(max=2500) String text) {
        @Override public String toString() { return "Message[redacted]"; }
    }
    record Confirm(@NotNull @Size(min=43,max=43) String token,boolean approved,@NotNull ChatActions.Command action) {
        @Override public String toString() { return "Confirm[redacted]"; }
    }
    record Preference(@NotNull @Size(max=24) @Pattern(regexp="auto|[A-Za-z]{2,8}(-[A-Za-z0-9]{1,8}){0,2}") String language,
                      @NotNull Boolean accessibleText) {}
    record Reference(@NotBlank @Size(max=20000) String reference) {
        @Override public String toString() { return "Reference[redacted]"; }
    }
    record Resume(@NotNull @Size(min=43,max=43) String token) {
        @Override public String toString() { return "Resume[redacted]"; }
    }

    @PostMapping("/conversations") @ResponseStatus(HttpStatus.CREATED)
    Map<String,Long> create(@AuthenticationPrincipal Jwt jwt) { return Map.of("id",service.create(user(jwt))); }

    @GetMapping("/conversations")
    Object list(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="9223372036854775807") long before) {
        return service.list(user(jwt),before);
    }

    @GetMapping("/conversations/{id}/messages")
    Object history(@AuthenticationPrincipal Jwt jwt,@PathVariable long id,@RequestParam(defaultValue="9223372036854775807") long before) {
        return service.history(user(jwt),id,before);
    }

    @PostMapping("/conversations/{id}/messages")
    Object ask(@AuthenticationPrincipal Jwt jwt,@PathVariable long id,@Valid @RequestBody Message message) {
        return service.ask(user(jwt),id,message.text(),stage->{});
    }

    @PostMapping(value="/conversations/{id}/stream",produces=MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter stream(@AuthenticationPrincipal Jwt jwt,@PathVariable long id,@Valid @RequestBody Message message,
                      jakarta.servlet.http.HttpServletResponse response) {
        long owner=user(jwt);
        service.requireOwner(owner,id);
        response.setHeader("Cache-Control","no-store");
        var emitter=new SseEmitter(240000L);
        Thread.startVirtualThread(()->{
            try {
                var finalTurn=service.ask(owner,id,message.text(),stage->send(emitter,"progress",Map.of("stage",stage)));
                var sentences=java.text.BreakIterator.getSentenceInstance(java.util.Locale.forLanguageTag(finalTurn.language()));
                sentences.setText(finalTurn.text());
                for (int from=sentences.first(),to=sentences.next();to!=java.text.BreakIterator.DONE;
                        from=to,to=sentences.next()) send(emitter,"text",Map.of("text",finalTurn.text().substring(from,to)));
                send(emitter,"answer",finalTurn);
                emitter.complete();
            } catch (RuntimeException ex) {
                try {
                    send(emitter,"unavailable",Map.of("status",
                            ex instanceof ResponseStatusException status ? status.getStatusCode().value() : 503));
                } catch (RuntimeException ignored) {
                    // The client has closed the stream.
                }
                emitter.complete();
            }
        });
        return emitter;
    }

    private static void send(SseEmitter emitter,String event,Object value) {
        try { emitter.send(SseEmitter.event().name(event).data(value,MediaType.APPLICATION_JSON)); }
        catch (IOException ex) { throw new java.io.UncheckedIOException(ex); }
    }

    @GetMapping("/preferences")
    Object preferences(@AuthenticationPrincipal Jwt jwt) { return service.preferences(user(jwt)); }

    @PutMapping("/preferences") @ResponseStatus(HttpStatus.NO_CONTENT)
    void preferences(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Preference preference) {
        service.preferences(user(jwt),preference.language(),preference.accessibleText());
    }

    @PostMapping("/conversations/{id}/prebook")
    Object prebook(@AuthenticationPrincipal Jwt jwt,@PathVariable long id,@Valid @RequestBody Reference reference) {
        return actions.prebook(user(jwt),id,reference.reference());
    }

    @PostMapping("/conversations/{id}/actions/prepare")
    Object prepare(@AuthenticationPrincipal Jwt jwt,@PathVariable long id,@RequestBody ChatActions.Command command,
                   jakarta.servlet.http.HttpServletResponse response) {
        response.setHeader("Cache-Control","no-store");
        return actions.prepare(user(jwt),id,command);
    }

    @PostMapping("/conversations/{id}/actions/confirm")
    Object confirm(@AuthenticationPrincipal Jwt jwt,@PathVariable long id,@Valid @RequestBody Confirm command) {
        return actions.confirm(user(jwt),id,command.token(),command.approved(),command.action());
    }

    @GetMapping("/bookings")
    Object bookings(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="9223372036854775807") long before) {
        return booking.bookings(user(jwt),before);
    }

    @PostMapping("/bookings/{id}/cancellation-quote")
    Object quote(@AuthenticationPrincipal Jwt jwt,@PathVariable long id) { return booking.cancellation(user(jwt),id); }

    @PostMapping("/checkout/resume")
    Object resume(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Resume body) {
        return booking.resume(user(jwt),body.token());
    }

    private static long user(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }
}
