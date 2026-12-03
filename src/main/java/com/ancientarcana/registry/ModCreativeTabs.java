package com.ancientarcana.registry;

import com.ancientarcana.AncientArcana;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AncientArcana.MOD_ID);

    public static final RegistryObject<CreativeModeTab> ANCIENT_ARCANA_TAB = CREATIVE_TABS.register(
            "ancient_arcana_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.ancient_arcana"))
                    .icon(() -> new ItemStack(ModItems.ANCIENT_GRIMOIRE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.ANCIENT_GRIMOIRE.get());
                        output.accept(ModItems.ANCIENT_SPELL_BOOK.get());
                        output.accept(ModItems.ANCIENT_ORB.get());
                        output.accept(ModItems.ANCIENT_MANA_UPGRADE_ORB.get());
                        output.accept(ModItems.MYTHIC_INK.get());
                    })
                    .build()
    );

    public static void register(IEventBus eventBus) {
        CREATIVE_TABS.register(eventBus);
    }
}
