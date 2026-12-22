package com.zhuchen.beingtowarddeath;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 幽冥之主死后在小平台中央出现的折跃门外观回城传送门：进入后传回玩家重生点。 */
public class ReturnPortalBlock extends Block implements EntityBlock {
    public ReturnPortalBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReturnPortalBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
                                InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        activate(level, pos, entity);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState onState, Entity entity) {
        activate(level, pos, entity);
    }

    /** 使用折跃门外观，但目的地固定为玩家重生点。 */
    private void activate(Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }
        if (!entity.canUsePortal(false)) {
            return;
        }
        if (!level.getBlockState(pos).is(this)) {
            return;
        }
        BossChallenge.end(serverLevel.getServer());
        BeingTowardDeath.teleportToRespawn(player);
    }
}
