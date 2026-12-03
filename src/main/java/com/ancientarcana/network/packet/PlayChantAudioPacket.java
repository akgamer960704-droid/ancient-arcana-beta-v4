package com.ancientarcana.network.packet;

import com.ancientarcana.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PlayChantAudioPacket {
    public static final int MODE_PLAY = 0;
    public static final int MODE_PLAY_WITH_AMBIENT = 1;
    public static final int MODE_PLAY_SHOUT = 2;
    public static final int MODE_FADE_AMBIENT_ONLY = 3;
    public static final int MODE_STOP_ALL = 4;
    public static final int MODE_IMPACT_BANG = 5;

    private static final ResourceLocation NONE_SOUND = new ResourceLocation("ancient_arcana", "none");

    private final int entityId;
    private final ResourceLocation soundId;
    private final float volume;
    private final int mode;

    public PlayChantAudioPacket(int entityId, ResourceLocation soundId, float volume, int mode) {
        this.entityId = entityId;
        this.soundId = soundId;
        this.volume = volume;
        this.mode = mode;
    }

    public static PlayChantAudioPacket play(int entityId, ResourceLocation soundId, float volume) {
        return new PlayChantAudioPacket(entityId, soundId, volume, MODE_PLAY);
    }

    public static PlayChantAudioPacket playWithAmbient(int entityId, ResourceLocation soundId, float volume) {
        return new PlayChantAudioPacket(entityId, soundId, volume, MODE_PLAY_WITH_AMBIENT);
    }

    public static PlayChantAudioPacket playShout(int entityId, ResourceLocation soundId, float volume) {
        return new PlayChantAudioPacket(entityId, soundId, volume, MODE_PLAY_SHOUT);
    }

    public static PlayChantAudioPacket fadeAmbientOnly(int entityId) {
        return new PlayChantAudioPacket(entityId, NONE_SOUND, 0.0F, MODE_FADE_AMBIENT_ONLY);
    }

    public static PlayChantAudioPacket stop(int entityId) {
        return new PlayChantAudioPacket(entityId, NONE_SOUND, 0.0F, MODE_STOP_ALL);
    }

    public static PlayChantAudioPacket impactBang(int entityId) {
        return new PlayChantAudioPacket(entityId, NONE_SOUND, 1.0F, MODE_IMPACT_BANG);
    }

    public static void encode(PlayChantAudioPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.entityId);
        buf.writeResourceLocation(msg.soundId);
        buf.writeFloat(msg.volume);
        buf.writeInt(msg.mode);
    }

    public static PlayChantAudioPacket decode(FriendlyByteBuf buf) {
        return new PlayChantAudioPacket(
                buf.readInt(),
                buf.readResourceLocation(),
                buf.readFloat(),
                buf.readInt()
        );
    }

    public static void handle(PlayChantAudioPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        ClientPacketHandler.handleChantAudio(msg.entityId, msg.soundId, msg.volume, msg.mode))
        );
        ctx.get().setPacketHandled(true);
    }
}
