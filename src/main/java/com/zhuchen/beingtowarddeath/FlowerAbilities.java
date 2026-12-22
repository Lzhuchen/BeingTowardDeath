package com.zhuchen.beingtowarddeath;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 纯洁之花与染血之花的主动技能、冷却、双生花被动以及玫瑰转化辅助。
 */
public final class FlowerAbilities {
    private static final String PURE_COOLDOWN_KEY = "btd_pure_flower_cooldown_until";
    private static final String BLOOD_COOLDOWN_KEY = "btd_blood_flower_cooldown_until";
    private static final Identifier FEAST_DAMAGE_ID =
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "blood_feast_attack_damage");
    private static final Identifier FEAST_SPEED_ID =
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "blood_feast_attack_speed");

    private static final Map<UUID, Judgment> JUDGMENTS = new HashMap<>();
    private static final Map<UUID, Feast> FEASTS = new HashMap<>();

    private FlowerAbilities() {
    }

    private static final class Judgment {
        final ServerLevel level;
        final Vec3 center;
        final double radius;
        final long endTick;
        double accumulated;

        Judgment(ServerLevel level, Vec3 center, double radius, long endTick) {
            this.level = level;
            this.center = center;
            this.radius = radius;
            this.endTick = endTick;
        }
    }

    private static final class Feast {
        final ServerLevel level;
        long endTick;
        final long maxEndTick;
        int kills;
        final Set<UUID> marked = new HashSet<>();

        Feast(ServerLevel level, long endTick, long maxEndTick) {
            this.level = level;
            this.endTick = endTick;
            this.maxEndTick = maxEndTick;
        }
    }

    // ------------------------------------------------------------------
    // 物品查找与转化
    // ------------------------------------------------------------------

    public static ItemStack findPureFlower(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.findFirstCurio(
                        stack -> stack.getItem() instanceof PureFlowerItem))
                .map(result -> result.stack())
                .orElse(ItemStack.EMPTY);
    }

    public static ItemStack findBloodFlower(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.findFirstCurio(
                        stack -> stack.getItem() instanceof BloodFlowerItem))
                .map(result -> result.stack())
                .orElse(ItemStack.EMPTY);
    }

    public static boolean hasTwinFlowers(Player player) {
        return !findPureFlower(player).isEmpty() && !findBloodFlower(player).isEmpty();
    }

    public static boolean isJudgmentActive(Player player) {
        return JUDGMENTS.containsKey(player.getUUID());
    }

    /** 消耗纯洁之花上的净化值；不足时返回 false。 */
    public static boolean consumePurePurification(ServerPlayer player, int amount) {
        ItemStack stack = findPureFlower(player);
        if (stack.isEmpty()) {
            return false;
        }
        int cost = Math.max(0, amount);
        int current = WhiteRoseItem.getPurification(stack);
        if (current < cost) {
            return false;
        }
        WhiteRoseItem.setPurification(stack, current - cost);
        return true;
    }

    /** 消耗染血之花上的鲜血值；不足时返回 false。 */
    public static boolean consumeBloodCharge(ServerPlayer player, double amount) {
        ItemStack stack = findBloodFlower(player);
        if (stack.isEmpty()) {
            return false;
        }
        double cost = Math.max(0.0D, amount);
        double current = RedRoseItem.getBlood(stack);
        if (current < cost) {
            return false;
        }
        RedRoseItem.setBlood(stack, current - cost);
        return true;
    }

    /** 将护符栏中第一件满足条件的饰品替换为根据原物品生成的新物品。 */
    public static boolean replaceCharm(ServerPlayer player, Predicate<ItemStack> filter,
                                       UnaryOperator<ItemStack> replacement) {
        var curios = CuriosApi.getCuriosInventory(player);
        if (curios.isEmpty()) {
            return false;
        }
        var handlerOpt = curios.get().getStacksHandler(WhiteRoseItem.CHARM_SLOT);
        if (handlerOpt.isEmpty()) {
            return false;
        }
        var handler = handlerOpt.get();
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStacks().getStackInSlot(slot);
            if (!stack.isEmpty() && filter.test(stack)) {
                curios.get().setEquippedCurio(WhiteRoseItem.CHARM_SLOT, slot, replacement.apply(stack));
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // 主动技能
    // ------------------------------------------------------------------

    public static void useActive(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        UUID id = player.getUUID();
        ItemStack pure = findPureFlower(player);
        ItemStack blood = findBloodFlower(player);
        if (pure.isEmpty() && blood.isEmpty()) {
            player.sendOverlayMessage(Component.translatable(
                    "message.beingtowarddeath.flower_ability_none").withStyle(ChatFormatting.GRAY));
            return;
        }
        boolean used = false;
        boolean noBlood = false;
        long remainingCooldown = 0L;
        if (!pure.isEmpty() && !JUDGMENTS.containsKey(id)) {
            long ready = player.getPersistentData().getLongOr(PURE_COOLDOWN_KEY, 0L);
            if (now >= ready) {
                startJudgment(player, level, now);
                used = true;
            } else {
                remainingCooldown = Math.max(remainingCooldown, ready - now);
            }
        }
        if (!blood.isEmpty() && !FEASTS.containsKey(id)) {
            long ready = player.getPersistentData().getLongOr(BLOOD_COOLDOWN_KEY, 0L);
            if (now >= ready) {
                if (RedRoseItem.getBlood(blood) > 0.0D) {
                    startFeast(player, level, now);
                    used = true;
                } else {
                    noBlood = true;
                }
            } else {
                remainingCooldown = Math.max(remainingCooldown, ready - now);
            }
        }
        if (!used && remainingCooldown > 0L) {
            long seconds = (remainingCooldown + 19L) / 20L;
            player.sendOverlayMessage(Component.translatable(
                    "message.beingtowarddeath.flower_cooldown", seconds)
                    .withStyle(ChatFormatting.RED));
        } else if (!used && noBlood) {
            player.sendOverlayMessage(Component.translatable(
                    "message.beingtowarddeath.blood_flower_no_blood")
                    .withStyle(ChatFormatting.RED));
        }
    }

    private static void startJudgment(ServerPlayer player, ServerLevel level, long now) {
        int duration = Math.max(1, BossConfig.HOLY_DURATION_TICKS);
        double radius = Math.max(0.0D, BossConfig.HOLY_RADIUS);
        Vec3 center = player.position();
        AABB area = new AABB(center.x - radius, center.y - radius, center.z - radius, center.x + radius, center.y + radius, center.z + radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity.isAlive()
                        && !(entity instanceof Player other && other.isSpectator())
                        && entity.distanceToSqr(center.x, center.y, center.z) <= radius * radius)) {
            target.addEffect(new MobEffectInstance(
                    BeingTowardDeath.HOLY, duration, 0, false, true, true), player);
        }
        JUDGMENTS.put(player.getUUID(), new Judgment(level, center, radius, now + duration));
        player.getPersistentData().putLong(PURE_COOLDOWN_KEY,
                now + Math.max(0, BossConfig.HOLY_COOLDOWN_TICKS));
        player.sendOverlayMessage(Component.translatable("message.beingtowarddeath.pure_flower_cast")
                .withStyle(ChatFormatting.GOLD));
        player.playSound(SoundEvents.BEACON_ACTIVATE, 1.0F, 1.2F);
    }

    private static void startFeast(ServerPlayer player, ServerLevel level, long now) {
        int duration = Math.max(1, BossConfig.BLOOD_FLOWER_FEAST_DURATION_TICKS);
        long maxExtension = Math.max(0, BossConfig.BLOOD_FLOWER_FEAST_MAX_EXTENSION_TICKS);
        long maxEnd = now + duration + maxExtension;
        FEASTS.put(player.getUUID(), new Feast(level, now + duration, maxEnd));
        applyFeastAttributes(player);
        player.getPersistentData().putLong(BLOOD_COOLDOWN_KEY,
                now + Math.max(0, BossConfig.BLOOD_FLOWER_FEAST_COOLDOWN_TICKS));
        player.sendOverlayMessage(Component.translatable("message.beingtowarddeath.blood_flower_cast")
                .withStyle(ChatFormatting.RED));
        player.playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 0.8F);
    }

    public static boolean isFeastActive(Player player) {
        return FEASTS.containsKey(player.getUUID());
    }

    public static double lifestealMultiplier(Player player) {
        double multiplier = 1.0D;
        if (FEASTS.containsKey(player.getUUID())) {
            multiplier = Math.max(multiplier, BossConfig.BLOOD_FLOWER_FEAST_LIFESTEAL_MULTIPLIER);
        }
        return Math.max(multiplier, FlowerWeapons.lifestealMultiplier(player));
    }

    // ------------------------------------------------------------------
    // 每 tick 更新
    // ------------------------------------------------------------------

    public static void tick(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        UUID id = player.getUUID();
        long now = level.getGameTime();

        Judgment judgment = JUDGMENTS.get(id);
        if (judgment != null) {
            boolean invalid = !player.isAlive()
                    || player.level() != judgment.level
                    || findPureFlower(player).isEmpty();
            if (invalid) {
                cancelJudgment(player, judgment);
            } else if (now >= judgment.endTick) {
                endJudgment(player, judgment);
            }
        }

        Feast feast = FEASTS.get(id);
        if (feast != null) {
            ItemStack bloodStack = findBloodFlower(player);
            boolean invalid = !player.isAlive()
                    || player.level() != feast.level
                    || bloodStack.isEmpty();
            if (invalid) {
                cancelFeast(player);
            } else {
                double drain = Math.max(0.0D, BossConfig.BLOOD_FLOWER_FEAST_BLOOD_DRAIN_PER_SECOND) / 20.0D;
                if (drain > 0.0D) {
                    double blood = RedRoseItem.getBlood(bloodStack) - drain;
                    if (blood <= 0.0D) {
                        RedRoseItem.setBlood(bloodStack, 0.0D);
                        endFeast(player, feast);
                    } else {
                        RedRoseItem.setBlood(bloodStack, blood);
                    }
                }
                if (FEASTS.containsKey(id) && now >= feast.endTick) {
                    endFeast(player, feast);
                }
            }
        }

        if (hasTwinFlowers(player)) {
            int interval = Math.max(1, BossConfig.TWIN_FLOWER_HOLY_INTERVAL_TICKS);
            if (now % interval == 0L) {
                int duration = Math.max(1, BossConfig.TWIN_FLOWER_HOLY_DURATION_TICKS);
                player.addEffect(new MobEffectInstance(
                        BeingTowardDeath.HOLY, duration, 0, false, true, true));
            }
        }
    }

    public static void onDamageDealt(ServerPlayer player, LivingEntity target, float healthDamage) {
        if (healthDamage <= 0.0F || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        UUID id = player.getUUID();
        double px = player.getX();
        double py = player.getY();
        double pz = player.getZ();
        double tx = target.getX();
        double ty = target.getY();
        double tz = target.getZ();
        for (Judgment judgment : JUDGMENTS.values()) {
            if (judgment.level != level) {
                continue;
            }
            double r2 = judgment.radius * judgment.radius;
            if (player.distanceToSqr(judgment.center.x, judgment.center.y, judgment.center.z) <= r2
                    && target.distanceToSqr(judgment.center.x, judgment.center.y, judgment.center.z) <= r2) {
                judgment.accumulated += healthDamage;
            }
        }
        if (!target.isAlive()) {
            return;
        }
        // 血痕不分敌我：友方目标也会被施加，但持续伤害与爆炸只对非友方生效。
        int markDuration = Math.max(1, BossConfig.BLOOD_MARK_DURATION_TICKS);
        Feast feast = FEASTS.get(id);
        if (feast != null && feast.level == level) {
            BloodMarkEffect.applyMark(target, player, markDuration);
            feast.marked.add(target.getUUID());
            return;
        }
        if (hasTwinFlowers(player)) {
            double chance = Math.max(0.0D, Math.min(1.0D, BossConfig.TWIN_FLOWER_MARK_CHANCE));
            if (chance > 0.0D && level.getRandom().nextDouble() < chance) {
                BloodMarkEffect.applyMark(target, player, markDuration);
            }
        }
    }

    /** 灾厄狂潮等任意生物死亡时调用：处理血色终宴的击杀延长、回复与增伤层数。 */
    public static void onKill(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity dead = event.getEntity();
        Player killer = event.getSource().getEntity() instanceof Player player ? player : null;
        if (killer == null && dead.getKillCredit() instanceof Player credit) {
            killer = credit;
        }
        if (killer == null || RedRoseItem.isFriendly(killer, dead)) {
            return;
        }
        Feast feast = FEASTS.get(killer.getUUID());
        if (feast == null || feast.level != level) {
            return;
        }
        feast.kills++;
        double healRatio = Math.max(0.0D, BossConfig.BLOOD_FLOWER_FEAST_KILL_HEAL_RATIO);
        float heal = (float) (killer.getMaxHealth() * healRatio);
        if (heal > 0.0F && killer.isAlive()) {
            killer.heal(heal);
        }
        long extension = Math.max(0, BossConfig.BLOOD_FLOWER_FEAST_KILL_EXTENSION_TICKS);
        long allowance = Math.max(0L, feast.maxEndTick - feast.endTick);
        feast.endTick += Math.min(extension, allowance);
    }

    public static void endFeast(ServerPlayer player, Feast feast) {
        if (FEASTS.remove(player.getUUID(), feast) == false) {
            return;
        }
        ServerLevel level = feast.level;
        if (player.level() == level && player.isAlive()) {
            double attack = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            double killBonusPer = Math.max(0.0D, BossConfig.BLOOD_FLOWER_FEAST_KILL_DAMAGE_BONUS);
            double killBonusMax = Math.max(0.0D, BossConfig.BLOOD_FLOWER_FEAST_MAX_KILL_DAMAGE_BONUS);
            double bonus = Math.min(feast.kills * killBonusPer, killBonusMax);
            double total = attack * Math.max(0.0D, BossConfig.BLOOD_FLOWER_FEAST_DETONATION_ATTACK_RATIO)
                    * (1.0D + bonus);
            double radius = Math.max(0.0D, BossConfig.BLOOD_FLOWER_FEAST_DETONATION_RADIUS);
            DamageSource source = BeingTowardDeath.source(level, DamageTypes.MAGIC, player);
            for (UUID markedId : new ArrayList<>(feast.marked)) {
                Entity entity = level.getEntity(markedId);
                if (!(entity instanceof LivingEntity target) || !target.isAlive()
                        || !target.hasEffect(BeingTowardDeath.BLOOD_MARK)) {
                    continue;
                }
                BloodMarkEffect.clearMark(target);
                if (total <= 0.0D || radius <= 0.0D) {
                    continue;
                }
                AABB area = target.getBoundingBox().inflate(radius);
                double tx = target.getX();
                double ty = target.getY();
                double tz = target.getZ();
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                        other -> other.isAlive()
                                && !RedRoseItem.isFriendly(player, other)
                                && other.distanceToSqr(tx, ty, tz) <= radius * radius);
                if (targets.isEmpty()) {
                    continue;
                }
                float each = (float) (total / targets.size());
                BeingTowardDeath.runAsExtra(() -> {
                    for (LivingEntity other : targets) {
                        other.hurtServer(level, source, each);
                    }
                });
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION,
                        tx, ty + target.getBbHeight() * 0.5D, tz, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            player.sendOverlayMessage(Component.translatable("message.beingtowarddeath.blood_flower_end")
                    .withStyle(ChatFormatting.DARK_RED));
            player.playSound(SoundEvents.WITHER_SPAWN, 0.8F, 1.4F);
        }
        removeFeastAttributes(player);
    }

    private static void cancelFeast(ServerPlayer player) {
        FEASTS.remove(player.getUUID());
        removeFeastAttributes(player);
    }

    public static void endJudgment(ServerPlayer player, Judgment judgment) {
        if (JUDGMENTS.remove(player.getUUID(), judgment) == false) {
            return;
        }
        ServerLevel level = judgment.level;
        if (player.level() == level && player.isAlive()) {
            double radius = judgment.radius;
            AABB area = new AABB(judgment.center.x - radius, judgment.center.y - radius, judgment.center.z - radius, judgment.center.x + radius, judgment.center.y + radius, judgment.center.z + radius);
            double r2 = radius * radius;
            List<LivingEntity> undead = level.getEntitiesOfClass(LivingEntity.class, area,
                    entity -> entity.isAlive() && WhiteRoseItem.isUndead(entity)
                            && entity.distanceToSqr(judgment.center.x, judgment.center.y,
                            judgment.center.z) <= r2);
            double total = Math.max(0.0D, judgment.accumulated)
                    * Math.max(0.0D, BossConfig.HOLY_END_DAMAGE_MULTIPLIER);
            if (!undead.isEmpty() && total > 0.0D) {
                float each = (float) (total / undead.size());
                DamageSource source = BeingTowardDeath.source(level, DamageTypes.MAGIC, player);
                BeingTowardDeath.runAsExtra(() -> {
                    for (LivingEntity target : undead) {
                        target.hurtServer(level, source, each);
                        level.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT,
                                target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                                12, target.getBbWidth() * 0.4D, target.getBbHeight() * 0.3D,
                                target.getBbWidth() * 0.4D, 0.05D);
                    }
                });
            }
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area,
                    entity -> entity.distanceToSqr(judgment.center.x, judgment.center.y,
                            judgment.center.z) <= r2)) {
                if (entity.hasEffect(BeingTowardDeath.HOLY)) {
                    entity.removeEffect(BeingTowardDeath.HOLY);
                }
            }
            player.sendOverlayMessage(Component.translatable("message.beingtowarddeath.pure_flower_end")
                    .withStyle(ChatFormatting.GOLD));
            player.playSound(SoundEvents.BEACON_ACTIVATE, 1.0F, 1.5F);
        }
    }

    private static void cancelJudgment(ServerPlayer player, Judgment judgment) {
        if (JUDGMENTS.remove(player.getUUID(), judgment) == false) {
            return;
        }
        ServerLevel level = judgment.level;
        double radius = judgment.radius;
        double r2 = radius * radius;
        AABB area = new AABB(judgment.center.x - radius, judgment.center.y - radius, judgment.center.z - radius, judgment.center.x + radius, judgment.center.y + radius, judgment.center.z + radius);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity.distanceToSqr(judgment.center.x, judgment.center.y,
                        judgment.center.z) <= r2)) {
            if (entity.hasEffect(BeingTowardDeath.HOLY)) {
                entity.removeEffect(BeingTowardDeath.HOLY);
            }
        }
    }

    // ------------------------------------------------------------------
    // 生命周期回调
    // ------------------------------------------------------------------

    public static void onPureFlowerUnequipped(ServerPlayer player) {
        Judgment judgment = JUDGMENTS.get(player.getUUID());
        if (judgment != null) {
            cancelJudgment(player, judgment);
        }
    }

    public static void onBloodFlowerUnequipped(ServerPlayer player) {
        cancelFeast(player);
    }

    public static void onPlayerDeath(ServerPlayer player) {
        Judgment judgment = JUDGMENTS.get(player.getUUID());
        if (judgment != null) {
            cancelJudgment(player, judgment);
        }
        cancelFeast(player);
    }

    public static void onPlayerLoggedOut(Player player) {
        JUDGMENTS.remove(player.getUUID());
        FEASTS.remove(player.getUUID());
        if (player instanceof ServerPlayer serverPlayer) {
            removeFeastAttributes(serverPlayer);
        }
    }

    // ------------------------------------------------------------------
    // 属性修正
    // ------------------------------------------------------------------

    private static void applyFeastAttributes(ServerPlayer player) {
        updateModifier(player, Attributes.ATTACK_DAMAGE, FEAST_DAMAGE_ID,
                Math.max(0.0D, BossConfig.BLOOD_FLOWER_FEAST_ATTACK_BONUS));
        updateModifier(player, Attributes.ATTACK_SPEED, FEAST_SPEED_ID,
                Math.max(0.0D, BossConfig.BLOOD_FLOWER_FEAST_ATTACK_SPEED_BONUS));
    }

    private static void removeFeastAttributes(ServerPlayer player) {
        removeModifier(player, Attributes.ATTACK_DAMAGE, FEAST_DAMAGE_ID);
        removeModifier(player, Attributes.ATTACK_SPEED, FEAST_SPEED_ID);
    }

    private static void updateModifier(Player player, Holder<Attribute> attribute, Identifier id,
                                       double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (amount <= 0.0D) {
            if (instance.hasModifier(id)) {
                instance.removeModifier(id);
            }
            return;
        }
        AttributeModifier existing = instance.getModifier(id);
        if (existing == null || existing.amount() != amount) {
            instance.addOrUpdateTransientModifier(
                    new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private static void removeModifier(Player player, Holder<Attribute> attribute, Identifier id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null && instance.hasModifier(id)) {
            instance.removeModifier(id);
        }
    }
}
