package com.kristally.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;

import java.util.Comparator;
import java.util.List;

/**
 * Летающий кристалл. Добрые летают вокруг игрока и помогают,
 * злой (Багрец) подкрадывается сзади и пакостит.
 */
public class CrystalEntity extends PathAwareEntity {
    private static final String[] EVIL_WHISPERS = {
            "Багрец: я у тебя за спиной...",
            "Багрец: хи-хи-хи...",
            "Багрец: не оборачивайся...",
            "Багрец: я всё вижу.",
            "Багрец: это было весело!"
    };

    private final CrystalKind kind;
    private int abilityTimer = 40;
    private int prankTimer = 300;
    private int aiActionCooldown;
    private final int idleSeed;

    public CrystalEntity(EntityType<? extends PathAwareEntity> type, World world, CrystalKind kind) {
        super(type, world);
        this.kind = kind;
        this.setNoGravity(true);
        this.experiencePoints = kind.isEvil() ? (kind.big ? 30 : 8) : 0;
        this.idleSeed = world.getRandom().nextInt(1000);
    }

    public static DefaultAttributeContainer.Builder createAttributes(CrystalKind kind) {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, kind.maxHealth())
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_FLYING_SPEED, 0.6)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, kind.damage());
    }

    public CrystalKind getKind() {
        return kind;
    }

    // ---------------------------------------------------------------- тик

    @Override
    public void tick() {
        super.tick();
        World world = this.getWorld();

        if (world.isClient) {
            if (this.random.nextFloat() < (kind.big ? 0.5f : 0.25f)) {
                double spread = this.getWidth() * 1.4;
                world.addParticle(new DustParticleEffect(kind.colorVec(), kind.big ? 1.2f : 0.7f),
                        this.getX() + (this.random.nextDouble() - 0.5) * spread,
                        this.getY() + this.random.nextDouble() * this.getHeight(),
                        this.getZ() + (this.random.nextDouble() - 0.5) * spread,
                        0, 0.02, 0);
            }
            return;
        }

        if (aiActionCooldown > 0) {
            aiActionCooldown--;
        }

        PlayerEntity player = world.getClosestPlayer(this.getX(), this.getY(), this.getZ(), 40, EntityPredicates.EXCEPT_SPECTATOR);
        if (player == null) {
            idleHover();
            return;
        }

        if (kind.isEvil()) {
            evilTick(player);
        } else {
            helperTick(player);
        }
        facePlayer(player);
    }

    private void idleHover() {
        double t = (this.age + idleSeed) * 0.05;
        Vec3d wobble = new Vec3d(Math.cos(t) * 0.01, Math.sin(t * 1.3) * 0.008, Math.sin(t) * 0.01);
        this.setVelocity(this.getVelocity().multiply(0.8).add(wobble));
    }

    private void moveTowards(Vec3d target, double maxSpeed) {
        Vec3d diff = target.subtract(this.getPos());
        double dist = diff.length();
        if (dist > 24) {
            this.requestTeleport(target.x, target.y, target.z);
            this.setVelocity(Vec3d.ZERO);
            return;
        }
        Vec3d wanted = dist < 0.05 ? Vec3d.ZERO : diff.multiply(Math.min(maxSpeed, dist * 0.2) / dist);
        this.setVelocity(this.getVelocity().multiply(0.7).add(wanted.multiply(0.3)));
    }

    private void facePlayer(PlayerEntity player) {
        double dx = player.getX() - this.getX();
        double dz = player.getZ() - this.getZ();
        double dy = player.getEyeY() - this.getEyeY();
        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90f;
        float pitch = (float) (-(MathHelper.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * (180.0 / Math.PI)));
        this.setYaw(yaw);
        this.setBodyYaw(yaw);
        this.setHeadYaw(yaw);
        this.setPitch(MathHelper.clamp(pitch, -40f, 40f));
    }

    // ------------------------------------------------------- добрые кристаллы

    private void helperTick(PlayerEntity player) {
        double radius = kind.big ? 4.0 : 1.7;
        double angle = this.age * 0.025 + kind.role.ordinal() * (Math.PI / 2);
        Vec3d target = player.getPos().add(Math.cos(angle) * radius, kind.big ? 1.2 : 1.9, Math.sin(angle) * radius);
        moveTowards(target, 0.5);

        if (abilityTimer > 0) {
            abilityTimer--;
        } else {
            useAbility(player);
        }
    }

    private void useAbility(PlayerEntity player) {
        World world = this.getWorld();
        switch (kind.role) {
            case LIGHT -> {
                abilityTimer = kind.big ? 40 : 60;
                boolean did = false;
                if (world.getLightLevel(player.getBlockPos()) < 7) {
                    effect(player, StatusEffects.NIGHT_VISION, kind.big ? 600 : 400, 0);
                    did = true;
                }
                if (player.getHealth() < player.getMaxHealth() * 0.5f) {
                    effect(player, StatusEffects.REGENERATION, 100, kind.big ? 1 : 0);
                    did = true;
                }
                if (kind.big) {
                    effect(player, StatusEffects.HASTE, 200, 0);
                }
                if (did) {
                    particlesAround(player, ParticleTypes.WAX_ON, 10);
                }
            }
            case GUARD -> {
                abilityTimer = kind.big ? 12 : 25;
                LivingEntity threat = findThreat(player, kind.big ? 14 : 10);
                if (threat != null) {
                    zap(threat, kind.damage());
                }
            }
            case HEAL -> {
                abilityTimer = kind.big ? 40 : 80;
                boolean did = false;
                if (player.getHealth() < player.getMaxHealth()) {
                    player.heal(kind.big ? 4f : 2f);
                    did = true;
                }
                if (player.getHungerManager().getFoodLevel() < 18) {
                    effect(player, StatusEffects.SATURATION, 2, 0);
                    did = true;
                }
                if (kind.big && player.getAbsorptionAmount() <= 0 && this.random.nextInt(4) == 0) {
                    effect(player, StatusEffects.ABSORPTION, 600, 0);
                    did = true;
                }
                if (did) {
                    particlesAround(player, ParticleTypes.HEART, 4);
                }
            }
            default -> abilityTimer = 100;
        }
    }

    private LivingEntity findThreat(PlayerEntity player, double range) {
        List<LivingEntity> list = this.getWorld().getEntitiesByClass(LivingEntity.class,
                player.getBoundingBox().expand(range),
                e -> e.isAlive() && e != this
                        && (e instanceof Monster || (e instanceof CrystalEntity c && c.kind.isEvil())));
        return list.stream()
                .min(Comparator.comparingDouble(e -> e.squaredDistanceTo(this)))
                .orElse(null);
    }

    private void zap(LivingEntity target, float damage) {
        target.damage(this.getDamageSources().mobAttack(this), damage);
        if (this.getWorld() instanceof ServerWorld sw) {
            Vec3d from = this.getPos().add(0, this.getHeight() / 2, 0);
            Vec3d to = target.getPos().add(0, target.getHeight() / 2, 0);
            int steps = 14;
            for (int i = 0; i <= steps; i++) {
                Vec3d p = from.lerp(to, i / (double) steps);
                sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.0);
            }
        }
        this.playSound(SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, 1.0f, 1.6f);
    }

    // --------------------------------------------------------- злой Багрец

    private void evilTick(PlayerEntity player) {
        // Держится у игрока за спиной
        Vec3d look = player.getRotationVec(1.0f);
        Vec3d flat = new Vec3d(look.x, 0, look.z).normalize();
        double back = kind.big ? 4.0 : 2.2;
        Vec3d target = player.getPos().subtract(flat.multiply(back)).add(0, kind.big ? 1.0 : 1.6, 0);
        moveTowards(target, 0.5);

        if (prankTimer > 0) {
            prankTimer--;
        } else {
            prankTimer = (kind.big ? 140 : 220) + this.random.nextInt(200);
            doPrank(player);
        }
    }

    private boolean canHarm(PlayerEntity player) {
        return !player.getAbilities().creativeMode && this.getWorld().getDifficulty() != Difficulty.PEACEFUL;
    }

    private void doPrank(PlayerEntity player) {
        int options;
        if (player.getAbilities().creativeMode) {
            options = 1;
        } else if (this.getWorld().getDifficulty() == Difficulty.PEACEFUL) {
            options = 2;
        } else {
            options = 5;
        }
        switch (this.random.nextInt(options)) {
            case 0 -> teleportBehind(player);
            case 1 -> tossItem(player);
            case 2 -> bite(player);
            case 3 -> {
                effect(player, StatusEffects.BLINDNESS, 80, 0);
                effect(player, StatusEffects.DARKNESS, 120, 0);
            }
            default -> {
                effect(player, StatusEffects.HUNGER, 200, kind.big ? 1 : 0);
                effect(player, StatusEffects.SLOWNESS, 100, 0);
            }
        }
        particlesAround(this, ParticleTypes.LARGE_SMOKE, 8);
        this.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.5f, 0.4f);
        player.sendMessage(Text.literal(EVIL_WHISPERS[this.random.nextInt(EVIL_WHISPERS.length)]).formatted(Formatting.DARK_RED), true);
    }

    private void teleportBehind(PlayerEntity player) {
        Vec3d look = player.getRotationVec(1.0f);
        Vec3d flat = new Vec3d(look.x, 0, look.z).normalize();
        Vec3d pos = player.getPos().subtract(flat.multiply(1.6)).add(0, 1.2, 0);
        this.requestTeleport(pos.x, pos.y, pos.z);
        this.playSound(SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.6f);
    }

    private void tossItem(PlayerEntity player) {
        ItemStack hand = player.getMainHandStack();
        if (hand.isEmpty()) {
            teleportBehind(player);
            return;
        }
        ItemStack one = hand.split(1);
        ItemEntity item = new ItemEntity(this.getWorld(), player.getX(), player.getEyeY() - 0.3, player.getZ(), one);
        item.setVelocity((this.random.nextDouble() - 0.5) * 0.8, 0.4, (this.random.nextDouble() - 0.5) * 0.8);
        item.setPickupDelay(40);
        this.getWorld().spawnEntity(item);
        this.playSound(SoundEvents.ENTITY_VEX_CHARGE, 1.0f, 0.7f);
    }

    private void bite(PlayerEntity player) {
        player.damage(this.getDamageSources().mobAttack(this), kind.damage());
        this.playSound(SoundEvents.ENTITY_VEX_CHARGE, 1.0f, 0.5f);
    }

    // ------------------------------------------------------- действия от ИИ

    /**
     * Вызывается, когда ИИ кристалла в разговоре решил что-то сделать.
     */
    public void performAiAction(PlayerEntity player, String action) {
        if (aiActionCooldown > 0 || !kind.role.actions.contains(action)) {
            return;
        }
        aiActionCooldown = 200;
        int amp = kind.big ? 1 : 0;
        switch (action) {
            case "СВЕТ" -> {
                effect(player, StatusEffects.NIGHT_VISION, 2400, 0);
                for (LivingEntity mob : this.getWorld().getEntitiesByClass(LivingEntity.class,
                        player.getBoundingBox().expand(32), e -> e instanceof Monster)) {
                    mob.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 400, 0));
                }
                particlesAround(player, ParticleTypes.END_ROD, 20);
            }
            case "ЛЕЧЕНИЕ" -> {
                player.heal(kind.big ? 20f : 8f);
                effect(player, StatusEffects.REGENERATION, 200, amp);
                particlesAround(player, ParticleTypes.HEART, 8);
            }
            case "СКОРОСТЬ" -> {
                effect(player, StatusEffects.SPEED, 1200, amp);
                effect(player, StatusEffects.JUMP_BOOST, 1200, 0);
                particlesAround(player, ParticleTypes.CLOUD, 12);
            }
            case "ЗАЩИТА" -> {
                effect(player, StatusEffects.RESISTANCE, 1200, amp);
                for (LivingEntity mob : this.getWorld().getEntitiesByClass(LivingEntity.class,
                        player.getBoundingBox().expand(10),
                        e -> e.isAlive() && (e instanceof Monster || (e instanceof CrystalEntity c && c.kind.isEvil())))) {
                    zap(mob, kind.damage());
                }
            }
            case "ЕДА" -> {
                giveOrDrop(player, kind.big ? new ItemStack(Items.COOKED_BEEF, 4) : new ItemStack(Items.BREAD, 3));
                effect(player, StatusEffects.SATURATION, 4, 0);
                particlesAround(player, ParticleTypes.HEART, 6);
            }
            case "ПАКОСТЬ" -> doPrank(player);
            case "АТАКА" -> {
                if (canHarm(player)) {
                    bite(player);
                } else {
                    teleportBehind(player);
                }
            }
            default -> {
            }
        }
        this.playSound(kind.isEvil() ? SoundEvents.ENTITY_VEX_CHARGE : SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, kind.isEvil() ? 0.5f : 1.4f);
    }

    // ------------------------------------------------------------ помощники

    private static void effect(PlayerEntity player, RegistryEntry<StatusEffect> type, int duration, int amplifier) {
        player.addStatusEffect(new StatusEffectInstance(type, duration, amplifier));
    }

    private void giveOrDrop(PlayerEntity player, ItemStack stack) {
        if (!player.giveItemStack(stack) && !stack.isEmpty()) {
            ItemEntity item = new ItemEntity(this.getWorld(), player.getX(), player.getY() + 0.5, player.getZ(), stack);
            this.getWorld().spawnEntity(item);
        }
    }

    private void particlesAround(net.minecraft.entity.Entity target, ParticleEffect particle, int count) {
        if (this.getWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(particle, target.getX(), target.getY() + target.getHeight() * 0.6, target.getZ(),
                    count, target.getWidth() * 0.6, target.getHeight() * 0.4, target.getWidth() * 0.6, 0.02);
        }
    }

    // --------------------------------------------------- звуки и прочее

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BLOCK_AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK;
    }

    @Override
    public float getSoundPitch() {
        float base = kind.isEvil() ? 0.5f : 1.2f;
        if (kind.big) {
            base *= 0.7f;
        }
        return base + (this.random.nextFloat() - 0.5f) * 0.2f;
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource damageSource) {
        return damageSource.isOf(DamageTypes.IN_WALL)
                || damageSource.isOf(DamageTypes.FALL)
                || damageSource.isOf(DamageTypes.DROWN)
                || super.isInvulnerableTo(damageSource);
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }
}
