package com.ancientarcana.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Renders a diagonal split icon (upper-left triangle from Spell A, lower-right triangle from Spell B)
 * separated by a glowing antique gold seam for Fused Ancient Spells.
 */
public class ClientSplitIconRenderer {

    public static void renderSplitSpellIcon(
            GuiGraphics graphics,
            ResourceLocation firstIcon,
            ResourceLocation secondIcon,
            int x,
            int y,
            int width,
            int height) {
        Matrix4f matrix = graphics.pose().last().pose();
        float x0 = x;
        float y0 = y;
        float x1 = x + width;
        float y1 = y + height;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();

        if (firstIcon != null) {
            RenderSystem.setShaderTexture(0, firstIcon);
            buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX);
            buffer.vertex(matrix, x0, y0, 0).uv(0.0F, 0.0F).endVertex();
            buffer.vertex(matrix, x0, y1, 0).uv(0.0F, 1.0F).endVertex();
            buffer.vertex(matrix, x1, y0, 0).uv(1.0F, 0.0F).endVertex();
            tesselator.end();
        }

        if (secondIcon != null) {
            RenderSystem.setShaderTexture(0, secondIcon);
            buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX);
            buffer.vertex(matrix, x1, y0, 0).uv(1.0F, 0.0F).endVertex();
            buffer.vertex(matrix, x0, y1, 0).uv(0.0F, 1.0F).endVertex();
            buffer.vertex(matrix, x1, y1, 0).uv(1.0F, 1.0F).endVertex();
            tesselator.end();
        }

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        float thickness = Math.max(0.9F, width * 0.06F);
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        buffer.vertex(matrix, x1 - thickness, y0, 0).color(235, 198, 88, 255).endVertex();
        buffer.vertex(matrix, x0, y1 - thickness, 0).color(212, 175, 55, 255).endVertex();
        buffer.vertex(matrix, x0 + thickness, y1, 0).color(255, 232, 148, 255).endVertex();
        buffer.vertex(matrix, x1, y0 + thickness, 0).color(235, 198, 88, 255).endVertex();
        tesselator.end();

        RenderSystem.disableBlend();
    }
}
