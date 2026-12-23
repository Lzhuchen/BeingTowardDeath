package com.zhuchen.beingtowarddeath;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * 幽冥武器：与幽冥盔甲同材质的四件武器（巨剑、长镰、战斧、长弓）。
 *
 * <p>全部不可破坏、抗火，附魔能力 15。属性（含下界合金 +4 攻击伤害加成）：
 * <ul>
 *   <li>幽冥巨剑 {@code youming_greatsword}：12 伤害、1.1 攻速、攻击距离 +1.0；</li>
 *   <li>幽冥长镰 {@code youming_scythe}：10 伤害、1.6 攻速、攻击距离 +1.5；</li>
 *   <li>幽冥战斧 {@code youming_axe}：11 伤害、0.9 攻速、攻击距离 +0.5，可击破盾牌（5 秒）；</li>
 *   <li>幽冥长弓 {@code youming_bow}：箭矢初速与伤害 ×1.3，必定暴击（见 {@link YoumingBowItem}）。</li>
 * </ul>
 *
 * <p>获取：锻造台，以彼岸花为模板、幽冥锭为材料，分别升级下界合金剑 / 染血之镰 / 下界合金斧 / 弓。
 */
public final class YoumingWeapons {
    private YoumingWeapons() {
    }

    /** 强制初始化本类；须在注册表事件触发前调用。 */
    public static void bootstrap() {
    }

    /** 攻击距离（实体交互距离）修饰符 ID。 */
    private static final Identifier REACH_ID =
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "youming_weapon_reach");

    /** 巨剑：8 基础 + 4 材料 = 12 伤害；攻速 -2.9 → 1.1。 */
    public static final float GREATSWORD_DAMAGE_BASELINE = 8.0F;
    public static final float GREATSWORD_ATTACK_SPEED = -2.9F;
    public static final double GREATSWORD_REACH = 1.0D;
    /** 长镰：6 基础 + 4 材料 = 10 伤害；攻速 -2.4 → 1.6。 */
    public static final float SCYTHE_DAMAGE_BASELINE = 6.0F;
    public static final float SCYTHE_ATTACK_SPEED = -2.4F;
    public static final double SCYTHE_REACH = 1.5D;
    /** 战斧：7 基础 + 4 材料 = 11 伤害；攻速 -3.1 → 0.9。 */
    public static final float AXE_DAMAGE_BASELINE = 7.0F;
    public static final float AXE_ATTACK_SPEED = -3.1F;
    public static final double AXE_REACH = 0.5D;

    public static final DeferredItem<Item> GREATSWORD = BeingTowardDeath.ITEMS.registerItem("youming_greatsword",
            properties -> new Item(melee(properties.sword(ToolMaterial.NETHERITE,
                    GREATSWORD_DAMAGE_BASELINE, GREATSWORD_ATTACK_SPEED),
                    GREATSWORD_DAMAGE_BASELINE, GREATSWORD_ATTACK_SPEED, GREATSWORD_REACH)));

    public static final DeferredItem<Item> SCYTHE = BeingTowardDeath.ITEMS.registerItem("youming_scythe",
            properties -> new Item(melee(properties.sword(ToolMaterial.NETHERITE,
                    SCYTHE_DAMAGE_BASELINE, SCYTHE_ATTACK_SPEED),
                    SCYTHE_DAMAGE_BASELINE, SCYTHE_ATTACK_SPEED, SCYTHE_REACH)));

    public static final DeferredItem<Item> AXE = BeingTowardDeath.ITEMS.registerItem("youming_axe",
            properties -> new Item(melee(properties.axe(ToolMaterial.NETHERITE,
                    AXE_DAMAGE_BASELINE, AXE_ATTACK_SPEED),
                    AXE_DAMAGE_BASELINE, AXE_ATTACK_SPEED, AXE_REACH)));

    public static final DeferredItem<YoumingBowItem> BOW = BeingTowardDeath.ITEMS.registerItem("youming_bow",
            properties -> new YoumingBowItem(properties
                    .durability(ToolMaterial.NETHERITE.durability())
                    .enchantable(1)
                    .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                    .fireResistant()
                    .rarity(Rarity.EPIC)));

    /** 统一加上不可破坏、抗火、史诗稀有度与带攻击距离的属性修饰符。 */
    private static Item.Properties melee(Item.Properties properties, float damageBaseline,
            float attackSpeedBaseline, double reach) {
        return properties
                .attributes(meleeAttributes(damageBaseline, attackSpeedBaseline, reach))
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                .fireResistant()
                .rarity(Rarity.EPIC);
    }

    private static ItemAttributeModifiers meleeAttributes(float damageBaseline, float attackSpeedBaseline,
            double reach) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                        damageBaseline + ToolMaterial.NETHERITE.attackDamageBonus(),
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                        attackSpeedBaseline, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        if (reach != 0.0D) {
            builder.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(REACH_ID,
                    reach, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        }
        return builder.build();
    }

    /** 该物品是否为幽冥武器之一。 */
    public static boolean isWeapon(ItemStack stack) {
        return stack.is(GREATSWORD.get()) || stack.is(SCYTHE.get())
                || stack.is(AXE.get()) || stack.is(BOW.get());
    }
}
