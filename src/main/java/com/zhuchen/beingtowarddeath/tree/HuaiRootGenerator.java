package com.zhuchen.beingtowarddeath.tree;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 古槐树的外露根系：从树干底部向四周蜿蜒延伸，靠近树干处更粗，末端逐渐变细。
 *
 * <p>每步都沿地形表面寻找落脚点：只有下方是实心方块时才放置树根，
 * 因此树根不会悬空，也不会埋进山体或破坏地形。
 */
public final class HuaiRootGenerator {
    private final AncientHuaiTreeGenerator tree;

    HuaiRootGenerator(AncientHuaiTreeGenerator tree) {
        this.tree = tree;
    }

    public void generate() {
        int count = this.tree.config.rootCount();
        int baseY = this.tree.origin.getY();
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0D * i / count + this.tree.random.nextDouble() * 0.8D;
            double x = this.tree.origin.getX() + 0.5D + Math.cos(angle) * (this.tree.config.trunkRadius() * 0.6D);
            double z = this.tree.origin.getZ() + 0.5D + Math.sin(angle) * (this.tree.config.trunkRadius() * 0.6D);
            double direction = angle;
            int length = 3 + this.tree.random.nextInt(5);
            for (int step = 0; step < length; step++) {
                int px = Mth.floor(x);
                int pz = Mth.floor(z);
                int py = this.findGroundY(px, pz, baseY);
                if (py != Integer.MIN_VALUE) {
                    this.tree.planLog(px, py, pz);
                    if (step < 2) {
                        // 靠近树干处加粗一格
                        this.tree.planLog(px, py + 1, pz);
                    }
                }
                direction += (this.tree.random.nextDouble() - 0.5D) * 0.7D;
                x += Math.cos(direction) * 0.85D;
                z += Math.sin(direction) * 0.85D;
            }
        }
    }

    /** 在 baseY 附近寻找该列可落脚的地面，返回地面上一格的 y；找不到返回 {@link Integer#MIN_VALUE}。 */
    private int findGroundY(int x, int z, int baseY) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = baseY + 1; y >= baseY - 3; y--) {
            pos.set(x, y, z);
            BlockState state = this.tree.level.getBlockState(pos);
            if (!AncientHuaiTreeGenerator.canReplace(state)) {
                continue;
            }
            BlockPos below = pos.below();
            if (this.tree.level.getBlockState(below).isFaceSturdy(this.tree.level, below, Direction.UP)) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }
}
