package com.zhuchen.beingtowarddeath;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * 触之效果：持有者在持续时间内近战攻击时，额外造成 1 点对应类型的伤害，并消耗 1 级。
 */
public final class TouchEffect extends MobEffect {
    /** 每种效果最多 10 级，对应最高等级 amplifier 9。 */
    public static final int MAX_AMPLIFIER = 9;

    private final ResourceKey<DamageType> damageType;

    public TouchEffect(int color, ResourceKey<DamageType> damageType) {
        super(MobEffectCategory.BENEFICIAL, color);
        this.damageType = damageType;
    }

    public ResourceKey<DamageType> damageType() {
        return damageType;
    }

    public static boolean isTouch(Holder<MobEffect> effect) {
        return effect.value() instanceof TouchEffect;
    }

    /** 触发一次：降低 1 级，1 级时移除。 */
    public static void consume(LivingEntity entity, Holder<MobEffect> effect, MobEffectInstance instance) {
        int amplifier = instance.getAmplifier();
        entity.removeEffect(effect);
        if (amplifier > 0) {
            entity.addEffect(new MobEffectInstance(effect, instance.getDuration(), amplifier - 1,
                    instance.isAmbient(), instance.isVisible(), instance.showIcon()));
        }
    }

    /** 把超过 10 级的实例钳制到 10 级。 */
    public static void clamp(LivingEntity entity, Holder<MobEffect> effect, MobEffectInstance instance) {
        entity.removeEffect(effect);
        entity.addEffect(new MobEffectInstance(effect, instance.getDuration(), MAX_AMPLIFIER,
                instance.isAmbient(), instance.isVisible(), instance.showIcon()));
    }

    /** 重复饮用：把等级设为指定值，并把持续时间重置为药水自身的时长。 */
    public static void setLevel(LivingEntity entity, Holder<MobEffect> effect, MobEffectInstance instance,
                                int amplifier, int duration) {
        entity.removeEffect(effect);
        entity.addEffect(new MobEffectInstance(effect, duration, Math.min(amplifier, MAX_AMPLIFIER),
                instance.isAmbient(), instance.isVisible(), instance.showIcon()));
    }
}
