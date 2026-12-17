package LaylaTrip.ai.assistant;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@ConditionalOnProperty(name="app.ai.provider", havingValue="gemini")
final class GeminiResponses implements LanguageModel {
    private static final URI ENDPOINT = URI.create(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.1-flash-lite:generateContent");
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    private final ObjectMapper json;
    private final String key;

    GeminiResponses(ObjectMapper json, @Value("${app.ai.gemini-key:}") String key) {
        this.json = json;
        this.key = key.strip();
    }

    public String source() { return "GEMINI"; }

    public void requireAvailable() {
        if (key.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Gemini unavailable");
    }

    // One JSON decision per round. AskLayla retains validation, execution and auditing.
    String body(List<Object> input, String instructions, List<Map<String,Object>> tools, int maxOutput) {
        String policy = instructions + """
                
                The input is a JSON transcript. Answer the latest user, respecting any function_call_output.
                Use the requested final JSON with text, language, missing and extracted when done.
                If a tool is needed, instead return only {"tool":"name","arguments":{...}}.
                Use exactly one listed tool per round. Never repeat a completed call. On tool failure explain
                unavailability. When the list is empty only a final answer is allowed. Use ISO dates,
                lowercase economy, premium_economy, business or first, and empty arrays for no children.
                Available definitions:
                """ + json.writeValueAsString(tools);
        var config = Map.of("responseMimeType","application/json","maxOutputTokens",maxOutput,
                "thinkingConfig",Map.of("thinkingLevel","minimal"));
        return json.writeValueAsString(Map.of(
                "systemInstruction",Map.of("parts",List.of(Map.of("text",policy))),
                "contents",List.of(Map.of("role","user","parts",List.of(Map.of("text",json.writeValueAsString(input))))),
                "generationConfig",config));
    }

    public Reply generate(List<Object> input, String instructions, List<Map<String,Object>> tools, int maxOutput) {
        requireAvailable();
        try {
            var request = HttpRequest.newBuilder(ENDPOINT).timeout(Duration.ofSeconds(25))
                    .header("Content-Type","application/json").header("x-goog-api-key",key)
                    .POST(HttpRequest.BodyPublishers.ofString(body(input,instructions,tools,maxOutput))).build();
            var response = client.send(request,HttpResponse.BodyHandlers.ofInputStream());
            try (var stream = response.body()) {
                if (response.statusCode()==429) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Gemini quota reached");
                if (response.statusCode()!=200) throw unavailable();
                byte[] bytes = stream.readNBytes(65537);
                if (bytes.length>65536) throw unavailable();
                return parse(new String(bytes,StandardCharsets.UTF_8),tools);
            }
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (Exception ex) {
            throw unavailable();
        }
    }

    Reply parse(String body, List<Map<String,Object>> tools) {
        var root = json.readTree(body);
        var candidate = root.path("candidates").path(0);
        if (!"STOP".equals(candidate.path("finishReason").asText())) throw unavailable();
        StringBuilder output = new StringBuilder();
        for (var part : candidate.path("content").path("parts")) {
            if (!part.path("thought").asBoolean(false)) output.append(part.path("text").asText(""));
        }
        var decision = json.readTree(output.toString());
        if (decision==null || !decision.isObject()) throw unavailable();
        JsonNode item;
        if (decision.has("tool")) {
            String name = decision.path("tool").asText();
            var args = decision.path("arguments");
            if (!args.isObject() || !TravelTools.ALLOWED.contains(name)
                    || tools.stream().noneMatch(t -> name.equals(t.get("name")))) throw unavailable();
            item = json.valueToTree(Map.of("type","function_call","name",name,
                    "call_id",UUID.randomUUID().toString(),"arguments",json.writeValueAsString(args)));
        } else {
            if (!decision.path("text").isTextual()) throw unavailable();
            item = json.valueToTree(Map.of("type","message","content",
                    List.of(Map.of("type","output_text","text",output.toString()))));
        }
        var usage = root.path("usageMetadata");
        int prompt = usage.path("promptTokenCount").asInt(-1);
        int total = usage.path("totalTokenCount").asInt(-1);
        if (prompt<0 || total<prompt) throw unavailable();
        return new Reply(List.of(item),prompt,total-prompt);
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Gemini answer unavailable");
    }
}
