package com.zhuchen.beingtowarddeath;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 「幽冥河滩」完整地形特征（位于 {@code RAW_GENERATION} 阶段，每个受影响区块执行一次）。
 *
 * <p>按 quart 单元采样气候，与 {@code MultiNoiseBiomeSourceMixin} 的群系选择使用同一套判定；
 * 通过判定的列再按 {@link NetherRiverbankField} 计算到河道中心线的距离并重写整根地形柱：
 * <ul>
 *   <li>河道（{@code d <= 河半宽}）：河床为向下凹的宽浅槽，最深处由配置的河深噪声决定；
 *       河床表土灵魂土，水体直接填入弱水（直接放置已注册的弱水方块，不引入新流体）。</li>
 *   <li>河岸（河半宽 &lt; {@code d <= 河半宽 + 河岸宽度}，默认两侧各 50～100 格、沿河随机变化）：
 *       高度由水面平滑抬升至陆地高度，表土默认灵魂土；仅紧邻河流的窄带保留灵魂沙，
 *       河岸其它位置按固定种子出现小范围灵魂沙斑块。</li>
 *   <li>陆地：地表高度由低频噪声决定并落在配置的 Y 区间（默认 60～80，且始终高于水面至少 2 格），
 *       表土默认草方块、下方灵魂土，地表层总厚度默认 5 格；陆地上也按固定种子小范围分布灵魂沙斑块。</li>
 *   <li>自然过渡：河岸外侧 {@code nether_riverbank_edge_blend} 格内高度向原版地形平滑混合；
 *       气候区间边缘 {@code nether_riverbank_climate_feather} 范围内同样向原版地形与地下渐变，
 *       避免在气候边界形成断崖。</li>
 *   <li>地下：地表层以下 5～8 层天然岩石替换为玄武岩；再往下有限深度内把自然石/土转换为灵魂土，
 *       洞穴空气、流体与矿石原样保留；全列零散的沙子/红沙/沙砾替换为灵魂沙
 *       （仅在本群系内、仅在地形生成阶段完成一次）。</li>
 *   <li>清理：改写后高于新地表的旧地形/旧水体清除为空气，新地表高于旧地形处补填灵魂土以免悬空。</li>
 * </ul>
 * 全部计算只依赖世界坐标与配置，因此跨区块边界连续、确定可复现；不做多阶段全区块重复扫描。
 */
public final class NetherRiverbankTerrainFeature extends Feature<NoneFeatureConfiguration> {
    public NetherRiverbankTerrainFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        Climate.Sampler sampler = NetherRiverbankWorldGeneration.sampler(level);
        if (sampler == null) {
            return false;
        }
        BlockPos origin = context.origin();
        int baseX = origin.getX() & ~15;
        int baseZ = origin.getZ() & ~15;
        BlockState soulSoil = Blocks.SOUL_SOIL.defaultBlockState();
        BlockState soulSand = Blocks.SOUL_SAND.defaultBlockState();
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockState basalt = Blocks.BASALT.defaultBlockState();
        BlockState weakWater = BeingTowardDeath.WEAK_WATER_BLOCK.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        int minY = level.getMinY();
        int maxY = level.getMaxY();
        int waterY = Mth.clamp(BossConfig.NETHER_RIVERBANK_WATER_LEVEL, minY + 1, maxY - 1);
        int thickness = Math.max(1, BossConfig.NETHER_RIVERBANK_SURFACE_LAYER_THICKNESS);
        int subsurface = Math.max(0, BossConfig.NETHER_RIVERBANK_SUBSURFACE_DEPTH);
        int edgeBlend = Math.max(1, BossConfig.NETHER_RIVERBANK_EDGE_BLEND);
        int riverSoulSandWidth = Math.max(0, BossConfig.NETHER_RIVERBANK_RIVER_SOUL_SAND_WIDTH);
        int quartY = QuartPos.fromBlock(waterY);
        boolean changed = false;

        // 按 quart 单元采样气候，与 MultiNoiseBiomeSourceMixin 的群系选择一一对应。
        for (int qx = 0; qx < 4; qx++) {
            int quartX = QuartPos.fromBlock(baseX + qx * 4);
            int cornerX = QuartPos.toBlock(quartX);
            for (int qz = 0; qz < 4; qz++) {
                int quartZ = QuartPos.fromBlock(baseZ + qz * 4);
                int cornerZ = QuartPos.toBlock(quartZ);
                Climate.TargetPoint target = sampler.sample(quartX, quartY, quartZ);
                if (!NetherRiverbankField.selectsBiome(target, cornerX, cornerZ)) {
                    continue;
                }
                double climateFactor = NetherRiverbankField.climateBlend(target);
                if (climateFactor <= 0.001D) {
                    continue;
                }
                for (int dx = 0; dx < 4; dx++) {
                    int x = cornerX + dx;
                    for (int dz = 0; dz < 4; dz++) {
                        int z = cornerZ + dz;
                        double dist = NetherRiverbankField.distance(x, z);
                        int halfWidth = NetherRiverbankField.riverHalfWidth(x, z);
                        int bankWidth = NetherRiverbankField.bankWidth(x, z);
                        int innerLimit = halfWidth + bankWidth;
                        if (dist > innerLimit + edgeBlend) {
                            continue;
                        }
                        double edgeFactor = dist <= innerLimit
                                ? 1.0D
                                : 1.0D - smoothstep(Mth.clamp((dist - innerLimit) / edgeBlend, 0.0D, 1.0D));
                        double blend = Math.min(climateFactor, edgeFactor);
                        if (blend <= 0.001D) {
                            continue;
                        }

                        int oldSolidTop = Mth.clamp(level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1,
                                minY, maxY);
                        int oldSurfaceTop = Mth.clamp(
                                Math.max(oldSolidTop, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1),
                                minY, maxY);

                        int landY = NetherRiverbankField.landSurfaceY(x, z);
                        boolean river = dist <= halfWidth;
                        boolean bank = !river && dist <= innerLimit;
                        boolean soulSandPatch = NetherRiverbankField.isSurfaceSoulSandPatch(x, z);
                        int shapedTop;
                        BlockState topState;
                        if (river) {
                            int depth = NetherRiverbankField.riverDepth(x, z);
                            double t = halfWidth <= 0 ? 1.0D : Mth.clamp(dist / halfWidth, 0.0D, 1.0D);
                            double depthHere = 1.0D + (depth - 1.0D) * (1.0D - t * t);
                            shapedTop = (int) Math.round(waterY - depthHere);
                            if (shapedTop > waterY - 1) {
                                shapedTop = waterY - 1;
                            }
                            topState = soulSoil;
                        } else if (bank) {
                            double t = bankWidth <= 0 ? 1.0D : Mth.clamp((dist - halfWidth) / bankWidth, 0.0D, 1.0D);
                            shapedTop = (int) Math.round(waterY + (landY - waterY) * smoothstep(t));
                            if (shapedTop < waterY) {
                                shapedTop = waterY;
                            }
                            // 河岸大部分改为灵魂土，仅近河窄带与零散斑块保留灵魂沙。
                            topState = soulSoil;
                        } else {
                            shapedTop = landY;
                            topState = grass;
                        }

                        int targetTop = blend >= 1.0D
                                ? shapedTop
                                : oldSolidTop + (int) Math.round((shapedTop - oldSolidTop) * blend);
                        targetTop = Mth.clamp(targetTop, minY + 1, maxY - 1);
                        boolean submerged = targetTop < waterY;
                        if (submerged) {
                            // 河床或过渡到低洼处的水下地表统一为灵魂土，避免草/灵魂沙泡在水下。
                            topState = soulSoil;
                        } else if (river) {
                            // 河道位于气候/边缘羽化区时可能被抬升到水面以上；此时按陆地处理，
                            // 顶层生成草方块，并允许零散灵魂沙斑块。
                            topState = soulSandPatch ? soulSand : grass;
                        } else if (bank) {
                            // 仅紧邻河流的窄带保留灵魂沙，其余河岸为灵魂土；河岸上的小斑块仍可出现。
                            topState = dist <= halfWidth + riverSoulSandWidth || soulSandPatch
                                    ? soulSand
                                    : soulSoil;
                        } else if (soulSandPatch) {
                            // 陆地上小范围分布的灵魂沙斑块，其余保持草方块。
                            topState = soulSand;
                        }

                        int layerBottom = targetTop - (thickness - 1);
                        int convertBottom = layerBottom - (int) Math.round(subsurface * blend);
                        int basaltThickness = (int) Math.round(
                                NetherRiverbankField.basaltLayerThickness(x, z) * blend);
                        int basaltTop = layerBottom - 1;
                        int basaltBottom = basaltTop - basaltThickness + 1;
                        int scanTop = Math.max(targetTop, oldSurfaceTop);
                        boolean columnChanged = false;

                        for (int y = scanTop; y >= minY; y--) {
                            cursor.set(x, y, z);
                            BlockState state = level.getBlockState(cursor);
                            BlockState replacement = null;
                            if (y > targetTop) {
                                // 清除高出的旧地形、旧植物与旧水体，避免悬空或残留。
                                if (!state.isAir()) {
                                    replacement = air;
                                }
                            } else if (y == targetTop) {
                                if (!state.equals(topState)) {
                                    replacement = topState;
                                }
                            } else if (y >= layerBottom) {
                                // 地表层内部（默认 5 格）全部为灵魂土，封住浅层洞穴/含水层。
                                if (!state.is(Blocks.SOUL_SOIL)) {
                                    replacement = soulSoil;
                                }
                            } else if (y <= basaltTop && y >= basaltBottom) {
                                // 地表层以下 5～8 层岩石替换为玄武岩；新填方区域同样保持该地层。
                                // 洞穴空气、流体与矿石不替换；非岩石的天然土/沙仍按原有规则处理。
                                if (y > oldSolidTop) {
                                    if (!state.is(Blocks.BASALT)) {
                                        replacement = basalt;
                                    }
                                } else if (isRock(state)) {
                                    replacement = basalt;
                                } else if (isSandOrGravel(state)) {
                                    replacement = soulSand;
                                } else if (y >= convertBottom && isNaturalTerrain(state)) {
                                    replacement = soulSoil;
                                }
                            } else if (y > oldSolidTop) {
                                // 新地表高于旧地形时补填实心灵魂土，保证不出现悬空地层。
                                if (!state.is(Blocks.SOUL_SOIL)) {
                                    replacement = soulSoil;
                                }
                            } else if (y >= convertBottom) {
                                if (isSandOrGravel(state)) {
                                    replacement = soulSand;
                                } else if (isNaturalTerrain(state)) {
                                    replacement = soulSoil;
                                }
                            } else if (isSandOrGravel(state)) {
                                replacement = soulSand;
                            }
                            if (replacement != null && !replacement.equals(state)) {
                                level.setBlock(cursor, replacement, 2);
                                columnChanged = true;
                            }
                        }
                        if (submerged) {
                            for (int y = targetTop + 1; y <= waterY; y++) {
                                cursor.set(x, y, z);
                                if (!level.getBlockState(cursor).is(BeingTowardDeath.WEAK_WATER_BLOCK.get())) {
                                    level.setBlock(cursor, weakWater, 2);
                                    columnChanged = true;
                                }
                            }
                        }
                        if (columnChanged) {
                            changed = true;
                        }
                    }
                }
            }
        }
        if (changed) {
            ChunkAccess chunk = level.getChunk(SectionPos.blockToSectionCoord(baseX),
                    SectionPos.blockToSectionCoord(baseZ));
            if (chunk != null) {
                Heightmap.primeHeightmaps(chunk, NetherRiverbankWorldGeneration.ALL_HEIGHTMAPS);
            }
        }
        return changed;
    }

    private static double smoothstep(double t) {
        return t * t * (3.0D - 2.0D * t);
    }

    /** 群系内需要替换为灵魂沙的天然沙质方块。 */
    static boolean isSandOrGravel(BlockState state) {
        return state.is(Blocks.SAND) || state.is(Blocks.RED_SAND) || state.is(Blocks.GRAVEL);
    }

    /** 地表层以下需要替换为玄武岩的天然岩石方块（不含矿石、泥土、沙砾与洞穴空气/流体）。 */
    static boolean isRock(BlockState state) {
        Block block = state.getBlock();
        return block == Blocks.STONE
                || block == Blocks.DEEPSLATE
                || block == Blocks.GRANITE
                || block == Blocks.DIORITE
                || block == Blocks.ANDESITE
                || block == Blocks.TUFF
                || block == Blocks.CALCITE
                || block == Blocks.DRIPSTONE_BLOCK
                || block == Blocks.SANDSTONE
                || block == Blocks.RED_SANDSTONE
                || block == Blocks.TERRACOTTA;
    }

    /** 自然地下方块白名单：只转换这些方块为灵魂土/灵魂沙，保留空气、流体、矿石与人工建筑方块。 */
    static boolean isNaturalTerrain(BlockState state) {
        Block block = state.getBlock();
        return block == Blocks.STONE
                || block == Blocks.DEEPSLATE
                || block == Blocks.GRANITE
                || block == Blocks.DIORITE
                || block == Blocks.ANDESITE
                || block == Blocks.TUFF
                || block == Blocks.CALCITE
                || block == Blocks.DRIPSTONE_BLOCK
                || block == Blocks.DIRT
                || block == Blocks.COARSE_DIRT
                || block == Blocks.ROOTED_DIRT
                || block == Blocks.GRASS_BLOCK
                || block == Blocks.PODZOL
                || block == Blocks.MYCELIUM
                || block == Blocks.MUD
                || block == Blocks.CLAY
                || block == Blocks.SANDSTONE
                || block == Blocks.RED_SANDSTONE
                || block == Blocks.TERRACOTTA;
    }
}
