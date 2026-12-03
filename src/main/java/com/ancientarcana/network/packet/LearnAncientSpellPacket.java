package com.ancientarcana.network.packet;

import com.ancientarcana.entity.AncientGrimoireEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class LearnAncientSpellPacket {
    private final String spellId;
    private final int grimoireEntityId;

    public LearnAncientSpellPacket(String spellId, int grimoireEntityId) {
        this.spellId = spellId;
        this.grimoireEntityId = grimoireEntityId;
    }

    public static void encode(LearnAncientSpellPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.spellId);
        buf.writeInt(msg.grimoireEntityId);
    }

    public static LearnAncientSpellPacket decode(FriendlyByteBuf buf) {
        return new LearnAncientSpellPacket(buf.readUtf(), buf.readInt());
    }

    public static void handle(LearnAncientSpellPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player == null) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            Entity entity = player.serverLevel().getEntity(msg.grimoireEntityId);
            if (entity instanceof AncientGrimoireEntity grimoire) {
                grimoire.attemptLearnSpell(player, msg.spellId);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
