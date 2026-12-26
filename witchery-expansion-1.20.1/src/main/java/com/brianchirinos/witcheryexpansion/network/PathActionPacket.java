package com.brianchirinos.witcheryexpansion.network;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.command.DarkWitchCommand;
import com.brianchirinos.witcheryexpansion.command.PetCommand;
import com.brianchirinos.witcheryexpansion.path.AnimagusForm;
import com.brianchirinos.witcheryexpansion.path.AnimagusSubsystem;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.path.MorphManager;
import com.brianchirinos.witcheryexpansion.path.SpiritSubsystem;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * C2S actions triggered from the Vocations, Paths, and Specialist tabs inside GrimoireScreen.
 */
public class PathActionPacket {
    public static final int ACTION_TOGGLE_MORPH = 0;
    public static final int ACTION_TOGGLE_FAMILIAR_POCKET = 1;
    public static final int ACTION_OPEN_VOID_VAULT = 2;
    public static final int ACTION_TOGGLE_SMOKE_STYLE = 3;
    public static final int ACTION_PATH_ACTIVE_ABILITY = 4;
    public static final int ACTION_PATH_SUMMON_ALLIES = 5;
    public static final int ACTION_CYCLE_ANIMAGUS_FORM = 6;
    public static final int ACTION_SET_PRIMARY_SPECIALTY = 7;
    public static final int ACTION_SET_SECONDARY_SPECIALTY = 8;
    public static final int ACTION_TOGGLE_AURA = 9;

    private final int action;
    private final int payload;

    public PathActionPacket(int action) {
        this(action, 0);
    }

    public PathActionPacket(int action, int payload) {
        this.action = action;
        this.payload = payload;
    }

    public static void encode(PathActionPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.action);
        buf.writeVarInt(msg.payload);
    }

    public static PathActionPacket decode(FriendlyByteBuf buf) {
        return new PathActionPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(PathActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;

            switch (msg.action) {
                case ACTION_TOGGLE_MORPH -> MorphManager.toggleQuickMorph(sp);
                case ACTION_TOGGLE_FAMILIAR_POCKET -> PetCommand.togglePocket(sp);
                case ACTION_OPEN_VOID_VAULT -> MagicDataProvider.get(sp).ifPresent(d -> {
                    if (d.getEffectiveSpiritLevel() >= 8 || sp.isCreative()) {
                        SpiritSubsystem.openDedicatedVoidVault(sp);
                    }
                });
                case ACTION_TOGGLE_SMOKE_STYLE -> MagicDataProvider.get(sp).ifPresent(d -> {
                    d.setAurorSmokeStyle(!d.isAurorSmokeStyle());
                    ModNetwork.syncToClient(sp);
                });
                case ACTION_PATH_ACTIVE_ABILITY -> MagicDataProvider.get(sp).ifPresent(d -> {
                    switch (d.getMajorPath()) {
                        case ANIMAGUS -> AnimagusSubsystem.triggerSpeciesInstinct(sp);
                        case SPIRIT_WALKER -> {
                            if (d.getMajorPathLevel() >= 9) SpiritSubsystem.phaseStepThroughWall(sp);
                            else if (d.getMajorPathLevel() >= 7) SpiritSubsystem.siphonEctoplasm(sp);
                            else SpiritSubsystem.castVeilSight(sp);
                        }
                        case DARK_WITCH -> {
                            if (d.getMajorPathLevel() >= 6) DarkWitchCommand.castDarkSilence(sp);
                            else sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack(), "tenebroso dread");
                        }
                        case WHITE_WITCH -> {
                            if (d.getMajorPathLevel() >= 6) sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack(), "auror patronus");
                            else sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack(), "auror sense");
                        }
                        case VAMPIRE -> sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack(), "vampire feed");
                        case WEREWOLF -> sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack(), "werewolf leap");
                        case NONE -> {
                        }
                    }
                });
                case ACTION_PATH_SUMMON_ALLIES -> MagicDataProvider.get(sp).ifPresent(d -> {
                    switch (d.getMajorPath()) {
                        case ANIMAGUS -> AnimagusSubsystem.summonSpeciesPack(sp, d.getMajorPathLevel() >= 10);
                        case SPIRIT_WALKER -> {
                            if (d.getMajorPathLevel() >= 5) SpiritSubsystem.summonGuardianSpirits(sp);
                            else SpiritSubsystem.summonChoirOfWisps(sp);
                        }
                        case DARK_WITCH -> sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack(), "tenebroso summon");
                        case WHITE_WITCH -> sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack(), "auror sentinel");
                        case WEREWOLF -> sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack(), "werewolf pack");
                        case VAMPIRE -> sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack(), "vampire storm");
                        case NONE -> {
                        }
                    }
                });
                case ACTION_CYCLE_ANIMAGUS_FORM -> MagicDataProvider.get(sp).ifPresent(d -> {
                    if ((d.getMajorPath() == MajorPath.ANIMAGUS && d.getMajorPathLevel() >= 9) || sp.isCreative()) {
                        AnimagusForm[] vals = AnimagusForm.values();
                        AnimagusForm next = vals[(d.getAnimagusForm().ordinal() + 1) % vals.length];
                        d.setAnimagusForm(next);
                        if (d.getActiveMorph().isAnimagus()) {
                            MorphManager.setMorph(sp, com.brianchirinos.witcheryexpansion.path.ActiveMorph.fromAnimagus(next));
                        }
                        ModNetwork.syncToClient(sp);
                    }
                });
                case ACTION_SET_PRIMARY_SPECIALTY -> MagicDataProvider.get(sp).ifPresent(d -> {
                    MagicBranch[] vals = MagicBranch.values();
                    if (msg.payload >= 0 && msg.payload < vals.length) {
                        d.setPrimarySpecialty(vals[msg.payload]);
                        ModNetwork.syncToClient(sp);
                    }
                });
                case ACTION_SET_SECONDARY_SPECIALTY -> MagicDataProvider.get(sp).ifPresent(d -> {
                    MagicBranch[] vals = MagicBranch.values();
                    if (msg.payload >= 0 && msg.payload < vals.length) {
                        d.setSecondarySpecialty(vals[msg.payload]);
                        ModNetwork.syncToClient(sp);
                    }
                });
                case ACTION_TOGGLE_AURA -> MagicDataProvider.get(sp).ifPresent(d -> {
                    d.setAuraEnabled(!d.isAuraEnabled());
                    ModNetwork.syncToClient(sp);
                });
                default -> {
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
