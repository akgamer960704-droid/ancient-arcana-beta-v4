package com.ancientarcana.util;

import com.ancientarcana.network.ModNetwork;
import com.ancientarcana.network.packet.SyncRitualLockPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class RitualLockManager {
    private static final Map<UUID, LockedState> LOCKED_PLAYERS = new ConcurrentHashMap<>();

    public record LockedState(Vec3 anchorPos, float yRot, float xRot) {}

    public static void lockPlayer(ServerPlayer player) {
        Vec3 pos = player.position();
        LOCKED_PLAYERS.put(player.getUUID(), new LockedState(pos, player.getYRot(), player.getXRot()));
        player.setDeltaMovement(Vec3.ZERO);
        player.setNoGravity(true);
        player.fallDistance = 0.0F;
        ModNetwork.sendToPlayer(player, new SyncRitualLockPacket(true, pos.x, pos.y, pos.z));
    }

    public static void unlockPlayer(ServerPlayer player) {
        LockedState removed = LOCKED_PLAYERS.remove(player.getUUID());
        if (removed != null) {
            player.setNoGravity(false);
            player.fallDistance = 0.0F;
            ModNetwork.sendToPlayer(player, new SyncRitualLockPacket(false, player.getX(), player.getY(), player.getZ()));
        }
    }

    public static void clearPlayer(UUID uuid) {
        LOCKED_PLAYERS.remove(uuid);
    }

    public static boolean isLocked(UUID uuid) {
        return LOCKED_PLAYERS.containsKey(uuid);
    }

    public static void tickLockedPlayers(MinecraftServer server) {
        if (LOCKED_PLAYERS.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, LockedState> entry : LOCKED_PLAYERS.entrySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !player.isAlive() || player.isRemoved()) {
                LOCKED_PLAYERS.remove(entry.getKey());
                if (player != null) {
                    player.setNoGravity(false);
                }
                continue;
            }
            LockedState state = entry.getValue();
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
            player.setNoGravity(true);
            if (player.distanceToSqr(state.anchorPos()) > 0.0025D) {
                player.teleportTo(state.anchorPos().x, state.anchorPos().y, state.anchorPos().z);
            }
        }
    }
}
