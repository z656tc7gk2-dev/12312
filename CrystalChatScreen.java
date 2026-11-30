package com.kristally.client;

import com.kristally.entity.CrystalEntity;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Окно разговора с кристаллом (открывается на H).
 */
public class CrystalChatScreen extends Screen {
    private final CrystalEntity crystal;
    private final CrystalMemory memory;
    private TextFieldWidget input;
    private boolean keyMode;
    private int scroll;

    public CrystalChatScreen(CrystalEntity crystal) {
        super(Text.literal("Разговор с кристаллом"));
        this.crystal = crystal;
        this.memory = CrystalMemory.get(crystal.getUuid());
        this.keyMode = ClientConfig.needsKey();
    }

    private int boxWidth() {
        return Math.min(380, this.width - 40);
    }

    @Override
    protected void init() {
        int w = boxWidth();
        int x = (this.width - w) / 2;
        int y = this.height - 36;

        input = new TextFieldWidget(this.textRenderer, x, y, w - 90, 20, Text.literal("Сообщение"));
        input.setMaxLength(keyMode ? 300 : 256);
        input.setPlaceholder(Text.literal(keyMode ? "Вставь ключ сюда (Ctrl+V)" : "Напиши что-нибудь...").formatted(Formatting.DARK_GRAY));
        this.addDrawableChild(input);

        this.addDrawableChild(ButtonWidget.builder(Text.literal(keyMode ? "Сохранить" : "Отправить"), b -> submit())
                .dimensions(x + w - 85, y, 85, 20).build());

        // Кнопки сверху справа
        this.addDrawableChild(ButtonWidget.builder(Text.literal(keyMode ? "Назад" : "Ключ"), b -> {
            keyMode = !keyMode;
            this.clearAndInit();
        }).dimensions(this.width - 56, 6, 50, 18).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal(ClientConfig.voice ? "Голос: вкл" : "Голос: выкл"), b -> {
            ClientConfig.voice = !ClientConfig.voice;
            ClientConfig.save();
            if (!ClientConfig.voice) {
                Voice.stop();
            }
            this.clearAndInit();
        }).dimensions(this.width - 140, 6, 80, 18).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Забыть всё"), b -> {
            memory.clear();
            scroll = 0;
        }).dimensions(6, 6, 74, 18).build());

        this.setInitialFocus(input);
    }

    private void submit() {
        String text = input.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        if (keyMode) {
            ClientConfig.apiKey = text;
            ClientConfig.save();
            keyMode = false;
            this.clearAndInit();
            return;
        }
        if (ChatController.isWaiting(crystal)) {
            return;
        }
        if (ClientConfig.needsKey()) {
            keyMode = true;
            this.clearAndInit();
            return;
        }
        input.setText("");
        scroll = 0;
        ChatController.send(crystal, text);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        int w = boxWidth();
        int x = (this.width - w) / 2;
        int color = 0xFF000000 | crystal.getKind().color;
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal(crystal.getKind().displayName), this.width / 2, 12, color);

        int top = 30;
        int bottom = this.height - 46;
        ctx.fill(x - 6, top - 4, x + w + 6, bottom + 4, 0x99000000);

        List<OrderedText> lines = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();

        if (keyMode) {
            String[] help = {
                    "Чтобы кристаллы могли разговаривать, нужен бесплатный ключ ИИ.",
                    "",
                    "1. Попроси взрослого помочь и зайди на сайт console.groq.com",
                    "2. Войди в аккаунт, открой «API Keys» и нажми «Create API Key».",
                    "3. Скопируй ключ (он начинается с gsk_).",
                    "4. Вставь его в поле внизу (Ctrl+V) и нажми «Сохранить».",
                    "",
                    "Ключ сохранится в файле .minecraft/config/kristally.json",
                    "Там же можно поменять сервис ИИ (api_url) и модель (model)."
            };
            for (String s : help) {
                addWrapped(lines, colors, s, 0xFFE0E0E0, w);
            }
        } else {
            List<CrystalMemory.Line> history = new ArrayList<>(memory.lines);
            if (history.isEmpty()) {
                addWrapped(lines, colors, "Скажи что-нибудь " + crystal.getKind().displayName + "!", 0xFFAAAAAA, w);
                if (!memory.facts.isEmpty()) {
                    addWrapped(lines, colors, "(" + crystal.getKind().displayName + " помнит о тебе "
                            + memory.facts.size() + " фактов)", 0xFF888888, w);
                }
            }
            for (CrystalMemory.Line line : history) {
                String prefix = line.fromPlayer() ? "Ты: " : crystal.getKind().displayName + ": ";
                addWrapped(lines, colors, prefix + line.text(), line.fromPlayer() ? 0xFFFFFFFF : color, w);
                lines.add(OrderedText.EMPTY);
                colors.add(0);
            }
            if (ChatController.isWaiting(crystal)) {
                String dots = ".".repeat(1 + (int) ((System.currentTimeMillis() / 400) % 3));
                String what = ChatController.isSearching(crystal) ? " ищет в интернете" : " думает";
                addWrapped(lines, colors, crystal.getKind().displayName + what + dots, 0xFFAAAAAA, w);
            }
        }

        int lineHeight = 10;
        int maxLines = Math.max(1, (bottom - top) / lineHeight);
        int maxScroll = Math.max(0, lines.size() - maxLines);
        scroll = Math.min(scroll, maxScroll);
        int start = keyMode ? 0 : Math.max(0, lines.size() - maxLines - scroll);
        int end = Math.min(lines.size(), start + maxLines);
        int y = top;
        for (int i = start; i < end; i++) {
            ctx.drawTextWithShadow(this.textRenderer, lines.get(i), x, y, colors.get(i));
            y += lineHeight;
        }
    }

    private void addWrapped(List<OrderedText> lines, List<Integer> colors, String text, int color, int width) {
        for (OrderedText ot : this.textRenderer.wrapLines(StringVisitable.plain(text), width)) {
            lines.add(ot);
            colors.add(color);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll = Math.max(0, scroll + (int) Math.signum(verticalAmount) * 2);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            submit();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
