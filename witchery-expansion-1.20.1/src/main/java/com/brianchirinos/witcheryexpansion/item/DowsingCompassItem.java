package com.brianchirinos.witcheryexpansion.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

/**
 * Dowsing Compass (Brújula de Zahorí) — inspired by Mana and Artifice's Ritual of Locating.
 * Forged physically inside a native Witchery chalk circle using a vanilla Compass + symbolic catalyst.
 * Emits a soft directional particle trail toward the attuned biome or structure (3 charges).
 */
public class DowsingCompassItem extends Item {
    public static final String TAG_TARGET_NAME = "TargetName";
    public static final String TAG_TARGET_X = "TargetX";
    public static final String TAG_TARGET_Z = "TargetZ";
    public static final String TAG_TARGET_DIM = "TargetDim";
    public static final String TAG_CHARGES = "DowsingCharges";

    private static final DustParticleOptions TRAIL_PARTICLE =
            new DustParticleOptions(new Vector3f(0.28f, 0.85f, 0.65f), 1.15f);

    public DowsingCompassItem(Properties properties) {
        super(properties);
    }

    public static ItemStack createAttuned(String targetName, String dimId, BlockPos targetPos, int charges) {
        ItemStack stack = new ItemStack(ModItems.DOWSING_COMPASS.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(TAG_TARGET_NAME, targetName);
        tag.putString(TAG_TARGET_DIM, dimId);
        tag.putInt(TAG_TARGET_X, targetPos.getX());
        tag.putInt(TAG_TARGET_Z, targetPos.getZ());
        tag.putInt(TAG_CHARGES, Math.max(1, charges));
        stack.setHoverName(Component.translatable("item.witchery_expansion.dowsing_compass.attuned", targetName)
                .withStyle(ChatFormatting.AQUA));
        return stack;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getInt(TAG_CHARGES) > 0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return activateStack(sp, stack) ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    public static boolean activateStack(ServerPlayer sp, ItemStack stack) {
        Level level = sp.level();
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_TARGET_X)) {
            sp.displayClientMessage(Component.translatable("message.witchery_expansion.dowsing.unattuned")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }

        String targetDim = tag.getString(TAG_TARGET_DIM);
        String currentDim = level.dimension().location().toString();
        if (!currentDim.equals(targetDim)) {
            sp.displayClientMessage(Component.translatable("message.witchery_expansion.dowsing.wrong_dim", targetDim)
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }

        int tx = tag.getInt(TAG_TARGET_X);
        int tz = tag.getInt(TAG_TARGET_Z);
        String name = tag.getString(TAG_TARGET_NAME);
        double dx = (tx + 0.5) - sp.getX();
        double dz = (tz + 0.5) - sp.getZ();
        double dist = Math.hypot(dx, dz);

        ServerLevel sl = sp.serverLevel();
        if (dist <= 24.0) {
            sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.35f);
            sl.sendParticles(TRAIL_PARTICLE, sp.getX(), sp.getY() + 1.2, sp.getZ(), 24, 0.8, 0.5, 0.8, 0.05);
            sp.sendSystemMessage(Component.translatable("message.witchery_expansion.dowsing.arrived", name)
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            stack.shrink(1);
            return true;
        }

        Vec3 dir = new Vec3(dx, 0.0, dz).normalize();
        Vec3 start = sp.getEyePosition().add(0.0, -0.3, 0.0);
        for (int i = 1; i <= 14; i++) {
            double step = i * 0.65;
            double lift = Math.sin(i * 0.35) * 0.15;
            sl.sendParticles(TRAIL_PARTICLE,
                    start.x + dir.x * step, start.y + lift, start.z + dir.z * step,
                    2, 0.04, 0.04, 0.04, 0.0);
        }

        String bearing = cardinalBearing(dx, dz);
        int charges = tag.getInt(TAG_CHARGES) - 1;
        tag.putInt(TAG_CHARGES, charges);
        sl.playSound(null, sp.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.65f, 1.2f);
        sp.getCooldowns().addCooldown(stack.getItem(), 60);

        sp.displayClientMessage(Component.translatable("message.witchery_expansion.dowsing.bearing",
                        name, bearing, Math.round(dist), Math.max(0, charges))
                .withStyle(ChatFormatting.AQUA), true);

        if (charges <= 0) {
            sp.sendSystemMessage(Component.translatable("message.witchery_expansion.dowsing.spent")
                    .withStyle(ChatFormatting.GRAY));
            stack.shrink(1);
        }
        return true;
    }

    private static String cardinalBearing(double dx, double dz) {
        double angle = Math.toDegrees(Math.atan2(dz, dx));
        // Minecraft: +X = East, +Z = South, -Z = North, -X = West
        if (angle < 0) angle += 360.0;
        if (angle < 22.5 || angle >= 337.5) return "E";
        if (angle < 67.5) return "SE";
        if (angle < 112.5) return "S";
        if (angle < 157.5) return "SO";
        if (angle < 202.5) return "O";
        if (angle < 247.5) return "NO";
        if (angle < 292.5) return "N";
        return "NE";
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG_TARGET_X)) {
            tooltip.add(Component.translatable("tooltip.witchery_expansion.dowsing.target",
                    tag.getString(TAG_TARGET_NAME)).withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("tooltip.witchery_expansion.dowsing.charges",
                    tag.getInt(TAG_CHARGES)).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.witchery_expansion.dowsing.empty")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
