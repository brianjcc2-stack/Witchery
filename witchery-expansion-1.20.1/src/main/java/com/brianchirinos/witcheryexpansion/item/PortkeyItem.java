package com.brianchirinos.witcheryexpansion.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Enchanted Portkey (Traslador de Grupo — Harry Potter):
 * - Shift + Right-click: anchors current coordinates & dimension.
 * - Right-click: teleports the holder AND all nearby allies/coven witches/familiars within 4.5 blocks simultaneously!
 */
public class PortkeyItem extends Item {
    public PortkeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            var tag = stack.getOrCreateTag();
            if (sp.isShiftKeyDown() || !tag.contains("TargetDim")) {
                tag.putString("TargetDim", sp.level().dimension().location().toString());
                tag.putDouble("TX", sp.getX());
                tag.putDouble("TY", sp.getY());
                tag.putDouble("TZ", sp.getZ());
                level.playSound(null, sp.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1.0f, 1.2f);
                sp.displayClientMessage(Component.literal("🥾 Traslador anclado en [" + sp.blockPosition().toShortString() + "].")
                        .withStyle(ChatFormatting.AQUA), true);
                return InteractionResultHolder.success(stack);
            }

            ResourceLocation dimRl = ResourceLocation.tryParse(tag.getString("TargetDim"));
            ServerLevel destLevel = dimRl != null ? sp.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimRl)) : null;
            if (destLevel == null) return InteractionResultHolder.fail(stack);

            double tx = tag.getDouble("TX");
            double ty = tag.getDouble("TY");
            double tz = tag.getDouble("TZ");

            List<ServerPlayer> passengers = sp.serverLevel().getEntitiesOfClass(ServerPlayer.class, new AABB(sp.blockPosition()).inflate(4.5));
            sp.serverLevel().sendParticles(ParticleTypes.PORTAL, sp.getX(), sp.getY() + 1.0, sp.getZ(), 50, 1.2, 1.0, 1.2, 0.3);
            for (ServerPlayer p : passengers) {
                p.teleportTo(destLevel, tx, ty, tz, p.getYRot(), p.getXRot());
                p.displayClientMessage(Component.literal("🌀 ¡El Traslador tira de tu ombligo y os transporta en grupo!")
                        .withStyle(ChatFormatting.GOLD), true);
            }
            destLevel.playSound(null, BlockPos.containing(tx, ty, tz), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.1f, 1.1f);
            sp.getCooldowns().addCooldown(this, 200);
            stack.hurtAndBreak(1, sp, p -> p.broadcastBreakEvent(hand));
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (stack.hasTag() && stack.getTag().contains("TargetDim")) {
            var t = stack.getTag();
            tooltip.add(Component.literal(String.format("Destino: %.0f, %.0f, %.0f (%s)",
                    t.getDouble("TX"), t.getDouble("TY"), t.getDouble("TZ"), t.getString("TargetDim")))
                    .withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("item.witchery_expansion.portkey.desc").withStyle(ChatFormatting.GRAY));
    }
}
