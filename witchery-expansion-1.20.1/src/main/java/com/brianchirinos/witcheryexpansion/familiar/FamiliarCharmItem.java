package com.brianchirinos.witcheryexpansion.familiar;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.economy.WitchCurrencyHelper;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Immortal Familiar Pact Charm (Gato, Sapo, Búho, Cuervo, Cabra Negra 'Black Phillip'):
 * - Right-click a Cat, Frog, Parrot, Allay, or Goat to bind it as your Immortal Familiar!
 * - Shift + Right-click in air: cycles & attunes your Familiar Spirit archetype directly.
 * - Immortal Bond: any bound pet receiving fatal damage dissolves into astral mist and heals instead of dying!
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public class FamiliarCharmItem extends Item {
    private static final String[] FAMILIARS = {"cat", "toad", "owl", "raven", "black_goat"};

    public FamiliarCharmItem(Properties properties) {
        super(properties);
    }

    public static String familiarTitle(String id) {
        return switch (id) {
            case "cat" -> "Gato Brujo (+18% Maldiciones y Nueve Vidas)";
            case "toad" -> "Sapo de Caldero (+15% Brebajes y 25% Hechizo Gratis)";
            case "owl" -> "Búho Lunar (-20% Cooldown de Varita y Caída Suave)";
            case "raven" -> "Cuervo de Augurio (Halla Óbolos Brillantes en Caza)";
            case "black_goat" -> "Cabra Negra del Sabbat (+15% Estabilidad Ritual y Embiste Agresores)";
            default -> "Ninguno";
        };
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
            String type = "";
            if (target instanceof Cat) type = "cat";
            else if (target instanceof Frog) type = "toad";
            else if (target instanceof Parrot) type = "owl";
            else if (target instanceof Allay) type = "raven";
            else if (target instanceof Goat) type = "black_goat";

            if (!type.isEmpty()) {
                String finalType = type;
                target.getPersistentData().putUUID("WITCFamiliarOwner", sp.getUUID());
                target.setCustomName(Component.literal("Familiar de " + sp.getGameProfile().getName()).withStyle(ChatFormatting.GREEN));
                MagicDataProvider.get(sp).ifPresent(d -> {
                    d.setBoundFamiliarType(finalType);
                    ModNetwork.syncToClient(sp);
                });
                sp.serverLevel().playSound(null, target.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.3f);
                sp.sendSystemMessage(Component.literal("🐾 Pacto Inmortal sellado: " + familiarTitle(finalType))
                        .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp && sp.isShiftKeyDown()) {
            MagicDataProvider.get(sp).ifPresent(d -> {
                String cur = d.getBoundFamiliarType();
                int nextIdx = 0;
                for (int i = 0; i < FAMILIARS.length; i++) {
                    if (FAMILIARS[i].equals(cur)) {
                        nextIdx = (i + 1) % FAMILIARS.length;
                        break;
                    }
                }
                String next = FAMILIARS[nextIdx];
                d.setBoundFamiliarType(next);
                ModNetwork.syncToClient(sp);
                sp.displayClientMessage(Component.literal("🐾 Espíritu Familiar Vinculado: " + familiarTitle(next))
                        .withStyle(ChatFormatting.GREEN), true);
            });
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    @SubscribeEvent
    public static void onFamiliarOrOwnerDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !(entity.level() instanceof ServerLevel sl)) return;

        // 1. Immortal Familiar Protection: Bound animal NEVER permanently dies!
        boolean isBoundPet = entity.getPersistentData().hasUUID("WITCFamiliarOwner")
                || (entity instanceof TamableAnimal ta && ta.isTame());
        if (isBoundPet) {
            event.setCanceled(true);
            entity.setHealth(entity.getMaxHealth());
            entity.removeAllEffects();
            sl.sendParticles(ParticleTypes.WITCH, entity.getX(), entity.getY() + 0.6, entity.getZ(), 24, 0.4, 0.4, 0.4, 0.05);
            if (entity.getPersistentData().hasUUID("WITCFamiliarOwner")) {
                Player owner = sl.getPlayerByUUID(entity.getPersistentData().getUUID("WITCFamiliarOwner"));
                if (owner != null) {
                    entity.teleportTo(owner.getX(), owner.getY() + 0.5, owner.getZ());
                    owner.displayClientMessage(Component.literal("🐾 El Vínculo Inmortal rescata a tu Familiar de la muerte en niebla astral.")
                            .withStyle(ChatFormatting.AQUA), true);
                }
            }
            return;
        }

        // 2. Raven Familiar Passive: finds shiny Lunar Obols when monsters fall!
        if (entity instanceof Monster && event.getSource().getEntity() instanceof ServerPlayer sp) {
            MagicDataProvider.get(sp).ifPresent(d -> {
                if ("raven".equals(d.getBoundFamiliarType()) && sp.getRandom().nextFloat() < 0.35f) {
                    WitchCurrencyHelper.giveObols(sp, 1 + sp.getRandom().nextInt(2));
                }
            });
        }

        // 3. Cat Familiar 'Nine Lives' emergency rescue (10-min cooldown)
        if (entity instanceof ServerPlayer sp) {
            long cd = sp.getPersistentData().getLong("WITCCatNineLivesUntil");
            if (cd <= sl.getGameTime()) {
                boolean hasCat = MagicDataProvider.get(sp).map(d -> "cat".equals(d.getBoundFamiliarType())).orElse(false);
                if (hasCat) {
                    event.setCanceled(true);
                    sp.setHealth(6.0f);
                    sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
                    sp.getPersistentData().putLong("WITCCatNineLivesUntil", sl.getGameTime() + 12000L);
                    sl.playSound(null, sp.blockPosition(), SoundEvents.CAT_AMBIENT, SoundSource.PLAYERS, 1.2f, 1.0f);
                    sp.displayClientMessage(Component.literal("🐈‍⬛ ¡Nueve Vidas! Tu Gato Familiar te arranca de las garras de la muerte.")
                            .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onOwnerAttacked(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp) || sp.level().isClientSide) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == sp) return;

        MagicDataProvider.get(sp).ifPresent(d -> {
            switch (d.getBoundFamiliarType()) {
                case "toad" -> attacker.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
                case "owl" -> attacker.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                case "black_goat" -> {
                    Vec3 ram = attacker.position().subtract(sp.position()).normalize().scale(1.35);
                    attacker.setDeltaMovement(ram.x, 0.45, ram.z);
                    attacker.hurtMarked = true;
                }
            }
        });
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.witchery_expansion.familiar_charm.desc").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("item.witchery_expansion.familiar_charm.desc2").withStyle(ChatFormatting.GRAY));
    }
}
