package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.DyeableArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Mirror Armor (Crown/Helm & Cuirass) and Inquisitor Cloak with magic reflection & curse ward passives.
 */
public class MirrorArmorItem extends DyeableArmorItem {
    private static final String MIRROR_ARMOR_TEX = WitcheryExpansion.MOD_ID + ":textures/entity/mirrorarmor.png";
    private static final String CLOAK_BASE_TEX = "minecraft:textures/models/armor/leather_layer_1.png";
    private static final String CLOAK_OVERLAY_TEX = "minecraft:textures/models/armor/leather_layer_1_overlay.png";

    private final boolean inquisitorCloak;

    public MirrorArmorItem(ArmorItem.Type slotType, boolean inquisitorCloak, Properties properties) {
        super(ArmorMaterials.DIAMOND, slotType, properties);
        this.inquisitorCloak = inquisitorCloak;
    }

    public boolean isInquisitorCloak() {
        return inquisitorCloak;
    }

    @Override
    public int getColor(ItemStack stack) {
        var compound = stack.getTagElement("display");
        return compound != null && compound.contains("color", 99)
                ? compound.getInt("color")
                : (inquisitorCloak ? 0x4A1C1C : 0xD8F3FF);
    }

    @Override
    public @Nullable String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        if (inquisitorCloak) {
            return "overlay".equals(type) ? CLOAK_OVERLAY_TEX : CLOAK_BASE_TEX;
        }
        return MIRROR_ARMOR_TEX;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(inquisitorCloak
                        ? "item.witchery_expansion.inquisitor_cloak.desc"
                        : "item.witchery_expansion.mirror_armor.desc")
                .withStyle(inquisitorCloak ? ChatFormatting.GOLD : ChatFormatting.AQUA));
    }
}
