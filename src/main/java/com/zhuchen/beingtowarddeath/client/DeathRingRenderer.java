package com.zhuchen.beingtowarddeath.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

public final class DeathRingRenderer implements ICurioRenderer.HumanoidRender {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            "beingtowarddeath", "textures/item/death_ring_wearable.png");
    private final DeathRingModel model =
            new DeathRingModel(DeathRingModel.createLayer().bakeRoot());

    @Override
    public EntityModel<HumanoidRenderState> getModel(ItemStack stack, SlotContext slotContext) {
        return model;
    }

    @Override
    public Identifier getModelTexture(ItemStack stack, SlotContext slotContext) {
        return TEXTURE;
    }
}
