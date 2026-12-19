package LaylaTrip.ai.assistant;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

class GeminiResponsesTests {
    private final ObjectMapper json = new ObjectMapper();
    private final GeminiResponses model = new GeminiResponses(json, "test-secret");
    private final List<Map<String,Object>> tools = List.of(Map.of("name","search_hotels"));

    private String result(Object decision) {
        var part = Map.of("text",json.writeValueAsString(decision));
        var candidate = Map.of("finishReason","STOP","content",Map.of("parts",List.of(part)));
        return json.writeValueAsString(Map.of("candidates", List.of(candidate),
                "usageMetadata", Map.of("promptTokenCount",21,"totalTokenCount",32)));
    }

    @Test void providerSelectionIsExclusive() {
        for (String provider : List.of("gemini","openai")) {
            try (var context = new org.springframework.context.annotation.AnnotationConfigApplicationContext()) {
                var props = new org.springframework.core.env.MapPropertySource("test",
                        Map.of("app.ai.provider",provider,"app.ai.gemini-key","test-secret"));
                context.getEnvironment().getPropertySources().addFirst(props);
                context.registerBean(ObjectMapper.class, () -> json);
                context.register(GeminiResponses.class,OpenAiResponses.class);
                context.refresh();
                assertEquals(provider.toUpperCase(java.util.Locale.ROOT),context.getBean(LanguageModel.class).source());
            }
        }
    }

    @Test void translatesSearchAndFinalAnswer() {
        var search = model.parse(result(Map.of("tool","search_hotels","arguments",Map.of("city","Cairo"))),tools);
        var call = search.output().getFirst();
        assertEquals("function_call",call.path("type").asText());
        assertEquals("Cairo",json.readTree(call.path("arguments").asText()).path("city").asText());
        var answer = model.parse(result(Map.of("text","اتفضل","language","ar","missing",List.of())),List.of());
        assertEquals(11,answer.outputTokens());
        assertTrue(answer.output().getFirst().path("content").path(0).path("text").asText().contains("اتفضل"));
    }

    @Test void rejectsUnlistedActionsAndCallsAfterLastRound() {
        for (String name : List.of("book","cancel","pay","search_flights"))
            assertThrows(ResponseStatusException.class,()->model.parse(result(Map.of("tool",name,"arguments",Map.of())),tools));
        assertThrows(ResponseStatusException.class,()->model.parse(
                result(Map.of("tool","search_hotels","arguments",Map.of())),List.of()));
        assertThrows(ResponseStatusException.class,()->model.parse("{}",tools));
    }

    @Test void missingKeyStopsLocallyAndKeyNeverEntersPayload() {
        assertThrows(ResponseStatusException.class,()->new GeminiResponses(json," ").requireAvailable());
        String request = model.body(List.of(Map.of("role","user","content","مرحبا")),"policy",tools,700);
        assertFalse(request.contains("test-secret"));
        assertTrue(request.contains("search_hotels"));
        assertTrue(request.contains("مرحبا"));
    }

    @Test void filtersContactDetailsBeforeModelInput() {
        assertFalse(AskLayla.filter("call +20 100 123 4567").contains("4567"));
        assertFalse(AskLayla.filter("٠١٠١٢٣٤٥٦٧٨").contains("١٢٣"));
        assertEquals("2027-01-15",AskLayla.filter("2027-01-15"));
    }

    @Test void freeCallsAreLimitedEvenWithoutPrices() {
        var db = new JdbcTemplate() {
            int calls;
            @Override public int update(String sql,Object... args) {
                if (sql.contains("INSERT INTO")) return ++calls<=2 ? 1 : 0;
                assertEquals(BigDecimal.ZERO,args[0]);
                return 1;
            }
        };
        var zero = BigDecimal.ZERO;
        var budget = new AiBudget(db,Clock.systemUTC(),"gemini",1,1,zero,zero,zero,zero);
        var reservation = budget.reserve(12,100,70);
        budget.record(12,reservation,new LanguageModel.Reply(List.of(),21,11));
        assertEquals(429,assertThrows(ResponseStatusException.class,()->budget.reserve(12,100,70)).getStatusCode().value());
        var paid = new AiBudget(db,Clock.systemUTC(),"openai",1,1,zero,zero,zero,zero);
        assertEquals(503,assertThrows(ResponseStatusException.class,()->paid.reserve(12,100,70)).getStatusCode().value());
    }
}
