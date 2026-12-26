package com.zhuchen.beingtowarddeath.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.zhuchen.beingtowarddeath.BeingTowardDeath;
import com.zhuchen.beingtowarddeath.YoumingArmor;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 幽冥盔甲穿戴外观：为四件盔甲注册客户端扩展，成人渲染烘焙出的 3D 防具模型，
 * 贴图使用各件自己的 64×64 独立图集；婴儿与其它层类型保持原版行为。
 *
 * <p>模型 JSON 在首次渲染时从资源管理器读取并缓存，避免在客户端初始化阶段
 * 资源包尚未加载完成时读取失败。
 */
public final class YoumingArmorModels {
    private static final Logger LOGGER = LoggerFactory.getLogger(BeingTowardDeath.MOD_ID + "/youming_armor");
    private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};

    /** 首次使用时加载；加载失败也缓存空结果，避免每帧重试。重载资源包时清空。 */
    private static volatile Map<String, YoumingArmorModel> models;

    private YoumingArmorModels() {
    }

    /** 资源重载（F3+T / 资源包切换）时清空缓存，使覆盖的模型 JSON 立即生效。 */
    public static net.minecraft.server.packs.resources.ResourceManagerReloadListener reloadListener() {
        return resourceManager -> models = null;
    }

    /** 在客户端扩展注册事件里为四件幽冥盔甲注册模型与贴图。 */
    public static void register(RegisterClientExtensionsEvent event) {
        register(event, YoumingArmor.YOUMING_HELMET.get(), "helmet");
        register(event, YoumingArmor.YOUMING_CHESTPLATE.get(), "chestplate");
        register(event, YoumingArmor.YOUMING_LEGGINGS.get(), "leggings");
        register(event, YoumingArmor.YOUMING_BOOTS.get(), "boots");
    }

    private static void register(RegisterClientExtensionsEvent event, Item item, String piece) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public Model getHumanoidArmorModel(ItemStack stack, EquipmentClientInfo.LayerType layerType, Model original) {
                if (layerType == EquipmentClientInfo.LayerType.HUMANOID_BABY) {
                    return original;
                }
                YoumingArmorModel model = get(piece);
                return model != null ? model : original;
            }

            @Override
            public Identifier getArmorTexture(ItemStack stack, EquipmentClientInfo.LayerType type,
                                              EquipmentClientInfo.Layer layer, Identifier defaultTexture) {
                return type == EquipmentClientInfo.LayerType.HUMANOID_BABY ? null : texture(piece);
            }
        }, item);
    }

    private static YoumingArmorModel get(String piece) {
        return models().get(piece);
    }

    private static Map<String, YoumingArmorModel> models() {
        if (models == null) {
            Map<String, YoumingArmorModel> loaded = new HashMap<>();
            for (String piece : PIECES) {
                try {
                    loaded.put(piece, load(piece));
                } catch (Exception exception) {
                    LOGGER.error("Failed to load youming armor model for {}", piece, exception);
                }
            }
            models = loaded;
        }
        return models;
    }

    private static YoumingArmorModel load(String piece) throws Exception {
        Identifier location = Identifier.fromNamespaceAndPath(
                BeingTowardDeath.MOD_ID, "armor_models/youming_" + piece + ".json");
        try (Reader reader = new InputStreamReader(
                Minecraft.getInstance().getResourceManager().open(location), StandardCharsets.UTF_8)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            return YoumingArmorModel.fromJson(json);
        }
    }

    /** 穿戴时使用的 64×64 独立图集贴图。 */
    public static Identifier texture(String piece) {
        return Identifier.fromNamespaceAndPath(
                BeingTowardDeath.MOD_ID, "textures/item/youming_" + piece + "_atlas.png");
    }
}
