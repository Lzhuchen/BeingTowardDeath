package com.zhuchen.beingtowarddeath.client;

import com.zhuchen.beingtowarddeath.BeingTowardDeath;
import com.zhuchen.beingtowarddeath.YouMingBossAnimations;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/**
 * 幽冥之主模型。几何与动画由 幽冥之主.java / 幽冥之主.animation.json（Blockbench 5.1.4 导出）生成。
 *
 * <p>导出数据已是 Minecraft 坐标（y 向下），因此位移直接取 y 的反向，旋转按 Y 轴镜像映射：
 * xRot = json.x、yRot = -json.y、zRot = -json.z；位移为 (x, -y, z)；缩放保持不变。
 */
public class YouMingBossModel extends EntityModel<YouMingBossRenderState> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(BeingTowardDeath.MOD_ID, "youming_boss"), "main");

    private static final int HALO_SPIN = YouMingBossAnimations.index("halo_spin");

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart phase2;
    private final ModelPart phase2_halo;
    private final Map<String, ModelPart> parts = new HashMap<>();

    public YouMingBossModel(ModelPart root) {
        super(root);
        ModelPart model = root.getChild("root");
        this.body = model.getChild("body");
        this.head = this.body.getChild("head");
        ModelPart crown = this.head.getChild("crown");
        ModelPart halo = this.head.getChild("halo");
        ModelPart core = this.body.getChild("core");
        ModelPart pauldronL = this.body.getChild("pauldron_l");
        ModelPart pauldronR = this.body.getChild("pauldron_r");
        ModelPart armL = this.body.getChild("arm_l");
        ModelPart handL = armL.getChild("hand_l");
        ModelPart armR = this.body.getChild("arm_r");
        ModelPart handR = armR.getChild("hand_r");
        ModelPart robe = this.body.getChild("robe");
        ModelPart chain = this.body.getChild("chain");
        ModelPart orb = model.getChild("orb");
        this.phase2 = model.getChild("phase2");
        this.phase2_halo = model.getChild("phase2_halo");
        this.parts.put("body", this.body);
        this.parts.put("head", this.head);
        this.parts.put("crown", crown);
        this.parts.put("halo", halo);
        this.parts.put("core", core);
        this.parts.put("pauldron_l", pauldronL);
        this.parts.put("pauldron_r", pauldronR);
        this.parts.put("arm_l", armL);
        this.parts.put("hand_l", handL);
        this.parts.put("arm_r", armR);
        this.parts.put("hand_r", handR);
        this.parts.put("robe", robe);
        this.parts.put("chain", chain);
        this.parts.put("orb", orb);
        this.parts.put("phase2", this.phase2);
        this.parts.put("phase2_halo", this.phase2_halo);
    }
	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create().texOffs(120, 0).addBox(9.0F, -36.0F, -6.0F, 2.0F, 2.0F, 2.0F)
		.texOffs(120, 0).addBox(-11.0F, -32.0F, -5.0F, 2.0F, 2.0F, 2.0F)
		.texOffs(120, 0).addBox(1.0F, -42.0F, 6.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -6.0F, -3.0F, 10.0F, 12.0F, 6.0F), PartPose.offset(0.0F, -34.0F, 0.0F));

		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 40).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F)
		.texOffs(0, 60).addBox(-2.5F, -1.5F, -4.5F, 2.0F, 2.0F, 0.5F)
		.texOffs(0, 60).addBox(0.5F, -1.5F, -4.5F, 2.0F, 2.0F, 0.5F), PartPose.offset(0.0F, -10.0F, 0.0F));

		PartDefinition crown = head.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(0, 70).addBox(-5.0F, -2.0F, -5.0F, 10.0F, 2.0F, 10.0F)
		.texOffs(20, 70).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 5.0F, 1.0F)
		.texOffs(20, 70).addBox(3.0F, -5.0F, -4.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(20, 70).addBox(-4.0F, -4.0F, -4.5F, 1.0F, 2.0F, 1.0F)
		.texOffs(20, 70).addBox(4.5F, -5.0F, -1.0F, 1.0F, 3.0F, 1.0F)
		.texOffs(20, 70).addBox(-5.5F, -6.0F, -1.0F, 1.0F, 4.0F, 1.0F)
		.texOffs(20, 70).addBox(-0.5F, -6.0F, -6.0F, 1.0F, 4.0F, 0.5F), PartPose.offset(0.0F, -4.0F, 0.0F));

		PartDefinition halo = head.addOrReplaceChild("halo", CubeListBuilder.create().texOffs(100, 0).addBox(-9.5F, -1.5F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 0).addBox(-8.5F, -6.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 0).addBox(-5.0F, -9.5F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 0).addBox(-0.5F, -10.5F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 0).addBox(4.0F, -9.5F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 0).addBox(7.5F, -6.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 0).addBox(8.5F, -1.5F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 0).addBox(7.5F, 3.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 0).addBox(4.0F, 6.5F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 0).addBox(-0.5F, 7.5F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 0).addBox(-5.0F, 6.5F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 0).addBox(-8.5F, 3.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 30).addBox(-9.0F, -4.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 30).addBox(-7.0F, -8.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 30).addBox(-3.0F, -10.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 30).addBox(2.0F, -10.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 30).addBox(6.0F, -8.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 30).addBox(8.0F, -4.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 30).addBox(8.0F, 1.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 30).addBox(6.0F, 5.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 30).addBox(2.0F, 7.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 30).addBox(-3.0F, 7.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 30).addBox(-7.0F, 5.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 30).addBox(-9.0F, 1.0F, -0.5F, 1.0F, 3.0F, 1.0F)
		.texOffs(100, 30).addBox(-9.5F, -1.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-9.0F, -4.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-7.5F, -6.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-6.0F, -7.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-4.0F, -9.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-1.5F, -9.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(0.5F, -9.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(3.0F, -9.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(5.0F, -7.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(6.5F, -6.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(8.0F, -4.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(8.5F, -1.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(8.5F, 0.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(8.0F, 3.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(6.5F, 5.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(5.0F, 6.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(3.0F, 8.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(0.5F, 8.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-1.5F, 8.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-4.0F, 8.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-6.0F, 6.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-7.5F, 5.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-9.0F, 3.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-9.5F, 0.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-7.5F, -2.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-6.5F, -4.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-4.5F, -6.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-2.0F, -7.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(1.0F, -7.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(3.5F, -6.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(5.5F, -4.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(6.5F, -2.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(6.5F, 1.0F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(5.5F, 3.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(3.5F, 5.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(1.0F, 6.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-2.0F, 6.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-4.5F, 5.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-6.5F, 3.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 30).addBox(-7.5F, 1.0F, -0.5F, 1.0F, 1.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 6.0F));

		PartDefinition core = body.addOrReplaceChild("core", CubeListBuilder.create().texOffs(40, 0).addBox(-2.0F, -2.0F, -3.5F, 4.0F, 4.0F, 0.5F)
		.texOffs(96, 0).addBox(-0.5F, -3.5F, -3.9F, 1.0F, 1.0F, 0.4F)
		.texOffs(96, 0).addBox(-0.5F, 2.0F, -3.9F, 1.0F, 1.0F, 0.4F)
		.texOffs(96, 0).addBox(1.5F, -0.5F, -3.9F, 1.0F, 1.0F, 0.4F)
		.texOffs(96, 0).addBox(-2.5F, -0.5F, -3.9F, 1.0F, 1.0F, 0.4F)
		.texOffs(96, 0).addBox(0.9F, -2.1F, -3.9F, 1.0F, 1.0F, 0.4F)
		.texOffs(96, 0).addBox(-2.4F, 1.1F, -3.9F, 1.0F, 1.0F, 0.4F), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition pauldron_l = body.addOrReplaceChild("pauldron_l", CubeListBuilder.create().texOffs(40, 40).addBox(-6.0F, -1.0F, -3.5F, 6.0F, 3.0F, 7.0F)
		.texOffs(64, 20).addBox(-4.0F, -5.0F, -1.0F, 1.0F, 4.0F, 1.0F)
		.texOffs(64, 20).addBox(-5.8F, -3.0F, 1.0F, 0.8F, 3.0F, 0.8F)
		.texOffs(96, 40).addBox(-7.0F, -3.0F, -4.0F, 8.0F, 2.0F, 8.0F)
		.texOffs(96, 40).addBox(-7.0F, -1.0F, -4.5F, 3.0F, 5.0F, 9.0F), PartPose.offset(-5.0F, -6.0F, 0.0F));

		PartDefinition pauldron_r = body.addOrReplaceChild("pauldron_r", CubeListBuilder.create().texOffs(40, 50).addBox(0.0F, -2.0F, -2.5F, 4.0F, 3.0F, 5.0F)
		.texOffs(96, 50).addBox(-1.0F, -2.0F, -3.0F, 6.0F, 2.0F, 6.0F)
		.texOffs(96, 50).addBox(3.0F, 0.0F, -4.0F, 2.0F, 4.0F, 8.0F), PartPose.offset(5.0F, -6.0F, 0.0F));

		PartDefinition arm_l = body.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(60, 40).addBox(-2.0F, 0.0F, -1.0F, 2.0F, 18.0F, 2.0F)
		.texOffs(96, 60).addBox(-2.5F, 11.5F, -1.5F, 3.0F, 1.0F, 3.0F), PartPose.offset(-7.0F, -6.0F, 0.0F));

		PartDefinition hand_l = arm_l.addOrReplaceChild("hand_l", CubeListBuilder.create().texOffs(60, 60).addBox(-1.5F, -3.0F, -1.5F, 3.0F, 3.0F, 3.0F)
		.texOffs(64, 0).addBox(0.5F, 0.0F, -1.0F, 0.9F, 2.5F, 0.9F)
		.texOffs(64, 0).addBox(-0.25F, 0.0F, -1.0F, 0.9F, 2.5F, 0.9F)
		.texOffs(64, 0).addBox(-1.0F, 0.0F, -1.0F, 0.9F, 2.5F, 0.9F)
		.texOffs(64, 0).addBox(-1.75F, 0.0F, -1.0F, 0.9F, 2.5F, 0.9F)
		.texOffs(96, 60).addBox(-1.0F, -2.5F, -1.5F, 3.0F, 1.0F, 3.0F), PartPose.offset(-1.5F, 21.0F, 0.0F));

		PartDefinition arm_r = body.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(60, 40).addBox(0.0F, 0.0F, -1.0F, 2.0F, 18.0F, 2.0F)
		.texOffs(96, 60).addBox(-0.5F, 11.5F, -1.5F, 3.0F, 1.0F, 3.0F), PartPose.offset(7.0F, -6.0F, 0.0F));

		PartDefinition hand_r = arm_r.addOrReplaceChild("hand_r", CubeListBuilder.create().texOffs(60, 60).addBox(-1.0F, 0.0F, -2.0F, 3.0F, 3.0F, 3.0F)
		.texOffs(64, 0).addBox(0.7F, 3.0F, -1.5F, 0.9F, 2.5F, 0.9F)
		.texOffs(64, 0).addBox(-0.05F, 3.0F, -1.5F, 0.9F, 2.5F, 0.9F)
		.texOffs(64, 0).addBox(-0.8F, 3.0F, -1.5F, 0.9F, 2.5F, 0.9F)
		.texOffs(64, 0).addBox(-1.55F, 3.0F, -1.5F, 0.9F, 2.5F, 0.9F)
		.texOffs(96, 60).addBox(-1.0F, 0.5F, -2.2F, 3.0F, 1.0F, 3.4F), PartPose.offset(2.5F, 18.0F, 0.0F));

		PartDefinition robe = body.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(0, 80).addBox(-5.0F, 0.0F, -3.5F, 10.0F, 20.0F, 1.0F)
		.texOffs(40, 80).addBox(-5.0F, 0.0F, 2.5F, 10.0F, 22.0F, 1.0F)
		.texOffs(80, 80).addBox(5.0F, 18.0F, -2.5F, 1.0F, 6.0F, 1.0F)
		.texOffs(80, 80).addBox(-6.0F, 18.0F, -2.5F, 1.0F, 6.0F, 1.0F)
		.texOffs(80, 80).addBox(5.0F, 19.0F, 3.5F, 1.0F, 6.0F, 1.0F)
		.texOffs(80, 80).addBox(-6.0F, 19.0F, 3.5F, 1.0F, 6.0F, 1.0F)
		.texOffs(96, 80).addBox(1.0F, 21.0F, -2.5F, 2.0F, 3.0F, 1.0F)
		.texOffs(96, 80).addBox(-3.0F, 21.0F, -2.5F, 2.0F, 3.0F, 1.0F)
		.texOffs(0, 100).addBox(5.0F, 14.0F, -3.5F, 4.0F, 8.0F, 1.0F)
		.texOffs(0, 100).addBox(-9.0F, 14.0F, -3.5F, 4.0F, 8.0F, 1.0F)
		.texOffs(40, 100).addBox(5.0F, 14.0F, 2.5F, 4.0F, 8.0F, 1.0F)
		.texOffs(40, 100).addBox(-9.0F, 14.0F, 2.5F, 4.0F, 8.0F, 1.0F)
		.texOffs(80, 100).addBox(9.0F, 20.0F, -2.0F, 1.0F, 6.0F, 1.0F)
		.texOffs(80, 100).addBox(-10.0F, 20.0F, -2.0F, 1.0F, 6.0F, 1.0F)
		.texOffs(80, 100).addBox(7.0F, 22.0F, -2.8F, 2.0F, 6.0F, 0.6F)
		.texOffs(80, 100).addBox(7.0F, 21.0F, 2.2F, 2.0F, 6.0F, 0.6F)
		.texOffs(80, 100).addBox(4.0F, 20.0F, -2.8F, 2.0F, 6.0F, 0.6F)
		.texOffs(80, 100).addBox(4.0F, 19.0F, 2.2F, 2.0F, 6.0F, 0.6F)
		.texOffs(80, 100).addBox(1.0F, 22.0F, -2.8F, 2.0F, 6.0F, 0.6F)
		.texOffs(80, 100).addBox(1.0F, 21.0F, 2.2F, 2.0F, 6.0F, 0.6F)
		.texOffs(80, 100).addBox(-2.0F, 20.0F, -2.8F, 2.0F, 6.0F, 0.6F)
		.texOffs(80, 100).addBox(-2.0F, 19.0F, 2.2F, 2.0F, 6.0F, 0.6F)
		.texOffs(80, 100).addBox(-5.0F, 22.0F, -2.8F, 2.0F, 6.0F, 0.6F)
		.texOffs(80, 100).addBox(-5.0F, 21.0F, 2.2F, 2.0F, 6.0F, 0.6F)
		.texOffs(80, 100).addBox(-8.0F, 20.0F, -2.8F, 2.0F, 6.0F, 0.6F)
		.texOffs(80, 100).addBox(-8.0F, 19.0F, 2.2F, 2.0F, 6.0F, 0.6F), PartPose.offset(0.0F, 6.0F, 0.0F));

		PartDefinition chain = body.addOrReplaceChild("chain", CubeListBuilder.create().texOffs(100, 20).addBox(6.0F, 7.0F, -3.5F, 1.0F, 2.0F, 1.0F)
		.texOffs(100, 20).addBox(6.0F, 9.0F, -3.5F, 1.0F, 2.0F, 1.0F)
		.texOffs(100, 20).addBox(6.0F, 11.0F, -3.5F, 1.0F, 2.0F, 1.0F)
		.texOffs(100, 20).addBox(6.0F, 13.0F, -3.5F, 1.0F, 2.0F, 1.0F)
		.texOffs(120, 0).addBox(5.5F, 16.0F, -4.0F, 2.0F, 2.0F, 2.0F)
		.texOffs(100, 20).addBox(-7.0F, 7.0F, -3.5F, 1.0F, 2.0F, 1.0F)
		.texOffs(100, 20).addBox(-7.0F, 9.0F, -3.5F, 1.0F, 2.0F, 1.0F)
		.texOffs(100, 20).addBox(-7.0F, 11.0F, -3.5F, 1.0F, 2.0F, 1.0F)
		.texOffs(100, 20).addBox(-7.0F, 13.0F, -3.5F, 1.0F, 2.0F, 1.0F)
		.texOffs(120, 0).addBox(-7.5F, 16.0F, -4.0F, 2.0F, 2.0F, 2.0F)
		.texOffs(100, 20).addBox(-0.5F, 7.0F, -4.5F, 1.0F, 2.0F, 1.0F)
		.texOffs(100, 20).addBox(-0.5F, 9.0F, -4.5F, 1.0F, 2.0F, 1.0F)
		.texOffs(100, 20).addBox(-0.5F, 11.0F, -4.5F, 1.0F, 2.0F, 1.0F)
		.texOffs(100, 20).addBox(-0.5F, 13.0F, -4.5F, 1.0F, 2.0F, 1.0F)
		.texOffs(120, 0).addBox(-1.0F, 16.0F, -5.0F, 2.0F, 2.0F, 2.0F)
		.texOffs(64, 20).addBox(3.5F, 4.0F, -3.7F, 1.0F, 2.0F, 0.4F)
		.texOffs(64, 20).addBox(2.4F, 1.8F, -3.7F, 1.0F, 2.0F, 0.4F)
		.texOffs(64, 20).addBox(-4.5F, 4.0F, -3.7F, 1.0F, 2.0F, 0.4F)
		.texOffs(64, 20).addBox(-3.4F, 1.8F, -3.7F, 1.0F, 2.0F, 0.4F)
		.texOffs(64, 20).addBox(-0.5F, 2.5F, -3.8F, 1.0F, 1.5F, 0.4F)
		.texOffs(64, 20).addBox(-0.5F, 5.0F, -3.8F, 1.0F, 1.5F, 0.4F)
		.texOffs(64, 20).addBox(-0.5F, 7.5F, -3.8F, 1.0F, 1.5F, 0.4F)
		.texOffs(64, 20).addBox(-0.5F, 10.0F, -3.8F, 1.0F, 1.5F, 0.4F)
		.texOffs(120, 0).addBox(-1.2F, 14.0F, -4.0F, 2.4F, 3.0F, 1.2F)
		.texOffs(64, 20).addBox(4.0F, -2.5F, -3.8F, 1.0F, 1.0F, 0.4F)
		.texOffs(64, 20).addBox(1.8F, -0.1F, -3.8F, 1.0F, 1.0F, 0.4F)
		.texOffs(64, 20).addBox(-0.4F, 2.3F, -3.8F, 1.0F, 1.0F, 0.4F)
		.texOffs(64, 20).addBox(-2.6F, 4.7F, -3.8F, 1.0F, 1.0F, 0.4F)
		.texOffs(64, 20).addBox(-4.8F, 7.1F, -3.8F, 1.0F, 1.0F, 0.4F), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition orb = root.addOrReplaceChild("orb", CubeListBuilder.create().texOffs(80, 40).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F), PartPose.offset(-8.5F, -25.0F, 0.0F));

		PartDefinition phase2 = root.addOrReplaceChild("phase2", CubeListBuilder.create().texOffs(64, 20).addBox(-7.5F, -20.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(-10.0F, -20.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(-5.5F, -25.5F, 4.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(-7.0F, -25.5F, 6.0F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(-0.5F, -30.5F, 6.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(-0.5F, -30.5F, 9.0F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(4.5F, -20.5F, 4.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(6.0F, -20.5F, 6.0F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(6.5F, -25.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(9.0F, -25.5F, -0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(4.5F, -30.5F, -5.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(6.0F, -30.5F, -7.0F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(-0.5F, -20.5F, -7.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(-0.5F, -20.5F, -10.0F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(-5.5F, -25.5F, -5.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(64, 20).addBox(-7.0F, -25.5F, -7.0F, 1.0F, 1.0F, 1.0F)
		.texOffs(120, 0).addBox(-16.0F, -26.0F, -1.0F, 2.0F, 2.0F, 2.0F)
		.texOffs(120, 0).addBox(-9.0F, -32.0F, 12.0F, 2.0F, 2.0F, 2.0F)
		.texOffs(120, 0).addBox(6.0F, -26.0F, 12.0F, 2.0F, 2.0F, 2.0F)
		.texOffs(120, 0).addBox(14.0F, -32.0F, -1.0F, 2.0F, 2.0F, 2.0F)
		.texOffs(120, 0).addBox(7.0F, -26.0F, -14.0F, 2.0F, 2.0F, 2.0F)
		.texOffs(120, 0).addBox(-9.0F, -32.0F, -14.0F, 2.0F, 2.0F, 2.0F)
		.texOffs(20, 70).addBox(-5.25F, -58.0F, 1.75F, 1.5F, 2.0F, 1.5F)
		.texOffs(20, 70).addBox(-0.75F, -58.0F, 4.25F, 1.5F, 2.0F, 1.5F)
		.texOffs(20, 70).addBox(3.75F, -58.0F, 1.75F, 1.5F, 2.0F, 1.5F)
		.texOffs(20, 70).addBox(3.75F, -58.0F, -3.25F, 1.5F, 2.0F, 1.5F)
		.texOffs(20, 70).addBox(-0.75F, -58.0F, -5.75F, 1.5F, 2.0F, 1.5F)
		.texOffs(20, 70).addBox(-5.25F, -58.0F, -3.25F, 1.5F, 2.0F, 1.5F)
		.texOffs(96, 0).addBox(-2.5F, -35.5F, -3.9F, 5.0F, 4.0F, 0.3F)
		.texOffs(100, 30).addBox(-15.0F, -0.5F, -1.0F, 2.0F, 0.5F, 2.0F)
		.texOffs(100, 30).addBox(-13.0F, -0.5F, 6.0F, 2.0F, 0.5F, 2.0F)
		.texOffs(100, 30).addBox(-8.0F, -0.5F, 11.0F, 2.0F, 0.5F, 2.0F)
		.texOffs(100, 30).addBox(-1.0F, -0.5F, 13.0F, 2.0F, 0.5F, 2.0F)
		.texOffs(100, 30).addBox(6.0F, -0.5F, 11.0F, 2.0F, 0.5F, 2.0F)
		.texOffs(100, 30).addBox(11.0F, -0.5F, 6.0F, 2.0F, 0.5F, 2.0F)
		.texOffs(100, 30).addBox(13.0F, -0.5F, -1.0F, 2.0F, 0.5F, 2.0F)
		.texOffs(100, 30).addBox(11.0F, -0.5F, -8.0F, 2.0F, 0.5F, 2.0F)
		.texOffs(100, 30).addBox(6.0F, -0.5F, -13.0F, 2.0F, 0.5F, 2.0F)
		.texOffs(100, 30).addBox(-1.0F, -0.5F, -15.0F, 2.0F, 0.5F, 2.0F)
		.texOffs(100, 30).addBox(-8.0F, -0.5F, -13.0F, 2.0F, 0.5F, 2.0F)
		.texOffs(100, 30).addBox(-13.0F, -0.5F, -8.0F, 2.0F, 0.5F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition phase2_halo = root.addOrReplaceChild("phase2_halo", CubeListBuilder.create().texOffs(100, 60).addBox(-13.5F, -2.0F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(-12.5F, -5.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(-11.0F, -8.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(-8.5F, -11.0F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(-5.5F, -12.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(-2.0F, -13.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(1.0F, -13.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(4.5F, -12.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(7.5F, -11.0F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(10.0F, -8.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(11.5F, -5.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(12.5F, -2.0F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(12.5F, 1.0F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(11.5F, 4.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(10.0F, 7.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(7.5F, 10.0F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(4.5F, 11.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(1.0F, 12.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(-2.0F, 12.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(-5.5F, 11.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(-8.5F, 10.0F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(-11.0F, 7.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(-12.5F, 4.5F, 0.5F, 1.0F, 1.0F, 1.0F)
		.texOffs(100, 60).addBox(-13.5F, 1.0F, 0.5F, 1.0F, 1.0F, 1.0F), PartPose.offset(0.0F, -44.0F, 6.0F));

		return LayerDefinition.create(meshdefinition, 128, 128);
	}

    @Override
    public void setupAnim(YouMingBossRenderState state) {
        super.setupAnim(state);
        for (ModelPart part : this.parts.values()) {
            part.resetPose();
        }
        apply(YouMingBossAnimations.get(state.animation), state.animationTime, false);
        apply(YouMingBossAnimations.get(HALO_SPIN), state.ageInTicks / 20.0F, true);
        this.phase2.visible = state.phase2;
        this.phase2_halo.visible = state.phase2;
        this.head.yRot += state.yRot * Mth.DEG_TO_RAD;
        this.head.xRot += state.xRot * Mth.DEG_TO_RAD;
    }

    /**
     * 按时间应用动画。additive 为 true 时旋转叠加到当前姿态上（用于持续旋转的光轮）。
     */
    private void apply(YouMingBossAnimations.Animation animation, float time, boolean additive) {
        if (animation == null) {
            return;
        }
        for (YouMingBossAnimations.Bone bone : animation.bones()) {
            ModelPart part = this.parts.get(bone.name());
            if (part == null) {
                continue;
            }
            if (bone.pos() != null) {
                float[] v = sample(bone.pos(), time, animation);
                part.x += v[0];
                part.y -= v[1];
                part.z += v[2];
            }
            if (bone.rot() != null) {
                float[] v = sample(bone.rot(), time, animation);
                float rx = v[0] * Mth.DEG_TO_RAD;
                float ry = -v[1] * Mth.DEG_TO_RAD;
                float rz = -v[2] * Mth.DEG_TO_RAD;
                if (additive) {
                    part.xRot += rx;
                    part.yRot += ry;
                    part.zRot += rz;
                } else {
                    part.xRot = rx;
                    part.yRot = ry;
                    part.zRot = rz;
                }
            }
            if (bone.scale() != null) {
                float[] v = sample(bone.scale(), time, animation);
                part.xScale = v[0];
                part.yScale = v[1];
                part.zScale = v[2];
            }
        }
    }

    /**
     * 在关键帧之间做线性插值。keys 每项为 {time, x, y, z}。
     */
    private static float[] sample(float[][] keys, float time, YouMingBossAnimations.Animation animation) {
        float t = time;
        if (animation.loop()) {
            t %= animation.length();
            if (t < 0.0F) {
                t += animation.length();
            }
        }
        int last = keys.length - 1;
        if (t <= keys[0][0]) {
            return new float[]{keys[0][1], keys[0][2], keys[0][3]};
        }
        if (t >= keys[last][0]) {
            return new float[]{keys[last][1], keys[last][2], keys[last][3]};
        }
        for (int i = 0; i < last; i++) {
            float t0 = keys[i][0];
            float t1 = keys[i + 1][0];
            if (t >= t0 && t <= t1) {
                float f = (t - t0) / (t1 - t0);
                return new float[]{
                        Mth.lerp(f, keys[i][1], keys[i + 1][1]),
                        Mth.lerp(f, keys[i][2], keys[i + 1][2]),
                        Mth.lerp(f, keys[i][3], keys[i + 1][3])};
            }
        }
        return new float[]{keys[last][1], keys[last][2], keys[last][3]};
    }
}