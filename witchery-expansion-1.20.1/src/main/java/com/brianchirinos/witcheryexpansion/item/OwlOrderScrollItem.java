package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Owl Post Order Scroll (Correo de Lechuzas):
 * Shift + Right-click selects which Apothecary/Knockturn bundle to order (or herb export to sell),
 * then click on an Owlery Perch to dispatch the owl!
 */
public class OwlOrderScrollItem extends Item {
    public enum OrderCatalog {
        BIOME_FLORA("biome_flora", "Lote Botánico de Biomas Lejanos", 10, false),
        MACBETH_REAGENTS("macbeth_reagents", "Saca de Ingredientes de Caldero (Macbeth)", 12, false),
        APOTHECARY_GLASS("apothecary_glass", "Cajón de Frascos, Velas y Polvos Flu", 8, false),
        IMP_NETHER_PACT("imp_nether_pact", "Valija Infernal del Diablillo (Nether)", 16, false),
        EXPORT_SURPLUS("export_surplus", "Exportar 8 Flores/Hierbas por 10 Óbolos", 0, true);

        public final String id;
        public final String displayName;
        public final int obolCost;
        public final boolean isExport;

        OrderCatalog(String id, String displayName, int obolCost, boolean isExport) {
            this.id = id;
            this.displayName = displayName;
            this.obolCost = obolCost;
            this.isExport = isExport;
        }

        public List<ItemStack> createDeliveryParcel() {
            List<ItemStack> items = new ArrayList<>();
            switch (this) {
                case BIOME_FLORA -> {
                    items.add(WitcheryCompat.createResolvedStack(4, Items.VINE, "witchery:spanish_moss"));
                    items.add(WitcheryCompat.createResolvedStack(4, Items.VINE, "witchery:ember_moss"));
                    items.add(WitcheryCompat.createResolvedStack(4, Items.BLUE_ORCHID, "witchery:belladonna_seeds", "witchery:belladonna_flower"));
                    items.add(WitcheryCompat.createResolvedStack(3, Items.LILY_PAD, "witchery:water_artichoke_seeds", "witchery:artichoke"));
                }
                case MACBETH_REAGENTS -> {
                    items.add(WitcheryCompat.createResolvedStack(4, Items.RABBIT_FOOT, "witchery:toe_of_frog"));
                    items.add(WitcheryCompat.createResolvedStack(4, Items.PHANTOM_MEMBRANE, "witchery:wool_of_bat"));
                    items.add(WitcheryCompat.createResolvedStack(4, Items.BONE, "witchery:tongue_of_dog"));
                    items.add(WitcheryCompat.createResolvedStack(2, Items.GUNPOWDER, "witchery:creeper_heart"));
                }
                case APOTHECARY_GLASS -> {
                    items.add(new ItemStack(Items.GLASS_BOTTLE, 16));
                    items.add(new ItemStack(ModBlocksItemsBridge.ritualCandleItem(), 4));
                    items.add(new ItemStack(ModItems.FLOO_POWDER.get(), 8));
                    items.add(new ItemStack(Items.CLAY_BALL, 12));
                }
                case IMP_NETHER_PACT -> {
                    items.add(new ItemStack(Items.BLAZE_ROD, 3));
                    items.add(new ItemStack(Items.GHAST_TEAR, 2));
                    items.add(new ItemStack(Items.NETHER_WART, 8));
                    items.add(new ItemStack(Items.MAGMA_CREAM, 4));
                }
                case EXPORT_SURPLUS -> {
                    items.add(new ItemStack(ModItems.SILVER_WITCH_COIN.get(), 1));
                    items.add(new ItemStack(ModItems.LUNAR_OBOL.get(), 2));
                }
            }
            return items;
        }
    }

    private static final class ModBlocksItemsBridge {
        static Item ritualCandleItem() {
            return com.brianchirinos.witcheryexpansion.block.ModBlocks.RITUAL_CANDLE.get().asItem();
        }
    }

    public OwlOrderScrollItem(Properties properties) {
        super(properties);
    }

    public static OrderCatalog getSelectedOrder(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("OrderIdx")) {
            int idx = stack.getTag().getInt("OrderIdx");
            OrderCatalog[] vals = OrderCatalog.values();
            return vals[Math.floorMod(idx, vals.length)];
        }
        return OrderCatalog.BIOME_FLORA;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player.isShiftKeyDown()) {
            OrderCatalog cur = getSelectedOrder(stack);
            OrderCatalog[] vals = OrderCatalog.values();
            OrderCatalog next = vals[(cur.ordinal() + 1) % vals.length];
            stack.getOrCreateTag().putInt("OrderIdx", next.ordinal());
            String priceText = next.isExport ? "Exportación (+10 Óbolos)" : (next.obolCost + " Óbolos");
            player.displayClientMessage(Component.literal("🦉 Pedido de Lechuza: " + next.displayName + " [" + priceText + "]")
                    .withStyle(ChatFormatting.GOLD), true);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        OrderCatalog sel = getSelectedOrder(stack);
        tooltip.add(Component.literal("Encargo: " + sel.displayName).withStyle(ChatFormatting.GOLD));
        if (sel.isExport) {
            tooltip.add(Component.literal("Pago recibido: 10 Óbolos").withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.add(Component.literal("Coste: " + sel.obolCost + " Óbolos").withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("item.witchery_expansion.owl_order_scroll.desc").withStyle(ChatFormatting.GRAY));
    }
}
