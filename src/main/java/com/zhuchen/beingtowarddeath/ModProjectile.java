package com.zhuchen.beingtowarddeath;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ModProjectile extends ThrowableItemProjectile {
    private final Set<UUID> pierced = new HashSet<>();
    private final List<MobEffectInstance> recordedEffects = new ArrayList<>();

    public ModProjectile(EntityType<? extends ModProjectile> type, Level level) {
        super(type, level);
    }

    public ModProjectile(EntityType<? extends ModProjectile> type, LivingEntity owner, Level level, ItemStack stack) {
        super(type, owner, level, stack);
    }

    /** 由发射器发射时没有所有者，伤害来源与归属均为空。 */
    public ModProjectile(EntityType<? extends ModProjectile> type, double x, double y, double z, Level level, ItemStack stack) {
        super(type, x, y, z, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return BeingTowardDeath.METEOR_BURST.get();
    }

    private Item item() {
        ItemStack stack = this.getItem();
        return stack.isEmpty() ? getDefaultItem() : stack.getItem();
    }

    /**
     * 浴火晶与凛冬之种接触流体时立即结算：水/岩浆没有碰撞箱，
     * 若只在落地时结算会沉到水底，因此这里在进入流体时直接触发。
     */
    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel level) || this.isRemoved()) {
            return;
        }
        Item item = item();
        boolean waterContact = this.isInWater()
                && (item == BeingTowardDeath.PYRE_CRYSTAL.get()
                        || item == BeingTowardDeath.WINTER_SEED.get());
        boolean lavaContact = this.isInLava() && item == BeingTowardDeath.WINTER_SEED.get();
        if (waterContact || lavaContact) {
            applyImpact(level, item, this.position(),
                    new BlockHitResult(this.position(), Direction.UP, this.blockPosition(), false));
            this.discard();
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel serverLevel)) {
            this.discard();
            return;
        }
        Vec3 location = hit.getLocation();
        Item item = item();

        if (item == BeingTowardDeath.CONE_SPINE.get() && hit.getType() == HitResult.Type.ENTITY) {
            // 锥芒刺穿刺路径，不在命中生物时消失。
            return;
        }

        applyImpact(serverLevel, item, location, hit);
        this.discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Item item = item();
        Entity entity = hit.getEntity();
        if (item == BeingTowardDeath.CONE_SPINE.get()) {
            if (entity instanceof LivingEntity living && this.pierced.add(entity.getUUID())) {
                float speed = (float) this.getDeltaMovement().length();
                // 直接命中按弹射物伤害结算（minecraft:thrown 属于 is_projectile），
                // 以便弹射物免疫与白色护盾正常生效。
                hurt(serverLevel, living, damageSource(serverLevel, DamageTypes.THROWN),
                        Math.max(1.0F, speed * 4.0F));
                recordedEffects.addAll(living.getActiveEffects().stream().map(MobEffectInstance::new).toList());
            }
            return;
        }
        if (entity instanceof LivingEntity living) {
            applyEntityImpact(serverLevel, item, living, hit.getLocation());
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
    }

    /** 在指定坐标直接结算一次该投掷物的落地效果，不发射投掷物实体。 */
    public static void triggerImpactAt(ServerLevel level, Item item, Vec3 pos, LivingEntity owner) {
        ModProjectile projectile = new ModProjectile(BeingTowardDeath.MOD_PROJECTILE.get(),
                pos.x, pos.y, pos.z, level, new ItemStack(item));
        if (owner != null) {
            projectile.setOwner(owner);
        }
        projectile.applyImpact(level, item, pos,
                new BlockHitResult(pos, Direction.UP, BlockPos.containing(pos), false));
    }

    private void applyImpact(ServerLevel level, Item item, Vec3 pos, HitResult hit) {
        if (item == BeingTowardDeath.METEOR_BURST.get()) {
            meteorBurst(level, pos);
        } else if (item == BeingTowardDeath.ABYSSAL_PRISON.get()) {
            if (hit.getType() != HitResult.Type.ENTITY) {
                cloud(level, pos, 2.0F, 200, ParticleTypes.SPLASH, "abyssal", null, 0, 0);
            }
        } else if (item == BeingTowardDeath.CONE_SPINE.get()) {
            coneSpineFinish(level, pos);
        } else if (item == BeingTowardDeath.SILENCE_CORE.get()) {
            silence(level, pos);
        } else if (item == BeingTowardDeath.PYRE_CRYSTAL.get()) {
            pyre(level, pos);
        } else if (item == BeingTowardDeath.THUNDER_BEAD.get()) {
            thunder(level, pos);
        } else if (item == BeingTowardDeath.DRAGON_BREATH_SHOT.get()) {
            dragonBreath(level, pos);
        } else if (item == BeingTowardDeath.WINTER_SEED.get()) {
            winterSeed(level, pos);
        } else if (item == BeingTowardDeath.VOID_CORE.get()) {
            voidCore(level, pos);
        } else if (item == BeingTowardDeath.MAGNET_SHOT.get()) {
            magnet(level, pos);
        } else if (item == BeingTowardDeath.STARVATION_CUT.get()) {
            starvationCut(level, pos);
        }
    }

    private void applyEntityImpact(ServerLevel level, Item item, LivingEntity entity, Vec3 pos) {
        if (item == BeingTowardDeath.ABYSSAL_PRISON.get()) {
            entity.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1));
            entity.setAirSupply(0);
            hurt(level, entity, damageSource(level, DamageTypes.DROWN), 1.0F);
            cloud(level, pos, 1.5F, 100, ParticleTypes.SPLASH, "abyssal", null, 0, 0);
        } else if (item == BeingTowardDeath.STARVATION_CUT.get()) {
            hurt(level, entity, damageSource(level, DamageTypes.STARVE), 10.0F);
            entity.addEffect(new MobEffectInstance(MobEffects.HUNGER, 100, 1));
            if (entity instanceof Player player) {
                player.getFoodData().setFoodLevel(0);
                player.getFoodData().setSaturation(0.0F);
                rotAllFood(player);
            }
        }
    }

    private void meteorBurst(ServerLevel level, Vec3 pos) {
        level.explode(this, pos.x, pos.y, pos.z, 3.0F, false, Level.ExplosionInteraction.NONE);
        cloud(level, pos, 3.0F, 60, ParticleTypes.LARGE_SMOKE, "meteor_smoke", MobEffects.BLINDNESS, 60, 0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(4.0D))) {
            Vec3 push = e.position().subtract(pos).normalize().scale(1.2D);
            e.knockback(1.2D, -push.x, -push.z);
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
        }
    }

    private void coneSpineFinish(ServerLevel level, Vec3 pos) {
        List<MobEffectInstance> effects = new ArrayList<>(recordedEffects);
        recordedEffects.clear();
        for (int i = 0; i < 15; i++) {
            double angle = Math.PI * 2.0D * i / 15.0D;
            Arrow arrow = new Arrow(EntityType.ARROW, level);
            arrow.setOwner(this.getOwner());
            // 锥芒刺箭矢不可被回收（setOwner 会对玩家把 DISALLOWED 改为 ALLOWED，这里覆盖回来）。
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.setPos(pos.x, pos.y + 0.5D, pos.z);
            // 不使用无重力：无重力箭会一直向外飞出客户端追踪范围（约 10 秒后看不见）。
            // 让箭矢像普通箭一样向外抛出、落地后插在方块上。
            arrow.setDeltaMovement(Math.cos(angle) * 1.2D, 0.2D, Math.sin(angle) * 1.2D);
            arrow.setBaseDamage(4.0D);
            for (MobEffectInstance effect : effects) {
                arrow.addEffect(new MobEffectInstance(effect));
            }
            level.addFreshEntity(arrow);
        }
    }

    private void pyre(ServerLevel level, Vec3 pos) {
        BlockPos center = BlockPos.containing(pos);
        // 火焰只在空气处生成，不替换任何已有方块（草、花等可替换方块也保留）。
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            if (level.getBlockState(p).isAir() && canModifyBlocks(level, p)) {
                level.setBlock(p, Blocks.FIRE.defaultBlockState(), 3);
            }
            BlockPos above = p.above();
            if (level.getBlockState(above).isAir() && canModifyBlocks(level, above)) {
                level.setBlock(above, Blocks.FIRE.defaultBlockState(), 3);
            }
        }
        // 水源 → 石头，流动水 → 圆石，冰 → 水。
        convertBlocks(level, pos, 2, 1, state -> {
            if (state.is(Blocks.WATER)) {
                return state.getFluidState().isSource()
                        ? Blocks.STONE.defaultBlockState()
                        : Blocks.COBBLESTONE.defaultBlockState();
            }
            if (state.is(Blocks.ICE)) {
                return Blocks.WATER.defaultBlockState();
            }
            return null;
        });
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(3.0D))) {
            e.igniteForSeconds(5.0F);
            hurt(level, e, damageSource(level, DamageTypes.ON_FIRE), 2.0F);
        }
    }

    private void winterSeed(ServerLevel level, Vec3 pos) {
        // 水 → 冰，岩浆源 → 黑曜石，流动岩浆 → 黑石。
        convertBlocks(level, pos, 2, 1, state -> {
            if (state.is(Blocks.WATER)) {
                return Blocks.ICE.defaultBlockState();
            }
            if (state.is(Blocks.LAVA)) {
                FluidState fluid = state.getFluidState();
                return fluid.isSource()
                        ? Blocks.OBSIDIAN.defaultBlockState()
                        : Blocks.BLACKSTONE.defaultBlockState();
            }
            return null;
        });
        cloud(level, pos, 2.0F, 200, ParticleTypes.SNOWFLAKE, "winter", MobEffects.SLOWNESS, 200, 1);
    }

    private void silence(ServerLevel level, Vec3 pos) {
        // 花 → 凋零玫瑰。
        convertBlocks(level, pos, 2, 1, state -> isFlower(state) && !state.is(Blocks.WITHER_ROSE)
                ? Blocks.WITHER_ROSE.defaultBlockState()
                : null);
        cloud(level, pos, 2.0F, 200, ParticleTypes.SMOKE, "silence", MobEffects.WITHER, 40, 0);
    }

    private void starvationCut(ServerLevel level, Vec3 pos) {
        // 破坏植被、作物、树叶、干草块与干海带块，直接设为空气且不产生掉落物。
        BlockPos center = BlockPos.containing(pos);
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-3, -2, -3), center.offset(3, 2, 3))) {
            if (isVegetation(level.getBlockState(p)) && canModifyBlocks(level, p)) {
                level.setBlock(p.immutable(), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        cloud(level, pos, 2.5F, 200, ParticleTypes.WITCH, "starvation", MobEffects.HUNGER, 100, 1);
    }

    private static boolean isFlower(BlockState state) {
        return state.is(BlockTags.SMALL_FLOWERS)
                || state.is(Blocks.SUNFLOWER) || state.is(Blocks.LILAC)
                || state.is(Blocks.PEONY) || state.is(Blocks.ROSE_BUSH)
                || state.is(Blocks.PITCHER_PLANT) || state.is(Blocks.TORCHFLOWER)
                || state.is(Blocks.WILDFLOWERS) || state.is(Blocks.PINK_PETALS)
                || state.is(Blocks.CACTUS_FLOWER);
    }

    private static boolean isVegetation(BlockState state) {
        return state.is(BlockTags.LEAVES)
                || state.is(BlockTags.CROPS)
                || state.is(BlockTags.SAPLINGS)
                || isFlower(state)
                || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN)
                || state.is(Blocks.DEAD_BUSH)
                || state.is(Blocks.BUSH) || state.is(Blocks.FIREFLY_BUSH)
                || state.is(Blocks.SHORT_DRY_GRASS) || state.is(Blocks.TALL_DRY_GRASS)
                || state.is(Blocks.HAY_BLOCK)
                || state.is(Blocks.DRIED_KELP_BLOCK)
                || state.is(Blocks.NETHER_WART);
    }

    /** 在落点附近批量转换方块；converter 返回 {@code null} 表示保持不变。 */
    private void convertBlocks(ServerLevel level, Vec3 pos, int horizontal, int vertical,
                               java.util.function.Function<BlockState, BlockState> converter) {
        BlockPos center = BlockPos.containing(pos);
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-horizontal, -vertical, -horizontal),
                center.offset(horizontal, vertical, horizontal))) {
            BlockState result = converter.apply(level.getBlockState(p));
            if (result != null && canModifyBlocks(level, p)) {
                level.setBlock(p.immutable(), result, 3);
            }
        }
    }

    /**
     * 是否允许改造该位置的方块。
     *
     * <p>幽冥神殿内一律禁止；玩家投掷需通过出生点保护/世界边界等交互检查；
     * 由发射器等非玩家来源触发时遵守 {@code mobGriefing} 游戏规则。
     */
    private boolean canModifyBlocks(ServerLevel level, BlockPos pos) {
        if (YouMingTemple.isTemple(level)) {
            return false;
        }
        Entity owner = this.getOwner();
        if (owner instanceof Player player) {
            return level.mayInteract(player, pos);
        }
        return level.getGameRules().get(GameRules.MOB_GRIEFING);
    }

    private void thunder(ServerLevel level, Vec3 pos) {
        LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, level);
        bolt.setPos(pos);
        bolt.setCause(this.getOwner() instanceof net.minecraft.server.level.ServerPlayer p ? p : null);
        level.addFreshEntity(bolt);
        cloud(level, pos, 2.0F, 200, ParticleTypes.ELECTRIC_SPARK, "thunder", null, 0, 0);
    }

    private void dragonBreath(ServerLevel level, Vec3 pos) {
        ModEffectCloud cloud = new ModEffectCloud(BeingTowardDeath.MOD_EFFECT_CLOUD.get(), level);
        cloud.setPos(pos.x, pos.y, pos.z);
        cloud.setRadius(1.5F);
        cloud.setDuration(60);
        cloud.setWaitTime(0);
        cloud.setCustomParticle(net.minecraft.core.particles.PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F));
        cloud.setKind("dragon_breath");
        level.addFreshEntity(cloud);
    }

    private void voidCore(ServerLevel level, Vec3 pos) {
        BlockPos center = BlockPos.containing(pos);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos p = center.offset(dx, 0, dz);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(p.getX(), p.getY() - 1, p.getZ(), p.getX() + 1, p.getY() + 2, p.getZ() + 1))) {
                    hurt(level, e, damageSource(level, DamageTypes.FELL_OUT_OF_WORLD), 20.0F);
                }
            }
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(1.5D))) {
            hurt(level, e, damageSource(level, DamageTypes.FELL_OUT_OF_WORLD), 20.0F);
        }
    }

    /** 磁引弹：在落点生成持续 5 秒的磁场，由磁场每 tick 吸引周围物体。 */
    private void magnet(ServerLevel level, Vec3 pos) {
        ModEffectCloud field = new ModEffectCloud(BeingTowardDeath.MOD_EFFECT_CLOUD.get(), level);
        field.setPos(pos.x, pos.y, pos.z);
        // 原版云会按半径铺一层粒子；磁场改用自定义漩涡线条，把半径压到最小避免出现圆盘。
        field.setRadius(0.05F);
        field.setDuration(100);
        field.setWaitTime(0);
        field.setCustomParticle(new DustParticleOptions(0x808080, 0.7F));
        field.setKind("magnet");
        if (this.getOwner() instanceof LivingEntity owner) {
            field.setOwner(owner);
        }
        level.addFreshEntity(field);
    }

    private void cloud(ServerLevel level, Vec3 pos, float radius, int duration, net.minecraft.core.particles.ParticleOptions particle, String kind,
                       net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int effectDuration, int amplifier) {
        ModEffectCloud cloud = new ModEffectCloud(BeingTowardDeath.MOD_EFFECT_CLOUD.get(), level);
        cloud.setPos(pos.x, pos.y, pos.z);
        cloud.setRadius(radius);
        cloud.setDuration(duration);
        cloud.setWaitTime(0);
        cloud.setCustomParticle(particle);
        cloud.setKind(kind);
        if (effect != null) {
            cloud.addEffect(new MobEffectInstance(effect, effectDuration, amplifier));
        }
        level.addFreshEntity(cloud);
    }

    private void hurt(ServerLevel level, LivingEntity entity, DamageSource source, float amount) {
        if (entity.isAlive()) {
            entity.hurtServer(level, source, amount);
        }
    }

    private DamageSource damageSource(ServerLevel level) {
        return damageSource(level, DamageTypes.GENERIC);
    }

    private DamageSource damageSource(ServerLevel level, net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> key) {
        return new DamageSource(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(key), this, this.getOwner());
    }

    private static void rotAllFood(Player player) {
        net.minecraft.world.entity.player.Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.has(net.minecraft.core.component.DataComponents.FOOD) && !stack.is(Items.ROTTEN_FLESH)) {
                inv.setItem(i, new ItemStack(Items.ROTTEN_FLESH, stack.getCount()));
            }
        }
    }

}