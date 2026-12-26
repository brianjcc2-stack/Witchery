package com.brianchirinos.witcheryexpansion.client;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.item.MysticBranchItem;
import com.brianchirinos.witcheryexpansion.network.CastSymbolSpellPacket;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologySpell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;

/**
 * Tracks live mouse/camera strokes while holding right-click with the Mystic Branch,
 * renders a luminous Runic Trail + live recognized spell preview before releasing,
 * and dispatches CastSymbolSpellPacket upon release!
 */
public final class SymbologyClientHandler {
    private static boolean wasTracing = false;
    private static float lastYaw = 0f;
    private static float lastPitch = 0f;
    private static float accumDx = 0f;
    private static float accumDy = 0f;
    private static final StringBuilder CURRENT_STROKES = new StringBuilder();
    private static final List<int[]> TRAIL_POINTS = new ArrayList<>();
    private static int cursorOffsetX = 0;
    private static int cursorOffsetY = 0;

    private static final float STROKE_THRESHOLD_DEG = 6.5f;

    private SymbologyClientHandler() {
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.screen != null) {
            reset();
            return;
        }

        boolean holdingAnyBranch = WitcheryCompat.isMysticBranch(player.getMainHandItem())
                || WitcheryCompat.isMysticBranch(player.getOffhandItem());
        boolean usingBranch = (player.isUsingItem() && WitcheryCompat.isMysticBranch(player.getUseItem()))
                || (holdingAnyBranch && mc.options.keyUse.isDown()
                    && (wasTracing || mc.hitResult == null || mc.hitResult.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK));
        boolean holdingBranch = usingBranch;
        if (holdingBranch) {
            if (!wasTracing) {
                wasTracing = true;
                lastYaw = player.getYRot();
                lastPitch = player.getXRot();
                accumDx = 0f;
                accumDy = 0f;
                CURRENT_STROKES.setLength(0);
                TRAIL_POINTS.clear();
                cursorOffsetX = 0;
                cursorOffsetY = 0;
                TRAIL_POINTS.add(new int[]{0, 0});
            } else {
                float dYaw = player.getYRot() - lastYaw;
                float dPitch = player.getXRot() - lastPitch;
                lastYaw = player.getYRot();
                lastPitch = player.getXRot();

                accumDx += dYaw;
                accumDy += dPitch;

                if (Math.abs(accumDx) >= STROKE_THRESHOLD_DEG || Math.abs(accumDy) >= STROKE_THRESHOLD_DEG) {
                    char dir;
                    if (Math.abs(accumDx) > Math.abs(accumDy)) {
                        dir = accumDx > 0 ? 'R' : 'L';
                    } else {
                        dir = accumDy > 0 ? 'D' : 'U';
                    }
                    accumDx = 0f;
                    accumDy = 0f;

                    if (CURRENT_STROKES.length() < 6) {
                        CURRENT_STROKES.append(dir);
                        switch (dir) {
                            case 'U' -> cursorOffsetY = Math.max(-45, cursorOffsetY - 18);
                            case 'D' -> cursorOffsetY = Math.min(45, cursorOffsetY + 18);
                            case 'L' -> cursorOffsetX = Math.max(-55, cursorOffsetX - 18);
                            case 'R' -> cursorOffsetX = Math.min(55, cursorOffsetX + 18);
                        }
                        TRAIL_POINTS.add(new int[]{cursorOffsetX, cursorOffsetY});
                        player.playSound(SoundEvents.AMETHYST_CLUSTER_STEP, 0.4f, 1.1f + CURRENT_STROKES.length() * 0.1f);
                    }
                }
            }
        } else if (wasTracing) {
            String finalStrokes = CURRENT_STROKES.toString();
            reset();
            if (!finalStrokes.isEmpty()) {
                ModNetwork.CHANNEL.sendToServer(new CastSymbolSpellPacket(finalStrokes));
            }
        }
    }

    private static void reset() {
        wasTracing = false;
        CURRENT_STROKES.setLength(0);
        TRAIL_POINTS.clear();
        accumDx = 0f;
        accumDy = 0f;
    }

    public static final IGuiOverlay RUNIC_HUD_OVERLAY = (gui, graphics, partialTick, screenWidth, screenHeight) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // Also render Infusion Energy & Light Shield mini-bar when holding Mystic Branch or Soul Infusion active!
        MagicDataProvider.get(mc.player).ifPresent(data -> {
            boolean showInfusionBar = !"none".equals(data.getInfusionType())
                    || WitcheryCompat.isMysticBranch(mc.player.getMainHandItem());
            if (showInfusionBar && !mc.options.hideGui) {
                renderInfusionMiniHud(graphics, mc, data, screenWidth, screenHeight);
            }
        });

        if (!wasTracing) return;

        int cx = screenWidth / 2;
        int cy = screenHeight / 2;
        String strokes = CURRENT_STROKES.toString();
        SymbologySpell recognized = SymbologyRegistry.matchStrokes(strokes);
        int trailColor = recognized != null ? (0xFF000000 | recognized.school().rgb) : 0xFFCCAAFF;

        // Draw connected runic segments
        for (int i = 1; i < TRAIL_POINTS.size(); i++) {
            int[] p0 = TRAIL_POINTS.get(i - 1);
            int[] p1 = TRAIL_POINTS.get(i);
            drawRunicSegment(graphics, cx + p0[0], cy + p0[1], cx + p1[0], cy + p1[1], trailColor);
        }

        // Draw stroke arrows & live preview label below crosshair
        String arrows = formatArrows(strokes);
        graphics.drawCenteredString(mc.font, arrows.isEmpty() ? "✦ Traza un símbolo (↑ ↓ ← →) ✦" : arrows,
                cx, cy + 26, 0xFFE6CCFF);

        if (recognized != null) {
            int grade = MagicDataProvider.get(mc.player).map(d -> d.getSpellMasteryGrade(recognized.id())).orElse(1);
            String preview = "★ " + recognized.displayName() + " [" + SymbologyRegistry.toRoman(grade) + "] ("
                    + Math.round(recognized.energyCost()) + " ⚡)";
            graphics.drawCenteredString(mc.font, preview, cx, cy + 38, trailColor);
        } else if (!strokes.isEmpty()) {
            graphics.drawCenteredString(mc.font, "Runa incompleta...", cx, cy + 38, 0xFF999999);
        }
    };

    private static void renderInfusionMiniHud(GuiGraphics graphics, Minecraft mc,
                                              com.brianchirinos.witcheryexpansion.capability.IPlayerMagicData data,
                                              int w, int h) {
        int barX = 10;
        int barY = h - 26;
        float cur = data.getInfusionEnergy();
        float max = Math.max(1f, data.getMaxInfusionEnergy());
        int fillW = Math.round(80 * Math.min(1f, cur / max));
        int color = switch (data.getInfusionType()) {
            case "light" -> 0xFF66EEFF;
            case "overworld" -> 0xFF55DD55;
            case "otherwhere" -> 0xFFCC55FF;
            case "infernal" -> 0xFFFF5533;
            default -> 0xFFAA88FF;
        };
        graphics.fill(barX - 1, barY - 1, barX + 81, barY + 9, 0xAA110818);
        graphics.fill(barX, barY, barX + fillW, barY + 8, color);
        String shieldTag = data.isLightShieldActive() ? " [ÉGIDA]" : "";
        String label = "⚡ " + Math.round(cur) + "/" + Math.round(max) + shieldTag;
        graphics.drawString(mc.font, label, barX + 2, barY - 10, color, true);
    }

    private static void drawRunicSegment(GuiGraphics graphics, int x0, int y0, int x1, int y1, int color) {
        int minX = Math.min(x0, x1) - 1;
        int maxX = Math.max(x0, x1) + 2;
        int minY = Math.min(y0, y1) - 1;
        int maxY = Math.max(y0, y1) + 2;
        graphics.fill(minX, minY, maxX, maxY, color);
    }

    private static String formatArrows(String strokes) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < strokes.length(); i++) {
            if (i > 0) sb.append(" · ");
            sb.append(switch (strokes.charAt(i)) {
                case 'U' -> "↑";
                case 'D' -> "↓";
                case 'L' -> "←";
                case 'R' -> "→";
                default -> "?";
            });
        }
        return sb.toString();
    }
}
