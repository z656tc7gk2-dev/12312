package com.kristally.network;

import com.kristally.KristallyMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/**
 * Клиент сообщает серверу: «ИИ кристалла решил сделать действие».
 */
public record CrystalActionPayload(int entityId, String action) implements CustomPayload {
    public static final CustomPayload.Id<CrystalActionPayload> ID = new CustomPayload.Id<>(KristallyMod.id("action"));
    public static final PacketCodec<RegistryByteBuf, CrystalActionPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, CrystalActionPayload::entityId,
            PacketCodecs.STRING, CrystalActionPayload::action,
            CrystalActionPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
