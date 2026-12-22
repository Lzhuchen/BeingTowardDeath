package com.zhuchen.beingtowarddeath;

/**
 * 幽冥之主阶段。
 *
 * <p>第三阶段未设计，暂不实现；新增阶段时在此追加枚举值，并在 {@link YouMingBossEntity} 的阶段分派中接入。
 */
public enum BossPhase {
    /** 登场：完全无敌，检测并清除其他玩家。 */
    INTRO,
    /** 第一阶段：幽冥之王，十二色护盾。 */
    PHASE1,
    /** 过渡阶段：亡者试炼，完全无敌，召唤五波亡者。 */
    TRANSITION,
    /** 第二阶段：幽冥之主。 */
    PHASE2,
    /** 已被击败：小平台出现回城传送门；奖励与成功结算 TODO。 */
    DEFEATED;

    public static BossPhase fromOrdinal(int ordinal) {
        BossPhase[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : INTRO;
    }
}
