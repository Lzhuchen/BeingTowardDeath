package com.zhuchen.beingtowarddeath.tree;

import net.minecraft.util.Mth;

/**
 * 古槐树树干：粗壮、略微弯曲、底部明显粗于顶部，带自然凹凸。
 *
 * <p>中心线由两条不同频率的正弦曲线叠加轻微倾斜构成；每层按当前半径填充圆盘，
 * 半径随高度递减并叠加随机扰动，形成不规则的树皮轮廓。
 */
public final class HuaiTrunkGenerator {
    private final AncientHuaiTreeGenerator tree;

    HuaiTrunkGenerator(AncientHuaiTreeGenerator tree) {
        this.tree = tree;
    }

    public void generate() {
        AncientHuaiTreeConfig config = this.tree.config;
        double baseX = this.tree.origin.getX() + 0.5D;
        double baseZ = this.tree.origin.getZ() + 0.5D;
        double phaseX = this.tree.random.nextDouble() * Math.PI * 2.0D;
        double phaseZ = this.tree.random.nextDouble() * Math.PI * 2.0D;
        double bend = 0.6D + this.tree.random.nextDouble() * 1.1D;
        double leanX = (this.tree.random.nextDouble() - 0.5D) * 0.14D;
        double leanZ = (this.tree.random.nextDouble() - 0.5D) * 0.14D;

        for (int dy = 0; dy < config.height(); dy++) {
            double t = dy / (double) config.height();
            double centerX = baseX + Math.sin(t * Math.PI * 1.35D + phaseX) * bend * t + leanX * dy;
            double centerZ = baseZ + Math.cos(t * Math.PI * 1.05D + phaseZ) * bend * 0.8D * t + leanZ * dy;
            double radius = config.trunkRadius() * (1.0D - 0.62D * t) + 0.35D;
            radius += (this.tree.random.nextDouble() - 0.5D) * 0.45D;
            radius = Math.max(0.7D, radius);
            this.fillDisc(dy, centerX, centerZ, radius);
            this.tree.trunkCenters.put(dy, new double[]{centerX, centerZ, radius});
        }
    }

    private void fillDisc(int dy, double centerX, double centerZ, double radius) {
        int bx = Mth.floor(centerX);
        int bz = Mth.floor(centerZ);
        int limit = Mth.ceil(radius);
        int y = this.tree.origin.getY() + dy;
        for (int dx = -limit; dx <= limit; dx++) {
            for (int dz = -limit; dz <= limit; dz++) {
                if (dx * dx + dz * dz <= radius * radius + 0.35D) {
                    this.tree.planLog(bx + dx, y, bz + dz);
                }
            }
        }
    }
}
