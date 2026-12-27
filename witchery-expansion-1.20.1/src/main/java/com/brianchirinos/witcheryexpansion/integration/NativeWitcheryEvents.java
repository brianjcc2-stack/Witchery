package com.brianchirinos.witcheryexpansion.integration;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.alchemy.GuidedHerbologyAndAlchemyEvents;
import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.block.MysticRoseBlock;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.infusion.SoulInfusionManager;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import com.brianchirinos.witcheryexpansion.tailoring.ArcaneThreadItem;
import com.brianchirinos.witcheryexpansion.tailoring.GarmentStitchHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Attaches Witchery Expansion mechanics directly onto native AuramMods/Witchery items and blocks
 * (witchery:mysticbranch, witchery:witchhand, witchery:boline, witchery:taglockkit,
 * witchery:voodoo_poppet, witchery:enchanted_broom, and witchery:spinningwheel)
 * so addon mechanics and base Witchery operate seamlessly as one single mod without breaking
 * native Witchery right-click, channeling, or stroke-casting behaviors.
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class NativeWitcheryEvents {
    private static final String[] INFUSION_CYCLE = {"light", "overworld", "otherwhere", "infernal"};
    private static final Map<Long, BedTrace> BED_TRACES = new HashMap<>();
    private static final Map<UUID, ChalkSnapshot> PENDING_CHALK_RESTORES = new HashMap<>();

    private record BedTrace(UUID sleeperUuid, String sleeperName, boolean purifiedDecoy) {}

    private record ChalkSnapshot(InteractionHand hand, ItemStack original) {}

    private NativeWitcheryEvents() {
    }

    @SubscribeEvent
    public static void onPlayerSleep(PlayerSleepInBedEvent event) {
        if (!event.getEntity().level().isClientSide && event.getPos() != null) {
            long key = event.getPos().asLong();
            BedTrace existing = BED_TRACES.get(key);
            boolean decoy = existing != null && existing.purifiedDecoy();
            BED_TRACES.put(key, new BedTrace(event.getEntity().getUUID(), event.getEntity().getGameProfile().getName(), decoy));
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();

        // 0. Infinite native Witchery chalks: snapshot before useOn consumes durability or stack count
        if (!level.isClientSide && WitcheryCompat.isWitchChalkItem(held)) {
            ItemStack snap = held.copy();
            if (snap.isDamageableItem()) {
                snap.setDamageValue(0);
            }
            PENDING_CHALK_RESTORES.put(player.getUUID(), new ChalkSnapshot(event.getHand(), snap));
        }

        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        ItemStack off = player.getOffhandItem();

        // 0b. Native witchery:circle golden heart glyph -> intercept Expansion Rites if matching offerings are dropped
        if (WitcheryCompat.isGoldenCircleHeart(state)) {
            if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                if (com.brianchirinos.witcheryexpansion.ritual.RiteRegistry.tryPerformRitual(sl, pos, sp)) {
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.CONSUME);
                    return;
                }
                // #1 QoL: Shift+Right-Click golden glyph with empty hand or chalk projects missing circle positions
                if (sp.isShiftKeyDown() && (held.isEmpty() || WitcheryCompat.isWitchChalkItem(held))) {
                    int cycle = Math.floorMod(sp.getPersistentData().getInt("WITCCirclePreview"), 3);
                    sp.getPersistentData().putInt("WITCCirclePreview", cycle + 1);
                    art.arcane.witchery.ritual.RitualCircle circle = switch (cycle) {
                        case 1 -> art.arcane.witchery.ritual.RitualCircle.MEDIUM_RITE;
                        case 2 -> art.arcane.witchery.ritual.RitualCircle.LARGE_RITE;
                        default -> art.arcane.witchery.ritual.RitualCircle.SMALL_RITE;
                    };
                    String label = switch (cycle) {
                        case 1 -> "11×11 (Mediano)";
                        case 2 -> "15×15 (Grande)";
                        default -> "7×7 (Pequeño)";
                    };
                    int missing = com.brianchirinos.witcheryexpansion.ritual.RiteRegistry.projectCircleGuide(
                            sl, pos, circle, "witchery:circleglyphritual");
                    sp.displayClientMessage(Component.translatable("message.witchery_expansion.circle_guide", label, missing)
                            .withStyle(ChatFormatting.AQUA), true);
                    sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7f, 1.15f);
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                    return;
                }
            }
        }

        // 0c. Native witchery:chalice Portkey (1.7.10 BlockChalice): Shift+RC with linked Portkey binds it; RC teleports!
        if (WitcheryCompat.isChaliceBlock(state)) {
            if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                var saved = com.brianchirinos.witcheryexpansion.world.LegacyWorldSavedData.get(sl);
                String dimId = sl.dimension().location().toString();
                if (sp.isShiftKeyDown()
                        && held.getItem() instanceof com.brianchirinos.witcheryexpansion.item.PortkeyItem
                        && held.hasTag() && held.getTag().contains("TargetDim")) {
                    var t = held.getTag();
                    saved.setChalicePortkey(dimId, pos, t.getString("TargetDim"),
                            t.getDouble("TX"), t.getDouble("TY"), t.getDouble("TZ"));
                    if (!sp.getAbilities().instabuild) held.shrink(1);
                    sl.playSound(null, pos, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.BLOCKS, 1.0f, 1.25f);
                    sl.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 22, 0.25, 0.35, 0.25, 0.2);
                    sp.displayClientMessage(Component.literal("✦ Cáliz consagrado como Traslador (Portkey)!")
                            .withStyle(ChatFormatting.GOLD), true);
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.CONSUME);
                    return;
                }
                var cp = saved.getChalicePortkey(dimId, pos);
                if (cp != null) {
                    var dimRl = net.minecraft.resources.ResourceLocation.tryParse(cp.destDim());
                    ServerLevel destLevel = dimRl != null
                            ? sp.server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, dimRl))
                            : null;
                    if (destLevel != null) {
                        sl.sendParticles(ParticleTypes.PORTAL, sp.getX(), sp.getY() + 1.0, sp.getZ(), 32, 0.6, 0.8, 0.6, 0.25);
                        sp.teleportTo(destLevel, cp.destX(), cp.destY(), cp.destZ(), sp.getYRot(), sp.getXRot());
                        destLevel.playSound(null, BlockPos.containing(cp.destX(), cp.destY(), cp.destZ()),
                                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.15f);
                        sp.displayClientMessage(Component.literal("🌀 ¡El Cáliz Traslador te transporta a su destino!")
                                .withStyle(ChatFormatting.GOLD), true);
                    }
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.CONSUME);
                    return;
                }
            }
        }

        // 0d. Native witchery:mirrorblock (1.7.10 BlockMirror fix): Shift+RC with empty hand uses 100 Altar power
        //     from local Altar OR the counterpart's outside Altar!
        if (WitcheryCompat.isNativeMirrorBlock(state) && player.isShiftKeyDown() && held.isEmpty()) {
            if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                BlockPos upperPos = state.hasProperty(art.arcane.witchery.block.MirrorBlock.HALF)
                        && state.getValue(art.arcane.witchery.block.MirrorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
                        ? pos.above() : pos;
                if (sl.getBlockEntity(upperPos) instanceof art.arcane.witchery.block.entity.MirrorBlockEntity mbe
                        && mbe.counterpart() != null) {
                    var target = mbe.counterpart();
                    ServerLevel destLevel = sp.server.getLevel(target.dimension());
                    if (destLevel != null) {
                        boolean hasPower = WitcheryCompat.consumeAltarPower(sl, upperPos, 100.0f)
                                || WitcheryCompat.consumeAltarPower(destLevel, target.pos(), 100.0f);
                        if (hasPower) {
                            BlockPos dp = target.pos();
                            float yaw = sp.getYRot() + 180.0f;
                            sp.teleportTo(destLevel, dp.getX() + 0.5, dp.getY() - 0.9, dp.getZ() + 0.5, yaw, sp.getXRot());
                            destLevel.playSound(null, dp, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.15f);
                            sp.displayClientMessage(Component.literal("✦ Travesía por el Espejo (100 poder del Altar).")
                                    .withStyle(ChatFormatting.AQUA), true);
                        } else {
                            sp.displayClientMessage(Component.literal("⚡ Ningún Altar vinculado (interior ni exterior) tiene 100 de poder.")
                                    .withStyle(ChatFormatting.RED), true);
                        }
                        event.setCanceled(true);
                        event.setCancellationResult(InteractionResult.CONSUME);
                        return;
                    }
                }
            }
        }

        // 0e. Native witchery:altar -> inspect live combined power from Witchery Altar + 12 addon blocks
        if (WitcheryCompat.isAltar(state) && player.isShiftKeyDown() && held.isEmpty()) {
            if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp
                    && sl.getBlockEntity(pos) instanceof art.arcane.witchery.block.entity.AltarBlockEntity be) {
                var core = be.resolveCore(sl);
                if (core != null) {
                    var bonus = AddonAltarPowerBridge.getBonusForCore(sl, core.getBlockPos());
                    float reserve = AddonAltarPowerBridge.getReservePower(sl, core.getBlockPos());
                    sp.sendSystemMessage(Component.literal(String.format(
                            "✦ Altar Nativo: %.0f / %d  |  Reserva del Addon (12 bloques): %.0f / %d  (Escala +%d, Rango +%d)",
                            core.power(), core.capacity(), reserve, bonus.extraCapacity(),
                            bonus.powerScaleBonus(), bonus.rangeBonus()))
                            .withStyle(ChatFormatting.AQUA));
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.CONSUME);
                    return;
                }
            }
        }

        // 1. Native witchery:spinning_wheel -> Occult Garment Weaving when holding Arcane Thread + garment
        if (WitcheryCompat.isSpinningWheel(state)
                && held.getItem() instanceof ArcaneThreadItem
                && GarmentStitchHelper.isValidGarment(off)) {
            if (!level.isClientSide && level instanceof ServerLevel sl) {
                ArcaneThreadItem.StitchPattern pat = ArcaneThreadItem.getSelectedPattern(held);
                if (GarmentStitchHelper.applyUpgrade(off, pat.id(), pat.isMajorLining())) {
                    if (!player.getAbilities().instabuild) held.shrink(1);
                    sl.playSound(null, pos, SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 1.0f, 1.15f);
                    sl.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 22, 0.3, 0.3, 0.3, 0.2);
                    if (player instanceof ServerPlayer sp) {
                        MagicDataProvider.get(sp).ifPresent(d -> {
                            d.addXp(16f, MagicBranch.RITUALS);
                            ModNetwork.syncToClient(sp);
                        });
                    }
                    player.displayClientMessage(Component.literal("🧵 Bordado cosido en ")
                            .withStyle(ChatFormatting.GREEN)
                            .append(off.getHoverName())
                            .append(Component.literal(": " + GarmentStitchHelper.prettyName(pat.id())).withStyle(ChatFormatting.GOLD)), true);
                } else {
                    player.displayClientMessage(Component.literal("Esa prenda ya posee esta puntada exacta.")
                            .withStyle(ChatFormatting.YELLOW), true);
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            return;
        }

        // 2. Native witchery:mysticbranch -> Wandlore consecration (Shift + Right-click lectern/candle/chalk)
        if (WitcheryCompat.isMysticBranch(held) && player.isShiftKeyDown()
                && (state.is(ModBlocks.GRIMOIRE_LECTERN.get()) || WitcheryCompat.isWitchChalkOrCandle(state))
                && !off.isEmpty()) {
            String wp = WitcheryCompat.getItemPath(off);
            String woodType = WitcheryCompat.getWitchWoodType(off);
            boolean changed = false;
            if (off.is(Items.OAK_SAPLING) || off.is(ModBlocks.MOON_ROSE.get().asItem()) || "rowan".equals(woodType)) {
                held.getOrCreateTag().putString("WandWood", NativeToolData.WandWood.ROWAN.id);
                changed = true;
            } else if (off.is(Items.BIRCH_SAPLING) || "alder".equals(woodType) || wp.equals("spanishmoss") || wp.equals("spanish_moss")) {
                held.getOrCreateTag().putString("WandWood", NativeToolData.WandWood.ALDER.id);
                changed = true;
            } else if (off.is(Items.DARK_OAK_SAPLING) || off.is(ModBlocks.GRAVE_ROSE.get().asItem()) || "hawthorn".equals(woodType)) {
                held.getOrCreateTag().putString("WandWood", NativeToolData.WandWood.HAWTHORN.id);
                changed = true;
            } else if (off.is(Items.FEATHER)) {
                held.getOrCreateTag().putString("WandCore", NativeToolData.WandCore.OWL_FEATHER.id);
                changed = true;
            } else if (off.is(Items.BLAZE_ROD) || off.is(Items.MAGMA_CREAM) || wp.equals("demonheart") || wp.equals("demon_heart")) {
                held.getOrCreateTag().putString("WandCore", NativeToolData.WandCore.DEMON_HEARTSTRING.id);
                changed = true;
            } else if (off.is(ModBlocks.BANSHEE_ROSE.get().asItem()) || off.is(Items.PHANTOM_MEMBRANE)) {
                held.getOrCreateTag().putString("WandCore", NativeToolData.WandCore.BANSHEE_HAIR.id);
                changed = true;
            } else if (off.is(Items.MOSS_BLOCK) || wp.equals("embermoss") || wp.equals("ember_moss")) {
                held.getOrCreateTag().putString("WandCore", NativeToolData.WandCore.ENT_SPLINTER.id);
                changed = true;
            }

            if (changed) {
                if (!level.isClientSide) {
                    if (!player.getAbilities().instabuild) off.shrink(1);
                    level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.2f);
                    player.displayClientMessage(Component.literal("✦ Rama Mística consagrada: "
                                    + NativeToolData.getWandWood(held).label + " | Núcleo: " + NativeToolData.getWandCore(held).label)
                            .withStyle(ChatFormatting.GOLD), true);
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
                return;
            }
        }

        // 3. Native witchery:boline -> Guided Herbal Mutation & Celestial Harvest
        if (WitcheryCompat.isBoline(held)) {
            if (state.is(ModBlocks.HERBALIST_DESK.get())) {
                if (!level.isClientSide && level instanceof ServerLevel sl) {
                    boolean ok = GuidedHerbologyAndAlchemyEvents.performGuidedDeskMutation(sl, pos, player);
                    if (ok && held.isDamageableItem()) {
                        held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(event.getHand()));
                    }
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
                return;
            }

            if (state.getBlock() instanceof MysticRoseBlock || state.is(BlockTags.FLOWERS)) {
                if (!level.isClientSide && level instanceof ServerLevel sl) {
                    boolean isNight = !sl.isDay();
                    boolean isSunFlower = state.is(ModBlocks.SUN_ROSE.get()) || state.is(Blocks.SUNFLOWER);
                    boolean optimalPhase = (isSunFlower && !isNight) || (!isSunFlower && isNight);

                    Item dropItem = state.getBlock().asItem();
                    if (dropItem != Items.AIR) {
                        int count = optimalPhase ? 2 : 1;
                        ItemStack drop = new ItemStack(dropItem, count);
                        if (optimalPhase) {
                            drop.getOrCreateTag().putBoolean("CelestialBlessed", true);
                        }
                        sl.removeBlock(pos, false);
                        sl.addFreshEntity(new ItemEntity(sl, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, drop));
                        sl.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.8f, 1.3f);
                        if (optimalPhase) {
                            player.displayClientMessage(Component.literal("☾ Cosecha Astral Perfecta (+1 brote consagrado)")
                                    .withStyle(ChatFormatting.AQUA), true);
                        }
                        if (player instanceof ServerPlayer sp) {
                            MagicDataProvider.get(sp).ifPresent(d -> {
                                float hxp = optimalPhase ? 12f : 5f;
                                if (d.hasSkill("herbology_initiate")) hxp *= 1.5f;
                                d.addXp(hxp, MagicBranch.HERBOLOGY);
                                ModNetwork.syncToClient(sp);
                            });
                        }
                        if (held.isDamageableItem()) {
                            held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(event.getHand()));
                        }
                    }
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
                return;
            }
        }

        // 5. Native witchery:witch_hand -> Attune Soul Infusion (Shift+Right-click) or recharge energy on lit candle/chalk
        if (WitcheryCompat.isWitchHand(held) && WitcheryCompat.isWitchChalkOrCandle(state)) {
            boolean isLit = !(state.getBlock() instanceof com.brianchirinos.witcheryexpansion.block.RitualFocusCandleBlock)
                    || state.getValue(com.brianchirinos.witcheryexpansion.block.RitualFocusCandleBlock.LIT);
            if (isLit) {
                if (!level.isClientSide && player instanceof ServerPlayer sp) {
                    MagicDataProvider.get(sp).ifPresent(data -> {
                        if (sp.isShiftKeyDown()) {
                            String cur = data.getInfusionType();
                            int nextIdx = 0;
                            for (int i = 0; i < INFUSION_CYCLE.length; i++) {
                                if (INFUSION_CYCLE[i].equals(cur)) {
                                    nextIdx = (i + 1) % INFUSION_CYCLE.length;
                                    break;
                                }
                            }
                            String next = INFUSION_CYCLE[nextIdx];
                            WitcheryCompat.grantBothInfusions(sp, data, next);
                            level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 1.25f);
                            sp.sendSystemMessage(Component.literal("✦ Infusión del Alma consagrada: "
                                            + NativeToolData.prettyInfusionName(next))
                                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                        } else {
                            WitcheryCompat.rechargeBothInfusions(sp, data);
                            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.4f);
                            sp.displayClientMessage(Component.literal("⚡ Energía de Infusión restaurada al máximo ("
                                            + Math.round(data.getMaxInfusionEnergy()) + ").")
                                    .withStyle(ChatFormatting.GREEN), true);
                        }
                        ModNetwork.syncToClient(sp);
                    });
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
                return;
            }
        }

        // 4. Native witchery:taglock_kit -> Shift + Right-click Bed Purification Decoy & Sleeper Taglock extraction
        if (WitcheryCompat.isTaglockKit(held) && state.is(BlockTags.BEDS) && player.isShiftKeyDown()) {
            if (!level.isClientSide && level instanceof ServerLevel) {
                long key = pos.asLong();
                if (off.is(Items.QUARTZ) || off.is(Items.AMETHYST_SHARD)) {
                    if (!player.getAbilities().instabuild) off.shrink(1);
                    BED_TRACES.put(key, new BedTrace(player.getUUID(), player.getGameProfile().getName(), true));
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.5f);
                    player.displayClientMessage(Component.literal("🛡 Sábanas Purificadas con Señuelo: quien robe tu Taglock aquí obtendrá una muestra falsa.")
                            .withStyle(ChatFormatting.AQUA), true);
                } else {
                    BedTrace trace = BED_TRACES.get(key);
                    if (trace == null) {
                        player.displayClientMessage(Component.literal("No hay rastros recientes del addon en este lecho.")
                                .withStyle(ChatFormatting.GRAY), true);
                    } else {
                        ItemStack single = held.copyWithCount(1);
                        var tag = single.getOrCreateTag();
                        if (trace.purifiedDecoy()) {
                            tag.putString("BoundName", trace.sleeperName() + " (?)");
                            tag.putBoolean("IsDecoy", true);
                        } else {
                            tag.putUUID("BoundUUID", trace.sleeperUuid());
                            tag.putString("BoundName", trace.sleeperName());
                            tag.putBoolean("IsDecoy", false);
                        }
                        if (!player.getAbilities().instabuild) held.shrink(1);
                        if (!player.getInventory().add(single)) player.drop(single, false);
                        player.displayClientMessage(Component.literal("🩸 Muestra recolectada del lecho: " + trace.sleeperName())
                                .withStyle(ChatFormatting.DARK_RED), true);
                    }
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        if (!WitcheryCompat.isTaglockKit(held) || !player.isShiftKeyDown()) return;
        if (!(event.getTarget() instanceof LivingEntity target)) return;

        // Shift + Right-click binds addon Voodoo link without interfering with native Witchery right-click taglocking
        if (!player.level().isClientSide) {
            ItemStack single = held.copyWithCount(1);
            NativeToolData.bindEntityToTaglock(single, target);
            if (!player.getAbilities().instabuild) held.shrink(1);
            if (held.isEmpty()) {
                player.setItemInHand(event.getHand(), single);
            } else if (!player.getInventory().add(single)) {
                player.drop(single, false);
            }
            player.level().playSound(null, player.blockPosition(), SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.PLAYERS, 0.7f, 1.3f);
            player.displayClientMessage(Component.literal("🩸 Vínculo de Sangre extraído de: " + target.getName().getString())
                    .withStyle(ChatFormatting.RED), true);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || !(player instanceof ServerPlayer sp)) return;
        if (!(event.getTarget() instanceof LivingEntity target)) return;
        if (WitcheryCompat.isWitchHand(player.getMainHandItem())) {
            // Only invoke addon fallback melee infusion if base Witchery infusion is not already active
            if (art.arcane.witchery.infusion.InfusionEnergy.type(sp) <= 0) {
                SoulInfusionManager.onLeftClickEntityWithFocus(sp, target);
            }
        }
    }

    @SubscribeEvent
    public static void onUseItemStop(LivingEntityUseItemEvent.Stop event) {
        if (event.getEntity().level().isClientSide || !(event.getEntity() instanceof ServerPlayer sp)) return;
        if (WitcheryCompat.isMysticBranch(event.getItem())) {
            // Suppress AuramMods/Witchery "Unknown symbol" rejection when player traces an addon/1.7.10 spell
            var pdata = sp.getPersistentData();
            if (pdata.contains("WITCMysticBranchDrawing")) {
                var drawing = pdata.getCompound("WITCMysticBranchDrawing");
                if (drawing.getInt("Prepared") == 0) {
                    pdata.remove("WITCMysticBranchDrawing");
                }
            }
            return;
        }
        if (WitcheryCompat.isWitchHand(event.getItem())) {
            // Native WitchHandItem already handles releaseUsing() for Witchery infusions;
            // keep addon extra effects (Light Shield / Overworld Guardian / Bridges) when not handled by base
            if (art.arcane.witchery.infusion.InfusionEnergy.type(sp) <= 0) {
                int elapsed = event.getItem().getUseDuration() - event.getDuration();
                SoulInfusionManager.onReleaseFocus(sp, elapsed);
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        Level level = event.getLevel();

        // ItemDiviner (1.7.10): 3-mode Witchery Diviner (0=Elements native, 1=Coven witches, 2=Structures)
        if (WitcheryCompat.isDiviner(stack)) {
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide) {
                    int nextMode = (stack.getOrCreateTag().getInt("DivinerMode") + 1) % 3;
                    stack.getOrCreateTag().putInt("DivinerMode", nextMode);
                    String label = switch (nextMode) {
                        case 1 -> "Aquelarre (Brujas cercanas)";
                        case 2 -> "Estructuras (Choza / Aldea / Fortaleza)";
                        default -> "Elementos (Nativo de Witchery)";
                    };
                    level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.35f);
                    player.displayClientMessage(Component.literal("🔮 Modo del Zahorí: " + label)
                            .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
                return;
            }
            int mode = stack.getOrCreateTag().getInt("DivinerMode");
            if (mode == 1 || mode == 2) {
                if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                    if (mode == 1) {
                        LivingEntity nearest = null;
                        double bestDistSq = Double.MAX_VALUE;
                        for (Entity e : sl.getAllEntities()) {
                            var key = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
                            boolean isCoven = e instanceof com.brianchirinos.witcheryexpansion.entity.CovenSisterEntity
                                    || (key != null && "witchery".equals(key.getNamespace()) && key.getPath().contains("coven"))
                                    || e instanceof net.minecraft.world.entity.monster.Witch;
                            if (isCoven && e instanceof LivingEntity le) {
                                double d2 = le.distanceToSqr(sp);
                                if (d2 < bestDistSq) {
                                    bestDistSq = d2;
                                    nearest = le;
                                }
                            }
                        }
                        if (nearest != null) {
                            Vec3 dir = nearest.position().subtract(sp.position()).normalize();
                            for (int i = 1; i <= 5; i++) {
                                Vec3 pt = sp.getEyePosition().add(dir.scale(i * 1.1));
                                sl.sendParticles(ParticleTypes.WITCH, pt.x, pt.y, pt.z, 2, 0.05, 0.05, 0.05, 0.0);
                            }
                            sp.displayClientMessage(Component.literal(String.format("🔮 [Aquelarre] %s a %.0f m (%s)",
                                    nearest.getName().getString(), Math.sqrt(bestDistSq), compassDir(dir.x, dir.z)))
                                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                        } else {
                            sp.displayClientMessage(Component.literal("🔮 [Aquelarre] Ninguna bruja cargada en la zona.")
                                    .withStyle(ChatFormatting.GRAY), true);
                        }
                    } else {
                        BlockPos found = sl.findNearestMapStructure(net.minecraft.tags.StructureTags.VILLAGE, sp.blockPosition(), 64, false);
                        if (found == null) {
                            found = sl.findNearestMapStructure(net.minecraft.tags.StructureTags.EYE_OF_ENDER_LOCATED, sp.blockPosition(), 64, false);
                        }
                        if (found != null) {
                            double dx = found.getX() - sp.getX();
                            double dz = found.getZ() - sp.getZ();
                            double dist = Math.hypot(dx, dz);
                            Vec3 dir = new Vec3(dx, 0, dz).normalize();
                            for (int i = 1; i <= 5; i++) {
                                Vec3 pt = sp.getEyePosition().add(dir.scale(i * 1.1));
                                sl.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 1, 0.04, 0.04, 0.04, 0.0);
                            }
                            sp.displayClientMessage(Component.literal(String.format("🔮 [Estructuras] Asentamiento a %.0f m (%s, X=%d Z=%d)",
                                    dist, compassDir(dx, dz), found.getX(), found.getZ()))
                                    .withStyle(ChatFormatting.AQUA), true);
                        } else {
                            sp.displayClientMessage(Component.literal("🔮 [Estructuras] No se detectaron estructuras cercanas.")
                                    .withStyle(ChatFormatting.GRAY), true);
                        }
                    }
                    if (stack.isDamageableItem()) {
                        stack.hurtAndBreak(1, sp, p -> p.broadcastBreakEvent(event.getHand()));
                    }
                    sp.getCooldowns().addCooldown(stack.getItem(), 25);
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
                return;
            }
        }

        // ItemHecatesTears (1.7.10): place Hecate's Tears directly on top of still water source blocks
        if (stack.is(ModBlocks.HECATES_TEARS.get().asItem())) {
            Vec3 eye = player.getEyePosition();
            Vec3 end = eye.add(player.getViewVector(1.0F).scale(player.getBlockReach()));
            var hit = level.clip(new net.minecraft.world.level.ClipContext(
                    eye, end, net.minecraft.world.level.ClipContext.Block.OUTLINE,
                    net.minecraft.world.level.ClipContext.Fluid.SOURCE_ONLY, player));
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                BlockPos hitPos = hit.getBlockPos();
                BlockPos placePos = hitPos.above();
                BlockState hitState = level.getBlockState(hitPos);
                if (hitState.is(Blocks.WATER) && hitState.getFluidState().isSource() && level.isEmptyBlock(placePos)) {
                    if (!level.isClientSide) {
                        level.setBlockAndUpdate(placePos, ModBlocks.HECATES_TEARS.get().defaultBlockState());
                        level.playSound(null, placePos, SoundEvents.LILY_PAD_PLACE, SoundSource.BLOCKS, 0.9f, 1.15f);
                        if (!player.getAbilities().instabuild) stack.shrink(1);
                    }
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
                    return;
                }
            }
        }

        // Native witchery:broom_enchanted -> Wood specialization cycle (Shift+RC) & Agile Aerial Soar (RC in air)
        if (WitcheryCompat.isEnchantedBroom(stack)) {
            if (event.isCanceled()) return;
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide) {
                    int next = (NativeToolData.getBroomWood(stack).ordinal() + 1) % NativeToolData.BroomWood.values().length;
                    stack.getOrCreateTag().putInt("BroomWoodIdx", next);
                    NativeToolData.BroomWood w = NativeToolData.BroomWood.values()[next];
                    player.displayClientMessage(Component.literal("🧹 Madera de Escoba: " + w.title).withStyle(w.color), true);
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
                return;
            }
            if (!player.getCooldowns().isOnCooldown(stack.getItem())) {
                NativeToolData.BroomWood wood = NativeToolData.getBroomWood(stack);
                Vec3 look = player.getLookAngle();
                player.setDeltaMovement(look.x * wood.thrust, Math.max(0.45, look.y * wood.thrust), look.z * wood.thrust);
                player.hurtMarked = true;
                player.resetFallDistance();
                if (!level.isClientSide) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, true, false));
                    if (wood == NativeToolData.BroomWood.ROWAN) {
                        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 1, true, false));
                    }
                    level.playSound(null, player.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.6f, 1.35f);
                    player.getCooldowns().addCooldown(stack.getItem(), wood == NativeToolData.BroomWood.ALDER ? 14 : 20);
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            }
            return;
        }

        // Native witchery:witchhand -> Let native WitchHandItem channel & release normally!
        // Only intervene when player has an addon infusion without a native Witchery infusion ID set.
        if (WitcheryCompat.isWitchHand(stack)) {
            if (!level.isClientSide && player instanceof ServerPlayer sp
                    && art.arcane.witchery.infusion.InfusionEnergy.type(sp) <= 0) {
                MagicDataProvider.get(sp).ifPresent(data -> {
                    int nativeId = WitcheryCompat.toNativeInfusionId(data.getInfusionType());
                    if (nativeId > 0) {
                        WitcheryCompat.grantBothInfusions(sp, data, data.getInfusionType());
                    }
                });
            }
            return;
        }

        if (!WitcheryCompat.isExactVoodooPoppet(stack)) return;

        ItemStack off = player.getOffhandItem();

        // 1. Bind Taglock from offhand (Shift + Right-click)
        if (player.isShiftKeyDown()
                && WitcheryCompat.isTaglockKit(off)
                && !NativeToolData.getBoundName(off).isEmpty()) {
            if (!level.isClientSide && level instanceof ServerLevel sl) {
                var tag = stack.getOrCreateTag();
                if (!tag.contains("PoppetMode")) {
                    tag.putInt("PoppetMode", NativeToolData.POPPET_MODE_DEATH_WARD);
                }
                if (off.hasTag() && off.getTag().getBoolean("IsDecoy")) {
                    tag.putBoolean("IsDecoy", true);
                    tag.putString("BoundName", NativeToolData.getBoundName(off));
                } else {
                    UUID id = NativeToolData.getBoundUUID(off);
                    if (id != null) tag.putUUID("BoundUUID", id);
                    tag.putString("BoundName", NativeToolData.getBoundName(off));
                    tag.putBoolean("IsDecoy", false);
                    WitcheryCompat.copyNativeTaglockBinding(off, stack);
                }
                sl.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.9f, 1.1f);
                player.displayClientMessage(Component.literal("🪆 Muñeco Vudú atado a: " + NativeToolData.getBoundName(off))
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            return;
        }

        // 2. Cycle Coven Mode (Shift + Right-click without filled Taglock)
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                int next = (NativeToolData.getPoppetMode(stack) + 1) % 3;
                stack.getOrCreateTag().putInt("PoppetMode", next);
                player.displayClientMessage(Component.literal("🪆 Modo del Muñeco: " + NativeToolData.poppetModeLabel(next))
                        .withStyle(ChatFormatting.GOLD), true);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            return;
        }

        // 3. Active Voodoo invocation when mode is Yank or Silence
        int mode = NativeToolData.getPoppetMode(stack);
        if (stack.hasTag() && stack.getTag().contains("PoppetMode")
                && (mode == NativeToolData.POPPET_MODE_VOODOO_YANK || mode == NativeToolData.POPPET_MODE_SILENCE_PIN)) {
            if (!level.isClientSide && level instanceof ServerLevel sl) {
                if (player.getCooldowns().isOnCooldown(stack.getItem())) return;

                if (stack.getTag().getBoolean("IsDecoy")) {
                    player.addEffect(new MobEffectInstance(ModEffects.POLYMORPH.get(), 200, 0));
                    player.displayClientMessage(Component.literal("🐸 ¡El Taglock era un Señuelo Purificado! El conjuro vudú rebota sobre ti.")
                            .withStyle(ChatFormatting.RED), true);
                    if (stack.isDamageableItem()) {
                        stack.hurtAndBreak(8, player, p -> p.broadcastBreakEvent(event.getHand()));
                    } else if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    player.getCooldowns().addCooldown(stack.getItem(), 40);
                } else {
                    Entity found = NativeToolData.findBoundEntity(sl, stack);
                    if (!(found instanceof LivingEntity victim) || victim.level() != sl) {
                        player.displayClientMessage(Component.literal("Ata primero un Taglock válido en la mano secundaria (Shift+Clic der.).")
                                .withStyle(ChatFormatting.RED), true);
                    } else {
                        if (mode == NativeToolData.POPPET_MODE_VOODOO_YANK) {
                            Vec3 pull = player.position().subtract(victim.position()).normalize().scale(1.55);
                            victim.setDeltaMovement(pull.x, 0.45, pull.z);
                            victim.hurtMarked = true;
                            victim.addEffect(new MobEffectInstance(ModEffects.BRITTLE.get(), 160, 1));
                            victim.hurt(sl.damageSources().indirectMagic(player, player), 4.0f);
                        } else {
                            victim.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), 160, 0));
                            victim.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 200, 1));
                            victim.hurt(sl.damageSources().indirectMagic(player, player), 5.0f);
                        }
                        sl.playSound(null, player.blockPosition(), SoundEvents.PHANTOM_BITE, SoundSource.PLAYERS, 0.8f, 1.3f);
                        if (stack.isDamageableItem()) {
                            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(event.getHand()));
                        }
                        player.getCooldowns().addCooldown(stack.getItem(), 20);
                    }
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        }
    }

    @SubscribeEvent
    public static void onFatalDamage(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !(entity instanceof Player player)) return;

        long lastPoppetSave = player.getPersistentData().getLong("WITCPoppetScarUntil");
        if (lastPoppetSave > player.level().getGameTime()) return;

        java.util.List<ItemStack> poppetSources = new java.util.ArrayList<>(
                CuriosCompat.findEquippedStacks(player, WitcheryCompat::isExactVoodooPoppet));
        poppetSources.addAll(player.getInventory().items);
        for (ItemStack s : poppetSources) {
            // Only intercept native witchery:voodoo_poppet when configured with addon Death Ward mode
            if (WitcheryCompat.isExactVoodooPoppet(s)
                    && s.hasTag() && s.getTag().contains("PoppetMode")
                    && NativeToolData.getPoppetMode(s) == NativeToolData.POPPET_MODE_DEATH_WARD) {
                UUID bound = NativeToolData.getBoundUUID(s);
                if (bound == null || bound.equals(player.getUUID())) {
                    event.setCanceled(true);
                    s.shrink(1);
                    player.setHealth(Math.max(6.0f, player.getMaxHealth() * 0.45f));
                    player.removeAllEffects();
                    player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                    player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0));
                    player.getPersistentData().putLong("WITCPoppetScarUntil", player.level().getGameTime() + 3600L);
                    player.level().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.9f, 1.2f);
                    player.displayClientMessage(Component.literal("🪆 ¡Tu Muñeco de Resguardo se ha rasgado absorbiendo tu muerte! (Cicatriz Astral: 3 min)")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
                    return;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        ItemStack held = event.getEntity().getMainHandItem();
        if (!WitcheryCompat.isBoline(held)) return;
        BlockState state = event.getState();
        if (state.is(Blocks.COBWEB) || state.is(Blocks.VINE) || state.is(BlockTags.LEAVES)) {
            event.setNewSpeed(Math.max(event.getNewSpeed(), 15.0F));
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (player == null || player.level().isClientSide) return;
        BlockState state = event.getState();
        BlockPos pos = event.getPos();

        // Cleanup & drop linked Portkey when breaking a Portkey Chalice (1.7.10 BlockChalice)
        if (WitcheryCompat.isChaliceBlock(state) && event.getLevel() instanceof ServerLevel sl) {
            var saved = com.brianchirinos.witcheryexpansion.world.LegacyWorldSavedData.get(sl);
            String dimId = sl.dimension().location().toString();
            var cp = saved.getChalicePortkey(dimId, pos);
            if (cp != null) {
                saved.removeChalicePortkey(dimId, pos);
                ItemStack portkey = new ItemStack(com.brianchirinos.witcheryexpansion.item.ModItems.PORTKEY.get());
                var t = portkey.getOrCreateTag();
                t.putString("TargetDim", cp.destDim());
                t.putDouble("TX", cp.destX());
                t.putDouble("TY", cp.destY());
                t.putDouble("TZ", cp.destZ());
                sl.addFreshEntity(new ItemEntity(sl, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, portkey));
            }
        }

        if (player.getAbilities().instabuild) return;
        ItemStack held = player.getMainHandItem();
        if (!WitcheryCompat.isBoline(held)) return;
        if (state.is(Blocks.COBWEB)) {
            event.getLevel().addFreshEntity(new ItemEntity((Level) event.getLevel(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(Items.COBWEB)));
        } else if (state.is(Blocks.VINE)) {
            event.getLevel().addFreshEntity(new ItemEntity((Level) event.getLevel(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(Items.VINE)));
        }
    }

    @SubscribeEvent
    public static void onPlayerTickInfiniteChalk(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        ChalkSnapshot snap = PENDING_CHALK_RESTORES.remove(player.getUUID());
        if (snap == null) return;
        ItemStack cur = player.getItemInHand(snap.hand());
        if (cur.isEmpty()) {
            // Only restore when a single chalk broke on its last durability point
            if (snap.original().getCount() == 1) {
                player.setItemInHand(snap.hand(), snap.original());
            }
        } else if (cur.is(snap.original().getItem())) {
            // Repair durability without inflating split stack counts (AuramMods splits stacks > 1 on use)
            if (cur.isDamageableItem() && cur.getDamageValue() > 0) {
                cur.setDamageValue(0);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING_CHALK_RESTORES.remove(event.getEntity().getUUID());
    }

    /**
     * Awards a one-time First-Time Initiation XP milestone when a witch crafts, distills, harvests,
     * or binds iconic base Witchery tools/ingredients for the very first time.
     */
    public static void tryGrantFirstTimeMilestone(ServerPlayer sp, String key, String label, float xp, MagicBranch branch) {
        var persisted = sp.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        var milestones = persisted.getCompound("WITCFirstMilestones");
        if (milestones.getBoolean(key)) return;
        milestones.putBoolean(key, true);
        persisted.put("WITCFirstMilestones", milestones);
        sp.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);

        MagicDataProvider.get(sp).ifPresent(data -> {
            boolean lvlUp = data.addXp(xp, branch);
            ModNetwork.syncToClient(sp);
            sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.75f, 1.25f);
            sp.sendSystemMessage(Component.translatable("message.witchery_expansion.milestone_unlocked", label, Math.round(xp))
                    .withStyle(ChatFormatting.GOLD));
            if (lvlUp) {
                sp.sendSystemMessage(Component.translatable("message.witchery_expansion.level_up", data.getMagicLevel())
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            }
        });
    }

    @SubscribeEvent
    public static void onBaseWitcheryInventoryMilestone(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (!(event.player instanceof ServerPlayer sp) || sp.tickCount % 60 != 0) return;

        for (int i = 0; i < sp.getInventory().items.size(); i++) {
            ItemStack st = sp.getInventory().items.get(i);
            if (st.isEmpty()) continue;
            var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(st.getItem());
            if (id == null || !WitcheryCompat.WITCHERY_MOD_ID.equals(id.getNamespace())) continue;
            String p = id.getPath();
            if (p.equals("whiff_of_magic") || p.equals("whiffofmagic") || p.equals("foul_fume") || p.equals("foulfume")) {
                tryGrantFirstTimeMilestone(sp, "first_fume", "Primer Humo Destilado de Witchery", 45f, MagicBranch.ALCHEMY);
            } else if (p.contains("belladonna") || p.contains("mandrake") || p.contains("water_artichoke") || p.contains("artichoke")) {
                tryGrantFirstTimeMilestone(sp, "first_herb", "Primera Cosecha Botánica de Witchery", 35f, MagicBranch.HERBOLOGY);
            } else if (p.equals("altar")) {
                tryGrantFirstTimeMilestone(sp, "first_altar", "Consagración del Primer Altar", 55f, MagicBranch.RITUALS);
            } else if (p.contains("poppet")) {
                tryGrantFirstTimeMilestone(sp, "first_poppet", "Primer Muñeco Vudú (Poppet)", 45f, MagicBranch.BLOOD);
            } else if (p.startsWith("chalk")) {
                tryGrantFirstTimeMilestone(sp, "first_chalk", "Primera Tiza de Círculo", 40f, MagicBranch.RITUALS);
            } else if (p.equals("chalice") || p.equals("arthana")) {
                tryGrantFirstTimeMilestone(sp, "first_relic", "Reliquia de Altar (Cáliz / Arthana)", 50f, MagicBranch.BLOOD);
            } else if (p.equals("cauldronbook") || p.startsWith("book_")) {
                tryGrantFirstTimeMilestone(sp, "first_grimoire", "Primer Tratado Clásico de Witchery", 30f, MagicBranch.SORCERY);
            } else if (p.equals("mysticbranch") || p.equals("witchhand")) {
                tryGrantFirstTimeMilestone(sp, "first_focus", "Foco Canalizador (Mano de Bruja / Rama Mística)", 55f, MagicBranch.SORCERY);
            }
        }
    }

    private static String compassDir(double dx, double dz) {
        double angle = Math.toDegrees(Math.atan2(dz, dx));
        if (angle >= -22.5 && angle < 22.5) return "E";
        if (angle >= 22.5 && angle < 67.5) return "SE";
        if (angle >= 67.5 && angle < 112.5) return "S";
        if (angle >= 112.5 && angle < 157.5) return "SO";
        if (angle >= -67.5 && angle < -22.5) return "NE";
        if (angle >= -112.5 && angle < -67.5) return "N";
        if (angle >= -157.5 && angle < -112.5) return "NO";
        return "O";
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (WitcheryCompat.isDiviner(stack)) {
            int mode = stack.getOrCreateTag().getInt("DivinerMode");
            String label = switch (mode) {
                case 1 -> "Aquelarre";
                case 2 -> "Estructuras";
                default -> "Elementos (Nativo)";
            };
            event.getToolTip().add(Component.literal("Modo: " + label + " (Shift+Clic der. para cambiar)").withStyle(ChatFormatting.AQUA));
            return;
        }
        if (WitcheryCompat.isWitchChalkItem(stack)) {
            event.getToolTip().add(Component.literal("✦ Tiza Infinita (no se consume al trazar círculos)").withStyle(ChatFormatting.GOLD));
            return;
        }
        if (WitcheryCompat.isMysticBranch(stack)) {
            NativeToolData.WandWood wood = NativeToolData.getWandWood(stack);
            NativeToolData.WandCore core = NativeToolData.getWandCore(stack);
            event.getToolTip().add(Component.literal("Madera: " + wood.label + " (" + wood.bonus + ")").withStyle(wood.color));
            event.getToolTip().add(Component.literal("Núcleo: " + core.label + " (" + core.bonus + ")").withStyle(core.color));
            event.getToolTip().add(Component.translatable("item.witchery_expansion.mystic_branch.desc").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.translatable("item.witchery_expansion.mystic_branch.desc2").withStyle(ChatFormatting.DARK_PURPLE));
            event.getToolTip().add(Component.translatable("tooltip.witchery_expansion.open_guide_hint").withStyle(ChatFormatting.DARK_GRAY));
        } else if (WitcheryCompat.isBoline(stack)) {
            event.getToolTip().add(Component.translatable("item.witchery_expansion.boline.desc").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.translatable("item.witchery_expansion.boline.desc2").withStyle(ChatFormatting.DARK_GREEN));
        } else if (WitcheryCompat.isTaglockKit(stack)) {
            String bound = NativeToolData.getBoundName(stack);
            if (!bound.isEmpty()) {
                event.getToolTip().add(Component.literal("Vínculo Vudú: " + bound).withStyle(ChatFormatting.RED));
            } else {
                event.getToolTip().add(Component.literal("Shift+Clic der. en criatura/jefe o lecho (con Amatista/Cuarzo para señuelo)").withStyle(ChatFormatting.DARK_GRAY));
            }
        } else if (WitcheryCompat.isWitchHand(stack)) {
            event.getToolTip().add(Component.translatable("item.witchery_expansion.soul_infusion_focus.desc").withStyle(ChatFormatting.AQUA));
            event.getToolTip().add(Component.translatable("item.witchery_expansion.soul_infusion_focus.desc2").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.translatable("tooltip.witchery_expansion.open_guide_hint").withStyle(ChatFormatting.DARK_GRAY));
        } else if (WitcheryCompat.isEnchantedBroom(stack)) {
            NativeToolData.BroomWood w = NativeToolData.getBroomWood(stack);
            event.getToolTip().add(Component.literal(w.title).withStyle(w.color));
            event.getToolTip().add(Component.translatable("item.witchery_expansion.enchanted_broom.desc").withStyle(ChatFormatting.GRAY));
        } else if (WitcheryCompat.isExactVoodooPoppet(stack) && stack.hasTag() && stack.getTag().contains("PoppetMode")) {
            event.getToolTip().add(Component.literal("Modo del Aquelarre: " + NativeToolData.poppetModeLabel(NativeToolData.getPoppetMode(stack))).withStyle(ChatFormatting.GOLD));
            String bound = NativeToolData.getBoundName(stack);
            event.getToolTip().add(Component.literal("Atado a: " + (bound.isEmpty() ? "Portadora (Auto)" : bound)).withStyle(ChatFormatting.LIGHT_PURPLE));
            event.getToolTip().add(Component.translatable("item.witchery_expansion.voodoo_poppet.desc").withStyle(ChatFormatting.GRAY));
        }
    }
}
