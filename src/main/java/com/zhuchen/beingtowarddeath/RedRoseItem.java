package com.zhuchen.beingtowarddeath;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.AABB;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * 红玫瑰：护符。攻击吸血并积累鲜血值；鲜血值随时间衰减，过低触发惩罚，过高提供增益，溢出时造成范围伤害。
 */
public class RedRoseItem extends Item implements ICurioItem {
    public static final String CHARM_SLOT = "charm";
    public static final String BLOOD_KEY = "red_rose_blood";
    public static final String PEAK_BLOOD_KEY = "red_rose_peak_blood";
    public static final String KILLS_KEY = "red_rose_kills";
    public static final String LAST_DECAY_KEY = "red_rose_last_decay";

    public static final double SPAWN_BLOOD = 100.0D;
    public static final double KILL_HEAL_THRESHOLD = 100.0D;
    public static final double ATTACK_BONUS_THRESHOLD = 200.0D;
    public static final double ATTACK_SPEED_THRESHOLD = 400.0D;
    public static final double KNOCKBACK_IMMUNE_THRESHOLD = 600.0D;
    public static final double DAMAGE_REDUCTION_THRESHOLD = 800.0D;

    private static final Identifier ATTACK_DAMAGE_ID =
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "red_rose_attack_damage");
    private static final Identifier ATTACK_SPEED_ID =
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "red_rose_attack_speed");
    private static final int EFFECT_REFRESH_TICKS = 40;

    public RedRoseItem(Item.Properties properties) {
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
        // 同一玩家最多佩戴一个红玫瑰 / 染血之花。
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.getStacksHandler(CHARM_SLOT))
                .map(handler -> {
                    for (int slot = 0; slot < handler.getSlots(); slot++) {
                        if (slot == slotContext.index()) {
                            continue;
                        }
                        if (handler.getStacks().getStackInSlot(slot).getItem() instanceof RedRoseItem) {
                            return false;
                        }
                    }
                    return true;
                })
                .orElse(true);
    }

    @Override
    public void onEquip(SlotContext slotContext, ItemStack previousStack, ItemStack stack) {
        if (slotContext.entity() instanceof ServerPlayer player && !player.level().isClientSide()) {
            setLastDecay(stack, player.level().getGameTime());
            updateAttributes(player, effectiveBlood(stack));
        }
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        if (slotContext.entity() instanceof Player player && !player.level().isClientSide()) {
            removeAttributes(player);
        }
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof ServerPlayer player) || player.level().isClientSide()) {
            return;
        }
        long now = player.level().getGameTime();
        int decayTicks = Math.max(1, BossConfig.RED_ROSE_DECAY_TICKS);
        long lastDecay = getLastDecay(stack);
        if (lastDecay <= 0L) {
            setLastDecay(stack, now);
        } else if (now - lastDecay >= decayTicks) {
            long steps = (now - lastDecay) / decayTicks;
            setBlood(stack, getBlood(stack) - (double) steps);
            setLastDecay(stack, lastDecay + steps * decayTicks);
        }
        double blood = getBlood(stack);
        updateAttributes(player, blood);
        if (now % 20L == 0L) {
            applyLowBloodEffects(player, blood);
        }
        if (blood < 0.0D) {
            int interval = Math.max(1, BossConfig.RED_ROSE_LOW_BLOOD_INTERVAL_TICKS);
            if (now % interval == 0L) {
                float damage = (float) Math.max(0.0D, BossConfig.RED_ROSE_LOW_BLOOD_DAMAGE);
                if (damage > 0.0F && player.isAlive() && player.level() instanceof ServerLevel level) {
                    player.hurtServer(level, level.damageSources().generic(), damage);
                }
            }
        }
    }

    private static CompoundTag customTag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static double getBlood(ItemStack stack) {
        double fallback = stack.getItem() instanceof BloodFlowerItem
                ? (double) BossConfig.BLOOD_FLOWER_INITIAL_BLOOD
                : (double) BossConfig.RED_ROSE_INITIAL_BLOOD;
        CompoundTag tag = customTag(stack);
        return tag.contains(BLOOD_KEY) ? tag.getDoubleOr(BLOOD_KEY, fallback) : fallback;
    }

    /** 返回玩家当前佩戴的红玫瑰或染血之花；未佩戴时为空。 */
    public static ItemStack findWorn(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.findFirstCurio(
                        stack -> stack.getItem() instanceof RedRoseItem))
                .map(result -> result.stack())
                .orElse(ItemStack.EMPTY);
    }

    public static void setBlood(ItemStack stack, double blood) {
        // 鲜血值不超过当前上限（染血之花固定为初始鲜血值 1000）；允许降为负数以触发红玫瑰低血惩罚。
        double clamped = Math.min(blood, (double) getMaxBlood(stack));
        if (stack.getItem() instanceof BloodFlowerItem) {
            // 染血之花记录历史峰值：消耗鲜血不会削弱其已获得的能力。
            double peak = Math.max(getPeakBlood(stack), Math.max(getBlood(stack), clamped));
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                tag.putDouble(BLOOD_KEY, clamped);
                tag.putDouble(PEAK_BLOOD_KEY, peak);
            });
            return;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putDouble(BLOOD_KEY, clamped));
    }

    /** 染血之花的历史最高鲜血值；普通红玫瑰恒为 0。 */
    public static double getPeakBlood(ItemStack stack) {
        if (!(stack.getItem() instanceof BloodFlowerItem)) {
            return 0.0D;
        }
        return customTag(stack).getDoubleOr(PEAK_BLOOD_KEY, 0.0D);
    }

    /**
     * 能力判定用鲜血值：染血之花取当前值与历史峰值的较大者，
     * 因此被武器消耗鲜血时已解锁的被动不会降低；普通红玫瑰仍使用当前值。
     */
    public static double effectiveBlood(ItemStack stack) {
        if (stack.getItem() instanceof BloodFlowerItem) {
            return Math.max(getBlood(stack), getPeakBlood(stack));
        }
        return getBlood(stack);
    }

    public static int getKills(ItemStack stack) {
        return customTag(stack).getIntOr(KILLS_KEY, 0);
    }

    public static void setKills(ItemStack stack, int kills) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (kills <= 0) {
                tag.remove(KILLS_KEY);
            } else {
                tag.putInt(KILLS_KEY, kills);
            }
        });
    }

    public static long getLastDecay(ItemStack stack) {
        return customTag(stack).getLongOr(LAST_DECAY_KEY, 0L);
    }

    public static void setLastDecay(ItemStack stack, long gameTime) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (gameTime <= 0L) {
                tag.remove(LAST_DECAY_KEY);
            } else {
                tag.putLong(LAST_DECAY_KEY, gameTime);
            }
        });
    }

    public static int getMaxBlood(ItemStack stack) {
        if (stack.getItem() instanceof BloodFlowerItem) {
            return Math.max(1, BossConfig.BLOOD_FLOWER_INITIAL_BLOOD);
        }
        return getMaxBloodForKills(getKills(stack));
    }

    public static int getMaxBloodForKills(int kills) {
        if (kills >= BossConfig.RED_ROSE_CAP6_KILLS) {
            return 1000;
        }
        if (kills >= BossConfig.RED_ROSE_CAP5_KILLS) {
            return 800;
        }
        if (kills >= BossConfig.RED_ROSE_CAP4_KILLS) {
            return 600;
        }
        if (kills >= BossConfig.RED_ROSE_CAP3_KILLS) {
            return 400;
        }
        if (kills >= BossConfig.RED_ROSE_CAP2_KILLS) {
            return 200;
        }
        return 100;
    }

    /** 召唤灾厄狂潮所需的累计击杀数（不低于最高鲜血上限阈值）。 */
    public static int tideKillsRequired() {
        return Math.max(BossConfig.RED_ROSE_CAP6_KILLS, BossConfig.RED_ROSE_TIDE_KILLS);
    }

    /** 红玫瑰是否满足召唤灾厄狂潮的条件：鲜血值达到 1000 且累计击杀数达到要求。 */
    public static boolean canSummonTide(ItemStack stack) {
        return getBlood(stack) >= 1000.0D && getKills(stack) >= tideKillsRequired();
    }

    /** 下一阶段所需击杀数；已达最高阶段返回 -1。 */
    public static int nextCapKills(int kills) {
        if (kills < BossConfig.RED_ROSE_CAP2_KILLS) {
            return BossConfig.RED_ROSE_CAP2_KILLS;
        }
        if (kills < BossConfig.RED_ROSE_CAP3_KILLS) {
            return BossConfig.RED_ROSE_CAP3_KILLS;
        }
        if (kills < BossConfig.RED_ROSE_CAP4_KILLS) {
            return BossConfig.RED_ROSE_CAP4_KILLS;
        }
        if (kills < BossConfig.RED_ROSE_CAP5_KILLS) {
            return BossConfig.RED_ROSE_CAP5_KILLS;
        }
        if (kills < BossConfig.RED_ROSE_CAP6_KILLS) {
            return BossConfig.RED_ROSE_CAP6_KILLS;
        }
        return -1;
    }

    /** 攻击造成实际伤害后调用：恢复生命并增加鲜血值，溢出时触发范围伤害。 */
    public static void afterDamageDealt(ServerPlayer player, ItemStack stack, float healthDamage) {
        if (healthDamage <= 0.0F) {
            return;
        }
        double lifesteal = healthDamage * Math.max(0.0D, BossConfig.RED_ROSE_LIFESTEAL_RATIO)
                * FlowerAbilities.lifestealMultiplier(player);
        if (lifesteal > 0.0D) {
            player.heal((float) lifesteal);
        }
        gainBlood(player, stack, healthDamage);
    }

    public static void gainBlood(ServerPlayer player, ItemStack stack, double amount) {
        if (amount <= 0.0D) {
            return;
        }
        double blood = getBlood(stack) + amount;
        int max = getMaxBlood(stack);
        if (blood > max) {
            triggerOverflow(player, max);
            blood = max;
        }
        setBlood(stack, blood);
    }

    private static void triggerOverflow(ServerPlayer player, int maxBlood) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        double divisor = Math.max(0.01D, BossConfig.RED_ROSE_OVERFLOW_DAMAGE_DIVISOR);
        double total = Math.max(0.0D, maxBlood / divisor);
        if (total <= 0.0D) {
            return;
        }
        AABB area = new AABB(
                player.getX() - 2.5D, player.getY() - 2.0D, player.getZ() - 2.5D,
                player.getX() + 2.5D, player.getY() + player.getBbHeight() + 2.0D, player.getZ() + 2.5D);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> !isFriendly(player, entity));
        if (targets.isEmpty()) {
            return;
        }
        float each = (float) (total / targets.size());
        DamageSource source = BeingTowardDeath.source(level, DamageTypes.MAGIC, player);
        for (LivingEntity target : targets) {
            BeingTowardDeath.runAsExtra(() -> target.hurtServer(level, source, each));
        }
    }

    /**
     * 友方判定：佩戴者本人、同队玩家、佩戴者驯服的宠物，以及非敌对生物（村民、动物、傀儡等）。
     * 只有非友方目标会被红玫瑰的范围伤害命中。
     */
    public static boolean isFriendly(Player owner, LivingEntity entity) {
        if (entity == owner) {
            return true;
        }
        if (entity instanceof Player other) {
            return other.isSpectator() || owner.isAlliedTo(other);
        }
        if (entity instanceof OwnableEntity ownable
                && ownable.getOwner() instanceof LivingEntity petOwner
                && petOwner.getUUID().equals(owner.getUUID())) {
            return true;
        }
        return !(entity instanceof Enemy);
    }

    /** 玩家重生后：无论鲜血上限为多少，携带/佩戴的红玫瑰鲜血值都恢复至 100 点。 */
    public static void resetBloodOnRespawn(ServerPlayer player) {
        var curios = CuriosApi.getCuriosInventory(player);
        if (curios.isPresent()) {
            for (var entry : curios.get().getCurios().entrySet()) {
                var stacks = entry.getValue().getStacks();
                for (int slot = 0; slot < stacks.getSlots(); slot++) {
                    ItemStack stack = stacks.getStackInSlot(slot);
                    if (stack.getItem() instanceof RedRoseItem) {
                        resetBlood(stack, player);
                    }
                }
            }
        }
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.getItem() instanceof RedRoseItem) {
                resetBlood(stack, player);
            }
        }
        updateWornAttributes(player);
    }

    private static void resetBlood(ItemStack stack, ServerPlayer player) {
        // 红玫瑰重生后恢复至 100 点；染血之花恢复至初始鲜血值 1000。
        double blood = stack.getItem() instanceof BloodFlowerItem
                ? (double) BossConfig.BLOOD_FLOWER_INITIAL_BLOOD : SPAWN_BLOOD;
        setBlood(stack, blood);
        setLastDecay(stack, player.level().getGameTime());
    }

    /** 按当前佩戴的红玫瑰 / 染血之花的鲜血值刷新属性加成。 */
    public static void updateWornAttributes(Player player) {
        ItemStack worn = findWorn(player);
        if (worn.isEmpty()) {
            removeAttributes(player);
        } else {
            updateAttributes(player, effectiveBlood(worn));
        }
    }

    /** 重生、维度切换或 Curios 重置后恢复由鲜血值提供的属性加成。 */
    public static void updateAttributes(Player player, double blood) {
        updateModifier(player, Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE_ID,
                blood > ATTACK_BONUS_THRESHOLD, BossConfig.RED_ROSE_ATTACK_BONUS);
        updateModifier(player, Attributes.ATTACK_SPEED, ATTACK_SPEED_ID,
                blood > ATTACK_SPEED_THRESHOLD, BossConfig.RED_ROSE_ATTACK_SPEED_BONUS);
    }

    private static void updateModifier(Player player, Holder<Attribute> attribute, Identifier id,
                                       boolean active, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (active) {
            AttributeModifier existing = instance.getModifier(id);
            if (existing == null || existing.amount() != amount) {
                instance.addOrUpdateTransientModifier(
                        new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        } else if (instance.hasModifier(id)) {
            instance.removeModifier(id);
        }
    }

    public static void removeAttributes(Player player) {
        removeModifier(player, Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE_ID);
        removeModifier(player, Attributes.ATTACK_SPEED, ATTACK_SPEED_ID);
    }

    private static void removeModifier(Player player, Holder<Attribute> attribute, Identifier id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null && instance.hasModifier(id)) {
            instance.removeModifier(id);
        }
    }

    private static void applyLowBloodEffects(ServerPlayer player, double blood) {
        if (blood < 50.0D) {
            addEffect(player, MobEffects.HUNGER, 0);
        }
        if (blood < 30.0D) {
            addEffect(player, MobEffects.WEAKNESS, 0);
            addEffect(player, MobEffects.SLOWNESS, 0);
        }
        if (blood < 20.0D) {
            addEffect(player, MobEffects.MINING_FATIGUE, 0);
        }
        if (blood < 10.0D) {
            addEffect(player, MobEffects.DARKNESS, 0);
        }
        if (blood < 5.0D) {
            addEffect(player, MobEffects.BLINDNESS, 2);
        }
    }

    private static void addEffect(ServerPlayer player, Holder<MobEffect> effect, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, EFFECT_REFRESH_TICKS, amplifier, false, false, true));
    }
}
