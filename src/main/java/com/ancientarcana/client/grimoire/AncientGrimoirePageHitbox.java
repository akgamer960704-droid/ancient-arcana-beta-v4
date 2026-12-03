package com.ancientarcana.client.grimoire;

import com.ancientarcana.entity.AncientGrimoireEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stores exact live world-space 2D-to-3D page frames captured directly from GeckoLib's
 * animated 'left_pages' and 'right_pages' bones so crosshair raycasts hit the full-page
 * spell entry (Pages 1..19 & Page 20) and bottom corner page turns accurately.
 */
public class AncientGrimoirePageHitbox {
    public static final float PAGE_HALF_W = 50.0F;
    public static final float PAGE_HALF_H = 70.5F;
    public static final float PAGE_SCALE = 0.0061F;

    public enum HitType {
        NONE,
        PAGE_BODY,
        SPELL,
        CORNER_PREV,
        CORNER_NEXT
    }

    public record PagePlane(Vec3 origin, Vec3 rightAxis, Vec3 downAxis, Vec3 normal) {}

    public record PageHit(
            int entityId,
            HitType type,
            boolean isRightPage,
            int pageNumber,
            double distance) {
        public static final PageHit EMPTY = new PageHit(-1, HitType.NONE, false, -1, Double.MAX_VALUE);
    }

    private static final Map<Integer, PagePlane> LEFT_PLANES = new ConcurrentHashMap<>();
    private static final Map<Integer, PagePlane> RIGHT_PLANES = new ConcurrentHashMap<>();

    public static void updatePlane(int entityId, boolean isRightPage, Matrix4f worldPageMatrix) {
        Vec3 o = transformPoint(worldPageMatrix, 0.0F, 0.0F, 0.0F);
        Vec3 r = transformPoint(worldPageMatrix, 1.0F, 0.0F, 0.0F).subtract(o);
        Vec3 d = transformPoint(worldPageMatrix, 0.0F, 1.0F, 0.0F).subtract(o);
        // Normalize r & d BEFORE cross product (PAGE_SCALE^2 = 3.7e-5 < Vec3.normalize's 1e-4 threshold)
        Vec3 rUnit = r.normalize();
        Vec3 dUnit = d.normalize();
        Vec3 n = rUnit.cross(dUnit).normalize();
        if (n.lengthSqr() < 0.5D) {
            return;
        }
        PagePlane plane = new PagePlane(o, r, d, n);
        if (isRightPage) {
            RIGHT_PLANES.put(entityId, plane);
        } else {
            LEFT_PLANES.put(entityId, plane);
        }
    }

    public static void removeEntity(int entityId) {
        LEFT_PLANES.remove(entityId);
        RIGHT_PLANES.remove(entityId);
    }

    public static void clearAll() {
        LEFT_PLANES.clear();
        RIGHT_PLANES.clear();
    }

    public static PageHit raycast(AncientGrimoireEntity grimoire, Vec3 eyePos, Vec3 lookDir, double maxDist) {
        if (grimoire.getBookState() != AncientGrimoireEntity.STATE_OPEN) {
            return PageHit.EMPTY;
        }
        int spread = grimoire.getSpreadIndex();
        int maxSpread = grimoire.getMaxSpreadIndex();
        int leftPageNum = spread * 2 + 1;
        int rightPageNum = spread * 2 + 2;

        PageHit best = PageHit.EMPTY;
        PagePlane left = LEFT_PLANES.get(grimoire.getId());
        if (left != null) {
            PageHit hit = intersectPlane(grimoire.getId(), false, leftPageNum, spread > 0, false, left, eyePos, lookDir, maxDist);
            if (hit.type() != HitType.NONE && hit.distance() < best.distance()) {
                best = hit;
            }
        }
        PagePlane right = RIGHT_PLANES.get(grimoire.getId());
        if (right != null) {
            PageHit hit = intersectPlane(grimoire.getId(), true, rightPageNum, false, spread < maxSpread, right, eyePos, lookDir, maxDist);
            if (hit.type() != HitType.NONE && hit.distance() < best.distance()) {
                best = hit;
            }
        }
        return best;
    }

    private static PageHit intersectPlane(
            int entityId,
            boolean isRightPage,
            int pageNumber,
            boolean canTurnPrev,
            boolean canTurnNext,
            PagePlane plane,
            Vec3 eyePos,
            Vec3 lookDir,
            double maxDist) {
        double denom = lookDir.dot(plane.normal());
        if (Math.abs(denom) < 1.0E-5D) {
            return PageHit.EMPTY;
        }
        double t = plane.origin().subtract(eyePos).dot(plane.normal()) / denom;
        if (t <= 0.05D || t > maxDist) {
            return PageHit.EMPTY;
        }

        Vec3 hitPoint = eyePos.add(lookDir.scale(t));
        Vec3 delta = hitPoint.subtract(plane.origin());

        double rLenSq = plane.rightAxis().lengthSqr();
        double dLenSq = plane.downAxis().lengthSqr();
        if (rLenSq < 1.0E-9D || dLenSq < 1.0E-9D) {
            return PageHit.EMPTY;
        }

        double px = delta.dot(plane.rightAxis()) / rLenSq;
        double py = delta.dot(plane.downAxis()) / dLenSq;

        if (Math.abs(px) > PAGE_HALF_W + 4.0D || Math.abs(py) > PAGE_HALF_H + 4.0D) {
            return PageHit.EMPTY;
        }

        // Bottom outer corners for page turning (below the action cartouche)
        if (!isRightPage && canTurnPrev && px <= -22.0D && py >= 52.0D) {
            return new PageHit(entityId, HitType.CORNER_PREV, false, pageNumber, t);
        }
        if (isRightPage && canTurnNext && px >= 22.0D && py >= 52.0D) {
            return new PageHit(entityId, HitType.CORNER_NEXT, true, pageNumber, t);
        }

        // Full-page interactive spell zone (covers title, medallion, stats, description, and action cartouche)
        if (AncientGrimoireEntity.resolveSpellForPage(pageNumber) != null
                && Math.abs(px) <= 44.0D && py >= -58.0D && py <= 54.0D) {
            return new PageHit(entityId, HitType.SPELL, isRightPage, pageNumber, t);
        }

        return new PageHit(entityId, HitType.PAGE_BODY, isRightPage, pageNumber, t);
    }

    private static Vec3 transformPoint(Matrix4f m, float x, float y, float z) {
        Vector4f v = new Vector4f(x, y, z, 1.0F);
        m.transform(v);
        return new Vec3(v.x, v.y, v.z);
    }

    @Nullable
    public static PagePlane getPlane(int entityId, boolean isRightPage) {
        return isRightPage ? RIGHT_PLANES.get(entityId) : LEFT_PLANES.get(entityId);
    }
}
