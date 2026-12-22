package com.zhuchen.beingtowarddeath;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

/**
 * 纸玫瑰与书之间的附魔转移配方（无序特殊合成）。
 *
 * <ul>
 *   <li>纸玫瑰 + 附魔书：把附魔书中显示在最上方的一个附魔转移到纸玫瑰；附魔书变为普通书，
 *       或减少该附魔后留在合成格中。</li>
 *   <li>纸玫瑰（带附魔） + 书：把纸玫瑰上显示在最上方的一个附魔转移为新附魔书；
 *       纸玫瑰减少该附魔后留在合成格中。</li>
 * </ul>
 *
 * <p>合成结果只返回一个物品堆，另一个被修改的物品通过 {@link #getRemainingItems(CraftingInput)}
 * 放回对应输入格（原版书克隆配方使用同样的机制）。
 */
public final class PaperRoseEnchantRecipe extends CustomRecipe {
    public static final PaperRoseEnchantRecipe INSTANCE = new PaperRoseEnchantRecipe();
    public static final MapCodec<PaperRoseEnchantRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, PaperRoseEnchantRecipe> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<PaperRoseEnchantRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private record Match(int roseSlot, int bookSlot, boolean bookToRose) {
    }

    private PaperRoseEnchantRecipe() {
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return findMatch(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        Match match = findMatch(input);
        if (match == null) {
            return ItemStack.EMPTY;
        }
        ItemStack rose = input.getItem(match.roseSlot());
        ItemStack book = input.getItem(match.bookSlot());
        if (match.bookToRose()) {
            ItemEnchantments bookEnchantments = storedEnchantments(book);
            List<Holder<Enchantment>> ordered = PaperRoseItem.displayOrdered(bookEnchantments);
            if (ordered.isEmpty()) {
                return ItemStack.EMPTY;
            }
            Holder<Enchantment> chosen = ordered.getFirst();
            ItemStack result = rose.copy();
            result.setCount(1);
            ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(PaperRoseItem.getEnchantments(result));
            mutable.upgrade(chosen, bookEnchantments.getLevel(chosen));
            EnchantmentHelper.setEnchantments(result, mutable.toImmutable());
            return result;
        }
        ItemEnchantments roseEnchantments = PaperRoseItem.getEnchantments(rose);
        List<Holder<Enchantment>> ordered = PaperRoseItem.displayOrdered(roseEnchantments);
        if (ordered.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Holder<Enchantment> chosen = ordered.getFirst();
        ItemStack result = new ItemStack(Items.ENCHANTED_BOOK);
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        mutable.set(chosen, roseEnchantments.getLevel(chosen));
        EnchantmentHelper.setEnchantments(result, mutable.toImmutable());
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        Match match = findMatch(input);
        if (match == null) {
            return remaining;
        }
        if (match.bookToRose()) {
            ItemStack book = input.getItem(match.bookSlot());
            ItemEnchantments bookEnchantments = storedEnchantments(book);
            List<Holder<Enchantment>> ordered = PaperRoseItem.displayOrdered(bookEnchantments);
            if (ordered.isEmpty()) {
                return remaining;
            }
            Holder<Enchantment> chosen = ordered.getFirst();
            ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(bookEnchantments);
            mutable.set(chosen, 0);
            ItemEnchantments left = mutable.toImmutable();
            if (left.isEmpty()) {
                remaining.set(match.bookSlot(), new ItemStack(Items.BOOK));
            } else {
                ItemStack leftBook = book.copy();
                leftBook.setCount(1);
                EnchantmentHelper.setEnchantments(leftBook, left);
                remaining.set(match.bookSlot(), leftBook);
            }
            // 纸玫瑰槽位：原纸玫瑰被消耗，合成结果即为修改后的纸玫瑰。
            return remaining;
        }
        ItemStack rose = input.getItem(match.roseSlot());
        ItemEnchantments roseEnchantments = PaperRoseItem.getEnchantments(rose);
        List<Holder<Enchantment>> ordered = PaperRoseItem.displayOrdered(roseEnchantments);
        if (ordered.isEmpty()) {
            return remaining;
        }
        Holder<Enchantment> chosen = ordered.getFirst();
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(roseEnchantments);
        mutable.set(chosen, 0);
        ItemEnchantments left = mutable.toImmutable();
        ItemStack leftRose = rose.copy();
        leftRose.setCount(1);
        if (left.isEmpty()) {
            leftRose.remove(DataComponents.ENCHANTMENTS);
            // 附魔全部转移后，纸玫瑰上积累的经验一并清空。
            leftRose.remove(DataComponents.CUSTOM_DATA);
        } else {
            EnchantmentHelper.setEnchantments(leftRose, left);
            // 兼容旧版多附魔纸玫瑰：剩余附魔同样只保留最上方一个。
            PaperRoseItem.trimToSingleEnchantment(leftRose);
        }
        remaining.set(match.roseSlot(), leftRose);
        // 书槽位：普通书被消耗。
        return remaining;
    }

    @Override
    public RecipeSerializer<PaperRoseEnchantRecipe> getSerializer() {
        return SERIALIZER;
    }

    private static ItemEnchantments storedEnchantments(ItemStack book) {
        return book.is(Items.ENCHANTED_BOOK)
                ? book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY)
                : ItemEnchantments.EMPTY;
    }

    private static Match findMatch(CraftingInput input) {
        if (input.ingredientCount() != 2) {
            return null;
        }
        int roseSlot = -1;
        int bookSlot = -1;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(BeingTowardDeath.PAPER_ROSE.get())) {
                if (roseSlot != -1) {
                    return null;
                }
                roseSlot = slot;
            } else if (stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK)) {
                if (bookSlot != -1) {
                    return null;
                }
                bookSlot = slot;
            } else {
                return null;
            }
        }
        if (roseSlot == -1 || bookSlot == -1) {
            return null;
        }
        ItemStack rose = input.getItem(roseSlot);
        ItemStack book = input.getItem(bookSlot);
        ItemEnchantments roseEnchantments = PaperRoseItem.getEnchantments(rose);
        ItemEnchantments bookEnchantments = storedEnchantments(book);
        // 优先执行“附魔书 -> 纸玫瑰”，避免纸玫瑰与附魔书同时带附魔时方向歧义。
        if (!bookEnchantments.isEmpty()) {
            List<Holder<Enchantment>> ordered = PaperRoseItem.displayOrdered(bookEnchantments);
            if (ordered.isEmpty()) {
                return null;
            }
            Holder<Enchantment> incoming = ordered.getFirst();
            // 纸玫瑰最多携带一个附魔：空玫瑰可写入；已有同名附魔时可合并取较高等级；已有其它附魔时禁止。
            if (roseEnchantments.isEmpty()
                    || (roseEnchantments.size() == 1 && roseEnchantments.getLevel(incoming) > 0)) {
                return new Match(roseSlot, bookSlot, true);
            }
            return null;
        }
        if (book.is(Items.BOOK) && !roseEnchantments.isEmpty()) {
            return new Match(roseSlot, bookSlot, false);
        }
        return null;
    }
}
