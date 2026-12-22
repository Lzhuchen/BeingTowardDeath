package com.zhuchen.beingtowarddeath.mixin;

import com.zhuchen.beingtowarddeath.BossConfig;
import com.zhuchen.beingtowarddeath.NetherRiverbankBiome;
import com.zhuchen.beingtowarddeath.NetherRiverbankField;

import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 在 TerraBlender（及其它模组）完成群系选择之前，按气候区间与河流场优先选择「幽冥河滩」。
 *
 * <p>TerraBlender 的 {@code MixinMultiNoiseBiomeSource} 在 {@code getNoiseBiome} 头部接管选择
 * （区域权重噪声 + 各区域参数树）。本 Mixin 的优先级 500 低于默认值 1000，因此会在 TerraBlender
 * 之后应用、其回调在字节码中排在 TerraBlender 回调之前执行：只有
 * {@link NetherRiverbankField#selectsBiome(Climate.TargetPoint, int, int)} 判定命中
 * （群系启用 + 温度/侵蚀/大陆性落在配置区间 + 到河道中心线距离不超过河宽加河岸与过渡余量）
 * 时才取消并返回幽冥河滩；否则不取消，TerraBlender 的区域选择照常执行，
 * 其它模组的群系分布不受影响。
 *
 * <p>幽冥河滩 Holder 从 {@code possibleBiomes()} 中懒查找并缓存
 * （由 {@code NetherRiverbankRegion} 通过 TerraBlender 注入），不依赖主世界参数表。
 */
@Mixin(value = MultiNoiseBiomeSource.class, priority = 500)
public abstract class MultiNoiseBiomeSourceMixin {
    @Unique
    private Holder<Biome> beingtowarddeath$riverbankBiome;
    /** 是否已完成查找：未命中同样缓存，避免在下界等无关维度每次采样都遍历 possibleBiomes()。 */
    @Unique
    private boolean beingtowarddeath$riverbankResolved;

    @Unique
    private Holder<Biome> beingtowarddeath$riverbankBiome() {
        if (!this.beingtowarddeath$riverbankResolved) {
            for (Holder<Biome> holder : ((BiomeSource) (Object) this).possibleBiomes()) {
                if (NetherRiverbankBiome.is(holder)) {
                    this.beingtowarddeath$riverbankBiome = holder;
                    break;
                }
            }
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
        }
    }
}
