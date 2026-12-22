package com.zhuchen.beingtowarddeath;

import java.util.EnumSet;

import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * 「幽冥河滩」世界生成辅助：在 Feature 中取得与群系选择一致的气候采样器、quart 对齐与高度图集合。
 *
 * <p>群系选择发生在 {@code MultiNoiseBiomeSource#getNoiseBiome}，其特征是按 quart 单元角点采样气候；
 * 地形与水潭特征需要读取同一个采样器、并按相同的 quart 角点坐标调用 {@link NetherRiverbankField}，
 * 才能保证「群系归属」与「地形改造」逐列一致，不污染相邻群系。
 *
 * <p>地形与水潭在各自阶段改写方块后，既需要重建 4 张最终高度图（供后续树木、彼岸花等特征使用），
 * 也需要同步重建 2 张世界生成高度图（{@code *_WG}，供同一装饰阶段稍后执行的结构定位使用），
 * 否则结构会以改造前的地形高度落位，出现悬空或埋入地下。
 */
public final class NetherRiverbankWorldGeneration {
    /** 装饰阶段开始时由原版 prime、供树木与地面特征使用的 4 张最终高度图。 */
    public static final EnumSet<Heightmap.Types> FINAL_HEIGHTMAPS = EnumSet.of(
            Heightmap.Types.WORLD_SURFACE,
            Heightmap.Types.MOTION_BLOCKING,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Heightmap.Types.OCEAN_FLOOR);
    /** 地形特征改写方块后需要重建的全部 6 张高度图（最终高度图 + 世界生成高度图）。 */
    public static final EnumSet<Heightmap.Types> ALL_HEIGHTMAPS = EnumSet.of(
            Heightmap.Types.WORLD_SURFACE,
            Heightmap.Types.MOTION_BLOCKING,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Heightmap.Types.OCEAN_FLOOR,
            Heightmap.Types.WORLD_SURFACE_WG,
            Heightmap.Types.OCEAN_FLOOR_WG);

    private NetherRiverbankWorldGeneration() {
    }

    /** 取得当前世界生成使用的气候采样器；不在世界生成区域 {@link WorldGenRegion} 内时返回 {@code null}。 */
    public static Climate.Sampler sampler(WorldGenLevel level) {
        if (level instanceof WorldGenRegion region) {
            ServerChunkCache chunkCache = region.getLevel().getChunkSource();
            if (chunkCache == null) {
                return null;
            }
            return chunkCache.randomState().sampler();
        }
        return null;
    }

    /** 某方块坐标所属 quart 单元的起始方块坐标（群系选择以此角点做水平判定）。 */
    public static int quartOrigin(int blockCoord) {
        return QuartPos.toBlock(QuartPos.fromBlock(blockCoord));
    }
}
