package com.zhuchen.beingtowarddeath;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ModEffectCloud extends AreaEffectCloud {
    /** 云的类型；通过实体数据同步到客户端，供客户端本地生成磁引弹漩涡。 */
    private static final EntityDataAccessor<String> DATA_KIND =
            SynchedEntityData.defineId(ModEffectCloud.class, EntityDataSerializers.STRING);
    private final List<UUID> paralyzed = new ArrayList<>();

    public ModEffectCloud(EntityType<? extends ModEffectCloud> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, "generic");
    }

    public void setKind(String kind) {
        getEntityData().set(DATA_KIND, kind);
    }

    public String getKind() {
        return getEntityData().get(DATA_KIND);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setKind(input.getStringOr("btd_kind", "generic"));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("btd_kind", getKind());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            // 漩涡粒子完全在客户端本地生成，服务端不再为此发送任何粒子包。
            if ("magnet".equals(getKind())) {
                spawnMagnetVortexClient();
            }
            return;
        }
        if (!(this.level() instanceof ServerLevel serverLevel) || isRemoved()) {
            return;
        }
        if ("magnet".equals(getKind())) {
            applyMagnet(serverLevel);
        }
        applyCustomEffects(serverLevel);
        if (tickCount % 20 == 19) {
            releaseParalyzed(serverLevel);
        }
        if (!isAlive()) {
            releaseParalyzed(serverLevel);
        }
    }

    private void applyCustomEffects(ServerLevel level) {
        if (tickCount % 10 != 0) {
            return;
        }
        AABB box = getBoundingBox().inflate(getRadius() * 0.5D, 1.0D, getRadius() * 0.5D);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
            DamageSource source = new DamageSource(
                    level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.MAGIC), this);
            switch (getKind()) {
                case "abyssal" -> {
                    entity.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 0));
                    entity.setAirSupply(0);
                    entity.hurtServer(level, new DamageSource(
                            level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.DROWN), this), 1.0F);
                }
                case "silence" -> entity.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 0));
                case "calamity_soulfire" -> {
                    entity.setRemainingFireTicks(Math.max(entity.getRemainingFireTicks(), 80));
                    entity.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                }
                case "meteor_smoke" -> entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                case "thunder" -> {
                    entity.hurtServer(level, new DamageSource(
                            level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.LIGHTNING_BOLT), this), 1.0F);
                    if (entity.getRandom().nextFloat() < 0.05F && entity instanceof Mob mob) {
                        mob.setNoAi(true);
                        if (!paralyzed.contains(mob.getUUID())) {
                            paralyzed.add(mob.getUUID());
                        }
                    }
                }
                case "winter" -> {
                    entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1));
                    entity.setTicksFrozen(entity.getTicksFrozen() + 2);
                    entity.hurtServer(level, new DamageSource(
                            level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.FREEZE), this), 1.0F);
                }
                case "dragon_breath" -> entity.hurtServer(level, new DamageSource(
                        level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.MAGIC), this), 1.0F);
                case "starvation" -> {
                    entity.addEffect(new MobEffectInstance(MobEffects.HUNGER, 40, 1));
                    if (entity instanceof Player player) {
                        player.getFoodData().setFoodLevel(Math.max(0, player.getFoodData().getFoodLevel() - 1));
                        player.getFoodData().setSaturation(0.0F);
                    }
                    entity.hurtServer(level, new DamageSource(
                            level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.STARVE), this), 1.0F);
                }
                default -> {
                }
            }
        }
    }

    /**
     * 磁引弹：每 tick 把 5 格内的实体拉向落点，持续到磁场寿命结束。
     *
     * <p>直接改写速度并标记 {@code hurtMarked}，使玩家也能收到速度同步。
     */
    private void applyMagnet(ServerLevel level) {
        double radius = 5.0D;
        Vec3 center = position().add(0.0D, 0.5D, 0.0D);
        AABB box = new AABB(center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
        for (Entity entity : level.getEntities(this, box,
                e -> e.isAlive() && !e.isSpectator() && !(e instanceof AreaEffectCloud) && e != getOwner())) {
            if (entity.isPassenger()) {
                continue;
            }
            Vec3 delta = center.subtract(entity.position());
            double distance = delta.length();
            if (distance < 0.35D) {
                continue;
            }
            Vec3 pull = delta.normalize().scale(Math.min(0.9D, 0.08D + distance * 0.12D));
            entity.setDeltaMovement(entity.getDeltaMovement().scale(0.5D).add(pull));
            entity.hurtMarked = true;
        }
    }

    /**
     * 灰色漩涡线条：5 条螺旋臂从外向内收束，每 2 tick 在客户端本地绘制一次。
     *
     * <p>此前每个采样点都调用一次 {@code ServerLevel.sendParticles}，一个漩涡约 71 包/tick；
     * 改为客户端粒子后服务端零发包，同时 2 tick 节流把每个漩涡的粒子量控制在约 35 个/tick。
     */
    private void spawnMagnetVortexClient() {
        if (tickCount % 2 != 0) {
            return;
        }
        Vec3 center = position().add(0.0D, 0.12D, 0.0D);
        double spin = tickCount * 0.28D;
        DustParticleOptions dust = new DustParticleOptions(0x808080, 0.75F);
        int arms = 5;
        int samples = 14;
        for (int arm = 0; arm < arms; arm++) {
            double base = spin + arm * (Math.PI * 2.0D / arms);
            for (int i = 0; i < samples; i++) {
                double t = i / (double) (samples - 1);
                double radius = 4.2D * (1.0D - t) + 0.2D;
                double angle = base - t * 2.4D;
                double x = center.x + Math.cos(angle) * radius;
                double z = center.z + Math.sin(angle) * radius;
                double y = center.y + 0.05D + t * 0.55D;
                this.level().addParticle(dust, x, y, z, 0.0D, 0.0D, 0.0D);
            }
        }
        // 中心额外补一圈向下的收束粒子，强化吸引感。
        for (int i = 0; i < 6; i++) {
            this.level().addParticle(dust,
                    center.x + (this.random.nextDouble() - 0.5D) * 0.7D,
                    center.y + this.random.nextDouble() * 0.3D,
                    center.z + (this.random.nextDouble() - 0.5D) * 0.7D,
                    0.0D, 0.0D, 0.0D);
        }
    }

    private void releaseParalyzed(ServerLevel level) {
        for (UUID id : new ArrayList<>(paralyzed)) {
            Entity entity = level.getEntity(id);
            if (entity instanceof Mob mob) {
                mob.setNoAi(false);
            }
        }
        paralyzed.clear();
    }
}
