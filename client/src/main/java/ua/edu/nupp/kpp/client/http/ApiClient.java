
package ua.edu.nupp.kpp.client.http;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class ApiClient {

    private static final String BASE_URL =
            "http://localhost:8080/courier-delivery/api";

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    public <T> T get(String endpoint, Class<T> type)
            throws IOException, InterruptedException {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + endpoint))
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();

        return send(request, type);
    }

    public <T> T post(String endpoint, Object data, Class<T> type)
            throws IOException, InterruptedException {

        String json = mapper.writeValueAsString(data);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(
                        json, StandardCharsets.UTF_8))
                .build();

        return send(request, type);
    }

    private <T> T send(HttpRequest request, Class<T> type)
            throws IOException, InterruptedException {

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );

        if (response.statusCode() < 200 || response.statusCode() >= 300) {

            String message = response.body();

            try {
                String serverMessage = mapper
                        .readTree(response.body())
                        .path("message")
                        .asText();

                if (!serverMessage.isBlank()) {
                    message = serverMessage;
                }

            } catch (Exception ignored) {
            }

            throw new IOException(
                    "HTTP " + response.statusCode() + ": " + message
            );
        }

        return mapper.readValue(response.body(), type);
    }
}