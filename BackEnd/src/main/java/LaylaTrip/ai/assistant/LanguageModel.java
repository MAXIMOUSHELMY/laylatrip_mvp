package LaylaTrip.ai.assistant;

import tools.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;

public interface LanguageModel {
    record Reply(List<JsonNode> output, int inputTokens, int outputTokens) {}

    String source();
    void requireAvailable();
    Reply generate(List<Object> input, String instructions, List<Map<String,Object>> tools, int maxOutput);
}
