package com.zhuchen.beingtowarddeath;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public final class VigorEffect extends MobEffect {
    public static final String GLOW_TAG = "beingtowarddeath.vigor_glow";

    public VigorEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFFF00);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 5 == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (entity.getY() <= level.getMinY() - 10) {
            entity.hurtServer(level, entity.damageSources().fellOutOfWorld(), 100_000.0F);
        }
        if (!entity.isCurrentlyGlowing()) {
            entity.setGlowingTag(true);
            entity.addTag(GLOW_TAG);
        }
        level.sendParticles(
                new DustParticleOptions(0xFFFF00, 1.0F),
                entity.getX(),
                entity.getY() + entity.getBbHeight() * 0.5D,
                entity.getZ(),
                4,
                entity.getBbWidth() * 0.5D,
                entity.getBbHeight() * 0.5D,
                entity.getBbWidth() * 0.5D,
                0.02D
        );
        return true;
    }

    public static void clearGlow(LivingEntity entity) {
        clearGlowTag(entity, GLOW_TAG);
    }

    /** 移除指定发光标签；仅当没有其他发光来源时才关闭发光。 */
    public static void clearGlowTag(LivingEntity entity, String tag) {
        if (!entity.removeTag(tag)) {
            return;
        }
        if (entity.hasEffect(MobEffects.GLOWING)) {
            return;
        }
        if (entity.entityTags().contains(GLOW_TAG)
                || entity.entityTags().contains(HolyEffect.GLOW_TAG)
                || entity.entityTags().contains(BloodMarkEffect.GLOW_TAG)) {
            return;
        }
        entity.setGlowingTag(false);
    }
}
