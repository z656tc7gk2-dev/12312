package com.kristally.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kristally.KristallyMod;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Настройки ИИ и голоса. Файл: .minecraft/config/kristally.json
 * Подходит любой сервис с OpenAI-совместимым API (Groq, OpenRouter, Ollama...).
 */
public final class ClientConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static String apiKey = "";
    public static String apiUrl = "https://api.groq.com/openai/v1/chat/completions";
    /** Самая умная бесплатная модель на Groq. */
    public static String model = "openai/gpt-oss-120b";
    /** Запасная модель, если основная не ответила. */
    public static String fallbackModel = "llama-3.3-70b-versatile";
    /** Кристаллы говорят вслух. */
    public static boolean voice = true;
    /** Кристаллы ищут информацию на Minecraft Wiki и в Википедии. */
    public static boolean internet = true;

    private ClientConfig() {
    }

    public static Path dir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    private static Path path() {
        return dir().resolve("kristally.json");
    }

    /** Ключ не нужен только для локального ИИ (например, Ollama). */
    public static boolean needsKey() {
        boolean local = apiUrl.contains("localhost") || apiUrl.contains("127.0.0.1");
        return !local && apiKey.isBlank();
    }

    public static void load() {
        Path p = path();
        try {
            if (Files.exists(p)) {
                JsonObject o = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                if (o.has("api_key")) apiKey = o.get("api_key").getAsString();
                if (o.has("api_url")) apiUrl = o.get("api_url").getAsString();
                if (o.has("model")) model = o.get("model").getAsString();
                if (o.has("fallback_model")) fallbackModel = o.get("fallback_model").getAsString();
                if (o.has("voice")) voice = o.get("voice").getAsBoolean();
                if (o.has("internet")) internet = o.get("internet").getAsBoolean();
                // Старое значение по умолчанию из версии 1.0 — обновляем на более умную модель
                if ("llama-3.3-70b-versatile".equals(model) && apiUrl.contains("groq.com")) {
                    model = "openai/gpt-oss-120b";
                }
            }
            save();
        } catch (Exception e) {
            KristallyMod.LOGGER.warn("Не удалось прочитать kristally.json", e);
        }
    }

    public static void save() {
        JsonObject o = new JsonObject();
        o.addProperty("api_key", apiKey);
        o.addProperty("api_url", apiUrl);
        o.addProperty("model", model);
        o.addProperty("fallback_model", fallbackModel);
        o.addProperty("voice", voice);
        o.addProperty("internet", internet);
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), GSON.toJson(o), StandardCharsets.UTF_8);
        } catch (Exception e) {
            KristallyMod.LOGGER.warn("Не удалось сохранить kristally.json", e);
        }
    }
}
