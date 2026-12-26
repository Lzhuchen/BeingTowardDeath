package com.zhuchen.beingtowarddeath.client;

import com.zhuchen.beingtowarddeath.BeingTowardDeath;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;
import top.theillusivec4.curios.api.client.ICurioRenderer;

public final class ClientSetup {
    /** 槐木船的实体模型层（贴图路径由此推出：textures/entity/boat/huai.png）。 */
    public static final net.minecraft.client.model.geom.ModelLayerLocation HUAI_BOAT_LAYER =
            new net.minecraft.client.model.geom.ModelLayerLocation(
                    Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "boat/huai"), "main");

    /** 花朵主动技能按键（默认 V）。 */
    public static final KeyMapping FLOWER_SKILL = new KeyMapping(
            "key.beingtowarddeath.flower_skill",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "flowers")));

    /** 幽冥系列按键分类。 */
    public static final KeyMapping.Category YOUMING_CATEGORY = new KeyMapping.Category(
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "youming"));

    /** 幽冥技能按键（默认 R）：主手幽冥武器主动优先，否则完整四件套施放「幽冥降临」。 */
    public static final KeyMapping YOUMING_SKILL = new KeyMapping(
            "key.beingtowarddeath.youming_skill",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            YOUMING_CATEGORY);

    private ClientSetup() {
    }

    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(FLOWER_SKILL.getCategory());
        event.registerCategory(YOUMING_CATEGORY);
        event.register(FLOWER_SKILL);
        event.register(YOUMING_SKILL);
    }

    public static void onRegisterGuiLayers(net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) {
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.HOTBAR,
                Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "youming_hud"),
                YoumingHud.INSTANCE);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean clicked = false;
        while (FLOWER_SKILL.consumeClick()) {
            clicked = true;
        }
        boolean youmingClicked = false;
        while (YOUMING_SKILL.consumeClick()) {
            youmingClicked = true;
        }
        if (minecraft.player == null || minecraft.screen != null) {
            return;
        }
        Player player = minecraft.player;
        if (youmingClicked) {
            boolean hasYouming = com.zhuchen.beingtowarddeath.YoumingArmor.wornPieces(player) > 0
                    || com.zhuchen.beingtowarddeath.YoumingWeapons.isWeapon(player.getMainHandItem())
                    || com.zhuchen.beingtowarddeath.ExplosionEquipment.isHammer(player.getMainHandItem());
            if (hasYouming) {
                ClientPacketDistributor.sendToServer(com.zhuchen.beingtowarddeath.YoumingSkillPayload.INSTANCE);
            }
        }
        if (!clicked) {
            return;
        }
        boolean hasFlower = com.zhuchen.beingtowarddeath.WhiteRoseItem.findWorn(player).getItem()
                instanceof com.zhuchen.beingtowarddeath.PureFlowerItem
                || com.zhuchen.beingtowarddeath.RedRoseItem.findWorn(player).getItem()
                instanceof com.zhuchen.beingtowarddeath.BloodFlowerItem;
        if (hasFlower) {
            ClientPacketDistributor.sendToServer(com.zhuchen.beingtowarddeath.AbilityPayload.INSTANCE);
        }
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() ->
                ICurioRenderer.register(BeingTowardDeath.DEATH_RING.get(), DeathRingRenderer::new));
    }

    @SubscribeEvent
    public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(YouMingBossModel.LAYER_LOCATION, YouMingBossModel::createBodyLayer);
        event.registerLayerDefinition(HUAI_BOAT_LAYER, net.minecraft.client.model.object.boat.BoatModel::createBoatModel);
    }

    @SubscribeEvent
    public static void onRegisterEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BeingTowardDeath.RETURN_PORTAL_BLOCK_ENTITY.get(), context -> new ReturnPortalRenderer());
        event.registerEntityRenderer(BeingTowardDeath.YOU_MING_BOSS.get(), YouMingBossRenderer::new);
        event.registerEntityRenderer(BeingTowardDeath.MOD_PROJECTILE.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(BeingTowardDeath.MOD_EFFECT_CLOUD.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(com.zhuchen.beingtowarddeath.HuaiWood.HUAI_BOAT_ENTITY.get(),
                context -> new net.minecraft.client.renderer.entity.BoatRenderer(context, HUAI_BOAT_LAYER));
    }

    @SubscribeEvent
    public static void onRegisterFluidModels(RegisterFluidModelsEvent event) {
        Identifier still = Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "block/weak_water_still");
        Identifier flow = Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "block/weak_water_flow");
        Identifier overlay = Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "block/weak_water_overlay");
        FluidModel.Unbaked model = new FluidModel.Unbaked(
                new Material(still, true),
                new Material(flow, true),
                new Material(overlay, true),
                fluidState -> -1);
        event.register(model, BeingTowardDeath.WEAK_WATER, BeingTowardDeath.FLOWING_WEAK_WATER);
    }

    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(BeingTowardDeath.CALAMITY_MENU.get(), CalamityScreen::new);
    }

    /** 幽冥盔甲穿戴时使用 3D 防具模型与各自图集。 */
    @SubscribeEvent
    public static void onRegisterClientExtensions(
            net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
        YoumingArmorModels.register(event);
    }

    /** 资源重载时刷新幽冥盔甲 3D 模型缓存（支持 F3+T 与资源包覆盖）。 */
    public static void onAddClientReloadListeners(
            net.neoforged.neoforge.client.event.AddClientReloadListenersEvent event) {
        event.addListener(
                Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "youming_armor_models"),
                YoumingArmorModels.reloadListener());
    }

    /**
     * 槐树叶在「幽冥河滩」群系中使用群系植被颜色（灰白滤镜），其它群系保持原贴图颜色。
     */
    @SubscribeEvent
    public static void onRegisterBlockTintSources(
            net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(java.util.List.of(new net.minecraft.client.color.block.BlockTintSource() {
            @Override
            public int color(net.minecraft.world.level.block.state.BlockState state) {
                return -1;
            }

            @Override
            public int colorInWorld(net.minecraft.world.level.block.state.BlockState state,
                                    net.minecraft.client.renderer.block.BlockAndTintGetter level,
                                    net.minecraft.core.BlockPos pos) {
                if (level instanceof net.minecraft.world.level.LevelReader reader
                        && com.zhuchen.beingtowarddeath.NetherRiverbankBiome.is(reader.getBiome(pos))) {
                    return net.minecraft.client.renderer.BiomeColors.getAverageFoliageColor(level, pos);
                }
                return -1;
            }
        }), com.zhuchen.beingtowarddeath.HuaiWood.HUAI_LEAVES.get(),
                com.zhuchen.beingtowarddeath.HuaiWood.HUAI_LEAVES_DARK.get(),
                com.zhuchen.beingtowarddeath.HuaiWood.HUAI_LEAVES_LIGHT.get());
    }

    public static void onPlayerLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        com.zhuchen.beingtowarddeath.PaperRoseItem.clearClientWearers();
    }
}
