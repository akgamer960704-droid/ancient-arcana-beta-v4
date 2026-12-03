package com.ancientarcana.registry;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.effect.SacredDazeEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, AncientArcana.MOD_ID);

    public static final RegistryObject<MobEffect> SACRED_DAZE = MOB_EFFECTS.register(
            "sacred_daze",
            SacredDazeEffect::new
    );

    public static void register(IEventBus eventBus) {
        MOB_EFFECTS.register(eventBus);
    }
}
