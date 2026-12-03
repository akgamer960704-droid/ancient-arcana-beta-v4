package com.ancientarcana.client.renderer;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.client.grimoire.AncientGrimoireClientInteract;
import com.ancientarcana.client.grimoire.AncientGrimoirePageHitbox;
import com.ancientarcana.client.model.AncientGrimoireModel;
import com.ancientarcana.entity.AncientGrimoireEntity;
import com.ancientarcana.spell.IAncientSpell;
import com.ancientarcana.util.AncientSpellHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import java.util.List;
import java.util.Locale;

/**
 * GeckoLib 4 renderer for the 3D Ancient Grimoire entity (1 full illustrated spell per page):
 * - Always opens directly facing the player who placed it (180 - placedYaw).
 * - Pixel-exact coordinate mapping from the 512x720 transparent page overlays to 3D parchment space
 *   with automatic horizontal fit clamping so titles, stats, descriptions, action text, and page
 *   numbers sit dead-center inside their cartouches with zero clipping or border contact.
 * - Page 20 features an illuminated gold & crimson sanctuary frame sealed beneath corner-to-corner
 *   pencil X-chains & center padlock. While sealed, all spell details, stats, descriptions, and numbers
 *   are scrambled into jumbled Minecraft Standard Galactic Alphabet (minecraft:alt) ancient runes;
 *   once all other Ancient spells are learned, the seal breaks and everything becomes clearly readable.
 */
public class AncientGrimoireRenderer extends GeoEntityRenderer<AncientGrimoireEntity> {
    private static final float PAGE_SCALE = AncientGrimoirePageHitbox.PAGE_SCALE;

    /** Minecraft's built-in Enchanting Table / Standard Galactic Alphabet ancient glyph font. */
    private static final ResourceLocation ANCIENT_RUNE_FONT = new ResourceLocation("minecraft", "alt");

    private static final ResourceLocation PAGE_FRAME_EMPTY =
            AncientArcana.id("textures/gui/grimoire/page_frame_empty.png");
    private static final ResourceLocation PAGE_FRAME_NORMAL =
            AncientArcana.id("textures/gui/grimoire/page_frame_normal.png");
    private static final ResourceLocation PAGE_FRAME_FORGEMASTER =
            AncientArcana.id("textures/gui/grimoire/page_frame_forgemaster.png");
    private static final ResourceLocation FORGEMASTER_CHAIN_LOCK =
            AncientArcana.id("textures/gui/grimoire/forgemaster_chain_lock.png");
    private static final ResourceLocation WHITE_PIXEL =
            AncientArcana.id("textures/gui/grimoire/white_pixel.png");

    // Exact virtual Y centers mapped directly from our 512x720 page overlay PNGs
    private static final float PY_TITLE     = texY(91.0F);
    private static final float PY_SUBTITLE  = texY(136.0F);
    private static final float PY_MEDALLION = texY(272.0F);
    private static final float PY_STATS     = texY(415.0F);
    private static final float PY_DESC_MID  = texY(505.0F);
    private static final float PY_ACTION    = texY(602.0F);
    private static final float PY_PAGE_NUM  = texY(665.0F);

    private Matrix4f capturedLeftMatrix = null;
    private Matrix4f capturedRightMatrix = null;
    private Matrix4f entityToWorldMatrix = null;

    public AncientGrimoireRenderer(EntityRendererProvider.Context context) {
        super(context, new AncientGrimoireModel());
        this.shadowRadius = 0.42F;
    }

    private static float texY(float ty) {
        return ((ty / 720.0F) - 0.5F) * 141.0F;
    }

    @Override
    public RenderType getRenderType(
            AncientGrimoireEntity animatable,
            ResourceLocation texture,
            @Nullable MultiBufferSource bufferSource,
            float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public void renderCubesOfBone(
            PoseStack poseStack,
            GeoBone bone,
            VertexConsumer buffer,
            int packedLight,
            int packedOverlay,
            float red,
            float green,
            float blue,
            float alpha) {
        super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        if ("left_pages".equals(bone.getName())) {
            this.capturedLeftMatrix = new Matrix4f(poseStack.last().pose());
        } else if ("right_pages".equals(bone.getName())) {
            this.capturedRightMatrix = new Matrix4f(poseStack.last().pose());
        }
    }

    @Override
    public void render(
            AncientGrimoireEntity entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight) {
        this.capturedLeftMatrix = null;
        this.capturedRightMatrix = null;

        Matrix4f camRelativeBefore = new Matrix4f(poseStack.last().pose());
        Matrix4f invBefore = new Matrix4f(camRelativeBefore).invert();
        this.entityToWorldMatrix = new Matrix4f().translation(
                (float) Mth.lerp(partialTick, entity.xOld, entity.getX()),
                (float) Mth.lerp(partialTick, entity.yOld, entity.getY()),
                (float) Mth.lerp(partialTick, entity.zOld, entity.getZ())
        ).mul(invBefore);

        poseStack.pushPose();
        // 180 - placedYaw aligns the open Grimoire spread directly toward the player who placed it
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entity.getPlacedYaw()));
        super.render(entity, 0.0F, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();

        if (!entity.isPagesReadable()) {
            AncientGrimoirePageHitbox.removeEntity(entity.getId());
            return;
        }

        float inkAlpha = 1.0F;
        if (entity.getBookState() == AncientGrimoireEntity.STATE_DISINTEGRATING) {
            float progress = Math.min(1.0F, (entity.getStateTicks() + partialTick) / (float) AncientGrimoireEntity.DISINTEGRATE_DURATION_TICKS);
            inkAlpha = Mth.clamp(1.0F - progress * 1.15F, 0.0F, 1.0F);
        }
        if (inkAlpha <= 0.02F) {
            return;
        }

        if (this.capturedLeftMatrix != null) {
            renderPageSurface(entity, false, this.capturedLeftMatrix, bufferSource, packedLight, inkAlpha);
        }
        if (this.capturedRightMatrix != null) {
            renderPageSurface(entity, true, this.capturedRightMatrix, bufferSource, packedLight, inkAlpha);
        }
    }

    private void renderPageSurface(
            AncientGrimoireEntity entity,
            boolean isRightPage,
            Matrix4f boneCamMatrix,
            MultiBufferSource bufferSource,
            int packedLight,
            float inkAlpha) {
        Matrix4f pageMat = new Matrix4f(boneCamMatrix);
        if (isRightPage) {
            pageMat.translate(0.165F / 16.0F, 1.755F / 16.0F, 0.0F);
            pageMat.rotate(Axis.XP.rotationDegrees(90.0F));
            pageMat.scale(-PAGE_SCALE, -PAGE_SCALE, PAGE_SCALE);
        } else {
            pageMat.translate(0.165F / 16.0F, 1.645F / 16.0F, 0.0F);
            pageMat.rotate(Axis.YP.rotationDegrees(180.0F));
            pageMat.rotate(Axis.XP.rotationDegrees(-90.0F));
            pageMat.scale(-PAGE_SCALE, -PAGE_SCALE, PAGE_SCALE);
        }

        if (entity.getBookState() == AncientGrimoireEntity.STATE_OPEN && this.entityToWorldMatrix != null) {
            Matrix4f worldPageMat = new Matrix4f(this.entityToWorldMatrix).mul(pageMat);
            AncientGrimoirePageHitbox.updatePlane(entity.getId(), isRightPage, worldPageMat);
        }

        PoseStack ps = new PoseStack();
        ps.last().pose().set(pageMat);
        ps.last().normal().set(new Matrix3f(pageMat).invert().transpose());

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Font font = mc.font;
        int spread = entity.getSpreadIndex();
        int maxSpread = entity.getMaxSpreadIndex();
        int pageNumber = spread * 2 + (isRightPage ? 2 : 1);
        boolean isForgemasterPage = (pageNumber == AncientGrimoireEntity.FORGEMASTER_PAGE_NUMBER);
        boolean forgemasterLocked = isForgemasterPage
                && (player == null || !AncientSpellHelper.hasLearnedAllPrerequisiteAncientSpells(player));
        AbstractSpell spell = AncientGrimoireEntity.resolveSpellForPage(pageNumber);

        AncientGrimoirePageHitbox.PageHit hit = AncientGrimoireClientInteract.getCurrentHit();
        boolean hitThisPage = hit.entityId() == entity.getId() && hit.isRightPage() == isRightPage;

        int textAlpha = Math.max(8, Math.round(inkAlpha * 255.0F));
        int inkDark = (textAlpha << 24) | 0x2C1E12;
        int inkSubtle = (textAlpha << 24) | 0x6E5030;
        int inkDimmed = (Math.max(8, Math.round(inkAlpha * 165.0F)) << 24) | 0x523E2A;
        int inkLearned = (textAlpha << 24) | 0x1E6B3A;
        int inkLocked = (textAlpha << 24) | 0x7E1A2A;
        int inkGold = (textAlpha << 24) | 0x98640E;

        // 1. Page Overlay Frame (empty folio vs 1-spell illustrated page vs Page 20 Forgemaster sanctuary)
        ResourceLocation frameTex = isForgemasterPage
                ? PAGE_FRAME_FORGEMASTER
                : (spell != null ? PAGE_FRAME_NORMAL : PAGE_FRAME_EMPTY);
        drawTexturedQuad(ps, bufferSource, frameTex, -50.0F, -70.5F, 50.0F, 70.5F, -0.02F,
                1.0F, 1.0F, 1.0F, inkAlpha, packedLight);

        // 2. Subtle flat antique-gold hover glow on clickable bottom outer corner (no floating arrows)
        if (!isRightPage && spread > 0 && hitThisPage && hit.type() == AncientGrimoirePageHitbox.HitType.CORNER_PREV) {
            drawColoredQuad(ps, bufferSource, -46.5F, 53.0F, -24.0F, 67.0F, -0.04F,
                    0.92F, 0.75F, 0.24F, 0.34F * inkAlpha, packedLight);
        } else if (isRightPage && spread < maxSpread && hitThisPage && hit.type() == AncientGrimoirePageHitbox.HitType.CORNER_NEXT) {
            drawColoredQuad(ps, bufferSource, 24.0F, 53.0F, 46.5F, 67.0F, -0.04F,
                    0.92F, 0.75F, 0.24F, 0.34F * inkAlpha, packedLight);
        }

        // 3. Render Full-Page Illustrated Spell OR Unwritten Folio
        if (spell != null) {
            renderFullSpellPage(entity, spell, isForgemasterPage, forgemasterLocked, ps, bufferSource, font, player,
                    hitThisPage, hit, packedLight, inkAlpha, inkDark, inkSubtle, inkDimmed, inkLearned, inkLocked, inkGold);
        } else {
            drawCenteredFit(ps, bufferSource, font, Component.literal("~ Unwritten Folio ~"),
                    0.0F, -2.0F, 64.0F, 0.56F, -0.06F, inkDimmed, packedLight);
        }

        // 4. Page number dead-center inside bottom cartouche (scrambled into ancient runes while Page 20 is sealed)
        Component pageComp = forgemasterLocked
                ? toAncientRunes(String.valueOf(pageNumber), 209)
                : Component.literal(String.valueOf(pageNumber));
        drawCenteredFit(ps, bufferSource, font, pageComp, 0.0F, PY_PAGE_NUM, 14.0F, 0.62F, -0.10F,
                forgemasterLocked ? inkDimmed : inkDark, packedLight);
    }

    private void renderFullSpellPage(
            AncientGrimoireEntity entity,
            AbstractSpell spell,
            boolean isForgemasterPage,
            boolean locked,
            PoseStack ps,
            MultiBufferSource bufferSource,
            Font font,
            @Nullable Player player,
            boolean hitThisPage,
            AncientGrimoirePageHitbox.PageHit hit,
            int packedLight,
            float inkAlpha,
            int inkDark,
            int inkSubtle,
            int inkDimmed,
            int inkLearned,
            int inkLocked,
            int inkGold) {
        boolean hovered = hitThisPage && hit.type() == AncientGrimoirePageHitbox.HitType.SPELL;
        boolean learned = player != null && AncientSpellHelper.isSpellLearned(player, spell);
        float holdProgress = AncientGrimoireClientInteract.getHoldProgress(entity.getId(), spell.getSpellId());

        // Soft hover highlight behind action cartouche when unlocked & interactive
        if (!locked && !learned && (hovered || holdProgress > 0.0F)) {
            drawColoredQuad(ps, bufferSource, -34.0F, PY_ACTION - 4.0F, 34.0F, PY_ACTION + 4.0F, -0.04F,
                    0.94F, 0.78F, 0.24F, (holdProgress > 0.0F ? 0.34F : 0.18F) * inkAlpha, packedLight);
        }

        // 1) Title — clear "SEALED ARCANA" when sealed, real spell title once seal is broken
        String title = locked ? "SEALED ARCANA" : spell.getDisplayName(player).getString().toUpperCase(Locale.ROOT);
        drawCenteredFit(ps, bufferSource, font, Component.literal(title), 0.0F, PY_TITLE, 68.0F, 0.72F, -0.08F,
                locked ? inkLocked : inkDark, packedLight);

        // 2) Subtitle tag — jumbled ancient runes while sealed, clear category once unlocked
        Component subtitleComp;
        if (locked) {
            subtitleComp = toAncientRunes("ULTIMATE ARCANA SPELL FUSION", 31);
        } else if (isForgemasterPage) {
            subtitleComp = Component.literal("MYTHIC ARCANA  •  SPELL FUSION");
        } else {
            subtitleComp = Component.literal("ANCIENT SCHOOL  •  MYTHIC RITUAL");
        }
        drawCenteredFit(ps, bufferSource, font, subtitleComp, 0.0F, PY_SUBTITLE, 70.0F, 0.42F, -0.08F,
                locked ? inkDimmed : inkSubtle, packedLight);

        // 3) Centered Spell Sketch inside circular medallion (35 x 35 virtual units)
        ResourceLocation sketchTex = (spell instanceof IAncientSpell ancient && ancient.getGrimoireSketchIcon() != null)
                ? ancient.getGrimoireSketchIcon()
                : spell.getSpellIconResource();
        float sketchAlpha = (locked ? 0.34F : 0.98F) * inkAlpha;
        drawTexturedQuad(ps, bufferSource, sketchTex,
                -17.5F, PY_MEDALLION - 17.5F, 17.5F, PY_MEDALLION + 17.5F,
                -0.07F, 1.0F, 1.0F, 1.0F, sketchAlpha, packedLight);

        // 4) Live Stats Ribbon — all numbers & text converted into jumbled ancient runes while sealed
        String rawStats = buildStatsLine(spell, isForgemasterPage);
        Component statsComp = locked ? toAncientRunes(rawStats, 73) : Component.literal(rawStats);
        drawCenteredFit(ps, bufferSource, font, statsComp, 0.0F, PY_STATS, 64.0F, 0.46F, -0.08F,
                locked ? inkDimmed : inkDark, packedLight);

        // 5) Spell Description — entire text & embedded numbers converted into jumbled ancient runes while sealed
        ResourceLocation sid = spell.getSpellResource();
        String guideKey = "spell." + sid.getNamespace() + "." + sid.getPath() + ".guide";
        Component guideComp = locked
                ? toAncientRunes(Component.translatable(guideKey).getString(), 137)
                : Component.translatable(guideKey);
        float descScale = 0.46F;
        int wrapPx = Math.round(68.0F / descScale);
        List<FormattedCharSequence> descLines = font.split(guideComp, wrapPx);
        int maxLines = Math.min(4, descLines.size());
        float lineStep = 10.2F * descScale;
        float firstLineCenterY = PY_DESC_MID - ((maxLines - 1) * lineStep) / 2.0F;
        int descCol = locked ? inkDimmed : inkDark;
        for (int i = 0; i < maxLines; i++) {
            FormattedCharSequence seq = descLines.get(i);
            int w = font.width(seq);
            ps.pushPose();
            ps.translate(-(w * descScale) * 0.5F, (firstLineCenterY + i * lineStep) - 3.5F * descScale, -0.08F);
            ps.scale(descScale, descScale, descScale);
            font.drawInBatch(seq, 0.0F, 0.0F, descCol, false,
                    ps.last().pose(), bufferSource, Font.DisplayMode.NORMAL, 0, packedLight);
            ps.popPose();
        }

        // 6) Locked Barrier (Corner-to-Corner Pencil X-Chains & Center Padlock) OR 1s Hold Ring
        if (locked) {
            drawTexturedQuad(ps, bufferSource, FORGEMASTER_CHAIN_LOCK, -50.0F, -70.5F, 50.0F, 70.5F, -0.14F,
                    1.0F, 1.0F, 1.0F, 0.98F * inkAlpha, packedLight);
        } else if (holdProgress > 0.0F) {
            drawProgressRing(ps, bufferSource, 0.0F, PY_MEDALLION, 20.0F, 22.4F, -0.13F, holdProgress, inkAlpha);
        }

        // 7) Bottom Action Cartouche Text — stays readable so players know how to break the seal
        String actionText;
        int actionColor;
        if (learned) {
            actionText = isForgemasterPage ? "MASTERED" : "LEARNED";
            actionColor = inkLearned;
        } else if (locked) {
            actionText = "MASTER ALL ANCIENT SPELLS";
            actionColor = inkLocked;
        } else if (holdProgress > 0.0F) {
            actionText = "ABSORBING  " + Math.round(holdProgress * 100.0F) + "%";
            actionColor = inkGold;
        } else {
            actionText = "PRESS TO LEARN (1,000 MP)";
            actionColor = hovered ? inkGold : inkDark;
        }
        drawCenteredFit(ps, bufferSource, font, Component.literal(actionText), 0.0F, PY_ACTION, 68.0F, 0.47F, -0.16F,
                actionColor, packedLight);
    }

    /**
     * Deterministically scrambles every letter, digit, and numeric separator into jumbled lowercase a-z glyphs
     * rendered with Minecraft's built-in Standard Galactic Alphabet font (minecraft:alt), ensuring zero plain
     * English characters or Arabic numerals leak through while the seal is active.
     */
    private static MutableComponent toAncientRunes(String raw, int seed) {
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (Character.isWhitespace(c)) {
                sb.append(' ');
            } else if (Character.isLetterOrDigit(c) || c == ',') {
                int hash = Math.abs(c * 31 + i * 17 + seed * 13 + 7);
                sb.append((char) ('a' + (hash % 26)));
            } else {
                // Replace punctuation like '|' or '.' with clean spacing so no default-font symbols appear
                sb.append(' ');
            }
        }
        return Component.literal(sb.toString()).withStyle(Style.EMPTY.withFont(ANCIENT_RUNE_FONT));
    }

    private static String buildStatsLine(AbstractSpell spell, boolean isForgemasterPage) {
        String manaStr = String.format(Locale.US, "%,d MP", spell.getManaCost(1));
        String midStr;
        if (isForgemasterPage) {
            midStr = "1m Forge";
        } else {
            int castTicks = spell.getCastTime(1);
            midStr = castTicks > 0 ? (Utils.timeFromTicks(castTicks, 0) + " Cast") : "Instant";
        }
        String cdStr = Utils.timeFromTicks(spell.getSpellCooldown(), 0) + " CD";
        return manaStr + "  |  " + midStr + "  |  " + cdStr;
    }

    private static void drawCenteredFit(
            PoseStack ps,
            MultiBufferSource bufferSource,
            Font font,
            Component text,
            float centerX,
            float centerY,
            float maxWidth,
            float maxScale,
            float z,
            int color,
            int light) {
        int rawW = Math.max(1, font.width(text));
        float scale = Math.min(maxScale, maxWidth / rawW);
        ps.pushPose();
        ps.translate(centerX - (rawW * scale) * 0.5F, centerY - 3.5F * scale, z);
        ps.scale(scale, scale, scale);
        font.drawInBatch(text, 0.0F, 0.0F, color, false,
                ps.last().pose(), bufferSource, Font.DisplayMode.NORMAL, 0, light);
        ps.popPose();
    }

    private static void drawTexturedQuad(
            PoseStack ps, MultiBufferSource bufferSource, ResourceLocation tex,
            float x0, float y0, float x1, float y1, float z,
            float r, float g, float b, float a, int light) {
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityTranslucent(tex));
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        vc.vertex(m, x0, y0, z).color(r, g, b, a).uv(0.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m, x0, y1, z).color(r, g, b, a).uv(0.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m, x1, y1, z).color(r, g, b, a).uv(1.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m, x1, y0, z).color(r, g, b, a).uv(1.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, -1).endVertex();
    }

    private static void drawColoredQuad(
            PoseStack ps, MultiBufferSource bufferSource,
            float x0, float y0, float x1, float y1, float z,
            float r, float g, float b, float a, int light) {
        drawTexturedQuad(ps, bufferSource, WHITE_PIXEL, x0, y0, x1, y1, z, r, g, b, a, light);
    }

    private static void drawProgressRing(
            PoseStack ps, MultiBufferSource bufferSource,
            float cx, float cy, float rInner, float rOuter, float z,
            float progress, float alpha) {
        int totalSegs = 40;
        int activeSegs = Math.max(1, Math.round(totalSegs * progress));
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityTranslucent(WHITE_PIXEL));
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();

        for (int i = 0; i < activeSegs; i++) {
            float a0 = (float) (-Math.PI / 2.0D + (i / (double) totalSegs) * Math.PI * 2.0D);
            float a1 = (float) (-Math.PI / 2.0D + ((i + 1) / (double) totalSegs) * Math.PI * 2.0D);
            float mix = i / (float) totalSegs;
            float r = Mth.lerp(mix, 0.96F, 0.42F);
            float g = Mth.lerp(mix, 0.80F, 0.92F);
            float b = Mth.lerp(mix, 0.28F, 1.00F);

            float ix0 = cx + Mth.cos(a0) * rInner;
            float iy0 = cy + Mth.sin(a0) * rInner;
            float ox0 = cx + Mth.cos(a0) * rOuter;
            float oy0 = cy + Mth.sin(a0) * rOuter;
            float ix1 = cx + Mth.cos(a1) * rInner;
            float iy1 = cy + Mth.sin(a1) * rInner;
            float ox1 = cx + Mth.cos(a1) * rOuter;
            float oy1 = cy + Mth.sin(a1) * rOuter;

            vc.vertex(m, ox0, oy0, z).color(r, g, b, 0.94F * alpha).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 0, -1).endVertex();
            vc.vertex(m, ix0, iy0, z).color(r, g, b, 0.94F * alpha).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 0, -1).endVertex();
            vc.vertex(m, ix1, iy1, z).color(r, g, b, 0.94F * alpha).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 0, -1).endVertex();
            vc.vertex(m, ox1, oy1, z).color(r, g, b, 0.94F * alpha).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 0, -1).endVertex();
        }
    }
}
