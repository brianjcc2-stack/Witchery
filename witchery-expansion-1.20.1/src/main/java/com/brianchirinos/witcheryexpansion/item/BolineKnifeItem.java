package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.alchemy.GuidedHerbologyAndAlchemyEvents;
import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.block.MysticRoseBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Traditional Wiccan white-handled Boline sickle:
 * - Harvests herbs/roses cleanly; doubles yield when harvested under matching celestial phase (Moon/Sun).
 * - Triggers Guided Herbal Mutation when used on a Herbalist Desk.
 * - Harvests cobwebs, vines, and moss intact.
 */
public class BolineKnifeItem extends Item {
    public BolineKnifeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;

        if (state.is(ModBlocks.HERBALIST_DESK.get())) {
            if (!level.isClientSide && level instanceof ServerLevel sl) {
                boolean ok = GuidedHerbologyAndAlchemyEvents.performGuidedDeskMutation(sl, pos, player);
                if (ok) {
                    ctx.getItemInHand().hurtAndBreak(1, player, p -> p.broadcastBreakEvent(ctx.getHand()));
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // Lunar / Solar ritual harvesting on flowers & mystic roses
        if (state.getBlock() instanceof MysticRoseBlock || state.is(BlockTags.FLOWERS)) {
            if (!level.isClientSide && level instanceof ServerLevel sl) {
                boolean isNight = !sl.isDay();
                boolean isSunFlower = state.is(ModBlocks.SUN_ROSE.get()) || state.is(Blocks.SUNFLOWER);
                boolean optimalPhase = (isSunFlower && !isNight) || (!isSunFlower && isNight);

                Item dropItem = state.getBlock().asItem();
                if (dropItem != Items.AIR) {
                    int count = optimalPhase ? 2 : 1;
                    ItemStack drop = new ItemStack(dropItem, count);
                    if (optimalPhase) {
                        drop.getOrCreateTag().putBoolean("CelestialBlessed", true);
                    }
                    sl.removeBlock(pos, false);
                    sl.addFreshEntity(new ItemEntity(sl, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, drop));
                    sl.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.8f, 1.3f);
                    if (optimalPhase) {
                        player.displayClientMessage(Component.literal("☾ Cosecha Astral Perfecta (+1 brote consagrado)")
                                .withStyle(ChatFormatting.AQUA), true);
                    }
                    if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                        com.brianchirinos.witcheryexpansion.capability.MagicDataProvider.get(sp).ifPresent(d -> {
                            float hxp = optimalPhase ? 12f : 5f;
                            if (d.hasSkill("herbology_initiate")) hxp *= 1.5f;
                            d.addXp(hxp, com.brianchirinos.witcheryexpansion.progression.MagicBranch.HERBOLOGY);
                            com.brianchirinos.witcheryexpansion.network.ModNetwork.syncToClient(sp);
                        });
                    }
                    ctx.getItemInHand().hurtAndBreak(1, player, p -> p.broadcastBreakEvent(ctx.getHand()));
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
        if (!level.isClientSide) {
            if (state.is(Blocks.COBWEB)) {
                level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(Items.COBWEB)));
            } else if (state.is(Blocks.VINE)) {
                level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(Items.VINE)));
            }
            stack.hurtAndBreak(1, entity, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        }
        return true;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (state.is(Blocks.COBWEB) || state.is(Blocks.VINE) || state.is(BlockTags.LEAVES)) {
            return 15.0F;
        }
        return super.getDestroySpeed(stack, state);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.witchery_expansion.boline.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.witchery_expansion.boline.desc2").withStyle(ChatFormatting.DARK_GREEN));
    }
}
