package com.brianchirinos.witcheryexpansion.event;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.command.CovenCommand;
import com.brianchirinos.witcheryexpansion.command.DarkWitchCommand;
import com.brianchirinos.witcheryexpansion.command.FlooCommand;
import com.brianchirinos.witcheryexpansion.command.PathCommands;
import com.brianchirinos.witcheryexpansion.command.PetCommand;
import com.brianchirinos.witcheryexpansion.command.SupremeCommand;
import com.brianchirinos.witcheryexpansion.command.WhiteWitchCommand;
import com.brianchirinos.witcheryexpansion.command.WitcheryExpansionCommands;
import com.brianchirinos.witcheryexpansion.coven.CovenRaidManager;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.entity.ModEntities;
import com.brianchirinos.witcheryexpansion.entity.RivalWitchEntity;
import com.brianchirinos.witcheryexpansion.entity.WhiteAurorEntity;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.path.ActiveMorph;
import com.brianchirinos.witcheryexpansion.path.AnimagusForm;
import com.brianchirinos.witcheryexpansion.path.AnimagusSubsystem;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.path.MorphManager;
import com.brianchirinos.witcheryexpansion.path.SpiritSubsystem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class ModEvents {
    private ModEvents() {
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            if (!event.getObject().getCapability(MagicDataProvider.MAGIC_DATA).isPresent()) {
                event.addCapability(MagicDataProvider.ID, new MagicDataProvider());
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        MagicDataProvider.get(event.getOriginal()).ifPresent(oldData ->
                MagicDataProvider.get(event.getEntity()).ifPresent(newData -> {
                    newData.copyFrom(oldData);
                    if (event.isWasDeath()) {
                        newData.setActiveMorph(ActiveMorph.HUMAN);
                    }
                }));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MagicDataProvider.get(player).ifPresent(d -> MorphManager.setMorph(player, d.getActiveMorph()));
            ModNetwork.syncToClient(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ModNetwork.syncToClient(player);
        }
    }

    @SubscribeEvent
    public static void onEntitySize(EntityEvent.Size event) {
        if (event.getEntity() instanceof Player player) {
            ActiveMorph morph = MorphManager.getMorph(player);
            if (morph != ActiveMorph.HUMAN) {
                event.setNewSize(EntityDimensions.scalable(morph.getWidth(), morph.getHeight()), false);
                event.setNewEyeHeight(morph.getEyeHeight());
            }
        }
    }

    /**
     * Passive Path AI truces:
     * - Spirit Walker Lvl 2+: Phantoms never target you
     * - Dark Witch Lvl 9+: Wild Undead ignore you unless provoked
     */
    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof ServerPlayer sp && event.getEntity() instanceof Mob mob) {
            MagicDataProvider.get(sp).ifPresent(data -> {
                if (mob instanceof Phantom && data.getEffectiveSpiritLevel() >= 2) {
                    event.setCanceled(true);
                } else if (mob.getMobType() == MobType.UNDEAD
                        && data.getMajorPath() == MajorPath.DARK_WITCH
                        && data.getMajorPathLevel() >= 9
                        && mob.getLastHurtByMob() != sp) {
                    event.setCanceled(true);
                }
            });
        }
    }

    /**
     * Combat progression & Path passives:
     * - Animagus Lvl 7+ Primal Claws: bonus animal melee damage & species debuff + Animagus XP!
     * - Auror Lvl 7+ Silver Purge: +35% bonus damage against cursed beasts, undead & dark witches!
     */
    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            LivingEntity victim = event.getEntity();
            MagicDataProvider.get(attacker).ifPresent(data -> {
                if (data.getMajorPath() == MajorPath.ANIMAGUS && data.getActiveMorph().isAnimagus()) {
                    int lvl = data.getMajorPathLevel();
                    event.setAmount(event.getAmount() + 1.5f + lvl * 0.55f);
                    if (lvl >= 7) {
                        switch (data.getAnimagusForm()) {
                            case OWL -> victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                            case CAT, GRIM -> victim.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 120, 0));
                            case STAG -> victim.knockback(0.9, attacker.getX() - victim.getX(), attacker.getZ() - victim.getZ());
                            case SALAMANDER -> {
                                victim.setSecondsOnFire(5);
                                victim.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
                            }
                        }
                    }
                    AnimagusSubsystem.awardAnimagusXp(attacker, 4.5f);
                } else if (data.getMajorPath() == MajorPath.WHITE_WITCH && data.getMajorPathLevel() >= 7) {
                    if (victim.getMobType() == MobType.UNDEAD || victim instanceof RivalWitchEntity) {
                        event.setAmount(event.getAmount() * 1.35f);
                    }
                }
                // High Notoriety risk/reward: empowers dark/indirect magic up to +18%
                if (data.getNotoriety() >= 35 && event.getSource().is(net.minecraft.tags.DamageTypeTags.WITCH_RESISTANT_TO)) {
                    float darkBoost = 1.0f + Math.min(0.18f, data.getNotoriety() * 0.0018f);
                    event.setAmount(event.getAmount() * darkBoost);
                }
            });
        }
    }

    /**
     * Living Notoriety vs White Witch social reputation with Villagers:
     * - High Notoriety (>= 50): Villagers recoil in fear and raise trade prices (or refuse at >= 80 unless disguised/imperio'd).
     * - White Witch (Lvl 3+, Notoriety <= 10): Villagers trust the protector and grant a gentle Hero-like trade discount.
     */
    @SubscribeEvent
    public static void onVillagerReputationInteract(net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (!(event.getTarget() instanceof net.minecraft.world.entity.npc.Villager villager)) return;

        MagicDataProvider.get(sp).ifPresent(data -> {
            int notoriety = data.getNotoriety();
            if (notoriety >= 80 && !villager.hasEffect(MobEffects.GLOWING)) {
                villager.setUnhappyCounter(40);
                sp.serverLevel().sendParticles(ParticleTypes.ANGRY_VILLAGER,
                        villager.getX(), villager.getY() + 1.8, villager.getZ(), 4, 0.3, 0.2, 0.3, 0.02);
                sp.displayClientMessage(Component.translatable("message.witchery_expansion.notoriety_villager_flee", notoriety)
                        .withStyle(ChatFormatting.DARK_RED), true);
                double dx = villager.getX() - sp.getX();
                double dz = villager.getZ() - sp.getZ();
                villager.getNavigation().moveTo(villager.getX() + dx * 1.6, villager.getY(), villager.getZ() + dz * 1.6, 0.85);
                event.setCanceled(true);
            } else if (notoriety >= 45) {
                for (var offer : villager.getOffers()) {
                    offer.addToSpecialPriceDiff(Math.min(12, (notoriety - 35) / 5));
                }
                sp.displayClientMessage(Component.translatable("message.witchery_expansion.notoriety_villager_tax", notoriety)
                        .withStyle(ChatFormatting.RED), true);
            } else if (data.getMajorPath() == MajorPath.WHITE_WITCH && data.getMajorPathLevel() >= 3 && notoriety <= 10) {
                for (var offer : villager.getOffers()) {
                    offer.addToSpecialPriceDiff(-Math.min(6, 1 + data.getMajorPathLevel() / 3));
                }
            }
        });
    }

    /**
     * Organic Path & Familiar XP gain on defeating foes + Dark Witch Lvl 7 Soul Siphon!
     */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        LivingEntity victim = event.getEntity();
        MagicDataProvider.get(killer).ifPresent(data -> {
            if (!data.getFamiliarType().isEmpty()) {
                boolean famUp = data.addFamiliarXp(12f);
                if (famUp) {
                    killer.sendSystemMessage(Component.literal("🐾 ¡Tu Familiar '" + data.getFamiliarName()
                                    + "' ha subido al Nivel " + data.getFamiliarLevel() + "/10!")
                            .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                }
            }

            switch (data.getMajorPath()) {
                case DARK_WITCH -> {
                    if (data.getMajorPathLevel() >= 7) {
                        killer.heal(3.5f);
                        data.addInfusionEnergy(25f);
                    }
                    DarkWitchCommand.awardDarkXp(killer, 12f);
                }
                case WHITE_WITCH -> {
                    if (victim.getMobType() == MobType.UNDEAD || victim instanceof RivalWitchEntity) {
                        PathCommands.awardGenericPathXp(killer, MajorPath.WHITE_WITCH, 15f);
                    }
                }
                case WEREWOLF -> PathCommands.awardGenericPathXp(killer, MajorPath.WEREWOLF,
                        data.getActiveMorph().getId().startsWith("werewolf") ? 14f : 7f);
                case VAMPIRE -> PathCommands.awardGenericPathXp(killer, MajorPath.VAMPIRE, 10f);
                case ANIMAGUS -> {
                    if (data.getActiveMorph().isAnimagus()) {
                        AnimagusSubsystem.awardAnimagusXp(killer, 12f);
                    }
                }
                case SPIRIT_WALKER -> SpiritSubsystem.awardSpiritXp(killer, 11f);
                case NONE -> {
                }
            }
            ModNetwork.syncToClient(killer);
        });
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (!(event.player instanceof ServerPlayer sp)) return;
        ServerLevel sl = sp.serverLevel();

        ActiveMorph morph = MorphManager.getMorph(sp);
        int spiritStyle = sp.getPersistentData().getInt("WITCSpiritStyle");
        if (morph == ActiveMorph.SPIRIT_SMOKE_AUROR && sp.tickCount % 2 == 0) {
            var accent = switch (spiritStyle) {
                case 1 -> ParticleTypes.SOUL_FIRE_FLAME;
                case 2 -> ParticleTypes.WAX_ON;
                case 3 -> ParticleTypes.FLAME;
                default -> ParticleTypes.END_ROD;
            };
            sl.sendParticles(ParticleTypes.CLOUD, sp.getX(), sp.getY() + 0.5, sp.getZ(), 4, 0.2, 0.3, 0.2, 0.01);
            sl.sendParticles(accent, sp.getX(), sp.getY() + 0.5, sp.getZ(), 2, 0.2, 0.3, 0.2, 0.01);
        } else if (morph == ActiveMorph.SPIRIT_SMOKE_DEMENTOR && sp.tickCount % 2 == 0) {
            var accent = switch (spiritStyle) {
                case 1 -> ParticleTypes.SOUL_FIRE_FLAME;
                case 2 -> ParticleTypes.WAX_ON;
                case 3 -> ParticleTypes.CRIMSON_SPORE;
                default -> ParticleTypes.SOUL;
            };
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, sp.getX(), sp.getY() + 0.5, sp.getZ(), 4, 0.2, 0.3, 0.2, 0.01);
            sl.sendParticles(accent, sp.getX(), sp.getY() + 0.3, sp.getZ(), 2, 0.2, 0.2, 0.2, 0.01);
        }

        // Distinct flight resource costs for balanced 3 flight types (every 20 ticks = 1s)
        if (sp.tickCount % 20 == 0 && !sp.isCreative() && !sp.isSpectator() && sp.getAbilities().flying) {
            MagicDataProvider.get(sp).ifPresent(d -> {
                if (morph == ActiveMorph.VAMPIRE_BAT) {
                    if (d.getBloodPool() >= 3) {
                        d.setBloodPool(d.getBloodPool() - 3);
                    } else {
                        MorphManager.setMorph(sp, ActiveMorph.HUMAN);
                        sp.displayClientMessage(Component.literal("🩸 Sangre agotada: caes de tu forma de Murciélago.")
                                .withStyle(ChatFormatting.RED), true);
                    }
                } else if (morph == ActiveMorph.SPIRIT_SMOKE_AUROR || morph == ActiveMorph.SPIRIT_SMOKE_DEMENTOR) {
                    if (!d.consumeInfusionEnergy(3.5f)) {
                        MorphManager.setMorph(sp, ActiveMorph.HUMAN);
                        sp.displayClientMessage(Component.literal("⚡ Energía espiritual agotada: tu Vuelo de Humo se disipa.")
                                .withStyle(ChatFormatting.AQUA), true);
                    }
                } else if (morph == ActiveMorph.ANIMAGUS_OWL && d.getMajorPathLevel() < 5) {
                    sp.causeFoodExhaustion(0.15f);
                }
            });
        }

        // Spirit Walker Level 2+: Ectoplasmic Featherweight (sneak in mid-air for phantom slow-fall)
        if (!sp.onGround() && sp.isShiftKeyDown() && sp.getDeltaMovement().y < -0.15) {
            MagicDataProvider.get(sp).ifPresent(d -> {
                if (d.getEffectiveSpiritLevel() >= 2) {
                    sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 15, 0, false, false));
                }
            });
        }

        if (sp.tickCount % 40 != 0) return;

        // Tick summoned Animagus / Spirit / Dark Acolyte allies & Dorian Portrait (inventory + Curios!)
        AnimagusSubsystem.tickSummonedPack(sp);
        com.brianchirinos.witcheryexpansion.item.DorianPortraitItem.tickInventory(sp);

        MagicDataProvider.get(sp).ifPresent(data -> {
            // Passive Infusion Energy regeneration
            float regen = 2.0f + (data.hasSkill("sorcery_grandmaster") ? 2.5f : 0f);
            if (data.getInfusionEnergy() < data.getMaxInfusionEnergy()) {
                data.addInfusionEnergy(regen);
            }

            // Herbology Grand Master: natural immunity to Poison in survival
            if (data.hasSkill("herbology_grandmaster") && sp.hasEffect(MobEffects.POISON)) {
                sp.removeEffect(MobEffects.POISON);
            }

            // Animagus Lvl 1+ passive travel XP & Lvl 5+ Habitat Harmony regeneration
            if (data.getMajorPath() == MajorPath.ANIMAGUS && data.getActiveMorph().isAnimagus()) {
                if (sp.tickCount % 200 == 0) {
                    AnimagusSubsystem.awardAnimagusXp(sp, 3.0f);
                }
                if (data.getMajorPathLevel() >= 5) {
                    AnimagusForm f = data.getAnimagusForm();
                    if (f == AnimagusForm.SALAMANDER) {
                        sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, false, false));
                        sp.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 100, 0, false, false));
                    }
                    if (sp.getHealth() < sp.getMaxHealth()) {
                        sp.heal(0.75f);
                    }
                }
                if (data.getAnimagusForm() == AnimagusForm.OWL || data.getAnimagusForm() == AnimagusForm.CAT) {
                    sp.resetFallDistance();
                }
            }

            // 1. Vampire real weakness: burns in direct daytime sunlight without helmet/shade!
            if (data.getMajorPath() == MajorPath.VAMPIRE && !sp.isCreative() && !sp.isSpectator()) {
                if (sl.isDay() && !sl.isRaining() && sl.canSeeSky(sp.blockPosition())
                        && sp.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                    sp.setSecondsOnFire(4);
                }
            }

            // 2. Werewolf real curse: forced Beast transformation under Full Moon until Level 6!
            if (data.getMajorPath() == MajorPath.WEREWOLF && data.getMajorPathLevel() < 6) {
                if (MorphManager.isFullMoonNight(sl) && data.getActiveMorph() == ActiveMorph.HUMAN) {
                    MorphManager.setMorph(sp, ActiveMorph.WEREWOLF_BEAST);
                    sp.sendSystemMessage(Component.literal("🌕 ¡LA LUNA LLENA DESATA TU BESTIA LICÁNTROPA!")
                            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                }
            }
        });
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide) return;
        if (event.level instanceof ServerLevel sl) {
            com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry.tickGlaciusTasks(sl);
            if (sl.dimension().equals(Level.OVERWORLD) && sl.getGameTime() % 1200L == 0L) {
                CovenRaidManager.checkPeriodicRaids(sl);
                checkFactionWarHunts(sl);
            }
        }
    }

    /**
     * Living Faction War:
     * - High Dark Notoriety (>= 55) attracts White Auror Hunters.
     * - High-rank White Witch / Auror (Lvl 5+) at night can be ambushed by Dark Coven Assassins!
     */
    private static void checkFactionWarHunts(ServerLevel overworld) {
        for (ServerPlayer sp : overworld.players()) {
            if (sp.isCreative() || sp.isSpectator()) continue;
            MagicDataProvider.get(sp).ifPresent(d -> {
                if (!overworld.canSeeSky(sp.blockPosition())) return;

                if (d.getNotoriety() >= 55 && overworld.random.nextFloat() < 0.08f) {
                    BlockPos pos = randomAmbushPos(overworld, sp);
                    for (int i = 0; i < 2; i++) {
                        WhiteAurorEntity auror = ModEntities.WHITE_AUROR.get().create(overworld);
                        if (auror != null) {
                            auror.moveTo(pos.getX() + i * 1.5, pos.getY(), pos.getZ(), 0f, 0f);
                            auror.setTarget(sp);
                            overworld.addFreshEntity(auror);
                        }
                    }
                    sp.sendSystemMessage(Component.literal("☀ [Orden de la Llama Blanca] ¡Tu alta Notoriedad ("
                                    + d.getNotoriety() + "/100) ha atraído a Aurores Cazabrujas!")
                            .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
                } else if (d.getMajorPath() == MajorPath.WHITE_WITCH && d.getMajorPathLevel() >= 5
                        && !overworld.isDay() && overworld.random.nextFloat() < 0.07f) {
                    BlockPos pos = randomAmbushPos(overworld, sp);
                    for (int i = 0; i < 2; i++) {
                        RivalWitchEntity darkAssassin = ModEntities.RIVAL_WITCH.get().create(overworld);
                        if (darkAssassin != null) {
                            darkAssassin.moveTo(pos.getX() + i * 1.5, pos.getY(), pos.getZ(), 0f, 0f);
                            darkAssassin.setTarget(sp);
                            overworld.addFreshEntity(darkAssassin);
                        }
                    }
                    sp.sendSystemMessage(Component.literal("☠ [Círculo Tenebroso] ¡Mortífagos nocturnos han venido a dar caza al Auror!")
                            .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                }
            });
        }
    }

    private static BlockPos randomAmbushPos(ServerLevel overworld, ServerPlayer sp) {
        int sx = sp.getBlockX() + (overworld.random.nextBoolean() ? 14 : -14);
        int sz = sp.getBlockZ() + (overworld.random.nextBoolean() ? 14 : -14);
        int sy = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
        return new BlockPos(sx, sy, sz);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        WitcheryExpansionCommands.register(event.getDispatcher());
        SupremeCommand.register(event.getDispatcher());
        CovenCommand.register(event.getDispatcher());
        FlooCommand.register(event.getDispatcher());
        PathCommands.register(event.getDispatcher());
        WhiteWitchCommand.register(event.getDispatcher());
        DarkWitchCommand.register(event.getDispatcher());
        PetCommand.register(event.getDispatcher());
        com.brianchirinos.witcheryexpansion.command.LegacyExpansionCommands.register(event.getDispatcher());
        com.brianchirinos.witcheryexpansion.command.BabaYagaCommand.register(event.getDispatcher());
        com.brianchirinos.witcheryexpansion.command.DemonicPactCommand.register(event.getDispatcher());
        com.brianchirinos.witcheryexpansion.command.DevotionCommand.register(event.getDispatcher());
    }
}
