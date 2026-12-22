package com.zhuchen.beingtowarddeath;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public final class CalamityData {
    public static final com.mojang.serialization.MapCodec<CalamityData> CODEC =
            RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Codec.STRING.optionalFieldOf("crystal", "").forGetter(data -> data.crystalId),
                    Codec.INT.optionalFieldOf("count", 0).forGetter(data -> data.count)
            ).apply(instance, CalamityData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CalamityData> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, data -> data.crystalId,
                    ByteBufCodecs.VAR_INT, data -> data.count,
                    CalamityData::new
            );

    public String crystalId;
    public int count;

    public CalamityData() {
        this("", 0);
    }

    public CalamityData(String crystalId, int count) {
        this.crystalId = crystalId;
        this.count = count;
    }
}
