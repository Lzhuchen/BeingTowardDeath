package com.zhuchen.beingtowarddeath.client;

import com.zhuchen.beingtowarddeath.ReturnPortalBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer;
import net.minecraft.client.renderer.blockentity.state.EndPortalRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/** 折跃门材质渲染；不执行原版 End Gateway 传送逻辑。 */
public final class ReturnPortalRenderer
        extends AbstractEndPortalRenderer<ReturnPortalBlockEntity, EndPortalRenderState> {
    @Override
    public EndPortalRenderState createRenderState() {
        return new EndPortalRenderState();
    }

    @Override
    public void submit(EndPortalRenderState state, PoseStack poseStack,
                       SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        submitCube(state.facesToShow, RenderTypes.endGateway(), poseStack, submitNodeCollector);
    }
}
