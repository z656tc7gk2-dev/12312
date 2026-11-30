package com.kristally.client;

import com.kristally.KristallyMod;
import com.kristally.entity.CrystalBoxEntity;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.util.math.MathHelper;

/**
 * Подарочная коробка с крышкой на петле и бантиком.
 */
public class BoxModel extends SinglePartEntityModel<CrystalBoxEntity> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(KristallyMod.id("crystal_box"), "main");

    private final ModelPart root;
    private final ModelPart base;
    private final ModelPart lid;

    public BoxModel(ModelPart root) {
        this.root = root;
        this.base = root.getChild("base");
        this.lid = base.getChild("lid");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        ModelPartData base = root.addChild("base",
                ModelPartBuilder.create().uv(0, 0).cuboid(-6, -10, -6, 12, 10, 12),
                ModelTransform.pivot(0, 24, 0));
        ModelPartData lid = base.addChild("lid",
                ModelPartBuilder.create().uv(0, 22).cuboid(-6.5f, -3, -13, 13, 3, 13),
                ModelTransform.pivot(0, -10, 6.5f));
        lid.addChild("bow", ModelPartBuilder.create()
                        .uv(0, 40).cuboid(-1, -2, -1, 2, 2, 2)
                        .uv(10, 40).cuboid(-4, -2.5f, -0.5f, 3, 2, 1)
                        .uv(20, 40).cuboid(1, -2.5f, -0.5f, 3, 2, 1),
                ModelTransform.pivot(0, -3, -6.5f));
        return TexturedModelData.of(data, 64, 64);
    }

    @Override
    public ModelPart getPart() {
        return root;
    }

    @Override
    public void setAngles(CrystalBoxEntity entity, float limbAngle, float limbDistance, float t, float headYaw, float headPitch) {
        base.yaw = 0;
        base.roll = 0;
        base.pitch = 0;
        lid.pitch = 0;
        lid.pivotY = -10;

        if (t < CrystalBoxEntity.OPEN_START) {
            // Трясётся всё сильнее — внутри кто-то есть!
            float power = t / CrystalBoxEntity.OPEN_START;
            base.roll = MathHelper.sin(t * 1.7f) * 0.07f * power;
            base.pitch = MathHelper.cos(t * 1.3f) * 0.04f * power;
            // Крышка подпрыгивает
            lid.pivotY = -10 - Math.max(0, MathHelper.sin(t * 0.9f)) * 1.2f * power;
        } else {
            float open = Math.min(1f, (t - CrystalBoxEntity.OPEN_START) / (CrystalBoxEntity.OPEN_END - CrystalBoxEntity.OPEN_START));
            float eased = 1 - (1 - open) * (1 - open);
            lid.pitch = -1.95f * eased;
        }
    }
}
