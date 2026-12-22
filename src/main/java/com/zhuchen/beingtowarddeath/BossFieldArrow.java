package com.zhuchen.beingtowarddeath;

import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 幽冥之主第一阶段场地攻击的箭矢：普通箭与药水箭**落地后** 1 秒消失。 */
public final class BossFieldArrow extends Arrow {
    public static final int LIFETIME_TICKS = 20;

    /** 已在地面 / 方块中停留的 tick；尚未落地或已离地时为 -1。 */
    private int inGroundTicks = -1;

    public BossFieldArrow(Level level, double x, double y, double z, ItemStack pickupItemStack) {
        super(level, x, y, z, pickupItemStack, null);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() || this.isRemoved()) {
            return;
        }
        if (this.isInGround()) {
            if (this.inGroundTicks < 0) {
                this.inGroundTicks = 0;
            }
            this.inGroundTicks++;
            if (this.inGroundTicks >= LIFETIME_TICKS) {
                this.discard();
            }
        } else {
            this.inGroundTicks = -1;
        }
    }
}
