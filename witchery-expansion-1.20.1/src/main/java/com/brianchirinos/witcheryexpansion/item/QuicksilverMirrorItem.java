package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.entity.MirrorCloneEntity;
import com.brianchirinos.witcheryexpansion.entity.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Quicksilver Mirror:
 * - Right-click: leaves behind an illusory Mirror Clone decoy, cloaks the witch, and blinks forward.
 * - Shift + Right-click on block: anchors a Mirror Sanctuary return point.
 * - Shift + Right-click in air: recalls to the anchored Mirror Sanctuary.
 */
public class QuicksilverMirrorItem extends Item {
    public QuicksilverMirrorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown()) {
            Level level = ctx.getLevel();
            if (!level.isClientSide) {
                BlockPos pos = ctx.getClickedPos().above();
                CompoundTag tag = ctx.getItemInHand().getOrCreateTag();
                tag.putBoolean("Bound", true);
                tag.putInt("AnchorX", pos.getX());
                tag.putInt("AnchorY", pos.getY());
                tag.putInt("AnchorZ", pos.getZ());
                tag.putString("AnchorDim", level.dimension().location().toString());
                ctx.getPlayer().displayClientMessage(Component.literal("✦ Espejo de Azogue anclado en ("
                                + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ").")
                        .withStyle(ChatFormatting.AQUA), true);
                level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 0.9f, 1.3f);
            }
            return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
            if (sp.isShiftKeyDown()) {
                CompoundTag tag = stack.getOrCreateTag();
                if (!tag.getBoolean("Bound") || !tag.getString("AnchorDim").equals(sl.dimension().location().toString())) {
                    sp.displayClientMessage(Component.literal("Shift+Clic sobre un bloque primero para anclar tu reflejo en esta dimensión.")
                            .withStyle(ChatFormatting.RED), true);
                    return InteractionResultHolder.fail(stack);
                }
                sp.teleportTo(tag.getInt("AnchorX") + 0.5, tag.getInt("AnchorY") + 0.1, tag.getInt("AnchorZ") + 0.5);
                sl.playSound(null, sp.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.0f, 1.4f);
                sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 24, 0.4, 0.8, 0.4, 0.08);
                sp.getCooldowns().addCooldown(this, 300);
                stack.hurtAndBreak(1, sp, p -> p.broadcastBreakEvent(hand));
                return InteractionResultHolder.success(stack);
            }

            // Mirror Curse Reversal: cleanses 1 active curse and rebounds it onto nearby hostile attackers!
            var harmful = sp.getActiveEffects().stream().filter(e -> !e.getEffect().isBeneficial()).findFirst();
            if (harmful.isPresent()) {
                MobEffectInstance curse = harmful.get();
                sp.removeEffect(curse.getEffect());
                for (net.minecraft.world.entity.monster.Monster m : sl.getEntitiesOfClass(
                        net.minecraft.world.entity.monster.Monster.class, sp.getBoundingBox().inflate(14.0))) {
                    m.addEffect(new MobEffectInstance(curse.getEffect(), Math.max(160, curse.getDuration()), curse.getAmplifier()));
                }
                sp.displayClientMessage(Component.literal("🪞 ¡Devolución de Azogue! Has rebotado la maldición hacia tus agresores.")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
            }

            // Spawn Mirror Clone at current position & phase blink
            MirrorCloneEntity clone = ModEntities.MIRROR_CLONE.get().create(sl);
            if (clone != null) {
                clone.moveTo(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot(), sp.getXRot());
                clone.setCustomName(sp.getDisplayName());
                sl.addFreshEntity(clone);
            }
            Vec3 blink = sp.position().add(sp.getLookAngle().scale(5.0));
            sp.teleportTo(blink.x, blink.y + 0.2, blink.z);
            sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0));
            sp.addEffect(new MobEffectInstance(ModEffects.PHASE_WALK.get(), 120, 0));
            sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.4f);
            sp.getCooldowns().addCooldown(this, 240);
            stack.hurtAndBreak(1, sp, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.witchery_expansion.quicksilver_mirror.desc").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.witchery_expansion.quicksilver_mirror.desc2").withStyle(ChatFormatting.GRAY));
    }
}
