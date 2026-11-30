package com.kristally.client;

import com.google.gson.JsonObject;
import com.kristally.entity.CrystalEntity;
import com.kristally.network.CrystalActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Логика разговора: ИИ, интернет-поиск, память, действия и голос.
 * Работает, даже если окно разговора закрыли.
 */
public final class ChatController {
    private static final Pattern ACTION = Pattern.compile(
            "\\[\\s*(СВЕТ|ЛЕЧЕНИЕ|СКОРОСТЬ|ЗАЩИТА|ЕДА|ПАКОСТЬ|АТАКА)\\s*]",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern REMEMBER = Pattern.compile(
            "\\[\\s*ЗАПОМНИ\\s*:([^\\]]*)]", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern LOOKUP = Pattern.compile(
            "\\[\\s*(ВИКИ|ПОИСК)\\s*:([^\\]]*)]", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private static final Set<UUID> WAITING = new HashSet<>();
    private static final Set<UUID> SEARCHING = new HashSet<>();

    private ChatController() {
    }

    public static boolean isWaiting(CrystalEntity crystal) {
        return WAITING.contains(crystal.getUuid());
    }

    public static boolean isSearching(CrystalEntity crystal) {
        return SEARCHING.contains(crystal.getUuid());
    }

    public static void send(CrystalEntity crystal, String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || isWaiting(crystal)) {
            return;
        }
        CrystalMemory memory = CrystalMemory.get(crystal.getUuid());
        memory.addLine(true, text);
        memory.save();
        WAITING.add(crystal.getUuid());

        List<JsonObject> messages = new ArrayList<>();
        messages.add(message("system", Personas.systemPrompt(crystal, mc.player, memory)));
        List<CrystalMemory.Line> lines = memory.lines;
        int from = Math.max(0, lines.size() - 20);
        for (CrystalMemory.Line line : new ArrayList<>(lines.subList(from, lines.size()))) {
            messages.add(message(line.fromPlayer() ? "user" : "assistant", line.text()));
        }
        ask(crystal, memory, messages, 0);
    }

    private static void ask(CrystalEntity crystal, CrystalMemory memory, List<JsonObject> messages, int round) {
        MinecraftClient mc = MinecraftClient.getInstance();
        AiClient.chat(messages).whenComplete((reply, error) -> mc.execute(() -> {
            if (error != null) {
                finish(crystal, memory, "(" + AiClient.friendly(error) + ")", false);
                return;
            }
            Matcher lookup = LOOKUP.matcher(reply);
            if (round == 0 && ClientConfig.internet && lookup.find()) {
                String source = lookup.group(1).toUpperCase(Locale.ROOT);
                String query = lookup.group(2).trim();
                SEARCHING.add(crystal.getUuid());
                var search = source.equals("ВИКИ") ? WebLookup.minecraftWiki(query) : WebLookup.wikipedia(query);
                search.whenComplete((found, err) -> mc.execute(() -> {
                    SEARCHING.remove(crystal.getUuid());
                    List<JsonObject> next = new ArrayList<>(messages);
                    next.add(message("assistant", reply));
                    next.add(message("user", "Вот что нашлось в интернете:\n"
                            + (found != null ? found : "ничего не нашлось")
                            + "\n\nТеперь коротко ответь игроку на его последний вопрос своими словами. "
                            + "Метки [ВИКИ] и [ПОИСК] больше не используй."));
                    ask(crystal, memory, next, 1);
                }));
                return;
            }
            handleReply(crystal, memory, reply);
        }));
    }

    private static void handleReply(CrystalEntity crystal, CrystalMemory memory, String reply) {
        Matcher remember = REMEMBER.matcher(reply);
        while (remember.find()) {
            memory.addFact(remember.group(1));
        }
        String action = null;
        Matcher m = ACTION.matcher(reply);
        if (m.find()) {
            action = m.group(1).toUpperCase(Locale.ROOT);
        }
        String clean = reply;
        clean = REMEMBER.matcher(clean).replaceAll("");
        clean = LOOKUP.matcher(clean).replaceAll("");
        clean = ACTION.matcher(clean).replaceAll("");
        clean = clean.replaceAll("\\s{2,}", " ").trim();
        if (clean.isEmpty()) {
            clean = "...";
        }

        finish(crystal, memory, clean, true);

        if (action != null && crystal.isAlive() && ClientPlayNetworking.canSend(CrystalActionPayload.ID)) {
            ClientPlayNetworking.send(new CrystalActionPayload(crystal.getId(), action));
        }
    }

    private static void finish(CrystalEntity crystal, CrystalMemory memory, String text, boolean spoken) {
        WAITING.remove(crystal.getUuid());
        memory.addLine(false, text);
        memory.save();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            int color = crystal.getKind().color;
            mc.player.sendMessage(Text.literal("<" + crystal.getKind().displayName + "> ")
                    .styled(s -> s.withColor(color))
                    .append(Text.literal(text).formatted(Formatting.WHITE)), false);
        }
        if (spoken) {
            Voice.speak(crystal.getKind(), text);
        }
    }

    private static JsonObject message(String role, String content) {
        JsonObject o = new JsonObject();
        o.addProperty("role", role);
        o.addProperty("content", content);
        return o;
    }
}
