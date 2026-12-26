package com.zhuchen.beingtowarddeath;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.registries.DeferredItem;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 爆裂结晶套装的注册与共享规则：爆裂重锤（主手武器）与爆裂核心（护符饰品）。
 *
 * <p>爆裂重锤 {@code explosion_hammer}：攻击伤害 11 点、攻击速度 0.8（玩家基础 1.0 攻击伤害与
 * 4.0 攻击速度之上分别加 10.0 与 -3.2 的物品修饰符），不可破坏、抗火、史诗稀有度。
 * 所有爆裂伤害统一使用 {@link DamageTypes#EXPLOSION}（{@link DamageTypeTags#IS_EXPLOSION}），
 * 只通过额外伤害接口结算，不调用 {@code Level#explode}，不会破坏方块。
 *
 * <p>爆裂核心 {@code explosion_core}：仅可装备于 Curios {@code charm} 栏位。佩戴者造成的爆裂伤害
 * +10%，受到的爆裂伤害 -25%；只对爆炸类型伤害生效。是否佩戴以 Curios 查询的布尔结果判定，不叠加。
 *
 * <p>共鸣「爆裂共振」：主手为爆裂重锤且佩戴爆裂核心时生效（由 {@link #resonanceActive(Player)} 动态计算，
 * 不保存状态，因此卸下立即失效、不重置技能冷却）：冲击波范围 3→4 格、冲击波伤害 +10%、反震概率 10%→15%。
 *
 * <p>各项数值集中在 {@link BossConfig}，可通过 common config 调整。
 */
public final class ExplosionEquipment {
    private ExplosionEquipment() {
    }

    /** 强制初始化本类；须在注册表事件触发前调用（物品在静态初始化时注册到 {@code BeingTowardDeath.ITEMS}）。 */
    public static void bootstrap() {
    }

    // ------------------------------------------------------------------
    // 爆裂重锤属性
    // ------------------------------------------------------------------

    /**
     * 下界合金剑同款 {@code sword(...)} 基线：6.0 + 下界合金材料加成 4.0 = 10.0 物品修饰符，
     * 加上玩家基础攻击伤害 1.0 后实际攻击伤害为 11.0。
     */
    private static final float HAMMER_DAMAGE_BASELINE = 6.0F;
    /** 攻击速度修饰符：玩家基础 4.0 + (-3.2) = 0.8 攻击速度（不是攻击间隔）。 */
    private static final float HAMMER_ATTACK_SPEED_BASELINE = -3.2F;
    /** 实际攻击伤害（11 点），冲击扩散与陨爆的“武器基础伤害”计算基准。 */
    public static final float HAMMER_ATTACK_DAMAGE = 1.0F + HAMMER_DAMAGE_BASELINE
            + ToolMaterial.NETHERITE.attackDamageBonus();
    /** 实际攻击速度（0.8 次/秒）。 */
    public static final float HAMMER_ATTACK_SPEED = 4.0F + HAMMER_ATTACK_SPEED_BASELINE;

    public static final DeferredItem<Item> HAMMER = BeingTowardDeath.ITEMS.registerItem("explosion_hammer",
            properties -> new Item(hammerProperties(properties)));

    public static final DeferredItem<ExplosionCoreItem> CORE = BeingTowardDeath.ITEMS.registerItem(
            "explosion_core",
            properties -> new ExplosionCoreItem(properties.stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    private static Item.Properties hammerProperties(Item.Properties properties) {
        return properties
                .sword(ToolMaterial.NETHERITE, HAMMER_DAMAGE_BASELINE, HAMMER_ATTACK_SPEED_BASELINE)
                .attributes(hammerAttributes())
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                .fireResistant()
                .rarity(Rarity.EPIC);
    }

    /** 显式声明主手攻击伤害与攻击速度修饰符（替换 {@code sword(...)} 生成的默认修饰符，数值一致）。 */
    private static ItemAttributeModifiers hammerAttributes() {
        double damageModifier = HAMMER_ATTACK_DAMAGE - 1.0D;
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                        damageModifier, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                        HAMMER_ATTACK_SPEED_BASELINE, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    public static boolean isHammer(ItemStack stack) {
        return stack.is(HAMMER.get());
    }

    public static boolean isCore(ItemStack stack) {
        return stack.is(CORE.get());
    }

    // ------------------------------------------------------------------
    // 核心与共鸣状态
    // ------------------------------------------------------------------

    /** 玩家当前是否佩戴爆裂核心（Curios 护符栏位存在即生效；布尔判定不叠加）。 */
    public static boolean hasCore(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.findFirstCurio(CORE.get()))
                .isPresent();
    }

    /** 共鸣「爆裂共振」：主手为爆裂重锤且佩戴爆裂核心；每次事件动态计算，不保存状态。 */
    public static boolean resonanceActive(Player player) {
        return isHammer(player.getMainHandItem()) && hasCore(player);
    }

    /** 核心的爆裂增伤倍率（未佩戴为 0）。 */
    public static double coreDamageBonus(Player player) {
        return hasCore(player) ? Math.max(0.0D, BossConfig.EXPLOSION_CORE_DAMAGE_BONUS) : 0.0D;
    }

    // ------------------------------------------------------------------
    // 核心：爆裂类型增伤 / 减伤
    // ------------------------------------------------------------------

    /**
     * 爆裂核心的造成伤害加成（仅爆炸类型）。统一在伤害事件 {@code LivingDamageEvent.Pre} 中调用，
     * 因此玩家造成的常规爆炸伤害、额外爆裂伤害（冲击扩散/陨爆/爆裂反震/之触等）都会恰好乘一次
     * {@code 1 + 核心增伤}；近战直击等非爆炸伤害不受影响。对 Boss 时会保证增伤后的数值不超过
     * 伤害上限，避免在 Boss 已按 {@link BossConfig#DAMAGE_CAP} 截断后又被放大。
     */
    public static float modifyOutgoingExplosionDamage(ServerPlayer player, LivingEntity target,
                                                      DamageSource source, float damage) {
        if (damage <= 0.0F || !source.is(DamageTypeTags.IS_EXPLOSION)) {
            return damage;
        }
        double bonus = coreDamageBonus(player);
        if (bonus <= 0.0D) {
            return damage;
        }
        float scaled = (float) (damage * (1.0D + bonus));
        if (target instanceof YouMingBossEntity) {
            scaled = Math.min(scaled, Math.max(damage, BossConfig.DAMAGE_CAP));
        }
        return scaled;
    }

    /**
     * 爆裂核心的受到伤害减免（仅爆炸类型，减伤 25%）。在 {@code LivingDamageEvent.Pre} 中、
     * 额外伤害的提前返回之前调用，因此普通爆炸伤害与额外爆裂伤害统一按同一规则减免，
     * 并与幽冥盔甲等其它减伤/吸收乘算。穿透无敌的即死来源不受影响。
     */
    public static float reduceIncomingExplosionDamage(ServerPlayer player, DamageSource source, float damage) {
        if (damage <= 0.0F || !source.is(DamageTypeTags.IS_EXPLOSION) || !hasCore(player)) {
            return damage;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || source.is(DamageTypes.FELL_OUT_OF_WORLD)
                || source.is(DamageTypes.GENERIC_KILL)) {
            return damage;
        }
        double reduction = Math.clamp(BossConfig.EXPLOSION_CORE_DAMAGE_REDUCTION, 0.0D, 1.0D);
        if (reduction <= 0.0D) {
            return damage;
        }
        return (float) (damage * (1.0D - reduction));
    }

    // ------------------------------------------------------------------
    // 额外爆裂伤害
    // ------------------------------------------------------------------

    /**
     * 以「额外伤害」上下文对目标造成一次爆裂类型伤害（{@link DamageTypes#EXPLOSION}）：
     * <ul>
     *   <li>使用 {@link BeingTowardDeath#runAsExtra(Runnable)}，不会递归触发冲击扩散、爆裂反震、
     *       触之效果、厄难水晶或精英追加伤害；</li>
     *   <li>临时把 {@code invulnerableTime} 置 0 以免被原版受击无敌帧吞掉，若目标拒绝该次伤害
     *       （无敌、创造模式、Boss 护盾阶段等）则恢复原值；</li>
     *   <li>仍完整经过 {@code YouMingBossEntity#hurtServer} 的阶段、护盾、0.5 秒伤害闸门与
     *       {@link BossConfig#DAMAGE_CAP} 单次上限，以及精英免疫/减伤规则；</li>
     *   <li>只扣血，不产生爆炸方块破坏。</li>
     * </ul>
     *
     * @return 目标实际损失的生命值（不含伤害吸收）
     */
    public static float dealExplosionExtra(ServerLevel level, ServerPlayer owner, LivingEntity target, float amount) {
        if (amount <= 0.0F || target == null || !target.isAlive() || target.level() != level) {
            return 0.0F;
        }
        float before = target.getHealth();
        DamageSource source = BeingTowardDeath.source(level, DamageTypes.EXPLOSION, owner);
        BeingTowardDeath.runAsExtra(() -> {
            int previousInvulnerableTime = target.invulnerableTime;
            target.invulnerableTime = 0;
            boolean applied = target.hurtServer(level, source, amount);
            if (!applied) {
                // 原版在伤害被拦截时不会重设受击无敌帧，恢复原值避免目标永久失去无敌帧。
                target.invulnerableTime = previousInvulnerableTime;
            }
        });
        return Math.max(0.0F, before - target.getHealth());
    }
}
