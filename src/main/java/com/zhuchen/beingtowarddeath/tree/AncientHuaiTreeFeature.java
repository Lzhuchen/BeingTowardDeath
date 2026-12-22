package com.zhuchen.beingtowarddeath.tree;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 古槐树生成入口。
 *
 * <p>树苗骨粉/随机刻生长与自然生成都调用本 Feature，二者使用完全相同的
 * {@link AncientHuaiTreeGenerator} 算法；每次调用都会依据随机源得到独立形态。
 */
public final class AncientHuaiTreeFeature extends Feature<NoneFeatureConfiguration> {
    public AncientHuaiTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        if (!canGrowOn(level, origin)) {
            return false;
        }
        RandomSource random = context.random();
        AncientHuaiTreeConfig config = AncientHuaiTreeConfig.create(random);
        return new AncientHuaiTreeGenerator(level, random, origin, config).generate();
    }

    /** 树苗/树只能长在可支撑植被的方块、泥土类方块或灵魂沙/灵魂土上。 */
    public static boolean canGrowOn(WorldGenLevel level, BlockPos origin) {
        BlockState below = level.getBlockState(origin.below());
        return below.is(BlockTags.SUPPORTS_VEGETATION) || below.is(BlockTags.DIRT)
                || below.is(Blocks.SOUL_SAND) || below.is(Blocks.SOUL_SOIL);
    }
}
