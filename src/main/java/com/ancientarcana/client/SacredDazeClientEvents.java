package com.ancientarcana.client;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.registry.ModEffects;
import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Blindness-like luminous white-gold fog + movement freeze for players trapped in Disintegration.
 * Uses Forge's native ViewportEvent fog pipeline (no shaders, full Oculus/Embeddium compatibility).
 */
@Mod.EventBusSubscriber(modid = AncientArcana.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class SacredDazeClientEvents {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player != null && player.hasEffect(ModEffects.SACRED_DAZE.get())) {
            // Pulls fog close like vanilla Blindness, tuned far enough out to glimpse a silhouette for a bow shot
            event.setNearPlaneDistance(1.2F);
            event.setFarPlaneDistance(11.5F);
            event.setFogShape(FogShape.SPHERE);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player != null && player.hasEffect(ModEffects.SACRED_DAZE.get())) {
            event.setRed(0.98F);
            event.setGreen(0.95F);
            event.setBlue(0.84F);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTrappedMovement(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (player != null && player.hasEffect(ModEffects.SACRED_DAZE.get())) {
            Input input = event.getInput();
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.up = false;
            input.down = false;
            input.left = false;
            input.right = false;
            input.jumping = false;
        }
    }
}
