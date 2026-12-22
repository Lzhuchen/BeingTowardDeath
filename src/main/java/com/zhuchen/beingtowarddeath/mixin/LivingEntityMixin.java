package com.zhuchen.beingtowarddeath.mixin;

import com.zhuchen.beingtowarddeath.EliteMonster;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 白色（弹射物）精英使用弓 / 弩时的蓄力（拉弓、装填）按攻击速度倍率加快。 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Shadow
    protected int useItemRemaining;

    @Unique
    private float btd$whiteEliteUseCarry;

    @Inject(method = "updateUsingItem(Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"))
    private void btd$whiteEliteFasterWeaponCharge(ItemStack useItem, CallbackInfo ci) {
        if (!((Object) this instanceof Mob mob) || mob.level().isClientSide()) {
            return;
        }
        Item item = useItem.getItem();
        if (!(item instanceof BowItem) && !(item instanceof CrossbowItem)) {
            this.btd$whiteEliteUseCarry = 0.0F;
            return;
        }
        float multiplier = EliteMonster.whiteAttackSpeedMultiplier(mob);
        if (multiplier == 1.0F || this.useItemRemaining <= 0) {
            this.btd$whiteEliteUseCarry = 0.0F;
            return;
        }
        // updateUsingItem() 随后还会执行 --useItemRemaining；此处额外推进蓄力进度。
        float delta = multiplier - 1.0F;
        this.btd$whiteEliteUseCarry += delta;
        if (delta > 0.0F) {
            int extra = (int) this.btd$whiteEliteUseCarry;
            if (extra > 0) {
                int applied = Math.min(extra, this.useItemRemaining - 1);
                this.useItemRemaining -= applied;
                this.btd$whiteEliteUseCarry -= applied;
            }
        } else if (delta < 0.0F) {
            int extra = (int) (-this.btd$whiteEliteUseCarry);
            if (extra > 0) {
                this.useItemRemaining += extra;
                this.btd$whiteEliteUseCarry += extra;
            }
        }
    }
}
