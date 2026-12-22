package com.zhuchen.beingtowarddeath;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 纯洁之剑与染血之镰的战斗逻辑：
 * 亡灵增伤 / 圣洁 / 击杀回复 / 净化冲击，以及血痕 / 杀戮层数 / 鲜血联动 / 终宴横扫。
 */
public final class FlowerWeapons {
    private static final Identifier REACH_ID = id("scythe_reach");
    private static final Identifier SYNERGY_DAMAGE_ID = id("scythe_synergy_damage");
    private static final Identifier SYNERGY_SPEED_ID = id("scythe_synergy_speed");
    private static final Identifier STACK_DAMAGE_ID = id("scythe_kill_stack_damage");
    private static final Identifier STACK_SPEED_ID = id("scythe_kill_stack_speed");

    private static final Map<UUID, Long> SYNERGY_UNTIL = new HashMap<>();
    private static final Map<UUID, KillStacks> KILL_STACKS = new HashMap<>();

    private FlowerWeapons() {
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, path);
    }

    private static final class KillStacks {
        int count;
        long until;
    }

    // ------------------------------------------------------------------
    // 每 tick
    // ------------------------------------------------------------------

    public static void tick(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        UUID id = player.getUUID();

        boolean holdingScythe = player.getMainHandItem().getItem() instanceof BloodScytheItem;
        boolean feast = FlowerAbilities.isFeastActive(player);
        double reach = 0.0D;
        if (holdingScythe) {
            double base = 3.0D + Math.max(0.0D, BossConfig.BLOOD_SCYTHE_REACH_BONUS);
            reach = feast
                    ? base * Math.max(1.0D, BossConfig.BLOOD_SCYTHE_FEAST_REACH_MULTIPLIER) - 3.0D
                    : Math.max(0.0D, BossConfig.BLOOD_SCYTHE_REACH_BONUS);
        }
        updateModifier(player, Attributes.ENTITY_INTERACTION_RANGE, REACH_ID, reach,
                AttributeModifier.Operation.ADD_VALUE);

        Long synergyUntil = SYNERGY_UNTIL.get(id);
        if (synergyUntil != null && now >= synergyUntil) {
            SYNERGY_UNTIL.remove(id);
            removeModifier(player, Attributes.ATTACK_DAMAGE, SYNERGY_DAMAGE_ID);
            removeModifier(player, Attributes.ATTACK_SPEED, SYNERGY_SPEED_ID);
        }

        KillStacks stacks = KILL_STACKS.get(id);
        if (stacks != null && now >= stacks.until) {
            KILL_STACKS.remove(id);
            removeModifier(player, Attributes.ATTACK_DAMAGE, STACK_DAMAGE_ID);
            removeModifier(player, Attributes.ATTACK_SPEED, STACK_SPEED_ID);
        }

        // 佩戴对应花朵时，自动为背包中的对应武器修复耐久。
        autoRepair(player);

        // 双生花：手持纯洁之剑时持续获得圣洁。
        if (now % 20L == 0L && FlowerAbilities.hasTwinFlowers(player)
                && player.getMainHandItem().getItem() instanceof PureSwordItem) {
            player.addEffect(new MobEffectInstance(BeingTowardDeath.HOLY, 60, 0, false, true, true));
        }

        // 剑刃 / 镰刃发光。
        if (now % 4L == 0L) {
            if (holdingScythe && feast) {
                bladeParticles(player, new DustParticleOptions(0xFF2020, 1.2F));
            } else if (player.getMainHandItem().getItem() instanceof PureSwordItem
                    && FlowerAbilities.isJudgmentActive(player)) {
                bladeParticles(player, ParticleTypes.ENCHANT);
            }
        }
    }

    private static void bladeParticles(ServerPlayer player, ParticleOptions particle) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 look = player.getLookAngle();
        Vec3 origin = player.getEyePosition().add(look.scale(0.8D)).add(0.0D, -0.35D, 0.0D);
        for (int i = 0; i < 3; i++) {
            Vec3 point = origin.add(look.scale(i * 0.5D));
            level.sendParticles(particle, point.x, point.y, point.z, 1, 0.03D, 0.03D, 0.03D, 0.0D);
        }
    }

    // ------------------------------------------------------------------
    // 攻击结算
    // ------------------------------------------------------------------

    /** 攻击伤害修正：纯洁之剑对亡灵 +50%（圣裁期间 +100%），终宴期间染血之镰 +100%。 */
    public static float modifyAttackDamage(ServerPlayer player, LivingEntity target, float damage) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof PureSwordItem && WhiteRoseItem.isUndead(target)) {
            double bonus = FlowerAbilities.isJudgmentActive(player)
                    ? BossConfig.PURE_SWORD_JUDGMENT_UNDEAD_BONUS
                    : BossConfig.PURE_SWORD_UNDEAD_BONUS;
            damage *= (float) (1.0D + Math.max(0.0D, bonus));
        }
        if (main.getItem() instanceof BloodScytheItem && FlowerAbilities.isFeastActive(player)) {
            damage *= (float) (1.0D + Math.max(0.0D, BossConfig.BLOOD_SCYTHE_FEAST_DAMAGE_BONUS));
        }
        return damage;
    }

    /** 近战命中后：圣洁 / 净化冲击 / 血痕 / 终宴横扫 / 鲜血联动。 */
    public static void onAttackLanded(ServerPlayer player, LivingEntity target, float healthDamage) {
        if (healthDamage <= 0.0F) {
            return;
        }
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof PureSwordItem) {
            if (WhiteRoseItem.isUndead(target)) {
                target.addEffect(new MobEffectInstance(BeingTowardDeath.HOLY,
                        Math.max(1, BossConfig.PURE_SWORD_HOLY_DURATION_TICKS),
                        0, false, true, true), player);
            }
            if (!FlowerAbilities.findPureFlower(player).isEmpty()
                    && FlowerAbilities.consumePurePurification(player,
                            Math.max(0, BossConfig.PURE_SWORD_SHOCK_PURIFY_COST))) {
                shockwave(player, target, healthDamage);
            }
        }
        if (main.getItem() instanceof BloodScytheItem) {
            boolean feast = FlowerAbilities.isFeastActive(player);
            boolean twin = FlowerAbilities.hasTwinFlowers(player);
            BloodMarkEffect.applyMark(target, player,
                    Math.max(1, BossConfig.BLOOD_MARK_DURATION_TICKS), feast || twin ? 1 : 0);
            if (feast) {
                sweep(player, target, healthDamage);
            }
            tryActivateSynergy(player);
        }
    }

    /** 净化冲击：以目标为中心 8 格内亡灵受到此次攻击 300% 伤害并被减速。 */
    private static void shockwave(ServerPlayer player, LivingEntity center, float attackDamage) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        double radius = Math.max(0.0D, BossConfig.PURE_SWORD_SHOCK_RADIUS);
        double ratio = Math.max(0.0D, BossConfig.PURE_SWORD_SHOCK_DAMAGE_RATIO);
        if (radius <= 0.0D || ratio <= 0.0D) {
            return;
        }
        float damage = (float) (attackDamage * ratio);
        int slowTicks = Math.max(0, BossConfig.PURE_SWORD_SHOCK_SLOWNESS_TICKS);
        int slowAmplifier = Math.max(0, BossConfig.PURE_SWORD_SHOCK_SLOWNESS_AMPLIFIER);
        AABB area = center.getBoundingBox().inflate(radius);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity.isAlive() && WhiteRoseItem.isUndead(entity)
                        && entity.distanceToSqr(center) <= radius * radius);
        DamageSource source = BeingTowardDeath.source(level, DamageTypes.MAGIC, player);
        for (LivingEntity target : targets) {
            if (slowTicks > 0) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, slowTicks,
                        slowAmplifier, false, true, true), player);
            }
            BeingTowardDeath.runAsExtra(() -> target.hurtServer(level, source, damage));
        }
        level.sendParticles(ParticleTypes.END_ROD, center.getX(),
                center.getY() + center.getBbHeight() * 0.5D, center.getZ(),
                24, radius * 0.30D, 0.5D, radius * 0.30D, 0.02D);
    }

    /** 血色终宴横扫：前方区域内的非友方目标受到与主目标相同的伤害并获得血痕 II。 */
    private static void sweep(ServerPlayer player, LivingEntity primary, float primaryDamage) {
        if (!(player.level() instanceof ServerLevel level) || primaryDamage <= 0.0F) {
            return;
        }
        Vec3 look = player.getLookAngle();
        look = new Vec3(look.x, 0.0D, look.z);
        if (look.lengthSqr() < 1.0E-4D) {
            return;
        }
        look = look.normalize();
        double depth = Math.max(1.0D, player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE));
        double half = Math.max(0.0D, BossConfig.BLOOD_SCYTHE_FEAST_SWEEP_HALF_WIDTH);
        Vec3 origin = player.position();
        AABB search = player.getBoundingBox().inflate(depth + half, 3.0D, depth + half);
        DamageSource source = BeingTowardDeath.source(level, DamageTypes.PLAYER_ATTACK, player);
        int markDuration = Math.max(1, BossConfig.BLOOD_MARK_DURATION_TICKS);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, search,
                entity -> entity != player && entity != primary && entity.isAlive()
                        && !RedRoseItem.isFriendly(player, entity))) {
            Vec3 delta = target.position().subtract(origin);
            double forward = delta.dot(look);
            if (forward < -0.5D || forward > depth) {
                continue;
            }
            Vec3 side = delta.subtract(look.scale(forward));
            if (side.length() > half + target.getBbWidth() * 0.5D) {
                continue;
            }
            BloodMarkEffect.applyMark(target, player, markDuration, 1);
            BeingTowardDeath.runAsExtra(() -> target.hurtServer(level, source, primaryDamage));
        }
    }

    // ------------------------------------------------------------------
    // 击杀
    // ------------------------------------------------------------------

    public static void onKill(ServerPlayer player, LivingEntity dead) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof PureSwordItem && WhiteRoseItem.isUndead(dead)) {
            float heal = (float) Math.max(0.0D, BossConfig.PURE_SWORD_KILL_HEAL);
            if (heal > 0.0F) {
                player.heal(heal);
            }
        }
        if (main.getItem() instanceof BloodScytheItem) {
            float heal = (float) (dead.getMaxHealth() * Math.max(0.0D, BossConfig.BLOOD_SCYTHE_KILL_HEAL_RATIO));
            if (heal > 0.0F) {
                float before = player.getHealth();
                player.heal(heal);
                float healed = player.getHealth() - before;
                float overflow = heal - healed;
                if (overflow > 0.0F) {
                    float cap = (float) Math.max(0.0D, BossConfig.BLOOD_SCYTHE_ABSORPTION_CAP);
                    float current = player.getAbsorptionAmount();
                    if (current < cap) {
                        player.setAbsorptionAmount(Math.min(cap, current + overflow));
                    }
                }
            }
            addKillStack(player);
        }
    }

    private static void addKillStack(ServerPlayer player) {
        long now = player.level().getGameTime();
        KillStacks stacks = KILL_STACKS.computeIfAbsent(player.getUUID(), key -> new KillStacks());
        int max = Math.max(1, BossConfig.BLOOD_SCYTHE_KILL_STACK_MAX);
        stacks.count = Math.min(max, stacks.count + 1);
        stacks.until = now + Math.max(1, BossConfig.BLOOD_SCYTHE_KILL_STACK_DURATION_TICKS);
        updateModifier(player, Attributes.ATTACK_DAMAGE, STACK_DAMAGE_ID,
                stacks.count * Math.max(0.0D, BossConfig.BLOOD_SCYTHE_KILL_STACK_DAMAGE),
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        updateModifier(player, Attributes.ATTACK_SPEED, STACK_SPEED_ID,
                stacks.count * Math.max(0.0D, BossConfig.BLOOD_SCYTHE_KILL_STACK_ATTACK_SPEED),
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    /** 当前杀戮层数（用于工具提示）。 */
    public static int killStacks(Player player) {
        KillStacks stacks = KILL_STACKS.get(player.getUUID());
        return stacks == null ? 0 : stacks.count;
    }

    // ------------------------------------------------------------------
    // 鲜血联动
    // ------------------------------------------------------------------

    private static void tryActivateSynergy(ServerPlayer player) {
        long now = player.level().getGameTime();
        if (SYNERGY_UNTIL.getOrDefault(player.getUUID(), 0L) > now) {
            return;
        }
        if (FlowerAbilities.findBloodFlower(player).isEmpty()) {
            return;
        }
        if (!FlowerAbilities.consumeBloodCharge(player,
                Math.max(0, BossConfig.BLOOD_SCYTHE_SYNERGY_BLOOD_COST))) {
            return;
        }
        SYNERGY_UNTIL.put(player.getUUID(),
                now + Math.max(1, BossConfig.BLOOD_SCYTHE_SYNERGY_DURATION_TICKS));
        updateModifier(player, Attributes.ATTACK_DAMAGE, SYNERGY_DAMAGE_ID,
                Math.max(0.0D, BossConfig.BLOOD_SCYTHE_SYNERGY_DAMAGE),
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        updateModifier(player, Attributes.ATTACK_SPEED, SYNERGY_SPEED_ID,
                Math.max(0.0D, BossConfig.BLOOD_SCYTHE_SYNERGY_ATTACK_SPEED),
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    /** 鲜血联动提供的生命偷取倍率；未生效时为 1。 */
    public static double lifestealMultiplier(Player player) {
        Long until = SYNERGY_UNTIL.get(player.getUUID());
        if (until != null && until > player.level().getGameTime()) {
            return Math.max(1.0D, BossConfig.BLOOD_SCYTHE_SYNERGY_LIFESTEAL_MULTIPLIER);
        }
        return 1.0D;
    }

    // ------------------------------------------------------------------
    // 耐久自动修复：自动消耗对应花朵储存的资源
    // ------------------------------------------------------------------

    /** 每 tick：佩戴对应花朵时，自动修复背包（含快捷栏与副手）中的对应武器。 */
    private static void autoRepair(ServerPlayer player) {
        ItemStack pureFlower = FlowerAbilities.findPureFlower(player);
        if (!pureFlower.isEmpty()) {
            int costPer = Math.max(1, BossConfig.PURE_SWORD_REPAIR_PURIFY_PER_DURABILITY);
            int purification = WhiteRoseItem.getPurification(pureFlower);
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack.getItem() instanceof PureSwordItem && stack.getDamageValue() > 0) {
                    int repaired = Math.min(stack.getDamageValue(), purification / costPer);
                    if (repaired <= 0) {
                        break;
                    }
                    purification -= repaired * costPer;
                    WhiteRoseItem.setPurification(pureFlower, purification);
                    stack.setDamageValue(stack.getDamageValue() - repaired);
                }
            }
        }

        ItemStack bloodFlower = FlowerAbilities.findBloodFlower(player);
        if (!bloodFlower.isEmpty()) {
            double costPer = Math.max(0.01D, BossConfig.BLOOD_SCYTHE_REPAIR_BLOOD_PER_DURABILITY);
            double blood = RedRoseItem.getBlood(bloodFlower);
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack.getItem() instanceof BloodScytheItem && stack.getDamageValue() > 0) {
                    int repaired = (int) Math.min(stack.getDamageValue(),
                            Math.floor((blood + 1.0E-9D) / costPer));
                    if (repaired <= 0) {
                        break;
                    }
                    blood = Math.max(0.0D, blood - repaired * costPer);
                    RedRoseItem.setBlood(bloodFlower, blood);
                    stack.setDamageValue(stack.getDamageValue() - repaired);
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // 生命周期
    // ------------------------------------------------------------------

    public static void onPlayerLoggedOut(Player player) {
        clear(player);
    }

    public static void onPlayerDeath(ServerPlayer player) {
        clear(player);
    }

    private static void clear(Player player) {
        UUID id = player.getUUID();
        SYNERGY_UNTIL.remove(id);
        KILL_STACKS.remove(id);
        removeModifier(player, Attributes.ENTITY_INTERACTION_RANGE, REACH_ID);
        removeModifier(player, Attributes.ATTACK_DAMAGE, SYNERGY_DAMAGE_ID);
        removeModifier(player, Attributes.ATTACK_SPEED, SYNERGY_SPEED_ID);
        removeModifier(player, Attributes.ATTACK_DAMAGE, STACK_DAMAGE_ID);
        removeModifier(player, Attributes.ATTACK_SPEED, STACK_SPEED_ID);
    }

    // ------------------------------------------------------------------
    // 属性辅助
    // ------------------------------------------------------------------

    private static void updateModifier(Player player, Holder<Attribute> attribute, Identifier id,
            double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (amount == 0.0D) {
            if (instance.hasModifier(id)) {
                instance.removeModifier(id);
            }
            return;
        }
        AttributeModifier existing = instance.getModifier(id);
        if (existing == null || existing.amount() != amount || existing.operation() != operation) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    private static void removeModifier(Player player, Holder<Attribute> attribute, Identifier id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null && instance.hasModifier(id)) {
            instance.removeModifier(id);
        }
    }
}
