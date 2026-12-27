package com.brianchirinos.witcheryexpansion.event;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.entity.ModEntities;
import com.brianchirinos.witcheryexpansion.entity.WhiteAurorEntity;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.item.MirrorArmorItem;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import com.brianchirinos.witcheryexpansion.world.LegacyWorldSavedData;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Ported 1.7.10 world-level & faction mechanics integrated softly via WitcheryCompat & SavedData:
 * - Crystal Ball Altar Nexus (36m link + remote nature siphon recharging nearby witches)
 * - Warded Braziers (24m owner-linked protective ward)
 * - Curse Bringer Fetish (14m intruder hex aura)
 * - Inquisition Cloak camouflage & Grand Inquisitor raid triggered by high Notoriety
 * - 5 Witch Clothing / Mirror Armor Styles (Classic, Archmage, Druid, Void, Gothic)
 * - Enchanted Broom owner lock
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class LegacyWorldMechanicsEvents {
    private static final String[] STYLE_IDS = {"classic", "archmage", "druid", "void", "gothic"};
    private static final int[] STYLE_COLORS = {0x3A2449, 0x2B4C7E, 0x2E5E3E, 0x1B1429, 0x5C1A1B};

    private LegacyWorldMechanicsEvents() {
    }

    public static boolean isWearingInquisitorCloak(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof MirrorArmorItem ma && ma.isInquisitorCloak();
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        BlockState state = event.getPlacedBlock();
        String dim = sl.dimension().location().toString();
        if (WitcheryCompat.isBrazier(state)) {
            LegacyWorldSavedData.get(sl).setWardedBrazier(dim, event.getPos(), sp.getUUID(), sp.getScoreboardName());
            sp.sendSystemMessage(Component.literal("✦ Brasero Guardián consagrado (radio 24m).")
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        BlockState state = event.getState();
        String dim = sl.dimension().location().toString();
        LegacyWorldSavedData data = LegacyWorldSavedData.get(sl);
        if (WitcheryCompat.isCrystalBall(state)) {
            data.removeCrystalLink(dim, event.getPos());
            data.removeLeyNode(dim, event.getPos());
        }
        if (WitcheryCompat.isBrazier(state)) data.removeWardedBrazier(dim, event.getPos());
        if (WitcheryCompat.isFetish(state)) data.removeCurseFetish(dim, event.getPos());
    }

    @SubscribeEvent
    public static void onBlockInteract(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (!sp.isShiftKeyDown()) return;

        ServerLevel sl = sp.serverLevel();
        BlockPos pos = event.getPos();
        BlockState state = sl.getBlockState(pos);
        String dim = sl.dimension().location().toString();
        LegacyWorldSavedData data = LegacyWorldSavedData.get(sl);

        // 1. Crystal Ball Altar Nexus (36m search + nature siphon count + Biome Ley Node attunement)
        if (WitcheryCompat.isCrystalBall(state)) {
            BlockPos altarPos = findNearestAltar(sl, pos, 36);
            int nature = countNaturePower(sl, pos, 10);
            var biomeAff = com.brianchirinos.witcheryexpansion.world.LeyShrineFeature.resolveBiomeAffinity(sl.getBiome(pos));
            boolean shrineBoosted = hasNearbyLeyShrine(sl, pos, 12);
            data.setLeyNode(dim, pos, biomeAff.getId(), shrineBoosted);
            if (altarPos != null) {
                data.setCrystalLink(dim, pos, altarPos, nature);
                double dist = Math.sqrt(pos.distSqr(altarPos));
                sp.sendSystemMessage(Component.literal("§5§l[Nexo de Cristal de Altar]§r"));
                sp.sendSystemMessage(Component.literal("§a✔ Altar vinculado en: §f"
                        + altarPos.getX() + ", " + altarPos.getY() + ", " + altarPos.getZ()
                        + " §7(" + (int) dist + "m)"));
                sp.sendSystemMessage(Component.literal("§2✿ Sifón de Naturaleza: §f+" + nature
                        + " §7poder retransmitido a brujas cercanas."));
                sp.sendSystemMessage(Component.translatable("message.witchery_expansion.ley_node.linked",
                                Component.translatable(biomeAff.getTranslationKey()).getString(),
                                shrineBoosted ? "★ Arboleda Sagrada (+recarga)" : "Nodo de bioma")
                        .withStyle(ChatFormatting.AQUA));
                sl.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5,
                        20, 0.4, 0.4, 0.4, 0.06);
                sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.2f);
            } else {
                sp.sendSystemMessage(Component.translatable("message.witchery_expansion.ley_node.solo",
                                Component.translatable(biomeAff.getTranslationKey()).getString())
                        .withStyle(ChatFormatting.AQUA));
                sp.sendSystemMessage(Component.literal("§eℹ No se detectó ningún Altar en 36m (solo recarga de Nodo de Línea Ley)."));
                sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 0.9f);
            }
            event.setCanceled(true);
            return;
        }

        // 2. Warded Brazier toggle/register
        if (WitcheryCompat.isBrazier(state)) {
            data.setWardedBrazier(dim, pos, sp.getUUID(), sp.getScoreboardName());
            sp.sendSystemMessage(Component.literal("✦ Brasero Guardián activo y vinculado a " + sp.getScoreboardName() + " (radio 24m).")
                    .withStyle(ChatFormatting.GOLD));
            sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5,
                    16, 0.3, 0.4, 0.3, 0.02);
            event.setCanceled(true);
            return;
        }

        // 3. Curse Bringer Fetish consecration
        if (WitcheryCompat.isFetish(state)) {
            data.setCurseFetish(dim, pos, sp.getUUID(), sp.getScoreboardName());
            sp.sendSystemMessage(Component.literal("☠ Fetiche consagrado como Portador de Maldiciones (radio 14m).")
                    .withStyle(ChatFormatting.DARK_PURPLE));
            sl.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    18, 0.35, 0.5, 0.35, 0.04);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onItemRightClick(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        ItemStack stack = event.getItemStack();

        // 1. Enchanted Broom owner lock (native witchery:enchanted_broom)
        if (WitcheryCompat.isEnchantedBroom(stack)) {
            var tag = stack.getOrCreateTag();
            if (!tag.hasUUID("BroomOwnerUUID")) {
                tag.putUUID("BroomOwnerUUID", sp.getUUID());
                tag.putString("BroomOwnerName", sp.getScoreboardName());
                sp.sendSystemMessage(Component.literal("✦ Esta escoba ha sido vinculada a " + sp.getScoreboardName() + ".")
                        .withStyle(ChatFormatting.AQUA));
            } else if (!tag.getUUID("BroomOwnerUUID").equals(sp.getUUID()) && !sp.hasPermissions(2)) {
                sp.sendSystemMessage(Component.literal("✖ Esta escoba pertenece a " + tag.getString("BroomOwnerName") + ".")
                        .withStyle(ChatFormatting.RED));
                event.setCanceled(true);
                return;
            }
        }

        // 2. 5 Witch Clothing / Mirror Armor Styles via Shift+Right-click
        if (sp.isShiftKeyDown() && WitcheryCompat.isWitcheryGarment(stack)
                && (stack.getItem() instanceof MirrorArmorItem || stack.getItem() instanceof net.minecraft.world.item.ArmorItem)) {
            var tag = stack.getOrCreateTag();
            int next = (tag.getInt("WitchStyle") + 1) % STYLE_IDS.length;
            tag.putInt("WitchStyle", next);
            if (stack.getItem() instanceof DyeableLeatherItem dyeable) {
                dyeable.setColor(stack, STYLE_COLORS[next]);
            }
            sp.sendSystemMessage(Component.literal("✦ Estilo cambiado a: ")
                    .withStyle(ChatFormatting.LIGHT_PURPLE)
                    .append(Component.translatable("witchery_expansion.style." + STYLE_IDS[next])
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
            sp.level().playSound(null, sp.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.8f, 1.15f);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.hasTag() && stack.getTag().contains("WitchStyle")) {
            int style = Math.floorMod(stack.getTag().getInt("WitchStyle"), STYLE_IDS.length);
            event.getToolTip().add(Component.literal("Estilo: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.translatable("witchery_expansion.style." + STYLE_IDS[style])
                            .withStyle(ChatFormatting.LIGHT_PURPLE)));
        }
        if (WitcheryCompat.isEnchantedBroom(stack) && stack.hasTag() && stack.getTag().contains("BroomOwnerName")) {
            event.getToolTip().add(Component.literal("Dueño: " + stack.getTag().getString("BroomOwnerName"))
                    .withStyle(ChatFormatting.AQUA));
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (!(event.getNewTarget() instanceof Player target)) return;

        // Inquisitor Cloak camouflage against Witch Hunters & White Aurors
        if (WitcheryCompat.isWitchHunterEntity(event.getEntity()) && isWearingInquisitorCloak(target)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (!(event.player instanceof ServerPlayer sp)) return;
        ServerLevel sl = sp.serverLevel();
        String dim = sl.dimension().location().toString();

        // Every 2 seconds: Crystal Ball Nexus recharge, Warded Brazier sanctuary, Curse Bringer Fetish
        if (sp.tickCount % 40 == 0) {
            LegacyWorldSavedData data = LegacyWorldSavedData.get(sl);

            for (LegacyWorldSavedData.CrystalLink cl : data.allCrystalLinks()) {
                if (cl.dim().equals(dim) && cl.crystalPos().distSqr(sp.blockPosition()) <= 256.0) {
                    MagicDataProvider.get(sp).ifPresent(md -> {
                        float bonus = 1.5f + Math.min(4.0f, cl.natureBonus() * 0.1f);
                        md.setInfusionEnergy(Math.min(md.getMaxInfusionEnergy(), md.getInfusionEnergy() + bonus));
                    });
                    break;
                }
            }

            LegacyWorldSavedData.WardedBlock wb = data.findNearbyWardedBrazier(dim, sp.blockPosition(), 24.0);
            if (wb != null && wb.ownerUuid().equals(sp.getUUID())) {
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 0, true, false));
            }
        }

        // Every 5 seconds: Curse Bringer Fetish curses intruders within 14m
        if (sp.tickCount % 100 == 0) {
            LegacyWorldSavedData data = LegacyWorldSavedData.get(sl);
            for (LegacyWorldSavedData.WardedBlock cf : data.allCurseFetishes()) {
                if (!cf.dim().equals(dim)) continue;
                AABB box = new AABB(cf.pos()).inflate(14.0);
                List<LivingEntity> intruders = sl.getEntitiesOfClass(LivingEntity.class, box, e -> {
                    if (e instanceof Player p) return !p.getUUID().equals(cf.ownerUuid()) && !p.isCreative();
                    return e instanceof Mob m && m.getTarget() != null;
                });
                for (LivingEntity intr : intruders) {
                    intr.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 0));
                    intr.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
                    intr.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
                    sl.sendParticles(ParticleTypes.WITCH, intr.getX(), intr.getY() + 1.0, intr.getZ(),
                            6, 0.3, 0.4, 0.3, 0.03);
                }
            }
        }

        // Every 60 seconds: check Grand Inquisitor raid for high Notoriety witches (if not wearing Inquisitor Cloak)
        if (sp.tickCount % 1200 == 0 && !isWearingInquisitorCloak(sp) && !sp.isCreative()) {
            MagicDataProvider.get(sp).ifPresent(md -> {
                if (md.getNotoriety() >= 60 && sl.random.nextFloat() < 0.12f) {
                    long now = sl.getGameTime();
                    if (now >= sp.getPersistentData().getLong("WITCInqRaidCd")) {
                        sp.getPersistentData().putLong("WITCInqRaidCd", now + 24000L);
                        triggerInquisitionRaid(sl, sp);
                    }
                }
            });
        }
    }

    public static void triggerInquisitionRaid(ServerLevel sl, ServerPlayer target) {
        WhiteAurorEntity leader = ModEntities.WHITE_AUROR.get().create(sl);
        if (leader != null) {
            leader.moveTo(target.getX() + 10, target.getY(), target.getZ() + 10, 0f, 0f);
            leader.setCustomName(Component.literal("Inquisidor Mayor").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            leader.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.INQUISITOR_CROSSBOW.get()));
            leader.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.INQUISITOR_CLOAK.get()));
            leader.setDropChance(EquipmentSlot.MAINHAND, 0.5f);
            leader.setDropChance(EquipmentSlot.CHEST, 0.5f);
            leader.setTarget(target);
            sl.addFreshEntity(leader);
        }
        for (int i = 0; i < 2; i++) {
            WhiteAurorEntity guard = ModEntities.WHITE_AUROR.get().create(sl);
            if (guard != null) {
                guard.moveTo(target.getX() - 8 + i * 4, target.getY(), target.getZ() + 8, 0f, 0f);
                guard.setCustomName(Component.literal("Guardia de la Inquisición").withStyle(ChatFormatting.YELLOW));
                guard.setTarget(target);
                sl.addFreshEntity(guard);
            }
        }
        sl.playSound(null, target.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.4f, 0.85f);
        target.sendSystemMessage(Component.literal("⚖ ¡El Inquisidor Mayor y su guardia han llegado para juzgar tu Notoriedad!")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    @SubscribeEvent
    public static void onHobgoblinBarrierHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp) || sp.level().isClientSide) return;
        ServerLevel sl = sp.serverLevel();
        long now = sl.getGameTime();
        if (now - sp.getPersistentData().getLong("WITCHobgoblinBarrierTime") < 160L) return;

        var data = LegacyWorldSavedData.get(sl);
        var nearby = sl.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                new AABB(sp.blockPosition()).inflate(20.0),
                e -> WitcheryCompat.isGoblinEntity(e) && e.isAlive());
        for (var goblin : nearby) {
            var gs = data.getGoblinState(goblin.getUUID());
            if (gs != null && sp.getUUID().equals(gs.ownerUuid())) {
                sp.getPersistentData().putLong("WITCHobgoblinBarrierTime", now);
                event.setAmount(Math.max(0.0f, event.getAmount() * 0.15f));
                sl.sendParticles(ParticleTypes.ENCHANT, sp.getX(), sp.getY() + 1.0, sp.getZ(), 20, 0.5, 0.6, 0.5, 0.15);
                sl.playSound(null, sp.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.9f, 1.3f);
                sp.displayClientMessage(Component.literal("🛡 ¡Tu Hobgoblin sucesor absorbe el 85% del golpe!")
                        .withStyle(ChatFormatting.GOLD), true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onStatueWorshipSiphon(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (!(event.player instanceof ServerPlayer sp) || sp.tickCount % 40 != 0) return;
        ServerLevel sl = sp.serverLevel();
        var data = LegacyWorldSavedData.get(sl);
        int worshippers = 0;
        for (var gs : data.allGoblinStates()) {
            if (sp.getUUID().equals(gs.ownerUuid())) {
                worshippers++;
            }
        }
        if (worshippers <= 0) return;
        int gain = Math.min(200, 40 * worshippers);
        MagicDataProvider.get(sp).ifPresent(d -> {
            if (d.getInfusionEnergy() < d.getMaxInfusionEnergy()) {
                d.addInfusionEnergy(gain);
                WitcheryCompat.pushAddonEnergyToBase(sp, d);
            }
        });
    }

    private static BlockPos findNearestAltar(ServerLevel sl, BlockPos center, int radius) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                for (int dy = -6; dy <= 6; dy++) {
                    BlockPos bp = center.offset(dx, dy, dz);
                    if (WitcheryCompat.isAltar(sl.getBlockState(bp))) {
                        double d = center.distSqr(bp);
                        if (d < bestDist) {
                            bestDist = d;
                            best = bp;
                        }
                    }
                }
            }
        }
        return best;
    }

    private static boolean hasNearbyLeyShrine(ServerLevel sl, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx += 1) {
            for (int dz = -radius; dz <= radius; dz += 1) {
                for (int dy = -3; dy <= 3; dy++) {
                    BlockPos bp = center.offset(dx, dy, dz);
                    if (sl.getBlockState(bp).is(Blocks.AMETHYST_BLOCK)
                            && sl.getBlockState(bp.above()).is(Blocks.AMETHYST_CLUSTER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static int countNaturePower(ServerLevel sl, BlockPos center, int radius) {
        int count = 0;
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                for (int dy = -2; dy <= 3; dy++) {
                    BlockState st = sl.getBlockState(center.offset(dx, dy, dz));
                    if (st.is(BlockTags.LEAVES) || st.is(BlockTags.FLOWERS) || st.is(Blocks.GRASS) || st.is(BlockTags.LOGS)) {
                        count++;
                    }
                }
            }
        }
        return Math.min(count, 40);
    }
}
