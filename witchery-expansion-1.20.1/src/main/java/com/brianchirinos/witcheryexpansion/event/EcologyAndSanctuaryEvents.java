package com.brianchirinos.witcheryexpansion.event;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.block.ApothecaryBlockEntity;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.brianchirinos.witcheryexpansion.world.LegacyWorldSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.List;

/**
 * Cohesive nature, sanctuary, and ecology mechanics inspired by Mana and Artifice
 * integrated natively into Witchery Expansion:
 * 1. Native Hobgoblin Farming & Replanting (restores 1.7.10 crop harvesting + container deposit).
 * 2. Sacred Grove / Biome Ley Node resonance (capped affinity-matched recharge).
 * 3. Subtle vanilla ecosystem reactions by MajorPath and dominant Affinity (with real trade-offs!).
 * 4. Clearing Serenity ward enforcement (suppresses natural hostile spawns & Phantom aggro).
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class EcologyAndSanctuaryEvents {
    private static final double AFFINITY_THRESHOLD = 25.0;

    private EcologyAndSanctuaryEvents() {
    }

    // ---- #3: Mark preferred container/jar for bound Hobgoblins (Shift+Right-Click with Stick or Boline) ----
    @SubscribeEvent
    public static void onMarkGoblinStorage(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer sp) || !sp.isShiftKeyDown()) return;
        ItemStack held = sp.getMainHandItem();
        if (!held.is(Items.STICK) && !WitcheryCompat.isBoline(held)) return;

        ServerLevel sl = sp.serverLevel();
        BlockPos pos = event.getPos();
        BlockEntity be = sl.getBlockEntity(pos);
        if (!(be instanceof Container)) return;

        LegacyWorldSavedData data = LegacyWorldSavedData.get(sl);
        boolean ownsGoblin = data.allGoblinStates().stream().anyMatch(gs -> sp.getUUID().equals(gs.ownerUuid()));
        if (!ownsGoblin) return;

        data.setGoblinStorageMark(sp.getUUID(), sl.dimension().location().toString(), pos);
        sp.displayClientMessage(Component.translatable("message.witchery_expansion.hobgoblin.storage_marked",
                pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.GREEN), true);
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                8, 0.3, 0.2, 0.3, 0.02);
        event.setCanceled(true);
    }

    // ---- #3: Restored 1.7.10 Hobgoblin crop harvesting + auto-replanting + container deposit ----
    // ---- #5: Biome Ley Node capped recharge & gentle affinity shimmer ----
    // ---- #8: Subtle vanilla ecology reactions by Affinity & MajorPath ----
    @SubscribeEvent
    public static void onPlayerEcologyTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (!(event.player instanceof ServerPlayer sp)) return;
        ServerLevel sl = sp.serverLevel();
        String dim = sl.dimension().location().toString();

        // Every 3 seconds: bound Hobgoblins around the player tend ripe crops gently & auto-replant
        if (sp.tickCount % 60 == 0) {
            tickBoundHobgoblinFarming(sl, sp, dim);
        }

        // Every 2 seconds: Ley Node affinity bonus recharge
        if (sp.tickCount % 40 == 0) {
            LegacyWorldSavedData data = LegacyWorldSavedData.get(sl);
            LegacyWorldSavedData.LeyNode node = data.findNearbyLeyNode(dim, sp.blockPosition(), 20.0);
            if (node != null) {
                Affinity aff = Affinity.byId(node.affinityId());
                float gain = node.shrineBoosted() ? 3.2f : 1.5f;
                MagicDataProvider.get(sp).ifPresent(md -> {
                    // Deep underground Storm dampener trade-off
                    float adj = (aff == Affinity.STORM && sp.getY() < 0) ? gain * 0.5f : gain;
                    md.setInfusionEnergy(Math.min(md.getMaxInfusionEnergy(), md.getInfusionEnergy() + adj));
                    md.shiftAffinity(aff, 0.08f);
                });
                int rgb = aff.getColor();
                DustParticleOptions dust = new DustParticleOptions(new Vector3f(
                        ((rgb >> 16) & 0xFF) / 255.0f,
                        ((rgb >> 8) & 0xFF) / 255.0f,
                        (rgb & 0xFF) / 255.0f), 0.9f);
                sl.sendParticles(dust, node.pos().getX() + 0.5, node.pos().getY() + 1.0, node.pos().getZ() + 0.5,
                        3, 0.45, 0.35, 0.45, 0.0);
            }
        }

        // Every 5 seconds: subtle vanilla ecology reactions + Familiar Omens!
        if (sp.tickCount % 100 == 0) {
            applyEcologyReactions(sl, sp);
            checkFamiliarOmens(sl, sp, dim);
        }
    }

    /**
     * Familiar Omens: a witch with a bound Familiar (Cat, Owl, or Toad) receives subtle folklore warnings
     * when Witch Hunters/Aurors, Rival Witches, or undiscovered Ley Nodes are nearby (rate-limited to 35s).
     */
    private static void checkFamiliarOmens(ServerLevel sl, ServerPlayer sp, String dim) {
        long now = sl.getGameTime();
        if (now - sp.getPersistentData().getLong("WITCLastFamiliarOmen") < 700L) return;

        MagicDataProvider.get(sp).ifPresent(md -> {
            String fam = md.getBoundFamiliarType();
            if (fam.isEmpty()) return;
            String famName = md.getFamiliarName().isBlank() ? "Familiar" : md.getFamiliarName();

            // 1. Threat Omen: Witch Hunters, White Aurors, or Rival Coven Witches within 34 blocks
            List<Mob> hunters = sl.getEntitiesOfClass(Mob.class, new AABB(sp.blockPosition()).inflate(34.0),
                    m -> m.isAlive() && (WitcheryCompat.isWitchHunterEntity(m)
                            || m instanceof com.brianchirinos.witcheryexpansion.entity.RivalWitchEntity));
            if (!hunters.isEmpty()) {
                sp.getPersistentData().putLong("WITCLastFamiliarOmen", now);
                Mob threat = hunters.get(0);
                var sound = switch (fam) {
                    case "cat" -> SoundEvents.CAT_HISS;
                    case "owl" -> SoundEvents.PARROT_IMITATE_PHANTOM;
                    default -> SoundEvents.FROG_HURT;
                };
                sl.playSound(null, sp.blockPosition(), sound, SoundSource.PLAYERS, 0.85f, 1.1f);
                sl.sendParticles(ParticleTypes.WITCH, sp.getX(), sp.getY() + 1.3, sp.getZ(), 8, 0.3, 0.3, 0.3, 0.02);
                sp.displayClientMessage(Component.translatable("message.witchery_expansion.familiar_omen_threat",
                                famName, threat.getName().getString(), Math.round(sp.distanceTo(threat)))
                        .withStyle(ChatFormatting.GOLD), true);
                return;
            }

            // 2. Ley Node Omen: Owl or Cat senses an active Ley Node within 28 blocks
            LegacyWorldSavedData.LeyNode node = LegacyWorldSavedData.get(sl).findNearbyLeyNode(dim, sp.blockPosition(), 28.0);
            if (node != null && sp.blockPosition().distSqr(node.pos()) > 64.0) {
                sp.getPersistentData().putLong("WITCLastFamiliarOmen", now + 500L);
                var sound = "cat".equals(fam) ? SoundEvents.CAT_PURR : SoundEvents.AMETHYST_BLOCK_CHIME;
                sl.playSound(null, sp.blockPosition(), sound, SoundSource.PLAYERS, 0.7f, 1.25f);
                sp.displayClientMessage(Component.translatable("message.witchery_expansion.familiar_omen_ley",
                                famName, node.affinityId())
                        .withStyle(ChatFormatting.AQUA), true);
            }
        });
    }

    /**
     * Wild Swamp Witch Kinship & Barter:
     * - Wearing >= 2 Witchery garments (when NOT a White Witch / Auror) earns professional courtesy from vanilla Witches.
     * - Right-clicking a peaceful vanilla Witch with an Emerald or Silver Witch Coin trades for rare swamp/Witchery reagents!
     */
    @SubscribeEvent
    public static void onWildWitchBarter(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (!(event.getTarget() instanceof net.minecraft.world.entity.monster.Witch witch)) return;

        int garments = com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.countWornWitchGarments(sp);
        boolean isAuror = MagicDataProvider.get(sp).map(d -> d.getMajorPath() == MajorPath.WHITE_WITCH).orElse(false);
        if (garments < 2 || isAuror) return;

        ItemStack held = sp.getMainHandItem();
        boolean validCoin = held.is(Items.EMERALD)
                || held.is(com.brianchirinos.witcheryexpansion.item.ModItems.SILVER_WITCH_COIN.get())
                || held.is(Items.GOLD_INGOT);
        if (!validCoin) {
            sp.displayClientMessage(Component.translatable("message.witchery_expansion.wild_witch_greet")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            event.setCanceled(true);
            return;
        }

        ServerLevel sl = sp.serverLevel();
        long now = sl.getGameTime();
        if (now - witch.getPersistentData().getLong("WITCLastBarter") < 200L) return;
        witch.getPersistentData().putLong("WITCLastBarter", now);

        if (!sp.getAbilities().instabuild) held.shrink(1);

        int roll = sl.random.nextInt(5);
        ItemStack gift = switch (roll) {
            case 0 -> WitcheryCompat.createResolvedStack(2, Items.SPIDER_EYE, "witchery:seedsbelladonna", "witchery:belladonna_flower");
            case 1 -> WitcheryCompat.createResolvedStack(2, Items.BEETROOT_SEEDS, "witchery:seedsmandrake", "witchery:mandrake_root");
            case 2 -> WitcheryCompat.createResolvedStack(2, Items.LILY_PAD, "witchery:seedsartichoke", "witchery:spanishmoss");
            case 3 -> WitcheryCompat.createResolvedStack(2, Items.RABBIT_FOOT, "witchery:bat_wool", "witchery:dog_tongue");
            default -> WitcheryCompat.createResolvedStack(2, Items.GLOWSTONE_DUST, "witchery:mutandis", "witchery:whiff_of_magic");
        };

        ItemEntity drop = new ItemEntity(sl, witch.getX(), witch.getY() + 1.1, witch.getZ(), gift);
        net.minecraft.world.phys.Vec3 push = sp.position().subtract(witch.position()).normalize().scale(0.25);
        drop.setDeltaMovement(push.x, 0.2, push.z);
        sl.addFreshEntity(drop);
        sl.playSound(null, witch.blockPosition(), SoundEvents.WITCH_CELEBRATE, SoundSource.NEUTRAL, 0.9f, 1.15f);
        sl.sendParticles(ParticleTypes.WITCH, witch.getX(), witch.getY() + 1.3, witch.getZ(), 14, 0.35, 0.4, 0.35, 0.04);
        sp.displayClientMessage(Component.translatable("message.witchery_expansion.wild_witch_barter",
                        gift.getCount(), gift.getHoverName().getString())
                .withStyle(ChatFormatting.GREEN), true);
        event.setCanceled(true);
    }

    private static void tickBoundHobgoblinFarming(ServerLevel sl, ServerPlayer sp, String dim) {
        LegacyWorldSavedData data = LegacyWorldSavedData.get(sl);
        List<Mob> goblins = sl.getEntitiesOfClass(Mob.class,
                new AABB(sp.blockPosition()).inflate(28.0),
                m -> WitcheryCompat.isGoblinEntity(m) && m.isAlive());
        if (goblins.isEmpty()) return;

        LegacyWorldSavedData.GoblinStorageMark mark = data.getGoblinStorageMark(sp.getUUID());
        BlockPos markedPos = (mark != null && mark.dim().equals(dim)) ? mark.pos() : null;

        for (Mob goblin : goblins) {
            LegacyWorldSavedData.GoblinState gs = data.getGoblinState(goblin.getUUID());
            if (gs == null || !sp.getUUID().equals(gs.ownerUuid())) continue;

            // Gentle harvest: max 1 ripe crop per 3s per bound Hobgoblin (cozy, never industrial!)
            BlockPos origin = goblin.blockPosition();
            BlockPos ripePos = findRipeCrop(sl, origin, 10);
            if (ripePos == null) continue;

            BlockState st = sl.getBlockState(ripePos);
            List<ItemStack> drops = Block.getDrops(st, sl, ripePos, null, goblin, ItemStack.EMPTY);
            BlockState replant = replantStateFor(st);
            if (replant != null) {
                sl.setBlockAndUpdate(ripePos, replant);
            } else {
                sl.removeBlock(ripePos, false);
            }

            sl.playSound(null, ripePos, SoundEvents.CROP_BREAK, SoundSource.NEUTRAL, 0.5f, 1.15f);
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, ripePos.getX() + 0.5, ripePos.getY() + 0.4, ripePos.getZ() + 0.5,
                    4, 0.2, 0.2, 0.2, 0.02);

            Container targetContainer = findStorageContainer(sl, origin, markedPos);
            for (ItemStack drop : drops) {
                if (drop.isEmpty()) continue;
                ItemStack leftover = targetContainer != null ? insertIntoContainer(targetContainer, drop.copy()) : drop.copy();
                if (!leftover.isEmpty()) {
                    sl.addFreshEntity(new ItemEntity(sl, ripePos.getX() + 0.5, ripePos.getY() + 0.4, ripePos.getZ() + 0.5, leftover));
                }
            }
        }
    }

    public static BlockPos findRipeCrop(ServerLevel sl, BlockPos center, int radius) {
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos bp = center.offset(dx, dy, dz);
                    BlockState st = sl.getBlockState(bp);
                    if (isRipeCrop(st)) return bp;
                }
            }
        }
        return null;
    }

    public static boolean isRipeCrop(BlockState st) {
        if (st.getBlock() instanceof CropBlock crop) {
            return crop.isMaxAge(st);
        }
        if (st.getBlock() instanceof NetherWartBlock) {
            return st.getValue(NetherWartBlock.AGE) >= 3;
        }
        return false;
    }

    public static BlockState replantStateFor(BlockState st) {
        if (st.getBlock() instanceof CropBlock crop) {
            return crop.getStateForAge(0);
        }
        if (st.getBlock() instanceof NetherWartBlock) {
            return st.setValue(NetherWartBlock.AGE, 0);
        }
        return null;
    }

    public static Container findStorageContainer(ServerLevel sl, BlockPos center, BlockPos preferred) {
        if (preferred != null && preferred.distSqr(center) <= 256.0 && sl.isLoaded(preferred)) {
            BlockEntity be = sl.getBlockEntity(preferred);
            if (be instanceof Container c) return c;
        }
        Container fallback = null;
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -8; dx <= 8; dx++) {
                for (int dz = -8; dz <= 8; dz++) {
                    BlockPos bp = center.offset(dx, dy, dz);
                    BlockEntity be = sl.getBlockEntity(bp);
                    if (be instanceof ApothecaryBlockEntity jar) {
                        return jar;
                    }
                    if (fallback == null && be instanceof Container c) {
                        fallback = c;
                    }
                }
            }
        }
        return fallback;
    }

    public static ItemStack insertIntoContainer(Container container, ItemStack stack) {
        ItemStack rem = stack;
        for (int i = 0; i < container.getContainerSize() && !rem.isEmpty(); i++) {
            ItemStack slot = container.getItem(i);
            if (ItemStack.isSameItemSameTags(slot, rem) && slot.getCount() < slot.getMaxStackSize()) {
                int add = Math.min(rem.getCount(), Math.min(container.getMaxStackSize(), slot.getMaxStackSize()) - slot.getCount());
                if (add > 0) {
                    slot.grow(add);
                    rem.shrink(add);
                }
            }
        }
        for (int i = 0; i < container.getContainerSize() && !rem.isEmpty(); i++) {
            if (container.getItem(i).isEmpty() && container.canPlaceItem(i, rem)) {
                int put = Math.min(rem.getCount(), Math.min(container.getMaxStackSize(), rem.getMaxStackSize()));
                container.setItem(i, rem.split(put));
            }
        }
        container.setChanged();
        return rem;
    }

    private static void applyEcologyReactions(ServerLevel sl, ServerPlayer sp) {
        MagicDataProvider.get(sp).ifPresent(md -> {
            MajorPath path = md.getMajorPath();
            double nat = md.getAffinity(Affinity.NATURE);
            double flm = md.getAffinity(Affinity.FLAME);
            double frs = md.getAffinity(Affinity.FROST);
            double stm = md.getAffinity(Affinity.STORM);
            double shd = md.getAffinity(Affinity.SHADOW);
            double spr = md.getAffinity(Affinity.SPIRIT);
            long dayTime = sl.getDayTime() % 24000L;
            boolean isNight = dayTime >= 13000L && dayTime <= 23000L;
            boolean isFullMoon = (sl.getDayTime() / 24000L) % 8L == 0L;

            // NATURE / ANIMAGUS: bees stay peaceful & gentle pollination around nearby hives
            if (nat >= AFFINITY_THRESHOLD || path == MajorPath.ANIMAGUS) {
                for (Bee bee : sl.getEntitiesOfClass(Bee.class, new AABB(sp.blockPosition()).inflate(10.0))) {
                    if (bee.getTarget() == sp) bee.setTarget(null);
                    bee.stopBeingAngry();
                }
                if (sl.random.nextInt(4) == 0) {
                    BlockPos p = sp.blockPosition();
                    for (BlockPos bp : BlockPos.betweenClosed(p.offset(-6, -2, -6), p.offset(6, 2, 6))) {
                        if (sl.getBlockEntity(bp) instanceof BeehiveBlockEntity) {
                            sl.sendParticles(ParticleTypes.WAX_ON, bp.getX() + 0.5, bp.getY() + 0.8, bp.getZ() + 0.5,
                                    2, 0.25, 0.25, 0.25, 0.01);
                            break;
                        }
                    }
                }
            }

            // FLAME: warm campfires ward off frostbite; deep water/snow chills slightly (trade-off)
            if (flm >= AFFINITY_THRESHOLD) {
                BlockPos feet = sp.blockPosition();
                boolean nearWarm = false;
                for (BlockPos bp : BlockPos.betweenClosed(feet.offset(-3, -1, -3), feet.offset(3, 1, 3))) {
                    BlockState bs = sl.getBlockState(bp);
                    if (bs.is(BlockTags.CAMPFIRES) || bs.is(Blocks.FIRE) || bs.is(Blocks.LAVA)) {
                        nearWarm = true;
                        break;
                    }
                }
                if (nearWarm) sp.setTicksFrozen(0);
                else if (sp.isInPowderSnow || (sp.isInWater() && sl.getBiome(feet).value().coldEnoughToSnow(feet))) {
                    sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, true, false));
                }
            }

            // FROST: comfortable in powder snow / ice (clears freeze buildup slowly)
            if (frs >= AFFINITY_THRESHOLD && sp.getTicksFrozen() > 0) {
                sp.setTicksFrozen(Math.max(0, sp.getTicksFrozen() - 30));
            }

            // STORM: light tailwind during rain/thunderstorms; subdued deep underground
            if (stm >= AFFINITY_THRESHOLD) {
                if (sl.isRaining() && sl.canSeeSky(sp.blockPosition().above())) {
                    sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 0, true, false));
                } else if (sp.getY() < 0) {
                    md.setInfusionEnergy(Math.max(0f, md.getInfusionEnergy() - 0.6f));
                }
            }

            // SHADOW / DARK_WITCH: Iron Golems bristle warily nearby (warning aura, not instant death!) & rare flower wilt
            if (shd >= AFFINITY_THRESHOLD || path == MajorPath.DARK_WITCH) {
                if (isNight && !sl.canSeeSky(sp.blockPosition().above()) && sp.getHealth() < sp.getMaxHealth()) {
                    sp.heal(0.5f);
                }
                for (IronGolem golem : sl.getEntitiesOfClass(IronGolem.class, new AABB(sp.blockPosition()).inflate(10.0))) {
                    if (sl.random.nextInt(3) == 0) {
                        sl.sendParticles(ParticleTypes.SMOKE, golem.getX(), golem.getY() + 2.4, golem.getZ(), 3, 0.2, 0.1, 0.2, 0.01);
                    }
                }
                if (sl.random.nextInt(10) == 0 && sl.getBlockState(sp.blockPosition()).is(BlockTags.SMALL_FLOWERS)) {
                    sl.sendParticles(ParticleTypes.ASH, sp.getX(), sp.getY() + 0.3, sp.getZ(), 4, 0.2, 0.2, 0.2, 0.01);
                }
            }

            // SPIRIT / SPIRIT_WALKER: harsh midday sunlight mildly drains unshaded energy (unless White Witch)
            if ((spr >= AFFINITY_THRESHOLD || path == MajorPath.SPIRIT_WALKER)
                    && !isNight && dayTime > 4000L && dayTime < 8000L && !sl.isRaining()
                    && sl.canSeeSky(sp.blockPosition().above()) && path != MajorPath.WHITE_WITCH) {
                md.setInfusionEnergy(Math.max(0f, md.getInfusionEnergy() - 0.8f));
            }

            // WHITE_WITCH: calm bees & Iron Golems nearby
            if (path == MajorPath.WHITE_WITCH) {
                for (IronGolem golem : sl.getEntitiesOfClass(IronGolem.class, new AABB(sp.blockPosition()).inflate(12.0))) {
                    if (golem.getTarget() == sp) golem.setTarget(null);
                }
            }

            // WEREWOLF full moon trade-off: livestock nervously shuffle away
            if (path == MajorPath.WEREWOLF && isNight && isFullMoon) {
                for (Animal a : sl.getEntitiesOfClass(Animal.class, new AABB(sp.blockPosition()).inflate(6.0))) {
                    if (a instanceof Wolf) continue;
                    double dx = a.getX() - sp.getX();
                    double dz = a.getZ() - sp.getZ();
                    a.getNavigation().moveTo(a.getX() + dx * 0.8, a.getY(), a.getZ() + dz * 0.8, 1.1);
                }
            }
        });
    }

    // ---- #8: Target reactions (undead distance, phantoms, wolves, bats) ----
    @SubscribeEvent
    public static void onEcologyTarget(LivingChangeTargetEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (!(event.getNewTarget() instanceof ServerPlayer sp)) return;
        ServerLevel sl = sp.serverLevel();
        LivingEntity mob = event.getEntity();

        // #4: Clearing Serenity Ward blocks Phantom aggro
        if (mob instanceof Phantom && LegacyWorldSavedData.get(sl)
                .isProtectedBySerenity(sl.dimension().location().toString(), sp.blockPosition(), sl.getGameTime())) {
            event.setCanceled(true);
            return;
        }

        MagicDataProvider.get(sp).ifPresent(md -> {
            MajorPath path = md.getMajorPath();
            if (mob instanceof net.minecraft.world.entity.monster.Witch
                    && path != MajorPath.WHITE_WITCH
                    && com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.countWornWitchGarments(sp) >= 2
                    && sp.getLastHurtByMob() != mob
                    && mob.getLastHurtByMob() != sp) {
                event.setCanceled(true);
                return;
            }
            if (mob instanceof Phantom && (md.getAffinity(Affinity.SPIRIT) >= AFFINITY_THRESHOLD || path == MajorPath.SPIRIT_WALKER)) {
                if (sp.getLastHurtByMob() != mob) event.setCanceled(true);
            } else if (mob instanceof Wolf && path == MajorPath.WEREWOLF) {
                if (sp.getLastHurtByMob() != mob) event.setCanceled(true);
            } else if (mob instanceof Bat && path == MajorPath.VAMPIRE) {
                event.setCanceled(true);
            } else if ((mob instanceof Zombie || mob instanceof Skeleton)
                    && (md.getAffinity(Affinity.SHADOW) >= AFFINITY_THRESHOLD || path == MajorPath.DARK_WITCH)
                    && mob.distanceToSqr(sp) > 100.0
                    && sp.getLastHurtByMob() != mob) {
                event.setCanceled(true);
            }
        });
    }

    // ---- #8: Elemental trade-off damage modifiers (subtle ±10–15%) ----
    @SubscribeEvent
    public static void onEcologyHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp) || sp.level().isClientSide) return;
        if (event.getSource().is(DamageTypeTags.IS_FIRE)) {
            MagicDataProvider.get(sp).ifPresent(md -> {
                if (md.getAffinity(Affinity.FROST) >= AFFINITY_THRESHOLD) {
                    event.setAmount(event.getAmount() * 1.15f);
                } else if (md.getAffinity(Affinity.NATURE) >= AFFINITY_THRESHOLD) {
                    event.setAmount(event.getAmount() * 1.10f);
                }
            });
        }
    }

    // ---- #4: Clearing Serenity Ward blocks natural hostile spawns ----
    @SubscribeEvent
    public static void onSerenitySpawnCheck(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL && event.getSpawnType() != MobSpawnType.CHUNK_GENERATION) return;
        if (!(event.getEntity() instanceof Monster)) return;
        ServerLevel sl = event.getLevel().getLevel();
        BlockPos pos = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        if (LegacyWorldSavedData.get(sl).isProtectedBySerenity(sl.dimension().location().toString(), pos, sl.getGameTime())) {
            event.setSpawnCancelled(true);
            event.setResult(Event.Result.DENY);
        }
    }
}
