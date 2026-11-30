package LaylaTrip.accessibility;

import LaylaTrip.config.SupplierTransport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.util.Locale;
import java.util.Map;

@Component
@org.springframework.context.annotation.Profile("!test")
@ConditionalOnProperty(name="app.speech.enabled", havingValue="true")
class OpenAiSpeech implements SpeechProvider {
    private final RestClient client;
    private final ObjectMapper json;
    private final String transcriptionModel;
    private final String speechModel;
    private final String voice;

    @org.springframework.beans.factory.annotation.Autowired
    OpenAiSpeech(ObjectMapper json,
            @Value("${app.speech.key:}") String key,
            @Value("${app.speech.transcription-model:gpt-4o-mini-transcribe}") String transcriptionModel,
            @Value("${app.speech.synthesis-model:gpt-4o-mini-tts}") String speechModel,
            @Value("${app.speech.voice:alloy}") String voice) {
        this(configure(key),json,transcriptionModel,speechModel,voice);
    }

    private static RestClient configure(String key) {
        if (key.isBlank()) throw new IllegalStateException("Speech provider credentials are missing");
        return RestClient.builder().baseUrl("https://api.openai.com/v1/audio")
                .requestFactory(SupplierTransport.factory(30000))
                .defaultHeaders(headers -> headers.setBearerAuth(key)).build();
    }

    OpenAiSpeech(RestClient client,ObjectMapper json,String transcriptionModel,String speechModel,String voice) {
        this.client = client;
        this.json = json;
        this.transcriptionModel = transcriptionModel;
        this.speechModel = speechModel;
        this.voice = voice;
    }

    @Override
    public String transcribe(byte[] wav, String language) {
        var resource = new ByteArrayResource(wav) {
            @Override public String getFilename() { return "recording.wav"; }
        };
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("audio/wav"));
        var form = new LinkedMultiValueMap<String,Object>();
        form.add("file",new HttpEntity<>(resource,headers));
        form.add("model",transcriptionModel);
        form.add("response_format","json");
        String primary = Locale.forLanguageTag(language).getLanguage();
        if (primary.length()==2) form.add("language",primary);
        byte[] result = client.post().uri("/transcriptions").contentType(MediaType.MULTIPART_FORM_DATA)
                .body(form).exchange((request,response) -> bounded(response,32_768));
        var text = json.readTree(result).path("text");
        if (!text.isTextual()) throw new IllegalStateException("Invalid transcription response");
        return text.asText();
    }

    @Override
    public byte[] synthesize(String text, String language) {
        return client.post().uri("/speech").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("model",speechModel,"voice",voice,"input",text,"response_format","wav",
                        "instructions","Speak naturally in the requested language: "+language))
                .exchange((request,response) -> bounded(response,WaveAudio.RESPONSE_MAX));
    }

    private static byte[] bounded(org.springframework.http.client.ClientHttpResponse response, int limit)
            throws java.io.IOException {
        if (!response.getStatusCode().is2xxSuccessful()) throw new IllegalStateException("Speech provider request failed");
        byte[] bytes = response.getBody().readNBytes(limit+1);
        if (bytes.length>limit) throw new IllegalStateException("Speech response exceeds configured limit");
        return bytes;
    }
}
