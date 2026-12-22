package com.zhuchen.beingtowarddeath.mixin;

import java.util.function.Consumer;

import com.mojang.datafixers.util.Pair;
import com.zhuchen.beingtowarddeath.NetherRiverbankBiome;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 把「幽冥河滩」群系登记进主世界多噪声群系参数表，但不占用任何气候区间。
 *
 * <p>群系选择由 {@code MultiNoiseBiomeSourceMixin} 根据气候区间与确定性河流场动态决定；
 * 但主世界的参数表还需要知道这个群系存在：{@code BiomeSource.possibleBiomes()} 决定
 * 区块内的群系能否进入特征排序（{@code FeatureSorter}）与特征步进列表，若群系从未出现在
 * 参数表中，即使 {@code getNoiseBiome} 返回它，其自定义地形/水潭/植被特征也不会执行。
 *
 * <p>因此这里包裹 {@link OverworldBiomeBuilder#addBiomes} 的消费者，在首个条目之前追加一个
 * 「占位参数点」：气候维度全部取 0，偏移量取 1000.0F（量化后 10,000,000，平方后约 1e14），
 * 远大于任何真实气候参数点与目标点之间的最大适应度，因此永远不会被
 * {@code Climate.ParameterList.findValue} 选中；它只负责让 {@code NetherRiverbankBiome.BIOME}
 * 的 Holder 进入参数列表与 {@code possibleBiomes()}。其余原版条目保持不变。
 */
@Mixin(OverworldBiomeBuilder.class)
public class OverworldBiomeBuilderMixin {
    /** 占位参数点的偏移量（气候参数单位）。 */
    private static final float PLACEHOLDER_OFFSET = 1000.0F;

    @ModifyVariable(method = "addBiomes", at = @At("HEAD"), argsOnly = true)
    private Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> beingtowarddeath$registerNetherRiverbankBiome(
            Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> original) {
        boolean[] injected = {false};
        return pair -> {
            if (!injected[0]) {
                injected[0] = true;
                original.accept(Pair.of(
                        Climate.parameters(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, PLACEHOLDER_OFFSET),
                        NetherRiverbankBiome.BIOME));
            }
            original.accept(pair);
        };
    }
}
