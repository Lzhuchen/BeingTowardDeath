package com.zhuchen.beingtowarddeath.tree;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * 古槐树的枝干：主枝从树干不同高度向外斜上方伸展，带自然弯曲，
 * 并在中段分叉出次级枝干；末端记录为树冠叶簇的中心。
 *
 * <p>主干与枝干末端还会伸出短侧枝：它们伸入树冠内部，缩短树叶到最近原木的距离，
 * 使树叶低于原版脱落上限，既保留自然脱落机制，又不会让树冠外缘自行消失。
 */
public final class HuaiBranchGenerator {
    private final AncientHuaiTreeGenerator tree;

    HuaiBranchGenerator(AncientHuaiTreeGenerator tree) {
        this.tree = tree;
    }

    public void generate() {
        AncientHuaiTreeConfig config = this.tree.config;
        int count = config.branchCount();
        for (int i = 0; i < count; i++) {
            double fraction = 0.34D + 0.52D * (i + this.tree.random.nextDouble() * 0.8D) / count;
            int dy = Mth.clamp(Mth.floor(config.height() * fraction), 3, config.height() - 3);
            double[] center = this.tree.trunkCenters.get(dy);
            if (center == null) {
                center = new double[]{this.tree.origin.getX() + 0.5D, this.tree.origin.getZ() + 0.5D, 1.0D};
            }
            double angle = Math.PI * 2.0D * i / count + (this.tree.random.nextDouble() - 0.5D) * 0.7D;
            int length = 4 + this.tree.random.nextInt(4);
            double slope = 0.55D + this.tree.random.nextDouble() * 0.45D;
            this.growBranch(center[0], this.tree.origin.getY() + dy + 0.5D, center[1], angle, length, slope, 0);
        }
        // 树顶中心也生成一簇叶
        double[] top = this.tree.trunkCenters.get(config.height() - 1);
        if (top != null) {
            this.tree.canopySeeds.add(new BlockPos(Mth.floor(top[0]), this.tree.origin.getY() + config.height(), Mth.floor(top[1])));
        }
        // 树干侧枝：主干不同高度向外伸出的短枝，伸入树冠下缘，为树叶提供更近的原木支撑。
        int sideCount = 3 + this.tree.random.nextInt(4);
        for (int i = 0; i < sideCount; i++) {
            double fraction = 0.2D + 0.55D * this.tree.random.nextDouble();
            int dy = Mth.clamp(Mth.floor(config.height() * fraction), 2, config.height() - 2);
            double[] center = this.tree.trunkCenters.get(dy);
            if (center == null) {
                continue;
            }
            double angle = this.tree.random.nextDouble() * Math.PI * 2.0D;
            double startX = center[0] + Math.cos(angle) * center[2];
            double startZ = center[1] + Math.sin(angle) * center[2];
            double startY = this.tree.origin.getY() + dy + 0.5D;
            this.growTwig(startX, startY, startZ, angle,
                    2 + this.tree.random.nextInt(3), 0.2D + this.tree.random.nextDouble() * 0.3D);
        }
    }

    /** 伸出一段短枝（只放置原木、不生成叶簇），用于缩短树冠树叶到原木的距离。 */
    private void growTwig(double x, double y, double z, double angle, int length, double slope) {
        double direction = angle;
        for (int step = 0; step < length; step++) {
            x += Math.cos(direction);
            z += Math.sin(direction);
            y += slope;
            direction += (this.tree.random.nextDouble() - 0.5D) * 0.5D;
            this.tree.planLog(Mth.floor(x), Mth.floor(y), Mth.floor(z));
        }
    }

    private void growBranch(double x, double y, double z, double angle, int length, double slope, int depth) {
        double direction = angle;
        for (int step = 0; step < length; step++) {
            double t = step / (double) length;
            x += Math.cos(direction) * 0.9D;
            z += Math.sin(direction) * 0.9D;
            y += slope * (1.0D - t * 0.55D);
            direction += (this.tree.random.nextDouble() - 0.5D) * 0.4D;
            int px = Mth.floor(x);
            int py = Mth.floor(y);
            int pz = Mth.floor(z);
            this.tree.planLog(px, py, pz);
            if (depth == 0 && step < length / 2) {
                // 主枝根部加粗
                this.tree.planLog(px, py + 1, pz);
            }
            if (depth == 0 && step == length * 2 / 3 && length >= 4 && this.tree.random.nextFloat() < 0.8F) {
                int subLength = 2 + this.tree.random.nextInt(3);
                double subSlope = 0.3D + this.tree.random.nextDouble() * 0.35D;
                this.growBranch(x, y, z, direction + (this.tree.random.nextBoolean() ? 0.9D : -0.9D),
                        subLength, subSlope, 1);
            }
            if (step == length - 1) {
                this.tree.canopySeeds.add(new BlockPos(px, py, pz));
                // 末端小枝伸入叶簇内部，避免叶簇外缘树叶距离原木过远而脱落。
                int twigs = 1 + this.tree.random.nextInt(2);
                for (int i = 0; i < twigs; i++) {
                    this.growTwig(px + 0.5D, py + 0.5D, pz + 0.5D,
                            this.tree.random.nextDouble() * Math.PI * 2.0D,
                            2 + this.tree.random.nextInt(2),
                            0.15D + this.tree.random.nextDouble() * 0.25D);
                }
            }
        }
    }
}
