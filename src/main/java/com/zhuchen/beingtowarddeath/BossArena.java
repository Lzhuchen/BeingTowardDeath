package com.zhuchen.beingtowarddeath;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 幽冥神殿大平台的场地逻辑：安全区域、场地攻击物、伤害辅助与「之触」奖励。
 *
 * <p>所有方法仅在服务器端调用。
 */
public final class BossArena {
    /** 安全区域：边长 {@link BossConfig#AOE_ZONE_SIZE} 的立方体，记录最小角坐标。 */
    public record Zone(int minX, int minY, int minZ) {
        public boolean contains(double x, double y, double z) {
            int size = BossConfig.AOE_ZONE_SIZE;
            int bx = (int) Math.floor(x);
            int by = (int) Math.floor(y);
            int bz = (int) Math.floor(z);
            return bx >= minX && bx < minX + size
                    && by >= minY && by < minY + size
                    && bz >= minZ && bz < minZ + size;
        }
    }

    private BossArena() {
    }

    /** 大平台上随机一点（平台顶面上方）。 */
    public static Vec3 randomPlatformPos(RandomSource random, double y) {
        double x = YouMingTemple.PLATFORM_MIN_X + random.nextDouble() * (YouMingTemple.PLATFORM_MAX_X - YouMingTemple.PLATFORM_MIN_X + 1);
        double z = YouMingTemple.PLATFORM_MIN_Z + random.nextDouble() * (YouMingTemple.PLATFORM_MAX_Z - YouMingTemple.PLATFORM_MIN_Z + 1);
        return new Vec3(x, y, z);
    }

    /** 在大平台上随机选择互不重叠的立方体安全区域（X/Z 方向上不重叠）。 */
    public static List<Zone> pickZones(RandomSource random, int count) {
        int size = BossConfig.AOE_ZONE_SIZE;
        int minXRange = YouMingTemple.PLATFORM_MAX_X - YouMingTemple.PLATFORM_MIN_X + 1 - size;
        int minZRange = YouMingTemple.PLATFORM_MAX_Z - YouMingTemple.PLATFORM_MIN_Z + 1 - size;
        int baseY = YouMingTemple.PLATFORM_Y + 1;
        List<Zone> zones = new ArrayList<>();
        for (int attempt = 0; attempt < 400 && zones.size() < count; attempt++) {
            Zone candidate = new Zone(
                    YouMingTemple.PLATFORM_MIN_X + random.nextInt(Math.max(1, minXRange + 1)),
                    baseY,
                    YouMingTemple.PLATFORM_MIN_Z + random.nextInt(Math.max(1, minZRange + 1)));
            boolean overlaps = zones.stream().anyMatch(zone ->
                    Math.abs(zone.minX() - candidate.minX()) < size && Math.abs(zone.minZ() - candidate.minZ()) < size);
            if (!overlaps) {
                zones.add(candidate);
            }
        }
        return zones;
    }

    /**
     * 以绿色粒子勾勒安全区的 7×7×7 立体边界：底、中、顶三道水平方框，每道每条边 10 个粒子点，
     * 并用四条竖直棱把它们连成立方体。
     */
    public static void showZones(ServerLevel level, List<Zone> zones) {
        DustParticleOptions green = new DustParticleOptions(0x00FF00, 1.0F);
        int size = BossConfig.AOE_ZONE_SIZE;
        for (Zone zone : zones) {
            double baseY = zone.minY() + 0.05D;
            for (int layer = 0; layer <= 2; layer++) {
                double y = baseY + size * layer / 2.0D;
                horizontalFrame(level, green, zone.minX(), zone.minZ(), y, size);
            }
            for (int i = 0; i < 10; i++) {
                double y = baseY + size * i / 9.0D;
                level.sendParticles(green, zone.minX(), y, zone.minZ(), 1, 0, 0, 0, 0);
                level.sendParticles(green, zone.minX() + size, y, zone.minZ(), 1, 0, 0, 0, 0);
                level.sendParticles(green, zone.minX(), y, zone.minZ() + size, 1, 0, 0, 0, 0);
                level.sendParticles(green, zone.minX() + size, y, zone.minZ() + size, 1, 0, 0, 0, 0);
            }
        }
    }

    /** 单层水平方框：每条边采样 10 个粒子点。 */
    private static void horizontalFrame(ServerLevel level, DustParticleOptions green,
                                        int minX, int minZ, double y, int size) {
        for (int i = 0; i < 10; i++) {
            double t = size * i / 9.0D;
            double x = minX + t;
            double z = minZ + t;
            level.sendParticles(green, x, y, minZ, 1, 0, 0, 0, 0);
            level.sendParticles(green, x, y, minZ + size, 1, 0, 0, 0, 0);
            level.sendParticles(green, minX, y, z, 1, 0, 0, 0, 0);
            level.sendParticles(green, minX + size, y, z, 1, 0, 0, 0, 0);
        }
    }

    /**
     * 场地攻击：在大平台上空随机位置向下发射一枚攻击物。
     * 权重 3:2:1:1 — 箭矢、药水箭、药水、投掷物（药水与投掷物涵盖全部类型）。
     */
    public static void spawnFieldProjectile(ServerLevel level, RandomSource random) {
        Vec3 pos = randomPlatformPos(random, YouMingTemple.PLATFORM_Y + 16.0D);
        int total = BossConfig.FIELD_WEIGHT_ARROW + BossConfig.FIELD_WEIGHT_TIPPED_ARROW
                + BossConfig.FIELD_WEIGHT_POTION + BossConfig.FIELD_WEIGHT_PROJECTILE;
        int roll = random.nextInt(total);
        if ((roll -= BossConfig.FIELD_WEIGHT_ARROW) < 0) {
            BossFieldArrow arrow = new BossFieldArrow(level, pos.x, pos.y, pos.z, new ItemStack(Items.ARROW));
            arrow.shoot(0.0D, -1.0D, 0.0D, 1.6F, 0.0F);
            level.addFreshEntity(arrow);
        } else if ((roll -= BossConfig.FIELD_WEIGHT_TIPPED_ARROW) < 0) {
            Optional<Holder.Reference<Potion>> potion = randomPotion(random);
            if (potion.isEmpty()) {
                return;
            }
            BossFieldArrow arrow = new BossFieldArrow(level, pos.x, pos.y, pos.z,
                    PotionContents.createItemStack(Items.TIPPED_ARROW, potion.get()));
            arrow.shoot(0.0D, -1.0D, 0.0D, 1.6F, 0.0F);
            level.addFreshEntity(arrow);
        } else if ((roll -= BossConfig.FIELD_WEIGHT_POTION) < 0) {
            Optional<Holder.Reference<Potion>> potion = randomPotion(random);
            if (potion.isEmpty()) {
                return;
            }
            ThrownSplashPotion splash = new ThrownSplashPotion(level, pos.x, pos.y, pos.z,
                    PotionContents.createItemStack(Items.SPLASH_POTION, potion.get()));
            splash.shoot(0.0D, -1.0D, 0.0D, 1.0F, 0.0F);
            level.addFreshEntity(splash);
        } else {
            ModProjectile projectile = new ModProjectile(BeingTowardDeath.MOD_PROJECTILE.get(),
                    pos.x, pos.y, pos.z, level,
                    new ItemStack(BeingTowardDeath.PROJECTILE_ITEMS.get(random.nextInt(BeingTowardDeath.PROJECTILE_ITEMS.size())).get()));
            projectile.shoot(0.0D, -1.0D, 0.0D, 1.2F, 0.0F);
            level.addFreshEntity(projectile);
        }
    }

    private static Optional<Holder.Reference<Potion>> randomPotion(RandomSource random) {
        return BuiltInRegistries.POTION.getRandom(random);
    }

    /** 随机一种非灰色护盾对应的伤害类型（用于第一阶段「随机类型伤害」）。 */
    public static ResourceKey<DamageType> randomColoredType(RandomSource random) {
        return ShieldType.COLORED.get(random.nextInt(ShieldType.COLORED.size())).primaryKey();
    }

    /** 从 Minecraft 与模组注册的全部伤害类型中随机选择一种。 */
    public static ResourceKey<DamageType> randomDamageType(ServerLevel level, RandomSource random) {
        Registry<DamageType> registry = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE);
        return registry.getRandom(random)
                .map(Holder.Reference::key)
                .orElse(DamageTypes.GENERIC);
    }

    public static void hurt(ServerLevel level, LivingEntity cause, LivingEntity target, ResourceKey<DamageType> type, float amount) {
        if (amount <= 0.0F || target.isRemoved()) {
            return;
        }
        target.hurtServer(level, BeingTowardDeath.source(level, type, cause), amount);
    }

    /** 玩家躲过大范围攻击：获得全部 11 种「之触」一级效果，持续 5 分钟。 */
    public static void rewardSafe(ServerPlayer player) {
        for (var effect : BeingTowardDeath.TOUCH_EFFECTS) {
            player.addEffect(new MobEffectInstance(effect, BossConfig.REWARD_TICKS, 0));
        }
    }

    /** 神殿环境效果：随机一种一级「之触」，持续 10 秒。 */
    public static void randomEnvironmentEffect(ServerPlayer player, RandomSource random) {
        var effect = BeingTowardDeath.TOUCH_EFFECTS.get(random.nextInt(BeingTowardDeath.TOUCH_EFFECTS.size()));
        player.addEffect(new MobEffectInstance(effect, BossConfig.ENVIRONMENT_EFFECT_TICKS, 0));
    }

    /** 冲击波的视觉效果。 */
    public static void shockwave(ServerLevel level, Vec3 center) {
        level.sendParticles(ParticleTypes.SONIC_BOOM, center.x, center.y + 1.0D, center.z, 1, 0, 0, 0, 0);
    }
}
