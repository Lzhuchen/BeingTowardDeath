package com.zhuchen.beingtowarddeath;

import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * 血痕：目标发红光并持续受到伤害；血痕期间死亡时，对周围非友方造成目标最大生命 15% 的伤害。
 */
public final class BloodMarkEffect extends MobEffect {
    public static final String GLOW_TAG = "beingtowarddeath.blood_mark_glow";
    public static final String OWNER_KEY = "btd_blood_mark_owner";
    public static final String FRIENDLY_KEY = "btd_blood_mark_friendly";
    private static final ThreadLocal<Integer> BURST_DEPTH = ThreadLocal.withInitial(() -> 0);

    public BloodMarkEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF3030);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return false;
    }

    @Override
    public void onEffectStarted(LivingEntity mob, int amplifier) {
        if (!mob.level().isClientSide()) {
            ensureGlow(mob);
        }
    }

    public static void applyMark(LivingEntity target, Player owner, int duration) {
        applyMark(target, owner, duration, 0);
    }

    public static void applyMark(LivingEntity target, Player owner, int duration, int amplifier) {
        if (!(target.level() instanceof ServerLevel) || !target.isAlive()) {
            return;
        }
        target.addEffect(new MobEffectInstance(
                BeingTowardDeath.BLOOD_MARK, Math.max(1, duration), Math.max(0, amplifier),
                false, true, true));
        if (owner != null) {
            target.getPersistentData().putString(OWNER_KEY, owner.getUUID().toString());
            // 记录施加时的敌我关系：友方身上的血痕不造成持续伤害，但死亡引爆仍可伤害周围非友方。
            target.getPersistentData().putBoolean(FRIENDLY_KEY, RedRoseItem.isFriendly(owner, target));
        }
        ensureGlow(target);
    }

    public static void clearMark(LivingEntity target) {
        target.removeEffect(BeingTowardDeath.BLOOD_MARK);
        target.getPersistentData().remove(OWNER_KEY);
        target.getPersistentData().remove(FRIENDLY_KEY);
        clearGlow(target);
    }

    public static void ensureGlow(LivingEntity entity) {
        entity.addTag(GLOW_TAG);
        if (!entity.isCurrentlyGlowing()) {
            entity.setGlowingTag(true);
        }
    }

    public static void clearGlow(LivingEntity entity) {
        VigorEffect.clearGlowTag(entity, GLOW_TAG);
    }

    /** 血痕自然到期时清理归属与发光。 */
    public static void onExpired(LivingEntity entity) {
        entity.getPersistentData().remove(OWNER_KEY);
        entity.getPersistentData().remove(FRIENDLY_KEY);
        clearGlow(entity);
    }

    /** 每 tick 由实体事件统一处理：维持发光、每秒造成持续伤害并显示红色粒子。 */
    public static void onEntityTick(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (!entity.hasEffect(BeingTowardDeath.BLOOD_MARK)) {
            clearGlow(entity);
            if (entity.getPersistentData().contains(OWNER_KEY)) {
                entity.getPersistentData().remove(OWNER_KEY);
            }
            if (entity.getPersistentData().contains(FRIENDLY_KEY)) {
                entity.getPersistentData().remove(FRIENDLY_KEY);
            }
            return;
        }
        ensureGlow(entity);
        if (entity.tickCount % 10 == 0 && entity.isAlive()) {
            level.sendParticles(
                    new DustParticleOptions(0xFF2020, 1.0F),
                    entity.getX(),
                    entity.getY() + entity.getBbHeight() * 0.5D,
                    entity.getZ(),
                    4,
                    entity.getBbWidth() * 0.5D,
                    entity.getBbHeight() * 0.5D,
                    entity.getBbWidth() * 0.5D,
                    0.02D);
        }
        if (level.getGameTime() % 20L == 0L
                && !entity.getPersistentData().getBooleanOr(FRIENDLY_KEY, false)) {
            MobEffectInstance mark = entity.getEffect(BeingTowardDeath.BLOOD_MARK);
            int amplifier = mark == null ? 0 : Math.max(0, mark.getAmplifier());
            double damage = Math.max(0.0D, BossConfig.BLOOD_MARK_DAMAGE_PER_SECOND) * (amplifier + 1);
            if (damage > 0.0D && entity.isAlive()) {
                float amount = (float) damage;
                String ownerId = entity.getPersistentData().getStringOr(OWNER_KEY, "");
                Player owner = resolveOwner(level, ownerId, entity);
                DamageSource source = owner != null
                        ? BeingTowardDeath.source(level, DamageTypes.MAGIC, owner)
                        : level.damageSources().magic();
                BeingTowardDeath.runAsExtra(() ->
                        entity.hurtServer(level, source, amount));
            }
        }
    }

    /** 血痕携带者死亡：对周围非友方造成其最大生命一定比例的伤害。 */
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled()) {
            return;
        }
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) {
            return;
        }
        boolean marked = dead.hasEffect(BeingTowardDeath.BLOOD_MARK)
                || dead.entityTags().contains(GLOW_TAG)
                || dead.getPersistentData().contains(OWNER_KEY);
        if (!marked) {
            return;
        }
        String ownerId = dead.getPersistentData().getStringOr(OWNER_KEY, "");
        dead.getPersistentData().remove(OWNER_KEY);
        if (BURST_DEPTH.get() >= 16) {
            return;
        }
        Player owner = resolveOwner(level, ownerId, dead);
        double ratio = Math.max(0.0D, BossConfig.BLOOD_MARK_DEATH_DAMAGE_RATIO);
        double radius = Math.max(0.0D, BossConfig.BLOOD_MARK_DEATH_RADIUS);
        float damage = (float) (dead.getMaxHealth() * ratio);
        if (damage <= 0.0F || radius <= 0.0D) {
            return;
        }
        AABB area = dead.getBoundingBox().inflate(radius);
        DamageSource source = owner != null
                ? BeingTowardDeath.source(level, DamageTypes.MAGIC, owner)
                : level.damageSources().magic();
        BURST_DEPTH.set(BURST_DEPTH.get() + 1);
        try {
            BeingTowardDeath.runAsExtra(() -> {
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                        entity -> entity != dead && entity.isAlive()
                                && targetable(owner, entity)
                                && entity.distanceToSqr(dead) <= radius * radius)) {
                    target.hurtServer(level, source, damage);
                }
            });
        } finally {
            BURST_DEPTH.set(BURST_DEPTH.get() - 1);
        }
    }

    private static boolean targetable(Player owner, LivingEntity entity) {
        if (owner != null) {
            return !RedRoseItem.isFriendly(owner, entity);
        }
        return !(entity instanceof Player);
    }

    private static Player resolveOwner(ServerLevel level, String ownerId, LivingEntity around) {
        if (!ownerId.isEmpty()) {
            try {
                UUID uuid = UUID.fromString(ownerId);
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(uuid);
                if (player != null) {
                    return player;
                }
            } catch (IllegalArgumentException ignored) {
                // 无效 UUID，回退到附近玩家。
            }
        }
        return level.getNearestPlayer(around, 32.0D);
    }
}
