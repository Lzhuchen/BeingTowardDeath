package com.zhuchen.beingtowarddeath;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 召唤祭坛的仪式状态。
 *
 * <p>使用死灵之心右键后开始计时：每 20 tick 提升一次充能阶段并播放音效，
 * 同时持续生成旋涡粒子；60 tick 后祭坛消失并生成幽冥之主。
 * 召唤者 UUID 与仪式进度写入存档，区块重新加载后可以继续。
 */
public final class SummoningAltarBlockEntity extends BlockEntity {
    private static final String TAG_SUMMONER = "summoner";
    private static final String TAG_RITUAL_TICKS = "ritual_ticks";
    /** 仪式中从祭坛中央升起的紫色尘埃。 */
    private static final DustParticleOptions PURPLE_DUST = new DustParticleOptions(0x9B30FF, 1.4F);

    @Nullable
    private UUID summoner;
    private int ritualTicks;
    private boolean ritualActive;

    public SummoningAltarBlockEntity(BlockPos pos, BlockState state) {
        super(BeingTowardDeath.SUMMONING_ALTAR_BLOCK_ENTITY.get(), pos, state);
    }

    /** 记录召唤者并开始仪式；方块状态由 {@link SummoningAltarBlock#startRitual} 切换。 */
    public void begin(UUID summoner) {
        this.summoner = summoner;
        this.ritualTicks = 0;
        this.ritualActive = true;
        setChanged();
    }

    @Nullable
    public UUID getSummoner() {
        return summoner;
    }

    public boolean isRitualActive() {
        return ritualActive;
    }

    private void clearRitual() {
        this.summoner = null;
        this.ritualTicks = 0;
        this.ritualActive = false;
        setChanged();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SummoningAltarBlockEntity altar) {
        if (!(level instanceof ServerLevel serverLevel) || !state.getValue(SummoningAltarBlock.ACTIVATED)) {
            return;
        }
        // 区块在开始仪式的同一 tick 内卸载时 ritualActive 可能尚未写入；以方块状态为准恢复。
        if (!altar.ritualActive) {
            altar.ritualActive = true;
            altar.ritualTicks = Math.max(1, altar.ritualTicks);
        }
        altar.ritualTicks++;
        int t = altar.ritualTicks;

        // 外观不变：紫色粒子从祭坛中央持续向上冒出，形成约 3 秒的召唤喷流。
        double centerX = pos.getX() + 0.5D;
        double centerZ = pos.getZ() + 0.5D;
        double baseY = pos.getY() + 0.95D;
        double rise = (t % 20) * 0.075D;
        double angle = t * 0.55D;
        double radius = 0.14D + (t % 12) * 0.012D;
        serverLevel.sendParticles(PURPLE_DUST,
                centerX + Math.cos(angle) * radius, baseY + rise, centerZ + Math.sin(angle) * radius,
                1, 0.01D, 0.0D, 0.01D, 0.0D);
        serverLevel.sendParticles(ParticleTypes.PORTAL,
                centerX, baseY + rise * 0.8D, centerZ,
                2, 0.07D, 0.05D, 0.07D, 0.015D);
        if (t % 4 == 0) {
            serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                    centerX, baseY + rise, centerZ,
                    4, 0.18D, 0.3D, 0.18D, 0.02D);
        }
        if (t == 20 || t == 40) {
            serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS,
                    1.0F, t == 20 ? 1.0F : 1.4F);
        }
        if (t >= SummoningAltarBlock.RITUAL_TICKS) {
            finish(serverLevel, pos, altar);
        }
    }

    /** 仪式结束：祭坛消失，随后召唤幽冥之主。若 Boss 已存在则回退为未激活祭坛。 */
    private static void finish(ServerLevel level, BlockPos pos, SummoningAltarBlockEntity altar) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SummoningAltarBlock)
                || !state.getValue(SummoningAltarBlock.ACTIVATED)) {
            altar.clearRitual();
            return;
        }
        if (!YouMingTemple.findBosses(level).isEmpty() || altar.getSummoner() == null) {
            level.setBlock(pos, state.setValue(SummoningAltarBlock.ACTIVATED, false), Block.UPDATE_ALL);
            altar.clearRitual();
            return;
        }

        UUID summoner = altar.getSummoner();
        level.playSound(null, pos, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.0F, 0.75F);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL,
                pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D,
                120, 0.8D, 0.9D, 0.8D, 0.12D);
        level.sendParticles(ParticleTypes.PORTAL,
                pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                120, 0.6D, 0.8D, 0.6D, 0.08D);

        altar.clearRitual();
        // 先让祭坛消失，再生成幽冥之主。
        level.removeBlock(pos, false);
        YouMingTemple.spawnYouMingKing(level, pos, summoner);
        if (summoner != null) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(summoner);
            if (player != null) {
                player.sendOverlayMessage(Component.translatable(
                        "message.beingtowarddeath.youming_temple.boss_summoned"));
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(TAG_RITUAL_TICKS, ritualTicks);
        output.storeNullable(TAG_SUMMONER, UUIDUtil.CODEC, summoner);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ritualTicks = input.getIntOr(TAG_RITUAL_TICKS, 0);
        summoner = input.read(TAG_SUMMONER, UUIDUtil.CODEC).orElse(null);
        ritualActive = ritualTicks > 0;
    }
}
