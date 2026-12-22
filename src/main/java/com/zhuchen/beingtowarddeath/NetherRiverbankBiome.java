package com.zhuchen.beingtowarddeath;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/**
 * 「幽冥河滩」群系。
 *
 * <p>群系本体由 {@code data/beingtowarddeath/worldgen/biome/nether_riverbank.json} 定义。
 * 它不会通过原版气候参数表直接铺满某个区间，而是由 {@code MultiNoiseBiomeSourceMixin}
 * 依据「温带 + 低侵蚀 + 内陆 + 河流噪声带」四个条件在主世界按需替换生成，
 * 从而得到大型、稀少、以弱水河流为中心的河滩。
 */
public final class NetherRiverbankBiome {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME,
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "nether_riverbank"));

    private NetherRiverbankBiome() {
    }

    /** 返回给定群系是否为幽冥河滩。 */
    public static boolean is(Holder<Biome> biome) {
        return biome.is(BIOME);
    }
}
