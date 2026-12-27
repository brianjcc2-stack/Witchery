package com.brianchirinos.witcheryexpansion.event;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Runtime handlers for all 30 UNIQUE native BrewMixture Custom Brew effects
 * (all 8 duplicates with witchery-1.0.7 removed!).
 * Fired natively from the Witch's Cauldron, witchery:leonardsurn (all 4 runes), and cauldronbook!
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class TrollAndUtilityBrewEvents {
    private record TempBlock(ResourceKey<Level> dim, BlockPos pos, BlockState restore, long expiresAt) {}
    private static final List<TempBlock> TEMP_BLOCKS = new ArrayList<>();

    private TrollAndUtilityBrewEvents() {
    }

    private static void placeTemp(ServerLevel sl, BlockPos pos, BlockState placed, BlockState original, int ticks) {
        sl.setBlockAndUpdate(pos, placed);
        TEMP_BLOCKS.add(new TempBlock(sl.dimension(), pos.immutable(), original, sl.getGameTime() + ticks));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || TEMP_BLOCKS.isEmpty()) return;
        Iterator<TempBlock> it = TEMP_BLOCKS.iterator();
        while (it.hasNext()) {
            TempBlock tb = it.next();
            ServerLevel sl = event.getServer().getLevel(tb.dim());
            if (sl == null) {
                it.remove();
                continue;
            }
            if (sl.getGameTime() >= tb.expiresAt()) {
                if (sl.isLoaded(tb.pos())) {
                    sl.setBlockAndUpdate(tb.pos(), tb.restore());
                }
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (TempBlock tb : TEMP_BLOCKS) {
            ServerLevel sl = event.getServer().getLevel(tb.dim());
            if (sl != null && sl.isLoaded(tb.pos())) {
                sl.setBlockAndUpdate(tb.pos(), tb.restore());
            }
        }
        TEMP_BLOCKS.clear();
    }

    public static void onInstantBrewImpact(ServerLevel sl, BlockPos pos, String effectId,
                                           LivingEntity caster, int amp) {
        String id = effectId.contains(":") ? effectId.substring(effectId.indexOf(':') + 1) : effectId;
        switch (id) {
            case "sky_smite" -> {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
                if (bolt != null) {
                    bolt.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                    if (!sl.canSeeSky(pos.above())) {
                        bolt.setVisualOnly(true);
                        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(3.5), x -> x != caster)) {
                            e.hurt(sl.damageSources().lightningBolt(), 4.5f + amp * 2.0f);
                        }
                    }
                    sl.addFreshEntity(bolt);
                }
            }
            case "feather_tornado" -> {
                sl.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 45, 2.2, 1.4, 2.2, 0.12);
                sl.playSound(null, pos, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.0f, 1.35f);
                for (Entity e : sl.getEntitiesOfClass(Entity.class, new AABB(pos).inflate(6.0), x -> x != caster)) {
                    Vec3 diff = e.position().subtract(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                    if (diff.lengthSqr() < 0.01) diff = new Vec3(0.1, 0, 0.1);
                    Vec3 push = new Vec3(-diff.z, 0.45, diff.x).normalize().scale(1.15);
                    e.setDeltaMovement(push);
                    e.hurtMarked = true;
                }
            }
            case "fowl_frenzy" -> {
                for (int i = 0; i < 3 + Math.min(2, amp); i++) {
                    Chicken c = EntityType.CHICKEN.create(sl);
                    if (c != null) {
                        c.moveTo(pos.getX() + 0.5 + (sl.random.nextDouble() - 0.5) * 2.0,
                                pos.getY() + 0.6, pos.getZ() + 0.5 + (sl.random.nextDouble() - 0.5) * 2.0,
                                sl.random.nextFloat() * 360f, 0f);
                        c.getPersistentData().putLong("WITCGhostChickenExp", sl.getGameTime() + 240L);
                        sl.addFreshEntity(c);
                    }
                }
                sl.playSound(null, pos, SoundEvents.CHICKEN_AMBIENT, SoundSource.NEUTRAL, 1.2f, 1.3f);
            }
            case "pyro_prank" -> {
                for (int i = 0; i < 3; i++) {
                    ItemStack fw = new ItemStack(Items.FIREWORK_ROCKET);
                    var exp = fw.getOrCreateTagElement("Fireworks");
                    exp.putByte("Flight", (byte) 1);
                    FireworkRocketEntity rocket = new FireworkRocketEntity(sl,
                            pos.getX() + 0.5 + (i - 1) * 0.7, pos.getY() + 1.0, pos.getZ() + 0.5, fw);
                    sl.addFreshEntity(rocket);
                }
            }
            case "glow_splat" -> {
                Block glowBlock = WitcheryCompat.resolveBlock("witchery:glowglobe");
                BlockState orb = glowBlock != null ? glowBlock.defaultBlockState() : Blocks.TORCH.defaultBlockState();
                BlockPos target = sl.getBlockState(pos).canBeReplaced() ? pos : pos.above();
                if (sl.getBlockState(target).canBeReplaced()) {
                    sl.setBlockAndUpdate(target, orb);
                }
                sl.sendParticles(ParticleTypes.END_ROD, target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5, 22, 0.4, 0.4, 0.4, 0.03);
            }
            case "flash_cook" -> {
                for (ItemEntity ie : sl.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4.5))) {
                    ItemStack st = ie.getItem();
                    var opt = sl.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SimpleContainer(st.copyWithCount(1)), sl);
                    if (opt.isPresent()) {
                        ItemStack out = opt.get().getResultItem(sl.registryAccess()).copy();
                        out.setCount(out.getCount() * st.getCount());
                        ie.setItem(out);
                        sl.sendParticles(ParticleTypes.FLAME, ie.getX(), ie.getY() + 0.3, ie.getZ(), 8, 0.15, 0.15, 0.15, 0.02);
                    }
                }
                for (BlockPos bp : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 1, 3))) {
                    BlockState st = sl.getBlockState(bp);
                    if (st.is(Blocks.SNOW)) sl.removeBlock(bp, false);
                    else if (st.is(Blocks.ICE)) sl.setBlockAndUpdate(bp, Blocks.WATER.defaultBlockState());
                }
                sl.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8f, 1.2f);
            }
            case "mending_splash" -> {
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(4.5))) {
                    for (EquipmentSlot slot : EquipmentSlot.values()) {
                        ItemStack s = e.getItemBySlot(slot);
                        if (!s.isEmpty() && s.isDamaged()) {
                            s.setDamageValue(Math.max(0, s.getDamageValue() - Math.max(8, s.getMaxDamage() / 7)));
                        }
                    }
                }
                for (ItemEntity ie : sl.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4.5))) {
                    ItemStack s = ie.getItem();
                    if (!s.isEmpty() && s.isDamaged()) {
                        s.setDamageValue(Math.max(0, s.getDamageValue() - Math.max(8, s.getMaxDamage() / 7)));
                    }
                }
                sl.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 22, 0.8, 0.6, 0.8, 0.12);
            }
            case "ice_path" -> {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        for (int dy = -2; dy <= 0; dy++) {
                            BlockPos bp = pos.offset(dx, dy, dz);
                            if (sl.getBlockState(bp).is(Blocks.WATER)) {
                                placeTemp(sl, bp, Blocks.ICE.defaultBlockState(), Blocks.WATER.defaultBlockState(), 180 + amp * 80);
                            }
                        }
                    }
                }
                sl.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.7f, 1.4f);
            }
            case "vacuum_pop" -> {
                if (caster != null) {
                    for (ItemEntity ie : sl.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(10.0))) {
                        ie.teleportTo(caster.getX(), caster.getY() + 0.6, caster.getZ());
                        ie.setNoPickUpDelay();
                    }
                    for (ExperienceOrb orb : sl.getEntitiesOfClass(ExperienceOrb.class, new AABB(pos).inflate(10.0))) {
                        orb.teleportTo(caster.getX(), caster.getY() + 0.6, caster.getZ());
                    }
                    sl.playSound(null, caster.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.65f, 1.6f);
                }
            }
            case "copper_age" -> {
                int aged = 0;
                for (BlockPos bp : BlockPos.betweenClosed(pos.offset(-3, -2, -3), pos.offset(3, 2, 3))) {
                    BlockState st = sl.getBlockState(bp);
                    if (st.getBlock() instanceof WeatheringCopper wc) {
                        var next = wc.getNext(st);
                        if (next.isPresent()) {
                            sl.setBlockAndUpdate(bp, next.get());
                            aged++;
                        }
                    }
                }
                if (aged > 0) {
                    sl.playSound(null, pos, SoundEvents.AXE_SCRAPE, SoundSource.BLOCKS, 1.0f, 0.75f);
                    sl.sendParticles(ParticleTypes.SCRAPE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 18, 1.5, 0.8, 1.5, 0.05);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || !(e.level() instanceof ServerLevel sl)) return;

        // Clean up temporary ghost chickens from fowl_frenzy
        if (e instanceof Chicken && e.getPersistentData().contains("WITCGhostChickenExp")
                && sl.getGameTime() >= e.getPersistentData().getLong("WITCGhostChickenExp")) {
            sl.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 0.4, e.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
            e.discard();
            return;
        }

        // STORM CLOUD
        if (e.hasEffect(ModEffects.STORM_CLOUD.get()) && e.tickCount % 25 == 0) {
            sl.sendParticles(ParticleTypes.FALLING_WATER, e.getX(), e.getY() + e.getBbHeight() + 1.0, e.getZ(), 8, 0.4, 0.1, 0.4, 0.0);
            if (sl.random.nextInt(3) == 0) {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 1.0, e.getZ(), 8, 0.3, 0.4, 0.3, 0.06);
                e.hurt(sl.damageSources().lightningBolt(), 1.5f);
                e.setDeltaMovement(e.getDeltaMovement().add((sl.random.nextDouble() - 0.5) * 0.4, 0.22, (sl.random.nextDouble() - 0.5) * 0.4));
                e.hurtMarked = true;
            }
        }

        // CHAOTIC BLINK
        if (e.hasEffect(ModEffects.CHAOTIC_BLINK.get()) && e.tickCount % 60 == 0) {
            double nx = e.getX() + (sl.random.nextDouble() - 0.5) * 16.0;
            double nz = e.getZ() + (sl.random.nextDouble() - 0.5) * 16.0;
            BlockPos dest = BlockPos.containing(nx, e.getY(), nz);
            if (sl.isEmptyBlock(dest) && sl.isEmptyBlock(dest.above())) {
                e.teleportTo(nx, e.getY(), nz);
                sl.sendParticles(ParticleTypes.PORTAL, nx, e.getY() + 1.0, nz, 16, 0.3, 0.5, 0.3, 0.1);
                sl.playSound(null, dest, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.7f, 1.2f);
            }
        }

        // PUMPKIN JINX (safely swaps helmet back to inventory/drop!)
        if (e.hasEffect(ModEffects.PUMPKIN_JINX.get()) && !e.getItemBySlot(EquipmentSlot.HEAD).is(Items.CARVED_PUMPKIN)) {
            if (e.tickCount % 10 == 0) {
                ItemStack old = e.getItemBySlot(EquipmentSlot.HEAD).copy();
                if (!old.isEmpty()) {
                    if (e instanceof Player p && !p.getInventory().add(old)) p.drop(old, false);
                    else if (!(e instanceof Player)) sl.addFreshEntity(new ItemEntity(sl, e.getX(), e.getY() + 1.0, e.getZ(), old));
                }
                e.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CARVED_PUMPKIN));
                sl.playSound(null, e.blockPosition(), SoundEvents.PUMPKIN_CARVE, SoundSource.PLAYERS, 0.9f, 1.1f);
            }
        }

        // SWARM BEACON
        if (e.hasEffect(ModEffects.SWARM_BEACON.get()) && e.tickCount % 40 == 0) {
            for (Mob m : sl.getEntitiesOfClass(Mob.class, new AABB(e.blockPosition()).inflate(14.0), x -> x != e)) {
                m.getNavigation().moveTo(e, 1.15);
            }
        }

        // SPIN JINX
        if (e.hasEffect(ModEffects.SPIN_JINX.get()) && e.tickCount % 45 == 0) {
            float newYaw = e.getYRot() + 180f + (sl.random.nextFloat() - 0.5f) * 40f;
            e.setYRot(newYaw);
            e.setYHeadRot(newYaw);
            if (e instanceof ServerPlayer sp) sp.teleportTo(sl, sp.getX(), sp.getY(), sp.getZ(), newYaw, sp.getXRot());
        }

        // TOAD CROAK
        if (e.hasEffect(ModEffects.TOAD_CROAK.get()) && e.tickCount % 50 == 0) {
            sl.playSound(null, e.blockPosition(), SoundEvents.FROG_AMBIENT, SoundSource.PLAYERS, 1.4f, 0.8f + sl.random.nextFloat() * 0.4f);
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, e.getX(), e.getY() + 1.4, e.getZ(), 6, 0.25, 0.15, 0.25, 0.02);
        }

        // MUD TRAIL
        if (e.hasEffect(ModEffects.MUD_TRAIL.get()) && e.onGround() && e.tickCount % 12 == 0) {
            sl.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER, e.getX(), e.getY() + 0.1, e.getZ(), 4, 0.25, 0.05, 0.25, 0.0);
            sl.sendParticles(ParticleTypes.ASH, e.getX(), e.getY() + 0.15, e.getZ(), 5, 0.25, 0.05, 0.25, 0.01);
        }

        // POGO CURSE
        if (e.hasEffect(ModEffects.POGO_CURSE.get()) && e.onGround() && e.tickCount % 6 == 0) {
            Vec3 v = e.getDeltaMovement();
            e.setDeltaMovement(v.x, 0.56, v.z);
            e.hurtMarked = true;
            sl.playSound(null, e.blockPosition(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 0.7f, 1.2f);
        }

        // SNEEZE KNOCKBACK
        if (e.hasEffect(ModEffects.SNEEZE_KNOCKBACK.get()) && e.tickCount % 60 == 0) {
            Vec3 back = e.getLookAngle().scale(-0.95);
            e.setDeltaMovement(back.x, 0.3, back.z);
            e.hurtMarked = true;
            sl.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + e.getEyeHeight(), e.getZ(), 10, 0.2, 0.2, 0.2, 0.05);
            sl.playSound(null, e.blockPosition(), SoundEvents.PANDA_SNEEZE, SoundSource.PLAYERS, 1.2f, 1.15f);
        }

        // CLUMSY DROPS (decoy harmless sticks that despawn in 3s — never deletes real gear!)
        if (e.hasEffect(ModEffects.CLUMSY_DROPS.get()) && e.tickCount % 55 == 0) {
            ItemEntity fake = new ItemEntity(sl, e.getX(), e.getY() + 0.8, e.getZ(), new ItemStack(Items.STICK));
            fake.setPickUpDelay(32767);
            fake.lifespan = 60;
            fake.setDeltaMovement((sl.random.nextDouble() - 0.5) * 0.3, 0.25, (sl.random.nextDouble() - 0.5) * 0.3);
            sl.addFreshEntity(fake);
            sl.playSound(null, e.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 0.6f);
        }

        // PHANTOM HISS (harmless fake Creeper/Enderman sound)
        if (e.hasEffect(ModEffects.PHANTOM_HISS.get()) && e.tickCount % 95 == 0) {
            SoundEvent scare = sl.random.nextBoolean() ? SoundEvents.CREEPER_PRIMED : SoundEvents.ENDERMAN_SCREAM;
            sl.playSound(null, e.blockPosition(), scare, SoundSource.HOSTILE, 0.9f, 1.0f);
        }

        // HICCUP HOP (mischievous mini-hop & sprint break every ~3.5s)
        if (e.hasEffect(ModEffects.HICCUP_HOP.get()) && e.onGround() && e.tickCount % 70 == 0) {
            e.setSprinting(false);
            Vec3 v = e.getDeltaMovement();
            e.setDeltaMovement(v.x * 0.4, 0.34, v.z * 0.4);
            e.hurtMarked = true;
            sl.playSound(null, e.blockPosition(), SoundEvents.CHICKEN_EGG, SoundSource.PLAYERS, 0.8f, 1.55f);
        }

        // CONFETTI STEP (harmless glowing sparkles revealing stealth while running!)
        if (e.hasEffect(ModEffects.CONFETTI_STEP.get()) && e.tickCount % 6 == 0) {
            sl.sendParticles(ParticleTypes.GLOW, e.getX(), e.getY() + 0.15, e.getZ(), 4, 0.3, 0.1, 0.3, 0.05);
            sl.sendParticles(ParticleTypes.NOTE, e.getX(), e.getY() + 0.2, e.getZ(), 1, 0.2, 0.1, 0.2, 0.8);
        }

        // BUBBLE BUFFER
        if (e.hasEffect(ModEffects.BUBBLE_BUFFER.get())) {
            e.clearFire();
            if (e.tickCount % 6 == 0) {
                sl.sendParticles(ParticleTypes.BUBBLE_POP, e.getX(), e.getY() + 1.0, e.getZ(), 8, 0.65, 0.7, 0.65, 0.02);
            }
            for (Projectile proj : sl.getEntitiesOfClass(Projectile.class, e.getBoundingBox().inflate(1.5))) {
                proj.setDeltaMovement(proj.getDeltaMovement().scale(0.3));
            }
        }

        // BEE CALM (nearby bees stay peaceful even while harvesting honeycombs!)
        if (e.hasEffect(ModEffects.BEE_CALM.get()) && e.tickCount % 40 == 0) {
            for (Bee bee : sl.getEntitiesOfClass(Bee.class, new AABB(e.blockPosition()).inflate(10.0))) {
                if (bee.getTarget() == e) bee.setTarget(null);
                bee.stopBeingAngry();
            }
        }

        // WEATHER BUBBLE (invisible umbrella: clears fire & gently shields against rain!)
        if (e.hasEffect(ModEffects.WEATHER_BUBBLE.get())) {
            if (e.isInWaterRainOrBubble() && sl.isRaining()) {
                e.clearFire();
                if (e.tickCount % 8 == 0) {
                    sl.sendParticles(ParticleTypes.SPLASH, e.getX(), e.getY() + e.getBbHeight() + 0.5, e.getZ(), 5, 0.55, 0.05, 0.55, 0.02);
                }
            }
        }

        // ORE CHIME (gentle amethyst chime when passing within 4m of ore veins — no X-ray!)
        if (e instanceof ServerPlayer sp && sp.hasEffect(ModEffects.ORE_CHIME.get()) && sp.tickCount % 35 == 0) {
            BlockPos c = sp.blockPosition();
            for (BlockPos bp : BlockPos.betweenClosed(c.offset(-4, -3, -4), c.offset(4, 3, 4))) {
                BlockState st = sl.getBlockState(bp);
                if (st.is(Blocks.DIAMOND_ORE) || st.is(Blocks.DEEPSLATE_DIAMOND_ORE)
                        || st.is(Blocks.GOLD_ORE) || st.is(Blocks.DEEPSLATE_GOLD_ORE)
                        || st.is(Blocks.IRON_ORE) || st.is(Blocks.DEEPSLATE_IRON_ORE)
                        || st.is(Blocks.ANCIENT_DEBRIS) || st.is(Blocks.AMETHYST_CLUSTER)) {
                    sl.playSound(null, c, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.55f, 1.45f);
                    break;
                }
            }
        }
    }

    // SCULK HUSH: cancels vibration game events emitted by entities wearing Sculk Hush!
    @SubscribeEvent
    public static void onGameEvent(VanillaGameEvent event) {
        if (event.getCause() instanceof LivingEntity le && le.hasEffect(ModEffects.SCULK_HUSH.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onSqueakyAttack(AttackEntityEvent event) {
        Player p = event.getEntity();
        if (!p.level().isClientSide && p.hasEffect(ModEffects.SQUEAKY_HEX.get()) && p.level() instanceof ServerLevel sl) {
            SoundEvent[] squeaks = {SoundEvents.CAT_AMBIENT, SoundEvents.CHICKEN_HURT, SoundEvents.GOAT_AMBIENT};
            sl.playSound(null, p.blockPosition(), squeaks[sl.random.nextInt(squeaks.length)], SoundSource.PLAYERS, 1.0f, 1.6f);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity().hasEffect(ModEffects.BUBBLE_BUFFER.get())) {
            event.setDamageMultiplier(0.0f);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity e = event.getEntity();
        if (!e.level().isClientSide && e.hasEffect(ModEffects.SQUEAKY_HEX.get()) && e.level() instanceof ServerLevel sl) {
            sl.playSound(null, e.blockPosition(), SoundEvents.CHICKEN_HURT, SoundSource.PLAYERS, 1.0f, 1.7f);
        }
        if (e.hasEffect(ModEffects.BUBBLE_BUFFER.get())) {
            event.setAmount(event.getAmount() * 0.65f);
        }
        // REVERSE KNOCKBACK: pulls affected target TOWARD the attacker instead of away!
        if (e.hasEffect(ModEffects.REVERSE_KNOCKBACK.get()) && event.getSource().getEntity() instanceof LivingEntity atk) {
            Vec3 pull = atk.position().subtract(e.position()).normalize().scale(0.55);
            e.setDeltaMovement(pull.x, 0.2, pull.z);
            e.hurtMarked = true;
        }
    }
}
