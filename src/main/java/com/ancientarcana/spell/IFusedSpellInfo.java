package com.ancientarcana.spell;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public interface IFusedSpellInfo {
    @Nullable
    ResourceLocation getFirstSpellIcon();

    @Nullable
    ResourceLocation getSecondSpellIcon();
}
