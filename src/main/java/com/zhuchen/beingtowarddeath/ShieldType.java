package com.zhuchen.beingtowarddeath;

import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;

import java.util.List;
import java.util.Locale;

/**
 * 十二色护盾。每种护盾对应一类伤害；灰色为通用护盾，命中不消耗层数。
 *
 * <p>伤害类型映射为占位映射，TODO：与原版及模组伤害类型的完整映射待开发者确认（设计文档第十节）。
 */
public enum ShieldType {
    GRAY(0xAAAAAA, DamageTypes.GENERIC),
    ORANGE(0xFF8000, DamageTypes.EXPLOSION),
    DARK_BLUE(0x1E3A8A, DamageTypes.DROWN),
    WHITE(0xFFFFFF, DamageTypes.ARROW),
    BLACK(0x1A1A1A, DamageTypes.WITHER),
    RED(0xE02020, DamageTypes.ON_FIRE),
    MAGENTA(0xFF00FF, DamageTypes.MAGIC),
    LIGHT_BLUE(0x80D8FF, DamageTypes.FREEZE),
    PURPLE(0x8000C0, DamageTypes.FELL_OUT_OF_WORLD),
    PINK(0xFF9AC8, DamageTypes.FALL),
    BROWN(0x7A4A1E, DamageTypes.STARVE),
    YELLOW(0xFFFF00, DamageTypes.LIGHTNING_BOLT);

    /** 非灰色护盾，用于随机切换。 */
    public static final List<ShieldType> COLORED = List.of(
            ORANGE, DARK_BLUE, WHITE, BLACK, RED, MAGENTA, LIGHT_BLUE, PURPLE, PINK, BROWN, YELLOW);

    private final int color;
    /** 随机攻击与文档所用的代表性伤害类型。 */
    private final ResourceKey<DamageType> key;

    ShieldType(int color, ResourceKey<DamageType> key) {
        this.color = color;
        this.key = key;
    }

    public int color() {
        return color;
    }

    public String translationKey() {
        return "shield.beingtowarddeath." + name().toLowerCase(Locale.ROOT);
    }

    /** 对应伤害类型的主键，用于随机攻击；灰色返回通用伤害。 */
    public ResourceKey<DamageType> primaryKey() {
        return key;
    }

    /** 伤害来源是否为本护盾对应的类型。灰色护盾对应任意伤害，但不消耗层数。 */
    public boolean matches(DamageSource source) {
        return switch (this) {
            case GRAY -> true;
            case ORANGE -> source.is(DamageTypeTags.IS_EXPLOSION);
            case DARK_BLUE -> source.is(DamageTypeTags.IS_DROWNING)
                    || source.is(DamageTypes.IN_WALL)
                    || source.is(DamageTypes.CRAMMING)
                    || source.is(DamageTypes.DRY_OUT);
            case WHITE -> source.is(DamageTypeTags.IS_PROJECTILE);
            case BLACK -> source.is(DamageTypes.WITHER);
            case RED -> source.is(DamageTypeTags.IS_FIRE);
            case MAGENTA -> source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC);
            case LIGHT_BLUE -> source.is(DamageTypes.FREEZE) || source.is(DamageTypeTags.IS_FREEZING);
            case PURPLE -> source.is(DamageTypes.FELL_OUT_OF_WORLD);
            case PINK -> source.is(DamageTypes.FALL)
                    || source.is(DamageTypes.FALLING_ANVIL)
                    || source.is(DamageTypes.FALLING_BLOCK)
                    || source.is(DamageTypes.FALLING_STALACTITE)
                    || source.is(DamageTypes.STALAGMITE);
            case BROWN -> source.is(DamageTypes.STARVE);
            case YELLOW -> source.is(DamageTypes.LIGHTNING_BOLT) || source.is(DamageTypeTags.IS_LIGHTNING);
        };
    }

    /** 根据伤害来源判定对应的护盾类型；不匹配任何类型时返回 {@code null}。 */
    public static ShieldType of(DamageSource source) {
        for (ShieldType type : values()) {
            if (type == GRAY) {
                continue;
            }
            if (type.matches(source)) {
                return type;
            }
        }
        return null;
    }
}
