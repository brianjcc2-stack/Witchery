package com.brianchirinos.witcheryexpansion.integration;

import art.arcane.witchery.item.LeonardsUrnItem;
import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.entity.ThrownCustomBrewEntity;
import com.brianchirinos.witcheryexpansion.item.CustomBrewFlaskItem;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Clean addon bridge making ALL 4 runes of native witchery:leonardsurn
 * (Caelum / Baratrum / Ortus / Occasus -> slots 0..3, unlocked by urn tier 0..3)
 * fully compatible with Witchery Expansion CustomBrewFlaskItem effects, dispersals,
 * and duration/strength modifiers — without modifying witchery-1.0.7.jar!
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class LeonardsUrnBridge {
    private static final String TAG_ADDON_SLOTS = "WITCAddonUrnSlots";
    private static final String TAG_CHARGES = "UrnCharges";
    public static final int CHARGES_PER_FLASK = 8;
    public static final float CAST_ENERGY_COST = 16.0f;
    public static final String[] RUNE_NAMES = {"Caelum", "Baratrum", "Ortus", "Occasus"};

    private LeonardsUrnBridge() {
    }

    public static boolean isLeonardsUrn(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof LeonardsUrnItem) return true;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && "witchery".equals(id.getNamespace()) && id.getPath().equals("leonardsurn");
    }

    public static ItemStack findUrn(Player player) {
        if (isLeonardsUrn(player.getOffhandItem())) return player.getOffhandItem();
        if (isLeonardsUrn(player.getMainHandItem())) return player.getMainHandItem();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (isLeonardsUrn(s)) return s;
        }
        return ItemStack.EMPTY;
    }

    public static int maxSlots(ItemStack urn) {
        if (urn.isEmpty()) return 0;
        if (urn.getItem() instanceof LeonardsUrnItem) {
            return Math.min(4, Math.max(1, LeonardsUrnItem.tier(urn) + 1));
        }
        return 4;
    }

    public static ItemStack getSlotFlask(ItemStack urn, int slot) {
        if (urn.isEmpty() || slot < 0 || slot >= 4 || !urn.hasTag()) return ItemStack.EMPTY;
        CompoundTag slots = urn.getTag().getCompound(TAG_ADDON_SLOTS);
        String key = "S" + slot;
        if (!slots.contains(key)) return ItemStack.EMPTY;
        return ItemStack.of(slots.getCompound(key));
    }

    public static int getSlotCharges(ItemStack urn, int slot) {
        if (urn.isEmpty() || slot < 0 || slot >= 4 || !urn.hasTag()) return 0;
        CompoundTag slots = urn.getTag().getCompound(TAG_ADDON_SLOTS);
        return slots.getInt("C" + slot);
    }

    /**
     * Recharges loaded addon rune slots inside the player's witchery:leonardsurn
     * (used by Maître Léonard Rank II+ prayers and Rank III/IV miracles).
     */
    public static int rechargeUrnSlots(ServerPlayer player, int addCharges, int maxCap) {
        ItemStack urn = findUrn(player);
        if (urn.isEmpty() || addCharges <= 0) return 0;
        int slots = maxSlots(urn);
        int totalAdded = 0;
        for (int i = 0; i < slots; i++) {
            ItemStack stored = getSlotFlask(urn, i);
            if (stored.isEmpty()) continue;
            int cur = getSlotCharges(urn, i);
            if (cur >= maxCap) continue;
            int next = Math.min(maxCap, cur + addCharges);
            setSlot(urn, i, stored, next);
            totalAdded += (next - cur);
        }
        return totalAdded;
    }

    private static void setSlot(ItemStack urn, int slot, ItemStack flask, int charges) {
        CompoundTag root = urn.getOrCreateTag();
        CompoundTag slots = root.getCompound(TAG_ADDON_SLOTS);
        if (flask.isEmpty() || charges <= 0) {
            slots.remove("S" + slot);
            slots.remove("C" + slot);
        } else {
            ItemStack single = flask.copyWithCount(1);
            slots.put("S" + slot, single.save(new CompoundTag()));
            slots.putInt("C" + slot, charges);
        }
        root.put(TAG_ADDON_SLOTS, slots);
    }

    /**
     * Attempts to fire the CustomBrewFlaskItem stored in rune slot (0=Caelum, 1=Baratrum, 2=Ortus, 3=Occasus).
     * Returns true if an addon flask was found and fired (or blocked by cooldown/energy).
     */
    public static boolean tryFireUrnSlot(ServerPlayer caster, int slot) {
        if (slot < 0 || slot >= 4) return false;
        ItemStack urn = findUrn(caster);
        if (urn.isEmpty() || slot >= maxSlots(urn)) return false;

        ItemStack stored = getSlotFlask(urn, slot);
        int charges = getSlotCharges(urn, slot);
        boolean fromNativeGui = false;
        if (stored.isEmpty() || charges <= 0) {
            if (urn.getItem() instanceof LeonardsUrnItem) {
                ItemStack nativeSlot = LeonardsUrnItem.readSpell(caster, slot);
                if (!nativeSlot.isEmpty() && nativeSlot.getItem() instanceof CustomBrewFlaskItem) {
                    stored = nativeSlot;
                    charges = 1;
                    fromNativeGui = true;
                }
            }
        }
        if (stored.isEmpty() || charges <= 0) return false;

        boolean paid = MagicDataProvider.get(caster).map(data -> {
            if (caster.isCreative() || data.consumeInfusionEnergy(CAST_ENERGY_COST)) {
                ModNetwork.syncToClient(caster);
                return true;
            }
            caster.displayClientMessage(Component.literal("⚡ Energía insuficiente para la Urna de Léonard ("
                    + Math.round(data.getInfusionEnergy()) + "/" + Math.round(CAST_ENERGY_COST) + ").")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }).orElse(false);

        if (!paid) return true; // Consume gesture so base Witchery doesn't double-fire

        ServerLevel sl = caster.serverLevel();
        ThrownCustomBrewEntity proj = new ThrownCustomBrewEntity(sl, caster);
        proj.setItem(stored.copyWithCount(1));
        proj.shootFromRotation(caster, caster.getXRot(), caster.getYRot(), -8.0F, 1.05F, 0.75F);
        sl.addFreshEntity(proj);
        sl.playSound(null, caster.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.85f, 1.15f);

        if (fromNativeGui) {
            caster.displayClientMessage(Component.translatable("message.witchery_expansion.urn.fired",
                            RUNE_NAMES[slot], 1, 1)
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return true;
        }
        int remaining = charges - 1;
        if (remaining <= 0) {
            setSlot(urn, slot, ItemStack.EMPTY, 0);
            caster.displayClientMessage(Component.translatable("message.witchery_expansion.urn.slot_empty", RUNE_NAMES[slot])
                    .withStyle(ChatFormatting.GRAY), true);
        } else {
            setSlot(urn, slot, stored, remaining);
            caster.displayClientMessage(Component.translatable("message.witchery_expansion.urn.fired",
                            RUNE_NAMES[slot], remaining, CHARGES_PER_FLASK)
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        return true;
    }

    // Shift + Right-Click with a CustomBrewFlaskItem loads it into the player's Leonard's Urn (slots 0..tier)
    // Shift + Right-Click with Leonard's Urn + empty offhand unloads the last loaded addon slot
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer sp) || !sp.isShiftKeyDown()) return;

        ItemStack main = event.getItemStack();
        if (main.getItem() instanceof CustomBrewFlaskItem && isLeonardsUrn(sp.getOffhandItem())) {
            ItemStack urn = sp.getOffhandItem();
            int slots = maxSlots(urn);
            int target = -1;
            for (int i = 0; i < slots; i++) {
                if (getSlotFlask(urn, i).isEmpty()) {
                    target = i;
                    break;
                }
            }
            if (target < 0) {
                sp.displayClientMessage(Component.translatable("message.witchery_expansion.urn.full", slots)
                        .withStyle(ChatFormatting.YELLOW), true);
                event.setCanceled(true);
                return;
            }
            setSlot(urn, target, main, CHARGES_PER_FLASK);
            if (!sp.getAbilities().instabuild) main.shrink(1);
            sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.9f, 1.25f);
            sp.sendSystemMessage(Component.translatable("message.witchery_expansion.urn.loaded",
                            RUNE_NAMES[target], target + 1, slots, CHARGES_PER_FLASK)
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            event.setCanceled(true);
            return;
        }

        if (isLeonardsUrn(main) && sp.getOffhandItem().isEmpty()) {
            for (int i = maxSlots(main) - 1; i >= 0; i--) {
                ItemStack stored = getSlotFlask(main, i);
                if (!stored.isEmpty()) {
                    setSlot(main, i, ItemStack.EMPTY, 0);
                    if (!sp.getInventory().add(stored)) sp.drop(stored, false);
                    sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.8f, 0.9f);
                    sp.sendSystemMessage(Component.translatable("message.witchery_expansion.urn.unloaded", RUNE_NAMES[i])
                            .withStyle(ChatFormatting.AQUA));
                    event.setCanceled(true);
                    return;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onUrnTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!isLeonardsUrn(stack)) return;
        int slots = maxSlots(stack);
        boolean any = false;
        for (int i = 0; i < slots; i++) {
            ItemStack stored = getSlotFlask(stack, i);
            if (stored.isEmpty()) continue;
            if (!any) {
                event.getToolTip().add(Component.translatable("tooltip.witchery_expansion.urn.header")
                        .withStyle(ChatFormatting.DARK_PURPLE));
                any = true;
            }
            int charges = getSlotCharges(stack, i);
            String effId = CustomBrewFlaskItem.getEffectId(stored);
            Component effName = effId.startsWith("action:")
                    ? Component.translatable("codex.witchery_expansion.brew_" + effId.substring("action:".length()))
                    : Component.translatable("effect.witchery_expansion." + (effId.contains(":") ? effId.substring(effId.indexOf(':') + 1) : effId));
            event.getToolTip().add(Component.literal("  • " + RUNE_NAMES[i] + ": ")
                    .withStyle(ChatFormatting.GRAY)
                    .append(effName.copy().withStyle(ChatFormatting.LIGHT_PURPLE))
                    .append(Component.literal(" [" + charges + "/" + CHARGES_PER_FLASK + "]")
                            .withStyle(ChatFormatting.AQUA)));
        }
        event.getToolTip().add(Component.translatable("tooltip.witchery_expansion.urn.hint")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
