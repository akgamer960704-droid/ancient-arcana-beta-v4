package com.ancientarcana.client.gui;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.spell.IFusedSpellInfo;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Generates and caches real diagonal split-icon DynamicTextures for Fused Ancient Spells.
 * Returning a genuine registered ResourceLocation from AbstractSpell#getSpellIconResource()
 * guarantees the split icon appears everywhere automatically: Inscription Table slots,
 * Ancient Spellbook UI, bottom-left Spell Bar HUD, Recast bar, and Spell Wheel.
 */
public class FusedDynamicIconManager {
    private static final int ICON_SIZE = 64;
    // NativeImage uses ABGR byte order (0xAABBGGRR):
    // Antique gold seam (R=235, G=198, B=88) & bright gold edge highlight (R=255, G=232, B=148)
    private static final int SEAM_GOLD_ABGR = 0xFF58C6EB;
    private static final int SEAM_BRIGHT_ABGR = 0xFF94E8FF;

    private static final Map<String, ResourceLocation> CACHE = new ConcurrentHashMap<>();

    @Nullable
    public static ResourceLocation getOrCreateSplitIcon(IFusedSpellInfo fused) {
        ResourceLocation iconA = fused.getFirstSpellIcon();
        ResourceLocation iconB = fused.getSecondSpellIcon();
        if (iconA == null) {
            return iconB;
        }
        if (iconB == null || iconA.equals(iconB)) {
            return iconA;
        }

        String cacheKey = iconA + "|" + iconB;
        ResourceLocation cached = CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        // DynamicTexture registration must happen on the render thread
        if (!RenderSystem.isOnRenderThread()) {
            return iconA;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getResourceManager() == null || mc.getTextureManager() == null) {
            return iconA;
        }

        NativeImage imgA = loadImage(mc, iconA);
        NativeImage imgB = loadImage(mc, iconB);
        if (imgA == null || imgB == null) {
            if (imgA != null) imgA.close();
            if (imgB != null) imgB.close();
            return iconA;
        }

        try {
            NativeImage composed = new NativeImage(NativeImage.Format.RGBA, ICON_SIZE, ICON_SIZE, true);
            int wA = Math.max(1, imgA.getWidth());
            int hA = Math.max(1, imgA.getHeight());
            int wB = Math.max(1, imgB.getWidth());
            int hB = Math.max(1, imgB.getHeight());

            for (int y = 0; y < ICON_SIZE; y++) {
                int syA = (y * hA) / ICON_SIZE;
                int syB = (y * hB) / ICON_SIZE;
                for (int x = 0; x < ICON_SIZE; x++) {
                    int sxA = (x * wA) / ICON_SIZE;
                    int sxB = (x * wB) / ICON_SIZE;

                    int pA = imgA.getPixelRGBA(sxA, syA);
                    int pB = imgB.getPixelRGBA(sxB, syB);
                    int diag = (x + y) - (ICON_SIZE - 1);

                    if (Math.abs(diag) <= 1) {
                        // Draw crisp diagonal gold seam wherever either spell icon has visible pixels
                        int alphaA = (pA >>> 24) & 0xFF;
                        int alphaB = (pB >>> 24) & 0xFF;
                        if (alphaA > 20 || alphaB > 20) {
                            composed.setPixelRGBA(x, y, diag == 0 ? SEAM_BRIGHT_ABGR : SEAM_GOLD_ABGR);
                        } else {
                            composed.setPixelRGBA(x, y, 0);
                        }
                    } else if (diag < 0) {
                        // Upper-left triangle: First Spell
                        composed.setPixelRGBA(x, y, pA);
                    } else {
                        // Lower-right triangle: Second Spell
                        composed.setPixelRGBA(x, y, pB);
                    }
                }
            }

            String safeHash = Integer.toHexString(cacheKey.hashCode());
            ResourceLocation dynLoc = AncientArcana.id("dynamic/fused_icon_" + safeHash);
            mc.getTextureManager().register(dynLoc, new DynamicTexture(composed));
            CACHE.put(cacheKey, dynLoc);
            return dynLoc;
        } catch (Throwable t) {
            return iconA;
        } finally {
            imgA.close();
            imgB.close();
        }
    }

    @Nullable
    private static NativeImage loadImage(Minecraft mc, ResourceLocation loc) {
        try {
            Optional<Resource> res = mc.getResourceManager().getResource(loc);
            if (res.isEmpty()) {
                return null;
            }
            try (InputStream in = res.get().open()) {
                return NativeImage.read(in);
            }
        } catch (Throwable t) {
            return null;
        }
    }

    public static void clearCache() {
        CACHE.clear();
    }
}
