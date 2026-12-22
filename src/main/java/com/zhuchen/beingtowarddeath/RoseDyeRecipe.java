package com.zhuchen.beingtowarddeath;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

/**
 * 白玫瑰 / 红玫瑰的染色特殊配方：
 * 中心为带有指定 V 级附魔的纸玫瑰，周围 8 格为对应染料。
 */
public final class RoseDyeRecipe extends CustomRecipe {
    public static final RoseDyeRecipe WHITE = new RoseDyeRecipe(true);
    public static final RoseDyeRecipe RED = new RoseDyeRecipe(false);

    public static final MapCodec<RoseDyeRecipe> WHITE_MAP_CODEC = MapCodec.unit(WHITE);
    public static final StreamCodec<RegistryFriendlyByteBuf, RoseDyeRecipe> WHITE_STREAM_CODEC =
            StreamCodec.unit(WHITE);
    public static final RecipeSerializer<RoseDyeRecipe> WHITE_SERIALIZER =
            new RecipeSerializer<>(WHITE_MAP_CODEC, WHITE_STREAM_CODEC);

    public static final MapCodec<RoseDyeRecipe> RED_MAP_CODEC = MapCodec.unit(RED);
    public static final StreamCodec<RegistryFriendlyByteBuf, RoseDyeRecipe> RED_STREAM_CODEC =
            StreamCodec.unit(RED);
    public static final RecipeSerializer<RoseDyeRecipe> RED_SERIALIZER =
            new RecipeSerializer<>(RED_MAP_CODEC, RED_STREAM_CODEC);

    private static final int REQUIRED_ENCHANTMENT_LEVEL = 5;
    private final boolean white;

    private RoseDyeRecipe(boolean white) {
        this.white = white;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return isValid(input);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        if (!isValid(input)) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(resultItem());
    }

    @Override
    public RecipeSerializer<RoseDyeRecipe> getSerializer() {
        return white ? WHITE_SERIALIZER : RED_SERIALIZER;
    }

    private Item resultItem() {
        return white ? BeingTowardDeath.WHITE_ROSE.get() : BeingTowardDeath.RED_ROSE.get();
    }

    private Item dyeItem() {
        return white ? Items.WHITE_DYE : Items.RED_DYE;
    }

    private ResourceKey<Enchantment> requiredEnchantment() {
        return white ? Enchantments.SMITE : Enchantments.SHARPNESS;
    }

    private boolean isValid(CraftingInput input) {
        if (input.width() != 3 || input.height() != 3 || input.ingredientCount() != 9) {
            return false;
        }
        ItemStack center = input.getItem(1, 1);
        if (!center.is(BeingTowardDeath.PAPER_ROSE.get()) || !hasRequiredEnchantment(center)) {
            return false;
        }
        Item dye = dyeItem();
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                if (x == 1 && y == 1) {
                    continue;
                }
                if (!input.getItem(x, y).is(dye)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean hasRequiredEnchantment(ItemStack rose) {
        ResourceKey<Enchantment> required = requiredEnchantment();
        var enchantments = rose.getOrDefault(DataComponents.ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        for (var entry : enchantments.entrySet()) {
            if (entry.getKey().is(required) && entry.getIntValue() >= REQUIRED_ENCHANTMENT_LEVEL) {
                return true;
            }
        }
        return false;
    }
}
