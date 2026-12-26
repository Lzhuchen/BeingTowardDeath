package com.zhuchen.beingtowarddeath;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * 爆裂核心：爆裂结晶套装的饰品，仅可装备在现有 Curios 护符栏位（{@code charm}）。
 *
 * <p>装备后的爆裂增伤/减伤、被动「爆裂反震」与共鸣「爆裂共振」均由
 * {@link ExplosionEquipment} 与 {@link ExplosionCombat} 按“是否佩戴”的布尔状态计算，
 * 因此重复佩戴不会叠加。物品自身最多堆叠 1 个。
 */
public final class ExplosionCoreItem extends Item implements ICurioItem {
    public ExplosionCoreItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return "charm".equals(slotContext.identifier());
    }
}
