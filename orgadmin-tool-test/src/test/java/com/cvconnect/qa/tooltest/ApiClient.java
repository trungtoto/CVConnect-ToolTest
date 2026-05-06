package com.cvconnect.qa.tooltest;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static com.cvconnect.qa.tooltest.Json.MAPPER;

final class ApiClient {
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();
    private String token;

    void login() {
        ApiResponse response = request(
                "POST",
                "/user/auth/login",
                MAPPER.createObjectNode()
                        .put("username", "orgadmin1")
                        .put("password", "123456"),
                200
        );
        token = response.body().path("data").path("token").asText(null);
        if (token == null || token.isBlank()) {
            throw new AssertionError("Login response did not include a token: " + response.rawBody());
        }
    }

    ApiResponse request(String method, String endpoint, JsonNode body, Integer expectedStatus) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(PathsConfig.BASE_URL + endpoint))
                    .timeout(Duration.ofSeconds(30));
            if (token != null) {
                builder.header("Authorization", "Bearer " + token);
            }
            if (!"GET".equalsIgnoreCase(method)) {
                builder.header("Content-Type", "application/json");
            }
            if ("GET".equalsIgnoreCase(method)) {
                builder.GET();
            } else {
                String payload = body == null ? "{}" : MAPPER.writeValueAsString(body);
                builder.method(method.toUpperCase(), HttpRequest.BodyPublishers.ofString(payload));
            }
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            JsonNode parsed = response.body() == null || response.body().isBlank()
                    ? MAPPER.nullNode()
                    : MAPPER.readTree(response.body());
            if (expectedStatus != null && response.statusCode() != expectedStatus) {
                throw new AssertionError(method + " " + endpoint + " expected HTTP "
                        + expectedStatus + " but got " + response.statusCode() + ": " + response.body());
            }
            return new ApiResponse(response.statusCode(), parsed, response.body());
        } catch (IOException exception) {
            throw new RuntimeException("API request failed: " + method + " " + endpoint, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("API request interrupted: " + method + " " + endpoint, exception);
        }
    }
}
