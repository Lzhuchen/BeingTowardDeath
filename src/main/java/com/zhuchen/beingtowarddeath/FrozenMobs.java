package com.zhuchen.beingtowarddeath;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class FrozenMobs {
    private static final int RELEASE_GRACE_TICKS = 4;
    private static final Map<UUID, FrozenData> FROZEN = new HashMap<>();
    private static final Map<UUID, Mob> OWNED = new HashMap<>();
    private static final Map<UUID, Integer> MISSING = new HashMap<>();

    private FrozenMobs() {
    }

    public record FrozenData(Mob mob, UUID owner, double x, double y, double z,
                             boolean previousNoAi, boolean previousNoGravity) {
    }

    public static boolean isFrozen(LivingEntity entity) {
        return entity != null && FROZEN.containsKey(entity.getUUID());
    }

    public static FrozenData get(LivingEntity entity) {
        return entity == null ? null : FROZEN.get(entity.getUUID());
    }

    public static void updateTarget(Player player, Mob target) {
        UUID playerId = player.getUUID();
        Mob current = OWNED.get(playerId);

        if (target == null || !target.isAlive() || target.level() != player.level()) {
            int missing = MISSING.merge(playerId, 1, Integer::sum);
            if (current != null && missing >= RELEASE_GRACE_TICKS) {
                release(current);
                OWNED.remove(playerId);
                MISSING.remove(playerId);
            }
            return;
        }

        MISSING.remove(playerId);
        if (current == target) {
            enforce(target);
            return;
        }

        if (current != null) {
            release(current);
        }

        FrozenData existing = FROZEN.get(target.getUUID());
        if (existing != null && !existing.owner().equals(playerId)) {
            OWNED.remove(playerId);
            return;
        }

        freeze(target, player);
        OWNED.put(playerId, target);
        enforce(target);
    }

    public static void releaseOwnedBy(Player player) {
        UUID playerId = player.getUUID();
        Mob current = OWNED.remove(playerId);
        if (current != null) {
            release(current);
        }
        MISSING.remove(playerId);

        Iterator<Map.Entry<UUID, FrozenData>> iterator = FROZEN.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, FrozenData> entry = iterator.next();
            if (entry.getValue().owner().equals(playerId)) {
                Mob mob = entry.getValue().mob();
                iterator.remove();
                mob.setNoAi(entry.getValue().previousNoAi());
                mob.setNoGravity(entry.getValue().previousNoGravity());
                mob.getNavigation().stop();
                mob.setDeltaMovement(0.0D, 0.0D, 0.0D);
            }
        }
    }

    public static void release(Mob mob) {
        if (mob == null) {
            return;
        }
        FrozenData data = FROZEN.remove(mob.getUUID());
        if (data != null) {
            mob.setNoAi(data.previousNoAi());
            mob.setNoGravity(data.previousNoGravity());
            mob.getNavigation().stop();
            mob.setDeltaMovement(0.0D, 0.0D, 0.0D);
        }
        OWNED.entrySet().removeIf(entry -> entry.getValue() == mob);
    }

    public static void releaseAll() {
        for (FrozenData data : FROZEN.values()) {
            Mob mob = data.mob();
            mob.setNoAi(data.previousNoAi());
            mob.setNoGravity(data.previousNoGravity());
            mob.getNavigation().stop();
            mob.setDeltaMovement(0.0D, 0.0D, 0.0D);
        }
        FROZEN.clear();
        OWNED.clear();
        MISSING.clear();
    }

    private static void freeze(Mob mob, Player owner) {
        if (!FROZEN.containsKey(mob.getUUID())) {
            FROZEN.put(mob.getUUID(), new FrozenData(
                    mob, owner.getUUID(), mob.getX(), mob.getY(), mob.getZ(),
                    mob.isNoAi(), mob.isNoGravity()));
        }
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.getNavigation().stop();
        mob.setTarget(null);
        mob.setDeltaMovement(0.0D, 0.0D, 0.0D);
    }

    public static void enforceFrozen(Mob mob) {
        enforce(mob);
    }

    private static void enforce(Mob mob) {
        FrozenData data = FROZEN.get(mob.getUUID());
        if (data == null) {
            return;
        }
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.getNavigation().stop();
        mob.setTarget(null);
        mob.setDeltaMovement(0.0D, 0.0D, 0.0D);
        if (mob.distanceToSqr(data.x(), data.y(), data.z()) > 0.0001D) {
            mob.teleportTo(data.x(), data.y(), data.z());
        }
    }
}
