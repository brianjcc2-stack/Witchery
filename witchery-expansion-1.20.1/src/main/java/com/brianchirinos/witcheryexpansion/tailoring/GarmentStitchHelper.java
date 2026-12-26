package com.brianchirinos.witcheryexpansion.tailoring;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Universal Garment Weaving & Minor Stitch Buffs system:
 * Allows ANY Witchery / Witchery Expansion / Cloth Armor garment to receive:
 * - 1 Major Lining (Bark Regeneration Armor, Quicksilver Deflection, or Soulbound Retention)
 * - Up to 2 Minor Stitch Buffs (Owl Feather, Lunar Rose, Solar Rose, Rowan Ward, Apothecary Pocket, Hearth Ember, Occult Charisma)
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class GarmentStitchHelper {
    public static final String LINING_BARK = "bark_lining";
    public static final String LINING_QUICKSILVER = "quicksilver_lining";
    public static final String LINING_SOULBOUND = "soulbound_lining";

    public static final String STITCH_OWL_FEATHER = "owl_feather";
    public static final String STITCH_LUNAR_ROSE = "lunar_rose";
    public static final String STITCH_SOLAR_ROSE = "solar_rose";
    public static final String STITCH_ROWAN_WARD = "rowan_ward";
    public static final String STITCH_APOTHECARY_POCKET = "apothecary_pocket";
    public static final String STITCH_HEARTH_EMBER = "hearth_ember";
    public static final String STITCH_CHARISMA = "occult_charisma";

    private static final Map<UUID, List<ItemStack>> SOULBOUND_RECOVERY = new HashMap<>();

    private GarmentStitchHelper() {
    }

    public static boolean isValidGarment(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof ArmorItem
                || com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.isWitcheryGarment(stack));
    }

    public static String getMajorLining(ItemStack garment) {
        if (garment.hasTag() && garment.getTag().contains("WitchLining")) {
            return garment.getTag().getString("WitchLining");
        }
        return "";
    }

    public static List<String> getMinorStitches(ItemStack garment) {
        List<String> list = new ArrayList<>();
        if (garment.hasTag() && garment.getTag().contains("WitchStitches", Tag.TAG_LIST)) {
            ListTag tag = garment.getTag().getList("WitchStitches", Tag.TAG_STRING);
            for (int i = 0; i < tag.size(); i++) list.add(tag.getString(i));
        }
        return list;
    }

    public static boolean applyUpgrade(ItemStack garment, String upgradeId, boolean isMajorLining) {
        if (!isValidGarment(garment)) return false;
        CompoundTag tag = garment.getOrCreateTag();
        if (isMajorLining) {
            tag.putString("WitchLining", upgradeId);
            return true;
        }
        List<String> cur = getMinorStitches(garment);
        if (cur.contains(upgradeId)) return false;
        if (cur.size() >= 2) {
            cur.remove(0); // Replace oldest stitch cleanly
        }
        cur.add(upgradeId);
        ListTag list = new ListTag();
        for (String s : cur) list.add(StringTag.valueOf(s));
        tag.put("WitchStitches", list);
        return true;
    }

    public static boolean hasEquippedLining(Player player, String liningId) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (liningId.equals(getMajorLining(player.getItemBySlot(slot)))) return true;
        }
        return false;
    }

    public static boolean hasEquippedStitch(Player player, String stitchId) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (getMinorStitches(player.getItemBySlot(slot)).contains(stitchId)) return true;
        }
        return false;
    }

    public static void tickBarkLiningMend(ServerPlayer player) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = player.getItemBySlot(slot);
            if (LINING_BARK.equals(getMajorLining(s)) && s.isDamaged()) {
                s.setDamageValue(Math.max(0, s.getDamageValue() - 2));
            }
        }
    }

    public static String prettyName(String id) {
        return switch (id) {
            case LINING_BARK -> "Forro Mayor: Corteza Viva de Ent (-18% daño físico y autorreparación)";
            case LINING_QUICKSILVER -> "Forro Mayor: Tejido de Azogue (20% desvío de proyectiles/magia)";
            case LINING_SOULBOUND -> "Forro Mayor: Bolsillo del Alma (conserva prenda, Grimorio y Varita al morir)";
            case STITCH_OWL_FEATHER -> "Puntada Menor: Pluma de Búho (-25% daño por caída)";
            case STITCH_LUNAR_ROSE -> "Puntada Menor: Rosa Lunar (+regeneración de Infusión nocturna)";
            case STITCH_SOLAR_ROSE -> "Puntada Menor: Rosa Solar (+regeneración de salud diurna)";
            case STITCH_ROWAN_WARD -> "Puntada Menor: Ribete de Serbal (-30% veneno/Wither)";
            case STITCH_APOTHECARY_POCKET -> "Puntada Menor: Bolsillo de Boticaria (15% ahorro de brebajes/Polvos Flu)";
            case STITCH_HEARTH_EMBER -> "Puntada Menor: Costura de Brasa (inmune a congelación y -20% fuego)";
            case STITCH_CHARISMA -> "Puntada Menor: Carisma Oculto (-10% coste en Óbolos)";
            default -> id;
        };
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!isValidGarment(stack)) return;
        String lining = getMajorLining(stack);
        if (!lining.isEmpty()) {
            event.getToolTip().add(Component.literal("✦ " + prettyName(lining)).withStyle(ChatFormatting.GOLD));
        }
        for (String st : getMinorStitches(stack)) {
            event.getToolTip().add(Component.literal("  • " + prettyName(st)).withStyle(ChatFormatting.AQUA));
        }
    }

    @SubscribeEvent
    public static void onGarmentHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) return;

        // Hearth Ember stitch: freeze immunity & fire reduction
        if (hasEquippedStitch(player, STITCH_HEARTH_EMBER)) {
            player.setTicksFrozen(0);
            if (event.getSource().getMsgId().contains("inFire") || event.getSource().getMsgId().contains("onFire")) {
                event.setAmount(event.getAmount() * 0.80f);
            }
        }
        // Bark Lining: robust physical protection for cloth witch robes!
        if (hasEquippedLining(player, LINING_BARK)) {
            event.setAmount(event.getAmount() * 0.82f);
        }
        // Quicksilver Lining: 20% projectile/magic deflection
        if (hasEquippedLining(player, LINING_QUICKSILVER) && player.getRandom().nextFloat() < 0.20f) {
            event.setAmount(event.getAmount() * 0.25f);
        }
    }

    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (event.getEntity() instanceof Player player && hasEquippedStitch(player, STITCH_ROWAN_WARD)) {
            var inst = event.getEffectInstance();
            if (inst.getEffect() == MobEffects.POISON || inst.getEffect() == MobEffects.WITHER) {
                player.removeEffect(inst.getEffect());
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (!hasEquippedLining(sp, LINING_SOULBOUND)) return;

        List<ItemStack> saved = new ArrayList<>();
        var it = event.getDrops().iterator();
        while (it.hasNext()) {
            ItemStack drop = it.next().getItem();
            if (LINING_SOULBOUND.equals(getMajorLining(drop))
                    || drop.is(ModItems.ARCANE_GRIMOIRE.get())
                    || com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.isMysticBranch(drop)) {
                saved.add(drop.copy());
                it.remove();
            }
        }
        if (!saved.isEmpty()) {
            SOULBOUND_RECOVERY.put(sp.getUUID(), saved);
        }
    }

    @SubscribeEvent
    public static void onPlayerCloneRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            List<ItemStack> saved = SOULBOUND_RECOVERY.remove(sp.getUUID());
            if (saved != null) {
                for (ItemStack s : saved) sp.getInventory().add(s);
            }
        }
    }
}
