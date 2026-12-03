package com.ancientarcana.network.packet;

import com.ancientarcana.entity.AncientGrimoireEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class GrimoirePageTurnPacket {
    private final int grimoireEntityId;
    private final int delta;

    public GrimoirePageTurnPacket(int grimoireEntityId, int delta) {
        this.grimoireEntityId = grimoireEntityId;
        this.delta = delta;
    }

    public static void encode(GrimoirePageTurnPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.grimoireEntityId);
        buf.writeInt(msg.delta);
    }

    public static GrimoirePageTurnPacket decode(FriendlyByteBuf buf) {
        return new GrimoirePageTurnPacket(buf.readInt(), buf.readInt());
    }

    public static void handle(GrimoirePageTurnPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player == null) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            Entity entity = player.serverLevel().getEntity(msg.grimoireEntityId);
            if (entity instanceof AncientGrimoireEntity grimoire) {
                grimoire.requestPageTurn(player, msg.delta);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
