package com.ancientarcana.client.gui;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.client.ClientAncientState;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Themed HD Ancient Forgemaster HUD loading bar (top-right corner).
 * Matches the sculpted stone, royal indigo, antique gold & ruby aesthetic of the Forgemaster GUI,
 * showing the live diagonal split icon inside the left medallion socket, title/countdown in the header,
 * and a smooth cyan-to-gold arcane progress bar in the recessed lower trough.
 */
public class ForgemasterHudOverlay implements IGuiOverlay {
    public static final ForgemasterHudOverlay INSTANCE = new ForgemasterHudOverlay();

    private static final ResourceLocation HUD_BG = AncientArcana.id("textures/gui/forgemaster_hud.png");
    private static final int HUD_W = 200;
    private static final int HUD_H = 50;

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        if (!ClientAncientState.shouldShowForgeHud()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }

        boolean ready = ClientAncientState.isForgeReadyToClaim();
        int total = ClientAncientState.getForgeTotalTicks();
        int remaining = ClientAncientState.getForgeTicksRemaining();
        float progress = ready ? 1.0F : Mth.clamp(1.0F - (remaining / (float) total), 0.0F, 1.0F);
        int secondsLeft = (int) Math.ceil(remaining / 20.0D);

        int x = screenWidth - HUD_W - 10;
        int y = 10;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        // 1. Sculpted HD HUD frame (2048x512 -> 200x50 exact 4:1 ratio)
        graphics.blit(HUD_BG, x, y, 0, 0, HUD_W, HUD_H, HUD_W, HUD_H);

        // 2. Live split spell icon inside left circular medallion socket (17, 16, 18x18)
        ResourceLocation iconA = ClientAncientState.getForgeFirstIcon();
        ResourceLocation iconB = ClientAncientState.getForgeSecondIcon();
        if (iconA != null && iconB != null) {
            ClientSplitIconRenderer.renderSplitSpellIcon(graphics, iconA, iconB, x + 17, y + 16, 18, 18);
        }

        // 3. Header strip text (x=54..191, y=12..26)
        String rawLabel = ClientAncientState.getForgeLabel();
        String prefix = ready ? "Ready: " : "Forging: ";
        String timeText = ready ? "CLAIM" : String.format("%d:%02d", secondsLeft / 60, secondsLeft % 60);
        int timeW = mc.font.width(timeText);
        int maxTitleW = 128 - timeW;
        String displayTitle = mc.font.plainSubstrByWidth(prefix + (rawLabel.isEmpty() ? "Fused Spell" : rawLabel), Math.max(24, maxTitleW));

        graphics.drawString(mc.font, displayTitle, x + 58, y + 15, ready ? 0xFFE680 : 0xF4D57A, true);
        graphics.drawString(mc.font, timeText, x + 188 - timeW, y + 15, ready ? 0x80F8FF : 0x67E8F9, true);

        // 4. Glowing cyan-to-gold arcane progress bar inside lower trough (58, 28, 126x7)
        int trackX = x + 58;
        int trackY = y + 28;
        int trackW = 126;
        int trackH = 7;
        int fillW = Math.round(trackW * progress);
        if (fillW > 0) {
            // Segmented cyan -> royal gold horizontal gradient
            int segs = Math.max(1, Math.min(24, fillW / 3));
            for (int i = 0; i < segs; i++) {
                int sx0 = trackX + (fillW * i) / segs;
                int sx1 = trackX + (fillW * (i + 1)) / segs;
                float t = (segs <= 1) ? 1.0F : (i / (float) (segs - 1));
                int r = (int) Mth.lerp(t, 72.0F, 244.0F);
                int g = (int) Mth.lerp(t, 204.0F, 198.0F);
                int b = (int) Mth.lerp(t, 255.0F, 72.0F);
                int col = 0xFF000000 | (r << 16) | (g << 8) | b;
                graphics.fill(sx0, trackY, sx1, trackY + trackH, col);
            }
            // Crisp top specular highlight strip
            graphics.fill(trackX, trackY, trackX + fillW, trackY + 2, 0x88FFFFFF);
            // Leading energy spark on active fill edge
            if (!ready && fillW >= 2) {
                graphics.fill(trackX + fillW - 2, trackY - 1, trackX + fillW + 1, trackY + trackH + 1, 0xEEFFFFFF);
            }
        }

        RenderSystem.disableBlend();
    }
}
