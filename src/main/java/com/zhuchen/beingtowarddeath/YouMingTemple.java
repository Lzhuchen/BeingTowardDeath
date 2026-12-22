package com.zhuchen.beingtowarddeath;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 「幽冥神殿」维度。
 *
 * <p>维度本身由数据文件定义：
 * <ul>
 *   <li>{@code data/beingtowarddeath/dimension/youming_temple.json}</li>
 *   <li>{@code data/beingtowarddeath/dimension_type/youming_temple.json}</li>
 *   <li>{@code data/beingtowarddeath/world_clock/youming_temple.json}</li>
 * </ul>
 *
 * <p>代码负责在出生点生成 50×100 黑曜石平台、将玩家传送到平台中间、
 * 禁止在该维度内放置与破坏方块，并维持永夜。
 */
public final class YouMingTemple {
    public static final String MOD_ID = BeingTowardDeath.MOD_ID;
    public static final String DIMENSION_ID = "youming_temple";
    public static final String DIMENSION_NAME = "幽冥神殿";

    public static final ResourceKey<Level> LEVEL_KEY =
            ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(MOD_ID, DIMENSION_ID));
    public static final ResourceKey<DimensionType> DIMENSION_TYPE_KEY =
            ResourceKey.create(Registries.DIMENSION_TYPE, Identifier.fromNamespaceAndPath(MOD_ID, DIMENSION_ID));
    public static final ResourceKey<WorldClock> CLOCK_KEY =
            ResourceKey.create(Registries.WORLD_CLOCK, Identifier.fromNamespaceAndPath(MOD_ID, DIMENSION_ID));

    /** 平台长度（X 轴方向，单位：方块）。 */
    public static final int PLATFORM_WIDTH = 50;
    /** 平台宽度（Z 轴方向，单位：方块）。 */
    public static final int PLATFORM_DEPTH = 100;
    /** 黑曜石平台所在高度；平台占据这一层 Y，玩家站在其上。 */
    public static final int PLATFORM_Y = 64;

    /** 长边侧黑曜石台阶宽度。 */
    public static final int EDGE_STAIR_WIDTH = 5;
    /** 长边侧台阶抬升高度。 */
    public static final int EDGE_STAIR_HEIGHT = 4;
    /** 长边侧台阶连接的抬升平台尺寸。 */
    public static final int RAISED_PLATFORM_SIZE = 5;

    /** 平台左下角（最小 X、最小 Z）。选择偏移使玩家位于平台中间。 */
    public static final int PLATFORM_MIN_X = -(PLATFORM_WIDTH / 2) + 1;
    public static final int PLATFORM_MAX_X = PLATFORM_WIDTH / 2;
    public static final int PLATFORM_MIN_Z = -(PLATFORM_DEPTH / 2) + 1;
    public static final int PLATFORM_MAX_Z = PLATFORM_DEPTH / 2;

    /** 玩家传送落点：平台中间、平台顶面上方一格。 */
    public static final double CENTER_X = 0.5D;
    public static final double CENTER_Y = PLATFORM_Y + 1.0D;
    public static final double CENTER_Z = 0.5D;
    public static final BlockPos SPAWN_POS = new BlockPos(0, PLATFORM_Y + 1, 0);

    /** 午夜（永夜固定时间）。 */
    public static final long MIDNIGHT_TICKS = 18_000L;

    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID + "/youming_temple");

    private YouMingTemple() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.register(YouMingTemple.class);
        NeoForge.EVENT_BUS.register(BossChallenge.class);
    }

    public static boolean isTemple(Level level) {
        return level != null && level.dimension().equals(LEVEL_KEY);
    }

    public static boolean isTemple(LevelAccessor level) {
        return level instanceof Level l && isTemple(l);
    }

    public static boolean isTemple(ResourceKey<Level> dimension) {
        return LEVEL_KEY.equals(dimension);
    }

    public static boolean isTemple(MinecraftServer server, ResourceKey<Level> dimension) {
        return LEVEL_KEY.equals(dimension) && server.getLevel(LEVEL_KEY) != null;
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        ServerLevel level = server.getLevel(LEVEL_KEY);
        if (level == null) {
            LOGGER.warn("未找到幽冥神殿维度：{}", LEVEL_KEY.identifier());
            return;
        }
        resetTemple(level);
    }

    /** 将玩家传送到幽冥神殿平台中间。 */
    public static void teleportToTemple(ServerPlayer player) {
        ServerLevel level = player.level().getServer().getLevel(LEVEL_KEY);
        if (level == null) {
            player.sendOverlayMessage(Component.translatable("message.beingtowarddeath.youming_temple.missing"));
            return;
        }
        teleportToTemple(player, level);
    }

    /** 将玩家传送到幽冥神殿平台中间。同一时间只允许一名挑战者。 */
    public static void teleportToTemple(ServerPlayer player, ServerLevel level) {
        if (isTemple(player.level())) {
            return;
        }
        if (!BossChallenge.tryEnter(player)) {
            player.sendOverlayMessage(Component.translatable("message.beingtowarddeath.youming_temple.occupied"));
            return;
        }
        resetTemple(level);
        player.teleportTo(level, CENTER_X, CENTER_Y, CENTER_Z,
                Set.of(), player.getYRot(), player.getXRot(), false);
        player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        // 离开神殿时立刻停止该玩家客户端上的战斗音乐。
        if (event.getEntity() instanceof ServerPlayer leaving
                && isTemple(event.getFrom()) && !isTemple(event.getTo())) {
            stopBossTheme(leaving);
        }
        if (!isTemple(event.getTo())) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!BossChallenge.tryEnter(player)) {
            ejectFromTemple(player);
            return;
        }
        ServerLevel level = player.level();
        resetTemple(level);

        if (isTemple(event.getFrom())) {
            return;
        }
        // 确保任何进入幽冥神殿的传送都落在平台中间。
        player.teleportTo(level, CENTER_X, CENTER_Y, CENTER_Z,
                Set.of(), player.getYRot(), player.getXRot(), false);
        player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
    }

    /** 玩家重连回到仍有幽冥之主的神殿时，立即续播战斗音乐，无需等待下一次循环。 */
    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(player.level() instanceof ServerLevel level)
                || !isTemple(level)) {
            return;
        }
        boolean active = findBosses(level).stream()
                .anyMatch(boss -> boss.getBossPhase() != BossPhase.DEFEATED);
        if (active) {
            playBossTheme(player);
        }
    }

    /** 进入幽冥神殿时重置维度初始状态：重建平台、清除非玩家实体、移除幽冥之主、恢复召唤祭坛、恢复永夜。 */
    public static void resetTemple(ServerLevel level) {
        stopBossTheme(level);
        clearNonPlayerEntities(level);
        buildPlatform(level);
        placeSummoningAltar(level);
        freezePermanentNight(level.getServer());
    }

    /** 在 5×5 抬升平台中央放置召唤祭坛；不自动生成幽冥之主。 */
    public static void placeSummoningAltar(ServerLevel level) {
        BlockPos pos = getSummoningAltarPos(level);
        level.setBlock(pos, BeingTowardDeath.SUMMONING_ALTAR.get().defaultBlockState(), 3);
    }

    /** 召唤祭坛位置：5×5 抬升平台中央上方，保留下方黑曜石支撑。 */
    public static BlockPos getSummoningAltarPos(ServerLevel level) {
        int zMin = PLATFORM_MIN_Z + PLATFORM_DEPTH / 2 - EDGE_STAIR_WIDTH / 2;
        int raisedMinX = PLATFORM_MAX_X + EDGE_STAIR_HEIGHT;
        int raisedMinZ = zMin;
        int raisedY = PLATFORM_Y + EDGE_STAIR_HEIGHT;
        // 5×5 平台中央；用于放置召唤祭坛。
        return new BlockPos(raisedMinX + RAISED_PLATFORM_SIZE / 2, raisedY + 1, raisedMinZ + RAISED_PLATFORM_SIZE / 2);
    }

    /** 由挑战者生成幽冥之主；神殿内同时只能存在一个幽冥之主。 */
    public static void spawnYouMingKing(ServerLevel level, BlockPos pos, ServerPlayer summoner) {
        if (!findBosses(level).isEmpty()) {
            summoner.sendOverlayMessage(Component.translatable("message.beingtowarddeath.youming_temple.boss_exists"));
            return;
        }
        spawnYouMingKing(level, pos, summoner.getUUID());
    }

    /** 仪式结束时按记录的召唤者 UUID 生成幽冥之主；召唤者离线时 Boss 仍会生成。 */
    public static void spawnYouMingKing(ServerLevel level, BlockPos pos, @Nullable UUID summoner) {
        if (!findBosses(level).isEmpty() || summoner == null) {
            return;
        }
        YouMingBossEntity king = BeingTowardDeath.YOU_MING_BOSS.get().create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        if (king == null) {
            LOGGER.warn("无法创建幽冥之主实体");
            return;
        }
        king.snapTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
        king.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        king.setOnGround(true);
        king.setHealth(king.getMaxHealth());
        king.setSummoner(summoner);
        level.addFreshEntity(king);
        playBossTheme(level);
    }

    /** 在神殿中央播放幽冥之主战斗音乐；固定 200 格范围，受客户端「音乐」音量控制。 */
    public static void playBossTheme(ServerLevel level) {
        // 先停掉正在播放的原版背景音乐，避免与 Boss 战音乐叠在一起。
        stopVanillaMusic(level);
        level.playSound(null, CENTER_X, PLATFORM_Y + 1.0D, CENTER_Z,
                BeingTowardDeath.YOUMING_BOSS_THEME.get(), SoundSource.MUSIC, 1.0F, 1.0F);
    }

    /** 只向指定玩家播放战斗音乐（用于重连后立即续播，不必等下一次循环）。 */
    public static void playBossTheme(ServerPlayer player) {
        player.connection.send(new ClientboundSoundPacket(
                BeingTowardDeath.YOUMING_BOSS_THEME, SoundSource.MUSIC,
                CENTER_X, PLATFORM_Y + 1.0D, CENTER_Z, 1.0F, 1.0F,
                player.getRandom().nextLong()));
    }

    /** 停止当前正在播放的原版背景音乐（游戏 / 创造模式音乐）。 */
    private static void stopVanillaMusic(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            player.connection.send(new ClientboundStopSoundPacket(
                    Identifier.withDefaultNamespace("music.game"), SoundSource.MUSIC));
            player.connection.send(new ClientboundStopSoundPacket(
                    Identifier.withDefaultNamespace("music.creative"), SoundSource.MUSIC));
        }
    }

    /** 循环播放时由 Boss 调用；玩家离开神殿、Boss 死亡或挑战结束时停止。 */
    public static void stopBossTheme(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            stopBossTheme(player);
        }
    }

    /** 停止指定玩家的战斗音乐（用于玩家离开神殿维度、已不在 level.players() 中的情况）。 */
    public static void stopBossTheme(ServerPlayer player) {
        player.connection.send(new ClientboundStopSoundPacket(
                BeingTowardDeath.YOUMING_BOSS_THEME_ID, SoundSource.MUSIC));
    }

    public static List<YouMingBossEntity> findBosses(ServerLevel level) {
        List<YouMingBossEntity> bosses = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof YouMingBossEntity boss && !boss.isRemoved()) {
                bosses.add(boss);
            }
        }
        return bosses;
    }

    /** 把玩家送离幽冥神殿（回到个人重生点）。用于挑战被占用或非召唤者被清场。 */
    public static void teleportOutOfTemple(ServerPlayer player, @Nullable String messageKey) {
        MinecraftServer server = player.level().getServer();
        var respawnData = server.overworld().getRespawnData();
        ServerLevel respawnLevel = server.getLevel(respawnData.dimension());
        if (respawnLevel == null || isTemple(respawnLevel)) {
            respawnLevel = server.overworld();
        }
        BlockPos spawn = respawnData.pos();
        player.teleportTo(respawnLevel, spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D,
                Set.of(), player.getYRot(), player.getXRot(), false);
        if (messageKey != null) {
            player.sendOverlayMessage(Component.translatable(messageKey));
        }
    }

    /** 挑战被占用时，把玩家送回世界出生点。 */
    private static void ejectFromTemple(ServerPlayer player) {
        teleportOutOfTemple(player, "message.beingtowarddeath.youming_temple.occupied");
    }

    /** 过渡阶段禁止登上台阶与小平台的区域（X 为 26..33，Z 为 -1..3）。 */
    private static boolean isRestrictedRaisedArea(double x, double z) {
        int minX = PLATFORM_MAX_X + 1;
        int maxX = PLATFORM_MAX_X + EDGE_STAIR_HEIGHT + RAISED_PLATFORM_SIZE - 1;
        int minZ = PLATFORM_MIN_Z + PLATFORM_DEPTH / 2 - EDGE_STAIR_WIDTH / 2;
        int maxZ = minZ + EDGE_STAIR_WIDTH - 1;
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        return bx >= minX && bx <= maxX && bz >= minZ && bz <= maxZ;
    }

    /** 每 15 秒给神殿内玩家随机一种一级「之触」；过渡阶段禁止登上台阶与小平台。 */
    @SubscribeEvent
    public static void onTemplePlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isTemple(player.level())) {
            return;
        }
        ServerLevel level = player.level();
        if (player.tickCount % BossConfig.ENVIRONMENT_INTERVAL_TICKS == 0) {
            BossArena.randomEnvironmentEffect(player, player.getRandom());
        }
        if (isRestrictedRaisedArea(player.getX(), player.getZ())) {
            boolean trial = findBosses(level).stream()
                    .anyMatch(boss -> boss.getBossPhase() == BossPhase.TRANSITION);
            if (trial) {
                player.teleportTo(level, CENTER_X, CENTER_Y, CENTER_Z, Set.of(), player.getYRot(), player.getXRot(), false);
                player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            }
        }
    }

    /** 清除幽冥神殿内除玩家外的所有实体，包括生物与掉落物。 */
    public static void clearNonPlayerEntities(ServerLevel level) {
        java.util.List<Entity> toClear = new java.util.ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof Player)) {
                toClear.add(entity);
            }
        }
        for (Entity entity : toClear) {
            if (entity.isRemoved()) {
                continue;
            }
            if (entity instanceof net.minecraft.world.entity.Mob mob) {
                FrozenMobs.release(mob);
            }
            entity.discard();
        }
    }

    /** 在出生点生成 50×100 的黑曜石平台。 */
    public static void buildPlatform(ServerLevel level) {
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = PLATFORM_MIN_X; x <= PLATFORM_MAX_X; x++) {
            for (int z = PLATFORM_MIN_Z; z <= PLATFORM_MAX_Z; z++) {
                BlockPos pos = new BlockPos(x, PLATFORM_Y, z);
                level.setBlock(pos, obsidian, 3);
                // 清理平台上方，确保玩家站在中间且不被卡住。
                if (!level.getBlockState(pos.above()).isAir()) {
                    level.setBlock(pos.above(), air, 3);
                }
                if (!level.getBlockState(pos.above(2)).isAir()) {
                    level.setBlock(pos.above(2), air, 3);
                }
            }
        }
        buildEdgeStairs(level, obsidian, air);
    }

    /**
     * 在 +X 长边中央添加一段五格宽、抬升五格高的黑曜石台阶，连接 5×5 黑曜石平台。
     */
    public static void buildEdgeStairs(ServerLevel level, BlockState obsidian, BlockState air) {
        int zMin = PLATFORM_MIN_Z + PLATFORM_DEPTH / 2 - EDGE_STAIR_WIDTH / 2; // 长边中央，五格宽
        int zMax = zMin + EDGE_STAIR_WIDTH - 1;
        int edgeX = PLATFORM_MAX_X;

        // 五格宽、五格高的台阶；每一级向外伸一格。
        for (int step = 1; step <= EDGE_STAIR_HEIGHT; step++) {
            int x = edgeX + step;
            int y = PLATFORM_Y + step;
            for (int z = zMin; z <= zMax; z++) {
                BlockPos pos = new BlockPos(x, y, z);
                level.setBlock(pos, obsidian, 3);
                if (!level.getBlockState(pos.above()).isAir()) {
                    level.setBlock(pos.above(), air, 3);
                }
                if (!level.getBlockState(pos.above(2)).isAir()) {
                    level.setBlock(pos.above(2), air, 3);
                }
            }
        }

        // 台阶顶部连接 5×5 抬升平台。
        int raisedY = PLATFORM_Y + EDGE_STAIR_HEIGHT;
        int raisedMinX = edgeX + EDGE_STAIR_HEIGHT;
        int raisedMaxX = raisedMinX + RAISED_PLATFORM_SIZE - 1;
        int raisedMinZ = zMin;
        int raisedMaxZ = raisedMinZ + RAISED_PLATFORM_SIZE - 1;
        for (int x = raisedMinX; x <= raisedMaxX; x++) {
            for (int z = raisedMinZ; z <= raisedMaxZ; z++) {
                BlockPos pos = new BlockPos(x, raisedY, z);
                level.setBlock(pos, obsidian, 3);
                if (!level.getBlockState(pos.above()).isAir()) {
                    level.setBlock(pos.above(), air, 3);
                }
                if (!level.getBlockState(pos.above(2)).isAir()) {
                    level.setBlock(pos.above(2), air, 3);
                }
            }
        }
    }

    /** Boss 死亡：在小平台中央 3×3 区域用折跃门外观传送门替换原有黑曜石。 */
    public static void placeReturnPortal(ServerLevel level) {
        BlockPos altarPos = getSummoningAltarPos(level);
        int centerX = altarPos.getX();
        int centerZ = altarPos.getZ();
        int platformY = altarPos.getY() - 1;
        BlockState returnPortal = BeingTowardDeath.RETURN_PORTAL.get().defaultBlockState();
        for (int x = centerX - 1; x <= centerX + 1; x++) {
            for (int z = centerZ - 1; z <= centerZ + 1; z++) {
                level.setBlock(new BlockPos(x, platformY, z), returnPortal, 3);
            }
        }
    }

    /** 维持幽冥神殿永夜：专用时钟固定在午夜并暂停。 */
    public static void freezePermanentNight(MinecraftServer server) {
        Registry<WorldClock> clocks = server.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK);
        Holder.Reference<WorldClock> clock = clocks.getOrThrow(CLOCK_KEY);
        server.clockManager().setTotalTicks(clock, MIDNIGHT_TICKS);
        server.clockManager().setPaused(clock, true);
    }

    /** 用死灵之心右键幽冥神殿召唤祭坛：消耗 1 个，祭坛进入仪式状态，结束后消失并生成幽冥之主。每次进入会恢复祭坛并移除幽冥之主。生命碎片不再能召唤。 */
    @SubscribeEvent
    public static void onLifeFragmentSummoningAltar(PlayerInteractEvent.RightClickBlock event) {
        BlockState altarState = event.getLevel().getBlockState(event.getPos());
        if (event.getLevel().isClientSide()
                || !isTemple(event.getLevel())
                || !(event.getEntity() instanceof ServerPlayer player)
                || !event.getItemStack().is(BeingTowardDeath.DEATH_HEART.get())
                || !altarState.is(BeingTowardDeath.SUMMONING_ALTAR.get())) {
            return;
        }
        ServerLevel level = event.getLevel() instanceof ServerLevel serverLevel ? serverLevel : null;
        if (level == null) {
            return;
        }
        event.setCanceled(true);
        if (altarState.getValue(SummoningAltarBlock.ACTIVATED)) {
            player.sendOverlayMessage(Component.translatable(
                    "message.beingtowarddeath.youming_temple.altar_charging"));
            return;
        }
        if (!BossChallenge.isChallenger(player)) {
            return;
        }
        if (!findBosses(level).isEmpty()) {
            player.sendOverlayMessage(Component.translatable("message.beingtowarddeath.youming_temple.boss_exists"));
            return;
        }
        if (!SummoningAltarBlock.startRitual(level, event.getPos(), player)) {
            return;
        }
        event.getItemStack().shrink(1);
        player.sendOverlayMessage(Component.translatable(
                "message.beingtowarddeath.youming_temple.altar_charging"));
    }

    /** 幽冥神殿内不可设置重生点；玩家已有重生点不受影响。 */
    @SubscribeEvent
    public static void onPlayerSetSpawn(PlayerSetSpawnEvent event) {
        if (isTemple(event.getSpawnLevel())) {
            event.setCanceled(true);
        }
    }

    // 不可破坏方块
    @SubscribeEvent
    public static void onBlockBreak(BreakBlockEvent event) {
        if (!isTemple(event.getLevel())) {
            return;
        }
        event.setCanceled(true);
        event.setNotifyClient(true);
    }

    // 不可放置方块
    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!isTemple(event.getLevel())) {
            return;
        }
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEntityMultiPlace(BlockEvent.EntityMultiPlaceEvent event) {
        if (!isTemple(event.getLevel())) {
            return;
        }
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFluidPlace(BlockEvent.FluidPlaceBlockEvent event) {
        if (!isTemple(event.getLevel())) {
            return;
        }
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBlockToolModification(BlockEvent.BlockToolModificationEvent event) {
        if (!isTemple(event.getLevel())) {
            return;
        }
        event.setCanceled(true);
    }

    // 水桶/岩浆桶等流体放置也算放置方块，禁止。
    @SubscribeEvent
    public static void onBucketPlace(PlayerInteractEvent.RightClickBlock event) {
        if (!isTemple(event.getLevel())) {
            return;
        }
        if (event.getItemStack().getItem() instanceof net.minecraft.world.item.BucketItem) {
            event.setCanceled(true);
        }
    }

    // 防止爆炸等途径破坏平台。
    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!isTemple(event.getLevel())) {
            return;
        }
        event.getAffectedBlocks().clear();
    }
}
