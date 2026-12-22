package com.zhuchen.beingtowarddeath;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * 凋零·灾厄：佩戴白玫瑰且净化值达到要求的玩家召唤凋零时，将其强化为三阶段首领。
 *
 * <p>全部状态保存在凋零自身的 {@code persistentData} 中，属性修饰符为瞬态并在每 tick 校验，
 * 区块重载后可恢复。行为通过实体事件补充原版凋零 AI，不替换实体类型。
 */
public final class CalamityWither {
    private CalamityWither() {
    }

    // ---- 基础属性 ----
    public static final double HEALTH_TOTAL = 900.0D;
    public static final double FLY_SPEED_BONUS = 0.25D;
    public static final double PHASE3_FLY_SPEED_BONUS = 0.50D;
    public static final double MELEE_DAMAGE_BONUS = 0.25D;
    public static final double SKULL_DAMAGE_BONUS = 0.25D;
    public static final int WITHER_EFFECT_TICKS = 200;
    public static final int WITHER_EFFECT_AMPLIFIER = 2;

    // ---- 阶段技能 ----
    public static final int DOMAIN_COOLDOWN_TICKS = 25 * 20;
    public static final int SUMMON_INTERVAL_TICKS = 30 * 20;
    public static final int PHASE2_SUMMON_INTERVAL_TICKS = 20 * 20;
    public static final int SHIELD_COOLDOWN_TICKS = 20 * 20;
    public static final int SHIELD_DURATION_TICKS = 5 * 20;
    public static final int BOMBARD_COOLDOWN_TICKS = 35 * 20;
    public static final int CHARGE_COOLDOWN_TICKS = 15 * 20;
    public static final int CHARGE_DURATION_TICKS = 20;
    public static final int MINION_CAP = 12;
    public static final float BOW_CHANCE = 0.35F;
    public static final float HOMING_CHANCE = 0.25F;
    public static final float BLUE_CONVERT_CHANCE = 0.30F;
    public static final int BOMBARD_SKULLS = 10;
    public static final float DEATH_EXPLOSION_POWER = 12.0F;
    public static final double SUMMON_RADIUS = 40.0D;

    private static final String TAG_CALAMITY = "btd_calamity_wither";
    private static final String TAG_OWNER = "btd_calamity_owner";
    private static final String TAG_PHASE = "btd_calamity_phase";
    private static final String TAG_READY = "btd_calamity_ready";
    private static final String TAG_NAMED = "btd_calamity_named";
    private static final String TAG_HEALTH = "btd_calamity_health";
    private static final String TAG_DOMAIN_NEXT = "btd_calamity_domain_next";
    private static final String TAG_SUMMON_NEXT = "btd_calamity_summon_next";
    private static final String TAG_SHIELD_NEXT = "btd_calamity_shield_next";
    private static final String TAG_SHIELD_UNTIL = "btd_calamity_shield_until";
    private static final String TAG_BOMB_NEXT = "btd_calamity_bomb_next";
    private static final String TAG_CHARGE_NEXT = "btd_calamity_charge_next";
    private static final String TAG_CHARGE_UNTIL = "btd_calamity_charge_until";
    private static final String TAG_CHARGE_TARGET = "btd_calamity_charge_target";
    private static final String TAG_SHOT_NEXT = "btd_calamity_shot_next";
    private static final String TAG_EXTRA = "btd_calamity_extra";
    private static final String TAG_HOMING = "btd_calamity_homing";
    private static final String TAG_BLUE = "btd_calamity_blue";
    private static final String TAG_MINION = "btd_calamity_minion";

    private static final Identifier HEALTH_ID =
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "calamity_wither_health");
    private static final Identifier FLY_ID =
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "calamity_wither_flying");
    private static final Identifier ATTACK_ID =
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "calamity_wither_attack");

    /** 待补射的三连凋零之首；在凋零 tick 中生成，避免在实体加入事件里递归添加实体。 */
    private static final List<WitherSkull> PENDING_TRIPLE = new ArrayList<>();
    private static long lastTripleTick = Long.MIN_VALUE;

    // ------------------------------------------------------------------
    // 事件入口
    // ------------------------------------------------------------------

    /** 实体加入世界：识别新召唤的凋零，并处理灾厄凋零发射的头颅。 */
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof WitherBoss wither) {
            onWitherJoin(event, wither);
        } else if (event.getEntity() instanceof WitherSkull skull) {
            onSkullJoin(event, skull);
        }
    }

    private static void onWitherJoin(EntityJoinLevelEvent event, WitherBoss wither) {
        if (isCalamity(wither)) {
            applyBase(wither);
            return;
        }
        if (event.loadedFromDisk()) {
            return;
        }
        Player player = event.getLevel().getNearestPlayer(wither, 5.0D);
        if (!(player instanceof ServerPlayer summoner) || !wearsPureRose(summoner)) {
            return;
        }
        wither.getPersistentData().putBoolean(TAG_CALAMITY, true);
        wither.getPersistentData().putString(TAG_OWNER, summoner.getUUID().toString());
        applyBase(wither);
        if (event.getLevel() instanceof ServerLevel level) {
            level.playSound(null, wither.blockPosition(), SoundEvents.WITHER_SPAWN,
                    SoundSource.HOSTILE, 1.5F, 0.7F);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                    wither.getX(), wither.getY() + 2.0D, wither.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        summoner.sendOverlayMessage(Component.translatable(
                "message.beingtowarddeath.calamity_wither").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private static void onSkullJoin(EntityJoinLevelEvent event, WitherSkull skull) {
        if (event.loadedFromDisk() || !(skull.level() instanceof ServerLevel level)) {
            return;
        }
        if (!(skull.getOwner() instanceof WitherBoss wither) || !isCalamity(wither)) {
            return;
        }
        CompoundTag tag = skull.getPersistentData();
        if (tag.getBooleanOr(TAG_EXTRA, false)) {
            return;
        }
        int phase = phaseOf(wither);
        long now = level.getGameTime();
        // 第一阶段：每次齐射变为三连；概率附加追踪。
        if (phase == 1) {
            if (now != lastTripleTick) {
                lastTripleTick = now;
                PENDING_TRIPLE.add(skull);
            }
            if (level.getRandom().nextFloat() < HOMING_CHANCE) {
                tag.putBoolean(TAG_HOMING, true);
            }
        }
        // 第二阶段：普通头颅有概率变为蓝色。
        if (phase == 2 && !skull.isDangerous() && level.getRandom().nextFloat() < BLUE_CONVERT_CHANCE) {
            skull.setDangerous(true);
        }
        if (skull.isDangerous()) {
            tag.putBoolean(TAG_BLUE, true);
        }
    }

    /** 实体 tick 前：追踪头颅持续转向最近玩家。 */
    public static void onEntityTickPre(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof WitherSkull skull
                && !skull.level().isClientSide()
                && skull.getPersistentData().getBooleanOr(TAG_HOMING, false)) {
            steerHomingSkull(skull);
        }
    }

    /** 实体 tick 后：驱动灾厄凋零，并在蓝色头颅命中后生成蓝色火焰。 */
    public static void onEntityTickPost(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }
        if (entity instanceof WitherBoss wither) {
            tick(wither);
        } else if (entity instanceof WitherSkull skull
                && skull.isRemoved()
                && skull.getPersistentData().getBooleanOr(TAG_BLUE, false)) {
            skull.getPersistentData().putBoolean(TAG_BLUE, false);
            if (skull.level() instanceof ServerLevel level) {
                soulFireBurst(level, skull.position());
            }
        }
    }

    /** 头颅伤害提高 25%。 */
    public static float modifyDamage(LivingDamageEvent.Pre event) {
        DamageSource source = event.getSource();
        if (source.getDirectEntity() instanceof WitherSkull skull
                && skull.getOwner() instanceof WitherBoss wither
                && isCalamity(wither)) {
            return (float) (event.getNewDamage() * (1.0D + SKULL_DAMAGE_BONUS));
        }
        return event.getNewDamage();
    }

    /** 灾厄凋零造成的伤害施加凋零 III。 */
    public static void onDamagePost(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof WitherBoss wither) || !isCalamity(wither)) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target == wither || !target.isAlive()) {
            return;
        }
        target.addEffect(new MobEffectInstance(MobEffects.WITHER,
                WITHER_EFFECT_TICKS, WITHER_EFFECT_AMPLIFIER, false, true, true));
    }

    /** 凋零护盾生效期间免疫伤害。 */
    public static boolean isShieldActive(WitherBoss wither) {
        if (!isCalamity(wither)) {
            return false;
        }
        long until = wither.getPersistentData().getLongOr(TAG_SHIELD_UNTIL, 0L);
        return until > wither.level().getGameTime();
    }

    /** 护盾生效时由伤害事件调用：取消本次伤害。 */
    public static boolean shouldCancelIncoming(
            net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        return event.getEntity() instanceof WitherBoss wither && isShieldActive(wither);
    }

    /** 死亡时造成大范围爆炸；若击杀者佩戴着净化值达标的白玫瑰，则将其转化为纯洁之花。 */
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof WitherBoss wither) || !isCalamity(wither)) {
            return;
        }
        Player killer = event.getSource().getEntity() instanceof Player player ? player
                : (wither.getKillCredit() instanceof Player credit ? credit : null);
        if (killer instanceof ServerPlayer serverPlayer) {
            boolean converted = FlowerAbilities.replaceCharm(serverPlayer,
                    stack -> stack.is(BeingTowardDeath.WHITE_ROSE.get())
                            && !(stack.getItem() instanceof PureFlowerItem)
                            && WhiteRoseItem.canSummonCalamityWither(stack),
                    stack -> stack.transmuteCopy(BeingTowardDeath.PURE_FLOWER.get()));
            if (converted) {
                serverPlayer.sendOverlayMessage(Component.translatable(
                        "message.beingtowarddeath.pure_flower_awakened").withStyle(ChatFormatting.WHITE));
                serverPlayer.playSound(SoundEvents.PLAYER_LEVELUP, 1.0F, 1.0F);
            }
        }
        if (wither.level() instanceof ServerLevel level) {
            Vec3 pos = wither.position();
            level.explode(wither, pos.x, pos.y + 1.0D, pos.z,
                    DEATH_EXPLOSION_POWER, false, Level.ExplosionInteraction.MOB);
        }
    }

    // ------------------------------------------------------------------
    // 每 tick 逻辑
    // ------------------------------------------------------------------

    public static void tick(WitherBoss wither) {
        if (!isCalamity(wither) || !(wither.level() instanceof ServerLevel level)) {
            return;
        }
        applyBase(wither);
        processPendingTriple(level, wither);
        if (wither.getInvulnerableTicks() > 0) {
            return;
        }

        CompoundTag tag = wither.getPersistentData();
        long now = level.getGameTime();
        if (!tag.getBooleanOr(TAG_READY, false)) {
            startFight(level, wither, tag, now);
        }

        float fraction = wither.getHealth() / Math.max(1.0F, wither.getMaxHealth());
        int computed = fraction > 0.70F ? 1 : fraction > 0.40F ? 2 : 3;
        int stored = Math.max(1, tag.getIntOr(TAG_PHASE, 1));
        int phase = Math.max(computed, stored);
        if (phase != stored) {
            tag.putInt(TAG_PHASE, phase);
            startPhase(level, wither, now, phase);
        }
        setModifier(wither, Attributes.FLYING_SPEED, FLY_ID,
                phase >= 3 ? PHASE3_FLY_SPEED_BONUS : FLY_SPEED_BONUS,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);

        tickCharge(level, wither, tag, now);

        switch (phase) {
            case 1 -> tickPhase1(level, wither, tag, now);
            case 2 -> tickPhase2(level, wither, tag, now);
            default -> tickPhase3(level, wither, tag, now, fraction);
        }

        if (now % 20L == 0L) {
            tag.putFloat(TAG_HEALTH, wither.getHealth());
        }
    }

    private static void startFight(ServerLevel level, WitherBoss wither, CompoundTag tag, long now) {
        tag.putBoolean(TAG_READY, true);
        wither.setHealth(wither.getMaxHealth());
        tag.putInt(TAG_PHASE, 1);
        tag.putLong(TAG_DOMAIN_NEXT, now + 10 * 20L);
        tag.putLong(TAG_SUMMON_NEXT, now + 15 * 20L);
        tag.putLong(TAG_SHIELD_NEXT, now + 10 * 20L);
        tag.putLong(TAG_BOMB_NEXT, now + 15 * 20L);
        tag.putLong(TAG_CHARGE_NEXT, now + 10 * 20L);
        tag.putLong(TAG_SHOT_NEXT, now + 5 * 20L);
        announce(level, wither, 1);
    }

    private static void startPhase(ServerLevel level, WitherBoss wither, long now, int phase) {
        CompoundTag tag = wither.getPersistentData();
        if (phase == 2) {
            tag.putLong(TAG_SHIELD_NEXT, now + 5 * 20L);
            tag.putLong(TAG_BOMB_NEXT, now + 10 * 20L);
            tag.putLong(TAG_SUMMON_NEXT, now + 5 * 20L);
        } else if (phase == 3) {
            tag.putLong(TAG_CHARGE_NEXT, now + 5 * 20L);
            tag.putLong(TAG_SHOT_NEXT, now + 2 * 20L);
        }
        announce(level, wither, phase);
    }

    private static void announce(ServerLevel level, WitherBoss wither, int phase) {
        level.playSound(null, wither.blockPosition(), SoundEvents.WITHER_AMBIENT,
                SoundSource.HOSTILE, 1.5F, 0.7F);
        level.sendParticles(new DustParticleOptions(phase >= 3 ? 0x8B0000 : 0x2E0854, 2.0F),
                wither.getX(), wither.getY() + 2.0D, wither.getZ(), 60, 1.5D, 1.5D, 1.5D, 0.05D);
    }

    // ---- 第一阶段 ----

    private static void tickPhase1(ServerLevel level, WitherBoss wither, CompoundTag tag, long now) {
        if (now >= tag.getLongOr(TAG_DOMAIN_NEXT, 0L)) {
            tag.putLong(TAG_DOMAIN_NEXT, now + DOMAIN_COOLDOWN_TICKS);
            castDomain(level, wither);
        }
        if (now >= tag.getLongOr(TAG_SUMMON_NEXT, 0L)) {
            tag.putLong(TAG_SUMMON_NEXT, now + SUMMON_INTERVAL_TICKS);
            summonWitherSkeletons(level, wither, 4, false);
        }
    }

    // ---- 第二阶段 ----

    private static void tickPhase2(ServerLevel level, WitherBoss wither, CompoundTag tag, long now) {
        if (now >= tag.getLongOr(TAG_SHIELD_NEXT, 0L)) {
            tag.putLong(TAG_SHIELD_NEXT, now + SHIELD_COOLDOWN_TICKS);
            tag.putLong(TAG_SHIELD_UNTIL, now + SHIELD_DURATION_TICKS);
            level.playSound(null, wither.blockPosition(), SoundEvents.WITHER_HURT,
                    SoundSource.HOSTILE, 1.2F, 0.8F);
        }
        if (isShieldActive(wither) && now % 5L == 0L) {
            level.sendParticles(new DustParticleOptions(0x1A1A1A, 1.2F),
                    wither.getX(), wither.getY() + 1.8D, wither.getZ(), 12, 1.2D, 1.2D, 1.2D, 0.02D);
        }
        if (now >= tag.getLongOr(TAG_SUMMON_NEXT, 0L)) {
            tag.putLong(TAG_SUMMON_NEXT, now + PHASE2_SUMMON_INTERVAL_TICKS);
            summonWitherSkeletons(level, wither, 6, true);
        }
        if (now >= tag.getLongOr(TAG_BOMB_NEXT, 0L)) {
            tag.putLong(TAG_BOMB_NEXT, now + BOMBARD_COOLDOWN_TICKS);
            castBombardment(level, wither);
        }
    }

    // ---- 第三阶段 ----

    private static void tickPhase3(ServerLevel level, WitherBoss wither, CompoundTag tag,
                                   long now, float fraction) {
        LivingEntity target = targetOf(wither);
        if (now >= tag.getLongOr(TAG_CHARGE_NEXT, 0L) && target != null) {
            tag.putLong(TAG_CHARGE_NEXT, now + CHARGE_COOLDOWN_TICKS);
            tag.putLong(TAG_CHARGE_UNTIL, now + CHARGE_DURATION_TICKS);
            tag.putString(TAG_CHARGE_TARGET, target.getUUID().toString());
            level.playSound(null, wither.blockPosition(), SoundEvents.WITHER_SHOOT,
                    SoundSource.HOSTILE, 1.5F, 0.6F);
        }
        // 生命值越低，发射频率越高。
        int interval = 30 + (int) (90.0F * Math.max(0.0F, Math.min(1.0F, fraction)));
        if (now >= tag.getLongOr(TAG_SHOT_NEXT, 0L)) {
            tag.putLong(TAG_SHOT_NEXT, now + interval);
            if (target != null) {
                wither.performRangedAttack(target, 1.0F);
            }
        }
        // 同原版护盾回血，回复量翻倍：额外补 1 点 / 20 tick。
        if (now % 20L == 0L) {
            wither.heal(1.0F);
        }
    }

    private static void tickCharge(ServerLevel level, WitherBoss wither, CompoundTag tag, long now) {
        long until = tag.getLongOr(TAG_CHARGE_UNTIL, 0L);
        if (until <= now) {
            return;
        }
        UUID targetId = parseUuid(tag.getStringOr(TAG_CHARGE_TARGET, ""));
        Entity entity = targetId == null ? null : level.getEntity(targetId);
        if (!(entity instanceof LivingEntity target) || !target.isAlive()) {
            tag.putLong(TAG_CHARGE_UNTIL, 0L);
            return;
        }
        Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        Vec3 delta = center.subtract(wither.position());
        double distance = delta.length();
        if (distance < 3.5D) {
            wither.doHurtTarget(level, target);
            tag.putLong(TAG_CHARGE_UNTIL, 0L);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                    wither.getX(), wither.getY() + 2.0D, wither.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            return;
        }
        Vec3 step = delta.normalize().scale(Math.min(1.2D, distance));
        wither.setPos(wither.position().add(step));
        wither.hurtMarked = true;
        level.sendParticles(new DustParticleOptions(0x8B0000, 1.4F),
                wither.getX(), wither.getY() + 1.5D, wither.getZ(), 8, 0.6D, 0.8D, 0.6D, 0.01D);
    }

    // ------------------------------------------------------------------
    // 技能实现
    // ------------------------------------------------------------------

    /** 凋零领域：目标脚下生成持续凋零的黑色区域。 */
    private static void castDomain(ServerLevel level, WitherBoss wither) {
        Vec3 center = targetPosition(wither);
        int x = (int) Math.floor(center.x);
        int z = (int) Math.floor(center.z);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        ModEffectCloud cloud = new ModEffectCloud(BeingTowardDeath.MOD_EFFECT_CLOUD.get(), level);
        cloud.setPos(x + 0.5D, y + 0.1D, z + 0.5D);
        cloud.setRadius(6.0F);
        cloud.setDuration(10 * 20);
        cloud.setWaitTime(0);
        cloud.setCustomParticle(new DustParticleOptions(0x000000, 1.8F));
        cloud.setKind("calamity_domain");
        cloud.setOwner(wither);
        cloud.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 2));
        cloud.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 1));
        level.addFreshEntity(cloud);
        level.playSound(null, BlockPos.containing(center), SoundEvents.WITHER_AMBIENT,
                SoundSource.HOSTILE, 1.2F, 0.6F);
    }

    /** 头颅轰炸：从天空向目标区域落下多枚蓝色凋零之首。 */
    private static void castBombardment(ServerLevel level, WitherBoss wither) {
        Vec3 center = targetPosition(wither);
        for (int i = 0; i < BOMBARD_SKULLS; i++) {
            double tx = center.x + (level.getRandom().nextDouble() - 0.5D) * 12.0D;
            double tz = center.z + (level.getRandom().nextDouble() - 0.5D) * 12.0D;
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (int) Math.floor(tx), (int) Math.floor(tz));
            double startY = ground + 18.0D + level.getRandom().nextDouble() * 10.0D;
            Vec3 from = new Vec3(tx + (level.getRandom().nextDouble() - 0.5D) * 2.0D,
                    startY,
                    tz + (level.getRandom().nextDouble() - 0.5D) * 2.0D);
            Vec3 to = new Vec3(tx, ground + 0.5D, tz);
            WitherSkull skull = new WitherSkull(level, wither, to.subtract(from).normalize());
            skull.setPos(from);
            skull.setDangerous(true);
            skull.getPersistentData().putBoolean(TAG_EXTRA, true);
            skull.getPersistentData().putBoolean(TAG_BLUE, true);
            level.addFreshEntity(skull);
        }
        level.playSound(null, BlockPos.containing(center), SoundEvents.WITHER_SHOOT,
                SoundSource.HOSTILE, 1.5F, 0.5F);
    }

    private static void summonWitherSkeletons(ServerLevel level, WitherBoss wither,
                                              int count, boolean allowBows) {
        AABB area = wither.getBoundingBox().inflate(SUMMON_RADIUS);
        int existing = level.getEntitiesOfClass(WitherSkeleton.class, area,
                skeleton -> skeleton.isAlive()
                        && skeleton.getPersistentData().getBooleanOr(TAG_MINION, false)).size();
        int allowed = Math.max(0, MINION_CAP - existing);
        for (int i = 0; i < Math.min(count, allowed); i++) {
            WitherSkeleton skeleton = EntityType.WITHER_SKELETON.create(level, EntitySpawnReason.EVENT);
            if (skeleton == null) {
                continue;
            }
            Vec3 pos = groundNear(level, wither.position(), 6.0D);
            skeleton.snapTo(pos.x, pos.y, pos.z,
                    level.getRandom().nextFloat() * 360.0F, 0.0F);
            skeleton.finalizeSpawn(level,
                    level.getCurrentDifficultyAt(BlockPos.containing(pos)),
                    EntitySpawnReason.EVENT, null);
            skeleton.getPersistentData().putBoolean(TAG_MINION, true);
            if (allowBows && level.getRandom().nextFloat() < BOW_CHANCE) {
                skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            }
            if (wither.getTarget() != null) {
                skeleton.setTarget(wither.getTarget());
            }
            level.addFreshEntity(skeleton);
            level.sendParticles(ParticleTypes.SOUL,
                    pos.x, pos.y + 1.0D, pos.z, 12, 0.4D, 0.6D, 0.4D, 0.02D);
        }
    }

    private static Vec3 groundNear(ServerLevel level, Vec3 center, double radius) {
        double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
        double distance = 2.0D + level.getRandom().nextDouble() * radius;
        int x = (int) Math.floor(center.x + Math.cos(angle) * distance);
        int z = (int) Math.floor(center.z + Math.sin(angle) * distance);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new Vec3(x + 0.5D, y, z + 0.5D);
    }

    private static void processPendingTriple(ServerLevel level, WitherBoss wither) {
        if (PENDING_TRIPLE.isEmpty()) {
            return;
        }
        List<WitherSkull> originals = new ArrayList<>(PENDING_TRIPLE);
        PENDING_TRIPLE.clear();
        for (WitherSkull skull : originals) {
            if (!skull.isAlive() || skull.level() != level) {
                continue;
            }
            Vec3 direction = skull.getDeltaMovement();
            if (direction.lengthSqr() < 1.0E-6D) {
                continue;
            }
            for (int i = 0; i < 2; i++) {
                float spread = (i == 0 ? 1.0F : -1.0F) * (0.10F + level.getRandom().nextFloat() * 0.06F);
                Vec3 extraDirection = direction.normalize().yRot(spread);
                WitherSkull extra = new WitherSkull(level, wither, extraDirection);
                extra.setPos(skull.getX(), skull.getY(), skull.getZ());
                extra.setDangerous(skull.isDangerous());
                extra.getPersistentData().putBoolean(TAG_EXTRA, true);
                if (skull.isDangerous()) {
                    extra.getPersistentData().putBoolean(TAG_BLUE, true);
                }
                level.addFreshEntity(extra);
            }
        }
    }

    private static void steerHomingSkull(WitherSkull skull) {
        Player target = skull.level().getNearestPlayer(skull, 48.0D);
        if (target == null || !target.isAlive() || target.isSpectator()
                || (target instanceof Player player && player.isCreative())) {
            return;
        }
        Vec3 direction = target.getEyePosition().subtract(skull.position());
        if (direction.lengthSqr() < 1.0E-6D) {
            return;
        }
        double speed = Math.max(0.45D, skull.getDeltaMovement().length());
        skull.setDeltaMovement(direction.normalize().scale(speed));
    }

    private static void soulFireBurst(ServerLevel level, Vec3 pos) {
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                pos.x, pos.y, pos.z, 40, 1.6D, 0.5D, 1.6D, 0.02D);
        level.sendParticles(ParticleTypes.SOUL,
                pos.x, pos.y + 0.2D, pos.z, 20, 1.2D, 0.3D, 1.2D, 0.01D);
        level.playSound(null, BlockPos.containing(pos), SoundEvents.SOUL_ESCAPE.value(),
                SoundSource.HOSTILE, 1.0F, 0.8F);
        ModEffectCloud cloud = new ModEffectCloud(BeingTowardDeath.MOD_EFFECT_CLOUD.get(), level);
        cloud.setPos(pos.x, pos.y + 0.1D, pos.z);
        cloud.setRadius(2.5F);
        cloud.setDuration(80);
        cloud.setWaitTime(0);
        cloud.setCustomParticle(ParticleTypes.SOUL_FIRE_FLAME);
        cloud.setKind("calamity_soulfire");
        level.addFreshEntity(cloud);
    }

    // ------------------------------------------------------------------
    // 属性与状态
    // ------------------------------------------------------------------

    public static boolean isCalamity(WitherBoss wither) {
        return wither.getPersistentData().getBooleanOr(TAG_CALAMITY, false);
    }

    private static int phaseOf(WitherBoss wither) {
        int stored = Math.max(1, wither.getPersistentData().getIntOr(TAG_PHASE, 1));
        float fraction = wither.getHealth() / Math.max(1.0F, wither.getMaxHealth());
        int computed = fraction > 0.70F ? 1 : fraction > 0.40F ? 2 : 3;
        return Math.max(computed, stored);
    }

    private static boolean wearsPureRose(Player player) {
        ItemStack worn = WhiteRoseItem.findWorn(player);
        // 纯洁之花是转化后的形态，不再重复召唤凋零•灾厄。
        return !worn.isEmpty()
                && !(worn.getItem() instanceof PureFlowerItem)
                && WhiteRoseItem.canSummonCalamityWither(worn);
    }

    private static void applyBase(WitherBoss wither) {
        ensureHealth(wither);
        setModifier(wither, Attributes.ATTACK_DAMAGE, ATTACK_ID, MELEE_DAMAGE_BONUS,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (!wither.getPersistentData().getBooleanOr(TAG_NAMED, false)) {
            wither.getPersistentData().putBoolean(TAG_NAMED, true);
            wither.setCustomName(Component.translatable("boss.beingtowarddeath.calamity_wither")
                    .withStyle(ChatFormatting.DARK_PURPLE));
            wither.setCustomNameVisible(true);
        }
    }

    private static void ensureHealth(WitherBoss wither) {
        AttributeInstance health = wither.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) {
            return;
        }
        if (!health.hasModifier(HEALTH_ID)) {
            double delta = HEALTH_TOTAL - health.getValue();
            if (delta != 0.0D) {
                health.addOrUpdateTransientModifier(new AttributeModifier(
                        HEALTH_ID, delta, AttributeModifier.Operation.ADD_VALUE));
            }
            float saved = wither.getPersistentData().getFloatOr(TAG_HEALTH, 0.0F);
            if (saved > 0.0F) {
                wither.setHealth(Math.min(saved, wither.getMaxHealth()));
            }
        }
    }

    private static void setModifier(LivingEntity entity, net.minecraft.core.Holder<Attribute> attribute,
                                    Identifier id, double amount,
                                    AttributeModifier.Operation operation) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier existing = instance.getModifier(id);
        if (amount <= 0.0D) {
            if (existing != null) {
                instance.removeModifier(id);
            }
            return;
        }
        if (existing == null || existing.amount() != amount || existing.operation() != operation) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    private static LivingEntity targetOf(WitherBoss wither) {
        LivingEntity target = wither.getTarget();
        if (target != null && target.isAlive()) {
            return target;
        }
        return wither.level().getNearestPlayer(wither, 64.0D);
    }

    private static Vec3 targetPosition(WitherBoss wither) {
        LivingEntity target = targetOf(wither);
        return target != null ? target.position() : wither.position();
    }

    private static UUID parseUuid(String value) {
        try {
            return value.isEmpty() ? null : UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
