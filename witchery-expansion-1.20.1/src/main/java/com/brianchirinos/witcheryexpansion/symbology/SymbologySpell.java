package com.brianchirinos.witcheryexpansion.symbology;

import net.minecraft.ChatFormatting;

public record SymbologySpell(
        String id,
        String displayName,
        String strokes,
        School school,
        float energyCost,
        int cooldownTicks,
        String requiredSkillId,
        String summary
) {
    public enum School {
        CHARMS("Encantamientos", ChatFormatting.AQUA, 0x55FFFF),
        DUELING("Duelo y Control", ChatFormatting.GOLD, 0xFFAA00),
        TRANSFIGURATION("Transfiguración", ChatFormatting.GREEN, 0x55FF55),
        DARK_ARTS("Artes Prohibidas", ChatFormatting.LIGHT_PURPLE, 0xCC44FF);

        public final String label;
        public final ChatFormatting format;
        public final int rgb;

        School(String label, ChatFormatting format, int rgb) {
            this.label = label;
            this.format = format;
            this.rgb = rgb;
        }
    }

    public String prettyStrokes() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < strokes.length(); i++) {
            if (i > 0) sb.append(' ');
            sb.append(switch (strokes.charAt(i)) {
                case 'U' -> '↑';
                case 'D' -> '↓';
                case 'L' -> '←';
                case 'R' -> '→';
                default -> '?';
            });
        }
        return sb.toString();
    }
}
