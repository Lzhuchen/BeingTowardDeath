package com.zhuchen.beingtowarddeath;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 「幽冥河滩」独立水潭特征（位于 {@code LAKES} 阶段，紧跟完整地形特征之后）。
 *
 * <p>每个区块按世界种子与区块坐标确定性地尝试一次：以 {@code nether_riverbank_pond_chance}
 * 的概率决定是否生成；水潭严格限制在单个区块内，避免跨区块写入冲突。生成前先完整检查：
 * <ul>
 *   <li>足迹（水面 + 边缘环）每一列都必须位于幽冥河滩群系的稳定选择范围内；</li>
 *   <li>避开河道（到河道中心线距离大于河半宽 + 1.5 格），水潭可与河流不连通；</li>
 *   <li>地表必须是干燥的天然陆地（群系地形特征已布置的草方块/灵魂沙/灵魂土等），
 *       顶部无流体或其它覆盖物，高于河面至少 2 格，且足迹内高差不超过配置上限。</li>
 * </ul>
 * 任一条件不满足则整个水潭放弃，不改动任何方块。通过检查后：
 * <ul>
 *   <li>水面轮廓由半径与两组随角度变化的谐波决定，形成不规则形状；</li>
 *   <li>逐列深度由配置区间随机取值并向边缘变浅，池底为灵魂沙，池底下方以灵魂土封底防止漏水；</li>
 *   <li>水体全部使用已注册的弱水方块（与河流同一弱水），不新增流体；</li>
 *   <li>水潭外圈为灵魂沙（内环）到灵魂土（外环）的过渡边缘，高度保持不变。</li>
 * </ul>
 * 最后重新 prime 本区块的全部 6 张高度图（最终高度图 + 世界生成高度图），
 * 保证后续树木、彼岸花与结构定位使用正确的地表高度。
 */
public final class NetherPondFeature extends Feature<NoneFeatureConfiguration> {
    /** 水潭中心到区块边界必须保留的最小余量，保证水潭完全落在当前区块内。 */
    private static final int MAX_EXTENT = 7;

    public NetherPondFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        Climate.Sampler sampler = NetherRiverbankWorldGeneration.sampler(level);
        if (sampler == null) {
            return false;
        }
        double chance = BossConfig.NETHER_RIVERBANK_POND_CHANCE;
        if (chance <= 0.0D) {
            return false;
        }
        BlockPos origin = context.origin();
        int baseX = origin.getX() & ~15;
        int baseZ = origin.getZ() & ~15;
        int chunkX = baseX >> 4;
        int chunkZ = baseZ >> 4;

        long seed = level.getSeed()
                ^ chunkX * 0x9E3779B97F4A7C15L
                ^ chunkZ * 0xC2B2AE3D27D4EB4FL
                ^ 0x504F4E4453454544L;
        RandomSource random = RandomSource.create(seed);
        if (random.nextDouble() >= chance) {
            return false;
        }

        int edgeWidth = Mth.clamp(BossConfig.NETHER_RIVERBANK_POND_EDGE_WIDTH, 1, 4);
        int maxRadius = Math.max(1, MAX_EXTENT - edgeWidth);
        int radiusMin = Mth.clamp(Math.min(BossConfig.NETHER_RIVERBANK_POND_RADIUS_MIN,
                BossConfig.NETHER_RIVERBANK_POND_RADIUS_MAX), 1, maxRadius);
        int radiusMax = Mth.clamp(Math.max(BossConfig.NETHER_RIVERBANK_POND_RADIUS_MIN,
                BossConfig.NETHER_RIVERBANK_POND_RADIUS_MAX), radiusMin, maxRadius);
        int radius = Mth.nextInt(random, radiusMin, radiusMax);
        int depthMin = Math.max(1, Math.min(BossConfig.NETHER_RIVERBANK_POND_DEPTH_MIN,
                BossConfig.NETHER_RIVERBANK_POND_DEPTH_MAX));
        int depthMax = Math.max(depthMin, Math.max(BossConfig.NETHER_RIVERBANK_POND_DEPTH_MIN,
                BossConfig.NETHER_RIVERBANK_POND_DEPTH_MAX));
        int depth = Mth.nextInt(random, depthMin, depthMax);
        int maxSlope = Math.max(0, BossConfig.NETHER_RIVERBANK_POND_MAX_SLOPE);

        int extent = radius + edgeWidth;
        int margin = Math.min(extent, MAX_EXTENT);
        int centerX = baseX + margin + random.nextInt(16 - margin * 2);
        int centerZ = baseZ + margin + random.nextInt(16 - margin * 2);
        double phase1 = random.nextDouble() * Math.PI * 2.0D;
        double phase2 = random.nextDouble() * Math.PI * 2.0D;

        int minY = level.getMinY();
        int maxY = level.getMaxY();
        int waterY = Mth.clamp(BossConfig.NETHER_RIVERBANK_WATER_LEVEL, minY + 2, maxY - 2);
        int quartY = QuartPos.fromBlock(waterY);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        // 第一遍：完整校验群系选择、与河流的距离、地表状态与坡度；不通过则整体放弃。
        int side = extent * 2 + 1;
        byte[][] kinds = new byte[side][side];
        int[][] groundTops = new int[side][side];
        int minTop = Integer.MAX_VALUE;
        int maxTop = Integer.MIN_VALUE;
        boolean hasWater = false;
        boolean hasRim = false;
        for (int dx = -extent; dx <= extent; dx++) {
            int x = centerX + dx;
            for (int dz = -extent; dz <= extent; dz++) {
                int z = centerZ + dz;
                double dist = Math.sqrt((double) dx * dx + (double) dz * dz);
                double angle = dist < 1.0E-6D ? 0.0D : Math.atan2(dz, dx);
                double waterRadius = radius * radiusFactor(angle, phase1, phase2);
                boolean water = dist <= waterRadius;
                boolean rim = !water && dist <= waterRadius + edgeWidth;
                if (!water && !rim) {
                    continue;
                }
                Climate.TargetPoint target = sampler.sample(QuartPos.fromBlock(x), quartY, QuartPos.fromBlock(z));
                if (!NetherRiverbankField.selectsBiome(target,
                        NetherRiverbankWorldGeneration.quartOrigin(x),
                        NetherRiverbankWorldGeneration.quartOrigin(z))) {
                    return false;
                }
                if (NetherRiverbankField.climateBlend(target) < 0.5D) {
                    return false;
                }
                int halfWidth = NetherRiverbankField.riverHalfWidth(x, z);
                if (NetherRiverbankField.distance(x, z) <= halfWidth + 1.5D) {
                    return false;
                }
                int groundTop = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
                int surfaceTop = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                if (groundTop < minY + 2 || groundTop > maxY - 2) {
                    return false;
                }
                if (surfaceTop != groundTop) {
                    return false;
                }
                if (groundTop <= waterY + 1) {
                    return false;
                }
                BlockState topState = level.getBlockState(cursor.set(x, groundTop, z));
                if (!isPondGround(topState)) {
                    return false;
                }
                kinds[dx + extent][dz + extent] = (byte) (water ? 1 : 2);
                groundTops[dx + extent][dz + extent] = groundTop;
                if (groundTop < minTop) {
                    minTop = groundTop;
                }
                if (groundTop > maxTop) {
                    maxTop = groundTop;
                }
                if (water) {
                    hasWater = true;
                } else {
                    hasRim = true;
                }
            }
        }
        if (!hasWater || !hasRim) {
            return false;
        }
        if (maxTop - minTop > maxSlope) {
            return false;
        }

        // 封闭性校验：池水与边缘环下方的天然地层必须连续实心，不能有洞穴空气、流体或
        // 其它可被水穿过的方块；否则弱水会从池壁/池底横向漏入洞穴。任一列不满足则放弃整个水潭。
        // 水潭水面与河流、原版海平面统一：最顶层弱水方块为 waterY（默认 Y=62），
        // 其上表面 Y=waterY+1（默认 63）与原版海平面平齐。
        int waterSurface = waterY;
        int sealBottom = Math.max(minY + 1, waterSurface - depth - 2);
        for (int dx = -extent; dx <= extent; dx++) {
            int x = centerX + dx;
            for (int dz = -extent; dz <= extent; dz++) {
                if (kinds[dx + extent][dz + extent] == 0) {
                    continue;
                }
                int z = centerZ + dz;
                int groundTop = groundTops[dx + extent][dz + extent];
                for (int y = groundTop - 1; y >= sealBottom; y--) {
                    BlockState state = level.getBlockState(cursor.set(x, y, z));
                    if (state.isAir() || !state.getFluidState().isEmpty() || !state.blocksMotion()) {
                        return false;
                    }
                }
            }
        }

        BlockState soulSand = Blocks.SOUL_SAND.defaultBlockState();
        BlockState soulSoil = Blocks.SOUL_SOIL.defaultBlockState();
        BlockState weakWater = BeingTowardDeath.WEAK_WATER_BLOCK.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        boolean changed = false;

        // 第二遍：在已确认安全的水潭足迹内塑造池底、弱水与灵魂沙/灵魂土边缘。
        for (int dx = -extent; dx <= extent; dx++) {
            int x = centerX + dx;
            for (int dz = -extent; dz <= extent; dz++) {
                int z = centerZ + dz;
                byte kind = kinds[dx + extent][dz + extent];
                if (kind == 0) {
                    continue;
                }
                double dist = Math.sqrt((double) dx * dx + (double) dz * dz);
                double angle = dist < 1.0E-6D ? 0.0D : Math.atan2(dz, dx);
                double waterRadius = radius * radiusFactor(angle, phase1, phase2);
                int groundTop = groundTops[dx + extent][dz + extent];
                if (kind == 2) {
                    // 内环灵魂沙、外环灵魂土，保持原有高度作为天然池沿。
                    BlockState rimState = dist - waterRadius <= 1.0D ? soulSand : soulSoil;
                    cursor.set(x, groundTop, z);
                    if (!level.getBlockState(cursor).equals(rimState)) {
                        level.setBlock(cursor, rimState, 2);
                        changed = true;
                    }
                    continue;
                }

                double t = waterRadius <= 0.0D ? 1.0D : Mth.clamp(dist / waterRadius, 0.0D, 1.0D);
                int depthHere = Math.max(1, (int) Math.round(1.0D + (depth - 1.0D) * (1.0D - t * t)));
                int bedTop = Math.max(minY + 1, waterSurface - depthHere);

                // 清除水面上方的旧地形，使水面暴露。
                for (int y = waterSurface + 1; y <= groundTop; y++) {
                    cursor.set(x, y, z);
                    if (!level.getBlockState(cursor).isAir()) {
                        level.setBlock(cursor, air, 2);
                        changed = true;
                    }
                }
                // 池底下方至少 2 格灵魂土封底；若原地面低于池底，则把空隙补成灵魂土避免悬空。
                // 已有的玄武岩带同样是不透水的实心方块，保留它以维持群系地下的连续岩层。
                int supportStart = Math.min(groundTop + 1, bedTop - 2);
                for (int y = Math.max(minY + 1, supportStart); y < bedTop; y++) {
                    cursor.set(x, y, z);
                    BlockState supportState = level.getBlockState(cursor);
                    if (!supportState.equals(soulSoil) && !supportState.is(Blocks.BASALT)) {
                        level.setBlock(cursor, soulSoil, 2);
                        changed = true;
                    }
                }
                cursor.set(x, bedTop, z);
                if (!level.getBlockState(cursor).equals(soulSand)) {
                    level.setBlock(cursor, soulSand, 2);
                    changed = true;
                }
                // 弱水填充池底以上至水面。
                for (int y = bedTop + 1; y <= waterSurface; y++) {
                    cursor.set(x, y, z);
                    if (!level.getBlockState(cursor).is(BeingTowardDeath.WEAK_WATER_BLOCK.get())) {
                        level.setBlock(cursor, weakWater, 2);
                        changed = true;
                    }
                }
            }
        }
        if (changed) {
            ChunkAccess chunk = level.getChunk(chunkX, chunkZ);
            if (chunk != null) {
                Heightmap.primeHeightmaps(chunk, NetherRiverbankWorldGeneration.ALL_HEIGHTMAPS);
            }
        }
        return changed;
    }

    /** 不规则水潭边缘的角度半径系数，范围约 [0.76, 1.0]，保证水面不超过配置半径。 */
    private static double radiusFactor(double angle, double phase1, double phase2) {
        double first = 0.5D + 0.5D * Math.sin(2.0D * angle + phase1);
        double second = 0.5D + 0.5D * Math.sin(3.0D * angle + phase2);
        return 0.76D + 0.14D * first + 0.10D * second;
    }

    /** 水潭只生成在天然陆地表面，不覆盖人工方块、流体或其它结构方块。 */
    private static boolean isPondGround(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.SOUL_SAND)
                || state.is(Blocks.SOUL_SOIL)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.STONE)
                || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.TUFF)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.SAND)
                || state.is(Blocks.RED_SAND);
    }
}
