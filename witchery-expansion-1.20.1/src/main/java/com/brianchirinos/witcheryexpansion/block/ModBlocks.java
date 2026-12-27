package com.brianchirinos.witcheryexpansion.block;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/**
 * All custom Witchery Expansion blocks for Forge 1.20.1.
 */
public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, WitcheryExpansion.MOD_ID);

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, WitcheryExpansion.MOD_ID);

    // Floo Fire (no BlockItem — ignited via Floo Powder)
    public static final RegistryObject<Block> FLOO_FIRE = BLOCKS.register("floo_fire",
            () -> new FlooFireBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.EMERALD)
                    .noCollission()
                    .instabreak()
                    .lightLevel(s -> 15)
                    .sound(SoundType.WOOL)
                    .pushReaction(PushReaction.DESTROY)));

    // Ephemeral Hard-Light Forcefield & Photonic Bridge (Ghost of the Light Infusion)
    public static final RegistryObject<Block> LIGHT_FORCE_FIELD = BLOCKS.register("light_force_field",
            () -> new LightBridgeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIAMOND)
                    .noOcclusion()
                    .strength(3.0f, 1200.0f)
                    .lightLevel(s -> 12)
                    .sound(SoundType.AMETHYST)
                    .pushReaction(PushReaction.BLOCK)));

    // Mystical Roses & Flora
    public static final RegistryObject<Block> MOON_ROSE = registerWithItem("moon_rose",
            () -> new MysticRoseBlock(MysticRoseBlock.RoseType.MOON, roseProps().lightLevel(s -> 9)));
    public static final RegistryObject<Block> SUN_ROSE = registerWithItem("sun_rose",
            () -> new MysticRoseBlock(MysticRoseBlock.RoseType.SUN, roseProps().lightLevel(s -> 11)));
    public static final RegistryObject<Block> GRAVE_ROSE = registerWithItem("grave_rose",
            () -> new MysticRoseBlock(MysticRoseBlock.RoseType.GRAVE, roseProps()));
    public static final RegistryObject<Block> BANSHEE_ROSE = registerWithItem("banshee_rose",
            () -> new MysticRoseBlock(MysticRoseBlock.RoseType.BANSHEE, roseProps().lightLevel(s -> 6)));
    public static final RegistryObject<Block> HECATES_TEARS = registerWithItem("hecates_tears",
            () -> new MysticRoseBlock(MysticRoseBlock.RoseType.HECATE, roseProps().lightLevel(s -> 8)));

    // Ritual Candles
    public static final RegistryObject<Block> RITUAL_CANDLE = registerWithItem("ritual_candle",
            () -> new RitualFocusCandleBlock(false, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .noOcclusion()
                    .strength(0.5f)
                    .lightLevel(s -> s.getValue(RitualFocusCandleBlock.LIT) ? 13 : 0)
                    .sound(SoundType.CANDLE)));
    public static final RegistryObject<Block> SKULL_CANDLE = registerWithItem("skull_candle",
            () -> new RitualFocusCandleBlock(true, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .noOcclusion()
                    .strength(1.0f)
                    .lightLevel(s -> s.getValue(RitualFocusCandleBlock.LIT) ? 14 : 0)
                    .sound(SoundType.BONE_BLOCK)));

    // Witchcraft Furniture, Stations & Storage
    public static final RegistryObject<Block> APOTHECARY_JAR = registerWithItem("apothecary_jar",
            () -> new ApothecaryStorageBlock(false, woodFurnitureProps().sound(SoundType.GLASS)));
    public static final RegistryObject<Block> POTION_SHELF = registerWithItem("potion_shelf",
            () -> new ApothecaryStorageBlock(false, woodFurnitureProps()));
    public static final RegistryObject<Block> WITCH_RACK = registerWithItem("witch_rack",
            () -> new ApothecaryStorageBlock(false, woodFurnitureProps()));
    public static final RegistryObject<Block> BROOM_STAND = registerWithItem("broom_stand",
            () -> new ApothecaryStorageBlock(false, woodFurnitureProps()));
    public static final RegistryObject<Block> HERBALIST_DESK = registerWithItem("herbalist_desk",
            () -> new HerbalistDeskBlock(woodFurnitureProps()));
    public static final RegistryObject<Block> SPIRIT_CHIMES = registerWithItem("spirit_chimes",
            () -> new ApothecaryStorageBlock(true, woodFurnitureProps().sound(SoundType.AMETHYST)));

    public static final RegistryObject<Block> GRIMOIRE_LECTERN = registerWithItem("grimoire_lectern",
            () -> new GrimoireLecternBlock(woodFurnitureProps()));
    public static final RegistryObject<Block> ROCKING_CHAIR = registerWithItem("rocking_chair",
            () -> new RockingChairBlock(woodFurnitureProps()));

    // New Stations: Owlery Perch & Magic Pocket-Mansion Mirror (spinning_wheel uses native witchery:spinning_wheel)
    public static final RegistryObject<Block> OWLERY_PERCH = registerWithItem("owlery_perch",
            () -> new OwleryPerchBlock(woodFurnitureProps()));
    public static final RegistryObject<Block> MAGIC_MIRROR = registerWithItem("magic_mirror",
            () -> new MagicMirrorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .noOcclusion()
                    .strength(2.5f)
                    .lightLevel(s -> 7)
                    .sound(SoundType.AMETHYST)));

    // Physical Horrocrux Reliquary / Phylactery block
    public static final RegistryObject<Block> HORROCRUX_RELIQUARY = registerWithItem("horrocrux_reliquary",
            () -> new HorrocruxReliquaryBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .noOcclusion()
                    .strength(35.0f, 1200.0f)
                    .lightLevel(s -> 7)
                    .sound(SoundType.AMETHYST)));

    // 5 Pantheon Deity Shrine Statues (talk, pray ×1.5, Miracle, passive Sanctum Aura)
    public static final RegistryObject<Block> STATUE_LEONARD = registerWithItem("statue_leonard",
            () -> new DeityStatueBlock(com.brianchirinos.witcheryexpansion.devotion.Deity.LEONARD, statueProps(MapColor.COLOR_PURPLE)));
    public static final RegistryObject<Block> STATUE_LILITH = registerWithItem("statue_lilith",
            () -> new DeityStatueBlock(com.brianchirinos.witcheryexpansion.devotion.Deity.LILITH, statueProps(MapColor.COLOR_RED)));
    public static final RegistryObject<Block> STATUE_HUNTSMAN = registerWithItem("statue_huntsman",
            () -> new DeityStatueBlock(com.brianchirinos.witcheryexpansion.devotion.Deity.HUNTSMAN, statueProps(MapColor.COLOR_GREEN)));
    public static final RegistryObject<Block> STATUE_DEATH = registerWithItem("statue_death",
            () -> new DeityStatueBlock(com.brianchirinos.witcheryexpansion.devotion.Deity.DEATH, statueProps(MapColor.COLOR_LIGHT_BLUE)));
    public static final RegistryObject<Block> STATUE_TORMENT = registerWithItem("statue_torment",
            () -> new DeityStatueBlock(com.brianchirinos.witcheryexpansion.devotion.Deity.TORMENT, statueProps(MapColor.COLOR_BLACK)));

    public static final RegistryObject<BlockEntityType<ApothecaryBlockEntity>> APOTHECARY_BE =
            BLOCK_ENTITIES.register("apothecary_storage", () ->
                    BlockEntityType.Builder.of(ApothecaryBlockEntity::new,
                            APOTHECARY_JAR.get(),
                            POTION_SHELF.get(),
                            WITCH_RACK.get(),
                            BROOM_STAND.get()).build(null));

    public static final RegistryObject<BlockEntityType<OwleryPerchBlockEntity>> OWLERY_PERCH_BE =
            BLOCK_ENTITIES.register("owlery_perch", () ->
                    BlockEntityType.Builder.of(OwleryPerchBlockEntity::new, OWLERY_PERCH.get()).build(null));

    private ModBlocks() {
    }

    private static BlockBehaviour.Properties roseProps() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT)
                .noCollission()
                .instabreak()
                .sound(SoundType.GRASS)
                .pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties woodFurnitureProps() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .noOcclusion()
                .strength(2.0f)
                .sound(SoundType.WOOD);
    }

    private static BlockBehaviour.Properties statueProps(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .noOcclusion()
                .strength(3.0f, 6.0f)
                .lightLevel(s -> 9)
                .sound(SoundType.DEEPSLATE);
    }

    private static <T extends Block> RegistryObject<T> registerWithItem(String name, Supplier<T> blockSupplier) {
        RegistryObject<T> block = BLOCKS.register(name, blockSupplier);
        ModItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }
}
