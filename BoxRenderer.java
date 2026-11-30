package com.kristally.client;

import com.kristally.KristallyMod;
import com.kristally.entity.CrystalBoxEntity;
import com.kristally.entity.CrystalKind;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class BoxRenderer extends MobEntityRenderer<CrystalBoxEntity, BoxModel> {
    private final Identifier texture;
    private final float scale;

    public BoxRenderer(EntityRendererFactory.Context ctx, CrystalKind kind) {
        super(ctx, new BoxModel(ctx.getPart(BoxModel.LAYER)), kind.big ? 0.8f : 0.5f);
        this.texture = KristallyMod.id("textures/entity/" + kind.baseId() + "_box.png");
        this.scale = kind.big ? 1.6f : 1.0f;
    }

    @Override
    public Identifier getTexture(CrystalBoxEntity entity) {
        return texture;
    }

    @Override
    protected void scale(CrystalBoxEntity entity, MatrixStack matrices, float amount) {
        matrices.scale(scale, scale, scale);
    }

    @Override
    protected boolean hasLabel(CrystalBoxEntity entity) {
        return false;
    }
}
