package com.zhuchen.beingtowarddeath;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;

/**
 * 染血之花：佩戴击杀数达到 1000 的红玫瑰获得灾厄狂潮胜利后由红玫瑰转化而来。
 * 继承满级红玫瑰的全部被动能力，鲜血值不衰减、低鲜血无负面效果，每 5 秒恢复 1 点鲜血值，
 * 并拥有主动技能「血色终宴」。
 */
public class BloodFlowerItem extends RedRoseItem {
    public BloodFlowerItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof ServerPlayer player) || player.level().isClientSide()) {
            return;
        }
        long now = player.level().getGameTime();
        int interval = Math.max(1, BossConfig.BLOOD_FLOWER_REGEN_INTERVAL_TICKS);
        double amount = Math.max(0.0D, BossConfig.BLOOD_FLOWER_REGEN_AMOUNT);
        if (amount > 0.0D && now % interval == 0L) {
            double max = getMaxBlood(stack);
            double blood = Math.min(max, getBlood(stack) + amount);
            setBlood(stack, blood);
        }
        updateAttributes(player, effectiveBlood(stack));
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        super.onUnequip(slotContext, newStack, stack);
        if (slotContext.entity() instanceof ServerPlayer player && !player.level().isClientSide()) {
            FlowerAbilities.onBloodFlowerUnequipped(player);
        }
    }
}
