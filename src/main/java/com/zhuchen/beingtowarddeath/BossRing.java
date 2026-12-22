package com.zhuchen.beingtowarddeath;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 召唤者「逆殁之环」数据读取：亡者军团的怪物来源，以及第二阶段的减伤快照。
 *
 * <p>只读取 {@link DeathStats} 中已记录的数据，不修改玩家数据。
 */
public final class BossRing {
    private BossRing() {
    }

    /**
     * 第二阶段减伤快照：整体减伤与按伤害类型的减伤，均按逆殁之环的规则计算。
     *
     * <p>TODO：「生物减伤」需要攻击者为生物；Boss 只承受召唤者（玩家）的伤害，因此此处不应用生物减伤，待开发者确认。
     */
    public record Reduction(double overall, Map<String, Double> byType) {
        public static final Reduction NONE = new Reduction(0.0D, Map.of());

        /** 与逆殁之环相同：各项减伤相加后，伤害乘以 (1 - 总减伤)。 */
        public float apply(float damage, String msgId) {
            double reduction = overall + byType.getOrDefault(msgId, 0.0D);
            return (float) (damage * Math.max(0.0D, 1.0D - reduction));
        }
    }

    public static Reduction snapshot(DeathStats stats) {
        Map<String, Double> byType = new HashMap<>();
        double perDeath = BossConfig.DEATH_RING_REDUCTION_PER_DEATH;
        double cap = BossConfig.DEATH_RING_REDUCTION_CAP;
        for (Map.Entry<String, Integer> entry : stats.typeDeaths.entrySet()) {
            byType.put(entry.getKey(), Math.min(entry.getValue() * perDeath, cap));
        }
        return new Reduction(Math.min(stats.totalDeaths * perDeath, cap), Map.copyOf(byType));
    }

    /** Boss 级生物：亡者军团每波最多生成一只。 */
    private static final Set<EntityType<?>> BOSS_TYPES = Set.of(
            EntityType.ENDER_DRAGON, EntityType.WITHER, EntityType.ELDER_GUARDIAN, EntityType.WARDEN);

    /** 是否为 Boss 级生物（含本模组幽冥之主）。 */
    public static boolean isBossType(EntityType<?> type) {
        return BOSS_TYPES.contains(type) || type == BeingTowardDeath.YOU_MING_BOSS.get();
    }

    /** 从逆殁之环记录的「曾杀死过玩家的生物」中按次数加权随机选择；排除幽冥之主与末影龙。 */
    public static EntityType<?> pickMob(DeathStats stats, RandomSource random) {
        return pickMob(stats, random, true);
    }

    /**
     * 从逆殁之环记录中按次数加权随机选择。
     *
     * @param allowBoss 为 false 时排除 Boss 级生物，用于「每波最多一只 Boss」的后续抽取
     */
    public static EntityType<?> pickMob(DeathStats stats, RandomSource random, boolean allowBoss) {
        List<Map.Entry<String, Integer>> entries = stats.mobDeaths.entrySet().stream()
                .filter(entry -> entry.getValue() > 0)
                .filter(entry -> {
                    EntityType<?> type = resolve(entry.getKey());
                    return type != null && (allowBoss || !isBossType(type));
                })
                .filter(entry -> resolve(entry.getKey()) != BeingTowardDeath.YOU_MING_BOSS.get())
                .filter(entry -> resolve(entry.getKey()) != EntityType.ENDER_DRAGON)
                .toList();
        if (entries.isEmpty()) {
            // TODO：无记录时的回退怪物未确定，此处为占位。
            return EntityType.ZOMBIE;
        }
        int total = entries.stream().mapToInt(Map.Entry::getValue).sum();
        int roll = random.nextInt(total);
        for (Map.Entry<String, Integer> entry : entries) {
            roll -= entry.getValue();
            if (roll < 0) {
                return resolve(entry.getKey());
            }
        }
        return EntityType.ZOMBIE;
    }

    private static EntityType<?> resolve(String key) {
        Identifier id = Identifier.tryParse(key);
        if (id == null) {
            return null;
        }
        return BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }
}
