package com.laylatrip.assistant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import java.util.*;

@org.springframework.context.annotation.Profile("!production")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="app.demo.enabled", havingValue="true")
@RestController
@RequestMapping("/api/v1/assistant")
public class AssistantController {
    private final GuidedDemoService guide;
    private final String aiServiceUrl;
    private final String aiServiceToken;
    private final RestClient http = RestClient.create();
    public AssistantController(GuidedDemoService guide,
            @Value("${app.ai.service-url:}") String aiServiceUrl,
            @Value("${app.ai.service-token:}") String aiServiceToken) {
        this.guide = guide;
        this.aiServiceUrl = aiServiceUrl;
        this.aiServiceToken = aiServiceToken;
    }
    public record ChatRequest(@NotBlank @Size(max = 1000) String message, GuidedDemoService.Context context) {}

    @PostMapping("/chat")
    public GuidedDemoService.GuidedResponse chat(@Valid @RequestBody ChatRequest request) {
        // The Spring Boot planner owns the structured itinerary, pricing, budget guardrails
        // and checkout eligibility. A configured LLM can help phrase the response, but
        // it cannot edit a verified quote or confirm a booking/payment.
        var calculated = guide.guide(request.message(), request.context());
        if (aiServiceUrl == null || aiServiceUrl.isBlank()) return calculated;
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("message", request.message());
            payload.put("context", calculated.context());
            payload.put("quote", calculated.plan());
            Map<?, ?> response = http.post().uri(aiServiceUrl.replaceAll("/$", "") + "/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-AI-Service-Token", aiServiceToken)
                    .body(payload).retrieve().body(Map.class);
            Object reply = response == null ? null : response.get("reply");
            if (!(reply instanceof String text) || text.isBlank()) return calculated;
            return new GuidedDemoService.GuidedResponse("LLM_ASSISTED_DEMO_CATALOG", text,
                    calculated.offers(), calculated.plan(), calculated.context(),
                    calculated.alternatives(), calculated.nextPrompts());
        } catch (Exception ex) {
            return new GuidedDemoService.GuidedResponse("AI_SERVICE_UNAVAILABLE_FALLBACK",
                    calculated.reply(), calculated.offers(), calculated.plan(), calculated.context(),
                    calculated.alternatives(), calculated.nextPrompts());
        }
    }
}
