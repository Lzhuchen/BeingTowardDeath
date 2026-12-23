package com.zhuchen.beingtowarddeath.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

/**
 * 幽冥盔甲穿戴时使用的自定义人形模型。
 *
 * <p>几何来自 {@code assets/beingtowarddeath/armor_models/youming_<部位>.json}（由
 * Nether_Equipment 导出的防具模型烘焙为部件局部坐标的四边形），本身不包含任何原版方块；
 * 七个标准部件（head + hat、body、左右手、左右腿）全部存在，骨骼位置与原版人形模型一致，
 * 因此 {@link HumanoidModel#setupAnim} 的行走、潜行、骑乘、游泳等动画可直接套用。
 * 每个四边形被包装为一个仅含单面的 {@link ModelPart.Cube}，顶点与 UV 直接取自烘焙数据。
 */
public class YoumingArmorModel extends HumanoidModel<HumanoidRenderState> {
    /** 人形模型部件的标准初始位置（与原版盔甲模型一致，setupAnim 每帧会重置为此值）。 */
    private static final Map<String, PartPose> STANDARD_POSES = Map.of(
            "head", PartPose.offset(0.0F, 0.0F, 0.0F),
            "hat", PartPose.ZERO,
            "body", PartPose.offset(0.0F, 0.0F, 0.0F),
            "right_arm", PartPose.offset(-5.0F, 2.0F, 0.0F),
            "left_arm", PartPose.offset(5.0F, 2.0F, 0.0F),
            "right_leg", PartPose.offset(-1.9F, 12.0F, 0.0F),
            "left_leg", PartPose.offset(1.9F, 12.0F, 0.0F));

    private YoumingArmorModel(ModelPart root) {
        super(root);
    }

    /** 由烘焙 JSON 构建模型：{@code {"piece": ..., "parts": {部件名: [四边形, ...]}}}。 */
    public static YoumingArmorModel fromJson(JsonObject json) {
        JsonObject parts = json.getAsJsonObject("parts");
        ModelPart hat = createPart(null, STANDARD_POSES.get("hat"));
        ModelPart head = createPart(parts.getAsJsonArray("head"), STANDARD_POSES.get("head"), Map.of("hat", hat));
        ModelPart body = createPart(parts.getAsJsonArray("body"), STANDARD_POSES.get("body"));
        ModelPart rightArm = createPart(parts.getAsJsonArray("right_arm"), STANDARD_POSES.get("right_arm"));
        ModelPart leftArm = createPart(parts.getAsJsonArray("left_arm"), STANDARD_POSES.get("left_arm"));
        ModelPart rightLeg = createPart(parts.getAsJsonArray("right_leg"), STANDARD_POSES.get("right_leg"));
        ModelPart leftLeg = createPart(parts.getAsJsonArray("left_leg"), STANDARD_POSES.get("left_leg"));
        Map<String, ModelPart> children = new HashMap<>();
        children.put("head", head);
        children.put("body", body);
        children.put("right_arm", rightArm);
        children.put("left_arm", leftArm);
        children.put("right_leg", rightLeg);
        children.put("left_leg", leftLeg);
        ModelPart root = new ModelPart(List.of(), children);
        root.setInitialPose(PartPose.ZERO);
        root.loadPose(PartPose.ZERO);
        return new YoumingArmorModel(root);
    }

    private static ModelPart createPart(JsonArray polygons, PartPose pose) {
        return createPart(polygons, pose, Map.of());
    }

    private static ModelPart createPart(JsonArray polygons, PartPose pose, Map<String, ModelPart> children) {
        List<ModelPart.Cube> cubes = new ArrayList<>();
        if (polygons != null) {
            for (JsonElement element : polygons) {
                cubes.add(createCube(element.getAsJsonArray()));
            }
        }
        ModelPart part = new ModelPart(cubes, children);
        part.setInitialPose(pose);
        part.loadPose(pose);
        return part;
    }

    /** 一个四边形 = [x,y,z,u,v]×4 + [nx,ny,nz]，坐标单位为 1/16 方块。 */
    private static ModelPart.Cube createCube(JsonArray polygon) {
        float[] values = new float[23];
        for (int i = 0; i < values.length; i++) {
            values[i] = polygon.get(i).getAsFloat();
        }
        Vector3f normal = new Vector3f(values[20], values[21], values[22]);
        if (normal.lengthSquared() > 1.0E-12F) {
            normal.normalize();
        } else {
            normal.set(0.0F, 1.0F, 0.0F);
        }
        ModelPart.Cube cube = new ModelPart.Cube(0, 0, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, false, 64.0F, 64.0F, EnumSet.of(dominantDirection(normal)));
        ModelPart.Vertex[] vertices = new ModelPart.Vertex[4];
        for (int i = 0; i < 4; i++) {
            int base = i * 5;
            vertices[i] = new ModelPart.Vertex(values[base], values[base + 1], values[base + 2],
                    values[base + 3], values[base + 4]);
        }
        cube.polygons[0] = new ModelPart.Polygon(vertices, normal);
        return cube;
    }

    /** 单面 Cube 只需要一个占位方向，实际多边形随后被整体覆写。 */
    private static Direction dominantDirection(Vector3f normal) {
        float x = Math.abs(normal.x());
        float y = Math.abs(normal.y());
        float z = Math.abs(normal.z());
        if (y >= x && y >= z) {
            return normal.y() >= 0.0F ? Direction.UP : Direction.DOWN;
        }
        if (z >= x) {
            return normal.z() >= 0.0F ? Direction.SOUTH : Direction.NORTH;
        }
        return normal.x() >= 0.0F ? Direction.EAST : Direction.WEST;
    }
}
