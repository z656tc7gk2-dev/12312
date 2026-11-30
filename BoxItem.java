package com.kristally;

import com.kristally.entity.CrystalBoxEntity;
import com.kristally.entity.CrystalKind;
import com.kristally.entity.ModEntities;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

/**
 * Коробка с кристаллом: ставишь на блок — она открывается.
 */
public class BoxItem extends Item {
    private final CrystalKind kind;

    public BoxItem(CrystalKind kind, Settings settings) {
        super(settings);
        this.kind = kind;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (!(context.getWorld() instanceof ServerWorld world)) {
            return ActionResult.SUCCESS;
        }
        CrystalBoxEntity box = ModEntities.BOXES.get(kind).create(world);
        if (box == null) {
            return ActionResult.FAIL;
        }
        BlockPos pos = context.getBlockPos().offset(context.getSide());
        PlayerEntity player = context.getPlayer();
        float yaw = player != null ? player.getYaw() + 180f : 0f;
        box.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
        box.setBodyYaw(yaw);
        box.setHeadYaw(yaw);
        world.spawnEntity(box);

        if (player == null || !player.getAbilities().creativeMode) {
            context.getStack().decrement(1);
        }
        return ActionResult.CONSUME;
    }
}
