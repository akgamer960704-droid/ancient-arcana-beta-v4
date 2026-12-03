package com.ancientarcana.registry;

import com.ancientarcana.AncientArcana;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModSchools {
    public static final DeferredRegister<SchoolType> SCHOOLS =
            DeferredRegister.create(SchoolRegistry.SCHOOL_REGISTRY_KEY, AncientArcana.MOD_ID);

    public static final ResourceLocation ANCIENT_RESOURCE = AncientArcana.id("ancient");
    public static final int ANCIENT_COLOR = 0xD4AF37;

    public static final RegistryObject<SchoolType> ANCIENT = SCHOOLS.register("ancient", () -> new SchoolType(
            ANCIENT_RESOURCE,
            ModTags.ANCIENT_FOCUS,
            Component.translatable("school.ancient_arcana.ancient")
                    .withStyle(Style.EMPTY.withColor(ANCIENT_COLOR)),
            ModAttributes.ANCIENT_SPELL_POWER::get,
            ModAttributes.ANCIENT_MAGIC_RESIST::get,
            ModSounds.ANCIENT_CAST::get,
            ModDamageTypes.ANCIENT_MAGIC,
            true,
            false
    ));

    public static void register(IEventBus eventBus) {
        SCHOOLS.register(eventBus);
    }
}
