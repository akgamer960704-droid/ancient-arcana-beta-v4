package com.ancientarcana.command;

import com.ancientarcana.data.PlayerAncientData;
import com.ancientarcana.data.VoiceProfile;
import com.ancientarcana.network.ModNetwork;
import com.ancientarcana.network.packet.SyncVoiceProfilePacket;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Available to all players even in Survival with cheats disabled (permission level 0):
 *   /ancientvoice male
 *   /ancientvoice female
 */
public class AncientVoiceCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ancientvoice")
                .requires(source -> source.hasPermission(0))
                .then(Commands.literal("male")
                        .executes(ctx -> setVoice(ctx.getSource(), VoiceProfile.MALE)))
                .then(Commands.literal("female")
                        .executes(ctx -> setVoice(ctx.getSource(), VoiceProfile.FEMALE))));
    }

    private static int setVoice(CommandSourceStack source, VoiceProfile profile) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Only players can choose a casting voice."));
            return 0;
        }
        PlayerAncientData.setVoiceProfile(player, profile);
        ModNetwork.sendToPlayer(player, new SyncVoiceProfilePacket(profile));
        player.displayClientMessage(
                Component.translatable("message.ancient_arcana.voice_updated",
                        Component.translatable("gui.ancient_arcana.voice." + profile.getId()))
                        .withStyle(ChatFormatting.GOLD),
                true
        );
        return 1;
    }
}
