package com.zhuchen.beingtowarddeath;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * 爆裂结晶套装的战斗结算：重锤被动「冲击扩散」、主动「陨爆」、核心被动「爆裂反震」与共鸣「爆裂共振」。
 *
 * <p>所有伤害均通过 {@link ExplosionEquipment#dealExplosionExtra} 以 {@code beingtowarddeath}
 * 的“额外伤害”上下文结算（{@link DamageTypes#EXPLOSION} 爆裂类型），因此：
 * <ul>
 *   <li>不会递归触发冲击扩散、爆裂反震、触之效果、厄难水晶或精英追加伤害；</li>
 *   <li>不调用 {@code Level#explode}，不破坏方块、不点燃方块；</li>
 *   <li>对 Boss 仍受阶段、护盾（爆裂对应橙色护盾）、0.5 秒伤害闸门与单次上限约束；</li>
 *   <li>对精英仍受免疫类型与百分比减伤约束。</li>
 * </ul>
 *
 * <p>数值默认：冲击扩散半径 3 格（共鸣 4 格）、伤害为武器基础伤害 11 的 40%（4.4；共鸣再 +10%、
 * 核心再 +10%）；陨爆最远 24 格、半径 3.5 格、倍率 180%（19.8；核心再 +10%）、冷却 15 秒、消耗 20 幽冥值；
 * 爆裂反震概率 10%（共鸣 15%）、冷却 8 秒、半径 3.5 格、伤害 4.0 点（核心再 +10%）、非 Boss 目标轻微击退；
 * 以上均可由 {@link BossConfig} 配置。
 */
public final class ExplosionCombat {
    private ExplosionCombat() {
    }

    /** 玩家最近一次触发冲击扩散的维度与游戏时间，用于避免同一次攻击因多个伤害事件重复触发。 */
    private static final Map<UUID, ShockStamp> LAST_SHOCKWAVE = new HashMap<>();
    /** 爆裂反震结算期间的重入保护（同一线程内不会由反震冲击波再次判定反震）。 */
    private static final ThreadLocal<Boolean> RESOLVING_RETALIATION = ThreadLocal.withInitial(() -> false);

    private record ShockStamp(ResourceKey<Level> dimension, long tick) {
    }

    // ------------------------------------------------------------------
    // 目标过滤与视线
    // ------------------------------------------------------------------

    /** 技能可伤害的敌方目标：敌对生物、Boss、非友方玩家（PvP）；排除自己、友方、宠物与旁观者。 */
    private static boolean isHostileTarget(Player owner, LivingEntity candidate) {
        if (candidate == owner || !candidate.isAlive()) {
            return false;
        }
        if (candidate instanceof Player other && other.isSpectator()) {
            return false;
        }
        boolean hostile = candidate instanceof Enemy
                || candidate instanceof Player
                || YoumingSkills.isBossEntity(candidate);
        if (!hostile) {
            return false;
        }
        return YoumingSkills.isBossEntity(candidate) || !RedRoseItem.isFriendly(owner, candidate);
    }

    /** 爆裂反震只伤害附近敌对生物与 Boss（不波及玩家与友方）。 */
    private static boolean isRetaliateTarget(ServerPlayer owner, LivingEntity candidate) {
        if (candidate == owner || !candidate.isAlive()) {
            return false;
        }
        boolean hostile = candidate instanceof Enemy || YoumingSkills.isBossEntity(candidate);
        return hostile && (YoumingSkills.isBossEntity(candidate) || !RedRoseItem.isFriendly(owner, candidate));
    }

    /** 从起点到目标包围盒中心的方块碰撞视线检测；被方块遮挡时返回 false（技能不穿墙）。 */
    private static boolean hasLineOfSight(ServerLevel level, Vec3 from, LivingEntity target) {
        BlockHitResult hit = level.clip(new ClipContext(from, target.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target));
        return hit.getType() == HitResult.Type.MISS;
    }

    // ------------------------------------------------------------------
    // 重锤被动：冲击扩散（由 BeingTowardDeath.onDamagePost 调用）
    // ------------------------------------------------------------------

    /**
     * 重锤有效命中后的冲击扩散。仅在非额外伤害、主手为爆裂重锤且伤害来源为玩家本人直接近战命中、
     * {@code healthDamage > 0} 时触发；同一玩家同一维度同一游戏时间只产生一次冲击波，
     * 因此横扫、追加伤害或同 tick 的多个伤害事件不会重复触发。
     */
    public static void onAttackLanded(ServerPlayer player, LivingEntity primary, DamageSource source,
                                      float healthDamage, ServerLevel level, long now) {
        if (healthDamage <= 0.0F || primary == null || BeingTowardDeath.isApplyingExtra()) {
            return;
        }
        if (source.getDirectEntity() != player || source.getEntity() != player) {
            return;
        }
        if (!ExplosionEquipment.isHammer(player.getMainHandItem())) {
            return;
        }
        ShockStamp stamp = LAST_SHOCKWAVE.get(player.getUUID());
        if (stamp != null && stamp.tick() == now && stamp.dimension().equals(level.dimension())) {
            return;
        }
        LAST_SHOCKWAVE.put(player.getUUID(), new ShockStamp(level.dimension(), now));

        boolean resonance = ExplosionEquipment.resonanceActive(player);
        double baseRadius = Math.max(0.0D, BossConfig.EXPLOSION_SHOCKWAVE_RADIUS);
        double radius = resonance
                ? Math.max(baseRadius, BossConfig.EXPLOSION_RESONANCE_SHOCKWAVE_RADIUS)
                : baseRadius;
        double ratio = Math.max(0.0D, BossConfig.EXPLOSION_SHOCKWAVE_DAMAGE_RATIO);
        if (radius <= 0.0D || ratio <= 0.0D) {
            return;
        }
        double multiplier = 1.0D;
        if (resonance) {
            multiplier *= 1.0D + Math.max(0.0D, BossConfig.EXPLOSION_RESONANCE_SHOCKWAVE_DAMAGE_BONUS);
        }
        // 爆裂核心的 +10% 爆炸增伤由统一的伤害事件（ExplosionEquipment.modifyOutgoingExplosionDamage）结算一次。
        float damage = (float) (ExplosionEquipment.HAMMER_ATTACK_DAMAGE * ratio * multiplier);

        Vec3 center = primary.position();
        Vec3 origin = primary.getBoundingBox().getCenter();
        double radiusSq = radius * radius;
        AABB area = primary.getBoundingBox().inflate(radius);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                candidate -> candidate != primary
                        && isHostileTarget(player, candidate)
                        && candidate.distanceToSqr(center) <= radiusSq);
        for (LivingEntity target : targets) {
            if (!hasLineOfSight(level, origin, target)) {
                continue;
            }
            ExplosionEquipment.dealExplosionExtra(level, player, target, damage);
        }
        spawnShockwaveFx(level, center, radius);
    }

    // ------------------------------------------------------------------
    // 重锤主动：陨爆（由 YoumingSkills.useActive 路由）
    // ------------------------------------------------------------------

    /**
     * 以玩家当前瞄准位置为目标的「陨爆」。空格/空气未命中任何方块或实体时失败且不扣能量、不进入冷却；
     * 冷却中或幽冥值不足时直接失败；只有在确认成功释放后才扣除 20 点幽冥值并写入冷却。
     * 目标点半径内的有效敌方目标逐一结算爆裂伤害（被方块遮挡的目标不受伤害）。
     */
    public static void useMeteorBurstActive(ServerPlayer player, ServerLevel level) {
        YoumingData data = player.getData(BeingTowardDeath.YOUMING);
        long now = level.getGameTime();
        if (now < data.explosionHammerCooldownUntil) {
            YoumingSkills.sendWeaponCooldown(player, "item.beingtowarddeath.explosion_hammer",
                    data.explosionHammerCooldownUntil - now);
            return;
        }
        double cost = Math.max(0.0D, BossConfig.EXPLOSION_METEOR_ENERGY_COST);
        if (data.clampedEnergy() + 1.0E-6D < cost) {
            YoumingSkills.sendInsufficientEnergy(player, data, cost);
            return;
        }
        Vec3 target = findMeteorTarget(player, level);
        if (target == null) {
            player.sendOverlayMessage(Component.translatable(
                    "message.beingtowarddeath.explosion_meteor_no_target").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (!data.consumeEnergy(cost)) {
            return;
        }
        data.explosionHammerCooldownUntil = now + Math.max(0, BossConfig.EXPLOSION_METEOR_COOLDOWN_TICKS);
        data.dirty = true;

        double radius = Math.max(0.0D, BossConfig.EXPLOSION_METEOR_RADIUS);
        double multiplier = Math.max(0.0D, BossConfig.EXPLOSION_METEOR_DAMAGE_MULTIPLIER);
        // 爆裂核心的 +10% 爆炸增伤由统一的伤害事件结算一次。
        float damage = (float) (ExplosionEquipment.HAMMER_ATTACK_DAMAGE * multiplier);
        double knockback = Math.max(0.0D, BossConfig.EXPLOSION_METEOR_KNOCKBACK);
        if (radius > 0.0D && damage > 0.0F) {
            double radiusSq = radius * radius;
            AABB area = new AABB(target.x - radius, target.y - radius, target.z - radius,
                    target.x + radius, target.y + radius, target.z + radius);
            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                    candidate -> isHostileTarget(player, candidate)
                            && candidate.distanceToSqr(target) <= radiusSq);
            for (LivingEntity hit : targets) {
                if (!hasLineOfSight(level, target, hit)) {
                    continue;
                }
                ExplosionEquipment.dealExplosionExtra(level, player, hit, damage);
                applyImpactKnockback(hit, target, knockback);
            }
        }
        spawnMeteorFx(level, target, radius);
        player.sendOverlayMessage(Component.translatable(
                "message.beingtowarddeath.explosion_meteor_cast").withStyle(ChatFormatting.GOLD));
    }

    /**
     * 计算陨爆的瞄准位置：先做方块碰撞射线（不穿方块），再做实体射线；若方块命中点不晚于实体命中点，
     * 则以方块命中点为目标。两者均未命中（瞄准空气或超出最大距离）时返回 null。
     */
    private static Vec3 findMeteorTarget(ServerPlayer player, ServerLevel level) {
        double maxDistance = Math.max(1.0D, BossConfig.EXPLOSION_METEOR_MAX_DISTANCE);
        Vec3 eye = player.getEyePosition();
        Vec3 view = player.getViewVector(1.0F);
        Vec3 end = eye.add(view.scale(maxDistance));
        BlockHitResult blockHit = level.clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double blockDistSq = blockHit.getType() == HitResult.Type.MISS
                ? Double.MAX_VALUE
                : blockHit.getLocation().distanceToSqr(eye);
        AABB search = player.getBoundingBox().expandTowards(view.scale(maxDistance)).inflate(1.0D);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(player, eye, end, search,
                entity -> entity instanceof LivingEntity living && living.isAlive() && living != player
                        && !(living instanceof Player other && other.isSpectator()),
                maxDistance * maxDistance);
        if (entityHit != null && entityHit.getLocation().distanceToSqr(eye) < blockDistSq) {
            return entityHit.getLocation();
        }
        if (blockHit.getType() != HitResult.Type.MISS) {
            return blockHit.getLocation();
        }
        return null;
    }

    /** 陨爆冲击：对非 Boss 目标施加轻微击退；Boss 不受强制击退。 */
    private static void applyImpactKnockback(LivingEntity target, Vec3 center, double strength) {
        if (target == null || !target.isAlive() || strength <= 0.0D || YoumingSkills.isBossEntity(target)) {
            return;
        }
        target.knockback(strength, target.getX() - center.x, target.getZ() - center.z);
        target.hurtMarked = true;
    }

    // ------------------------------------------------------------------
    // 核心被动：爆裂反震（由 BeingTowardDeath.onDamagePost 作为受害者路径调用）
    // ------------------------------------------------------------------

    /**
     * 佩戴者受到有效近战攻击时的「爆裂反震」判定。只有直接来源与伤害来源均为同一非友方活体攻击者、
     * 且实际损失生命值大于 0 时才判定一次；每次受击仅掷一次概率，成功才进入 8 秒冷却并释放
     * 以自身为中心的小型爆裂冲击波（不破坏方块、Boss 不受击退）。额外伤害在
     * {@code BeingTowardDeath.onDamagePost} 入口与 {@link BeingTowardDeath#isApplyingExtra()}
     * 处已被排除，因此反震冲击波不会再次触发反震。
     */
    public static void onPlayerDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer victim)) {
            return;
        }
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        if (BeingTowardDeath.isApplyingExtra() || RESOLVING_RETALIATION.get()) {
            return;
        }
        if (event.getHealthDamage() <= 0.0F || !victim.isAlive()) {
            return;
        }
        if (!ExplosionEquipment.hasCore(victim)) {
            return;
        }
        DamageSource source = event.getSource();
        Entity direct = source.getDirectEntity();
        Entity causing = source.getEntity();
        // 有效近战：直接实体即为攻击者本人，排除弹射物、火焰/中毒/凋零等持续伤害、环境伤害与自伤。
        if (!(direct instanceof LivingEntity attacker) || causing != attacker || attacker == victim) {
            return;
        }
        if (attacker instanceof Player attackerPlayer && attackerPlayer.isSpectator()) {
            return;
        }
        if (RedRoseItem.isFriendly(victim, attacker)) {
            return;
        }
        long now = level.getGameTime();
        YoumingData data = victim.getData(BeingTowardDeath.YOUMING);
        if (now < data.explosionCoreRetaliateCooldownUntil) {
            return;
        }
        boolean resonance = ExplosionEquipment.resonanceActive(victim);
        double chance = Math.clamp(resonance
                ? BossConfig.EXPLOSION_RESONANCE_RETALIATE_CHANCE
                : BossConfig.EXPLOSION_CORE_RETALIATE_CHANCE, 0.0D, 1.0D);
        if (chance <= 0.0D) {
            return;
        }
        if (chance < 1.0D && victim.getRandom().nextDouble() >= chance) {
            return;
        }
        // 只有概率命中后才写入冷却与脏标记；同一次受击只判定一次。
        data.explosionCoreRetaliateCooldownUntil = now + Math.max(0, BossConfig.EXPLOSION_CORE_RETALIATE_COOLDOWN_TICKS);
        data.dirty = true;

        double radius = Math.max(0.0D, BossConfig.EXPLOSION_CORE_RETALIATE_RADIUS);
        double rawDamage = Math.max(0.0D, BossConfig.EXPLOSION_CORE_RETALIATE_DAMAGE);
        // 爆裂核心的 +10% 爆炸增伤由统一的伤害事件结算一次。
        float damage = (float) rawDamage;
        double knockback = Math.max(0.0D, BossConfig.EXPLOSION_CORE_RETALIATE_KNOCKBACK);
        Vec3 center = victim.position();
        RESOLVING_RETALIATION.set(true);
        try {
            if (radius > 0.0D && damage > 0.0F) {
                Vec3 origin = victim.getBoundingBox().getCenter();
                double radiusSq = radius * radius;
                AABB area = victim.getBoundingBox().inflate(radius);
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                        candidate -> candidate != victim
                                && isRetaliateTarget(victim, candidate)
                                && candidate.distanceToSqr(center) <= radiusSq);
                for (LivingEntity target : targets) {
                    if (!hasLineOfSight(level, origin, target)) {
                        continue;
                    }
                    ExplosionEquipment.dealExplosionExtra(level, victim, target, damage);
                    if (target.isAlive() && !YoumingSkills.isBossEntity(target) && knockback > 0.0D) {
                        target.knockback(knockback, victim.getX() - target.getX(), victim.getZ() - target.getZ());
                        target.hurtMarked = true;
                    }
                }
            }
            spawnRetaliateFx(level, victim.getBoundingBox().getCenter(), radius);
        } finally {
            RESOLVING_RETALIATION.set(false);
        }
    }

    // ------------------------------------------------------------------
    // 视觉与音效（仅服务端调用，由服务端自动同步客户端；不使用 Level#explode）
    // ------------------------------------------------------------------

    private static void spawnShockwaveFx(ServerLevel level, Vec3 center, double radius) {
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.4D, center.z,
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y + 0.3D, center.z,
                18, Math.max(0.2D, radius * 0.45D), 0.2D, Math.max(0.2D, radius * 0.45D), 0.02D);
        level.sendParticles(ParticleTypes.SMOKE, center.x, center.y + 0.4D, center.z,
                10, Math.max(0.2D, radius * 0.4D), 0.25D, Math.max(0.2D, radius * 0.4D), 0.01D);
        int points = 16;
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            level.sendParticles(ParticleTypes.EXPLOSION, x, center.y + 0.3D, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.7F, 1.15F);
    }

    private static void spawnMeteorFx(ServerLevel level, Vec3 center, double radius) {
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z,
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z,
                4, Math.max(0.2D, radius * 0.3D), 0.2D, Math.max(0.2D, radius * 0.3D), 0.0D);
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y + 0.1D, center.z,
                40, Math.max(0.3D, radius * 0.55D), 0.3D, Math.max(0.3D, radius * 0.55D), 0.05D);
        level.sendParticles(ParticleTypes.SMOKE, center.x, center.y + 0.3D, center.z,
                24, Math.max(0.3D, radius * 0.5D), 0.4D, Math.max(0.3D, radius * 0.5D), 0.02D);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.4F, 0.75F);
    }

    private static void spawnRetaliateFx(ServerLevel level, Vec3 center, double radius) {
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z,
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z,
                14, Math.max(0.2D, radius * 0.4D), 0.25D, Math.max(0.2D, radius * 0.4D), 0.02D);
        level.sendParticles(ParticleTypes.SMOKE, center.x, center.y + 0.1D, center.z,
                8, Math.max(0.2D, radius * 0.35D), 0.2D, Math.max(0.2D, radius * 0.35D), 0.01D);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.55F, 1.3F);
    }

    // ------------------------------------------------------------------
    // 生命周期清理
    // ------------------------------------------------------------------

    public static void onPlayerLoggedOut(Player player) {
        LAST_SHOCKWAVE.remove(player.getUUID());
        RESOLVING_RETALIATION.remove();
    }
}
