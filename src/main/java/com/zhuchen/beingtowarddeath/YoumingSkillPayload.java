package com.zhuchen.beingtowarddeath;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * 客户端按下 R 键（幽冥技能键）时发送给服务端的主动技能请求。
 *
 * <p>服务端由 {@link YoumingSkills#useActive} 路由：主手持有幽冥武器时优先施放对应武器主动技能，
 * 否则在完整四件套时尝试施放「幽冥降临」。
 */
public record YoumingSkillPayload() implements CustomPacketPayload {
    public static final YoumingSkillPayload INSTANCE = new YoumingSkillPayload();
    public static final Type<YoumingSkillPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "use_youming_skill"));
    public static final StreamCodec<RegistryFriendlyByteBuf, YoumingSkillPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<YoumingSkillPayload> type() {
        return TYPE;
    }
}
