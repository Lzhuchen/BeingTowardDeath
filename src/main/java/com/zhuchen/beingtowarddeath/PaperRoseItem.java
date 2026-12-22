package com.zhuchen.beingtowarddeath;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

/**
 * 纸玫瑰：佩戴于护符栏位的附魔载体。
 *
 * <p>纸玫瑰自身通过 {@code minecraft:enchantments} 组件保存附魔（因此会自动显示附魔提示与附魔光泽）。
 * 佩戴时：
 * <ul>
 *   <li>通过 {@link GetEnchantmentLevelEvent} 把纸玫瑰上的附魔合并到玩家当前穿戴/持有的所有物品上，
 *       使全身装备都能触发纸玫瑰上的附魔效果；</li>
 *   <li>吸收玩家获得的部分经验，按附魔等级逐步提升纸玫瑰上的附魔。</li>
 * </ul>
 */
public final class PaperRoseItem extends Item implements ICurioItem {
    public static final String CHARM_SLOT = "charm";
    public static final String XP_KEY = "paper_rose_xp";

    /** 服务端：当前佩戴纸玫瑰的玩家 -> 纸玫瑰与全身装备快照。 */
    private static final Map<UUID, Wearer> SERVER_WEARERS = new ConcurrentHashMap<>();
    /** 客户端：同上。客户端与服务端必须分开存放，否则同 UUID 的两套 ItemStack 会互相覆盖。 */
    private static final Map<UUID, Wearer> CLIENT_WEARERS = new ConcurrentHashMap<>();

    private record Wearer(ItemStack rose, Set<ItemStack> equipped) {
    }

    private static Map<UUID, Wearer> wearers(Player player) {
        return player.level().isClientSide() ? CLIENT_WEARERS : SERVER_WEARERS;
    }

    public PaperRoseItem(Item.Properties properties) {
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
        // 最多佩戴一个：同一玩家的其它护符栏位中已有纸玫瑰时禁止再装备。
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.getStacksHandler(CHARM_SLOT))
                .map(handler -> {
                    for (int slot = 0; slot < handler.getSlots(); slot++) {
                        if (slot == slotContext.index()) {
                            continue;
                        }
                        if (handler.getStacks().getStackInSlot(slot).is(this)) {
                            return false;
                        }
                    }
                    return true;
                })
                .orElse(true);
    }

    @Override
    public void onEquip(SlotContext slotContext, ItemStack previousStack, ItemStack stack) {
        if (slotContext.entity() instanceof Player player) {
            // 第三参数是当前装备上的纸玫瑰（Curios 3 参回调顺序：prevStack, stack）。
            ItemStack rose = stack.getItem() instanceof PaperRoseItem
                    ? stack
                    : findWornRoseInCurios(player);
            if (rose.isEmpty()) {
                wearers(player).remove(player.getUUID());
            } else {
                refreshWearer(player, rose);
            }
        }
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        if (slotContext.entity() instanceof Player player) {
            Map<UUID, Wearer> map = wearers(player);
            Wearer wearer = map.get(player.getUUID());
            if (wearer != null && (wearer.rose() == stack || wearer.rose() == newStack)) {
                map.remove(player.getUUID());
            } else {
                ItemStack rose = findWornRoseInCurios(player);
                if (rose.isEmpty()) {
                    map.remove(player.getUUID());
                } else {
                    refreshWearer(player, rose);
                }
            }
        }
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (slotContext.entity() instanceof Player player) {
            if (!player.level().isClientSide()) {
                // 兼容旧版多附魔纸玫瑰：只保留提示顺序最上方的一个附魔。仅服务端可修改物品。
                trimToSingleEnchantment(stack);
            }
            // 每 tick 刷新一次全身装备快照，保证切换武器/防具后立即生效（客户端同样需要，用于附魔查询同步）。
            refreshWearer(player, stack);
        }
    }

    /** 纸玫瑰最多携带一个附魔；若存在多个附魔，只保留原版提示顺序最上方的一个。 */
    public static void trimToSingleEnchantment(ItemStack rose) {
        ItemEnchantments enchantments = getEnchantments(rose);
        if (enchantments.size() <= 1) {
            return;
        }
        List<Holder<Enchantment>> ordered = displayOrdered(enchantments);
        if (ordered.isEmpty()) {
            return;
        }
        Holder<Enchantment> keep = ordered.getFirst();
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        mutable.set(keep, enchantments.getLevel(keep));
        EnchantmentHelper.setEnchantments(rose, mutable.toImmutable());
    }

    /** 玩家退出时清理快照，避免持有过期 ItemStack 引用。 */
    public static void clearWearer(Player player) {
        SERVER_WEARERS.remove(player.getUUID());
        CLIENT_WEARERS.remove(player.getUUID());
    }

    /** 客户端退出服务器时清理全部纸玫瑰缓存，避免残留上一局的 ItemStack 引用。 */
    public static void clearClientWearers() {
        CLIENT_WEARERS.clear();
    }

    private static void refreshWearer(Player player, ItemStack rose) {
        Map<UUID, Wearer> map = wearers(player);
        if (rose == null || rose.isEmpty() || !(rose.getItem() instanceof PaperRoseItem)) {
            map.remove(player.getUUID());
            return;
        }
        Set<ItemStack> equipped = Collections.newSetFromMap(new IdentityHashMap<>());
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                equipped.add(stack);
            }
        }
        CuriosApi.getCuriosInventory(player).ifPresent(inventory -> {
            for (ICurioStacksHandler handler : inventory.getCurios().values()) {
                var stacks = handler.getStacks();
                for (int slot = 0; slot < stacks.getSlots(); slot++) {
                    ItemStack stack = stacks.getStackInSlot(slot);
                    if (!stack.isEmpty()) {
                        equipped.add(stack);
                    }
                }
            }
        });
        map.put(player.getUUID(), new Wearer(rose, equipped));
    }

    /** 查找玩家佩戴的纸玫瑰；优先读取 curioTick 维护的快照，缺失时回退扫描护符栏。 */
    public static ItemStack findWornRose(Player player) {
        Wearer wearer = wearers(player).get(player.getUUID());
        if (wearer != null && !wearer.rose().isEmpty() && wearer.rose().getItem() instanceof PaperRoseItem) {
            return wearer.rose();
        }
        return findWornRoseInCurios(player);
    }

    /** 直接扫描护符栏位，忽略快照缓存。 */
    private static ItemStack findWornRoseInCurios(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.getStacksHandler(CHARM_SLOT))
                .map(handler -> {
                    var stacks = handler.getStacks();
                    for (int slot = 0; slot < stacks.getSlots(); slot++) {
                        ItemStack stack = stacks.getStackInSlot(slot);
                        if (stack.getItem() instanceof PaperRoseItem) {
                            return stack;
                        }
                    }
                    return ItemStack.EMPTY;
                })
                .orElse(ItemStack.EMPTY);
    }

    /**
     * 把纸玫瑰上的附魔合并到查询的物品上。
     * 只对玩家当前穿戴/持有的物品生效，且不改变任何物品的 NBT 附魔数据。
     * 无论纸玫瑰上的附魔等级多高，施加到装备上的等级最多为 1 级。
     */
    public static void handleEnchantmentQuery(GetEnchantmentLevelEvent event) {
        if (SERVER_WEARERS.isEmpty() && CLIENT_WEARERS.isEmpty()) {
            return;
        }
        if (!(event.getStack() instanceof ItemStack stack) || stack.isEmpty()) {
            return;
        }
        Wearer matched = findWearer(stack);
        if (matched == null) {
            return;
        }
        ItemEnchantments roseEnchantments = matched.rose()
                .getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (roseEnchantments.isEmpty()) {
            return;
        }
        for (var entry : roseEnchantments.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            if (event.isTargetting(enchantment)) {
                // 取较高等级，不覆盖装备本身更强的附魔；纸玫瑰等级再高也只施加 1 级。
                event.getEnchantments().upgrade(enchantment, Math.min(1, entry.getIntValue()));
            }
        }
    }

    /** 按对象身份查找拥有该物品堆的佩戴者快照；客户端与服务端两套快照都检查。 */
    private static Wearer findWearer(ItemStack stack) {
        for (Map<UUID, Wearer> map : List.of(SERVER_WEARERS, CLIENT_WEARERS)) {
            for (Wearer wearer : map.values()) {
                if (wearer.rose() == stack || !wearer.equipped().contains(stack)) {
                    continue;
                }
                return wearer;
            }
        }
        return null;
    }

    /** 读取纸玫瑰中储存的已吸收经验。 */
    public static int getStoredXp(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.getIntOr(XP_KEY, 0);
    }

    /** 写入纸玫瑰中储存的已吸收经验；0 时移除该键。 */
    public static void setStoredXp(ItemStack stack, int xp) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (xp <= 0) {
                tag.remove(XP_KEY);
            } else {
                tag.putInt(XP_KEY, xp);
            }
        });
    }

    /** 按原版附魔提示顺序（tooltip_order 标签优先，其余按组件顺序）排列附魔。 */
    public static List<Holder<Enchantment>> displayOrdered(ItemEnchantments enchantments) {
        if (enchantments.isEmpty()) {
            return List.of();
        }
        List<Holder<Enchantment>> ordered = new ArrayList<>(enchantments.size());
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            HolderLookup.RegistryLookup<Enchantment> lookup =
                    server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            Optional<HolderSet.Named<Enchantment>> order = lookup.get(EnchantmentTags.TOOLTIP_ORDER);
            if (order.isPresent()) {
                for (Holder<Enchantment> holder : order.get()) {
                    if (enchantments.getLevel(holder) > 0) {
                        ordered.add(holder);
                    }
                }
            }
        }
        for (var entry : enchantments.entrySet()) {
            if (!ordered.contains(entry.getKey())) {
                ordered.add(entry.getKey());
            }
        }
        return ordered;
    }

    public static ItemEnchantments getEnchantments(ItemStack rose) {
        return rose.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
    }

    /** 下一级所需的经验；所有附魔均已满级或没有附魔时返回 -1。 */
    public static int nextLevelCost(ItemStack rose) {
        ItemEnchantments enchantments = getEnchantments(rose);
        int base = Math.max(1, BossConfig.PAPER_ROSE_XP_PER_LEVEL);
        for (Holder<Enchantment> holder : displayOrdered(enchantments)) {
            int level = enchantments.getLevel(holder);
            if (level < holder.value().getMaxLevel()) {
                return base * (level + 1);
            }
        }
        return -1;
    }

    /** 把所有附魔从当前等级提升到满级还需要的总经验。 */
    private static long totalRemainingCost(ItemStack rose) {
        ItemEnchantments enchantments = getEnchantments(rose);
        int base = Math.max(1, BossConfig.PAPER_ROSE_XP_PER_LEVEL);
        long total = 0L;
        for (var entry : enchantments.entrySet()) {
            int level = entry.getIntValue();
            int maxLevel = entry.getKey().value().getMaxLevel();
            for (int next = level + 1; next <= maxLevel; next++) {
                total += (long) base * next;
            }
        }
        return total;
    }

    /** 提升一个附魔的等级：按提示顺序选择第一个未满级的附魔。 */
    private static boolean levelUpOnce(ItemStack rose) {
        ItemEnchantments enchantments = getEnchantments(rose);
        for (Holder<Enchantment> holder : displayOrdered(enchantments)) {
            int level = enchantments.getLevel(holder);
            if (level < holder.value().getMaxLevel()) {
                int newLevel = level + 1;
                ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(enchantments);
                mutable.set(holder, newLevel);
                EnchantmentHelper.setEnchantments(rose, mutable.toImmutable());
                return true;
            }
        }
        return false;
    }

    /**
     * 玩家获得经验时调用：按配置比例吸收经验并提升纸玫瑰附魔等级。
     *
     * @return 玩家实际获得的剩余经验
     */
    public static int absorbExperience(Player player, int amount) {
        if (amount <= 0) {
            return amount;
        }
        double ratio = BossConfig.PAPER_ROSE_XP_ABSORPTION;
        if (ratio <= 0.0D) {
            return amount;
        }
        ItemStack rose = findWornRose(player);
        if (rose.isEmpty()) {
            return amount;
        }
        long totalCost = totalRemainingCost(rose);
        if (totalCost <= 0L) {
            return amount;
        }
        int stored = getStoredXp(rose);
        long cap = totalCost - stored;
        if (cap <= 0L) {
            return amount;
        }
        int absorb = (int) Math.round(amount * ratio);
        if (absorb <= 0) {
            absorb = 1;
        }
        absorb = (int) Math.min(absorb, amount);
        absorb = (int) Math.min(absorb, cap);
        if (absorb <= 0) {
            return amount;
        }
        stored += absorb;
        int guard = 0;
        while (guard++ < 256) {
            int cost = nextLevelCost(rose);
            if (cost <= 0 || stored < cost) {
                break;
            }
            if (!levelUpOnce(rose)) {
                break;
            }
            stored -= cost;
        }
        setStoredXp(rose, stored);
        return amount - absorb;
    }
}
