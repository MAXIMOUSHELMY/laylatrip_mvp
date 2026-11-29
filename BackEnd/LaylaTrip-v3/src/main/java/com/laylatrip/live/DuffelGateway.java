package com.laylatrip.live;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/** All supplier requests run server-side; Duffel access tokens never reach the browser. */
@Service
public class DuffelGateway {
    private static final String API = "https://api.duffel.com";
    private final ObjectMapper json;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(7)).followRedirects(HttpClient.Redirect.NEVER).build();
    private final String token;

    public DuffelGateway(ObjectMapper json, @Value("${app.providers.duffel.access-token:}") String token) {
        this.json = json;
        this.token = token == null ? "" : token.strip();
    }

    public boolean testMode() { return token.startsWith("duffel_test_"); }

    public boolean configured() { return !token.isBlank(); }

    public JsonNode post(String relativePath, Object body) {
        try { return exchange("POST", relativePath, json.writeValueAsString(body)); }
        catch (com.fasterxml.jackson.core.JsonProcessingException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid search input"); }
    }

    public JsonNode get(String relativePath) { return exchange("GET", relativePath, null); }
    public JsonNode postEmpty(String relativePath) { return exchange("POST", relativePath, null); }

    private JsonNode exchange(String method, String path, String data) {
        if (!configured()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Live travel search is not configured. Add DUFFEL_ACCESS_TOKEN on the server.");
        // Paths are never supplied by the client; individual IDs are validated by LiveSearchController.
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(API + path))
                    .timeout(Duration.ofSeconds(28))
                    .header("Authorization", "Bearer " + token)
                    .header("Duffel-Version", "v2")
                    .header("Accept", "application/json");
            if ("POST".equals(method)) b.header("Content-Type", "application/json");
            HttpRequest r = "GET".equals(method) ? b.GET().build()
                    : b.POST(data == null ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(data)).build();
            HttpResponse<String> resp = http.send(r, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) return json.readTree(resp.body());
            // Do not echo upstream error bodies containing user data to the client.
            HttpStatus status = resp.statusCode() == 429 ? HttpStatus.TOO_MANY_REQUESTS
                    : (resp.statusCode() == 400 || resp.statusCode() == 422) ? HttpStatus.BAD_REQUEST
                    : resp.statusCode() == 401 || resp.statusCode() == 403 ? HttpStatus.SERVICE_UNAVAILABLE
                    : HttpStatus.BAD_GATEWAY;
            throw new ResponseStatusException(status,
                    "Travel supplier could not complete this request (HTTP " + resp.statusCode() + ").");
        } catch (ResponseStatusException e) { throw e; }
        catch (java.net.http.HttpTimeoutException e) {
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Travel supplier timed out. Please try again.");
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Travel supplier unavailable.");
        }
    }
}
