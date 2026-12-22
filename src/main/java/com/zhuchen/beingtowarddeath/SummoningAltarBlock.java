package com.zhuchen.beingtowarddeath;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 幽冥神殿的召唤祭坛；碰撞与显示一致。
 *
 * <p>用死灵之心右键后进入约 3 秒的激活仪式：祭坛外观保持不变，从方块中央持续冒出紫色粒子，
 * 并播放音效；仪式结束后祭坛消失并召唤幽冥之主。仪式状态由 {@link SummoningAltarBlockEntity} 保存。
 */
public final class SummoningAltarBlock extends Block implements EntityBlock {
    /** 是否正在举行召唤仪式。 */
    public static final BooleanProperty ACTIVATED = BooleanProperty.create("activated");
    /** 仪式总时长（tick）。 */
    public static final int RITUAL_TICKS = 60;

    /** 与 {@code models/block/summoning_altar.json} 的 16 个 cuboid 一一对应。 */
    private static final VoxelShape SHAPE =
            Shapes.or(Shapes.empty(),
                    box(0, 0, 0, 16, 1, 16),
                    box(1, 1, 1, 15, 2, 15),
                    box(0, 1, 0, 1, 2, 1),
                    box(15, 1, 0, 16, 2, 1),
                    box(0, 1, 15, 1, 2, 16),
                    box(15, 1, 15, 16, 2, 16),
                    box(1, 2, 1, 15, 12, 15),
                    box(1, 12, 1, 15, 13, 15),
                    box(0, 13, 0, 3, 14, 3),
                    box(1, 14, 1, 3, 16, 3),
                    box(13, 13, 0, 16, 14, 3),
                    box(14, 14, 1, 16, 16, 3),
                    box(0, 13, 13, 3, 14, 16),
                    box(1, 14, 14, 3, 16, 16),
                    box(13, 13, 13, 16, 14, 16),
                    box(14, 14, 14, 16, 16, 16))
                    .optimize();

    public SummoningAltarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ACTIVATED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVATED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** 破坏粒子使用哭泣黑曜石，而不是祭坛自身贴图。 */
    @Override
    protected void spawnDestroyParticles(Level level, Player player, BlockPos pos, BlockState state) {
        level.addDestroyBlockEffect(pos, Blocks.CRYING_OBSIDIAN.defaultBlockState());
    }

    /** 从高处落地粒子使用哭泣黑曜石。 */
    @Override
    public boolean addLandingEffects(BlockState state, ServerLevel level, BlockPos pos,
                                     BlockState onState, LivingEntity entity, int numberOfParticles) {
        if (numberOfParticles > 0) {
            level.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CRYING_OBSIDIAN.defaultBlockState()),
                    entity.getX(), entity.getY(), entity.getZ(), numberOfParticles, 0.0D, 0.0D, 0.0D, 0.15D);
        }
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SummoningAltarBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        return (tickLevel, tickPos, tickState, blockEntity) -> {
            if (blockEntity instanceof SummoningAltarBlockEntity altar) {
                SummoningAltarBlockEntity.tick(tickLevel, tickPos, tickState, altar);
            }
        };
    }

    /**
     * 开始召唤仪式：记录召唤者、切换激活状态，并立即播放充能音效与粒子。
     * 真正的移除祭坛与生成 Boss 由 {@link SummoningAltarBlockEntity} 在仪式结束时完成。
     */
    public static boolean startRitual(ServerLevel level, BlockPos pos, ServerPlayer summoner) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SummoningAltarBlock) || state.getValue(ACTIVATED)) {
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof SummoningAltarBlockEntity altar)) {
            return false;
        }
        altar.begin(summoner.getUUID());
        level.setBlock(pos, state.setValue(ACTIVATED, true), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 0.6F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL,
                pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                48, 0.45D, 0.35D, 0.45D, 0.04D);
        level.sendParticles(ParticleTypes.PORTAL,
                pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                40, 0.25D, 0.35D, 0.25D, 0.03D);
        return true;
    }
}
