package com.ancientarcana.client.model;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.entity.DisintegrationCircleEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DisintegrationCircleModel extends GeoModel<DisintegrationCircleEntity> {
    private static final ResourceLocation MODEL = AncientArcana.id("geo/disintegration.geo.json");
    private static final ResourceLocation TEXTURE = AncientArcana.id("textures/entity/disintegration.png");
    private static final ResourceLocation ANIMATION = AncientArcana.id("animations/disintegration.animation.json");

    @Override
    public ResourceLocation getModelResource(DisintegrationCircleEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(DisintegrationCircleEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(DisintegrationCircleEntity animatable) {
        return ANIMATION;
    }
}
