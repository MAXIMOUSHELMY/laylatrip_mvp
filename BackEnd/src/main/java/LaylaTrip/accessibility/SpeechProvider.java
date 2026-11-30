package LaylaTrip.accessibility;

public interface SpeechProvider {
    String transcribe(byte[] wav,String language);
    byte[] synthesize(String text,String language);
}
