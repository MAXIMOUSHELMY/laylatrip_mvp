package LaylaTrip.config;

import org.springframework.http.client.JdkClientHttpRequestFactory;

import java.net.http.HttpClient;
import java.time.Duration;

public final class SupplierTransport {
    private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NEVER).build();

    private SupplierTransport() {}

    public static JdkClientHttpRequestFactory factory(int timeoutMs) {
        var factory=new JdkClientHttpRequestFactory(HTTP);
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        return factory;
    }
}
