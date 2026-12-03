package com.ancientarcana.network.packet;

import com.ancientarcana.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public class SyncForgeStatePacket {
    private static final ResourceLocation EMPTY_ICON = new ResourceLocation("ancient_arcana", "none");

    private final boolean active;
    private final boolean readyToClaim;
    private final int ticksRemaining;
    private final int totalTicks;
    private final String label;
    private final ResourceLocation firstIcon;
    private final ResourceLocation secondIcon;

    public SyncForgeStatePacket(
            boolean active,
            boolean readyToClaim,
            int ticksRemaining,
            int totalTicks,
            String label,
            @Nullable ResourceLocation firstIcon,
            @Nullable ResourceLocation secondIcon) {
        this.active = active;
        this.readyToClaim = readyToClaim;
        this.ticksRemaining = ticksRemaining;
        this.totalTicks = totalTicks;
        this.label = label == null ? "" : label;
        this.firstIcon = firstIcon == null ? EMPTY_ICON : firstIcon;
        this.secondIcon = secondIcon == null ? EMPTY_ICON : secondIcon;
    }

    public static SyncForgeStatePacket inactive() {
        return new SyncForgeStatePacket(false, false, 0, 1200, "", EMPTY_ICON, EMPTY_ICON);
    }

    public static void encode(SyncForgeStatePacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.active);
        buf.writeBoolean(msg.readyToClaim);
        buf.writeInt(msg.ticksRemaining);
        buf.writeInt(msg.totalTicks);
        buf.writeUtf(msg.label);
        buf.writeResourceLocation(msg.firstIcon);
        buf.writeResourceLocation(msg.secondIcon);
    }

    public static SyncForgeStatePacket decode(FriendlyByteBuf buf) {
        return new SyncForgeStatePacket(
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readInt(),
                buf.readInt(),
                buf.readUtf(),
                buf.readResourceLocation(),
                buf.readResourceLocation()
        );
    }

    public static void handle(SyncForgeStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ResourceLocation iconA = EMPTY_ICON.equals(msg.firstIcon) ? null : msg.firstIcon;
        ResourceLocation iconB = EMPTY_ICON.equals(msg.secondIcon) ? null : msg.secondIcon;
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        ClientPacketHandler.handleSyncForgeState(
                                msg.active, msg.readyToClaim, msg.ticksRemaining, msg.totalTicks, msg.label, iconA, iconB))
        );
        ctx.get().setPacketHandled(true);
    }
}
