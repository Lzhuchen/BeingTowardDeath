package com.zhuchen.beingtowarddeath.tree;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 古槐树苗：按原版树苗机制生长。
 *
 * <p>随机刻与骨粉都通过 {@link TreeGrower} 调起 {@link AncientHuaiTreeFeature}；
 * 空间不足时生长失败，树苗保留、周围方块不变。
 *
 * <p>除原版可支撑植被的方块（草方块、泥土等）外，还可种在灵魂沙与灵魂土上。
 */
public final class HuaiSaplingBlock extends SaplingBlock {
    public HuaiSaplingBlock(TreeGrower treeGrower, Properties properties) {
        super(treeGrower, properties);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL)
                || super.mayPlaceOn(state, level, pos);
    }
}
