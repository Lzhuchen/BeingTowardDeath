package com.zhuchen.beingtowarddeath;

import java.util.function.Consumer;

import com.mojang.datafixers.util.Pair;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import terrablender.api.Region;
import terrablender.api.RegionType;
import terrablender.api.Regions;

/**
 * 「幽冥河滩」的 TerraBlender 区域。
 *
 * <p>区域权重固定为 <b>0</b>：TerraBlender 的区域唯一性噪声永远不会选中本区域，
 * 因此它不占用任何气候空间，也不会与其它模组的区域争夺群系。
 * 注册它的目的是让「幽冥河滩」通过 TerraBlender 进入
 * {@code BiomeSource.possibleBiomes()}（TerraBlender 会把各区域声明的群系追加到该集合），
 * 从而让本群系的特征排序与自定义地形/水潭/植被特征正常执行。
 *
 * <p>真正的落点仍由 {@link NetherRiverbankField} 的河流场决定：
 * {@code MultiNoiseBiomeSourceMixin} 在 TerraBlender 完成选择之后再按需替换为幽冥河滩，
 * 因此其它 TerraBlender 模组的群系不受影响。
 */
public final class NetherRiverbankRegion extends Region {
    public NetherRiverbankRegion() {
        super(Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "nether_riverbank"),
                RegionType.OVERWORLD, 0);
    }

    /** 在公共初始化阶段注册；此时 TerraBlender 的配置已加载。 */
    public static void register() {
        Regions.register(new NetherRiverbankRegion());
    }

    @Override
    public void addBiomes(Registry<Biome> registry,
                          Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        float temperatureMin = (float) Math.min(BossConfig.NETHER_RIVERBANK_TEMPERATURE_MIN,
                BossConfig.NETHER_RIVERBANK_TEMPERATURE_MAX);
        float temperatureMax = (float) Math.max(BossConfig.NETHER_RIVERBANK_TEMPERATURE_MIN,
                BossConfig.NETHER_RIVERBANK_TEMPERATURE_MAX);
        float erosionMin = (float) Math.min(BossConfig.NETHER_RIVERBANK_EROSION_MIN,
                BossConfig.NETHER_RIVERBANK_EROSION_MAX);
        float erosionMax = (float) Math.max(BossConfig.NETHER_RIVERBANK_EROSION_MIN,
                BossConfig.NETHER_RIVERBANK_EROSION_MAX);
        float continentalnessMin = (float) Math.min(BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MIN,
                BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MAX);
        float continentalnessMax = (float) Math.max(BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MIN,
                BossConfig.NETHER_RIVERBANK_CONTINENTALNESS_MAX);
        Climate.Parameter full = Climate.Parameter.span(-1.0F, 1.0F);
        Climate.ParameterPoint point = Climate.parameters(
                Climate.Parameter.span(temperatureMin, temperatureMax),
                full, // humidity
                Climate.Parameter.span(continentalnessMin, continentalnessMax),
                Climate.Parameter.span(erosionMin, erosionMax),
                full, // depth
                full, // weirdness
                0.0F);
        addBiome(mapper, point, NetherRiverbankBiome.BIOME);
    }
}
