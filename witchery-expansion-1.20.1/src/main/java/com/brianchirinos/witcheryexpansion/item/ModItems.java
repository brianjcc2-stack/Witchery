package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.entity.ModEntities;
import com.brianchirinos.witcheryexpansion.faction.GothicFactionRelicItem;
import com.brianchirinos.witcheryexpansion.familiar.FamiliarCharmItem;
import com.brianchirinos.witcheryexpansion.infusion.SoulInfusionFocusItem;
import com.brianchirinos.witcheryexpansion.tailoring.ArcaneThreadItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, WitcheryExpansion.MOD_ID);

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, WitcheryExpansion.MOD_ID);

    // Core Grimoire & Symbology Wand
    public static final RegistryObject<Item> ARCANE_GRIMOIRE = ITEMS.register("arcane_grimoire",
            () -> new ItemExpansionGrimoire(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> MYSTIC_BRANCH = ITEMS.register("mystic_branch",
            () -> new MysticBranchItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> SOUL_INFUSION_FOCUS = ITEMS.register("soul_infusion_focus",
            () -> new SoulInfusionFocusItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // Witch Economy Coins, Boline, Owl Post & Reagents
    public static final RegistryObject<Item> LUNAR_OBOL = ITEMS.register("lunar_obol",
            () -> new WitchCoinItem(WitchCoinItem.CoinTier.LUNAR, new Item.Properties().stacksTo(64)));

    public static final RegistryObject<Item> SILVER_WITCH_COIN = ITEMS.register("silver_witch_coin",
            () -> new WitchCoinItem(WitchCoinItem.CoinTier.SILVER, new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> BLOOD_CROWN_COIN = ITEMS.register("blood_crown_coin",
            () -> new WitchCoinItem(WitchCoinItem.CoinTier.CROWN, new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> BOLINE = ITEMS.register("boline",
            () -> new BolineKnifeItem(new Item.Properties().durability(384).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> OWL_ORDER_SCROLL = ITEMS.register("owl_order_scroll",
            () -> new OwlOrderScrollItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> SPANISH_MOSS = ITEMS.register("spanish_moss",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> EMBER_MOSS = ITEMS.register("ember_moss",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> KOBOLDITE_DUST = ITEMS.register("koboldite_dust",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> KOBOLDITE_INGOT = ITEMS.register("koboldite_ingot",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    // Tailoring, Voodoo, Divination & Travel
    public static final RegistryObject<Item> ARCANE_THREAD = ITEMS.register("arcane_thread",
            () -> new ArcaneThreadItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> TAGLOCK_KIT = ITEMS.register("taglock_kit",
            () -> new TaglockKitItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> VOODOO_POPPET = ITEMS.register("voodoo_poppet",
            () -> new VoodooPoppetItem(new Item.Properties().durability(24).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> TAROT_DECK = ITEMS.register("tarot_deck",
            () -> new TarotDeckItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> PORTKEY = ITEMS.register("portkey",
            () -> new PortkeyItem(new Item.Properties().durability(32).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> FAMILIAR_CHARM = ITEMS.register("familiar_charm",
            () -> new FamiliarCharmItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> ENCHANTED_BROOM = ITEMS.register("enchanted_broom",
            () -> new EnchantedBroomItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    // Gothic Faction Relics (Inquisitor Order 1-10, Vampire Penumbra QoL, Werewolf Wild Hunt Horn)
    public static final RegistryObject<Item> INQUISITOR_SEAL = ITEMS.register("inquisitor_seal",
            () -> new GothicFactionRelicItem(GothicFactionRelicItem.FactionType.INQUISITOR,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> LILITH_PENUMBRA_CHALICE = ITEMS.register("lilith_penumbra_chalice",
            () -> new GothicFactionRelicItem(GothicFactionRelicItem.FactionType.VAMPIRE_PENUMBRA,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> WILD_HUNT_HORN = ITEMS.register("wild_hunt_horn",
            () -> new GothicFactionRelicItem(GothicFactionRelicItem.FactionType.WEREWOLF_HORN,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    // Brewing & Travel Reagents
    public static final RegistryObject<Item> FLOO_POWDER = ITEMS.register("floo_powder",
            () -> new FlooPowderItem(new Item.Properties()));

    public static final RegistryObject<Item> ANIMAGUS_ELIXIR = ITEMS.register("animagus_elixir",
            () -> new AnimagusElixirItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> CUSTOM_BREW_FLASK = ITEMS.register("custom_brew_flask",
            () -> new CustomBrewFlaskItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    // Bags & Relics
    public static final RegistryObject<Item> APOTHECARY_POUCH = ITEMS.register("apothecary_pouch",
            () -> new PortablePouchItem(false, false, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> BOTTOMLESS_SATCHEL = ITEMS.register("bottomless_satchel",
            () -> new PortablePouchItem(true, true, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> VOID_LOCKET = ITEMS.register("void_locket",
            () -> new VoidLocketItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> FLYING_MORTAR = ITEMS.register("flying_mortar",
            () -> new FlyingMortarItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> QUICKSILVER_MIRROR = ITEMS.register("quicksilver_mirror",
            () -> new QuicksilverMirrorItem(new Item.Properties().stacksTo(1).durability(64).rarity(Rarity.RARE)));

    // Folklore & Literary Relics (Pied Piper, Lovecraft, Dorian Gray)
    public static final RegistryObject<Item> PIED_BONE_PIPE = ITEMS.register("pied_bone_pipe",
            () -> new PiedBonePipeItem(new Item.Properties().stacksTo(1).durability(48).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> TOME_OF_THE_UNSEEN = ITEMS.register("tome_of_the_unseen",
            () -> new TomeUnseenItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> DORIAN_PORTRAIT = ITEMS.register("dorian_portrait",
            () -> new DorianPortraitItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // Armor & Weapons
    public static final RegistryObject<Item> INQUISITOR_CLOAK = ITEMS.register("inquisitor_cloak",
            () -> new MirrorArmorItem(ArmorItem.Type.CHESTPLATE, true,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> INQUISITOR_CROSSBOW = ITEMS.register("inquisitor_crossbow",
            () -> new InquisitorCrossbowItem(new Item.Properties().stacksTo(1).durability(1536).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> MIRROR_HELMET = ITEMS.register("mirror_helmet",
            () -> new MirrorArmorItem(ArmorItem.Type.HELMET, false,
                    new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> MIRROR_CHESTPLATE = ITEMS.register("mirror_chestplate",
            () -> new MirrorArmorItem(ArmorItem.Type.CHESTPLATE, false,
                    new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // Spawn Eggs
    public static final RegistryObject<Item> RIVAL_WITCH_SPAWN_EGG = ITEMS.register("rival_witch_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.RIVAL_WITCH, 0x2E1A47, 0x9D4EDD, new Item.Properties()));

    public static final RegistryObject<Item> RIVAL_FAMILIAR_SPAWN_EGG = ITEMS.register("rival_familiar_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.RIVAL_FAMILIAR, 0x1B4332, 0x74C69D, new Item.Properties()));

    public static final RegistryObject<Item> OCCULT_MERCHANT_SPAWN_EGG = ITEMS.register("occult_merchant_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.OCCULT_MERCHANT, 0x241638, 0xD4AF37, new Item.Properties()));

    public static final RegistryObject<Item> COVEN_SISTER_SPAWN_EGG = ITEMS.register("coven_sister_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.COVEN_SISTER, 0x3D1E54, 0x7CFF9B, new Item.Properties()));

    public static final RegistryObject<CreativeModeTab> EXPANSION_TAB = CREATIVE_TABS.register("expansion_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.witchery_expansion"))
                    .icon(() -> ARCANE_GRIMOIRE.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        for (RegistryObject<Item> entry : ITEMS.getEntries()) {
                            output.accept(entry.get());
                        }
                    })
                    .build());

    private ModItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        CREATIVE_TABS.register(modBus);
    }
}
