package com.ancientarcana.forgemaster;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class StartForgePacket {
    private final String customName;

    public StartForgePacket(String customName) {
        this.customName = customName == null ? "" : customName;
    }

    public static void encode(StartForgePacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.customName, 36);
    }

    public static StartForgePacket decode(FriendlyByteBuf buf) {
        return new StartForgePacket(buf.readUtf(36));
    }

    public static void handle(StartForgePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) {
            ctx.get().enqueueWork(() -> ForgemasterForgeManager.tryBeginForge(sender, msg.customName));
        }
        ctx.get().setPacketHandled(true);
    }
}
