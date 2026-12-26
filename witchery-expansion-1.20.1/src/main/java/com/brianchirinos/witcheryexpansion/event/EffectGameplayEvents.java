package com.brianchirinos.witcheryexpansion.event;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.coven.SupremeWitchSavedData;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.entity.RivalWitchEntity;
import com.brianchirinos.witcheryexpansion.entity.ThrownCustomBrewEntity;
import com.brianchirinos.witcheryexpansion.item.InquisitorCrossbowItem;
import com.brianchirinos.witcheryexpansion.item.MirrorArmorItem;
import com.brianchirinos.witcheryexpansion.item.PortablePouchItem;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * Implements live gameplay mechanics for the 20 custom MobEffects, Horrocrux death-cheat,
 * Unbreakable Vow damage sharing, DispersalMantle retaliation, Mirror Armor reflection,
 * Inquisitor gear bonuses, Bottomless Satchel auto-pickup, and Boss Mastery tracking.
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class EffectGameplayEvents {
    private EffectGameplayEvents() {
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player p) {
            var morph = com.brianchirinos.witcheryexpansion.path.MorphManager.getMorph(p);
            if (morph.isFlyingMorph()
                    || morph == com.brianchirinos.witcheryexpansion.path.ActiveMorph.ANIMAGUS_CAT
                    || morph == com.brianchirinos.witcheryexpansion.path.ActiveMorph.WEREWOLF_WOLF
                    || morph == com.brianchirinos.witcheryexpansion.path.ActiveMorph.WEREWOLF_BEAST) {
                event.setDamageMultiplier(0.0f);
                event.setCanceled(true);
                return;
            }
            boolean owlFamiliar = MagicDataProvider.get(p).map(d -> "owl".equals(d.getFamiliarType())).orElse(false);
            if (owlFamiliar) {
                event.setDamageMultiplier(event.getDamageMultiplier() * 0.5f);
            }
        }
        if (event.getEntity().hasEffect(ModEffects.POLYMORPH.get())
                || event.getEntity().hasEffect(ModEffects.ASTRAL_PROJECTION.get())) {
            event.setDamageMultiplier(0.0f);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        if (event.getEntity() instanceof LivingEntity living && living.hasEffect(ModEffects.BANISHMENT.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;

        // Pacified attacker cannot deal combat damage
        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            if (attacker.hasEffect(ModEffects.PACIFIED.get())) {
                event.setCanceled(true);
                return;
            }

            // Lifesteal heals attacker
            if (attacker.hasEffect(ModEffects.LIFESTEAL.get())) {
                int amp = attacker.getEffect(ModEffects.LIFESTEAL.get()).getAmplifier();
                attacker.heal(event.getAmount() * (0.25f + amp * 0.15f));
            }

            // Inquisitor Crossbow judgment bonus against witches & undead
            ItemStack main = attacker.getMainHandItem();
            if (main.getItem() instanceof InquisitorCrossbowItem) {
                if (victim instanceof Witch || victim instanceof RivalWitchEntity || victim.getMobType() == MobType.UNDEAD) {
                    event.setAmount(event.getAmount() * 1.65f);
                }
            }

            // DispersalMantle retaliation shroud on victim
            long mantleExpire = victim.getPersistentData().getLong("WITCMantleExpire");
            if (mantleExpire > victim.level().getGameTime() && attacker != victim) {
                String effId = victim.getPersistentData().getString("WITCMantleEffect");
                if (effId.startsWith("action:") && victim.level() instanceof ServerLevel sl) {
                    ThrownCustomBrewEntity.applyBrewAction(sl, effId.substring("action:".length()), attacker, victim, 160, 0);
                } else {
                    MobEffect eff = ThrownCustomBrewEntity.resolveEffect(effId);
                    attacker.addEffect(new MobEffectInstance(eff, 160, 0));
                }
            }
        }

        // Frailty increases damage taken
        if (victim.hasEffect(ModEffects.FRAILTY.get())) {
            int amp = victim.getEffect(ModEffects.FRAILTY.get()).getAmplifier();
            event.setAmount(event.getAmount() * (1.20f + amp * 0.15f));
        }

        // Armor passives: Inquisitor Cloak & Mirror Armor
        ItemStack chest = victim.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack head = victim.getItemBySlot(EquipmentSlot.HEAD);
        if (chest.getItem() instanceof MirrorArmorItem chestArmor) {
            if (chestArmor.isInquisitorCloak() && event.getSource().is(DamageTypeTags.WITCH_RESISTANT_TO)) {
                event.setAmount(event.getAmount() * 0.55f);
            } else if (!chestArmor.isInquisitorCloak() && event.getSource().getEntity() instanceof LivingEntity atk && atk != victim) {
                atk.hurt(victim.level().damageSources().thorns(victim), Math.max(1.0f, event.getAmount() * 0.25f));
            }
        }
        if (head.getItem() instanceof MirrorArmorItem && event.getSource().is(DamageTypeTags.WITCH_RESISTANT_TO)) {
            event.setAmount(event.getAmount() * 0.80f);
        }

        // Voodoo Link shares 35% of damage to other Voodoo-linked targets nearby
        if (victim.hasEffect(ModEffects.VOODOO_LINK.get()) && !event.getSource().getMsgId().equals("indirectMagic")) {
            List<LivingEntity> linked = victim.level().getEntitiesOfClass(LivingEntity.class,
                    new AABB(victim.blockPosition()).inflate(16.0),
                    e -> e != victim && e.hasEffect(ModEffects.VOODOO_LINK.get()));
            for (LivingEntity other : linked) {
                other.hurt(victim.level().damageSources().magic(), event.getAmount() * 0.35f);
            }
        }

        // Unbreakable Vow damage sharing between bound players
        if (victim instanceof ServerPlayer sp && !event.getSource().getMsgId().equals("magic")) {
            MagicDataProvider.get(sp).ifPresent(data -> {
                String vowId = data.getUnbreakableVowId();
                if (!vowId.isEmpty()) {
                    List<ServerPlayer> partners = sp.server.getPlayerList().getPlayers().stream()
                            .filter(p -> p != sp && p.level() == sp.level()
                                    && MagicDataProvider.get(p).map(d -> vowId.equals(d.getUnbreakableVowId())).orElse(false))
                            .toList();
                    if (!partners.isEmpty()) {
                        float split = event.getAmount() / (partners.size() + 1);
                        event.setAmount(split);
                        for (ServerPlayer partner : partners) {
                            partner.hurt(sp.level().damageSources().magic(), split);
                        }
                    }
                }
            });
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;

        // 1. Physical Horrocrux Reliquary resurrection OR Cat Nine Lives save!
        if (entity instanceof ServerPlayer player) {
            if (com.brianchirinos.witcheryexpansion.horrocrux.HorrocruxSavedData.get(player.server)
                    .tryResurrectViaPhysicalReliquary(player)) {
                event.setCanceled(true);
                SupremeWitchSavedData.evaluateSupremeThrone(player.server);
                return;
            }

            // Cat Animagus (Lvl 7+) or Cat Familiar "Nine Lives" rescue (10 min cooldown)
            long now = player.level().getGameTime();
            long lastNineLives = player.getPersistentData().getLong("WITCLastNineLives");
            boolean hasNineLives = MagicDataProvider.get(player).map(d ->
                    "cat".equals(d.getFamiliarType())
                            || (d.getMajorPath() == com.brianchirinos.witcheryexpansion.path.MajorPath.ANIMAGUS
                            && d.getAnimagusForm() == com.brianchirinos.witcheryexpansion.path.AnimagusForm.CAT
                            && d.getMajorPathLevel() >= 7)).orElse(false);
            if (hasNineLives && (now - lastNineLives) > 12000L) {
                player.getPersistentData().putLong("WITCLastNineLives", now);
                event.setCanceled(true);
                player.setHealth(6.0f);
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 2));
                player.sendSystemMessage(Component.literal("🐈‍⬛ ¡Nueve Vidas! Tu espíritu felino te ha salvado de un golpe mortal.")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                return;
            }

            MagicDataProvider.get(player).ifPresent(d -> d.setLastDeathGameTime(now));
        }

        // 2. Boss Mastery Score tracking when a player slays a major boss
        if (event.getSource().getEntity() instanceof ServerPlayer killer) {
            String bossKey = null;
            int pts = 0;
            if (entity instanceof EnderDragon) {
                bossKey = "ender_dragon";
                pts = 80;
            } else if (entity instanceof WitherBoss) {
                bossKey = "wither";
                pts = 70;
            } else if (entity instanceof RivalWitchEntity rw && rw.isMatriarch()) {
                bossKey = "rival_matriarch";
                pts = 95;
            } else {
                ResourceLocation typeKey = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
                if (typeKey != null && "witchery".equals(typeKey.getNamespace())) {
                    String path = typeKey.getPath();
                    if (path.contains("baba_yaga") || path.contains("death") || path.contains("lilith")
                            || path.contains("torment") || path.contains("leonard") || path.contains("huntsman")) {
                        bossKey = path;
                        pts = 90;
                    }
                }
            }

            if (bossKey != null) {
                final String finalKey = bossKey;
                final int finalPts = pts;
                MagicDataProvider.get(killer).ifPresent(data -> {
                    data.addBossDefeat(finalKey, finalPts);
                    ModNetwork.syncToClient(killer);
                });
                SupremeWitchSavedData.evaluateSupremeThrone(killer.server);
            }
        }
    }

    @SubscribeEvent
    public static void onItemPickup(EntityItemPickupEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        ItemStack picked = event.getItem().getItem();
        if (picked.isEmpty() || picked.getItem() instanceof PortablePouchItem) return;

        for (ItemStack invStack : player.getInventory().items) {
            if (invStack.getItem() instanceof PortablePouchItem pouch && pouch.isAutoCollectActive(invStack)) {
                SimpleContainer bag = PortablePouchItem.loadContainer(invStack, 54);
                ItemStack remainder = bag.addItem(picked.copy());
                if (remainder.getCount() != picked.getCount()) {
                    PortablePouchItem.saveContainer(invStack, bag);
                    picked.setCount(remainder.getCount());
                    if (picked.isEmpty()) {
                        event.getItem().discard();
                        event.setCanceled(true);
                    }
                    return;
                }
            }
        }
    }
}
