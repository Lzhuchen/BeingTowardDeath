package com.zhuchen.beingtowarddeath;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** 客户端按下 V 键时发送给服务端的花朵主动技能请求。 */
public record AbilityPayload() implements CustomPacketPayload {
    public static final AbilityPayload INSTANCE = new AbilityPayload();
    public static final Type<AbilityPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "use_flower_ability"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AbilityPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<AbilityPayload> type() {
        return TYPE;
    }
}
