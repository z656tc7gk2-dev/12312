package com.kristally.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/**
 * Доступ кристаллов к интернету: Minecraft Wiki (ru) и Википедия.
 * Ключи не нужны.
 */
public final class WebLookup {
    private static final String UA = "KristallyMod/2.0 (Minecraft mod; educational)";
    private static final int MAX_CHARS = 1800;

    private WebLookup() {
    }

    /** Ищет на русской Minecraft Wiki. */
    public static CompletableFuture<String> minecraftWiki(String query) {
        return lookup("https://ru.minecraft.wiki/api.php", query, "Minecraft Wiki");
    }

    /** Ищет в русской Википедии (для вопросов не про Minecraft). */
    public static CompletableFuture<String> wikipedia(String query) {
        return lookup("https://ru.wikipedia.org/w/api.php", query, "Википедия");
    }

    private static CompletableFuture<String> lookup(String api, String query, String sourceName) {
        String searchUrl = api + "?action=query&list=search&format=json&srlimit=3&srsearch="
                + URLEncoder.encode(query, StandardCharsets.UTF_8);
        return get(searchUrl).thenCompose(body -> {
            JsonArray results = JsonParser.parseString(body).getAsJsonObject()
                    .getAsJsonObject("query").getAsJsonArray("search");
            if (results == null || results.isEmpty()) {
                return CompletableFuture.completedFuture(sourceName + ": ничего не найдено по запросу «" + query + "».");
            }
            StringBuilder sb = new StringBuilder(sourceName).append(", найдено:\n");
            for (JsonElement el : results) {
                JsonObject r = el.getAsJsonObject();
                sb.append("- ").append(r.get("title").getAsString()).append(": ")
                        .append(stripHtml(r.get("snippet").getAsString())).append('\n');
            }
            String topTitle = results.get(0).getAsJsonObject().get("title").getAsString();
            String pageUrl = api + "?action=parse&format=json&prop=wikitext&section=0&redirects=1&page="
                    + URLEncoder.encode(topTitle, StandardCharsets.UTF_8);
            return get(pageUrl).handle((page, err) -> {
                if (err == null) {
                    try {
                        String wikitext = JsonParser.parseString(page).getAsJsonObject()
                                .getAsJsonObject("parse").getAsJsonObject("wikitext").get("*").getAsString();
                        sb.append("\nСтатья «").append(topTitle).append("»:\n").append(cleanWikitext(wikitext));
                    } catch (Exception ignored) {
                        // хватит и кратких результатов
                    }
                }
                String text = sb.toString();
                return text.length() > MAX_CHARS ? text.substring(0, MAX_CHARS) + "…" : text;
            });
        }).exceptionally(e -> sourceName + " сейчас недоступна.");
    }

    private static CompletableFuture<String> get(String url) {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", UA)
                .GET().build();
        return AiClient.HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenApply(resp -> {
                    if (resp.statusCode() != 200) {
                        throw new IllegalStateException("HTTP " + resp.statusCode());
                    }
                    return resp.body();
                });
    }

    private static String stripHtml(String s) {
        return s.replaceAll("<[^>]+>", "").replace("&quot;", "\"").replace("&amp;", "&");
    }

    /** Грубо убирает разметку вики, оставляя текст. */
    private static String cleanWikitext(String w) {
        String s = w;
        // убираем вложенные шаблоны {{...}}
        for (int i = 0; i < 6; i++) {
            s = s.replaceAll("\\{\\{[^{}]*}}", "");
        }
        s = s.replaceAll("(?s)<ref[^>]*/>", "")
                .replaceAll("(?s)<ref[^>]*>.*?</ref>", "")
                .replaceAll("<[^>]+>", "")
                .replaceAll("\\[\\[(?:Файл|Изображение|File|Категория|Category):[^\\]]*]]", "")
                .replaceAll("\\[\\[[^\\]|]*\\|([^\\]]*)]]", "$1")
                .replaceAll("\\[\\[([^\\]]*)]]", "$1")
                .replaceAll("'{2,}", "")
                .replaceAll("(?m)^\\s*[|!{].*$", "")
                .replaceAll("\\n{2,}", "\n")
                .trim();
        return s;
    }
}
