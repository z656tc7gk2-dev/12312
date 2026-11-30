package com.kristally.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

/**
 * Подарочная коробка: стоит, трясётся, открывается — и из неё вылетает кристалл.
 */
public class CrystalBoxEntity extends MobEntity {
    public static final int OPEN_START = 40;
    public static final int OPEN_END = 55;
    public static final int RELEASE = 62;

    private final CrystalKind kind;

    public CrystalBoxEntity(EntityType<? extends MobEntity> type, World world, CrystalKind kind) {
        super(type, world);
        this.kind = kind;
        this.setInvulnerable(true);
        this.setPersistent();
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 10);
    }

    public CrystalKind getKind() {
        return kind;
    }

    @Override
    public void tick() {
        super.tick();
        // Коробка всегда смотрит туда, куда её поставили
        this.setBodyYaw(this.getYaw());
        this.setHeadYaw(this.getYaw());

        World world = this.getWorld();
        if (world.isClient) {
            if (this.age > OPEN_START && this.age < RELEASE) {
                for (int i = 0; i < (kind.big ? 4 : 2); i++) {
                    world.addParticle(new DustParticleEffect(kind.colorVec(), 1.0f),
                            this.getX() + (this.random.nextDouble() - 0.5) * this.getWidth(),
                            this.getY() + this.getHeight(),
                            this.getZ() + (this.random.nextDouble() - 0.5) * this.getWidth(),
                            0, 0.15, 0);
                }
            }
            return;
        }

        if (this.age == 10 || this.age == 22 || this.age == 32) {
            this.playSound(SoundEvents.BLOCK_WOOD_HIT, 1.0f, 0.8f + this.random.nextFloat() * 0.4f);
        }
        if (this.age == OPEN_START) {
            this.playSound(SoundEvents.BLOCK_CHEST_OPEN, 1.0f, 1.2f);
        }
        if (this.age >= RELEASE) {
            release();
        }
    }

    private void release() {
        World world = this.getWorld();
        CrystalEntity crystal = ModEntities.TYPES.get(kind).create(world);
        if (crystal != null) {
            crystal.refreshPositionAndAngles(this.getX(), this.getY() + this.getHeight() * 0.6, this.getZ(), this.getYaw(), 0);
            world.spawnEntity(crystal);
        }
        if (world instanceof ServerWorld sw) {
            sw.spawnParticles(kind.isEvil() ? ParticleTypes.LARGE_SMOKE : ParticleTypes.END_ROD,
                    this.getX(), this.getY() + this.getHeight(), this.getZ(), 30, 0.4, 0.4, 0.4, 0.08);
            sw.spawnParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.3, this.getZ(), 15, 0.4, 0.2, 0.4, 0.02);
        }
        this.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 2.0f, kind.isEvil() ? 0.5f : 1.3f);
        this.playSound(kind.isEvil() ? SoundEvents.ENTITY_VEX_CHARGE : SoundEvents.ENTITY_PLAYER_LEVELUP, 0.8f, 1.2f);
        this.discard();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource damageSource) {
        return true;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }
}
