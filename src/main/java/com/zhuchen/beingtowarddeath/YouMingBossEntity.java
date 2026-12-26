package com.zhuchen.beingtowarddeath;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 幽冥之主。
 *
 * <p>服务器端状态机：{@link BossPhase} 驱动各阶段逻辑；所有伤害判定在 {@link #hurtServer} 中完成；
 * 攻击的实际效果通过 {@link #schedule} 延迟到动画的击打帧，保证动画与判定同步。
 *
 * <p>生命值 1000；血条与护盾显示在血条后方。第三阶段未设计，暂不实现。
 */
public class YouMingBossEntity extends Monster {
    public static final float MAX_HEALTH = 1000.0F;

    /** 动画编号：为 YouMingBossAnimations.ALL 的索引，-1 表示未播放。 */
    public static final int ANIM_NONE = -1;

    private static final int ANIM_INTRO = YouMingBossAnimations.index("phase1_intro");
    private static final int ANIM_IDLE_PHASE1 = YouMingBossAnimations.index("phase1_idle");
    private static final int ANIM_IDLE_PHASE2 = YouMingBossAnimations.index("phase2_idle");
    private static final int ANIM_MOVE_PHASE2 = YouMingBossAnimations.index("phase2_move");
    private static final int ANIM_DEATH_EXIT = YouMingBossAnimations.index("death_exit");

    private static final EntityDataAccessor<Integer> DATA_ANIMATION =
            SynchedEntityData.defineId(YouMingBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIMATION_START =
            SynchedEntityData.defineId(YouMingBossEntity.class, EntityDataSerializers.INT);
    /** 当前动画已播放 tick；客户端与服务器共用实体本地时间。 */
    private static final EntityDataAccessor<Integer> DATA_ANIMATION_TICKS =
            SynchedEntityData.defineId(YouMingBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(YouMingBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PHASE2 =
            SynchedEntityData.defineId(YouMingBossEntity.class, EntityDataSerializers.BOOLEAN);
    /** 同步给客户端的护盾状态：颜色 RGB、层数、是否生效、是否恢复中。 */
    private static final EntityDataAccessor<Integer> DATA_SHIELD_COLOR =
            SynchedEntityData.defineId(YouMingBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SHIELD_LAYERS =
            SynchedEntityData.defineId(YouMingBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SHIELD_ACTIVE =
            SynchedEntityData.defineId(YouMingBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SHIELD_RECOVERING =
            SynchedEntityData.defineId(YouMingBossEntity.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            UUID.randomUUID(),
            Component.translatable("entity.beingtowarddeath.youming_boss"),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.PROGRESS);

    private BossPhase phase = BossPhase.INTRO; // 服务器端状态机缓存；客户端渲染读取同步的 DATA_PHASE。
    private UUID summoner;
    private final BossShield shield = new BossShield();
    private Vec3 anchor;

    /** 上一次接受伤害判定的 tick（每 0.5 秒最多一次）。 */
    private long lastAcceptedTick = -1000L;
    /** 当前攻击动作结束的 tick。 */
    private long busyUntil;

    private final List<Scheduled> scheduled = new ArrayList<>();
    private final Set<UUID> markedForKill = new HashSet<>();

    // 第一阶段
    private long nextSlashTick;
    /** 第一阶段场地攻击的分数累计，用于平滑变速。 */
    private double fieldCredits;
    /** 进入第一阶段的 tick。 */
    private long phase1StartTick;
    /** 大范围攻击下次释放的 tick；-1 表示尚未武装（生命值未低于阈值）。 */
    private long nextAoeTick = -1L;
    /** 大范围攻击冲击波的 tick；-1 表示未在释放中。 */
    private long aoeImpactTick = -1L;
    private List<BossArena.Zone> aoeZones = List.of();
    /** 上一次记录的护盾颜色，用于检测「换护盾」并给予对应之触。 */
    private ShieldType lastShieldColor = ShieldType.GRAY;
    /** 下一次循环播放战斗音乐的 tick；-1 表示尚未排定。 */
    private long nextThemeTick = -1L;

    // 过渡阶段
    private int waveIndex;
    private int transitionStage;
    private long transitionStageEnd;
    private final List<UUID> waveMobs = new ArrayList<>();

    // 第二阶段
    private enum Action { NONE, MISSILE, SLASH, CAST }

    private BossRing.Reduction reduction = BossRing.Reduction.NONE;
    private Action action = Action.NONE;
    private long nextActionTick;
    private long nextCastTick;

    private record Scheduled(long at, Runnable task) {
    }

    public YouMingBossEntity(EntityType<? extends YouMingBossEntity> type, Level level) {
        super(type, level);
        this.bossEvent.setProgress(1.0F);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ANIMATION, ANIM_NONE);
        builder.define(DATA_ANIMATION_START, 0);
        builder.define(DATA_ANIMATION_TICKS, 0);
        builder.define(DATA_PHASE, BossPhase.INTRO.ordinal());
        builder.define(DATA_PHASE2, false);
        builder.define(DATA_SHIELD_COLOR, ShieldType.GRAY.color());
        builder.define(DATA_SHIELD_LAYERS, 0);
        builder.define(DATA_SHIELD_ACTIVE, false);
        builder.define(DATA_SHIELD_RECOVERING, false);
    }

    /** 把服务端护盾状态写入同步数据，供头盔感知与客户端 HUD 读取。 */
    private void syncShieldState() {
        this.entityData.set(DATA_SHIELD_COLOR, shield.color().color());
        this.entityData.set(DATA_SHIELD_LAYERS, shield.layers());
        this.entityData.set(DATA_SHIELD_ACTIVE, phase == BossPhase.PHASE1 && shield.isActive());
        this.entityData.set(DATA_SHIELD_RECOVERING, phase == BossPhase.PHASE1 && shield.isRecovering());
    }

    public int getShieldColorRgb() {
        return this.entityData.get(DATA_SHIELD_COLOR);
    }

    public int getShieldLayers() {
        return this.entityData.get(DATA_SHIELD_LAYERS);
    }

    public boolean isShieldActive() {
        return this.entityData.get(DATA_SHIELD_ACTIVE);
    }

    public boolean isShieldRecovering() {
        return this.entityData.get(DATA_SHIELD_RECOVERING);
    }

    /** 服务端判定：第一阶段且护盾生效。 */
    public boolean hasCombatShield() {
        return phase == BossPhase.PHASE1 && shield.isActive();
    }

    public int getAnimation() {
        return this.entityData.get(DATA_ANIMATION);
    }

    public int getAnimationStartTick() {
        return this.entityData.get(DATA_ANIMATION_START);
    }

    public int getAnimationTimeTicks() {
        return this.entityData.get(DATA_ANIMATION_TICKS);
    }

    public BossPhase getBossPhase() {
        return BossPhase.fromOrdinal(this.entityData.get(DATA_PHASE));
    }

    /** 是否为本 Boss 过渡阶段召唤的亡者。 */
    public boolean isWaveMob(Entity entity) {
        return entity != null && waveMobs.contains(entity.getUUID());
    }

    /** 第二阶段模型组；过渡到第二阶段后保留，直到新挑战重置。 */
    public boolean isPhase2() {
        return this.entityData.get(DATA_PHASE2);
    }

    private void setPhase(BossPhase newPhase) {
        phase = newPhase;
        this.entityData.set(DATA_PHASE, newPhase.ordinal());
        if (newPhase == BossPhase.PHASE2) {
            this.entityData.set(DATA_PHASE2, true);
        } else if (newPhase == BossPhase.INTRO || newPhase == BossPhase.PHASE1 || newPhase == BossPhase.TRANSITION) {
            this.entityData.set(DATA_PHASE2, false);
        }
    }

    public void setSummoner(UUID uuid) {
        this.summoner = uuid;
    }

    @Override
    public void registerGoals() {
        // 行为由阶段状态机控制，不注册原版 AI 目标。
    }

    private void startAnimation(int animation) {
        this.entityData.set(DATA_ANIMATION, animation);
        this.entityData.set(DATA_ANIMATION_START, this.tickCount);
        this.entityData.set(DATA_ANIMATION_TICKS, 0);
    }

    /** 播放攻击动画并占用行动，直到动画结束。 */
    private void playAction(String name, long now) {
        int index = YouMingBossAnimations.index(name);
        startAnimation(index);
        busyUntil = Math.max(busyUntil, now + YouMingBossAnimations.ticks(index));
    }

    private static long hitDelay(String name) {
        return YouMingBossAnimations.ticks(YouMingBossAnimations.index(name)) / 2L;
    }

    private void schedule(long at, Runnable task) {
        scheduled.add(new Scheduled(at, task));
    }

    private void processScheduled(long now) {
        if (scheduled.isEmpty()) {
            return;
        }
        List<Runnable> due = new ArrayList<>();
        scheduled.removeIf(item -> {
            if (item.at() <= now) {
                due.add(item.task());
                return true;
            }
            return false;
        });
        due.forEach(Runnable::run);
    }

    @Override
    public void tick() {
        super.tick();
        this.bossEvent.setProgress(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
        if (this.level() instanceof ServerLevel level) {
            serverTick(level);
        }
    }

    private void serverTick(ServerLevel level) {
        long now = this.tickCount;
        if (this.getAnimation() != ANIM_NONE) {
            this.entityData.set(DATA_ANIMATION_TICKS, this.getAnimationTimeTicks() + 1);
        }
        if (this.getAnimation() == ANIM_NONE) {
            startAnimation(ANIM_INTRO);
        }
        if (now % 20 == 0) {
            this.removeAllEffects();
        }
        processScheduled(now);

        ServerPlayer target = summonerPlayer(level);
        if (phase != BossPhase.DEFEATED) {
            clearOtherPlayers(level, now);
        }
        if (phase == BossPhase.INTRO || phase == BossPhase.PHASE1 || phase == BossPhase.TRANSITION) {
            holdAnchor();
            if (target != null) {
                faceToward(target);
            }
        }
        switch (phase) {
            case INTRO -> tickIntro(now);
            case PHASE1 -> tickPhase1(level, now, target);
            case TRANSITION -> tickTransition(level, now, target);
            case PHASE2 -> tickPhase2(level, now, target);
            default -> {
            }
        }
        boolean shieldBlock = shield.tick(now, random());
        if (shieldBlock) {
            if (phase == BossPhase.PHASE1) {
                playAction("phase1_block", now);
            }
            shield.restore(now);
        }
        ShieldType shieldColor = shield.color();
        if (shieldColor != lastShieldColor) {
            lastShieldColor = shieldColor;
            // 每次换护盾给召唤者一层对应伤害类型的「之触」；灰色护盾没有对应的之触。
            if (phase == BossPhase.PHASE1 && shieldColor != ShieldType.GRAY && target != null) {
                BeingTowardDeath.grantTouchLayer(target, shieldColor.primaryKey(), BossConfig.REWARD_TICKS);
            }
        }
        // 战斗音乐循环播放，直到 Boss 死亡或玩家离开神殿（挑战结束会移除 Boss）。
        if (phase != BossPhase.DEFEATED && target != null && target.level() == level) {
            if (nextThemeTick < 0L) {
                nextThemeTick = now + Math.max(1, BossConfig.YOUMING_THEME_TICKS);
            } else if (now >= nextThemeTick) {
                YouMingTemple.playBossTheme(level);
                nextThemeTick = now + Math.max(1, BossConfig.YOUMING_THEME_TICKS);
            }
        }
        if (phase == BossPhase.TRANSITION || now % 10 == 0) {
            updateBossBarName();
        }
        syncShieldState();
        handleVoid(level);
        updateAnimation(now);
    }

    private RandomSource random() {
        return this.getRandom();
    }

    private ServerPlayer summonerPlayer(ServerLevel level) {
        return summoner == null ? null : level.getServer().getPlayerList().getPlayer(summoner);
    }

    // ---- 阶段切换 ----

    private void tickIntro(long now) {
        if (now - getAnimationStartTick() >= YouMingBossAnimations.ticks(ANIM_INTRO)) {
            beginPhase1(now);
        }
    }

    private void beginPhase1(long now) {
        setPhase(BossPhase.PHASE1);
        shield.restore(now);
        syncShieldState();
        lastShieldColor = shield.color();
        nextSlashTick = now;
        fieldCredits = 0.0D;
        phase1StartTick = now;
        nextAoeTick = -1L;
        aoeImpactTick = -1L;
        aoeZones = List.of();
        this.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
    }

    private void beginTransition(long now) {
        setPhase(BossPhase.TRANSITION);
        scheduled.clear();
        markedForKill.clear();
        aoeImpactTick = -1L;
        aoeZones = List.of();
        this.setHealth(this.getMaxHealth());
        waveIndex = 0;
        waveMobs.clear();
        transitionStage = 0;
        playAction("phase2_surge", now);
        transitionStageEnd = busyUntil;
    }

    private void beginPhase2(ServerLevel level, long now) {
        setPhase(BossPhase.PHASE2);
        scheduled.clear();
        waveMobs.clear();
        ServerPlayer target = summonerPlayer(level);
        reduction = target == null ? BossRing.Reduction.NONE : BossRing.snapshot(target.getData(BeingTowardDeath.DEATH_STATS));
        this.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.0D);
        this.teleportTo(level, YouMingTemple.CENTER_X, YouMingTemple.CENTER_Y, YouMingTemple.CENTER_Z,
                Set.of(), this.getYRot(), this.getXRot(), false);
        anchor = this.position();
        action = Action.NONE;
        nextActionTick = now + 40L;
        nextCastTick = 0L;
        busyUntil = 0L;
        this.getNavigation().stop();
    }

    private void beginDefeated() {
        setPhase(BossPhase.DEFEATED);
        scheduled.clear();
        // 击败奖励：幽冥锭由实体战利品表 beingtowarddeath:entities/youming_boss 掉落。
    }

    /** 保留 Boss 实体，直到 `death_exit` 播放完毕。 */
    @Override
    protected void tickDeath() {
        this.deathTime++;
        int animationTicks = YouMingBossAnimations.ticks(ANIM_DEATH_EXIT);
        if (this.deathTime >= animationTicks && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(Entity.RemovalReason.KILLED);
        }
    }

    /** Boss 死后在小平台原召唤祭坛/传送门位置放置回城传送门。 */
    private void placeReturnPortal(ServerLevel level) {
        YouMingTemple.placeReturnPortal(level);
    }

    // ---- 第一阶段 ----

    private void tickPhase1(ServerLevel level, long now, ServerPlayer target) {
        if (this.getHealth() <= BossConfig.PHASE1_END_HEALTH) {
            this.setHealth(BossConfig.PHASE1_END_HEALTH);
            beginTransition(now);
            return;
        }
        if (aoeImpactTick >= 0L) {
            if (now % 5 == 0) {
                BossArena.showZones(level, aoeZones);
            }
            if (now >= aoeImpactTick) {
                resolveAoe(level, now);
            }
        } else if (this.getHealth() < BossConfig.PHASE1_AOE_HEALTH && now >= busyUntil) {
            if (nextAoeTick < 0L) {
                nextAoeTick = now + phase1AoeInterval();
            } else if (now >= nextAoeTick) {
                startAoe(level, now);
            }
        }
        if (aoeImpactTick < 0L && target != null && now >= busyUntil && now >= nextSlashTick
                && distanceTo(target) <= BossConfig.PHASE1_SLASH_RANGE) {
            startPhase1Slash(level, target, now);
        }
        long elapsed = Math.max(0L, now - phase1StartTick);
        fieldCredits += fieldRatePerSecond(elapsed) / 20.0D;
        while (fieldCredits >= 1.0D) {
            BossArena.spawnFieldProjectile(level, random());
            fieldCredits -= 1.0D;
        }
    }

    /** 第一阶段场地攻击当前每秒发射数量，从起始速率线性爬升到最大速率。 */
    private double fieldRatePerSecond(long elapsedTicks) {
        double progress = BossConfig.FIELD_RAMP_TICKS <= 0 ? 1.0D
                : Math.min(1.0D, Math.max(0.0D, elapsedTicks / (double) BossConfig.FIELD_RAMP_TICKS));
        return BossConfig.FIELD_START_PER_SECOND
                + (BossConfig.FIELD_END_PER_SECOND - BossConfig.FIELD_START_PER_SECOND) * progress;
    }

    /**
     * 第一阶段大范围攻击间隔：生命值越低越频繁，从触发血量的 60 秒线性缩短到结束血量的 20 秒。
     * 返回值已经扣除前摇，使两次冲击波之间的实际间隔等于目标间隔。
     */
    private long phase1AoeInterval() {
        float high = BossConfig.PHASE1_AOE_HEALTH;
        float low = BossConfig.PHASE1_END_HEALTH;
        double progress = high - low <= 0.0F
                ? 0.0D
                : Mth.clamp((this.getHealth() - low) / (double) (high - low), 0.0D, 1.0D);
        int slow = Math.max(1, BossConfig.AOE_INTERVAL_SLOW_TICKS);
        int fast = Math.max(1, BossConfig.AOE_INTERVAL_FAST_TICKS);
        long interval = Math.round(fast + (slow - fast) * progress);
        return Math.max(20L, interval - BossConfig.AOE_WINDUP_TICKS);
    }

    private void startAoe(ServerLevel level, long now) {
        playAction("phase1_aoe", now);
        int count = BossConfig.AOE_MIN_ZONES + random().nextInt(BossConfig.AOE_MAX_ZONES - BossConfig.AOE_MIN_ZONES + 1);
        aoeZones = BossArena.pickZones(random(), count);
        aoeImpactTick = now + BossConfig.AOE_WINDUP_TICKS;
        nextAoeTick = -1L;
        BossArena.showZones(level, aoeZones);
    }

    private void resolveAoe(ServerLevel level, long now) {
        aoeImpactTick = -1L;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive()) {
                continue;
            }
            if (aoeZones.stream().anyMatch(zone -> zone.contains(player.getX(), player.getY(), player.getZ()))) {
                BossArena.rewardSafe(player);
                continue;
            }
            int hits = BossConfig.AOE_MIN_HITS + random().nextInt(BossConfig.AOE_MAX_HITS - BossConfig.AOE_MIN_HITS + 1);
            for (int i = 0; i < hits; i++) {
                float amount = BossConfig.AOE_MIN_DAMAGE
                        + random().nextInt(BossConfig.AOE_MAX_DAMAGE - BossConfig.AOE_MIN_DAMAGE + 1);
                BossArena.hurt(level, this, player, BossArena.randomColoredType(random()), amount);
            }
        }
        BossArena.shockwave(level, this.position());
        aoeZones = List.of();
        nextAoeTick = now + phase1AoeInterval();
    }

    private void startPhase1Slash(ServerLevel level, ServerPlayer target, long now) {
        playAction("phase1_slash", now);
        nextSlashTick = busyUntil + BossConfig.SLASH_COOLDOWN_TICKS;
        schedule(now + hitDelay("phase1_slash"), () -> {
            if (target.isAlive() && target.level() == level && distanceTo(target) <= BossConfig.PHASE1_SLASH_RANGE) {
                BossArena.hurt(level, this, target, BossArena.randomColoredType(random()), BossConfig.PHASE1_SLASH_DAMAGE);
                knockBack(target);
            }
        });
    }

    /** 其他玩家：抬臂攻击，球体冲击波把他们传送出幽冥神殿（不再直接击杀）。 */
    private void clearOtherPlayers(ServerLevel level, long now) {
        for (ServerPlayer player : level.players()) {
            if (player.getUUID().equals(summoner) || markedForKill.contains(player.getUUID()) || !player.isAlive()) {
                continue;
            }
            UUID uuid = player.getUUID();
            markedForKill.add(uuid);
            playAction("attack_orb", now);
            schedule(now + hitDelay("attack_orb"), () -> {
                markedForKill.remove(uuid);
                if (player.isAlive() && player.level() == level) {
                    BossArena.shockwave(level, this.position());
                    YouMingTemple.teleportOutOfTemple(player,
                            "message.beingtowarddeath.youming_temple.only_summoner");
                }
            });
            return;
        }
    }

    // ---- 过渡阶段 ----

    private void tickTransition(ServerLevel level, long now, ServerPlayer target) {
        if (transitionStage == 0) {
            if (now >= transitionStageEnd) {
                transitionStage = 1;
                summonWave(level, now);
            }
            return;
        }
        waveMobs.removeIf(uuid -> {
            Entity entity = level.getEntity(uuid);
            return entity == null || !entity.isAlive();
        });
        if (waveMobs.isEmpty()) {
            if (waveIndex >= BossConfig.SUMMON_WAVES) {
                beginPhase2(level, now);
            } else {
                summonWave(level, now);
            }
        }
    }

    /** 过渡阶段亡者：不攻击 Boss / 同伴；强制返回大平台范围。 */
    public void restrictWaveMob(Mob mob) {
        LivingEntity target = mob.getTarget();
        if (target == this || isWaveMob(target)) {
            mob.setTarget(null);
        }
        if (mob.getLastHurtByMob() == this || isWaveMob(mob.getLastHurtByMob())) {
            mob.setLastHurtByMob(null);
        }
        if (mob.getLastHurtMob() == this || isWaveMob(mob.getLastHurtMob())) {
            mob.setLastHurtMob(null);
        }
        // 过渡阶段：索敌范围覆盖整个场地，且优先锁定召唤者玩家。
        if (mob.getTarget() == null && this.level() instanceof ServerLevel level) {
            ServerPlayer player = summonerPlayer(level);
            if (player != null && player.isAlive() && mob.canAttack(player)) {
                mob.setTarget(player);
            }
        }

        double minX = YouMingTemple.PLATFORM_MIN_X + 0.5D;
        double maxX = YouMingTemple.PLATFORM_MAX_X + 0.5D;
        double minZ = YouMingTemple.PLATFORM_MIN_Z + 0.5D;
        double maxZ = YouMingTemple.PLATFORM_MAX_Z + 0.5D;
        double x = Mth.clamp(mob.getX(), minX, maxX);
        double z = Mth.clamp(mob.getZ(), minZ, maxZ);
        boolean outOfBoundsXZ = Math.abs(mob.getX() - x) > 1.0E-4D
                || Math.abs(mob.getZ() - z) > 1.0E-4D;
        if (outOfBoundsXZ) {
            // 只夹回 X/Z，保留当前高度，避免打断跳跃、击飞、上台阶与飞行怪的移动。
            mob.teleportTo(x, mob.getY(), z);
        }

        // Y 轴仅作兜底：真正掉出平台或飞得过高时才拉回，正常跳跃/击飞不再被每 tick 拍回。
        // 平台方块位于 PLATFORM_Y，站立面为 PLATFORM_Y + 1；低于该面即视为掉到平台下方，立即拉回。
        double fallFloor = YouMingTemple.PLATFORM_Y + 0.5D;
        double ceiling = YouMingTemple.PLATFORM_Y + 8.0D;
        if (mob.getY() < fallFloor) {
            mob.teleportTo(x, YouMingTemple.PLATFORM_Y + 1.0D, z);
            mob.setDeltaMovement(Vec3.ZERO);
            mob.getNavigation().stop();
        } else if (mob.getY() > ceiling) {
            mob.teleportTo(x, ceiling, z);
            mob.setDeltaMovement(Vec3.ZERO);
        }
    }

    private void summonWave(ServerLevel level, long now) {
        waveIndex++;
        ServerPlayer target = summonerPlayer(level);
        if (target == null) {
            return;
        }
        DeathStats stats = target.getData(BeingTowardDeath.DEATH_STATS);
        int count = BossConfig.WAVE_MIN_MOBS + random().nextInt(BossConfig.WAVE_MAX_MOBS - BossConfig.WAVE_MIN_MOBS + 1);
        // 每波最多生成一只 Boss 级生物；后续抽取会排除 Boss。
        boolean bossSpawned = false;
        for (int i = 0; i < count; i++) {
            EntityType<?> type = BossRing.pickMob(stats, random(), !bossSpawned);
            if (type == BeingTowardDeath.YOU_MING_BOSS.get()
                    || type == EntityType.ENDER_DRAGON) {
                continue; // 亡者军团不包含幽冥之主自身或末影龙。
            }
            Entity entity = type.create(level, EntitySpawnReason.COMMAND);
            if (!(entity instanceof Mob mob)) {
                continue;
            }
            Vec3 pos = wavePosition(target);
            // 生物只能出现在黑曜石平台上方，不得生成在平台下方。
            double spawnY = Math.max(pos.y, YouMingTemple.PLATFORM_Y + 1.0D);
            mob.snapTo(pos.x, spawnY, pos.z, random().nextFloat() * 360.0F, 0.0F);
            // 执行原版出生收尾，生成随机武器/护甲，修复召唤物不带武器的问题。
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.COMMAND, null);
            // 过渡阶段索敌范围覆盖整个场地，并优先指向玩家。
            var followRange = mob.getAttribute(Attributes.FOLLOW_RANGE);
            if (followRange != null) {
                followRange.setBaseValue(BossConfig.WAVE_FOLLOW_RANGE);
            }
            mob.setPersistenceRequired();
            mob.setGlowingTag(true);
            if (target.isAlive() && mob.canAttack(target)) {
                mob.setTarget(target);
            }
            if (level.addFreshEntity(mob)) {
                waveMobs.add(mob.getUUID());
                if (BossRing.isBossType(type)) {
                    bossSpawned = true;
                }
            } else {
                mob.discard();
            }
        }
    }

    private Vec3 wavePosition(ServerPlayer target) {
        Vec3 pos = BossArena.randomPlatformPos(random(), YouMingTemple.PLATFORM_Y + 1.0D);
        for (int attempt = 0; attempt < 20; attempt++) {
            double d = pos.distanceTo(target.position());
            if (d >= BossConfig.WAVE_MIN_DISTANCE && d <= BossConfig.WAVE_MAX_DISTANCE) {
                break;
            }
            pos = BossArena.randomPlatformPos(random(), YouMingTemple.PLATFORM_Y + 1.0D);
        }
        return pos;
    }

    // ---- 第二阶段 ----

    private void tickPhase2(ServerLevel level, long now, ServerPlayer target) {
        if (target == null) {
            return;
        }
        if (action != Action.NONE) {
            if (now >= busyUntil) {
                action = Action.NONE;
                nextActionTick = now + BossConfig.ACTION_COOLDOWN_TICKS;
            }
            return;
        }
        if (now < nextActionTick) {
            return;
        }
        if (this.getHealth() < BossConfig.PHASE2_CAST_HEALTH && now >= nextCastTick) {
            startCast(level, now);
            return;
        }
        double distance = distanceTo(target);
        if (distance <= BossConfig.SLASH_RANGE) {
            startPhase2Slash(level, target, now);
        } else if (random().nextDouble() < BossConfig.APPROACH_TELEPORT_CHANCE) {
            approachTeleport(level, target, now);
        } else if (random().nextBoolean()) {
            startMissiles(level, target, now);
        } else {
            this.getNavigation().moveTo(target, 1.0D);
            nextActionTick = now + BossConfig.ACTION_COOLDOWN_TICKS;
        }
    }

    private void startMissiles(ServerLevel level, ServerPlayer target, long now) {
        action = Action.MISSILE;
        this.getNavigation().stop();
        playAction("phase2_attack_orb", now);
        int count = BossConfig.MISSILE_MIN_COUNT + random().nextInt(BossConfig.MISSILE_MAX_COUNT - BossConfig.MISSILE_MIN_COUNT + 1);
        long first = now + hitDelay("phase2_attack_orb");
        for (int i = 0; i < count; i++) {
            schedule(first + (long) i * BossConfig.MISSILE_INTERVAL_TICKS, () -> launchMissile(level, target));
        }
        busyUntil = Math.max(busyUntil, first + (long) count * BossConfig.MISSILE_INTERVAL_TICKS);
    }

    private void launchMissile(ServerLevel level, ServerPlayer target) {
        if (!isAlive() || !target.isAlive()) {
            return;
        }
        ModProjectile projectile = new ModProjectile(BeingTowardDeath.MOD_PROJECTILE.get(),
                this.getX(), this.getEyeY(), this.getZ(), level,
                new ItemStack(BeingTowardDeath.PROJECTILE_ITEMS.get(random().nextInt(BeingTowardDeath.PROJECTILE_ITEMS.size())).get()));
        projectile.setOwner(this);
        Vec3 direction = target.getEyePosition().subtract(projectile.position()).normalize();
        projectile.shoot(direction.x, direction.y, direction.z, 1.2F, 1.0F);
        level.addFreshEntity(projectile);
    }

    private void startPhase2Slash(ServerLevel level, ServerPlayer target, long now) {
        action = Action.SLASH;
        this.getNavigation().stop();
        playAction("phase2_attack", now);
        schedule(now + hitDelay("phase2_attack"), () -> {
            if (target.isAlive() && target.level() == level && distanceTo(target) <= BossConfig.SLASH_RANGE) {
                float amount = BossConfig.PHASE2_SLASH_MIN_DAMAGE
                        + random().nextInt(BossConfig.PHASE2_SLASH_MAX_DAMAGE - BossConfig.PHASE2_SLASH_MIN_DAMAGE + 1);
                BossArena.hurt(level, this, target, BossArena.randomColoredType(random()), amount);
                knockBack(target);
            }
        });
    }

    private void startCast(ServerLevel level, long now) {
        action = Action.CAST;
        this.getNavigation().stop();
        playAction("phase2_cast_windup", now);
        nextCastTick = now + BossConfig.CAST_COOLDOWN_TICKS;
        int hits = BossConfig.CAST_MIN_HITS + random().nextInt(BossConfig.CAST_MAX_HITS - BossConfig.CAST_MIN_HITS + 1);
        long first = now + BossConfig.CAST_WINDUP_TICKS;
        for (int i = 0; i < hits; i++) {
            ResourceKey<DamageType> type = BossArena.randomDamageType(level, random());
            schedule(first + (long) i * BossConfig.CAST_HIT_INTERVAL_TICKS, () -> castHit(level, type));
        }
        busyUntil = Math.max(busyUntil, first + (long) hits * BossConfig.CAST_HIT_INTERVAL_TICKS);
    }

    private void castHit(ServerLevel level, ResourceKey<DamageType> type) {
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(BossConfig.CAST_RADIUS),
                entity -> entity != this && entity.isAlive() && entity.distanceTo(this) <= BossConfig.CAST_RADIUS);
        for (LivingEntity victim : victims) {
            BossArena.hurt(level, this, victim, type, BossConfig.CAST_DAMAGE);
        }
    }

    /** 靠近玩家：瞬移到玩家附近。 */
    private void approachTeleport(ServerLevel level, ServerPlayer target, long now) {
        double angle = random().nextDouble() * Math.PI * 2.0D;
        double x = target.getX() + Math.cos(angle) * BossConfig.APPROACH_DISTANCE;
        double z = target.getZ() + Math.sin(angle) * BossConfig.APPROACH_DISTANCE;
        teleportOnPlatform(level, x, z);
        nextActionTick = now + BossConfig.ACTION_COOLDOWN_TICKS;
    }

    /** 闪避：被攻击时有概率瞬移远离玩家。 */
    private void dodgeTeleport(ServerLevel level, ServerPlayer target) {
        double angle = random().nextDouble() * Math.PI * 2.0D;
        double distance = BossConfig.DODGE_MIN_DISTANCE
                + random().nextDouble() * (BossConfig.DODGE_MAX_DISTANCE - BossConfig.DODGE_MIN_DISTANCE);
        teleportOnPlatform(level, target.getX() + Math.cos(angle) * distance, target.getZ() + Math.sin(angle) * distance);
    }

    private void teleportOnPlatform(ServerLevel level, double x, double z) {
        double clampedX = Mth.clamp(x, YouMingTemple.PLATFORM_MIN_X + 0.5D, YouMingTemple.PLATFORM_MAX_X + 0.5D);
        double clampedZ = Mth.clamp(z, YouMingTemple.PLATFORM_MIN_Z + 0.5D, YouMingTemple.PLATFORM_MAX_Z + 0.5D);
        this.teleportTo(level, clampedX, YouMingTemple.CENTER_Y, clampedZ, Set.of(), this.getYRot(), this.getXRot(), false);
        this.getNavigation().stop();
    }

    // ---- 工具 ----

    private void knockBack(ServerPlayer target) {
        double dx = this.getX() - target.getX();
        double dz = this.getZ() - target.getZ();
        target.knockback(BossConfig.SLASH_KNOCKBACK, dx, dz);
    }

    private void faceToward(LivingEntity target) {
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        this.setYRot(yaw);
        this.setYHeadRot(yaw);
        this.setYBodyRot(yaw);
    }

    private void holdAnchor() {
        if (anchor == null) {
            anchor = this.position();
        }
        if (this.position().distanceToSqr(anchor) > 1.0E-4D) {
            this.setPos(anchor.x, anchor.y, anchor.z);
        }
        this.setDeltaMovement(Vec3.ZERO);
    }

    private void handleVoid(ServerLevel level) {
        if (this.getY() >= level.getMinY() - 10) {
            return;
        }
        if (phase == BossPhase.PHASE2) {
            this.teleportTo(level, YouMingTemple.CENTER_X, YouMingTemple.CENTER_Y, YouMingTemple.CENTER_Z,
                    Set.of(), this.getYRot(), this.getXRot(), false);
        } else if (anchor != null) {
            this.setPos(anchor.x, anchor.y, anchor.z);
        }
        this.setDeltaMovement(Vec3.ZERO);
    }

    private void updateBossBarName() {
        MutableComponent name = Component.translatable("entity.beingtowarddeath.youming_boss");
        if (phase == BossPhase.PHASE1 && shield.isActive()) {
            Component damage = Component.translatable(shield.color().translationKey()).withColor(shield.color().color());
            this.bossEvent.setName(name
                    .append(Component.literal("  "))
                    .append(Component.translatable("boss.beingtowarddeath.shield", damage, shield.layers())));
            return;
        }
        if (phase == BossPhase.TRANSITION) {
            int remaining = 0;
            if (this.level() instanceof ServerLevel level) {
                remaining = (int) waveMobs.stream().filter(uuid -> {
                    Entity entity = level.getEntity(uuid);
                    return entity != null && entity.isAlive();
                }).count();
            } else {
                remaining = waveMobs.size();
            }
            this.bossEvent.setName(name
                    .append(Component.literal("  "))
                    .append(Component.translatable("boss.beingtowarddeath.transition",
                            waveIndex, BossConfig.SUMMON_WAVES, remaining)));
            return;
        }
        this.bossEvent.setName(name);
    }

    // ---- 伤害 ----

    /**
     * 服务器端伤害判定：仅召唤者可造成伤害；不得超过 100；每 0.5 秒最多接受一次；
     * 第一阶段护盾存在时免疫并按颜色消耗层数；第二阶段按逆殁之环快照减伤。
     */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isDeadOrDying() || this.isRemoved()) {
            return false;
        }
        if (phase == BossPhase.INTRO || phase == BossPhase.TRANSITION || phase == BossPhase.DEFEATED) {
            return false;
        }
        if (!(source.getEntity() instanceof ServerPlayer attacker) || summoner == null
                || !attacker.getUUID().equals(summoner)) {
            return false;
        }
        long now = this.tickCount;
        ShieldType type = ShieldType.of(source);
        // 触之等额外伤害由一次已通过判定的原始攻击生成，不再重复占用 0.5 秒伤害闸门。
        if (now - lastAcceptedTick < BossConfig.DAMAGE_GATE_TICKS && !BeingTowardDeath.isApplyingExtra()) {
            return false;
        }
        lastAcceptedTick = now;

        // 1. 护盾判定与扣除优先；对应伤害命中即可减少一层，与是否实际扣血无关。
        if (phase == BossPhase.PHASE1 && shield.isActive()) {
            boolean matchingShield = type == shield.color() && shield.color() != ShieldType.GRAY;
            if (matchingShield) {
                shield.absorb(type, now);
                syncShieldState();
                updateBossBarName();
                return false;
            }
            // 原始攻击被护盾挡下时 LivingDamageEvent.Post 不会触发；
            // 玩家已有「之触」时，仍然结算对应的额外伤害，以便匹配护盾类型。
            if (!BeingTowardDeath.isApplyingExtra() && BeingTowardDeath.canApplyTouch(source, attacker)) {
                BeingTowardDeath.applyTouchEffects(level, attacker, this);
            }
            // 不匹配的伤害完全无效：用 actionbar 告诉玩家当前护盾需要什么伤害类型。
            if (!BeingTowardDeath.isApplyingExtra()) {
                if (shield.color() == ShieldType.GRAY) {
                    attacker.sendOverlayMessage(Component.translatable(
                            "message.beingtowarddeath.shield.gray"));
                } else {
                    attacker.sendOverlayMessage(Component.translatable(
                            "message.beingtowarddeath.shield.mismatch",
                            Component.translatable(shield.color().translationKey())));
                }
            }
            updateBossBarName();
            return false;
        }

        // 2. 护盾已处理（或无护盾），再结算伤害。
        float amount = Math.min(damage, BossConfig.DAMAGE_CAP);
        if (phase == BossPhase.PHASE2) {
            amount = reduction.apply(amount, source.getMsgId());
            if (action == Action.NONE && random().nextDouble() < BossConfig.DODGE_CHANCE) {
                dodgeTeleport(level, attacker);
            }
        }
        if (amount <= 0.0F) {
            return false;
        }
        this.invulnerableTime = 0;
        return super.hurtServer(level, source, amount);
    }

    @Override
    public void die(DamageSource damageSource) {
        Vec3 dropCenter = this.position();
        this.bossEvent.removeAllPlayers();
        if (this.level() instanceof ServerLevel serverLevel) {
            beginDefeated();
            YouMingTemple.stopBossTheme(serverLevel);
            startAnimation(ANIM_DEATH_EXIT);
            placeReturnPortal(serverLevel);
            super.die(damageSource);
            secureLootDrops(serverLevel, dropCenter);
        } else {
            startAnimation(ANIM_DEATH_EXIT);
            super.die(damageSource);
        }
    }

    /**
     * 把本次死亡刚掉落的战利品悬浮到平台中央上方，避免掉落物滚落或坠入平台外的虚空。
     * 只处理刚生成的掉落物，不会影响场景中已有的其他物品；悬浮 40 tick 后恢复重力落到平台顶面。
     */
    private void secureLootDrops(ServerLevel level, Vec3 center) {
        AABB area = new AABB(center.x - 4.0D, center.y - 4.0D, center.z - 4.0D,
                center.x + 4.0D, center.y + 4.0D, center.z + 4.0D);
        int restoreTick = level.getServer().getTickCount() + 40;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area)) {
            if (item.tickCount > 2) {
                continue;
            }
            item.setNoGravity(true);
            item.setPos(YouMingTemple.CENTER_X + (random().nextDouble() - 0.5D) * 2.0D,
                    YouMingTemple.PLATFORM_Y + 1.25D,
                    YouMingTemple.CENTER_Z + (random().nextDouble() - 0.5D) * 2.0D);
            item.setDeltaMovement(Vec3.ZERO);
            item.setPickUpDelay(10);
            ItemEntity secured = item;
            level.getServer().schedule(new net.minecraft.server.TickTask(restoreTick, () -> {
                if (!secured.isRemoved()) {
                    secured.setNoGravity(false);
                }
            }));
        }
    }

    // ---- 动画 ----

    /** 动画调度：非循环动画播完后回到待机；第二阶段移动中切换为移动动画。 */
    private void updateAnimation(long now) {
        int animation = this.getAnimation();
        int elapsed = (int) (now - this.getAnimationStartTick());
        if (phase == BossPhase.DEFEATED) {
            if (animation != ANIM_DEATH_EXIT) {
                startAnimation(ANIM_DEATH_EXIT);
            }
            return;
        }
        boolean finished = animation == ANIM_NONE
                || (!YouMingBossAnimations.get(animation).loop() && elapsed >= YouMingBossAnimations.ticks(animation));
        if (finished) {
            startAnimation(defaultAnimation());
        } else if (phase == BossPhase.PHASE2 && action == Action.NONE
                && (animation == ANIM_IDLE_PHASE2 || animation == ANIM_MOVE_PHASE2)
                && defaultAnimation() != animation) {
            startAnimation(defaultAnimation());
        }
    }

    private int defaultAnimation() {
        if (phase == BossPhase.INTRO) {
            return ANIM_INTRO;
        }
        if (phase == BossPhase.PHASE2) {
            return this.getNavigation().isInProgress() && action == Action.NONE ? ANIM_MOVE_PHASE2 : ANIM_IDLE_PHASE2;
        }
        if (phase == BossPhase.TRANSITION) {
            return ANIM_IDLE_PHASE2;
        }
        return ANIM_IDLE_PHASE1;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        this.bossEvent.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }
}
