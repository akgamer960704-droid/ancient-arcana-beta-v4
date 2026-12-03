package com.ancientarcana.client.renderer;

import com.ancientarcana.client.model.DisintegrationCircleModel;
import com.ancientarcana.entity.DisintegrationCircleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Fullbright translucent-emissive GeckoLib renderer for Disintegration.
 * Keeps crisp crimson-red, antique-gold, and white glow in both bright daylight and night
 * without frustum-culling the towering 15-block column.
 */
public class DisintegrationCircleRenderer extends GeoEntityRenderer<DisintegrationCircleEntity> {

    public DisintegrationCircleRenderer(EntityRendererProvider.Context context) {
        super(context, new DisintegrationCircleModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(DisintegrationCircleEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public RenderType getRenderType(
            DisintegrationCircleEntity animatable,
            ResourceLocation texture,
            @Nullable MultiBufferSource bufferSource,
            float partialTick) {
        return RenderType.entityTranslucentEmissive(texture);
    }

    @Override
    public void render(
            DisintegrationCircleEntity entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, LightTexture.FULL_BRIGHT);
    }
}
