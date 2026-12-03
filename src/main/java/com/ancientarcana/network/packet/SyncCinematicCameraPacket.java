package com.ancientarcana.network.packet;

import com.ancientarcana.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncCinematicCameraPacket {
    public static final int ACTION_START = 1;
    public static final int ACTION_IMPACT = 2;
    public static final int ACTION_STOP = 0;

    private final int action;
    private final int targetEntityId;
    private final int durationTicks;

    public SyncCinematicCameraPacket(int action, int targetEntityId, int durationTicks) {
        this.action = action;
        this.targetEntityId = targetEntityId;
        this.durationTicks = durationTicks;
    }

    public static SyncCinematicCameraPacket start(int targetEntityId, int durationTicks) {
        return new SyncCinematicCameraPacket(ACTION_START, targetEntityId, durationTicks);
    }

    public static SyncCinematicCameraPacket impact() {
        return new SyncCinematicCameraPacket(ACTION_IMPACT, -1, 0);
    }

    public static SyncCinematicCameraPacket stop() {
        return new SyncCinematicCameraPacket(ACTION_STOP, -1, 0);
    }

    public static void encode(SyncCinematicCameraPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.action);
        buf.writeInt(msg.targetEntityId);
        buf.writeInt(msg.durationTicks);
    }

    public static SyncCinematicCameraPacket decode(FriendlyByteBuf buf) {
        return new SyncCinematicCameraPacket(buf.readInt(), buf.readInt(), buf.readInt());
    }

    public static void handle(SyncCinematicCameraPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        ClientPacketHandler.handleCinematicCamera(msg.action, msg.targetEntityId, msg.durationTicks))
        );
        ctx.get().setPacketHandled(true);
    }
}
