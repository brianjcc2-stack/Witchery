package com.brianchirinos.witcheryexpansion.block;

import art.arcane.witchery.ritual.RitualCircle;
import com.brianchirinos.witcheryexpansion.client.GrimoireOpener;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.item.PocketTalismanItem;
import com.brianchirinos.witcheryexpansion.ritual.RiteRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologySpell;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Grimoire Lectern furniture block — opens the Coven Grimoire directly in your sanctuary.
 */
public class GrimoireLecternBlock extends HorizontalDirectionalBlock {
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 15.0, 15.0);

    public GrimoireLecternBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && hand == InteractionHand.MAIN_HAND) {
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                // 1. Inscribe/cycle Grade-III utility cantrip onto Pocket Talisman
                if (held.getItem() instanceof PocketTalismanItem) {
                    String current = held.hasTag() ? held.getTag().getString(PocketTalismanItem.TAG_SPELL_ID) : null;
                    String next = PocketTalismanItem.nextMasteredUtilitySpell(sp, current);
                    if (next == null) {
                        sp.sendSystemMessage(Component.translatable("message.witchery_expansion.talisman.none_mastered")
                                .withStyle(ChatFormatting.YELLOW));
                    } else if (PocketTalismanItem.inscribeSpell(held, sp, next)) {
                        SymbologySpell spell = SymbologyRegistry.byId(next);
                        String sName = spell != null ? spell.displayName() : next;
                        sl.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.9f, 1.25f);
                        sp.sendSystemMessage(Component.translatable("message.witchery_expansion.talisman.inscribed", sName)
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    }
                    return InteractionResult.SUCCESS;
                }
                // 2. Empty hand or Witchery chalk -> project ghost chalk circle guide around lectern
                if (held.isEmpty() || WitcheryCompat.isWitchChalkItem(held)) {
                    int cycle = Math.floorMod(sp.getPersistentData().getInt("WITCCirclePreview") , 3);
                    sp.getPersistentData().putInt("WITCCirclePreview", cycle + 1);
                    RitualCircle circle = switch (cycle) {
                        case 1 -> RitualCircle.MEDIUM_RITE;
                        case 2 -> RitualCircle.LARGE_RITE;
                        default -> RitualCircle.SMALL_RITE;
                    };
                    String label = switch (cycle) {
                        case 1 -> "11×11 (Mediano)";
                        case 2 -> "15×15 (Grande)";
                        default -> "7×7 (Pequeño)";
                    };
                    int missing = RiteRegistry.projectCircleGuide(sl, pos, circle, "witchery:circleglyphritual");
                    sp.displayClientMessage(Component.translatable("message.witchery_expansion.circle_guide", label, missing)
                            .withStyle(ChatFormatting.AQUA), true);
                    sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.75f, 1.1f);
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> GrimoireOpener::open);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
