package com.zhuchen.beingtowarddeath;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class DeathRingItem extends Item implements ICurioItem {
    /** 佩戴逆殁之环时额外提供的头部饰品栏，用于与其它头饰共存。 */
    private static final Identifier HEAD_SLOT_MODIFIER =
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "death_ring_head_slot");

    public DeathRingItem(Item.Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return "head".equals(slotContext.identifier());
    }

    @Override
    public boolean canUnequip(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player)) {
            return true;
        }
        // 幽冥神殿内：无论累计佩戴时间多少，逆殁之环都不能取下。
        if (YouMingTemple.isTemple(player.level())) {
            return false;
        }
        // 累计佩戴满 5 分钟后锁定，无法主动取下。
        return player.getData(BeingTowardDeath.DEATH_STATS).wearTicks < BossConfig.DEATH_RING_LOCK_WEAR_TICKS;
    }

    @Override
    public void onEquip(SlotContext slotContext, ItemStack newStack, ItemStack previousStack) {
        if (slotContext.entity() instanceof Player player && !player.level().isClientSide()) {
            ensureHeadSlotBonus(player);
        }
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack previousStack) {
        if (slotContext.entity() instanceof Player player && !player.level().isClientSide()) {
            removeHeadSlotBonus(player);
        }
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (slotContext.entity() instanceof Player player && !player.level().isClientSide()) {
            // 重生、维度切换或 Curios 重置后瞬态修饰符可能丢失，定期补回。
            if (player.level().getGameTime() % 20L == 0L) {
                ensureHeadSlotBonus(player);
            }
            BeingTowardDeath.tickRing(player);
        }
    }

    private static void ensureHeadSlotBonus(Player player) {
        CuriosApi.getCuriosInventory(player).ifPresent(inventory ->
                inventory.getStacksHandler("head").ifPresent(handler -> {
                    if (!handler.getModifiers().containsKey(HEAD_SLOT_MODIFIER)) {
                        inventory.addTransientSlotModifier("head", HEAD_SLOT_MODIFIER, 1.0D,
                                AttributeModifier.Operation.ADD_VALUE);
                    }
                }));
    }

    private static void removeHeadSlotBonus(Player player) {
        CuriosApi.getCuriosInventory(player).ifPresent(inventory ->
                inventory.removeSlotModifier("head", HEAD_SLOT_MODIFIER));
    }
}
