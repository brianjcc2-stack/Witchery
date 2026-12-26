package com.brianchirinos.witcheryexpansion.coven;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.capability.IPlayerMagicData;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.codex.CodexEntry;
import com.brianchirinos.witcheryexpansion.codex.CodexRegistry;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import com.brianchirinos.witcheryexpansion.progression.SkillRegistry;
import com.brianchirinos.witcheryexpansion.ritual.ExpansionRite;
import com.brianchirinos.witcheryexpansion.ritual.RiteRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologySpell;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.text.Normalizer;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Encyclopedic, interactive Baba Yaga Mentor AI covering BOTH Witchery Expansion 1.20.1
 * and classic base Witchery lore/mechanics.
 * - Zero moral/level lockouts: she tells you everything, but philosophically questions your motives on dark arts.
 * - Tracks persistent Favor (0-100) per player based on politeness/respect vs rudeness.
 * - Sends periodic Owl Post gifts (strictly rate-limited) to help players grow when Favor >= 15.
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class BabaYagaMentor {
    private static final String NBT_LAST_CHAPTER = "WITCBabaLastChapter";
    private static final String NBT_FAVOR = "WITCBabaFavor";
    private static final String NBT_NEXT_OWL_TICK = "WITCBabaNextOwlTick";
    private static final String NBT_LAST_FAVOR_TICK = "WITCBabaLastFavorTick";
    private static final String NBT_PENDING_WISH = "WITCBabaPendingWish";
    private static final String NBT_WISH_DUE_TICK = "WITCBabaWishDueTick";
    private static final String NBT_LAST_WISH_GRANT_TICK = "WITCBabaLastWishGrantTick";
    private static final String NBT_LAST_RESCUE_TICK = "WITCBabaLastRescueTick";
    private static final long OWL_COOLDOWN_TICKS = 20L * 60L * 18L; // 18 minutes
    private static final long FAVORITE_OWL_COOLDOWN_TICKS = 20L * 60L * 10L; // 10 minutes
    private static final long WISH_COOLDOWN_TICKS = 20L * 60L * 8L; // 8 minutes
    private static final long RESCUE_COOLDOWN_TICKS = 20L * 60L * 6L; // 6 minutes

    private static final Map<String, String> BREW_ACTION_LORE = new LinkedHashMap<>();
    static {
        BREW_ACTION_LORE.put("amnesia", "Amnesia: borra el blanco de los mobs, confunde y pacifica temporalmente.");
        BREW_ACTION_LORE.put("blood boil", "Blood Boil: incendia y causa daño mágico interno directo.");
        BREW_ACTION_LORE.put("corrosion", "Corrosión: aplica Quebradizo (baja armadura), Debilidad y daño mágico.");
        BREW_ACTION_LORE.put("coven call", "Coven Call: invoca a tus Hermanas del Aquelarre a luchar contigo.");
        BREW_ACTION_LORE.put("dimensional lock", "Dimensional Lock: encadena, enraíza y silencia para impedir que huyan.");
        BREW_ACTION_LORE.put("doppelganger", "Doppelganger: crea un reflejo ilusorio de ti para distraer enemigos.");
        BREW_ACTION_LORE.put("life drain", "Life Drain: hiere mágicamente y te cura el 75% del daño.");
        BREW_ACTION_LORE.put("regrowth", "Regrowth: sana, regenera, purga veneno/wither y hace florecer cultivos.");
        BREW_ACTION_LORE.put("shadow fade", "Shadow Fade: invisibilidad, paso veloz sombrío y desplazamiento etéreo.");
        BREW_ACTION_LORE.put("soul link", "Soul Link: vincula almas con Vudú y comparte el 35% del daño.");
        BREW_ACTION_LORE.put("soul stun", "Soul Stun: inmoviliza, silencia y ciega el espíritu del enemigo.");
        BREW_ACTION_LORE.put("soul swap", "Soul Swap: intercambia tu posición espacial al instante con el objetivo.");
        BREW_ACTION_LORE.put("spectral thief", "Spectral Thief: roba un efecto beneficioso del objetivo para ti.");
        BREW_ACTION_LORE.put("spirit flame", "Spirit Flame: fuego espectral azul que quema y daña con magia.");
    }

    private BabaYagaMentor() {
    }

    public static int getFavor(ServerPlayer player) {
        if (!player.getPersistentData().contains(NBT_FAVOR)) {
            player.getPersistentData().putInt(NBT_FAVOR, BabaYagaLLMClient.isFavoritePlayer(player) ? 90 : 20);
        }
        int val = player.getPersistentData().getInt(NBT_FAVOR);
        if (BabaYagaLLMClient.isFavoritePlayer(player) && val < 80) {
            // Favorite apprentice always retains Baba Yaga's deep affection
            val = 80;
            player.getPersistentData().putInt(NBT_FAVOR, val);
        }
        return val;
    }

    public static void addFavor(ServerPlayer player, int delta) {
        int next = Math.max(0, Math.min(100, getFavor(player) + delta));
        player.getPersistentData().putInt(NBT_FAVOR, next);
    }

    public static int computeChapterNumber(IPlayerMagicData data) {
        if ("none".equalsIgnoreCase(data.getInfusionType())) return 1;
        if (data.getMagicLevel() < 3 && data.getPrimarySpecialty() == null) return 2;
        if (data.getMajorPath() == MajorPath.NONE) return 3;
        if (data.getRecruitedCovenCount() < 2) return 4;
        return 5;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (!(event.player instanceof ServerPlayer sp) || sp.tickCount % 200 != 0) return;

        // 1. Story chapter milestone whisper (once per chapter)
        MagicDataProvider.get(sp).ifPresent(data -> {
            int cur = computeChapterNumber(data);
            int last = sp.getPersistentData().getInt(NBT_LAST_CHAPTER);
            if (cur > last) {
                sp.getPersistentData().putInt(NBT_LAST_CHAPTER, cur);
                String msg = switch (cur) {
                    case 1 -> "Todo empieza con tu Infusión del Alma: craftea la Mano de Bruja y haz Shift+Clic der. en una Vela Ritual encendida.";
                    case 2 -> "Ya canalizas una Infusión. Ahora abre tu Grimorio (G) y elige tu Especialidad en 'Vocaciones'.";
                    case 3 -> "Dominas tu base. Cuando estés listo, consagra una Senda Mayor en la pestaña 'Sendas'.";
                    case 4 -> "Una bruja sola es presa fácil. Reúne 2 hermanas con el Faro del Sabbat o pide contratos en 'Aquelarre'.";
                    default -> "Has cruzado el umbral, igual que yo. Ya puedes consultarme cualquier secreto del velo o de Witchery.";
                };
                sp.sendSystemMessage(Component.literal("✦ [Baba Yaga · Cap. " + toRoman(cur) + "] ")
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
                        .append(Component.literal(msg).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC)));
                sp.level().playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 0.9f);
            }
        });

        // 2. Pending indirect wish fulfillment (quietly appears 1-2.5 min later!)
        long now = sp.level().getGameTime();
        String wish = sp.getPersistentData().getString(NBT_PENDING_WISH);
        long wishDue = sp.getPersistentData().getLong(NBT_WISH_DUE_TICK);
        if (!wish.isEmpty() && now >= wishDue) {
            sp.getPersistentData().remove(NBT_PENDING_WISH);
            sp.getPersistentData().putLong(NBT_LAST_WISH_GRANT_TICK, now);
            fulfillIndirectWish(sp, wish);
        }

        // 3. Periodic Owl Post Gift delivery (faster for Favorite Apprentice!)
        long nextOwl = sp.getPersistentData().getLong(NBT_NEXT_OWL_TICK);
        if (nextOwl == 0L) {
            long firstDelay = BabaYagaLLMClient.isFavoritePlayer(sp) ? 20L * 60L * 2L : 20L * 60L * 5L;
            sp.getPersistentData().putLong(NBT_NEXT_OWL_TICK, now + firstDelay);
        } else if (now >= nextOwl && getFavor(sp) >= 15) {
            deliverOwlGift(sp);
        }
    }

    /**
     * Protective Supreme Presence: if her Favorite Apprentice drops below 30% HP in danger,
     * Baba Yaga intervenes briefly with healing, shield, particles, and knocks back monsters.
     */
    @SubscribeEvent
    public static void onFavoriteDanger(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (!BabaYagaLLMClient.isFavoritePlayer(sp)) return;

        float afterHp = sp.getHealth() - event.getAmount();
        if (afterHp > sp.getMaxHealth() * 0.30f) return;

        ServerLevel sl = sp.serverLevel();
        long now = sl.getGameTime();
        if (now - sp.getPersistentData().getLong(NBT_LAST_RESCUE_TICK) < RESCUE_COOLDOWN_TICKS) return;
        sp.getPersistentData().putLong(NBT_LAST_RESCUE_TICK, now);

        sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
        sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 1));
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 1));

        List<Monster> threats = sl.getEntitiesOfClass(Monster.class, new AABB(sp.blockPosition()).inflate(7.0));
        for (Monster m : threats) {
            double dx = m.getX() - sp.getX();
            double dz = m.getZ() - sp.getZ();
            double len = Math.max(0.1, Math.hypot(dx, dz));
            m.setDeltaMovement(dx / len * 1.4, 0.55, dz / len * 1.4);
            m.hurtMarked = true;
            m.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
        }

        sl.sendParticles(ParticleTypes.WITCH, sp.getX(), sp.getY() + 1.0, sp.getZ(), 40, 1.5, 1.0, 1.5, 0.08);
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, sp.getX(), sp.getY() + 0.8, sp.getZ(), 24, 1.2, 0.6, 1.2, 0.05);
        sl.playSound(null, sp.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.8f, 1.3f);
        sp.sendSystemMessage(Component.literal("✦ [Baba Yaga] ")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
                .append(Component.literal("«¡Quietos, sombras! Nadie le pone una mano encima a mi aprendiz predilecto.»")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC)));
    }

    private static void fulfillIndirectWish(ServerPlayer sp, String wishKey) {
        ItemStack gift = switch (wishKey) {
            case "perla" -> new ItemStack(Items.ENDER_PEARL, 2);
            case "amatista" -> new ItemStack(Items.AMETHYST_SHARD, 4);
            case "diamante" -> new ItemStack(Items.DIAMOND, 1);
            case "manzana" -> new ItemStack(Items.GOLDEN_APPLE, 1);
            case "vela" -> new ItemStack(ModBlocks.RITUAL_CANDLE.get(), 4);
            case "rosa" -> new ItemStack(ModBlocks.MOON_ROSE.get(), 2);
            case "flu" -> new ItemStack(ModItems.FLOO_POWDER.get(), 4);
            case "taglock" -> new ItemStack(ModItems.TAGLOCK_KIT.get(), 2);
            case "hilo" -> new ItemStack(ModItems.ARCANE_THREAD.get(), 2);
            case "koboldite" -> new ItemStack(ModItems.KOBOLDITE_DUST.get(), 2);
            case "frasco" -> new ItemStack(ModItems.CUSTOM_BREW_FLASK.get(), 2);
            case "moneda" -> new ItemStack(ModItems.SILVER_WITCH_COIN.get(), 3);
            case "hueso" -> new ItemStack(Items.BONE, 6);
            case "redstone" -> new ItemStack(Items.REDSTONE, 8);
            case "oro" -> new ItemStack(Items.GOLD_INGOT, 4);
            default -> new ItemStack(Items.EXPERIENCE_BOTTLE, 4);
        };
        ServerLevel sl = sp.serverLevel();
        if (!sp.getInventory().add(gift.copy())) {
            sl.addFreshEntity(new ItemEntity(sl, sp.getX(), sp.getY() + 0.5, sp.getZ(), gift.copy()));
        }
        sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.4, sp.getZ(), 22, 0.6, 0.6, 0.6, 0.04);
        sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.15f);
        sp.sendSystemMessage(Component.literal("🦉 [Presagio de Baba Yaga] ")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal("«Una pluma negra cae ante tus pies... aquello que deseaste halló su camino.» (+"
                                + gift.getCount() + " " + gift.getHoverName().getString() + ")")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC)));
    }

    private static String detectWishKey(String q) {
        if (!containsAny(q, "quisiera", "ojala", "desearia", "me gustaria", "necesito", "me falta", "si tuviera")) return null;
        if (containsAny(q, "perla", "ender")) return "perla";
        if (containsAny(q, "amatista")) return "amatista";
        if (containsAny(q, "diamante")) return "diamante";
        if (containsAny(q, "manzana", "dorada")) return "manzana";
        if (containsAny(q, "vela")) return "vela";
        if (containsAny(q, "rosa", "flor")) return "rosa";
        if (containsAny(q, "flu", "floo")) return "flu";
        if (containsAny(q, "taglock", "vudu")) return "taglock";
        if (containsAny(q, "hilo")) return "hilo";
        if (containsAny(q, "koboldite")) return "koboldite";
        if (containsAny(q, "frasco", "brebaje", "pocion")) return "frasco";
        if (containsAny(q, "moneda", "obolo", "plata", "dinero", "corona")) return "moneda";
        if (containsAny(q, "hueso")) return "hueso";
        if (containsAny(q, "redstone")) return "redstone";
        if (containsAny(q, "oro")) return "oro";
        if (containsAny(q, "xp", "experiencia")) return "xp";
        return null;
    }

    public static void deliverOwlGift(ServerPlayer sp) {
        ServerLevel sl = sp.serverLevel();
        int favor = getFavor(sp);
        Random rand = new Random();
        ItemStack gift;
        String note;

        if (favor >= 75) {
            gift = switch (rand.nextInt(4)) {
                case 0 -> new ItemStack(ModItems.BLOOD_CROWN_COIN.get(), 1);
                case 1 -> new ItemStack(Items.ENDER_PEARL, 2);
                case 2 -> new ItemStack(ModItems.KOBOLDITE_DUST.get(), 2);
                default -> new ItemStack(Items.GOLDEN_APPLE, 1);
            };
            note = "Mi lechuza más fiel te trae un tesoro digno de una verdadera bruja.";
        } else if (favor >= 40) {
            gift = switch (rand.nextInt(4)) {
                case 0 -> new ItemStack(ModItems.SILVER_WITCH_COIN.get(), 2);
                case 1 -> new ItemStack(ModItems.TAGLOCK_KIT.get(), 2);
                case 2 -> new ItemStack(ModItems.ARCANE_THREAD.get(), 1);
                default -> new ItemStack(Items.EXPERIENCE_BOTTLE, 3);
            };
            note = "Te has portado bien con esta vieja; usa esto para crecer en tu oficio.";
        } else {
            gift = switch (rand.nextInt(4)) {
                case 0 -> new ItemStack(ModItems.LUNAR_OBOL.get(), 3);
                case 1 -> new ItemStack(ModItems.FLOO_POWDER.get(), 2);
                case 2 -> new ItemStack(ModBlocks.MOON_ROSE.get(), 1);
                default -> new ItemStack(ModBlocks.RITUAL_CANDLE.get(), 2);
            };
            note = "Una pequeña ofrenda del bosque para quien sabe hablar con respeto.";
        }

        if (!sp.getInventory().add(gift.copy())) {
            sl.addFreshEntity(new ItemEntity(sl, sp.getX(), sp.getY() + 0.5, sp.getZ(), gift.copy()));
        }
        long cd = BabaYagaLLMClient.isFavoritePlayer(sp) ? FAVORITE_OWL_COOLDOWN_TICKS : OWL_COOLDOWN_TICKS;
        sp.getPersistentData().putLong(NBT_NEXT_OWL_TICK, sl.getGameTime() + cd);
        sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.5, sp.getZ(), 18, 0.5, 0.5, 0.5, 0.04);
        sl.playSound(null, sp.blockPosition(), SoundEvents.PARROT_AMBIENT, SoundSource.PLAYERS, 0.8f, 0.65f);
        sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.25f);

        sp.sendSystemMessage(Component.literal("🦉 [Lechuza de Baba Yaga] ")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(note + " (+" + gift.getCount() + " " + gift.getHoverName().getString() + ")")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC)));
    }

    public static String consult(ServerPlayer player, String rawQuestion) {
        String q = normalize(rawQuestion);
        IPlayerMagicData data = MagicDataProvider.get(player).resolve().orElse(null);
        if (data == null) {
            return "El viento aún no trae tu esencia, criatura. Inténtalo en un momento.";
        }

        boolean isNight = (player.level().getDayTime() % 24000L) >= 13000L && (player.level().getDayTime() % 24000L) <= 23000L;
        long now = player.level().getGameTime();
        long lastFavorTick = player.getPersistentData().getLong(NBT_LAST_FAVOR_TICK);

        // Update Baba Yaga Favor based on tone (rate-limited to avoid spam-farming)
        String toneNote = "";
        if (containsAny(q, "idiota", "tonta", "inutil", "callate", "estupida", "fea", "maldita", "odio", "basura", "bruja vieja")) {
            if (now - lastFavorTick > 40L) {
                addFavor(player, -6);
                player.getPersistentData().putLong(NBT_LAST_FAVOR_TICK, now);
            }
            toneNote = " [Favor: " + getFavor(player) + "/100 — cuida esa lengua, polluelo.]";
        } else if (containsAny(q, "por favor", "gracias", "maestra", "sabia", "disculpa", "perdon", "respeto", "querida", "abuela", "reina")) {
            if (now - lastFavorTick > 100L) {
                addFavor(player, 4);
                player.getPersistentData().putLong(NBT_LAST_FAVOR_TICK, now);
            }
            toneNote = " [Favor: " + getFavor(player) + "/100 — me agrada tu respeto.]";
        }

        // Indirect wish listener for her Favorite Apprentice!
        if (BabaYagaLLMClient.isFavoritePlayer(player)) {
            String wishKey = detectWishKey(q);
            if (wishKey != null && now - player.getPersistentData().getLong(NBT_LAST_WISH_GRANT_TICK) >= WISH_COOLDOWN_TICKS) {
                long delay = 20L * (60L + new Random().nextInt(90)); // 60-150 seconds later, mysteriously!
                player.getPersistentData().putString(NBT_PENDING_WISH, wishKey);
                player.getPersistentData().putLong(NBT_WISH_DUE_TICK, now + delay);
                return "Hmm... las raíces del Bosque Viejo escuchan lo que anhelas, mi aprendiz predilecto. Sigue caminando; ciertas cosas aparecen cuando menos las esperas." + toneNote;
            }
        }

        // If player asks directly about their favor / owl gifts
        if (containsAny(q, "lechuza", "regalo", "favor", "confianza", "amistad", "relacion")) {
            int f = getFavor(player);
            return "Tu Favor conmigo es " + f + "/100. Si me hablas con respeto y creces en tu arte, mis lechuzas te traerán ofrendas útiles cada cierto tiempo."
                    + (f >= 75 ? " Ya confío mucho en ti." : f >= 40 ? " Vas ganándote mi aprecio." : " Aún eres un desconocido prudente.") + toneNote;
        }

        if (q.isEmpty() || containsAny(q, "hola", "buenas", "saludos", "quien eres", "ayuda", "help", "siguiente", "que hago", "que me falta", "progreso", "historia", "capitulo")) {
            return adviseNextStep(player, data, isNight) + toneNote;
        }

        // 1. Dynamic lookup: all 69 Symbology spells (NO moral block — questions dark ones!)
        for (SymbologySpell spell : SymbologyRegistry.all()) {
            String sName = normalize(spell.displayName());
            String sId = normalize(spell.id().replace('_', ' '));
            if (q.contains(sName) || (sId.length() >= 4 && q.contains(sId))) {
                int grade = data.getSpellMasteryGrade(spell.id());
                boolean locked = !spell.requiredSkillId().isEmpty() && !data.hasSkill(spell.requiredSkillId());
                String darkQ = spell.school() == SymbologySpell.School.DARK_ARTS
                        ? " ¿De verdad deseas cargar con el peso de este arte oscuro?" : "";
                return spell.displayName() + " [" + spell.prettyStrokes() + "] (" + spell.school().label
                        + ", " + Math.round(spell.energyCost()) + " energía, Grado " + SymbologyRegistry.toRoman(grade) + "). "
                        + spell.summary() + (locked ? " Necesitas '" + spell.requiredSkillId() + "' en Magia→Vocaciones." : " Puedes trazarlo con la Rama Mística.")
                        + darkQ + toneNote;
            }
        }

        // 2. Dynamic lookup: all 14 BrewActions
        for (Map.Entry<String, String> e : BREW_ACTION_LORE.entrySet()) {
            if (q.contains(e.getKey()) || q.contains(e.getKey().replace(" ", ""))) {
                return e.getValue() + " (Frasco de Brebaje: Shift+Clic derecho para elegir Dispersal Chain, Mantle o Spirit)." + toneNote;
            }
        }

        // 3. Dynamic lookup: all 17 Rituals (NO moral lock — asks a questioning folklore prompt on dark rites!)
        for (ExpansionRite rite : RiteRegistry.all()) {
            String rName = normalize(rite.displayName());
            String rId = normalize(rite.id().replace('_', ' '));
            if (q.contains(rId) || (rName.length() >= 5 && q.contains(rName))) {
                String question = rite.branch() == MagicBranch.CURSES || rite.id().equals("horrocrux") || rite.id().equals("awaken_vampirism")
                        ? " Dime... ¿estás dispuesto a pagar el precio de tu alma por ello?" : "";
                return formatRite(rite, isNight) + question + toneNote;
            }
        }

        // 4. Dynamic lookup: all 7 Arcane Milestones (Seven Wonders)
        if (containsAny(q, "hito", "maravilla", "wonder", "siete", "7", "telekinesis", "concilium", "thermokinesis", "descensum", "vitalum", "transmutacion", "transmutation", "adivinacion", "divination")) {
            return explainWonders(data, q) + toneNote;
        }

        // 5. Dynamic lookup: all 8 Vocations
        for (MagicBranch branch : MagicBranch.values()) {
            String bName = normalize(Component.translatable(branch.getTranslationKey()).getString());
            String bId = normalize(branch.name());
            if (q.contains(bId) || (bName.length() >= 5 && q.contains(bName))) {
                return explainBranch(data, branch) + toneNote;
            }
        }

        // 6. Dynamic lookup: all 36 Codex entries
        for (CodexEntry entry : CodexRegistry.all()) {
            String cName = normalize(Component.translatable(entry.getNameKey()).getString());
            String cId = normalize(entry.id().replace('_', ' '));
            if ((cName.length() >= 5 && q.contains(cName)) || (cId.length() >= 6 && q.contains(cId))) {
                boolean has = data.hasCodexEntry(entry.id());
                return Component.translatable(entry.getNameKey()).getString() + " [" + entry.loreOrigin() + "] ("
                        + (has ? "Desbloqueado" : "Bloqueado — rama " + entry.branch().name() + ", Tier " + entry.tier()) + "): "
                        + Component.translatable(entry.getDescriptionKey()).getString() + toneNote;
            }
        }

        // 7. BASE WITCHERY Encyclopedia (1.7.10 / Unofficial Fork core mechanics!)
        if (containsAny(q, "altar", "poder", "candelabro", "caliz", "arthana", "pentaculo", "huevo dragon", "cabeza")) {
            return "Altar de Witchery: su poder crece con naturaleza viva alrededor (árboles, flores, cultivos). Encima pon Cáliz (lleno multiplica), Candelabro (más rango), Arthana (más alcance), Cráneo o Huevo de Dragón/Pentáculo (recarga y límite máximo)." + toneNote;
        }
        if (containsAny(q, "horno", "oven", "fume", "embudo", "humos", "ceniza", "aliento", "exhale")) {
            return "Horno de Brujas (Witches' Oven) y Embudos de Humos (Fume Funnels): quema troncos/saplings con tarros de arcilla para sacar humos mágicos (Aliento de la Diosa, Exhalación de Horned One, Olor de Pureza, Destello, etc.). Los embudos laterales suben mucho la probabilidad." + toneNote;
        }
        if (containsAny(q, "destileria", "distillery", "alambique")) {
            return "Destilería: alimentada por energía del Altar cercano, refina humos mágicos en esencias puras (Piedra Lunar, Lengua de Perro, Alma, etc.) usando tarros de arcilla." + toneNote;
        }
        if (containsAny(q, "kettle", "caldero", "marmita", "brew of sleeping", "mutandis")) {
            return "Caldero (Kettle / Cauldron): hierve agua, añade energía de Altar y arroja ingredientes en orden. Sirve para Mutandis (mutar plantas/mobs), Brebaje del Sueño (entrar al Spirit World) y pociones personalizadas con Dispersals." + toneNote;
        }
        if (containsAny(q, "spirit world", "mundo espiritual", "pesadilla", "nightmare", "cotton", "algodon", "aguja helada", "icy needle", "mellifluous")) {
            return "Spirit World (Mundo de los Sueños): se entra con Brew of Sleeping. Para salir sin morir usa Icy Needle; si llevas un Dream Weaver evitas pesadillas. Allí recoges Disturbed Cotton y Wispy Cotton." + toneNote;
        }
        if (containsAny(q, "tiza", "chalk", "circulo ritual", "otherwhere chalk", "infernal chalk", "golden chalk")) {
            return "Tizas rituales: Tiza Dorada es el corazón (centro), Blanca para rituales comunes, Roja/Infernal para demonios y maldiciones, Púrpura/Otherwhere para portales y teletransporte. Círculos 7×7 (pequeño), 11×11 (mediano) y 15×15 (grande)." + toneNote;
        }
        if (containsAny(q, "mandragora", "mandrake", "belladona", "belladonna", "artichoke", "snowbell", "wolfsbane", "ajo", "garlic", "spanish moss", "ember moss", "glint weed", "ent", "treefyd", "critter snare")) {
            return "Flora clásica de Witchery: obtén Mandrágora, Belladona, Alcachofa de Agua, Campanilla de Nieve y Acónito mutando plantas con Mutandis. Cuidado al arrancar Mandrágora de día (grita); el Musgo de Brasas y Glint Weed arden/iluminan, y los Ents o Treefyds son peligrosos guardianes." + toneNote;
        }
        if (containsAny(q, "lilith", "huntsman", "ciervo", "cazador", "death", "muerte", "binky", "torment", "leonard", "mog", "gulg", "boss", "jefe")) {
            return "Jefes de Witchery: Lilith (vampiros), Horned Huntsman (Cacería Salvaje / licántropos), la Muerte y su caballo Binky (con guadaña y túnica), Lord of Torment (dimensión Torment), Maître Léonard (Urna Infernal) y los hermanos Mog y Gulg (Koboldite). ¿Cuál osas desafiar?" + toneNote;
        }
        if (containsAny(q, "bloody mary", "doppelganger", "mansion espejo", "espejo magico", "mirror")) {
            return "Espejos de Witchery: úsalos para entrar a la dimensión del espejo, invocar reflejos (Bloody Mary) o viajar entre portales con Polvo Flu, Trasladores (Portkey) o mi Mortero Volador." + toneNote;
        }
        if (containsAny(q, "vudu", "poppet", "taglock", "muneco")) {
            return "Kit Taglock + Muñeco Vudú (Poppet): recoge esencia de una criatura o jugador (o de su cama) y átala a un poppet de protección (muerte, fuego, hambre, agua, caída) o de maldición (daño/vampirismo). No lo dejes al alcance de tus enemigos..." + toneNote;
        }
        if (containsAny(q, "tarot", "carta", "suerte", "fortuna")) {
            return "Mazo de Tarot: lecturas arcanas que revelan presagios y otorgan bendiciones o advertencias según tu destino." + toneNote;
        }
        if (containsAny(q, "boline", "cosecha", "rosa", "moon rose", "sun rose", "grave rose", "banshee", "hecate")) {
            return "Usa el Boline para cosechar hierbas y las 5 flores místicas (Rosa Lunar, Solar, de Tumba, de Banshee y Lágrimas de Hécate) intactas." + toneNote;
        }
        if (containsAny(q, "koboldite", "hobgoblin")) {
            return "Koboldite: mineral que extraen los hobgoblins mineros (y dropped por Mog/Gulg). Sirve para herramientas, reliquias y armaduras arcanas." + toneNote;
        }
        if (containsAny(q, "flauta", "hamelin", "pied")) {
            return "Flauta de Hueso (Flautista de Hamelín): encanta y atrae a las criaturas cercanas con su melodía." + toneNote;
        }
        if (containsAny(q, "dorian", "retrato", "cuadro")) {
            return "Retrato de Dorian Gray: desvía el peso del daño y la corrupción al lienzo mientras siga intacto." + toneNote;
        }
        if (containsAny(q, "tome", "unseen", "lovecraft", "vacio", "tomo")) {
            return "Tomo de lo Invisible: reliquia de Espíritu Tier 4 inspirada en horror cósmico. ¿Seguro que quieres mirar lo que hay detrás del velo?" + toneNote;
        }
        if (containsAny(q, "inquisidor", "ballesta", "capa", "sello inquisidor")) {
            return "Inquisición: Sello (orden 1–10), Capa (resiste magia hostil) y Ballesta (+65% daño contra brujas y no-muertos)." + toneNote;
        }
        if (containsAny(q, "cuerno", "wild hunt", "caceria", "caliz", "penumbra")) {
            return "Reliquias Góticas: Cáliz de Penumbra de Lilith (vampiros) y Cuerno de la Cacería Salvaje (licántropos / Wild Hunt)." + toneNote;
        }
        if (containsAny(q, "costura", "hilo", "rueca", "spinning", "sastreria")) {
            return "Rueca (Spinning Wheel) + Hilo Arcano: cose encantamientos en tu ropa (como bolsillo alquímico para ahorrar frascos)." + toneNote;
        }
        if (containsAny(q, "buho", "correo", "owlery", "moneda", "obolo", "corona", "plata", "comerciante", "economia")) {
            return "Economía de Bruja: Óbolos Lunares, Monedas de Plata y Coronas de Sangre. Usa la Percha de Búhos, el Pergamino de Pedido y al Mercader Oculto." + toneNote;
        }
        if (containsAny(q, "bolsa", "zurron", "satchel", "pouch", "void locket")) {
            return "Almacenamiento arcano: Bolsa de Boticario, Zurrón Sin Fondo y Relicario del Vacío." + toneNote;
        }
        if (containsAny(q, "escoba", "mortero", "floo", "flu", "traslador", "portkey")) {
            return "Viaje mágico: Escoba Encantada, Mortero Volador (mi favorito), Polvo Flu en chimenea y Trasladores (Portkey)." + toneNote;
        }
        if (containsAny(q, "escritorio", "herbolaria", "mesa", "atril", "lectern", "mecedora", "campana", "estante", "perchero")) {
            return "Estaciones del santuario: el Escritorio de Herbolaria es mesa de crafteo; además tienes Atril del Grimorio, Mecedora, Campanas Espirituales, Estante de Pociones, Tarro de Boticario y Soporte de Escobas." + toneNote;
        }
        if (containsAny(q, "horrocrux", "inmortal", "alma escindida", "relicario")) {
            return "Rito del Horrocrux (noche, círculo grande): Estrella del Nether + Tótem → relicario físico de 3 cargas. ¿Seguro que quieres partir tu alma solo para temer menos a la muerte?" + toneNote;
        }
        if (containsAny(q, "vampiro", "sangre", "murcielago")) {
            return "Senda Vampiro: Rito de la Sangre Inmortal (noche: bloque de redstone + lágrima de ghast + peto de oro). ¿Te tienta la eternidad... aunque el sol te odie?" + toneNote;
        }
        if (containsAny(q, "licantropo", "lobo", "werewolf", "luna")) {
            return "Senda Licántropo: Rito de la Luna de Sangre (noche: hueso + cordero + redstone). Usa /werewolf guia. ¿Puedes dominar a la bestia o te dominará ella?" + toneNote;
        }
        if (containsAny(q, "animago", "forma", "ciervo", "gato", "salamandra", "sabueso")) {
            return "Senda Animaga: tus afinidades deciden tu forma (Tormenta/Espíritu→Búho, Sombra→Gato, Naturaleza→Ciervo, Escarcha→Sabueso, Llama→Salamandra). Pulsa 'V'." + toneNote;
        }
        if (containsAny(q, "blanco", "auror", "purificar", "llama blanca")) {
            return "Brujo Blanco / Auror: Rito de la Llama Blanca (manzana dorada + amatista + leche). Purifica otra senda o conságrate (/auror guia)." + toneNote;
        }
        if (containsAny(q, "tenebroso", "oscuro", "morsmordre", "imperio", "crucio")) {
            return "Brujo Tenebroso: Rito del Juramento Tenebroso (noche: calavera wither + redstone + hueso). Comandos: /tenebroso guia, /imperio, /crucio. ¿Buscas poder o respeto? No siempre son lo mismo." + toneNote;
        }
        if (containsAny(q, "espiritu", "spirit", "astral", "ectoplasma", "velo")) {
            return "Senda Espiritual: Rito de Trascendencia del Velo (noche: arena de almas + amatista + membrana fantasma). Nivel 8+ abre la Bóveda del Vacío." + toneNote;
        }
        if (containsAny(q, "brebaje", "pocion", "frasco", "dispersal", "chain", "mantle")) {
            return "Frasco de Brebaje: Shift+Clic derecho cambia Dispersal (Chain, Mantle, Spirit) y entre 34 efectos (20 estados + 14 BrewAction)." + toneNote;
        }
        if (containsAny(q, "infusion", "golem", "escarcha", "frost", "baba yaga", "poder")) {
            return "Infusión actual: " + data.getInfusionType() + " (" + Math.round(data.getInfusionEnergy()) + "/" + Math.round(data.getMaxInfusionEnergy())
                    + "). Escarcha≥45 + agachado+golpe = pulso gélido; 'overworld' + agachado+golpe = embate Gólem; 'nature_baba_yaga' regenera energía lejos del altar." + toneNote;
        }
        if (containsAny(q, "aquelarre", "hermana", "coven", "contrato", "tarea", "semanal")) {
            CovenTask task = CovenTaskManager.get(data.getActiveCovenTaskId());
            return "Hermanas: " + data.getRecruitedCovenCount() + "/6 | Contratos: " + data.getCovenTasksCompleted() + ". "
                    + (task != null ? "Activo: '" + task.getTitle() + "' — " + task.getDescription()
                    : "Pide un contrato en 'Aquelarre'. Usa el Faro del Sabbat (miel + esmeralda) para invocar hermanas.") + toneNote;
        }
        if (containsAny(q, "familiar", "mascota", "pet")) {
            return (data.getFamiliarType().isEmpty()
                    ? "Sin familiar aún. Usa el Talismán de Familiar o /pet bind sobre Gato, Sapo, Búho o Lobo."
                    : "Familiar: " + data.getFamiliarName() + " (" + data.getFamiliarType() + ", Nvl " + data.getFamiliarLevel()
                    + "/10). Órdenes: /pet follow, stay, attack, summon, pocket.") + toneNote;
        }
        if (containsAny(q, "santuario", "sueno", "shrine", "dream")) {
            return "Santuario de los Sueños: altar 5×5 de cuarzo con rosas lunares, amatista y perlas astrales (/dreamshrine)." + toneNote;
        }
        if (containsAny(q, "afinidad", "afinidades", "elemento")) {
            String top = Arrays.stream(Affinity.values())
                    .max(Comparator.comparingDouble(data::getAffinity))
                    .map(a -> Component.translatable(a.getTranslationKey()).getString() + " (" + Math.round(data.getAffinity(a)) + ")")
                    .orElse("Ninguna");
            return "Tu afinidad más fuerte es " + top + ". Moldea tu forma Animaga y desbloquea poderes como Escarcha (≥45)." + toneNote;
        }
        if (containsAny(q, "hechizo", "simbologia", "rama mistica", "trazo", "varita", "spells")) {
            return "Hay " + SymbologyRegistry.all().size() + " hechizos. Usa /spells o dime el nombre exacto (ej: 'expelliarmus', 'glacius', 'lumos')." + toneNote;
        }
        if (containsAny(q, "ritual", "circulo", "vela")) {
            return "Hay " + RiteRegistry.all().size() + " rituales en el addon (más los clásicos de Witchery con tizas). Ahora es "
                    + (isNight ? "NOCHE (listo para rituales oscuros)." : "DÍA (espera la noche para rituales lunares/oscuros).") + toneNote;
        }
        if (containsAny(q, "senda", "path", "elegir")) {
            return "6 Sendas en 3 ejes: Animago vs Espiritual | Vampiro vs Licántropo | Brujo Blanco vs Tenebroso. Pregúntame por cualquiera." + toneNote;
        }

        // Open-ended fallback passes live context to the LLM (no refusal!)
        return adviseNextStep(player, data, isNight) + toneNote;
    }

    private static String adviseNextStep(ServerPlayer player, IPlayerMagicData data, boolean isNight) {
        int ch = computeChapterNumber(data);
        StringBuilder sb = new StringBuilder("Cap. ").append(toRoman(ch)).append(" (Nvl ").append(data.getMagicLevel())
                .append(", Favor ").append(getFavor(player)).append("/100, ").append(isNight ? "noche" : "día").append("): ");

        if ("none".equalsIgnoreCase(data.getInfusionType())) {
            sb.append("sintoniza primero tu Infusión del Alma (Mano de Bruja + Shift+Clic der. en Vela Ritual). ");
        } else if (data.getSkillPoints() > 0) {
            sb.append("tienes ").append(data.getSkillPoints()).append(" punto(s) sin gastar en 'Vocaciones'. ");
        } else if (data.getPrimarySpecialty() == null) {
            sb.append("elige tu Especialidad en 'Vocaciones'. ");
        } else if (data.getMajorPath() == MajorPath.NONE) {
            sb.append("cuando quieras dar el siguiente paso, jura una Senda Mayor en 'Sendas'. ");
        } else if (data.getRecruitedCovenCount() < 2) {
            sb.append("reúne 2 hermanas con el Faro del Sabbat (miel + esmeralda). ");
        } else if (data.getCompletedWonders().size() < 7) {
            sb.append("llevas ").append(data.getCompletedWonders().size()).append("/7 Hitos Arcanos. ");
        } else {
            sb.append("domina tus hechizos de Simbología y lidera tu Aquelarre. ");
        }
        if (data.getFamiliarType().isEmpty()) {
            sb.append("Además, vincula un familiar (/pet bind).");
        }
        return sb.toString().trim();
    }

    private static String explainBranch(IPlayerMagicData data, MagicBranch branch) {
        int rank = data.getBranchRank(branch);
        String nodes = SkillRegistry.byBranch(branch).stream()
                .map(n -> (data.hasSkill(n.id()) ? "✔" : "○") + Component.translatable(n.getTranslationKey()).getString())
                .collect(Collectors.joining(", "));
        return Component.translatable(branch.getTranslationKey()).getString() + " (Rango " + rank + "/10): "
                + Component.translatable(branch.getDescriptionKey()).getString() + " Nodos: " + nodes + ".";
    }

    private static String explainWonders(IPlayerMagicData data, String q) {
        if (q.contains("telekinesis")) return "I. Telekinesis: Rito de la Tierra Prometida (semillas + polvo de hueso + miel).";
        if (q.contains("concilium")) return "II. Concilium: Rito del Ladrón de Almas (ojo fermentado + membrana fantasma, noche).";
        if (q.contains("thermokinesis")) return "III. Thermokinesis: Rito de Aniquilación Primordial (vara blaze + crema magma + pólvora).";
        if (q.contains("descensum")) return "IV. Descensum: Beso del Dementor (arena de almas + hielo azul + lágrima ghast, noche).";
        if (q.contains("vitalum")) return "V. Vitalum Vitalis: Rito del Horrocrux (estrella wither + tótem, noche).";
        if (q.contains("transmut")) return "VI. Transmutation: Piedra Filosofal (diamante + bloque oro + aliento dragón).";
        if (q.contains("divin")) return "VII. Divination: Rito de Legeremancia (perla ender + saco de tinta brillante).";
        long done = data.getCompletedWonders().size();
        String missing = Arrays.stream(SevenWonder.values())
                .filter(w -> !data.hasCompletedWonder(w.getKey()))
                .map(SevenWonder::getDisplayTitle)
                .collect(Collectors.joining(", "));
        return "Hitos Arcanos: " + done + "/7."
                + (missing.isEmpty() ? " ¡Los dominas todos!" : " Faltan: " + missing + ".");
    }

    private static String formatRite(ExpansionRite rite, boolean isNight) {
        String items = rite.sacrificeItems().stream()
                .map(Item::getDescription)
                .map(Component::getString)
                .collect(Collectors.joining(" + "));
        String timeNote = rite.requiresNight()
                ? (isNight ? "de noche — ¡ahora puedes hacerlo!" : "de noche — espera a que anochezca")
                : "día o noche";
        return "Ritual '" + rite.displayName() + "' (" + timeNote + ", patrón: " + rite.pattern().getId()
                + "). Ofrendas: " + items + ".";
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    private static String normalize(String input) {
        if (input == null) return "";
        String lower = input.toLowerCase(Locale.ROOT).trim();
        String nfd = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return nfd.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    private static String toRoman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            default -> "V";
        };
    }
}
