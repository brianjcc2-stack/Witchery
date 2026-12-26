package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Taglock Kit + Counter-Espionage Bed Purification & Decoys:
 * - Interact with any LivingEntity (including Rival Matriarchs & Bosses for PvE Voodoo!) to bind its blood/aura link.
 * - Shift + Right-click a Bed to extract the last sleeper's Taglock — UNLESS the bed was purified with Quartz/Salt (offhand),
 *   in which case the thief receives a Decoy Toad link!
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public class TaglockKitItem extends Item {
    private static final Map<Long, BedTrace> BED_TRACES = new HashMap<>();

    private record BedTrace(UUID sleeperUuid, String sleeperName, boolean purifiedDecoy) {}

    public TaglockKitItem(Properties properties) {
        super(properties);
    }

    @SubscribeEvent
    public static void onPlayerSleep(PlayerSleepInBedEvent event) {
        if (!event.getEntity().level().isClientSide && event.getPos() != null) {
            long key = event.getPos().asLong();
            BedTrace existing = BED_TRACES.get(key);
            boolean decoy = existing != null && existing.purifiedDecoy();
            BED_TRACES.put(key, new BedTrace(event.getEntity().getUUID(), event.getEntity().getGameProfile().getName(), decoy));
        }
    }

    public static void bindEntityToStack(ItemStack taglock, LivingEntity target) {
        var tag = taglock.getOrCreateTag();
        tag.putUUID("BoundUUID", target.getUUID());
        tag.putString("BoundName", target.getName().getString());
        tag.putBoolean("IsDecoy", false);
    }

    @Nullable
    public static UUID getBoundUUID(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().hasUUID("BoundUUID") && !stack.getTag().getBoolean("IsDecoy")) {
            return stack.getTag().getUUID("BoundUUID");
        }
        return null;
    }

    public static String getBoundName(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("BoundName")) {
            return stack.getTag().getString("BoundName");
        }
        return "";
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!player.level().isClientSide) {
            ItemStack single = stack.copyWithCount(1);
            bindEntityToStack(single, target);
            stack.shrink(1);
            if (stack.isEmpty()) {
                player.setItemInHand(hand, single);
            } else if (!player.getInventory().add(single)) {
                player.drop(single, false);
            }
            player.level().playSound(null, player.blockPosition(), SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.PLAYERS, 0.7f, 1.3f);
            player.displayClientMessage(Component.literal("🩸 Vínculo de Sangre extraído de: " + target.getName().getString())
                    .withStyle(ChatFormatting.RED), true);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = ctx.getPlayer();
        if (player == null || !state.is(BlockTags.BEDS)) return InteractionResult.PASS;

        if (!level.isClientSide && level instanceof ServerLevel) {
            long key = pos.asLong();
            // Counter-espionage: holding Amethyst/Quartz in offhand purifies your bed & sets a Decoy!
            if (player.isShiftKeyDown() && (player.getOffhandItem().is(Items.QUARTZ) || player.getOffhandItem().is(Items.AMETHYST_SHARD))) {
                if (!player.getAbilities().instabuild) player.getOffhandItem().shrink(1);
                BED_TRACES.put(key, new BedTrace(player.getUUID(), player.getGameProfile().getName(), true));
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.5f);
                player.displayClientMessage(Component.literal("🛡 Sábanas Purificadas con Señuelo: quien robe tu Taglock aquí obtendrá una muestra falsa.")
                        .withStyle(ChatFormatting.AQUA), true);
                return InteractionResult.CONSUME;
            }

            BedTrace trace = BED_TRACES.get(key);
            if (trace == null) {
                player.displayClientMessage(Component.literal("No hay rastros recientes en este lecho.")
                        .withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.FAIL;
            }

            ItemStack stack = ctx.getItemInHand();
            ItemStack single = stack.copyWithCount(1);
            var tag = single.getOrCreateTag();
            if (trace.purifiedDecoy()) {
                tag.putString("BoundName", trace.sleeperName() + " (?)");
                tag.putBoolean("IsDecoy", true);
            } else {
                tag.putUUID("BoundUUID", trace.sleeperUuid());
                tag.putString("BoundName", trace.sleeperName());
                tag.putBoolean("IsDecoy", false);
            }
            stack.shrink(1);
            if (!player.getInventory().add(single)) player.drop(single, false);
            player.displayClientMessage(Component.literal("🩸 Muestra recolectada del lecho: " + trace.sleeperName())
                    .withStyle(ChatFormatting.DARK_RED), true);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    public static Entity findBoundEntity(ServerLevel level, ItemStack stack) {
        UUID id = getBoundUUID(stack);
        if (id == null) return null;
        for (ServerLevel sl : level.getServer().getAllLevels()) {
            Entity e = sl.getEntity(id);
            if (e != null) return e;
        }
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String bound = getBoundName(stack);
        if (!bound.isEmpty()) {
            tooltip.add(Component.literal("Vinculado a: " + bound).withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.literal("Vacío (Clic der. en criatura/jefe o lecho)").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.witchery_expansion.taglock_kit.desc").withStyle(ChatFormatting.DARK_GRAY));
    }
}
