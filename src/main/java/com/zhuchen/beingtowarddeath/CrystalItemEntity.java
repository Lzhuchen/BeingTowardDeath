package com.zhuchen.beingtowarddeath;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CrystalItemEntity extends ItemEntity {
    private static final double VOID_RISE_SPEED = 0.025D;

    private final boolean noFluidPush;
    private final boolean voidCrystal;
    private boolean anchored;

    public CrystalItemEntity(Level level, double x, double y, double z,
                             ItemStack stack, boolean noFluidPush, boolean voidCrystal) {
        super(level, x, y, z, stack);
        this.noFluidPush = noFluidPush;
        this.voidCrystal = voidCrystal;
        if (voidCrystal) {
            setNoGravity(true);
            setUnlimitedLifetime();
            setDeltaMovement(0.0D, VOID_RISE_SPEED, 0.0D);
        }
    }

    @Override
    public boolean isPushedByFluid() {
        return !noFluidPush && super.isPushedByFluid();
    }

    @Override
    public void tick() {
        super.tick();
        if (voidCrystal && !anchored) {
            if (verticalCollision) {
                anchored = true;
                setDeltaMovement(Vec3.ZERO);
            } else {
                setDeltaMovement(0.0D, VOID_RISE_SPEED, 0.0D);
            }
        } else if (voidCrystal) {
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    public void playerTouch(Player player) {
        int before = getItem().getCount();
        boolean wither = getItem().is(BeingTowardDeath.WITHER_CRYSTAL.get());
        super.playerTouch(player);
        if (wither && !player.level().isClientSide()
                && (isRemoved() || getItem().getCount() < before)) {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.WITHER, 100, 0));
        }
    }
}
