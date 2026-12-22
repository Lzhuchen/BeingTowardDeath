package com.zhuchen.beingtowarddeath.mixin;

import com.zhuchen.beingtowarddeath.EliteMonster;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 白色（弹射物）精英常规远程攻击冷却（烈焰人、女巫、溺尸三叉戟等）按配置倍率加快。 */
@Mixin(RangedAttackGoal.class)
public abstract class RangedAttackGoalMixin {
    @Shadow
    @Final
    private Mob mob;

    @Shadow
    private int attackTime;

    @Unique
    private float btd$whiteEliteCarry;

    @Inject(method = "tick", at = @At("HEAD"))
    private void btd$whiteEliteAttackSpeed(CallbackInfo ci) {
        if (this.attackTime <= 0) {
            this.btd$whiteEliteCarry = 0.0F;
            return;
        }
        float multiplier = EliteMonster.whiteAttackSpeedMultiplier(this.mob);
        if (multiplier == 1.0F) {
            this.btd$whiteEliteCarry = 0.0F;
            return;
        }
        // tick() 内会执行 --attackTime，并在变为 0 时攻击；这里额外扣减冷却但保留至少 1。
        float delta = multiplier - 1.0F;
        this.btd$whiteEliteCarry += delta;
        if (delta > 0.0F) {
            int extra = (int) this.btd$whiteEliteCarry;
            if (extra > 0) {
                int applied = Math.min(extra, this.attackTime - 1);
                this.attackTime -= applied;
                this.btd$whiteEliteCarry -= applied;
            }
        } else if (delta < 0.0F) {
            int extra = (int) (-this.btd$whiteEliteCarry);
            if (extra > 0) {
                this.attackTime += extra;
                this.btd$whiteEliteCarry += extra;
            }
        }
    }
}
