package com.zhuchen.beingtowarddeath;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 「幽冥河滩」墓碑特征：在河岸地表生成进入幽冥神殿的墓碑。
 *
 * <p>稀有度按「网格」控制：世界被划分为边长为 {@code nether_riverbank_tombstone_cell}
 * （默认 1024 格，约等于群系沿河的一段）的网格，每个网格先按
 * {@code nether_riverbank_tombstone_chance}（默认 1.0，即必定生成）决定是否有墓碑，再由固定种子
 * 选出一列位于「河岸 + 群系气候范围」内的候选位置；只有包含该候选列的区块会真正放置墓碑，因此
 * <b>每个网格有且最多 1 个墓碑</b>，且结果只依赖世界坐标与配置，跨区块连续、可复现。
 *
 * <p>放置时在该区块内逐列校验：该列属于幽冥河滩群系、位于河岸、地表为灵魂土/灵魂沙/草方块、
 * 上方为空气且高于水面至少 1 格；取距候选列最近的合格列。墓碑不会替换植物、树木或水体，也不会悬空。
 */
public final class TombstoneFeature extends Feature<NoneFeatureConfiguration> {
    /** 网格选择与候选采样使用的固定种子。 */
    private static final long SEED_CELL_SELECT = 0x7B1D3C5E9F2A4860L;
    private static final long SEED_SAMPLE_X = 0x2545F4914F6CDD1DL;
    private static final long SEED_SAMPLE_Z = 0x9E3779B97F4A7C15L;
    /** 每个网格的候选采样次数；河岸约占网格面积的 10%～40%，512 次几乎必然命中。 */
    private static final int SAMPLE_ATTEMPTS = 512;
    /** 候选列距河缘的最小内缩（格），避免墓碑落在水线附近。 */
    private static final int BANK_INSET_MAX = 8;

    public TombstoneFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        int baseX = origin.getX() & ~15;
        int baseZ = origin.getZ() & ~15;

        int cell = Mth.clamp(BossConfig.NETHER_RIVERBANK_TOMBSTONE_CELL, 64, 8192);
        double chance = BossConfig.NETHER_RIVERBANK_TOMBSTONE_CHANCE;
        if (chance <= 0.0D) {
            return false;
        }
        if (chance > 1.0D) {
            chance = 1.0D;
        }

        int cellX = Math.floorDiv(baseX, cell);
        int cellZ = Math.floorDiv(baseZ, cell);
        if (hash01(cellX, cellZ, SEED_CELL_SELECT) >= chance) {
            return false;
        }

        Climate.Sampler sampler = NetherRiverbankWorldGeneration.sampler(level);
        int[] anchor = anchorColumn(cellX, cellZ, cell, sampler);
        if (anchor == null) {
            return false;
        }
        // 只有包含候选列的区块负责放置，保证每个网格最多一个墓碑。
        if ((anchor[0] & ~15) != baseX || (anchor[1] & ~15) != baseZ) {
            return false;
        }

        BlockState tombstone = BeingTowardDeath.TOMBSTONE.get().defaultBlockState();
        int waterY = BossConfig.NETHER_RIVERBANK_WATER_LEVEL;
        int maxY = level.getMaxY();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        // 在整个区块内寻找距候选列最近的合格列；区块内河岸面积足够，通常第一次就能成功。
        BlockPos best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (int x = baseX; x < baseX + 16; x++) {
            for (int z = baseZ; z < baseZ + 16; z++) {
                int order = Math.abs(x - anchor[0]) + Math.abs(z - anchor[1]);
                if (order >= bestDistance) {
                    continue;
                }
                if (!isBankColumn(x, z)) {
                    continue;
                }
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (top <= waterY + 1 || top >= maxY) {
                    continue;
                }
                cursor.set(x, top - 1, z);
                BlockState ground = level.getBlockState(cursor);
                if (!isSurfaceGround(ground) || !ground.getFluidState().isEmpty()) {
                    continue;
                }
                cursor.set(x, top, z);
                if (!level.getBlockState(cursor).isAir() || !level.getFluidState(cursor).isEmpty()) {
                    continue;
                }
                if (!NetherRiverbankBiome.is(level.getBiome(cursor))) {
                    continue;
                }
                bestDistance = order;
                best = new BlockPos(x, top, z);
            }
        }
        if (best != null) {
            level.setBlock(best, tombstone, 2);
            return true;
        }
        return false;
    }

    /** 网格内确定性候选列：取第一个位于河岸且落在群系气候范围内的采样点；没有则返回 {@code null}。 */
    private static int[] anchorColumn(int cellX, int cellZ, int cell, Climate.Sampler sampler) {
        int originX = cellX * cell;
        int originZ = cellZ * cell;
        for (int i = 0; i < SAMPLE_ATTEMPTS; i++) {
            int mixX = cellX * 97 + i;
            int mixZ = cellZ * 89 + i;
            int x = originX + Math.min(cell - 1, (int) Math.floor(hash01(mixX, mixZ, SEED_SAMPLE_X) * cell));
            int z = originZ + Math.min(cell - 1, (int) Math.floor(hash01(mixX, mixZ, SEED_SAMPLE_Z) * cell));
            if (!isBankColumn(x, z)) {
                continue;
            }
            if (sampler != null && !selectsBiomeAt(sampler, x, z)) {
                continue;
            }
            return new int[] { x, z };
        }
        return null;
    }

    /** 按群系选择完全相同的 quart 角点采样，判断该列是否落在幽冥河滩的气候与河流范围内。 */
    private static boolean selectsBiomeAt(Climate.Sampler sampler, int x, int z) {
        int quartX = QuartPos.fromBlock(x);
        int quartZ = QuartPos.fromBlock(z);
        int quartY = QuartPos.fromBlock(BossConfig.NETHER_RIVERBANK_WATER_LEVEL);
        int cornerX = QuartPos.toBlock(quartX);
        int cornerZ = QuartPos.toBlock(quartZ);
        return NetherRiverbankField.selectsBiome(sampler.sample(quartX, quartY, quartZ), cornerX, cornerZ);
    }

    /** 该列是否位于河岸（河道之外、河岸范围之内，且离水线有少量内缩）。 */
    private static boolean isBankColumn(int x, int z) {
        double distance = NetherRiverbankField.distance(x, z);
        int halfWidth = NetherRiverbankField.riverHalfWidth(x, z);
        int bankWidth = NetherRiverbankField.bankWidth(x, z);
        int inset = Math.min(BANK_INSET_MAX, Math.max(1, bankWidth / 4));
        return distance >= halfWidth + inset && distance <= halfWidth + bankWidth;
    }

    /** 墓碑可站立的地表方块（幽冥河滩的天然地表）。 */
    private static boolean isSurfaceGround(BlockState state) {
        return state.is(Blocks.SOUL_SOIL) || state.is(Blocks.SOUL_SAND) || state.is(Blocks.GRASS_BLOCK);
    }

    private static double hash01(int x, int z, long seed) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 11) * 0x1.0p-53;
    }

    /**
     * 在已加载的区块中寻找距 {@code center} 最近、且不超过 {@code radius} 格的墓碑。
     *
     * <p>先按区块 section 的方块调色板（{@code maybeHas}）快速排除不含墓碑的分段，
     * 只对可能含墓碑的分段逐格确认，因此代价与已加载区块数成正比而非与体积成正比。
     * 未加载的区块不会被读取，找不到时返回 {@code null}。
     */
    public static BlockPos findNearest(ServerLevel level, BlockPos center, int radius) {
        Block target = BeingTowardDeath.TOMBSTONE.get();
        int chunkRadius = (radius + 15) >> 4;
        int centerChunkX = SectionPos.blockToSectionCoord(center.getX());
        int centerChunkZ = SectionPos.blockToSectionCoord(center.getZ());
        BlockPos best = null;
        double bestDistanceSqr = (double) radius * (double) radius;
        for (int chunkX = centerChunkX - chunkRadius; chunkX <= centerChunkX + chunkRadius; chunkX++) {
            for (int chunkZ = centerChunkZ - chunkRadius; chunkZ <= centerChunkZ + chunkRadius; chunkZ++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    continue;
                }
                int minX = chunk.getPos().getMinBlockX();
                int minZ = chunk.getPos().getMinBlockZ();
                LevelChunkSection[] sections = chunk.getSections();
                for (int index = 0; index < sections.length; index++) {
                    LevelChunkSection section = sections[index];
                    if (section == null || section.hasOnlyAir()
                            || !section.maybeHas(state -> state.is(target))) {
                        continue;
                    }
                    int baseY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
                    for (int localX = 0; localX < 16; localX++) {
                        for (int localZ = 0; localZ < 16; localZ++) {
                            for (int localY = 0; localY < 16; localY++) {
                                if (!section.getBlockState(localX, localY, localZ).is(target)) {
                                    continue;
                                }
                                BlockPos pos = new BlockPos(minX + localX, baseY + localY, minZ + localZ);
                                double distanceSqr = pos.distSqr(center);
                                if (distanceSqr <= bestDistanceSqr) {
                                    bestDistanceSqr = distanceSqr;
                                    best = pos;
                                }
                            }
                        }
                    }
                }
            }
        }
        return best;
    }
}
