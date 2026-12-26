package com.brianchirinos.witcheryexpansion.integration;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.alchemy.GuidedHerbologyAndAlchemyEvents;
import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.block.MysticRoseBlock;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.infusion.SoulInfusionFocusItem;
import com.brianchirinos.witcheryexpansion.infusion.SoulInfusionManager;
import com.brianchirinos.witcheryexpansion.item.EnchantedBroomItem;
import com.brianchirinos.witcheryexpansion.item.MysticBranchItem;
import com.brianchirinos.witcheryexpansion.item.TaglockKitItem;
import com.brianchirinos.witcheryexpansion.item.VoodooPoppetItem;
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
 * Attaches Witchery Expansion mechanics directly onto native base Witchery items and blocks
 * (witchery:mystic_branch, witchery:witch_hand, witchery:boline, witchery:taglock_kit,
 * witchery:voodoo_poppet, witchery:broom_enchanted, and witchery:spinning_wheel)
 * so zero duplicate or overlapping registries exist.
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

        // 2. Native witchery:mystic_branch -> Wandlore consecration (Shift + Right-click lectern/candle/chalk)
        if (WitcheryCompat.isMysticBranch(held) && player.isShiftKeyDown()
                && (state.is(ModBlocks.GRIMOIRE_LECTERN.get()) || WitcheryCompat.isWitchChalkOrCandle(state))
                && !off.isEmpty()) {
            String wp = WitcheryCompat.getItemPath(off);
            boolean changed = false;
            if (off.is(Items.OAK_SAPLING) || off.is(ModBlocks.MOON_ROSE.get().asItem()) || wp.equals("rowan_sapling")) {
                held.getOrCreateTag().putString("WandWood", MysticBranchItem.WandWood.ROWAN.id);
                changed = true;
            } else if (off.is(Items.BIRCH_SAPLING) || wp.equals("alder_sapling") || wp.equals("spanish_moss")) {
                held.getOrCreateTag().putString("WandWood", MysticBranchItem.WandWood.ALDER.id);
                changed = true;
            } else if (off.is(Items.DARK_OAK_SAPLING) || off.is(ModBlocks.GRAVE_ROSE.get().asItem()) || wp.equals("hawthorn_sapling")) {
                held.getOrCreateTag().putString("WandWood", MysticBranchItem.WandWood.HAWTHORN.id);
                changed = true;
            } else if (off.is(Items.FEATHER)) {
                held.getOrCreateTag().putString("WandCore", MysticBranchItem.WandCore.OWL_FEATHER.id);
                changed = true;
            } else if (off.is(Items.BLAZE_ROD) || off.is(Items.MAGMA_CREAM)) {
                held.getOrCreateTag().putString("WandCore", MysticBranchItem.WandCore.DEMON_HEARTSTRING.id);
                changed = true;
            } else if (off.is(ModBlocks.BANSHEE_ROSE.get().asItem()) || off.is(Items.PHANTOM_MEMBRANE)) {
                held.getOrCreateTag().putString("WandCore", MysticBranchItem.WandCore.BANSHEE_HAIR.id);
                changed = true;
            } else if (off.is(Items.MOSS_BLOCK) || wp.equals("ember_moss")) {
                held.getOrCreateTag().putString("WandCore", MysticBranchItem.WandCore.ENT_SPLINTER.id);
                changed = true;
            }

            if (changed) {
                if (!level.isClientSide) {
                    if (!player.getAbilities().instabuild) off.shrink(1);
                    level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.2f);
                    player.displayClientMessage(Component.literal("✦ Rama Mística consagrada: "
                                    + MysticBranchItem.getWood(held).label + " | Núcleo: " + MysticBranchItem.getCore(held).label)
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
                            data.setInfusionType(next);
                            data.setInfusionEnergy(data.getMaxInfusionEnergy());
                            level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 1.25f);
                            sp.sendSystemMessage(Component.literal("✦ Infusión del Alma consagrada: "
                                            + SoulInfusionFocusItem.prettyInfusionName(next))
                                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                        } else {
                            data.setInfusionEnergy(data.getMaxInfusionEnergy());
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
            TaglockKitItem.bindEntityToStack(single, target);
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
            SoulInfusionManager.onLeftClickEntityWithFocus(sp, target);
        }
    }

    @SubscribeEvent
    public static void onUseItemStop(LivingEntityUseItemEvent.Stop event) {
        if (event.getEntity().level().isClientSide || !(event.getEntity() instanceof ServerPlayer sp)) return;
        if (WitcheryCompat.isWitchHand(event.getItem())) {
            int elapsed = event.getItem().getUseDuration() - event.getDuration();
            SoulInfusionManager.onReleaseFocus(sp, elapsed);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        Level level = event.getLevel();

        // Native witchery:broom_enchanted -> Wood specialization cycle (Shift+RC) & Agile Aerial Soar (RC in air)
        if (WitcheryCompat.isEnchantedBroom(stack)) {
            if (event.isCanceled()) return;
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide) {
                    int next = (EnchantedBroomItem.getBroomWood(stack).ordinal() + 1) % EnchantedBroomItem.BroomWood.values().length;
                    stack.getOrCreateTag().putInt("BroomWoodIdx", next);
                    EnchantedBroomItem.BroomWood w = EnchantedBroomItem.BroomWood.values()[next];
                    player.displayClientMessage(Component.literal("🧹 Madera de Escoba: " + w.title).withStyle(w.color), true);
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
                return;
            }
            if (!player.getCooldowns().isOnCooldown(stack.getItem())) {
                EnchantedBroomItem.BroomWood wood = EnchantedBroomItem.getBroomWood(stack);
                Vec3 look = player.getLookAngle();
                player.setDeltaMovement(look.x * wood.thrust, Math.max(0.45, look.y * wood.thrust), look.z * wood.thrust);
                player.hurtMarked = true;
                player.resetFallDistance();
                if (!level.isClientSide) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, true, false));
                    if (wood == EnchantedBroomItem.BroomWood.ROWAN) {
                        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 1, true, false));
                    }
                    level.playSound(null, player.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.6f, 1.35f);
                    player.getCooldowns().addCooldown(stack.getItem(), wood == EnchantedBroomItem.BroomWood.ALDER ? 14 : 20);
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            }
            return;
        }

        // Native witchery:witch_hand -> Trigger Soul Infusion active power (instant fallback if native item has no use duration)
        if (WitcheryCompat.isWitchHand(stack)) {
            if (!level.isClientSide && player instanceof ServerPlayer sp && !player.getCooldowns().isOnCooldown(stack.getItem())) {
                SoulInfusionManager.onReleaseFocus(sp, 25);
                player.getCooldowns().addCooldown(stack.getItem(), 15);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            return;
        }

        if (!WitcheryCompat.isExactVoodooPoppet(stack)) return;

        ItemStack off = player.getOffhandItem();

        // 1. Bind Taglock from offhand (Shift + Right-click)
        if (player.isShiftKeyDown()
                && WitcheryCompat.isTaglockKit(off)
                && !TaglockKitItem.getBoundName(off).isEmpty()) {
            if (!level.isClientSide && level instanceof ServerLevel sl) {
                var tag = stack.getOrCreateTag();
                if (!tag.contains("PoppetMode")) {
                    tag.putInt("PoppetMode", VoodooPoppetItem.MODE_DEATH_WARD);
                }
                if (off.hasTag() && off.getTag().getBoolean("IsDecoy")) {
                    tag.putBoolean("IsDecoy", true);
                    tag.putString("BoundName", TaglockKitItem.getBoundName(off));
                } else {
                    UUID id = TaglockKitItem.getBoundUUID(off);
                    if (id != null) tag.putUUID("BoundUUID", id);
                    tag.putString("BoundName", TaglockKitItem.getBoundName(off));
                    tag.putBoolean("IsDecoy", false);
                }
                sl.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.9f, 1.1f);
                player.displayClientMessage(Component.literal("🪆 Muñeco Vudú atado a: " + TaglockKitItem.getBoundName(off))
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            return;
        }

        // 2. Cycle Coven Mode (Shift + Right-click without filled Taglock)
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                int next = (VoodooPoppetItem.getMode(stack) + 1) % 3;
                stack.getOrCreateTag().putInt("PoppetMode", next);
                player.displayClientMessage(Component.literal("🪆 Modo del Muñeco: " + VoodooPoppetItem.modeLabel(next))
                        .withStyle(ChatFormatting.GOLD), true);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            return;
        }

        // 3. Active Voodoo invocation when mode is Yank or Silence
        int mode = VoodooPoppetItem.getMode(stack);
        if (stack.hasTag() && stack.getTag().contains("PoppetMode")
                && (mode == VoodooPoppetItem.MODE_VOODOO_YANK || mode == VoodooPoppetItem.MODE_SILENCE_PIN)) {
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
                    Entity found = TaglockKitItem.findBoundEntity(sl, stack);
                    if (!(found instanceof LivingEntity victim) || victim.level() != sl) {
                        player.displayClientMessage(Component.literal("Ata primero un Taglock válido en la mano secundaria (Shift+Clic der.).")
                                .withStyle(ChatFormatting.RED), true);
                    } else {
                        if (mode == VoodooPoppetItem.MODE_VOODOO_YANK) {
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

        for (int i = 0; i < player.getInventory().items.size(); i++) {
            ItemStack s = player.getInventory().items.get(i);
            // Only intercept native witchery:voodoo_poppet when configured with addon Death Ward mode
            if (WitcheryCompat.isExactVoodooPoppet(s)
                    && s.hasTag() && s.getTag().contains("PoppetMode")
                    && VoodooPoppetItem.getMode(s) == VoodooPoppetItem.MODE_DEATH_WARD) {
                UUID bound = TaglockKitItem.getBoundUUID(s);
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
        if (player == null || player.level().isClientSide || player.getAbilities().instabuild) return;
        ItemStack held = player.getMainHandItem();
        if (!WitcheryCompat.isBoline(held)) return;

        BlockState state = event.getState();
        BlockPos pos = event.getPos();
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
            player.setItemInHand(snap.hand(), snap.original());
        } else if (cur.is(snap.original().getItem())) {
            if (cur.isDamageableItem() && cur.getDamageValue() > 0) {
                cur.setDamageValue(0);
            }
            if (cur.getCount() < snap.original().getCount()) {
                cur.setCount(snap.original().getCount());
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING_CHALK_RESTORES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (WitcheryCompat.isWitchChalkItem(stack)) {
            event.getToolTip().add(Component.literal("✦ Tiza Infinita (no se consume al trazar círculos)").withStyle(ChatFormatting.GOLD));
            return;
        }
        if (WitcheryCompat.isMysticBranch(stack)) {
            MysticBranchItem.WandWood wood = MysticBranchItem.getWood(stack);
            MysticBranchItem.WandCore core = MysticBranchItem.getCore(stack);
            event.getToolTip().add(Component.literal("Madera: " + wood.label + " (" + wood.bonus + ")").withStyle(wood.color));
            event.getToolTip().add(Component.literal("Núcleo: " + core.label + " (" + core.bonus + ")").withStyle(core.color));
            event.getToolTip().add(Component.translatable("item.witchery_expansion.mystic_branch.desc").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.translatable("item.witchery_expansion.mystic_branch.desc2").withStyle(ChatFormatting.DARK_PURPLE));
        } else if (WitcheryCompat.isBoline(stack)) {
            event.getToolTip().add(Component.translatable("item.witchery_expansion.boline.desc").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.translatable("item.witchery_expansion.boline.desc2").withStyle(ChatFormatting.DARK_GREEN));
        } else if (WitcheryCompat.isTaglockKit(stack)) {
            String bound = TaglockKitItem.getBoundName(stack);
            if (!bound.isEmpty()) {
                event.getToolTip().add(Component.literal("Vínculo Vudú: " + bound).withStyle(ChatFormatting.RED));
            } else {
                event.getToolTip().add(Component.literal("Shift+Clic der. en criatura/jefe o lecho (con Amatista/Cuarzo para señuelo)").withStyle(ChatFormatting.DARK_GRAY));
            }
        } else if (WitcheryCompat.isWitchHand(stack)) {
            event.getToolTip().add(Component.translatable("item.witchery_expansion.soul_infusion_focus.desc").withStyle(ChatFormatting.AQUA));
            event.getToolTip().add(Component.translatable("item.witchery_expansion.soul_infusion_focus.desc2").withStyle(ChatFormatting.GRAY));
        } else if (WitcheryCompat.isEnchantedBroom(stack)) {
            EnchantedBroomItem.BroomWood w = EnchantedBroomItem.getBroomWood(stack);
            event.getToolTip().add(Component.literal(w.title).withStyle(w.color));
            event.getToolTip().add(Component.translatable("item.witchery_expansion.enchanted_broom.desc").withStyle(ChatFormatting.GRAY));
        } else if (WitcheryCompat.isExactVoodooPoppet(stack) && stack.hasTag() && stack.getTag().contains("PoppetMode")) {
            event.getToolTip().add(Component.literal("Modo del Aquelarre: " + VoodooPoppetItem.modeLabel(VoodooPoppetItem.getMode(stack))).withStyle(ChatFormatting.GOLD));
            String bound = TaglockKitItem.getBoundName(stack);
            event.getToolTip().add(Component.literal("Atado a: " + (bound.isEmpty() ? "Portadora (Auto)" : bound)).withStyle(ChatFormatting.LIGHT_PURPLE));
            event.getToolTip().add(Component.translatable("item.witchery_expansion.voodoo_poppet.desc").withStyle(ChatFormatting.GRAY));
        }
    }
}
