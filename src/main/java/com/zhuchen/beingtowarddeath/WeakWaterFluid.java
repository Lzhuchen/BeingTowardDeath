package com.zhuchen.beingtowarddeath;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidType;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * 弱水：灰色、非水标签液体。
 *
 * <p>流淌范围同水；速度更快；无浮力；不推动实体/物品；不能游泳；仍可窒息；不灭火；
 * 不减免摔落；不形成气泡柱；不与水/熔岩反应；可装桶。
 */
public abstract class WeakWaterFluid extends FlowingFluid {
    public static final int FLOW_TICK_DELAY = 1; // 水为 5，弱水更快

    @Override
    public Fluid getFlowing() {
        return BeingTowardDeath.FLOWING_WEAK_WATER.get();
    }

    @Override
    public Fluid getSource() {
        return BeingTowardDeath.WEAK_WATER.get();
    }

    @Override
    public Item getBucket() {
        return BeingTowardDeath.WEAK_WATER_BUCKET.get();
    }

    @Override
    public @Nullable ParticleOptions getDripParticle() {
        return null;
    }

    @Override
    public FluidType getFluidType() {
        return BeingTowardDeath.WEAK_WATER_TYPE.get();
    }

    @Override
    protected boolean canConvertToSource(ServerLevel level) {
        return false;
    }

    @Override
    protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        // 不与其他方块反应；不破坏方块。
    }

    @Override
    public int getSlopeFindDistance(LevelReader level) {
        return 4; // 同水
    }

    @Override
    public int getDropOff(LevelReader level) {
        return 1; // 同水
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return FLOW_TICK_DELAY;
    }

    /** 不会破坏/替换任何方块；只允许流入空气或更新自身弱水。 */
    @Override
    protected void spreadTo(LevelAccessor level, BlockPos pos, BlockState state, Direction direction, FluidState target) {
        if (!state.isAir() && !isSame(state.getFluidState().getType())) {
            return;
        }
        super.spreadTo(level, pos, state, direction, target);
    }

    @Override
    public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid other, Direction direction) {
        // 不与水/熔岩或其他流体反应；不被其他流体取代；不替换其他流体。
        if (other == Fluids.WATER || other == Fluids.FLOWING_WATER
                || other == Fluids.LAVA || other == Fluids.FLOWING_LAVA) {
            return false;
        }
        return false;
    }

    @Override
    public boolean isSame(Fluid other) {
        return other == BeingTowardDeath.WEAK_WATER.get()
                || other == BeingTowardDeath.FLOWING_WEAK_WATER.get();
    }

    @Override
    public BlockState createLegacyBlock(FluidState fluidState) {
        return BeingTowardDeath.WEAK_WATER_BLOCK.get().defaultBlockState()
                .setValue(LiquidBlock.LEVEL, getLegacyLevel(fluidState));
    }

    @Override
    protected float getExplosionResistance() {
        return 100.0F;
    }

    @Override
    public Optional<SoundEvent> getPickupSound() {
        return Optional.of(SoundEvents.BUCKET_FILL);
    }

    public static final class Flowing extends WeakWaterFluid {
        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(FluidState fluidState) {
            return fluidState.getValue(LEVEL);
        }

        @Override
        public boolean isSource(FluidState fluidState) {
            return false;
        }
    }

    public static final class Source extends WeakWaterFluid {
        @Override
        public int getAmount(FluidState fluidState) {
            return 8;
        }

        @Override
        public boolean isSource(FluidState fluidState) {
            return true;
        }
    }
}
