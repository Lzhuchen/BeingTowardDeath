package com.zhuchen.beingtowarddeath;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * 幽冥武器：与幽冥盔甲同材质的四件武器（巨剑、长镰、战斧、长弓）。
 *
 * <p>全部不可破坏、抗火，附魔能力 15。属性（含下界合金 +4 攻击伤害加成）：
 * <ul>
 *   <li>幽冥巨剑 {@code youming_greatsword}：12 伤害、1.1 攻速、攻击距离 +1.0；</li>
 *   <li>幽冥长镰 {@code youming_scythe}：10 伤害、1.6 攻速、攻击距离 +1.5；</li>
 *   <li>幽冥战斧 {@code youming_axe}：11 伤害、0.9 攻速、攻击距离 +0.5，可击破盾牌；</li>
 *   <li>幽冥长弓 {@code youming_bow}：蓄力越久箭速与伤害越高，满蓄最大并暴击（见 {@link YoumingBowItem}）。</li>
 * </ul>
 *
 * <p>战斗机制：
 * <ul>
 *   <li>巨剑：命中积累幽冥印记（上限 4 层、6 秒），满层后下次命中释放幽冥斩击（额外 10 点魔法伤害）；</li>
 *   <li>长镰：命中对目标周围 2.5 格内最多 4 个非友方造成部分伤害，并按实际生命伤害回血（普通敌对 20%，
 *       玩家/Boss/精英 5%），每次攻击回血上限 4 点；</li>
 *   <li>战斧：对高护甲目标获得有限护甲穿透（护甲≥10 时额外 15% 护甲值，上限 3 点），对护盾/吸收目标
 *       额外 4 点破盾伤害；连续命中同一目标积累破甲（最多 5 层、8 秒，每层使其多受 3% 伤害）；</li>
 *   <li>长弓：命中施加幽冥标记（最多 5 层、10 秒），被标记者受到该玩家后续攻击时额外承受
 *       每层 3% 实际伤害的魔法伤害（单次上限 4 点）。</li>
 * </ul>
 *
 * <p>主动技能（默认 R 键，冷却均保存在 {@link YoumingData} 中，不因穿脱/重登重置）：
 * 巨剑「幽冥重斩」、长镰「幽冥收割」、战斧「破盾重击」、长弓「幽冥追猎箭」。
 */
public final class YoumingWeapons {
    private YoumingWeapons() {
    }

    /** 强制初始化本类；须在注册表事件触发前调用。 */
    public static void bootstrap() {
    }

    /** 主动技能冷却在 {@link YoumingData#weaponCooldowns} 中的下标。 */
    public static final int COOLDOWN_GREATSWORD = 0;
    public static final int COOLDOWN_SCYTHE = 1;
    public static final int COOLDOWN_AXE = 2;
    public static final int COOLDOWN_BOW = 3;

    /** 攻击距离（实体交互距离）修饰符 ID。 */
    private static final Identifier REACH_ID =
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "youming_weapon_reach");

    /** 巨剑：8 基础 + 4 材料 = 12 伤害；攻速 -2.9 → 1.1。 */
    public static final float GREATSWORD_DAMAGE_BASELINE = 8.0F;
    public static final float GREATSWORD_ATTACK_SPEED = -2.9F;
    public static final double GREATSWORD_REACH = 1.0D;
    /** 长镰：6 基础 + 4 材料 = 10 伤害；攻速 -2.4 → 1.6。 */
    public static final float SCYTHE_DAMAGE_BASELINE = 6.0F;
    public static final float SCYTHE_ATTACK_SPEED = -2.4F;
    public static final double SCYTHE_REACH = 1.5D;
    /** 战斧：7 基础 + 4 材料 = 11 伤害；攻速 -3.1 → 0.9。 */
    public static final float AXE_DAMAGE_BASELINE = 7.0F;
    public static final float AXE_ATTACK_SPEED = -3.1F;
    public static final double AXE_REACH = 0.5D;

    public static final DeferredItem<Item> GREATSWORD = BeingTowardDeath.ITEMS.registerItem("youming_greatsword",
            properties -> new Item(melee(properties.sword(ToolMaterial.NETHERITE,
                    GREATSWORD_DAMAGE_BASELINE, GREATSWORD_ATTACK_SPEED),
                    GREATSWORD_DAMAGE_BASELINE, GREATSWORD_ATTACK_SPEED, GREATSWORD_REACH)));

    public static final DeferredItem<Item> SCYTHE = BeingTowardDeath.ITEMS.registerItem("youming_scythe",
            properties -> new Item(melee(properties.sword(ToolMaterial.NETHERITE,
                    SCYTHE_DAMAGE_BASELINE, SCYTHE_ATTACK_SPEED),
                    SCYTHE_DAMAGE_BASELINE, SCYTHE_ATTACK_SPEED, SCYTHE_REACH)));

    public static final DeferredItem<Item> AXE = BeingTowardDeath.ITEMS.registerItem("youming_axe",
            properties -> new Item(melee(properties.axe(ToolMaterial.NETHERITE,
                    AXE_DAMAGE_BASELINE, AXE_ATTACK_SPEED),
                    AXE_DAMAGE_BASELINE, AXE_ATTACK_SPEED, AXE_REACH)));

    public static final DeferredItem<YoumingBowItem> BOW = BeingTowardDeath.ITEMS.registerItem("youming_bow",
            properties -> new YoumingBowItem(properties
                    .durability(ToolMaterial.NETHERITE.durability())
                    .enchantable(1)
                    .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                    .fireResistant()
                    .rarity(Rarity.EPIC)));

    /** 统一加上不可破坏、抗火、史诗稀有度与带攻击距离的属性修饰符。 */
    private static Item.Properties melee(Item.Properties properties, float damageBaseline,
            float attackSpeedBaseline, double reach) {
        return properties
                .attributes(meleeAttributes(damageBaseline, attackSpeedBaseline, reach))
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                .fireResistant()
                .rarity(Rarity.EPIC);
    }

    private static ItemAttributeModifiers meleeAttributes(float damageBaseline, float attackSpeedBaseline,
            double reach) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                        damageBaseline + ToolMaterial.NETHERITE.attackDamageBonus(),
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                        attackSpeedBaseline, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        if (reach != 0.0D) {
            builder.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(REACH_ID,
                    reach, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        }
        return builder.build();
    }

    /** 该物品是否为幽冥武器之一。 */
    public static boolean isWeapon(ItemStack stack) {
        return stack.is(GREATSWORD.get()) || stack.is(SCYTHE.get())
                || stack.is(AXE.get()) || stack.is(BOW.get());
    }

    // ------------------------------------------------------------------
    // 战斗状态（攻击者 × 目标，仅服务器端内存）
    // ------------------------------------------------------------------

    private record MarkKey(UUID target, UUID attacker) {
    }

    private static final class Marks {
        int count;
        long expire;
    }

    private static final class SunderState {
        UUID target;
        int stacks;
        long expire;
    }

    private static final class Hunt {
        final ServerLevel level;
        final UUID arrow;
        final UUID owner;
        final UUID target;
        final long expireTick;
        final double range;

        Hunt(ServerLevel level, UUID arrow, UUID owner, UUID target, long expireTick, double range) {
            this.level = level;
            this.arrow = arrow;
            this.owner = owner;
            this.target = target;
            this.expireTick = expireTick;
            this.range = range;
        }
    }

    private static final Map<MarkKey, Marks> GREATSWORD_MARKS = new HashMap<>();
    private static final Map<MarkKey, Marks> BOW_MARKS = new HashMap<>();
    private static final Map<UUID, SunderState> SUNDER = new HashMap<>();
    private static final Map<UUID, Hunt> HUNTING_ARROWS = new HashMap<>();

    private static Marks activeMark(Map<MarkKey, Marks> map, MarkKey key, long now) {
        Marks marks = map.get(key);
        if (marks == null) {
            return null;
        }
        if (marks.expire <= now || marks.count <= 0) {
            map.remove(key);
            return null;
        }
        return marks;
    }

    // ------------------------------------------------------------------
    // 伤害修正（LivingDamageEvent.Pre，由 BeingTowardDeath 调用）
    // ------------------------------------------------------------------

    /** 玩家以战斧攻击时的伤害修正：有限护甲穿透、护盾额外伤害、破甲易伤。 */
    public static float modifyAttackDamage(ServerPlayer player, LivingEntity target, float damage) {
        if (damage <= 0.0F || target == null || !player.getMainHandItem().is(AXE.get())) {
            return damage;
        }
        long now = player.level().getGameTime();
        double armor = Math.max(0.0D, target.getArmorValue());
        double threshold = Math.max(0.0D, BossConfig.YOUMING_AXE_ARMOR_PEN_THRESHOLD);
        if (armor > 0.0D && armor >= threshold) {
            double ratio = Math.max(0.0D, BossConfig.YOUMING_AXE_ARMOR_PEN_RATIO);
            double cap = Math.max(0.0D, BossConfig.YOUMING_AXE_ARMOR_PEN_CAP);
            damage += (float) Math.min(armor * ratio, cap);
        }
        if (hasShieldLike(target)) {
            damage += (float) Math.max(0.0D, BossConfig.YOUMING_AXE_SHIELD_BONUS_DAMAGE);
        }
        SunderState sunder = SUNDER.get(player.getUUID());
        if (sunder != null && target.getUUID().equals(sunder.target) && now < sunder.expire) {
            double perStack = Math.max(0.0D, BossConfig.YOUMING_AXE_SUNDER_DAMAGE_PER_STACK);
            damage *= (float) (1.0D + sunder.stacks * perStack);
        }
        return damage;
    }

    private static boolean hasShieldLike(LivingEntity target) {
        if (target.getAbsorptionAmount() > 0.01F) {
            return true;
        }
        if (target.isBlocking()) {
            return true;
        }
        return target instanceof YouMingBossEntity boss && boss.hasCombatShield();
    }

    // ------------------------------------------------------------------
    // 命中结算（LivingDamageEvent.Post，由 BeingTowardDeath 调用）
    // ------------------------------------------------------------------

    public static void onAttackLanded(ServerPlayer player, LivingEntity target, DamageSource source,
                                      float healthDamage, ServerLevel level, long now) {
        if (healthDamage <= 0.0F) {
            return;
        }
        UUID playerId = player.getUUID();
        ItemStack main = player.getMainHandItem();
        boolean directMelee = source.getDirectEntity() == player;
        boolean bowHit = isBowAttack(source, player, main);

        // 幽冥胸甲：造成实际伤害刷新脱战计时
        if (YoumingArmor.hasChestplate(player)) {
            YoumingData data = player.getData(BeingTowardDeath.YOUMING);
            if (data.barrierLastCombatTick != now) {
                data.barrierLastCombatTick = now;
                data.dirty = true;
            }
        }

        // 幽冥值：使用幽冥武器造成实际生命伤害（每点 0.5，单次上限 5）
        if (isYoumingAttack(source, player, main)) {
            YoumingData data = player.getData(BeingTowardDeath.YOUMING);
            double gain = Math.min(
                    healthDamage * Math.max(0.0D, BossConfig.YOUMING_ENERGY_GAIN_PER_DAMAGE_DEALT),
                    Math.max(0.0D, BossConfig.YOUMING_ENERGY_GAIN_DEALT_CAP));
            if (gain > 0.0D) {
                data.addEnergy(gain);
            }
        }

        // 幽冥长弓标记：被标记者受到该玩家后续攻击时额外承受魔法伤害（先按命中前层数结算）
        MarkKey bowKey = new MarkKey(target.getUUID(), playerId);
        Marks existingBow = activeMark(BOW_MARKS, bowKey, now);
        if (existingBow != null && existingBow.count > 0) {
            double perStack = Math.max(0.0D, BossConfig.YOUMING_BOW_MARK_DAMAGE_PER_STACK);
            double cap = Math.max(0.0D, BossConfig.YOUMING_BOW_MARK_EXTRA_CAP);
            float extra = (float) Math.min(healthDamage * perStack * existingBow.count, cap);
            if (extra > 0.0F) {
                dealExtraDamage(level, player, target, extra);
            }
        }

        if (directMelee && main.is(GREATSWORD.get())) {
            handleGreatswordHit(player, target, level, now);
        } else if (directMelee && main.is(SCYTHE.get())) {
            handleScytheHit(player, target, healthDamage, level);
        } else if (directMelee && main.is(AXE.get())) {
            handleAxeHit(player, target, now);
        }

        if (bowHit && target.isAlive()) {
            Marks marks = activeMark(BOW_MARKS, bowKey, now);
            if (marks == null) {
                marks = new Marks();
                BOW_MARKS.put(bowKey, marks);
            }
            int max = Math.max(1, BossConfig.YOUMING_BOW_MARK_MAX_STACKS);
            marks.count = Math.min(max, marks.count + 1);
            marks.expire = now + Math.max(1, BossConfig.YOUMING_BOW_MARK_DURATION_TICKS);
        }
    }

    private static boolean isYoumingAttack(DamageSource source, ServerPlayer player, ItemStack main) {
        Entity direct = source.getDirectEntity();
        if (direct == player) {
            return main.is(GREATSWORD.get()) || main.is(SCYTHE.get()) || main.is(AXE.get());
        }
        if (direct instanceof Projectile projectile && projectile.getOwner() == player) {
            ItemStack weapon = source.getWeaponItem();
            return (weapon != null && isWeapon(weapon)) || main.is(BOW.get());
        }
        return false;
    }

    private static boolean isBowAttack(DamageSource source, ServerPlayer player, ItemStack main) {
        Entity direct = source.getDirectEntity();
        if (!(direct instanceof Projectile projectile) || projectile.getOwner() != player) {
            return false;
        }
        ItemStack weapon = source.getWeaponItem();
        return (weapon != null && weapon.is(BOW.get())) || main.is(BOW.get());
    }

    // ---- 巨剑：幽冥印记与斩击 ----

    private static void handleGreatswordHit(ServerPlayer player, LivingEntity target, ServerLevel level, long now) {
        if (!target.isAlive()) {
            return;
        }
        MarkKey key = new MarkKey(target.getUUID(), player.getUUID());
        int max = Math.max(1, BossConfig.YOUMING_GREATSWORD_MARK_MAX_STACKS);
        Marks marks = activeMark(GREATSWORD_MARKS, key, now);
        if (marks != null && marks.count >= max) {
            GREATSWORD_MARKS.remove(key);
            double slash = Math.max(0.0D, BossConfig.YOUMING_GREATSWORD_SLASH_DAMAGE);
            if (slash > 0.0D) {
                dealExtraDamage(level, player, target, (float) slash);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(),
                        target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                        2, 0.0D, 0.0D, 0.0D, 0.0D);
                player.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.8F);
            }
        } else {
            if (marks == null) {
                marks = new Marks();
                GREATSWORD_MARKS.put(key, marks);
            }
            marks.count = Math.min(max, marks.count + 1);
            marks.expire = now + Math.max(1, BossConfig.YOUMING_GREATSWORD_MARK_DURATION_TICKS);
        }
    }

    // ---- 长镰：横扫与吸血 ----

    private static void handleScytheHit(ServerPlayer player, LivingEntity primary, float healthDamage,
                                        ServerLevel level) {
        double heal = lifestealFor(healthDamage, primary);
        double radius = Math.max(0.0D, BossConfig.YOUMING_SCYTHE_CLEAVE_RADIUS);
        double ratio = Math.max(0.0D, BossConfig.YOUMING_SCYTHE_CLEAVE_RATIO);
        int maxTargets = Math.max(0, BossConfig.YOUMING_SCYTHE_CLEAVE_MAX_TARGETS);
        float cleaveDamage = (float) (healthDamage * ratio);
        if (radius > 0.0D && maxTargets > 0 && cleaveDamage > 0.0F) {
            Vec3 center = primary.position();
            double radiusSq = radius * radius;
            AABB area = primary.getBoundingBox().inflate(radius);
            List<LivingEntity> others = level.getEntitiesOfClass(LivingEntity.class, area,
                    candidate -> candidate != player && candidate != primary && candidate.isAlive()
                            && !(candidate instanceof Player other && other.isSpectator())
                            && !RedRoseItem.isFriendly(player, candidate)
                            && candidate.distanceToSqr(center) <= radiusSq);
            others.sort(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(center)));
            int attempted = 0;
            for (LivingEntity other : others) {
                if (attempted >= maxTargets) {
                    break;
                }
                attempted++;
                float actual = dealExtraDamage(level, player, other, cleaveDamage);
                if (actual > 0.0F) {
                    heal += lifestealFor(actual, other);
                }
            }
        }
        double cap = Math.max(0.0D, BossConfig.YOUMING_SCYTHE_LIFESTEAL_CAP_PER_SWING);
        float amount = (float) Math.min(heal, cap);
        if (amount > 0.0F && player.isAlive()) {
            player.heal(amount);
        }
    }

    private static double lifestealFor(float healthDamage, LivingEntity target) {
        if (healthDamage <= 0.0F) {
            return 0.0D;
        }
        if (target instanceof Enemy && !YoumingSkills.isSpecialTarget(target)) {
            return healthDamage * Math.max(0.0D, BossConfig.YOUMING_SCYTHE_LIFESTEAL_HOSTILE);
        }
        return healthDamage * Math.max(0.0D, BossConfig.YOUMING_SCYTHE_LIFESTEAL_SPECIAL);
    }

    // ---- 战斧：破甲层数 ----

    private static void handleAxeHit(ServerPlayer player, LivingEntity target, long now) {
        if (!target.isAlive()) {
            return;
        }
        int max = Math.max(1, BossConfig.YOUMING_AXE_SUNDER_MAX_STACKS);
        SunderState state = SUNDER.computeIfAbsent(player.getUUID(), key -> new SunderState());
        if (target.getUUID().equals(state.target) && now < state.expire) {
            state.stacks = Math.min(max, state.stacks + 1);
        } else {
            state.target = target.getUUID();
            state.stacks = 1;
        }
        state.expire = now + Math.max(1, BossConfig.YOUMING_AXE_SUNDER_DURATION_TICKS);
    }

    // ------------------------------------------------------------------
    // 主动技能
    // ------------------------------------------------------------------

    public static void useGreatswordActive(ServerPlayer player, ServerLevel level) {
        YoumingData data = player.getData(BeingTowardDeath.YOUMING);
        long now = level.getGameTime();
        if (now < data.weaponCooldowns[COOLDOWN_GREATSWORD]) {
            YoumingSkills.sendWeaponCooldown(player, "item.beingtowarddeath.youming_greatsword",
                    data.weaponCooldowns[COOLDOWN_GREATSWORD] - now);
            return;
        }
        LivingEntity target = findSingleTarget(player, level,
                Math.max(0.0D, BossConfig.YOUMING_GREATSWORD_SKILL_RANGE));
        if (target == null) {
            player.sendOverlayMessage(Component.translatable(
                    "message.beingtowarddeath.youming_no_target").withStyle(ChatFormatting.GRAY));
            return;
        }
        data.weaponCooldowns[COOLDOWN_GREATSWORD] = now + Math.max(0, BossConfig.YOUMING_GREATSWORD_SKILL_COOLDOWN_TICKS);
        data.dirty = true;
        double damage = Math.max(0.0D, BossConfig.YOUMING_GREATSWORD_SKILL_DAMAGE);
        dealExtraDamage(level, player, target, (float) damage);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(),
                target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                4, 0.2D, 0.2D, 0.2D, 0.0D);
        player.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.7F);
        player.sendOverlayMessage(Component.translatable(
                "message.beingtowarddeath.youming_greatsword_cast").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    public static void useScytheActive(ServerPlayer player, ServerLevel level) {
        YoumingData data = player.getData(BeingTowardDeath.YOUMING);
        long now = level.getGameTime();
        if (now < data.weaponCooldowns[COOLDOWN_SCYTHE]) {
            YoumingSkills.sendWeaponCooldown(player, "item.beingtowarddeath.youming_scythe",
                    data.weaponCooldowns[COOLDOWN_SCYTHE] - now);
            return;
        }
        data.weaponCooldowns[COOLDOWN_SCYTHE] = now + Math.max(0, BossConfig.YOUMING_SCYTHE_SKILL_COOLDOWN_TICKS);
        data.dirty = true;
        double radius = Math.max(0.0D, BossConfig.YOUMING_SCYTHE_SKILL_RADIUS);
        double damage = Math.max(0.0D, BossConfig.YOUMING_SCYTHE_SKILL_DAMAGE);
        if (radius > 0.0D && damage > 0.0D) {
            double radiusSq = radius * radius;
            AABB area = player.getBoundingBox().inflate(radius);
            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                    candidate -> candidate != player && candidate.isAlive()
                            && !(candidate instanceof Player other && other.isSpectator())
                            && !RedRoseItem.isFriendly(player, candidate)
                            && candidate.distanceToSqr(player) <= radiusSq);
            for (LivingEntity target : targets) {
                dealExtraDamage(level, player, target, (float) damage);
            }
            int points = 24;
            Vec3 center = player.position();
            for (int i = 0; i < points; i++) {
                double angle = (Math.PI * 2.0D * i) / points;
                double x = center.x + Math.cos(angle) * radius;
                double z = center.z + Math.sin(angle) * radius;
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, center.y + 0.4D, z,
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        player.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.6F);
        player.sendOverlayMessage(Component.translatable(
                "message.beingtowarddeath.youming_scythe_cast").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    public static void useAxeActive(ServerPlayer player, ServerLevel level) {
        YoumingData data = player.getData(BeingTowardDeath.YOUMING);
        long now = level.getGameTime();
        if (now < data.weaponCooldowns[COOLDOWN_AXE]) {
            YoumingSkills.sendWeaponCooldown(player, "item.beingtowarddeath.youming_axe",
                    data.weaponCooldowns[COOLDOWN_AXE] - now);
            return;
        }
        LivingEntity target = findSingleTarget(player, level,
                Math.max(0.0D, BossConfig.YOUMING_AXE_SKILL_RANGE));
        if (target == null) {
            player.sendOverlayMessage(Component.translatable(
                    "message.beingtowarddeath.youming_no_target").withStyle(ChatFormatting.GRAY));
            return;
        }
        data.weaponCooldowns[COOLDOWN_AXE] = now + Math.max(0, BossConfig.YOUMING_AXE_SKILL_COOLDOWN_TICKS);
        data.dirty = true;
        double damage = Math.max(0.0D, BossConfig.YOUMING_AXE_SKILL_DAMAGE);
        if (hasShieldLike(target)) {
            damage += Math.max(0.0D, BossConfig.YOUMING_AXE_SKILL_SHIELD_BONUS);
        }
        dealExtraDamage(level, player, target, (float) damage);
        level.sendParticles(ParticleTypes.CRIT, target.getX(),
                target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                10, 0.3D, 0.4D, 0.3D, 0.2D);
        player.playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 0.7F);
        player.sendOverlayMessage(Component.translatable(
                "message.beingtowarddeath.youming_axe_cast").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    public static void useBowActive(ServerPlayer player, ServerLevel level) {
        YoumingData data = player.getData(BeingTowardDeath.YOUMING);
        long now = level.getGameTime();
        if (now < data.weaponCooldowns[COOLDOWN_BOW]) {
            YoumingSkills.sendWeaponCooldown(player, "item.beingtowarddeath.youming_bow",
                    data.weaponCooldowns[COOLDOWN_BOW] - now);
            return;
        }
        double range = Math.max(1.0D, BossConfig.YOUMING_BOW_TRACKING_RANGE);
        LivingEntity target = findMarkedTarget(player, level, range, now);
        if (target == null) {
            player.sendOverlayMessage(Component.translatable(
                    "message.beingtowarddeath.youming_bow_no_mark").withStyle(ChatFormatting.GRAY));
            return;
        }
        data.weaponCooldowns[COOLDOWN_BOW] = now + Math.max(0, BossConfig.YOUMING_BOW_SKILL_COOLDOWN_TICKS);
        data.dirty = true;
        ItemStack bow = player.getMainHandItem();
        Arrow arrow = new Arrow(level, player, new ItemStack(Items.ARROW), bow);
        arrow.setPos(player.getX(), player.getEyeY() - 0.05D, player.getZ());
        Vec3 look = player.getLookAngle();
        double speed = Math.max(0.1D, BossConfig.YOUMING_BOW_TRACKING_SPEED);
        arrow.shoot(look.x, look.y, look.z, (float) speed, 0.0F);
        arrow.setBaseDamage(2.5D);
        arrow.setCritArrow(true);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        level.addFreshEntity(arrow);
        long trackingTicks = Math.max(1, BossConfig.YOUMING_BOW_TRACKING_TICKS);
        HUNTING_ARROWS.put(arrow.getUUID(), new Hunt(level, arrow.getUUID(), player.getUUID(),
                target.getUUID(), now + trackingTicks, range));
        player.playSound(SoundEvents.ARROW_SHOOT, 1.0F, 0.7F);
        player.sendOverlayMessage(Component.translatable(
                "message.beingtowarddeath.youming_bow_cast", target.getDisplayName())
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private static LivingEntity findSingleTarget(ServerPlayer player, ServerLevel level, double range) {
        if (range <= 0.0D) {
            return null;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        AABB area = player.getBoundingBox().inflate(range + 1.0D);
        LivingEntity best = null;
        double bestScore = -Double.MAX_VALUE;
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity != player && entity.isAlive()
                        && !(entity instanceof Player other && other.isSpectator())
                        && !RedRoseItem.isFriendly(player, entity))) {
            Vec3 center = candidate.getBoundingBox().getCenter();
            Vec3 delta = center.subtract(eye);
            double dist = delta.length();
            if (dist > range + candidate.getBbWidth() * 0.5D) {
                continue;
            }
            double dot;
            if (dist < 1.0E-4D) {
                dot = 1.0D;
            } else {
                dot = delta.scale(1.0D / dist).dot(look);
                if (dot < 0.25D && dist > 1.5D) {
                    continue;
                }
            }
            double score = dot * 2.0D - dist / Math.max(1.0D, range);
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private static LivingEntity findMarkedTarget(ServerPlayer player, ServerLevel level, double range, long now) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double rangeSq = range * range;
        LivingEntity best = null;
        double bestScore = -Double.MAX_VALUE;
        for (Map.Entry<MarkKey, Marks> entry : BOW_MARKS.entrySet()) {
            MarkKey key = entry.getKey();
            if (!key.attacker().equals(player.getUUID())) {
                continue;
            }
            Marks marks = entry.getValue();
            if (marks == null || marks.expire <= now || marks.count <= 0) {
                continue;
            }
            Entity entity = level.getEntity(key.target());
            if (!(entity instanceof LivingEntity target) || !target.isAlive() || target.level() != level) {
                continue;
            }
            if (player.distanceToSqr(target) > rangeSq) {
                continue;
            }
            Vec3 delta = target.getBoundingBox().getCenter().subtract(eye);
            double dist = delta.length();
            double dot = dist < 1.0E-4D ? 1.0D : delta.scale(1.0D / dist).dot(look);
            double score = dot * 3.0D - dist / range;
            if (score > bestScore) {
                bestScore = score;
                best = target;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------
    // 额外伤害与追踪箭
    // ------------------------------------------------------------------

    /**
     * 以「额外伤害」上下文对目标造成一次魔法/幽冥伤害，遵守 Boss 护盾、阶段、伤害闸门与上限规则；
     * 返回目标实际损失的生命值（不含吸收护盾），用于长镰按实际伤害限制回血。
     */
    public static float dealExtraDamage(ServerLevel level, ServerPlayer player, LivingEntity target, float amount) {
        if (amount <= 0.0F || !target.isAlive()) {
            return 0.0F;
        }
        float before = target.getHealth();
        DamageSource source = BeingTowardDeath.source(level, DamageTypes.MAGIC, player);
        BeingTowardDeath.runAsExtra(() -> {
            target.invulnerableTime = 0;
            target.hurtServer(level, source, amount);
        });
        float after = target.getHealth();
        return Math.max(0.0F, before - after);
    }

    /** 每 tick 服务器端：推进有限追踪箭；定期清理过期标记。 */
    public static void onLevelTick(ServerLevel level) {
        long now = level.getGameTime();
        if (!HUNTING_ARROWS.isEmpty()) {
            Iterator<Map.Entry<UUID, Hunt>> iterator = HUNTING_ARROWS.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, Hunt> entry = iterator.next();
                Hunt hunt = entry.getValue();
                if (hunt.level != level) {
                    continue;
                }
                Entity arrowEntity = level.getEntity(hunt.arrow);
                // AbstractArrow#isPushedByFluid() 等价于 !isInGround()：已落地/卡住的箭停止追踪，因此追踪箭不会穿方块。
                if (!(arrowEntity instanceof AbstractArrow arrow) || !arrow.isAlive() || arrow.isRemoved()
                        || !arrow.isPushedByFluid() || now >= hunt.expireTick) {
                    iterator.remove();
                    continue;
                }
                Entity targetEntity = level.getEntity(hunt.target);
                if (!(targetEntity instanceof LivingEntity target) || !target.isAlive()
                        || target.level() != level) {
                    iterator.remove();
                    continue;
                }
                if (arrow.distanceToSqr(target) > hunt.range * hunt.range) {
                    iterator.remove();
                    continue;
                }
                Vec3 aim = target.getBoundingBox().getCenter().subtract(arrow.position());
                if (aim.lengthSqr() < 1.0E-6D) {
                    continue;
                }
                double speed = Math.max(0.1D, BossConfig.YOUMING_BOW_TRACKING_SPEED);
                double turn = Math.clamp(BossConfig.YOUMING_BOW_TRACKING_TURN, 0.0D, 1.0D);
                Vec3 current = arrow.getDeltaMovement();
                Vec3 desired = aim.normalize().scale(speed);
                Vec3 next = current.scale(1.0D - turn).add(desired.scale(turn));
                if (next.lengthSqr() > 1.0E-6D && next.length() > speed) {
                    next = next.normalize().scale(speed);
                }
                arrow.setDeltaMovement(next);
                arrow.hurtMarked = true;
            }
        }
        if (now % 200L == 0L) {
            GREATSWORD_MARKS.entrySet().removeIf(e -> e.getValue() == null || e.getValue().expire <= now);
            BOW_MARKS.entrySet().removeIf(e -> e.getValue() == null || e.getValue().expire <= now);
            SUNDER.entrySet().removeIf(e -> e.getValue() == null || e.getValue().expire <= now);
        }
    }

    // ------------------------------------------------------------------
    // 生命周期
    // ------------------------------------------------------------------

    public static void onPlayerDeath(ServerPlayer player) {
        clearPlayerState(player.getUUID());
    }

    public static void onPlayerLoggedOut(Player player) {
        clearPlayerState(player.getUUID());
    }

    public static void onPlayerChangedDimension(ServerPlayer player) {
        HUNTING_ARROWS.entrySet().removeIf(entry ->
                entry.getValue().owner.equals(player.getUUID()) && entry.getValue().level != player.level());
    }

    private static void clearPlayerState(UUID playerId) {
        GREATSWORD_MARKS.entrySet().removeIf(e -> e.getKey().attacker().equals(playerId));
        BOW_MARKS.entrySet().removeIf(e -> e.getKey().attacker().equals(playerId));
        SUNDER.remove(playerId);
        HUNTING_ARROWS.entrySet().removeIf(e -> e.getValue().owner.equals(playerId));
    }
}
