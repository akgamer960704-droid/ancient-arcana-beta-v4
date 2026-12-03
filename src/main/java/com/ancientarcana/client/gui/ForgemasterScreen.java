package com.ancientarcana.client.gui;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.forgemaster.ForgemasterMenu;
import com.ancientarcana.forgemaster.ForgemasterNetwork;
import com.ancientarcana.forgemaster.StartForgePacket;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * HD 222x252 Ancient Forgemaster Screen:
 * - Sculpted HD stone altar, antique gold trim, dual pedestals, central magic circle & wooden inventory tray
 * - Counter-rotating transparent HD rune rings + animated cyan/gold conduit sparks
 * - Shadowless crisp-ink ParchmentEditBox centered cleanly inside the unrolled parchment banner
 * - Auto-fitted lower stats/hint bar strictly constrained inside the dark indigo trough (x=61..161, y=147..155)
 * - ESC-only manual close (inventory key 'E' blocked); removing the completed scroll from the center slot force-closes
 */
public class ForgemasterScreen extends AbstractContainerScreen<ForgemasterMenu> {
    private static final ResourceLocation FORGE_BG = AncientArcana.id("textures/gui/ancient_forgemaster.png");
    private static final ResourceLocation RING_OUTER = AncientArcana.id("textures/gui/ancient_forgemaster_ring_outer.png");
    private static final ResourceLocation RING_INNER = AncientArcana.id("textures/gui/ancient_forgemaster_ring_inner.png");

    private static final int CIRCLE_CENTER_X = 111;
    private static final int CIRCLE_CENTER_Y = 85;
    private static final int BTN_X = 86;
    private static final int BTN_Y = 125;
    private static final int BTN_W = 50;
    private static final int BTN_H = 13;

    // Exact measured dark-indigo lower stats bar interior (x=61..161, y=147..155)
    private static final int STATS_X = 61;
    private static final int STATS_Y = 147;
    private static final int STATS_W = 100;
    private static final int STATS_H = 8;
    private static final float STATS_CENTER_X = 111.0F;
    private static final float STATS_CENTER_Y = 151.0F;

    private ParchmentEditBox nameBox;
    private Button forgeButton;
    private float animTicks = 0.0F;

    public ForgemasterScreen(ForgemasterMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = 222;
        this.imageHeight = 252;
    }

    @Override
    protected void init() {
        super.init();
        int x = this.leftPos;
        int y = this.topPos;

        // Crisp shadowless ink EditBox centered cleanly inside the flat parchment scroll (x=60..162, y=32..43)
        this.nameBox = new ParchmentEditBox(
                this.font,
                x + 61,
                y + 32,
                100,
                11,
                Component.translatable("gui.ancient_arcana.forgemaster.name_hint")
        );
        this.nameBox.setMaxLength(36);
        this.nameBox.setBordered(false);
        this.addRenderableWidget(this.nameBox);

        // Transparent hitbox button positioned directly over the painted ruby-flanked Forge plaque
        this.forgeButton = new StyledForgeButton(x + BTN_X, y + BTN_Y, BTN_W, BTN_H);
        this.addRenderableWidget(this.forgeButton);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // ONLY Escape (256) closes the Forgemaster GUI manually
        if (keyCode == 256) {
            this.onClose();
            return true;
        }
        if (this.nameBox.isFocused()) {
            return this.nameBox.keyPressed(keyCode, scanCode, modifiers);
        }
        // Block the inventory key ('E') from closing the Forgemaster screen
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.nameBox.tick();
        this.nameBox.setEditable(this.menu.isIdle());
        if (this.forgeButton != null) {
            this.forgeButton.active = this.menu.canStartForge();
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        boolean canStart = this.menu.canStartForge();
        boolean forging = this.menu.isForging();
        boolean ready = this.menu.isReadyToClaim();

        float speed = forging ? 2.6F : (ready ? 1.8F : (canStart ? 1.35F : 0.45F));
        this.animTicks += partialTick * speed;

        // 1. Sculpted HD Ancient Forgemaster backdrop (transparent exterior)
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.blit(FORGE_BG, x, y, 0, 0, this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);

        // 2. Counter-rotating HD magic circle overlays centered on the altar ring (111, 85)
        float ringAlpha = forging ? 0.92F : (ready ? 0.85F : (canStart ? 0.72F : 0.34F));
        renderRotatingRing(graphics, RING_OUTER, x + CIRCLE_CENTER_X, y + CIRCLE_CENTER_Y, 68, this.animTicks * 1.15F, ringAlpha);
        renderRotatingRing(graphics, RING_INNER, x + CIRCLE_CENTER_X, y + CIRCLE_CENTER_Y, 52, -this.animTicks * 1.65F, ringAlpha * 0.92F);

        // 3. Flowing cyan (left) & gold (right) energy sparks pulsing along conduits when ready or forging
        if (canStart || forging || ready) {
            renderConduitPulse(graphics, x, y, forging || ready);
        }

        // 4. Live diagonal split icon preview inside the center socket (before the real output scroll appears)
        if (!ready) {
            AbstractSpell first = this.menu.getFirstSpell();
            AbstractSpell second = this.menu.getSecondSpell();
            if (first != null && second != null && !first.equals(second)) {
                ClientSplitIconRenderer.renderSplitSpellIcon(
                        graphics,
                        first.getSpellIconResource(),
                        second.getSpellIconResource(),
                        x + 102,
                        y + 76,
                        18,
                        18
                );
            }
        }

        // 5. While forging, draw a glowing golden-cyan progress bar cleanly inside the lower dark trough
        if (forging) {
            float progress = Mth.clamp(
                    1.0F - (this.menu.getForgeTicksRemaining() / (float) this.menu.getForgeTotalTicks()),
                    0.0F, 1.0F
            );
            int barX = x + STATS_X;
            int barY = y + STATS_Y;
            int fillW = Math.round(STATS_W * progress);
            if (fillW > 0) {
                graphics.fill(barX, barY, barX + fillW, barY + STATS_H, 0x55D4AF37);
                graphics.fill(barX, barY, barX + fillW, barY + 2, 0x9967E8F9);
            }
        }

        RenderSystem.disableBlend();
    }

    private void renderRotatingRing(
            GuiGraphics graphics, ResourceLocation tex, int centerX, int centerY, int size, float angleDeg, float alpha) {
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 0.0F);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(angleDeg));
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
        graphics.blit(tex, -size / 2, -size / 2, 0, 0, size, size, size, size);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.pose().popPose();
    }

    private void renderConduitPulse(GuiGraphics graphics, int x, int y, boolean intense) {
        float phase = (this.animTicks * 0.06F) % 1.0F;
        int lx = x + 55 + Math.round(phase * 18.0F);
        int ly = y + 85;
        int alpha = intense ? 0xEE : 0xAA;
        graphics.fill(lx - 2, ly - 1, lx + 2, ly + 1, (alpha << 24) | 0x67E8F9);

        int rx = x + 167 - Math.round(phase * 18.0F);
        graphics.fill(rx - 2, ly - 1, rx + 2, ly + 1, (alpha << 24) | 0xF7C948);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Render live stats / timer / hint strictly fitted inside the dark-indigo lower bar (maxW = 92, maxScale = 0.72)
        if (this.menu.isForging()) {
            int secs = (int) Math.ceil(this.menu.getForgeTicksRemaining() / 20.0D);
            String timer = String.format("Forging... %d:%02d", secs / 60, secs % 60);
            drawCenteredFitted(graphics, timer, STATS_CENTER_X, STATS_CENTER_Y, 92.0F, 0.76F, 0xFFF4D57A, true);
        } else if (this.menu.isReadyToClaim()) {
            String claim = Component.translatable("gui.ancient_arcana.forgemaster.claim_hint").getString();
            drawCenteredFitted(graphics, claim, STATS_CENTER_X, STATS_CENTER_Y, 92.0F, 0.72F, 0xFF67E8F9, true);
        } else {
            AbstractSpell first = this.menu.getFirstSpell();
            AbstractSpell second = this.menu.getSecondSpell();
            if (first != null && second != null && !first.equals(second)) {
                int maxA = Math.max(1, first.getMaxLevel());
                int maxB = Math.max(1, second.getMaxLevel());
                int totalMana = first.getManaCost(maxA) + second.getManaCost(maxB);
                int totalCd = first.getSpellCooldown() + second.getSpellCooldown();
                String stats = totalMana + " MP | " + Utils.timeFromTicks(totalCd, 1);
                drawCenteredFitted(graphics, stats, STATS_CENTER_X, STATS_CENTER_Y, 92.0F, 0.78F, 0xFF67E8F9, true);
            } else {
                String hint = Component.translatable("gui.ancient_arcana.forgemaster.place_scrolls").getString();
                drawCenteredFitted(graphics, hint, STATS_CENTER_X, STATS_CENTER_Y, 92.0F, 0.70F, 0xFFB8C0E8, true);
            }
        }
    }

    private void drawCenteredFitted(
            GuiGraphics graphics,
            String text,
            float centerX,
            float centerY,
            float maxWidth,
            float maxScale,
            int color,
            boolean shadow) {
        int rawW = Math.max(1, this.font.width(text));
        float scale = Math.min(maxScale, maxWidth / rawW);
        graphics.pose().pushPose();
        graphics.pose().translate(centerX - (rawW * scale) * 0.5F, centerY - 3.5F * scale, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(this.font, text, 0, 0, color, shadow);
        graphics.pose().popPose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    /**
     * Custom borderless parchment EditBox that draws razor-sharp dark-espresso ink WITHOUT
     * Minecraft's muddy default drop shadow, auto-fitting long names cleanly inside the scroll.
     */
    private static class ParchmentEditBox extends EditBox {
        private final Font textFont;
        private final String hintString;
        private int blinkTick = 0;

        public ParchmentEditBox(Font font, int x, int y, int width, int height, Component hint) {
            super(font, x, y, width, height, hint);
            this.textFont = font;
            this.hintString = hint.getString();
        }

        @Override
        public void tick() {
            super.tick();
            this.blinkTick++;
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            if (!this.isVisible()) {
                return;
            }
            String value = this.getValue();
            boolean focused = this.isFocused();
            float centerY = this.getY() + this.getHeight() * 0.5F;
            float maxW = this.getWidth() - 6.0F;

            // Subtle warm focus underline so the player clearly sees when the parchment box is active
            if (focused) {
                graphics.fill(this.getX() + 3, this.getY() + this.getHeight() - 1,
                        this.getX() + this.getWidth() - 3, this.getY() + this.getHeight(), 0x554A2E14);
            }

            if (value.isEmpty()) {
                if (!focused) {
                    int rawW = Math.max(1, this.textFont.width(this.hintString));
                    float scale = Math.min(0.82F, maxW / rawW);
                    float drawX = this.getX() + (this.getWidth() - rawW * scale) * 0.5F;
                    graphics.pose().pushPose();
                    graphics.pose().translate(drawX, centerY - 3.5F * scale, 0.0F);
                    graphics.pose().scale(scale, scale, 1.0F);
                    // Crisp shadowless warm-sepia hint text on parchment
                    graphics.drawString(this.textFont, this.hintString, 0, 0, 0xFF6B4C2E, false);
                    graphics.pose().popPose();
                } else if ((this.blinkTick / 6) % 2 == 0) {
                    int cx = this.getX() + this.getWidth() / 2;
                    int cy = Math.round(centerY);
                    graphics.fill(cx, cy - 4, cx + 1, cy + 4, 0xFF221208);
                }
                return;
            }

            int rawW = Math.max(1, this.textFont.width(value));
            float scale = Math.min(0.86F, maxW / rawW);
            float drawX = this.getX() + (this.getWidth() - rawW * scale) * 0.5F;
            float drawY = centerY - 3.5F * scale;

            // Highlight background when text is selected (e.g. Ctrl+A)
            String highlighted = this.getHighlighted();
            if (focused && highlighted != null && !highlighted.isEmpty()) {
                int selIdx = value.indexOf(highlighted);
                if (selIdx >= 0) {
                    float sx0 = drawX + this.textFont.width(value.substring(0, selIdx)) * scale;
                    float sx1 = sx0 + this.textFont.width(highlighted) * scale;
                    graphics.fill(Math.round(sx0) - 1, Math.round(centerY - 4.5F),
                            Math.round(sx1) + 1, Math.round(centerY + 4.5F), 0x55D4AF37);
                }
            }

            graphics.pose().pushPose();
            graphics.pose().translate(drawX, drawY, 0.0F);
            graphics.pose().scale(scale, scale, 1.0F);
            // Crisp dark-espresso ink with ZERO muddy drop shadow!
            graphics.drawString(this.textFont, value, 0, 0, 0xFF221208, false);
            graphics.pose().popPose();

            // Clean blinking ink caret at the exact cursor position
            if (focused && (this.blinkTick / 6) % 2 == 0) {
                int cursorPos = Mth.clamp(this.getCursorPosition(), 0, value.length());
                int caretX = Math.round(drawX + this.textFont.width(value.substring(0, cursorPos)) * scale);
                int cy = Math.round(centerY);
                graphics.fill(caretX, cy - 4, caretX + 1, cy + 4, 0xFF221208);
            }
        }
    }

    private class StyledForgeButton extends Button {
        public StyledForgeButton(int x, int y, int width, int height) {
            super(x, y, width, height, Component.translatable("gui.ancient_arcana.forgemaster.button"),
                    btn -> {
                        if (menu.canStartForge()) {
                            ForgemasterNetwork.sendToServer(new StartForgePacket(nameBox.getValue()));
                        }
                    },
                    DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean ready = menu.isReadyToClaim();
            boolean forging = menu.isForging();
            boolean activeReady = this.active && !forging && !ready;

            if (activeReady && this.isHoveredOrFocused()) {
                graphics.fill(this.getX() + 1, this.getY() + 1, this.getX() + this.width - 1, this.getY() + this.height - 1, 0x38F4D57A);
            } else if (forging) {
                graphics.fill(this.getX() + 1, this.getY() + 1, this.getX() + this.width - 1, this.getY() + this.height - 1, 0x3067E8F9);
            }

            Component label;
            int textColor;
            if (forging) {
                int secs = (int) Math.ceil(menu.getForgeTicksRemaining() / 20.0D);
                label = Component.literal(String.format("%d:%02d", secs / 60, secs % 60));
                textColor = 0x67E8F9;
            } else if (ready) {
                label = Component.translatable("gui.ancient_arcana.forgemaster.ready");
                textColor = 0xFFE680;
            } else {
                label = Component.translatable("gui.ancient_arcana.forgemaster.button");
                textColor = activeReady ? (this.isHoveredOrFocused() ? 0xFFF3B0 : 0xF4D57A) : 0x7A7D96;
            }
            graphics.drawCenteredString(font, label, this.getX() + this.width / 2, this.getY() + 3, textColor);
        }
    }
}
