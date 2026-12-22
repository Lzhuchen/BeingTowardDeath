package com.zhuchen.beingtowarddeath;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 将幽冥河滩群系中的水源方块替换为弱水（兜底阶段）。
 *
 * <p>主河流与水潭已由 {@code nether_riverbank_terrain}、{@code nether_pond} 直接放置弱水；
 * 本特征位于世界装饰的最后阶段（{@code top_layer_modification}），按区块执行一次，
 * 遍历该区块全部 16×16 列，把群系属于「幽冥河滩」且仍为 {@code minecraft:water} 的水源方块
 * 替换为弱水，用于覆盖泉水（spring_water）、地下水含水层等其它来源的水源。
 * 仅替换水源方块，不改变流动水逻辑；不触碰其它群系，也不触碰玩家放置的水。
 */
public final class WeakWaterReplacerFeature extends Feature<NoneFeatureConfiguration> {
    public WeakWaterReplacerFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        int baseX = origin.getX() & ~15;
        int baseZ = origin.getZ() & ~15;
        BlockState weakWater = BeingTowardDeath.WEAK_WATER_BLOCK.get().defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int minY = level.getMinY();
        int maxY = level.getMaxY();
        boolean changed = false;

        for (int dx = 0; dx < 16; dx++) {
            int x = baseX + dx;
            for (int dz = 0; dz < 16; dz++) {
                int z = baseZ + dz;
                // 使用最终 WORLD_SURFACE 高度图（地形/水潭特征改写后已重新 prime），并兼容 WG 原始高度。
                int topY = Math.min(maxY, Math.max(
                        level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z),
                        level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z)));
                for (int y = minY; y <= topY; y++) {
                    cursor.set(x, y, z);
                    BlockState state = level.getBlockState(cursor);
                    if (!state.is(Blocks.WATER) || !state.getFluidState().isSource()) {
                        continue;
                    }
                    if (!NetherRiverbankBiome.is(level.getBiome(cursor))) {
                        continue;
                    }
                    level.setBlock(cursor, weakWater, 2);
                    changed = true;
                }
            }
        }
        return changed;
    }
}
