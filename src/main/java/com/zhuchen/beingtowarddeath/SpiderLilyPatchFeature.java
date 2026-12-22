package com.zhuchen.beingtowarddeath;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 「幽冥河滩」彼岸花簇特征（每个受影响区块执行一次）。
 *
 * <p>与直接使用 {@code simple_block + random_offset} 不同，本特征对每个候选位置都按
 * 实际列重新读取当地地表高度，只在真正可支撑彼岸花的方块正上方一格放置，
 * 并且只在当前区块范围内写入，避免跨区块装饰顺序导致下方支撑方块被后续地形/水潭改动，
 * 从而杜绝悬空彼岸花。
 *
 * <p>分布按世界种子与区块坐标确定性生成：每个区块尝试若干个小簇，每簇在中心附近
 * 少量聚集；水体、河道内、非幽冥河滩群系、非天然可支撑地表都会被跳过。
 */
public final class SpiderLilyPatchFeature extends Feature<NoneFeatureConfiguration> {
    /** 每区块尝试的小簇数量。 */
    private static final int CLUSTER_ATTEMPTS = 8;

    public SpiderLilyPatchFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        int baseX = origin.getX() & ~15;
        int baseZ = origin.getZ() & ~15;
        int chunkX = baseX >> 4;
        int chunkZ = baseZ >> 4;

        long seed = level.getSeed()
                ^ chunkX * 0x9E3779B97F4A7C15L
                ^ chunkZ * 0xC2B2AE3D27D4EB4FL
                ^ 0x5350494445524C59L;
        RandomSource random = RandomSource.create(seed);

        BlockState lily = BeingTowardDeath.SPIDER_LILY.get().defaultBlockState();
        int maxY = level.getMaxY();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        boolean changed = false;

        for (int cluster = 0; cluster < CLUSTER_ATTEMPTS; cluster++) {
            int centerX = baseX + random.nextInt(16);
            int centerZ = baseZ + random.nextInt(16);
            int tries = 1 + random.nextInt(3);
            for (int attempt = 0; attempt < tries; attempt++) {
                // 三角形分布，范围 -2..2，让同一簇的彼岸花自然地向中心聚集。
                int offsetX = random.nextInt(3) - random.nextInt(3);
                int offsetZ = random.nextInt(3) - random.nextInt(3);
                int x = centerX + offsetX;
                int z = centerZ + offsetZ;
                if (x < baseX || x >= baseX + 16 || z < baseZ || z >= baseZ + 16) {
                    continue;
                }

                // 不进入河道中心线（水体与河床均跳过）。
                if (NetherRiverbankField.distance(x, z) <= NetherRiverbankField.riverHalfWidth(x, z)) {
                    continue;
                }

                // 以当前列实际最终高度为准：高度图返回最高阻挡/流体方块上方一格。
                int targetY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (targetY <= level.getMinY() + 1 || targetY >= maxY) {
                    continue;
                }
                cursor.set(x, targetY - 1, z);
                BlockState ground = level.getBlockState(cursor);
                if ((!ground.is(BlockTags.SUPPORTS_VEGETATION)
                        && !ground.is(Blocks.SOUL_SAND)
                        && !ground.is(Blocks.SOUL_SOIL))
                        || !ground.getFluidState().isEmpty()) {
                    continue;
                }
                cursor.set(x, targetY, z);
                if (!level.getBlockState(cursor).isAir() || !level.getFluidState(cursor).isEmpty()) {
                    continue;
                }
                if (!NetherRiverbankBiome.is(level.getBiome(cursor))) {
                    continue;
                }
                if (!lily.canSurvive(level, cursor)) {
                    continue;
                }
                level.setBlock(cursor, lily, 2);
                changed = true;
            }
        }
        return changed;
    }
}
