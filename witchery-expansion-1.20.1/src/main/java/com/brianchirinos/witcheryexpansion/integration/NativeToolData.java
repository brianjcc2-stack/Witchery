package com.brianchirinos.witcheryexpansion.integration;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Shared NBT metadata, enums, and helpers attached directly onto native AuramMods/Witchery items
 * (witchery:mysticbranch, witchery:witchhand, witchery:enchanted_broom, witchery:taglockkit,
 * and witchery:voodoo_poppet). Replaces the removed orphan duplicate Item classes.
 */
public final class NativeToolData {
    public static final int POPPET_MODE_DEATH_WARD = 0;
    public static final int POPPET_MODE_VOODOO_YANK = 1;
    public static final int POPPET_MODE_SILENCE_PIN = 2;

    private NativeToolData() {
    }

    public enum WandWood {
        ROWAN("rowan", "Serbal Protector", "+25% Duelo y Escudos", ChatFormatting.AQUA),
        ALDER("alder", "Aliso del Viento", "-25% Enfriamiento", ChatFormatting.GREEN),
        HAWTHORN("hawthorn", "Espino Maldito", "+25% Artes Prohibidas", ChatFormatting.LIGHT_PURPLE);

        public final String id;
        public final String label;
        public final String bonus;
        public final ChatFormatting color;

        WandWood(String id, String label, String bonus, ChatFormatting color) {
            this.id = id;
            this.label = label;
            this.bonus = bonus;
            this.color = color;
        }

        public static WandWood byId(String id) {
            for (WandWood w : values()) {
                if (w.id.equals(id)) return w;
            }
            return ROWAN;
        }
    }

    public enum WandCore {
        OWL_FEATHER("owl_feather", "Pluma de Búho Lunar", "-20% Coste Espiritual", ChatFormatting.YELLOW),
        DEMON_HEARTSTRING("demon_heart", "Fibra de Corazón Demoníaco", "+20% Potencia y Choque", ChatFormatting.RED),
        BANSHEE_HAIR("banshee_hair", "Cabello de Banshee", "+4s Duración de Control", ChatFormatting.DARK_AQUA),
        ENT_SPLINTER("ent_splinter", "Astilla Viva de Ent", "Sana +1♥ en Transfiguración", ChatFormatting.DARK_GREEN);

        public final String id;
        public final String label;
        public final String bonus;
        public final ChatFormatting color;

        WandCore(String id, String label, String bonus, ChatFormatting color) {
            this.id = id;
            this.label = label;
            this.bonus = bonus;
            this.color = color;
        }

        public static WandCore byId(String id) {
            for (WandCore c : values()) {
                if (c.id.equals(id)) return c;
            }
            return OWL_FEATHER;
        }
    }

    public enum BroomWood {
        ROWAN("rowan", "Escoba de Serbal (Escudo Aéreo)", 1.45, ChatFormatting.AQUA),
        ALDER("alder", "Saeta de Aliso (Velocidad Máxima)", 2.15, ChatFormatting.GREEN),
        HAWTHORN("hawthorn", "Escoba de Espino (Estela Maldita)", 1.70, ChatFormatting.LIGHT_PURPLE);

        public final String id;
        public final String title;
        public final double thrust;
        public final ChatFormatting color;

        BroomWood(String id, String title, double thrust, ChatFormatting color) {
            this.id = id;
            this.title = title;
            this.thrust = thrust;
            this.color = color;
        }
    }

    public static WandWood getWandWood(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("WandWood")) {
            return WandWood.byId(stack.getTag().getString("WandWood"));
        }
        return WandWood.ROWAN;
    }

    public static WandCore getWandCore(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("WandCore")) {
            return WandCore.byId(stack.getTag().getString("WandCore"));
        }
        return WandCore.OWL_FEATHER;
    }

    public static BroomWood getBroomWood(ItemStack stack) {
        int idx = stack.hasTag() ? stack.getTag().getInt("BroomWoodIdx") : 1;
        BroomWood[] vals = BroomWood.values();
        return vals[Math.floorMod(idx, vals.length)];
    }

    public static String prettyInfusionName(String id) {
        return switch (id) {
            case "light" -> "Fantasma de la Luz (Campos de Fuerza y Puentes)";
            case "overworld" -> "Alma del Mundo (Druídica y Telúrica)";
            case "otherwhere" -> "Espíritu del Otro Lado (Translocación)";
            case "infernal" -> "Ánima Infernal (Dominio Ígneo)";
            default -> "Sin Infusión";
        };
    }

    public static int getPoppetMode(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt("PoppetMode") : POPPET_MODE_DEATH_WARD;
    }

    public static String poppetModeLabel(int mode) {
        return switch (mode) {
            case POPPET_MODE_VOODOO_YANK -> "Vudú: Tirón y Rompe-Escudos (PvE/PvP)";
            case POPPET_MODE_SILENCE_PIN -> "Vudú: Aguja de Silencio y Fragilidad";
            default -> "Resguardo de Muerte (con Cicatriz Astral 3 min)";
        };
    }

    public static void bindEntityToTaglock(ItemStack taglock, LivingEntity target) {
        var tag = taglock.getOrCreateTag();
        tag.putUUID("BoundUUID", target.getUUID());
        tag.putString("BoundName", target.getName().getString());
        tag.putBoolean("IsDecoy", false);
    }

    @Nullable
    public static UUID getBoundUUID(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().getBoolean("IsDecoy")) {
            return null;
        }
        if (stack.hasTag() && stack.getTag().hasUUID("BoundUUID")) {
            return stack.getTag().getUUID("BoundUUID");
        }
        return WitcheryCompat.readNativeTaglockUUID(stack);
    }

    public static String getBoundName(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("BoundName")) {
            String n = stack.getTag().getString("BoundName");
            if (!n.isEmpty()) return n;
        }
        return WitcheryCompat.readNativeTaglockName(stack);
    }

    @Nullable
    public static Entity findBoundEntity(ServerLevel level, ItemStack stack) {
        Entity nativeTarget = WitcheryCompat.resolveNativeTaglockTarget(level, stack);
        if (nativeTarget != null) return nativeTarget;
        UUID id = getBoundUUID(stack);
        if (id == null) return null;
        for (ServerLevel sl : level.getServer().getAllLevels()) {
            Entity e = sl.getEntity(id);
            if (e != null) return e;
        }
        return null;
    }
}
