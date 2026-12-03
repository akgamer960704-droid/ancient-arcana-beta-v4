package com.ancientarcana;

import com.ancientarcana.command.AncientVoiceCommand;
import com.ancientarcana.event.AncientCommonEvents;
import com.ancientarcana.network.ModNetwork;
import com.ancientarcana.registry.ModAttributes;
import com.ancientarcana.registry.ModCreativeTabs;
import com.ancientarcana.registry.ModEffects;
import com.ancientarcana.registry.ModEntities;
import com.ancientarcana.registry.ModFluids;
import com.ancientarcana.registry.ModItems;
import com.ancientarcana.registry.ModMenuTypes;
import com.ancientarcana.registry.ModSchools;
import com.ancientarcana.registry.ModSounds;
import com.ancientarcana.registry.ModSpells;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import software.bernie.geckolib.GeckoLib;

@Mod(AncientArcana.MOD_ID)
public class AncientArcana {
    public static final String MOD_ID = "ancient_arcana";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AncientArcana() {
        GeckoLib.initialize();

        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModAttributes.register(modEventBus);
        ModFluids.register(modEventBus);
        ModItems.register(modEventBus);
        ModEffects.register(modEventBus);
        ModEntities.register(modEventBus);
        ModSounds.register(modEventBus);
        ModMenuTypes.register(modEventBus);
        ModSchools.register(modEventBus);
        ModSpells.register(modEventBus);
        ModCreativeTabs.register(modEventBus);

        modEventBus.addListener(this::onCommonSetup);

        MinecraftForge.EVENT_BUS.register(new AncientCommonEvents());
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
    }

    private void onCommonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }

    private void onRegisterCommands(final RegisterCommandsEvent event) {
        AncientVoiceCommand.register(event.getDispatcher());
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
