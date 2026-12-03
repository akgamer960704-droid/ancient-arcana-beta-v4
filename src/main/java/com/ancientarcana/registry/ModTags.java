package com.ancientarcana.registry;

import com.ancientarcana.AncientArcana;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class ModTags {
    public static final TagKey<Item> ANCIENT_FOCUS = TagKey.create(
            Registries.ITEM, AncientArcana.id("ancient_focus")
    );
}
