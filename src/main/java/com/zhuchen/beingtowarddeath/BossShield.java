package com.zhuchen.beingtowarddeath;

import net.minecraft.util.RandomSource;

/**
 * 第一阶段十二色护盾状态。仅服务器端维护；只在第一阶段生效。
 *
 * <p>规则：护盾存在期间免疫所有伤害；命中对应颜色的伤害消耗一层；灰色护盾命中不消耗。
 * 层数归零后进入恢复计时，恢复计时结束时重新获得三层灰色护盾。
 */
public final class BossShield {
    private ShieldType color = ShieldType.GRAY;
    private int layers;
    private long colorChangeTick;
    /** 恢复计时结束的游戏时间；小于 0 表示未在恢复中。 */
    private long recoverTick = -1L;

    /** 开局或恢复后重新获得三层灰色护盾，并开始 10 秒灰色计时。 */
    public void restore(long now) {
        this.color = ShieldType.GRAY;
        this.layers = BossConfig.SHIELD_LAYERS;
        this.colorChangeTick = now + BossConfig.SHIELD_OPENING_TICKS;
        this.recoverTick = -1L;
    }

    public ShieldType color() {
        return color;
    }

    public int layers() {
        return layers;
    }

    public boolean isActive() {
        return layers > 0;
    }

    public boolean isRecovering() {
        return recoverTick >= 0L;
    }

    /**
     * 护盾吸收一次已通过判定的伤害。
     *
     * @param type 伤害对应的护盾类型，无对应类型时为 {@code null}
     * @return 层数归零时返回 {@code true}；恢复计时已开始，不在此处播放格挡
     */
    public boolean absorb(ShieldType type, long now) {
        if (layers <= 0) {
            return false;
        }
        if (color != ShieldType.GRAY && type == color) {
            layers--;
        }
        if (layers <= 0) {
            layers = 0;
            recoverTick = now + BossConfig.SHIELD_RECOVERY_TICKS;
            return true;
        }
        return false;
    }

    /** 每 tick 调用：处理颜色切换与恢复计时；恢复计时结束时返回 {@code true}，由调用方播放格挡并 `restore`。 */
    public boolean tick(long now, RandomSource random) {
        if (recoverTick >= 0L) {
            return now >= recoverTick;
        }
        if (layers > 0 && now >= colorChangeTick) {
            color = pickColor(random);
            colorChangeTick = now + BossConfig.SHIELD_COLOR_TICKS;
        }
        return false;
    }

    /** 从非灰色护盾中随机选择；尽量与当前颜色不同。 */
    private ShieldType pickColor(RandomSource random) {
        ShieldType next = ShieldType.COLORED.get(random.nextInt(ShieldType.COLORED.size()));
        if (next == color && ShieldType.COLORED.size() > 1) {
            next = ShieldType.COLORED.get((ShieldType.COLORED.indexOf(next) + 1) % ShieldType.COLORED.size());
        }
        return next;
    }
}
