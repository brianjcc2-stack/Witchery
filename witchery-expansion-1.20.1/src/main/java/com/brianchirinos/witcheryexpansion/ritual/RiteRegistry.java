package com.brianchirinos.witcheryexpansion.ritual;

import art.arcane.witchery.ritual.RitualCircle;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.coven.SevenWonder;
import com.brianchirinos.witcheryexpansion.coven.SupremeWitchSavedData;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

import java.util.*;

/**
 * All 13 custom Witchery Expansion rituals ported from 1.7.10.
 * Performed physically by dropping symbolic reagents inside a valid ritual circle
 * around a Ritual Candle or Skull Candle and activating the center block.
 */
public final class RiteRegistry {
    private static final List<ExpansionRite> RITES = new ArrayList<>();
    private static boolean initialized = false;

    public static final IRitualPattern CARDINAL_SEAL = new PatternPolygon("cardinal_seal", 2, 4, 4);
    public static final IRitualPattern OCTAGON_CIRCLE = new PatternPolygon("octagon_circle", 3, 8, 6);
    public static final IRitualPattern GRAND_CIRCLE = new PatternPolygon("grand_circle", 4, 12, 8);
    public static final IRitualPattern CROSS_LINE = new PatternLine("cross_line", 2, 4);

    private RiteRegistry() {
    }

    public static synchronized void ensureInitialized() {
        if (initialized) return;
        initialized = true;

        // 1. Rite of the Horrocrux (Harry Potter / Koschei — creates a PHYSICAL Horrocrux Reliquary to hide in the world!)
        RITES.add(new ExpansionRite("horrocrux", "Rito del Horrocrux",
                MagicBranch.BLOOD, Affinity.SHADOW, "ritual_horrocrux", GRAND_CIRCLE,
                RitualCircle.LARGE_RITE, "witchery:circleglyphinfernal", 3500f,
                List.of(Items.NETHER_STAR, Items.TOTEM_OF_UNDYING), true, 120f,
                (level, pos, caster) -> MagicDataProvider.get(caster).map(data -> {
                    if (data.getMajorPath() == com.brianchirinos.witcheryexpansion.path.MajorPath.WHITE_WITCH) {
                        caster.sendSystemMessage(Component.literal("¡Un Brujo Blanco jamás puede desgarrar su alma en un Horrocrux!")
                                .withStyle(ChatFormatting.RED));
                        return false;
                    }
                    if (data.hasHorrocrux()) {
                        caster.sendSystemMessage(Component.literal("Tu alma ya está escindida en un Horrocrux activo.")
                                .withStyle(ChatFormatting.RED));
                        return false;
                    }
                    ItemStack reliquary = new ItemStack(com.brianchirinos.witcheryexpansion.block.ModBlocks.HORROCRUX_RELIQUARY.get());
                    reliquary.getOrCreateTag().putInt("SoulCharges", 3);
                    reliquary.setHoverName(Component.literal("Horrocrux de " + caster.getScoreboardName())
                            .withStyle(ChatFormatting.DARK_PURPLE));
                    level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, reliquary));

                    data.addNotoriety(35);
                    level.playSound(null, pos, SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.8f, 0.8f);
                    level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 40, 0.8, 1.0, 0.8, 0.05);
                    caster.sendSystemMessage(Component.literal("☠ ¡Has forjado tu Relicario de Horrocrux físico! Colócalo y escóndelo en el mundo para anclar tu inmortalidad (+35 Notoriedad).")
                            .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.VITALUM_VITALIS);
                    return true;
                }).orElse(false)));

        // 2. Rite of the Unbreakable Vow (Harry Potter — binds souls of nearby players to share life/potions)
        RITES.add(new ExpansionRite("unbreakable_vow", "Juramento Inquebrantable",
                MagicBranch.BLOOD, Affinity.FLAME, "ritual_unbreakable_vow", CROSS_LINE,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 1200f,
                List.of(Items.GOLDEN_APPLE, Items.BLAZE_POWDER), false, 80f,
                (level, pos, caster) -> {
                    List<ServerPlayer> nearby = level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(6.0));
                    if (nearby.size() >= 2) {
                        String vowId = UUID.randomUUID().toString();
                        for (ServerPlayer p : nearby) {
                            MagicDataProvider.get(p).ifPresent(d -> {
                                d.setUnbreakableVowId(vowId);
                                ModNetwork.syncToClient(p);
                            });
                            p.sendSystemMessage(Component.literal("✦ Tu alma ha quedado unida por el Juramento Inquebrantable.")
                                    .withStyle(ChatFormatting.LIGHT_PURPLE));
                        }
                        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 36, 1.2, 0.8, 1.2, 0.04);
                        return true;
                    }
                    // Solo invocation releases existing vow
                    return MagicDataProvider.get(caster).map(d -> {
                        if (!d.getUnbreakableVowId().isEmpty()) {
                            d.setUnbreakableVowId("");
                            caster.sendSystemMessage(Component.literal("Tu alma ha sido liberada del Juramento Inquebrantable.")
                                    .withStyle(ChatFormatting.DARK_PURPLE));
                            return true;
                        }
                        caster.sendSystemMessage(Component.literal("Se requieren al menos 2 brujas dentro del círculo para sellar el Juramento.")
                                .withStyle(ChatFormatting.RED));
                        return false;
                    }).orElse(false);
                }));

        // 3. Rite of the Philosopher's Stone (Historical Alchemy — transmutes stone/iron to iron/gold + diamonds)
        RITES.add(new ExpansionRite("philosopher_stone", "La Gran Obra (Piedra Filosofal)",
                MagicBranch.ALCHEMY, Affinity.FLAME, "ritual_philosopher_stone", OCTAGON_CIRCLE,
                RitualCircle.MEDIUM_RITE, "witchery:circleglyphritual", 3000f,
                List.of(Items.DIAMOND, Items.GOLD_BLOCK, Items.DRAGON_BREATH), false, 110f,
                (level, pos, caster) -> {
                    for (int dx = -4; dx <= 4; dx++) {
                        for (int dz = -4; dz <= 4; dz++) {
                            for (int dy = -2; dy <= 0; dy++) {
                                BlockPos bp = pos.offset(dx, dy, dz);
                                BlockState st = level.getBlockState(bp);
                                if (st.is(Blocks.IRON_BLOCK) || st.is(Blocks.IRON_ORE) || st.is(Blocks.DEEPSLATE_IRON_ORE)) {
                                    level.setBlockAndUpdate(bp, Blocks.GOLD_BLOCK.defaultBlockState());
                                } else if (st.is(Blocks.COBBLESTONE) || st.is(Blocks.GRAVEL)) {
                                    level.setBlockAndUpdate(bp, Blocks.IRON_ORE.defaultBlockState());
                                }
                            }
                        }
                    }
                    level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                            new ItemStack(Items.DIAMOND, 2)));
                    level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                            new ItemStack(Items.GOLD_INGOT, 4)));
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.TRANSMUTATION);
                    return true;
                }));

        // 4. Rite Fidelio & 5. Secret Guardian (Harry Potter — conceals & wards sanctuary allies)
        RITES.add(new ExpansionRite("fidelio", "Encantamiento Fidelio",
                MagicBranch.RITUALS, Affinity.SPIRIT, "ritual_fidelio", OCTAGON_CIRCLE,
                RitualCircle.MEDIUM_RITE, "witchery:circleglyphotherwhere", 1500f,
                List.of(Items.ENDER_EYE, Items.AMETHYST_SHARD), false, 70f,
                (level, pos, caster) -> {
                    List<ServerPlayer> allies = level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(8.0));
                    for (ServerPlayer p : allies) {
                        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 12000, 0));
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12000, 1));
                        p.addEffect(new MobEffectInstance(ModEffects.PHASE_WALK.get(), 6000, 0));
                        p.sendSystemMessage(Component.literal("✦ El Encantamiento Fidelio oculta tu presencia bajo el Guardián del Secreto.")
                                .withStyle(ChatFormatting.AQUA));
                    }
                    return true;
                }));

        RITES.add(new ExpansionRite("secret_guardian", "Velo del Guardián del Secreto",
                MagicBranch.RITUALS, Affinity.SPIRIT, "ritual_fidelio", CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphotherwhere", 800f,
                List.of(Items.FEATHER, Items.AMETHYST_SHARD), false, 50f,
                (level, pos, caster) -> {
                    caster.addEffect(new MobEffectInstance(ModEffects.SPECTRAL_SIGHT.get(), 9600, 0));
                    caster.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 9600, 2));
                    caster.sendSystemMessage(Component.literal("✦ Has jurado custodiar el santuario como Guardián del Secreto.")
                            .withStyle(ChatFormatting.AQUA));
                    return true;
                }));

        // Sabbat Beacon Rite: summons a recruitable Coven Sister without wandering 20,000 blocks!
        RITES.add(new ExpansionRite("sabbat_beacon", "Faro del Sabbat (Llamado del Aquelarre)",
                MagicBranch.RITUALS, Affinity.NATURE, null, CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 1000f,
                List.of(Items.HONEY_BOTTLE, Items.EMERALD), true, 65f,
                (level, pos, caster) -> MagicDataProvider.get(caster).map(data -> {
                    if (data.getRecruitedCovenCount() >= 6) {
                        caster.sendSystemMessage(Component.literal("Tu Aquelarre de 6 hermanas ya está completo.")
                                .withStyle(ChatFormatting.GOLD));
                        return false;
                    }
                    int nextRole = data.getRecruitedCovenCount();
                    var sister = com.brianchirinos.witcheryexpansion.entity.ModEntities.COVEN_SISTER.get().create(level);
                    if (sister != null) {
                        sister.setSisterArchetype(nextRole);
                        sister.bindToWitch(caster);
                        sister.moveTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5, 0f, 0f);
                        level.addFreshEntity(sister);
                        data.setRecruitedCovenCount(nextRole + 1);
                        caster.sendSystemMessage(Component.literal("✦ Una Hermana Peregrina responde al Faro del Sabbat y se une a tu Aquelarre ("
                                        + (nextRole + 1) + "/6)!")
                                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                        return true;
                    }
                    return false;
                }).orElse(false)));

        // 6. Rite of Legilimency (Harry Potter — divines all nearby players/entities & completes Divination Wonder)
        RITES.add(new ExpansionRite("legilimency", "Rito de Legeremancia",
                MagicBranch.SPIRIT, Affinity.SPIRIT, "ritual_legilimency", CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphotherwhere", 1200f,
                List.of(Items.ENDER_PEARL, Items.GLOW_INK_SAC), false, 65f,
                (level, pos, caster) -> {
                    List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(pos).inflate(48.0), e -> e != caster);
                    for (LivingEntity target : found) {
                        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 1200, 0));
                    }
                    caster.addEffect(new MobEffectInstance(ModEffects.COMPREHENSION.get(), 6000, 0));
                    caster.addEffect(new MobEffectInstance(ModEffects.SPECTRAL_SIGHT.get(), 6000, 0));
                    caster.sendSystemMessage(Component.literal("✦ [Legeremancia] Percibes " + found.size()
                                    + " mentes y almas en 48 bloques a la redonda.")
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.DIVINATION);
                    return true;
                }));

        // 7. Rite Morsmordre (Harry Potter — raises the Dark Mark in the sky & terrorizes foes)
        RITES.add(new ExpansionRite("morsmordre", "Marca Tenebrosa (Morsmordre)",
                MagicBranch.CURSES, Affinity.SHADOW, "ritual_morsmordre", OCTAGON_CIRCLE,
                RitualCircle.MEDIUM_RITE, "witchery:circleglyphinfernal", 2500f,
                List.of(Items.WITHER_SKELETON_SKULL, Items.EMERALD), true, 85f,
                (level, pos, caster) -> {
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 18.0, pos.getZ() + 0.5,
                            160, 4.0, 3.0, 4.0, 0.05);
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 18.0, pos.getZ() + 0.5,
                            90, 3.5, 2.5, 3.5, 0.02);
                    level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 2.0f, 0.6f);
                    List<LivingEntity> foes = level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(pos).inflate(24.0), e -> e != caster);
                    for (LivingEntity foe : foes) {
                        foe.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 1200, 1));
                        foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 400, 0));
                    }
                    caster.server.getPlayerList().broadcastSystemMessage(Component.literal(
                            "☠ ¡La Marca Tenebrosa se alza en el cielo nocturno sobre (" + pos.getX() + ", " + pos.getZ() + ")!")
                            .withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD), false);
                    return true;
                }));

        // 8. Rite of the Dementor's Kiss (Harry Potter — freezes & siphons vital soul energy)
        RITES.add(new ExpansionRite("dementor_kiss", "El Beso del Dementor",
                MagicBranch.CURSES, Affinity.FROST, "curse_dementor_kiss", OCTAGON_CIRCLE,
                RitualCircle.MEDIUM_RITE, "witchery:circleglyphinfernal", 2800f,
                List.of(Items.SOUL_SAND, Items.BLUE_ICE, Items.GHAST_TEAR), true, 95f,
                (level, pos, caster) -> {
                    List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(pos).inflate(14.0), e -> e != caster);
                    for (LivingEntity v : victims) {
                        v.setTicksFrozen(300);
                        v.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), 1200, 1));
                        v.addEffect(new MobEffectInstance(ModEffects.ETHEREAL_CHAINS.get(), 600, 1));
                        v.hurt(level.damageSources().indirectMagic(caster, caster), 10.0f);
                    }
                    caster.addEffect(new MobEffectInstance(ModEffects.MANA_SIPHON.get(), 2400, 1));
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.DESCENSUM);
                    return true;
                }));

        // 9. Rite Soul Thief (Marionette / Concilium wonder)
        RITES.add(new ExpansionRite("soul_thief", "Rito del Ladrón de Almas",
                MagicBranch.CURSES, Affinity.SHADOW, "curse_crucio", CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphinfernal", 1800f,
                List.of(Items.FERMENTED_SPIDER_EYE, Items.PHANTOM_MEMBRANE), true, 75f,
                (level, pos, caster) -> {
                    List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(pos).inflate(12.0), e -> e != caster);
                    for (LivingEntity v : victims) {
                        v.addEffect(new MobEffectInstance(ModEffects.MARIONETTE.get(), 800, 0));
                        v.addEffect(new MobEffectInstance(ModEffects.PACIFIED.get(), 800, 0));
                        caster.heal(4.0f);
                    }
                    caster.addEffect(new MobEffectInstance(ModEffects.LIFESTEAL.get(), 3600, 0));
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.CONCILIUM);
                    return true;
                }));

        // 10. Rite of the Inquisition Trial (Historical Witch Trials — purges curses & smites undead)
        RITES.add(new ExpansionRite("inquisition_trial", "Juicio de la Inquisición",
                MagicBranch.RITUALS, Affinity.STORM, "ritual_inquisition_trial", CROSS_LINE,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 1500f,
                List.of(Items.CROSSBOW, Items.GOLD_INGOT), false, 75f,
                (level, pos, caster) -> {
                    caster.removeEffect(ModEffects.SILENCE.get());
                    caster.removeEffect(ModEffects.FRAILTY.get());
                    caster.removeEffect(ModEffects.VOODOO_LINK.get());
                    List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(pos).inflate(16.0), e -> e != caster && e.getMobType() == MobType.UNDEAD);
                    for (LivingEntity undead : targets) {
                        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                        if (bolt != null) {
                            bolt.moveTo(undead.position());
                            level.addFreshEntity(bolt);
                        }
                    }
                    caster.sendSystemMessage(Component.literal("⚖ El Juicio de la Inquisición purifica las maldiciones y castiga a los impíos.")
                            .withStyle(ChatFormatting.GOLD));
                    com.brianchirinos.witcheryexpansion.demon.DemonicPactManager.breakOneContractByPurification(
                            level, caster, "Juicio de la Inquisición");
                    return true;
                }));

        // 11. Rite Awaken Vampirism (Gothic Vampire Folklore)
        RITES.add(new ExpansionRite("awaken_vampirism", "Despertar de la Sangre Inmortal",
                MagicBranch.BLOOD, Affinity.SHADOW, "ritual_awaken_vampirism", GRAND_CIRCLE,
                RitualCircle.LARGE_RITE, "witchery:circleglyphinfernal", 3500f,
                List.of(Items.REDSTONE_BLOCK, Items.GHAST_TEAR, Items.GOLDEN_CHESTPLATE), true, 120f,
                (level, pos, caster) -> MagicDataProvider.get(caster).map(data -> {
                    data.setVampireAwakened(true);
                    caster.addEffect(new MobEffectInstance(ModEffects.LIFESTEAL.get(), 18000, 1));
                    caster.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 18000, 0));
                    caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 18000, 0));
                    level.playSound(null, pos, SoundEvents.AMBIENT_CAVE.value(), SoundSource.PLAYERS, 1.0f, 0.8f);
                    caster.sendSystemMessage(Component.literal("🩸 La sed inmortal despierta en tus venas. La noche te pertenece.")
                            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                    return true;
                }).orElse(false)));

        // 12. Rite Promised Land (Nature sanctuary & rapid crop bloom)
        RITES.add(new ExpansionRite("promised_land", "Rito de la Tierra Prometida",
                MagicBranch.NATURE, Affinity.NATURE, null, CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 1000f,
                List.of(Items.WHEAT_SEEDS, Items.BONE_MEAL, Items.HONEY_BOTTLE), false, 55f,
                (level, pos, caster) -> {
                    for (int dx = -6; dx <= 6; dx++) {
                        for (int dz = -6; dz <= 6; dz++) {
                            for (int dy = -1; dy <= 2; dy++) {
                                BlockPos bp = pos.offset(dx, dy, dz);
                                BlockState st = level.getBlockState(bp);
                                if (st.getBlock() instanceof BonemealableBlock growable
                                        && growable.isValidBonemealTarget(level, bp, st, false)) {
                                    growable.performBonemeal(level, level.random, bp, st);
                                }
                            }
                        }
                    }
                    caster.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 6000, 1));
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.TELEKINESIS);
                    return true;
                }));

        // 13. Rite of Annihilation (Primordial Fire cataclysm — Thermokinesis wonder)
        RITES.add(new ExpansionRite("annihilation", "Rito de Aniquilación Primordial",
                MagicBranch.CURSES, Affinity.FLAME, null, OCTAGON_CIRCLE,
                RitualCircle.MEDIUM_RITE, "witchery:circleglyphinfernal", 2200f,
                List.of(Items.BLAZE_ROD, Items.MAGMA_CREAM, Items.GUNPOWDER), false, 90f,
                (level, pos, caster) -> {
                    List<LivingEntity> foes = level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(pos).inflate(14.0), e -> e != caster);
                    for (LivingEntity foe : foes) {
                        foe.setSecondsOnFire(10);
                        foe.hurt(level.damageSources().indirectMagic(caster, caster), 14.0f);
                    }
                    level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                            120, 4.0, 1.5, 4.0, 0.12);
                    level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2f, 0.8f);
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.THERMOKINESIS);
                    return true;
                }));

        // 14. Rite of the White Flame & Dawn Purification (Purifies cursed paths OR initiates/advances White Witch / Auror!)
        RITES.add(new ExpansionRite("white_flame", "Rito de la Llama Blanca y Purificación del Alba",
                MagicBranch.RITUALS, Affinity.SPIRIT, null, CROSS_LINE,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 1500f,
                List.of(Items.GOLDEN_APPLE, Items.AMETHYST_SHARD, Items.MILK_BUCKET), false, 95f,
                (level, pos, caster) -> MagicDataProvider.get(caster).map(data -> {
                    if (com.brianchirinos.witcheryexpansion.demon.DemonicPactManager.breakOneContractByPurification(
                            level, caster, "Rito de la Llama Blanca")) {
                        data.setNotoriety(Math.max(0, data.getNotoriety() - 15));
                        return true;
                    }
                    if (data.getMajorPath() != com.brianchirinos.witcheryexpansion.path.MajorPath.NONE
                            && data.getMajorPath() != com.brianchirinos.witcheryexpansion.path.MajorPath.WHITE_WITCH) {
                        // Purifies existing Path (Vampire, Werewolf, or Animagus) back to pure Mortal!
                        String oldPath = Component.translatable(data.getMajorPath().getTranslationKey()).getString();
                        data.setMajorPath(com.brianchirinos.witcheryexpansion.path.MajorPath.NONE);
                        data.setNotoriety(0);
                        com.brianchirinos.witcheryexpansion.path.MorphManager.setMorph(caster,
                                com.brianchirinos.witcheryexpansion.path.ActiveMorph.HUMAN);
                        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 45, 0.8, 1.0, 0.8, 0.08);
                        caster.sendSystemMessage(Component.literal("☀ ¡La Llama del Alba ha purificado tu alma de la senda "
                                        + oldPath + " y limpiado tu Notoriedad! Realízalo otra vez si deseas consagrarte como Brujo Blanco.")
                                .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
                        return true;
                    }
                    if (data.hasHorrocrux()) {
                        caster.sendSystemMessage(Component.literal("No puedes consagrarte como Brujo Blanco mientras poseas un Horrocrux.")
                                .withStyle(ChatFormatting.RED));
                        return false;
                    }
                    int nextLvl = data.getMajorPath() == com.brianchirinos.witcheryexpansion.path.MajorPath.WHITE_WITCH
                            ? Math.min(10, data.getMajorPathLevel() + 1)
                            : 1;
                    data.setMajorPath(com.brianchirinos.witcheryexpansion.path.MajorPath.WHITE_WITCH);
                    data.setMajorPathLevel(nextLvl);
                    data.setNotoriety(0);
                    level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 60, 1.0, 1.2, 1.0, 0.1);
                    caster.sendSystemMessage(Component.literal("☀ ¡Consagrado en la Orden de la Llama Blanca! Nivel de Brujo Blanco / Auror: "
                                    + nextLvl + "/10 (/auror guia)")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    return true;
                }).orElse(false)));

        // 15. Rite of the Blood Moon (Initiates or advances the Werewolf Path under the night sky!)
        RITES.add(new ExpansionRite("blood_moon", "Rito de la Luna de Sangre (Licantropía)",
                MagicBranch.NATURE, Affinity.SHADOW, null, OCTAGON_CIRCLE,
                RitualCircle.MEDIUM_RITE, "witchery:circleglyphinfernal", 2000f,
                List.of(Items.BONE, Items.MUTTON, Items.REDSTONE), true, 90f,
                (level, pos, caster) -> MagicDataProvider.get(caster).map(data -> {
                    if (data.getMajorPath() != com.brianchirinos.witcheryexpansion.path.MajorPath.NONE
                            && data.getMajorPath() != com.brianchirinos.witcheryexpansion.path.MajorPath.WEREWOLF) {
                        caster.sendSystemMessage(Component.literal("Tu cuerpo ya sigue otra Senda. Purifícate primero con el Rito de la Llama Blanca.")
                                .withStyle(ChatFormatting.RED));
                        return false;
                    }
                    int nextLvl = data.getMajorPath() == com.brianchirinos.witcheryexpansion.path.MajorPath.WEREWOLF
                            ? Math.min(10, data.getMajorPathLevel() + 1)
                            : 1;
                    data.setMajorPath(com.brianchirinos.witcheryexpansion.path.MajorPath.WEREWOLF);
                    data.setMajorPathLevel(nextLvl);
                    data.addNotoriety(15);
                    level.playSound(null, pos, SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 1.3f, 0.75f);
                    caster.sendSystemMessage(Component.literal("🐺 ¡La maldición salvaje de la Luna despierta en tu sangre! Nivel de Licántropo: "
                                    + nextLvl + "/10 (/werewolf guia)")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    return true;
                }).orElse(false)));

        // 16. Rite of the Dark Oath (Initiates or advances Dark Witch / Death Eater Path — opposite of White Witch / Auror!)
        RITES.add(new ExpansionRite("dark_oath", "Rito del Juramento Tenebroso (Marca Oscura)",
                MagicBranch.CURSES, Affinity.SHADOW, null, OCTAGON_CIRCLE,
                RitualCircle.MEDIUM_RITE, "witchery:circleglyphinfernal", 2500f,
                List.of(Items.WITHER_SKELETON_SKULL, Items.REDSTONE, Items.BONE), true, 100f,
                (level, pos, caster) -> MagicDataProvider.get(caster).map(data -> {
                    if (data.getMajorPath() != com.brianchirinos.witcheryexpansion.path.MajorPath.NONE
                            && data.getMajorPath() != com.brianchirinos.witcheryexpansion.path.MajorPath.DARK_WITCH) {
                        caster.sendSystemMessage(Component.literal("Tu alma ya sigue otra Senda Mayor. Purifícate primero con el Rito de la Llama Blanca.")
                                .withStyle(ChatFormatting.RED));
                        return false;
                    }
                    if (data.getMajorPath() == com.brianchirinos.witcheryexpansion.path.MajorPath.DARK_WITCH) {
                        com.brianchirinos.witcheryexpansion.command.DarkWitchCommand.awardDarkXp(caster, 90f);
                    } else {
                        data.setMajorPath(com.brianchirinos.witcheryexpansion.path.MajorPath.DARK_WITCH);
                        data.setMajorPathLevel(1);
                        data.setAurorSmokeStyle(false);
                    }
                    data.addNotoriety(25);
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5,
                            60, 1.0, 1.5, 1.0, 0.05);
                    level.playSound(null, pos, SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 1.0f, 0.75f);
                    caster.sendSystemMessage(Component.literal("☠ ¡La Marca Tenebrosa arde en tu antebrazo! Nivel de Brujo Tenebroso: "
                                    + data.getMajorPathLevel() + "/10 (/tenebroso guia)")
                            .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                    return true;
                }).orElse(false)));

        // 17. Rite of Veil Transcendence (Initiates or advances Spirit Walker Path — opposite of Animagus Nature Path!)
        RITES.add(new ExpansionRite("veil_transcendence", "Rito de Trascendencia del Velo (Senda Espiritual)",
                MagicBranch.SPIRIT, Affinity.SPIRIT, null, OCTAGON_CIRCLE,
                RitualCircle.MEDIUM_RITE, "witchery:circleglyphotherwhere", 2000f,
                List.of(Items.SOUL_SAND, Items.AMETHYST_SHARD, Items.PHANTOM_MEMBRANE), true, 95f,
                (level, pos, caster) -> MagicDataProvider.get(caster).map(data -> {
                    if (data.getMajorPath() != com.brianchirinos.witcheryexpansion.path.MajorPath.NONE
                            && data.getMajorPath() != com.brianchirinos.witcheryexpansion.path.MajorPath.SPIRIT_WALKER) {
                        caster.sendSystemMessage(Component.literal("Tu esencia ya está anclada a otra Senda Mayor. Purifícate primero con el Rito de la Llama Blanca.")
                                .withStyle(ChatFormatting.RED));
                        return false;
                    }
                    if (data.getMajorPath() == com.brianchirinos.witcheryexpansion.path.MajorPath.SPIRIT_WALKER) {
                        com.brianchirinos.witcheryexpansion.path.SpiritSubsystem.awardSpiritXp(caster, 90f);
                    } else {
                        data.setMajorPath(com.brianchirinos.witcheryexpansion.path.MajorPath.SPIRIT_WALKER);
                        data.setMajorPathLevel(1);
                    }
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                            55, 0.9, 1.3, 0.9, 0.04);
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.15f);
                    caster.sendSystemMessage(Component.literal("👻 ¡Has cruzado el umbral ectoplásmico! Nivel de Senda Espiritual: "
                                    + data.getMajorPathLevel() + "/10 (/spirit guia)")
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                    return true;
                }).orElse(false)));

        // --- 15 NEW VANILLA / NATURE / EXPLORATION / SANCTUARY RITUALS (MnA-inspired, Witchery-native) ---

        // 18. Verdant Regrowth (Rito de Reforestación / Claro Antiguo)
        RITES.add(new ExpansionRite("verdant_regrowth", "Rito de Reforestación",
                MagicBranch.NATURE, Affinity.NATURE, "ritual_verdant_regrowth", CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 750f,
                List.of(Items.MOSS_BLOCK, Items.BONE_MEAL, Items.OAK_SAPLING), false, 45f,
                (level, pos, caster) -> {
                    int restored = performVerdantRegrowth(level, pos, 7);
                    caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.verdant_regrowth", restored)
                            .withStyle(ChatFormatting.GREEN));
                    return true;
                }));

        // 19. Aurora & Twilight (Rito de la Aurora y el Crepúsculo — complements native Total Eclipse)
        RITES.add(new ExpansionRite("aurora_twilight", "Rito de la Aurora y el Crepúsculo",
                MagicBranch.RITUALS, Affinity.SPIRIT, "ritual_aurora_twilight", OCTAGON_CIRCLE,
                RitualCircle.MEDIUM_RITE, "witchery:circleglyphritual", 1400f,
                List.of(Items.GLOWSTONE_DUST, Items.CLOCK, Items.AMETHYST_SHARD), false, 60f,
                (level, pos, caster) -> {
                    long cur = level.getDayTime();
                    long timeOfDay = cur % 24000L;
                    long nextDayBase = cur - timeOfDay;
                    boolean toDawn = timeOfDay >= 12500L && timeOfDay < 23500L;
                    long target = toDawn ? (nextDayBase + 24000L) : (nextDayBase + 12800L);
                    level.setDayTime(target);
                    level.sendParticles(toDawn ? ParticleTypes.END_ROD : ParticleTypes.WITCH,
                            pos.getX() + 0.5, pos.getY() + 3.0, pos.getZ() + 0.5, 65, 3.0, 2.5, 3.0, 0.05);
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.WEATHER, 1.3f, toDawn ? 1.35f : 0.7f);
                    caster.sendSystemMessage(Component.translatable(toDawn
                                    ? "message.witchery_expansion.rite.aurora_dawn"
                                    : "message.witchery_expansion.rite.aurora_dusk")
                            .withStyle(toDawn ? ChatFormatting.YELLOW : ChatFormatting.LIGHT_PURPLE));
                    return true;
                }));

        // 20. Dew Spring (Rito del Manantial / Rocío)
        RITES.add(new ExpansionRite("dew_spring", "Rito del Manantial y el Rocío",
                MagicBranch.NATURE, Affinity.FROST, "ritual_dew_spring", CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 800f,
                List.of(Items.LILY_PAD, Items.WATER_BUCKET, Items.PRISMARINE_SHARD), false, 45f,
                (level, pos, caster) -> {
                    int hydrated = 0;
                    for (BlockPos bp : BlockPos.betweenClosed(pos.offset(-6, -1, -6), pos.offset(6, 1, 6))) {
                        BlockState st = level.getBlockState(bp);
                        if (st.is(Blocks.FARMLAND) && st.hasProperty(net.minecraft.world.level.block.FarmBlock.MOISTURE)) {
                            level.setBlockAndUpdate(bp, st.setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7));
                            hydrated++;
                        } else if (st.is(Blocks.CAULDRON)) {
                            level.setBlockAndUpdate(bp, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
                            hydrated++;
                        }
                    }
                    // Tiny natural mossy spring basin 4 blocks away if space is natural/replaceable
                    BlockPos spring = pos.east(4);
                    if (level.getBlockState(spring.below()).isSolid() && !level.getBlockState(spring.below()).is(Blocks.BEDROCK)) {
                        for (int dx = -1; dx <= 1; dx++) {
                            for (int dz = -1; dz <= 1; dz++) {
                                BlockPos sp = spring.offset(dx, -1, dz);
                                BlockState cur = level.getBlockState(sp);
                                if (cur.is(Blocks.GRASS_BLOCK) || cur.is(Blocks.DIRT) || cur.is(Blocks.SAND) || cur.is(Blocks.COARSE_DIRT)) {
                                    level.setBlockAndUpdate(sp, (dx == 0 && dz == 0) ? Blocks.WATER.defaultBlockState() : Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                                }
                            }
                        }
                    }
                    level.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 45, 2.5, 0.5, 2.5, 0.08);
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0f, 1.05f);
                    caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.dew_spring", hydrated)
                            .withStyle(ChatFormatting.AQUA));
                    return true;
                }));

        // 21. Spring Pollination (Rito de Polinización)
        RITES.add(new ExpansionRite("spring_pollination", "Rito de Polinización",
                MagicBranch.HERBOLOGY, Affinity.NATURE, "ritual_spring_pollination", CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 700f,
                List.of(Items.HONEYCOMB, Items.DANDELION, Items.POPPY), false, 45f,
                (level, pos, caster) -> {
                    for (Animal a : level.getEntitiesOfClass(Animal.class, new AABB(pos).inflate(14.0))) {
                        a.heal(a.getMaxHealth());
                    }
                    for (Bee bee : level.getEntitiesOfClass(Bee.class, new AABB(pos).inflate(20.0))) {
                        bee.stopBeingAngry();
                        bee.heal(bee.getMaxHealth());
                    }
                    for (BlockPos bp : BlockPos.betweenClosed(pos.offset(-8, -2, -8), pos.offset(8, 3, 8))) {
                        if (level.getBlockEntity(bp) instanceof BeehiveBlockEntity) {
                            BlockState st = level.getBlockState(bp);
                            if (st.hasProperty(net.minecraft.world.level.block.BeehiveBlock.HONEY_LEVEL)) {
                                int cur = st.getValue(net.minecraft.world.level.block.BeehiveBlock.HONEY_LEVEL);
                                level.setBlockAndUpdate(bp, st.setValue(net.minecraft.world.level.block.BeehiveBlock.HONEY_LEVEL, Math.min(5, cur + 2)));
                            }
                        } else if (level.getBlockState(bp).is(BlockTags.FLOWERS) && level.random.nextInt(4) == 0) {
                            BlockPos adj = bp.offset(level.random.nextInt(3) - 1, 0, level.random.nextInt(3) - 1);
                            if (level.isEmptyBlock(adj) && level.getBlockState(adj.below()).is(BlockTags.DIRT)) {
                                level.setBlockAndUpdate(adj, level.getBlockState(bp));
                            }
                        }
                    }
                    level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 40, 2.5, 1.0, 2.5, 0.05);
                    caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.spring_pollination")
                            .withStyle(ChatFormatting.YELLOW));
                    return true;
                }));

        // 22. Earthen Steppes (Peldaños de Tierra — MnA-inspired rustic descending staircase!)
        RITES.add(new ExpansionRite("earthen_steppes", "Peldaños de Tierra",
                MagicBranch.NATURE, Affinity.NATURE, "ritual_earthen_steppes", CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 950f,
                List.of(Items.IRON_PICKAXE, Items.COBBLESTONE, Items.TORCH), false, 55f,
                (level, pos, caster) -> {
                    int steps = carveEarthenSteppes(level, pos, caster.getDirection());
                    caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.earthen_steppes", steps)
                            .withStyle(ChatFormatting.GREEN));
                    return steps > 0;
                }));

        // 23. Root Bridge / Path (Puente de Raíces y Sendero)
        RITES.add(new ExpansionRite("root_bridge", "Puente de Raíces y Sendero",
                MagicBranch.NATURE, Affinity.NATURE, "ritual_root_bridge", CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 750f,
                List.of(Items.OAK_PLANKS, Items.VINE, Items.MOSS_CARPET), false, 45f,
                (level, pos, caster) -> {
                    int placed = buildRootBridge(level, pos, caster.getDirection(), 14);
                    caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.root_bridge", placed)
                            .withStyle(ChatFormatting.GREEN));
                    return placed > 0;
                }));

        // 24. Wayfarer's Camp (Vivac del Caminante)
        RITES.add(new ExpansionRite("wayfarer_camp", "Vivac del Caminante",
                MagicBranch.RITUALS, Affinity.FLAME, "ritual_wayfarer_camp", CROSS_LINE,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 600f,
                List.of(Items.CAMPFIRE, Items.LANTERN, Items.OAK_LOG), false, 35f,
                (level, pos, caster) -> {
                    buildWayfarerCamp(level, pos);
                    caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.wayfarer_camp")
                            .withStyle(ChatFormatting.GOLD));
                    return true;
                }));

        // 25. Gathered Harvest (Rito de la Cosecha Recogida)
        RITES.add(new ExpansionRite("gathered_harvest", "Rito de la Cosecha Recogida",
                MagicBranch.HERBOLOGY, Affinity.NATURE, "ritual_gathered_harvest", CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 850f,
                List.of(Items.IRON_HOE, Items.HAY_BLOCK, Items.BREAD), false, 50f,
                (level, pos, caster) -> {
                    int count = performGatheredHarvest(level, pos, 12);
                    caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.gathered_harvest", count)
                            .withStyle(ChatFormatting.GREEN));
                    return true;
                }));

        // 26. Clearing Serenity (Rito de Serenidad del Claro — 3 Minecraft days ward)
        RITES.add(new ExpansionRite("clearing_serenity", "Rito de Serenidad del Claro",
                MagicBranch.RITUALS, Affinity.SPIRIT, "ritual_clearing_serenity", OCTAGON_CIRCLE,
                RitualCircle.MEDIUM_RITE, "witchery:circleglyphritual", 1300f,
                List.of(Items.WHITE_CANDLE, Items.LANTERN, Items.FEATHER), false, 65f,
                (level, pos, caster) -> {
                    com.brianchirinos.witcheryexpansion.world.LegacyWorldSavedData.get(level)
                            .setSerenityWard(level.dimension().location().toString(), pos, 32, level.getGameTime() + 72000L);
                    level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 50, 2.5, 1.0, 2.5, 0.04);
                    caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.clearing_serenity")
                            .withStyle(ChatFormatting.AQUA));
                    return true;
                }));

        // 27. Echo of Memory (Rito de Memoria / Eco de XP — fair ~25% ritual loss)
        RITES.add(new ExpansionRite("echo_memory", "Rito de Memoria (Eco de XP)",
                MagicBranch.SPIRIT, Affinity.SPIRIT, "ritual_echo_memory", CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphotherwhere", 650f,
                List.of(Items.GLASS_BOTTLE, Items.LAPIS_LAZULI, Items.BOOK), false, 35f,
                (level, pos, caster) -> {
                    if (caster.totalExperience < 100 && !caster.isCreative()) {
                        caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.echo_need_xp")
                                .withStyle(ChatFormatting.RED));
                        return false;
                    }
                    if (!caster.isCreative()) caster.giveExperiencePoints(-100);
                    level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                            new ItemStack(Items.EXPERIENCE_BOTTLE, 8)));
                    caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.echo_done")
                            .withStyle(ChatFormatting.AQUA));
                    return true;
                }));

        // --- Flexible-catalyst rites (listed here for Codex/API visibility, executed by tryPerformFlexibleRitual) ---
        RITES.add(new ExpansionRite("cold_breeze", "Rito de la Brisa Helada / Deshielo",
                MagicBranch.NATURE, Affinity.FROST, "ritual_cold_breeze", CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 800f,
                List.of(Items.FEATHER, Items.SNOWBALL), false, 45f, (l, p, c) -> false));

        RITES.add(new ExpansionRite("druid_soil", "Rito del Suelo Druídico",
                MagicBranch.HERBOLOGY, Affinity.NATURE, "ritual_druid_soil", CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 850f,
                List.of(Items.DIRT, Items.MOSS_BLOCK), false, 45f, (l, p, c) -> false));

        RITES.add(new ExpansionRite("dowsing_compass", "Rito de la Brújula de Zahorí",
                MagicBranch.SPIRIT, Affinity.SPIRIT, "ritual_dowsing_compass", OCTAGON_CIRCLE,
                RitualCircle.MEDIUM_RITE, "witchery:circleglyphotherwhere", 1100f,
                List.of(Items.COMPASS, Items.MOSS_BLOCK), false, 60f, (l, p, c) -> false));

        RITES.add(new ExpansionRite("relic_purify", "Rito de Purificación de Reliquias",
                MagicBranch.RITUALS, Affinity.SPIRIT, "ritual_relic_purify", OCTAGON_CIRCLE,
                RitualCircle.MEDIUM_RITE, "witchery:circleglyphritual", 1800f,
                List.of(Items.AMETHYST_SHARD, Items.GHAST_TEAR), false, 70f, (l, p, c) -> false));

        RITES.add(new ExpansionRite("workshop_mend", "Rito de Restauración del Taller",
                MagicBranch.ALCHEMY, Affinity.FLAME, "ritual_workshop_mend", CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphritual", 950f,
                List.of(Items.FLINT, Items.IRON_INGOT), false, 45f, (l, p, c) -> false));

        // --- Phase 1 Demonic Pacts (Realizes Codex entries: ritual_faustian_contract & relic_black_phillip) ---
        RITES.add(new ExpansionRite("faustian_contract", "Contrato Faustiano",
                MagicBranch.BLOOD, Affinity.FLAME, "ritual_faustian_contract", OCTAGON_CIRCLE,
                RitualCircle.MEDIUM_RITE, "witchery:circleglyphinfernal", 2200f,
                List.of(Items.PAPER, Items.BONE, Items.BLAZE_POWDER), true, 90f,
                (level, pos, caster) -> {
                    ItemStack parchment = com.brianchirinos.witcheryexpansion.demon.DemonicPactManager.createUnsignedParchment(
                            com.brianchirinos.witcheryexpansion.demon.FaustianClause.POWER);
                    ItemStack off = caster.getOffhandItem();
                    if (WitcheryCompat.isTaglockKit(off)
                            && !com.brianchirinos.witcheryexpansion.integration.NativeToolData.getBoundName(off).isEmpty()) {
                        var rec = com.brianchirinos.witcheryexpansion.demon.DemonicPactManager.signContract(
                                level, caster, com.brianchirinos.witcheryexpansion.demon.DemonPatron.DEMON,
                                com.brianchirinos.witcheryexpansion.demon.FaustianClause.POWER, null, "", parchment);
                        if (rec != null) {
                            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, parchment));
                            return true;
                        }
                        return false;
                    }
                    level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, parchment));
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 32, 0.7, 0.9, 0.7, 0.04);
                    level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 0.65f);
                    caster.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.rite_forged")
                            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                    return true;
                }));

        RITES.add(new ExpansionRite("black_phillip", "Invocación de Black Phillip",
                MagicBranch.BLOOD, Affinity.SHADOW, "relic_black_phillip", CARDINAL_SEAL,
                RitualCircle.SMALL_RITE, "witchery:circleglyphinfernal", 1400f,
                List.of(Items.APPLE, Items.CANDLE, Items.COAL), true, 75f,
                (level, pos, caster) -> com.brianchirinos.witcheryexpansion.demon.DemonicPactManager.summonBlackPhillip(level, pos, caster)));
    }

    public static List<ExpansionRite> all() {
        ensureInitialized();
        return Collections.unmodifiableList(RITES);
    }

    /**
     * Attempts to match and execute a physical ritual centered at `center`.
     * Accepts native AuramMods/Witchery chalk RitualCircles (required when triggered from
     * witchery:circle golden heart glyphs) and draws power from the nearest AltarBlockEntity.
     */
    public static boolean tryPerformRitual(ServerLevel level, BlockPos center, ServerPlayer caster) {
        ensureInitialized();
        if (caster.hasEffect(ModEffects.SILENCE.get())) {
            caster.displayClientMessage(Component.literal("Tu magia está silenciada.")
                    .withStyle(ChatFormatting.DARK_RED), true);
            return false;
        }

        boolean isGoldenHeart = WitcheryCompat.isGoldenCircleHeart(level.getBlockState(center));
        List<ItemEntity> dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(4.0));
        if (dropped.isEmpty()) return false;

        boolean isNight = (level.getDayTime() % 24000L) >= 13000L && (level.getDayTime() % 24000L) <= 23000L;

        // 0. Check flexible-catalyst MnA-inspired rituals first (Dowsing Compass, Cold Breeze, Druid Soil, Relic Purify, Workshop Mend)
        if (tryPerformFlexibleRitual(level, center, caster, dropped, isGoldenHeart)) {
            return true;
        }

        // Sort fixed-reagent rites by descending specificity so larger reagent sets match before subsets
        List<ExpansionRite> ordered = new ArrayList<>(RITES);
        ordered.sort(Comparator.comparingInt((ExpansionRite r) -> r.sacrificeItems().size()).reversed());

        for (ExpansionRite rite : ordered) {
            if (isFlexibleRiteId(rite.id())) continue;
            if (!hasAllReagents(dropped, rite.sacrificeItems())) continue;

            if (rite.requiresNight() && !isNight) {
                triggerFolkloreBackfire(level, center, caster, rite, true);
                caster.sendSystemMessage(Component.literal("El " + rite.displayName() + " solo puede realizarse bajo la noche.")
                        .withStyle(ChatFormatting.RED));
                return true;
            }

            boolean nativeCircleValid = WitcheryCompat.matchesNativeRitualCircle(
                    level, center, rite.nativeCircle(), rite.nativeGlyphId());
            boolean candleFocusValid = !isGoldenHeart && rite.pattern().matches(level, center);

            if (!nativeCircleValid && !candleFocusValid) {
                int missing = projectCircleGuide(level, center, rite.nativeCircle(), rite.nativeGlyphId());
                caster.sendSystemMessage(Component.literal("⚠ Círculo incompleto para " + rite.displayName()
                                + " (faltan " + missing + " glifos marcados con polvo luminoso). Requiere " + rite.describeCircleRequirement() + ".")
                        .withStyle(ChatFormatting.YELLOW));
                return true;
            }

            // Apply Altar discount from Vocation/Attire + Cooperative Coven Chanting + Serene Seasons / Sabbat!
            List<LivingEntity> chanters = findCooperativeCovenChanters(level, center, caster);
            float effectiveCost = computeEffectiveRitualCost(level, caster, rite, chanters.size());

            // Require and consume Altar power from the nearest native Witchery AltarBlockEntity
            if (!WitcheryCompat.consumeAltarPower(level, center, effectiveCost)) {
                triggerFolkloreBackfire(level, center, caster, rite, false);
                float avail = WitcheryCompat.getAvailableAltarPower(level, center);
                String diag = avail < 0f
                        ? "No hay ningún Altar de Witchery en rango (≤16 bloques)."
                        : ("Disponible: " + Math.round(avail) + " / Requerido: " + Math.round(effectiveCost));
                caster.sendSystemMessage(Component.literal("⚡ Poder de Altar insuficiente para " + rite.displayName()
                                + " (" + diag + ").")
                        .withStyle(ChatFormatting.RED));
                return true;
            }

            if (rite.action().execute(level, center, caster)) {
                consumeReagents(dropped, rite.sacrificeItems());
                emitCooperativeCovenBeams(level, center, caster, chanters);
                level.playSound(null, center, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, 0.9f);
                level.sendParticles(ParticleTypes.WITCH, center.getX() + 0.5, center.getY() + 0.8, center.getZ() + 0.5,
                        32, 1.2, 0.8, 1.2, 0.08);

                float seasonalXp = computeSeasonalXpMultiplier(level, rite) + Math.min(0.30f, chanters.size() * 0.10f);
                MagicDataProvider.get(caster).ifPresent(data -> {
                    data.addXp(rite.xpReward() * seasonalXp, rite.branch());
                    data.shiftAffinity(rite.affinity(), 3.0f);
                    data.recordMagicActivity(level.getGameTime());
                    ModNetwork.syncToClient(caster);
                });
                // Co-chanting player witches also earn 50% cooperative ritual XP!
                for (LivingEntity chanter : chanters) {
                    if (chanter instanceof ServerPlayer ally) {
                        MagicDataProvider.get(ally).ifPresent(ad -> {
                            ad.addXp(rite.xpReward() * 0.50f, rite.branch());
                            ModNetwork.syncToClient(ally);
                        });
                    }
                }
                notifySabbatResonanceIfActive(level, caster, rite);
                SupremeWitchSavedData.evaluateSupremeThrone(caster.server);
                return true;
            }
            return true;
        }
        return false;
    }

    private static boolean hasAllReagents(List<ItemEntity> dropped, List<Item> required) {
        for (Item req : required) {
            boolean found = false;
            for (ItemEntity entity : dropped) {
                if (!entity.getItem().isEmpty() && entity.getItem().is(req)) {
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        return true;
    }

    private static void consumeReagents(List<ItemEntity> dropped, List<Item> required) {
        for (Item req : required) {
            for (ItemEntity entity : dropped) {
                ItemStack stack = entity.getItem();
                if (!stack.isEmpty() && stack.is(req)) {
                    stack.shrink(1);
                    if (stack.isEmpty()) entity.discard();
                    break;
                }
            }
        }
    }

    private static boolean isFlexibleRiteId(String id) {
        return "cold_breeze".equals(id) || "druid_soil".equals(id) || "dowsing_compass".equals(id)
                || "relic_purify".equals(id) || "workshop_mend".equals(id);
    }

    /**
     * #1 QoL: Projects faint ghost-dust particles at every missing native chalk glyph position.
     * Zero power creep — players still craft and draw every chalk glyph physically.
     */
    public static int projectCircleGuide(ServerLevel level, BlockPos center, RitualCircle circle, String glyphBlockId) {
        var glyphBlock = WitcheryCompat.resolveBlock(glyphBlockId);
        int missing = 0;
        Vector3f color = switch (glyphBlockId) {
            case "witchery:circleglyphotherwhere" -> new Vector3f(0.75f, 0.30f, 0.95f);
            case "witchery:circleglyphinfernal" -> new Vector3f(0.95f, 0.22f, 0.22f);
            default -> new Vector3f(0.96f, 0.96f, 0.88f);
        };
        DustParticleOptions dust = new DustParticleOptions(color, 1.2f);
        for (BlockPos offset : circle.offsets()) {
            BlockPos bp = center.offset(offset);
            boolean present = glyphBlock != null && level.getBlockState(bp).is(glyphBlock);
            if (!present) {
                missing++;
                level.sendParticles(dust, bp.getX() + 0.5, bp.getY() + 0.25, bp.getZ() + 0.5, 4, 0.08, 0.12, 0.08, 0.0);
            }
        }
        return missing;
    }

    /**
     * Finds up to 3 allied witches (other players OR bound CovenSisterEntities) standing within 7 blocks
     * around the ritual circle to join in a Cooperative Coven Chant (-15% Altar cost per witch, up to -45%).
     */
    private static List<LivingEntity> findCooperativeCovenChanters(ServerLevel level, BlockPos center, ServerPlayer caster) {
        List<LivingEntity> allies = new ArrayList<>();
        AABB box = new AABB(center).inflate(7.0);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            if (!p.getUUID().equals(caster.getUUID()) && !p.isSpectator() && allies.size() < 3) {
                allies.add(p);
            }
        }
        for (com.brianchirinos.witcheryexpansion.entity.CovenSisterEntity sister :
                level.getEntitiesOfClass(com.brianchirinos.witcheryexpansion.entity.CovenSisterEntity.class, box)) {
            if (allies.size() >= 3) break;
            if (sister.isAlive() && (sister.getOwnerUUID() == null || caster.getUUID().equals(sister.getOwnerUUID()))) {
                allies.add(sister);
            }
        }
        return allies;
    }

    private static void emitCooperativeCovenBeams(ServerLevel level, BlockPos center, ServerPlayer caster, List<LivingEntity> chanters) {
        if (chanters.isEmpty()) return;
        double cx = center.getX() + 0.5;
        double cy = center.getY() + 1.0;
        double cz = center.getZ() + 0.5;
        for (LivingEntity ally : chanters) {
            for (int step = 1; step <= 10; step++) {
                double t = step / 10.0;
                double px = ally.getX() + (cx - ally.getX()) * t;
                double py = (ally.getY() + 1.1) + (cy - (ally.getY() + 1.1)) * t;
                double pz = ally.getZ() + (cz - ally.getZ()) * t;
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, px, py, pz, 2, 0.04, 0.04, 0.04, 0.0);
                level.sendParticles(ParticleTypes.WITCH, px, py, pz, 1, 0.03, 0.03, 0.03, 0.0);
            }
        }
        level.playSound(null, center, SoundEvents.WITCH_CELEBRATE, SoundSource.PLAYERS, 0.75f, 1.15f);
        caster.sendSystemMessage(Component.translatable("message.witchery_expansion.coven_coop_chant",
                        chanters.size(), chanters.size() * 15)
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /**
     * Atmospheric, non-destructive classic Witchery folklore backfire when a major ritual (>= 1200 Altar cost)
     * fails due to insufficient Altar power or solar rejection:
     * - Snuffs lit ritual focus candles with an eerie gust, OR
     * - Drops 2 harmless croaking frogs from purple mist, OR
     * - Wraps the circle in a 4-second purple smoke gust!
     */
    private static void triggerFolkloreBackfire(ServerLevel level, BlockPos center, ServerPlayer caster,
                                                ExpansionRite rite, boolean daytimeRejection) {
        if (rite.altarPowerCost() < 1000f) return;

        level.sendParticles(ParticleTypes.LARGE_SMOKE, center.getX() + 0.5, center.getY() + 0.7, center.getZ() + 0.5,
                26, 1.4, 0.5, 1.4, 0.03);
        level.sendParticles(ParticleTypes.WITCH, center.getX() + 0.5, center.getY() + 0.8, center.getZ() + 0.5,
                20, 1.2, 0.6, 1.2, 0.05);
        level.playSound(null, center, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.9f, 0.75f);

        int roll = daytimeRejection ? 0 : level.random.nextInt(3);
        if (roll == 0) {
            int snuffed = 0;
            for (BlockPos bp : BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, 2, 5))) {
                BlockState st = level.getBlockState(bp);
                if (st.getBlock() instanceof com.brianchirinos.witcheryexpansion.block.RitualFocusCandleBlock
                        && st.getValue(com.brianchirinos.witcheryexpansion.block.RitualFocusCandleBlock.LIT)) {
                    level.setBlockAndUpdate(bp, st.setValue(com.brianchirinos.witcheryexpansion.block.RitualFocusCandleBlock.LIT, false));
                    snuffed++;
                }
            }
            if (snuffed > 0) {
                caster.displayClientMessage(Component.translatable("message.witchery_expansion.backfire_candles", snuffed)
                        .withStyle(ChatFormatting.DARK_PURPLE), true);
            }
        } else if (roll == 1) {
            for (int i = 0; i < 2; i++) {
                var frog = EntityType.FROG.create(level);
                if (frog != null) {
                    frog.moveTo(center.getX() + 0.5 + (i == 0 ? -0.8 : 0.8), center.getY() + 2.2, center.getZ() + 0.5,
                            level.random.nextFloat() * 360f, 0f);
                    level.addFreshEntity(frog);
                }
            }
            level.playSound(null, center, SoundEvents.FROG_AMBIENT, SoundSource.NEUTRAL, 1.0f, 0.9f);
            caster.displayClientMessage(Component.translatable("message.witchery_expansion.backfire_toads")
                    .withStyle(ChatFormatting.DARK_GREEN), true);
        } else {
            caster.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 70, 0, false, true));
            caster.displayClientMessage(Component.translatable("message.witchery_expansion.backfire_mist")
                    .withStyle(ChatFormatting.DARK_PURPLE), true);
        }
    }

    private static float computeEffectiveRitualCost(ServerLevel level, ServerPlayer caster, ExpansionRite rite, int coopChanters) {
        float cost = rite.altarPowerCost();
        float discount = MagicDataProvider.get(caster).map(d -> d.getAltarCostReduction()).orElse(0f);
        int garments = com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.countWornWitchGarments(caster);
        discount = Math.min(0.65f, discount + garments * 0.03f);
        cost *= (1.0f - discount);

        if (coopChanters > 0) {
            // -15% Altar cost per co-chanting witch around the circle (up to -45% for 3 sisters/players!)
            cost *= (1.0f - Math.min(0.45f, coopChanters * 0.15f));
        }

        var season = com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.getCurrentSeason(level);
        if ((season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.SPRING && rite.affinity() == Affinity.NATURE)
                || (season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.SUMMER && rite.affinity() == Affinity.FLAME)
                || (season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.AUTUMN
                    && (rite.affinity() == Affinity.SHADOW || rite.affinity() == Affinity.SPIRIT))
                || (season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.WINTER && rite.affinity() == Affinity.FROST)) {
            cost *= 0.82f;
        }
        if (com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.isFullMoonSabbat(level)) {
            cost *= 0.85f;
        }
        return Math.max(50f, cost);
    }

    private static float computeSeasonalXpMultiplier(ServerLevel level, ExpansionRite rite) {
        float mult = 1.0f;
        if (com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.isFullMoonSabbat(level)) {
            mult += 0.25f;
        }
        var season = com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.getCurrentSeason(level);
        if ((season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.SPRING && rite.affinity() == Affinity.NATURE)
                || (season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.SUMMER && rite.affinity() == Affinity.FLAME)
                || (season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.AUTUMN
                    && (rite.affinity() == Affinity.SHADOW || rite.affinity() == Affinity.SPIRIT))
                || (season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.WINTER && rite.affinity() == Affinity.FROST)) {
            mult += 0.20f;
        }
        return mult;
    }

    private static void notifySabbatResonanceIfActive(ServerLevel level, ServerPlayer caster, ExpansionRite rite) {
        boolean fullMoon = com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.isFullMoonSabbat(level);
        var season = com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.getCurrentSeason(level);
        boolean seasonMatch = (season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.SPRING && rite.affinity() == Affinity.NATURE)
                || (season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.SUMMER && rite.affinity() == Affinity.FLAME)
                || (season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.AUTUMN
                    && (rite.affinity() == Affinity.SHADOW || rite.affinity() == Affinity.SPIRIT))
                || (season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.WINTER && rite.affinity() == Affinity.FROST);
        if (fullMoon || seasonMatch) {
            String tag = fullMoon && seasonMatch
                    ? ("Sabbat de Luna Llena + " + season.sabbatLabel)
                    : (fullMoon ? "Sabbat de Luna Llena" : season.sabbatLabel);
            caster.displayClientMessage(Component.translatable("message.witchery_expansion.sabbat_resonance", tag)
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
    }

    private static boolean checkCircleAndPower(ServerLevel level, BlockPos center, ServerPlayer caster,
                                               ExpansionRite rite, boolean isGoldenHeart) {
        boolean nativeOk = WitcheryCompat.matchesNativeRitualCircle(level, center, rite.nativeCircle(), rite.nativeGlyphId());
        boolean candleOk = !isGoldenHeart && rite.pattern().matches(level, center);
        if (!nativeOk && !candleOk) {
            int missing = projectCircleGuide(level, center, rite.nativeCircle(), rite.nativeGlyphId());
            caster.sendSystemMessage(Component.literal("⚠ Círculo incompleto para " + rite.displayName()
                    + " (faltan " + missing + " glifos marcados con polvo luminoso). Requiere " + rite.describeCircleRequirement() + ".").withStyle(ChatFormatting.YELLOW));
            return false;
        }
        List<LivingEntity> chanters = findCooperativeCovenChanters(level, center, caster);
        float effectiveCost = computeEffectiveRitualCost(level, caster, rite, chanters.size());
        if (!WitcheryCompat.consumeAltarPower(level, center, effectiveCost)) {
            triggerFolkloreBackfire(level, center, caster, rite, false);
            float avail = WitcheryCompat.getAvailableAltarPower(level, center);
            String diag = avail < 0f
                    ? "Sin Altar en rango ≤16"
                    : ("Disponible: " + Math.round(avail) + " / Requerido: " + Math.round(effectiveCost));
            caster.sendSystemMessage(Component.literal("⚡ Poder de Altar insuficiente para " + rite.displayName()
                    + " (" + diag + ").").withStyle(ChatFormatting.RED));
            return false;
        }
        emitCooperativeCovenBeams(level, center, caster, chanters);
        notifySabbatResonanceIfActive(level, caster, rite);
        return true;
    }

    private static ExpansionRite findRite(String id) {
        return RITES.stream().filter(r -> r.id().equals(id)).findFirst().orElse(null);
    }

    private static void finishRite(ServerLevel level, BlockPos center, ServerPlayer caster, ExpansionRite rite) {
        level.playSound(null, center, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, 0.95f);
        level.sendParticles(ParticleTypes.WITCH, center.getX() + 0.5, center.getY() + 0.8, center.getZ() + 0.5, 28, 1.1, 0.7, 1.1, 0.06);
        MagicDataProvider.get(caster).ifPresent(data -> {
            data.addXp(rite.xpReward(), rite.branch());
            data.shiftAffinity(rite.affinity(), 3.0f);
            data.recordMagicActivity(level.getGameTime());
            ModNetwork.syncToClient(caster);
        });
    }

    private static boolean tryPerformFlexibleRitual(ServerLevel level, BlockPos center, ServerPlayer caster,
                                                    List<ItemEntity> dropped, boolean isGoldenHeart) {
        return executeFlexibleRitualsInternal(level, center, caster, dropped, isGoldenHeart);
    }

    private static boolean executeFlexibleRitualsInternal(ServerLevel level, BlockPos center, ServerPlayer caster,
                                                         List<ItemEntity> dropped, boolean isGoldenHeart) {
        // 1. Dowsing Compass (Brújula de Zahorí)
        ItemEntity compass = findDropped(dropped, s -> s.is(Items.COMPASS));
        if (compass != null) {
            record Spec(Item item, String label, ResourceKey<Biome> biome, TagKey<Structure> structure) {}
            List<Spec> specs = List.of(
                    new Spec(Items.MOSS_BLOCK, "Cueva Frondosa", Biomes.LUSH_CAVES, null),
                    new Spec(Items.CHERRY_SAPLING, "Arboleda de Cerezos", Biomes.CHERRY_GROVE, null),
                    new Spec(Items.DARK_OAK_SAPLING, "Bosque Oscuro", Biomes.DARK_FOREST, null),
                    new Spec(Items.LILY_PAD, "Pantano", Biomes.SWAMP, null),
                    new Spec(Items.MYCELIUM, "Isla de Champiñones", Biomes.MUSHROOM_FIELDS, null),
                    new Spec(Items.SNOWBALL, "Llanuras Nevadas", Biomes.SNOWY_PLAINS, null),
                    new Spec(Items.DEEPSLATE, "Oscuridad Profunda", Biomes.DEEP_DARK, null),
                    new Spec(Items.SAND, "Desierto", Biomes.DESERT, null),
                    new Spec(Items.PRISMARINE_SHARD, "Monumento Oceánico", null, StructureTags.ON_OCEAN_EXPLORER_MAPS),
                    new Spec(Items.EMERALD, "Aldea", null, StructureTags.VILLAGE),
                    new Spec(Items.ENDER_PEARL, "Fortaleza del End", null, StructureTags.EYE_OF_ENDER_LOCATED)
            );
            for (Spec spec : specs) {
                ItemEntity cat = findDropped(dropped, s -> s.is(spec.item()));
                if (cat == null) continue;
                ExpansionRite rite = findRite("dowsing_compass");
                if (rite == null || !checkCircleAndPower(level, center, caster, rite, isGoldenHeart)) return true;
                BlockPos found = null;
                if (spec.structure() != null) {
                    found = level.findNearestMapStructure(spec.structure(), center, 64, false);
                } else if (spec.biome() != null) {
                    var res = level.findClosestBiome3d(h -> h.is(spec.biome()), center, 1600, 32, 64);
                    if (res != null) found = res.getFirst();
                }
                if (found == null) {
                    caster.sendSystemMessage(Component.translatable("message.witchery_expansion.dowsing.not_found", spec.label())
                            .withStyle(ChatFormatting.YELLOW));
                    return true;
                }
                consumeOne(compass);
                consumeOne(cat);
                ItemStack dowsing = com.brianchirinos.witcheryexpansion.item.DowsingCompassItem.createAttuned(
                        spec.label(), level.dimension().location().toString(), found, 3);
                level.addFreshEntity(new ItemEntity(level, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5, dowsing));
                caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.dowsing_done", spec.label())
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                finishRite(level, center, caster, rite);
                return true;
            }
        }

        // 2. Cold Breeze / Thaw
        ItemEntity feather = findDropped(dropped, s -> s.is(Items.FEATHER));
        if (feather != null) {
            ItemEntity cold = findDropped(dropped, s -> s.is(Items.SNOWBALL) || s.is(Items.BLUE_ICE));
            ItemEntity warm = findDropped(dropped, s -> s.is(Items.TORCH) || s.is(Items.BLAZE_POWDER));
            if (cold != null || warm != null) {
                ExpansionRite rite = findRite("cold_breeze");
                if (rite == null || !checkCircleAndPower(level, center, caster, rite, isGoldenHeart)) return true;
                boolean freeze = cold != null;
                int r = 7;
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (dx * dx + dz * dz > r * r) continue;
                        for (int dy = -2; dy <= 3; dy++) {
                            BlockPos bp = center.offset(dx, dy, dz);
                            BlockState st = level.getBlockState(bp);
                            if (freeze) {
                                if (st.is(Blocks.WATER)) level.setBlockAndUpdate(bp, Blocks.ICE.defaultBlockState());
                                else if (st.isAir() && level.getBlockState(bp.below()).isSolid() && level.random.nextInt(2) == 0) {
                                    level.setBlockAndUpdate(bp, Blocks.SNOW.defaultBlockState());
                                }
                            } else {
                                if (st.is(Blocks.SNOW)) level.removeBlock(bp, false);
                                else if (st.is(Blocks.ICE)) level.setBlockAndUpdate(bp, Blocks.WATER.defaultBlockState());
                            }
                        }
                    }
                }
                consumeOne(feather);
                consumeOne(freeze ? cold : warm);
                caster.sendSystemMessage(Component.translatable(freeze
                                ? "message.witchery_expansion.rite.cold_freeze"
                                : "message.witchery_expansion.rite.cold_thaw")
                        .withStyle(freeze ? ChatFormatting.AQUA : ChatFormatting.GOLD));
                finishRite(level, center, caster, rite);
                return true;
            }
        }

        // 3. Druid Soil
        ItemEntity dirt = findDropped(dropped, s -> s.is(Items.DIRT));
        if (dirt != null) {
            ItemEntity moss = findDropped(dropped, s -> s.is(Items.MOSS_BLOCK));
            ItemEntity podz = findDropped(dropped, s -> s.is(Items.SPRUCE_SAPLING) || s.is(Items.PODZOL));
            ItemEntity myc = findDropped(dropped, s -> s.is(Items.RED_MUSHROOM) || s.is(Items.BROWN_MUSHROOM));
            ItemEntity chosen = moss != null ? moss : (podz != null ? podz : myc);
            if (chosen != null) {
                ExpansionRite rite = findRite("druid_soil");
                if (rite == null || !checkCircleAndPower(level, center, caster, rite, isGoldenHeart)) return true;
                BlockState targetSoil = moss != null ? Blocks.MOSS_BLOCK.defaultBlockState()
                        : (podz != null ? Blocks.PODZOL.defaultBlockState() : Blocks.MYCELIUM.defaultBlockState());
                for (int dx = -5; dx <= 5; dx++) {
                    for (int dz = -5; dz <= 5; dz++) {
                        if (dx * dx + dz * dz > 25) continue;
                        for (int dy = -2; dy <= 1; dy++) {
                            BlockPos bp = center.offset(dx, dy, dz);
                            BlockState st = level.getBlockState(bp);
                            if (st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.DIRT) || st.is(Blocks.COARSE_DIRT)) {
                                level.setBlockAndUpdate(bp, targetSoil);
                            }
                        }
                    }
                }
                consumeOne(dirt);
                consumeOne(chosen);
                caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.druid_soil")
                        .withStyle(ChatFormatting.GREEN));
                finishRite(level, center, caster, rite);
                return true;
            }
        }

        // 4. Relic Purification (strip curses OR extract 1 enchantment onto a Book)
        ItemEntity ame = findDropped(dropped, s -> s.is(Items.AMETHYST_SHARD));
        ItemEntity tear = findDropped(dropped, s -> s.is(Items.GHAST_TEAR));
        ItemEntity enchanted = findDropped(dropped, s -> s.isEnchanted() && !s.is(Items.ENCHANTED_BOOK));
        if (ame != null && tear != null && enchanted != null) {
            ExpansionRite rite = findRite("relic_purify");
            if (rite == null || !checkCircleAndPower(level, center, caster, rite, isGoldenHeart)) return true;
            ItemStack gear = enchanted.getItem();
            Map<Enchantment, Integer> ench = new LinkedHashMap<>(EnchantmentHelper.getEnchantments(gear));
            ItemEntity book = findDropped(dropped, s -> s.is(Items.BOOK));
            boolean didSomething = false;
            if (book != null && !ench.isEmpty()) {
                var first = ench.entrySet().stream().filter(e -> !e.getKey().isCurse()).findFirst();
                if (first.isPresent()) {
                    Enchantment e = first.get().getKey();
                    int lvl = first.get().getValue();
                    ench.remove(e);
                    EnchantmentHelper.setEnchantments(ench, gear);
                    ItemStack outBook = new ItemStack(Items.ENCHANTED_BOOK);
                    EnchantmentHelper.setEnchantments(Map.of(e, lvl), outBook);
                    level.addFreshEntity(new ItemEntity(level, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5, outBook));
                    consumeOne(book);
                    caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.relic_extracted")
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
                    didSomething = true;
                }
            }
            if (!didSomething) {
                int removed = 0;
                var it = ench.entrySet().iterator();
                while (it.hasNext()) {
                    if (it.next().getKey().isCurse()) {
                        it.remove();
                        removed++;
                    }
                }
                if (removed > 0) {
                    EnchantmentHelper.setEnchantments(ench, gear);
                    caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.relic_cleansed", removed)
                            .withStyle(ChatFormatting.GOLD));
                    didSomething = true;
                }
            }
            if (didSomething) {
                consumeOne(ame);
                consumeOne(tear);
                finishRite(level, center, caster, rite);
            } else {
                caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.relic_nothing")
                        .withStyle(ChatFormatting.YELLOW));
            }
            return true;
        }

        // 5. Workshop Mend (repair 50% of a dropped damaged item using FLINT + base material)
        ItemEntity flint = findDropped(dropped, s -> s.is(Items.FLINT));
        ItemEntity damaged = findDropped(dropped, s -> s.isDamageableItem() && s.isDamaged());
        if (flint != null && damaged != null) {
            ItemStack gear = damaged.getItem();
            ItemEntity mat = findDropped(dropped, s -> s != damaged.getItem() && s != flint.getItem() && gear.getItem().isValidRepairItem(gear, s));
            if (mat != null) {
                ExpansionRite rite = findRite("workshop_mend");
                if (rite == null || !checkCircleAndPower(level, center, caster, rite, isGoldenHeart)) return true;
                int restore = Math.max(1, gear.getMaxDamage() / 2);
                gear.setDamageValue(Math.max(0, gear.getDamageValue() - restore));
                consumeOne(flint);
                consumeOne(mat);
                caster.sendSystemMessage(Component.translatable("message.witchery_expansion.rite.workshop_mend", gear.getHoverName().getString())
                        .withStyle(ChatFormatting.GREEN));
                finishRite(level, center, caster, rite);
                return true;
            }
        }
        return false;
    }

    private static ItemEntity findDropped(List<ItemEntity> dropped, java.util.function.Predicate<ItemStack> pred) {
        for (ItemEntity e : dropped) {
            if (!e.getItem().isEmpty() && pred.test(e.getItem())) return e;
        }
        return null;
    }

    private static void consumeOne(ItemEntity e) {
        ItemStack st = e.getItem();
        st.shrink(1);
        if (st.isEmpty()) e.discard();
    }

    private static int performVerdantRegrowth(ServerLevel level, BlockPos center, int radius) {
        int restored = 0;
        Holder<Biome> biome = level.getBiome(center);
        boolean cold = biome.value().coldEnoughToSnow(center);
        Block sapling = cold ? Blocks.SPRUCE_SAPLING : Blocks.OAK_SAPLING;
        Block[] flowers = cold ? new Block[]{Blocks.FERN, Blocks.CORNFLOWER} : new Block[]{Blocks.DANDELION, Blocks.POPPY, Blocks.FERN, Blocks.AZURE_BLUET};
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                for (int dy = -2; dy <= 2; dy++) {
                    BlockPos bp = center.offset(dx, dy, dz);
                    BlockState st = level.getBlockState(bp);
                    if (st.is(Blocks.COARSE_DIRT) || (st.is(Blocks.DIRT) && level.isEmptyBlock(bp.above()))) {
                        level.setBlockAndUpdate(bp, Blocks.GRASS_BLOCK.defaultBlockState());
                        restored++;
                    }
                    if (level.getBlockState(bp).is(Blocks.GRASS_BLOCK) && level.isEmptyBlock(bp.above())) {
                        int roll = level.random.nextInt(14);
                        if (roll == 0) {
                            level.setBlockAndUpdate(bp.above(), sapling.defaultBlockState());
                            restored++;
                        } else if (roll <= 3) {
                            level.setBlockAndUpdate(bp.above(), flowers[level.random.nextInt(flowers.length)].defaultBlockState());
                            restored++;
                        } else if (roll == 4) {
                            level.setBlockAndUpdate(bp.above(), Blocks.MOSS_CARPET.defaultBlockState());
                            restored++;
                        }
                    }
                }
            }
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5, 40, 3.0, 0.8, 3.0, 0.04);
        return restored;
    }

    private static int carveEarthenSteppes(ServerLevel level, BlockPos center, Direction dir) {
        Direction side = dir.getClockWise();
        int carved = 0;
        for (int i = 1; i <= 18; i++) {
            BlockPos stepBase = center.relative(dir, i + 2).below(i);
            if (stepBase.getY() <= level.getMinBuildHeight() + 3) break;
            boolean hazard = false;
            for (int w = 0; w <= 1; w++) {
                BlockPos floor = stepBase.relative(side, w);
                if (level.getBlockEntity(floor) != null) { hazard = true; break; }
                for (int h = 1; h <= 3; h++) {
                    BlockPos air = floor.above(h);
                    BlockState st = level.getBlockState(air);
                    if (st.is(Blocks.LAVA) || st.is(Blocks.WATER) || st.is(Blocks.BEDROCK) || level.getBlockEntity(air) != null) {
                        hazard = true;
                        break;
                    }
                }
                if (hazard) break;
            }
            if (hazard) break;
            for (int w = 0; w <= 1; w++) {
                BlockPos floor = stepBase.relative(side, w);
                level.setBlockAndUpdate(floor, (i % 3 == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE).defaultBlockState());
                for (int h = 1; h <= 3; h++) {
                    BlockPos clear = floor.above(h);
                    if (!level.isEmptyBlock(clear)) {
                        level.destroyBlock(clear, true);
                    }
                }
            }
            if (i % 4 == 0) {
                BlockPos torchPos = stepBase.above(2);
                if (level.isEmptyBlock(torchPos)) level.setBlockAndUpdate(torchPos, Blocks.TORCH.defaultBlockState());
            }
            carved++;
        }
        level.playSound(null, center, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0f, 0.85f);
        return carved;
    }

    private static int buildRootBridge(ServerLevel level, BlockPos center, Direction dir, int length) {
        Direction side = dir.getClockWise();
        int placed = 0;
        for (int i = 2; i <= length + 1; i++) {
            BlockPos mid = center.relative(dir, i).below();
            for (int w = -1; w <= 1; w++) {
                BlockPos bp = mid.relative(side, w);
                BlockState st = level.getBlockState(bp);
                if (st.isAir() || st.is(Blocks.WATER) || st.canBeReplaced()) {
                    Block block = (w == 0) ? Blocks.SPRUCE_PLANKS : (i % 2 == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.OAK_SLAB);
                    level.setBlockAndUpdate(bp, block.defaultBlockState());
                    placed++;
                }
            }
        }
        level.playSound(null, center, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0f, 0.9f);
        return placed;
    }

    private static void buildWayfarerCamp(ServerLevel level, BlockPos center) {
        BlockPos fire = center.east(2);
        if (level.isEmptyBlock(fire) || level.getBlockState(fire).canBeReplaced()) {
            level.setBlockAndUpdate(fire, Blocks.CAMPFIRE.defaultBlockState());
        }
        BlockPos[] seats = {fire.north(2), fire.south(2)};
        for (BlockPos s : seats) {
            if (level.isEmptyBlock(s) || level.getBlockState(s).canBeReplaced()) {
                level.setBlockAndUpdate(s, Blocks.OAK_LOG.defaultBlockState());
            }
        }
        BlockPos post = fire.east(2);
        if (level.isEmptyBlock(post) && level.isEmptyBlock(post.above())) {
            level.setBlockAndUpdate(post, Blocks.OAK_FENCE.defaultBlockState());
            level.setBlockAndUpdate(post.above(), Blocks.LANTERN.defaultBlockState());
        }
        level.playSound(null, fire, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    private static int performGatheredHarvest(ServerLevel level, BlockPos center, int radius) {
        int harvested = 0;
        Container store = com.brianchirinos.witcheryexpansion.event.EcologyAndSanctuaryEvents.findStorageContainer(level, center, null);
        for (BlockPos bp : BlockPos.betweenClosed(center.offset(-radius, -2, -radius), center.offset(radius, 2, radius))) {
            BlockState st = level.getBlockState(bp);
            if (!com.brianchirinos.witcheryexpansion.event.EcologyAndSanctuaryEvents.isRipeCrop(st)) continue;
            List<ItemStack> drops = Block.getDrops(st, level, bp, null, null, ItemStack.EMPTY);
            BlockState replant = com.brianchirinos.witcheryexpansion.event.EcologyAndSanctuaryEvents.replantStateFor(st);
            if (replant != null) level.setBlockAndUpdate(bp, replant);
            else level.removeBlock(bp, false);
            for (ItemStack drop : drops) {
                if (drop.isEmpty()) continue;
                ItemStack rem = store != null
                        ? com.brianchirinos.witcheryexpansion.event.EcologyAndSanctuaryEvents.insertIntoContainer(store, drop.copy())
                        : drop.copy();
                if (!rem.isEmpty()) {
                    level.addFreshEntity(new ItemEntity(level, center.getX() + 0.5, center.getY() + 0.9, center.getZ() + 0.5, rem));
                }
            }
            harvested++;
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5, 32, 3.0, 0.5, 3.0, 0.04);
        return harvested;
    }
}
