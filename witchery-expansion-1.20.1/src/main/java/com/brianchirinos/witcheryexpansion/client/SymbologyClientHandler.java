package com.brianchirinos.witcheryexpansion.client;

import art.arcane.witchery.infusion.SymbolSpell;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.network.CastSymbolSpellPacket;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologySpell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Tracks live mouse/camera strokes while holding right-click with the Mystic Branch:
 * - No continuous/multi-tier strokes: EVERY base gesture (31 native Witchery + 81 addon) is unique & prefix-free.
 * - As soon as a gesture is recognized, it LOCKS IMMEDIATELY (and clears native drawing on the server)
 *   so the player can move the mouse freely to AIM before releasing right-click.
 * - Tapping Shift while locked cycles the spell's level (I -> II -> III for addon spells, 1..N for native spells).
 */
public final class SymbologyClientHandler {
    private static boolean wasTracing = false;
    private static boolean spellLocked = false;
    private static boolean wasShiftDown = false;
    private static int selectedLevel = 1;
    private static int maxLockedLevel = 1;
    private static float lastYaw = 0f;
    private static float lastPitch = 0f;
    private static float accumDx = 0f;
    private static float accumDy = 0f;
    private static final StringBuilder CURRENT_STROKES = new StringBuilder();
    private static final java.util.List<int[]> TRAIL_POINTS = new java.util.ArrayList<>();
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

        boolean shiftDown = mc.options.keyShift.isDown();
        boolean shiftTapped = shiftDown && !wasShiftDown;
        wasShiftDown = shiftDown;

        boolean holdingAnyBranch = WitcheryCompat.isMysticBranch(player.getMainHandItem())
                || WitcheryCompat.isMysticBranch(player.getOffhandItem());
        boolean usingBranch = (player.isUsingItem() && WitcheryCompat.isMysticBranch(player.getUseItem()))
                || (holdingAnyBranch && mc.options.keyUse.isDown()
                && (wasTracing || mc.hitResult == null || mc.hitResult.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK));

        if (usingBranch) {
            if (!wasTracing) {
                wasTracing = true;
                spellLocked = false;
                selectedLevel = 1;
                maxLockedLevel = 1;
                lastYaw = player.getYRot();
                lastPitch = player.getXRot();
                accumDx = 0f;
                accumDy = 0f;
                CURRENT_STROKES.setLength(0);
                TRAIL_POINTS.clear();
                cursorOffsetX = 0;
                cursorOffsetY = 0;
                TRAIL_POINTS.add(new int[]{0, 0});
            } else if (spellLocked) {
                // While locked, mouse movement aims freely; tapping Shift cycles the spell level!
                if (shiftTapped && maxLockedLevel > 1) {
                    selectedLevel = (selectedLevel % maxLockedLevel) + 1;
                    player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 0.95f + selectedLevel * 0.15f);
                }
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

                    if (CURRENT_STROKES.length() < 16) {
                        CURRENT_STROKES.append(dir);
                        switch (dir) {
                            case 'U' -> cursorOffsetY = Math.max(-68, cursorOffsetY - 12);
                            case 'D' -> cursorOffsetY = Math.min(68, cursorOffsetY + 12);
                            case 'L' -> cursorOffsetX = Math.max(-76, cursorOffsetX - 12);
                            case 'R' -> cursorOffsetX = Math.min(76, cursorOffsetX + 12);
                        }
                        TRAIL_POINTS.add(new int[]{cursorOffsetX, cursorOffsetY});

                        String cur = CURRENT_STROKES.toString();
                        String arrows = CastSymbolSpellPacket.toWitcheryArrows(cur);
                        SymbolSpell nativeMatch = SymbolSpell.match(arrows);
                        SymbologySpell addonMatch = nativeMatch != null ? null : SymbologyRegistry.matchStrokes(cur);

                        if (nativeMatch != null || addonMatch != null) {
                            spellLocked = true;
                            selectedLevel = 1;
                            maxLockedLevel = nativeMatch != null
                                    ? Math.max(1, nativeMatch.gestures().size())
                                    : 3;
                            // Notify server immediately so native WITCMysticBranchDrawing stops tracking/firing
                            ModNetwork.CHANNEL.sendToServer(new CastSymbolSpellPacket(cur, 1, true));
                            player.playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.7f, nativeMatch != null ? 1.2f : 1.4f);
                        } else {
                            player.playSound(SoundEvents.AMETHYST_CLUSTER_STEP, 0.4f, 1.1f + Math.min(12, CURRENT_STROKES.length()) * 0.06f);
                        }
                    }
                }
            }
        } else if (wasTracing) {
            String finalStrokes = CURRENT_STROKES.toString();
            int finalLevel = selectedLevel;
            reset();
            if (!finalStrokes.isEmpty()) {
                ModNetwork.CHANNEL.sendToServer(new CastSymbolSpellPacket(finalStrokes, finalLevel, false));
            }
        }
    }

    private static void reset() {
        wasTracing = false;
        spellLocked = false;
        selectedLevel = 1;
        maxLockedLevel = 1;
        CURRENT_STROKES.setLength(0);
        TRAIL_POINTS.clear();
        accumDx = 0f;
        accumDy = 0f;
    }

    public static final IGuiOverlay RUNIC_HUD_OVERLAY = (gui, graphics, partialTick, screenWidth, screenHeight) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // Render Infusion Energy & Light Shield mini-bar when holding Mystic Branch or Soul Infusion active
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
        String nativeArrows = CastSymbolSpellPacket.toWitcheryArrows(strokes);
        SymbolSpell nativeSpell = strokes.isEmpty() ? null : SymbolSpell.match(nativeArrows);
        SymbologySpell recognized = nativeSpell != null ? null : SymbologyRegistry.matchStrokes(strokes);
        int trailColor = nativeSpell != null
                ? (0xFF000000 | nativeSpell.color())
                : (recognized != null ? (0xFF000000 | recognized.school().rgb) : 0xFFCCAAFF);

        // Draw connected runic segments
        for (int i = 1; i < TRAIL_POINTS.size(); i++) {
            int[] p0 = TRAIL_POINTS.get(i - 1);
            int[] p1 = TRAIL_POINTS.get(i);
            drawRunicSegment(graphics, cx + p0[0], cy + p0[1], cx + p1[0], cy + p1[1], trailColor);
        }

        // Draw stroke arrows & live lock-on preview label below crosshair
        String arrows = formatArrows(strokes);
        graphics.drawCenteredString(mc.font, arrows.isEmpty() ? "✦ Traza un símbolo (↑ ↓ ← →) ✦" : arrows,
                cx, cy + 26, 0xFFE6CCFF);

        if (nativeSpell != null) {
            String lvlText = maxLockedLevel > 1
                    ? " [Nv. " + selectedLevel + "/" + maxLockedLevel + "] — Shift: Nivel | Suelta: Lanzar"
                    : " — ¡Apunta y suelta!";
            graphics.drawCenteredString(mc.font, "🔒 [Witchery] " + nativeSpell.displayName().getString() + lvlText,
                    cx, cy + 38, trailColor);
        } else if (recognized != null) {
            float lvlMult = switch (selectedLevel) {
                case 2 -> 1.35f;
                case 3 -> 1.75f;
                default -> 1.0f;
            };
            String preview = "🔒 ★ " + recognized.displayName() + " [Nv. " + SymbologyRegistry.toRoman(selectedLevel) + "] ("
                    + Math.round(recognized.energyCost() * lvlMult) + " ⚡) — Shift: Nivel | Suelta: Lanzar";
            graphics.drawCenteredString(mc.font, preview, cx, cy + 38, trailColor);
        } else if (!strokes.isEmpty()) {
            String hint = SymbologyRegistry.suggestPartialMatches(strokes);
            if (!hint.isEmpty()) {
                graphics.drawCenteredString(mc.font, "✦ Posible runa: " + hint, cx, cy + 38, 0xFFD4B5FF);
            } else {
                graphics.drawCenteredString(mc.font, "✧ Trazo sin coincidencia conocida", cx, cy + 38, 0xFF997777);
            }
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
        int garments = mc.player != null ? com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.countWornWitchGarments(mc.player) : 0;
        String attireTag = garments > 0 ? " (-" + (garments * 4) + "% 🎩)" : "";
        String label = "⚡ " + Math.round(cur) + "/" + Math.round(max) + shieldTag + attireTag;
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
