package com.brianchirinos.witcheryexpansion.demon;

import com.brianchirinos.witcheryexpansion.integration.NativeToolData;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Physical Faustian Contract parchment:
 * - Unsigned: Shift+RC cycles clause; RC on a Demon/Imp/Leonard/LordOfTorment/Black Phillip
 *   (or Shift+RC on an Infernal Glyph / lit Ritual Candle with your Taglock in offhand) seals it!
 * - Signed (Debtor): RC pays the pending tribute; Shift+RC prints the full debt ledger.
 * - Signed (Rival Holder): RC triggers debt-collector Hellhounds on the debtor;
 *   Shift+RC with a Golden Apple in offhand absolves & releases the debtor cleanly!
 */
public class FaustianContractItem extends Item {
    public static final String TAG_CONTRACT_ID = "ContractId";
    public static final String TAG_SIGNED = "Signed";
    public static final String TAG_CLAUSE = "Clause";
    public static final String TAG_PATRON = "Patron";
    public static final String TAG_DEBTOR_UUID = "DebtorUUID";
    public static final String TAG_DEBTOR_NAME = "DebtorName";
    public static final String TAG_TARGET_UUID = "TargetUUID";
    public static final String TAG_TARGET_NAME = "TargetName";
    public static final String TAG_STRIKES = "CachedStrikes";
    public static final String TAG_TIER = "CachedTier";
    public static final String TAG_DUE_TIME = "CachedDueTime";
    public static final String TAG_ACTIVE = "CachedActive";
    public static final String TAG_END_REASON = "CachedEndReason";

    public FaustianContractItem(Properties properties) {
        super(properties);
    }

    public static FaustianClause getClause(ItemStack stack) {
        if (!stack.hasTag()) return FaustianClause.POWER;
        return FaustianClause.byId(stack.getTag().getString(TAG_CLAUSE));
    }

    public static DemonPatron getPatron(ItemStack stack) {
        if (!stack.hasTag()) return DemonPatron.DEMON;
        return DemonPatron.byId(stack.getTag().getString(TAG_PATRON));
    }

    public static boolean isSigned(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(TAG_SIGNED) && stack.getTag().hasUUID(TAG_CONTRACT_ID);
    }

    @Nullable
    public static UUID getContractId(ItemStack stack) {
        if (!isSigned(stack)) return null;
        return stack.getTag().getUUID(TAG_CONTRACT_ID);
    }

    public static void cacheRecordOntoStack(ItemStack stack, DemonicContractSavedData.ContractRecord rec) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(TAG_SIGNED, true);
        tag.putUUID(TAG_CONTRACT_ID, rec.contractId);
        tag.putString(TAG_PATRON, rec.patron.getId());
        tag.putString(TAG_CLAUSE, rec.clause.getId());
        tag.putUUID(TAG_DEBTOR_UUID, rec.debtorUuid);
        tag.putString(TAG_DEBTOR_NAME, rec.debtorName);
        if (rec.targetUuid != null) tag.putUUID(TAG_TARGET_UUID, rec.targetUuid);
        tag.putString(TAG_TARGET_NAME, rec.targetName);
        tag.putInt(TAG_STRIKES, rec.strikes);
        tag.putInt(TAG_TIER, rec.tributeTier);
        tag.putLong(TAG_DUE_TIME, rec.nextTributeGameTime);
        tag.putBoolean(TAG_ACTIVE, rec.active);
        tag.putString(TAG_END_REASON, rec.endReason);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isSigned(stack) && stack.getTag().getBoolean(TAG_ACTIVE);
    }

    @Override
    public Component getName(ItemStack stack) {
        if (isSigned(stack)) {
            boolean active = stack.getTag().getBoolean(TAG_ACTIVE);
            return Component.translatable(active
                    ? "item.witchery_expansion.faustian_contract.signed"
                    : "item.witchery_expansion.faustian_contract.closed");
        }
        return super.getName(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        if (!(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.pass(stack);
        }
        ServerLevel sl = sp.serverLevel();

        // --- UNSIGNED PARCHMENT ---
        if (!isSigned(stack)) {
            ItemStack off = sp.getOffhandItem();
            // Load a Vengeance target from filled offhand Taglock
            if (!sp.isShiftKeyDown() && WitcheryCompat.isTaglockKit(off)
                    && !NativeToolData.getBoundName(off).isEmpty()
                    && getClause(stack) == FaustianClause.VENGEANCE) {
                UUID tid = NativeToolData.getBoundUUID(off);
                String tname = NativeToolData.getBoundName(off);
                if (tid != null && !tid.equals(sp.getUUID())) {
                    stack.getOrCreateTag().putUUID(TAG_TARGET_UUID, tid);
                    stack.getOrCreateTag().putString(TAG_TARGET_NAME, tname);
                    sp.displayClientMessage(Component.translatable("message.witchery_expansion.contract.target_bound", tname)
                            .withStyle(ChatFormatting.DARK_PURPLE), true);
                    return InteractionResultHolder.consume(stack);
                }
            }
            if (sp.isShiftKeyDown()) {
                FaustianClause next = getClause(stack).next();
                stack.getOrCreateTag().putString(TAG_CLAUSE, next.getId());
                sp.displayClientMessage(Component.translatable("message.witchery_expansion.contract.clause_cycled",
                                Component.translatable(next.getTranslationKey()))
                        .withStyle(next.getColor()), true);
                return InteractionResultHolder.consume(stack);
            }
            sp.displayClientMessage(Component.translatable("message.witchery_expansion.contract.how_to_sign")
                    .withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.pass(stack);
        }

        // --- SIGNED CONTRACT ---
        UUID id = getContractId(stack);
        DemonicContractSavedData saved = DemonicContractSavedData.get(sl);
        DemonicContractSavedData.ContractRecord rec = saved.getContract(id);
        if (rec == null) {
            stack.getOrCreateTag().putBoolean(TAG_ACTIVE, false);
            sp.displayClientMessage(Component.translatable("message.witchery_expansion.contract.void")
                    .withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.consume(stack);
        }

        // Track current physical holder for multiplayer trade / theft!
        if (!rec.holderUuid.equals(sp.getUUID())) {
            rec.holderUuid = sp.getUUID();
            rec.holderName = sp.getScoreboardName();
            saved.markDirty();
        }
        cacheRecordOntoStack(stack, rec);

        if (!rec.active) {
            sp.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.already_closed", rec.endReason)
                    .withStyle(ChatFormatting.GRAY));
            return InteractionResultHolder.consume(stack);
        }

        boolean isDebtor = rec.debtorUuid.equals(sp.getUUID());
        if (sp.isShiftKeyDown()) {
            if (!isDebtor && sp.getOffhandItem().is(Items.GOLDEN_APPLE)) {
                if (!sp.getAbilities().instabuild) sp.getOffhandItem().shrink(1);
                DemonicPactManager.absolveContractByHolder(sl, sp, rec, stack);
            } else {
                DemonicPactManager.sendContractLedger(sl, sp, rec);
            }
            return InteractionResultHolder.consume(stack);
        }

        if (isDebtor) {
            DemonicPactManager.tryPayTribute(sl, sp, rec, stack);
        } else {
            DemonicPactManager.invokeRivalDebtClaim(sl, sp, rec, stack);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        FaustianClause clause = getClause(stack);
        DemonPatron patron = getPatron(stack);

        if (!isSigned(stack)) {
            tip.add(Component.translatable("tooltip.witchery_expansion.contract.unsigned")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            tip.add(Component.translatable("tooltip.witchery_expansion.contract.clause",
                    Component.translatable(clause.getTranslationKey()).withStyle(clause.getColor())));
            tip.add(Component.translatable(clause.getDescriptionKey()).withStyle(ChatFormatting.GRAY));
            tip.add(Component.translatable(clause.getTributeHintKey()).withStyle(ChatFormatting.GOLD));
            if (stack.hasTag() && !stack.getTag().getString(TAG_TARGET_NAME).isEmpty()) {
                tip.add(Component.translatable("tooltip.witchery_expansion.contract.target",
                        stack.getTag().getString(TAG_TARGET_NAME)).withStyle(ChatFormatting.DARK_PURPLE));
            }
            tip.add(Component.translatable("tooltip.witchery_expansion.contract.unsigned_hint")
                    .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        CompoundTag tag = stack.getTag();
        boolean active = tag.getBoolean(TAG_ACTIVE);
        tip.add(Component.translatable("tooltip.witchery_expansion.contract.patron",
                Component.translatable(patron.getTranslationKey()).withStyle(patron.getColor())));
        tip.add(Component.translatable("tooltip.witchery_expansion.contract.clause",
                Component.translatable(clause.getTranslationKey()).withStyle(clause.getColor())));
        tip.add(Component.translatable("tooltip.witchery_expansion.contract.debtor",
                tag.getString(TAG_DEBTOR_NAME)).withStyle(ChatFormatting.RED));
        if (!tag.getString(TAG_TARGET_NAME).isEmpty()) {
            tip.add(Component.translatable("tooltip.witchery_expansion.contract.target",
                    tag.getString(TAG_TARGET_NAME)).withStyle(ChatFormatting.DARK_PURPLE));
        }

        if (!active) {
            tip.add(Component.translatable("tooltip.witchery_expansion.contract.closed_status",
                    tag.getString(TAG_END_REASON)).withStyle(ChatFormatting.DARK_GREEN));
            return;
        }

        int strikes = tag.getInt(TAG_STRIKES);
        int tier = Math.max(1, tag.getInt(TAG_TIER));
        tip.add(Component.translatable("tooltip.witchery_expansion.contract.strikes", strikes, 3, tier)
                .withStyle(strikes >= 2 ? ChatFormatting.DARK_RED : (strikes == 1 ? ChatFormatting.GOLD : ChatFormatting.YELLOW)));
        tip.add(Component.translatable(clause.getTributeHintKey()).withStyle(ChatFormatting.GOLD));
        if (level != null) {
            long now = (level.getServer() != null)
                    ? level.getServer().overworld().getGameTime()
                    : level.getGameTime();
            long remTicks = tag.getLong(TAG_DUE_TIME) - now;
            long remMin = Math.max(0L, remTicks / 1200L);
            tip.add(Component.translatable(remTicks <= 0L
                            ? "tooltip.witchery_expansion.contract.overdue"
                            : "tooltip.witchery_expansion.contract.due_in", remMin)
                    .withStyle(remTicks <= 0L ? ChatFormatting.DARK_RED : ChatFormatting.AQUA));
        }
        tip.add(Component.translatable("tooltip.witchery_expansion.contract.signed_hint")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
