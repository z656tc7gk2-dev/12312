package com.kristally.client;

import com.kristally.KristallyMod;
import com.kristally.entity.CrystalEntity;
import com.kristally.entity.CrystalKind;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class CrystalRenderer extends MobEntityRenderer<CrystalEntity, CrystalModel> {
    private final Identifier texture;
    private final float scale;

    public CrystalRenderer(EntityRendererFactory.Context ctx, CrystalKind kind) {
        super(ctx, new CrystalModel(ctx.getPart(CrystalModel.LAYER)), kind.big ? 0.9f : 0.35f);
        this.texture = KristallyMod.id("textures/entity/" + kind.baseId() + ".png");
        this.scale = kind.scale();
        this.addFeature(new GlowFeature(this, KristallyMod.id("textures/entity/" + kind.baseId() + "_glow.png")));
    }

    @Override
    public Identifier getTexture(CrystalEntity entity) {
        return texture;
    }

    @Override
    protected void scale(CrystalEntity entity, MatrixStack matrices, float amount) {
        matrices.scale(scale, scale, scale);
    }

    /** Светящиеся глаза, осколки и блёстки (видны даже в темноте). */
    private static class GlowFeature extends FeatureRenderer<CrystalEntity, CrystalModel> {
        private final RenderLayer layer;

        GlowFeature(FeatureRendererContext<CrystalEntity, CrystalModel> context, Identifier glowTexture) {
            super(context);
            this.layer = RenderLayer.getEyes(glowTexture);
        }

        @Override
        public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CrystalEntity entity,
                           float limbAngle, float limbDistance, float tickDelta, float animationProgress,
                           float headYaw, float headPitch) {
            VertexConsumer vc = vertexConsumers.getBuffer(layer);
            this.getContextModel().render(matrices, vc, 0xF00000, OverlayTexture.DEFAULT_UV, -1);
        }
    }
}
