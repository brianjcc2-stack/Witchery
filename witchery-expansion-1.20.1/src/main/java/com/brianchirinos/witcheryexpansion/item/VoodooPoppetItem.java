package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Multi-purpose Voodoo & Ward Poppet (usable in both Singleplayer PvE against Bosses/Matriarchs and Multiplayer):
 * - Bind with a filled Taglock Kit in offhand (Shift + Right-click).
 * - Cycle Poppet Rite (Shift + Right-click without Taglock):
 *   0 = Death Ward (Protección Vital — saves bound player/familiar from death with 3-min Astral Scar anti-spam balance)
 *   1 = Voodoo Yank & Shieldbreaker (arrastra a jefes/brujas rivales o quiebra su guardia a distancia)
 *   2 = Needle of Silence & Frailty (apuñala el muñeco silenciando y debilitando a la víctima)
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public class VoodooPoppetItem extends Item {
    public static final int MODE_DEATH_WARD = 0;
    public static final int MODE_VOODOO_YANK = 1;
    public static final int MODE_SILENCE_PIN = 2;

    public VoodooPoppetItem(Properties properties) {
        super(properties);
    }

    public static int getMode(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt("PoppetMode") : MODE_DEATH_WARD;
    }

    public static String modeLabel(int mode) {
        return switch (mode) {
            case MODE_VOODOO_YANK -> "Vudú: Tirón y Rompe-Escudos (PvE/PvP)";
            case MODE_SILENCE_PIN -> "Vudú: Aguja de Silencio y Fragilidad";
            default -> "Resguardo de Muerte (con Cicatriz Astral 3 min)";
        };
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel sl) {
            ItemStack off = player.getOffhandItem();

            // 1. Bind Taglock from offhand
            if (player.isShiftKeyDown()
                    && com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.isTaglockKit(off)
                    && !TaglockKitItem.getBoundName(off).isEmpty()) {
                var tag = stack.getOrCreateTag();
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
                return InteractionResultHolder.success(stack);
            }

            // 2. Cycle Poppet mode
            if (player.isShiftKeyDown()) {
                int next = (getMode(stack) + 1) % 3;
                stack.getOrCreateTag().putInt("PoppetMode", next);
                player.displayClientMessage(Component.literal("🪆 Modo del Muñeco: " + modeLabel(next))
                        .withStyle(ChatFormatting.GOLD), true);
                return InteractionResultHolder.success(stack);
            }

            // 3. Active Voodoo invocation (PvE Bosses, Rival Witches, Monsters, or Players!)
            int mode = getMode(stack);
            if (mode == MODE_VOODOO_YANK || mode == MODE_SILENCE_PIN) {
                if (stack.hasTag() && stack.getTag().getBoolean("IsDecoy")) {
                    // Backfire from Decoy Bed Taglock!
                    player.addEffect(new MobEffectInstance(ModEffects.POLYMORPH.get(), 200, 0));
                    player.displayClientMessage(Component.literal("🐸 ¡El Taglock era un Señuelo Purificado! El conjuro vudú rebota sobre ti.")
                            .withStyle(ChatFormatting.RED), true);
                    stack.hurtAndBreak(8, player, p -> p.broadcastBreakEvent(hand));
                    return InteractionResultHolder.fail(stack);
                }

                Entity found = TaglockKitItem.findBoundEntity(sl, stack);
                if (!(found instanceof LivingEntity victim) || victim.level() != sl) {
                    player.displayClientMessage(Component.literal(" ata primero un Taglock válido en la mano secundaria (Shift+Clic der.).")
                            .withStyle(ChatFormatting.RED), true);
                    return InteractionResultHolder.fail(stack);
                }

                if (mode == MODE_VOODOO_YANK) {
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
                stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
                return InteractionResultHolder.success(stack);
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    @SubscribeEvent
    public static void onFatalDamage(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !(entity instanceof Player player)) return;

        // Astral Scar anti-spam balance: 3-minute cooldown between Death Ward Poppets!
        long lastPoppetSave = player.getPersistentData().getLong("WITCPoppetScarUntil");
        if (lastPoppetSave > player.level().getGameTime()) return;

        for (int i = 0; i < player.getInventory().items.size(); i++) {
            ItemStack s = player.getInventory().items.get(i);
            if (com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.isVoodooPoppet(s)
                    && s.getItem() instanceof VoodooPoppetItem && getMode(s) == MODE_DEATH_WARD) {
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

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Modo: " + modeLabel(getMode(stack))).withStyle(ChatFormatting.GOLD));
        String bound = TaglockKitItem.getBoundName(stack);
        tooltip.add(Component.literal("Atado a: " + (bound.isEmpty() ? "Portadora (Auto)" : bound)).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("item.witchery_expansion.voodoo_poppet.desc").withStyle(ChatFormatting.GRAY));
    }
}
