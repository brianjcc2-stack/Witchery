package com.brianchirinos.witcheryexpansion.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Functional Herbalist Desk matching 1.7.10's ContainerHerbalistDesk (extends ContainerWorkbench).
 */
public class HerbalistDeskBlock extends Block {
    private static final Component TITLE = Component.translatable("block.witchery_expansion.herbalist_desk");

    public HerbalistDeskBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        player.openMenu(getMenuProvider(state, level, pos));
        return InteractionResult.CONSUME;
    }

    @Override
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inv, player) ->
                new CraftingMenu(id, inv, ContainerLevelAccess.create(level, pos)) {
                    @Override
                    public boolean stillValid(Player p) {
                        return p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0
                                && level.getBlockState(pos).is(HerbalistDeskBlock.this);
                    }
                }, TITLE);
    }
}
