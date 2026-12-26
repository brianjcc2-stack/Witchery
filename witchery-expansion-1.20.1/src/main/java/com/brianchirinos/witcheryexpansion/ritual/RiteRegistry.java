package com.brianchirinos.witcheryexpansion.ritual;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.coven.SevenWonder;
import com.brianchirinos.witcheryexpansion.coven.SupremeWitchSavedData;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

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
                    return true;
                }));

        // 11. Rite Awaken Vampirism (Gothic Vampire Folklore)
        RITES.add(new ExpansionRite("awaken_vampirism", "Despertar de la Sangre Inmortal",
                MagicBranch.BLOOD, Affinity.SHADOW, "ritual_awaken_vampirism", GRAND_CIRCLE,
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
                List.of(Items.GOLDEN_APPLE, Items.AMETHYST_SHARD, Items.MILK_BUCKET), false, 95f,
                (level, pos, caster) -> MagicDataProvider.get(caster).map(data -> {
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
    }

    public static List<ExpansionRite> all() {
        ensureInitialized();
        return Collections.unmodifiableList(RITES);
    }

    /**
     * Attempts to match and execute a physical ritual centered at `center`.
     */
    public static boolean tryPerformRitual(ServerLevel level, BlockPos center, ServerPlayer caster) {
        ensureInitialized();
        if (caster.hasEffect(ModEffects.SILENCE.get())) {
            caster.displayClientMessage(Component.literal("Tu magia está silenciada.")
                    .withStyle(ChatFormatting.DARK_RED), true);
            return false;
        }

        List<ItemEntity> dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(3.5));
        if (dropped.isEmpty()) return false;

        boolean isNight = (level.getDayTime() % 24000L) >= 13000L && (level.getDayTime() % 24000L) <= 23000L;

        for (ExpansionRite rite : RITES) {
            if (!hasAllReagents(dropped, rite.sacrificeItems())) continue;

            if (rite.requiresNight() && !isNight) {
                caster.sendSystemMessage(Component.literal("El " + rite.displayName() + " solo puede realizarse bajo la noche.")
                        .withStyle(ChatFormatting.RED));
                return false;
            }
            if (!rite.pattern().matches(level, center)) {
                caster.sendSystemMessage(Component.literal("El círculo ritual para " + rite.displayName()
                                + " está incompleto (coloca velas/calaveras en geometría sagrada).")
                        .withStyle(ChatFormatting.YELLOW));
                return false;
            }

            boolean allowed = MagicDataProvider.get(caster).map(data -> {
                if (rite.requiredCodexId() != null && !data.hasCodexEntry(rite.requiredCodexId())) {
                    caster.sendSystemMessage(Component.literal("Aún no dominas el conocimiento del Códice requerido para "
                                    + rite.displayName() + ".")
                            .withStyle(ChatFormatting.RED));
                    return false;
                }
                return true;
            }).orElse(false);

            if (!allowed) return false;

            if (rite.action().execute(level, center, caster)) {
                consumeReagents(dropped, rite.sacrificeItems());
                level.playSound(null, center, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, 0.9f);
                level.sendParticles(ParticleTypes.WITCH, center.getX() + 0.5, center.getY() + 0.8, center.getZ() + 0.5,
                        32, 1.2, 0.8, 1.2, 0.08);

                MagicDataProvider.get(caster).ifPresent(data -> {
                    data.addXp(rite.xpReward(), rite.branch());
                    data.shiftAffinity(rite.affinity(), 3.0f);
                    data.recordMagicActivity(level.getGameTime());
                    ModNetwork.syncToClient(caster);
                });
                SupremeWitchSavedData.evaluateSupremeThrone(caster.server);
                return true;
            }
            return false;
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
}
