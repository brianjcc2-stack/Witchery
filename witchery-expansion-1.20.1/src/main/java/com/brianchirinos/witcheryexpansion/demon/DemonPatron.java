package com.brianchirinos.witcheryexpansion.demon;

import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * The infernal patrons wired onto native AuramMods/Witchery entities (plus Black Phillip gateway).
 */
public enum DemonPatron {
    BLACK_PHILLIP("black_phillip", ChatFormatting.DARK_GRAY, 0x3A1A28, 1),
    IMP("imp", ChatFormatting.GOLD, 0xD96B27, 1),
    DEMON("demon", ChatFormatting.RED, 0x9B1B1B, 2),
    LEONARD("leonard", ChatFormatting.DARK_PURPLE, 0x5B21B6, 3),
    LORD_OF_TORMENT("lord_of_torment", ChatFormatting.DARK_RED, 0x450A0A, 4);

    private final String id;
    private final ChatFormatting color;
    private final int tint;
    private final int tier;

    DemonPatron(String id, ChatFormatting color, int tint, int tier) {
        this.id = id;
        this.color = color;
        this.tint = tint;
        this.tier = tier;
    }

    public String getId() {
        return id;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public int getTint() {
        return tint;
    }

    public int getTier() {
        return tier;
    }

    public String getTranslationKey() {
        return "demon_patron.witchery_expansion." + id;
    }

    public static DemonPatron byId(String id) {
        if (id == null) return DEMON;
        for (DemonPatron p : values()) {
            if (p.id.equalsIgnoreCase(id)) return p;
        }
        return DEMON;
    }

    @Nullable
    public static DemonPatron fromEntity(Entity entity) {
        if (entity == null) return null;
        if (entity.getPersistentData().getBoolean(DemonicPactManager.TAG_BLACK_PHILLIP)) {
            return BLACK_PHILLIP;
        }
        ResourceLocation rl = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        if (rl == null || !"witchery".equals(rl.getNamespace())) return null;
        return switch (rl.getPath()) {
            case "imp" -> IMP;
            case "demon" -> DEMON;
            case "leonard" -> LEONARD;
            case "lordoftorment" -> LORD_OF_TORMENT;
            default -> null;
        };
    }
}
