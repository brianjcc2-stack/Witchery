package com.brianchirinos.witcheryexpansion.block;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.coven.SupremeWitchSavedData;
import com.brianchirinos.witcheryexpansion.coven.WitchAdvisor;
import com.brianchirinos.witcheryexpansion.mirror.MirrorMansionManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Magic Wall Mirror (Espejo Mágico del Muro — Snow White / Bloody Mary / Undetectable Extension Charm):
 * - Right-click: steps through the looking-glass into your monumental Pocket Mansion (31x16x31 -> 47x24x47)!
 * - Shift + Right-click (empty hand): asks "Mirror, mirror on the wall..." revealing Supreme Witch & WitchAdvisor oracle!
 * - Inside the Mirror Mansion: use Ender Eye to expand to 47x24x47 Grand Manor, or Glowstone/Amethyst to enchant Starry Vault Ceiling!
 */
public class MagicMirrorBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public MagicMirrorBlock(Properties properties) {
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
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;

        ItemStack held = sp.getItemInHand(hand);

        // Inside Mirror Mansion upgrades!
        if (sl.dimension().equals(MirrorMansionManager.MIRROR_DIM)) {
            if (held.is(Items.ENDER_EYE)) {
                return MagicDataProvider.get(sp).map(data -> {
                    if (data.getMirrorExpansionTier() == 0) {
                        if (!sp.getAbilities().instabuild) held.shrink(1);
                        data.setMirrorExpansionTier(1);
                        MirrorMansionManager.buildMansionShell(sl, MirrorMansionManager.getMansionCenter(data.getMirrorMansionIndex()),
                                1, data.hasMirrorStarryCeiling());
                        sp.sendSystemMessage(Component.literal("✦ ¡Encantamiento de Extensión Indetectable consumado! Tu Mansión del Espejo se ha expandido a 47×24×47 bloques.")
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                        return InteractionResult.CONSUME;
                    }
                    return InteractionResult.PASS;
                }).orElse(InteractionResult.PASS);
            }
            if (held.is(Items.AMETHYST_SHARD) || held.is(Items.GLOWSTONE_DUST)) {
                return MagicDataProvider.get(sp).map(data -> {
                    if (!sp.getAbilities().instabuild) held.shrink(1);
                    boolean nextStarry = !data.hasMirrorStarryCeiling();
                    data.setMirrorStarryCeiling(nextStarry);
                    MirrorMansionManager.buildMansionShell(sl, MirrorMansionManager.getMansionCenter(data.getMirrorMansionIndex()),
                            data.getMirrorExpansionTier(), nextStarry);
                    sp.displayClientMessage(Component.literal(nextStarry
                                    ? "🌌 Bóveda Estrellada de Hogwarts encantada sobre el techo del salón."
                                    : "🏛 Bóveda de piedra gótica restaurada en el techo.")
                            .withStyle(ChatFormatting.AQUA), true);
                    return InteractionResult.CONSUME;
                }).orElse(InteractionResult.PASS);
            }
        }

        // "Mirror, mirror on the wall..." Specialist & Mastery Oracle consultation
        if (sp.isShiftKeyDown()) {
            int score = SupremeWitchSavedData.calculateMasteryScore(sp);
            String spec = MagicDataProvider.get(sp).map(d -> d.getPrimarySpecialty() != null
                    ? Component.translatable(d.getPrimarySpecialty().getTranslationKey()).getString()
                    + " (Rango " + d.getBranchRank(d.getPrimarySpecialty()) + "/10)"
                    : "Bruja Polímata sin Especialidad Principal").orElse("Iniciada");
            sp.sendSystemMessage(Component.literal("🪞 «Espejito, espejito mágico... Tu Especialidad es "
                            + spec + " con " + score + " pts de Maestría Arcana.»")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC));
            WitchAdvisor.whisperProgression(sp);
            return InteractionResult.CONSUME;
        }

        MirrorMansionManager.enterOrExitMirror(sp, pos);
        return InteractionResult.CONSUME;
    }
}
