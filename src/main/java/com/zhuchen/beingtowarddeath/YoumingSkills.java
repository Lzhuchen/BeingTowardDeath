package com.zhuchen.beingtowarddeath;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 幽冥装备主动技能路由、幽冥降临光环与生死轮转冲击波。
 *
 * <p>技能键（默认 R，见客户端 {@code YOUMING_SKILL}）的服务端入口为 {@link #useActive(ServerPlayer)}：
 * 主手持有幽冥武器时优先施放对应武器主动技能，否则在完整四件套时施放「幽冥降临」。
 * 武器主动技能的具体逻辑位于 {@link YoumingWeapons}。
 */
public final class YoumingSkills {
    private YoumingSkills() {
    }

    /** 是否应视为 Boss 级目标（免疫幽冥降临减速，生死轮转仅受 4 点特别伤害）。 */
    public static boolean isBossEntity(LivingEntity entity) {
        return entity instanceof YouMingBossEntity
                || entity instanceof EnderDragon
                || entity instanceof WitherBoss
                || entity instanceof Warden;
    }

    /** 是否为特别目标（玩家、Boss 或精英）：生死轮转伤害较低、长镰吸血较低。 */
    public static boolean isSpecialTarget(LivingEntity entity) {
        if (entity instanceof Player || isBossEntity(entity)) {
            return true;
        }
        return entity instanceof Enemy && EliteMonster.isElite(entity);
    }

    // ------------------------------------------------------------------
    // 主动技能入口
    // ------------------------------------------------------------------

    public static void useActive(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        ItemStack main = player.getMainHandItem();
        if (ExplosionEquipment.isHammer(main)) {
            ExplosionCombat.useMeteorBurstActive(player, level);
            return;
        }
        if (main.is(YoumingWeapons.GREATSWORD.get())) {
            YoumingWeapons.useGreatswordActive(player, level);
            return;
        }
        if (main.is(YoumingWeapons.SCYTHE.get())) {
            YoumingWeapons.useScytheActive(player, level);
            return;
        }
        if (main.is(YoumingWeapons.AXE.get())) {
            YoumingWeapons.useAxeActive(player, level);
            return;
        }
        if (main.is(YoumingWeapons.BOW.get())) {
            YoumingWeapons.useBowActive(player, level);
            return;
        }
        useDescent(player, level);
    }

    private static void useDescent(ServerPlayer player, ServerLevel level) {
        YoumingData data = player.getData(BeingTowardDeath.YOUMING);
        long now = level.getGameTime();
        if (!YoumingArmor.fullSet(player)) {
            player.sendOverlayMessage(Component.translatable(
                    "message.beingtowarddeath.youming_skill_none").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (now < data.descentCooldownUntil) {
            sendCooldown(player, data.descentCooldownUntil - now);
            return;
        }
        if (now < data.lifeDeathUntil) {
            player.sendOverlayMessage(Component.translatable(
                    "message.beingtowarddeath.youming_mutual_exclusion").withStyle(ChatFormatting.RED));
            return;
        }
        double cost = Math.max(0.0D, BossConfig.YOUMING_DESCENT_COST);
        if (data.clampedEnergy() + 1.0E-6D < cost) {
            player.sendOverlayMessage(Component.translatable(
                    "message.beingtowarddeath.youming_insufficient_energy",
                    format(cost), format(data.clampedEnergy())).withStyle(ChatFormatting.RED));
            return;
        }
        if (!data.consumeEnergy(cost)) {
            return;
        }
        data.descentCooldownUntil = now + Math.max(0, BossConfig.YOUMING_DESCENT_COOLDOWN_TICKS);
        data.descentUntil = now + Math.max(1, BossConfig.YOUMING_DESCENT_DURATION_TICKS);
        data.dirty = true;
        player.sendOverlayMessage(Component.translatable(
                "message.beingtowarddeath.youming_descent_cast").withStyle(ChatFormatting.LIGHT_PURPLE));
        player.playSound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.0F, 0.8F);
        spawnDescentRing(level, player, 1.0F);
    }

    // ------------------------------------------------------------------
    // 每 tick：幽冥降临维持、减速、结束
    // ------------------------------------------------------------------

    public static void tick(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        YoumingData data = player.getData(BeingTowardDeath.YOUMING);
        if (data.descentUntil > 0L) {
            boolean invalid = !player.isAlive() || player.isSpectator()
                    || !YoumingArmor.fullSet(player) || now >= data.descentUntil;
            if (invalid) {
                boolean expired = now >= data.descentUntil;
                data.descentUntil = 0L;
                data.dirty = true;
                if (expired && player.isAlive() && YoumingArmor.fullSet(player)) {
                    player.sendOverlayMessage(Component.translatable(
                            "message.beingtowarddeath.youming_descent_end").withStyle(ChatFormatting.GRAY));
                }
            } else {
                if (now % 5L == 0L) {
                    applyDescentSlow(player, level, data);
                }
                if (now % 10L == 0L) {
                    spawnDescentRing(level, player, 0.35F);
                }
            }
        }
        if (data.lifeDeathUntil > 0L
                && (now >= data.lifeDeathUntil || !YoumingArmor.fullSet(player))) {
            data.lifeDeathUntil = 0L;
            data.dirty = true;
        }
    }

    private static void applyDescentSlow(ServerPlayer caster, ServerLevel level, YoumingData data) {
        double radius = Math.max(0.0D, BossConfig.YOUMING_DESCENT_RADIUS);
        double slow = Math.clamp(BossConfig.YOUMING_DESCENT_ENEMY_SLOW, 0.0D, 1.0D);
        if (radius <= 0.0D || slow <= 0.0D) {
            return;
        }
        double radiusSq = radius * radius;
        AABB area = caster.getBoundingBox().inflate(radius);
        int amplifier = Math.max(0, (int) Math.round(slow / 0.15D) - 1);
        // 友方过滤与近战技能保持一致：不减速队友/友方生物，且始终排除玩家与 Boss。
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                candidate -> candidate.isAlive() && candidate instanceof Enemy
                        && !(candidate instanceof Player)
                        && !isBossEntity(candidate)
                        && !RedRoseItem.isFriendly(caster, candidate)
                        && candidate.distanceToSqr(caster) <= radiusSq)) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 12, amplifier,
                    true, false, true), caster);
        }
    }

    private static void spawnDescentRing(ServerLevel level, ServerPlayer player, float alpha) {
        double radius = Math.max(0.5D, BossConfig.YOUMING_DESCENT_RADIUS);
        Vec3 center = player.position();
        int points = 24;
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2.0D * i) / points;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            level.sendParticles(ParticleTypes.SCULK_SOUL, x, center.y + 0.15D, z, 1,
                    0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    // ------------------------------------------------------------------
    // 光环查询（伤害结算调用）
    // ------------------------------------------------------------------

    /** 判断玩家是否处于任一有效「幽冥降临」光环内（不叠加，只需布尔值）。 */
    public static boolean isInDescentAura(ServerPlayer beneficiary, long now) {
        if (!(beneficiary.level() instanceof ServerLevel level)) {
            return false;
        }
        double radius = Math.max(0.0D, BossConfig.YOUMING_DESCENT_RADIUS);
        if (radius <= 0.0D) {
            return false;
        }
        double radiusSq = radius * radius;
        for (ServerPlayer caster : level.getServer().getPlayerList().getPlayers()) {
            if (caster.level() != level || !caster.isAlive() || caster.isSpectator()) {
                continue;
            }
            YoumingData data = caster.getData(BeingTowardDeath.YOUMING);
            if (data.descentUntil <= now || !YoumingArmor.fullSet(caster)) {
                continue;
            }
            if (beneficiary.distanceToSqr(caster) <= radiusSq) {
                return true;
            }
        }
        return false;
    }

    /** 幽冥降临时玩家造成伤害倍率（+15%，同类效果不叠加）。 */
    public static float modifyOutgoingDamage(ServerPlayer player, float damage, long now) {
        if (damage <= 0.0F) {
            return damage;
        }
        if (isInDescentAura(player, now)) {
            double bonus = Math.max(0.0D, BossConfig.YOUMING_DESCENT_DAMAGE_BONUS);
            return (float) (damage * (1.0D + bonus));
        }
        return damage;
    }

    /** 幽冥降临时玩家受到伤害倍率（-15%，同类效果不叠加）。 */
    public static float reduceIncomingDamage(ServerPlayer player, float damage, long now) {
        if (damage <= 0.0F) {
            return damage;
        }
        if (isInDescentAura(player, now)) {
            double reduction = Math.clamp(BossConfig.YOUMING_DESCENT_DAMAGE_REDUCTION, 0.0D, 1.0D);
            return (float) (damage * (1.0D - reduction));
        }
        return damage;
    }

    /** 幽冥降临额外伤害：每次玩家攻击命中后额外造成 2 点魔法伤害（遵守 Boss 规则）。 */
    public static void onPlayerAttackLanded(ServerPlayer player, LivingEntity target, float healthDamage,
                                            ServerLevel level, long now) {
        if (healthDamage <= 0.0F || !target.isAlive()) {
            return;
        }
        if (!isInDescentAura(player, now)) {
            return;
        }
        double extra = Math.max(0.0D, BossConfig.YOUMING_DESCENT_EXTRA_DAMAGE);
        if (extra > 0.0D) {
            YoumingWeapons.dealExtraDamage(level, player, target, (float) extra);
        }
    }

    // ------------------------------------------------------------------
    // 生死轮转冲击波
    // ------------------------------------------------------------------

    public static void lifeDeathShockwave(ServerPlayer player, ServerLevel level, long now) {
        double radius = Math.max(0.0D, BossConfig.YOUMING_LIFE_DEATH_RADIUS);
        if (radius <= 0.0D) {
            return;
        }
        double radiusSq = radius * radius;
        AABB area = player.getBoundingBox().inflate(radius);
        DamageSource source = BeingTowardDeath.source(level, DamageTypes.MAGIC, player);
        // 友方（队友、自己驯服的宠物、非敌对生物）不被冲击波误伤；非盟友玩家按 PvP 规则仍受 4 点伤害。
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                candidate -> candidate != player && candidate.isAlive()
                        && !(candidate instanceof Player other && other.isSpectator())
                        && (candidate instanceof Enemy || candidate instanceof Player || isBossEntity(candidate))
                        && (!RedRoseItem.isFriendly(player, candidate) || isBossEntity(candidate))
                        && candidate.distanceToSqr(player) <= radiusSq)) {
            boolean special = isSpecialTarget(target);
            double amount = special
                    ? Math.max(0.0D, BossConfig.YOUMING_LIFE_DEATH_SPECIAL_DAMAGE)
                    : (target instanceof Enemy
                            ? Math.max(0.0D, BossConfig.YOUMING_LIFE_DEATH_HOSTILE_DAMAGE) : 0.0D);
            if (amount <= 0.0D) {
                continue;
            }
            float damage = (float) amount;
            BeingTowardDeath.runAsExtra(() -> {
                target.invulnerableTime = 0;
                target.hurtServer(level, source, damage);
            });
        }
        Vec3 center = player.position();
        int points = 32;
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2.0D * i) / points;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, center.y + 0.3D, z,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    // ------------------------------------------------------------------
    // 生命周期
    // ------------------------------------------------------------------

    public static void onPlayerLogin(ServerPlayer player) {
        player.getData(BeingTowardDeath.YOUMING).forceSync(player);
    }

    public static void onPlayerRespawn(ServerPlayer player) {
        player.getData(BeingTowardDeath.YOUMING).forceSync(player);
    }

    public static void onPlayerChangedDimension(ServerPlayer player) {
        YoumingData data = player.getData(BeingTowardDeath.YOUMING);
        if (data.bootsHoverUntil > 0L) {
            player.setNoGravity(false);
            data.bootsHoverUntil = 0L;
        }
        data.bootsPrevJump = false;
        data.bootsPrevShift = false;
        data.clearSense();
        YoumingWeapons.onPlayerChangedDimension(player);
        data.forceSync(player);
    }

    public static void onPlayerDeath(ServerPlayer player) {
        YoumingArmor.onPlayerDeath(player);
        YoumingWeapons.onPlayerDeath(player);
    }

    public static void onPlayerLoggedOut(Player player) {
        YoumingArmor.onPlayerLoggedOut(player);
        YoumingWeapons.onPlayerLoggedOut(player);
    }

    // ------------------------------------------------------------------
    // 通用提示
    // ------------------------------------------------------------------

    public static void sendCooldown(ServerPlayer player, long remainingTicks) {
        long seconds = (Math.max(0L, remainingTicks) + 19L) / 20L;
        player.sendOverlayMessage(Component.translatable(
                "message.beingtowarddeath.youming_cooldown", seconds).withStyle(ChatFormatting.RED));
    }

    public static void sendWeaponCooldown(ServerPlayer player, String weaponKey, long remainingTicks) {
        long seconds = (Math.max(0L, remainingTicks) + 19L) / 20L;
        player.sendOverlayMessage(Component.translatable(
                "message.beingtowarddeath.youming_weapon_cooldown",
                Component.translatable(weaponKey), seconds).withStyle(ChatFormatting.RED));
    }

    public static void sendInsufficientEnergy(ServerPlayer player, YoumingData data, double cost) {
        player.sendOverlayMessage(Component.translatable(
                "message.beingtowarddeath.youming_insufficient_energy",
                format(cost), format(data.clampedEnergy())).withStyle(ChatFormatting.RED));
    }

    private static String format(double value) {
        if (Math.abs(value - Math.rint(value)) < 1.0E-6D) {
            return String.format(java.util.Locale.ROOT, "%.0f", value);
        }
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }
}
