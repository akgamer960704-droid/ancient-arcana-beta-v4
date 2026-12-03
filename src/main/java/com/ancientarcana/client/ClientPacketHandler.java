package com.ancientarcana.client;

import com.ancientarcana.client.audio.AncientChantAudioManager;
import com.ancientarcana.client.camera.AncientCinematicCamera;
import com.ancientarcana.data.VoiceProfile;
import com.ancientarcana.network.packet.PlayChantAudioPacket;
import com.ancientarcana.network.packet.SyncCinematicCameraPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class ClientPacketHandler {

    public static void handleSyncVoice(VoiceProfile profile) {
        ClientAncientState.setVoiceProfile(profile);
    }

    public static void handleRitualLock(boolean locked, double x, double y, double z) {
        ClientAncientState.setRitualLocked(locked, x, y, z);
        if (locked) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen != null) {
                mc.setScreen(null);
            }
        }
    }

    public static void handleChantAudio(int entityId, ResourceLocation soundId, float volume, int mode) {
        switch (mode) {
            case PlayChantAudioPacket.MODE_STOP_ALL -> AncientChantAudioManager.stopForEntity(entityId);
            case PlayChantAudioPacket.MODE_FADE_AMBIENT_ONLY -> AncientChantAudioManager.fadeAmbientForEntity(entityId);
            case PlayChantAudioPacket.MODE_PLAY_WITH_AMBIENT -> AncientChantAudioManager.playForEntity(entityId, soundId, volume, true, false);
            case PlayChantAudioPacket.MODE_PLAY_SHOUT -> AncientChantAudioManager.playForEntity(entityId, soundId, volume, false, true);
            case PlayChantAudioPacket.MODE_IMPACT_BANG -> AncientChantAudioManager.playImpactBangForLocalCaster();
            default -> AncientChantAudioManager.playForEntity(entityId, soundId, volume, false, false);
        }
    }

    public static void handleSyncForgeState(
            boolean active,
            boolean readyToClaim,
            int ticksRemaining,
            int totalTicks,
            String label,
            @Nullable ResourceLocation firstIcon,
            @Nullable ResourceLocation secondIcon) {
        ClientAncientState.updateForgeState(active, readyToClaim, ticksRemaining, totalTicks, label, firstIcon, secondIcon);
        AncientChantAudioManager.syncForgemasterMusic(active && !readyToClaim && ticksRemaining > 0);
    }

    public static void handleCinematicCamera(int action, int targetEntityId, int durationTicks) {
        if (action == SyncCinematicCameraPacket.ACTION_START) {
            AncientCinematicCamera.start(targetEntityId, durationTicks);
        } else if (action == SyncCinematicCameraPacket.ACTION_IMPACT) {
            AncientCinematicCamera.triggerImpact();
        } else {
            AncientCinematicCamera.stop();
        }
    }
}
