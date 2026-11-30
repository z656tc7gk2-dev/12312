package com.kristally.entity;

import com.kristally.KristallyMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

import java.util.EnumMap;
import java.util.Map;

public final class ModEntities {
    public static final Map<CrystalKind, EntityType<CrystalEntity>> TYPES = new EnumMap<>(CrystalKind.class);
    public static final Map<CrystalKind, EntityType<CrystalBoxEntity>> BOXES = new EnumMap<>(CrystalKind.class);

    private ModEntities() {
    }

    public static void register() {
        for (CrystalKind kind : CrystalKind.values()) {
            EntityType<CrystalEntity> type = EntityType.Builder
                    .<CrystalEntity>create((entityType, world) -> new CrystalEntity(entityType, world, kind), SpawnGroup.CREATURE)
                    .dimensions(kind.width(), kind.height())
                    .maxTrackingRange(10)
                    .build(KristallyMod.MOD_ID + ":" + kind.id);
            Registry.register(Registries.ENTITY_TYPE, KristallyMod.id(kind.id), type);
            FabricDefaultAttributeRegistry.register(type, CrystalEntity.createAttributes(kind));
            TYPES.put(kind, type);

            String boxId = kind.id + "_box";
            EntityType<CrystalBoxEntity> box = EntityType.Builder
                    .<CrystalBoxEntity>create((entityType, world) -> new CrystalBoxEntity(entityType, world, kind), SpawnGroup.MISC)
                    .dimensions(kind.big ? 1.3f : 0.8f, kind.big ? 1.1f : 0.7f)
                    .maxTrackingRange(10)
                    .build(KristallyMod.MOD_ID + ":" + boxId);
            Registry.register(Registries.ENTITY_TYPE, KristallyMod.id(boxId), box);
            FabricDefaultAttributeRegistry.register(box, CrystalBoxEntity.createAttributes());
            BOXES.put(kind, box);
        }
    }
}
