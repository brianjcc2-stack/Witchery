package com.brianchirinos.witcheryexpansion.alchemy;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.block.ApothecaryBlockEntity;
import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.block.RitualFocusCandleBlock;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.entity.ModEntities;
import com.brianchirinos.witcheryexpansion.entity.OccultMerchantEntity;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import com.brianchirinos.witcheryexpansion.item.WitchCoinItem;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Implements:
 * 1. Guided Herbal Mutation on HERBALIST_DESK (zero RNG, pulls reagents from nearby Apothecary Jars).
 * 2. Balanced Sympathetic Cauldron Transmutation (strictly 3:1 horizontal organic conversion + 3-use Sludge cap, ZERO ores/diamonds).
 * 3. Kettle Herbal Tisanes (20-min soothing cabin teas) & Brazier Sanctuary Incense.
 * 4. Ritual summoning of Occult Merchants (Skull Candle at night -> Nocturnal Peddler; Ritual Candle + Book -> Village Apothecary; Gold + Pickaxe -> Goblin Trader).
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class GuidedHerbologyAndAlchemyEvents {
    private static final Map<Long, Integer> CAULDRON_SLUDGE = new HashMap<>();

    private GuidedHerbologyAndAlchemyEvents() {
    }

    public static boolean performGuidedDeskMutation(ServerLevel level, BlockPos deskPos, Player player) {
        if (!(level.getBlockEntity(deskPos) instanceof ApothecaryBlockEntity desk)) return false;

        // Inspect desk slots (or player offhand) for Base Plant + Symbolic Catalyst
        for (int i = 0; i < desk.getContainerSize(); i++) {
            ItemStack s = desk.getItem(i);
            if (s.isEmpty()) continue;

            ItemStack result = matchGuidedMutation(level, deskPos, desk, s);
            if (!result.isEmpty()) {
                s.shrink(1);
                desk.setChanged();
                level.addFreshEntity(new ItemEntity(level, deskPos.getX() + 0.5, deskPos.getY() + 1.1, deskPos.getZ() + 0.5, result));
                level.playSound(null, deskPos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.9f, 1.25f);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, deskPos.getX() + 0.5, deskPos.getY() + 1.0, deskPos.getZ() + 0.5, 16, 0.35, 0.25, 0.35, 0.03);
                if (player instanceof ServerPlayer sp) {
                    MagicDataProvider.get(sp).ifPresent(d -> {
                        d.addXp(18f, MagicBranch.HERBOLOGY);
                        ModNetwork.syncToClient(sp);
                    });
                }
                player.displayClientMessage(Component.literal("🌿 Mutación Guiada completada: ").withStyle(ChatFormatting.GREEN)
                        .append(result.getHoverName()), true);
                return true;
            }
        }

        player.displayClientMessage(Component.literal("Coloca una planta base + catalizador simbólico en la Mesa de Herbolaria (o en un Tarro del Boticario cercano) y corta con el Boline.")
                .withStyle(ChatFormatting.YELLOW), true);
        return false;
    }

    private static ItemStack matchGuidedMutation(ServerLevel level, BlockPos deskPos, ApothecaryBlockEntity desk, ItemStack base) {
        boolean isFlowerOrSapling = base.is(ItemTags.FLOWERS) || base.is(ItemTags.SAPLINGS) || base.is(Items.VINE);
        if (!isFlowerOrSapling) return ItemStack.EMPTY;

        if (consumeCatalystFromDeskOrJars(level, deskPos, desk, Items.SNOWBALL, Items.ICE, Items.PACKED_ICE)) {
            return new ItemStack(ModBlocks.MOON_ROSE.get(), 1);
        }
        if (consumeCatalystFromDeskOrJars(level, deskPos, desk, Items.BLAZE_POWDER, Items.MAGMA_CREAM, Items.FIRE_CHARGE)) {
            return base.is(Items.VINE) ? WitcheryCompat.createResolvedStack(2, Items.VINE, "witchery:ember_moss") : new ItemStack(ModBlocks.SUN_ROSE.get(), 1);
        }
        if (consumeCatalystFromDeskOrJars(level, deskPos, desk, Items.LILY_PAD, Items.KELP, Items.SEAGRASS)) {
            return WitcheryCompat.createResolvedStack(2, Items.VINE, "witchery:spanish_moss");
        }
        if (consumeCatalystFromDeskOrJars(level, deskPos, desk, Items.BONE, Items.ROTTEN_FLESH)) {
            return new ItemStack(ModBlocks.GRAVE_ROSE.get(), 1);
        }
        if (consumeCatalystFromDeskOrJars(level, deskPos, desk, Items.AMETHYST_SHARD, Items.PHANTOM_MEMBRANE)) {
            return new ItemStack(ModBlocks.BANSHEE_ROSE.get(), 1);
        }
        if (consumeCatalystFromDeskOrJars(level, deskPos, desk, Items.GHAST_TEAR, Items.PRISMARINE_CRYSTALS)) {
            return new ItemStack(ModBlocks.HECATES_TEARS.get(), 1);
        }
        return ItemStack.EMPTY;
    }

    public static boolean consumeCatalystFromDeskOrJars(ServerLevel level, BlockPos center, ApothecaryBlockEntity desk, Item... candidates) {
        // 1. Check desk first
        for (int i = 0; i < desk.getContainerSize(); i++) {
            ItemStack slot = desk.getItem(i);
            for (Item c : candidates) {
                if (!slot.isEmpty() && slot.is(c)) {
                    slot.shrink(1);
                    desk.setChanged();
                    return true;
                }
            }
        }
        // 2. Auto-pull from nearby Apothecary Jars within 3 blocks!
        for (BlockPos bp : BlockPos.betweenClosed(center.offset(-3, -1, -3), center.offset(3, 2, 3))) {
            if (bp.equals(center)) continue;
            if (level.getBlockState(bp).is(ModBlocks.APOTHECARY_JAR.get())
                    && level.getBlockEntity(bp) instanceof ApothecaryBlockEntity jar) {
                for (int i = 0; i < jar.getContainerSize(); i++) {
                    ItemStack slot = jar.getItem(i);
                    for (Item c : candidates) {
                        if (!slot.isEmpty() && slot.is(c)) {
                            slot.shrink(1);
                            jar.setChanged();
                            level.sendParticles(ParticleTypes.ENCHANT, bp.getX() + 0.5, bp.getY() + 0.8, bp.getZ() + 0.5, 6, 0.1, 0.1, 0.1, 0.2);
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        Player player = event.getEntity();
        ItemStack held = player.getMainHandItem();

        // 1. Summoning Occult Merchants via Ritual Candles (so players never have to wander 15,000 blocks!)
        if (state.is(ModBlocks.SKULL_CANDLE.get()) && state.getValue(RitualFocusCandleBlock.LIT)) {
            if (held.getItem() instanceof WitchCoinItem || held.is(Items.EMERALD)) {
                if (!level.isClientSide && level instanceof ServerLevel sl) {
                    if (sl.isDay()) {
                        player.displayClientMessage(Component.literal("El Buhonero Nocturno solo acude al llamado bajo el manto de la noche.")
                                .withStyle(ChatFormatting.DARK_PURPLE), true);
                    } else if (sl.getEntitiesOfClass(OccultMerchantEntity.class, new AABB(pos).inflate(24.0)).size() < 3) {
                        if (!player.getAbilities().instabuild) held.shrink(1);
                        OccultMerchantEntity merchant = ModEntities.OCCULT_MERCHANT.get().create(sl);
                        if (merchant != null) {
                            int role = player.isShiftKeyDown()
                                    ? OccultMerchantEntity.ROLE_SHADOW_SMUGGLER
                                    : OccultMerchantEntity.ROLE_NOCTURNAL_PEDDLER;
                            merchant.setMerchantRole(role);
                            merchant.moveTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5, player.getYRot() + 180f, 0f);
                            sl.addFreshEntity(merchant);
                            sl.sendParticles(ParticleTypes.WITCH, merchant.getX(), merchant.getY() + 1.0, merchant.getZ(), 30, 0.4, 0.6, 0.4, 0.05);
                            sl.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.8f, 0.7f);
                            player.displayClientMessage(Component.literal("✦ Un mercader encapuchado emerge de las sombras de la vela...")
                                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                        }
                    }
                }
                event.setCanceled(true);
                return;
            }
        }

        if (WitcheryCompat.isWitchChalkOrCandle(state)
                && (!(state.getBlock() instanceof RitualFocusCandleBlock) || state.getValue(RitualFocusCandleBlock.LIT))) {
            if (held.is(Items.BOOK) || held.is(Items.GOLD_INGOT)) {
                if (!level.isClientSide && level instanceof ServerLevel sl
                        && sl.getEntitiesOfClass(OccultMerchantEntity.class, new AABB(pos).inflate(24.0)).size() < 3) {
                    boolean goblin = held.is(Items.GOLD_INGOT);
                    if (!player.getAbilities().instabuild) held.shrink(1);
                    OccultMerchantEntity merchant = ModEntities.OCCULT_MERCHANT.get().create(sl);
                    if (merchant != null) {
                        merchant.setMerchantRole(goblin ? OccultMerchantEntity.ROLE_GOBLIN_TRADER : OccultMerchantEntity.ROLE_VILLAGE_APOTHECARY);
                        merchant.moveTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5, 0f, 0f);
                        sl.addFreshEntity(merchant);
                        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, merchant.getX(), merchant.getY() + 1.0, merchant.getZ(), 20, 0.4, 0.6, 0.4, 0.05);
                        player.displayClientMessage(Component.literal(goblin
                                        ? "⛏ ¡Un Cambista y Capataz Hobgoblin ha acudido al brillo del oro!"
                                        : "⚗ ¡La Boticaria del Aquelarre ha instalado su puesto!")
                                .withStyle(ChatFormatting.GREEN), true);
                    }
                }
                event.setCanceled(true);
                return;
            }
        }

        // 2. Sanctuary Brazier Incense (Lit Campfire / Soul Campfire + Mystic Roses)
        if ((state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)) && state.getValue(CampfireBlock.LIT)) {
            if (held.is(ModBlocks.MOON_ROSE.get().asItem()) || held.is(ModBlocks.SUN_ROSE.get().asItem())
                    || held.is(ModBlocks.BANSHEE_ROSE.get().asItem())) {
                if (!level.isClientSide && level instanceof ServerLevel sl) {
                    Item used = held.getItem();
                    if (!player.getAbilities().instabuild) held.shrink(1);
                    applyBrazierIncense(sl, pos, used);
                }
                event.setCanceled(true);
                return;
            }
        }

        // 3. Heated Water Cauldron (vanilla OR native Witchery cauldron!): Balanced 3:1 Sympathetic Transmutation & Custom Brews
        if (WitcheryCompat.isWitchCauldron(state) && (isCauldronHeated(level, pos) || !state.is(Blocks.WATER_CAULDRON))) {
            if (!level.isClientSide && level instanceof ServerLevel sl) {
                if (handleBalancedCauldronInteraction(sl, pos, state, player, held)) {
                    event.setCanceled(true);
                }
            }
        }
    }

    private static void applyBrazierIncense(ServerLevel sl, BlockPos pos, Item herb) {
        sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 25, 0.4, 0.6, 0.4, 0.02);
        sl.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 1.4f);
        List<ServerPlayer> allies = sl.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(24.0));

        if (herb == ModBlocks.BANSHEE_ROSE.get().asItem()) {
            // Repel undead/monsters in 24 blocks
            for (Monster m : sl.getEntitiesOfClass(Monster.class, new AABB(pos).inflate(24.0))) {
                m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1200, 1));
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 1200, 0));
            }
            for (ServerPlayer p : allies) {
                p.displayClientMessage(Component.literal("🔥 Sahumerio de Santuario: El humo debilita y revela monstruos en 24 bloques.")
                        .withStyle(ChatFormatting.AQUA), true);
            }
        } else if (herb == ModBlocks.MOON_ROSE.get().asItem()) {
            for (ServerPlayer p : allies) {
                MagicDataProvider.get(p).ifPresent(d -> {
                    d.addInfusionEnergy(65f);
                    ModNetwork.syncToClient(p);
                });
                p.addEffect(new MobEffectInstance(ModEffects.SPECTRAL_SIGHT.get(), 6000, 0));
                p.displayClientMessage(Component.literal("🔥 Incienso Lunar: Calma el velo onírico y restaura +65 de energía de Infusión.")
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        } else {
            for (ServerPlayer p : allies) {
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 3600, 0));
                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000, 0));
                p.displayClientMessage(Component.literal("🔥 Sahumerio Solar: Bendice el hogar con vigor cálido (5 min).")
                        .withStyle(ChatFormatting.GOLD), true);
            }
        }
    }

    private static boolean isCauldronHeated(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(Blocks.FIRE) || below.is(Blocks.SOUL_FIRE)
                || below.is(Blocks.CAMPFIRE) || below.is(Blocks.SOUL_CAMPFIRE)
                || below.is(Blocks.LAVA) || below.is(Blocks.MAGMA_BLOCK)
                || (below.getBlock() instanceof RitualFocusCandleBlock && below.getValue(RitualFocusCandleBlock.LIT));
    }

    private static boolean handleBalancedCauldronInteraction(ServerLevel sl, BlockPos pos, BlockState state, Player player, ItemStack held) {
        long key = pos.asLong();
        int sludge = CAULDRON_SLUDGE.getOrDefault(key, 0);

        // Purify saturated Cauldron Sludge with Charcoal / Calcite / Bone Meal
        if (sludge >= 3 && (held.is(Items.CHARCOAL) || held.is(Items.CALCITE) || held.is(Items.BONE_MEAL))) {
            if (!player.getAbilities().instabuild) held.shrink(1);
            CAULDRON_SLUDGE.put(key, 0);
            sl.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.9f, 1.3f);
            sl.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 20, 0.25, 0.1, 0.25, 0.05);
            player.displayClientMessage(Component.literal("⚗ El Lodo Alquímico ha sido purificado. El caldero vuelve a estar cristalino.")
                    .withStyle(ChatFormatting.AQUA), true);
            return true;
        }

        // Kettle Tisane brewing: Honey Bottle in heated cauldron with offhand flower -> 20-min Witch Tisane!
        if (held.is(Items.HONEY_BOTTLE) && player.getOffhandItem().is(ItemTags.FLOWERS)) {
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
                player.getOffhandItem().shrink(1);
            }
            LayeredCauldronBlock.lowerFillLevel(state, sl, pos);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 12000, 0));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 24000, 1));
            MagicDataProvider.get(player).ifPresent(d -> d.addInfusionEnergy(80f));
            sl.playSound(null, pos, SoundEvents.HONEY_DRINK, SoundSource.PLAYERS, 1.0f, 1.1f);
            player.displayClientMessage(Component.literal("🍵 Tisana de la Tetera Bruja: 20 minutos de confort hogareño y claridad espiritual.")
                    .withStyle(ChatFormatting.GOLD), true);
            return true;
        }

        // Custom Cauldron Brews: Glass Bottle (main hand) + Symbolic Catalyst (offhand) -> CustomBrewFlaskItem
        if (held.is(Items.GLASS_BOTTLE) && !player.getOffhandItem().isEmpty()) {
            String brewEffectId = matchCauldronBrewCatalyst(player.getOffhandItem());
            if (brewEffectId != null) {
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                    player.getOffhandItem().shrink(1);
                }
                if (state.is(Blocks.WATER_CAULDRON)) {
                    LayeredCauldronBlock.lowerFillLevel(state, sl, pos);
                }
                ItemStack flask = new ItemStack(ModItems.CUSTOM_BREW_FLASK.get());
                flask.getOrCreateTag().putString("Dispersal", "chain");
                flask.getOrCreateTag().putString("BrewEffect", WitcheryExpansion.MOD_ID + ":" + brewEffectId);
                if (!player.getInventory().add(flask)) {
                    sl.addFreshEntity(new ItemEntity(sl, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, flask));
                }
                sl.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.9f, 1.15f);
                sl.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 18, 0.25, 0.2, 0.25, 0.04);
                MagicDataProvider.get(player).ifPresent(d -> {
                    d.addXp(12f, MagicBranch.ALCHEMY);
                    if (player instanceof ServerPlayer sp) ModNetwork.syncToClient(sp);
                });
                player.displayClientMessage(Component.literal("⚗ Brebaje preparado en el Caldero: ")
                        .withStyle(ChatFormatting.LIGHT_PURPLE)
                        .append(Component.translatable("effect.witchery_expansion." + brewEffectId)), true);
                return true;
            }
        }

        // Strictly Balanced 3:1 Organic/Botanical Transmutation (NO ORES/DIAMONDS/GOLD!)
        ItemStack offhand = player.getOffhandItem();
        ItemStack transmuted = ItemStack.EMPTY;
        if (held.is(Items.VINE) && held.getCount() >= 3 && offhand.is(Items.BLAZE_POWDER)) {
            transmuted = WitcheryCompat.createResolvedStack(1, Items.VINE, "witchery:ember_moss");
        } else if (held.is(Items.VINE) && held.getCount() >= 3 && (offhand.is(Items.KELP) || offhand.is(Items.LILY_PAD))) {
            transmuted = WitcheryCompat.createResolvedStack(1, Items.VINE, "witchery:spanish_moss");
        } else if (held.is(Items.ROTTEN_FLESH) && held.getCount() >= 4 && offhand.is(Items.FERMENTED_SPIDER_EYE)) {
            transmuted = WitcheryCompat.createResolvedStack(1, Items.RABBIT_FOOT, "witchery:toe_of_frog");
        } else if (held.is(Items.LEATHER) && held.getCount() >= 3 && offhand.is(Items.AMETHYST_SHARD)) {
            transmuted = WitcheryCompat.createResolvedStack(1, Items.PHANTOM_MEMBRANE, "witchery:wool_of_bat");
        } else if (held.is(Items.BONE) && held.getCount() >= 4 && offhand.is(Items.SPIDER_EYE)) {
            transmuted = WitcheryCompat.createResolvedStack(1, Items.BONE_MEAL, "witchery:tongue_of_dog");
        }

        if (!transmuted.isEmpty()) {
            if (sludge >= 3) {
                player.displayClientMessage(Component.literal("⚠ El caldero está saturado de Lodo Alquímico (3/3). Purifícalo con Carbón Vegetal o Calcita.")
                        .withStyle(ChatFormatting.RED), true);
                return true;
            }
            int costCount = (held.is(Items.ROTTEN_FLESH) || held.is(Items.BONE)) ? 4 : 3;
            if (!player.getAbilities().instabuild) {
                held.shrink(costCount);
                offhand.shrink(1);
            }
            CAULDRON_SLUDGE.put(key, sludge + 1);
            sl.addFreshEntity(new ItemEntity(sl, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, transmuted));
            sl.playSound(null, pos, SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.BLOCKS, 0.8f, 1.2f);
            sl.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 16, 0.25, 0.2, 0.25, 0.04);
            player.displayClientMessage(Component.literal("⚗ Transmutación Simpática (Saturación " + (sludge + 1) + "/3): ")
                            .withStyle(ChatFormatting.LIGHT_PURPLE).append(transmuted.getHoverName()), true);
            return true;
        }
        return false;
    }

    private static String matchCauldronBrewCatalyst(ItemStack stack) {
        Item item = stack.getItem();
        // Native Witchery herb/fume aliases accepted seamlessly!
        String wp = WitcheryCompat.getItemPath(stack);
        if (wp.contains("belladonna")) return "cursed_wound";
        if (wp.contains("mandrake")) return "bell_curse";
        if (wp.contains("water_artichoke") || wp.contains("artichoke")) return "water_strider";
        if (wp.contains("wolfsbane")) return "creature_truce";
        if (wp.contains("breath_of_the_goddess")) return "easy_glide";
        if (wp.contains("reek_of_misfortune")) return "delayed_hex";
        if (wp.contains("odour_of_purity")) return "safe_feast";
        if (wp.contains("exhale_of_the_horned_one")) return "step_up";
        if (wp.contains("spectral_dust")) return "mist_escape";
        if (wp.contains("toe_of_frog")) return "bouncy_world";
        if (wp.contains("wool_of_bat")) return "shadow_glide";
        if (wp.contains("tongue_of_dog")) return "instant_tame";
        if (wp.contains("ender_dew")) return "shadow_blink";

        if (item == Items.GOLDEN_APPLE) return "creature_truce";
        if (item == Items.LILY_PAD) return "water_strider";
        if (item == Items.MAGMA_CREAM) return "cool_feet";
        if (item == Items.HOPPER) return "auto_pickup";
        if (item == Items.GOAT_HORN) return "step_up";
        if (item == Items.FEATHER) return "easy_glide";
        if (item == Items.WHEAT) return "feather_crops";
        if (item == Items.ROTTEN_FLESH) return "safe_feast";
        if (item == Items.LAPIS_LAZULI) return "insight_sip";
        if (item == Items.EXPERIENCE_BOTTLE) return "pocket_mend";
        if (item == Items.CACTUS) return "damage_echo";
        if (item == Items.INK_SAC) return "shadow_glide";
        if (item == Items.PRISMARINE_SHARD) return "fast_swim";
        if (item == Items.SCAFFOLDING) return "builder_reach";
        if (item == Items.WITHER_ROSE) return "cursed_wound";
        if (item == Items.GUNPOWDER) return "delayed_hex";
        if (item == Items.PHANTOM_MEMBRANE) return "mist_escape";
        if (item == Items.SLIME_BALL) return "bouncy_world";
        if (item == Items.IRON_INGOT) return "lead_weight";
        if (item == Items.ENDER_PEARL) return "shadow_blink";
        if (item == Items.GLOWSTONE_DUST) return "glow_aura";
        if (item == Items.RABBIT_FOOT) return "double_jump";
        if (item == Items.COBBLESTONE) return "stone_statue";
        if (item == Items.CLOCK) return "recall_sip";
        if (item == Items.GLOW_INK_SAC) return "ink_splash";
        if (item == Items.AMETHYST_SHARD) return "phantom_strike";
        if (item == Items.HONEYCOMB) return "sticky_hands";
        if (item == Items.SPIDER_EYE) return "heat_vision";
        if (item == Items.BELL) return "bell_curse";
        if (item == Items.SAND) return "soft_dig";
        if (item == Items.SHIELD) return "magnetic_arrows";
        if (item == Items.NOTE_BLOCK) return "witchs_jig";
        if (item == Items.CHORUS_FRUIT) return "zero_gravity";
        if (item == Items.ICE) return "slippery_hex";
        if (item == Items.SOUL_SAND) return "chrono_slow";
        if (item == Items.KELP) return "geyser_step";
        if (item == Items.COMPASS) return "home_whisper";
        if (item == Items.BONE) return "instant_tame";
        return null;
    }
}
