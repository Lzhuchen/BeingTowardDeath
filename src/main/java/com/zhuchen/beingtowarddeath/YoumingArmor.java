package com.zhuchen.beingtowarddeath;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.google.common.collect.Maps;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * 幽冥锭材质的盔甲套装（头盔、胸甲、护腿、靴子）。
 *
 * <p>属性：护甲点数为头盔 4 / 胸甲 9 / 护腿 6 / 靴子 3，整套合计 22，比下界合金整套多 2；
 * 盔甲韧性 3.0、击退抗性 0.1、附魔能力 15、耐久倍率 37，其余与下界合金一致。
 *
 * <p>特殊效果：
 * <ul>
 *   <li>不可破坏（{@code minecraft:unbreakable} 组件）且抗火，不会被任何伤害损耗；</li>
 *   <li>穿戴整套时不会掉入虚空：{@code out_of_world} 伤害被取消，且位于世界最低建筑
 *       （基岩层）下方一格时停住并悬浮；</li>
 *   <li>受伤时每件盔甲提供 1 点固有减伤与 5% 比例减伤（无视伤害类型，可配置）；</li>
 *   <li>套装反伤：整套时受到伤害后，把实际损失生命的 50% 以随机伤害类型反弹给
 *       攻击者与周围敌对生物（比例与半径可配置）；</li>
 *   <li>死亡掉落：四件套掉落后悬浮在死亡地点、发光且不会自行消失。</li>
 * </ul>
 *
 * <p>获取：钻石套以彼岸花为模板、幽冥锭（{@code beingtowarddeath:eclipse_ore}）为材料，
 * 在锻造台升级。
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

    /** 套装反伤可用的随机伤害类型（均为原版类型）。 */
    private static final List<ResourceKey<DamageType>> REFLECT_TYPES = List.of(
            DamageTypes.MAGIC,
            DamageTypes.WITHER,
            DamageTypes.DRAGON_BREATH,
            DamageTypes.FREEZE,
            DamageTypes.LIGHTNING_BOLT,
            DamageTypes.FIREBALL,
            DamageTypes.SONIC_BOOM,
            DamageTypes.EXPLOSION,
            DamageTypes.THORNS,
            DamageTypes.INDIRECT_MAGIC,
            DamageTypes.WIND_CHARGE,
            DamageTypes.FIREWORKS);
    /** 标记正在结算反伤，避免反伤伤害再次触发反伤。 */
    private static final ThreadLocal<Boolean> REFLECTING = ThreadLocal.withInitial(() -> false);
    /** 正在虚空悬浮的玩家（用于离开虚空或登出时恢复重力）。 */
    private static final Set<UUID> HOVERING = new HashSet<>();

    private static Item armor(Item.Properties properties, ArmorType type) {
        return new Item(properties
                .humanoidArmor(MATERIAL, type)
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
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

    /** 受伤时：整套免疫虚空；每件提供固定减伤与比例减伤（无视伤害类型）。 */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        int pieces = wornPieces(player);
        if (pieces <= 0) {
            return;
        }
        if (pieces >= 4 && event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
            event.setCanceled(true);
            return;
        }
        float amount = event.getAmount();
        if (amount <= 0.0F) {
            return;
        }
        double flat = Math.max(0.0D, BossConfig.YOUMING_ARMOR_FLAT_REDUCTION) * pieces;
        double proportional = Math.min(0.95D,
                Math.max(0.0D, BossConfig.YOUMING_ARMOR_PROPORTIONAL_REDUCTION) * pieces);
        event.setAmount((float) Math.max(0.0D, (amount - flat) * (1.0D - proportional)));
    }

    /** 整套幽冥盔甲：不会掉入虚空，停在世界最低建筑下方一格并悬浮；潜行可返回主世界出生点。 */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.isSpectator() || player.getAbilities().flying) {
            return;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        boolean hovering = HOVERING.contains(player.getUUID());
        if (wornPieces(player) < 4) {
            if (hovering) {
                releaseHover(serverPlayer);
            }
            return;
        }
        if (player.getY() >= player.level().getMinY()) {
            if (hovering) {
                releaseHover(serverPlayer);
            }
            return;
        }
        // 位于世界最低处下方：关闭重力（同时避开服务器的悬空飞行判定）并同步坐标到客户端。
        double floorY = player.level().getMinY() - 1.0D;
        HOVERING.add(player.getUUID());
        serverPlayer.setNoGravity(true);
        serverPlayer.setDeltaMovement(Vec3.ZERO);
        serverPlayer.fallDistance = 0.0F;
        if (Math.abs(player.getY() - floorY) > 0.01D) {
            serverPlayer.teleportTo(player.getX(), floorY, player.getZ());
        }
        if (serverPlayer.isShiftKeyDown()) {
            // 潜行脱困：送回主世界出生点，避免在末地虚空等位置死不掉也上不去。
            BlockPos spawn = serverPlayer.level().getServer().overworld().getRespawnData().pos();
            releaseHover(serverPlayer);
            serverPlayer.teleportTo(serverPlayer.level().getServer().overworld(),
                    spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D,
                    Set.of(), serverPlayer.getYRot(), serverPlayer.getXRot(), true);
            serverPlayer.sendOverlayMessage(Component.translatable(
                    "message.beingtowarddeath.youming_armor.void_rescue"));
            return;
        }
        if (serverPlayer.tickCount % 40 == 0) {
            serverPlayer.sendOverlayMessage(Component.translatable(
                    "message.beingtowarddeath.youming_armor.void_hint"));
        }
    }

    /** 结束虚空悬浮并恢复重力。 */
    private static void releaseHover(ServerPlayer player) {
        HOVERING.remove(player.getUUID());
        player.setNoGravity(false);
    }

    /** 登出时结束悬浮，避免 NoGravity 被写入存档。 */
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            releaseHover(player);
        }
    }

    /** 套装反伤：受到伤害后把实际损失生命的 50% 以随机伤害类型反弹给攻击者与周围敌对生物。 */
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Player player) || wornPieces(player) < 4) {
            return;
        }
        if (REFLECTING.get()) {
            return;
        }
        float taken = event.getHealthDamage();
        if (taken <= 0.0F) {
            return;
        }
        double ratio = Mth.clamp(BossConfig.YOUMING_ARMOR_REFLECT_RATIO, 0.0D, 1.0D);
        float reflected = (float) (taken * ratio);
        if (reflected <= 0.0F || !(player.level() instanceof ServerLevel level)) {
            return;
        }

        RandomSource random = player.getRandom();
        ResourceKey<DamageType> type = REFLECT_TYPES.get(random.nextInt(REFLECT_TYPES.size()));
        Entity attacker = event.getSource().getEntity();
        // 反伤归属穿甲玩家：击杀计入玩家，敌对生物仇恨指向玩家而不是互相攻击。
        DamageSource source = level.damageSources().source(type, player);

        List<LivingEntity> targets = new ArrayList<>();
        if (attacker instanceof LivingEntity living && living != player && living.isAlive()) {
            targets.add(living);
        }
        double radius = Math.max(0.0D, BossConfig.YOUMING_ARMOR_REFLECT_RADIUS);
        if (radius > 0.0D) {
            targets.addAll(level.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(radius),
                    candidate -> candidate != player && candidate != attacker
                            && candidate.isAlive() && candidate instanceof Enemy));
        }
        if (targets.isEmpty()) {
            return;
        }
        REFLECTING.set(true);
        try {
            for (LivingEntity target : targets) {
                target.hurtServer(level, source, reflected);
            }
        } finally {
            REFLECTING.set(false);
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
