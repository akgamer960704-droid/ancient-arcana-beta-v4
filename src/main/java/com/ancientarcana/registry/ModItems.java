package com.ancientarcana.registry;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.item.AncientGrimoireItem;
import com.ancientarcana.item.AncientManaUpgradeOrbItem;
import com.ancientarcana.item.AncientOrbItem;
import com.ancientarcana.item.AncientSpellBookItem;
import com.ancientarcana.item.MythicInkItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AncientArcana.MOD_ID);

    public static final RegistryObject<Item> ANCIENT_GRIMOIRE = ITEMS.register(
            "ancient_grimoire",
            () -> new AncientGrimoireItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant())
    );

    public static final RegistryObject<Item> ANCIENT_SPELL_BOOK = ITEMS.register(
            "ancient_spell_book",
            AncientSpellBookItem::new
    );

    public static final RegistryObject<Item> ANCIENT_ORB = ITEMS.register(
            "ancient_orb",
            () -> new AncientOrbItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant())
    );

    public static final RegistryObject<Item> ANCIENT_MANA_UPGRADE_ORB = ITEMS.register(
            "ancient_mana_upgrade_orb",
            () -> new AncientManaUpgradeOrbItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant())
    );

    public static final RegistryObject<Item> MYTHIC_INK = ITEMS.register(
            "mythic_ink",
            () -> new MythicInkItem(new Item.Properties().stacksTo(64).rarity(Rarity.EPIC).fireResistant())
    );

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
