package com.zhuchen.beingtowarddeath;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * 彼岸花物品：对空气右键时消耗一朵，飘散红色花瓣粒子。
 *
 * <p>若 {@value #TOMBSTONE_SEARCH_RADIUS} 格内存在墓碑，花瓣沿玩家视线高度排成一道弧线，
 * 指向最近的那个墓碑；否则花瓣散落在玩家周围。粒子在服务端生成并通过原版粒子包下发，
 * 因此多人服务器下所有附近玩家都能看到同一效果；墓碑位置只在已加载区块中查找。
 */
public final class SpiderLilyItem extends BlockItem {
    /** 花瓣粒子颜色（明亮的彼岸花红）。 */
    private static final int PETAL_COLOR = 0xFF3B4A;
    /** 寻找墓碑的最大距离（格）。 */
    private static final int TOMBSTONE_SEARCH_RADIUS = 500;
    /** 指向墓碑时花瓣弧线的水平长度上限（格）。 */
    private static final double GUIDING_REACH = 14.0D;

    public SpiderLilyItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            // 客户端只负责挥手动画；粒子由服务端统一下发。
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!player.hasInfiniteMaterials()) {
            stack.consume(1, player);
        }
        BlockPos tombstone = TombstoneFeature.findNearest(serverLevel, player.blockPosition(),
                TOMBSTONE_SEARCH_RADIUS);
        if (tombstone != null) {
            spawnGuidingPetals(serverLevel, player, tombstone);
        } else {
            spawnScatteredPetals(serverLevel, player);
        }
        return InteractionResult.SUCCESS;
    }

    /** 花瓣从玩家身前飘向墓碑：沿两点连线排布，并带一点向上的弧线与随机抖动。 */
    private static void spawnGuidingPetals(ServerLevel level, Player player, BlockPos tombstone) {
        Vec3 from = player.getEyePosition().add(0.0D, -0.35D, 0.0D);
        Vec3 delta = Vec3.atCenterOf(tombstone).subtract(from);
        double length = delta.length();
        if (length < 1.0E-4D) {
            return;
        }
        Vec3 direction = delta.scale(1.0D / length);
        double reach = Math.min(GUIDING_REACH, Math.max(4.0D, length));
        int steps = 30;
        for (int i = 0; i < steps; i++) {
            double t = (i + 1) / (double) steps;
            double along = 0.5D + t * reach;
            double arc = Math.sin(t * Math.PI) * 1.1D;
            double x = from.x + direction.x * along;
            double y = from.y + direction.y * along + arc;
            double z = from.z + direction.z * along;
            ColorParticleOption petal = ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, PETAL_COLOR);
            level.sendParticles(petal, x, y, z, 1, 0.18D, 0.18D, 0.18D, 0.01D + 0.04D * t);
        }
    }

    /** 没有墓碑时，花瓣在玩家周围的一圈空间内散落。 */
    private static void spawnScatteredPetals(ServerLevel level, Player player) {
        RandomSource random = player.getRandom();
        ColorParticleOption petal = ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, PETAL_COLOR);
        for (int i = 0; i < 28; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double radius = 0.6D + random.nextDouble() * 2.2D;
            double x = player.getX() + Math.cos(angle) * radius;
            double z = player.getZ() + Math.sin(angle) * radius;
            double y = player.getY() + 0.2D + random.nextDouble() * 1.8D;
            level.sendParticles(petal, x, y, z, 1, 0.1D, 0.15D, 0.1D, 0.02D);
        }
    }
}
