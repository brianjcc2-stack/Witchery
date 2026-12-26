package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Cosmic horror grimoire inspired by Lovecraftian forbidden tomes.
 * Grants Spirit XP and shifts Shadow affinity, but consecutive reads build madness
 * and unleash eerie hallucinations, darkness, and notoriety.
 */
public class TomeUnseenItem extends Item {
    private static final String TAG_MADNESS = "UnseenMadness";
    private static final int MAX_MADNESS = 5;
    private static final int COOLDOWN_TICKS = 100;

    public TomeUnseenItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer sp) {
            CompoundTag tag = stack.getOrCreateTag();
            int madness = tag.getInt(TAG_MADNESS) + 1;

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    madness >= 3 ? SoundEvents.AMBIENT_CAVE.value() : SoundEvents.BOOK_PAGE_TURN,
                    SoundSource.PLAYERS, 1.0f, 0.7f + level.random.nextFloat() * 0.25f);

            serverLevel.sendParticles(ParticleTypes.PORTAL,
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    14, 0.8, 0.8, 0.8, 0.15);

            boolean abyssBreak = madness >= MAX_MADNESS;
            int xpGain = abyssBreak ? 55 : 24;

            MagicDataProvider.get(sp).ifPresent(data -> {
                data.addXp(xpGain, MagicBranch.SPIRIT);
                data.shiftAffinity(Affinity.SHADOW, abyssBreak ? 0.6f : 0.25f);
                data.addNotoriety(abyssBreak ? 5 : 2);
                data.recordMagicActivity(level.getGameTime());
            });
            ModNetwork.syncToClient(sp);

            if (abyssBreak) {
                tag.putInt(TAG_MADNESS, 0);
                sp.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140, 0));
                sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0));
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 0.9f, 0.55f);
                serverLevel.sendParticles(ParticleTypes.SOUL,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        24, 1.5, 1.0, 1.5, 0.05);
                sp.displayClientMessage(Component.translatable("message.witchery_expansion.tome_unseen.abyss")
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), true);
            } else {
                tag.putInt(TAG_MADNESS, madness);
                if (madness >= 3) {
                    sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
                }
                if (madness >= 4) {
                    sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
                }
                sp.displayClientMessage(Component.translatable("message.witchery_expansion.tome_unseen.read", madness, MAX_MADNESS)
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }

            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int madness = stack.hasTag() ? stack.getTag().getInt(TAG_MADNESS) : 0;
        tooltip.add(Component.translatable("item.witchery_expansion.tome_of_the_unseen.desc")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.witchery_expansion.tome_of_the_unseen.madness", madness, MAX_MADNESS)
                .withStyle(madness >= 3 ? ChatFormatting.RED : ChatFormatting.DARK_PURPLE));
    }
}
