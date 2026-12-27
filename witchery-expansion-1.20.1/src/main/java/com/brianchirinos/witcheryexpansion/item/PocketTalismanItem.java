package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologySpell;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * Pocket Talisman (Talismán de Bolsillo) — inspired by Mana and Artifice's Rote Mastery.
 * Inscribe ONE Grade-III mastered NON-COMBAT utility cantrip at a Grimoire Lectern.
 * Holds 12 charges, transferable to coven friends, hard-blocked from combat / dark arts.
 */
public class PocketTalismanItem extends Item {
    public static final String TAG_SPELL_ID = "BoundUtilitySpell";
    public static final String TAG_CHARGES = "TalismanCharges";
    public static final String TAG_SCRIBE = "TalismanScribe";
    public static final int MAX_CHARGES = 12;

    public static final Set<String> ALLOWED_UTILITY_SPELLS = Set.of(
            "lumos", "nox", "alohomora", "colloportus", "reparo", "herbivicus",
            "gentle_harvest", "felled_oak", "spectral_table", "guiding_firefly",
            "revelio", "episkey", "impervius", "fumos", "accio"
    );

    public PocketTalismanItem(Properties properties) {
        super(properties);
    }

    public static boolean isAllowedSpell(String spellId) {
        return spellId != null && ALLOWED_UTILITY_SPELLS.contains(spellId);
    }

    public static boolean inscribeSpell(ItemStack stack, ServerPlayer scribe, String spellId) {
        if (!isAllowedSpell(spellId)) return false;
        SymbologySpell spell = SymbologyRegistry.byId(spellId);
        if (spell == null) return false;
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(TAG_SPELL_ID, spellId);
        tag.putInt(TAG_CHARGES, MAX_CHARGES);
        tag.putString(TAG_SCRIBE, scribe.getScoreboardName());
        stack.setHoverName(Component.translatable("item.witchery_expansion.pocket_talisman.bound", spell.displayName())
                .withStyle(ChatFormatting.GOLD));
        return true;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(TAG_SPELL_ID) && stack.getTag().getInt(TAG_CHARGES) > 0;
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
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_SPELL_ID)) {
            sp.displayClientMessage(Component.translatable("message.witchery_expansion.talisman.empty")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }

        String spellId = tag.getString(TAG_SPELL_ID);
        int charges = tag.getInt(TAG_CHARGES);
        if (charges <= 0 || !isAllowedSpell(spellId)) {
            sp.displayClientMessage(Component.translatable("message.witchery_expansion.talisman.spent")
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }

        boolean ok = SymbologyRegistry.castUtilityFromTalisman(sp, spellId);
        if (!ok) return false;

        charges--;
        tag.putInt(TAG_CHARGES, charges);
        sp.getCooldowns().addCooldown(stack.getItem(), 24);
        sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.3f);

        if (charges <= 0) {
            tag.remove(TAG_SPELL_ID);
            stack.resetHoverName();
            sp.sendSystemMessage(Component.translatable("message.witchery_expansion.talisman.spent")
                    .withStyle(ChatFormatting.GRAY));
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG_SPELL_ID)) {
            SymbologySpell sp = SymbologyRegistry.byId(tag.getString(TAG_SPELL_ID));
            String name = sp != null ? sp.displayName() : tag.getString(TAG_SPELL_ID);
            tooltip.add(Component.translatable("tooltip.witchery_expansion.talisman.spell", name)
                    .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.witchery_expansion.talisman.charges",
                    tag.getInt(TAG_CHARGES), MAX_CHARGES).withStyle(ChatFormatting.GRAY));
            if (tag.contains(TAG_SCRIBE)) {
                tooltip.add(Component.translatable("tooltip.witchery_expansion.talisman.scribe",
                        tag.getString(TAG_SCRIBE)).withStyle(ChatFormatting.DARK_PURPLE));
            }
        } else {
            tooltip.add(Component.translatable("tooltip.witchery_expansion.talisman.hint")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    public static String nextMasteredUtilitySpell(ServerPlayer player, @Nullable String currentId) {
        List<String> eligible = MagicDataProvider.get(player).map(data ->
                ALLOWED_UTILITY_SPELLS.stream()
                        .sorted()
                        .filter(id -> data.getSpellMasteryGrade(id) >= 3 || player.isCreative())
                        .toList()
        ).orElse(List.of());
        if (eligible.isEmpty()) return null;
        if (currentId == null) return eligible.get(0);
        int idx = eligible.indexOf(currentId);
        return eligible.get((idx + 1) % eligible.size());
    }
}
