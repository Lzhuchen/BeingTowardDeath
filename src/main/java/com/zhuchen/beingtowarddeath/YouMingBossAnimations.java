package com.zhuchen.beingtowarddeath;

/**
 * 幽冥之主动画数据，由 幽冥之主.animation.json（Blockbench 5.1.4 导出）生成。
 * 关键帧为 {time, x, y, z}：旋转单位为度，位移单位为像素，缩放为倍率。
 * 坐标映射见 client/YouMingBossModel。
 */
public final class YouMingBossAnimations {
    public record Bone(String name, float[][] pos, float[][] rot, float[][] scale) {
    }

    public record Animation(String name, float length, boolean loop, Bone[] bones) {
    }

    public static final Animation[] ALL = {
        new Animation("attack_orb", 2.0F, false, new Bone[]{
                new Bone("arm_l", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.5F, -70.0F, 0.0F, 0.0F}, {1.5F, -70.0F, 0.0F, 0.0F}, {2.0F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("hand_l", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.5F, -20.0F, 0.0F, 0.0F}, {2.0F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("orb", new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.5F, 0.0F, 8.0F, -18.0F}, {1.5F, 0.0F, 8.0F, -18.0F}, {2.0F, 0.0F, 0.0F, 0.0F}}, null, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}, {0.5F, 1.4F, 1.4F, 1.4F}, {1.5F, 1.4F, 1.4F, 1.4F}, {2.0F, 1.0F, 1.0F, 1.0F}})
        }),
        new Animation("idle", 4.0F, true, new Bone[]{
                new Bone("body", new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {2.0F, 0.0F, 1.2F, 0.0F}, {4.0F, 0.0F, 0.0F, 0.0F}}, null, null),
                new Bone("orb", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {4.0F, 0.0F, -360.0F, 0.0F}}, null),
                new Bone("chain", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {2.0F, 0.0F, 0.0F, 6.0F}, {4.0F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("head", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {2.0F, 0.0F, -4.0F, 0.0F}, {4.0F, 0.0F, 0.0F, 0.0F}}, null)
        }),
        new Animation("halo_spin", 12.0F, true, new Bone[]{
                new Bone("halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {12.0F, 0.0F, 0.0F, 360.0F}}, null),
                new Bone("phase2_halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {12.0F, 0.0F, 0.0F, 360.0F}}, null)
        }),
        new Animation("phase1_intro", 3.0F, false, new Bone[]{
                new Bone("body", new float[][]{{0.0F, 0.0F, -8.0F, 0.0F}, {2.5F, 0.0F, 0.6F, 0.0F}, {3.0F, 0.0F, 0.0F, 0.0F}}, null, null),
                new Bone("head", null, new float[][]{{0.0F, 20.0F, 0.0F, 0.0F}, {2.0F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("halo", null, null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {2.0F, 1.0F, 1.0F, 1.0F}}),
                new Bone("core", null, null, new float[][]{{0.0F, 0.2F, 0.2F, 0.2F}, {2.5F, 1.0F, 1.0F, 1.0F}}),
                new Bone("phase2", null, null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}}),
                new Bone("phase2_halo", null, null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}})
        }),
        new Animation("phase1_idle", 4.0F, true, new Bone[]{
                new Bone("body", new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {2.0F, 0.0F, 1.2F, 0.0F}, {4.0F, 0.0F, 0.0F, 0.0F}}, null, null),
                new Bone("orb", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {4.0F, 0.0F, -360.0F, 0.0F}}, null),
                new Bone("chain", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {2.0F, 0.0F, 0.0F, 6.0F}, {4.0F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("head", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {2.0F, 0.0F, -4.0F, 0.0F}, {4.0F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("phase2", null, null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}}),
                new Bone("phase2_halo", null, null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}})
        }),
        new Animation("phase2_surge", 3.0F, false, new Bone[]{
                new Bone("phase2", null, null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.5F, 1.1F, 1.1F, 1.1F}, {3.0F, 1.0F, 1.0F, 1.0F}}),
                new Bone("crown", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.5F, 0.0F, 0.0F, 12.0F}, {3.0F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.5F, 0.0F, 0.0F, 45.0F}, {3.0F, 0.0F, 0.0F, 90.0F}}, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}, {1.5F, 1.2F, 1.2F, 1.2F}, {3.0F, 1.0F, 1.0F, 1.0F}}),
                new Bone("phase2_halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {3.0F, 0.0F, 0.0F, 90.0F}}, null),
                new Bone("arm_l", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.5F, 0.0F, 0.0F, 80.0F}, {3.0F, 0.0F, 0.0F, 80.0F}}, null),
                new Bone("arm_r", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.5F, 0.0F, 0.0F, -80.0F}, {3.0F, 0.0F, 0.0F, -80.0F}}, null)
        }),
        new Animation("phase2_idle", 4.0F, true, new Bone[]{
                new Bone("body", new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {2.0F, 0.0F, 1.2F, 0.0F}, {4.0F, 0.0F, 0.0F, 0.0F}}, null, null),
                new Bone("orb", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {4.0F, 0.0F, -360.0F, 0.0F}}, null),
                new Bone("chain", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {2.0F, 0.0F, 0.0F, 6.0F}, {4.0F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("head", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {2.0F, 0.0F, -4.0F, 0.0F}, {4.0F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {4.0F, 0.0F, 0.0F, 120.0F}}, null),
                new Bone("phase2", null, null, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}}),
                new Bone("phase2_halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {4.0F, 0.0F, 0.0F, 120.0F}}, null),
                new Bone("arm_l", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {4.0F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("arm_r", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {4.0F, 0.0F, 0.0F, 0.0F}}, null)
        }),
        new Animation("phase2_attack_orb", 2.0F, false, new Bone[]{
                new Bone("arm_l", null, new float[][]{{0.0F, 0.0F, 0.0F, 80.0F}, {0.5F, -70.0F, 0.0F, 80.0F}, {1.5F, -70.0F, 0.0F, 80.0F}, {2.0F, 0.0F, 0.0F, 80.0F}}, null),
                new Bone("arm_r", null, new float[][]{{0.0F, 0.0F, 0.0F, -80.0F}, {2.0F, 0.0F, 0.0F, -80.0F}}, null),
                new Bone("hand_l", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.5F, -20.0F, 0.0F, 0.0F}, {2.0F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("orb", new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.5F, 0.0F, 8.0F, -18.0F}, {1.5F, 0.0F, 8.0F, -18.0F}, {2.0F, 0.0F, 0.0F, 0.0F}}, null, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}, {0.5F, 1.4F, 1.4F, 1.4F}, {1.5F, 1.4F, 1.4F, 1.4F}, {2.0F, 1.0F, 1.0F, 1.0F}}),
                new Bone("halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {2.0F, 0.0F, 0.0F, 60.0F}}, null),
                new Bone("phase2_halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {2.0F, 0.0F, 0.0F, 60.0F}}, null),
                new Bone("phase2", null, null, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}})
        }),
        new Animation("phase1_block", 2.5F, false, new Bone[]{
                new Bone("arm_l", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.35F, -50.0F, 0.0F, -28.0F}, {1.7F, -50.0F, 0.0F, -28.0F}, {2.5F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("arm_r", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.35F, -50.0F, 0.0F, 28.0F}, {1.7F, -50.0F, 0.0F, 28.0F}, {2.5F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("phase2", null, null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}}),
                new Bone("phase2_halo", null, null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}})
        }),
        new Animation("phase2_move", 3.0F, true, new Bone[]{
                new Bone("body", null, new float[][]{{0.0F, 3.0F, 0.0F, 0.0F}, {1.5F, 5.0F, 0.0F, 0.0F}, {3.0F, 3.0F, 0.0F, 0.0F}}, null),
                new Bone("robe", null, new float[][]{{0.0F, 8.0F, 0.0F, -3.0F}, {1.5F, 18.0F, 0.0F, 3.0F}, {3.0F, 8.0F, 0.0F, -3.0F}}, null),
                new Bone("arm_l", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {3.0F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("arm_r", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {3.0F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("phase2", null, null, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}}),
                new Bone("phase2_halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {3.0F, 0.0F, 0.0F, 90.0F}}, null),
                new Bone("halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {3.0F, 0.0F, 0.0F, 90.0F}}, null)
        }),
        new Animation("phase1_slash", 1.4F, false, new Bone[]{
                new Bone("arm_r", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.6F, -110.0F, 0.0F, 0.0F}, {1.05F, 0.0F, 0.0F, 0.0F}, {1.4F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("phase2", null, null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}}),
                new Bone("phase2_halo", null, null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}})
        }),
        new Animation("phase1_aoe", 3.8F, false, new Bone[]{
                new Bone("arm_l", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.5F, -180.0F, 0.0F, -35.0F}, {0.9F, -180.0F, 0.0F, -23.0F}, {1.3F, -180.0F, 0.0F, -47.0F}, {1.7F, -180.0F, 0.0F, -23.0F}, {2.1F, -180.0F, 0.0F, -47.0F}, {2.5F, -180.0F, 0.0F, -35.0F}, {3.3F, 0.0F, 0.0F, 0.0F}, {3.8F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("arm_r", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.5F, -180.0F, 0.0F, 35.0F}, {0.9F, -180.0F, 0.0F, 47.0F}, {1.3F, -180.0F, 0.0F, 23.0F}, {1.7F, -180.0F, 0.0F, 47.0F}, {2.1F, -180.0F, 0.0F, 23.0F}, {2.5F, -180.0F, 0.0F, 35.0F}, {3.3F, 0.0F, 0.0F, 0.0F}, {3.8F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("phase2", null, null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}}),
                new Bone("phase2_halo", null, null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}})
        }),
        new Animation("phase2_attack", 1.4F, false, new Bone[]{
                new Bone("arm_r", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.25F, -110.0F, 0.0F, 0.0F}, {0.45F, 0.0F, 0.0F, 0.0F}, {0.65F, 0.0F, 0.0F, 0.0F}, {1.4F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("arm_l", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.4F, 0.0F, 0.0F, 0.0F}}, null),
                new Bone("phase2", null, null, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}}),
                new Bone("phase2_halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.4F, 0.0F, 0.0F, 42.0F}}, null),
                new Bone("halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.4F, 0.0F, 0.0F, 42.0F}}, null)
        }),
        new Animation("phase2_cast_windup", 2.4F, false, new Bone[]{
                new Bone("arm_l", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.0F, -110.0F, 0.0F, 0.0F}, {2.4F, -110.0F, 0.0F, 0.0F}}, null),
                new Bone("arm_r", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.0F, -110.0F, 0.0F, 0.0F}, {2.4F, -110.0F, 0.0F, 0.0F}}, null),
                new Bone("body", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.2F, 0.0F, 0.0F, 0.0F}, {1.5F, 4.0F, 0.0F, 0.0F}, {2.4F, 4.0F, 0.0F, 0.0F}}, null),
                new Bone("head", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.5F, -4.0F, 0.0F, 0.0F}, {2.4F, -4.0F, 0.0F, 0.0F}}, null),
                new Bone("robe", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.2F, 0.0F, 0.0F, 0.0F}, {1.5F, 8.0F, 0.0F, 0.0F}, {2.4F, 12.0F, 0.0F, 0.0F}}, null),
                new Bone("core", null, null, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}, {1.2F, 1.0F, 1.0F, 1.0F}, {1.8F, 1.45F, 1.45F, 1.45F}, {2.4F, 1.45F, 1.45F, 1.45F}}),
                new Bone("halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {2.4F, 0.0F, 0.0F, 72.0F}}, null),
                new Bone("phase2_halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {2.4F, 0.0F, 0.0F, 72.0F}}, null),
                new Bone("phase2", null, null, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}})
        })
        ,
        new Animation("death_exit", 2.0F, false, new Bone[]{
                new Bone("body", new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, 0.0F, 0.0F, 0.0F}, {0.8F, 0.0F, -2.0F, 0.0F}, {1.4F, 0.0F, -6.0F, 0.0F}, {2.0F, 0.0F, -12.0F, 0.0F}}, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, -6.0F, 0.0F, 0.0F}, {0.8F, 12.0F, 0.0F, 4.0F}, {1.4F, 28.0F, 0.0F, 8.0F}, {2.0F, 45.0F, 0.0F, 12.0F}}, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}, {0.8F, 1.0F, 1.0F, 1.0F}, {1.4F, 1.0F, 0.92F, 1.0F}, {2.0F, 0.9F, 0.8F, 0.9F}}),
                new Bone("head", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.4F, 8.0F, 0.0F, 0.0F}, {1.0F, 25.0F, 0.0F, 4.0F}, {2.0F, 45.0F, 0.0F, 8.0F}}, null),
                new Bone("arm_l", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.4F, -20.0F, 0.0F, -20.0F}, {1.0F, 30.0F, 0.0F, -50.0F}, {2.0F, 50.0F, 0.0F, -35.0F}}, null),
                new Bone("arm_r", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.4F, -20.0F, 0.0F, 20.0F}, {1.0F, 30.0F, 0.0F, 50.0F}, {2.0F, 50.0F, 0.0F, 35.0F}}, null),
                new Bone("hand_l", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.0F, 12.0F, 0.0F, -8.0F}, {2.0F, 25.0F, 0.0F, -12.0F}}, null),
                new Bone("hand_r", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.0F, 12.0F, 0.0F, 8.0F}, {2.0F, 25.0F, 0.0F, 12.0F}}, null),
                new Bone("pauldron_l", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.0F, 10.0F, 0.0F, -12.0F}, {2.0F, 25.0F, 0.0F, -18.0F}}, null),
                new Bone("pauldron_r", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.0F, 10.0F, 0.0F, 12.0F}, {2.0F, 25.0F, 0.0F, 18.0F}}, null),
                new Bone("robe", new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.0F, 0.0F, 4.0F, 0.0F}, {2.0F, 0.0F, 10.0F, 0.0F}}, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.0F, 0.0F, 0.0F, 4.0F}, {2.0F, 0.0F, 0.0F, 8.0F}}, null),
                new Bone("chain", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.0F, 0.0F, -4.0F, 8.0F}, {2.0F, 0.0F, -8.0F, 12.0F}}, null),
                new Bone("crown", new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.0F, 0.0F, -4.0F, 0.0F}, {2.0F, 0.0F, -10.0F, 0.0F}}, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.0F, 0.0F, 0.0F, 15.0F}, {2.0F, 0.0F, 0.0F, 30.0F}}, null),
                new Bone("orb", new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.4F, 0.0F, 4.0F, -4.0F}, {1.0F, 0.0F, -4.0F, -8.0F}, {2.0F, 0.0F, -8.0F, -12.0F}}, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.0F, 0.0F, 45.0F, 0.0F}, {2.0F, 0.0F, 90.0F, 0.0F}}, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}, {0.4F, 1.2F, 1.2F, 1.2F}, {1.0F, 0.5F, 0.5F, 0.5F}, {2.0F, 0.0F, 0.0F, 0.0F}}),
                new Bone("core", null, null, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}, {0.4F, 1.2F, 1.2F, 1.2F}, {1.0F, 0.4F, 0.4F, 0.4F}, {2.0F, 0.0F, 0.0F, 0.0F}}),
                new Bone("halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {0.4F, 0.0F, 0.0F, 15.0F}, {1.2F, 0.0F, 90.0F, 45.0F}, {2.0F, 0.0F, 180.0F, 90.0F}}, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}, {0.4F, 1.15F, 1.15F, 1.15F}, {1.2F, 0.4F, 0.4F, 0.4F}, {2.0F, 0.0F, 0.0F, 0.0F}}),
                new Bone("phase2_halo", null, new float[][]{{0.0F, 0.0F, 0.0F, 0.0F}, {1.0F, 0.0F, 45.0F, 0.0F}, {2.0F, 0.0F, 180.0F, 45.0F}}, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}, {1.0F, 0.4F, 0.4F, 0.4F}, {2.0F, 0.0F, 0.0F, 0.0F}}),
                new Bone("phase2", null, null, new float[][]{{0.0F, 1.0F, 1.0F, 1.0F}, {1.0F, 1.0F, 1.0F, 1.0F}, {2.0F, 0.0F, 0.0F, 0.0F}})
        })

    };

    private YouMingBossAnimations() {
    }

    public static int index(String name) {
        for (int i = 0; i < ALL.length; i++) {
            if (ALL[i].name().equals(name)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Unknown youming boss animation: " + name);
    }

    public static Animation get(int index) {
        return index >= 0 && index < ALL.length ? ALL[index] : null;
    }

    public static int ticks(int index) {
        return Math.round(ALL[index].length() * 20.0F);
    }
}