package com.zhuchen.beingtowarddeath;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.DispensibleContainerItem;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.LivingUseTotemEvent;
import net.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(BeingTowardDeath.MOD_ID)
public final class BeingTowardDeath {
    public static final String MOD_ID = "beingtowarddeath";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final float DROP_CHANCE = 0.20F;
    private static final ThreadLocal<Boolean> APPLYING_EXTRA = ThreadLocal.withInitial(() -> false);

    /** 重复饮用触之药水：开始饮用时记录每种触之效果当前等级（-1 表示未拥有），饮用完成时按 +1 级并重置时长处理。 */
    private static final Map<UUID, Map<Holder<MobEffect>, Integer>> DRINK_SNAPSHOT = new HashMap<>();

    public static final net.neoforged.neoforge.registries.DeferredRegister<net.neoforged.neoforge.fluids.FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.FLUID_TYPES, MOD_ID);
    public static final net.neoforged.neoforge.registries.DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, MOD_ID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);
    public static final net.neoforged.neoforge.registries.DeferredRegister.Entities ENTITIES =
            net.neoforged.neoforge.registries.DeferredRegister.createEntities(MOD_ID);
    /** 自定义世界生成 Feature（古槐树）。 */
    public static final DeferredRegister<net.minecraft.world.level.levelgen.feature.Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, MOD_ID);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>,
            com.zhuchen.beingtowarddeath.tree.AncientHuaiTreeFeature> ANCIENT_HUAI_TREE =
            FEATURES.register("ancient_huai_tree", () -> new com.zhuchen.beingtowarddeath.tree.AncientHuaiTreeFeature(
                    net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));
    /** 幽冥河滩：把水替换为弱水。 */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>,
            WeakWaterReplacerFeature> WEAK_WATER_REPLACE =
            FEATURES.register("weak_water_replace", () -> new WeakWaterReplacerFeature(
                    net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));
    /** 幽冥河滩：完整河滩/河流/河岸地形整形（含沙子、沙砾替换为灵魂沙）。 */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>,
            NetherRiverbankTerrainFeature> NETHER_RIVERBANK_TERRAIN =
            FEATURES.register("nether_riverbank_terrain", () -> new NetherRiverbankTerrainFeature(
                    net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));
    /** 幽冥河滩：不规则独立水潭（弱水、灵魂沙/灵魂土边缘）。 */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>,
            NetherPondFeature> NETHER_POND =
            FEATURES.register("nether_pond", () -> new NetherPondFeature(
                    net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));
    /** 幽冥河滩：贴地生成彼岸花小簇（每个候选列按实际地表高度校验，绝不悬空）。 */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>,
            SpiderLilyPatchFeature> SPIDER_LILY_PATCH =
            FEATURES.register("spider_lily_patch", () -> new SpiderLilyPatchFeature(
                    net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));
    /** 幽冥河滩：每个网格最多一个墓碑（河岸地表，默认 50% 概率）。 */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>,
            TombstoneFeature> TOMBSTONE_FEATURE =
            FEATURES.register("tombstone", () -> new TombstoneFeature(
                    net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));

    public static final DeferredItem<Item> LIFE_FRAGMENT =
            ITEMS.register("life_fragment", id -> new LifeFragmentItem(
                    new Item.Properties()
                            .setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))
                            .stacksTo(64)
                            .food(new net.minecraft.world.food.FoodProperties.Builder()
                                    .nutrition(2)
                                    .saturationModifier(0.3F)
                                    .alwaysEdible()
                                    .build())));
    /** 引导书：右键打开简要介绍物品与流程的书。 */
    public static final DeferredItem<GuideBookItem> GUIDE_BOOK =
            ITEMS.registerItem("guide_book", GuideBookItem::new);
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID);
    /** 幽冥之主战斗音乐（召唤时播放）。 */
    public static final Identifier YOUMING_BOSS_THEME_ID =
            Identifier.fromNamespaceAndPath(MOD_ID, "youming_boss_theme");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOUMING_BOSS_THEME =
            SOUNDS.register("youming_boss_theme",
                    // 固定 200 格传播范围，确保整个 50×100 大平台都能听到战斗音乐。
                    () -> SoundEvent.createFixedRangeEvent(YOUMING_BOSS_THEME_ID, 200.0F));
    public static final DeferredHolder<MobEffect, VigorEffect> VIGOR =
            EFFECTS.register("vigor", VigorEffect::new);
    public static final DeferredHolder<MobEffect, HolyEffect> HOLY =
            EFFECTS.register("holy", HolyEffect::new);
    public static final DeferredHolder<MobEffect, BloodMarkEffect> BLOOD_MARK =
            EFFECTS.register("blood_mark", BloodMarkEffect::new);
    public static final DeferredHolder<MobEffect, TouchEffect> BLAST_TOUCH =
            EFFECTS.register("blast_touch", () -> new TouchEffect(0xFF7A18, DamageTypes.EXPLOSION));
    public static final DeferredHolder<MobEffect, TouchEffect> TIDE_TOUCH =
            EFFECTS.register("tide_touch", () -> new TouchEffect(0x2E8BC0, DamageTypes.DROWN));
    public static final DeferredHolder<MobEffect, TouchEffect> PIERCE_TOUCH =
            EFFECTS.register("pierce_touch", () -> new TouchEffect(0xB8C2CC, DamageTypes.ARROW));
    public static final DeferredHolder<MobEffect, TouchEffect> WITHER_TOUCH =
            EFFECTS.register("wither_touch", () -> new TouchEffect(0x4A3B4A, DamageTypes.WITHER));
    public static final DeferredHolder<MobEffect, TouchEffect> FLAME_TOUCH =
            EFFECTS.register("flame_touch", () -> new TouchEffect(0xFF4D00, DamageTypes.ON_FIRE));
    public static final DeferredHolder<MobEffect, TouchEffect> THUNDER_TOUCH =
            EFFECTS.register("thunder_touch", () -> new TouchEffect(0xFFE24A, DamageTypes.LIGHTNING_BOLT));
    public static final DeferredHolder<MobEffect, TouchEffect> MAGIC_TOUCH =
            EFFECTS.register("magic_touch", () -> new TouchEffect(0xB06BFF, DamageTypes.MAGIC));
    public static final DeferredHolder<MobEffect, TouchEffect> FROST_TOUCH =
            EFFECTS.register("frost_touch", () -> new TouchEffect(0x8FE3FF, DamageTypes.FREEZE));
    public static final DeferredHolder<MobEffect, TouchEffect> VOID_TOUCH =
            EFFECTS.register("void_touch", () -> new TouchEffect(0x5B2A86, DamageTypes.FELL_OUT_OF_WORLD));
    public static final DeferredHolder<MobEffect, TouchEffect> GRAVITY_TOUCH =
            EFFECTS.register("gravity_touch", () -> new TouchEffect(0x5C4B8A, DamageTypes.FALL));
    public static final DeferredHolder<MobEffect, TouchEffect> FAMINE_TOUCH =
            EFFECTS.register("famine_touch", () -> new TouchEffect(0x8B6B2E, DamageTypes.STARVE));
    public static final List<DeferredHolder<MobEffect, TouchEffect>> TOUCH_EFFECTS = List.of(
            BLAST_TOUCH, TIDE_TOUCH, PIERCE_TOUCH, WITHER_TOUCH, FLAME_TOUCH, THUNDER_TOUCH,
            MAGIC_TOUCH, FROST_TOUCH, VOID_TOUCH, GRAVITY_TOUCH, FAMINE_TOUCH);
    public static final DeferredRegister<Potion> POTIONS =
            DeferredRegister.create(Registries.POTION, MOD_ID);
    public static final DeferredHolder<Potion, Potion> VIGOR_POTION =
            POTIONS.register("vigor", () -> new Potion("vigor", new MobEffectInstance(VIGOR, 3600)));
    public static final DeferredHolder<Potion, Potion> LONG_VIGOR_POTION =
            POTIONS.register("long_vigor", () -> new Potion("long_vigor", new MobEffectInstance(VIGOR, 9600)));
    public static final DeferredHolder<Potion, Potion> BLAST_TOUCH_POTION =
            POTIONS.register("blast_touch", () -> new Potion("blast_touch", new MobEffectInstance(BLAST_TOUCH, 900)));
    public static final DeferredHolder<Potion, Potion> LONG_BLAST_TOUCH_POTION =
            POTIONS.register("long_blast_touch", () -> new Potion("long_blast_touch", new MobEffectInstance(BLAST_TOUCH, 1800)));
    public static final DeferredHolder<Potion, Potion> TIDE_TOUCH_POTION =
            POTIONS.register("tide_touch", () -> new Potion("tide_touch", new MobEffectInstance(TIDE_TOUCH, 900)));
    public static final DeferredHolder<Potion, Potion> LONG_TIDE_TOUCH_POTION =
            POTIONS.register("long_tide_touch", () -> new Potion("long_tide_touch", new MobEffectInstance(TIDE_TOUCH, 1800)));
    public static final DeferredHolder<Potion, Potion> PIERCE_TOUCH_POTION =
            POTIONS.register("pierce_touch", () -> new Potion("pierce_touch", new MobEffectInstance(PIERCE_TOUCH, 900)));
    public static final DeferredHolder<Potion, Potion> LONG_PIERCE_TOUCH_POTION =
            POTIONS.register("long_pierce_touch", () -> new Potion("long_pierce_touch", new MobEffectInstance(PIERCE_TOUCH, 1800)));
    public static final DeferredHolder<Potion, Potion> WITHER_TOUCH_POTION =
            POTIONS.register("wither_touch", () -> new Potion("wither_touch", new MobEffectInstance(WITHER_TOUCH, 900)));
    public static final DeferredHolder<Potion, Potion> LONG_WITHER_TOUCH_POTION =
            POTIONS.register("long_wither_touch", () -> new Potion("long_wither_touch", new MobEffectInstance(WITHER_TOUCH, 1800)));
    public static final DeferredHolder<Potion, Potion> FLAME_TOUCH_POTION =
            POTIONS.register("flame_touch", () -> new Potion("flame_touch", new MobEffectInstance(FLAME_TOUCH, 900)));
    public static final DeferredHolder<Potion, Potion> LONG_FLAME_TOUCH_POTION =
            POTIONS.register("long_flame_touch", () -> new Potion("long_flame_touch", new MobEffectInstance(FLAME_TOUCH, 1800)));
    public static final DeferredHolder<Potion, Potion> THUNDER_TOUCH_POTION =
            POTIONS.register("thunder_touch", () -> new Potion("thunder_touch", new MobEffectInstance(THUNDER_TOUCH, 900)));
    public static final DeferredHolder<Potion, Potion> LONG_THUNDER_TOUCH_POTION =
            POTIONS.register("long_thunder_touch", () -> new Potion("long_thunder_touch", new MobEffectInstance(THUNDER_TOUCH, 1800)));
    public static final DeferredHolder<Potion, Potion> MAGIC_TOUCH_POTION =
            POTIONS.register("magic_touch", () -> new Potion("magic_touch", new MobEffectInstance(MAGIC_TOUCH, 900)));
    public static final DeferredHolder<Potion, Potion> LONG_MAGIC_TOUCH_POTION =
            POTIONS.register("long_magic_touch", () -> new Potion("long_magic_touch", new MobEffectInstance(MAGIC_TOUCH, 1800)));
    public static final DeferredHolder<Potion, Potion> FROST_TOUCH_POTION =
            POTIONS.register("frost_touch", () -> new Potion("frost_touch", new MobEffectInstance(FROST_TOUCH, 900)));
    public static final DeferredHolder<Potion, Potion> LONG_FROST_TOUCH_POTION =
            POTIONS.register("long_frost_touch", () -> new Potion("long_frost_touch", new MobEffectInstance(FROST_TOUCH, 1800)));
    public static final DeferredHolder<Potion, Potion> VOID_TOUCH_POTION =
            POTIONS.register("void_touch", () -> new Potion("void_touch", new MobEffectInstance(VOID_TOUCH, 900)));
    public static final DeferredHolder<Potion, Potion> LONG_VOID_TOUCH_POTION =
            POTIONS.register("long_void_touch", () -> new Potion("long_void_touch", new MobEffectInstance(VOID_TOUCH, 1800)));
    public static final DeferredHolder<Potion, Potion> GRAVITY_TOUCH_POTION =
            POTIONS.register("gravity_touch", () -> new Potion("gravity_touch", new MobEffectInstance(GRAVITY_TOUCH, 900)));
    public static final DeferredHolder<Potion, Potion> LONG_GRAVITY_TOUCH_POTION =
            POTIONS.register("long_gravity_touch", () -> new Potion("long_gravity_touch", new MobEffectInstance(GRAVITY_TOUCH, 1800)));
    public static final DeferredHolder<Potion, Potion> FAMINE_TOUCH_POTION =
            POTIONS.register("famine_touch", () -> new Potion("famine_touch", new MobEffectInstance(FAMINE_TOUCH, 900)));
    public static final DeferredHolder<Potion, Potion> LONG_FAMINE_TOUCH_POTION =
            POTIONS.register("long_famine_touch", () -> new Potion("long_famine_touch", new MobEffectInstance(FAMINE_TOUCH, 1800)));
    public static final DeferredItem<DeathRingItem> DEATH_RING =
            ITEMS.register("death_ring", id -> new DeathRingItem(
                    new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
    public static final DeferredItem<PaperRoseItem> PAPER_ROSE =
            ITEMS.register("paper_rose", id -> new PaperRoseItem(
                    new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
    public static final DeferredItem<WhiteRoseItem> WHITE_ROSE =
            ITEMS.register("white_rose", id -> new WhiteRoseItem(
                    new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
    public static final DeferredItem<RedRoseItem> RED_ROSE =
            ITEMS.register("red_rose", id -> new RedRoseItem(
                    new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
    public static final DeferredItem<PureFlowerItem> PURE_FLOWER =
            ITEMS.register("pure_flower", id -> new PureFlowerItem(
                    new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
    public static final DeferredItem<BloodFlowerItem> BLOOD_FLOWER =
            ITEMS.register("blood_flower", id -> new BloodFlowerItem(
                    new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
    public static final DeferredItem<PureSwordItem> PURE_SWORD =
            ITEMS.register("pure_sword", id -> new PureSwordItem(
                    new Item.Properties()
                            .setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))
                            .sword(net.minecraft.world.item.ToolMaterial.NETHERITE, 7.0F, -2.0F)));
    public static final DeferredItem<BloodScytheItem> BLOOD_SCYTHE =
            ITEMS.register("blood_scythe", id -> new BloodScytheItem(
                    new Item.Properties()
                            .setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))
                            .sword(net.minecraft.world.item.ToolMaterial.NETHERITE, 9.0F, -2.8F)));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PaperRoseEnchantRecipe>>
            PAPER_ROSE_ENCHANT_RECIPE = RECIPE_SERIALIZERS.register("paper_rose_enchant",
                    () -> PaperRoseEnchantRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<RoseDyeRecipe>>
            WHITE_ROSE_RECIPE = RECIPE_SERIALIZERS.register("white_rose",
                    () -> RoseDyeRecipe.WHITE_SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<RoseDyeRecipe>>
            RED_ROSE_RECIPE = RECIPE_SERIALIZERS.register("red_rose",
                    () -> RoseDyeRecipe.RED_SERIALIZER);
    public static final DeferredItem<Item> EXPLOSION_CRYSTAL =
            ITEMS.registerSimpleItem("explosion_crystal", properties -> properties.stacksTo(64)
                    .delayedComponent(DataComponents.DAMAGE_RESISTANT,
                            context -> new DamageResistant(context.getOrThrow(DamageTypeTags.IS_EXPLOSION))));
    public static final DeferredItem<Item> TIDE_CRYSTAL =
            ITEMS.registerSimpleItem("tide_crystal", properties -> properties.stacksTo(64));
    public static final DeferredItem<Item> PIERCING_CRYSTAL =
            ITEMS.registerSimpleItem("piercing_crystal", properties -> properties.stacksTo(64));
    public static final DeferredItem<Item> WITHER_CRYSTAL =
            ITEMS.registerSimpleItem("wither_crystal", properties -> properties.stacksTo(64));
    public static final DeferredItem<Item> FLAME_CRYSTAL =
            ITEMS.registerSimpleItem("flame_crystal", properties -> properties.stacksTo(64).fireResistant());
    public static final DeferredItem<Item> THUNDER_CRYSTAL =
            ITEMS.registerSimpleItem("thunder_crystal", properties -> properties.stacksTo(64)
                    .delayedComponent(DataComponents.DAMAGE_RESISTANT,
                            context -> new DamageResistant(context.getOrThrow(DamageTypeTags.IS_LIGHTNING))));
    public static final DeferredItem<Item> MAGIC_CRYSTAL =
            ITEMS.registerSimpleItem("magic_crystal", properties -> properties.stacksTo(64));
    public static final DeferredItem<Item> FROST_CRYSTAL =
            ITEMS.registerSimpleItem("frost_crystal", properties -> properties.stacksTo(64));
    public static final DeferredItem<Item> VOID_CRYSTAL =
            ITEMS.registerSimpleItem("void_crystal", properties -> properties.stacksTo(64));
    public static final DeferredItem<Item> GRAVITY_CRYSTAL =
            ITEMS.registerSimpleItem("gravity_crystal", properties -> properties.stacksTo(64));
    public static final DeferredItem<Item> HUNGER_CRYSTAL =
            ITEMS.registerSimpleItem("hunger_crystal", properties -> properties.stacksTo(64));
    public static final DeferredItem<Item> VOID_FEATHER =
            ITEMS.registerSimpleItem("void_feather", properties -> properties.stacksTo(1));
    public static final DeferredItem<Item> DRAGON_HEART =
            ITEMS.registerSimpleItem("dragon_heart", properties -> properties.stacksTo(1));
    public static final DeferredItem<Item> DEATH_HEART =
            ITEMS.registerSimpleItem("death_heart", properties -> properties.stacksTo(1));
    public static final DeferredItem<Item> ECLIPSE_ORE =
            ITEMS.registerSimpleItem("eclipse_ore", properties -> properties.stacksTo(5));
    public static final DeferredItem<UndeadEssenceItem> UNDEAD_ESSENCE =
            ITEMS.register("undead_essence", id -> new UndeadEssenceItem(
                    new Item.Properties()
                            .setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))
                            .stacksTo(64)));
    public static final DeferredItem<OuroborosSealItem> OUROBOROS_SEAL =
            ITEMS.register("ouroboros_seal", id -> new OuroborosSealItem(
                    new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
    public static final DeferredItem<CalamityCrystalItem> CALAMITY_CRYSTAL =
            ITEMS.register("calamity_crystal", id -> new CalamityCrystalItem(
                    new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<YouMingBossEntity>> YOU_MING_BOSS =
            ENTITIES.registerEntityType("youming_boss", YouMingBossEntity::new, net.minecraft.world.entity.MobCategory.MONSTER,
                    builder -> builder.sized(1.6F, 3.4F));
    public static final DeferredItem<ModProjectileItem> METEOR_BURST = ITEMS.registerItem("meteor_burst", props -> new ModProjectileItem(props));
    public static final DeferredItem<ModProjectileItem> ABYSSAL_PRISON = ITEMS.registerItem("abyssal_prison", props -> new ModProjectileItem(props));
    public static final DeferredItem<ModProjectileItem> CONE_SPINE = ITEMS.registerItem("cone_spine", props -> new ModProjectileItem(props));
    public static final DeferredItem<ModProjectileItem> SILENCE_CORE = ITEMS.registerItem("silence_core", props -> new ModProjectileItem(props));
    public static final DeferredItem<ModProjectileItem> PYRE_CRYSTAL = ITEMS.registerItem("pyre_crystal", props -> new ModProjectileItem(props));
    public static final DeferredItem<ModProjectileItem> THUNDER_BEAD = ITEMS.registerItem("thunder_bead", props -> new ModProjectileItem(props));
    public static final DeferredItem<ModProjectileItem> DRAGON_BREATH_SHOT = ITEMS.registerItem("dragon_breath_shot", props -> new ModProjectileItem(props));
    public static final DeferredItem<ModProjectileItem> WINTER_SEED = ITEMS.registerItem("winter_seed", props -> new ModProjectileItem(props));
    public static final DeferredItem<ModProjectileItem> VOID_CORE = ITEMS.registerItem("void_core", props -> new ModProjectileItem(props));
    public static final DeferredItem<ModProjectileItem> MAGNET_SHOT = ITEMS.registerItem("magnet_shot", props -> new ModProjectileItem(props));
    public static final DeferredItem<ModProjectileItem> STARVATION_CUT = ITEMS.registerItem("starvation_cut", props -> new ModProjectileItem(props));
    public static final List<DeferredItem<ModProjectileItem>> PROJECTILE_ITEMS = List.of(
            METEOR_BURST, ABYSSAL_PRISON, CONE_SPINE, SILENCE_CORE, PYRE_CRYSTAL, THUNDER_BEAD,
            DRAGON_BREATH_SHOT, WINTER_SEED, VOID_CORE, MAGNET_SHOT, STARVATION_CUT);
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.neoforged.neoforge.fluids.FluidType, net.neoforged.neoforge.fluids.FluidType> WEAK_WATER_TYPE =
            FLUID_TYPES.register("weak_water", WeakWaterFluidType::new);
    public static final net.neoforged.neoforge.registries.DeferredHolder<Fluid, WeakWaterFluid.Source> WEAK_WATER =
            FLUIDS.register("weak_water", WeakWaterFluid.Source::new);
    public static final net.neoforged.neoforge.registries.DeferredHolder<Fluid, Fluid> FLOWING_WEAK_WATER =
            FLUIDS.register("flowing_weak_water", WeakWaterFluid.Flowing::new);
    public static final DeferredHolder<Block, WeakWaterLiquidBlock> WEAK_WATER_BLOCK =
            BLOCKS.register("weak_water", id -> new WeakWaterLiquidBlock(WEAK_WATER.get(),
                    BlockBehaviour.Properties.of()
                            .setId(ResourceKey.create(Registries.BLOCK, id))
                            .mapColor(MapColor.STONE)
                            .replaceable()
                            .liquid()
                            .sound(SoundType.EMPTY)
                            .noLootTable()));
    public static final DeferredItem<BucketItem> WEAK_WATER_BUCKET =
            ITEMS.register("weak_water_bucket", id -> new BucketItem(WEAK_WATER.get(),
                    new Item.Properties()
                            .setId(ResourceKey.create(Registries.ITEM, id))
                            .stacksTo(1)
                            .craftRemainder(Items.BUCKET)));
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<ModProjectile>> MOD_PROJECTILE =
            ENTITIES.registerEntityType("mod_projectile", ModProjectile::new, net.minecraft.world.entity.MobCategory.MISC, builder -> builder.sized(0.25F, 0.25F));
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<ModEffectCloud>> MOD_EFFECT_CLOUD =
            ENTITIES.registerEntityType("mod_effect_cloud", ModEffectCloud::new, net.minecraft.world.entity.MobCategory.MISC, builder -> builder.sized(0.5F, 0.5F));
    public static final DeferredBlock<ReturnPortalBlock> RETURN_PORTAL =
            BLOCKS.registerBlock("return_portal", ReturnPortalBlock::new, properties -> properties
                    .noCollision()
                    .noLootTable()
                    .lightLevel(state -> 11));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<ReturnPortalBlockEntity>> RETURN_PORTAL_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("return_portal", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(
                    ReturnPortalBlockEntity::new, Set.of(RETURN_PORTAL.get())));
    public static final net.neoforged.neoforge.registries.DeferredBlock<TombstoneBlock> TOMBSTONE =
            BLOCKS.registerBlock("tombstone", TombstoneBlock::new, properties -> properties
                    .strength(-1.0F, 3600000.0F)
                    .noOcclusion()
                    .sound(SoundType.STONE)
                    .mapColor(MapColor.STONE));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> TOMBSTONE_ITEM =
            ITEMS.registerSimpleBlockItem("tombstone", TOMBSTONE);
    public static final DeferredBlock<SummoningAltarBlock> SUMMONING_ALTAR =
            BLOCKS.registerBlock("summoning_altar", SummoningAltarBlock::new, properties -> properties
                    .noOcclusion()
                    .strength(-1.0F, 3600000.0F));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> SUMMONING_ALTAR_ITEM =
            ITEMS.registerSimpleBlockItem("summoning_altar", SUMMONING_ALTAR);
    /** 彼岸花：一格高交叉平面装饰花草，模型与贴图来自用户提供的资源。 */
    public static final DeferredBlock<SpiderLilyBlock> SPIDER_LILY =
            BLOCKS.registerBlock("spider_lily", SpiderLilyBlock::new, properties -> properties
                    .mapColor(MapColor.PLANT)
                    .noCollision()
                    .instabreak()
                    .sound(SoundType.GRASS)
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredItem<SpiderLilyItem> SPIDER_LILY_ITEM =
            ITEMS.registerItem("spider_lily", properties -> new SpiderLilyItem(SPIDER_LILY.get(), properties));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<SummoningAltarBlockEntity>> SUMMONING_ALTAR_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("summoning_altar", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(
                    SummoningAltarBlockEntity::new, Set.of(SUMMONING_ALTAR.get())));
    public static final DeferredItem<EyeOfDeathItem> EYE_OF_DEATH =
            ITEMS.register("eye_of_death", id -> new EyeOfDeathItem(
                    new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
    public static final DeferredHolder<MenuType<?>, MenuType<CalamityMenu>> CALAMITY_MENU =
            MENUS.register("calamity", () -> IMenuTypeExtension.create(
                    (id, inventory, buffer) -> new CalamityMenu(id, inventory)));
    public static final java.util.function.Supplier<AttachmentType<DeathStats>> DEATH_STATS =
            ATTACHMENTS.register("death_stats", () -> AttachmentType.builder(DeathStats::new)
                    .serialize(DeathStats.CODEC)
                    .sync((holder, player) -> holder == player, DeathStats.STREAM_CODEC)
                    .copyOnDeath()
                    .build());
    public static final java.util.function.Supplier<AttachmentType<CalamityData>> CALAMITY =
            ATTACHMENTS.register("calamity", () -> AttachmentType.builder(CalamityData::new)
                    .serialize(CalamityData.CODEC)
                    .sync((holder, player) -> holder == player, CalamityData.STREAM_CODEC)
                    .copyOnDeath()
                    .build());
    /** 幽冥系列每名玩家独立状态：幽冥值、壁垒、冷却、幽影、技能冷却与头盔感知列表。 */
    public static final java.util.function.Supplier<AttachmentType<YoumingData>> YOUMING =
            ATTACHMENTS.register("youming", () -> AttachmentType.builder(YoumingData::new)
                    .serialize(YoumingData.CODEC)
                    .sync((holder, player) -> holder == player, YoumingData.STREAM_CODEC)
                    .copyOnDeath()
                    .build());
    /** 玩家是否已领取过引导书（首次死亡重生或首次触发不死图腾，只生效一次）。 */
    public static final java.util.function.Supplier<AttachmentType<Boolean>> GUIDE_BOOK_GRANTED =
            ATTACHMENTS.register("guide_book_granted", () -> AttachmentType.builder(() -> false)
                    .serialize(com.mojang.serialization.Codec.BOOL.fieldOf("granted"))
                    .copyOnDeath()
                    .build());

    private static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB =
            TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.beingtowarddeath"))
                    .icon(() -> LIFE_FRAGMENT.get().getDefaultInstance())
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .displayItems((parameters, output) -> {
                        output.accept(LIFE_FRAGMENT.get());
                        output.accept(DEATH_RING.get());
                        output.accept(PAPER_ROSE.get());
                        output.accept(WHITE_ROSE.get());
                        output.accept(RED_ROSE.get());
                        output.accept(PURE_FLOWER.get());
                        output.accept(BLOOD_FLOWER.get());
                        output.accept(SPIDER_LILY_ITEM.get());
                        output.accept(GUIDE_BOOK.get());
                        output.accept(YoumingArmor.YOUMING_HELMET.get());
                        output.accept(YoumingArmor.YOUMING_CHESTPLATE.get());
                        output.accept(YoumingArmor.YOUMING_LEGGINGS.get());
                        output.accept(YoumingArmor.YOUMING_BOOTS.get());
                        output.accept(YoumingWeapons.GREATSWORD.get());
                        output.accept(YoumingWeapons.SCYTHE.get());
                        output.accept(YoumingWeapons.AXE.get());
                        output.accept(YoumingWeapons.BOW.get());
                        output.accept(ExplosionEquipment.HAMMER.get());
                        output.accept(ExplosionEquipment.CORE.get());
                        output.accept(HuaiWood.HUAI_LOG_ITEM.get());
                        output.accept(HuaiWood.HUAI_LEAVES_ITEM.get());
                        output.accept(HuaiWood.HUAI_WOOD_ITEM.get());
                        output.accept(HuaiWood.STRIPPED_HUAI_LOG_ITEM.get());
                        output.accept(HuaiWood.STRIPPED_HUAI_WOOD_ITEM.get());
                        output.accept(HuaiWood.HUAI_PLANKS_ITEM.get());
                        output.accept(HuaiWood.HUAI_STAIRS_ITEM.get());
                        output.accept(HuaiWood.HUAI_SLAB_ITEM.get());
                        output.accept(HuaiWood.HUAI_FENCE_ITEM.get());
                        output.accept(HuaiWood.HUAI_FENCE_GATE_ITEM.get());
                        output.accept(HuaiWood.HUAI_DOOR_ITEM.get());
                        output.accept(HuaiWood.HUAI_TRAPDOOR_ITEM.get());
                        output.accept(HuaiWood.HUAI_BUTTON_ITEM.get());
                        output.accept(HuaiWood.HUAI_PRESSURE_PLATE_ITEM.get());
                        output.accept(HuaiWood.HUAI_SAPLING_ITEM.get());
                        output.accept(HuaiWood.HUAI_FLOWER_ITEM.get());
                        output.accept(HuaiWood.HUAI_BOAT.get());
                        output.accept(PURE_SWORD.get());
                        output.accept(BLOOD_SCYTHE.get());
                        output.accept(EXPLOSION_CRYSTAL.get());
                        output.accept(TIDE_CRYSTAL.get());
                        output.accept(PIERCING_CRYSTAL.get());
                        output.accept(WITHER_CRYSTAL.get());
                        output.accept(FLAME_CRYSTAL.get());
                        output.accept(THUNDER_CRYSTAL.get());
                        output.accept(MAGIC_CRYSTAL.get());
                        output.accept(FROST_CRYSTAL.get());
                        output.accept(VOID_CRYSTAL.get());
                        output.accept(GRAVITY_CRYSTAL.get());
                        output.accept(HUNGER_CRYSTAL.get());
                        output.accept(VOID_FEATHER.get());
                        output.accept(DRAGON_HEART.get());
                        output.accept(DEATH_HEART.get());
                        output.accept(ECLIPSE_ORE.get());
                        output.accept(UNDEAD_ESSENCE.get());
                        output.accept(TOMBSTONE_ITEM.get());
                        output.accept(SUMMONING_ALTAR_ITEM.get());
                        output.accept(WEAK_WATER_BUCKET.get());
                        output.accept(METEOR_BURST.get());
                        output.accept(ABYSSAL_PRISON.get());
                        output.accept(CONE_SPINE.get());
                        output.accept(SILENCE_CORE.get());
                        output.accept(PYRE_CRYSTAL.get());
                        output.accept(THUNDER_BEAD.get());
                        output.accept(DRAGON_BREATH_SHOT.get());
                        output.accept(WINTER_SEED.get());
                        output.accept(VOID_CORE.get());
                        output.accept(MAGNET_SHOT.get());
                        output.accept(STARVATION_CUT.get());
                        output.accept(OUROBOROS_SEAL.get());
                        output.accept(CALAMITY_CRYSTAL.get());
                        output.accept(EYE_OF_DEATH.get());
                    })
                    .build());

    public BeingTowardDeath(IEventBus modBus) {
        HuaiWood.bootstrap();
        YoumingArmor.bootstrap();
        YoumingWeapons.bootstrap();
        ExplosionEquipment.bootstrap();
        ENTITIES.register(modBus);
        FLUID_TYPES.register(modBus);
        FLUIDS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ITEMS.register(modBus);
        EFFECTS.register(modBus);
        SOUNDS.register(modBus);
        POTIONS.register(modBus);
        ATTACHMENTS.register(modBus);
        FEATURES.register(modBus);
        TABS.register(modBus);
        MENUS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        if (FMLEnvironment.getDist() == net.neoforged.api.distmarker.Dist.CLIENT) {
            modBus.addListener(com.zhuchen.beingtowarddeath.client.ClientSetup::onClientSetup);
            modBus.addListener(com.zhuchen.beingtowarddeath.client.ClientSetup::onRegisterScreens);
            modBus.addListener(com.zhuchen.beingtowarddeath.client.ClientSetup::onRegisterClientExtensions);
        modBus.addListener(com.zhuchen.beingtowarddeath.client.ClientSetup::onAddClientReloadListeners);
            modBus.addListener(com.zhuchen.beingtowarddeath.client.ClientSetup::onRegisterLayerDefinitions);
            modBus.addListener(com.zhuchen.beingtowarddeath.client.ClientSetup::onRegisterEntityRenderers);
            modBus.addListener(com.zhuchen.beingtowarddeath.client.ClientSetup::onRegisterFluidModels);
            modBus.addListener(com.zhuchen.beingtowarddeath.client.ClientSetup::onRegisterKeyMappings);
            modBus.addListener(com.zhuchen.beingtowarddeath.client.ClientSetup::onRegisterGuiLayers);
            modBus.addListener(com.zhuchen.beingtowarddeath.client.ClientSetup::onRegisterBlockTintSources);
            NeoForge.EVENT_BUS.addListener(com.zhuchen.beingtowarddeath.client.ClientSetup::onClientTick);
            NeoForge.EVENT_BUS.addListener(com.zhuchen.beingtowarddeath.client.ClientSetup::onPlayerLoggingOut);
        }
        modBus.addListener(this::registerPayloads);
        BossConfigFile.register(ModLoadingContext.get());
        modBus.addListener(BossConfigFile::onLoading);
        modBus.addListener(BossConfigFile::onReloading);
        modBus.addListener(this::addCreative);
        modBus.addListener(this::onEntityAttributeCreation);
        modBus.addListener(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent.class,
                event -> event.enqueueWork(BeingTowardDeath::registerDispenserBehaviors));
        modBus.addListener(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent.class,
                event -> event.enqueueWork(NetherRiverbankRegion::register));
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.addListener(YoumingArmor::onLivingDrops);
        YouMingTemple.register();
    }

    /** 注册花朵主动技能（V 键）与幽冥技能（R 键）的服务端请求包。 */
    private void registerPayloads(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(AbilityPayload.TYPE, AbilityPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        FlowerAbilities.useActive(player);
                    }
                }));
        event.registrar("1").playToServer(YoumingSkillPayload.TYPE, YoumingSkillPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        YoumingSkills.useActive(player);
                    }
                }));
    }

    /** 11 种投掷物可由发射器发射；弱水桶可由发射器倒出弱水，空桶回收。 */
    private static void registerDispenserBehaviors() {
        for (DeferredItem<ModProjectileItem> item : PROJECTILE_ITEMS) {
            DispenserBlock.registerProjectileBehavior(item.get());
        }
        DispenserBlock.registerBehavior(WEAK_WATER_BUCKET.get(), new DefaultDispenseItemBehavior() {
            private final DefaultDispenseItemBehavior fallback = new DefaultDispenseItemBehavior();

            @Override
            public ItemStack execute(BlockSource source, ItemStack dispensed) {
                DispensibleContainerItem bucket = (DispensibleContainerItem) dispensed.getItem();
                BlockPos target = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                Level level = source.level();
                if (bucket.emptyContents(null, level, target, null)) {
                    bucket.checkExtraContent(null, level, dispensed, target);
                    return this.consumeWithRemainder(source, dispensed, new ItemStack(Items.BUCKET));
                }
                return this.fallback.dispense(source, dispensed);
            }
        });
    }

    private void onEntityAttributeCreation(net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) {
        event.put(YOU_MING_BOSS.get(), YouMingBossEntity.createAttributes().build());
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(LIFE_FRAGMENT);
            event.accept(DEATH_RING);
        }
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(PURE_SWORD);
            event.accept(BLOOD_SCYTHE);
            event.accept(ExplosionEquipment.HAMMER.get());
            event.accept(ExplosionEquipment.CORE.get());
        }
    }

    @SubscribeEvent
    public void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            FrozenMobs.releaseOwnedBy(player);
            DeathStats stats = player.getData(DEATH_STATS);
            // 死亡只清除剩余无敌时间，保命冷却继续计时，不因死亡重置
            stats.ouroborosInvulnerableUntil = 0L;
            trySpawnLifeFragment(player, 1.0D);

            long now = player.level().getGameTime();
            if (isRingPositiveEffectsEnabled(player) && stats.deathAbilityCooldownUntil <= now) {
                event.setCanceled(true);
                stats.deathAbilityCooldownUntil = now + 12_000L;
                stats.wearTicks /= 2L;
                player.setHealth(player.getMaxHealth() / 2.0F);
                player.clearFire();
                player.invulnerableTime = 40;
                player.syncData(DEATH_STATS);
                return;
            }

            if (player instanceof ServerPlayer serverPlayer
                    && serverPlayer.level().getServer().isHardcore()
                    && isRingPositiveEffectsEnabled(player)
                    && stats.hardcoreCooldownUntil <= now) {
                event.setCanceled(true);
                stats.hardcoreCooldownUntil = now + 12_000L;
                stats.wearTicks /= 2L;
                player.setHealth(player.getMaxHealth());
                player.clearFire();
                player.invulnerableTime = 40;
                teleportToRespawn(serverPlayer);
                player.syncData(DEATH_STATS);
                return;
            }

            if (player instanceof ServerPlayer serverPlayer) {
                FlowerAbilities.onPlayerDeath(serverPlayer);
                FlowerWeapons.onPlayerDeath(serverPlayer);
                YoumingSkills.onPlayerDeath(serverPlayer);
            }
            recordDeath(stats, event.getSource());
            stats.wearTicks = 0L;
            player.syncData(DEATH_STATS);
        }
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public void onLivingDeathCrystals(LivingDeathEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide()) {
            return;
        }
        tryDropCrystal(event.getEntity(), event.getSource());
        tryDropEssence(event.getEntity(), event.getSource());
        tryDropDragonHeart(event);
        EliteMonster.onDeath(event.getEntity());
    }

    /** 白玫瑰 / 红玫瑰的击杀成长。 */
    @SubscribeEvent
    public void onRoseKill(LivingDeathEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide()) {
            return;
        }
        CalamityWither.onDeath(event);
        LivingEntity killed = event.getEntity();
        Player killer = event.getSource().getEntity() instanceof Player player ? player : null;
        if (killer == null && killed.getKillCredit() instanceof Player credit) {
            killer = credit;
        }
        if (!(killer instanceof ServerPlayer player)) {
            return;
        }
        ItemStack white = WhiteRoseItem.findWorn(player);
        if (!white.isEmpty() && WhiteRoseItem.isUndead(killed)) {
            WhiteRoseItem.recordUndeadKill(white, killed);
            float heal = WhiteRoseItem.killHeal(white);
            if (heal > 0.0F) {
                player.heal(heal);
            }
        }
        ItemStack red = RedRoseItem.findWorn(player);
        if (!red.isEmpty()) {
            RedRoseItem.setKills(red, RedRoseItem.getKills(red) + 1);
            if (RedRoseItem.effectiveBlood(red) > RedRoseItem.KILL_HEAL_THRESHOLD) {
                float heal = (float) Math.max(0.0D, BossConfig.RED_ROSE_KILL_HEAL);
                if (heal > 0.0F) {
                    player.heal(heal);
                }
            }
        }
        FlowerWeapons.onKill(player, killed);
    }

    /** 血痕携带者死亡引爆，以及血色终宴的击杀延长/回复/增伤层数。 */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public void onFlowerMarkDeath(LivingDeathEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide()) {
            return;
        }
        BloodMarkEffect.onDeath(event);
        FlowerAbilities.onKill(event);
    }

    @SubscribeEvent
    public void onFrozenDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (event.isCanceled() || entity.level().isClientSide()) {
            return;
        }
        FrozenMobs.FrozenData data = FrozenMobs.get(entity);
        if (data == null) {
            return;
        }
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(data.owner());
        if (owner == null || !isEquipped(owner, EYE_OF_DEATH.get())) {
            return;
        }
        float damage = entity.getMaxHealth() * BossConfig.EYE_SHATTER_DAMAGE_RATIO;
        if (damage <= 0.0F) {
            return;
        }
        double shatterRadius = BossConfig.EYE_SHATTER_RADIUS;
        AABB area = entity.getBoundingBox().inflate(shatterRadius);
        DamageSource source = source(level, DamageTypes.MAGIC, owner);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                target -> target != entity && target != owner && target.isAlive()
                        && target.distanceToSqr(entity) <= shatterRadius * shatterRadius)) {
            APPLYING_EXTRA.set(true);
            try {
                target.hurtServer(level, source, damage);
            } finally {
                APPLYING_EXTRA.set(false);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        FlowerAbilities.tick(player);
        FlowerWeapons.tick(player);
        YoumingArmor.tickPlayer(player);
        YoumingSkills.tick(player);
        player.getData(YOUMING).flushSync(player);
        if (!isEquipped(player, EYE_OF_DEATH.get())) {
            FrozenMobs.releaseOwnedBy(player);
            return;
        }
        FrozenMobs.updateTarget(player, findLookedAtMob(player));
    }

    /** 重复饮用：开始饮用一瓶药水时，记录药水中每种触之效果的当前等级。 */
    @SubscribeEvent
    public void onTouchPotionDrinkStart(net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getItem().is(Items.POTION)) {
            return;
        }
        Map<Holder<MobEffect>, Integer> snapshot = new HashMap<>();
        for (MobEffectInstance instance : potionContents(event.getItem()).getAllEffects()) {
            if (instance.getEffect().value() instanceof TouchEffect) {
                MobEffectInstance current = player.getEffect(instance.getEffect());
                snapshot.put(instance.getEffect(), current == null ? -1 : current.getAmplifier());
            }
        }
        if (!snapshot.isEmpty()) {
            DRINK_SNAPSHOT.put(player.getUUID(), snapshot);
        }
    }

    /** 重复饮用：饮用完成时等级 +1（最高 10 级），持续时间重置为药水自身的时长。 */
    @SubscribeEvent
    public void onTouchPotionDrinkFinish(net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Map<Holder<MobEffect>, Integer> snapshot = DRINK_SNAPSHOT.remove(player.getUUID());
        if (snapshot == null || !event.getItem().is(Items.POTION)) {
            return;
        }
        for (MobEffectInstance instance : potionContents(event.getItem()).getAllEffects()) {
            if (!(instance.getEffect().value() instanceof TouchEffect)) {
                continue;
            }
            Integer oldAmplifier = snapshot.get(instance.getEffect());
            if (oldAmplifier == null || oldAmplifier < 0) {
                // 首次获得：原版已按药水时长添加一级。
                continue;
            }
            MobEffectInstance current = player.getEffect(instance.getEffect());
            if (current == null) {
                continue;
            }
            int amplifier = Math.min(TouchEffect.MAX_AMPLIFIER, oldAmplifier + 1);
            TouchEffect.setLevel(player, instance.getEffect(), current, amplifier, instance.getDuration());
        }
    }

    private static net.minecraft.world.item.alchemy.PotionContents potionContents(ItemStack stack) {
        return stack.getOrDefault(DataComponents.POTION_CONTENTS, net.minecraft.world.item.alchemy.PotionContents.EMPTY);
    }

    /** 把命令等方式给的超等级钳制到 10 级。 */
    @SubscribeEvent
    public void onPlayerTickTouchEffects(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        for (MobEffectInstance instance : player.getActiveEffects()) {
            if (instance.getEffect().value() instanceof TouchEffect
                    && instance.getAmplifier() > TouchEffect.MAX_AMPLIFIER) {
                TouchEffect.clamp(player, instance.getEffect(), instance);
                break;
            }
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof Player player) {
            FrozenMobs.releaseOwnedBy(player);
            DRINK_SNAPSHOT.remove(player.getUUID());
            PaperRoseItem.clearWearer(player);
            RedRoseItem.removeAttributes(player);
            FlowerAbilities.onPlayerLoggedOut(player);
            FlowerWeapons.onPlayerLoggedOut(player);
            YoumingSkills.onPlayerLoggedOut(player);
            ExplosionCombat.onPlayerLoggedOut(player);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            YoumingSkills.onPlayerLogin(player);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            YoumingSkills.onPlayerChangedDimension(player);
        }
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.level().isClientSide()) {
            RedRoseItem.resetBloodOnRespawn(player);
            YoumingSkills.onPlayerRespawn(player);
            // 首次死亡重生赠送引导书；末地返回的重生不算死亡（只生效一次）。
            if (!event.isEndConquered()) {
                grantGuideBook(player);
            }
        }
    }

    @SubscribeEvent
    public void onGetEnchantmentLevel(GetEnchantmentLevelEvent event) {
        PaperRoseItem.handleEnchantmentQuery(event);
    }

    @SubscribeEvent
    public void onPlayerXpChange(PlayerXpEvent.XpChange event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        int amount = event.getAmount();
        if (amount <= 0) {
            return;
        }
        int remaining = PaperRoseItem.absorbExperience(event.getEntity(), amount);
        if (remaining != amount) {
            event.setAmount(remaining);
        }
    }

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Post event) {
        CalamityWither.onEntityTickPost(event);
        CalamityTide.onEntityTick(event);
        if (event.getEntity() instanceof LivingEntity living && !living.level().isClientSide()) {
            HolyEffect.onEntityTick(living);
            BloodMarkEffect.onEntityTick(living);
        }
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide()) {
            if (FrozenMobs.isFrozen(mob)) {
                FrozenMobs.enforceFrozen(mob);
            }
            EliteMonster.tick(mob);
        }
        sinkWeakWaterBoats(event.getEntity());
    }

    @SubscribeEvent
    public void onCalamitySkullTick(EntityTickEvent.Pre event) {
        CalamityWither.onEntityTickPre(event);
    }

    @SubscribeEvent
    public void onEntityJoinLevel(EntityJoinLevelEvent event) {
        EliteMonster.onEntityJoin(event);
        CalamityWither.onEntityJoin(event);
    }

    @SubscribeEvent
    public void onLivingConversion(LivingConversionEvent.Post event) {
        EliteMonster.onConversion(event);
    }

    /** 服务器启动钩子：初始化灾厄狂潮，并清理由旧版本放在下界 (0, 0) 基岩上方的固定墓碑。 */
    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        CalamityTide.onServerStarted(event.getServer());
        removeLegacyFixedTombstone(event.getServer().getLevel(Level.NETHER));
    }

    /** 旧版本会在下界 (0, 0) 最顶层基岩上方固定放置墓碑；现在改为幽冥河滩自然生成，已放置的旧墓碑一并移除。 */
    private static void removeLegacyFixedTombstone(ServerLevel nether) {
        if (nether == null) {
            return;
        }
        nether.getChunk(0, 0);
        for (int y = nether.getMaxY(); y >= nether.getMinY(); y--) {
            if (!nether.getBlockState(new BlockPos(0, y, 0)).is(Blocks.BEDROCK)) {
                continue;
            }
            BlockPos target = new BlockPos(0, y + 1, 0);
            if (target.getY() <= nether.getMaxY() && nether.getBlockState(target).is(TOMBSTONE.get())) {
                nether.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
                LOGGER.info("Removed legacy fixed tombstone at {}", target);
            }
            return;
        }
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        EliteCommand.register(event);
    }

    /** 弱水可放置船，但玩家带船进入弱水后，连人带船一起下沉；船不会消失。 */
    private static void sinkWeakWaterBoats(net.minecraft.world.entity.Entity entity) {
        if (!(entity instanceof net.minecraft.world.entity.vehicle.boat.AbstractBoat boat)) {
            return;
        }
        if (!isWeakWaterBoat(boat)) {
            return;
        }
        if (!boat.level().isClientSide() && boat.getPassengers().stream().anyMatch(p -> p instanceof net.minecraft.world.entity.player.Player)) {
            // 玩家驾船驶入弱水：强制下船，船继续下沉。
            boat.ejectPassengers();
        }
        Vec3 movement = boat.getDeltaMovement();
        boat.setDeltaMovement(movement.x, -0.1D, movement.z);
        // 下沉不是摔落：move 会累加 fallDistance，落地时 Block.fallOn 会破坏海龟蛋、青蛙卵等方块。
        // 先置为 -0.1，本次 move 累加 0.1 后仍不大于 0，因此不会触发 fallOn。
        boat.fallDistance = -0.1D;
        if (!boat.level().isClientSide()
                && boat.level().getBlockCollisions(boat, boat.getBoundingBox().move(0.0D, -0.1D, 0.0D)).iterator().hasNext()) {
            // 下沉时碰到方块：船被破坏，掉落船的物品。
            if (boat.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                boat.hurtServer(serverLevel, boat.damageSources().generic(), 100.0F);
            }
            return;
        }
        if (!boat.level().noCollision(boat, boat.getBoundingBox())) {
            // 已与方块重叠（如被挤入边缘）：只向上解除重叠，不向下穿入方块。
            boat.setPos(boat.getX(), boat.getY() + 0.1D, boat.getZ());
        } else {
            // 只用带碰撞检测的 move 下沉，不用 setPos 穿透方块。
            boat.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0.0D, -0.1D, 0.0D));
        }
        boat.setOnGround(false);

        // 连人带船一起拉到水下
        for (net.minecraft.world.entity.Entity passenger : boat.getPassengers()) {
            Vec3 passengerMovement = passenger.getDeltaMovement();
            passenger.setDeltaMovement(passengerMovement.x, -0.1D, passengerMovement.z);
            boat.positionRider(passenger);
        }
    }

    /** 玩家驾驶船到达弱水上方，或船已进入弱水，都视为弱水船。 */
    public static boolean isWeakWaterBoat(net.minecraft.world.entity.vehicle.boat.AbstractBoat boat) {
        if (isInWeakWater(boat)) {
            return true;
        }
        net.minecraft.world.level.Level level = boat.level();
        net.minecraft.world.phys.AABB box = boat.getBoundingBox();
        int minX = net.minecraft.util.Mth.floor(box.minX);
        int maxX = net.minecraft.util.Mth.ceil(box.maxX);
        int minY = net.minecraft.util.Mth.floor(box.minY) - 1;
        int maxY = net.minecraft.util.Mth.ceil(box.maxY);
        int minZ = net.minecraft.util.Mth.floor(box.minZ);
        int maxZ = net.minecraft.util.Mth.ceil(box.maxZ);
        for (int x = minX; x < maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z < maxZ; z++) {
                    if (isWeakWater(level.getFluidState(new net.minecraft.core.BlockPos(x, y, z)))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static boolean isInWeakWater(net.minecraft.world.entity.Entity entity) {
        return entity.isInFluidType(WEAK_WATER_TYPE.get());
    }

    /** 弱水中的船不会因 `outOfControlTicks` 被销毁；改为下沉并保留。 */
    @SubscribeEvent
    public void onWeakWaterBoatPreTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.vehicle.boat.AbstractBoat boat)
                || !isWeakWaterBoat(boat)) {
            return;
        }
        // 客户端同样取消原版 tick 并下沉：有人驾驶时船位置由客户端上报，服务端只在客户端也下沉时才能保持下沉。
        // 同时取消原版 tick，避免 underwater outOfControlTicks >= 60 后 discard。
        event.setCanceled(true);
        sinkWeakWaterBoats(boat);
    }

    /** 弱水不与水/熔岩反应；不会破坏任何方块（雪、草、细雪、岩浆、水等）。 */
    @SubscribeEvent
    public void onWeakWaterFluidPlace(net.neoforged.neoforge.event.level.BlockEvent.FluidPlaceBlockEvent event) {
        net.minecraft.world.level.material.FluidState liquid = event.getLevel()
                .getBlockState(event.getLiquidPos()).getFluidState();
        if (!isWeakWater(liquid)) {
            return;
        }
        net.minecraft.world.level.block.state.BlockState target = event.getOriginalState();
        // 目标不是空气就取消：弱水不能破坏/替换/冲走任何方块，也不能改变水/熔岩。
        if (!target.isAir()) {
            event.setCanceled(true);
            return;
        }
        // 不与水/熔岩反应；不会产生水/熔岩反应结果。
        if (event.getNewState().getFluidState().getType() == net.minecraft.world.level.material.Fluids.WATER
                || event.getNewState().getFluidState().getType() == net.minecraft.world.level.material.Fluids.FLOWING_WATER
                || event.getNewState().getFluidState().getType() == net.minecraft.world.level.material.Fluids.LAVA
                || event.getNewState().getFluidState().getType() == net.minecraft.world.level.material.Fluids.FLOWING_LAVA) {
            event.setCanceled(true);
        }
    }

    public static boolean isWeakWater(net.minecraft.world.level.material.FluidState fluidState) {
        return fluidState.getType() == WEAK_WATER.get()
                || fluidState.getType() == FLOWING_WEAK_WATER.get();
    }

    @SubscribeEvent
    public void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof Mob mob) {
            FrozenMobs.release(mob);
        }
    }

    @SubscribeEvent
    public void onEnderTeleport(net.neoforged.neoforge.event.entity.EntityTeleportEvent.EnderEntity event) {
        if (FrozenMobs.isFrozen(event.getEntityLiving())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onServerStopping(net.neoforged.neoforge.event.server.ServerStoppingEvent event) {
        CalamityTide.onServerStopping();
        FrozenMobs.releaseAll();
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public void onCalamityTideDeath(LivingDeathEvent event) {
        CalamityTide.onLivingDeath(event);
    }

    @SubscribeEvent
    public void onItemPickup(ItemEntityPickupEvent.Pre event) {
        CalamityTide.onPickup(event);
    }

    @SubscribeEvent
    public void onVillagerTrade(TradeWithVillagerEvent event) {
        CalamityTide.onTrade(event);
    }

    @SubscribeEvent
    public void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            CalamityTide.onLevelTick(level);
            YoumingWeapons.onLevelTick(level);
        }
    }

    @SubscribeEvent
    public void onDamagePre(LivingDamageEvent.Pre event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        DamageSource source = event.getSource();
        float damage = event.getNewDamage();
        // 爆裂核心：只对爆炸类型伤害生效，且在额外伤害（APPLYING_EXTRA）提前返回之前统一结算，
        // 使普通爆炸与冲击扩散/陨爆/爆裂反震等额外爆裂伤害都只按同一规则增伤/减伤一次；
        // 对 Boss 的增伤不会突破 BossConfig.DAMAGE_CAP 上限。
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) {
            if (source.getEntity() instanceof ServerPlayer attacker) {
                damage = ExplosionEquipment.modifyOutgoingExplosionDamage(attacker, event.getEntity(), source, damage);
            }
            if (event.getEntity() instanceof ServerPlayer wearer) {
                damage = ExplosionEquipment.reduceIncomingExplosionDamage(wearer, source, damage);
            }
            event.setNewDamage(damage);
        }
        if (APPLYING_EXTRA.get()) {
            return;
        }
        damage = CalamityWither.modifyDamage(event);

        if (source.getEntity() instanceof Player player && source.getDirectEntity() == player) {
            if (isEquipped(player, OUROBOROS_SEAL.get())) {
                float missing = Math.max(0.0F, player.getMaxHealth() - player.getHealth());
                damage *= 1.0F + missing * (float) BossConfig.OUROBOROS_MISSING_HEALTH_BONUS;
            }
        }

        if (source.getEntity() instanceof Player player
                && isEquipped(player, EYE_OF_DEATH.get())
                && FrozenMobs.isFrozen(event.getEntity())) {
            damage *= BossConfig.EYE_FROZEN_DAMAGE_MULTIPLIER;
        }

        if (source.getEntity() instanceof Player player
                && WhiteRoseItem.isUndead(event.getEntity())) {
            if (event.getEntity().hasEffect(HOLY)) {
                damage *= (float) Math.max(0.0D, BossConfig.HOLY_UNDEAD_DAMAGE_MULTIPLIER);
            }
            ItemStack white = WhiteRoseItem.findWorn(player);
            if (!white.isEmpty()) {
                damage *= WhiteRoseItem.undeadDamageMultiplier(white);
            }
        }

        if (source.getEntity() instanceof ServerPlayer player && source.getDirectEntity() == player) {
            damage = FlowerWeapons.modifyAttackDamage(player, event.getEntity(), damage);
        }

        if (source.getEntity() instanceof ServerPlayer player) {
            long youmingNow = player.level().getGameTime();
            if (source.getDirectEntity() == player) {
                damage = YoumingWeapons.modifyAttackDamage(player, event.getEntity(), damage);
            }
            // 幽冥降临：范围内玩家造成伤害 +15%（同类效果不叠加）
            damage = YoumingSkills.modifyOutgoingDamage(player, damage, youmingNow);
        }

        event.setNewDamage(damage);
        // 幽冥盔甲：玩家作为受害者的减伤、幽冥壁垒吸收与「生死轮转」触发
        YoumingArmor.onPreDamage(event);
    }

    /** 触之效果可触发的攻击来源：近战，或玩家发射的投掷物。 */
    public static boolean canApplyTouch(DamageSource source, ServerPlayer player) {
        net.minecraft.world.entity.Entity direct = source.getDirectEntity();
        boolean melee = direct == null || direct == player;
        boolean playerProjectile = direct instanceof Projectile projectile && projectile.getOwner() == player;
        return melee || playerProjectile;
    }

    public static boolean isApplyingExtra() {
        return APPLYING_EXTRA.get();
    }

    /** 以「额外伤害」上下文执行，避免递归触发触之效果、厄难水晶与精英追加伤害。 */
    public static void runAsExtra(Runnable action) {
        boolean previous = APPLYING_EXTRA.get();
        APPLYING_EXTRA.set(true);
        try {
            action.run();
        } finally {
            APPLYING_EXTRA.set(previous);
        }
    }

    /**
     * 获得一层指定伤害类型的「之触」：已有该效果时等级 +1（最高 10 级），并刷新持续时间。
     * 用于幽冥之主每次更换护盾时给予召唤者对应伤害类型的之触。
     */
    public static void grantTouchLayer(ServerPlayer player, ResourceKey<DamageType> type, int durationTicks) {
        for (DeferredHolder<MobEffect, TouchEffect> holder : TOUCH_EFFECTS) {
            if (!holder.get().damageType().equals(type)) {
                continue;
            }
            MobEffectInstance current = player.getEffect(holder);
            int amplifier = current == null
                    ? 0
                    : Math.min(current.getAmplifier() + 1, TouchEffect.MAX_AMPLIFIER);
            player.removeEffect(holder);
            player.addEffect(new MobEffectInstance(holder, durationTicks, amplifier, false, true, true));
            return;
        }
    }

    /** 触之效果：每种各额外造成 2 点对应类型伤害，然后消耗 1 级。 */
    public static void applyTouchEffects(ServerLevel level, ServerPlayer player, LivingEntity target) {
        List<MobEffectInstance> touches = new ArrayList<>();
        for (MobEffectInstance instance : player.getActiveEffects()) {
            if (instance.getEffect().value() instanceof TouchEffect) {
                touches.add(instance);
            }
        }
        for (MobEffectInstance instance : touches) {
            TouchEffect touch = (TouchEffect) instance.getEffect().value();
            DamageSource extraSource = source(level, touch.damageType(), player);
            APPLYING_EXTRA.set(true);
            try {
                target.invulnerableTime = 0;
                target.hurtServer(level, extraSource, 2.0F);
            } finally {
                APPLYING_EXTRA.set(false);
            }
            TouchEffect.consume(player, instance.getEffect(), instance);
        }
    }

    @SubscribeEvent
    public void onDamagePost(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide() || APPLYING_EXTRA.get()) {
            return;
        }
        DamageSource source = event.getSource();
        CalamityWither.onDamagePost(event);
        // 幽冥盔甲：玩家作为受害者受到实际生命伤害后积累幽冥值与壁垒能量
        YoumingArmor.onPostDamage(event);
        // 爆裂核心：佩戴者受到有效近战攻击时的「爆裂反震」
        ExplosionCombat.onPlayerDamaged(event);
        if (!(source.getEntity() instanceof ServerPlayer player)
                || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!canApplyTouch(source, player)) {
            return;
        }

        applyTouchEffects(level, player, target);
        if (isEquipped(player, CALAMITY_CRYSTAL.get())) {
            CalamityData data = player.getData(CALAMITY);
            Item crystal = crystalItem(data.crystalId);
            float baseDamage = Math.max(event.getOriginalDamage(), event.getHealthDamage());
            LOGGER.debug("Calamity check: crystal={} count={} base={} original={} health={}",
                    data.crystalId, data.count, baseDamage,
                    event.getOriginalDamage(), event.getHealthDamage());
            if (crystal != null && data.count > 0 && baseDamage > 0.0F) {
                DamageSource extraSource = calamitySource(level, player, crystal);
                if (!target.isInvulnerableTo(level, extraSource)) {
                    float extra = baseDamage * 0.5F;
                    float healthBefore = target.getHealth();
                    boolean applied;
                    APPLYING_EXTRA.set(true);
                    try {
                        target.invulnerableTime = 0;
                        applied = target.hurtServer(level, extraSource, extra);
                    } finally {
                        APPLYING_EXTRA.set(false);
                    }
                    float healthAfter = target.getHealth();
                    LOGGER.debug("Calamity extra applied={} crystal={} extra={} health {}->{}",
                            applied, data.crystalId, extra, healthBefore, healthAfter);
                    if (applied) {
                        spawnCrystalBurst(level, target, crystal);
                        player.sendOverlayMessage(Component.translatable(
                                "message.beingtowarddeath.calamity_extra",
                                Component.translatable(crystal.getDescriptionId()),
                                String.format(Locale.ROOT, "%.1f", extra)));
                        data.count--;
                        if (data.count <= 0) {
                            data.crystalId = "";
                        }
                        player.syncData(CALAMITY);
                    }
                } else {
                    LOGGER.debug("Calamity extra skipped: target invulnerable to {}", data.crystalId);
                }
            }
        }

        if (isEquipped(player, EYE_OF_DEATH.get()) && FrozenMobs.isFrozen(target)) {
            float splash = event.getOriginalDamage() * BossConfig.EYE_SPLASH_DAMAGE_RATIO;
            if (splash > 0.0F) {
                double splashRadius = BossConfig.EYE_SPLASH_RADIUS;
                AABB area = target.getBoundingBox().inflate(splashRadius, 1.0D, splashRadius);
                DamageSource splashSource = source(level, DamageTypes.INDIRECT_MAGIC, player);
                for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, area,
                        other -> other != target && other != player && other.isAlive())) {
                    APPLYING_EXTRA.set(true);
                    try {
                        other.hurtServer(level, splashSource, splash);
                    } finally {
                        APPLYING_EXTRA.set(false);
                    }
                }
            }
        }

        float healthDamage = event.getHealthDamage();
        if (healthDamage <= 0.0F) {
            return;
        }
        long youmingNow = level.getGameTime();
        ExplosionCombat.onAttackLanded(player, target, source, healthDamage, level, youmingNow);
        YoumingWeapons.onAttackLanded(player, target, source, healthDamage, level, youmingNow);
        YoumingSkills.onPlayerAttackLanded(player, target, healthDamage, level, youmingNow);
        if (source.getDirectEntity() == player) {
            FlowerWeapons.onAttackLanded(player, target, healthDamage);
        }
        ItemStack red = RedRoseItem.findWorn(player);
        if (!red.isEmpty()) {
            RedRoseItem.afterDamageDealt(player, red, healthDamage);
        }
        ItemStack white = WhiteRoseItem.findWorn(player);
        if (!white.isEmpty()
                && WhiteRoseItem.getLevel(white) >= 5
                && source.getDirectEntity() == player) {
            WhiteRoseItem.splashUndead(player, target, healthDamage);
        }
        FlowerAbilities.onDamageDealt(player, target, healthDamage);
    }

    @SubscribeEvent
    public void onEliteIncomingDamage(LivingIncomingDamageEvent event) {
        EliteMonster.onIncomingDamage(event);
    }

    @SubscribeEvent
    public void onEliteDamagePost(LivingDamageEvent.Post event) {
        EliteMonster.onDamagePost(event);
    }

    @SubscribeEvent
    public void onEliteExplosion(ExplosionEvent.Detonate event) {
        EliteMonster.onExplosion(event);
    }

    @SubscribeEvent
    public void onFrozenAttack(LivingIncomingDamageEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide()) {
            return;
        }
        DamageSource source = event.getSource();
        if (source.getDirectEntity() instanceof Mob direct && FrozenMobs.isFrozen(direct)) {
            event.setCanceled(true);
            return;
        }
        if (source.getEntity() instanceof Mob attacker && FrozenMobs.isFrozen(attacker)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onIncomingDamageOuroboros(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        long now = player.level().getGameTime();
        DeathStats stats = player.getData(DEATH_STATS);
        if (stats.ouroborosInvulnerableUntil > now) {
            event.setCanceled(true);
            return;
        }
        if (!isEquipped(player, OUROBOROS_SEAL.get())
                || player.getHealth() <= 0.0F
                || event.getAmount() < player.getHealth()
                || stats.ouroborosCooldownUntil > now) {
            return;
        }
        event.setCanceled(true);
        player.setHealth(BossConfig.OUROBOROS_SURVIVE_HEALTH);
        player.clearFire();
        player.invulnerableTime = BossConfig.OUROBOROS_INVULNERABLE_TICKS;
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,
                BossConfig.OUROBOROS_RESISTANCE_TICKS, BossConfig.OUROBOROS_RESISTANCE_AMPLIFIER,
                false, false, false));
        stats.ouroborosCooldownUntil = now + BossConfig.OUROBOROS_COOLDOWN_TICKS;
        stats.ouroborosInvulnerableUntil = now + BossConfig.OUROBOROS_INVULNERABLE_TICKS;
        player.syncData(DEATH_STATS);
    }

    /** 末影龙死亡且击杀者穿戴逆殁之环时，必定掉落龙心；掉落物悬浮在龙巢上方且发光。 */
    private void tryDropDragonHeart(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof EnderDragon)) {
            return;
        }
        DamageSource source = event.getSource();
        Player killer = source.getEntity() instanceof Player player ? player : null;
        if (killer == null && entity.getKillCredit() instanceof Player credit) {
            // 床炸等间接击杀没有来源实体，回退到击杀归属（最近一次对龙造成伤害的玩家）。
            killer = credit;
        }
        if (killer == null || !isRingEquipped(killer)) {
            return;
        }
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        double x = entity.getX();
        double z = entity.getZ();
        double y = entity.getY() + 2.0D;
        ItemEntity itemEntity = new ItemEntity(level, x, y, z, new ItemStack(DRAGON_HEART.get()));
        itemEntity.setNoGravity(true);
        itemEntity.setDeltaMovement(0.0D, 0.0D, 0.0D);
        itemEntity.setUnlimitedLifetime();
        itemEntity.setGlowingTag(true);
        level.addFreshEntity(itemEntity);
    }

    private void tryDropEssence(net.minecraft.world.entity.LivingEntity entity, DamageSource source) {
        if (!(source.getEntity() instanceof Player killer)
                || !killer.getOffhandItem().is(Items.GLASS_BOTTLE)
                || !entity.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD)
                || entity.getRandom().nextFloat() >= 0.2F) {
            return;
        }
        killer.getOffhandItem().shrink(1);
        entity.level().addFreshEntity(new ItemEntity(
                entity.level(), entity.getX(), entity.getY() + 0.5D, entity.getZ(),
                new ItemStack(UNDEAD_ESSENCE.get())));
    }

    @SubscribeEvent
    public void onRegisterBrewing(RegisterBrewingRecipesEvent event) {
        PotionBrewing.Builder builder = event.getBuilder();
        builder.addRecipe(Ingredient.of(UNDEAD_ESSENCE.get()), Ingredient.of(LIFE_FRAGMENT.get()),
                net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION, VIGOR_POTION));
        builder.addMix(VIGOR_POTION, Items.REDSTONE, LONG_VIGOR_POTION);
        addTouchBrewing(builder, EXPLOSION_CRYSTAL, BLAST_TOUCH_POTION, LONG_BLAST_TOUCH_POTION);
        addTouchBrewing(builder, TIDE_CRYSTAL, TIDE_TOUCH_POTION, LONG_TIDE_TOUCH_POTION);
        addTouchBrewing(builder, PIERCING_CRYSTAL, PIERCE_TOUCH_POTION, LONG_PIERCE_TOUCH_POTION);
        addTouchBrewing(builder, WITHER_CRYSTAL, WITHER_TOUCH_POTION, LONG_WITHER_TOUCH_POTION);
        addTouchBrewing(builder, FLAME_CRYSTAL, FLAME_TOUCH_POTION, LONG_FLAME_TOUCH_POTION);
        addTouchBrewing(builder, THUNDER_CRYSTAL, THUNDER_TOUCH_POTION, LONG_THUNDER_TOUCH_POTION);
        addTouchBrewing(builder, MAGIC_CRYSTAL, MAGIC_TOUCH_POTION, LONG_MAGIC_TOUCH_POTION);
        addTouchBrewing(builder, FROST_CRYSTAL, FROST_TOUCH_POTION, LONG_FROST_TOUCH_POTION);
        addTouchBrewing(builder, VOID_CRYSTAL, VOID_TOUCH_POTION, LONG_VOID_TOUCH_POTION);
        addTouchBrewing(builder, GRAVITY_CRYSTAL, GRAVITY_TOUCH_POTION, LONG_GRAVITY_TOUCH_POTION);
        addTouchBrewing(builder, HUNGER_CRYSTAL, FAMINE_TOUCH_POTION, LONG_FAMINE_TOUCH_POTION);
    }

    /** 亡灵精华为底，对应结晶为材料，酿出 45 秒的触之药水；再加红石得到 90 秒延时版本。 */
    private static void addTouchBrewing(PotionBrewing.Builder builder,
                                        DeferredItem<Item> crystal,
                                        DeferredHolder<Potion, Potion> potion,
                                        DeferredHolder<Potion, Potion> longPotion) {
        builder.addRecipe(Ingredient.of(UNDEAD_ESSENCE.get()), Ingredient.of(crystal.get()),
                net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION, potion));
        builder.addMix(potion, Items.REDSTONE, longPotion);
    }

    @SubscribeEvent
    public void onVoidFeatherSave(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !event.getSource().getMsgId().equals("outOfWorld")) {
            return;
        }
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.findFirstCurio(VOID_FEATHER.get()))
                .ifPresent(result -> {
                    result.stack().shrink(1);
                    event.setCanceled(true);
                    player.fallDistance = 0.0F;
                    ServerLevel level = player.level();
                    int surface = level.getHeight(
                            net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                            player.getBlockX(), player.getBlockZ());
                    if (surface > level.getMinY()) {
                        player.teleportTo(level, player.getX(), surface + 1.0D, player.getZ(),
                                Set.of(), player.getYRot(), player.getXRot(), false);
                    } else {
                        teleportToRespawn(player);
                    }
                    player.setDeltaMovement(Vec3.ZERO);
                    player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 400, 0));
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0));
                });
    }

    private void tryDropCrystal(net.minecraft.world.entity.LivingEntity entity, DamageSource source) {
        if (!entity.hasEffect(VIGOR)) {
            return;
        }

        DeferredItem<Item> item = null;
        boolean noFluidPush = false;
        boolean voidCrystal = false;
        String id = source.getMsgId();
        float chance = 0.5F;

        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            item = EXPLOSION_CRYSTAL;
        } else if (source.is(DamageTypeTags.IS_LIGHTNING)) {
            item = THUNDER_CRYSTAL;
            chance = 1.0F;
        } else if (id.contains("magic") || id.equals("indirectMagic")) {
            item = MAGIC_CRYSTAL;
            chance = 0.75F;
        } else if (source.is(DamageTypeTags.IS_FREEZING)) {
            item = FROST_CRYSTAL;
        } else if (id.equals("outOfWorld") || id.equals("out_of_world")
                || id.equals("fellOutOfWorld")) {
            item = VOID_CRYSTAL;
            chance = 1.0F;
            voidCrystal = true;
        } else if (source.is(DamageTypeTags.IS_DROWNING)
                || id.equals("dry_out")
                || (entity instanceof WaterAnimal && id.contains("out"))) {
            item = TIDE_CRYSTAL;
            noFluidPush = true;
        } else if (source.getDirectEntity() instanceof AbstractArrow
                || source.getDirectEntity() instanceof ThrownTrident
                || id.contains("stalactite")
                || id.contains("dripstone")) {
            item = PIERCING_CRYSTAL;
        } else if (id.equals("wither")) {
            item = WITHER_CRYSTAL;
        } else if (source.is(DamageTypeTags.IS_FIRE)
                || id.equals("lava")
                || id.equals("hotFloor")) {
            item = FLAME_CRYSTAL;
        } else if (source.is(DamageTypeTags.IS_FALL)) {
            item = GRAVITY_CRYSTAL;
        } else if (id.equals("starve") || id.equals("starvation")) {
            item = HUNGER_CRYSTAL;
            chance = 1.0F;
        }

        if (item != null && entity.getRandom().nextFloat() < chance) {
            double y = voidCrystal ? entity.level().getMinY() - 1.0D : entity.getY() + 0.2D;
            entity.level().addFreshEntity(new CrystalItemEntity(
                    entity.level(), entity.getX(), y, entity.getZ(),
                    item.get().getDefaultInstance(), noFluidPush, voidCrystal));
        }
    }

    @SubscribeEvent
    public void onTotemTriggered(LivingUseTotemEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            if (isRingEquipped(player)) {
                DeathStats stats = player.getData(DEATH_STATS);
                stats.wearTicks /= 2L;
                player.syncData(DEATH_STATS);
            }
            // 不死图腾抵消死亡时必定掉落 1 个生命碎片。
            spawnLifeFragment(player, 2.5D);
            if (player.hasEffect(VIGOR)) {
                for (int i = 0; i < 5; i++) {
                    spawnLifeFragment(player, 2.5D);
                }
            }
            // 首次触发不死图腾赠送引导书（只生效一次）。
            if (player instanceof ServerPlayer serverPlayer) {
                grantGuideBook(serverPlayer);
            }
        }
    }

    /** 首次死亡重生或首次触发不死图腾时给予引导书；两种途径共享同一个只生效一次的标记。 */
    private static void grantGuideBook(ServerPlayer player) {
        if (player.getData(GUIDE_BOOK_GRANTED)) {
            return;
        }
        player.setData(GUIDE_BOOK_GRANTED, true);
        ItemStack book = new ItemStack(GUIDE_BOOK.get());
        if (!player.addItem(book)) {
            player.drop(book, false);
        }
    }

    public static void tickRing(Player player) {
        DeathStats stats = player.getData(DEATH_STATS);
        stats.wearTicks++;
        if (stats.wearTicks % 20L == 0L) {
            player.syncData(DEATH_STATS);
        }

        int interval = Math.max(1, BossConfig.DEATH_RING_PENALTY_INTERVAL_TICKS);
        if (stats.wearTicks % interval == 0L) {
            // 惩罚效果持续时间不短于判定间隔，达到阈值后保持连续。
            int duration = Math.max(interval, BossConfig.DEATH_RING_PENALTY_DURATION_TICKS);
            // 5 分钟锁定由 DeathRingItem.canUnequip 处理；以下为累计佩戴惩罚。
            if (stats.wearTicks >= BossConfig.DEATH_RING_WEAKNESS_WEAR_TICKS) {
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, 0));
            }
            if (stats.wearTicks >= BossConfig.DEATH_RING_SLOWNESS_WEAR_TICKS) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, duration, 1));
            }
            if (stats.wearTicks >= BossConfig.DEATH_RING_MINING_FATIGUE_WEAR_TICKS) {
                player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, duration, 2));
            }
            if (stats.wearTicks >= BossConfig.DEATH_RING_WITHER_WEAR_TICKS) {
                player.addEffect(new MobEffectInstance(MobEffects.WITHER, duration, 2));
            }
            player.syncData(DEATH_STATS);
        }
    }

    public static net.minecraft.world.effect.MobEffectInstance vigorEffect() {
        return new net.minecraft.world.effect.MobEffectInstance(VIGOR, 12_000, 0);
    }

    @SubscribeEvent
    public void onVigorEffectRemoved(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Remove event) {
        MobEffect removed = event.getEffect().value();
        if (removed == VIGOR.get()) {
            VigorEffect.clearGlow(event.getEntity());
        } else if (removed == HOLY.get()) {
            HolyEffect.clearGlow(event.getEntity());
        } else if (removed == BLOOD_MARK.get()) {
            BloodMarkEffect.onExpired(event.getEntity());
        }
    }

    @SubscribeEvent
    public void onVigorEffectExpired(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Expired event) {
        if (event.getEffectInstance() == null) {
            return;
        }
        MobEffect expired = event.getEffectInstance().getEffect().value();
        if (expired == VIGOR.get()) {
            VigorEffect.clearGlow(event.getEntity());
        } else if (expired == HOLY.get()) {
            HolyEffect.clearGlow(event.getEntity());
        } else if (expired == BLOOD_MARK.get()) {
            BloodMarkEffect.onExpired(event.getEntity());
        }
    }

    @SubscribeEvent
    public void onIncomingDamage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (CalamityWither.shouldCancelIncoming(event)) {
            event.setCanceled(true);
            return;
        }

        DamageSource source = event.getSource();
        if (event.getEntity() instanceof ServerPlayer player) {
            DeathStats stats = player.getData(DEATH_STATS);
            if (stats.ouroborosInvulnerableUntil > player.level().getGameTime()) {
                event.setCanceled(true);
                return;
            }
        }
        if (event.getEntity() instanceof Player player && isRingPositiveEffectsEnabled(player)) {
            DeathStats stats = player.getData(DEATH_STATS);
            double perDeath = BossConfig.DEATH_RING_REDUCTION_PER_DEATH;
            double cap = BossConfig.DEATH_RING_REDUCTION_CAP;
            double reduction = capped(stats.totalDeaths * perDeath, cap);
            reduction += capped(stats.typeDeaths.getOrDefault(source.getMsgId(), 0) * perDeath, cap);
            if (source.getEntity() instanceof Mob mob) {
                reduction += capped(stats.mobDeaths.getOrDefault(mobKey(mob), 0) * perDeath, cap);
            }
            event.setAmount((float) (event.getAmount() * Math.max(0.0D, 1.0D - reduction)));
        }
        // 圣洁友方（非亡灵）获得伤害减免。
        if (event.getEntity().hasEffect(HOLY) && !WhiteRoseItem.isUndead(event.getEntity())) {
            event.setAmount((float) (event.getAmount()
                    * Math.max(0.0D, 1.0D - BossConfig.HOLY_DAMAGE_REDUCTION)));
        }
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            float amount = event.getAmount();
            ItemStack white = WhiteRoseItem.findWorn(player);
            if (!white.isEmpty() && WhiteRoseItem.isUndead(source.getEntity())) {
                amount *= Math.max(0.0F, 1.0F - WhiteRoseItem.undeadDamageReduction(white));
            }
            ItemStack red = RedRoseItem.findWorn(player);
            if (!red.isEmpty() && RedRoseItem.effectiveBlood(red) > RedRoseItem.DAMAGE_REDUCTION_THRESHOLD) {
                amount *= (float) Math.max(0.0D, 1.0D - BossConfig.RED_ROSE_DAMAGE_REDUCTION);
            }
            event.setAmount(amount);
        }
    }

    @SubscribeEvent
    public void onLivingKnockBack(LivingKnockBackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) {
            return;
        }
        ItemStack red = RedRoseItem.findWorn(player);
        if (!red.isEmpty() && RedRoseItem.effectiveBlood(red) > RedRoseItem.KNOCKBACK_IMMUNE_THRESHOLD) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (YoumingArmor.isArmorPiece(stack)) {
            addYoumingArmorTooltip(event);
            return;
        }
        if (YoumingWeapons.isWeapon(stack)) {
            addYoumingWeaponTooltip(event);
            return;
        }
        if (ExplosionEquipment.isHammer(stack)) {
            addExplosionHammerTooltip(event);
            return;
        }
        if (ExplosionEquipment.isCore(stack)) {
            addExplosionCoreTooltip(event);
            return;
        }
        if (stack.is(PURE_SWORD.get())) {
            addPureSwordTooltip(event);
            return;
        }
        if (stack.is(BLOOD_SCYTHE.get())) {
            addBloodScytheTooltip(event);
            return;
        }
        if (stack.is(PURE_FLOWER.get())) {
            int start = event.getToolTip().size();
            int types = WhiteRoseItem.getKilledTypes(stack).size();
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.pure_flower.base").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.pure_flower.legacy",
                    WhiteRoseItem.getPurification(stack), types)
                    .withStyle(ChatFormatting.GREEN));
            addLevelLine(event, WhiteRoseItem.MAX_LEVEL, 1, Component.translatable(
                    "tooltip.beingtowarddeath.white_rose.level1",
                    percentValue(BossConfig.WHITE_ROSE_LEVEL1_DAMAGE_BONUS)));
            addLevelLine(event, WhiteRoseItem.MAX_LEVEL, 2, Component.translatable(
                    "tooltip.beingtowarddeath.white_rose.level2",
                    percentValue(BossConfig.WHITE_ROSE_LEVEL2_DAMAGE_REDUCTION)));
            addLevelLine(event, WhiteRoseItem.MAX_LEVEL, 3, Component.translatable(
                    "tooltip.beingtowarddeath.white_rose.level3",
                    formatNumber(BossConfig.WHITE_ROSE_LEVEL3_HEAL)));
            addLevelLine(event, WhiteRoseItem.MAX_LEVEL, 4, Component.translatable(
                    "tooltip.beingtowarddeath.white_rose.level4",
                    formatNumber(BossConfig.WHITE_ROSE_LEVEL4_RADIUS)));
            addLevelLine(event, WhiteRoseItem.MAX_LEVEL, 5, Component.translatable(
                    "tooltip.beingtowarddeath.white_rose.level5"));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.pure_flower.skill").withStyle(ChatFormatting.GOLD));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.pure_flower.skill_radius",
                    formatNumber(BossConfig.HOLY_RADIUS),
                    formatNumber(BossConfig.HOLY_DURATION_TICKS / 20.0D))
                    .withStyle(ChatFormatting.AQUA));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.pure_flower.skill_undead",
                    formatNumber(BossConfig.HOLY_UNDEAD_DAMAGE_MULTIPLIER))
                    .withStyle(ChatFormatting.WHITE));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.pure_flower.skill_ally",
                    formatNumber(BossConfig.HOLY_DAMAGE_REDUCTION * 100.0D) + "%")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.pure_flower.skill_end",
                    formatNumber(BossConfig.HOLY_END_DAMAGE_MULTIPLIER * 100.0D) + "%")
                    .withStyle(ChatFormatting.YELLOW));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.pure_flower.cooldown",
                    formatNumber(BossConfig.HOLY_COOLDOWN_TICKS / 20.0D))
                    .withStyle(ChatFormatting.DARK_GRAY));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.pure_flower.awakened").withStyle(ChatFormatting.WHITE));
            addTwinFlowerTooltip(event);
            collapseTooltip(event, start, 2);
            return;
        }
        if (stack.is(BLOOD_FLOWER.get())) {
            int start = event.getToolTip().size();
            double blood = RedRoseItem.getBlood(stack);
            double effective = RedRoseItem.effectiveBlood(stack);
            int maxBlood = RedRoseItem.getMaxBlood(stack);
            int kills = RedRoseItem.getKills(stack);
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.blood_flower.base").withStyle(ChatFormatting.GRAY));
            ChatFormatting bloodColor = effective > RedRoseItem.DAMAGE_REDUCTION_THRESHOLD
                    ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GREEN;
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.blood",
                    String.format(Locale.ROOT, "%.1f", blood), maxBlood)
                    .withStyle(bloodColor));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.kills_max", kills, maxBlood)
                    .withStyle(ChatFormatting.GOLD));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.lifesteal",
                    percentValue(BossConfig.RED_ROSE_LIFESTEAL_RATIO))
                    .withStyle(ChatFormatting.AQUA));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.overflow",
                    formatNumber(BossConfig.RED_ROSE_OVERFLOW_DAMAGE_DIVISOR))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            addBloodLine(event, effective, RedRoseItem.KILL_HEAL_THRESHOLD, Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.t100",
                    formatNumber(BossConfig.RED_ROSE_KILL_HEAL)));
            addBloodLine(event, effective, RedRoseItem.ATTACK_BONUS_THRESHOLD, Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.t200",
                    percentValue(BossConfig.RED_ROSE_ATTACK_BONUS)));
            addBloodLine(event, effective, RedRoseItem.ATTACK_SPEED_THRESHOLD, Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.t400",
                    percentValue(BossConfig.RED_ROSE_ATTACK_SPEED_BONUS)));
            addBloodLine(event, effective, RedRoseItem.KNOCKBACK_IMMUNE_THRESHOLD, Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.t600"));
            addBloodLine(event, effective, RedRoseItem.DAMAGE_REDUCTION_THRESHOLD, Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.t800",
                    percentValue(BossConfig.RED_ROSE_DAMAGE_REDUCTION)));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.blood_flower.regen",
                    formatNumber(BossConfig.BLOOD_FLOWER_REGEN_INTERVAL_TICKS / 20.0D),
                    formatNumber(BossConfig.BLOOD_FLOWER_REGEN_AMOUNT))
                    .withStyle(ChatFormatting.GREEN));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.blood_flower.skill").withStyle(ChatFormatting.GOLD));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.blood_flower.skill_feast",
                    formatNumber(BossConfig.BLOOD_FLOWER_FEAST_DURATION_TICKS / 20.0D),
                    formatNumber(BossConfig.BLOOD_FLOWER_FEAST_ATTACK_BONUS * 100.0D) + "%",
                    formatNumber(BossConfig.BLOOD_FLOWER_FEAST_ATTACK_SPEED_BONUS * 100.0D) + "%",
                    formatNumber(BossConfig.BLOOD_FLOWER_FEAST_LIFESTEAL_MULTIPLIER))
                    .withStyle(ChatFormatting.RED));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.blood_flower.skill_mark",
                    formatNumber(BossConfig.BLOOD_MARK_DURATION_TICKS / 20.0D),
                    formatNumber(BossConfig.BLOOD_MARK_DEATH_DAMAGE_RATIO * 100.0D) + "%")
                    .withStyle(ChatFormatting.DARK_RED));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.blood_flower.skill_kill",
                    formatNumber(BossConfig.BLOOD_FLOWER_FEAST_KILL_HEAL_RATIO * 100.0D) + "%",
                    formatNumber(BossConfig.BLOOD_FLOWER_FEAST_KILL_EXTENSION_TICKS / 20.0D),
                    formatNumber(BossConfig.BLOOD_FLOWER_FEAST_MAX_EXTENSION_TICKS / 20.0D))
                    .withStyle(ChatFormatting.DARK_RED));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.blood_flower.skill_end",
                    formatNumber(BossConfig.BLOOD_FLOWER_FEAST_DETONATION_ATTACK_RATIO * 100.0D) + "%",
                    formatNumber(BossConfig.BLOOD_FLOWER_FEAST_KILL_DAMAGE_BONUS * 100.0D) + "%",
                    formatNumber(BossConfig.BLOOD_FLOWER_FEAST_MAX_KILL_DAMAGE_BONUS * 100.0D) + "%")
                    .withStyle(ChatFormatting.YELLOW));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.blood_flower.cooldown",
                    formatNumber(BossConfig.BLOOD_FLOWER_FEAST_COOLDOWN_TICKS / 20.0D))
                    .withStyle(ChatFormatting.DARK_GRAY));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.blood_flower.awakened").withStyle(ChatFormatting.RED));
            addTwinFlowerTooltip(event);
            collapseTooltip(event, start, 2);
            return;
        }
        if (stack.is(WHITE_ROSE.get())) {
            int start = event.getToolTip().size();
            int types = WhiteRoseItem.getKilledTypes(stack).size();
            int purify = WhiteRoseItem.getPurification(stack);
            int level = WhiteRoseItem.getLevel(purify);
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.white_rose.base").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.white_rose.types",
                    types, percentValue(types * BossConfig.WHITE_ROSE_DAMAGE_PER_TYPE))
                    .withStyle(ChatFormatting.GREEN));
            if (level >= WhiteRoseItem.MAX_LEVEL) {
                event.getToolTip().add(Component.translatable(
                        "tooltip.beingtowarddeath.white_rose.maxed", purify)
                        .withStyle(ChatFormatting.GOLD));
            } else {
                event.getToolTip().add(Component.translatable(
                        "tooltip.beingtowarddeath.white_rose.progress",
                        purify, WhiteRoseItem.nextPurifyThreshold(level), level)
                        .withStyle(ChatFormatting.GOLD));
            }
            addLevelLine(event, level, 1, Component.translatable(
                    "tooltip.beingtowarddeath.white_rose.level1",
                    percentValue(BossConfig.WHITE_ROSE_LEVEL1_DAMAGE_BONUS)));
            addLevelLine(event, level, 2, Component.translatable(
                    "tooltip.beingtowarddeath.white_rose.level2",
                    percentValue(BossConfig.WHITE_ROSE_LEVEL2_DAMAGE_REDUCTION)));
            addLevelLine(event, level, 3, Component.translatable(
                    "tooltip.beingtowarddeath.white_rose.level3",
                    formatNumber(BossConfig.WHITE_ROSE_LEVEL3_HEAL)));
            addLevelLine(event, level, 4, Component.translatable(
                    "tooltip.beingtowarddeath.white_rose.level4",
                    formatNumber(BossConfig.WHITE_ROSE_LEVEL4_RADIUS)));
            addLevelLine(event, level, 5, Component.translatable(
                    "tooltip.beingtowarddeath.white_rose.level5"));
            if (WhiteRoseItem.canSummonCalamityWither(stack)) {
                event.getToolTip().add(Component.translatable(
                        "tooltip.beingtowarddeath.white_rose.awakened")
                        .withStyle(ChatFormatting.WHITE));
            }
            collapseTooltip(event, start, 2);
            return;
        }
        if (stack.is(RED_ROSE.get())) {
            int start = event.getToolTip().size();
            double blood = RedRoseItem.getBlood(stack);
            int maxBlood = RedRoseItem.getMaxBlood(stack);
            int kills = RedRoseItem.getKills(stack);
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.base").withStyle(ChatFormatting.GRAY));
            ChatFormatting bloodColor = blood < 0.0D ? ChatFormatting.DARK_RED
                    : blood < 50.0D ? ChatFormatting.RED
                    : blood > RedRoseItem.DAMAGE_REDUCTION_THRESHOLD ? ChatFormatting.LIGHT_PURPLE
                    : ChatFormatting.GREEN;
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.blood",
                    String.format(Locale.ROOT, "%.1f", blood), maxBlood)
                    .withStyle(bloodColor));
            int nextKills = RedRoseItem.nextCapKills(kills);
            if (nextKills < 0) {
                event.getToolTip().add(Component.translatable(
                        "tooltip.beingtowarddeath.red_rose.kills_max", kills, maxBlood)
                        .withStyle(ChatFormatting.GOLD));
            } else {
                event.getToolTip().add(Component.translatable(
                        "tooltip.beingtowarddeath.red_rose.kills",
                        kills, nextKills, RedRoseItem.getMaxBloodForKills(nextKills))
                        .withStyle(ChatFormatting.GOLD));
            }
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.lifesteal",
                    percentValue(BossConfig.RED_ROSE_LIFESTEAL_RATIO))
                    .withStyle(ChatFormatting.AQUA));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.overflow",
                    formatNumber(BossConfig.RED_ROSE_OVERFLOW_DAMAGE_DIVISOR))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            addBloodLine(event, blood, RedRoseItem.KILL_HEAL_THRESHOLD, Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.t100",
                    formatNumber(BossConfig.RED_ROSE_KILL_HEAL)));
            addBloodLine(event, blood, RedRoseItem.ATTACK_BONUS_THRESHOLD, Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.t200",
                    percentValue(BossConfig.RED_ROSE_ATTACK_BONUS)));
            addBloodLine(event, blood, RedRoseItem.ATTACK_SPEED_THRESHOLD, Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.t400",
                    percentValue(BossConfig.RED_ROSE_ATTACK_SPEED_BONUS)));
            addBloodLine(event, blood, RedRoseItem.KNOCKBACK_IMMUNE_THRESHOLD, Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.t600"));
            addBloodLine(event, blood, RedRoseItem.DAMAGE_REDUCTION_THRESHOLD, Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.t800",
                    percentValue(BossConfig.RED_ROSE_DAMAGE_REDUCTION)));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.red_rose.low",
                    formatNumber(BossConfig.RED_ROSE_LOW_BLOOD_DAMAGE))
                    .withStyle(ChatFormatting.DARK_RED));
            if (RedRoseItem.canSummonTide(stack)) {
                event.getToolTip().add(Component.translatable(
                        "tooltip.beingtowarddeath.red_rose.awakened")
                        .withStyle(ChatFormatting.RED));
            }
            collapseTooltip(event, start, 2);
            return;
        }
        if (stack.is(PAPER_ROSE.get())) {
            int start = event.getToolTip().size();
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.paper_rose.base").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.paper_rose.effect").withStyle(ChatFormatting.LIGHT_PURPLE));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.paper_rose.transfer").withStyle(ChatFormatting.AQUA));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.paper_rose.absorb",
                    String.format(java.util.Locale.ROOT, "%.0f",
                            Math.max(0.0D, BossConfig.PAPER_ROSE_XP_ABSORPTION) * 100.0D))
                    .withStyle(ChatFormatting.GOLD));
            var enchantments = PaperRoseItem.getEnchantments(stack);
            if (enchantments.isEmpty()) {
                event.getToolTip().add(Component.translatable(
                        "tooltip.beingtowarddeath.paper_rose.empty").withStyle(ChatFormatting.DARK_GRAY));
            } else {
                int nextCost = PaperRoseItem.nextLevelCost(stack);
                if (nextCost < 0) {
                    event.getToolTip().add(Component.translatable(
                            "tooltip.beingtowarddeath.paper_rose.maxed").withStyle(ChatFormatting.GOLD));
                } else {
                    event.getToolTip().add(Component.translatable(
                            "tooltip.beingtowarddeath.paper_rose.progress",
                            PaperRoseItem.getStoredXp(stack), nextCost)
                            .withStyle(ChatFormatting.GREEN));
                }
            }
            collapseTooltip(event, start, 2);
            return;
        }
        if (stack.is(OUROBOROS_SEAL.get())) {
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.ouroboros_seal.base").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.ouroboros_seal.death").withStyle(ChatFormatting.RED));
            if (event.getEntity() instanceof Player player) {
                DeathStats stats = player.getData(DEATH_STATS);
                long cooldown = Math.max(0L, stats.ouroborosCooldownUntil - player.level().getGameTime());
                event.getToolTip().add(Component.translatable(
                        "tooltip.beingtowarddeath.ouroboros_seal.cooldown",
                        cooldown == 0L
                                ? Component.translatable("tooltip.beingtowarddeath.ouroboros_seal.ready")
                                : Component.literal(formatDuration(cooldown)))
                        .withStyle(ChatFormatting.GOLD));
            }
            return;
        }

        if (stack.is(CALAMITY_CRYSTAL.get())) {
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.calamity_crystal.base").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.calamity_crystal.effect").withStyle(ChatFormatting.LIGHT_PURPLE));
            if (event.getEntity() instanceof Player player) {
                CalamityData data = player.getData(CALAMITY);
                Item crystal = crystalItem(data.crystalId);
                if (crystal == null || data.count <= 0) {
                    event.getToolTip().add(Component.translatable(
                            "tooltip.beingtowarddeath.calamity_crystal.empty").withStyle(ChatFormatting.DARK_GRAY));
                } else {
                    event.getToolTip().add(Component.translatable(
                            "tooltip.beingtowarddeath.calamity_crystal.stored",
                            new ItemStack(crystal).getHoverName(),
                            data.count).withStyle(ChatFormatting.AQUA));
                }
            }
            return;
        }

        if (stack.is(EYE_OF_DEATH.get())) {
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.eye_of_death.base").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.eye_of_death.damage").withStyle(ChatFormatting.RED));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.eye_of_death.splash").withStyle(ChatFormatting.GOLD));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.eye_of_death.death").withStyle(ChatFormatting.DARK_RED));
            return;
        }

        if (!stack.is(DEATH_RING.get())) {
            return;
        }

        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.death_ring.base").withStyle(ChatFormatting.GRAY));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.death_ring.slot_bonus").withStyle(ChatFormatting.AQUA));

        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        DeathStats stats = player.getData(DEATH_STATS);
        long cooldown = Math.max(0L, stats.deathAbilityCooldownUntil - player.level().getGameTime());
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.death_ring.death_cooldown",
                cooldown == 0L
                        ? Component.translatable("tooltip.beingtowarddeath.death_ring.ready")
                        : Component.literal(formatDuration(cooldown)))
                .withStyle(ChatFormatting.RED));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.death_ring.wear_time",
                formatDuration(stats.wearTicks)).withStyle(ChatFormatting.LIGHT_PURPLE));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.death_ring.total",
                percent(capped(stats.totalDeaths * BossConfig.DEATH_RING_REDUCTION_PER_DEATH, BossConfig.DEATH_RING_REDUCTION_CAP)),
                stats.totalDeaths).withStyle(ChatFormatting.GOLD));

        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.death_ring.types").withStyle(ChatFormatting.AQUA));
        boolean expanded = minecraft.hasShiftDown();
        for (Map.Entry<String, Integer> entry : stats.typeDeaths.entrySet()) {
            if (expanded) {
                event.getToolTip().add(Component.literal("  " + entry.getKey() + ": "
                        + percent(capped(entry.getValue() * BossConfig.DEATH_RING_REDUCTION_PER_DEATH, BossConfig.DEATH_RING_REDUCTION_CAP)))
                        .withStyle(ChatFormatting.BLUE));
            }
        }

        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.death_ring.mobs").withStyle(ChatFormatting.GREEN));
        for (Map.Entry<String, Integer> entry : stats.mobDeaths.entrySet()) {
            if (expanded) {
                event.getToolTip().add(Component.literal("  " + entry.getKey() + ": "
                        + percent(capped(entry.getValue() * BossConfig.DEATH_RING_REDUCTION_PER_DEATH, BossConfig.DEATH_RING_REDUCTION_CAP)))
                        .withStyle(ChatFormatting.DARK_GREEN));
            }
        }
        if (!expanded) {
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.death_ring.hold_shift").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static void trySpawnLifeFragment(Player player, double yOffset) {
        if (player.getRandom().nextFloat() >= DROP_CHANCE) {
            return;
        }
        spawnLifeFragment(player, yOffset);
    }

    private static void spawnLifeFragment(Player player, double yOffset) {
        ItemEntity entity = new ItemEntity(
                player.level(),
                player.getX(),
                player.getY() + yOffset,
                player.getZ(),
                new ItemStack(LIFE_FRAGMENT.get())
        );
        entity.setNoGravity(true);
        entity.setDeltaMovement(0.0D, 0.0D, 0.0D);
        entity.setUnlimitedLifetime();
        entity.setPickUpDelay(40);
        player.level().addFreshEntity(entity);
    }

    private static void recordDeath(DeathStats stats, DamageSource source) {
        stats.totalDeaths++;
        stats.typeDeaths.merge(source.getMsgId(), 1, Integer::sum);
        if (source.getEntity() instanceof Mob mob && !(mob instanceof YouMingBossEntity)) {
            stats.mobDeaths.merge(mobKey(mob), 1, Integer::sum);
        }
    }

    private static String mobKey(Mob mob) {
        return net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .getKey(mob.getType()).toString();
    }

    private static double capped(double value, double cap) {
        return Math.min(value, cap);
    }

    private static String percent(double value) {
        return String.format(Locale.ROOT, "%.1f%%", value * 100.0D);
    }

    private static String percentValue(double value) {
        return String.format(Locale.ROOT, "%.1f", value * 100.0D);
    }

    private static String formatNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 1.0E-6D) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }

    /**
     * 幽冥盔甲：在信息栏中列出共享特性、幽冥值获取、每件单件效果与四件套效果；
     * 穿戴整套时套装效果高亮为金色，否则为暗灰色。
     */
    private static void addYoumingArmorTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        boolean fullSet = event.getEntity() instanceof Player player && YoumingArmor.fullSet(player);
        List<Component> tip = event.getToolTip();
        tip.add(Component.translatable("tooltip.beingtowarddeath.youming_armor.base")
                .withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.beingtowarddeath.youming_armor.energy",
                formatNumber(BossConfig.YOUMING_ENERGY_GAIN_PER_DAMAGE_DEALT),
                formatNumber(BossConfig.YOUMING_ENERGY_GAIN_DEALT_CAP),
                formatNumber(BossConfig.YOUMING_ENERGY_GAIN_PER_DAMAGE_TAKEN),
                formatNumber(BossConfig.YOUMING_ENERGY_GAIN_TAKEN_CAP))
                .withStyle(ChatFormatting.AQUA));
        if (stack.is(YoumingArmor.YOUMING_HELMET.get())) {
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_armor.helmet",
                    formatNumber(BossConfig.YOUMING_HELMET_SENSE_RADIUS))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        } else if (stack.is(YoumingArmor.YOUMING_CHESTPLATE.get())) {
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_armor.chestplate",
                    formatNumber(BossConfig.YOUMING_BARRIER_GAIN_MULTIPLIER),
                    formatNumber(BossConfig.YOUMING_BARRIER_GAIN_PER_HIT_CAP),
                    formatNumber(BossConfig.YOUMING_BARRIER_GAIN_PER_SECOND_CAP),
                    formatNumber(BossConfig.YOUMING_BARRIER_COMBAT_TIMEOUT_TICKS / 20.0D),
                    formatNumber(BossConfig.YOUMING_BARRIER_DECAY_PER_SECOND),
                    formatNumber(BossConfig.YOUMING_BARRIER_MAX_ENERGY),
                    formatNumber(BossConfig.YOUMING_BARRIER_ABSORB_AMOUNT),
                    formatNumber(BossConfig.YOUMING_BARRIER_ABSORB_TICKS / 20.0D),
                    formatNumber(BossConfig.YOUMING_BARRIER_COOLDOWN_TICKS / 20.0D))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        } else if (stack.is(YoumingArmor.YOUMING_LEGGINGS.get())) {
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_armor.leggings",
                    formatNumber(BossConfig.YOUMING_SHADOW_SPRINT_TICKS / 20.0D),
                    BossConfig.YOUMING_SHADOW_MAX_STACKS,
                    formatNumber(BossConfig.YOUMING_SHADOW_DURATION_TICKS / 20.0D),
                    percentValue(BossConfig.YOUMING_SHADOW_DAMAGE_REDUCTION) + "%")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        } else if (stack.is(YoumingArmor.YOUMING_BOOTS.get())) {
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_armor.boots",
                    formatNumber(BossConfig.YOUMING_BOOTS_HOVER_TICKS / 20.0D),
                    formatNumber(BossConfig.YOUMING_BOOTS_HOVER_COOLDOWN_TICKS / 20.0D),
                    formatNumber(BossConfig.YOUMING_BOOTS_SLOW_FALL_TICKS / 20.0D))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        ChatFormatting setStyle = fullSet ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY;
        tip.add(Component.translatable("tooltip.beingtowarddeath.youming_armor.set_passive",
                formatNumber(BossConfig.YOUMING_ENERGY_MAX),
                formatNumber(BossConfig.YOUMING_LIFE_DEATH_RADIUS),
                formatNumber(BossConfig.YOUMING_LIFE_DEATH_HOSTILE_DAMAGE),
                formatNumber(BossConfig.YOUMING_LIFE_DEATH_SPECIAL_DAMAGE),
                formatNumber(BossConfig.YOUMING_LIFE_DEATH_REDUCTION_TICKS / 20.0D),
                percentValue(BossConfig.YOUMING_LIFE_DEATH_DAMAGE_REDUCTION) + "%",
                formatNumber(BossConfig.YOUMING_LIFE_DEATH_COOLDOWN_TICKS / 20.0D))
                .withStyle(setStyle));
        tip.add(Component.translatable("tooltip.beingtowarddeath.youming_armor.set_active",
                Component.translatable("key.beingtowarddeath.youming_skill"),
                formatNumber(BossConfig.YOUMING_DESCENT_COST),
                formatNumber(BossConfig.YOUMING_DESCENT_DURATION_TICKS / 20.0D),
                formatNumber(BossConfig.YOUMING_DESCENT_RADIUS),
                percentValue(BossConfig.YOUMING_DESCENT_ENEMY_SLOW) + "%",
                percentValue(BossConfig.YOUMING_DESCENT_DAMAGE_BONUS) + "%",
                percentValue(BossConfig.YOUMING_DESCENT_DAMAGE_REDUCTION) + "%",
                formatNumber(BossConfig.YOUMING_DESCENT_EXTRA_DAMAGE),
                formatNumber(BossConfig.YOUMING_DESCENT_COOLDOWN_TICKS / 20.0D))
                .withStyle(setStyle));
        tip.add(Component.translatable("tooltip.beingtowarddeath.youming_armor.drop")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    /** 幽冥武器：列出共享特性、幽冥值获取、各武器被动机制与主动技能。 */
    private static void addYoumingWeaponTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> tip = event.getToolTip();
        tip.add(Component.translatable("tooltip.beingtowarddeath.youming_weapon.base")
                .withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.beingtowarddeath.youming_weapon.energy",
                formatNumber(BossConfig.YOUMING_ENERGY_GAIN_PER_DAMAGE_DEALT),
                formatNumber(BossConfig.YOUMING_ENERGY_GAIN_DEALT_CAP))
                .withStyle(ChatFormatting.AQUA));
        double bonus = net.minecraft.world.item.ToolMaterial.NETHERITE.attackDamageBonus();
        if (stack.is(YoumingWeapons.GREATSWORD.get())) {
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_weapon.greatsword",
                    formatNumber(YoumingWeapons.GREATSWORD_DAMAGE_BASELINE + bonus),
                    formatNumber(4.0D + YoumingWeapons.GREATSWORD_ATTACK_SPEED),
                    formatNumber(YoumingWeapons.GREATSWORD_REACH)).withStyle(ChatFormatting.LIGHT_PURPLE));
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_weapon.greatsword.effect",
                    BossConfig.YOUMING_GREATSWORD_MARK_MAX_STACKS,
                    formatNumber(BossConfig.YOUMING_GREATSWORD_MARK_DURATION_TICKS / 20.0D),
                    formatNumber(BossConfig.YOUMING_GREATSWORD_SLASH_DAMAGE))
                    .withStyle(ChatFormatting.GRAY));
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_weapon.greatsword.active",
                    formatNumber(BossConfig.YOUMING_GREATSWORD_SKILL_DAMAGE),
                    formatNumber(BossConfig.YOUMING_GREATSWORD_SKILL_RANGE),
                    formatNumber(BossConfig.YOUMING_GREATSWORD_SKILL_COOLDOWN_TICKS / 20.0D))
                    .withStyle(ChatFormatting.GOLD));
        } else if (stack.is(YoumingWeapons.SCYTHE.get())) {
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_weapon.scythe",
                    formatNumber(YoumingWeapons.SCYTHE_DAMAGE_BASELINE + bonus),
                    formatNumber(4.0D + YoumingWeapons.SCYTHE_ATTACK_SPEED),
                    formatNumber(YoumingWeapons.SCYTHE_REACH)).withStyle(ChatFormatting.LIGHT_PURPLE));
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_weapon.scythe.effect",
                    formatNumber(BossConfig.YOUMING_SCYTHE_CLEAVE_RADIUS),
                    BossConfig.YOUMING_SCYTHE_CLEAVE_MAX_TARGETS,
                    percentValue(BossConfig.YOUMING_SCYTHE_CLEAVE_RATIO) + "%",
                    percentValue(BossConfig.YOUMING_SCYTHE_LIFESTEAL_HOSTILE) + "%",
                    percentValue(BossConfig.YOUMING_SCYTHE_LIFESTEAL_SPECIAL) + "%",
                    formatNumber(BossConfig.YOUMING_SCYTHE_LIFESTEAL_CAP_PER_SWING))
                    .withStyle(ChatFormatting.GRAY));
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_weapon.scythe.active",
                    formatNumber(BossConfig.YOUMING_SCYTHE_SKILL_RADIUS),
                    formatNumber(BossConfig.YOUMING_SCYTHE_SKILL_DAMAGE),
                    formatNumber(BossConfig.YOUMING_SCYTHE_SKILL_COOLDOWN_TICKS / 20.0D))
                    .withStyle(ChatFormatting.GOLD));
        } else if (stack.is(YoumingWeapons.AXE.get())) {
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_weapon.axe",
                    formatNumber(YoumingWeapons.AXE_DAMAGE_BASELINE + bonus),
                    formatNumber(4.0D + YoumingWeapons.AXE_ATTACK_SPEED),
                    formatNumber(YoumingWeapons.AXE_REACH)).withStyle(ChatFormatting.LIGHT_PURPLE));
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_weapon.axe.effect",
                    formatNumber(BossConfig.YOUMING_AXE_SHIELD_BONUS_DAMAGE),
                    formatNumber(BossConfig.YOUMING_AXE_ARMOR_PEN_THRESHOLD),
                    formatNumber(BossConfig.YOUMING_AXE_ARMOR_PEN_CAP),
                    BossConfig.YOUMING_AXE_SUNDER_MAX_STACKS,
                    formatNumber(BossConfig.YOUMING_AXE_SUNDER_DURATION_TICKS / 20.0D),
                    percentValue(BossConfig.YOUMING_AXE_SUNDER_DAMAGE_PER_STACK) + "%")
                    .withStyle(ChatFormatting.GRAY));
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_weapon.axe.active",
                    formatNumber(BossConfig.YOUMING_AXE_SKILL_DAMAGE),
                    formatNumber(BossConfig.YOUMING_AXE_SKILL_SHIELD_BONUS),
                    formatNumber(BossConfig.YOUMING_AXE_SKILL_RANGE),
                    formatNumber(BossConfig.YOUMING_AXE_SKILL_COOLDOWN_TICKS / 20.0D))
                    .withStyle(ChatFormatting.GOLD));
        } else if (stack.is(YoumingWeapons.BOW.get())) {
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_weapon.bow",
                    percentValue(YoumingBowItem.POWER_MULTIPLIER - 1.0D) + "%")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_weapon.bow.effect",
                    BossConfig.YOUMING_BOW_MARK_MAX_STACKS,
                    formatNumber(BossConfig.YOUMING_BOW_MARK_DURATION_TICKS / 20.0D),
                    percentValue(BossConfig.YOUMING_BOW_MARK_DAMAGE_PER_STACK) + "%",
                    formatNumber(BossConfig.YOUMING_BOW_MARK_EXTRA_CAP))
                    .withStyle(ChatFormatting.GRAY));
            tip.add(Component.translatable("tooltip.beingtowarddeath.youming_weapon.bow.active",
                    formatNumber(BossConfig.YOUMING_BOW_TRACKING_RANGE),
                    formatNumber(BossConfig.YOUMING_BOW_TRACKING_TICKS / 20.0D),
                    formatNumber(BossConfig.YOUMING_BOW_SKILL_COOLDOWN_TICKS / 20.0D))
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    /** 爆裂重锤：列出武器属性、爆裂伤害类型、被动「冲击扩散」、主动「陨爆」与共鸣「爆裂共振」。 */
    private static void addExplosionHammerTooltip(ItemTooltipEvent event) {
        List<Component> tip = event.getToolTip();
        tip.add(Component.translatable("tooltip.beingtowarddeath.explosion_hammer.base")
                .withStyle(ChatFormatting.GOLD));
        tip.add(Component.translatable("tooltip.beingtowarddeath.explosion_hammer.stats",
                formatNumber(ExplosionEquipment.HAMMER_ATTACK_DAMAGE),
                formatNumber(ExplosionEquipment.HAMMER_ATTACK_SPEED))
                .withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.beingtowarddeath.explosion_hammer.type")
                .withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.beingtowarddeath.explosion_hammer.passive",
                formatNumber(BossConfig.EXPLOSION_SHOCKWAVE_RADIUS),
                percentValue(BossConfig.EXPLOSION_SHOCKWAVE_DAMAGE_RATIO) + "%",
                formatNumber(ExplosionEquipment.HAMMER_ATTACK_DAMAGE
                        * BossConfig.EXPLOSION_SHOCKWAVE_DAMAGE_RATIO))
                .withStyle(ChatFormatting.YELLOW));
        tip.add(Component.translatable("tooltip.beingtowarddeath.explosion_hammer.active",
                formatNumber(BossConfig.EXPLOSION_METEOR_MAX_DISTANCE),
                formatNumber(BossConfig.EXPLOSION_METEOR_RADIUS),
                formatNumber(ExplosionEquipment.HAMMER_ATTACK_DAMAGE
                        * BossConfig.EXPLOSION_METEOR_DAMAGE_MULTIPLIER),
                percentValue(BossConfig.EXPLOSION_METEOR_DAMAGE_MULTIPLIER) + "%",
                formatNumber(BossConfig.EXPLOSION_METEOR_COOLDOWN_TICKS / 20.0D),
                formatNumber(BossConfig.EXPLOSION_METEOR_ENERGY_COST))
                .withStyle(ChatFormatting.YELLOW));
        tip.add(Component.translatable("tooltip.beingtowarddeath.explosion_hammer.resonance",
                formatNumber(BossConfig.EXPLOSION_SHOCKWAVE_RADIUS),
                formatNumber(BossConfig.EXPLOSION_RESONANCE_SHOCKWAVE_RADIUS),
                percentValue(BossConfig.EXPLOSION_RESONANCE_SHOCKWAVE_DAMAGE_BONUS) + "%")
                .withStyle(ChatFormatting.YELLOW));
    }

    /** 爆裂核心：列出饰品栏位、爆炸增伤/减伤、被动「爆裂反震」与共鸣「爆裂共振」。 */
    private static void addExplosionCoreTooltip(ItemTooltipEvent event) {
        List<Component> tip = event.getToolTip();
        tip.add(Component.translatable("tooltip.beingtowarddeath.explosion_core.base")
                .withStyle(ChatFormatting.GOLD));
        tip.add(Component.translatable("tooltip.beingtowarddeath.explosion_core.slot")
                .withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.beingtowarddeath.explosion_core.stats",
                percentValue(BossConfig.EXPLOSION_CORE_DAMAGE_BONUS) + "%",
                percentValue(BossConfig.EXPLOSION_CORE_DAMAGE_REDUCTION) + "%")
                .withStyle(ChatFormatting.YELLOW));
        tip.add(Component.translatable("tooltip.beingtowarddeath.explosion_core.passive",
                percentValue(BossConfig.EXPLOSION_CORE_RETALIATE_CHANCE) + "%",
                percentValue(BossConfig.EXPLOSION_RESONANCE_RETALIATE_CHANCE) + "%",
                formatNumber(BossConfig.EXPLOSION_CORE_RETALIATE_RADIUS),
                formatNumber(BossConfig.EXPLOSION_CORE_RETALIATE_DAMAGE),
                formatNumber(BossConfig.EXPLOSION_CORE_RETALIATE_COOLDOWN_TICKS / 20.0D))
                .withStyle(ChatFormatting.YELLOW));
        tip.add(Component.translatable("tooltip.beingtowarddeath.explosion_core.resonance",
                formatNumber(BossConfig.EXPLOSION_SHOCKWAVE_RADIUS),
                formatNumber(BossConfig.EXPLOSION_RESONANCE_SHOCKWAVE_RADIUS),
                percentValue(BossConfig.EXPLOSION_RESONANCE_SHOCKWAVE_DAMAGE_BONUS) + "%",
                percentValue(BossConfig.EXPLOSION_CORE_RETALIATE_CHANCE) + "%",
                percentValue(BossConfig.EXPLOSION_RESONANCE_RETALIATE_CHANCE) + "%")
                .withStyle(ChatFormatting.YELLOW));
    }

    /** 双生花：仅当玩家同时佩戴纯洁之花与染血之花时，在对应花朵的信息栏中追加说明。 */
    private static void addPureSwordTooltip(ItemTooltipEvent event) {
        int start = event.getToolTip().size();
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.pure_sword.base").withStyle(ChatFormatting.GRAY));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.pure_sword.undead",
                percentValue(BossConfig.PURE_SWORD_UNDEAD_BONUS) + "%")
                .withStyle(ChatFormatting.GREEN));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.pure_sword.holy",
                formatNumber(BossConfig.PURE_SWORD_HOLY_DURATION_TICKS / 20.0D))
                .withStyle(ChatFormatting.AQUA));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.pure_sword.kill_heal",
                formatNumber(BossConfig.PURE_SWORD_KILL_HEAL))
                .withStyle(ChatFormatting.WHITE));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.pure_sword.synergy",
                formatNumber(BossConfig.PURE_SWORD_SHOCK_PURIFY_COST),
                formatNumber(BossConfig.PURE_SWORD_SHOCK_RADIUS))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.pure_sword.shock",
                percentValue(BossConfig.PURE_SWORD_SHOCK_DAMAGE_RATIO))
                .withStyle(ChatFormatting.RED));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.pure_sword.repair",
                formatNumber(BossConfig.PURE_SWORD_REPAIR_PURIFY_PER_DURABILITY))
                .withStyle(ChatFormatting.AQUA));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.pure_sword.judgment",
                percentValue(BossConfig.PURE_SWORD_JUDGMENT_UNDEAD_BONUS) + "%")
                .withStyle(ChatFormatting.GOLD));
        if (event.getEntity() instanceof Player player && FlowerAbilities.hasTwinFlowers(player)) {
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.pure_sword.twin").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.pure_sword.flavor")
                .withStyle(ChatFormatting.DARK_GRAY).withStyle(ChatFormatting.ITALIC));
        collapseTooltip(event, start, 2);
    }

    private static void addBloodScytheTooltip(ItemTooltipEvent event) {
        int start = event.getToolTip().size();
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.blood_scythe.base",
                formatNumber(3.0D + BossConfig.BLOOD_SCYTHE_REACH_BONUS))
                .withStyle(ChatFormatting.GRAY));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.blood_scythe.mark").withStyle(ChatFormatting.DARK_RED));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.blood_scythe.kill",
                percentValue(BossConfig.BLOOD_SCYTHE_KILL_HEAL_RATIO),
                formatNumber(BossConfig.BLOOD_SCYTHE_ABSORPTION_CAP))
                .withStyle(ChatFormatting.RED));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.blood_scythe.stacks",
                percentValue(BossConfig.BLOOD_SCYTHE_KILL_STACK_DAMAGE),
                percentValue(BossConfig.BLOOD_SCYTHE_KILL_STACK_ATTACK_SPEED),
                BossConfig.BLOOD_SCYTHE_KILL_STACK_MAX,
                formatNumber(BossConfig.BLOOD_SCYTHE_KILL_STACK_DURATION_TICKS / 20.0D))
                .withStyle(ChatFormatting.GOLD));
        if (event.getEntity() instanceof Player player) {
            int stacks = FlowerWeapons.killStacks(player);
            if (stacks > 0) {
                event.getToolTip().add(Component.translatable(
                        "tooltip.beingtowarddeath.blood_scythe.stacks_current",
                        stacks, BossConfig.BLOOD_SCYTHE_KILL_STACK_MAX)
                        .withStyle(ChatFormatting.YELLOW));
            }
        }
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.blood_scythe.synergy",
                formatNumber(BossConfig.BLOOD_SCYTHE_SYNERGY_BLOOD_COST),
                formatNumber(BossConfig.BLOOD_SCYTHE_SYNERGY_DURATION_TICKS / 20.0D),
                percentValue(BossConfig.BLOOD_SCYTHE_SYNERGY_DAMAGE),
                percentValue(BossConfig.BLOOD_SCYTHE_SYNERGY_ATTACK_SPEED),
                formatNumber(BossConfig.BLOOD_SCYTHE_SYNERGY_LIFESTEAL_MULTIPLIER))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.blood_scythe.repair",
                formatNumber(BossConfig.BLOOD_SCYTHE_REPAIR_BLOOD_PER_DURABILITY))
                .withStyle(ChatFormatting.AQUA));
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.blood_scythe.feast",
                formatNumber(BossConfig.BLOOD_SCYTHE_FEAST_REACH_MULTIPLIER),
                formatNumber(BossConfig.BLOOD_SCYTHE_FEAST_SWEEP_HALF_WIDTH * 2.0D),
                percentValue(BossConfig.BLOOD_SCYTHE_FEAST_DAMAGE_BONUS))
                .withStyle(ChatFormatting.DARK_RED));
        if (event.getEntity() instanceof Player player && FlowerAbilities.hasTwinFlowers(player)) {
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.blood_scythe.twin").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        event.getToolTip().add(Component.translatable(
                "tooltip.beingtowarddeath.blood_scythe.flavor")
                .withStyle(ChatFormatting.DARK_GRAY).withStyle(ChatFormatting.ITALIC));
        collapseTooltip(event, start, 2);
    }

    /** 未按住 Shift 时，只保留前若干行摘要并追加展开提示。 */
    private static void collapseTooltip(ItemTooltipEvent event, int start, int summaryLines) {
        if (tooltipExpanded()) {
            return;
        }
        List<Component> tip = event.getToolTip();
        int end = tip.size();
        int keep = Math.min(end, start + Math.max(0, summaryLines));
        List<Component> summary = new ArrayList<>(tip.subList(start, keep));
        summary.add(Component.translatable("tooltip.beingtowarddeath.hold_shift")
                .withStyle(ChatFormatting.DARK_GRAY));
        tip.subList(start, end).clear();
        tip.addAll(summary);
    }

    private static boolean tooltipExpanded() {
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        return minecraft != null && minecraft.hasShiftDown();
    }

    private static void addTwinFlowerTooltip(ItemTooltipEvent event) {
        if (event.getEntity() instanceof Player player && FlowerAbilities.hasTwinFlowers(player)) {
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.flower.twin_title").withStyle(ChatFormatting.GOLD));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.flower.twin_holy",
                    formatNumber(BossConfig.TWIN_FLOWER_HOLY_INTERVAL_TICKS / 20.0D))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            event.getToolTip().add(Component.translatable(
                    "tooltip.beingtowarddeath.flower.twin_mark",
                    formatNumber(BossConfig.TWIN_FLOWER_MARK_CHANCE * 100.0D) + "%")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    private static void addLevelLine(ItemTooltipEvent event, int currentLevel, int lineLevel, Component text) {
        event.getToolTip().add(text.copy().withStyle(
                currentLevel >= lineLevel ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_GRAY));
    }

    private static void addBloodLine(ItemTooltipEvent event, double blood, double threshold, Component text) {
        event.getToolTip().add(text.copy().withStyle(
                blood > threshold ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_GRAY));
    }

    private static String formatDuration(long ticks) {
        long seconds = Math.max(0L, ticks) / 20L;
        return String.format(Locale.ROOT, "%02d:%02d", seconds / 60L, seconds % 60L);
    }

    public static boolean isRingEquipped(Player player) {
        return isEquipped(player, DEATH_RING.get());
    }

    /** 幽冥神殿内禁用逆殁之环的正面效果；负面效果不受影响。 */
    private static boolean isRingPositiveEffectsEnabled(Player player) {
        return isRingEquipped(player) && !YouMingTemple.isTemple(player.level());
    }

    private static boolean isEquipped(Player player, Item item) {
        return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.findFirstCurio(item))
                .isPresent();
    }

    /** 返回玩家当前佩戴的指定 Curio 物品堆；未佩戴时为空。 */
    private static ItemStack findEquippedStack(Player player, Item item) {
        return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.findFirstCurio(item))
                .map(result -> result.stack())
                .orElse(ItemStack.EMPTY);
    }

    private static Mob findLookedAtMob(Player player) {
        double reach = 32.0D;
        Vec3 eye = player.getEyePosition();
        Vec3 view = player.getViewVector(1.0F);
        Vec3 end = eye.add(view.scale(reach));
        AABB search = player.getBoundingBox()
                .expandTowards(view.scale(reach))
                .inflate(1.0D);
        EntityHitResult result = ProjectileUtil.getEntityHitResult(
                player,
                eye,
                end,
                search,
                entity -> entity instanceof Mob mob && mob.isAlive() && entity != player,
                reach * reach);
        if (result != null
                && result.getEntity() instanceof Mob mob
                && mob.isAlive()
                && player.hasLineOfSight(mob)) {
            return mob;
        }
        return null;
    }

    public static boolean isCrystal(Item item) {
        return item == EXPLOSION_CRYSTAL.get()
                || item == TIDE_CRYSTAL.get()
                || item == PIERCING_CRYSTAL.get()
                || item == WITHER_CRYSTAL.get()
                || item == FLAME_CRYSTAL.get()
                || item == THUNDER_CRYSTAL.get()
                || item == MAGIC_CRYSTAL.get()
                || item == FROST_CRYSTAL.get()
                || item == VOID_CRYSTAL.get()
                || item == GRAVITY_CRYSTAL.get()
                || item == HUNGER_CRYSTAL.get();
    }

    private static Item crystalItem(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        Identifier identifier = Identifier.tryParse(id);
        if (identifier == null) {
            return null;
        }
        Item item = BuiltInRegistries.ITEM.getValue(identifier);
        return item == Items.AIR || !isCrystal(item) ? null : item;
    }

    private static ParticleOptions crystalParticle(Item crystal) {
        if (crystal == EXPLOSION_CRYSTAL.get()) {
            return ParticleTypes.EXPLOSION;
        } else if (crystal == TIDE_CRYSTAL.get()) {
            return ParticleTypes.BUBBLE;
        } else if (crystal == PIERCING_CRYSTAL.get()) {
            return ParticleTypes.CRIT;
        } else if (crystal == WITHER_CRYSTAL.get()) {
            return ParticleTypes.SCULK_SOUL;
        } else if (crystal == FLAME_CRYSTAL.get()) {
            return ParticleTypes.FLAME;
        } else if (crystal == HUNGER_CRYSTAL.get()) {
            return ParticleTypes.ASH;
        } else if (crystal == THUNDER_CRYSTAL.get()) {
            return ParticleTypes.ELECTRIC_SPARK;
        } else if (crystal == MAGIC_CRYSTAL.get()) {
            return ParticleTypes.ENCHANTED_HIT;
        } else if (crystal == FROST_CRYSTAL.get()) {
            return ParticleTypes.SNOWFLAKE;
        } else if (crystal == VOID_CRYSTAL.get()) {
            return ParticleTypes.PORTAL;
        } else if (crystal == GRAVITY_CRYSTAL.get()) {
            return ParticleTypes.CLOUD;
        }
        return ParticleTypes.CRIT;
    }

    private static void spawnCrystalBurst(ServerLevel level, LivingEntity target, Item crystal) {
        ParticleOptions particle = crystalParticle(crystal);
        double width = Math.max(0.2D, target.getBbWidth() * 0.6D);
        level.sendParticles(particle,
                target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                10, width, target.getBbHeight() * 0.3D, width, 0.02D);
    }

    private static DamageSource calamitySource(ServerLevel level, Player player, Item crystal) {
        ResourceKey<DamageType> key;
        if (crystal == EXPLOSION_CRYSTAL.get()) {
            key = DamageTypes.EXPLOSION;
        } else if (crystal == TIDE_CRYSTAL.get()) {
            key = DamageTypes.DROWN;
        } else if (crystal == PIERCING_CRYSTAL.get()) {
            key = DamageTypes.ARROW;
        } else if (crystal == WITHER_CRYSTAL.get()) {
            key = DamageTypes.WITHER;
        } else if (crystal == FLAME_CRYSTAL.get()) {
            key = DamageTypes.ON_FIRE;
        } else if (crystal == HUNGER_CRYSTAL.get()) {
            key = DamageTypes.STARVE;
        } else if (crystal == THUNDER_CRYSTAL.get()) {
            key = DamageTypes.LIGHTNING_BOLT;
        } else if (crystal == MAGIC_CRYSTAL.get()) {
            key = DamageTypes.MAGIC;
        } else if (crystal == FROST_CRYSTAL.get()) {
            key = DamageTypes.FREEZE;
        } else if (crystal == VOID_CRYSTAL.get()) {
            key = DamageTypes.FELL_OUT_OF_WORLD;
        } else if (crystal == GRAVITY_CRYSTAL.get()) {
            key = DamageTypes.FALL;
        } else {
            key = DamageTypes.GENERIC;
        }
        return source(level, key, player);
    }

    public static DamageSource source(ServerLevel level, ResourceKey<DamageType> key, LivingEntity cause) {
        Holder<DamageType> holder = level.registryAccess()
                .lookupOrThrow(Registries.DAMAGE_TYPE)
                .getOrThrow(key);
        return new DamageSource(holder, cause);
    }

    public static void teleportToRespawn(ServerPlayer player) {
        ServerPlayer.RespawnConfig config = player.getRespawnConfig();
        if (config != null) {
            var data = config.respawnData();
            ServerLevel level = player.level().getServer().getLevel(data.dimension());
            if (level != null) {
                BlockPos pos = data.pos();
                player.teleportTo(level, pos.getX() + 0.5D, pos.getY() + 0.1D,
                        pos.getZ() + 0.5D, Set.of(), data.yaw(), data.pitch(), false);
            }
        } else {
            MinecraftServer server = player.level().getServer();
            var respawnData = server.overworld().getRespawnData();
            ServerLevel respawnLevel = server.getLevel(respawnData.dimension());
            if (respawnLevel == null) {
                respawnLevel = server.overworld();
            }
            BlockPos pos = respawnData.pos();
            player.teleportTo(respawnLevel, pos.getX() + 0.5D, pos.getY() + 0.1D,
                    pos.getZ() + 0.5D, Set.of(), respawnData.yaw(), respawnData.pitch(), false);
        }
    }
}
