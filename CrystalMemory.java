package com.kristally.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kristally.KristallyMod;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Память кристалла: разговор и важные факты об игроке.
 * Сохраняется в .minecraft/config/kristally/memory/<id кристалла>.json,
 * поэтому кристалл помнит тебя и после перезахода в игру.
 */
public final class CrystalMemory {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Map<UUID, CrystalMemory> CACHE = new HashMap<>();
    private static final int MAX_LINES = 60;
    private static final int MAX_FACTS = 40;

    public record Line(boolean fromPlayer, String text) {
    }

    private final UUID id;
    public final List<Line> lines = new ArrayList<>();
    public final List<String> facts = new ArrayList<>();

    private CrystalMemory(UUID id) {
        this.id = id;
    }

    private static Path file(UUID id) {
        return ClientConfig.dir().resolve("kristally").resolve("memory").resolve(id + ".json");
    }

    public static synchronized CrystalMemory get(UUID id) {
        return CACHE.computeIfAbsent(id, key -> {
            CrystalMemory m = new CrystalMemory(key);
            Path p = file(key);
            try {
                if (Files.exists(p)) {
                    JsonObject o = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                    if (o.has("facts")) {
                        for (JsonElement e : o.getAsJsonArray("facts")) {
                            m.facts.add(e.getAsString());
                        }
                    }
                    if (o.has("lines")) {
                        for (JsonElement e : o.getAsJsonArray("lines")) {
                            JsonObject l = e.getAsJsonObject();
                            m.lines.add(new Line(l.get("player").getAsBoolean(), l.get("text").getAsString()));
                        }
                    }
                }
            } catch (Exception e) {
                KristallyMod.LOGGER.warn("Не удалось прочитать память кристалла", e);
            }
            return m;
        });
    }

    public synchronized void addLine(boolean fromPlayer, String text) {
        lines.add(new Line(fromPlayer, text));
        while (lines.size() > MAX_LINES) {
            lines.remove(0);
        }
    }

    public synchronized void addFact(String fact) {
        String f = fact.trim();
        if (f.isEmpty() || facts.contains(f)) {
            return;
        }
        facts.add(f);
        while (facts.size() > MAX_FACTS) {
            facts.remove(0);
        }
    }

    public synchronized void clear() {
        lines.clear();
        facts.clear();
        save();
    }

    public synchronized void save() {
        JsonObject o = new JsonObject();
        JsonArray f = new JsonArray();
        for (String s : facts) {
            f.add(s);
        }
        JsonArray l = new JsonArray();
        for (Line line : lines) {
            JsonObject j = new JsonObject();
            j.addProperty("player", line.fromPlayer());
            j.addProperty("text", line.text());
            l.add(j);
        }
        o.add("facts", f);
        o.add("lines", l);
        try {
            Path p = file(id);
            Files.createDirectories(p.getParent());
            Files.writeString(p, GSON.toJson(o), StandardCharsets.UTF_8);
        } catch (Exception e) {
            KristallyMod.LOGGER.warn("Не удалось сохранить память кристалла", e);
        }
    }
}
