package com.zhuchen.beingtowarddeath;

import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Climate;

/**
 * 「幽冥河滩」的确定性二维河流场与地表噪声。
 *
 * <p>群系选择、地形整形、水潭避让都读取同一套函数，保证三处结果完全一致：
 * <ul>
 *   <li>{@link #field(double, double)}：两个八度的平滑值噪声，零等值线即河流中心线；</li>
 *   <li>{@link #distance(double, double)}：用 {@code |f| / |∇f|} 近似到零等值线的垂直距离（格）；</li>
 *   <li>{@link #riverHalfWidth(int, int)} / {@link #bankWidth(int, int)}：沿河缓慢变化的宽度；</li>
 *   <li>{@link #landSurfaceY(int, int)}：陆地地表目标高度（位于配置的 Y 区间内）。</li>
 * </ul>
 * 所有噪声只由固定常量种子与世界坐标决定，不使用世界种子，因此主线程与区块生成线程、
 * 服务端与客户端得到的形状一致；不同世界仍会因气候参数不同而出现位置不同。
 * 噪声尺度倍率由 {@code nether_riverbank_river_scale} 配置。
 */
public final class NetherRiverbankField {
    /** 河流中心线主八度基准边长（格）。 */
    private static final double CELL_MAIN = 1024.0D;
    /** 河流中心线细节八度基准边长（格），用于让河道弯曲、避免直线。 */
    private static final double CELL_DETAIL = 384.0D;
    /** 宽度/深度变化噪声的基准边长（格）。 */
    private static final double WIDTH_CELL = 512.0D;
    /** 陆地起伏噪声的主/细节基准边长（格）。 */
    private static final double LAND_CELL_MAIN = 384.0D;
    private static final double LAND_CELL_DETAIL = 128.0D;
    /** 到中心线距离的截断上限，避免零梯度处出现无穷大。 */
    private static final double MAX_DISTANCE = 512.0D;

    private static final long SEED_MAIN = 0x5EED0F70D1D0E5L;
    private static final long SEED_DETAIL = 0x1234ABCD5678EF90L;
    private static final long SEED_WIDTH_RIVER = 0x0F1E2D3C4B5A6978L;
    private static final long SEED_WIDTH_BANK = 0x8877665544332211L;
    private static final long SEED_DEPTH = 0x13579BDF2468ACE0L;
    private static final long SEED_LAND_MAIN = 0x6A09E667F3BCC909L;
    private static final long SEED_LAND_DETAIL = 0xBB67AE8584CAA73BL;
    /** 玄武岩层厚度噪声尺度（格）。 */
    private static final double BASALT_CELL = 128.0D;
    private static final long SEED_BASALT_THICKNESS = 0x243F6A8885A308D3L;
    /** 地表灵魂沙斑块：网格选择、中心与半径的固定种子。 */
    private static final long SEED_PATCH_SELECT = 0x13198A2E03707344L;
    private static final long SEED_PATCH_CENTER_X = 0xA4093822299F31D0L;
    private static final long SEED_PATCH_CENTER_Z = 0x082EFA98EC4E6C89L;
    private static final long SEED_PATCH_RADIUS = 0x452821E638D01377L;

    private NetherRiverbankField() {
    }

    /** 当前配置的噪声尺度倍率（限制在有效范围内）。 */
    private static double scale() {
        double scale = BossConfig.NETHER_RIVERBANK_RIVER_SCALE;
        return scale < 0.25D ? 0.25D : (scale > 4.0D ? 4.0D : scale);
    }

    /** 河流场取值，约在 [-1, 1]；零等值线为河道中心。 */
    public static double field(double x, double z) {
        double scale = scale();
        double mainCell = CELL_MAIN / scale;
        double detailCell = CELL_DETAIL / scale;
        return 0.7D * valueNoise(x / mainCell, z / mainCell, SEED_MAIN)
                + 0.3D * valueNoise(x / detailCell, z / detailCell, SEED_DETAIL);
    }

    /** 到河道中心线的近似垂直距离（格）。 */
    public static double distance(double x, double z) {
        double value = field(x, z);
        double gradientX = (field(x + 1.0D, z) - field(x - 1.0D, z)) * 0.5D;
        double gradientZ = (field(x, z + 1.0D) - field(x, z - 1.0D)) * 0.5D;
        double gradient = Math.sqrt(gradientX * gradientX + gradientZ * gradientZ);
        if (gradient < 1.0E-4D) {
            gradient = 1.0E-4D;
        }
        return Math.min(Math.abs(value) / gradient, MAX_DISTANCE);
    }

    /** 河道半宽（格），在配置区间内沿河缓慢变化。 */
    public static int riverHalfWidth(int x, int z) {
        double cell = WIDTH_CELL / scale();
        double t = clamp01((valueNoise(x / cell, z / cell, SEED_WIDTH_RIVER) + 1.0D) * 0.5D);
        int min = Math.min(BossConfig.NETHER_RIVERBANK_RIVER_HALF_WIDTH_MIN,
                BossConfig.NETHER_RIVERBANK_RIVER_HALF_WIDTH_MAX);
        int max = Math.max(BossConfig.NETHER_RIVERBANK_RIVER_HALF_WIDTH_MIN,
                BossConfig.NETHER_RIVERBANK_RIVER_HALF_WIDTH_MAX);
        return Mth.lerpInt((float) t, min, max);
    }

    /** 河岸扩展宽度（格），在配置区间内沿河缓慢变化。 */
    public static int bankWidth(int x, int z) {
        double cell = WIDTH_CELL / scale();
        double t = clamp01((valueNoise(x / cell, z / cell, SEED_WIDTH_BANK) + 1.0D) * 0.5D);
        int min = Math.min(BossConfig.NETHER_RIVERBANK_BANK_WIDTH_MIN,
                BossConfig.NETHER_RIVERBANK_BANK_WIDTH_MAX);
        int max = Math.max(BossConfig.NETHER_RIVERBANK_BANK_WIDTH_MIN,
                BossConfig.NETHER_RIVERBANK_BANK_WIDTH_MAX);
        return Mth.lerpInt((float) t, min, max);
    }

    /** 河心最大水深（格），在配置区间内沿河缓慢变化。 */
    public static int riverDepth(int x, int z) {
        double cell = WIDTH_CELL / scale();
        double t = clamp01((valueNoise(x / cell, z / cell, SEED_DEPTH) + 1.0D) * 0.5D);
        int min = Math.min(BossConfig.NETHER_RIVERBANK_RIVER_DEPTH_MIN,
                BossConfig.NETHER_RIVERBANK_RIVER_DEPTH_MAX);
        int max = Math.max(BossConfig.NETHER_RIVERBANK_RIVER_DEPTH_MIN,
                BossConfig.NETHER_RIVERBANK_RIVER_DEPTH_MAX);
        return Mth.lerpInt((float) t, min, max);
    }

    /** 陆地地表目标高度（Y），落在配置区间内且始终高于水面至少 2 格。 */
    public static int landSurfaceY(int x, int z) {
        int waterY = BossConfig.NETHER_RIVERBANK_WATER_LEVEL;
        int minY = BossConfig.NETHER_RIVERBANK_SURFACE_MIN_Y;
        int maxY = BossConfig.NETHER_RIVERBANK_SURFACE_MAX_Y;
        if (maxY < minY) {
            maxY = minY;
        }
        int floor = Math.max(minY, waterY + 2);
        if (floor >= maxY) {
            return maxY;
        }
        double scale = scale();
        double main = valueNoise(x / (LAND_CELL_MAIN / scale), z / (LAND_CELL_MAIN / scale), SEED_LAND_MAIN);
        double detail = valueNoise(x / (LAND_CELL_DETAIL / scale), z / (LAND_CELL_DETAIL / scale), SEED_LAND_DETAIL);
        double t = clamp01((0.8D * main + 0.2D * detail + 1.0D) * 0.5D);
        return Mth.lerpInt((float) t, floor, maxY);
    }

    /**
     * 地表小范围灵魂沙斑块：以 {@code nether_riverbank_surface_soul_sand_patch_cell} 为网格，
     * 每个网格按概率至多生成一个圆形斑块；斑块中心、半径与是否生成都由固定种子确定性决定，
     * 只依赖世界坐标，因此跨区块连续且可复现。斑块不会超出自身网格，便于保持「小范围分布」。
     */
    public static boolean isSurfaceSoulSandPatch(int x, int z) {
        double chance = clamp01(BossConfig.NETHER_RIVERBANK_SURFACE_SOUL_SAND_PATCH_CHANCE);
        if (chance <= 0.0D) {
            return false;
        }
        int cell = Mth.clamp(BossConfig.NETHER_RIVERBANK_SURFACE_SOUL_SAND_PATCH_CELL, 8, 64);
        int radiusMax = Math.min(
                Mth.clamp(BossConfig.NETHER_RIVERBANK_SURFACE_SOUL_SAND_PATCH_RADIUS, 1, 8),
                cell / 2 - 1);
        if (radiusMax < 1) {
            return false;
        }
        int cellX = Math.floorDiv(x, cell);
        int cellZ = Math.floorDiv(z, cell);
        if (hash01(cellX, cellZ, SEED_PATCH_SELECT) >= chance) {
            return false;
        }
        int radius = 1 + (int) Math.floor(hash01(cellX, cellZ, SEED_PATCH_RADIUS) * radiusMax);
        int margin = radius + 1;
        int span = cell - margin * 2 + 1;
        int centerX = cellX * cell + margin
                + (int) Math.floor(hash01(cellX, cellZ, SEED_PATCH_CENTER_X) * span);
        int centerZ = cellZ * cell + margin
                + (int) Math.floor(hash01(cellX, cellZ, SEED_PATCH_CENTER_Z) * span);
        int dx = x - centerX;
        int dz = z - centerZ;
        return dx * dx + dz * dz <= radius * radius;
    }

    /**
     * 地表层以下的玄武岩层厚度（格），在配置区间内随低频噪声平滑变化；
     * 只依赖世界坐标，跨区块连续且可复现。
     */
    public static int basaltLayerThickness(int x, int z) {
        int min = Math.max(0, BossConfig.NETHER_RIVERBANK_BASALT_LAYER_MIN);
        int max = Math.max(0, BossConfig.NETHER_RIVERBANK_BASALT_LAYER_MAX);
        if (max < min) {
            int swap = min;
            min = max;
            max = swap;
        }
        if (max <= 0) {
            return 0;
        }
        if (max == min) {
            return min;
        }
        double t = clamp01((valueNoise(x / BASALT_CELL, z / BASALT_CELL, SEED_BASALT_THICKNESS) + 1.0D) * 0.5D);
        int thickness = min + (int) Math.floor(t * (max - min + 1));
        return Mth.clamp(thickness, min, max);
    }

    /** 气候条件是否落在幽冥河滩允许的范围内。 */
    public static boolean matchesClimate(Climate.TargetPoint target) {
        float temperature = Climate.unquantizeCoord(target.temperature());
        float erosion = Climate.unquantizeCoord(target.erosion());
        float continentalness = Climate.unquantizeCoord(target.continentalness());
        return temperature >= low(BossConfig.NETHER_RIVERBANK_TEMPERATURE_MIN, BossConfig.NETHER_RIVERBANK_TEMPERATURE_MAX)
                && temperature <= high(BossConfig.NETHER_RIVERBANK_TEMPERATURE_MIN, BossConfig.NETHER_RIVERBANK_TEMPERATURE_MAX)
                && erosion >= low(BossConfig.NETHER_RIVERBANK_EROSION_MIN, BossConfig.NETHER_RIVERBANK_EROSION_MAX)
                && erosion <= high(BossConfig.NETHER_RIVERBANK_EROSION_MIN, BossConfig.NETHER_RIVERBANK_EROSION_MAX)
                && continentalness >= low(BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MIN,
                        BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MAX)
                && continentalness <= high(BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MIN,
                        BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MAX);
    }

    /**
     * 气候区间边缘的羽化系数（0～1）：位于区间内部且离各边界至少 {@code nether_riverbank_climate_feather}
     * 时为 1，恰好落在区间边界时为 0，不满足气候区间时也为 0。
     * 地形特征用它让气候边界处的高度平滑过渡回原版地貌，不产生断崖。
     */
    public static double climateBlend(Climate.TargetPoint target) {
        if (!matchesClimate(target)) {
            return 0.0D;
        }
        float temperature = Climate.unquantizeCoord(target.temperature());
        float erosion = Climate.unquantizeCoord(target.erosion());
        float continentalness = Climate.unquantizeCoord(target.continentalness());
        double temperatureMargin = Math.min(
                temperature - low(BossConfig.NETHER_RIVERBANK_TEMPERATURE_MIN, BossConfig.NETHER_RIVERBANK_TEMPERATURE_MAX),
                high(BossConfig.NETHER_RIVERBANK_TEMPERATURE_MIN, BossConfig.NETHER_RIVERBANK_TEMPERATURE_MAX) - temperature);
        double erosionMargin = Math.min(
                erosion - low(BossConfig.NETHER_RIVERBANK_EROSION_MIN, BossConfig.NETHER_RIVERBANK_EROSION_MAX),
                high(BossConfig.NETHER_RIVERBANK_EROSION_MIN, BossConfig.NETHER_RIVERBANK_EROSION_MAX) - erosion);
        double continentalnessMargin = Math.min(
                continentalness - low(BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MIN, BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MAX),
                high(BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MIN, BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MAX) - continentalness);
        double margin = Math.min(temperatureMargin, Math.min(erosionMargin, continentalnessMargin));
        double feather = BossConfig.NETHER_RIVERBANK_CLIMATE_FEATHER;
        if (feather < 0.005D) {
            feather = 0.005D;
        } else if (feather > 0.5D) {
            feather = 0.5D;
        }
        return smoothstep(clamp01(margin / feather));
    }

    /** 该坐标是否应被替换为幽冥河滩群系。 */
    public static boolean selectsBiome(Climate.TargetPoint target, int blockX, int blockZ) {
        if (!BossConfig.NETHER_RIVERBANK_ENABLED) {
            return false;
        }
        if (!matchesClimate(target)) {
            return false;
        }
        return isInsideSelection(blockX, blockZ);
    }

    /**
     * 坐标是否落在群系选择范围内：河道 + 河岸 + 外侧过渡余量。
     * 与 {@link #selectsBiome} 共用，便于地形特征与群系选择保持一致。
     */
    public static boolean isInsideSelection(int blockX, int blockZ) {
        int halfWidth = riverHalfWidth(blockX, blockZ);
        int bank = bankWidth(blockX, blockZ);
        int edge = Math.max(1, BossConfig.NETHER_RIVERBANK_EDGE_BLEND);
        return distance(blockX, blockZ) <= halfWidth + bank + edge;
    }

    private static float low(double a, double b) {
        return (float) Math.min(a, b);
    }

    private static float high(double a, double b) {
        return (float) Math.max(a, b);
    }

    private static double clamp01(double value) {
        return value < 0.0D ? 0.0D : (value > 1.0D ? 1.0D : value);
    }

    private static double valueNoise(double gridX, double gridZ, long seed) {
        int x0 = (int) Math.floor(gridX);
        int z0 = (int) Math.floor(gridZ);
        double tx = smoothstep(gridX - x0);
        double tz = smoothstep(gridZ - z0);
        double v00 = hash01(x0, z0, seed);
        double v10 = hash01(x0 + 1, z0, seed);
        double v01 = hash01(x0, z0 + 1, seed);
        double v11 = hash01(x0 + 1, z0 + 1, seed);
        double top = v00 + (v10 - v00) * tx;
        double bottom = v01 + (v11 - v01) * tx;
        return (top + (bottom - top) * tz) * 2.0D - 1.0D;
    }

    private static double smoothstep(double t) {
        return t * t * (3.0D - 2.0D * t);
    }

    private static double hash01(int x, int z, long seed) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 11) * 0x1.0p-53;
    }
}
