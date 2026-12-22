package com.zhuchen.beingtowarddeath;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;

/**
 * 纯洁之花：佩戴净化值达到 1000 的白玫瑰击败凋零•灾厄后由白玫瑰转化而来。
 * 继承满级白玫瑰的全部被动能力，并拥有主动技能「永恒圣裁」。
 */
public class PureFlowerItem extends WhiteRoseItem {
    public PureFlowerItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        if (slotContext.entity() instanceof ServerPlayer player && !player.level().isClientSide()) {
            FlowerAbilities.onPureFlowerUnequipped(player);
        }
    }
}
