package com.ancientarcana.registry;

import com.ancientarcana.AncientArcana;
import io.redspace.ironsspellbooks.fluids.NoopFluid;
import io.redspace.ironsspellbooks.fluids.SimpleClientFluidType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Consumer;
import java.util.function.Supplier;

public class ModFluids {
    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(ForgeRegistries.FLUIDS, AncientArcana.MOD_ID);
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, AncientArcana.MOD_ID);

    /**
     * Uses SimpleClientFluidType pointing directly to our custom 20-frame animated
     * textures/block/mythic_ink.png (predominantly deep maroon with antique gold & royal-blue shimmer),
     * matching Iron's Spells' blood & timeless_slurry cauldron fluid pipeline.
     */
    public static final RegistryObject<FluidType> MYTHIC_INK_TYPE = FLUID_TYPES.register("mythic_ink", () ->
            new FluidType(FluidType.Properties.create()
                    .descriptionId("item.ancient_arcana.mythic_ink")
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BOTTLE_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BOTTLE_EMPTY)
                    .lightLevel(6)) {
                @Override
                public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                    consumer.accept(new SimpleClientFluidType(AncientArcana.id("block/mythic_ink")));
                }
            }
    );

    public static final RegistryObject<NoopFluid> MYTHIC_INK = registerNoop("mythic_ink", MYTHIC_INK_TYPE);

    private static RegistryObject<NoopFluid> registerNoop(String name, Supplier<FluidType> fluidType) {
        return FLUIDS.register(name, () -> {
            ForgeFlowingFluid.Properties properties = new ForgeFlowingFluid.Properties(
                    fluidType,
                    () -> ModFluids.MYTHIC_INK.get(),
                    () -> ModFluids.MYTHIC_INK.get()
            ).bucket(() -> Items.GLASS_BOTTLE);
            return new NoopFluid(properties);
        });
    }

    public static void register(IEventBus eventBus) {
        FLUID_TYPES.register(eventBus);
        FLUIDS.register(eventBus);
    }
}
