package com.brianchirinos.witcheryexpansion.command;

import com.brianchirinos.witcheryexpansion.demon.DemonPatron;
import com.brianchirinos.witcheryexpansion.demon.DemonicContractSavedData;
import com.brianchirinos.witcheryexpansion.demon.DemonicPactManager;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Read-only ledger command (/pacto) showing active Faustian contracts & patron favor.
 * All pact signing, payment, summoning & absolution happen physically via rituals/items.
 */
public final class DemonicPactCommand {
    private DemonicPactCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pacto")
                .executes(ctx -> showStatus(ctx.getSource().getPlayerOrException())));
    }

    private static int showStatus(ServerPlayer sp) {
        var sl = sp.serverLevel();
        DemonicContractSavedData saved = DemonicContractSavedData.get(sl);
        List<DemonicContractSavedData.ContractRecord> active = saved.getActiveByDebtor(sp.getUUID());
        sp.sendSystemMessage(Component.translatable("message.witchery_expansion.pact.header",
                        active.size(), DemonicPactManager.MAX_ACTIVE_CONTRACTS, saved.getTotalFavor(sp.getUUID()))
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        if (active.isEmpty()) {
            sp.sendSystemMessage(Component.translatable("message.witchery_expansion.pact.none")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            for (DemonicContractSavedData.ContractRecord rec : active) {
                DemonicPactManager.sendContractLedger(sl, sp, rec);
            }
        }
        StringBuilder favLine = new StringBuilder();
        for (DemonPatron p : DemonPatron.values()) {
            int f = saved.getFavor(sp.getUUID(), p);
            if (f > 0) {
                if (favLine.length() > 0) favLine.append("  |  ");
                favLine.append(Component.translatable(p.getTranslationKey()).getString()).append(": ").append(f);
            }
        }
        if (favLine.length() > 0) {
            sp.sendSystemMessage(Component.literal("✦ Favor Infernal: " + favLine).withStyle(ChatFormatting.GOLD));
        }
        return 1;
    }
}
