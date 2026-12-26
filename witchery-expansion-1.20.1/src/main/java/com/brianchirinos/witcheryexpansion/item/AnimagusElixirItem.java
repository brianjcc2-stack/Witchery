package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.path.AnimagusForm;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Harry Potter-inspired Animagus Elixir:
 * - Matures passively while held in inventory under moonlight (100% lunar charge).
 * - Must be drunk during a Thunderstorm (`level.isThundering()`) to awaken the Animagus Path!
 * - Drinking prematurely or outside a storm causes a grotesque transfiguration backfire.
 */
public class AnimagusElixirItem extends Item {
    public static final int REQUIRED_LUNAR_TICKS = 600; // 30 seconds under open moonlight

    public AnimagusElixirItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        int charge = stack.getOrCreateTag().getInt("LunarCharge");
        if (charge >= REQUIRED_LUNAR_TICKS) return;

        long dayTime = level.getDayTime() % 24000L;
        boolean isNight = dayTime >= 13000L && dayTime <= 23000L;
        if (isNight && level.canSeeSky(player.blockPosition())) {
            int next = Math.min(REQUIRED_LUNAR_TICKS, charge + 1);
            stack.getOrCreateTag().putInt("LunarCharge", next);
            if (next == REQUIRED_LUNAR_TICKS) {
                player.displayClientMessage(Component.literal("🌙 ¡La Hoja de Mandrágora en tu Elixir de Animago ha madurado bajo la luna! Bébelo durante una tormenta eléctrica.")
                        .withStyle(ChatFormatting.AQUA), true);
            }
        }
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity living) {
        if (!level.isClientSide && living instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
            int charge = stack.getOrCreateTag().getInt("LunarCharge");
            boolean matured = charge >= REQUIRED_LUNAR_TICKS || sp.isCreative();
            boolean storm = sl.isThundering() || sp.isCreative();

            MagicDataProvider.get(sp).ifPresent(data -> {
                if (data.getMajorPath() != MajorPath.NONE && data.getMajorPath() != MajorPath.ANIMAGUS) {
                    sp.sendSystemMessage(Component.literal("Tu alma ya pertenece a otra Senda ("
                                    + Component.translatable(data.getMajorPath().getTranslationKey()).getString()
                                    + "). Debes realizar primero el Rito de Purificación del Alba.")
                            .withStyle(ChatFormatting.RED));
                    return;
                }

                if (!matured || !storm) {
                    // Authentic Harry Potter Animagus mishap!
                    sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400, 1));
                    sp.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
                    sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 1));
                    sp.sendSystemMessage(Component.literal(!matured
                                    ? "✘ ¡El elixir aún no había madurado bajo la luz de la luna! Sufres una mutación fallida."
                                    : "✘ ¡El cielo está en calma! El Elixir de Animago solo despierta bajo una tormenta eléctrica.")
                            .withStyle(ChatFormatting.RED));
                    return;
                }

                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
                if (bolt != null) {
                    bolt.setVisualOnly(true);
                    bolt.moveTo(sp.position());
                    sl.addFreshEntity(bolt);
                }

                if (data.getMajorPath() == MajorPath.ANIMAGUS) {
                    int nextLvl = Math.min(10, data.getMajorPathLevel() + 1);
                    data.setMajorPathLevel(nextLvl);
                    sp.sendSystemMessage(Component.literal("✦ ¡Tu maestría como Animago asciende al Nivel " + nextLvl + "/10!")
                            .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                } else {
                    AnimagusForm revealed = AnimagusForm.fromAffinity(data.getDominantAffinity());
                    data.setMajorPath(MajorPath.ANIMAGUS);
                    data.setMajorPathLevel(1);
                    data.setAnimagusForm(revealed);
                    sp.playSound(SoundEvents.TOTEM_USE, 0.9f, 1.2f);
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 1.0, sp.getZ(), 40, 0.6, 1.0, 0.6, 0.15);
                    sp.sendSystemMessage(Component.literal("⚡ ¡EL TRUENO REVELA TU ESPÍRITU ANIMAL! Te has convertido en un Animago: ")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                            .append(Component.translatable(revealed.getTranslationKey()).withStyle(ChatFormatting.GREEN)));
                    sp.sendSystemMessage(Component.literal("Pulsa la tecla 'V' o usa /animago para transformarte sin varita.")
                            .withStyle(ChatFormatting.AQUA));
                }
                ModNetwork.syncToClient(sp);
            });
        }

        if (living instanceof Player p && p.getAbilities().instabuild) {
            return stack;
        }
        return new ItemStack(Items.GLASS_BOTTLE);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getInt("LunarCharge") >= REQUIRED_LUNAR_TICKS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int pct = Math.min(100, (stack.getOrCreateTag().getInt("LunarCharge") * 100) / REQUIRED_LUNAR_TICKS);
        tooltip.add(Component.literal("Maduración Lunar: " + pct + "%")
                .withStyle(pct >= 100 ? ChatFormatting.AQUA : ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.witchery_expansion.animagus_elixir.desc")
                .withStyle(ChatFormatting.DARK_GREEN));
    }
}
