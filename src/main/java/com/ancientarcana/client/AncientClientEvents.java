package com.ancientarcana.client;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.client.audio.AncientChantAudioManager;
import com.ancientarcana.client.camera.AncientCinematicCamera;
import com.ancientarcana.client.grimoire.AncientGrimoireClientInteract;
import com.ancientarcana.client.grimoire.AncientGrimoirePageHitbox;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AncientArcana.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class AncientClientEvents {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (ClientAncientState.isRitualLocked()) {
            Input input = event.getInput();
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.up = false;
            input.down = false;
            input.left = false;
            input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteractionInput(InputEvent.InteractionKeyMappingTriggered event) {
        if (ClientAncientState.isRitualLocked()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        if (ClientAncientState.isRitualLocked()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScreenOpen(ScreenEvent.Opening event) {
        if (ClientAncientState.isRitualLocked() && event.getScreen() != null) {
            if (!event.getScreen().isPauseScreen()) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();

        // Tick opt-in native cinematic camera
        AncientCinematicCamera.tick();

        // Tick local Forgemaster HUD countdown & stop ambient music when done
        if (ClientAncientState.isForgeActive()) {
            ClientAncientState.tickForgeCountdownClient();
            if (!ClientAncientState.isForgeActive()) {
                AncientChantAudioManager.syncForgemasterMusic(false);
            }
        }

        if (ClientAncientState.isRitualLocked() && mc.player != null) {
            mc.player.setDeltaMovement(0.0D, 0.0D, 0.0D);
        }
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        AncientCinematicCamera.stop();
        ClientAncientState.resetAll();
        AncientChantAudioManager.stopAll();
        AncientGrimoireClientInteract.reset();
        AncientGrimoirePageHitbox.clearAll();
    }
}
