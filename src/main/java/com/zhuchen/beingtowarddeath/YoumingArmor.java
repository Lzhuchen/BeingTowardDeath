package com.zhuchen.beingtowarddeath;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.google.common.collect.Maps;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * 幽冥系列盔甲（头盔、胸甲、护腿、靴子）。
 *
 * <p>基础属性：护甲点数为头盔 4 / 胸甲 9 / 护腿 6 / 靴子 3，整套合计 22；
 * 盔甲韧性 3.0、击退抗性 0.1、附魔能力 15、耐久倍率 37，不可破坏且抗火。
 *
 * <p>四件单件效果互相独立（详见各方法）：
 * <ul>
 *   <li>头盔「幽冥洞察」：半径 16 格、不穿墙的敌对/精英/Boss 感知，数据同步给本人 HUD；</li>
 *   <li>胸甲「幽冥壁垒」：受实际生命伤害积累 0–100 能量，满后下次受伤自动触发吸收 8 点 / 2 秒；</li>
 *   <li>护腿「幽影步伐」：连续有效奔跑 3 秒获得 1 层幽影（最多 3 层，每层 8 秒），受击消耗 1 层减伤 15%；</li>
 *   <li>靴子「踏空」：潜行+跳跃滞空 2 秒（冷却 12 秒，可调方向），被动缓降；不免疫虚空与其他即死机制。</li>
 * </ul>
 *
 * <p>四件套（须四件齐穿，卸任意一件立即停止）：
 * <ul>
 *   <li>被动「生死轮转」：幽冥值 100 且受到足以致死伤害时保留 1 点生命、清除负面效果、
 *       释放半径 5 格幽冥冲击波并获得 3 秒 50% 减伤；消耗 100 幽冥值，冷却 180 秒；与幽冥降临互斥；</li>
 *   <li>主动「幽冥降临」：消耗 50 幽冥值，8 秒内半径 8 格内普通敌对减速 30%、
 *       范围内玩家造成伤害 +15%、受到伤害 -15%、每次攻击附加 2 点幽冥伤害；冷却 60 秒。</li>
 * </ul>
 *
 * <p>死亡掉落：四件套掉落后悬浮在死亡地点、发光且不会自行消失。
 */
public final class YoumingArmor {
    private YoumingArmor() {
    }

    /** 强制初始化本类；须在注册表事件触发前调用。 */
    public static void bootstrap() {
    }

    /** 幽冥盔甲的外观资源（{@code assets/beingtowarddeath/equipment/youming.json}）。 */
    public static final ResourceKey<EquipmentAsset> EQUIPMENT_ASSET = ResourceKey.create(
            EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "youming"));
    /** 幽冥盔甲的修复材料：幽冥锭。 */
    public static final TagKey<Item> REPAIR_INGREDIENT = TagKey.create(
            Registries.ITEM, Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "repairs_youming_armor"));

    /** 与下界合金相同的其余属性，仅护甲点数整体多 2。 */
    public static final ArmorMaterial MATERIAL = new ArmorMaterial(
            37,
            Maps.newEnumMap(Map.of(
                    ArmorType.BOOTS, 3,
                    ArmorType.LEGGINGS, 6,
                    ArmorType.CHESTPLATE, 9,
                    ArmorType.HELMET, 4)),
            15,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            3.0F,
            0.1F,
            REPAIR_INGREDIENT,
            EQUIPMENT_ASSET);

    public static final DeferredItem<Item> YOUMING_HELMET =
            BeingTowardDeath.ITEMS.registerItem("youming_helmet",
                    properties -> armor(properties, ArmorType.HELMET));
    public static final DeferredItem<Item> YOUMING_CHESTPLATE =
            BeingTowardDeath.ITEMS.registerItem("youming_chestplate",
                    properties -> armor(properties, ArmorType.CHESTPLATE));
    public static final DeferredItem<Item> YOUMING_LEGGINGS =
            BeingTowardDeath.ITEMS.registerItem("youming_leggings",
                    properties -> armor(properties, ArmorType.LEGGINGS));
    public static final DeferredItem<Item> YOUMING_BOOTS =
            BeingTowardDeath.ITEMS.registerItem("youming_boots",
                    properties -> armor(properties, ArmorType.BOOTS));

    private static Item armor(Item.Properties properties, ArmorType type) {
        return new Item(properties
                .humanoidArmor(MATERIAL, type)
                .component(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE)
                .fireResistant());
    }

    /** 该物品是否为幽冥盔甲四件套之一。 */
    public static boolean isArmorPiece(ItemStack stack) {
        return stack.is(YOUMING_HELMET.get()) || stack.is(YOUMING_CHESTPLATE.get())
                || stack.is(YOUMING_LEGGINGS.get()) || stack.is(YOUMING_BOOTS.get());
    }

    /** 已穿戴的幽冥盔甲件数（0～4）。 */
    public static int wornPieces(LivingEntity entity) {
        int pieces = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (isArmorPiece(entity.getItemBySlot(slot))) {
                pieces++;
            }
        }
        return pieces;
    }

    public static boolean hasHelmet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(YOUMING_HELMET.get());
    }

    public static boolean hasChestplate(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.CHEST).is(YOUMING_CHESTPLATE.get());
    }

    public static boolean hasLeggings(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.LEGS).is(YOUMING_LEGGINGS.get());
    }

    public static boolean hasBoots(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.FEET).is(YOUMING_BOOTS.get());
    }

    /** 四件套是否完整穿在对应部位。 */
    public static boolean fullSet(LivingEntity entity) {
        return hasHelmet(entity) && hasChestplate(entity) && hasLeggings(entity) && hasBoots(entity);
    }

    // ------------------------------------------------------------------
    // 每 tick 服务端逻辑
    // ------------------------------------------------------------------

    public static void tickPlayer(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!player.isAlive()) {
            return;
        }
        long now = level.getGameTime();
        YoumingData data = player.getData(BeingTowardDeath.YOUMING);
        tickSense(player, data, now);
        tickBarrier(player, data, now);
        tickShadow(player, data, now);
        tickBoots(player, data, now);
    }

    // ---- 幽冥头盔：幽冥洞察 ----

    private static void tickSense(ServerPlayer player, YoumingData data, long now) {
        if (!hasHelmet(player)) {
            if (!data.senseTargets.isEmpty()) {
                data.senseTargets.clear();
                data.dirty = true;
            }
            data.senseSent = false;
            return;
        }
        int interval = Math.max(1, BossConfig.YOUMING_HELMET_SENSE_INTERVAL_TICKS);
        if (data.senseSent && now % interval != 0L) {
            return;
        }
        data.senseSent = true;
        double radius = Math.max(0.0D, BossConfig.YOUMING_HELMET_SENSE_RADIUS);
        int maxTargets = Math.max(0, BossConfig.YOUMING_HELMET_SENSE_MAX_TARGETS);
        if (radius <= 0.0D || maxTargets <= 0) {
            if (!data.senseTargets.isEmpty()) {
                data.senseTargets.clear();
                data.dirty = true;
            }
            return;
        }
        double radiusSq = radius * radius;
        Vec3 eye = player.getEyePosition();
        AABB area = player.getBoundingBox().inflate(radius);
        List<YoumingData.SenseTarget> next = new ArrayList<>();
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, area,
                candidate -> candidate != player && candidate.isAlive() && !candidate.isSpectator()
                        && (candidate instanceof Enemy || YoumingSkills.isBossEntity(candidate)
                        || EliteMonster.isElite(candidate)))) {
            Vec3 center = target.getBoundingBox().getCenter();
            if (center.distanceToSqr(eye) > radiusSq) {
                continue;
            }
            if (!player.hasLineOfSight(target)) {
                continue;
            }
            boolean boss = YoumingSkills.isBossEntity(target);
            boolean elite = !boss && EliteMonster.isElite(target);
            boolean hostile = target instanceof Enemy;
            if (!boss && !elite && !hostile) {
                continue;
            }
            int kind = boss ? YoumingData.SenseTarget.KIND_BOSS
                    : (elite ? YoumingData.SenseTarget.KIND_ELITE : YoumingData.SenseTarget.KIND_HOSTILE);
            int layers = 0;
            int color = ShieldType.GRAY.color();
            int flags = 0;
            if (target instanceof YouMingBossEntity bossEntity) {
                layers = bossEntity.getShieldLayers();
                color = bossEntity.getShieldColorRgb();
                if (bossEntity.isShieldActive()) {
                    flags |= YoumingData.SenseTarget.FLAG_SHIELD_ACTIVE;
                }
                if (bossEntity.isShieldRecovering()) {
                    flags |= YoumingData.SenseTarget.FLAG_SHIELD_RECOVERING;
                }
            }
            if (target.isInvisible()) {
                flags |= YoumingData.SenseTarget.FLAG_INVISIBLE;
            }
            String name = target.getName().getString();
            if (name.length() > 64) {
                name = name.substring(0, 64);
            }
            next.add(new YoumingData.SenseTarget(target.getId(), name, center.x, center.y, center.z,
                    target.getHealth(), target.getMaxHealth(), kind, layers, color, flags));
        }
        next.sort(Comparator.comparingDouble(t -> player.distanceToSqr(t.x(), t.y(), t.z())));
        if (next.size() > maxTargets) {
            next = new ArrayList<>(next.subList(0, maxTargets));
        }
        if (!next.equals(data.senseTargets)) {
            data.senseTargets.clear();
            data.senseTargets.addAll(next);
            data.dirty = true;
        }
    }

    // ---- 幽冥胸甲：幽冥壁垒 ----

    private static void tickBarrier(ServerPlayer player, YoumingData data, long now) {
        if (!hasChestplate(player) && data.barrierActiveUntil != 0L) {
            data.barrierActiveUntil = 0L;
            data.barrierPool = 0.0D;
            data.dirty = true;
        }
        if (data.barrierActiveUntil != 0L && now >= data.barrierActiveUntil) {
            data.barrierActiveUntil = 0L;
            data.barrierPool = 0.0D;
            data.dirty = true;
        }
        if (data.barrierEnergy > 0.0D) {
            long timeout = Math.max(0, BossConfig.YOUMING_BARRIER_COMBAT_TIMEOUT_TICKS);
            if (now - data.barrierLastCombatTick >= timeout) {
                double decay = Math.max(0.0D, BossConfig.YOUMING_BARRIER_DECAY_PER_SECOND) / 20.0D;
                double before = data.barrierEnergy;
                data.barrierEnergy = Math.max(0.0D, data.barrierEnergy - decay);
                if (data.barrierEnergy != before) {
                    data.dirty = true;
                }
            }
        }
    }

    private static void gainBarrierEnergy(ServerPlayer player, YoumingData data, float healthDamage, long now) {
        if (!hasChestplate(player) || healthDamage <= 0.0F) {
            return;
        }
        double multiplier = Math.max(0.0D, BossConfig.YOUMING_BARRIER_GAIN_MULTIPLIER);
        double perHitCap = Math.max(0.0D, BossConfig.YOUMING_BARRIER_GAIN_PER_HIT_CAP);
        double perSecondCap = Math.max(0.0D, BossConfig.YOUMING_BARRIER_GAIN_PER_SECOND_CAP);
        double gain = Math.min(healthDamage * multiplier, perHitCap);
        long second = now / 20L;
        if (data.barrierGainSecond != second) {
            data.barrierGainSecond = second;
            data.barrierGainThisSecond = 0.0D;
        }
        double room = Math.max(0.0D, perSecondCap - data.barrierGainThisSecond);
        gain = Math.min(gain, room);
        double cap = Math.max(1.0D, BossConfig.YOUMING_BARRIER_MAX_ENERGY);
        double before = Math.clamp(data.barrierEnergy, 0.0D, cap);
        double after = Math.min(cap, before + gain);
        if (after > before) {
            data.barrierEnergy = after;
            data.barrierGainThisSecond += after - before;
            data.dirty = true;
        }
        data.barrierLastCombatTick = now;
    }

    // ---- 幽冥护腿：幽影步伐 ----

    private static void tickShadow(ServerPlayer player, YoumingData data, long now) {
        if (!hasLeggings(player)) {
            data.shadowSprintTicks = 0;
            data.clearShadowStacks();
            return;
        }
        data.shadowStacks(now); // 清理过期层数
        double minMove = Math.max(0.0D, BossConfig.YOUMING_SHADOW_MIN_HORIZONTAL_MOVE);
        boolean moving = player.getDeltaMovement().horizontalDistance() >= minMove;
        boolean valid = player.isSprinting() && !player.isPassenger() && player.onGround()
                && !player.isFallFlying() && !player.getAbilities().flying
                && !player.isInWater() && !player.isInLava()
                && !player.onClimbable() && !player.isSpectator() && moving;
        if (!valid) {
            if (data.shadowSprintTicks != 0) {
                data.shadowSprintTicks = 0;
                data.dirty = true;
            }
            return;
        }
        int need = Math.max(1, BossConfig.YOUMING_SHADOW_SPRINT_TICKS);
        if (data.shadowSprintTicks < need) {
            data.shadowSprintTicks++;
        }
        if (data.shadowSprintTicks >= need) {
            int maxStacks = Math.clamp(BossConfig.YOUMING_SHADOW_MAX_STACKS, 1, 3);
            int duration = Math.max(1, BossConfig.YOUMING_SHADOW_DURATION_TICKS);
            boolean added = data.addShadowStack(now, duration, maxStacks);
            // 无论是否已满层，本次 3 秒冲刺视为结算完毕，之后需要再持续奔跑 3 秒才会再次尝试叠加。
            data.shadowSprintTicks = 0;
            data.dirty = true;
            if (added) {
                if (player.level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(),
                            player.getY() + player.getBbHeight() * 0.5D, player.getZ(),
                            8, 0.3D, 0.4D, 0.3D, 0.01D);
                }
            }
        }
    }

    // ---- 幽冥靴子：踏空 + 被动缓降 ----

    private static void tickBoots(ServerPlayer player, YoumingData data, long now) {
        boolean has = hasBoots(player);
        if (data.bootsHoverUntil > 0L) {
            if (!has || !player.isAlive() || player.isSpectator() || now >= data.bootsHoverUntil) {
                data.bootsHoverUntil = 0L;
                data.dirty = true;
                endHover(player);
            } else {
                applyHoverMovement(player);
                Input hoverInput = player.getLastClientInput();
                data.bootsPrevJump = hoverInput.jump();
                data.bootsPrevShift = player.isShiftKeyDown();
                return;
            }
        }
        Input input = player.getLastClientInput();
        boolean shift = player.isShiftKeyDown();
        boolean jump = input.jump();
        if (has) {
            int slowTicks = Math.max(1, BossConfig.YOUMING_BOOTS_SLOW_FALL_TICKS);
            MobEffectInstance current = player.getEffect(MobEffects.SLOW_FALLING);
            if (current == null || current.getDuration() <= 5 || current.getAmplifier() != 0) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, slowTicks, 0,
                        true, false, true));
            }
            if (shift && jump && !(data.bootsPrevShift && data.bootsPrevJump)
                    && now >= data.bootsHoverCooldownUntil && !player.isPassenger()
                    && !player.getAbilities().flying && !player.isSpectator() && player.isAlive()) {
                data.bootsHoverCooldownUntil = now + Math.max(0, BossConfig.YOUMING_BOOTS_HOVER_COOLDOWN_TICKS);
                data.bootsHoverUntil = now + Math.max(1, BossConfig.YOUMING_BOOTS_HOVER_TICKS);
                data.dirty = true;
                player.setNoGravity(true);
                player.fallDistance = 0.0F;
                Vec3 motion = player.getDeltaMovement();
                player.setDeltaMovement(motion.x, Math.max(motion.y, 0.15D), motion.z);
                player.hurtMarked = true;
                player.playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.6F, 1.4F);
            }
        }
        data.bootsPrevJump = jump;
        data.bootsPrevShift = shift;
    }

    private static void applyHoverMovement(ServerPlayer player) {
        Input input = player.getLastClientInput();
        double forward = (input.forward() ? 1.0D : 0.0D) - (input.backward() ? 1.0D : 0.0D);
        double strafe = (input.right() ? 1.0D : 0.0D) - (input.left() ? 1.0D : 0.0D);
        double yaw = Math.toRadians(player.getYRot());
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        // 前进向量 (-sin, cos)，右方向向量 (-cos, -sin)
        double moveX = -sin * forward - cos * strafe;
        double moveZ = cos * forward - sin * strafe;
        double len = Math.hypot(moveX, moveZ);
        if (len > 1.0D) {
            moveX /= len;
            moveZ /= len;
        }
        double speed = 0.30D;
        double vertical = 0.0D;
        if (input.jump()) {
            vertical += 0.22D;
        }
        if (input.shift()) {
            vertical -= 0.22D;
        }
        Vec3 current = player.getDeltaMovement();
        double vx = moveX * speed + current.x * 0.35D;
        double vz = moveZ * speed + current.z * 0.35D;
        double vy = vertical != 0.0D ? vertical : current.y * 0.20D;
        player.setDeltaMovement(vx, vy, vz);
        player.fallDistance = 0.0F;
        player.hurtMarked = true;
    }

    private static void endHover(ServerPlayer player) {
        // 滞空期间由本模组设置了 noGravity；结束时无论是否旁观都恢复，避免切回生存后残留无重力。
        player.setNoGravity(false);
        player.fallDistance = 0.0F;
        player.hurtMarked = true;
    }

    // ------------------------------------------------------------------
    // 受伤结算（由 BeingTowardDeath 以 LOWEST 优先级调用）
    // ------------------------------------------------------------------

    /**
     * 玩家作为受害者时：生死轮转减伤、幽冥降临减伤、幽影步伐消耗减伤、
     * 幽冥壁垒触发/吸收，以及满足条件时的「生死轮转」保命触发。
     */
    public static void onPreDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        float damage = event.getNewDamage();
        if (damage <= 0.0F) {
            return;
        }
        long now = level.getGameTime();
        YoumingData data = player.getData(BeingTowardDeath.YOUMING);
        boolean full = fullSet(player);

        if (!full && data.lifeDeathUntil != 0L) {
            data.lifeDeathUntil = 0L;
            data.dirty = true;
        }

        // 虚空、/kill 等穿透无敌的即死来源不受幽冥系列任何减伤/吸收影响，保证不规避即死机制。
        DamageSource incoming = event.getSource();
        boolean lethalBypass = incoming.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                || incoming.is(DamageTypes.FELL_OUT_OF_WORLD)
                || incoming.is(DamageTypes.GENERIC_KILL);

        if (!lethalBypass) {
            // 生死轮转触发后的 3 秒 50% 减伤（须四件齐穿）
            if (full && now < data.lifeDeathUntil) {
                damage *= (float) (1.0D - Math.clamp(BossConfig.YOUMING_LIFE_DEATH_DAMAGE_REDUCTION, 0.0D, 1.0D));
            }

            // 幽冥降临范围内玩家受到伤害 -15%（不叠加）
            damage = YoumingSkills.reduceIncomingDamage(player, damage, now);

            // 幽影步伐：每次受击最多消耗 1 层，减伤 15%
            if (hasLeggings(player) && damage > 0.0F && data.consumeShadowStack(now)) {
                damage *= (float) (1.0D - Math.clamp(BossConfig.YOUMING_SHADOW_DAMAGE_REDUCTION, 0.0D, 0.95D));
                level.sendParticles(ParticleTypes.SMOKE, player.getX(),
                        player.getY() + player.getBbHeight() * 0.5D, player.getZ(),
                        6, 0.3D, 0.3D, 0.3D, 0.01D);
            }

            // 幽冥壁垒：已触发窗口内吸收，或能量满时自动触发
            if (hasChestplate(player)) {
                damage = applyBarrierAbsorb(player, data, damage, now);
            } else if (data.barrierActiveUntil != 0L) {
                data.barrierActiveUntil = 0L;
                data.barrierPool = 0.0D;
                data.dirty = true;
            }
        }

        // 生死轮转：四件套 + 幽冥值 100 + 足以致死 + 冷却完毕 + 未处于幽冥降临
        // 虚空/ /kill 等穿透无敌的即死来源不触发，避免规避即死机制。
        if (full && !lethalBypass && damage > 0.0F
                && now >= data.lifeDeathCooldownUntil && now >= data.lifeDeathUntil
                && now >= data.descentUntil) {
            double need = YoumingData.maxEnergy();
            float effectiveHealth = player.getHealth() + player.getAbsorptionAmount();
            if (data.clampedEnergy() + 1.0E-6D >= need && damage >= effectiveHealth - 1.0E-4F) {
                if (data.consumeEnergy(need)) {
                    data.lifeDeathCooldownUntil = now + Math.max(0, BossConfig.YOUMING_LIFE_DEATH_COOLDOWN_TICKS);
                    data.lifeDeathUntil = now + Math.max(0, BossConfig.YOUMING_LIFE_DEATH_REDUCTION_TICKS);
                    data.barrierLastCombatTick = now;
                    data.dirty = true;
                    event.setNewDamage(0.0F);
                    player.setHealth(1.0F);
                    player.clearFire();
                    clearHarmfulEffects(player);
                    YoumingSkills.lifeDeathShockwave(player, level, now);
                    player.sendOverlayMessage(Component.translatable(
                            "message.beingtowarddeath.youming_life_death_trigger").withStyle(ChatFormatting.GOLD));
                    player.playSound(SoundEvents.TOTEM_USE, 1.0F, 0.8F);
                    return;
                }
            }
        }

        event.setNewDamage(Math.max(0.0F, damage));
    }

    private static float applyBarrierAbsorb(ServerPlayer player, YoumingData data, float damage, long now) {
        double cap = Math.max(1.0D, BossConfig.YOUMING_BARRIER_MAX_ENERGY);
        if (data.barrierActiveUntil != 0L) {
            if (now >= data.barrierActiveUntil || data.barrierPool <= 1.0E-6D) {
                data.barrierActiveUntil = 0L;
                data.barrierPool = 0.0D;
                data.dirty = true;
            } else {
                double absorbed = Math.min(data.barrierPool, Math.max(0.0D, damage));
                if (absorbed > 0.0D) {
                    data.barrierPool = Math.max(0.0D, data.barrierPool - absorbed);
                    damage = (float) Math.max(0.0D, damage - absorbed);
                    data.barrierLastCombatTick = now;
                    data.dirty = true;
                }
                if (data.barrierPool <= 1.0E-6D) {
                    data.barrierActiveUntil = 0L;
                    data.barrierPool = 0.0D;
                    data.dirty = true;
                }
                return damage;
            }
        }
        if (damage > 0.0F && data.barrierEnergy + 1.0E-6D >= cap && now >= data.barrierCooldownUntil) {
            data.barrierEnergy = 0.0D;
            data.barrierCooldownUntil = now + Math.max(0, BossConfig.YOUMING_BARRIER_COOLDOWN_TICKS);
            data.barrierActiveUntil = now + Math.max(1, BossConfig.YOUMING_BARRIER_ABSORB_TICKS);
            data.barrierPool = Math.max(0.0D, BossConfig.YOUMING_BARRIER_ABSORB_AMOUNT);
            data.barrierLastCombatTick = now;
            data.dirty = true;
            player.sendOverlayMessage(Component.translatable(
                    "message.beingtowarddeath.youming_barrier_trigger").withStyle(ChatFormatting.LIGHT_PURPLE));
            player.playSound(SoundEvents.ANVIL_LAND, 0.6F, 1.8F);
            if (data.barrierPool > 0.0D) {
                double absorbed = Math.min(data.barrierPool, Math.max(0.0D, damage));
                if (absorbed > 0.0D) {
                    data.barrierPool = Math.max(0.0D, data.barrierPool - absorbed);
                    damage = (float) Math.max(0.0D, damage - absorbed);
                }
                if (data.barrierPool <= 1.0E-6D) {
                    data.barrierPool = 0.0D;
                    data.barrierActiveUntil = 0L;
                }
            }
        }
        return Math.max(0.0F, damage);
    }

    private static void clearHarmfulEffects(ServerPlayer player) {
        for (MobEffectInstance instance : new ArrayList<>(player.getActiveEffects())) {
            if (instance.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                player.removeEffect(instance.getEffect());
            }
        }
    }

    /** 玩家作为受害者受到实际生命伤害后：积累幽冥值与幽冥壁垒能量。 */
    public static void onPostDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) {
            return;
        }
        if (BeingTowardDeath.isApplyingExtra()) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        float healthDamage = event.getHealthDamage();
        if (healthDamage <= 0.0F) {
            return;
        }
        if (isSelfDamage(player, event.getSource())) {
            return;
        }
        long now = level.getGameTime();
        YoumingData data = player.getData(BeingTowardDeath.YOUMING);
        if (wornPieces(player) > 0) {
            double gain = Math.min(
                    healthDamage * Math.max(0.0D, BossConfig.YOUMING_ENERGY_GAIN_PER_DAMAGE_TAKEN),
                    Math.max(0.0D, BossConfig.YOUMING_ENERGY_GAIN_TAKEN_CAP));
            if (gain > 0.0D) {
                data.addEnergy(gain);
            }
        }
        if (hasChestplate(player)) {
            gainBarrierEnergy(player, data, healthDamage, now);
        }
    }

    /** 过滤自伤、己方投射物与无来源/穿透无敌环境伤害，避免刷能量。 */
    public static boolean isSelfDamage(Player player, DamageSource source) {
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)
                || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true;
        }
        Entity entity = source.getEntity();
        if (entity == null) {
            return true;
        }
        if (entity == player) {
            return true;
        }
        Entity direct = source.getDirectEntity();
        if (direct == player) {
            return true;
        }
        if (direct instanceof Projectile projectile && projectile.getOwner() == player) {
            return true;
        }
        return entity instanceof Projectile projectile && projectile.getOwner() == player;
    }

    // ------------------------------------------------------------------
    // 生命周期与死亡掉落
    // ------------------------------------------------------------------

    public static void onPlayerDeath(ServerPlayer player) {
        YoumingData data = player.getData(BeingTowardDeath.YOUMING);
        if (data.bootsHoverUntil > 0L) {
            player.setNoGravity(false);
        }
        data.bootsHoverUntil = 0L;
        data.clearAfterDeath();
    }

    public static void onPlayerLoggedOut(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            YoumingData data = serverPlayer.getData(BeingTowardDeath.YOUMING);
            if (data.bootsHoverUntil > 0L) {
                serverPlayer.setNoGravity(false);
            }
            data.bootsHoverUntil = 0L;
            data.clearAfterLogout();
        }
    }

    /** 死亡掉落：幽冥盔甲不散开，而是悬浮在死亡地点、发光且不会自行消失。 */
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        for (ItemEntity drop : event.getDrops()) {
            if (!isArmorPiece(drop.getItem())) {
                continue;
            }
            drop.setNoGravity(true);
            drop.setDeltaMovement(Vec3.ZERO);
            drop.setGlowingTag(true);
            drop.lifespan = Integer.MAX_VALUE;
        }
    }
}
