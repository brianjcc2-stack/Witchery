package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Inspired by the Pied Piper of Hamelin.
 * Draws small creatures and villagers toward the player at the cost of exhaustion
 * and (at night near villagers) increased dark notoriety.
 */
public class PiedBonePipeItem extends Item {
    private static final double CHARM_RADIUS = 16.0D;
    private static final int COOLDOWN_TICKS = 80;

    public PiedBonePipeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer sp) {
            float pitch = 0.85f + level.random.nextFloat() * 0.45f;
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.2f, pitch);

            serverLevel.sendParticles(ParticleTypes.NOTE,
                    player.getX(), player.getY() + 1.4, player.getZ(),
                    10, 0.9, 0.4, 0.9, 0.02);

            AABB area = player.getBoundingBox().inflate(CHARM_RADIUS, 6.0D, CHARM_RADIUS);
            List<Mob> targets = level.getEntitiesOfClass(Mob.class, area, PiedBonePipeItem::isCharmableTarget);

            int charmed = 0;
            boolean luredVillager = false;
            for (Mob mob : targets) {
                mob.getNavigation().moveTo(player.getX(), player.getY(), player.getZ(), 1.25D);
                serverLevel.sendParticles(ParticleTypes.NOTE,
                        mob.getX(), mob.getY() + mob.getBbHeight() + 0.3, mob.getZ(),
                        2, 0.2, 0.1, 0.2, 0.0);
                charmed++;
                if (mob instanceof Villager) {
                    luredVillager = true;
                }
            }

            player.causeFoodExhaustion(2.5f);
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));

            if (charmed > 0) {
                int finalCharmed = charmed;
                boolean nightVillager = luredVillager && level.isNight();
                MagicDataProvider.get(sp).ifPresent(data -> {
                    data.addXp(Math.min(25f, finalCharmed * 4f), MagicBranch.NATURE);
                    data.shiftAffinity(Affinity.STORM, 0.1f);
                    if (nightVillager) {
                        data.addNotoriety(2);
                    }
                    data.recordMagicActivity(level.getGameTime());
                });
                ModNetwork.syncToClient(sp);
                sp.displayClientMessage(Component.translatable("message.witchery_expansion.pied_pipe.charmed", charmed)
                        .withStyle(ChatFormatting.AQUA), true);
            } else {
                sp.displayClientMessage(Component.translatable("message.witchery_expansion.pied_pipe.none")
                        .withStyle(ChatFormatting.GRAY), true);
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static boolean isCharmableTarget(Mob mob) {
        return mob instanceof Silverfish
                || mob instanceof Bat
                || mob instanceof Frog
                || mob instanceof Slime
                || mob instanceof Wolf
                || mob instanceof Pig
                || mob instanceof Sheep
                || mob instanceof Cat
                || mob instanceof Villager;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.witchery_expansion.pied_bone_pipe.desc")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.witchery_expansion.pied_bone_pipe.cost")
                .withStyle(ChatFormatting.DARK_AQUA));
    }
}
