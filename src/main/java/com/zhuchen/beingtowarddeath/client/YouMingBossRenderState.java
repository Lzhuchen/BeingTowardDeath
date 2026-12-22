package com.zhuchen.beingtowarddeath.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * 幽冥之主渲染状态：记录当前播放的动画、动画时间与阶段。
 */
public class YouMingBossRenderState extends LivingEntityRenderState {
    /** 当前动画编号，对应 {@link com.zhuchen.beingtowarddeath.YouMingBossEntity} 中的 ANIM_* 常量。 */
    public int animation;
    /** 当前动画已经播放的时间（秒），已包含部分 tick 插值。 */
    public float animationTime;
    /** 是否已经进入二阶段。 */
    public boolean phase2;
}
