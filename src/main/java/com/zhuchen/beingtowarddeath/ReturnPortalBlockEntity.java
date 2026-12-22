package com.zhuchen.beingtowarddeath;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 自定义折跃门外观传送门使用独立 block entity type；渲染数据兼容原版 End Gateway renderer 样式。 */
public final class ReturnPortalBlockEntity extends TheEndPortalBlockEntity {
    public ReturnPortalBlockEntity(BlockPos pos, BlockState state) {
        super(BeingTowardDeath.RETURN_PORTAL_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public boolean shouldRenderFace(Direction direction) {
        return true;
    }
}
