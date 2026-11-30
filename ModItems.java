package com.kristally;

import com.kristally.entity.CrystalKind;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class ModItems {
    public static final List<Item> BOXES = new ArrayList<>();

    private ModItems() {
    }

    public static void register() {
        for (CrystalKind kind : CrystalKind.values()) {
            Item box = new BoxItem(kind, new Item.Settings().maxCount(16));
            Registry.register(Registries.ITEM, KristallyMod.id(kind.id + "_box"), box);
            BOXES.add(box);
        }

        ItemGroup group = FabricItemGroup.builder()
                .icon(() -> new ItemStack(BOXES.get(0)))
                .displayName(Text.literal("Кристальные друзья"))
                .entries((context, entries) -> {
                    for (Item box : BOXES) {
                        entries.add(box);
                    }
                })
                .build();
        Registry.register(Registries.ITEM_GROUP, KristallyMod.id("main"), group);
    }
}
