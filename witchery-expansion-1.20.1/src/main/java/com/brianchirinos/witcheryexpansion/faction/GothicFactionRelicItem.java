package com.brianchirinos.witcheryexpansion.faction;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.economy.WitchCurrencyHelper;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.entity.RivalWitchEntity;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The 3 Gothic Faction Paths (Ranks 1 to 10):
 * 1. THE INQUISITOR ORDER (InquisitorSealItem): Exclusive to pure humans (non-vampire, non-werewolf).
 *    Advances Ranks 1->10 by purging hostile Witches, Rival Matriarchs, Undead, Evokers & Phantoms.
 *    Active power unleashes Silver Oil Anointing, Curse Purge, Sunburst Judgment & Grand Inquisitor Banner!
 * 2. VAMPIRISM QoL (Lilith's Penumbra Chalice mode): Protects vampires from burning in sunlight by draining
 *    Infusion energy instead of instant death, plus nocturnal blood feast rank-ups 1->10!
 * 3. LYCANTHROPY QoL (Horn of the Wild Hunt mode): Awakens & advances Werewolf Ranks 1->10 on hunts
 *    and summons loyal Spectral Hunting Wolves!
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public class GothicFactionRelicItem extends Item {
    public enum FactionType {
        INQUISITOR,
        VAMPIRE_PENUMBRA,
        WEREWOLF_HORN
    }

    private final FactionType factionType;

    public GothicFactionRelicItem(FactionType factionType, Properties properties) {
        super(properties);
        this.factionType = factionType;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
            MagicDataProvider.get(sp).ifPresent(data -> {
                switch (factionType) {
                    case INQUISITOR -> {
                        if (data.isVampireAwakened() || data.getWerewolfRank() > 0) {
                            sp.displayClientMessage(Component.literal("✖ La Orden de la Inquisición rechaza a quienes portan sangre vampírica o licantropía.")
                                    .withStyle(ChatFormatting.RED), true);
                            return;
                        }
                        if (data.getInquisitorRank() == 0) {
                            data.setInquisitorRank(1);
                            sp.sendSystemMessage(Component.literal("⚔ ¡Has jurado los votos de la Orden del Inquisidor [Rango 1/10]!")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                            ModNetwork.syncToClient(sp);
                            return;
                        }

                        int rank = data.getInquisitorRank();
                        // Cleanse curses + Silver Anointing
                        var neg = sp.getActiveEffects().stream().filter(e -> !e.getEffect().isBeneficial()).toList();
                        for (var e : neg) sp.removeEffect(e.getEffect());
                        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400 + rank * 60, rank >= 7 ? 1 : 0));
                        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400 + rank * 60, rank >= 5 ? 1 : 0));

                        // Rank 6+: Sunburst Judgment & Grand Inquisitor Zone!
                        if (rank >= 6) {
                            double r = rank >= 10 ? 18.0 : 10.0;
                            sl.sendParticles(ParticleTypes.FLASH, sp.getX(), sp.getY() + 1.2, sp.getZ(), 2, 0, 0, 0, 0);
                            for (Monster m : sl.getEntitiesOfClass(Monster.class, new AABB(sp.blockPosition()).inflate(r))) {
                                if (m instanceof Witch || m instanceof RivalWitchEntity || m.getMobType() == MobType.UNDEAD) {
                                    m.setSecondsOnFire(8);
                                    m.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), 160, 0));
                                    m.hurt(sl.damageSources().indirectMagic(sp, sp), 8.0f + rank * 1.5f);
                                }
                            }
                        }
                        sl.playSound(null, sp.blockPosition(), SoundEvents.RAID_HORN.get(), SoundSource.PLAYERS, 0.9f, 1.25f);
                        sp.displayClientMessage(Component.literal("⚔ Juicio de Plata Activado [Inquisidor Rango " + rank + "/10]")
                                .withStyle(ChatFormatting.GOLD), true);
                        sp.getCooldowns().addCooldown(this, 240);
                    }
                    case VAMPIRE_PENUMBRA -> {
                        if (!data.isVampireAwakened()) {
                            data.setVampireRank(1);
                            sp.sendSystemMessage(Component.literal("🩸 Has bebido del Cáliz de Penumbra de Lilith [Vampiro Rango 1/10].")
                                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                        } else {
                            int vRank = data.getVampireRank();
                            sp.addEffect(new MobEffectInstance(ModEffects.LIFESTEAL.get(), 1200, vRank >= 6 ? 1 : 0));
                            sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 3600, 0));
                            sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, vRank >= 5 ? 1 : 0));
                            sp.displayClientMessage(Component.literal("🩸 Manto de Penumbra Vampírica [Rango " + vRank + "/10] — Protegida del sol mientras tengas Energía.")
                                    .withStyle(ChatFormatting.RED), true);
                        }
                        ModNetwork.syncToClient(sp);
                        sp.getCooldowns().addCooldown(this, 200);
                    }
                    case WEREWOLF_HORN -> {
                        if (data.getWerewolfRank() == 0) {
                            data.setWerewolfRank(1);
                            sp.sendSystemMessage(Component.literal("🐺 ¡El Cuerno de Cernunnos despierta tu sangre lupina [Licántropo Rango 1/10]!")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                        }
                        int wRank = data.getWerewolfRank();
                        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 1));
                        sp.addEffect(new MobEffectInstance(MobEffects.JUMP, 1200, 1));
                        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, wRank >= 6 ? 1 : 0));

                        // Summon Wild Hunt Spirit Pack wolves!
                        int wolves = Math.min(3, 1 + wRank / 4);
                        for (int i = 0; i < wolves; i++) {
                            Wolf wolf = EntityType.WOLF.create(sl);
                            if (wolf != null) {
                                wolf.moveTo(sp.getX() + (i - 1), sp.getY(), sp.getZ() + 1, sp.getYRot(), 0f);
                                wolf.tame(sp);
                                wolf.setCustomName(Component.literal("Sabueso de la Cacería Salvaje").withStyle(ChatFormatting.GOLD));
                                sl.addFreshEntity(wolf);
                            }
                        }
                        sl.playSound(null, sp.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 1.3f, 0.9f);
                        ModNetwork.syncToClient(sp);
                        sp.getCooldowns().addCooldown(this, 400);
                    }
                }
            });
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @SubscribeEvent
    public static void onVampireSunTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (!(event.player instanceof ServerPlayer sp) || sp.tickCount % 40 != 0) return;

        MagicDataProvider.get(sp).ifPresent(data -> {
            if (!data.isVampireAwakened()) return;
            ServerLevel sl = sp.serverLevel();
            if (sl.isDay() && !sl.isRaining() && sl.canSeeSky(sp.blockPosition()) && !sp.isCreative()) {
                // Gothic QoL: holding or carrying Lilith's Penumbra Chalice shields you from sunburn using Infusion Energy!
                boolean hasUmbrellaRelic = sp.getInventory().contains(new ItemStack(thisItemForPenumbra()));
                if (hasUmbrellaRelic && data.consumeInfusionEnergy(2.5f)) {
                    sp.clearFire();
                    ModNetwork.syncToClient(sp);
                } else {
                    sp.setSecondsOnFire(3);
                }
            }
        });
    }

    private static Item thisItemForPenumbra() {
        return com.brianchirinos.witcheryexpansion.item.ModItems.LILITH_PENUMBRA_CHALICE.get();
    }

    @SubscribeEvent
    public static void onInquisitorHurtReduction(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp) || sp.level().isClientSide) return;
        MagicDataProvider.get(sp).ifPresent(d -> {
            if (d.getInquisitorRank() > 0 && event.getSource().getMsgId().contains("magic")) {
                float reduction = 0.12f + (d.getInquisitorRank() * 0.04f); // Up to -52% magic damage at Rank 10!
                event.setAmount(event.getAmount() * (1.0f - reduction));
            }
        });
    }

    @SubscribeEvent
    public static void onFactionHuntProgress(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer sp) || sp.level().isClientSide) return;
        LivingEntity slain = event.getEntity();

        MagicDataProvider.get(sp).ifPresent(d -> {
            // 1. Inquisitor Order Contracts (Ranks 1 -> 10)
            if (d.getInquisitorRank() > 0 && d.getInquisitorRank() < 10) {
                boolean validQuarry = slain instanceof Witch || slain instanceof RivalWitchEntity
                        || slain instanceof Evoker || slain instanceof Phantom || slain.getMobType() == MobType.UNDEAD;
                if (validQuarry) {
                    int pts = (slain instanceof RivalWitchEntity rw && rw.isMatriarch()) ? 4 : 1;
                    int nextContracts = d.getInquisitorContracts() + pts;
                    d.setInquisitorContracts(nextContracts);
                    int needed = d.getInquisitorRank() * 4;
                    if (nextContracts >= needed) {
                        d.setInquisitorContracts(0);
                        d.setInquisitorRank(d.getInquisitorRank() + 1);
                        WitchCurrencyHelper.giveObols(sp, 6);
                        sp.sendSystemMessage(Component.literal("⚔ ¡Ascenso en la Orden del Inquisidor: Rango "
                                        + d.getInquisitorRank() + "/10! (+6 Óbolos de recompensa)")
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    }
                    ModNetwork.syncToClient(sp);
                }
            }

            // 2. Vampire Nocturnal Feast progression (Ranks 1 -> 10)
            if (d.getVampireRank() > 0 && d.getVampireRank() < 10 && !sp.level().isDay()) {
                if (sp.getRandom().nextInt(3 + d.getVampireRank()) == 0) {
                    d.setVampireRank(d.getVampireRank() + 1);
                    sp.sendSystemMessage(Component.literal("🩸 ¡La sangre nocturna fortalece tu linaje de Lilith: Vampiro Rango "
                                    + d.getVampireRank() + "/10!")
                            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                    ModNetwork.syncToClient(sp);
                }
            }

            // 3. Werewolf Wild Hunt progression (Ranks 1 -> 10)
            if (d.getWerewolfRank() > 0 && d.getWerewolfRank() < 10 && !sp.level().isDay()) {
                if (sp.getRandom().nextInt(3 + d.getWerewolfRank()) == 0) {
                    d.setWerewolfRank(d.getWerewolfRank() + 1);
                    sp.sendSystemMessage(Component.literal("🐺 ¡Cernunnos bendice tu presa: Licántropo Rango "
                                    + d.getWerewolfRank() + "/10!")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    ModNetwork.syncToClient(sp);
                }
            }
        });
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String key = switch (factionType) {
            case INQUISITOR -> "item.witchery_expansion.inquisitor_seal.desc";
            case VAMPIRE_PENUMBRA -> "item.witchery_expansion.lilith_penumbra_chalice.desc";
            case WEREWOLF_HORN -> "item.witchery_expansion.wild_hunt_horn.desc";
        };
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }
}
