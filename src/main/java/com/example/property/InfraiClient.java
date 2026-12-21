package com.example.property;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class InfraiClient {
    public interface Transport { Response send(String method, String path, String body) throws Exception; }
    public record Response(int status, String body, String retryAfter) {}
    public static final class InfraiException extends Exception {
        public InfraiException(String message) { super(message); }
    }
    private final String baseUrl;
    private final String apiKey;
    private final Transport transport;

    public InfraiClient(LayeredConfig config) {
        this(config.baseUrl(), config.apiKey(), new HttpTransport(config));
    }
    public InfraiClient(String baseUrl, String apiKey, Transport transport) {
        this.baseUrl = baseUrl; this.apiKey = apiKey; this.transport = transport;
    }
    public String listSessions(String userId) throws Exception {
        return call("GET", "/auth/session/list_for_user/" + userId, "");
    }
    public void revokeSession(String sessionId) throws Exception {
        call("POST", "/auth/session/revoke/" + sessionId, "{\"session_id\":\"" + sessionId + "\"}");
    }
    public void revokeKey(String keyId) throws Exception {
        call("DELETE", "/account/keys/revoke/" + keyId, "");
    }
    private String call(String method, String path, String body) throws Exception {
        Response response = transport.send(method, path, body);
        String result = response.body();
        if (!result.contains("\"ok\":true")) throw new InfraiException(result);
        if (response.status() == 429) throw new InfraiException("retry budget exhausted");
        if (response.status() >= 500) throw new IOException("remote service response " + response.status());
        return result;
    }
    private static final class HttpTransport implements Transport {
        private final LayeredConfig config; private final HttpClient client = HttpClient.newHttpClient();
        HttpTransport(LayeredConfig config) { this.config = config; }
        public Response send(String method, String path, String body) throws Exception {
            for (int attempt = 0; attempt < 3; attempt++) {
                HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(config.baseUrl() + path))
                    .timeout(Duration.ofSeconds(20)).header("Authorization", "Bearer " + config.apiKey())
                    .header("Content-Type", "application/json");
                builder.method(method, body.isEmpty() ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
                HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 429 || attempt == 2) return new Response(response.statusCode(), response.body(), response.headers().firstValue("Retry-After").orElse(null));
                long wait = response.headers().firstValue("Retry-After").map(Long::parseLong).orElse(1L) * (1L << attempt);
                Thread.sleep(wait * 1000L);
            }
            throw new IOException("request did not complete");
        }
    }
}
