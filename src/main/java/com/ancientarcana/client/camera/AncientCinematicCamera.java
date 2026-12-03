package com.ancientarcana.client.camera;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Native opt-in cinematic camera controller (automatic F1 HUD hide + clean restore).
 * Uses a single continuous quintic-blended camera path with frame-damped interpolation so there
 * are zero sudden cuts or snaps:
 * - Entry: glides smoothly out from behind the casting player toward the emerging 5x5 ground seal.
 * - Mid-ritual: sweeps in a wide ascending orbit around the 6-pillar chain cage.
 * - End of chant (~72%..100%): curves smoothly directly BEHIND and slightly above the player,
 *   framing both the player and the entire 15.5-block tall Disintegration spire in full view.
 * - Impact: continues seamlessly from the behind-player frame with a brief impact shake and gentle pullback.
 */
public class AncientCinematicCamera {
    private static boolean active = false;
    private static int targetEntityId = -1;
    private static int totalTicks = 640;
    private static int elapsedTicks = 0;
    private static boolean impactPhase = false;
    private static int impactTicks = 0;
    private static boolean savedHideGui = false;
    private static boolean savedHudStateValid = false;

    private static Vec3 cachedTargetBase = null;
    private static Vec3 smoothedCamPos = null;
    private static Vec3 smoothedLookAt = null;
    private static long lastFrameNanos = 0L;

    public static void start(int targetId, int durationTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (!savedHudStateValid) {
            savedHideGui = mc.options.hideGui;
            savedHudStateValid = true;
        }
        mc.options.hideGui = true;
        active = true;
        targetEntityId = targetId;
        totalTicks = Math.max(20, durationTicks);
        elapsedTicks = 0;
        impactPhase = false;
        impactTicks = 0;
        cachedTargetBase = null;
        smoothedCamPos = null;
        smoothedLookAt = null;
        lastFrameNanos = System.nanoTime();
    }

    public static void triggerImpact() {
        if (!active) {
            return;
        }
        impactPhase = true;
        impactTicks = 0;
    }

    public static void stop() {
        Minecraft mc = Minecraft.getInstance();
        if (savedHudStateValid) {
            mc.options.hideGui = savedHideGui;
            savedHudStateValid = false;
        }
        active = false;
        targetEntityId = -1;
        elapsedTicks = 0;
        impactPhase = false;
        impactTicks = 0;
        cachedTargetBase = null;
        smoothedCamPos = null;
        smoothedLookAt = null;
    }

    public static boolean isActive() {
        return active;
    }

    public static void tick() {
        if (!active) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !mc.player.isAlive()) {
            stop();
            return;
        }
        if (impactPhase) {
            impactTicks++;
            if (impactTicks >= 64) { // 3.2s impact showcase finishes -> cleanly restore camera & HUD
                stop();
            }
        } else {
            elapsedTicks++;
            if (elapsedTicks > totalTicks + 80) {
                stop();
            }
        }
    }

    private static double smootherstep(double edge0, double edge1, double x) {
        double t = Mth.clamp((x - edge0) / (edge1 - edge0), 0.0D, 1.0D);
        return t * t * t * (t * (t * 6.0D - 15.0D) + 10.0D);
    }

    public record CameraTransform(Vec3 position, float yRot, float xRot) {}

    public static CameraTransform computeTransform(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Entity player = mc.player;
        if (player == null || mc.level == null) {
            return null;
        }

        Vec3 casterFeet = player.getPosition(partialTick);
        Entity target = targetEntityId >= 0 ? mc.level.getEntity(targetEntityId) : null;
        if (target != null && !target.isRemoved()) {
            cachedTargetBase = target.getPosition(partialTick);
        }
        Vec3 targetBase = cachedTargetBase != null
                ? cachedTargetBase
                : casterFeet.add(player.getViewVector(partialTick).multiply(1.0D, 0.0D, 1.0D).normalize().scale(8.0D));

        double dx = targetBase.x - casterFeet.x;
        double dz = targetBase.z - casterFeet.z;
        double horizDist = Math.hypot(dx, dz);
        Vec3 fwd;
        if (horizDist > 0.05D) {
            fwd = new Vec3(dx / horizDist, 0.0D, dz / horizDist);
        } else {
            Vec3 lookFlat = player.getViewVector(partialTick).multiply(1.0D, 0.0D, 1.0D);
            fwd = lookFlat.lengthSqr() > 1.0E-4D ? lookFlat.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
            horizDist = 8.0D;
        }
        Vec3 behind = fwd.scale(-1.0D);
        Vec3 right = new Vec3(-fwd.z, 0.0D, fwd.x);
        double baseAngle = Math.atan2(behind.z, behind.x);

        // Verified hero framing behind the casting player so BOTH player (feet to head)
        // AND the entire 15.5-block tall Disintegration spire fit cleanly inside the viewport!
        double backDist = Mth.clamp(18.0D - horizDist, 7.0D, 12.5D);
        Vec3 heroPos = casterFeet
                .add(behind.scale(backDist))
                .add(right.scale(1.45D))
                .add(0.0D, 2.45D, 0.0D);
        Vec3 heroLook = targetBase.add(0.0D, 5.4D, 0.0D);

        Vec3 desiredPos;
        Vec3 desiredLook;
        Vec3 shakeOffset = Vec3.ZERO;

        if (impactPhase) {
            double it = Mth.clamp((impactTicks + partialTick) / 62.0D, 0.0D, 1.0D);
            // Continues seamlessly from the exact end-of-chant behind-player hero pose with a smooth pullback
            double pull = 0.6D + smootherstep(0.0D, 1.0D, it) * 2.2D;
            desiredPos = heroPos
                    .add(behind.scale(pull))
                    .add(0.0D, smootherstep(0.0D, 1.0D, it) * 0.65D, 0.0D);
            desiredLook = heroLook.add(0.0D, -smootherstep(0.0D, 1.0D, it) * 0.9D, 0.0D);

            // Crisp heavy-impact shockwave shake right when the bang lands (first ~0.55s)
            double shakeFade = Math.max(0.0D, 1.0D - ((impactTicks + partialTick) / 11.0D));
            if (shakeFade > 0.0D) {
                double phase = (impactTicks + partialTick) * 3.6D;
                double amp = 0.24D * shakeFade * shakeFade;
                shakeOffset = right.scale(Math.sin(phase) * amp)
                        .add(0.0D, Math.cos(phase * 1.35D) * amp * 0.75D, 0.0D);
            }
        } else {
            double p = Mth.clamp((elapsedTicks + partialTick) / (double) totalTicks, 0.0D, 1.0D);

            // Continuous full 360-degree sweep around the target returning smoothly onto the caster's side
            double orbitT = smootherstep(0.0D, 0.86D, p);
            double ang = baseAngle - 0.35D + orbitT * (Math.PI * 2.0D + 0.35D);
            double orbitRadius = 6.8D + 2.4D * Math.sin(orbitT * Math.PI);
            double orbitHeight = 2.4D + 5.6D * Math.sin(orbitT * Math.PI);

            Vec3 orbitPos = targetBase.add(Math.cos(ang) * orbitRadius, orbitHeight, Math.sin(ang) * orbitRadius);
            Vec3 orbitLook = targetBase.add(0.0D, 2.2D + 3.4D * Math.sin(orbitT * Math.PI), 0.0D);

            // Smooth entry from just behind the player's shoulder
            Vec3 startPos = casterFeet.add(behind.scale(3.6D)).add(right.scale(1.4D)).add(0.0D, 2.0D, 0.0D);
            Vec3 startLook = casterFeet.add(0.0D, 1.5D, 0.0D).lerp(targetBase.add(0.0D, 1.4D, 0.0D), 0.65D);

            // End-of-chant behind-player hero pose with slow tension drift during the spell-name shout
            double endDrift = smootherstep(0.84D, 1.0D, p) * 0.6D;
            Vec3 endPos = heroPos.add(behind.scale(endDrift));
            Vec3 endLook = heroLook;

            double wStart = 1.0D - smootherstep(0.0D, 0.24D, p);
            double wEnd = smootherstep(0.66D, 0.88D, p);
            double wOrbit = Math.max(0.0D, 1.0D - wStart - wEnd);
            double wSum = Math.max(1.0E-5D, wStart + wOrbit + wEnd);

            desiredPos = startPos.scale(wStart / wSum)
                    .add(orbitPos.scale(wOrbit / wSum))
                    .add(endPos.scale(wEnd / wSum));
            desiredLook = startLook.scale(wStart / wSum)
                    .add(orbitLook.scale(wOrbit / wSum))
                    .add(endLook.scale(wEnd / wSum));
        }

        // Frame-rate-independent exponential smoothing for silky transitions with zero stutter or snap
        long now = System.nanoTime();
        double dt = lastFrameNanos > 0L ? Mth.clamp((now - lastFrameNanos) / 1.0E9D, 0.001D, 0.1D) : 0.016D;
        lastFrameNanos = now;
        double blend = 1.0D - Math.exp(-7.5D * dt);

        if (smoothedCamPos == null || smoothedLookAt == null) {
            smoothedCamPos = desiredPos;
            smoothedLookAt = desiredLook;
        } else {
            smoothedCamPos = smoothedCamPos.lerp(desiredPos, blend);
            smoothedLookAt = smoothedLookAt.lerp(desiredLook, blend);
        }

        Vec3 finalCamPos = smoothedCamPos.add(shakeOffset);
        Vec3 dir = smoothedLookAt.subtract(finalCamPos).normalize();
        float yaw = (float) (Mth.atan2(dir.z, dir.x) * (180.0D / Math.PI)) - 90.0F;
        float pitch = (float) (-(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * (180.0D / Math.PI)));
        return new CameraTransform(finalCamPos, yaw, pitch);
    }
}
