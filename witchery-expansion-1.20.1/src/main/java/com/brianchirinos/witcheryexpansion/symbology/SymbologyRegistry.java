package com.brianchirinos.witcheryexpansion.symbology;

import com.brianchirinos.witcheryexpansion.capability.IPlayerMagicData;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.coven.SevenWonder;
import com.brianchirinos.witcheryexpansion.coven.SupremeWitchSavedData;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.entity.RivalWitchEntity;
import com.brianchirinos.witcheryexpansion.item.MysticBranchItem;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Central Symbology catalog (27 stroke spells across 4 schools) + Spell Weaving Combos + Priori Incantatem beam clashes.
 */
public final class SymbologyRegistry {
    private static final Map<String, SymbologySpell> BY_ID = new LinkedHashMap<>();
    private static final Map<String, SymbologySpell> BY_STROKES = new LinkedHashMap<>();

    static {
        // --- SCHOOL 1: CHARMS & UTILITY (9 Spells) ---
        reg("lumos", "Lumos", "U", SymbologySpell.School.CHARMS, 4f, 10, "",
                "Ilumina la oscuridad; en Grado III revela criaturas invisibles.");
        reg("nox", "Nox", "D", SymbologySpell.School.CHARMS, 4f, 10, "",
                "Apaga llamas sobre ti y disipa el brillo para fundirte con la noche.");
        reg("accio", "Accio", "LR", SymbologySpell.School.CHARMS, 8f, 16, "",
                "Atrae objetos lejanos; en Grado III también arrastra al objetivo.");
        reg("aguamenti", "Aguamenti", "DR", SymbologySpell.School.CHARMS, 10f, 18, "",
                "Torrente de agua que empapa enemigos (prepara combos con Glacius o Fulmen).");
        reg("incendio", "Incendio", "UR", SymbologySpell.School.CHARMS, 12f, 20, "",
                "Llama bruja (prepara combo de Torbellino Ígneo con Ventus).");
        reg("glacius", "Glacius", "DL", SymbologySpell.School.CHARMS, 12f, 22, "",
                "Rayo helado; sobre objetivo Empapado detona una Prisión de Escarcha.");
        reg("alohomora", "Alohomora", "RUD", SymbologySpell.School.CHARMS, 10f, 20, "",
                "Abre puertas y trampillas a distancia si no están bajo sello Fidelio.");
        reg("reparo", "Reparo", "LUR", SymbologySpell.School.CHARMS, 18f, 40, "",
                "Restaura la durabilidad del objeto secundario y de tus prendas brujas.");
        reg("aparecium", "Aparecium", "UDU", SymbologySpell.School.CHARMS, 12f, 30, "",
                "Diagnostica maldiciones activas y revela entidades ocultas en 24 bloques.");

        // --- SCHOOL 2: DUELING & CONTROL (10 Spells) ---
        reg("flipendo", "Flipendo", "RR", SymbologySpell.School.DUELING, 10f, 16, "",
                "Impacto concusivo; sobre objetivo en Leviosa desata Catapulta Telequinética.");
        reg("protego", "Protego", "LU", SymbologySpell.School.DUELING, 14f, 35, "",
                "Escudo deflector activo; en Grado III rebota ataques al agresor.");
        reg("expelliarmus", "Expelliarmus", "RLU", SymbologySpell.School.DUELING, 16f, 35, "",
                "Desarma al oponente o quiebra la guardia de brujas rivales.");
        reg("leviosa", "Wingardium Leviosa", "UUR", SymbologySpell.School.DUELING, 14f, 25, "",
                "Suspende criaturas en el aire (combínalo con Flipendo).");
        reg("impedimenta", "Impedimenta", "LL", SymbologySpell.School.DUELING, 11f, 20, "",
                "Entorpece violentamente el avance enemigo.");
        reg("silencio", "Silencio", "LDR", SymbologySpell.School.DUELING, 15f, 35, "",
                "Sella la voz e impide conjuros de brujas rivales y evocadores.");
        reg("petrificus", "Petrificus Totalus", "DUD", SymbologySpell.School.DUELING, 20f, 55, "",
                "Inmovilización pétrea temporal sobre un adversario.");
        reg("finite", "Finite Incantatem", "DD", SymbologySpell.School.DUELING, 15f, 30, "",
                "Purga maleficios propios o disipa escudos/mejoras de un enemigo.");
        reg("fulmen", "Fulmen", "UDR", SymbologySpell.School.DUELING, 22f, 45, "",
                "Descarga eléctrica; sobre objetivo Empapado electrocuta en cadena.");
        reg("ventus", "Ventus", "ULR", SymbologySpell.School.DUELING, 14f, 24, "",
                "Ráfaga ciclónica; sobre enemigo en llamas desata Tormenta de Fuego.");

        // --- SCHOOL 3: TRANSFIGURATION & NATURE (3 Spells) ---
        reg("orchideous", "Spina Orchideous", "ULD", SymbologySpell.School.TRANSFIGURATION, 15f, 28, "",
                "Hace brotar zarzas espinosas que enraízan y laceran.");
        reg("avis", "Avis", "URU", SymbologySpell.School.TRANSFIGURATION, 13f, 26, "",
                "Bandada de cuervos astrales que ciegan y acosan al blanco.");
        reg("polymorphia", "Polymorphia", "RDLU", SymbologySpell.School.TRANSFIGURATION, 24f, 65, "",
                "Hechizo de Circe: polimorfiza enemigos o te concede agilidad alada.");

        // --- SCHOOL 4: FORBIDDEN & DARK ARTS (5 Spells) ---
        reg("sectumsempra", "Sectumsempra", "RDRD", SymbologySpell.School.DARK_ARTS, 26f, 50, "curse_amnesia",
                "Tajos invisibles que provocan fragilidad y hemorragia arcana.");
        reg("morsmordre", "Morsmordre", "DRUL", SymbologySpell.School.DARK_ARTS, 30f, 100, "curse_dark_mark",
                "Alza la Marca Tenebrosa sembrando pavor en 24 bloques.");
        reg("crucio", "Crucio", "DLRD", SymbologySpell.School.DARK_ARTS, 32f, 80, "curse_dark_mark",
                "Maldición Imperdonable de agonía que encadena y tortura.");
        reg("imperio", "Imperio", "URDL", SymbologySpell.School.DARK_ARTS, 34f, 90, "blood_voodoo",
                "Maldición Imperdonable que subyuga la mente del objetivo a tu servicio.");
        reg("avada_kedavra", "Avada Kedavra", "DRDLD", SymbologySpell.School.DARK_ARTS, 65f, 200, "curse_dementor",
                "Maldición Asesina de rayo esmeralda. Puede desatar Priori Incantatem.");
    }

    private SymbologyRegistry() {
    }

    private static void reg(String id, String name, String strokes, SymbologySpell.School school,
                            float cost, int cd, String reqSkill, String summary) {
        SymbologySpell sp = new SymbologySpell(id, name, strokes, school, cost, cd, reqSkill, summary);
        BY_ID.put(id, sp);
        BY_STROKES.put(strokes, sp);
    }

    public static Collection<SymbologySpell> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    @Nullable
    public static SymbologySpell byId(String id) {
        return BY_ID.get(id);
    }

    @Nullable
    public static SymbologySpell matchStrokes(String strokes) {
        if (strokes == null || strokes.isEmpty()) return null;
        SymbologySpell exact = BY_STROKES.get(strokes);
        if (exact != null) return exact;
        // Soft tolerance: if player over-stroked slightly (6+ strokes), match trailing valid pattern
        if (strokes.length() > 5) {
            return BY_STROKES.get(strokes.substring(strokes.length() - 5));
        }
        return null;
    }

    public static void executeSpell(ServerPlayer caster, ItemStack wand, String strokes) {
        SymbologySpell spell = matchStrokes(strokes);
        if (spell == null) {
            caster.displayClientMessage(Component.literal("✧ El trazo [" + strokes + "] se disipa sin formar runa conocida.")
                    .withStyle(ChatFormatting.GRAY), true);
            caster.serverLevel().playSound(null, caster.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.4f, 1.6f);
            return;
        }

        MagicDataProvider.get(caster).ifPresent(data -> {
            // Balance Rule: Animagi cannot wield a wand while physically in animal paws/wings!
            if (data.getActiveMorph().isAnimagus()) {
                caster.displayClientMessage(Component.literal("🐾 En forma animal no puedes trazar runas con la Rama Mística. Pulsa 'V' para volver a forma humana.")
                        .withStyle(ChatFormatting.YELLOW), true);
                return;
            }

            if (!spell.requiredSkillId().isEmpty() && !data.hasSkill(spell.requiredSkillId()) && !caster.isCreative()) {
                caster.displayClientMessage(Component.literal("🔒 Requiere dominar el nodo '" + spell.requiredSkillId() + "' en el Grimorio.")
                        .withStyle(ChatFormatting.RED), true);
                return;
            }

            MysticBranchItem.WandWood wood = MysticBranchItem.WandWood.values()[MysticBranchItem.getWood(wand).ordinal()];
            MysticBranchItem.WandCore core = MysticBranchItem.getCore(wand);
            int grade = data.getSpellMasteryGrade(spell.id());

            // Cost modifiers: Grade II/III (-15%/-25%), Sorcery nodes (-10% to -25%), Owl Feather core (-20%), Toad familiar (25% free cast!)
            float cost = spell.energyCost();
            if (grade == 2) cost *= 0.85f;
            else if (grade >= 3) cost *= 0.75f;
            if (data.hasSkill("sorcery_grandmaster")) cost *= 0.75f;
            else if (data.hasSkill("sorcery_initiate")) cost *= 0.90f;
            if (core == MysticBranchItem.WandCore.OWL_FEATHER) cost *= 0.80f;
            if ("toad".equals(data.getBoundFamiliarType()) && caster.getRandom().nextFloat() < 0.25f) {
                cost = 0f;
            }

            if (!caster.isCreative() && cost > 0f && !data.consumeInfusionEnergy(cost)) {
                caster.displayClientMessage(Component.literal("⚡ Energía espiritual insuficiente ("
                                + Math.round(data.getInfusionEnergy()) + "/" + Math.round(cost) + "). Usa Sahumerio Lunar o descansa junto al Altar.")
                        .withStyle(ChatFormatting.RED), true);
                return;
            }

            // Cooldown modifiers: Alder wood (-25%), Sorcery Duelist (-15%), Owl familiar (-20%)
            int cd = spell.cooldownTicks();
            if (wood == MysticBranchItem.WandWood.ALDER) cd = Math.round(cd * 0.75f);
            if (data.hasSkill("sorcery_duelist")) cd = Math.round(cd * 0.85f);
            if ("owl".equals(data.getBoundFamiliarType())) cd = Math.round(cd * 0.80f);
            caster.getCooldowns().addCooldown(wand.getItem(), Math.max(4, cd));

            float powerMult = 1.0f + (grade - 1) * 0.20f + data.getBranchRank(MagicBranch.SORCERY) * 0.03f;
            if (data.hasSkill("sorcery_weaver")) powerMult += 0.15f;
            if (data.getPrimarySpecialty() == MagicBranch.SORCERY) powerMult += 0.18f;
            if (wood == MysticBranchItem.WandWood.ROWAN && spell.school() == SymbologySpell.School.DUELING) powerMult += 0.25f;
            if (wood == MysticBranchItem.WandWood.HAWTHORN && spell.school() == SymbologySpell.School.DARK_ARTS) powerMult += 0.25f;
            if (core == MysticBranchItem.WandCore.DEMON_HEARTSTRING) powerMult += 0.20f;
            if (core == MysticBranchItem.WandCore.ENT_SPLINTER && spell.school() == SymbologySpell.School.TRANSFIGURATION) {
                caster.heal(2.0f);
                powerMult += 0.20f;
            }

            int durationBonus = (core == MysticBranchItem.WandCore.BANSHEE_HAIR) ? 80 : 0;

            performSpellEffect(caster, caster.serverLevel(), data, spell, grade, powerMult, durationBonus);

            // Advance Spell Mastery & Sorcery Vocation XP
            boolean gradeUp = data.incrementSpellCast(spell.id());
            data.addXp(5.5f + grade * 1.8f, MagicBranch.SORCERY);
            if (spell.school() == SymbologySpell.School.DARK_ARTS) {
                data.addXp(3.0f, MagicBranch.CURSES);
                data.shiftAffinity(Affinity.SHADOW, 0.5f);
                if (data.getMajorPath() == com.brianchirinos.witcheryexpansion.path.MajorPath.DARK_WITCH) {
                    data.addPathXp(8f);
                }
            }
            if (gradeUp) {
                int newGrade = data.getSpellMasteryGrade(spell.id());
                caster.sendSystemMessage(Component.literal("★ ¡Has ascendido '" + spell.displayName()
                                + "' al Grado " + toRoman(newGrade) + " de Simbología!")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                if (newGrade >= 3) {
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.TELEKINESIS);
                }
            }
            ModNetwork.syncToClient(caster);
        });
    }

    private static void performSpellEffect(ServerPlayer caster, ServerLevel sl, IPlayerMagicData data,
                                           SymbologySpell spell, int grade, float powerMult, int durBonus) {
        double range = 24.0 + (grade * 4.0);
        LivingEntity target = raycastLiving(caster, range);
        BlockHitResult blockHit = raycastBlock(caster, range);

        // Beam particles towards target or look point
        Vec3 start = caster.getEyePosition().add(caster.getLookAngle().scale(0.6));
        Vec3 end = target != null ? target.getEyePosition() : blockHit.getLocation();
        spawnSpellBeam(sl, start, end, spell.school());

        String roman = toRoman(grade);
        caster.displayClientMessage(Component.literal("✦ " + spell.displayName() + " [" + roman + "]")
                .withStyle(spell.school().format), true);

        switch (spell.id()) {
            case "lumos" -> {
                caster.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 3600 + durBonus, 0));
                if (grade >= 3) {
                    caster.addEffect(new MobEffectInstance(ModEffects.SPECTRAL_SIGHT.get(), 1200, 0));
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(20.0), e -> e != caster)) {
                        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
                    }
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.5f);
            }
            case "nox" -> {
                caster.removeEffect(MobEffects.NIGHT_VISION);
                caster.removeEffect(MobEffects.GLOWING);
                caster.clearFire();
                caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100 + grade * 60, 0));
                sl.playSound(null, caster.blockPosition(), SoundEvents.CANDLE_EXTINGUISH, SoundSource.PLAYERS, 1.0f, 0.8f);
            }
            case "accio" -> {
                double r = 14.0 + grade * 6.0;
                for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class, new AABB(caster.blockPosition()).inflate(r))) {
                    Vec3 pull = caster.position().add(0, 0.6, 0).subtract(item.position()).normalize().scale(0.85);
                    item.setDeltaMovement(pull);
                    item.setNoPickUpDelay();
                }
                if (grade >= 3 && target != null) {
                    Vec3 pull = caster.position().subtract(target.position()).normalize().scale(1.25);
                    target.setDeltaMovement(pull.x, 0.35, pull.z);
                    target.hurtMarked = true;
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6f, 1.5f);
            }
            case "aguamenti" -> {
                caster.clearFire();
                if (target != null) {
                    target.clearFire();
                    target.getPersistentData().putLong("WITCWetUntil", sl.getGameTime() + 200L);
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 3.0f * powerMult);
                    sl.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY() + 1.0, target.getZ(), 28, 0.4, 0.5, 0.4, 0.1);
                } else if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos placePos = blockHit.getBlockPos().relative(blockHit.getDirection());
                    if (sl.getBlockState(placePos).is(Blocks.FIRE)) {
                        sl.removeBlock(placePos, false);
                    } else if (grade >= 2 && sl.getBlockState(placePos).isAir() && !sl.dimensionType().ultraWarm()) {
                        sl.setBlockAndUpdate(placePos, Blocks.WATER.defaultBlockState());
                    }
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.9f, 1.2f);
            }
            case "incendio" -> {
                if (target != null) {
                    target.setSecondsOnFire(4 + grade * 3);
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 5.5f * powerMult);
                    sl.sendParticles(grade >= 3 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                            target.getX(), target.getY() + 1.0, target.getZ(), 25, 0.4, 0.6, 0.4, 0.05);
                } else if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos firePos = blockHit.getBlockPos().relative(blockHit.getDirection());
                    if (sl.getBlockState(firePos).isAir()) {
                        sl.setBlockAndUpdate(firePos, Blocks.FIRE.defaultBlockState());
                    }
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, 1.1f);
            }
            case "glacius" -> {
                if (target != null) {
                    boolean wetCombo = target.getPersistentData().getLong("WITCWetUntil") > sl.getGameTime();
                    if (wetCombo) {
                        // SPELL WEAVING COMBO: Aguamenti + Glacius -> Absolute Frost Prison AoE!
                        target.getPersistentData().remove("WITCWetUntil");
                        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(target.blockPosition()).inflate(4.0), e -> e != caster)) {
                            e.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), 120 + durBonus, 1));
                            e.addEffect(new MobEffectInstance(ModEffects.BRITTLE.get(), 160, 1));
                            e.setTicksFrozen(300);
                            e.hurt(sl.damageSources().freeze(), 9.0f * powerMult);
                        }
                        caster.displayClientMessage(Component.literal("❄ ¡COMBO DE SIMBOLOGÍA: Prisión de Escarcha Absoluta!")
                                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
                    } else {
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120 + durBonus, 1 + grade));
                        target.setTicksFrozen(180);
                        target.hurt(sl.damageSources().freeze(), 5.0f * powerMult);
                    }
                    sl.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + 1.0, target.getZ(), 26, 0.4, 0.6, 0.4, 0.05);
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8f, 1.4f);
            }
            case "alohomora" -> {
                if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos bp = blockHit.getBlockPos();
                    BlockState st = sl.getBlockState(bp);
                    if (st.getBlock() instanceof DoorBlock door) {
                        door.setOpen(caster, sl, st, bp, !st.getValue(DoorBlock.OPEN));
                        sl.playSound(null, bp, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0f, 1.2f);
                    } else if (st.getBlock() instanceof TrapDoorBlock) {
                        sl.setBlockAndUpdate(bp, st.cycle(TrapDoorBlock.OPEN));
                        sl.playSound(null, bp, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.0f, 1.2f);
                    }
                }
            }
            case "reparo" -> {
                int mend = 12 * grade;
                repairStack(caster.getOffhandItem(), mend);
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    repairStack(caster.getItemBySlot(slot), mend / 2);
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.5f, 1.6f);
            }
            case "aparecium" -> {
                int curses = 0;
                for (MobEffectInstance eff : caster.getActiveEffects()) {
                    if (!eff.getEffect().isBeneficial()) curses++;
                }
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(24.0), e -> e != caster)) {
                    e.removeEffect(MobEffects.INVISIBILITY);
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
                }
                caster.sendSystemMessage(Component.literal("👁 [Aparecium] Maleficios activos sobre ti: " + curses + ". Sombras cercanas reveladas.")
                        .withStyle(ChatFormatting.AQUA));
            }
            case "flipendo" -> {
                if (target != null) {
                    boolean leviosaCombo = target.hasEffect(MobEffects.LEVITATION);
                    Vec3 dir = caster.getLookAngle().normalize();
                    if (leviosaCombo) {
                        // SPELL WEAVING COMBO: Leviosa + Flipendo -> Telekinetic Catapult!
                        target.removeEffect(MobEffects.LEVITATION);
                        target.setDeltaMovement(dir.x * 2.6, 0.55, dir.z * 2.6);
                        target.hurtMarked = true;
                        target.hurt(sl.damageSources().indirectMagic(caster, caster), 11.5f * powerMult);
                        caster.displayClientMessage(Component.literal("💫 ¡COMBO DE SIMBOLOGÍA: Catapulta Telequinética!")
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
                    } else {
                        target.setDeltaMovement(dir.x * (1.2 + grade * 0.35), 0.4, dir.z * (1.2 + grade * 0.35));
                        target.hurtMarked = true;
                        target.hurt(sl.damageSources().indirectMagic(caster, caster), 4.5f * powerMult);
                    }
                    if (grade >= 3) {
                        for (LivingEntity extra : sl.getEntitiesOfClass(LivingEntity.class, new AABB(target.blockPosition()).inflate(3.0), e -> e != caster && e != target)) {
                            extra.setDeltaMovement(dir.x * 1.1, 0.35, dir.z * 1.1);
                            extra.hurtMarked = true;
                        }
                    }
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0f, 1.2f);
            }
            case "protego" -> {
                int ticks = 80 + grade * 40 + durBonus;
                caster.getPersistentData().putLong("WITCProtegoUntil", sl.getGameTime() + ticks);
                caster.getPersistentData().putInt("WITCProtegoGrade", grade);
                caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, grade >= 3 ? 2 : 1));
                sl.sendParticles(ParticleTypes.END_ROD, caster.getX(), caster.getY() + 1.0, caster.getZ(), 24, 0.7, 0.8, 0.7, 0.04);
                sl.playSound(null, caster.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 1.35f);
            }
            case "expelliarmus" -> {
                if (target != null) {
                    if (target instanceof RivalWitchEntity rival && rival.isShieldActive()) {
                        triggerPrioriIncantatem(caster, rival, data, powerMult);
                    } else {
                        ItemStack held = target.getMainHandItem();
                        if (!held.isEmpty() && target instanceof Mob mob) {
                            sl.addFreshEntity(new ItemEntity(sl, mob.getX(), mob.getY() + 1.0, mob.getZ(), held.copy()));
                            mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                        } else if (target instanceof ServerPlayer enemyPlayer && !held.isEmpty()) {
                            enemyPlayer.getCooldowns().addCooldown(held.getItem(), 80);
                        }
                        target.hurt(sl.damageSources().indirectMagic(caster, caster), 5.0f * powerMult);
                    }
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0f, 1.3f);
            }
            case "leviosa" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 70 + grade * 25 + durBonus, 1));
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.TELEKINESIS);
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundSource.PLAYERS, 0.9f, 1.2f);
            }
            case "impedimenta" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100 + durBonus, 2 + grade));
                    target.setDeltaMovement(Vec3.ZERO);
                    target.hurtMarked = true;
                }
            }
            case "silencio" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), 140 + grade * 40 + durBonus, 0));
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 3.5f * powerMult);
                }
            }
            case "petrificus" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), 80 + grade * 30 + durBonus, 2));
                    target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100 + durBonus, 3));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100 + durBonus, 1));
                }
            }
            case "finite" -> {
                if (target != null && !caster.isShiftKeyDown()) {
                    // Strip positive buffs from enemy
                    List<MobEffectInstance> toStrip = target.getActiveEffects().stream()
                            .filter(e -> e.getEffect().isBeneficial()).toList();
                    for (MobEffectInstance e : toStrip) target.removeEffect(e.getEffect());
                } else {
                    // Cleanse negative effects & temporary polymorph from self
                    List<MobEffectInstance> neg = caster.getActiveEffects().stream()
                            .filter(e -> !e.getEffect().isBeneficial()).toList();
                    for (MobEffectInstance e : neg) caster.removeEffect(e.getEffect());
                    caster.removeEffect(ModEffects.POLYMORPH.get());
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.45f, 1.5f);
            }
            case "fulmen" -> {
                if (target != null) {
                    boolean wetCombo = target.getPersistentData().getLong("WITCWetUntil") > sl.getGameTime();
                    strikeLightningDamage(sl, caster, target, 8.5f * powerMult);
                    if (wetCombo) {
                        // SPELL WEAVING COMBO: Aguamenti + Fulmen -> Chain Storm!
                        target.getPersistentData().remove("WITCWetUntil");
                        for (LivingEntity arc : sl.getEntitiesOfClass(LivingEntity.class, new AABB(target.blockPosition()).inflate(6.0), e -> e != caster && e != target)) {
                            strikeLightningDamage(sl, caster, arc, 7.5f * powerMult);
                        }
                        caster.displayClientMessage(Component.literal("⚡ ¡COMBO DE SIMBOLOGÍA: Tormenta Conductiva en Cadena!")
                                .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), true);
                    }
                }
            }
            case "ventus" -> {
                if (target != null) {
                    if (target.isOnFire()) {
                        // SPELL WEAVING COMBO: Incendio + Ventus -> Witchfire Cyclone!
                        for (LivingEntity burn : sl.getEntitiesOfClass(LivingEntity.class, new AABB(target.blockPosition()).inflate(4.5), e -> e != caster)) {
                            burn.setSecondsOnFire(8);
                            burn.setDeltaMovement(0, 0.75, 0);
                            burn.hurtMarked = true;
                            burn.hurt(sl.damageSources().indirectMagic(caster, caster), 9.5f * powerMult);
                        }
                        sl.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 45, 1.5, 1.0, 1.5, 0.08);
                        caster.displayClientMessage(Component.literal("🌪 ¡COMBO DE SIMBOLOGÍA: Torbellino de Fuego Brujo!")
                                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
                    } else {
                        target.setDeltaMovement(caster.getLookAngle().x * 0.8, 0.85, caster.getLookAngle().z * 0.8);
                        target.hurtMarked = true;
                    }
                } else if (caster.isShiftKeyDown()) {
                    Vec3 leap = caster.getLookAngle().scale(1.35);
                    caster.setDeltaMovement(leap.x, Math.max(0.65, leap.y), leap.z);
                    caster.hurtMarked = true;
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.7f, 1.4f);
            }
            case "orchideous" -> {
                BlockPos center = target != null ? target.blockPosition() : blockHit.getBlockPos();
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(3.0), e -> e != caster)) {
                    e.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), 100 + durBonus, grade - 1));
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
                    e.hurt(sl.damageSources().thorns(caster), 4.5f * powerMult);
                }
                sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5, 30, 1.5, 0.8, 1.5, 0.03);
            }
            case "avis" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100 + durBonus, 0));
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 5.0f * powerMult);
                    sl.sendParticles(ParticleTypes.SMOKE, target.getX(), target.getY() + 1.3, target.getZ(), 24, 0.5, 0.5, 0.5, 0.05);
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.PARROT_IMITATE_PHANTOM, SoundSource.PLAYERS, 1.0f, 0.9f);
            }
            case "polymorphia" -> {
                if (caster.isShiftKeyDown() || target == null) {
                    caster.addEffect(new MobEffectInstance(ModEffects.POLYMORPH.get(), 600 + grade * 200, 0));
                    caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600 + grade * 200, 1));
                    caster.addEffect(new MobEffectInstance(MobEffects.JUMP, 600 + grade * 200, 1));
                } else {
                    target.addEffect(new MobEffectInstance(ModEffects.POLYMORPH.get(), 160 + durBonus, 0));
                    target.addEffect(new MobEffectInstance(ModEffects.PACIFIED.get(), 140 + durBonus, 0));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 2));
                }
            }
            case "sectumsempra" -> {
                if (target != null) {
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 10.5f * powerMult);
                    target.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 200 + durBonus, 1));
                    target.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 1));
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 0.7f);
            }
            case "morsmordre" -> {
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, caster.getX(), caster.getY() + 8.0, caster.getZ(), 90, 2.5, 2.0, 2.5, 0.15);
                sl.playSound(null, caster.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 1.2f, 0.65f);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(24.0), e -> e != caster)) {
                    e.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 300, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 0));
                }
            }
            case "crucio" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.ETHEREAL_CHAINS.get(), 120 + durBonus, 1));
                    target.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 160, 1));
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 8.0f * powerMult);
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.CONCILIUM);
                }
            }
            case "imperio" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.MARIONETTE.get(), 300 + durBonus, 0));
                    if (target instanceof Mob mob) {
                        List<Mob> others = sl.getEntitiesOfClass(Mob.class, new AABB(mob.blockPosition()).inflate(16.0), m -> m != mob);
                        if (!others.isEmpty()) {
                            mob.setTarget(others.get(0));
                        }
                    }
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.CONCILIUM);
                }
            }
            case "avada_kedavra" -> {
                sl.playSound(null, caster.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.9f, 1.25f);
                if (target != null) {
                    // Check for Priori Incantatem clash against Rival Matriarch or Protego user!
                    if (target instanceof RivalWitchEntity rival && (rival.isMatriarch() || rival.isShieldActive())) {
                        triggerPrioriIncantatem(caster, rival, data, powerMult * 1.4f);
                    } else if (target instanceof ServerPlayer duelTarget
                            && duelTarget.getPersistentData().getLong("WITCProtegoUntil") > sl.getGameTime()) {
                        triggerPlayerBeamClash(caster, duelTarget, data);
                    } else {
                        float lethalDmg = target.getMaxHealth() <= 80.0f ? 200.0f : 38.0f * powerMult;
                        target.hurt(sl.damageSources().indirectMagic(caster, caster), lethalDmg);
                        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY() + 1.0, target.getZ(), 45, 0.6, 0.8, 0.6, 0.15);
                    }
                }
            }
        }
    }

    private static void triggerPrioriIncantatem(ServerPlayer caster, RivalWitchEntity rival, IPlayerMagicData data, float powerMult) {
        ServerLevel sl = caster.serverLevel();
        Vec3 mid = caster.getEyePosition().add(rival.getEyePosition()).scale(0.5);
        sl.sendParticles(ParticleTypes.FLASH, mid.x, mid.y, mid.z, 3, 0.1, 0.1, 0.1, 0.0);
        sl.sendParticles(ParticleTypes.END_ROD, mid.x, mid.y, mid.z, 55, 0.8, 0.8, 0.8, 0.2);
        sl.playSound(null, BlockPos.containing(mid), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.3f, 1.5f);

        float witchPower = data.getMagicLevel() * 2.5f + data.getBranchRank(MagicBranch.SORCERY) * 4.5f
                + data.getRecruitedCovenCount() * 5f + (data.hasSkill("sorcery_duelist") ? 18f : 0f);
        float rivalPower = rival.isMatriarch() ? 45f : 22f;

        if (witchPower * powerMult >= rivalPower) {
            rival.hurt(sl.damageSources().indirectMagic(caster, caster), 26.0f * powerMult);
            rival.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), 160, 0));
            rival.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 200, 1));
            caster.sendSystemMessage(Component.literal("⚡ ¡PRIORI INCANTATEM! Tu haz domina la colisión y destroza el escudo de " + rival.getName().getString() + "!")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else {
            Vec3 recoil = caster.position().subtract(rival.position()).normalize().scale(1.1);
            caster.setDeltaMovement(recoil.x, 0.4, recoil.z);
            caster.hurtMarked = true;
            caster.sendSystemMessage(Component.literal("⚡ ¡PRIORI INCANTATEM! Los haces colisionan y la onda expansiva os separa!")
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        }
    }

    private static void triggerPlayerBeamClash(ServerPlayer attacker, ServerPlayer defender, IPlayerMagicData atkData) {
        ServerLevel sl = attacker.serverLevel();
        Vec3 mid = attacker.getEyePosition().add(defender.getEyePosition()).scale(0.5);
        sl.sendParticles(ParticleTypes.END_ROD, mid.x, mid.y, mid.z, 60, 0.9, 0.9, 0.9, 0.25);
        sl.playSound(null, BlockPos.containing(mid), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 1.2f, 1.3f);

        float defScore = MagicDataProvider.get(defender).map(d ->
                d.getMagicLevel() * 2.5f + d.getBranchRank(MagicBranch.SORCERY) * 4.5f).orElse(20f);
        float atkScore = atkData.getMagicLevel() * 2.5f + atkData.getBranchRank(MagicBranch.SORCERY) * 4.5f;
        if (atkScore > defScore) {
            defender.getPersistentData().remove("WITCProtegoUntil");
            defender.hurt(sl.damageSources().indirectMagic(attacker, attacker), 18.0f);
        } else {
            attacker.hurt(sl.damageSources().indirectMagic(defender, defender), 12.0f);
        }
    }

    private static void strikeLightningDamage(ServerLevel sl, ServerPlayer caster, LivingEntity victim, float dmg) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
        if (bolt != null) {
            bolt.moveTo(victim.position());
            bolt.setVisualOnly(true);
            sl.addFreshEntity(bolt);
        }
        victim.hurt(sl.damageSources().indirectMagic(caster, caster), dmg);
    }

    private static void repairStack(ItemStack stack, int amount) {
        if (!stack.isEmpty() && stack.isDamaged()) {
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - amount));
        }
    }

    private static void spawnSpellBeam(ServerLevel sl, Vec3 start, Vec3 end, SymbologySpell.School school) {
        Vec3 diff = end.subtract(start);
        double len = Math.min(28.0, diff.length());
        if (len < 0.2) return;
        Vec3 step = diff.normalize().scale(0.55);
        int steps = (int) (len / 0.55);
        var particle = switch (school) {
            case CHARMS -> ParticleTypes.END_ROD;
            case DUELING -> ParticleTypes.ENCHANTED_HIT;
            case TRANSFIGURATION -> ParticleTypes.HAPPY_VILLAGER;
            case DARK_ARTS -> ParticleTypes.WITCH;
        };
        Vec3 cur = start;
        for (int i = 0; i < steps; i++) {
            sl.sendParticles(particle, cur.x, cur.y, cur.z, 1, 0.02, 0.02, 0.02, 0.0);
            cur = cur.add(step);
        }
    }

    @Nullable
    public static LivingEntity raycastLiving(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 reach = eye.add(look.scale(range));
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.25D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                player, eye, reach, box, e -> e instanceof LivingEntity && !e.isSpectator() && e.isPickable(), range * range);
        return (hit != null && hit.getEntity() instanceof LivingEntity le) ? le : null;
    }

    public static BlockHitResult raycastBlock(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 reach = eye.add(player.getViewVector(1.0F).scale(range));
        return player.level().clip(new ClipContext(eye, reach, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    }

    public static String toRoman(int grade) {
        return switch (grade) {
            case 2 -> "II";
            case 3 -> "III";
            default -> "I";
        };
    }
}
