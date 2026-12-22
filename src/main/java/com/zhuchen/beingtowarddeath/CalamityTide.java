package com.zhuchen.beingtowarddeath;

import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.monster.illager.Evoker;
import net.minecraft.world.entity.monster.illager.Illusioner;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.monster.illager.Vindicator;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jspecify.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 灾厄狂潮：佩戴红玫瑰且鲜血值为 1000 的玩家在村庄中触发袭击时，将原版袭击替换为十波强化袭击。
 *
 * <p>该管理器自行生成波次、处理队长 / 精英 / 光环、编入周围敌对生物、冻结时间到午夜、
 * 第三阶段的特殊兵种与自然刷怪强化，以及第十波「灾厄统领」和胜利奖励。
 */
public final class CalamityTide {
    private static final Map<ResourceKey<Level>, CalamityTide> ACTIVE = new HashMap<>();

    private static final String TEAM_NAME = "btd_tide";
    private static final long MIDNIGHT = 18000L;
    private static final long DAY_TICKS = 24000L;
    private static final int MAX_COUNT_PER_TYPE = 24;
    private static final int MAX_DRAFTED = 40;
    private static final double VILLAGE_BOUND_RADIUS = 64.0D;
    private static final double VILLAGE_RADIUS = 96.0D;
    /** 袭击成员主动索敌：玩家最远距离。 */
    private static final double PLAYER_AGGRO_RADIUS = 64.0D;
    /** 袭击成员主动索敌：村民 / 铁傀儡最远距离（优先于玩家）。 */
    private static final double VILLAGE_AGGRO_RADIUS = 48.0D;
    /** 袭击成员的跟随范围加成，避免原版 AI 因视野过短而丢失目标。 */
    private static final double FOLLOW_RANGE_BONUS = 32.0D;
    private static final int VILLAGE_GATHER_REFRESH_TICKS = 100;

    // 实体持久化标签
    private static final String TAG_MEMBER = "btd_tide";
    private static final String TAG_CAPTAIN = "btd_tide_captain";
    private static final String TAG_FIREWORK = "btd_tide_firework";
    private static final String TAG_RAVAGER = "btd_tide_ravager";
    private static final String TAG_WITCH_FAST = "btd_tide_witch_fast";
    private static final String TAG_EVOKER_STRONG = "btd_tide_evoker_strong";
    private static final String TAG_ILLUSIONER_FAST = "btd_tide_illusioner_fast";
    private static final String TAG_WARLORD = "btd_tide_warlord";
    private static final String TAG_SPIDER = "btd_tide_spider";
    private static final String TAG_CREEPER = "btd_tide_creeper";
    private static final String TAG_ELITE = "btd_tide_elite";
    // 计时标签
    private static final String TAG_FIREWORK_NEXT = "btd_tide_fw_next";
    private static final String TAG_CHARGE_NEXT = "btd_tide_charge_next";
    private static final String TAG_CHARGE_UNTIL = "btd_tide_charge_until";
    private static final String TAG_WITCH_NEXT = "btd_tide_witch_next";
    private static final String TAG_EVOKER_NEXT = "btd_tide_evoker_next";
    private static final String TAG_ILLUSIONER_NEXT = "btd_tide_illu_next";
    private static final String TAG_WEB_NEXT = "btd_tide_web_next";
    private static final String TAG_RETARGET_NEXT = "btd_tide_retarget_next";
    private static final String TAG_WARLORD_NEXT = "btd_tide_warlord_next";
    // 玩家持久化标签
    private static final String FREE_TRADE_KEY = "btd_free_trade";
    private static final String FREE_X_KEY = "btd_free_trade_x";
    private static final String FREE_Y_KEY = "btd_free_trade_y";
    private static final String FREE_Z_KEY = "btd_free_trade_z";
    private static final String FREE_DIM_KEY = "btd_free_trade_dim";
    // 掉落旗帜物品标签
    private static final String BANNER_ITEM_KEY = "btd_tide_banner";

    private static final Identifier MOD_HEALTH = id("tide_health");
    private static final Identifier MOD_DAMAGE = id("tide_damage");
    private static final Identifier MOD_CAPTAIN_HEALTH = id("tide_captain_health");
    private static final Identifier MOD_CAPTAIN_SPEED = id("tide_captain_speed");
    private static final Identifier MOD_AURA_SPEED = id("tide_aura_speed");
    private static final Identifier MOD_AURA_ARMOR = id("tide_aura_armor");
    private static final Identifier MOD_AURA_DAMAGE = id("tide_aura_damage");
    private static final Identifier MOD_ELITE_HEALTH = id("tide_elite_health");
    private static final Identifier MOD_ELITE_DAMAGE = id("tide_elite_damage");
    private static final Identifier MOD_FOLLOW_RANGE = id("tide_follow_range");

    private final ServerLevel level;
    private final BlockPos center;
    private final UUID summoner;
    private final ServerBossEvent bar;
    private final Set<UUID> waveMembers = new LinkedHashSet<>();
    private final Set<UUID> extras = new LinkedHashSet<>();
    private final Set<UUID> drafted = new LinkedHashSet<>();

    private int wave;
    private int initialVillagers = -1;
    private int waveCooldown = -1;
    private int ticks;
    private int waveTotal;
    private int noPlayerTicks;
    private boolean emergency;
    private int villagerDeaths;
    private boolean finished;
    private boolean clockFrozen;
    private long lastAmbientSpawn;
    private long lastDraftScan;
    private long lastAuraTick;
    private long lastGatherScan = Long.MIN_VALUE;
    private Vec3 gatheringPoint;

    private CalamityTide(ServerLevel level, BlockPos center, UUID summoner) {
        this.level = level;
        this.center = center;
        this.summoner = summoner;
        this.bar = new ServerBossEvent(
                UUID.randomUUID(),
                Component.translatable("event.beingtowarddeath.calamity_tide"),
                BossEvent.BossBarColor.RED,
                BossEvent.BossBarOverlay.NOTCHED_10);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, path);
    }

    // ------------------------------------------------------------------
    // 事件入口
    // ------------------------------------------------------------------

    public static void onLevelTick(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) {
            return;
        }
        CalamityTide tide = ACTIVE.get(level.dimension());
        if (tide != null) {
            tide.tick();
            return;
        }
        if (level.getGameTime() % 20L != 0L) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            if (!player.hasEffect(MobEffects.RAID_OMEN)) {
                continue;
            }
            ItemStack rose = findRedRose(player);
            if (rose.isEmpty() || !RedRoseItem.canSummonTide(rose)) {
                continue;
            }
            if (!level.isVillage(player.blockPosition())) {
                continue;
            }
            startTide(level, player);
            break;
        }
    }

    public static void onServerStarted(MinecraftServer server) {
        // 兜底：若上次服务器在灾厄狂潮中途异常关闭，主世界时钟可能仍处于暂停状态。
        unwrapOverworldClock(server, false);
    }

    public static void onServerStopping() {
        for (CalamityTide tide : new ArrayList<>(ACTIVE.values())) {
            tide.cleanupClock();
            tide.bar.removeAllPlayers();
        }
        ACTIVE.clear();
    }

    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) {
            return;
        }
        if (!(mob.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        CalamityTide tide = ACTIVE.get(serverLevel.dimension());
        if (tide == null) {
            return;
        }
        tide.tickSpecialMob(mob);
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity().level() instanceof ServerLevel serverLevel)) {
            return;
        }
        CalamityTide tide = ACTIVE.get(serverLevel.dimension());
        LivingEntity entity = event.getEntity();
        CompoundTag data = entity.getPersistentData();

        if (tide != null) {
            tide.handleDeath(entity, event.getSource());
        }

        if (data.getBooleanOr(TAG_CREEPER, false)) {
            Holder<MobEffect>[] effects = new Holder[] {MobEffects.WEAKNESS, MobEffects.SLOWNESS, MobEffects.POISON,
                    MobEffects.MINING_FATIGUE, MobEffects.WITHER};
            Holder<MobEffect> chosen = effects[serverLevel.getRandom().nextInt(effects.length)];
            MobEffectInstance instance = new MobEffectInstance(chosen, 100, 0);
            for (ServerPlayer player : serverLevel.getEntitiesOfClass(ServerPlayer.class,
                    entity.getBoundingBox().inflate(6.0D), p -> p.isAlive() && !p.isSpectator())) {
                player.addEffect(instance);
            }
        }
    }

    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        Player player = event.getPlayer();
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack stack = event.getItemEntity().getItem();
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.copyTag().getBooleanOr(BANNER_ITEM_KEY, false)) {
            return;
        }
        // 玩家拾取不祥旗帜：5 秒虚弱 + 失明。
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
        // 去掉内部标记，之后它只是一面普通的不祥旗帜。
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(BANNER_ITEM_KEY));
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendOverlayMessage(Component.translatable("message.beingtowarddeath.tide_banner_curse")
                    .withStyle(ChatFormatting.DARK_RED));
        }
    }

    public static void onTrade(TradeWithVillagerEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) {
            return;
        }
        if (!(event.getAbstractVillager() instanceof net.minecraft.world.entity.npc.villager.Villager)) {
            return;
        }
        if (!isFreeTradeActive(player, event.getAbstractVillager())) {
            return;
        }
        settleDiscountedTrade(player, event.getMerchantOffer());
    }

    /**
     * 胜利后的优惠交易：普通交易只保留 1 件主代价（其余全部退回）；
     * 附魔书、附魔武器/装备等附魔商品不收绿宝石，其它代价最多保留 1 件。
     */
    private static void settleDiscountedTrade(ServerPlayer player, MerchantOffer offer) {
        boolean enchantedGoods = isEnchantedTradeResult(offer.getResult());
        boolean kept = false;
        kept = refundDiscountedCost(player, offer.getCostA(), kept, enchantedGoods);
        refundDiscountedCost(player, offer.getCostB(), kept, enchantedGoods);
    }

    private static boolean isEnchantedTradeResult(ItemStack result) {
        if (result == null || result.isEmpty()) {
            return false;
        }
        return result.is(Items.ENCHANTED_BOOK) || EnchantmentHelper.hasAnyEnchantments(result);
    }

    private static boolean refundDiscountedCost(ServerPlayer player, ItemStack cost, boolean alreadyKept, boolean freeEmeralds) {
        if (cost == null || cost.isEmpty()) {
            return alreadyKept;
        }
        if (freeEmeralds && cost.is(Items.EMERALD)) {
            refundItem(player, cost.copy());
            return alreadyKept;
        }
        int keep = alreadyKept ? 0 : 1;
        int refundCount = cost.getCount() - keep;
        if (refundCount > 0) {
            refundItem(player, cost.copyWithCount(refundCount));
        }
        return alreadyKept || keep > 0;
    }

    private static void refundItem(ServerPlayer player, ItemStack refund) {
        if (refund.isEmpty()) {
            return;
        }
        if (!player.getInventory().add(refund)) {
            player.drop(refund, false);
        }
    }

    private static boolean isFreeTradeActive(ServerPlayer player, AbstractVillager villager) {
        CompoundTag data = player.getPersistentData();
        if (!data.getBooleanOr(FREE_TRADE_KEY, false)) {
            return false;
        }
        String dim = data.getStringOr(FREE_DIM_KEY, "");
        if (!dim.isEmpty() && !dim.equals(player.level().dimension().identifier().toString())) {
            return false;
        }
        double x = data.getDoubleOr(FREE_X_KEY, Double.NaN);
        double y = data.getDoubleOr(FREE_Y_KEY, Double.NaN);
        double z = data.getDoubleOr(FREE_Z_KEY, Double.NaN);
        if (Double.isNaN(x) || Double.isNaN(y) || Double.isNaN(z)) {
            return true;
        }
        double radius = Math.max(1.0D, BossConfig.TIDE_FREE_TRADE_RADIUS);
        return villager.distanceToSqr(x, y, z) <= radius * radius;
    }

    private static ItemStack findRedRose(Player player) {
        ItemStack stack = RedRoseItem.findWorn(player);
        // 染血之花是转化后的形态，不再重复触发灾厄狂潮。
        return stack.getItem() instanceof BloodFlowerItem ? ItemStack.EMPTY : stack;
    }

    // ------------------------------------------------------------------
    // 开始与时钟控制
    // ------------------------------------------------------------------

    private static void startTide(ServerLevel level, ServerPlayer summoner) {
        BlockPos origin = summoner.blockPosition();
        BlockPos center = findVillageCenter(level, origin);
        CalamityTide tide = new CalamityTide(level, center, summoner.getUUID());
        ACTIVE.put(level.dimension(), tide);
        summoner.removeEffect(MobEffects.RAID_OMEN);

        // 强制午夜并冻结时间流逝。
        Holder.Reference<WorldClock> clock = overworldClock(level);
        if (clock != null) {
            long now = level.getServer().clockManager().getTotalTicks(clock);
            long midnight = now - Math.floorMod(now, DAY_TICKS) + MIDNIGHT;
            level.getServer().clockManager().setTotalTicks(clock, midnight);
            level.getServer().clockManager().setPaused(clock, true);
            tide.clockFrozen = true;
        }

        summoner.sendOverlayMessage(Component.translatable("message.beingtowarddeath.tide_start")
                .withStyle(ChatFormatting.DARK_RED));
        level.playSound(null, center, SoundEvents.RAID_HORN.value(), SoundSource.NEUTRAL, 6.0F, 0.8F);

        tide.begin();
    }

    private static BlockPos findVillageCenter(ServerLevel level, BlockPos origin) {
        List<PoiRecord> pois = level.getPoiManager()
                .getInRange(holder -> holder.is(PoiTypeTags.VILLAGE), origin, 64, PoiManager.Occupancy.IS_OCCUPIED)
                .toList();
        if (pois.isEmpty()) {
            return origin;
        }
        double x = 0.0D;
        double y = 0.0D;
        double z = 0.0D;
        for (PoiRecord record : pois) {
            BlockPos pos = record.getPos();
            x += pos.getX();
            y += pos.getY();
            z += pos.getZ();
        }
        return BlockPos.containing(x / pois.size(), y / pois.size(), z / pois.size());
    }

    private static Holder.Reference<WorldClock> overworldClock(ServerLevel level) {
        HolderLookup.RegistryLookup<WorldClock> clocks =
                level.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK);
        return clocks.get(WorldClocks.OVERWORLD).orElse(null);
    }

    private static void unwrapOverworldClock(MinecraftServer server, boolean paused) {
        HolderLookup.RegistryLookup<WorldClock> clocks =
                server.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK);
        clocks.get(WorldClocks.OVERWORLD).ifPresent(clock -> server.clockManager().setPaused(clock, paused));
    }

    private void cleanupClock() {
        if (!clockFrozen) {
            return;
        }
        clockFrozen = false;
        MinecraftServer server = level.getServer();
        if (server != null) {
            unwrapOverworldClock(server, false);
        }
    }

    private void begin() {
        Scoreboard scoreboard = level.getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam(TEAM_NAME);
        if (team == null) {
            team = scoreboard.addPlayerTeam(TEAM_NAME);
        }
        team.setAllowFriendlyFire(false);

        for (ServerPlayer player : participants()) {
            bar.addPlayer(player);
        }
        bar.setVisible(true);
        initialVillagers = countVillageVillagers();
        wave = 0;
        spawnWave();
    }

    // ------------------------------------------------------------------
    // 主循环
    // ------------------------------------------------------------------

    private void tick() {
        if (finished) {
            return;
        }
        ticks++;
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            finish(false);
            return;
        }
        if (ticks >= Math.max(1, BossConfig.TIDE_TIMEOUT_TICKS)) {
            fail("message.beingtowarddeath.tide_defeat_timeout");
            return;
        }
        List<ServerPlayer> players = participants();
        boolean hasParticipants = !players.isEmpty();
        if (!hasParticipants) {
            noPlayerTicks++;
            if (noPlayerTicks >= Math.max(20, BossConfig.TIDE_LOSS_TIMEOUT_TICKS)) {
                finish(false);
                return;
            }
        } else {
            noPlayerTicks = 0;
        }
        if (ticks % 20 == 0) {
            syncBossBarPlayers(players);
            suppressNormalRaids(players);
        }

        long gameTime = level.getGameTime();
        boolean canAdvanceWaves = hasParticipants && level.hasChunkAt(center);
        if (canAdvanceWaves && ticks % 20 == 0 && initialVillagers > 0
                && countVillageVillagers() == 0) {
            fail("message.beingtowarddeath.tide_defeat_villagers");
            return;
        }
        if (canAdvanceWaves && gameTime >= lastDraftScan + Math.max(1, BossConfig.TIDE_DRAFT_INTERVAL_TICKS)) {
            lastDraftScan = gameTime;
            draftHostiles();
            retargetDrafted();
            pickupBanners();
        }
        if (gameTime >= lastAuraTick + 20L) {
            lastAuraTick = gameTime;
            applyCaptainAura();
            retargetTideMobs();
            steerTideMembers(gameTime);
        }
        tickAmbientSpawns(gameTime);

        // 波次推进：没有参与玩家时暂停，避免区块卸载/玩家离开导致误判清波并跳波。
        if (ticks % 5 == 0) {
            updateBossBar();
        }
        if (canAdvanceWaves && ticks % 10 == 0) {
            if (aliveCounted() == 0) {
                if (wave >= Math.max(1, BossConfig.TIDE_MAX_WAVES)) {
                    finish(true);
                    return;
                }
                if (waveCooldown < 0) {
                    waveCooldown = Math.max(1, emergency
                            ? BossConfig.TIDE_EMERGENCY_WAVE_DELAY_TICKS
                            : BossConfig.TIDE_WAVE_DELAY_TICKS);
                    announceWaveCleared();
                }
            }
        }
        if (canAdvanceWaves && waveCooldown > 0) {
            waveCooldown--;
            if (waveCooldown == 0) {
                waveCooldown = -1;
                spawnWave();
            }
        }
    }

    private int maxWaves() {
        return Math.max(1, BossConfig.TIDE_MAX_WAVES);
    }

    private List<ServerPlayer> participants() {
        return level.getPlayers(player -> player.isAlive()
                && !player.isSpectator()
                && player.distanceToSqr(center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D) <= VILLAGE_RADIUS * VILLAGE_RADIUS);
    }

    private void syncBossBarPlayers(List<ServerPlayer> players) {
        Set<ServerPlayer> current = new HashSet<>(bar.getPlayers());
        for (ServerPlayer player : players) {
            if (!current.contains(player)) {
                bar.addPlayer(player);
            }
        }
        for (ServerPlayer player : current) {
            if (!players.contains(player)) {
                bar.removePlayer(player);
            }
        }
    }

    /**
     * 灾厄狂潮期间，村庄范围内的普通袭击不再触发：清除玩家的「袭击之兆」落点，
     * 使 Raid Omen 到期时不会创建原版袭击（狂潮本身已占据该区域）。
     */
    private void suppressNormalRaids(List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            if (player.isSpectator()) {
                continue;
            }
            if (player.getRaidOmenPosition() != null) {
                player.clearRaidOmenPosition();
            }
        }
    }

    private void updateBossBar() {
        float progress = waveTotal <= 0 ? 0.0F : Mth.clamp((float) aliveCounted() / (float) waveTotal, 0.0F, 1.0F);
        bar.setProgress(progress);
        bar.setName(Component.translatable("event.beingtowarddeath.calamity_tide.wave", wave, maxWaves()));
    }

    private void announceWaveCleared() {
        for (ServerPlayer player : participants()) {
            player.sendOverlayMessage(Component.translatable("message.beingtowarddeath.tide_wave_cleared",
                    wave, maxWaves()).withStyle(ChatFormatting.GOLD));
        }
    }

    private int aliveCounted() {
        int alive = 0;
        for (UUID id : waveMembers) {
            Entity entity = level.getEntity(id);
            if (entity != null && entity.isAlive()) {
                alive++;
            }
        }
        return alive;
    }

    private int aliveAll() {
        int alive = aliveCounted();
        for (UUID id : extras) {
            Entity entity = level.getEntity(id);
            if (entity != null && entity.isAlive()) {
                alive++;
            }
        }
        return alive;
    }

    private void fail(String messageKey) {
        for (ServerPlayer player : participants()) {
            player.sendOverlayMessage(Component.translatable(messageKey).withStyle(ChatFormatting.DARK_RED));
        }
        finish(false);
    }

    private int countVillageVillagers() {
        return level.getEntitiesOfClass(Villager.class,
                new AABB(center).inflate(VILLAGE_RADIUS, 40.0D, VILLAGE_RADIUS), LivingEntity::isAlive).size();
    }

    private void finish(boolean victory) {
        if (finished) {
            return;
        }
        finished = true;
        ACTIVE.remove(level.dimension());
        cleanupClock();
        bar.setVisible(false);
        bar.removeAllPlayers();

        Scoreboard scoreboard = level.getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam(TEAM_NAME);
        if (team != null) {
            for (String name : new ArrayList<>(team.getPlayers())) {
                scoreboard.removePlayerFromTeam(name, team);
            }
            scoreboard.removePlayerTeam(team);
        }
        if (victory) {
            rewardParticipants();
        }
        waveMembers.clear();
        extras.clear();
        drafted.clear();
    }

    private void rewardParticipants() {
        List<ServerPlayer> players = participants();
        for (ServerPlayer player : players) {
            // 无时限村庄英雄 V（amplifier 4）。
            player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, -1, 4, false, false, true));
            CompoundTag data = player.getPersistentData();
            data.putBoolean(FREE_TRADE_KEY, true);
            data.putDouble(FREE_X_KEY, center.getX() + 0.5D);
            data.putDouble(FREE_Y_KEY, center.getY() + 0.5D);
            data.putDouble(FREE_Z_KEY, center.getZ() + 0.5D);
            data.putString(FREE_DIM_KEY, level.dimension().identifier().toString());
            player.sendOverlayMessage(Component.translatable("message.beingtowarddeath.tide_victory")
                    .withStyle(ChatFormatting.GOLD));
            player.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.0F);
            // 佩戴击杀数达到 1000 且已可召唤灾厄狂潮的红玫瑰：胜利后转化为染血之花。
            boolean converted = FlowerAbilities.replaceCharm(player,
                    stack -> stack.is(BeingTowardDeath.RED_ROSE.get())
                            && !(stack.getItem() instanceof BloodFlowerItem)
                            && RedRoseItem.getKills(stack) >= RedRoseItem.tideKillsRequired(),
                    stack -> {
                        ItemStack flower = stack.transmuteCopy(BeingTowardDeath.BLOOD_FLOWER.get());
                        RedRoseItem.setBlood(flower, BossConfig.BLOOD_FLOWER_INITIAL_BLOOD);
                        RedRoseItem.setLastDecay(flower, player.level().getGameTime());
                        return flower;
                    });
            if (converted) {
                RedRoseItem.updateWornAttributes(player);
                player.sendOverlayMessage(Component.translatable(
                        "message.beingtowarddeath.blood_flower_awakened").withStyle(ChatFormatting.RED));
                player.playSound(SoundEvents.WITHER_SPAWN, 0.8F, 1.2F);
            }
        }
    }

    // ------------------------------------------------------------------
    // 波次编成
    // ------------------------------------------------------------------

    private void spawnWave() {
        wave++;
        if (wave > maxWaves()) {
            finish(true);
            return;
        }
        waveMembers.clear();
        pruneDrafted();
        drafted.clear();
        waveTotal = 0;

        int playerCount = Math.max(1, participants().size());
        double playerScale = 1.0D + BossConfig.TIDE_PLAYER_COUNT_BONUS * (playerCount - 1);
        double countScale = BossConfig.TIDE_BASE_COUNT_MULTIPLIER * playerScale;
        WaveContext ctx = new WaveContext(wave, countScale, playerCount >= 4 ? 4 : playerCount);
        boolean phase2 = wave >= 4;
        boolean phase3 = wave >= 7;
        boolean finalWave = wave >= maxWaves();

        switch (wave) {
            case 1 -> {
                spawnPillagers(ctx, 4, false, false);
                spawnVindicators(ctx, 2, false, false);
            }
            case 2 -> {
                spawnPillagers(ctx, 4, false, false);
                spawnVindicators(ctx, 2, false, false);
                spawnCaptains(ctx, 1);
            }
            case 3 -> {
                spawnPillagers(ctx, 4, false, false);
                spawnVindicators(ctx, 3, false, false);
                spawnRavagers(ctx, 1, false);
                spawnCaptains(ctx, 1);
            }
            case 4 -> {
                spawnPillagers(ctx, 4, phase2, phase3);
                spawnVindicators(ctx, 3, phase2, phase3);
                spawnCasters(ctx, 1, 1, 1, false);
                spawnCaptains(ctx, 1);
            }
            case 5 -> {
                spawnPillagers(ctx, 4, true, false);
                spawnVindicators(ctx, 4, true, false);
                spawnCasters(ctx, 1, 2, 1, false);
                spawnRavagers(ctx, 1, false);
                spawnCaptains(ctx, 1);
            }
            case 6 -> {
                spawnPillagers(ctx, 5, true, false);
                spawnVindicators(ctx, 4, true, false);
                spawnCasters(ctx, 2, 2, 2, false);
                spawnRavagers(ctx, 1, false);
                spawnCaptains(ctx, 1);
            }
            case 7 -> {
                spawnPillagers(ctx, 5, true, true);
                spawnVindicators(ctx, 4, true, true);
                spawnCasters(ctx, 2, 2, 2, true);
                spawnRavagers(ctx, 1, true);
                spawnRavagerRiders(ctx, 2);
                spawnFireworkRiders(ctx, 2);
                spawnCaptains(ctx, 1);
            }
            case 8 -> {
                spawnPillagers(ctx, 6, true, true);
                spawnVindicators(ctx, 5, true, true);
                spawnCasters(ctx, 2, 2, 2, true);
                spawnRavagers(ctx, 1, true);
                spawnRavagerRiders(ctx, 2);
                spawnFireworkRiders(ctx, 3);
                spawnCaptains(ctx, 2);
            }
            case 9 -> {
                spawnPillagers(ctx, 6, true, true);
                spawnVindicators(ctx, 5, true, true);
                spawnCasters(ctx, 3, 3, 3, true);
                spawnRavagers(ctx, 1, true);
                spawnRavagerRiders(ctx, 3);
                spawnFireworkRiders(ctx, 4);
                spawnCaptains(ctx, 2);
            }
            default -> {
                spawnPillagers(ctx, 6, true, true);
                spawnVindicators(ctx, 6, true, true);
                spawnCasters(ctx, 3, 3, 3, true);
                spawnRavagers(ctx, 2, true);
                spawnRavagerRiders(ctx, 3);
                spawnFireworkRiders(ctx, 4);
                spawnCaptains(ctx, 2);
                spawnWarlord(ctx);
            }
        }
        if (finalWave) {
            // 最终阶段保留所有强化；额外再补一轮精英覆盖由 spawn 内部处理。
            for (ServerPlayer player : participants()) {
                player.sendOverlayMessage(Component.translatable("message.beingtowarddeath.tide_final_wave")
                        .withStyle(ChatFormatting.DARK_RED));
            }
        }
        waveTotal = Math.max(1, aliveCounted());
        updateBossBar();
        level.playSound(null, center, SoundEvents.RAID_HORN.value(), SoundSource.NEUTRAL, 4.0F, 1.0F);
    }

    private int scaledCount(WaveContext ctx, int base) {
        return Math.min(MAX_COUNT_PER_TYPE, Math.max(1, (int) Math.round(base * ctx.countScale)));
    }

    private record WaveContext(int wave, double countScale, int players) {
    }

    private void spawnPillagers(WaveContext ctx, int base, boolean enchant, boolean phase3) {
        int count = scaledCount(ctx, base);
        for (int i = 0; i < count; i++) {
            Pillager pillager = spawnAt(EntityType.PILLAGER, findSpawnPos(24, 36));
            if (pillager == null) {
                continue;
            }
            finalizeMob(pillager);
            boolean firework = phase3 && level.getRandom().nextDouble() < 0.35D;
            givePillager(pillager, enchant || phase3, firework);
            registerWaveMob(pillager, ctx, firework, false);
            if (firework) {
                pillager.getPersistentData().putBoolean(TAG_FIREWORK, true);
            }
        }
    }

    private void spawnVindicators(WaveContext ctx, int base, boolean enchant, boolean phase3) {
        int count = scaledCount(ctx, base);
        for (int i = 0; i < count; i++) {
            Vindicator vindicator = spawnAt(EntityType.VINDICATOR, findSpawnPos(24, 36));
            if (vindicator == null) {
                continue;
            }
            finalizeMob(vindicator);
            boolean diamond = phase3 && level.getRandom().nextDouble() < 0.65D;
            giveVindicator(vindicator, enchant || phase3, diamond);
            registerWaveMob(vindicator, ctx, false, false);
        }
    }

    private void spawnCasters(WaveContext ctx, int evokers, int witches, int illusioners, boolean phase3) {
        for (int i = 0; i < scaledCount(ctx, evokers); i++) {
            Evoker evoker = spawnAt(EntityType.EVOKER, findSpawnPos(26, 38));
            if (evoker == null) {
                continue;
            }
            finalizeMob(evoker);
            registerWaveMob(evoker, ctx, false, false);
            if (phase3) {
                evoker.getPersistentData().putBoolean(TAG_EVOKER_STRONG, true);
            }
        }
        for (int i = 0; i < scaledCount(ctx, witches); i++) {
            Witch witch = spawnAt(EntityType.WITCH, findSpawnPos(26, 38));
            if (witch == null) {
                continue;
            }
            finalizeMob(witch);
            registerWaveMob(witch, ctx, false, false);
            if (phase3) {
                witch.getPersistentData().putBoolean(TAG_WITCH_FAST, true);
            }
        }
        for (int i = 0; i < scaledCount(ctx, illusioners); i++) {
            Illusioner illusioner = spawnAt(EntityType.ILLUSIONER, findSpawnPos(26, 38));
            if (illusioner == null) {
                continue;
            }
            finalizeMob(illusioner);
            giveIllusioner(illusioner, true);
            registerWaveMob(illusioner, ctx, false, false);
            if (phase3) {
                illusioner.getPersistentData().putBoolean(TAG_ILLUSIONER_FAST, true);
            }
        }
    }

    private void spawnRavagers(WaveContext ctx, int base, boolean phase3) {
        for (int i = 0; i < scaledCount(ctx, base); i++) {
            Ravager ravager = spawnAt(EntityType.RAVAGER, findSpawnPos(26, 38));
            if (ravager == null) {
                continue;
            }
            finalizeMob(ravager);
            registerWaveMob(ravager, ctx, false, false);
            if (phase3) {
                ravager.getPersistentData().putBoolean(TAG_RAVAGER, true);
            }
        }
    }

    private void spawnRavagerRiders(WaveContext ctx, int base) {
        for (int i = 0; i < scaledCount(ctx, base); i++) {
            BlockPos pos = findSpawnPos(26, 38);
            Ravager ravager = spawnAt(EntityType.RAVAGER, pos);
            if (ravager == null) {
                continue;
            }
            finalizeMob(ravager);
            registerWaveMob(ravager, ctx, false, false);
            ravager.getPersistentData().putBoolean(TAG_RAVAGER, true);
            spawnPassenger(ravager, pos, ctx, i % 2 == 0 ? EntityType.EVOKER : EntityType.VINDICATOR);
        }
    }

    private void spawnCaptains(WaveContext ctx, int base) {
        int count = scaledCount(ctx, base);
        for (int i = 0; i < count; i++) {
            Pillager captain = spawnAt(EntityType.PILLAGER, findSpawnPos(24, 34));
            if (captain == null) {
                continue;
            }
            finalizeMob(captain);
            givePillager(captain, ctx.wave >= 4, ctx.wave >= 7);
            registerWaveMob(captain, ctx, false, true);
            makeCaptain(captain);
        }
    }

    /** 骑马的火药掠夺者：主手附魔多重射击弩，副手 10 伤害烟花。 */
    private void spawnFireworkRiders(WaveContext ctx, int base) {
        int count = scaledCount(ctx, base);
        for (int i = 0; i < count; i++) {
            BlockPos pos = findSpawnPos(24, 36);
            Pillager rider = spawnAt(EntityType.PILLAGER, pos);
            if (rider == null) {
                continue;
            }
            finalizeMob(rider);
            ItemStack crossbow = new ItemStack(Items.CROSSBOW);
            enchant(crossbow, Enchantments.MULTISHOT, 1);
            enchant(crossbow, Enchantments.QUICK_CHARGE, 2);
            rider.setItemSlot(EquipmentSlot.MAINHAND, crossbow);
            rider.setDropChance(EquipmentSlot.MAINHAND, 0.05F);
            rider.setItemSlot(EquipmentSlot.OFFHAND, fireworkStack());
            rider.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
            rider.getPersistentData().putBoolean(TAG_FIREWORK, true);
            registerWaveMob(rider, ctx, false, false);

            Horse horse = spawnAt(EntityType.HORSE, pos);
            if (horse != null) {
                finalizeMob(horse);
                horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
                level.addFreshEntity(horse);
                rider.startRiding(horse, true, false);
            }
        }
    }

    private void spawnPassenger(Mob vehicle, BlockPos pos, WaveContext ctx,
            EntityType<? extends Mob> passengerType) {
        Mob passenger = spawnAt(passengerType, pos);
        if (passenger == null) {
            return;
        }
        finalizeMob(passenger);
        if (passenger instanceof Vindicator vindicator) {
            giveVindicator(vindicator, true, ctx.wave >= 7);
        } else if (passenger instanceof Evoker evoker) {
            if (ctx.wave >= 7) {
                evoker.getPersistentData().putBoolean(TAG_EVOKER_STRONG, true);
            }
        }
        applyTideStats(passenger, ctx, 1.0D, 1.0D, false);
        passenger.setPersistenceRequired();
        passenger.startRiding(vehicle, true, false);
        level.addFreshEntity(passenger);
        trackEntity(passenger);
    }

    private void spawnWarlord(WaveContext ctx) {
        BlockPos pos = findSpawnPos(30, 40);
        Evoker warlord = spawnAt(EntityType.EVOKER, pos);
        if (warlord == null) {
            return;
        }
        finalizeMob(warlord);
        CompoundTag data = warlord.getPersistentData();
        data.putBoolean(TAG_WARLORD, true);
        data.putBoolean(TAG_EVOKER_STRONG, true);
        data.putLong(TAG_WARLORD_NEXT, level.getGameTime() + 40L);
        warlord.setCustomName(Component.translatable("entity.beingtowarddeath.calamity_warlord"));
        warlord.setCustomNameVisible(true);
        double warlordHealth = Math.max(1.0D,
                BossConfig.TIDE_WARLORD_HEALTH * warlordDifficultyMultiplier(level.getDifficulty()));
        AttributeInstance maxHealth = warlord.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(warlordHealth);
            warlord.setHealth((float) warlordHealth);
        }
        level.addFreshEntity(warlord);
        trackEntity(warlord);
        warlord.setPersistenceRequired();
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME,
                warlord.getX(), warlord.getY() + 1.0D, warlord.getZ(), 40, 0.6D, 1.0D, 0.6D, 0.05D);
        for (ServerPlayer player : participants()) {
            player.sendOverlayMessage(Component.translatable("message.beingtowarddeath.tide_warlord_spawn")
                    .withStyle(ChatFormatting.DARK_RED));
        }
    }

    private static double warlordDifficultyMultiplier(Difficulty difficulty) {
        return switch (difficulty) {
            case PEACEFUL -> 0.0D;
            case EASY -> 0.75D;
            case NORMAL -> 1.0D;
            case HARD -> 1.25D;
        };
    }

    private void finalizeMob(Mob mob) {
        BlockPos pos = mob.blockPosition();
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
    }

    private void registerWaveMob(Mob mob, WaveContext ctx, boolean firework, boolean captain) {
        double extraHealth = 1.0D;
        double extraDamage = 1.0D;
        boolean elite = !captain && rollElite(ctx);
        if (elite) {
            mob.getPersistentData().putBoolean(TAG_ELITE, true);
            EliteMonster.apply(mob, EliteMonster.randomData(level.getRandom()));
            addModifier(mob, Attributes.MAX_HEALTH, MOD_ELITE_HEALTH, 0.25D,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            addModifier(mob, Attributes.ATTACK_DAMAGE, MOD_ELITE_DAMAGE, 0.15D,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        }
        mob.setPersistenceRequired();
        applyTideStats(mob, ctx, extraHealth, extraDamage, captain);
        level.addFreshEntity(mob);
        trackEntity(mob);
    }

    private boolean rollElite(WaveContext ctx) {
        double chance = BossConfig.TIDE_ELITE_BASE_CHANCE
                + BossConfig.TIDE_ELITE_WAVE_CHANCE * Math.max(0, ctx.wave - 1)
                + equipmentEliteBonus();
        return level.getRandom().nextDouble() < Mth.clamp(chance, 0.0D, 1.0D);
    }

    private double equipmentEliteBonus() {
        List<ServerPlayer> players = participants();
        if (players.isEmpty() || BossConfig.TIDE_ELITE_EQUIPMENT_BONUS <= 0.0D) {
            return 0.0D;
        }
        double total = 0.0D;
        for (ServerPlayer player : players) {
            double score = 0.0D;
            for (EquipmentSlot slot : EquipmentSlot.VALUES) {
                if (slot == EquipmentSlot.BODY || slot == EquipmentSlot.SADDLE) {
                    continue;
                }
                ItemStack stack = player.getItemBySlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                score += 1.0D + enchantmentLevels(stack);
            }
            total += score;
        }
        double average = total / players.size();
        return Math.min(BossConfig.TIDE_ELITE_EQUIPMENT_BONUS,
                average / 40.0D * BossConfig.TIDE_ELITE_EQUIPMENT_BONUS);
    }

    private static int enchantmentLevels(ItemStack stack) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        int total = 0;
        for (var entry : enchantments.entrySet()) {
            total += entry.getIntValue();
        }
        return total;
    }

    private void applyTideStats(Mob mob, WaveContext ctx, double extraHealth, double extraDamage, boolean captain) {
        double playerHealth = playerHealthMultiplier(ctx.players);
        double playerDamage = playerDamageMultiplier(ctx.players);
        double waveHealth = 1.0D + BossConfig.TIDE_WAVE_HEALTH_GROWTH * Math.max(0, ctx.wave - 1);
        double waveDamage = 1.0D + BossConfig.TIDE_WAVE_DAMAGE_GROWTH * Math.max(0, ctx.wave - 1);
        double healthMult = playerHealth * waveHealth * extraHealth;
        double damageMult = playerDamage * waveDamage * extraDamage;
        if (captain) {
            healthMult *= 1.0D + Math.max(0.0D, BossConfig.TIDE_CAPTAIN_HEALTH_BONUS);
        }
        addModifier(mob, Attributes.MAX_HEALTH, MOD_HEALTH, healthMult - 1.0D,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addModifier(mob, Attributes.ATTACK_DAMAGE, MOD_DAMAGE, damageMult - 1.0D,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (captain) {
            addModifier(mob, Attributes.MOVEMENT_SPEED, MOD_CAPTAIN_SPEED,
                    Math.max(0.0D, BossConfig.TIDE_CAPTAIN_SPEED_BONUS),
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        }
        mob.setHealth(mob.getMaxHealth());
    }

    private static double playerHealthMultiplier(int players) {
        return switch (players) {
            case 1 -> 1.0D;
            case 2 -> 1.2D;
            case 3 -> 1.4D;
            default -> 1.6D;
        };
    }

    private static double playerDamageMultiplier(int players) {
        return switch (players) {
            case 1 -> 1.0D;
            case 2 -> 1.1D;
            case 3 -> 1.2D;
            default -> 1.3D;
        };
    }

    // ------------------------------------------------------------------
    // 装备、队长与队伍
    // ------------------------------------------------------------------

    private void givePillager(Pillager pillager, boolean enchant, boolean firework) {
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        if (enchant && !firework) {
            enchant(crossbow, Enchantments.QUICK_CHARGE, 2);
            enchant(crossbow, Enchantments.MULTISHOT, 1);
        } else if (firework) {
            enchant(crossbow, Enchantments.QUICK_CHARGE, 1);
        }
        pillager.setItemSlot(EquipmentSlot.MAINHAND, crossbow);
        pillager.setDropChance(EquipmentSlot.MAINHAND, 0.05F);
    }

    private void giveVindicator(Vindicator vindicator, boolean enchant, boolean diamond) {
        ItemStack axe = new ItemStack(diamond ? Items.DIAMOND_AXE : Items.IRON_AXE);
        if (enchant) {
            enchant(axe, Enchantments.SHARPNESS, diamond ? 3 : 2);
            if (level.getRandom().nextBoolean()) {
                enchant(axe, Enchantments.UNBREAKING, 2);
            }
        }
        vindicator.setItemSlot(EquipmentSlot.MAINHAND, axe);
        vindicator.setDropChance(EquipmentSlot.MAINHAND, 0.05F);
    }

    private void giveIllusioner(Illusioner illusioner, boolean enchant) {
        ItemStack bow = new ItemStack(Items.BOW);
        if (enchant) {
            enchant(bow, Enchantments.POWER, 3);
            enchant(bow, Enchantments.PUNCH, 1);
        }
        illusioner.setItemSlot(EquipmentSlot.MAINHAND, bow);
        illusioner.setDropChance(EquipmentSlot.MAINHAND, 0.05F);
    }

    private void enchant(ItemStack stack, ResourceKey<Enchantment> key, int levelValue) {
        HolderLookup.RegistryLookup<Enchantment> lookup =
                level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Holder<Enchantment> enchantment = lookup.getOrThrow(key);
        stack.enchant(enchantment, levelValue);
    }

    private void makeCaptain(Mob mob) {
        CompoundTag data = mob.getPersistentData();
        data.putBoolean(TAG_CAPTAIN, true);
        ItemStack banner = Raid.getOminousBannerInstance(
                level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN));
        mob.setItemSlot(EquipmentSlot.HEAD, banner);
        mob.setDropChance(EquipmentSlot.HEAD, 2.0F);
        if (mob instanceof Raider raider) {
            raider.setPatrolLeader(true);
        }
    }

    private void applyCaptainAura() {
        Set<UUID> tracked = allTracked();
        boolean hasCaptain = false;
        for (UUID id : tracked) {
            Entity entity = level.getEntity(id);
            if (entity instanceof LivingEntity living && living.isAlive()
                    && living.getPersistentData().getBooleanOr(TAG_CAPTAIN, false)) {
                hasCaptain = true;
                break;
            }
        }
        for (UUID id : tracked) {
            Entity entity = level.getEntity(id);
            if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
                continue;
            }
            if (hasCaptain) {
                addModifier(living, Attributes.MOVEMENT_SPEED, MOD_AURA_SPEED,
                        Math.max(0.0D, BossConfig.TIDE_CAPTAIN_AURA_SPEED),
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                addModifier(living, Attributes.ARMOR, MOD_AURA_ARMOR,
                        Math.max(0.0D, BossConfig.TIDE_CAPTAIN_AURA_ARMOR),
                        AttributeModifier.Operation.ADD_VALUE);
                addModifier(living, Attributes.ATTACK_DAMAGE, MOD_AURA_DAMAGE,
                        Math.max(0.0D, BossConfig.TIDE_CAPTAIN_AURA_DAMAGE),
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            } else {
                removeModifier(living, Attributes.MOVEMENT_SPEED, MOD_AURA_SPEED);
                removeModifier(living, Attributes.ARMOR, MOD_AURA_ARMOR);
                removeModifier(living, Attributes.ATTACK_DAMAGE, MOD_AURA_DAMAGE);
            }
        }
    }

    /** 仅以下六种灾厄成员计入波次人数；恼鬼、幻翼、被征召的其他敌对生物与环境刷怪均不计入。 */
    private static boolean countsTowardWave(Entity entity) {
        return entity instanceof Pillager
                || entity instanceof Vindicator
                || entity instanceof Evoker
                || entity instanceof Illusioner
                || entity instanceof Witch
                || entity instanceof Ravager;
    }

    private void trackEntity(Entity entity) {
        // 波次人数只统计六种灾厄成员；恼鬼、幻翼、被征召的其他敌对生物与环境刷怪均作为额外单位。
        boolean counted = countsTowardWave(entity);
        if (!counted && extras.size() >= 256) {
            extras.removeIf(id -> {
                Entity tracked = level.getEntity(id);
                return tracked == null || !tracked.isAlive();
            });
        }
        entity.getPersistentData().putBoolean(TAG_MEMBER, true);
        if (entity instanceof Spider) {
            entity.getPersistentData().putBoolean(TAG_SPIDER, true);
        }
        if (counted) {
            waveMembers.add(entity.getUUID());
        } else {
            extras.add(entity.getUUID());
        }
        if (entity instanceof LivingEntity living) {
            addModifier(living, Attributes.FOLLOW_RANGE, MOD_FOLLOW_RANGE, FOLLOW_RANGE_BONUS,
                    AttributeModifier.Operation.ADD_VALUE);
        }
        Scoreboard scoreboard = level.getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam(TEAM_NAME);
        if (team == null) {
            team = scoreboard.addPlayerTeam(TEAM_NAME);
            team.setAllowFriendlyFire(false);
        }
        scoreboard.addPlayerToTeam(entity.getStringUUID(), team);
    }

    private Set<UUID> allTracked() {
        Set<UUID> all = new LinkedHashSet<>(waveMembers);
        all.addAll(extras);
        return all;
    }

    private static void addModifier(LivingEntity entity, Holder<Attribute> attribute, Identifier id,
            double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    private static void removeModifier(LivingEntity entity, Holder<Attribute> attribute, Identifier id) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null && instance.hasModifier(id)) {
            instance.removeModifier(id);
        }
    }

    // ------------------------------------------------------------------
    // 生成辅助
    // ------------------------------------------------------------------

    private @Nullable <T extends Mob> T spawnAt(EntityType<T> type, BlockPos pos) {
        T entity = type.create(level, EntitySpawnReason.EVENT);
        if (entity == null) {
            return null;
        }
        entity.snapTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D,
                level.getRandom().nextFloat() * 360.0F, 0.0F);
        return entity;
    }

    private BlockPos findSpawnPos(int minRadius, int maxRadius) {
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
            double radius = minRadius + level.getRandom().nextDouble() * (maxRadius - minRadius);
            int x = center.getX() + Mth.floor(Math.cos(angle) * radius);
            int z = center.getZ() + Mth.floor(Math.sin(angle) * radius);
            if (!level.hasChunksAt(x - 2, z - 2, x + 2, z + 2)) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - center.getY()) > 48) {
                y = center.getY();
            }
            return new BlockPos(x, y, z);
        }
        return center.above(2);
    }

    // ------------------------------------------------------------------
    // 敌对生物编入与目标选择
    // ------------------------------------------------------------------

    private void pruneDrafted() {
        drafted.removeIf(id -> {
            Entity entity = level.getEntity(id);
            return entity == null || !entity.isAlive();
        });
    }

    private void draftHostiles() {
        pruneDrafted();
        if (drafted.size() >= MAX_DRAFTED) {
            return;
        }
        double radius = Math.max(1.0D, BossConfig.TIDE_DRAFT_RADIUS);
        AABB box = new AABB(center).inflate(radius, 40.0D, radius);
        List<Mob> candidates = level.getEntitiesOfClass(Mob.class, box,
                mob -> mob.isAlive()
                        && mob instanceof Enemy
                        && !(mob instanceof Raider)
                        && !mob.getPersistentData().getBooleanOr(TAG_MEMBER, false));
        for (Mob mob : candidates) {
            if (drafted.size() >= MAX_DRAFTED) {
                break;
            }
            trackEntity(mob);
            drafted.add(mob.getUUID());
            mob.setPersistenceRequired();
            retarget(mob);
        }
    }

    private void retargetDrafted() {
        pruneDrafted();
        for (UUID id : new ArrayList<>(drafted)) {
            Entity entity = level.getEntity(id);
            if (!(entity instanceof Mob mob) || !mob.isAlive()) {
                continue;
            }
            CompoundTag data = mob.getPersistentData();
            long now = level.getGameTime();
            if (now < data.getLongOr(TAG_RETARGET_NEXT, 0L)) {
                continue;
            }
            data.putLong(TAG_RETARGET_NEXT, now + 60L);
            retarget(mob);
        }
    }

    private void retargetTideMobs() {
        long now = level.getGameTime();
        for (UUID id : allTracked()) {
            Entity entity = level.getEntity(id);
            if (!(entity instanceof Mob mob) || !mob.isAlive()) {
                continue;
            }
            CompoundTag data = mob.getPersistentData();
            LivingEntity target = mob.getTarget();
            boolean invalid = target == null || !target.isAlive() || target.level() != level;
            if (!invalid && now < data.getLongOr(TAG_RETARGET_NEXT, 0L)) {
                continue;
            }
            data.putLong(TAG_RETARGET_NEXT, now + 60L);
            retarget(mob);
        }
    }

    /**
     * 主动索敌：优先锁定 48 格内的村民 / 铁傀儡，其次锁定 64 格内最近的玩家，
     * 避免袭击成员只盯着眼前的玩家而忽略村庄防守者。
     */
    private void retarget(Mob mob) {
        LivingEntity best = nearestVillageTarget(mob);
        if (best == null) {
            double bestDist = PLAYER_AGGRO_RADIUS * PLAYER_AGGRO_RADIUS;
            for (ServerPlayer player : level.players()) {
                if (!player.isAlive() || player.isSpectator() || mob.isAlliedTo(player)) {
                    continue;
                }
                double dist = mob.distanceToSqr(player);
                if (dist < bestDist) {
                    best = player;
                    bestDist = dist;
                }
            }
        }
        if (best != null) {
            mob.setTarget(best);
        }
    }

    private @Nullable LivingEntity nearestVillageTarget(Mob mob) {
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class,
                mob.getBoundingBox().inflate(VILLAGE_AGGRO_RADIUS),
                entity -> entity.isAlive() && isVillageTarget(entity) && !mob.isAlliedTo(entity));
        LivingEntity best = null;
        double bestDist = VILLAGE_AGGRO_RADIUS * VILLAGE_AGGRO_RADIUS;
        for (LivingEntity candidate : candidates) {
            double dist = mob.distanceToSqr(candidate);
            if (dist < bestDist) {
                best = candidate;
                bestDist = dist;
            }
        }
        return best;
    }

    private static boolean isVillageTarget(LivingEntity entity) {
        return entity instanceof AbstractVillager
                || entity.getType() == EntityType.IRON_GOLEM
                || entity instanceof IronGolem;
    }

    private double distanceToCenterSqr(Vec3 pos) {
        double dx = pos.x - (center.getX() + 0.5D);
        double dz = pos.z - (center.getZ() + 0.5D);
        return dx * dx + dz * dz;
    }

    private Vec3 villageGatheringPoint(long gameTime) {
        if (gatheringPoint != null && gameTime < lastGatherScan + VILLAGE_GATHER_REFRESH_TICKS) {
            return gatheringPoint;
        }
        lastGatherScan = gameTime;
        List<PoiRecord> meetings = level.getPoiManager()
                .getInRange(holder -> holder.is(PoiTypes.MEETING), center, 64, PoiManager.Occupancy.IS_OCCUPIED)
                .toList();
        if (!meetings.isEmpty()) {
            PoiRecord nearest = meetings.get(0);
            double best = Double.MAX_VALUE;
            for (PoiRecord record : meetings) {
                double dist = record.getPos().distSqr(center);
                if (dist < best) {
                    best = dist;
                    nearest = record;
                }
            }
            gatheringPoint = Vec3.atCenterOf(nearest.getPos());
            return gatheringPoint;
        }
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class,
                new AABB(center).inflate(VILLAGE_BOUND_RADIUS, 40.0D, VILLAGE_BOUND_RADIUS), LivingEntity::isAlive);
        if (!villagers.isEmpty()) {
            double x = 0.0D;
            double y = 0.0D;
            double z = 0.0D;
            for (Villager villager : villagers) {
                x += villager.getX();
                y += villager.getY();
                z += villager.getZ();
            }
            gatheringPoint = new Vec3(x / villagers.size(), y / villagers.size(), z / villagers.size());
            return gatheringPoint;
        }
        gatheringPoint = Vec3.atCenterOf(center);
        return gatheringPoint;
    }

    /**
     * 袭击成员可以自由追击目标；只有目标消失且自身位于袭击中心 64 格之外时，才自行返回村庄聚集地。
     * 不进行硬性拉回，也不限制目标选择。
     */
    private void steerTideMembers(long gameTime) {
        Vec3 gather = villageGatheringPoint(gameTime);
        for (UUID id : allTracked()) {
            Entity entity = level.getEntity(id);
            if (!(entity instanceof Mob tracked) || !tracked.isAlive()) {
                continue;
            }
            Mob mob = tracked;
            if (tracked.isPassenger()) {
                Entity root = tracked.getRootVehicle();
                if (!(root instanceof Mob rootMob) || !rootMob.isAlive()
                        || rootMob.getPersistentData().getBooleanOr(TAG_MEMBER, false)) {
                    continue;
                }
                // 骑乘未编入队伍的坐骑（长矛骑兵的马 / 骆驼 / 鹦鹉螺）时，以坐骑为移动控制对象。
                mob = rootMob;
            }
            LivingEntity target = mob.getTarget();
            if (target != null && target.isAlive() && target.level() == level) {
                continue;
            }
            if (distanceToCenterSqr(mob.position()) <= VILLAGE_BOUND_RADIUS * VILLAGE_BOUND_RADIUS) {
                continue;
            }
            mob.getNavigation().moveTo(gather.x, gather.y, gather.z, 1.1D);
        }
    }

    // ------------------------------------------------------------------
    // 旗帜掉落与拾取
    // ------------------------------------------------------------------

    private void handleDeath(LivingEntity entity, DamageSource source) {
        CompoundTag data = entity.getPersistentData();
        if (entity.getType() == EntityType.VILLAGER) {
            if (entity.distanceToSqr(center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D) > VILLAGE_RADIUS * VILLAGE_RADIUS) {
                return;
            }
            villagerDeaths++;
            if (!emergency && villagerDeaths >= Math.max(1, BossConfig.TIDE_VILLAGER_DEATH_EMERGENCY)) {
                emergency = true;
                for (ServerPlayer player : participants()) {
                    player.sendOverlayMessage(Component.translatable("message.beingtowarddeath.tide_emergency")
                            .withStyle(ChatFormatting.RED));
                }
            }
        }
        if (data.getBooleanOr(TAG_CAPTAIN, false)) {
            // 队长死亡：掉落带标记的不祥旗帜（清空头盔避免原版重复掉落）。
            ItemStack banner = Raid.getOminousBannerInstance(
                    level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN));
            CustomData.update(DataComponents.CUSTOM_DATA, banner, tag -> tag.putBoolean(BANNER_ITEM_KEY, true));
            entity.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            ItemEntity drop = new ItemEntity(level, entity.getX(), entity.getY() + 0.5D, entity.getZ(), banner);
            drop.setPickUpDelay(10);
            level.addFreshEntity(drop);
            data.putBoolean(TAG_CAPTAIN, false);
        }
        waveMembers.remove(entity.getUUID());
        extras.remove(entity.getUUID());
        drafted.remove(entity.getUUID());
    }

    private void pickupBanners() {
        double radius = Math.max(1.0D, BossConfig.TIDE_DRAFT_RADIUS);
        AABB box = new AABB(center).inflate(radius, 40.0D, radius);
        List<ItemEntity> banners = level.getEntitiesOfClass(ItemEntity.class, box, item -> {
            if (!item.isAlive()) {
                return false;
            }
            CustomData data = item.getItem().get(DataComponents.CUSTOM_DATA);
            return data != null && data.copyTag().getBooleanOr(BANNER_ITEM_KEY, false);
        });
        if (banners.isEmpty()) {
            return;
        }
        for (ItemEntity item : banners) {
            List<AbstractIllager> illagers = level.getEntitiesOfClass(AbstractIllager.class,
                    item.getBoundingBox().inflate(12.0D),
                    illager -> illager.isAlive()
                            && !illager.getPersistentData().getBooleanOr(TAG_CAPTAIN, false)
                            && illager.getPersistentData().getBooleanOr(TAG_MEMBER, false));
            for (AbstractIllager illager : illagers) {
                if (!illager.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                    continue;
                }
                ItemStack banner = item.getItem().copy();
                banner.setCount(1);
                CustomData.update(DataComponents.CUSTOM_DATA, banner, tag -> tag.remove(BANNER_ITEM_KEY));
                illager.setItemSlot(EquipmentSlot.HEAD, banner);
                illager.setDropChance(EquipmentSlot.HEAD, 2.0F);
                illager.getPersistentData().putBoolean(TAG_CAPTAIN, true);
                if (illager instanceof Raider raider) {
                    raider.setPatrolLeader(true);
                }
                addModifier(illager, Attributes.MOVEMENT_SPEED, MOD_CAPTAIN_SPEED,
                        Math.max(0.0D, BossConfig.TIDE_CAPTAIN_SPEED_BONUS),
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                addModifier(illager, Attributes.MAX_HEALTH, MOD_CAPTAIN_HEALTH,
                        Math.max(0.0D, BossConfig.TIDE_CAPTAIN_HEALTH_BONUS),
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                illager.setHealth(illager.getMaxHealth());
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING,
                        illager.getX(), illager.getY() + 2.0D, illager.getZ(), 20, 0.4D, 0.6D, 0.4D, 0.1D);
                item.discard();
                break;
            }
        }
    }

    // ------------------------------------------------------------------
    // 特殊生物 tick
    // ------------------------------------------------------------------

    private void tickSpecialMob(Mob mob) {
        CompoundTag data = mob.getPersistentData();
        if (data.getBooleanOr(TAG_WARLORD, false)) {
            tickWarlord(mob);
        }
        if (data.getBooleanOr(TAG_RAVAGER, false)) {
            tickRavagerCharge(mob);
        }
        if (data.getBooleanOr(TAG_FIREWORK, false)) {
            tickFireworkPillager(mob);
        }
        if (data.getBooleanOr(TAG_WITCH_FAST, false) && mob instanceof Witch witch) {
            tickFastWitch(witch);
        }
        if (data.getBooleanOr(TAG_ILLUSIONER_FAST, false) && mob instanceof Illusioner illusioner) {
            tickFastIllusioner(illusioner);
        }
        if (data.getBooleanOr(TAG_EVOKER_STRONG, false) && mob instanceof Evoker evoker) {
            tickStrongEvoker(evoker);
        }
        if (data.getBooleanOr(TAG_SPIDER, false) && mob instanceof Spider spider) {
            tickSpiderWeb(spider);
        }
    }

    private void tickWarlord(Mob mob) {
        long now = level.getGameTime();
        CompoundTag data = mob.getPersistentData();
        if (now >= data.getLongOr(TAG_WARLORD_NEXT, 0L)) {
            data.putLong(TAG_WARLORD_NEXT, now + Math.max(1, BossConfig.TIDE_WARLORD_SPAWN_INTERVAL_TICKS));
            spawnWarlordMinions(mob);
        }
    }

    private void spawnWarlordMinions(Mob warlord) {
        WaveContext ctx = new WaveContext(Math.max(1, wave), 1.0D, Math.max(1, participants().size()));
        int count = 2 + level.getRandom().nextInt(2);
        for (int i = 0; i < count; i++) {
            int x = warlord.blockPosition().getX() + level.getRandom().nextInt(9) - 4;
            int z = warlord.blockPosition().getZ() + level.getRandom().nextInt(9) - 4;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            EntityType<? extends Mob> type = switch (level.getRandom().nextInt(6)) {
                case 0 -> EntityType.PILLAGER;
                case 1 -> EntityType.VINDICATOR;
                case 2 -> EntityType.WITCH;
                case 3 -> EntityType.EVOKER;
                case 4 -> EntityType.ILLUSIONER;
                default -> level.getRandom().nextBoolean() ? EntityType.PILLAGER : EntityType.VINDICATOR;
            };
            Mob minion = spawnAt(type, pos);
            if (minion == null) {
                continue;
            }
            finalizeMob(minion);
            if (minion instanceof Pillager pillager) {
                givePillager(pillager, true, level.getRandom().nextDouble() < 0.35D);
            } else if (minion instanceof Vindicator vindicator) {
                giveVindicator(vindicator, true, true);
            } else if (minion instanceof Illusioner illusioner) {
                giveIllusioner(illusioner, true);
                illusioner.getPersistentData().putBoolean(TAG_ILLUSIONER_FAST, true);
            } else if (minion instanceof Evoker evoker) {
                evoker.getPersistentData().putBoolean(TAG_EVOKER_STRONG, true);
            } else if (minion instanceof Witch witch) {
                witch.getPersistentData().putBoolean(TAG_WITCH_FAST, true);
            }
            applyTideStats(minion, ctx, 1.0D, 1.0D, false);
            level.addFreshEntity(minion);
            trackEntity(minion);
            if (waveTotal > 0) {
                waveTotal++;
            }
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME,
                    minion.getX(), minion.getY() + 0.8D, minion.getZ(), 12, 0.3D, 0.5D, 0.3D, 0.02D);
        }
    }

    private void tickRavagerCharge(Mob mob) {
        CompoundTag data = mob.getPersistentData();
        long now = level.getGameTime();
        long chargeUntil = data.getLongOr(TAG_CHARGE_UNTIL, 0L);
        if (now < chargeUntil) {
            LivingEntity target = mob.getTarget();
            Vec3 dir;
            if (target != null) {
                Vec3 delta = target.position().subtract(mob.position());
                dir = new Vec3(delta.x, 0.0D, delta.z);
                if (dir.lengthSqr() > 1.0E-4D) {
                    dir = dir.normalize();
                } else {
                    dir = horizontalLook(mob);
                }
            } else {
                dir = horizontalLook(mob);
            }
            mob.setDeltaMovement(dir.x * 0.72D, mob.getDeltaMovement().y, dir.z * 0.72D);
            mob.hurtMarked = true;
            breakStoneBlocks(mob, dir);
            // 冲撞路径上的敌对目标受到伤害。
            AABB hitBox = mob.getBoundingBox().inflate(1.0D, 0.5D, 1.0D);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, hitBox,
                    entity -> entity != mob && entity.isAlive() && !mob.isAlliedTo(entity))) {
                victim.hurtServer(level, level.damageSources().mobAttack(mob), 6.0F);
            }
            return;
        }
        if (now < data.getLongOr(TAG_CHARGE_NEXT, 0L)) {
            return;
        }
        LivingEntity target = mob.getTarget();
        if (target == null || target.level() != level) {
            return;
        }
        double distSqr = target.distanceToSqr(mob);
        if (distSqr < 4.0D * 4.0D || distSqr > 16.0D * 16.0D) {
            return;
        }
        Vec3 delta = target.position().subtract(mob.position());
        Vec3 dir = new Vec3(delta.x, 0.0D, delta.z).normalize();
        mob.setDeltaMovement(dir.x * 0.72D, mob.getDeltaMovement().y, dir.z * 0.72D);
        mob.hurtMarked = true;
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        data.putLong(TAG_CHARGE_UNTIL, now + 20L);
        data.putLong(TAG_CHARGE_NEXT, now + Math.max(20, BossConfig.TIDE_RAVAGER_CHARGE_COOLDOWN_TICKS));
        level.playSound(null, mob.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.0F, 1.0F);
    }

    private Vec3 horizontalLook(Mob mob) {
        Vec3 look = mob.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        return flat.lengthSqr() > 1.0E-4D ? flat.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
    }

    private void breakStoneBlocks(Mob mob, Vec3 dir) {
        BlockPos origin = mob.blockPosition();
        for (int step = 1; step <= 3; step++) {
            for (int dy = 0; dy <= 1; dy++) {
                BlockPos pos = origin.offset(Mth.floor(dir.x * step), dy, Mth.floor(dir.z * step));
                BlockState state = level.getBlockState(pos);
                if (!isStoneBlock(state)) {
                    continue;
                }
                if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) {
                    continue;
                }
                level.destroyBlock(pos, false, mob, 512);
            }
        }
    }

    private static boolean isStoneBlock(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.STONE_BRICKS)
                || state.is(Blocks.COBBLESTONE)
                || state.is(Blocks.SMOOTH_STONE)
                || state.is(Blocks.STONE_SLAB)
                || state.is(Blocks.STONE_STAIRS)
                || state.is(Blocks.COBBLESTONE_STAIRS)
                || state.is(Blocks.COBBLESTONE_SLAB)
                || state.is(Blocks.COBBLESTONE_WALL)
                || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.COBBLED_DEEPSLATE)
                || state.is(Blocks.DEEPSLATE_BRICKS)
                || state.is(Blocks.POLISHED_DEEPSLATE);
    }

    private void tickFireworkPillager(Mob mob) {
        CompoundTag data = mob.getPersistentData();
        long now = level.getGameTime();
        if (now < data.getLongOr(TAG_FIREWORK_NEXT, 0L)) {
            return;
        }
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive() || target.distanceToSqr(mob) > 24.0D * 24.0D) {
            return;
        }
        data.putLong(TAG_FIREWORK_NEXT, now + 70L);
        Vec3 aim = target.getEyePosition().subtract(mob.getEyePosition());
        if (aim.lengthSqr() < 1.0E-4D) {
            return;
        }
        aim = aim.normalize();
        for (int i = 0; i < 3; i++) {
            FireworkRocketEntity rocket = new FireworkRocketEntity(level, mob,
                    mob.getX(), mob.getEyeY() - 0.2D, mob.getZ(), fireworkStack());
            double spread = (i - 1) * 0.08D;
            Vec3 direction = new Vec3(aim.x + spread, aim.y + 0.05D, aim.z - spread);
            rocket.shoot(direction.x, direction.y, direction.z, 1.4F, 2.0F);
            level.addFreshEntity(rocket);
        }
        target.hurtServer(level, BeingTowardDeath.source(level, DamageTypes.MAGIC, mob),
                (float) Math.max(0.0D, BossConfig.TIDE_FIREWORK_DAMAGE));
    }

    private static ItemStack fireworkStack() {
        ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
        FireworkExplosion explosion = new FireworkExplosion(
                FireworkExplosion.Shape.SMALL_BALL,
                IntList.of(0xFF3333),
                IntList.of(0xFFAA00),
                false,
                false);
        stack.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(explosion)));
        return stack;
    }

    private void tickFastWitch(Witch witch) {
        CompoundTag data = witch.getPersistentData();
        long now = level.getGameTime();
        if (now < data.getLongOr(TAG_WITCH_NEXT, 0L)) {
            return;
        }
        LivingEntity target = witch.getTarget();
        if (target == null || !target.isAlive() || target.distanceToSqr(witch) > 16.0D * 16.0D) {
            return;
        }
        data.putLong(TAG_WITCH_NEXT, now + 30L);
        witch.performRangedAttack(target, 1.0F);
    }

    private void tickFastIllusioner(Illusioner illusioner) {
        CompoundTag data = illusioner.getPersistentData();
        long now = level.getGameTime();
        if (now < data.getLongOr(TAG_ILLUSIONER_NEXT, 0L)) {
            return;
        }
        LivingEntity target = illusioner.getTarget();
        if (target == null || !target.isAlive() || target.distanceToSqr(illusioner) > 20.0D * 20.0D) {
            return;
        }
        data.putLong(TAG_ILLUSIONER_NEXT, now + 24L);
        illusioner.performRangedAttack(target, 1.0F);
    }

    private void tickStrongEvoker(Evoker evoker) {
        CompoundTag data = evoker.getPersistentData();
        long now = level.getGameTime();
        if (now < data.getLongOr(TAG_EVOKER_NEXT, 0L)) {
            return;
        }
        LivingEntity target = evoker.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        data.putLong(TAG_EVOKER_NEXT, now + 110L);
        int count = 2 + level.getRandom().nextInt(2);
        for (int i = 0; i < count; i++) {
            BlockPos pos = evoker.blockPosition().offset(
                    level.getRandom().nextInt(5) - 2, 1 + level.getRandom().nextInt(2),
                    level.getRandom().nextInt(5) - 2);
            Vex vex = spawnAt(EntityType.VEX, pos);
            if (vex == null) {
                continue;
            }
            vex.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
            vex.setOwner(evoker);
            vex.setLimitedLife(400);
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            enchant(sword, Enchantments.SHARPNESS, 2);
            vex.setItemSlot(EquipmentSlot.MAINHAND, sword);
            vex.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
            level.addFreshEntity(vex);
            vex.setTarget(target);
            trackEntity(vex);
        }
    }

    private void tickSpiderWeb(Spider spider) {
        CompoundTag data = spider.getPersistentData();
        long now = level.getGameTime();
        if (now < data.getLongOr(TAG_WEB_NEXT, 0L)) {
            return;
        }
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            return;
        }
        LivingEntity target = spider.getTarget();
        if (!(target instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (spider.distanceToSqr(player) > 12.0D * 12.0D) {
            return;
        }
        // 玩家两格高碰撞箱中靠下的方块（脚部所在方块），不是玩家脚下方的支撑方块。
        BlockPos lowerHitbox = BlockPos.containing(player.getX(), player.getBoundingBox().minY, player.getZ());
        BlockState state = level.getBlockState(lowerHitbox);
        if (state.isAir() || state.canBeReplaced()) {
            level.setBlockAndUpdate(lowerHitbox, Blocks.COBWEB.defaultBlockState());
            data.putLong(TAG_WEB_NEXT, now + Math.max(20, BossConfig.TIDE_SPIDER_WEB_COOLDOWN_TICKS));
        }
    }

    // ------------------------------------------------------------------
    // 周围刷怪强化
    // ------------------------------------------------------------------

    private void tickAmbientSpawns(long gameTime) {
        int normal = Math.max(1, BossConfig.TIDE_AMBIENT_SPAWN_INTERVAL_TICKS);
        int emergencyInterval = Math.max(1, BossConfig.TIDE_AMBIENT_EMERGENCY_INTERVAL_TICKS);
        int interval = emergency ? Math.min(normal, emergencyInterval) : normal;
        if (gameTime < lastAmbientSpawn + interval) {
            return;
        }
        if (wave < 1) {
            return;
        }
        lastAmbientSpawn = gameTime;
        List<ServerPlayer> players = participants();
        if (players.isEmpty()) {
            return;
        }
        int count = emergency ? 3 : 2;
        if (wave >= 7) {
            count++;
        }
        for (int i = 0; i < count; i++) {
            ServerPlayer anchor = players.get(level.getRandom().nextInt(players.size()));
            double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
            double dist = 18.0D + level.getRandom().nextDouble() * 18.0D;
            int x = Mth.floor(anchor.getX() + Math.cos(angle) * dist);
            int z = Mth.floor(anchor.getZ() + Math.sin(angle) * dist);
            if (!level.hasChunksAt(x - 1, z - 1, x + 1, z + 1)) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            spawnAmbient(new BlockPos(x, y, z));
        }
    }

    private void spawnAmbient(BlockPos pos) {
        boolean phase3 = wave >= 7;
        int roll = level.getRandom().nextInt(10);
        EntityType<? extends Mob> type;
        if (roll < 3) {
            type = EntityType.ZOMBIE;
        } else if (roll < 5) {
            type = EntityType.SKELETON;
        } else if (roll < 7) {
            type = EntityType.SPIDER;
        } else if (roll < 9) {
            type = EntityType.CREEPER;
        } else {
            type = phase3 && level.getRandom().nextBoolean() ? EntityType.CAVE_SPIDER : EntityType.PHANTOM;
            if (type == EntityType.PHANTOM) {
                pos = pos.above(18 + level.getRandom().nextInt(8));
            }
        }
        boolean creeperType = type == EntityType.CREEPER;
        boolean ridePhantom = phase3 && (type == EntityType.ZOMBIE || creeperType)
                && level.getRandom().nextDouble() < 0.45D;
        // 闪电苦力怕直接以充能状态生成，不再先造普通苦力怕再靠闪电转化；权重已下调。
        double chargedChance = ridePhantom ? 0.25D : 0.10D;
        boolean charged = creeperType && phase3 && level.getRandom().nextDouble() < chargedChance;
        Mob mob = charged ? spawnChargedCreeper(pos) : spawnAt(type, pos);
        if (mob == null) {
            return;
        }
        finalizeMob(mob);
        if (mob instanceof Zombie || mob instanceof Skeleton) {
            equipUndead(mob, phase3);
        }
        if (mob instanceof Creeper) {
            mob.getPersistentData().putBoolean(TAG_CREEPER, true);
        }
        if (mob instanceof Spider spider) {
            mob.getPersistentData().putBoolean(TAG_SPIDER, true);
        }

        // 骑乘变体：骑乘幻翼的手持长矛僵尸 / 骑乘幻翼的苦力怕。
        if (ridePhantom) {
            BlockPos air = pos.above(16 + level.getRandom().nextInt(8));
            Phantom phantom = spawnAt(EntityType.PHANTOM, air);
            if (phantom != null) {
                finalizeMob(phantom);
                level.addFreshEntity(phantom);
                trackEntity(phantom);
                if (mob instanceof Zombie zombie) {
                    zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SPEAR));
                    zombie.setDropChance(EquipmentSlot.MAINHAND, 0.05F);
                }
                mob.snapTo(air.getX() + 0.5D, air.getY(), air.getZ() + 0.5D,
                        level.getRandom().nextFloat() * 360.0F, 0.0F);
                mob.startRiding(phantom, true, false);
            }
        }
        level.addFreshEntity(mob);
        trackEntity(mob);
    }

    private void equipUndead(Mob mob, boolean phase3) {
        double chance = phase3 ? 0.75D : 0.45D;
        if (level.getRandom().nextDouble() > chance) {
            return;
        }
        EquipmentSlot[] armorSlots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (EquipmentSlot slot : armorSlots) {
            if (level.getRandom().nextDouble() > 0.65D) {
                continue;
            }
            boolean diamond = phase3 && level.getRandom().nextDouble() < 0.3D;
            ItemStack piece = switch (slot) {
                case HEAD -> new ItemStack(diamond ? Items.DIAMOND_HELMET : Items.IRON_HELMET);
                case CHEST -> new ItemStack(diamond ? Items.DIAMOND_CHESTPLATE : Items.IRON_CHESTPLATE);
                case LEGS -> new ItemStack(diamond ? Items.DIAMOND_LEGGINGS : Items.IRON_LEGGINGS);
                default -> new ItemStack(diamond ? Items.DIAMOND_BOOTS : Items.IRON_BOOTS);
            };
            enchant(piece, Enchantments.PROTECTION, 1 + level.getRandom().nextInt(2));
            mob.setItemSlot(slot, piece);
            mob.setDropChance(slot, 0.03F);
        }
        ItemStack weapon = mob instanceof Skeleton
                ? new ItemStack(Items.BOW)
                : new ItemStack(level.getRandom().nextBoolean() ? Items.IRON_SWORD : Items.IRON_AXE);
        if (weapon.is(Items.BOW)) {
            enchant(weapon, Enchantments.POWER, 1 + level.getRandom().nextInt(3));
        } else {
            enchant(weapon, Enchantments.SHARPNESS, 1 + level.getRandom().nextInt(3));
        }
        mob.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        mob.setDropChance(EquipmentSlot.MAINHAND, 0.05F);
    }

    private @Nullable Creeper spawnChargedCreeper(BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:creeper");
        tag.putBoolean("powered", true);
        Entity loaded = EntityType.loadEntityRecursive(tag, level, EntitySpawnReason.EVENT, entity -> entity);
        if (!(loaded instanceof Creeper creeper)) {
            return null;
        }
        creeper.snapTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D,
                level.getRandom().nextFloat() * 360.0F, 0.0F);
        return creeper;
    }
}
