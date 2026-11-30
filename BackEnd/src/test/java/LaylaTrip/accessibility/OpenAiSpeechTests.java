package LaylaTrip.accessibility;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OpenAiSpeechTests {
    @Test
    void usesLanguageAndBoundedAudioContract() {
        var builder=RestClient.builder().baseUrl("https://speech.example.test/v1/audio");
        var server=MockRestServiceServer.bindTo(builder).build();
        var provider=new OpenAiSpeech(builder.build(),JsonMapper.shared(),"transcribe-test","speak-test","alloy");
        server.expect(requestTo("https://speech.example.test/v1/audio/transcriptions"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.MULTIPART_FORM_DATA))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"language\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("recording.wav")))
                .andRespond(withSuccess("{\"text\":\"مرحبا\"}",MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://speech.example.test/v1/audio/speech"))
                .andExpect(content().json("""
                        {"model":"speak-test","voice":"alloy","input":"مرحبا","response_format":"wav",
                         "instructions":"Speak naturally in the requested language: ar-EG"}
                        """))
                .andRespond(withSuccess(wav(),MediaType.parseMediaType("audio/wav")));
        assertEquals("مرحبا",provider.transcribe(wav(),"ar-EG"));
        assertArrayEquals(wav(),provider.synthesize("مرحبا","ar-EG"));
        server.verify();
    }

    @Test
    void rejectsMalformedWavAndOversizedUpstreamBody() {
        assertTrue(WaveAudio.valid(wav(),150_000));
        byte[] corrupt=wav();
        corrupt[40]=100;
        assertFalse(WaveAudio.valid(corrupt,150_000));
        assertFalse(WaveAudio.valid(wav(),45));
        var builder=RestClient.builder().baseUrl("https://speech.example.test");
        var server=MockRestServiceServer.bindTo(builder).build();
        var provider=new OpenAiSpeech(builder.build(),JsonMapper.shared(),"transcribe-test","speak-test","alloy");
        server.expect(requestTo("https://speech.example.test/speech"))
                .andRespond(withSuccess(new byte[WaveAudio.RESPONSE_MAX+1],MediaType.APPLICATION_OCTET_STREAM));
        assertThrows(IllegalStateException.class,()->provider.synthesize("Test","en"));
        server.verify();
    }

    private static byte[] wav() {
        return ByteBuffer.allocate(46).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(0x46464952).putInt(38).putInt(0x45564157).putInt(0x20746d66).putInt(16)
                .putShort((short)1).putShort((short)1).putInt(24000).putInt(48000).putShort((short)2)
                .putShort((short)16).putInt(0x61746164).putInt(2).putShort((short)0).array();
    }
}
