package com.ancientarcana.client;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.client.gui.ForgemasterScreen;
import com.ancientarcana.client.renderer.AncientGrimoireRenderer;
import com.ancientarcana.client.renderer.DisintegrationCircleRenderer;
import com.ancientarcana.registry.ModEntities;
import com.ancientarcana.registry.ModMenuTypes;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = AncientArcana.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class AncientSpellsClientSetup {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() ->
                MenuScreens.register(ModMenuTypes.FORGEMASTER_MENU.get(), ForgemasterScreen::new)
        );
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.DISINTEGRATION_CIRCLE.get(), DisintegrationCircleRenderer::new);
        event.registerEntityRenderer(ModEntities.ANCIENT_GRIMOIRE.get(), AncientGrimoireRenderer::new);
    }
}
