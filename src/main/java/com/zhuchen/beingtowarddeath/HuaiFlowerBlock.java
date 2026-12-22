package com.zhuchen.beingtowarddeath;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 槐花：悬挂生长的交叉平面花序。
 *
 * <p>模型高 1.5 格并向下垂挂（Y -8～16）：方块本身占 Y 0～16 这一格，
 * 模型顶部贴住上方方块的底面，花串向下伸入下方相邻格 0.5 格。
 *
 * <p>必须依附在上方方块的底面，上方失去支撑时自动破坏。
 */
public final class HuaiFlowerBlock extends Block {
    /** 选中/交互箱：宽 12 格像素、高满格。 */
    private static final VoxelShape SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D);

    public HuaiFlowerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState aboveState = level.getBlockState(above);
        // 可悬挂在树叶下方（古槐树冠），也可贴在任何实心方块底面
        if (aboveState.is(HuaiWood.HUAI_LEAVES.get())
                || aboveState.is(HuaiWood.HUAI_LEAVES_DARK.get())
                || aboveState.is(HuaiWood.HUAI_LEAVES_LIGHT.get())) {
            return true;
        }
        return aboveState.isFaceSturdy(level, above, Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess scheduledTickAccess,
                                     BlockPos pos, Direction direction, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        if (direction == Direction.UP && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, scheduledTickAccess, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return state.getFluidState().isEmpty();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.AIR && !this.hasCollision || super.isPathfindable(state, type);
    }
}
