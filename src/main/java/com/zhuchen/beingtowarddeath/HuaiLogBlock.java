package com.zhuchen.beingtowarddeath;

import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * 可去皮的槐木原木 / 槐木。
 *
 * <p>用斧头右键：槐树原木 → 去皮槐树原木，槐木 → 去皮槐木，保留原木的轴向属性。
 * 除数据映射（{@code neoforge/data_maps/block/strippables.json}）外，这里再显式实现一次，
 * 确保去皮行为不依赖数据包加载。
 */
public final class HuaiLogBlock extends RotatedPillarBlock {
    public HuaiLogBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility itemAbility, boolean simulate) {
        if (itemAbility == ItemAbilities.AXE_STRIP) {
            if (state.is(HuaiWood.HUAI_LOG.get())) {
                return HuaiWood.STRIPPED_HUAI_LOG.get().defaultBlockState().setValue(AXIS, state.getValue(AXIS));
            }
            if (state.is(HuaiWood.HUAI_WOOD.get())) {
                return HuaiWood.STRIPPED_HUAI_WOOD.get().defaultBlockState().setValue(AXIS, state.getValue(AXIS));
            }
        }
        return super.getToolModifiedState(state, context, itemAbility, simulate);
    }
}
