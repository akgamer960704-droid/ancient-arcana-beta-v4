package com.ancientarcana.network.packet;

import com.ancientarcana.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncRitualLockPacket {
    private final boolean locked;
    private final double x;
    private final double y;
    private final double z;

    public SyncRitualLockPacket(boolean locked, double x, double y, double z) {
        this.locked = locked;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static void encode(SyncRitualLockPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.locked);
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
    }

    public static SyncRitualLockPacket decode(FriendlyByteBuf buf) {
        return new SyncRitualLockPacket(buf.readBoolean(), buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void handle(SyncRitualLockPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        ClientPacketHandler.handleRitualLock(msg.locked, msg.x, msg.y, msg.z))
        );
        ctx.get().setPacketHandled(true);
    }
}
