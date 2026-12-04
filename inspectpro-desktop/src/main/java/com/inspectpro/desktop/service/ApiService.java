package com.inspectpro.desktop.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import javafx.application.Platform;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/** Client REST natif : exécution en arrière-plan, callbacks sur le thread JavaFX. */
public final class ApiService {
    public static final String SERVER_URL = "http://localhost:8081";
    public static final String BASE_URL = SERVER_URL + "/api";

    private static final ApiService INSTANCE = new ApiService();

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private ApiService() {}

    public static ApiService getInstance() { return INSTANCE; }

    public ObjectMapper getMapper() { return mapper; }

    /** Login : renvoie le token JWT. */
    public void login(String email, String password, Consumer<String> onSuccess, Consumer<Throwable> onError) {
        run(() -> {
            String body = mapper.writeValueAsString(Map.of("email", email, "password", password));
            String json = send("POST", "/auth/login", body, false);
            JsonNode node = mapper.readTree(json);
            for (String key : new String[]{"token", "accessToken", "access_token", "jwt"}) {
                if (node.hasNonNull(key)) return node.get(key).asText();
            }
            if (node.hasNonNull("data") && node.get("data").hasNonNull("token")) {
                return node.get("data").get("token").asText();
            }
            throw new IllegalStateException("Token absent de la réponse du serveur");
        }, onSuccess, onError);
    }

    public <T> void get(String path, TypeReference<T> type, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        run(() -> mapper.readValue(send("GET", path, null, true), type), onSuccess, onError);
    }

    public <T> void post(String path, Object payload, Class<T> type, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        run(() -> {
            String json = send("POST", path, mapper.writeValueAsString(payload), true);
            if (json == null || json.isBlank() || type == Void.class) return null;
            return mapper.readValue(json, type);
        }, onSuccess, onError);
    }

    /** Télécharge le constat PDF d'une inspection dans un fichier temporaire. */
    public CompletableFuture<Path> downloadInspectionPdf(Long inspectionId) {
        return CompletableFuture.supplyAsync(() -> {
            String path = "/inspections/" + inspectionId + "/pdf";
            try {
                HttpRequest.Builder builder = HttpRequest.newBuilder()
                        .uri(URI.create(BASE_URL + path))
                        .timeout(Duration.ofSeconds(30))
                        .header("Accept", "application/pdf")
                        .GET();
                if (SessionManager.isLoggedIn()) {
                    builder.header("Authorization", "Bearer " + SessionManager.getToken());
                }
                HttpResponse<byte[]> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
                int code = response.statusCode();
                if (code >= 400 || code < 200) {
                    String resp = response.body() == null ? "" : new String(response.body(), StandardCharsets.UTF_8);
                    throw new RuntimeException("Erreur HTTP " + code + " (GET " + path + ")"
                            + (resp.isBlank() ? "" : " : " + resp));
                }
                Path tempFile = Files.createTempFile("constat_" + inspectionId + "_", ".pdf");
                Files.write(tempFile, response.body());
                return tempFile;
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    private <T> void run(ThrowingSupplier<T> task, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        CompletableFuture.supplyAsync(() -> {
            try {
                return task.get();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }).whenComplete((result, error) -> Platform.runLater(() -> {
            if (error != null) {
                Throwable cause = error.getCause() != null ? error.getCause() : error;
                if (onError != null) onError.accept(cause);
            } else if (onSuccess != null) {
                onSuccess.accept(result);
            }
        }));
    }

    private String send(String method, String path, String body, boolean auth) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json");
        if (body != null) {
            builder.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }
        if (auth && SessionManager.isLoggedIn()) {
            builder.header("Authorization", "Bearer " + SessionManager.getToken());
        }
        HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        int code = response.statusCode();
        if (code >= 400 || code < 200) {
            String resp = response.body();
            throw new RuntimeException("Erreur HTTP " + code + " (" + method + " " + path + ")"
                    + (resp == null || resp.isBlank() ? "" : " : " + resp));
        }
        return response.body();
    }

    /** Transforme une URL relative (photo/signature) en URL absolue vers le serveur. */
    public static String absoluteUrl(String url) {
        if (url == null || url.isBlank()) return null;
        if (url.startsWith("http://") || url.startsWith("https://")) return url;
        return SERVER_URL + (url.startsWith("/") ? "" : "/") + url;
    }

    @FunctionalInterface
    private interface ThrowingSupplier<T> {
        T get() throws Exception;
    }
}

