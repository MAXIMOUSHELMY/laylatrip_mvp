package LaylaTrip.ai.assistant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;

@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="app.ai.provider", havingValue="openai", matchIfMissing=true)
class OpenAiResponses implements LanguageModel {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    private final ObjectMapper json;
    private final String key;
    private final String model;

    OpenAiResponses(ObjectMapper json,@Value("${app.ai.openai-key:}") String key,
                    @Value("${app.ai.model:}") String model) {
        this.json=json;this.key=key;this.model=model;
    }

    public String source() { return "OPENAI"; }

    public void requireAvailable() {
        if (key.isBlank() || model.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Ask Layla is not configured");
    }

    public Reply generate(List<Object> input,String instructions,List<Map<String,Object>> tools,int maxOutput) {
        requireAvailable();
        try {
            var body = Map.of("model",model,"store",false,"instructions",instructions,"input",input,
                    "tools",tools,"max_output_tokens",maxOutput,"parallel_tool_calls",false,
                    "include",List.of("reasoning.encrypted_content"),
                    "text",Map.of("format",Map.of("type","json_schema","name","layla_turn","strict",true,
                            "schema",Map.of("type","object","additionalProperties",false,
                                    "properties",Map.of("text",Map.of("type","string"),"language",Map.of("type","string"),
                                            "missing",Map.of("type","array","items",Map.of("type","string")),
                                            "extracted",extractionSchema()),
                                    "required",List.of("text","language","missing","extracted")))));
            var request=HttpRequest.newBuilder(URI.create("https://api.openai.com/v1/responses"))
                    .timeout(Duration.ofSeconds(25)).header("Authorization","Bearer "+key)
                    .header("Content-Type","application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
            var result=http.send(request,HttpResponse.BodyHandlers.ofString());
            if (result.statusCode()!=200 || result.body().length()>160000) throw failed();
            JsonNode reply=json.readTree(result.body());
            if (!"completed".equals(reply.path("status").asText()) || !reply.path("output").isArray()
                    || !reply.path("usage").path("input_tokens").isIntegralNumber()
                    || !reply.path("usage").path("output_tokens").isIntegralNumber()) throw failed();
            List<JsonNode> output=new ArrayList<>();
            reply.path("output").forEach(output::add);
            return new Reply(List.copyOf(output),reply.path("usage").path("input_tokens").asInt(),
                    reply.path("usage").path("output_tokens").asInt());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw failed();
        } catch (java.io.IOException | RuntimeException ex) {
            throw failed();
        }
    }

    private static Map<String,Object> extractionSchema() {
        var text=Map.of("type",List.of("string","null"));
        var fields=Map.of("destination",text,"departureDate",text,"returnDate",text,"currency",text,
                "adults",Map.of("type",List.of("integer","null")),"budget",Map.of("type",List.of("number","null")));
        return Map.of("type","object","additionalProperties",false,"properties",fields,
                "required",fields.keySet().stream().sorted().toList());
    }

    private static ResponseStatusException failed() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY,"AI provider response unavailable");
    }
}
