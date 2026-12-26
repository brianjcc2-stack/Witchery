package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The Mystic Branch (Rama Mística — Symbology centerpiece):
 * - Hold Right-click and move mouse (↑ ↓ ← →) to trace runic symbols in the air; release to cast!
 * - Custom Wandlore: click a Grimoire Lectern or lit Ritual Candle with an offhand wood/core reagent
 *   to consecrate Rowan / Alder / Hawthorn wood and Owl Feather / Demon Heartstring / Banshee Hair / Ent Splinter core.
 */
public class MysticBranchItem extends Item {

    public enum WandWood {
        ROWAN("rowan", "Serbal Protector", "+25% Duelo y Escudos", ChatFormatting.AQUA),
        ALDER("alder", "Aliso del Viento", "-25% Enfriamiento", ChatFormatting.GREEN),
        HAWTHORN("hawthorn", "Espino Maldito", "+25% Artes Prohibidas", ChatFormatting.LIGHT_PURPLE);

        public final String id;
        public final String label;
        public final String bonus;
        public final ChatFormatting color;

        WandWood(String id, String label, String bonus, ChatFormatting color) {
            this.id = id;
            this.label = label;
            this.bonus = bonus;
            this.color = color;
        }

        public static WandWood byId(String id) {
            for (WandWood w : values()) {
                if (w.id.equals(id)) return w;
            }
            return ROWAN;
        }
    }

    public enum WandCore {
        OWL_FEATHER("owl_feather", "Pluma de Búho Lunar", "-20% Coste Espiritual", ChatFormatting.YELLOW),
        DEMON_HEARTSTRING("demon_heart", "Fibra de Corazón Demoníaco", "+20% Potencia y Choque", ChatFormatting.RED),
        BANSHEE_HAIR("banshee_hair", "Cabello de Banshee", "+4s Duración de Control", ChatFormatting.DARK_AQUA),
        ENT_SPLINTER("ent_splinter", "Astilla Viva de Ent", "Sana +1♥ en Transfiguración", ChatFormatting.DARK_GREEN);

        public final String id;
        public final String label;
        public final String bonus;
        public final ChatFormatting color;

        WandCore(String id, String label, String bonus, ChatFormatting color) {
            this.id = id;
            this.label = label;
            this.bonus = bonus;
            this.color = color;
        }

        public static WandCore byId(String id) {
            for (WandCore c : values()) {
                if (c.id.equals(id)) return c;
            }
            return OWL_FEATHER;
        }
    }

    public MysticBranchItem(Properties properties) {
        super(properties);
    }

    public static WandWood getWood(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("WandWood")) {
            return WandWood.byId(stack.getTag().getString("WandWood"));
        }
        return WandWood.ROWAN;
    }

    public static WandCore getCore(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("WandCore")) {
            return WandCore.byId(stack.getTag().getString("WandCore"));
        }
        return WandCore.OWL_FEATHER;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = ctx.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;

        // Wandlore consecration on Grimoire Lectern, Ritual Candle, or native Witchery Candelabra/Chalk!
        if (state.is(ModBlocks.GRIMOIRE_LECTERN.get())
                || com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.isWitchChalkOrCandle(state)) {
            ItemStack wand = ctx.getItemInHand();
            ItemStack off = player.getOffhandItem();
            if (off.isEmpty()) return InteractionResult.PASS;
            String wp = com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.getItemPath(off);

            boolean changed = false;
            if (off.is(Items.OAK_SAPLING) || off.is(ModBlocks.MOON_ROSE.get().asItem()) || wp.equals("rowan_sapling")) {
                wand.getOrCreateTag().putString("WandWood", WandWood.ROWAN.id);
                changed = true;
            } else if (off.is(Items.BIRCH_SAPLING) || off.is(ModItems.SPANISH_MOSS.get()) || wp.equals("alder_sapling") || wp.equals("spanish_moss")) {
                wand.getOrCreateTag().putString("WandWood", WandWood.ALDER.id);
                changed = true;
            } else if (off.is(Items.DARK_OAK_SAPLING) || off.is(ModBlocks.GRAVE_ROSE.get().asItem()) || wp.equals("hawthorn_sapling")) {
                wand.getOrCreateTag().putString("WandWood", WandWood.HAWTHORN.id);
                changed = true;
            } else if (off.is(Items.FEATHER)) {
                wand.getOrCreateTag().putString("WandCore", WandCore.OWL_FEATHER.id);
                changed = true;
            } else if (off.is(Items.BLAZE_ROD) || off.is(Items.MAGMA_CREAM)) {
                wand.getOrCreateTag().putString("WandCore", WandCore.DEMON_HEARTSTRING.id);
                changed = true;
            } else if (off.is(ModBlocks.BANSHEE_ROSE.get().asItem()) || off.is(Items.PHANTOM_MEMBRANE)) {
                wand.getOrCreateTag().putString("WandCore", WandCore.BANSHEE_HAIR.id);
                changed = true;
            } else if (off.is(Items.MOSS_BLOCK) || off.is(ModItems.EMBER_MOSS.get())) {
                wand.getOrCreateTag().putString("WandCore", WandCore.ENT_SPLINTER.id);
                changed = true;
            }

            if (changed) {
                if (!level.isClientSide) {
                    if (!player.getAbilities().instabuild) off.shrink(1);
                    level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.2f);
                    player.displayClientMessage(Component.literal("✦ Rama Mística consagrada: "
                                    + getWood(wand).label + " | Núcleo: " + getCore(wand).label)
                            .withStyle(ChatFormatting.GOLD), true);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        // Client stroke tracker detects release and sends CastSymbolSpellPacket to server
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        WandWood wood = getWood(stack);
        WandCore core = getCore(stack);
        tooltip.add(Component.literal("Madera: " + wood.label + " (" + wood.bonus + ")").withStyle(wood.color));
        tooltip.add(Component.literal("Núcleo: " + core.label + " (" + core.bonus + ")").withStyle(core.color));
        tooltip.add(Component.translatable("item.witchery_expansion.mystic_branch.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.witchery_expansion.mystic_branch.desc2").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
