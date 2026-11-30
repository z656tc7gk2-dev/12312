package com.kristally.client;

import com.kristally.KristallyMod;
import com.kristally.entity.CrystalEntity;
import com.kristally.entity.CrystalKind;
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
 * Модель кристалла: двойной кристалл с лицом, шипами-остриями,
 * парящими «ручками»-самоцветами, шипами на спине,
 * пятью летающими осколками и аксессуаром у каждого персонажа.
 */
public class CrystalModel extends SinglePartEntityModel<CrystalEntity> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(KristallyMod.id("crystal"), "main");
    private static final float TAU = (float) (Math.PI * 2);
    private static final float DEG = (float) (Math.PI / 180);
    private static final int SHARDS = 5;
    private static final float BODY_Y = 14f;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart handLeft;
    private final ModelPart handRight;
    private final ModelPart bow;
    private final ModelPart hornLeft;
    private final ModelPart hornRight;
    private final ModelPart band;
    private final ModelPart crown;
    private final ModelPart[] shards = new ModelPart[SHARDS];

    public CrystalModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.handLeft = body.getChild("hand_left");
        this.handRight = body.getChild("hand_right");
        this.bow = body.getChild("bow");
        this.hornLeft = body.getChild("horn_left");
        this.hornRight = body.getChild("horn_right");
        this.band = body.getChild("band");
        this.crown = body.getChild("crown");
        for (int i = 0; i < SHARDS; i++) {
            shards[i] = root.getChild("shard" + i);
        }
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();

        ModelPartData body = root.addChild("body", ModelPartBuilder.create(), ModelTransform.pivot(0, BODY_Y, 0));
        // Сердцевина с лицом
        body.addChild("core", ModelPartBuilder.create().uv(0, 0).cuboid(-3, -3, -3, 6, 6, 6), ModelTransform.NONE);
        // Верх: ступени и острие
        body.addChild("top1", ModelPartBuilder.create().uv(0, 14).cuboid(-2, -5, -2, 4, 2, 4), ModelTransform.NONE);
        body.addChild("top2", ModelPartBuilder.create().uv(0, 22).cuboid(-1, -7, -1, 2, 2, 2), ModelTransform.NONE);
        body.addChild("tip_top", ModelPartBuilder.create().uv(40, 8).cuboid(-0.5f, -9, -0.5f, 1, 2, 1), ModelTransform.NONE);
        // Низ: ступени и острие
        body.addChild("bot1", ModelPartBuilder.create().uv(20, 14).cuboid(-2, 3, -2, 4, 2, 4), ModelTransform.NONE);
        body.addChild("bot2", ModelPartBuilder.create().uv(10, 22).cuboid(-1, 5, -1, 2, 2, 2), ModelTransform.NONE);
        body.addChild("tip_bottom", ModelPartBuilder.create().uv(40, 12).cuboid(-0.5f, 7, -0.5f, 1, 2, 1), ModelTransform.NONE);

        // Парящие «ручки» — самоцветы, повёрнутые ромбом
        body.addChild("hand_left", ModelPartBuilder.create().uv(40, 0).cuboid(-1.5f, -1.5f, -1.5f, 3, 3, 3),
                ModelTransform.of(-5.5f, 1, -0.5f, 0.6155f, 0.7854f, 0));
        body.addChild("hand_right", ModelPartBuilder.create().uv(40, 0).cuboid(-1.5f, -1.5f, -1.5f, 3, 3, 3),
                ModelTransform.of(5.5f, 1, -0.5f, 0.6155f, 0.7854f, 0));

        // Шипы на спине
        body.addChild("spike_left", ModelPartBuilder.create().uv(52, 0).cuboid(-0.5f, -4, -0.5f, 1, 4, 1),
                ModelTransform.of(-1.5f, -1, 3, -0.7f, 0, -0.35f));
        body.addChild("spike_right", ModelPartBuilder.create().uv(52, 0).cuboid(-0.5f, -4, -0.5f, 1, 4, 1),
                ModelTransform.of(1.5f, -1, 3, -0.7f, 0, 0.35f));

        // Бантик (Роза)
        body.addChild("bow", ModelPartBuilder.create()
                        .uv(16, 28).cuboid(-0.5f, -0.5f, -0.5f, 1, 1, 1)
                        .uv(0, 28).cuboid(-2.5f, -1, -0.5f, 2, 2, 1)
                        .uv(8, 28).cuboid(0.5f, -1, -0.5f, 2, 2, 1),
                ModelTransform.of(2.5f, -4.5f, -1.5f, 0, 0, 0.4f));
        // Рожки (Багрец)
        body.addChild("horn_left", ModelPartBuilder.create().uv(0, 34).cuboid(-0.5f, -3, -0.5f, 1, 3, 1),
                ModelTransform.of(-1.8f, -4.5f, 0, 0, 0, -0.45f));
        body.addChild("horn_right", ModelPartBuilder.create().uv(0, 34).cuboid(-0.5f, -3, -0.5f, 1, 3, 1),
                ModelTransform.of(1.8f, -4.5f, 0, 0, 0, 0.45f));
        // Повязка (Лазур)
        body.addChild("band", ModelPartBuilder.create().uv(0, 40).cuboid(-3.5f, -3.2f, -3.5f, 7, 1, 7), ModelTransform.NONE);
        // Корона-лучики (Лучик)
        body.addChild("crown", ModelPartBuilder.create().uv(0, 50)
                .cuboid(-2, -7, -2, 1, 2, 1)
                .cuboid(1, -7, -2, 1, 2, 1)
                .cuboid(-2, -7, 1, 1, 2, 1)
                .cuboid(1, -7, 1, 1, 2, 1), ModelTransform.NONE);

        // Летающие осколки
        for (int i = 0; i < SHARDS; i++) {
            root.addChild("shard" + i, ModelPartBuilder.create().uv(20, 22).cuboid(-1, -1, -1, 2, 2, 2),
                    ModelTransform.pivot(0, BODY_Y, 0));
        }
        return TexturedModelData.of(data, 64, 64);
    }

    @Override
    public ModelPart getPart() {
        return root;
    }

    @Override
    public void setAngles(CrystalEntity entity, float limbAngle, float limbDistance, float t, float headYaw, float headPitch) {
        CrystalKind kind = entity.getKind();
        boolean evil = kind.isEvil();

        float bob = MathHelper.sin(t * 0.1f);
        body.pivotX = 0;
        body.pivotZ = 0;
        body.pivotY = BODY_Y + bob * 1.0f;
        body.yaw = headYaw * DEG;
        body.pitch = headPitch * DEG * 0.5f;
        body.roll = MathHelper.sin(t * 0.07f) * 0.08f;
        if (evil) {
            // Злой немного дрожит
            body.pivotX = MathHelper.sin(t * 1.9f) * 0.25f;
            body.roll += MathHelper.sin(t * 0.9f) * 0.05f;
        }

        // Ручки покачиваются и крутятся
        handLeft.pivotY = 1 + MathHelper.sin(t * 0.15f) * 1.2f;
        handRight.pivotY = 1 + MathHelper.sin(t * 0.15f + 2.2f) * 1.2f;
        handLeft.yaw = 0.7854f + t * 0.05f;
        handRight.yaw = 0.7854f - t * 0.05f;
        if (evil) {
            // Злой «сжимает кулаки» — ручки ближе и ниже
            handLeft.pivotX = -4.8f;
            handRight.pivotX = 4.8f;
        } else {
            handLeft.pivotX = -5.5f;
            handRight.pivotX = 5.5f;
        }

        bow.visible = kind.role == CrystalKind.Role.HEAL;
        hornLeft.visible = evil;
        hornRight.visible = evil;
        band.visible = kind.role == CrystalKind.Role.GUARD;
        crown.visible = kind.role == CrystalKind.Role.LIGHT;

        float speed = evil ? 0.14f : 0.07f;
        for (int i = 0; i < SHARDS; i++) {
            float a = t * speed * (i % 2 == 0 ? 1 : -0.8f) + i * (TAU / SHARDS);
            float radius = i % 2 == 0 ? 7.5f : 9.5f;
            ModelPart s = shards[i];
            s.pivotX = MathHelper.cos(a) * radius;
            s.pivotZ = MathHelper.sin(a) * radius;
            s.pivotY = BODY_Y + MathHelper.sin(t * 0.12f + i * 1.7f) * 2.5f;
            s.yaw = t * 0.15f + i;
            s.pitch = t * 0.1f + i;
        }
    }
}
