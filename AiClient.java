package com.kristally.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Запрос к ИИ в фоне, чтобы игра не зависала.
 * Если основная модель не ответила — пробует запасную.
 */
public final class AiClient {
    static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private AiClient() {
    }

    public static CompletableFuture<String> chat(List<JsonObject> messages) {
        return chatWith(ClientConfig.model, messages).handle((reply, error) -> {
            if (error == null) {
                return CompletableFuture.completedFuture(reply);
            }
            boolean keyProblem = error.getCause() instanceof AiException ae && ae.status == 401;
            String fallback = ClientConfig.fallbackModel;
            if (keyProblem || fallback == null || fallback.isBlank() || fallback.equals(ClientConfig.model)) {
                return CompletableFuture.<String>failedFuture(error);
            }
            return chatWith(fallback, messages);
        }).thenCompose(f -> f);
    }

    private static CompletableFuture<String> chatWith(String model, List<JsonObject> messages) {
        JsonObject body = new JsonObject();
        body.addProperty("model", model);
        body.addProperty("temperature", 0.9);
        if (model.startsWith("openai/gpt-oss")) {
            // Думающая модель: немного рассуждает, потом отвечает
            body.addProperty("reasoning_effort", "low");
            body.addProperty("max_tokens", 1500);
        } else {
            body.addProperty("max_tokens", 500);
        }
        JsonArray arr = new JsonArray();
        for (JsonObject m : messages) {
            arr.add(m);
        }
        body.add("messages", arr);

        HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(ClientConfig.apiUrl.trim()))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8));
        if (!ClientConfig.apiKey.isBlank()) {
            req.header("Authorization", "Bearer " + ClientConfig.apiKey.trim());
        }

        return HTTP.sendAsync(req.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenApply(resp -> {
                    if (resp.statusCode() != 200) {
                        throw new AiException(resp.statusCode());
                    }
                    JsonObject o = JsonParser.parseString(resp.body()).getAsJsonObject();
                    JsonObject message = o.getAsJsonArray("choices").get(0).getAsJsonObject().getAsJsonObject("message");
                    JsonElement content = message.get("content");
                    String text = content == null || content.isJsonNull() ? "" : content.getAsString().trim();
                    if (text.isEmpty()) {
                        throw new AiException(-1);
                    }
                    return text;
                });
    }

    private static String describeStatus(int code) {
        return switch (code) {
            case -1 -> "ИИ промолчал. Попробуй ещё раз.";
            case 401 -> "Ключ не подходит. Нажми «Ключ» вверху и вставь правильный.";
            case 403 -> "Доступ запрещён (код 403). Сервис ИИ может быть недоступен в твоём регионе — см. инструкцию.";
            case 404 -> "Адрес или модель ИИ не найдены (код 404). Проверь config/kristally.json.";
            case 429 -> "Слишком много сообщений. Подожди минутку.";
            default -> "Сервис ИИ ответил ошибкой (код " + code + ").";
        };
    }

    /** Понятный текст ошибки для игрока. */
    public static String friendly(Throwable t) {
        while (t.getCause() != null && !(t instanceof AiException)) {
            t = t.getCause();
        }
        if (t instanceof AiException) return t.getMessage();
        if (t instanceof HttpTimeoutException) return "ИИ слишком долго думал. Попробуй ещё раз.";
        if (t instanceof ConnectException) return "Нет связи с ИИ. Проверь интернет.";
        return "Не получилось связаться с ИИ: " + t.getClass().getSimpleName();
    }

    public static class AiException extends RuntimeException {
        public final int status;

        public AiException(int status) {
            super(describeStatus(status));
            this.status = status;
        }
    }
}
