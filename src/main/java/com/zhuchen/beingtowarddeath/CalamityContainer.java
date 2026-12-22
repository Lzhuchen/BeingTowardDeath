package com.zhuchen.beingtowarddeath;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CalamityContainer extends SimpleContainer {
    private final Player player;

    public CalamityContainer(Player player) {
        super(1);
        this.player = player;
        CalamityData data = player.getData(BeingTowardDeath.CALAMITY);
        if (!data.crystalId.isEmpty() && data.count > 0) {
            Identifier id = Identifier.tryParse(data.crystalId);
            Item item = id == null ? null : BuiltInRegistries.ITEM.getValue(id);
            if (item != null && item != Items.AIR && BeingTowardDeath.isCrystal(item)) {
                setItem(0, new ItemStack(item, Math.min(data.count, 64)));
            }
        }
    }

    @Override
    public void setChanged() {
        super.setChanged();
        CalamityData data = player.getData(BeingTowardDeath.CALAMITY);
        ItemStack stack = getItem(0);
        if (stack.isEmpty() || !BeingTowardDeath.isCrystal(stack.getItem())) {
            data.crystalId = "";
            data.count = 0;
        } else {
            data.crystalId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            data.count = stack.getCount();
        }
        player.syncData(BeingTowardDeath.CALAMITY);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return BeingTowardDeath.isCrystal(stack.getItem());
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }
}
