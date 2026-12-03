
package com.dbu.maintenance.presentation.shared;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;

public class ApiClient {

    private final HttpClient client;
    private final String baseUrl;
    private final String authorization;

    public ApiClient(String baseUrl, String username, String password) {
        this.client = HttpClient.newHttpClient();
        this.baseUrl = baseUrl.replaceAll("/+$", "");

        String credentials = username + ":" + password;
        this.authorization = "Basic " +
                Base64.getEncoder().encodeToString(
                        credentials.getBytes(StandardCharsets.UTF_8)
                );
    }

    public CompletableFuture<String> get(String path) {
        return send("GET", path, null);
    }

    public CompletableFuture<String> post(String path, String jsonBody) {
        return send("POST", path, jsonBody);
    }

    public CompletableFuture<String> put(String path, String jsonBody) {
        return send("PUT", path, jsonBody);
    }

    private CompletableFuture<String> send(
            String method,
            String path,
            String body
    ) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .header("Authorization", authorization)
                    .header("Content-Type", "application/json");

            if ("GET".equalsIgnoreCase(method)) {
                builder.GET();
            } else {
                builder.method(
                        method,
                        HttpRequest.BodyPublishers.ofString(
                                body == null ? "{}" : body
                        )
                );
            }

            return client.sendAsync(
                    builder.build(),
                    HttpResponse.BodyHandlers.ofString()
            ).thenApply(response -> {
                int status = response.statusCode();

                if (status >= 400) {
                    throw new RuntimeException(
                            "API error (" + status + "): " + response.body()
                    );
                }

                return response.body();
            });

        } catch (Exception exception) {
            return CompletableFuture.failedFuture(exception);
        }
    }
}
