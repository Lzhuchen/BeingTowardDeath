package com.zhuchen.beingtowarddeath.mixin;

import com.mojang.datafixers.util.Pair;
import com.zhuchen.beingtowarddeath.BossConfig;
import com.zhuchen.beingtowarddeath.NetherRiverbankBiome;
import com.zhuchen.beingtowarddeath.NetherRiverbankField;

import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 在主世界多噪声群系源中按气候区间与河流场选择「幽冥河滩」。
 *
 * <p>参数表中只包含原版群系与一个永不命中的占位条目（见 {@code OverworldBiomeBuilderMixin}）。
 * 这里拦截 {@code getNoiseBiome(quartX, quartY, quartZ, sampler)}：先按原版方式采样一次气候目标点，
 * 若 {@link NetherRiverbankField#selectsBiome(Climate.TargetPoint, int, int)} 判定该 quart 应被
 * 替换（群系启用 + 温度/侵蚀/大陆性落在配置区间 + 到河道中心线距离不超过河宽加河岸与过渡余量），
 * 则返回参数表中登记的幽冥河滩 Holder；否则调用原 {@code getNoiseBiome(Climate.TargetPoint)}
 * 走原版多噪声查找，行为与不装本 Mixin 完全一致。整个方法只采样一次气候，没有额外开销。
 *
 * <p>幽冥河滩 Holder 从当前参数表按群系键懒查找并缓存在本实例上，避免每次查询遍历参数表。
 */
@Mixin(MultiNoiseBiomeSource.class)
public abstract class MultiNoiseBiomeSourceMixin {
    @Unique
    private Holder<Biome> beingtowarddeath$riverbankBiome;
    @Unique
    private boolean beingtowarddeath$riverbankResolved;

    /** 调用 {@code MultiNoiseBiomeSource} 的私有 {@code parameters()} 方法。 */
    @Invoker("parameters")
    abstract Climate.ParameterList<Holder<Biome>> beingtowarddeath$callParameters();

    @Unique
    private Holder<Biome> beingtowarddeath$riverbankBiome() {
        if (!this.beingtowarddeath$riverbankResolved) {
            Holder<Biome> found = null;
            for (Pair<Climate.ParameterPoint, Holder<Biome>> pair : this.beingtowarddeath$callParameters().values()) {
                if (NetherRiverbankBiome.is(pair.getSecond())) {
                    found = pair.getSecond();
                    break;
                }
            }
            this.beingtowarddeath$riverbankBiome = found;
            this.beingtowarddeath$riverbankResolved = true;
        }
        return this.beingtowarddeath$riverbankBiome;
    }

    @Inject(
            method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
            at = @At("HEAD"),
            cancellable = true)
    private void beingtowarddeath$selectNetherRiverbank(
            int quartX, int quartY, int quartZ, Climate.Sampler sampler,
            CallbackInfoReturnable<Holder<Biome>> callbackInfo) {
        if (!BossConfig.NETHER_RIVERBANK_ENABLED) {
            return;
        }
        Holder<Biome> riverbank = this.beingtowarddeath$riverbankBiome();
        if (riverbank == null) {
            return;
        }
        Climate.TargetPoint target = sampler.sample(quartX, quartY, quartZ);
        if (NetherRiverbankField.selectsBiome(target, QuartPos.toBlock(quartX), QuartPos.toBlock(quartZ))) {
            callbackInfo.setReturnValue(riverbank);
            return;
        }
        // 未命中时复用已采样的目标点执行原版查找，避免重复采样。
        MultiNoiseBiomeSource self = (MultiNoiseBiomeSource) (Object) this;
        callbackInfo.setReturnValue(self.getNoiseBiome(target));
    }
}
