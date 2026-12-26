package com.zhuchen.beingtowarddeath;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;

/**
 * 幽冥系列每名玩家独立的持久化状态（附件 {@code beingtowarddeath:youming}）。
 *
 * <p>保存内容：幽冥值（0–100）、幽冥壁垒能量与冷却、生死轮转冷却/减伤窗口、
 * 幽冥降临冷却与持续时间、幽影步伐冲刺计时与三格幽影到期时间、踏空冷却、
 * 四把幽冥武器的主动技能冷却。所有冷却与能量均不因穿脱装备重置；
 * {@code copyOnDeath()} 使死亡重生后保留能量与冷却，但死亡/重生时会清除临时战斗状态
 * （壁垒吸收池、降临效果、踏空滞空、幽影冲刺进度）。
 *
 * <p>同步：附件通过 {@code sync((holder, player) -> holder == player, STREAM_CODEC)} 仅同步给本人，
 * 修改后由 {@link #flushSync(ServerPlayer)} 合并发送，客户端 HUD 直接读取该附件。
 * 客户端渲染用的头盔感知目标列表也随附件同步，但不写入玩家存档。
 */
public final class YoumingData {
    /** 幽冥值（0 – {@link BossConfig#YOUMING_ENERGY_MAX}）。 */
    public double energy;
    /** 幽冥壁垒能量（0 – {@link BossConfig#YOUMING_BARRIER_MAX_ENERGY}）。 */
    public double barrierEnergy;
    /** 幽冥壁垒下次可触发的游戏时间。 */
    public long barrierCooldownUntil;
    /** 幽冥壁垒吸收窗口结束的游戏时间；0 表示未激活。 */
    public long barrierActiveUntil;
    /** 幽冥壁垒剩余可吸收伤害池。 */
    public double barrierPool;
    /** 幽冥壁垒最近一次参与战斗（造成或受到实际伤害）的游戏时间。 */
    public long barrierLastCombatTick;
    /** 生死轮转下次可触发的游戏时间。 */
    public long lifeDeathCooldownUntil;
    /** 生死轮转触发后的 50% 减伤窗口结束的游戏时间。 */
    public long lifeDeathUntil;
    /** 幽冥降临下次可施放的游戏时间。 */
    public long descentCooldownUntil;
    /** 幽冥降临效果结束的游戏时间。 */
    public long descentUntil;
    /** 幽影步伐当前连续有效冲刺计时（tick）。 */
    public int shadowSprintTicks;
    /** 三格幽影的到期时间（升序排列；0 表示空位）。 */
    public long shadowExpireA;
    public long shadowExpireB;
    public long shadowExpireC;
    /** 四把幽冥武器主动技能冷却：巨剑、长镰、战斧、长弓。 */
    public final long[] weaponCooldowns = new long[4];
    /** 踏空下次可触发的游戏时间。 */
    public long bootsHoverCooldownUntil;
    /** 爆裂重锤主动【陨爆】下次可施放的游戏时间。 */
    public long explosionHammerCooldownUntil;
    /** 爆裂核心被动【爆裂反震】下次可触发的游戏时间。 */
    public long explosionCoreRetaliateCooldownUntil;

    // ---- 不持久化的临时状态 ----
    /** 当前幽冥壁垒每秒积累窗口（游戏时间 / 20）。 */
    public transient long barrierGainSecond = -1L;
    /** 当前秒内已通过受伤积累的壁垒能量。 */
    public transient double barrierGainThisSecond;
    /** 上一 tick 是否在地面（踏空检测）。 */
    public transient boolean bootsWasOnGround = true;
    /** 踏空滞空结束的游戏时间；0 表示未滞空。 */
    public transient long bootsHoverUntil;
    /** 上一 tick 的跳跃键状态（潜行+跳跃边沿检测）。 */
    public transient boolean bootsPrevJump;
    /** 上一 tick 的潜行键状态。 */
    public transient boolean bootsPrevShift;
    /** 是否已向客户端发送过头盔洞察列表。 */
    public transient boolean senseSent;
    /** 是否有尚未同步到客户端的修改。 */
    public transient boolean dirty;
    /** 上次同步的游戏时间，避免同一 tick 重复发包。 */
    public transient long lastSyncTick = -1L;
    /** 头盔洞察目标列表（仅服务端采样并同步给本人，不写入存档）。 */
    public final transient List<SenseTarget> senseTargets = new ArrayList<>();

    /**
     * 幽冥头盔感知到的单个目标。
     *
     * @param kind 0 = 普通敌对，1 = 精英，2 = Boss
     * @param flags bit0 隐身，bit1 护盾生效，bit2 护盾恢复中
     */
    public record SenseTarget(int entityId, String name, double x, double y, double z,
                              float health, float maxHealth, int kind, int shieldLayers,
                              int shieldColor, int flags) {
        public static final int KIND_HOSTILE = 0;
        public static final int KIND_ELITE = 1;
        public static final int KIND_BOSS = 2;
        public static final int FLAG_INVISIBLE = 1;
        public static final int FLAG_SHIELD_ACTIVE = 2;
        public static final int FLAG_SHIELD_RECOVERING = 4;
    }

    public YoumingData() {
    }

    private YoumingData(double energy, double barrierEnergy, long barrierCooldownUntil,
                        long barrierActiveUntil, double barrierPool, long barrierLastCombatTick,
                        long lifeDeathCooldownUntil, long lifeDeathUntil,
                        long descentCooldownUntil, long descentUntil,
                        int shadowSprintTicks, long shadowExpireA, long shadowExpireB,
                        long shadowExpireC, List<Long> weaponCooldownsLegacy,
                        long bootsHoverCooldownUntil, long explosionHammerCooldownUntil,
                        long explosionCoreRetaliateCooldownUntil) {
        this.energy = energy;
        this.barrierEnergy = barrierEnergy;
        this.barrierCooldownUntil = barrierCooldownUntil;
        this.barrierActiveUntil = barrierActiveUntil;
        this.barrierPool = barrierPool;
        this.barrierLastCombatTick = barrierLastCombatTick;
        this.lifeDeathCooldownUntil = lifeDeathCooldownUntil;
        this.lifeDeathUntil = lifeDeathUntil;
        this.descentCooldownUntil = descentCooldownUntil;
        this.descentUntil = descentUntil;
        this.shadowSprintTicks = shadowSprintTicks;
        this.shadowExpireA = shadowExpireA;
        this.shadowExpireB = shadowExpireB;
        this.shadowExpireC = shadowExpireC;
        for (int i = 0; i < this.weaponCooldowns.length && i < weaponCooldownsLegacy.size(); i++) {
            Long value = weaponCooldownsLegacy.get(i);
            this.weaponCooldowns[i] = value == null ? 0L : value;
        }
        this.bootsHoverCooldownUntil = bootsHoverCooldownUntil;
        this.explosionHammerCooldownUntil = explosionHammerCooldownUntil;
        this.explosionCoreRetaliateCooldownUntil = explosionCoreRetaliateCooldownUntil;
    }

    private static final Codec<List<Long>> COOLDOWN_LIST_CODEC = Codec.LONG.listOf().xmap(
            list -> list, list -> list);

    /**
     * 末尾冷却/冷却列表字段组合（踏空冷却、四把武器主动冷却、爆裂重锤主动冷却、爆裂核心反震冷却）。
     * RecordCodecBuilder 单个 group 最多 16 个字段，因此把这四个字段合并为一个嵌套 MapCodec；
     * 其键仍平铺在根对象上，与旧存档中的 {@code weapon_cooldowns}、{@code boots_hover_cooldown_until}
     * 等键完全兼容，新增字段缺失时默认为 0。
     */
    private record ExtraCooldowns(List<Long> weaponCooldowns, long bootsHoverCooldownUntil,
                                  long explosionHammerCooldownUntil,
                                  long explosionCoreRetaliateCooldownUntil) {
    }

    private static final MapCodec<ExtraCooldowns> EXTRA_COOLDOWNS_CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    COOLDOWN_LIST_CODEC.optionalFieldOf("weapon_cooldowns", List.of()).forGetter(ExtraCooldowns::weaponCooldowns),
                    Codec.LONG.optionalFieldOf("boots_hover_cooldown_until", 0L)
                            .forGetter(ExtraCooldowns::bootsHoverCooldownUntil),
                    Codec.LONG.optionalFieldOf("explosion_hammer_cooldown_until", 0L)
                            .forGetter(ExtraCooldowns::explosionHammerCooldownUntil),
                    Codec.LONG.optionalFieldOf("explosion_core_retaliate_cooldown_until", 0L)
                            .forGetter(ExtraCooldowns::explosionCoreRetaliateCooldownUntil)
            ).apply(instance, ExtraCooldowns::new));

    /** 把内部 long[] 的武器主动冷却列表转为 List<Long>（codec 编码方向）。 */
    private static List<Long> weaponCooldownsList(YoumingData data) {
        List<Long> list = new ArrayList<>(data.weaponCooldowns.length);
        for (long value : data.weaponCooldowns) {
            list.add(value);
        }
        return list;
    }

    public static final MapCodec<YoumingData> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.DOUBLE.optionalFieldOf("energy", 0.0D).forGetter(d -> d.energy),
            Codec.DOUBLE.optionalFieldOf("barrier_energy", 0.0D).forGetter(d -> d.barrierEnergy),
            Codec.LONG.optionalFieldOf("barrier_cooldown_until", 0L).forGetter(d -> d.barrierCooldownUntil),
            Codec.LONG.optionalFieldOf("barrier_active_until", 0L).forGetter(d -> d.barrierActiveUntil),
            Codec.DOUBLE.optionalFieldOf("barrier_pool", 0.0D).forGetter(d -> d.barrierPool),
            Codec.LONG.optionalFieldOf("barrier_last_combat", 0L).forGetter(d -> d.barrierLastCombatTick),
            Codec.LONG.optionalFieldOf("life_death_cooldown_until", 0L).forGetter(d -> d.lifeDeathCooldownUntil),
            Codec.LONG.optionalFieldOf("life_death_until", 0L).forGetter(d -> d.lifeDeathUntil),
            Codec.LONG.optionalFieldOf("descent_cooldown_until", 0L).forGetter(d -> d.descentCooldownUntil),
            Codec.LONG.optionalFieldOf("descent_until", 0L).forGetter(d -> d.descentUntil),
            Codec.INT.optionalFieldOf("shadow_sprint_ticks", 0).forGetter(d -> d.shadowSprintTicks),
            Codec.LONG.optionalFieldOf("shadow_expire_a", 0L).forGetter(d -> d.shadowExpireA),
            Codec.LONG.optionalFieldOf("shadow_expire_b", 0L).forGetter(d -> d.shadowExpireB),
            Codec.LONG.optionalFieldOf("shadow_expire_c", 0L).forGetter(d -> d.shadowExpireC),
            EXTRA_COOLDOWNS_CODEC.forGetter(d -> new ExtraCooldowns(weaponCooldownsList(d),
                    d.bootsHoverCooldownUntil, d.explosionHammerCooldownUntil,
                    d.explosionCoreRetaliateCooldownUntil))
    ).apply(instance, YoumingData::fromCodec));

    private static YoumingData fromCodec(double energy, double barrierEnergy, long barrierCooldownUntil,
                                         long barrierActiveUntil, double barrierPool, long barrierLastCombatTick,
                                         long lifeDeathCooldownUntil, long lifeDeathUntil,
                                         long descentCooldownUntil, long descentUntil,
                                         int shadowSprintTicks, long shadowExpireA, long shadowExpireB,
                                         long shadowExpireC, ExtraCooldowns extra) {
        return new YoumingData(energy, barrierEnergy, barrierCooldownUntil, barrierActiveUntil, barrierPool,
                barrierLastCombatTick, lifeDeathCooldownUntil, lifeDeathUntil, descentCooldownUntil,
                descentUntil, shadowSprintTicks, shadowExpireA, shadowExpireB, shadowExpireC,
                extra.weaponCooldowns(), extra.bootsHoverCooldownUntil(),
                extra.explosionHammerCooldownUntil(), extra.explosionCoreRetaliateCooldownUntil());
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, YoumingData> STREAM_CODEC =
            StreamCodec.of(YoumingData::encode, YoumingData::decode);

    private static void encode(RegistryFriendlyByteBuf buf, YoumingData data) {
        buf.writeDouble(data.energy);
        buf.writeDouble(data.barrierEnergy);
        buf.writeLong(data.barrierCooldownUntil);
        buf.writeLong(data.barrierActiveUntil);
        buf.writeDouble(data.barrierPool);
        buf.writeLong(data.barrierLastCombatTick);
        buf.writeLong(data.lifeDeathCooldownUntil);
        buf.writeLong(data.lifeDeathUntil);
        buf.writeLong(data.descentCooldownUntil);
        buf.writeLong(data.descentUntil);
        buf.writeVarInt(data.shadowSprintTicks);
        buf.writeLong(data.shadowExpireA);
        buf.writeLong(data.shadowExpireB);
        buf.writeLong(data.shadowExpireC);
        for (long value : data.weaponCooldowns) {
            buf.writeLong(value);
        }
        buf.writeLong(data.bootsHoverCooldownUntil);
        buf.writeLong(data.explosionHammerCooldownUntil);
        buf.writeLong(data.explosionCoreRetaliateCooldownUntil);
        buf.writeVarInt(data.senseTargets.size());
        for (SenseTarget target : data.senseTargets) {
            buf.writeVarInt(target.entityId());
            buf.writeUtf(target.name(), 128);
            buf.writeDouble(target.x());
            buf.writeDouble(target.y());
            buf.writeDouble(target.z());
            buf.writeFloat(target.health());
            buf.writeFloat(target.maxHealth());
            buf.writeVarInt(target.kind());
            buf.writeVarInt(target.shieldLayers());
            buf.writeInt(target.shieldColor());
            buf.writeByte(target.flags());
        }
    }

    private static YoumingData decode(RegistryFriendlyByteBuf buf) {
        YoumingData data = new YoumingData();
        data.energy = buf.readDouble();
        data.barrierEnergy = buf.readDouble();
        data.barrierCooldownUntil = buf.readLong();
        data.barrierActiveUntil = buf.readLong();
        data.barrierPool = buf.readDouble();
        data.barrierLastCombatTick = buf.readLong();
        data.lifeDeathCooldownUntil = buf.readLong();
        data.lifeDeathUntil = buf.readLong();
        data.descentCooldownUntil = buf.readLong();
        data.descentUntil = buf.readLong();
        data.shadowSprintTicks = buf.readVarInt();
        data.shadowExpireA = buf.readLong();
        data.shadowExpireB = buf.readLong();
        data.shadowExpireC = buf.readLong();
        for (int i = 0; i < data.weaponCooldowns.length; i++) {
            data.weaponCooldowns[i] = buf.readLong();
        }
        data.bootsHoverCooldownUntil = buf.readLong();
        data.explosionHammerCooldownUntil = buf.readLong();
        data.explosionCoreRetaliateCooldownUntil = buf.readLong();
        int count = Math.min(64, buf.readVarInt());
        for (int i = 0; i < count; i++) {
            int entityId = buf.readVarInt();
            String name = buf.readUtf(128);
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            float health = buf.readFloat();
            float maxHealth = buf.readFloat();
            int kind = buf.readVarInt();
            int layers = buf.readVarInt();
            int color = buf.readInt();
            int flags = buf.readByte();
            data.senseTargets.add(new SenseTarget(entityId, name, x, y, z, health, maxHealth,
                    kind, layers, color, flags));
        }
        return data;
    }

    // ------------------------------------------------------------------
    // 幽冥值
    // ------------------------------------------------------------------

    public static double maxEnergy() {
        return Math.max(1.0D, BossConfig.YOUMING_ENERGY_MAX);
    }

    public double clampedEnergy() {
        return Math.clamp(this.energy, 0.0D, maxEnergy());
    }

    /** 增加幽冥值并返回实际增加量。 */
    public double addEnergy(double amount) {
        if (amount <= 0.0D) {
            return 0.0D;
        }
        double before = this.clampedEnergy();
        double after = Math.clamp(before + amount, 0.0D, maxEnergy());
        this.energy = after;
        if (after != before) {
            this.dirty = true;
        }
        return after - before;
    }

    /** 尝试消耗幽冥值；不足时返回 false 且不扣除。 */
    public boolean consumeEnergy(double cost) {
        double need = Math.max(0.0D, cost);
        double have = this.clampedEnergy();
        if (have + 1.0E-6D < need) {
            return false;
        }
        this.energy = Math.max(0.0D, have - need);
        this.dirty = true;
        return true;
    }

    // ------------------------------------------------------------------
    // 幽影步伐
    // ------------------------------------------------------------------

    private long[] shadowSlots() {
        return new long[]{this.shadowExpireA, this.shadowExpireB, this.shadowExpireC};
    }

    private void setShadowSlots(long a, long b, long c) {
        this.shadowExpireA = a;
        this.shadowExpireB = b;
        this.shadowExpireC = c;
    }

    /** 清理过期层数并返回当前有效层数。 */
    public int shadowStacks(long now) {
        long[] slots = shadowSlots();
        boolean changed = false;
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] != 0L && slots[i] <= now) {
                slots[i] = 0L;
                changed = true;
            }
        }
        if (changed) {
            // 压缩到前排
            long[] compact = new long[3];
            int index = 0;
            for (long slot : slots) {
                if (slot > now) {
                    compact[index++] = slot;
                }
            }
            setShadowSlots(compact[0], compact[1], compact[2]);
            this.dirty = true;
            slots = compact;
        }
        int count = 0;
        for (long slot : slots) {
            if (slot > now) {
                count++;
            }
        }
        return count;
    }

    /** 增加一层幽影（最多 max 层，按到期时间升序保存）。 */
    public boolean addShadowStack(long now, long durationTicks, int maxStacks) {
        int max = Math.max(1, maxStacks);
        int current = this.shadowStacks(now);
        if (current >= max) {
            return false;
        }
        long expiry = now + Math.max(1L, durationTicks);
        long[] slots = shadowSlots();
        // 当前有效层已压缩在前 current 位
        if (max == 1) {
            setShadowSlots(expiry, 0L, 0L);
        } else if (max == 2) {
            if (current == 0) {
                setShadowSlots(expiry, 0L, 0L);
            } else {
                setShadowSlots(Math.min(slots[0], expiry), Math.max(slots[0], expiry), 0L);
            }
        } else {
            if (current == 0) {
                setShadowSlots(expiry, 0L, 0L);
            } else if (current == 1) {
                setShadowSlots(Math.min(slots[0], expiry), Math.max(slots[0], expiry), 0L);
            } else {
                long[] list = new long[]{slots[0], slots[1], expiry};
                java.util.Arrays.sort(list);
                setShadowSlots(list[0], list[1], list[2]);
            }
        }
        this.dirty = true;
        return true;
    }

    /** 消耗最早到期的一层幽影；没有层数时返回 false。 */
    public boolean consumeShadowStack(long now) {
        int current = this.shadowStacks(now);
        if (current <= 0) {
            return false;
        }
        long[] slots = shadowSlots();
        if (current == 1) {
            setShadowSlots(0L, 0L, 0L);
        } else if (current == 2) {
            setShadowSlots(slots[1], 0L, 0L);
        } else {
            setShadowSlots(slots[1], slots[2], 0L);
        }
        this.dirty = true;
        return true;
    }

    public void clearShadowStacks() {
        if (this.shadowExpireA != 0L || this.shadowExpireB != 0L || this.shadowExpireC != 0L) {
            this.shadowExpireA = 0L;
            this.shadowExpireB = 0L;
            this.shadowExpireC = 0L;
            this.dirty = true;
        }
    }

    // ------------------------------------------------------------------
    // 生命周期清理
    // ------------------------------------------------------------------

    /** 死亡时清除临时战斗状态，保留幽冥值、壁垒能量与全部冷却。 */
    public void clearAfterDeath() {
        this.barrierActiveUntil = 0L;
        this.barrierPool = 0.0D;
        this.lifeDeathUntil = 0L;
        this.descentUntil = 0L;
        this.shadowSprintTicks = 0;
        this.shadowExpireA = 0L;
        this.shadowExpireB = 0L;
        this.shadowExpireC = 0L;
        this.bootsHoverUntil = 0L;
        this.bootsPrevJump = false;
        this.bootsPrevShift = false;
        this.barrierGainSecond = -1L;
        this.barrierGainThisSecond = 0.0D;
        this.senseSent = false;
        if (!this.senseTargets.isEmpty()) {
            this.senseTargets.clear();
        }
        this.dirty = true;
    }

    /** 清理头盔感知目标列表（卸下头盔、切换维度或登出时）。 */
    public void clearSense() {
        if (!this.senseTargets.isEmpty()) {
            this.senseTargets.clear();
        }
        this.senseSent = false;
        this.dirty = true;
    }

    /** 登出时清除仅本会话有效的临时状态。 */
    public void clearAfterLogout() {
        this.bootsHoverUntil = 0L;
        this.bootsPrevJump = false;
        this.bootsPrevShift = false;
        this.senseSent = false;
        if (!this.senseTargets.isEmpty()) {
            this.senseTargets.clear();
        }
    }

    // ------------------------------------------------------------------
    // 同步
    // ------------------------------------------------------------------

    /** 把本 tick 内的修改合并同步给玩家本人（每 tick 至多一次）。 */
    public void flushSync(ServerPlayer player) {
        if (!this.dirty) {
            return;
        }
        long now = player.level().getGameTime();
        if (now == this.lastSyncTick) {
            return;
        }
        this.lastSyncTick = now;
        this.dirty = false;
        player.syncData(BeingTowardDeath.YOUMING);
    }

    /** 立即同步（用于登录/重生后首次刷新）。 */
    public void forceSync(ServerPlayer player) {
        this.dirty = true;
        this.lastSyncTick = -1L;
        this.flushSync(player);
    }
}
