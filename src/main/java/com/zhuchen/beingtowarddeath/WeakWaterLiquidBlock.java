package com.zhuchen.beingtowarddeath;

import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * 弱水方块：不可阻挡，可替换；站在其中跳跃大幅削弱。
 */
public final class WeakWaterLiquidBlock extends LiquidBlock {
    public WeakWaterLiquidBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    public float getJumpFactor() {
        return 0.1F; // 大幅削弱跳跃；对标细雪
    }

    @Override
    public float getSpeedFactor() {
        return 1.0F;
    }
}
