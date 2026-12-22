package com.zhuchen.beingtowarddeath;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * 圣洁：
 * - 亡灵：发光，并受到玩家双倍伤害（倍率由配置控制）。
 * - 友方：持续清除负面效果、持续治疗、获得生命恢复 II、20% 伤害减免。
 */
public final class HolyEffect extends MobEffect {
    public static final String GLOW_TAG = "beingtowarddeath.holy_glow";

    public HolyEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFF2B0);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 5 == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (WhiteRoseItem.isUndead(entity)) {
            ensureGlow(entity);
        }
        if (entity.tickCount % 10 == 0) {
            int color = WhiteRoseItem.isUndead(entity) ? 0xFFFFFF : 0xFFE680;
            level.sendParticles(
                    new DustParticleOptions(color, 1.0F),
                    entity.getX(),
                    entity.getY() + entity.getBbHeight() * 0.5D,
                    entity.getZ(),
                    4,
                    entity.getBbWidth() * 0.5D,
                    entity.getBbHeight() * 0.5D,
                    entity.getBbWidth() * 0.5D,
                    0.02D);
        }
        return true;
    }

    @Override
    public void onEffectStarted(LivingEntity mob, int amplifier) {
        if (!mob.level().isClientSide() && WhiteRoseItem.isUndead(mob)) {
            ensureGlow(mob);
        }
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

    /** 每 tick 由实体事件统一处理，避免在效果迭代过程中修改效果集合。 */
    public static void onEntityTick(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (!entity.hasEffect(BeingTowardDeath.HOLY)) {
            clearGlow(entity);
            return;
        }
        if (WhiteRoseItem.isUndead(entity)) {
            ensureGlow(entity);
            return;
        }
        int interval = Math.max(1, BossConfig.HOLY_CLEANSE_INTERVAL_TICKS);
        long now = level.getGameTime();
        if (now % interval != 0L) {
            return;
        }
        List<MobEffectInstance> harmful = new ArrayList<>();
        for (MobEffectInstance instance : entity.getActiveEffects()) {
            if (instance.getEffect().value() == BeingTowardDeath.HOLY.get()) {
                continue;
            }
            if (instance.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                harmful.add(instance);
            }
        }
        for (MobEffectInstance instance : harmful) {
            entity.removeEffect(instance.getEffect());
        }
        double heal = Math.max(0.0D, BossConfig.HOLY_HEAL_PER_SECOND) * interval / 20.0D;
        if (heal > 0.0D && entity.getHealth() < entity.getMaxHealth()) {
            entity.heal((float) heal);
        }
        int amplifier = Math.max(0, BossConfig.HOLY_REGENERATION_AMPLIFIER);
        entity.addEffect(new MobEffectInstance(
                MobEffects.REGENERATION, interval + 20, amplifier, false, true, true));
    }
}
