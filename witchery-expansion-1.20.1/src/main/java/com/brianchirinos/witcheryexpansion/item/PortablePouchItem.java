package com.brianchirinos.witcheryexpansion.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Shared NBT-backed portable container item for Apothecary Pouch (27 slots) and Bottomless Satchel (54 slots + AutoCollect).
 */
public class PortablePouchItem extends Item {
    private final boolean sixRows;
    private final boolean supportsAutoCollect;

    public PortablePouchItem(boolean sixRows, boolean supportsAutoCollect, Properties properties) {
        super(properties);
        this.sixRows = sixRows;
        this.supportsAutoCollect = supportsAutoCollect;
    }

    public boolean isAutoCollectActive(ItemStack stack) {
        return supportsAutoCollect && stack.hasTag() && stack.getTag().getBoolean("AutoCollect");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (supportsAutoCollect && sp.isShiftKeyDown()) {
                boolean next = !stack.getOrCreateTag().getBoolean("AutoCollect");
                stack.getOrCreateTag().putBoolean("AutoCollect", next);
                sp.displayClientMessage(Component.literal(next
                                ? "✔ Auto-recolección del Zurrón ACTIVADA."
                                : "✘ Auto-recolección del Zurrón DESACTIVADA.")
                        .withStyle(next ? ChatFormatting.GREEN : ChatFormatting.RED), true);
                level.playSound(null, sp.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, next ? 1.4f : 0.7f);
                return InteractionResultHolder.success(stack);
            }

            int slots = sixRows ? 54 : 27;
            SimpleContainer container = loadContainer(stack, slots);
            container.addListener(c -> saveContainer(stack, (SimpleContainer) c));

            sp.openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> new ChestMenu(sixRows ? MenuType.GENERIC_9x6 : MenuType.GENERIC_9x3,
                            id, inv, container, sixRows ? 6 : 3),
                    stack.getHoverName()
            ));
            level.playSound(null, sp.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.8f, 1.1f);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    public static SimpleContainer loadContainer(ItemStack stack, int size) {
        SimpleContainer container = new SimpleContainer(size);
        if (stack.hasTag() && stack.getTag().contains("Items", Tag.TAG_LIST)) {
            ListTag list = stack.getTag().getList("Items", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag itemTag = list.getCompound(i);
                int slot = itemTag.getInt("Slot");
                if (slot >= 0 && slot < size) {
                    container.setItem(slot, ItemStack.of(itemTag));
                }
            }
        }
        return container;
    }

    public static void saveContainer(ItemStack stack, SimpleContainer container) {
        ListTag list = new ListTag();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack s = container.getItem(i);
            // Prevent nesting bags inside themselves
            if (!s.isEmpty() && !(s.getItem() instanceof PortablePouchItem)) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putInt("Slot", i);
                s.save(itemTag);
                list.add(itemTag);
            }
        }
        stack.getOrCreateTag().put("Items", list);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(sixRows
                        ? "item.witchery_expansion.bottomless_satchel.desc"
                        : "item.witchery_expansion.apothecary_pouch.desc")
                .withStyle(ChatFormatting.GRAY));
        if (supportsAutoCollect) {
            boolean active = isAutoCollectActive(stack);
            tooltip.add(Component.literal(active ? "Auto-recolección: ACTIVA (Shift+Clic)" : "Auto-recolección: INACTIVA (Shift+Clic)")
                    .withStyle(active ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
    }
}
