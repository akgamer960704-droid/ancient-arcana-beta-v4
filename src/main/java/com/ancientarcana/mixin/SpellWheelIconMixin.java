package com.ancientarcana.mixin;

import com.ancientarcana.client.gui.ClientSplitIconRenderer;
import com.ancientarcana.spell.IFusedSpellInfo;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.gui.overlays.SpellWheelOverlay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = SpellWheelOverlay.class, remap = false)
public class SpellWheelIconMixin {

    @Unique
    private static final ThreadLocal<AbstractSpell> ANCIENT_ARCANA$CURRENT_WHEEL_SPELL = new ThreadLocal<>();

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;getSpellIconResource()Lnet/minecraft/resources/ResourceLocation;"
            )
    )
    private ResourceLocation ancientArcana$captureWheelSpell(AbstractSpell spell) {
        ANCIENT_ARCANA$CURRENT_WHEEL_SPELL.set(spell);
        return spell.getSpellIconResource();
    }

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIFFIIII)V",
                    remap = true
            )
    )
    private void ancientArcana$renderFusedSplitIcon(
            GuiGraphics graphics,
            ResourceLocation texture,
            int x,
            int y,
            float uOffset,
            float vOffset,
            int width,
            int height,
            int textureWidth,
            int textureHeight) {
        AbstractSpell spell = ANCIENT_ARCANA$CURRENT_WHEEL_SPELL.get();
        ANCIENT_ARCANA$CURRENT_WHEEL_SPELL.remove();
        if (spell instanceof IFusedSpellInfo fused
                && fused.getFirstSpellIcon() != null
                && fused.getSecondSpellIcon() != null) {
            ClientSplitIconRenderer.renderSplitSpellIcon(
                    graphics,
                    fused.getFirstSpellIcon(),
                    fused.getSecondSpellIcon(),
                    x,
                    y,
                    width,
                    height
            );
            return;
        }
        graphics.blit(texture, x, y, uOffset, vOffset, width, height, textureWidth, textureHeight);
    }
}
