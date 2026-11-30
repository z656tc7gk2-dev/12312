package com.kristally;

import com.kristally.entity.CrystalEntity;
import com.kristally.entity.ModEntities;
import com.kristally.network.CrystalActionPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KristallyMod implements ModInitializer {
    public static final String MOD_ID = "kristally";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModEntities.register();
        ModItems.register();

        // Пакет «кристалл сделал действие после разговора с ИИ»
        PayloadTypeRegistry.playC2S().register(CrystalActionPayload.ID, CrystalActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CrystalActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                Entity entity = player.getWorld().getEntityById(payload.entityId());
                if (entity instanceof CrystalEntity crystal && crystal.isAlive()
                        && crystal.squaredDistanceTo(player) < 32 * 32) {
                    crystal.performAiAction(player, payload.action());
                }
            });
        });

        LOGGER.info("Кристальные друзья загружены!");
    }
}
