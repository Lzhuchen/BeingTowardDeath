package com.zhuchen.beingtowarddeath.client;

import java.util.Locale;

import com.zhuchen.beingtowarddeath.BeingTowardDeath;
import com.zhuchen.beingtowarddeath.BossConfig;
import com.zhuchen.beingtowarddeath.YoumingArmor;
import com.zhuchen.beingtowarddeath.YoumingData;
import com.zhuchen.beingtowarddeath.YoumingWeapons;

import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.gui.GuiLayer;

/**
 * 幽冥系列客户端 HUD：
 * <ul>
 *   <li>幽冥值条与当前状态（壁垒能量、幽影层数、降临倒计时等），仅在穿戴幽冥装备、手持幽冥武器或幽冥值大于 0 时显示；</li>
 *   <li>幽冥头盔「幽冥洞察」感知标记：普通敌对只显示轮廓/方向提示，精英显示名称与生命值，
 *       Boss 显示名称、生命值与护盾信息；隐身目标只显示特殊轮廓，不解除隐身、不显示任何文字。</li>
 * </ul>
 *
 * <p>仅读取 {@link YoumingData} 同步数据；不修改任何客户端视野或渲染设置。
 */
public final class YoumingHud implements GuiLayer {
    public static final YoumingHud INSTANCE = new YoumingHud();

    private static final int ENERGY_BAR_WIDTH = 120;
    private static final int ENERGY_BAR_HEIGHT = 6;
    private static final int COLOR_BACKGROUND = 0xB0000000;
    private static final int COLOR_ENERGY_LOW = 0xFF3FA9F5;
    private static final int COLOR_ENERGY_HIGH = 0xFF9B5CFF;
    private static final int COLOR_HOSTILE = 0xFFFF5252;
    private static final int COLOR_ELITE = 0xFFFFC040;
    private static final int COLOR_BOSS = 0xFFC060FF;
    private static final int COLOR_INVISIBLE = 0xFF40E0FF;

    private YoumingHud() {
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.options.hideGui) {
            return;
        }
        YoumingData data = player.getData(BeingTowardDeath.YOUMING);
        if (data == null) {
            return;
        }
        renderSense(graphics, minecraft, player, data);
        boolean relevant = data.clampedEnergy() > 0.0D || YoumingArmor.wornPieces(player) > 0
                || YoumingWeapons.isWeapon(player.getMainHandItem())
                || com.zhuchen.beingtowarddeath.ExplosionEquipment.isHammer(player.getMainHandItem());
        if (relevant) {
            renderStatus(graphics, player, data);
        }
    }

    // ------------------------------------------------------------------
    // 幽冥值条与状态
    // ------------------------------------------------------------------

    private void renderStatus(GuiGraphicsExtractor graphics, Player player, YoumingData data) {
        double energy = data.clampedEnergy();
        double max = YoumingData.maxEnergy();
        int x = 10;
        int y = 16;
        float ratio = (float) Math.clamp(energy / max, 0.0D, 1.0D);

        graphics.fill(x - 1, y - 1, x + ENERGY_BAR_WIDTH + 1, y + ENERGY_BAR_HEIGHT + 1, COLOR_BACKGROUND);
        int fillWidth = Math.round(ENERGY_BAR_WIDTH * ratio);
        int color = blend(COLOR_ENERGY_LOW, COLOR_ENERGY_HIGH, ratio);
        if (fillWidth > 0) {
            graphics.fill(x, y, x + fillWidth, y + ENERGY_BAR_HEIGHT, color);
        }
        graphics.outline(x - 1, y - 1, ENERGY_BAR_WIDTH + 2, ENERGY_BAR_HEIGHT + 2, 0xFF606080);

        Font font = Minecraft.getInstance().font;
        Component label = Component.translatable("hud.beingtowarddeath.youming_energy",
                format(energy), format(max));
        graphics.text(font, label, x, y - 11, 0xFFD8C8FF, true);

        String extra = statusSuffix(player, data);
        if (!extra.isEmpty()) {
            graphics.text(font, Component.literal(extra), x, y + ENERGY_BAR_HEIGHT + 4, 0xFFB8B8D0, true);
        }
    }

    private static String statusSuffix(Player player, YoumingData data) {
        long now = player.level().getGameTime();
        StringBuilder builder = new StringBuilder();
        if (YoumingArmor.hasChestplate(player)) {
            double barrier = Math.clamp(data.barrierEnergy, 0.0D, BossConfig.YOUMING_BARRIER_MAX_ENERGY);
            builder.append(Component.translatable("hud.beingtowarddeath.youming_barrier",
                    format(barrier)).getString());
        }
        if (YoumingArmor.hasLeggings(player)) {
            int stacks = data.shadowStacks(now);
            if (stacks > 0) {
                if (!builder.isEmpty()) {
                    builder.append("  ");
                }
                builder.append(Component.translatable("hud.beingtowarddeath.youming_shadow", stacks).getString());
            }
        }
        if (data.descentUntil > now) {
            if (!builder.isEmpty()) {
                builder.append("  ");
            }
            builder.append(Component.translatable("hud.beingtowarddeath.youming_descent_active",
                    format((data.descentUntil - now) / 20.0D)).getString());
        }
        if (com.zhuchen.beingtowarddeath.ExplosionEquipment.isHammer(player.getMainHandItem())
                && data.explosionHammerCooldownUntil > now) {
            if (!builder.isEmpty()) {
                builder.append("  ");
            }
            builder.append(Component.translatable("hud.beingtowarddeath.explosion_hammer_cooldown",
                    format((data.explosionHammerCooldownUntil - now) / 20.0D)).getString());
        }
        return builder.toString();
    }

    // ------------------------------------------------------------------
    // 幽冥洞察
    // ------------------------------------------------------------------

    private void renderSense(GuiGraphicsExtractor graphics, Minecraft minecraft, Player player, YoumingData data) {
        if (data.senseTargets.isEmpty()) {
            return;
        }
        if (!YoumingArmor.hasHelmet(player)) {
            return;
        }
        GameRenderer renderer = minecraft.gameRenderer;
        Vec3 cameraPos = renderer.getMainCamera().position();
        var forward = renderer.getMainCamera().forwardVector();
        Vec3 forwardVec = new Vec3(forward.x(), forward.y(), forward.z());
        var up = renderer.getMainCamera().upVector();
        Vec3 upVec = new Vec3(up.x(), up.y(), up.z());
        var left = renderer.getMainCamera().leftVector();
        Vec3 rightVec = new Vec3(-left.x(), -left.y(), -left.z());

        int guiWidth = graphics.guiWidth();
        int guiHeight = graphics.guiHeight();
        Font font = minecraft.font;
        for (YoumingData.SenseTarget target : data.senseTargets) {
            boolean invisible = (target.flags() & YoumingData.SenseTarget.FLAG_INVISIBLE) != 0;
            int color = switch (target.kind()) {
                case YoumingData.SenseTarget.KIND_BOSS -> COLOR_BOSS;
                case YoumingData.SenseTarget.KIND_ELITE -> COLOR_ELITE;
                default -> COLOR_HOSTILE;
            };
            if (invisible) {
                color = COLOR_INVISIBLE;
            }
            Vec3 point = new Vec3(target.x(), target.y(), target.z());
            Vec3 delta = point.subtract(cameraPos);
            double depth = delta.dot(forwardVec);
            boolean inFront = depth > 0.05D;

            boolean onScreen = false;
            int leftX = 0;
            int topY = 0;
            int rightX = 0;
            int bottomY = 0;
            if (inFront) {
                Entity entity = minecraft.level.getEntity(target.entityId());
                if (entity != null) {
                    AABB box = entity.getBoundingBox();
                    double minX = Double.MAX_VALUE;
                    double minY = Double.MAX_VALUE;
                    double maxX = -Double.MAX_VALUE;
                    double maxY = -Double.MAX_VALUE;
                    boolean valid = true;
                    for (int corner = 0; corner < 8; corner++) {
                        double cx = (corner & 1) == 0 ? box.minX : box.maxX;
                        double cy = (corner & 2) == 0 ? box.minY : box.maxY;
                        double cz = (corner & 4) == 0 ? box.minZ : box.maxZ;
                        Vec3 ndc = renderer.projectPointToScreen(new Vec3(cx, cy, cz));
                        if (!Double.isFinite(ndc.x) || !Double.isFinite(ndc.y) || ndc.z > 1.0D) {
                            valid = false;
                            break;
                        }
                        double sx = (ndc.x * 0.5D + 0.5D) * guiWidth;
                        double sy = (1.0D - (ndc.y * 0.5D + 0.5D)) * guiHeight;
                        minX = Math.min(minX, sx);
                        minY = Math.min(minY, sy);
                        maxX = Math.max(maxX, sx);
                        maxY = Math.max(maxY, sy);
                    }
                    if (valid) {
                        leftX = (int) Math.round(minX);
                        topY = (int) Math.round(minY);
                        rightX = (int) Math.round(maxX);
                        bottomY = (int) Math.round(maxY);
                        onScreen = rightX > 0 && bottomY > 0 && leftX < guiWidth && topY < guiHeight
                                && (rightX - leftX) > 1 && (bottomY - topY) > 1;
                    }
                }
            }

            if (onScreen) {
                int x0 = Math.max(0, leftX);
                int y0 = Math.max(0, topY);
                int x1 = Math.min(guiWidth - 1, rightX);
                int y1 = Math.min(guiHeight - 1, bottomY);
                int boxW = Math.max(1, x1 - x0 + 1);
                int boxH = Math.max(1, y1 - y0 + 1);
                graphics.outline(x0, y0, boxW, boxH, 0xFF000000 | color);
                // 轮廓内再画一圈半透明同色细框，增强识别
                if (boxW > 4 && boxH > 4) {
                    graphics.outline(x0 + 1, y0 + 1, boxW - 2, boxH - 2,
                            0x80000000 | (color & 0x00FFFFFF));
                }
                if (!invisible) {
                    drawSenseLabel(graphics, font, target, color, x0, y1 + 2, guiWidth, guiHeight);
                }
            } else {
                // 屏幕外或背后：在屏幕边缘绘制方向提示
                double localX = delta.dot(rightVec);
                double localY = delta.dot(upVec);
                if (!inFront) {
                    // 背后：翻转方向使其指向对应的屏幕边缘
                    localX = -localX;
                    localY = -localY;
                    if (Math.abs(localX) < 1.0E-4D && Math.abs(localY) < 1.0E-4D) {
                        localX = 1.0D;
                    }
                }
                double length = Math.hypot(localX, localY);
                if (length < 1.0E-4D) {
                    localX = 1.0D;
                    localY = 0.0D;
                    length = 1.0D;
                }
                double dirX = localX / length;
                double dirY = -localY / length;
                double halfW = guiWidth * 0.5D;
                double halfH = guiHeight * 0.5D;
                double scale = Math.min(
                        Math.abs(dirX) < 1.0E-4D ? Double.MAX_VALUE : (halfW - 18.0D) / Math.abs(dirX),
                        Math.abs(dirY) < 1.0E-4D ? Double.MAX_VALUE : (halfH - 18.0D) / Math.abs(dirY));
                if (!Double.isFinite(scale) || scale <= 0.0D) {
                    scale = Math.min(halfW, halfH) - 18.0D;
                }
                int mx = (int) Math.round(halfW + dirX * scale);
                int my = (int) Math.round(halfH + dirY * scale);
                int argb = 0xFF000000 | color;
                graphics.fill(mx - 3, my - 1, mx + 4, my + 2, argb);
                graphics.fill(mx - 1, my - 3, mx + 2, my + 4, argb);
                if (!invisible) {
                    drawSenseLabel(graphics, font, target, color, mx + 7, my - 5, guiWidth, guiHeight);
                }
            }
        }
    }

    private static void drawSenseLabel(GuiGraphicsExtractor graphics, Font font, YoumingData.SenseTarget target,
                                       int color, int x, int y, int guiWidth, int guiHeight) {
        if (target.kind() == YoumingData.SenseTarget.KIND_HOSTILE) {
            // 普通敌对只显示轮廓/方向提示，不显示名称或生命值
            return;
        }
        String name = target.name();
        String hp = format(target.health()) + "/" + format(target.maxHealth());
        if (target.kind() == YoumingData.SenseTarget.KIND_ELITE) {
            Component line = Component.translatable("hud.beingtowarddeath.youming_sense_elite", name, hp);
            drawSenseText(graphics, font, line, x, y, guiWidth, guiHeight, 0xFF000000 | color);
            return;
        }
        // Boss：名称 + 生命值 + 护盾信息
        Component nameLine = Component.translatable("hud.beingtowarddeath.youming_sense_boss", name, hp);
        drawSenseText(graphics, font, nameLine, x, y, guiWidth, guiHeight, 0xFF000000 | color);
        int shieldColor = 0xFF000000 | target.shieldColor();
        Component shieldLine;
        if ((target.flags() & YoumingData.SenseTarget.FLAG_SHIELD_ACTIVE) != 0) {
            shieldLine = Component.translatable("hud.beingtowarddeath.youming_sense_shield",
                    target.shieldLayers());
        } else if ((target.flags() & YoumingData.SenseTarget.FLAG_SHIELD_RECOVERING) != 0) {
            shieldLine = Component.translatable("hud.beingtowarddeath.youming_sense_shield_recovering");
            shieldColor = 0xFFA0A0A0;
        } else {
            shieldLine = Component.translatable("hud.beingtowarddeath.youming_sense_shield_none");
            shieldColor = 0xFF808080;
        }
        drawSenseText(graphics, font, shieldLine, x, y + 10, guiWidth, guiHeight, shieldColor);
    }

    /** 把感知文本限制在屏幕内绘制。 */
    private static void drawSenseText(GuiGraphicsExtractor graphics, Font font, Component text,
                                      int x, int y, int guiWidth, int guiHeight, int color) {
        int width = font.width(text);
        int safeX = Math.max(2, Math.min(Math.max(2, guiWidth - width - 2), x));
        int safeY = Math.max(2, Math.min(Math.max(2, guiHeight - 12), y));
        graphics.text(font, text, safeX, safeY, color, true);
    }

    private static int blend(int from, int to, float ratio) {
        int a = 0xFF;
        int r = Math.round(((from >> 16) & 0xFF) * (1.0F - ratio) + ((to >> 16) & 0xFF) * ratio);
        int g = Math.round(((from >> 8) & 0xFF) * (1.0F - ratio) + ((to >> 8) & 0xFF) * ratio);
        int b = Math.round((from & 0xFF) * (1.0F - ratio) + (to & 0xFF) * ratio);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static String format(double value) {
        if (Math.abs(value - Math.rint(value)) < 1.0E-6D) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
