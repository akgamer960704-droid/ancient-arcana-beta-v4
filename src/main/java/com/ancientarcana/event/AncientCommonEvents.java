package com.ancientarcana.event;

import com.ancientarcana.data.PlayerAncientData;
import com.ancientarcana.network.ModNetwork;
import com.ancientarcana.network.packet.PlayChantAudioPacket;
import com.ancientarcana.network.packet.SyncVoiceProfilePacket;
import com.ancientarcana.util.RitualLockManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public class AncientCommonEvents {

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        // Silently sync voice profile (defaults to Male) — no popup and no login chat spam
        ModNetwork.sendToPlayer(player, new SyncVoiceProfilePacket(PlayerAncientData.getVoiceProfile(player)));
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RitualLockManager.clearPlayer(player.getUUID());
            ModNetwork.sendToTrackingAndSelf(player, PlayChantAudioPacket.stop(player.getId()));
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        PlayerAncientData.copyFrom(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (RitualLockManager.isLocked(player.getUUID())) {
                RitualLockManager.unlockPlayer(player);
            }
            ModNetwork.sendToTrackingAndSelf(player, PlayChantAudioPacket.stop(player.getId()));
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            RitualLockManager.tickLockedPlayers(server);
        }
    }

    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide && RitualLockManager.isLocked(event.getEntity().getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide && RitualLockManager.isLocked(event.getEntity().getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!event.getLevel().isClientSide && RitualLockManager.isLocked(event.getEntity().getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide && RitualLockManager.isLocked(event.getEntity().getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onAttackEntity(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide && RitualLockManager.isLocked(event.getEntity().getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onItemToss(ItemTossEvent event) {
        if (!event.getPlayer().level().isClientSide && RitualLockManager.isLocked(event.getPlayer().getUUID())) {
            event.setCanceled(true);
            event.getPlayer().getInventory().add(event.getEntity().getItem());
        }
    }

    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && RitualLockManager.isLocked(player.getUUID())) {
            player.setDeltaMovement(0.0D, 0.0D, 0.0D);
        }
    }
}
