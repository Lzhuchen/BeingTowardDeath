package com.zhuchen.beingtowarddeath;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.PowerParticleOption;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/**
 * 精英怪物：
 * <ul>
 *   <li>难度决定生成概率，默认简单 5%、普通 10%、困难 15%；</li>
 *   <li>对非免疫伤害额外减免 10%～20%（随机）；</li>
 *   <li>必定免疫一种伤害，之后按 10%、1%、0.1%... 的概率追加免疫；</li>
 *   <li>攻击额外造成一次随机免疫类型 10% 的伤害；</li>
 *   <li>按主免疫类型概率触发对应结晶特殊攻击；</li>
 *   <li>按所有免疫类型持续散发可区分的粒子。</li>
 * </ul>
 *
 * <p>所有逻辑仅在服务端执行。精英标记写入实体持久数据，随存档保存。
 * 概率、减伤范围与追加伤害比例可通过 {@link BossConfig} 对应的 common config 调整。
 */
public final class EliteMonster {
    private static final String TAG_ELITE = "beingtowarddeath:elite";
    private static final String TAG_CHECKED = "beingtowarddeath:elite_checked";
    private static final String TAG_REDUCTION = "beingtowarddeath:elite_reduction";
    private static final String TAG_PRIMARY = "beingtowarddeath:elite_primary";
    private static final String TAG_IMMUNITIES = "beingtowarddeath:elite_immunities";
    private static final String TAG_SPECIAL_PROJECTILE = "beingtowarddeath:elite_special_projectile";

    private static final int PARTICLE_INTERVAL = 10;

    /** 特殊攻击触发爆炸时防止爆炸伤害再次触发追加伤害 / 特殊攻击。 */
    private static final ThreadLocal<Boolean> APPLYING_SPECIAL = ThreadLocal.withInitial(() -> false);

    private EliteMonster() {
    }

    /**
     * 精英怪物的持久数据。
     *
     * <p>{@code immunities} 中的所有类型都会参与粒子显示与攻击追加伤害；
     * {@code primary} 表示第一个被选中的类型，同时用于旧存档兼容与稳定的显示顺序。
     */
    public record Data(float reduction, ShieldType primary, List<ShieldType> immunities) {
        public boolean immuneTo(DamageSource source) {
            for (ShieldType type : immunities) {
                if (type.matches(source)) {
                    return true;
                }
            }
            return false;
        }
    }

    /** 怪物首次加入世界时决定是否精英化；同一实体只判定一次。 */
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.isCanceled()
                || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof Monster mob)
                || mob instanceof YouMingBossEntity) {
            return;
        }
        CompoundTag nbt = mob.getPersistentData();
        if (nbt.getBooleanOr(TAG_CHECKED, false)) {
            return;
        }
        nbt.putBoolean(TAG_CHECKED, true);
        // 旧存档中已经存在的怪物不补判定，避免读档时整片生物突然精英化。
        if (event.loadedFromDisk()) {
            return;
        }
        double chance = switch (level.getDifficulty()) {
            case PEACEFUL -> 0.0D;
            case EASY -> BossConfig.ELITE_EASY_CHANCE;
            case NORMAL -> BossConfig.ELITE_NORMAL_CHANCE;
            case HARD -> BossConfig.ELITE_HARD_CHANCE;
        };
        if (mob.getRandom().nextDouble() >= clampChance(chance)) {
            return;
        }
        apply(mob, randomData(mob.getRandom()));
    }

    /** 按当前配置随机生成一份精英数据（主免疫、追加免疫与减伤）。 */
    public static Data randomData(RandomSource random) {
        ShieldType primary = ShieldType.COLORED.get(random.nextInt(ShieldType.COLORED.size()));
        List<ShieldType> immunities = new ArrayList<>();
        immunities.add(primary);
        List<ShieldType> remaining = new ArrayList<>(ShieldType.COLORED);
        remaining.remove(primary);
        double extraChance = clampChance(BossConfig.ELITE_EXTRA_IMMUNITY_CHANCE);
        double decay = clampChance(BossConfig.ELITE_EXTRA_IMMUNITY_DECAY);
        while (!remaining.isEmpty() && random.nextDouble() < extraChance) {
            ShieldType extra = remaining.remove(random.nextInt(remaining.size()));
            immunities.add(extra);
            extraChance *= decay;
        }
        return new Data(randomReduction(random), primary, List.copyOf(immunities));
    }

    /** 按指定的免疫列表与减伤构造精英数据；免疫类型自动去重并忽略灰色。 */
    public static Data data(List<ShieldType> immunities, float reduction) {
        if (immunities == null) {
            throw new IllegalArgumentException("immunities must not be null");
        }
        List<ShieldType> unique = new ArrayList<>();
        for (ShieldType type : immunities) {
            if (type != null && type != ShieldType.GRAY && !unique.contains(type)) {
                unique.add(type);
            }
        }
        if (unique.isEmpty()) {
            throw new IllegalArgumentException("immunities must contain a colored type");
        }
        return new Data(Mth.clamp(reduction, 0.0F, 1.0F), unique.get(0), List.copyOf(unique));
    }

    /** 强制将实体标记为精英并写入指定数据；用于指令生成。 */
    public static void apply(Mob mob, Data data) {
        write(mob, data);
        mob.getPersistentData().putBoolean(TAG_CHECKED, true);
    }

    /**
     * 转化（例如僵尸转化为溺尸）时保留精英标记与已判定状态。
     *
     * <p>分裂（如史莱姆）不会触发此事件，因此子代不会继承父代的精英标记；
     * 它们按新生成怪物独立进行精英判定。
     */
    public static void onConversion(LivingConversionEvent.Post event) {
        if (event.getEntity().level().isClientSide()
                || !(event.getEntity() instanceof Mob from)
                || !(event.getOutcome() instanceof Monster to)) {
            return;
        }
        CompoundTag source = from.getPersistentData();
        if (!source.getBooleanOr(TAG_CHECKED, false)) {
            return;
        }
        CompoundTag target = to.getPersistentData();
        target.putBoolean(TAG_CHECKED, true);
        if (!source.getBooleanOr(TAG_ELITE, false)) {
            // 非精英转化后仍为非精英；同时清除可能由其他路径写入的精英数据。
            target.remove(TAG_ELITE);
            target.remove(TAG_REDUCTION);
            target.remove(TAG_PRIMARY);
            target.remove(TAG_IMMUNITIES);
            return;
        }
        target.putBoolean(TAG_ELITE, true);
        target.putFloat(TAG_REDUCTION, source.getFloatOr(TAG_REDUCTION, BossConfig.ELITE_REDUCTION_MIN));
        target.putString(TAG_PRIMARY, source.getStringOr(TAG_PRIMARY, ""));
        ListTag list = new ListTag();
        ListTag sourceList = source.getListOrEmpty(TAG_IMMUNITIES);
        for (int i = 0; i < sourceList.size(); i++) {
            String type = sourceList.getStringOr(i, "");
            if (!type.isEmpty()) {
                list.add(StringTag.valueOf(type));
            }
        }
        target.put(TAG_IMMUNITIES, list);
    }

    public static Data read(Mob mob) {
        CompoundTag nbt = mob.getPersistentData();
        if (!nbt.getBooleanOr(TAG_ELITE, false)) {
            return null;
        }
        ShieldType primary = parse(nbt.getStringOr(TAG_PRIMARY, ""));
        List<ShieldType> immunities = new ArrayList<>();
        ListTag list = nbt.getListOrEmpty(TAG_IMMUNITIES);
        for (int i = 0; i < list.size(); i++) {
            ShieldType type = parse(list.getStringOr(i, ""));
            if (type != null && !immunities.contains(type)) {
                immunities.add(type);
            }
        }
        if (primary == null) {
            primary = immunities.isEmpty() ? ShieldType.ORANGE : immunities.get(0);
        }
        if (!immunities.contains(primary)) {
            immunities.add(0, primary);
        }
        float reduction = Mth.clamp(nbt.getFloatOr(TAG_REDUCTION, BossConfig.ELITE_REDUCTION_MIN), 0.0F, 1.0F);
        return new Data(reduction, primary, List.copyOf(immunities));
    }

    public static boolean isElite(LivingEntity entity) {
        return entity instanceof Monster mob && mob.getPersistentData().getBooleanOr(TAG_ELITE, false);
    }

    private static void write(Mob mob, Data data) {
        CompoundTag nbt = mob.getPersistentData();
        nbt.putBoolean(TAG_ELITE, true);
        nbt.putFloat(TAG_REDUCTION, data.reduction());
        nbt.putString(TAG_PRIMARY, data.primary().name());
        ListTag list = new ListTag();
        for (ShieldType type : data.immunities()) {
            list.add(StringTag.valueOf(type.name()));
        }
        nbt.put(TAG_IMMUNITIES, list);
    }

    private static ShieldType parse(String name) {
        try {
            ShieldType type = ShieldType.valueOf(name);
            return type == ShieldType.GRAY ? null : type;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static double clampChance(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    /** 按配置范围生成随机减伤；范围上下限会自动排序并限制在 0～1。 */
    public static float randomReduction(RandomSource random) {
        float min = Mth.clamp(BossConfig.ELITE_REDUCTION_MIN, 0.0F, 1.0F);
        float max = Mth.clamp(BossConfig.ELITE_REDUCTION_MAX, 0.0F, 1.0F);
        if (min > max) {
            float swap = min;
            min = max;
            max = swap;
        }
        return min + random.nextFloat() * (max - min);
    }

    /**
     * 弹射物免疫（白色）精英的攻击速度倍率；未拥有白色免疫时返回 1.0。
     *
     * <p>近战、弓 / 弩蓄力与常规远程攻击冷却均通过对应的 AI Mixin 按此倍率加速。
     */
    public static float whiteAttackSpeedMultiplier(LivingEntity entity) {
        if (!(entity instanceof Mob mob)) {
            return 1.0F;
        }
        Data data = read(mob);
        if (data == null || !data.immunities().contains(ShieldType.WHITE)) {
            return 1.0F;
        }
        return Math.max(0.0F, BossConfig.ELITE_WHITE_ATTACK_SPEED_MULTIPLIER);
    }

    /** 免疫对应类型；其余伤害按配置的 10%～20% 减免。 */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof Monster mob)) {
            return;
        }
        Data data = read(mob);
        if (data == null) {
            return;
        }
        if (data.immuneTo(event.getSource())) {
            event.setCanceled(true);
            return;
        }
        event.setAmount(Math.max(0.0F, event.getAmount() * (1.0F - data.reduction())));
    }

    /**
     * 精英怪物近战或发射投掷物命中后，追加一次对应类型伤害。
     * 追加量为本次伤害的 {@code ELITE_EXTRA_ATTACK_RATIO}（默认 10%）；
     * 拥有多种免疫时，只追加一次，伤害类型从**自身免疫的伤害类型**中随机抽取一种。
     */
    public static void onDamagePost(LivingDamageEvent.Post event) {
        if (BeingTowardDeath.isApplyingExtra() || APPLYING_SPECIAL.get()
                || event.getEntity().level().isClientSide()) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (!target.isAlive() || !(target.level() instanceof ServerLevel level)) {
            return;
        }
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof Monster attacker) || target == attacker) {
            return;
        }
        Data data = read(attacker);
        if (data == null) {
            return;
        }
        Entity direct = source.getDirectEntity();
        boolean melee = direct == attacker;
        boolean projectile = direct instanceof Projectile shot && shot.getOwner() == attacker;
        if (!melee && !projectile) {
            return;
        }
        if (projectile && direct.getPersistentData().getBooleanOr(TAG_SPECIAL_PROJECTILE, false)) {
            // 特殊攻击生成的投掷物命中后不再触发追加伤害或特殊攻击，避免连锁。
            return;
        }
        float base = Math.max(event.getInflictedDamage(), event.getHealthDamage());
        float ratio = Math.max(0.0F, BossConfig.ELITE_EXTRA_ATTACK_RATIO);
        float extra = base * ratio;
        if (extra > 0.0F) {
            // 从精英自身免疫的伤害类型中随机抽取一种，只追加这一次伤害。
            List<ShieldType> immunities = data.immunities();
            ShieldType chosen = immunities.get(target.getRandom().nextInt(immunities.size()));
            DamageSource extraSource = BeingTowardDeath.source(level, chosen.primaryKey(), attacker);
            BeingTowardDeath.runAsExtra(() -> {
                int previousInvulnerableTime = target.invulnerableTime;
                target.invulnerableTime = 0;
                boolean applied = target.hurtServer(level, extraSource, extra);
                if (!applied) {
                    // 额外伤害被拦截时原版不会重设受击无敌帧，恢复原值避免永久失去无敌帧。
                    target.invulnerableTime = previousInvulnerableTime;
                }
            });
        }
        if (target.isAlive()) {
            maybeSpecialAttack(level, attacker, target, data);
        }
    }

    /** 按主免疫类型概率触发特殊攻击；白色（弹射物）为被动攻击速度倍率，不在此处触发。 */
    private static void maybeSpecialAttack(ServerLevel level, Mob attacker, LivingEntity target, Data data) {
        double chance = clampChance(BossConfig.ELITE_SPECIAL_ATTACK_CHANCE);
        if (chance <= 0.0D || (chance < 1.0D && attacker.getRandom().nextDouble() >= chance)) {
            return;
        }
        switch (data.primary()) {
            case ORANGE -> {
                APPLYING_SPECIAL.set(true);
                try {
                    level.explode(attacker, target.getX(), target.getY(), target.getZ(),
                            2.0F, Level.ExplosionInteraction.NONE);
                } finally {
                    APPLYING_SPECIAL.set(false);
                }
            }
            case DARK_BLUE -> {
                target.setAirSupply(0);
                target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1));
            }
            case WHITE -> {
                // 弹射物免疫：攻击速度倍率由攻击冷却 Mixin 被动处理（含近战与远程）。
            }
            case BLACK -> target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0));
            case RED -> target.igniteForSeconds(5.0F);
            case MAGENTA -> spawnSpecialProjectile(level, attacker, target, BeingTowardDeath.DRAGON_BREATH_SHOT.get());
            case LIGHT_BLUE -> target.setTicksFrozen(target.getTicksRequiredToFreeze());
            case PURPLE -> {
                for (MobEffectInstance instance : List.copyOf(target.getActiveEffects())) {
                    if (instance.getEffect().value().isBeneficial()) {
                        target.removeEffect(instance.getEffect());
                    }
                }
            }
            case PINK -> {
                Vec3 away = target.position().subtract(attacker.position());
                double horizontal = Math.sqrt(away.x * away.x + away.z * away.z);
                double dx = horizontal > 1.0E-4D ? away.x / horizontal : 0.0D;
                double dz = horizontal > 1.0E-4D ? away.z / horizontal : 0.0D;
                target.push(dx * 0.8D, 0.75D, dz * 0.8D);
                target.hurtMarked = true;
            }
            case BROWN -> {
                if (target instanceof Player player) {
                    player.getFoodData().setFoodLevel(0);
                    player.getFoodData().setSaturation(0.0F);
                }
            }
            case YELLOW -> {
                LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, level);
                bolt.setPos(target.getX(), target.getY(), target.getZ());
                level.addFreshEntity(bolt);
            }
            case GRAY -> {
            }
        }
    }

    /**
     * 精英苦力怕爆炸时，在其坐标同时直接触发一次主免疫类型对应的投掷物落地效果，
     * 不发射投掷物实体。
     */
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getExplosion().getDirectSourceEntity() instanceof Creeper creeper)) {
            return;
        }
        Data data = read(creeper);
        if (data == null) {
            return;
        }
        Item item = projectileFor(data.primary());
        if (item == null) {
            return;
        }
        ModProjectile.triggerImpactAt(level, item, creeper.position(), creeper);
    }

    private static void spawnSpecialProjectile(ServerLevel level, Mob attacker, LivingEntity target, Item item) {
        ModProjectile projectile = new ModProjectile(BeingTowardDeath.MOD_PROJECTILE.get(),
                attacker.getX(), attacker.getEyeY(), attacker.getZ(), level, new ItemStack(item));
        projectile.setOwner(attacker);
        projectile.getPersistentData().putBoolean(TAG_SPECIAL_PROJECTILE, true);
        Vec3 direction = target.getEyePosition().subtract(projectile.position());
        if (direction.lengthSqr() > 1.0E-4D) {
            direction = direction.normalize();
        } else {
            direction = attacker.getLookAngle();
        }
        projectile.shoot(direction.x, direction.y, direction.z, 1.2F, 1.0F);
        level.addFreshEntity(projectile);
    }

    /** 主免疫类型 → 对应结晶的投掷物。 */
    private static Item projectileFor(ShieldType type) {
        return switch (type) {
            case ORANGE -> BeingTowardDeath.METEOR_BURST.get();
            case DARK_BLUE -> BeingTowardDeath.ABYSSAL_PRISON.get();
            case WHITE -> BeingTowardDeath.CONE_SPINE.get();
            case BLACK -> BeingTowardDeath.SILENCE_CORE.get();
            case RED -> BeingTowardDeath.PYRE_CRYSTAL.get();
            case MAGENTA -> BeingTowardDeath.DRAGON_BREATH_SHOT.get();
            case LIGHT_BLUE -> BeingTowardDeath.WINTER_SEED.get();
            case PURPLE -> BeingTowardDeath.VOID_CORE.get();
            case PINK -> BeingTowardDeath.MAGNET_SHOT.get();
            case BROWN -> BeingTowardDeath.STARVATION_CUT.get();
            case YELLOW -> BeingTowardDeath.THUNDER_BEAD.get();
            case GRAY -> null;
        };
    }

    /** 主免疫类型 → 死亡时掉落的对应结晶。 */
    public static Item crystalFor(ShieldType type) {
        return switch (type) {
            case ORANGE -> BeingTowardDeath.EXPLOSION_CRYSTAL.get();
            case DARK_BLUE -> BeingTowardDeath.TIDE_CRYSTAL.get();
            case WHITE -> BeingTowardDeath.PIERCING_CRYSTAL.get();
            case BLACK -> BeingTowardDeath.WITHER_CRYSTAL.get();
            case RED -> BeingTowardDeath.FLAME_CRYSTAL.get();
            case MAGENTA -> BeingTowardDeath.MAGIC_CRYSTAL.get();
            case LIGHT_BLUE -> BeingTowardDeath.FROST_CRYSTAL.get();
            case PURPLE -> BeingTowardDeath.VOID_CRYSTAL.get();
            case PINK -> BeingTowardDeath.GRAVITY_CRYSTAL.get();
            case BROWN -> BeingTowardDeath.HUNGER_CRYSTAL.get();
            case YELLOW -> BeingTowardDeath.THUNDER_CRYSTAL.get();
            case GRAY -> BeingTowardDeath.MAGIC_CRYSTAL.get();
        };
    }

    /** 精英怪死亡时掉落主免疫类型对应的结晶。 */
    public static void onDeath(LivingEntity entity) {
        if (!(entity instanceof Mob mob) || !(entity.level() instanceof ServerLevel level)) {
            return;
        }
        Data data = read(mob);
        if (data == null) {
            return;
        }
        double chance = BossConfig.ELITE_CRYSTAL_DROP_CHANCE;
        if (chance <= 0.0D || (chance < 1.0D && mob.getRandom().nextDouble() >= chance)) {
            return;
        }
        mob.spawnAtLocation(level, new ItemStack(crystalFor(data.primary())));
    }

    /** 按所有免疫类型持续散发粒子。 */
    public static void tick(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level) || mob.tickCount % PARTICLE_INTERVAL != 0) {
            return;
        }
        Data data = read(mob);
        if (data == null) {
            return;
        }
        for (ShieldType type : data.immunities()) {
            spawnParticles(level, mob, type);
        }
    }

    // TODO: 最后一项「摔落：灵魂粒子」按饥饿/starve 处理。
    // 类别匹配沿用 ShieldType 的占位映射，完整原版/模组伤害类型映射仍待确认。
    private static void spawnParticles(ServerLevel level, Mob mob, ShieldType type) {
        double x = mob.getX();
        double y = mob.getY() + mob.getBbHeight() * 0.5D;
        double z = mob.getZ();
        double spread = Math.max(0.2D, mob.getBbWidth() * 0.5D);
        if (type == ShieldType.PINK) {
            BlockState below = level.getBlockState(
                    BlockPos.containing(x, mob.getY() - 0.2D, z));
            if (!below.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, below),
                        x, mob.getY() + 0.05D, z, 4, spread, 0.05D, spread, 0.0D);
            }
            return;
        }
        if (type == ShieldType.WHITE) {
            spawnProjectileSpiral(level, mob);
            return;
        }
        ParticleOptions particle = switch (type) {
            case ORANGE -> ParticleTypes.LARGE_SMOKE;
            case DARK_BLUE -> ParticleTypes.SPLASH;
            case WHITE -> ParticleTypes.CRIT;
            case BLACK -> new DustParticleOptions(0x1A1A1A, 0.5F);
            case RED -> ParticleTypes.LAVA;
            case MAGENTA -> PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F);
            case LIGHT_BLUE -> ParticleTypes.SNOWFLAKE;
            case PURPLE -> ParticleTypes.PORTAL;
            case BROWN -> ParticleTypes.SOUL;
            case YELLOW -> ParticleTypes.ELECTRIC_SPARK;
            case GRAY, PINK -> ParticleTypes.SMOKE;
        };
        int count = type == ShieldType.BLACK ? 2 : 3;
        level.sendParticles(particle, x, y, z, count, spread,
                mob.getBbHeight() * 0.35D, spread, 0.0D);
    }

    /**
     * 弹射物免疫：使用箭矢飞行时的拖尾粒子（{@code minecraft:crit}），
     * 以稀疏的螺旋环绕生物，并随 tick 缓慢旋转。
     */
    private static void spawnProjectileSpiral(ServerLevel level, Mob mob) {
        double radius = Math.max(0.45D, mob.getBbWidth() * 0.6D);
        double height = Math.max(0.6D, mob.getBbHeight());
        double phase = (mob.tickCount % 40) * (Math.PI * 2.0D / 40.0D);
        int points = 6;
        for (int i = 0; i < points; i++) {
            double t = i / (double) points;
            double angle = phase + t * Math.PI * 4.0D;
            level.sendParticles(ParticleTypes.CRIT,
                    mob.getX() + Math.cos(angle) * radius,
                    mob.getY() + 0.1D + t * height * 0.9D,
                    mob.getZ() + Math.sin(angle) * radius,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }
}
