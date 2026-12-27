package com.brianchirinos.witcheryexpansion.item;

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
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Inspired by The Picture of Dorian Gray.
 * Bind with shift + right-click. While carried by its owner, it absorbs negative curses
 * (Poison, Wither, Weakness, Hunger) and accumulates Corruption (0..100).
 * If corruption reaches 100, or the owner shatters it prematurely, all stored torment bursts back.
 */
public class DorianPortraitItem extends Item {
    private static final String TAG_OWNER_UUID = "OwnerUUID";
    private static final String TAG_OWNER_NAME = "OwnerName";
    private static final String TAG_CORRUPTION = "Corruption";
    private static final int MAX_CORRUPTION = 100;

    private static final MobEffect[] ABSORBED_EFFECTS = {
            MobEffects.POISON,
            MobEffects.WITHER,
            MobEffects.WEAKNESS,
            MobEffects.HUNGER
    };

    public DorianPortraitItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer sp) {
            CompoundTag tag = stack.getOrCreateTag();
            if (!tag.hasUUID(TAG_OWNER_UUID)) {
                tag.putUUID(TAG_OWNER_UUID, sp.getUUID());
                tag.putString(TAG_OWNER_NAME, sp.getScoreboardName());
                tag.putInt(TAG_CORRUPTION, 0);
                level.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                        SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 0.9f);
                sp.displayClientMessage(Component.translatable("message.witchery_expansion.dorian.bound")
                        .withStyle(ChatFormatting.GOLD), true);
            } else if (sp.isShiftKeyDown() && tag.getInt(TAG_CORRUPTION) > 0) {
                dischargeCorruption(serverLevel, sp, stack, false);
            } else {
                int corruption = tag.getInt(TAG_CORRUPTION);
                sp.displayClientMessage(Component.translatable("message.witchery_expansion.dorian.status", corruption, MAX_CORRUPTION)
                        .withStyle(corruption >= 75 ? ChatFormatting.DARK_RED : ChatFormatting.YELLOW), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /**
     * Called periodically from ModEvents.onPlayerTick for bound portraits in inventory OR Curios slots!
     */
    public static void tickInventory(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        java.util.List<ItemStack> candidates = new java.util.ArrayList<>(
                com.brianchirinos.witcheryexpansion.integration.CuriosCompat.findEquippedStacks(
                        player, s -> s.getItem() instanceof DorianPortraitItem));
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.getItem() instanceof DorianPortraitItem) candidates.add(st);
        }
        for (ItemStack stack : candidates) {
            CompoundTag tag = stack.getTag();
            if (tag == null || !tag.hasUUID(TAG_OWNER_UUID)) continue;
            UUID ownerId = tag.getUUID(TAG_OWNER_UUID);
            if (!ownerId.equals(player.getUUID())) continue;

            int absorbed = 0;
            for (MobEffect effect : ABSORBED_EFFECTS) {
                if (player.hasEffect(effect)) {
                    player.removeEffect(effect);
                    absorbed++;
                }
            }
            if (absorbed <= 0) continue;

            int corruption = Math.min(MAX_CORRUPTION, tag.getInt(TAG_CORRUPTION) + absorbed * 12);
            tag.putInt(TAG_CORRUPTION, corruption);

            level.sendParticles(ParticleTypes.SMOKE,
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    8, 0.35, 0.5, 0.35, 0.02);

            if (corruption >= MAX_CORRUPTION) {
                dischargeCorruption(level, player, stack, true);
            } else {
                player.displayClientMessage(Component.translatable("message.witchery_expansion.dorian.absorbed", corruption, MAX_CORRUPTION)
                        .withStyle(ChatFormatting.DARK_GRAY), true);
            }
            break;
        }
    }

    private static void dischargeCorruption(ServerLevel level, ServerPlayer player, ItemStack stack, boolean shattered) {
        CompoundTag tag = stack.getOrCreateTag();
        int corruption = Math.max(10, tag.getInt(TAG_CORRUPTION));
        tag.putInt(TAG_CORRUPTION, 0);

        float damage = Math.min(12.0f, Math.max(2.0f, corruption / 10.0f));
        player.hurt(level.damageSources().magic(), damage);
        player.addEffect(new MobEffectInstance(MobEffects.WITHER, 60 + corruption, 0));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100 + corruption, 0));

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2f, 0.65f);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                player.getX(), player.getY() + 1.0, player.getZ(),
                20, 0.8, 0.8, 0.8, 0.06);

        if (shattered) {
            player.displayClientMessage(Component.translatable("message.witchery_expansion.dorian.shattered")
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), true);
            stack.shrink(1);
        } else {
            player.displayClientMessage(Component.translatable("message.witchery_expansion.dorian.purged")
                    .withStyle(ChatFormatting.RED), true);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.witchery_expansion.dorian_portrait.desc")
                .withStyle(ChatFormatting.GRAY));
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.hasUUID(TAG_OWNER_UUID)) {
            int corruption = tag.getInt(TAG_CORRUPTION);
            String stageKey = corruption >= 75 ? "rotted"
                    : corruption >= 50 ? "cracked"
                    : corruption >= 25 ? "pale" : "intact";
            ChatFormatting color = corruption >= 75 ? ChatFormatting.DARK_RED
                    : corruption >= 50 ? ChatFormatting.RED
                    : corruption >= 25 ? ChatFormatting.YELLOW : ChatFormatting.GREEN;

            tooltip.add(Component.translatable("item.witchery_expansion.dorian_portrait.owner", tag.getString(TAG_OWNER_NAME))
                    .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("item.witchery_expansion.dorian_portrait.state." + stageKey, corruption, MAX_CORRUPTION)
                    .withStyle(color));
        } else {
            tooltip.add(Component.translatable("item.witchery_expansion.dorian_portrait.unbound")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
