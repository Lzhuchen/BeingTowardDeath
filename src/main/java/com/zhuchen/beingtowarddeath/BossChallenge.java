package com.zhuchen.beingtowarddeath;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.UUID;

/**
 * 幽冥神殿单人挑战管理。
 *
 * <p>同一时间只允许一名挑战者（记录 UUID）。挑战者退出游戏、离开神殿或死亡时挑战结束并重置神殿；
 * 挑战者重新进入视为一次新的挑战，不保留退出前的 Boss 血量、阶段、召唤怪物与战斗进度。
 *
 * <p>TODO：挑战者死亡、离开神殿时的结算（失败奖励、Boss 是否保留）待开发者确认，当前仅重置。
 */
public final class BossChallenge {
    private static UUID challenger;

    private BossChallenge() {
    }

    /** 尝试让玩家进入神殿。已有其他挑战者在神殿内时返回 {@code false}。 */
    public static boolean tryEnter(ServerPlayer player) {
        UUID uuid = player.getUUID();
        if (challenger == null || challenger.equals(uuid)) {
            challenger = uuid;
            return true;
        }
        ServerPlayer current = player.level().getServer().getPlayerList().getPlayer(challenger);
        if (current == null || !YouMingTemple.isTemple(current.level())) {
            challenger = uuid;
            return true;
        }
        return false;
    }

    public static boolean isChallenger(Player player) {
        return challenger != null && challenger.equals(player.getUUID());
    }

    public static boolean isOccupied() {
        return challenger != null;
    }

    /** 结束当前挑战并重置神殿（移除 Boss、召唤物与掉落物，恢复平台与召唤祭坛）。 */
    public static void end(MinecraftServer server) {
        challenger = null;
        ServerLevel temple = server.getLevel(YouMingTemple.LEVEL_KEY);
        if (temple != null) {
            YouMingTemple.resetTemple(temple);
        }
    }

    /** 过渡阶段召唤生物：不伤害 Boss / 同伴。 */
    @SubscribeEvent
    public static void onTransitionWaveDamage(LivingIncomingDamageEvent event) {
        if (event.isCanceled() || !(event.getEntity().level() instanceof ServerLevel level) || !YouMingTemple.isTemple(level)) {
            return;
        }
        LivingEntity target = event.getEntity();
        DamageSource damageSource = event.getSource();
        Entity sourceEntity = damageSource.getEntity();
        Entity directEntity = damageSource.getDirectEntity();
        for (YouMingBossEntity boss : YouMingTemple.findBosses(level)) {
            if (boss.getBossPhase() != BossPhase.TRANSITION) {
                continue;
            }
            boolean waveSource = boss.isWaveMob(sourceEntity) || boss.isWaveMob(directEntity);
            if (waveSource && (target == boss || boss.isWaveMob(target))) {
                event.setCanceled(true);
                return;
            }
        }
    }

    /** 过渡阶段召唤生物：清理 Boss / 同伴目标，限制在大平台范围。 */
    @SubscribeEvent
    public static void onTransitionWaveTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()
                || !(mob.level() instanceof ServerLevel level) || !YouMingTemple.isTemple(level)) {
            return;
        }
        for (YouMingBossEntity boss : YouMingTemple.findBosses(level)) {
            if (boss.getBossPhase() == BossPhase.TRANSITION && boss.isWaveMob(mob)) {
                boss.restrictWaveMob(mob);
                return;
            }
        }
    }

    /** 玩家重新登录时，若最后所在位置仍在幽冥神殿，传回个人重生点。 */
    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && YouMingTemple.isTemple(player.level())) {
            BeingTowardDeath.teleportToRespawn(player);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isChallenger(player)) {
            end(player.level().getServer());
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && YouMingTemple.isTemple(event.getFrom())
                && !YouMingTemple.isTemple(event.getTo())
                && isChallenger(player)) {
            end(player.level().getServer());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onChallengerDeath(LivingDeathEvent event) {
        if (event.isCanceled()
                || !(event.getEntity() instanceof ServerPlayer player)
                || !YouMingTemple.isTemple(player.level())
                || !isChallenger(player)) {
            return;
        }
        end(player.level().getServer());
    }
}
