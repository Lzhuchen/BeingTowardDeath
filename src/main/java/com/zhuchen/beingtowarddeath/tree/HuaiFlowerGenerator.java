package com.zhuchen.beingtowarddeath.tree;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * 槐花生成：在树叶下方按概率生成下垂花序。
 *
 * <p>每片符合条件的树叶独立判定；花序只放在空气且下方仍有空间的位置，
 * 并设总量上限，避免整棵树被槐花覆盖。生成时不替换任何原木或树叶。
 */
public final class HuaiFlowerGenerator {
    private final AncientHuaiTreeGenerator tree;

    HuaiFlowerGenerator(AncientHuaiTreeGenerator tree) {
        this.tree = tree;
    }

    public void generate() {
        double chance = this.tree.config.flowerChance();
        if (chance <= 0.0D) {
            return;
        }
        int max = Math.max(6, Mth.floor(this.tree.config.canopyRadius() * 3.0D));
        List<BlockPos> candidates = new ArrayList<>();
        for (BlockPos leaf : this.tree.leaves.keySet()) {
            BlockPos pos = leaf.below();
            if (this.tree.leaves.containsKey(pos) || this.tree.logs.contains(pos)) {
                continue;
            }
            // 只放在空气处，且花序向下 1.5 格仍需空间
            if (!this.tree.level.getBlockState(pos).isAir()
                    || !this.tree.level.getBlockState(pos.below()).isAir()) {
                continue;
            }
            if (this.tree.random.nextDouble() >= chance) {
                continue;
            }
            candidates.add(pos);
        }
        // 用同一随机源洗牌，保证每次生成的花序分布不同
        for (int i = candidates.size() - 1; i > 0; i--) {
            Collections.swap(candidates, i, this.tree.random.nextInt(i + 1));
        }
        for (BlockPos pos : candidates) {
            if (this.tree.flowers.size() >= max) {
                break;
            }
            this.tree.flowers.add(pos);
        }
    }
}
