package com.ancientarcana.registry;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.spell.AncientForgemasterSpell;
import com.ancientarcana.spell.DisintegrationSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModSpells {
    public static final DeferredRegister<AbstractSpell> SPELLS =
            DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, AncientArcana.MOD_ID);

    public static final RegistryObject<AbstractSpell> DISINTEGRATION =
            SPELLS.register("disintegration", DisintegrationSpell::new);

    public static final RegistryObject<AbstractSpell> ANCIENT_FORGEMASTER =
            SPELLS.register("ancient_forgemaster", AncientForgemasterSpell::new);

    public static void register(IEventBus eventBus) {
        SPELLS.register(eventBus);
    }
}
