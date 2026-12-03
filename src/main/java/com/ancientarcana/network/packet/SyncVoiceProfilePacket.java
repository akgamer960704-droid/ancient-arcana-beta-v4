package com.ancientarcana.network.packet;

import com.ancientarcana.client.ClientPacketHandler;
import com.ancientarcana.data.VoiceProfile;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncVoiceProfilePacket {
    private final VoiceProfile profile;

    public SyncVoiceProfilePacket(VoiceProfile profile) {
        this.profile = profile;
    }

    public static void encode(SyncVoiceProfilePacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.profile);
    }

    public static SyncVoiceProfilePacket decode(FriendlyByteBuf buf) {
        return new SyncVoiceProfilePacket(buf.readEnum(VoiceProfile.class));
    }

    public static void handle(SyncVoiceProfilePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleSyncVoice(msg.profile))
        );
        ctx.get().setPacketHandled(true);
    }
}
