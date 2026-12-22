package com.zhuchen.beingtowarddeath.tree;

import com.zhuchen.beingtowarddeath.BossConfig;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * 一棵古槐树的随机形态参数。
 *
 * <p>每次生成古槐树时由随机源独立取值，保证不同的树具有不同的高度、冠幅、树干粗细、
 * 枝干与根系数量；取值范围来自 {@link BossConfig}，可在配置文件中调整。
 *
 * @param height       树木总高度（格）
 * @param canopyRadius 树冠目标半径（格）
 * @param trunkRadius  树干底部半径（格，直径 = 2 × 半径）
 * @param branchCount  主枝数量
 * @param rootCount    外露根系数量
 * @param flowerChance 每片树叶下方生成槐花的概率
 */
public record AncientHuaiTreeConfig(int height, double canopyRadius, double trunkRadius,
                                    int branchCount, int rootCount, double flowerChance) {
    public static AncientHuaiTreeConfig create(RandomSource random) {
        int height = Mth.nextInt(random, BossConfig.HUAI_TREE_HEIGHT_MIN, BossConfig.HUAI_TREE_HEIGHT_MAX);
        double canopyRadius = Mth.nextDouble(random, BossConfig.HUAI_TREE_CANOPY_RADIUS_MIN,
                BossConfig.HUAI_TREE_CANOPY_RADIUS_MAX);
        double trunkRadius = Mth.nextDouble(random, BossConfig.HUAI_TREE_TRUNK_RADIUS_MIN,
                BossConfig.HUAI_TREE_TRUNK_RADIUS_MAX);
        int branchCount = Mth.nextInt(random, BossConfig.HUAI_TREE_BRANCH_COUNT_MIN,
                BossConfig.HUAI_TREE_BRANCH_COUNT_MAX);
        int rootCount = Mth.nextInt(random, BossConfig.HUAI_TREE_ROOT_COUNT_MIN,
                BossConfig.HUAI_TREE_ROOT_COUNT_MAX);
        return new AncientHuaiTreeConfig(height, canopyRadius, trunkRadius, branchCount, rootCount,
                BossConfig.HUAI_TREE_FLOWER_CHANCE);
    }
}
