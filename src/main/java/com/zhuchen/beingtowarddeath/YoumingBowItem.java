package com.zhuchen.beingtowarddeath;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 幽冥长弓：与原版弓相同的拉弓方式与附魔，但拉满后射出的箭矢初速与伤害提升 {@link #POWER_MULTIPLIER} 倍，
 * 并且必定暴击。配合幽冥锭的不可破坏与抗火特性，耐久不会损耗。
 */
public class YoumingBowItem extends BowItem {
    /** 箭矢初速倍率（原版满蓄力初速 3.0，长弓为 3.9，箭矢基础伤害随初速提升）。 */
    public static final float POWER_MULTIPLIER = 1.3F;
    /** 弓的默认射程提示（原版 15）。 */
    public static final int DEFAULT_RANGE = 20;

    public YoumingBowItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    protected void shoot(ServerLevel level, LivingEntity shooter, InteractionHand hand, ItemStack weapon,
            List<ItemStack> projectiles, float power, float uncertainty, boolean isCrit,
            @Nullable LivingEntity targetOverride) {
        super.shoot(level, shooter, hand, weapon, projectiles,
                power * POWER_MULTIPLIER, uncertainty, true, targetOverride);
    }

    @Override
    public int getDefaultProjectileRange() {
        return DEFAULT_RANGE;
    }
}
