package com.zhuchen.beingtowarddeath.client;

import com.zhuchen.beingtowarddeath.BeingTowardDeath;
import com.zhuchen.beingtowarddeath.YouMingBossEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/**
 * 幽冥之主渲染器。使用 Blockbench 导出的自定义模型与贴图，并驱动 bbmodel 中的动画。
 */
public class YouMingBossRenderer
        extends MobRenderer<YouMingBossEntity, YouMingBossRenderState, YouMingBossModel> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "textures/entity/youming_boss.png");

    public YouMingBossRenderer(EntityRendererProvider.Context context) {
        super(context, new YouMingBossModel(context.bakeLayer(YouMingBossModel.LAYER_LOCATION)), 1.0F);
    }

    @Override
    public Identifier getTextureLocation(YouMingBossRenderState state) {
        return TEXTURE;
    }

    @Override
    public YouMingBossRenderState createRenderState() {
        return new YouMingBossRenderState();
    }

    /** 取消原版死亡后躺倒；仅保留模组 `death_exit`。 */
    @Override
    protected float getFlipDegrees() {
        return 0.0F;
    }

    @Override
    public void extractRenderState(YouMingBossEntity entity, YouMingBossRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.animation = entity.getAnimation();
        state.animationTime = Math.max(0.0F, (entity.getAnimationTimeTicks() + partialTick) / 20.0F);
        state.phase2 = entity.isPhase2();
        // 取消原版死亡红闪；仅保留普通受伤红闪与模组 death_exit。
        state.hasRedOverlay = entity.hurtTime > 0;
    }
}
