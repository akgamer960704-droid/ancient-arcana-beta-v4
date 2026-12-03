package com.ancientarcana.registry;

import com.ancientarcana.AncientArcana;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

public class ModDamageTypes {
    public static final ResourceKey<DamageType> ANCIENT_MAGIC = ResourceKey.create(
            Registries.DAMAGE_TYPE, AncientArcana.id("ancient_magic")
    );

    public static final ResourceKey<DamageType> DISINTEGRATION = ResourceKey.create(
            Registries.DAMAGE_TYPE, AncientArcana.id("disintegration")
    );
}
