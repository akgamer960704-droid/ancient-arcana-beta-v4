package com.ancientarcana.registry;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.forgemaster.ForgemasterMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, AncientArcana.MOD_ID);

    public static final RegistryObject<MenuType<ForgemasterMenu>> FORGEMASTER_MENU =
            MENUS.register("forgemaster_menu", () -> IForgeMenuType.create(ForgemasterMenu::new));

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
    }
}
