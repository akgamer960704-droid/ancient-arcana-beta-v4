package com.ancientarcana.registry;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.entity.AncientGrimoireEntity;
import com.ancientarcana.entity.DisintegrationCircleEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AncientArcana.MOD_ID);

    public static final RegistryObject<EntityType<DisintegrationCircleEntity>> DISINTEGRATION_CIRCLE =
            ENTITIES.register("disintegration_circle", () ->
                    EntityType.Builder.<DisintegrationCircleEntity>of(DisintegrationCircleEntity::new, MobCategory.MISC)
                            .sized(5.0F, 0.2F)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .fireImmune()
                            .build(AncientArcana.id("disintegration_circle").toString())
            );

    public static final RegistryObject<EntityType<AncientGrimoireEntity>> ANCIENT_GRIMOIRE =
            ENTITIES.register("ancient_grimoire", () ->
                    EntityType.Builder.<AncientGrimoireEntity>of(AncientGrimoireEntity::new, MobCategory.MISC)
                            .sized(0.95F, 0.85F)
                            .clientTrackingRange(48)
                            .updateInterval(2)
                            .fireImmune()
                            .build(AncientArcana.id("ancient_grimoire").toString())
            );

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }
}
