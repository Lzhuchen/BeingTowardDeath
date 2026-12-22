package com.zhuchen.beingtowarddeath.mixin;

import com.zhuchen.beingtowarddeath.EliteMonster;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedCrossbowAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 白色（弹射物）精英弩类攻击冷却按配置倍率加快；装填加速见 {@link LivingEntityMixin}。 */
@Mixin(RangedCrossbowAttackGoal.class)
public abstract class RangedCrossbowAttackGoalMixin {
    @Shadow
    @Final
    private Mob mob;

    @Shadow
    private int attackDelay;

    @Unique
    private float btd$whiteEliteCarry;

    @Inject(method = "tick", at = @At("HEAD"))
    private void btd$whiteEliteAttackSpeed(CallbackInfo ci) {
        if (this.attackDelay <= 0) {
            this.btd$whiteEliteCarry = 0.0F;
            return;
        }
        float multiplier = EliteMonster.whiteAttackSpeedMultiplier(this.mob);
        if (multiplier == 1.0F) {
            this.btd$whiteEliteCarry = 0.0F;
            return;
        }
        float delta = multiplier - 1.0F;
        this.btd$whiteEliteCarry += delta;
        if (delta > 0.0F) {
            int extra = (int) this.btd$whiteEliteCarry;
            if (extra > 0) {
                int applied = Math.min(extra, this.attackDelay - 1);
                this.attackDelay -= applied;
                this.btd$whiteEliteCarry -= applied;
            }
        } else if (delta < 0.0F) {
            int extra = (int) (-this.btd$whiteEliteCarry);
            if (extra > 0) {
                this.attackDelay += extra;
                this.btd$whiteEliteCarry += extra;
            }
        }
    }
}
