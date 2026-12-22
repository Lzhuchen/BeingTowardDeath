package com.zhuchen.beingtowarddeath;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * 弱水流体类型。
 *
 * <p>无浮力；不能推动实体/物品；不能游泳；仍可窒息；不灭火；不减免摔落；可放置船但船会下沉；
 * 横向移动有水阻力；站在弱水中跳跃大幅削弱。
 */
public final class WeakWaterFluidType extends FluidType {
    private static final float WATER_HORIZONTAL_DRAG = 0.8F;
    private static final float SPRINTING_HORIZONTAL_DRAG = 0.9F;

    public WeakWaterFluidType() {
        super(Properties.create()
                .descriptionId("fluid.beingtowarddeath.weak_water")
                .motionScale(0.0D) // 不由流体推动
                .canPushEntity(false) // 弱水不能推动任何物品/生物
                .canSwim(false) // 不能游泳
                .canDrown(true) // 仍有窒息伤害
                .fallDistanceModifier(1.0F) // 不减免摔落伤害
                .canExtinguish(false) // 不能灭火
                .canConvertToSource(false)
                .supportsBoating(true) // 船能放置在弱水上；实际下沉逻辑在事件中处理
                .isWaterLike(false)
                .canHydrate(false));
    }

    @Override
    public boolean canPushEntity(Entity entity) {
        return false;
    }

    @Override
    public boolean canSwim(Entity entity) {
        return false;
    }

    @Override
    public float getFallDistanceModifier(Entity entity) {
        return 1.0F;
    }

    @Override
    public boolean canExtinguish(Entity entity) {
        return false;
    }

    @Override
    public boolean canDrownIn(LivingEntity entity) {
        return true;
    }

    /**
     * 横向移动有水阻力；不添加浮力；不添加水的垂直拉力/上浮。
     */
    @Override
    public boolean move(LivingEntity entity, Vec3 movementVector, double gravity) {
        float horizontalDrag = entity.isSprinting() ? SPRINTING_HORIZONTAL_DRAG : WATER_HORIZONTAL_DRAG;

        entity.moveRelative(0.02F, movementVector);
        entity.move(MoverType.SELF, entity.getDeltaMovement());

        Vec3 movement = entity.getDeltaMovement();
        double movementY = movement.y - gravity; // 正常重力，不上浮
        entity.setDeltaMovement(movement.x * horizontalDrag, movementY, movement.z * horizontalDrag);
        return true;
    }

    /** 弱水不能推动任何物品；保持重力，不产生水的漂浮。 */
    @Override
    public void setItemMovement(ItemEntity entity) {
        Vec3 movement = entity.getDeltaMovement();
        entity.setDeltaMovement(movement.x, movement.y - 0.04D, movement.z); // 物品重力，不推动、不漂浮
    }
}
