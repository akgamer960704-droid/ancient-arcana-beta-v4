package com.ancientarcana.registry;

import com.ancientarcana.AncientArcana;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, AncientArcana.MOD_ID);

    public static final RegistryObject<SoundEvent> ANCIENT_CAST =
            register("ancient_cast");

    public static final RegistryObject<SoundEvent> SPELL_CAST_AMBIENT =
            register("spell_cast_bg");

    public static final RegistryObject<SoundEvent> DISINTEGRATION_CHANT_MALE =
            register("disintegration_chant_male");
    public static final RegistryObject<SoundEvent> DISINTEGRATION_CHANT_FEMALE =
            register("disintegration_chant_female");
    public static final RegistryObject<SoundEvent> DISINTEGRATION_NAME_MALE =
            register("disintegration_name_male");
    public static final RegistryObject<SoundEvent> DISINTEGRATION_NAME_FEMALE =
            register("disintegration_name_female");
    public static final RegistryObject<SoundEvent> DISINTEGRATION_IMPACT =
            register("disintegration_impact");

    public static final RegistryObject<SoundEvent> FORGEMASTER_AMBIENT =
            register("forgemaster_ambient");

    public static final RegistryObject<SoundEvent> GRIMOIRE_OPEN =
            register("grimoire_open");
    public static final RegistryObject<SoundEvent> GRIMOIRE_PAGE_TURN =
            register("grimoire_page_turn");
    public static final RegistryObject<SoundEvent> GRIMOIRE_DISINTEGRATE =
            register("grimoire_disintegrate");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(AncientArcana.id(name)));
    }

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}
