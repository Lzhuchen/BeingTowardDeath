package com.zhuchen.beingtowarddeath;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * 白玫瑰：护符。击杀亡灵记录其类型（每种 +1% 对亡灵伤害），并按击杀难度积累净化值解锁等级效果。
 */
public class WhiteRoseItem extends Item implements ICurioItem {
    public static final String CHARM_SLOT = "charm";
    public static final String PURIFY_KEY = "white_rose_purify";
    public static final String TYPES_KEY = "white_rose_types";
    public static final int MAX_LEVEL = 5;

    public WhiteRoseItem(Item.Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        if (!CHARM_SLOT.equals(slotContext.identifier())) {
            return false;
        }
        if (!(slotContext.entity() instanceof Player player)) {
            return true;
        }
        // 同一玩家最多佩戴一个白玫瑰 / 纯洁之花。
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.getStacksHandler(CHARM_SLOT))
                .map(handler -> {
                    for (int slot = 0; slot < handler.getSlots(); slot++) {
                        if (slot == slotContext.index()) {
                            continue;
                        }
                        if (handler.getStacks().getStackInSlot(slot).getItem() instanceof WhiteRoseItem) {
                            return false;
                        }
                    }
                    return true;
                })
                .orElse(true);
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (slotContext.entity() instanceof ServerPlayer player
                && player.level().getGameTime() % 20L == 0L
                && getLevel(stack) >= 4) {
            applySlownessAura(player);
        }
    }

    private static CompoundTag customTag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static int getPurification(ItemStack stack) {
        return customTag(stack).getIntOr(PURIFY_KEY, 0);
    }

    public static void setPurification(ItemStack stack, int value) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (value <= 0) {
                tag.remove(PURIFY_KEY);
            } else {
                tag.putInt(PURIFY_KEY, value);
            }
        });
    }

    public static List<String> getKilledTypes(ItemStack stack) {
        ListTag list = customTag(stack).getListOrEmpty(TYPES_KEY);
        List<String> result = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            String type = list.getStringOr(i, "");
            if (!type.isEmpty() && !result.contains(type)) {
                result.add(type);
            }
        }
        return result;
    }

    /** 记录一种亡灵生物类型；已记录过则返回 false。 */
    public static boolean addKilledType(ItemStack stack, String typeId) {
        if (typeId == null || typeId.isEmpty()) {
            return false;
        }
        List<String> existing = getKilledTypes(stack);
        if (existing.contains(typeId)) {
            return false;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            ListTag list = new ListTag();
            for (String type : existing) {
                list.add(StringTag.valueOf(type));
            }
            list.add(StringTag.valueOf(typeId));
            tag.put(TYPES_KEY, list);
        });
        return true;
    }

    /** 击杀亡灵：记录类型并增加净化值，返回本次获得的净化值。 */
    public static int recordUndeadKill(ItemStack stack, LivingEntity entity) {
        if (!isUndead(entity)) {
            return 0;
        }
        addKilledType(stack, typeId(entity));
        int gain = purifyGain(entity);
        setPurification(stack, getPurification(stack) + gain);
        return gain;
    }

    public static int purifyGain(LivingEntity entity) {
        double divisor = Math.max(0.01D, BossConfig.WHITE_ROSE_PURIFY_HEALTH_DIVISOR);
        double health = Math.max(1.0D, entity.getMaxHealth());
        return Math.max(1, (int) Math.round(health / divisor));
    }

    public static boolean isUndead(Entity entity) {
        return entity != null && entity.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD);
    }

    public static String typeId(Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }

    public static int getLevel(ItemStack stack) {
        if (stack.getItem() instanceof PureFlowerItem) {
            return MAX_LEVEL;
        }
        return getLevel(getPurification(stack));
    }

    /** 返回玩家当前佩戴的白玫瑰或纯洁之花；未佩戴时为空。 */
    public static ItemStack findWorn(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.findFirstCurio(
                        stack -> stack.getItem() instanceof WhiteRoseItem))
                .map(result -> result.stack())
                .orElse(ItemStack.EMPTY);
    }

    /** 召唤凋零•灾厄所需的净化值（不低于 5 级阈值）。 */
    public static int witherPurifyRequired() {
        return Math.max(BossConfig.WHITE_ROSE_PURIFY_LEVEL5, BossConfig.WHITE_ROSE_WITHER_PURIFY);
    }

    /** 白玫瑰是否已积累足够净化值以触发凋零•灾厄。 */
    public static boolean canSummonCalamityWither(ItemStack stack) {
        return getPurification(stack) >= witherPurifyRequired();
    }

    public static int getLevel(int purification) {
        if (purification >= BossConfig.WHITE_ROSE_PURIFY_LEVEL5) {
            return 5;
        }
        if (purification >= BossConfig.WHITE_ROSE_PURIFY_LEVEL4) {
            return 4;
        }
        if (purification >= BossConfig.WHITE_ROSE_PURIFY_LEVEL3) {
            return 3;
        }
        if (purification >= BossConfig.WHITE_ROSE_PURIFY_LEVEL2) {
            return 2;
        }
        if (purification >= BossConfig.WHITE_ROSE_PURIFY_LEVEL1) {
            return 1;
        }
        return 0;
    }

    /** 下一等级所需净化值；已满级返回 -1。 */
    public static int nextPurifyThreshold(int level) {
        return switch (level) {
            case 0 -> BossConfig.WHITE_ROSE_PURIFY_LEVEL1;
            case 1 -> BossConfig.WHITE_ROSE_PURIFY_LEVEL2;
            case 2 -> BossConfig.WHITE_ROSE_PURIFY_LEVEL3;
            case 3 -> BossConfig.WHITE_ROSE_PURIFY_LEVEL4;
            case 4 -> BossConfig.WHITE_ROSE_PURIFY_LEVEL5;
            default -> -1;
        };
    }

    /** 对亡灵伤害倍率：每记录一种类型 +1%，1 级额外 +5%。 */
    public static float undeadDamageMultiplier(ItemStack stack) {
        double bonus = getKilledTypes(stack).size() * BossConfig.WHITE_ROSE_DAMAGE_PER_TYPE;
        if (getLevel(stack) >= 1) {
            bonus += BossConfig.WHITE_ROSE_LEVEL1_DAMAGE_BONUS;
        }
        return (float) Math.max(0.0D, 1.0D + bonus);
    }

    public static float undeadDamageReduction(ItemStack stack) {
        return getLevel(stack) >= 2
                ? (float) Math.max(0.0D, Math.min(1.0D, BossConfig.WHITE_ROSE_LEVEL2_DAMAGE_REDUCTION))
                : 0.0F;
    }

    public static float killHeal(ItemStack stack) {
        return getLevel(stack) >= 3 ? (float) Math.max(0.0D, BossConfig.WHITE_ROSE_LEVEL3_HEAL) : 0.0F;
    }

    private static void applySlownessAura(ServerPlayer player) {
        double radius = Math.max(0.0D, BossConfig.WHITE_ROSE_LEVEL4_RADIUS);
        if (radius <= 0.0D) {
            return;
        }
        int duration = Math.max(1, BossConfig.WHITE_ROSE_LEVEL4_SLOWNESS_TICKS);
        AABB area = player.getBoundingBox().inflate(radius);
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity != player && entity.isAlive() && isUndead(entity))) {
            if (target.distanceToSqr(player) <= radius * radius) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, duration, 0, false, false, true));
            }
        }
    }

    /** 5 级：对前方 3×3 范围内的其他亡灵造成本次攻击伤害（只伤害亡灵，不伤害玩家或其他生物）。 */
    public static void splashUndead(ServerPlayer player, LivingEntity primaryTarget, float damage) {
        if (damage <= 0.0F || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 look = player.getLookAngle();
        Vec3 center = player.getEyePosition().add(look.scale(2.0D));
        double half = 1.5D;
        AABB area = new AABB(
                center.x - half, center.y - half, center.z - half,
                center.x + half, center.y + half, center.z + half);
        DamageSource source = BeingTowardDeath.source(level, DamageTypes.PLAYER_ATTACK, player);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity != player && entity != primaryTarget && entity.isAlive() && isUndead(entity))) {
            BeingTowardDeath.runAsExtra(() -> target.hurtServer(level, source, damage));
        }
    }
}
