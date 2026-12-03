package com.ancientarcana.mixin;

import com.ancientarcana.client.camera.AncientCinematicCamera;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CinematicCameraMixin {

    @Shadow
    private boolean detached;

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Inject(method = "setup", at = @At("TAIL"))
    private void ancientArcana$applyCinematicCamera(
            BlockGetter level, Entity entity, boolean detached, boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
        if (!AncientCinematicCamera.isActive()) {
            return;
        }
        AncientCinematicCamera.CameraTransform transform = AncientCinematicCamera.computeTransform(partialTick);
        if (transform != null) {
            this.detached = true;
            this.setPosition(transform.position().x, transform.position().y, transform.position().z);
            this.setRotation(transform.yRot(), transform.xRot());
        }
    }
}
