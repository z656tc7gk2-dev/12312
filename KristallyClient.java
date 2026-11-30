package com.kristally.client;

import com.kristally.entity.CrystalEntity;
import com.kristally.entity.CrystalKind;
import com.kristally.entity.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.Comparator;
import java.util.List;

public class KristallyClient implements ClientModInitializer {
    public static KeyBinding talkKey;

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(CrystalModel.LAYER, CrystalModel::getTexturedModelData);
        EntityModelLayerRegistry.registerModelLayer(BoxModel.LAYER, BoxModel::getTexturedModelData);
        for (CrystalKind kind : CrystalKind.values()) {
            EntityRendererRegistry.register(ModEntities.TYPES.get(kind), ctx -> new CrystalRenderer(ctx, kind));
            EntityRendererRegistry.register(ModEntities.BOXES.get(kind), ctx -> new BoxRenderer(ctx, kind));
        }

        ClientConfig.load();

        talkKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.kristally.talk", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "category.kristally"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (talkKey.wasPressed()) {
                openChat(client);
            }
        });
    }

    private static void openChat(MinecraftClient client) {
        if (client.player == null || client.world == null || client.currentScreen != null) {
            return;
        }
        List<CrystalEntity> near = client.world.getEntitiesByClass(CrystalEntity.class,
                client.player.getBoundingBox().expand(20), CrystalEntity::isAlive);
        CrystalEntity nearest = near.stream()
                .min(Comparator.comparingDouble(e -> e.squaredDistanceTo(client.player)))
                .orElse(null);
        if (nearest == null) {
            client.player.sendMessage(Text.literal("Рядом нет кристальных друзей. Призови их яйцом!")
                    .formatted(Formatting.GRAY), true);
            return;
        }
        client.setScreen(new CrystalChatScreen(nearest));
    }
}
