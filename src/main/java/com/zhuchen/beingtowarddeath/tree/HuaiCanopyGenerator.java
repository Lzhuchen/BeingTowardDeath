package com.zhuchen.beingtowarddeath.tree;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 古槐树的树冠：围绕枝干末端与树顶以椭球采样生成多个叶簇，并按位置选择深浅不同的绿色。
 *
 * <p>生成完成后计算每片树叶到最近原木的距离（与原版落叶机制相同的 6 邻域传播），
 * 并剪除无法连接到树木的悬空树叶，避免树冠出现悬浮碎叶。
 */
public final class HuaiCanopyGenerator {
    private final AncientHuaiTreeGenerator tree;

    HuaiCanopyGenerator(AncientHuaiTreeGenerator tree) {
        this.tree = tree;
    }

    public void generate() {
        for (BlockPos seed : this.tree.canopySeeds) {
            int clusters = 1 + this.tree.random.nextInt(2);
            for (int i = 0; i < clusters; i++) {
                double radiusX = 2.0D + this.tree.random.nextDouble()
                        * (this.tree.config.canopyRadius() * 0.22D + 1.0D);
                double radiusY = radiusX * (0.6D + this.tree.random.nextDouble() * 0.3D);
                double radiusZ = radiusX * (0.8D + this.tree.random.nextDouble() * 0.4D);
                BlockPos center = seed.offset(this.tree.random.nextInt(3) - 1,
                        this.tree.random.nextInt(2), this.tree.random.nextInt(3) - 1);
                this.addCluster(center, radiusX, radiusY, radiusZ);
            }
        }
    }

    private void addCluster(BlockPos center, double radiusX, double radiusY, double radiusZ) {
        int limitX = Mth.ceil(radiusX);
        int limitY = Mth.ceil(radiusY);
        int limitZ = Mth.ceil(radiusZ);
        for (int dx = -limitX; dx <= limitX; dx++) {
            for (int dy = -limitY; dy <= limitY; dy++) {
                for (int dz = -limitZ; dz <= limitZ; dz++) {
                    double normalized = (dx * dx) / (radiusX * radiusX)
                            + (dy * dy) / (radiusY * radiusY)
                            + (dz * dz) / (radiusZ * radiusZ);
                    if (normalized > 1.0D) {
                        continue;
                    }
                    // 越靠近叶簇核心越密
                    if (this.tree.random.nextDouble() > 0.92D - 0.5D * normalized) {
                        continue;
                    }
                    BlockPos pos = center.offset(dx, dy, dz);
                    double vertical = (dy / radiusY + 1.0D) * 0.5D;
                    double roll = this.tree.random.nextDouble();
                    int variant;
                    if (vertical > 0.6D && roll < 0.45D) {
                        variant = 2; // 顶部偏亮
                    } else if (vertical < 0.4D && roll < 0.45D) {
                        variant = 1; // 底部偏暗
                    } else {
                        variant = 0;
                    }
                    this.tree.planLeaf(pos, variant);
                }
            }
        }
    }

    /** 计算树叶距离并剪除悬空树叶。 */
    public void finalizeLeaves() {
        Map<BlockPos, BlockState> leaves = this.tree.leaves;
        Map<BlockPos, Integer> distances = this.tree.leafDistances;
        Deque<BlockPos> queue = new ArrayDeque<>();
        for (BlockPos pos : leaves.keySet()) {
            if (this.touchesLog(pos)) {
                distances.put(pos, 1);
                queue.add(pos);
            }
        }
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            int distance = distances.get(pos);
            if (distance >= AncientHuaiTreeGenerator.MAX_LEAF_DISTANCE - 1) {
                // 距离达到上限的树叶会被原版随机刻判定为脱落，不再保留：
                // 侧枝已经伸入树冠，剩余树叶都小于上限，可以正常自然脱落而不会自行消失。
                continue;
            }
            for (Direction direction : Direction.values()) {
                BlockPos neighbor = pos.relative(direction);
                if (leaves.containsKey(neighbor) && !distances.containsKey(neighbor)) {
                    distances.put(neighbor, distance + 1);
                    queue.add(neighbor);
                }
            }
        }
        leaves.keySet().retainAll(distances.keySet());
    }

    private boolean touchesLog(BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (this.tree.logs.contains(pos.relative(direction))) {
                return true;
            }
        }
        return false;
    }
}
