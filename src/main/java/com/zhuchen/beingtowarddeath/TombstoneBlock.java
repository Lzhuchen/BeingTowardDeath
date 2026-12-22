package com.zhuchen.beingtowarddeath;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 墓碑方块。
 *
 * <p>右键墓碑（仅佩戴逆殁之环）传送玩家进入「幽冥神殿」。
 *
 * <p>碰撞箱贴合模型；生存模式不可摧毁；破坏粒子与音效使用圆石。
 */
public class TombstoneBlock extends Block {
    private static final VoxelShape SHAPE = Shapes.or(Shapes.empty(),
            box(1, 0, 3.2, 15, 1.5, 12.8),
            box(1.6, 1.5, 3.8, 14.4, 2.4, 12.2),
            box(2.2, 2.4, 4.4, 13.8, 3.1, 11.6),
            box(3, 3.1, 5.6, 13, 9.2, 10.4),
            box(3, 3.1, 5.46, 3.35, 9.2, 5.6),
            box(12.65, 3.1, 5.46, 13, 9.2, 5.6),
            box(3, 3.1, 5.46, 13, 3.45, 5.6),
            box(7.6, 4.3, 5.4, 8.4, 9.7, 5.56),
            box(6.3, 7, 5.4, 9.7, 7.8, 5.56),
            box(10.1, 4.2, 5.52, 10.6, 4.6, 5.61),
            box(4.4, 8.4, 5.52, 4.9, 8.8, 5.61),
            box(9.4, 11.4, 5.5, 9.9, 11.7, 5.62),
            box(1, 1, 3.1, 3.2, 2.1, 3.95),
            box(11.9, 0.4, 12, 14.5, 1.5, 12.9),
            box(3, 3.1, 5.56, 4.2, 3.95, 5.66),
            box(6.9, 13.38, 7.3, 8.1, 13.58, 9.1),
            box(0.2, 0, 4.8, 1.3, 0.9, 5.9),
            box(14.6, 0, 9.6, 15.6, 0.75, 10.6),
            box(13.8, 0, 2.8, 14.7, 0.6, 3.7),
            box(3, 9.2, 5.6, 13, 9.85, 10.4),
            box(3.15, 9.85, 5.6, 12.85, 10.45, 10.4),
            box(3.45, 10.45, 5.6, 12.55, 11.02, 10.4),
            box(3.9, 11.02, 5.6, 12.1, 11.55, 10.4),
            box(4.45, 11.55, 5.6, 11.55, 12.03, 10.4),
            box(5.1, 12.03, 5.6, 10.9, 12.46, 10.4),
            box(5.85, 12.46, 5.6, 10.15, 12.84, 10.4),
            box(6.6, 12.84, 5.6, 9.4, 13.15, 10.4),
            box(7.3, 13.15, 5.6, 8.7, 13.38, 10.4))
            .optimize();

    public TombstoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        return enterTemple(level, player);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        return enterTemple(level, player);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected SoundType getSoundType(BlockState state) {
        return SoundType.STONE; // 与圆石相同的音效
    }

    @Override
    protected void spawnDestroyParticles(Level level, Player player, BlockPos pos, BlockState state) {
        // 破坏粒子使用圆石，而不是墓碑材质。
        level.addDestroyBlockEffect(pos, Blocks.COBBLESTONE.defaultBlockState());
    }

    /** 从高处落地粒子使用圆石。 */
    @Override
    public boolean addLandingEffects(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos,
                                     BlockState onState, net.minecraft.world.entity.LivingEntity entity, int numberOfParticles) {
        if (numberOfParticles > 0) {
            level.sendParticles(
                    new net.minecraft.core.particles.BlockParticleOption(
                            net.minecraft.core.particles.ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()),
                    entity.getX(), entity.getY(), entity.getZ(), numberOfParticles, 0.0D, 0.0D, 0.0D, 0.15D);
        }
        return true;
    }

    /** 行走/粒子使用圆石；不产生墓碑材质粒子。 */
    @Override
    public boolean addRunningEffects(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.Entity entity) {
        return true;
    }

    private static InteractionResult enterTemple(Level level, Player player) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }
        if (!BeingTowardDeath.isRingEquipped(serverPlayer)) {
            serverPlayer.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(
                    "message.beingtowarddeath.tombstone.ring_required"));
            return InteractionResult.SUCCESS;
        }
        YouMingTemple.teleportToTemple(serverPlayer);
        return InteractionResult.SUCCESS;
    }
}
