package com.zhuchen.beingtowarddeath;

import java.util.Optional;

import com.zhuchen.beingtowarddeath.tree.HuaiSaplingBlock;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * 槐木系列：原木、树叶、木制品、树苗、槐花与船。
 *
 * <p>模型与贴图来自用户提供的「槐树原木」「槐树树叶」「槐木方块」资源；
 * 方块 ID 与资源包内的名称一致，仅将命名空间由 {@code huai} 改为 {@code beingtowarddeath}。
 */
public final class HuaiWood {
    private HuaiWood() {
    }

    /**
     * 强制初始化本类。
     *
     * <p>槐木系列的方块、物品与实体都作为本类的静态字段登记到 {@link BeingTowardDeath} 的
     * {@code DeferredRegister} 中；必须在注册表事件触发前调用一次，否则本类会等到首次使用
     * （例如客户端注册渲染器时）才初始化，届时已无法再注册条目。
     */
    public static void bootstrap() {
    }

    /** 槐木的方块音效/开关门等行为集合。 */
    public static final BlockSetType HUAI_BLOCK_SET = BlockSetType.register(new BlockSetType("huai"));
    /** 槐木的木材类型（栅栏门等使用）。 */
    public static final WoodType HUAI_WOOD_TYPE = WoodType.register(new WoodType("huai", HUAI_BLOCK_SET));

    /** 树苗生长为古槐树所用的世界生成配置（见 {@code worldgen/configured_feature/ancient_huai_tree.json}）。 */
    private static final TreeGrower HUAI_TREE_GROWER = new TreeGrower(
            "huai",
            Optional.empty(),
            Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE,
                    Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "ancient_huai_tree"))),
            Optional.empty());

    // ------------------------------------------------------------------ 方块属性

    private static BlockBehaviour.Properties woodProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .instrument(NoteBlockInstrument.BASS)
                .strength(2.0F, 3.0F)
                .sound(SoundType.WOOD)
                .ignitedByLava();
    }

    private static BlockBehaviour.Properties logProperties(MapColor topColor, MapColor sideColor) {
        return BlockBehaviour.Properties.of()
                .mapColor(state -> state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y ? topColor : sideColor)
                .instrument(NoteBlockInstrument.BASS)
                .strength(2.0F)
                .sound(SoundType.WOOD)
                .ignitedByLava();
    }

    private static BlockBehaviour.Properties leavesProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT)
                .strength(0.2F)
                .randomTicks()
                .sound(SoundType.GRASS)
                .noOcclusion()
                .isValidSpawn((state, level, pos, type) -> type == EntityType.OCELOT || type == EntityType.PARROT)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false)
                .ignitedByLava()
                .pushReaction(PushReaction.DESTROY)
                .isRedstoneConductor((state, level, pos) -> false);
    }

    private static BlockBehaviour.Properties plantProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT)
                .noCollision()
                .instabreak()
                .sound(SoundType.GRASS)
                .pushReaction(PushReaction.DESTROY);
    }

    // ------------------------------------------------------------------ 方块

    public static final DeferredBlock<HuaiLogBlock> HUAI_LOG =
            BeingTowardDeath.BLOCKS.registerBlock("huai_log", HuaiLogBlock::new,
                    properties -> logProperties(MapColor.WOOD, MapColor.PODZOL));
    public static final DeferredBlock<HuaiLogBlock> HUAI_WOOD =
            BeingTowardDeath.BLOCKS.registerBlock("huai_wood", HuaiLogBlock::new,
                    properties -> logProperties(MapColor.WOOD, MapColor.WOOD));
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_HUAI_LOG =
            BeingTowardDeath.BLOCKS.registerBlock("stripped_huai_log", RotatedPillarBlock::new,
                    properties -> logProperties(MapColor.WOOD, MapColor.WOOD));
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_HUAI_WOOD =
            BeingTowardDeath.BLOCKS.registerBlock("stripped_huai_wood", RotatedPillarBlock::new,
                    properties -> logProperties(MapColor.WOOD, MapColor.WOOD));
    public static final DeferredBlock<Block> HUAI_PLANKS =
            BeingTowardDeath.BLOCKS.registerBlock("huai_planks", Block::new, properties -> woodProperties());
    public static final DeferredBlock<Block> HUAI_LEAVES =
            BeingTowardDeath.BLOCKS.registerBlock("huai_leaves",
                    properties -> new UntintedParticleLeavesBlock(0.01F,
                            ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0x5B6B35), properties),
                    properties -> leavesProperties());
    /** 深色槐树树叶：仅用于古槐树树冠的层次变化（无对应物品）。 */
    public static final DeferredBlock<Block> HUAI_LEAVES_DARK =
            BeingTowardDeath.BLOCKS.registerBlock("huai_leaves_dark",
                    properties -> new UntintedParticleLeavesBlock(0.01F,
                            ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0x46522A), properties),
                    properties -> leavesProperties());
    /** 浅色槐树树叶：仅用于古槐树树冠的层次变化（无对应物品）。 */
    public static final DeferredBlock<Block> HUAI_LEAVES_LIGHT =
            BeingTowardDeath.BLOCKS.registerBlock("huai_leaves_light",
                    properties -> new UntintedParticleLeavesBlock(0.01F,
                            ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0x74854A), properties),
                    properties -> leavesProperties());
    public static final DeferredBlock<HuaiSaplingBlock> HUAI_SAPLING =
            BeingTowardDeath.BLOCKS.registerBlock("huai_sapling",
                    properties -> new HuaiSaplingBlock(HUAI_TREE_GROWER, properties),
                    properties -> plantProperties().randomTicks());
    public static final DeferredBlock<HuaiFlowerBlock> HUAI_FLOWER =
            BeingTowardDeath.BLOCKS.registerBlock("huai_flower", HuaiFlowerBlock::new,
                    properties -> plantProperties());
    public static final DeferredBlock<StairBlock> HUAI_STAIRS =
            // HUAI_PLANKS 在本注册表中位于楼梯之前，注册事件执行时已可解析。
            BeingTowardDeath.BLOCKS.registerBlock("huai_stairs",
                    properties -> new StairBlock(HUAI_PLANKS.get().defaultBlockState(), properties),
                    properties -> woodProperties());
    public static final DeferredBlock<SlabBlock> HUAI_SLAB =
            BeingTowardDeath.BLOCKS.registerBlock("huai_slab", SlabBlock::new, properties -> woodProperties());
    public static final DeferredBlock<FenceBlock> HUAI_FENCE =
            BeingTowardDeath.BLOCKS.registerBlock("huai_fence", FenceBlock::new,
                    properties -> woodProperties().forceSolidOn());
    public static final DeferredBlock<FenceGateBlock> HUAI_FENCE_GATE =
            BeingTowardDeath.BLOCKS.registerBlock("huai_fence_gate",
                    properties -> new FenceGateBlock(HUAI_WOOD_TYPE, properties),
                    properties -> woodProperties().forceSolidOn());
    public static final DeferredBlock<DoorBlock> HUAI_DOOR =
            BeingTowardDeath.BLOCKS.registerBlock("huai_door",
                    properties -> new DoorBlock(HUAI_BLOCK_SET, properties),
                    properties -> woodProperties().strength(3.0F).noOcclusion()
                            .pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<TrapDoorBlock> HUAI_TRAPDOOR =
            BeingTowardDeath.BLOCKS.registerBlock("huai_trapdoor",
                    properties -> new TrapDoorBlock(HUAI_BLOCK_SET, properties),
                    properties -> woodProperties().strength(3.0F).noOcclusion()
                            .isValidSpawn((state, level, pos, type) -> false));
    public static final DeferredBlock<ButtonBlock> HUAI_BUTTON =
            BeingTowardDeath.BLOCKS.registerBlock("huai_button",
                    properties -> new ButtonBlock(HUAI_BLOCK_SET, 30, properties),
                    properties -> BlockBehaviour.Properties.of()
                            .noCollision().strength(0.5F).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<PressurePlateBlock> HUAI_PRESSURE_PLATE =
            BeingTowardDeath.BLOCKS.registerBlock("huai_pressure_plate",
                    properties -> new PressurePlateBlock(HUAI_BLOCK_SET, properties),
                    properties -> woodProperties().forceSolidOn().noCollision()
                            .strength(0.5F).pushReaction(PushReaction.DESTROY));

    // ------------------------------------------------------------------ 方块物品

    public static final DeferredItem<BlockItem> HUAI_LOG_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("huai_log", HUAI_LOG);
    public static final DeferredItem<BlockItem> HUAI_WOOD_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("huai_wood", HUAI_WOOD);
    public static final DeferredItem<BlockItem> STRIPPED_HUAI_LOG_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("stripped_huai_log", STRIPPED_HUAI_LOG);
    public static final DeferredItem<BlockItem> STRIPPED_HUAI_WOOD_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("stripped_huai_wood", STRIPPED_HUAI_WOOD);
    public static final DeferredItem<BlockItem> HUAI_PLANKS_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("huai_planks", HUAI_PLANKS);
    public static final DeferredItem<BlockItem> HUAI_LEAVES_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("huai_leaves", HUAI_LEAVES);
    public static final DeferredItem<BlockItem> HUAI_SAPLING_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("huai_sapling", HUAI_SAPLING);
    public static final DeferredItem<BlockItem> HUAI_FLOWER_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("huai_flower", HUAI_FLOWER);
    public static final DeferredItem<BlockItem> HUAI_STAIRS_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("huai_stairs", HUAI_STAIRS);
    public static final DeferredItem<BlockItem> HUAI_SLAB_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("huai_slab", HUAI_SLAB);
    public static final DeferredItem<BlockItem> HUAI_FENCE_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("huai_fence", HUAI_FENCE);
    public static final DeferredItem<BlockItem> HUAI_FENCE_GATE_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("huai_fence_gate", HUAI_FENCE_GATE);
    public static final DeferredItem<BlockItem> HUAI_DOOR_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("huai_door", HUAI_DOOR);
    public static final DeferredItem<BlockItem> HUAI_TRAPDOOR_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("huai_trapdoor", HUAI_TRAPDOOR);
    public static final DeferredItem<BlockItem> HUAI_BUTTON_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("huai_button", HUAI_BUTTON);
    public static final DeferredItem<BlockItem> HUAI_PRESSURE_PLATE_ITEM =
            BeingTowardDeath.ITEMS.registerSimpleBlockItem("huai_pressure_plate", HUAI_PRESSURE_PLATE);

    // ------------------------------------------------------------------ 船

    public static final DeferredHolder<EntityType<?>, EntityType<Boat>> HUAI_BOAT_ENTITY =
            BeingTowardDeath.ENTITIES.registerEntityType("huai_boat",
                    (type, level) -> new Boat(type, level, HuaiWood::boatItem),
                    MobCategory.MISC,
                    builder -> builder.noLootTable()
                            .sized(1.375F, 0.5625F)
                            .eyeHeight(0.5625F)
                            .clientTrackingRange(10));
    public static final DeferredItem<BoatItem> HUAI_BOAT =
            BeingTowardDeath.ITEMS.register("huai_boat", id -> new BoatItem(HUAI_BOAT_ENTITY.get(),
                    new Item.Properties()
                            .setId(ResourceKey.create(Registries.ITEM, id))
                            .stacksTo(1)));

    /** 船摔碎时掉落的物品；通过方法引用延迟解析，避免字段前向引用。 */
    private static Item boatItem() {
        return HUAI_BOAT.get();
    }
}
