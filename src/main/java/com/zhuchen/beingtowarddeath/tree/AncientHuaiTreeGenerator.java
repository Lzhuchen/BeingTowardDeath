package com.zhuchen.beingtowarddeath.tree;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.Set;

import com.zhuchen.beingtowarddeath.HuaiWood;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * 古槐树的程序化生成器。
 *
 * <p>流程：先生成树干，再生成外露根系、主枝与次级枝干，然后在枝干末端与树顶生成叶簇，
 * 计算树叶与原木的距离并剪除悬空树叶，最后在树叶下方生成槐花。
 *
 * <p>所有方块先记录在集合中，只有整体空间检查通过后才真正写入世界；空间不足时
 * 不修改任何方块，树苗得以保留。
 */
public final class AncientHuaiTreeGenerator {
    /** 与原版树木生成相同的更新标志：通知客户端、已知形状、不产生掉落物。 */
    static final int UPDATE_FLAGS = 19;
    /** 树叶距离原木的最大传播距离（与原版一致，超过会自然消失）。 */
    static final int MAX_LEAF_DISTANCE = 7;

    final WorldGenLevel level;
    final RandomSource random;
    final BlockPos origin;
    final AncientHuaiTreeConfig config;

    /** 计划放置的原木方块。 */
    final Set<BlockPos> logs = new LinkedHashSet<>();
    /** 计划放置的树叶方块及其外观变体。 */
    final Map<BlockPos, BlockState> leaves = new LinkedHashMap<>();
    /** 树叶到最近原木的距离，用于设置 distance 属性。 */
    final Map<BlockPos, Integer> leafDistances = new HashMap<>();
    /** 需要生成叶簇的位置（枝干末端、树顶）。 */
    final List<BlockPos> canopySeeds = new ArrayList<>();
    /** 计划放置的槐花。 */
    final Set<BlockPos> flowers = new LinkedHashSet<>();
    /** 每层树干中心：y 偏移 → {x, z, 半径}。 */
    final Map<Integer, double[]> trunkCenters = new HashMap<>();

    final BlockState logState;
    final BlockState flowerState;
    final BlockState[] leafStates;

    private final HuaiTrunkGenerator trunkGenerator = new HuaiTrunkGenerator(this);
    private final HuaiRootGenerator rootGenerator = new HuaiRootGenerator(this);
    private final HuaiBranchGenerator branchGenerator = new HuaiBranchGenerator(this);
    private final HuaiCanopyGenerator canopyGenerator = new HuaiCanopyGenerator(this);
    private final HuaiFlowerGenerator flowerGenerator = new HuaiFlowerGenerator(this);

    public AncientHuaiTreeGenerator(WorldGenLevel level, RandomSource random, BlockPos origin,
                                    AncientHuaiTreeConfig config) {
        this.level = level;
        this.random = random;
        this.origin = origin;
        this.config = config;
        this.logState = HuaiWood.HUAI_LOG.get().defaultBlockState();
        this.flowerState = HuaiWood.HUAI_FLOWER.get().defaultBlockState();
        this.leafStates = new BlockState[]{
                HuaiWood.HUAI_LEAVES.get().defaultBlockState(),
                HuaiWood.HUAI_LEAVES_DARK.get().defaultBlockState(),
                HuaiWood.HUAI_LEAVES_LIGHT.get().defaultBlockState(),
        };
    }

    public boolean generate() {
        this.trunkGenerator.generate();
        this.rootGenerator.generate();
        this.branchGenerator.generate();
        this.canopyGenerator.generate();
        this.canopyGenerator.finalizeLeaves();
        this.flowerGenerator.generate();
        if (!this.hasSpace()) {
            return false;
        }
        this.placeBlocks();
        return true;
    }

    /** 计划一个原木方块；超出树木允许的高度范围时忽略。 */
    boolean planLog(int x, int y, int z) {
        if (y < this.origin.getY() || y > this.origin.getY() + this.config.height() + 10) {
            return false;
        }
        return this.logs.add(new BlockPos(x, y, z));
    }

    boolean planLog(BlockPos pos) {
        return this.planLog(pos.getX(), pos.getY(), pos.getZ());
    }

    /** 计划一片树叶；与已有原木/树叶重叠或超出树木高度范围的位置跳过。 */
    boolean planLeaf(BlockPos pos, int variant) {
        if (pos.getY() <= this.origin.getY() || pos.getY() > this.origin.getY() + this.config.height() + 8) {
            return false;
        }
        if (this.logs.contains(pos) || this.leaves.containsKey(pos)) {
            return false;
        }
        this.leaves.put(pos, this.leafStates[Mth.clamp(variant, 0, this.leafStates.length - 1)]);
        return true;
    }

    /**
     * 整体空间与高度检查：只检查实际会写入世界的原木、树叶与槐花位置（以及树顶高度上限），
     * 不要求整片树冠包围盒都是空气——否则缓坡上只要树冠半径内高出 3 格就会导致整棵树放弃，
     * 使自然生成在起伏地表上几乎无法落位。任何计划位置被非可替换方块占用时仍整棵放弃。
     */
    private boolean hasSpace() {
        int top = this.origin.getY() + this.config.height() + 8;
        if (top >= this.level.getMaxY() || this.origin.getY() <= this.level.getMinY() + 1) {
            return false;
        }
        for (BlockPos pos : this.logs) {
            if (!canReplace(this.level.getBlockState(pos))) {
                return false;
            }
        }
        for (BlockPos pos : this.leaves.keySet()) {
            if (!canReplace(this.level.getBlockState(pos))) {
                return false;
            }
        }
        for (BlockPos pos : this.flowers) {
            if (!canReplace(this.level.getBlockState(pos))) {
                return false;
            }
        }
        return true;
    }

    static boolean canReplace(BlockState state) {
        return state.isAir()
                || state.is(BlockTags.LEAVES)
                || state.is(BlockTags.REPLACEABLE_BY_TREES)
                || state.is(Blocks.SNOW)
                || state.is(Blocks.VINE);
    }

    private void placeBlocks() {
        for (BlockPos pos : this.logs) {
            this.level.setBlock(pos, this.logState, UPDATE_FLAGS);
        }
        for (Map.Entry<BlockPos, BlockState> entry : this.leaves.entrySet()) {
            int distance = Math.min(MAX_LEAF_DISTANCE,
                    this.leafDistances.getOrDefault(entry.getKey(), MAX_LEAF_DISTANCE));
            BlockState state = entry.getValue()
                    .setValue(BlockStateProperties.DISTANCE, distance)
                    .setValue(BlockStateProperties.PERSISTENT, false)
                    .setValue(BlockStateProperties.WATERLOGGED, false);
            this.level.setBlock(entry.getKey(), state, UPDATE_FLAGS);
        }
        for (BlockPos pos : this.flowers) {
            this.level.setBlock(pos, this.flowerState, UPDATE_FLAGS);
        }
    }
}
