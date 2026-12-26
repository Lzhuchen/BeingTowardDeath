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
 * 幽冥长弓：支持蓄力，蓄力越久箭矢初速与伤害越高（满蓄最大），满蓄时箭矢必为暴击。
 *
 * <p>与原版一致，{@code shoot} 传入的 {@code power} 为 0–1 的蓄力比例，实际初速为
 * {@code power * 3.0 * POWER_MULTIPLIER}；伤害随初速缩放。不再对未满蓄射击强制暴击。
 * 配合幽冥锭的不可破坏与抗火特性，耐久不会损耗。
 *
 * <p>主动技能「幽冥追猎箭」与命中施加的「幽冥标记」由 {@link YoumingWeapons} 负责。
 */
public class YoumingBowItem extends BowItem {
    /** 满蓄力箭矢初速倍率（原版满蓄力初速 3.0，长弓为 3.9，箭矢基础伤害随初速提升）。 */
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
        // 原版传入的 power 已是速度值（满蓄力 3.0），按倍率放大后伤害随速度提升；
        // 暴击标记保持原版行为（仅满蓄力暴击）。
        super.shoot(level, shooter, hand, weapon, projectiles,
                power * POWER_MULTIPLIER, uncertainty, isCrit, targetOverride);
    }

    @Override
    public int getDefaultProjectileRange() {
        return DEFAULT_RANGE;
    }
}
