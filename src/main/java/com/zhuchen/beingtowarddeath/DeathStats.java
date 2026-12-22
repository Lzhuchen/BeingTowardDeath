package com.zhuchen.beingtowarddeath;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public final class DeathStats {
    private static final StreamCodec<RegistryFriendlyByteBuf, Map<String, Integer>> MAP_STREAM_CODEC =
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT);

    public static final StreamCodec<RegistryFriendlyByteBuf, DeathStats> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, stats -> stats.totalDeaths,
                    MAP_STREAM_CODEC, stats -> stats.typeDeaths,
                    MAP_STREAM_CODEC, stats -> stats.mobDeaths,
                    ByteBufCodecs.VAR_LONG, stats -> stats.wearTicks,
                    ByteBufCodecs.VAR_LONG, stats -> stats.deathAbilityCooldownUntil,
                    ByteBufCodecs.VAR_LONG, stats -> stats.hardcoreCooldownUntil,
                    ByteBufCodecs.VAR_LONG, stats -> stats.ouroborosCooldownUntil,
                    ByteBufCodecs.VAR_LONG, stats -> stats.ouroborosInvulnerableUntil,
                    DeathStats::new
            );

    public static final MapCodec<DeathStats> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.optionalFieldOf("total_deaths", 0).forGetter(stats -> stats.totalDeaths),
            Codec.unboundedMap(Codec.STRING, Codec.INT)
                    .optionalFieldOf("type_deaths", Map.of())
                    .forGetter(stats -> stats.typeDeaths),
            Codec.unboundedMap(Codec.STRING, Codec.INT)
                    .optionalFieldOf("mob_deaths", Map.of())
                    .forGetter(stats -> stats.mobDeaths),
            Codec.LONG.optionalFieldOf("wear_ticks", 0L)
                    .forGetter(stats -> stats.wearTicks),
            Codec.LONG.optionalFieldOf("death_ability_cooldown", 0L)
                    .forGetter(stats -> stats.deathAbilityCooldownUntil),
            Codec.LONG.optionalFieldOf("hardcore_cooldown", 0L)
                    .forGetter(stats -> stats.hardcoreCooldownUntil),
            Codec.LONG.optionalFieldOf("ouroboros_cooldown", 0L)
                    .forGetter(stats -> stats.ouroborosCooldownUntil),
            Codec.LONG.optionalFieldOf("ouroboros_invulnerable", 0L)
                    .forGetter(stats -> stats.ouroborosInvulnerableUntil)
    ).apply(instance, DeathStats::new));

    public int totalDeaths;
    public final Map<String, Integer> typeDeaths;
    public final Map<String, Integer> mobDeaths;
    public long wearTicks;
    public long deathAbilityCooldownUntil;
    public long hardcoreCooldownUntil;
    public long ouroborosCooldownUntil;
    public long ouroborosInvulnerableUntil;

    public DeathStats() {
        this(0, Map.of(), Map.of(), 0L, 0L, 0L, 0L, 0L);
    }

    public DeathStats(int totalDeaths, Map<String, Integer> typeDeaths,
                      Map<String, Integer> mobDeaths, long wearTicks,
                      long deathAbilityCooldownUntil, long hardcoreCooldownUntil,
                      long ouroborosCooldownUntil, long ouroborosInvulnerableUntil) {
        this.totalDeaths = totalDeaths;
        this.typeDeaths = new HashMap<>(typeDeaths);
        this.mobDeaths = new HashMap<>(mobDeaths);
        this.wearTicks = wearTicks;
        this.deathAbilityCooldownUntil = deathAbilityCooldownUntil;
        this.hardcoreCooldownUntil = hardcoreCooldownUntil;
        this.ouroborosCooldownUntil = ouroborosCooldownUntil;
        this.ouroborosInvulnerableUntil = ouroborosInvulnerableUntil;
    }
}
