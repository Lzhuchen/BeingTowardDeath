package com.zhuchen.beingtowarddeath.mixin;

import com.zhuchen.beingtowarddeath.EliteMonster;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.CrossbowAttack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 白色（弹射物）精英猪灵等 Brain 弩攻击冷却按配置倍率加快。 */
@Mixin(CrossbowAttack.class)
public abstract class CrossbowAttackMixin {
    @Shadow
    private int attackDelay;

    @Unique
    private float btd$whiteEliteCarry;

    @Inject(method = "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Mob;J)V", at = @At("HEAD"))
    private void btd$whiteEliteAttackSpeed(ServerLevel level, Mob body, long timestamp, CallbackInfo ci) {
        if (this.attackDelay <= 0) {
            this.btd$whiteEliteCarry = 0.0F;
            return;
        }
        float multiplier = EliteMonster.whiteAttackSpeedMultiplier(body);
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
