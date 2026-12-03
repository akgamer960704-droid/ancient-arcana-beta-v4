package com.ancientarcana.client.model;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.entity.AncientGrimoireEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AncientGrimoireModel extends GeoModel<AncientGrimoireEntity> {
    private static final ResourceLocation MODEL = AncientArcana.id("geo/ancient_grimoire.geo.json");
    private static final ResourceLocation TEXTURE = AncientArcana.id("textures/entity/ancient_grimoire_entity.png");
    private static final ResourceLocation ANIMATION = AncientArcana.id("animations/ancient_grimoire.animation.json");

    @Override
    public ResourceLocation getModelResource(AncientGrimoireEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(AncientGrimoireEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(AncientGrimoireEntity animatable) {
        return ANIMATION;
    }
}
