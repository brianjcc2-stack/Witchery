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
 * Central Symbology catalog (69 stroke spells across 4 schools) + Spell Weaving Combos + Priori Incantatem beam clashes.
 */
public final class SymbologyRegistry {
    private static final Map<String, SymbologySpell> BY_ID = new LinkedHashMap<>();
    private static final Map<String, SymbologySpell> BY_STROKES = new LinkedHashMap<>();

    static {
        // --- SCHOOL 1: CHARMS & UTILITY (20 Spells) ---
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
        reg("episkey", "Episkey", "URL", SymbologySpell.School.CHARMS, 16f, 40, "",
                "Cura heridas y otorga Regeneración temporal.");
        reg("ennervate", "Ennervate", "LDU", SymbologySpell.School.CHARMS, 12f, 30, "",
                "Reanima el cuerpo: limpia lentitud/enraizamiento y da Prisa.");
        reg("herbivicus", "Herbivicus", "DUL", SymbologySpell.School.CHARMS, 14f, 35, "",
                "Acelera el crecimiento de cultivos y flores en área.");
        reg("defodio", "Defodio", "DDL", SymbologySpell.School.CHARMS, 14f, 25, "",
                "Excava piedra y tierra en un área 3x3 donde miras.");
        reg("flagrate", "Flagrate", "DRD", SymbologySpell.School.CHARMS, 8f, 20, "",
                "Traza una marca de fuego arcano y partículas brillantes.");
        reg("colloportus", "Colloportus", "RDU", SymbologySpell.School.CHARMS, 10f, 20, "",
                "Cierra puertas y trampillas a distancia.");
        reg("meteolojinx", "Meteolojinx Recanto", "ULUL", SymbologySpell.School.CHARMS, 30f, 120, "",
                "Despeja tormentas y lluvia sobre el mundo.");
        reg("impervius", "Impervius", "DUU", SymbologySpell.School.CHARMS, 14f, 45, "",
                "Impermeabiliza: respiración acuática y resistencia al fuego.");
        reg("fumos", "Fumos", "LDL", SymbologySpell.School.CHARMS, 12f, 35, "",
                "Corta la vista con humo brujo: ciega enemigos cercanos y te oculta.");
        reg("vermillious", "Vermillious", "UUL", SymbologySpell.School.CHARMS, 8f, 20, "",
                "Lanza una señal carmesí luminosa que ilumina el cielo.");
        reg("revelio", "Revelio", "UDL", SymbologySpell.School.CHARMS, 14f, 35, "",
                "Revela criaturas ocultas y otorga Visión Espectral.");

        // --- SCHOOL 2: DUELING & CONTROL (22 Spells) ---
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
        reg("stupefy", "Stupefy", "RL", SymbologySpell.School.DUELING, 16f, 30, "",
                "Rayo aturdidor que derriba, daña y ralentiza.");
        reg("confundus", "Confundus", "RLR", SymbologySpell.School.DUELING, 15f, 35, "",
                "Desorienta al blanco (Náusea + Pacificado) y borra su objetivo.");
        reg("bombarda", "Bombarda", "RDR", SymbologySpell.School.DUELING, 22f, 45, "",
                "Detonación arcana controlada en área sin destruir terreno.");
        reg("bombarda_maxima", "Bombarda Maxima", "RDRU", SymbologySpell.School.DUELING, 34f, 75, "",
                "Explosión mágica masiva de alto impacto y empuje.");
        reg("diffindo", "Diffindo", "RD", SymbologySpell.School.DUELING, 16f, 26, "",
                "Corte certero que aplica Fragilidad y daño mágico directo.");
        reg("reducto", "Reducto", "LRL", SymbologySpell.School.DUELING, 20f, 40, "",
                "Onda destructora que rompe armadura (Quebradizo) y bloquea escudos.");
        reg("expulso", "Expulso", "RRU", SymbologySpell.School.DUELING, 22f, 40, "",
                "Estallido concusivo que expulsa a todos los enemigos cercanos.");
        reg("incarcerous", "Incarcerous", "LDD", SymbologySpell.School.DUELING, 18f, 42, "",
                "Cadenas etéreas que atan e inmovilizan al objetivo.");
        reg("oppugno", "Oppugno", "RRL", SymbologySpell.School.DUELING, 18f, 40, "",
                "Incita a los mobs cercanos a atacar a tu objetivo.");
        reg("arania_exumai", "Arania Exumai", "DLU", SymbologySpell.School.DUELING, 14f, 24, "",
                "Purga devastadora contra arañas, artrópodos y plagas.");
        reg("protego_maxima", "Protego Maxima", "LUU", SymbologySpell.School.DUELING, 28f, 90, "",
                "Gran cúpula protectora: Absorción, Resistencia y repulsión en área.");
        reg("expecto_patronum", "Expecto Patronum", "ULRU", SymbologySpell.School.DUELING, 26f, 75, "",
                "Luz plateada que purga maldiciones y repele no-muertos y sombras.");

        // --- SCHOOL 3: TRANSFIGURATION & NATURE (14 Spells) ---
        reg("orchideous", "Spina Orchideous", "ULD", SymbologySpell.School.TRANSFIGURATION, 15f, 28, "",
                "Hace brotar zarzas espinosas que enraízan y laceran.");
        reg("avis", "Avis", "URU", SymbologySpell.School.TRANSFIGURATION, 13f, 26, "",
                "Bandada de cuervos astrales que ciegan y acosan al blanco.");
        reg("polymorphia", "Polymorphia", "RDLU", SymbologySpell.School.TRANSFIGURATION, 24f, 65, "",
                "Hechizo de Circe: polimorfiza enemigos o te concede agilidad alada.");
        reg("apparition", "Apparition", "UU", SymbologySpell.School.TRANSFIGURATION, 18f, 40, "",
                "Aparición instantánea hasta 24 bloques donde miras.");
        reg("toad_leap", "Salto del Sapo", "UUD", SymbologySpell.School.TRANSFIGURATION, 12f, 22, "",
                "Gran salto acrobático hacia delante sin daño de caída.");
        reg("earth_pillar", "Pilar de Tierra", "DU", SymbologySpell.School.TRANSFIGURATION, 14f, 30, "",
                "Eleva un pilar de tierra bajo tus pies o bajo el blanco.");
        reg("smelt_ray", "Rayo de Fundición", "URR", SymbologySpell.School.TRANSFIGURATION, 16f, 32, "",
                "Funde objetos cercanos o el ítem en tu mano secundaria.");
        reg("excavation", "Excavación Arcana", "DDD", SymbologySpell.School.TRANSFIGURATION, 16f, 28, "",
                "Excava un túnel lineal rápido dejando caer los bloques.");
        reg("broomsummon", "Llamado de Escoba", "UURD", SymbologySpell.School.TRANSFIGURATION, 14f, 30, "",
                "Impulso ascendente de escoba con caída lenta protectora.");
        reg("ethereal_vault", "Bóveda Etérea", "LUL", SymbologySpell.School.TRANSFIGURATION, 12f, 40, "",
                "Abre tu Cofre del Ender personal desde cualquier lugar.");
        reg("piertotum", "Piertotum Locomotor", "URDU", SymbologySpell.School.TRANSFIGURATION, 36f, 180, "",
                "Convoca un Gólem de Hierro aliado que protege la zona.");
        reg("speculum_mutatio", "Speculum Mutatio", "RLD", SymbologySpell.School.TRANSFIGURATION, 22f, 70, "",
                "Reflejo del espejo: parpadea atrás dejando un Clon Espejo.");
        reg("portus_personal", "Portus Personal", "LLU", SymbologySpell.School.TRANSFIGURATION, 26f, 100, "",
                "Shift+lanzar fija tu ancla; lanzar normal te teletransporta allí.");
        reg("engorgio", "Engorgio", "UULU", SymbologySpell.School.TRANSFIGURATION, 18f, 50, "",
                "Aumenta vigor: Fuerza, Absorción y Salud extra temporal.");

        // --- SCHOOL 4: FORBIDDEN & DARK ARTS (13 Spells) ---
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
        reg("fiendfyre", "Fiendfyre", "URUR", SymbologySpell.School.DARK_ARTS, 36f, 110, "curse_dark_mark",
                "Fuego maldito infernal en área que incinera con llamas de alma.");
        reg("ignianima", "Ignianima", "DRUR", SymbologySpell.School.DARK_ARTS, 28f, 65, "",
                "Quema el espíritu del blanco: Wither y Sifón de Energía.");
        reg("tormentum", "Tormentum", "DLDL", SymbologySpell.School.DARK_ARTS, 30f, 80, "",
                "Encadena el alma con Oscuridad, Tormento y Fragilidad.");
        reg("carnosa_diem", "Carnosa Diem", "LRDL", SymbologySpell.School.DARK_ARTS, 26f, 65, "",
                "Drena la sangre del objetivo y activa Robo de Vida.");
        reg("obliviate", "Obliviate", "LRLD", SymbologySpell.School.DARK_ARTS, 22f, 60, "",
                "Borra la memoria y el aggro de criaturas en 14 bloques.");
        reg("taglock_hex", "Maleficio Taglock", "DRLD", SymbologySpell.School.DARK_ARTS, 20f, 55, "",
                "Enlaza al objetivo con Vínculo Vudú y lo marca con brillo.");
        reg("confringo", "Confringo", "RRD", SymbologySpell.School.DARK_ARTS, 24f, 50, "",
                "Maldición explosiva ígnea que incinera y empuja en área.");
        reg("descendo", "Descendo", "DDR", SymbologySpell.School.DARK_ARTS, 18f, 35, "",
                "Aplasta violentamente al objetivo contra el suelo.");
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
            // --- NEW CHARMS ---
            case "episkey" -> {
                LivingEntity healTarget = (target != null && !caster.isShiftKeyDown()) ? target : caster;
                healTarget.heal(6.0f * powerMult);
                healTarget.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160 + grade * 60 + durBonus, grade >= 3 ? 1 : 0));
                sl.sendParticles(ParticleTypes.HEART, healTarget.getX(), healTarget.getY() + 1.2, healTarget.getZ(), 8, 0.4, 0.4, 0.4, 0.02);
                sl.playSound(null, healTarget.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.3f);
            }
            case "ennervate" -> {
                LivingEntity rev = (target != null && !caster.isShiftKeyDown()) ? target : caster;
                rev.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                rev.removeEffect(MobEffects.WEAKNESS);
                rev.removeEffect(ModEffects.ROOTED.get());
                rev.removeEffect(ModEffects.ETHEREAL_CHAINS.get());
                rev.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200 + durBonus, 0));
                rev.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200 + durBonus, 0));
                sl.playSound(null, rev.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.3f);
            }
            case "herbivicus" -> {
                BlockPos center = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getBlockPos() : caster.blockPosition();
                int r = 3 + grade;
                int grown = 0;
                for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -1, -r), center.offset(r, 1, r))) {
                    BlockState st = sl.getBlockState(p);
                    if (st.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock bm
                            && bm.isValidBonemealTarget(sl, p, st, false)) {
                        if (bm.isBonemealSuccess(sl, sl.random, p, st)) {
                            bm.performBonemeal(sl, sl.random, p, st);
                            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0.02);
                            grown++;
                        }
                    }
                }
                caster.displayClientMessage(Component.literal("✿ Herbivicus hizo florecer " + grown + " planta(s).").withStyle(ChatFormatting.GREEN), true);
            }
            case "defodio" -> {
                if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos c = blockHit.getBlockPos();
                    for (BlockPos p : BlockPos.betweenClosed(c.offset(-1, -1, -1), c.offset(1, 1, 1))) {
                        BlockState st = sl.getBlockState(p);
                        float hardness = st.getDestroySpeed(sl, p);
                        if (!st.isAir() && hardness >= 0f && hardness <= 6.0f && st.getFluidState().isEmpty()) {
                            sl.destroyBlock(p, true, caster);
                        }
                    }
                    sl.playSound(null, c, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0f, 0.85f);
                }
            }
            case "flagrate" -> {
                if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos fp = blockHit.getBlockPos().relative(blockHit.getDirection());
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, fp.getX() + 0.5, fp.getY() + 0.5, fp.getZ() + 0.5, 30, 0.35, 0.35, 0.35, 0.03);
                    if (sl.getBlockState(fp).isAir() && sl.getBlockState(fp.below()).isSolid()) {
                        sl.setBlockAndUpdate(fp, Blocks.SOUL_FIRE.defaultBlockState());
                    }
                }
            }
            case "colloportus" -> {
                if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos bp = blockHit.getBlockPos();
                    BlockState st = sl.getBlockState(bp);
                    if (st.getBlock() instanceof DoorBlock door && st.getValue(DoorBlock.OPEN)) {
                        door.setOpen(caster, sl, st, bp, false);
                        sl.playSound(null, bp, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.0f, 0.9f);
                    } else if (st.getBlock() instanceof TrapDoorBlock && st.getValue(TrapDoorBlock.OPEN)) {
                        sl.setBlockAndUpdate(bp, st.setValue(TrapDoorBlock.OPEN, false));
                        sl.playSound(null, bp, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.0f, 0.9f);
                    }
                }
            }
            case "meteolojinx" -> {
                sl.setWeatherParameters(6000, 0, false, false);
                sl.playSound(null, caster.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.4f);
                caster.sendSystemMessage(Component.literal("☀ [Meteolojinx Recanto] Los cielos se despejan.").withStyle(ChatFormatting.YELLOW));
            }
            case "impervius" -> {
                caster.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 1200 + durBonus, 0));
                caster.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600 + durBonus, 0));
                caster.clearFire();
                sl.sendParticles(ParticleTypes.SPLASH, caster.getX(), caster.getY() + 1.0, caster.getZ(), 18, 0.4, 0.6, 0.4, 0.05);
            }
            case "fumos" -> {
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, caster.getX(), caster.getY() + 1.0, caster.getZ(), 65, 2.0, 1.0, 2.0, 0.04);
                caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 140 + durBonus, 0));
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(6.0), e -> e != caster)) {
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 140 + durBonus, 0));
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.9f, 0.6f);
            }
            case "vermillious" -> {
                Vec3 p = caster.getEyePosition().add(caster.getLookAngle().scale(4.0));
                sl.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 45, 0.6, 1.6, 0.6, 0.08);
                sl.sendParticles(ParticleTypes.LAVA, p.x, p.y + 1.0, p.z, 18, 0.5, 1.0, 0.5, 0.1);
                sl.playSound(null, BlockPos.containing(p), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0f, 1.1f);
            }
            case "revelio" -> {
                caster.addEffect(new MobEffectInstance(ModEffects.SPECTRAL_SIGHT.get(), 600 + durBonus, 0));
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(32.0), e -> e != caster)) {
                    e.removeEffect(MobEffects.INVISIBILITY);
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 1.4f);
            }
            // --- NEW DUELING ---
            case "stupefy" -> {
                if (target != null) {
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 7.5f * powerMult);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120 + durBonus, 2));
                    target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
                    Vec3 kb = caster.getLookAngle().normalize().scale(1.1);
                    target.setDeltaMovement(kb.x, 0.35, kb.z);
                    target.hurtMarked = true;
                }
            }
            case "confundus" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200 + durBonus, 1));
                    target.addEffect(new MobEffectInstance(ModEffects.PACIFIED.get(), 180 + durBonus, 0));
                    if (target instanceof Mob mob) mob.setTarget(null);
                }
            }
            case "bombarda", "bombarda_maxima" -> {
                boolean max = "bombarda_maxima".equals(spell.id());
                Vec3 center = target != null ? target.position() : blockHit.getLocation();
                float rad = max ? 5.5f : 3.5f;
                float dmg = (max ? 15.0f : 9.0f) * powerMult;
                sl.sendParticles(max ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION,
                        center.x, center.y + 0.5, center.z, max ? 3 : 6, 1.0, 0.6, 1.0, 0.05);
                sl.playSound(null, BlockPos.containing(center), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0f, max ? 0.75f : 1.0f);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(BlockPos.containing(center)).inflate(rad), e -> e != caster)) {
                    e.hurt(sl.damageSources().indirectMagic(caster, caster), dmg);
                    Vec3 push = e.position().subtract(center).normalize().scale(max ? 1.6 : 1.0);
                    e.setDeltaMovement(push.x, 0.45, push.z);
                    e.hurtMarked = true;
                }
            }
            case "diffindo" -> {
                if (target != null) {
                    target.hurt(sl.damageSources().magic(), 8.5f * powerMult);
                    target.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 160 + durBonus, 0));
                    sl.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 1.4f);
                }
            }
            case "reducto" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.BRITTLE.get(), 200 + durBonus, 1));
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 9.0f * powerMult);
                } else if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos bp = blockHit.getBlockPos();
                    BlockState st = sl.getBlockState(bp);
                    if (!st.isAir() && st.getDestroySpeed(sl, bp) >= 0f && st.getDestroySpeed(sl, bp) <= 4.0f) {
                        sl.destroyBlock(bp, true, caster);
                    }
                }
            }
            case "expulso" -> {
                Vec3 c = caster.position();
                sl.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 1.0, c.z, 8, 1.2, 0.5, 1.2, 0.05);
                sl.playSound(null, caster.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.9f, 1.2f);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(6.0), e -> e != caster)) {
                    Vec3 dir = e.position().subtract(c).normalize().scale(1.9);
                    e.setDeltaMovement(dir.x, 0.55, dir.z);
                    e.hurtMarked = true;
                    e.hurt(sl.damageSources().indirectMagic(caster, caster), 7.5f * powerMult);
                }
            }
            case "incarcerous" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.ETHEREAL_CHAINS.get(), 160 + grade * 40 + durBonus, 1));
                    target.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), 120 + durBonus, 1));
                    sl.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(), 20, 0.4, 0.6, 0.4, 0.05);
                }
            }
            case "oppugno" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.PROVOKE.get(), 200 + durBonus, 0));
                    for (Mob mob : sl.getEntitiesOfClass(Mob.class, new AABB(target.blockPosition()).inflate(16.0), m -> m != target)) {
                        mob.setTarget(target);
                    }
                }
            }
            case "arania_exumai" -> {
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(10.0),
                        e -> e != caster && e.getMobType() == net.minecraft.world.entity.MobType.ARTHROPOD)) {
                    e.hurt(sl.damageSources().indirectMagic(caster, caster), 26.0f * powerMult);
                    Vec3 push = e.position().subtract(caster.position()).normalize().scale(1.4);
                    e.setDeltaMovement(push.x, 0.4, push.z);
                    e.hurtMarked = true;
                }
            }
            case "protego_maxima" -> {
                int t = 240 + grade * 80 + durBonus;
                caster.getPersistentData().putLong("WITCProtegoUntil", sl.getGameTime() + t);
                caster.getPersistentData().putInt("WITCProtegoGrade", Math.max(3, grade));
                caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, t, 2));
                caster.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, t, 1));
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(5.0), e -> e != caster)) {
                    Vec3 push = e.position().subtract(caster.position()).normalize().scale(1.3);
                    e.setDeltaMovement(push.x, 0.35, push.z);
                    e.hurtMarked = true;
                }
                sl.sendParticles(ParticleTypes.END_ROD, caster.getX(), caster.getY() + 1.0, caster.getZ(), 50, 2.0, 1.0, 2.0, 0.05);
            }
            case "expecto_patronum" -> {
                List<MobEffectInstance> neg = caster.getActiveEffects().stream().filter(e -> !e.getEffect().isBeneficial()).toList();
                for (MobEffectInstance e : neg) caster.removeEffect(e.getEffect());
                sl.sendParticles(ParticleTypes.END_ROD, caster.getX(), caster.getY() + 1.2, caster.getZ(), 70, 2.5, 1.5, 2.5, 0.12);
                sl.playSound(null, caster.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.1f, 1.4f);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(10.0), e -> e != caster)) {
                    if (e.getMobType() == net.minecraft.world.entity.MobType.UNDEAD) {
                        e.hurt(sl.damageSources().indirectMagic(caster, caster), 14.0f * powerMult);
                        e.setSecondsOnFire(5);
                    }
                    Vec3 push = e.position().subtract(caster.position()).normalize().scale(1.5);
                    e.setDeltaMovement(push.x, 0.45, push.z);
                    e.hurtMarked = true;
                }
            }
            // --- NEW TRANSFIGURATION ---
            case "apparition" -> {
                if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos dest = blockHit.getBlockPos().relative(blockHit.getDirection());
                    if (sl.getBlockState(dest).isAir() && sl.getBlockState(dest.above()).isAir()) {
                        sl.sendParticles(ParticleTypes.SMOKE, caster.getX(), caster.getY() + 1.0, caster.getZ(), 25, 0.4, 0.8, 0.4, 0.05);
                        caster.teleportTo(dest.getX() + 0.5, dest.getY(), dest.getZ() + 0.5);
                        sl.sendParticles(ParticleTypes.SMOKE, caster.getX(), caster.getY() + 1.0, caster.getZ(), 25, 0.4, 0.8, 0.4, 0.05);
                        sl.playSound(null, dest, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.1f);
                    }
                }
            }
            case "toad_leap" -> {
                Vec3 dir = caster.getLookAngle().normalize();
                caster.setDeltaMovement(dir.x * 1.45, 0.95, dir.z * 1.45);
                caster.hurtMarked = true;
                caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0));
                sl.playSound(null, caster.blockPosition(), SoundEvents.FROG_LONG_JUMP, SoundSource.PLAYERS, 1.0f, 1.0f);
            }
            case "earth_pillar" -> {
                BlockPos base = (target != null ? target.blockPosition() : caster.blockPosition()).below();
                int h = 3 + grade;
                for (int dy = 1; dy <= h; dy++) {
                    BlockPos p = base.above(dy);
                    if (sl.getBlockState(p).isAir()) {
                        sl.setBlockAndUpdate(p, Blocks.DIRT.defaultBlockState());
                    }
                }
                if (target != null) {
                    target.teleportTo(target.getX(), base.getY() + h + 1.1, target.getZ());
                } else {
                    caster.teleportTo(caster.getX(), base.getY() + h + 1.1, caster.getZ());
                }
                sl.playSound(null, base, SoundEvents.GRAVEL_PLACE, SoundSource.BLOCKS, 1.0f, 0.8f);
            }
            case "smelt_ray" -> {
                ItemStack off = caster.getOffhandItem();
                if (!off.isEmpty()) {
                    var opt = sl.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING,
                            new net.minecraft.world.SimpleContainer(off), sl);
                    if (opt.isPresent()) {
                        ItemStack res = opt.get().getResultItem(sl.registryAccess()).copy();
                        res.setCount(off.getCount());
                        caster.setItemSlot(EquipmentSlot.OFFHAND, res);
                        sl.playSound(null, caster.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, 1.2f);
                    }
                } else if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos bp = blockHit.getBlockPos();
                    ItemStack drop = new ItemStack(sl.getBlockState(bp).getBlock().asItem());
                    var opt = sl.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING,
                            new net.minecraft.world.SimpleContainer(drop), sl);
                    if (opt.isPresent()) {
                        sl.destroyBlock(bp, false, caster);
                        sl.addFreshEntity(new ItemEntity(sl, bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5,
                                opt.get().getResultItem(sl.registryAccess()).copy()));
                    }
                }
            }
            case "excavation" -> {
                Vec3 eye = caster.getEyePosition();
                Vec3 look = caster.getLookAngle().normalize();
                for (int d = 1; d <= 5 + grade; d++) {
                    BlockPos bp = BlockPos.containing(eye.add(look.scale(d)));
                    BlockState st = sl.getBlockState(bp);
                    if (!st.isAir() && st.getDestroySpeed(sl, bp) >= 0f && st.getDestroySpeed(sl, bp) <= 6.0f && st.getFluidState().isEmpty()) {
                        sl.destroyBlock(bp, true, caster);
                    }
                }
            }
            case "broomsummon" -> {
                caster.setDeltaMovement(caster.getLookAngle().x * 1.1, 1.05, caster.getLookAngle().z * 1.1);
                caster.hurtMarked = true;
                caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 240, 0));
                sl.sendParticles(ParticleTypes.CLOUD, caster.getX(), caster.getY(), caster.getZ(), 18, 0.4, 0.2, 0.4, 0.05);
            }
            case "ethereal_vault" -> {
                caster.openMenu(new net.minecraft.world.SimpleMenuProvider(
                        (id, inv, pl) -> net.minecraft.world.inventory.ChestMenu.threeRows(id, inv, pl.getEnderChestInventory()),
                        Component.literal("Bóveda Etérea")));
            }
            case "piertotum" -> {
                BlockPos sp = blockHit.getType() == HitResult.Type.BLOCK
                        ? blockHit.getBlockPos().relative(blockHit.getDirection())
                        : caster.blockPosition().relative(caster.getDirection(), 2);
                var golem = EntityType.IRON_GOLEM.create(sl);
                if (golem != null) {
                    golem.moveTo(sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, caster.getYRot(), 0);
                    golem.setPlayerCreated(true);
                    golem.setCustomName(Component.literal("Guardián de " + caster.getGameProfile().getName()));
                    sl.addFreshEntity(golem);
                    sl.playSound(null, sp, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 1.0f, 0.9f);
                }
            }
            case "speculum_mutatio" -> {
                var clone = com.brianchirinos.witcheryexpansion.entity.ModEntities.MIRROR_CLONE.get().create(sl);
                if (clone != null) {
                    clone.moveTo(caster.getX(), caster.getY(), caster.getZ(), caster.getYRot(), 0);
                    sl.addFreshEntity(clone);
                }
                Vec3 back = caster.getLookAngle().scale(-4.0);
                caster.setDeltaMovement(back.x, 0.25, back.z);
                caster.hurtMarked = true;
                caster.addEffect(new MobEffectInstance(ModEffects.PHASE_WALK.get(), 80, 0));
            }
            case "portus_personal" -> {
                var pd = caster.getPersistentData();
                if (caster.isShiftKeyDown() || !pd.contains("WITCPortusX")) {
                    pd.putDouble("WITCPortusX", caster.getX());
                    pd.putDouble("WITCPortusY", caster.getY());
                    pd.putDouble("WITCPortusZ", caster.getZ());
                    caster.sendSystemMessage(Component.literal("✦ [Portus Personal] Ancla fijada en tu posición actual.").withStyle(ChatFormatting.AQUA));
                } else {
                    caster.teleportTo(pd.getDouble("WITCPortusX"), pd.getDouble("WITCPortusY"), pd.getDouble("WITCPortusZ"));
                    sl.playSound(null, caster.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.2f);
                }
            }
            case "engorgio" -> {
                LivingEntity t = (target != null && !caster.isShiftKeyDown()) ? target : caster;
                t.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240 + durBonus, grade >= 3 ? 1 : 0));
                t.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300 + durBonus, 1));
                t.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 300 + durBonus, 0));
            }
            // --- NEW DARK ARTS ---
            case "fiendfyre" -> {
                BlockPos center = target != null ? target.blockPosition() : blockHit.getBlockPos();
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5, 70, 2.5, 1.2, 2.5, 0.08);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(5.0), e -> e != caster)) {
                    e.setSecondsOnFire(10 + grade * 2);
                    e.hurt(sl.damageSources().indirectMagic(caster, caster), 11.5f * powerMult);
                }
                for (int i = 0; i < 6; i++) {
                    BlockPos fp = center.offset(sl.random.nextInt(5) - 2, 0, sl.random.nextInt(5) - 2);
                    if (sl.getBlockState(fp).isAir() && sl.getBlockState(fp.below()).isSolid()) {
                        sl.setBlockAndUpdate(fp, Blocks.SOUL_FIRE.defaultBlockState());
                    }
                }
            }
            case "ignianima" -> {
                if (target != null) {
                    target.setSecondsOnFire(8);
                    target.addEffect(new MobEffectInstance(MobEffects.WITHER, 160 + durBonus, 1));
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 9.0f * powerMult);
                    data.addInfusionEnergy(20f);
                    caster.addEffect(new MobEffectInstance(ModEffects.MANA_SIPHON.get(), 160, 0));
                }
            }
            case "tormentum" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200 + durBonus, 0));
                    target.addEffect(new MobEffectInstance(ModEffects.ETHEREAL_CHAINS.get(), 160 + durBonus, 1));
                    target.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 200, 1));
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 9.5f * powerMult);
                }
            }
            case "carnosa_diem" -> {
                if (target != null) {
                    float dmg = 9.0f * powerMult;
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), dmg);
                    caster.heal(dmg * 0.55f);
                    caster.addEffect(new MobEffectInstance(ModEffects.LIFESTEAL.get(), 240 + durBonus, 0));
                }
            }
            case "obliviate" -> {
                for (Mob mob : sl.getEntitiesOfClass(Mob.class, new AABB(caster.blockPosition()).inflate(14.0))) {
                    mob.setTarget(null);
                    mob.addEffect(new MobEffectInstance(ModEffects.PACIFIED.get(), 200 + durBonus, 0));
                }
                sl.sendParticles(ParticleTypes.ENCHANT, caster.getX(), caster.getY() + 1.2, caster.getZ(), 40, 2.5, 0.8, 2.5, 0.1);
            }
            case "taglock_hex" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.VOODOO_LINK.get(), 400 + durBonus, 0));
                    target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
                    caster.displayClientMessage(Component.literal("✦ [Maleficio Taglock] " + target.getName().getString() + " quedó enlazado.").withStyle(ChatFormatting.DARK_PURPLE), true);
                }
            }
            case "confringo" -> {
                Vec3 c = target != null ? target.position() : blockHit.getLocation();
                sl.sendParticles(ParticleTypes.FLAME, c.x, c.y + 0.8, c.z, 50, 1.5, 0.8, 1.5, 0.12);
                sl.playSound(null, BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.9f, 1.1f);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(BlockPos.containing(c)).inflate(4.5), e -> e != caster)) {
                    e.setSecondsOnFire(7);
                    e.hurt(sl.damageSources().indirectMagic(caster, caster), 10.0f * powerMult);
                    Vec3 push = e.position().subtract(c).normalize().scale(1.2);
                    e.setDeltaMovement(push.x, 0.4, push.z);
                    e.hurtMarked = true;
                }
            }
            case "descendo" -> {
                if (target != null) {
                    target.setDeltaMovement(0, -1.8, 0);
                    target.hurtMarked = true;
                    target.hurt(sl.damageSources().fall(), 8.0f * powerMult);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120 + durBonus, 2));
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
