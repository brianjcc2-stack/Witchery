package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.entity.FlyingMortarEntity;
import com.brianchirinos.witcheryexpansion.entity.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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
 * Witch's Enchanted Broomstick crafted by Sacred Wood (Rowan, Alder, Hawthorn):
 * - Shift + Right-click: cycles Broom Wood specialization (Rowan Ward Shield / Alder Windbolt / Hawthorn Poison Wake).
 * - Right-click in air: high-speed aerial broom dash & hover glide without fall damage; or place on ground to mount!
 */
public class EnchantedBroomItem extends Item {
    public enum BroomWood {
        ROWAN("rowan", "Escoba de Serbal (Escudo Aéreo)", 1.45, ChatFormatting.AQUA),
        ALDER("alder", "Saeta de Aliso (Velocidad Máxima)", 2.15, ChatFormatting.GREEN),
        HAWTHORN("hawthorn", "Escoba de Espino (Estela Maldita)", 1.70, ChatFormatting.LIGHT_PURPLE);

        public final String id;
        public final String title;
        public final double thrust;
        public final ChatFormatting color;

        BroomWood(String id, String title, double thrust, ChatFormatting color) {
            this.id = id;
            this.title = title;
            this.thrust = thrust;
            this.color = color;
        }
    }

    public EnchantedBroomItem(Properties properties) {
        super(properties);
    }

    public static BroomWood getBroomWood(ItemStack stack) {
        int idx = stack.hasTag() ? stack.getTag().getInt("BroomWoodIdx") : 1;
        BroomWood[] vals = BroomWood.values();
        return vals[Math.floorMod(idx, vals.length)];
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        Level level = ctx.getLevel();
        if (player != null && !player.isShiftKeyDown() && !level.isClientSide) {
            BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
            FlyingMortarEntity mount = ModEntities.FLYING_MORTAR.get().create(level);
            if (mount != null) {
                mount.moveTo(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, player.getYRot(), 0f);
                mount.setCustomName(Component.literal(getBroomWood(ctx.getItemInHand()).title));
                level.addFreshEntity(mount);
                player.startRiding(mount);
                if (!player.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                int next = (getBroomWood(stack).ordinal() + 1) % BroomWood.values().length;
                stack.getOrCreateTag().putInt("BroomWoodIdx", next);
                BroomWood w = BroomWood.values()[next];
                player.displayClientMessage(Component.literal("🧹 Madera de Escoba: " + w.title).withStyle(w.color), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        // Agile Broom Aerial Soar!
        BroomWood wood = getBroomWood(stack);
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.x * wood.thrust, Math.max(0.45, look.y * wood.thrust), look.z * wood.thrust);
        player.hurtMarked = true;
        player.resetFallDistance();

        if (!level.isClientSide) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, true, false));
            if (wood == BroomWood.ROWAN) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 1, true, false));
            }
            level.playSound(null, player.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.6f, 1.35f);
            player.getCooldowns().addCooldown(this, wood == BroomWood.ALDER ? 14 : 20);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        BroomWood w = getBroomWood(stack);
        tooltip.add(Component.literal(w.title).withStyle(w.color));
        tooltip.add(Component.translatable("item.witchery_expansion.enchanted_broom.desc").withStyle(ChatFormatting.GRAY));
    }
}
