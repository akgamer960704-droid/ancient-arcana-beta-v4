package com.ancientarcana.mixin;

import com.ancientarcana.client.gui.FusedDynamicIconManager;
import com.ancientarcana.spell.IFusedSpellInfo;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AbstractSpell.class, remap = false)
public class AbstractSpellIconMixin {

    @Inject(method = "getSpellIconResource", at = @At("HEAD"), cancellable = true)
    private void ancientArcana$fusedSpellSplitIcon(CallbackInfoReturnable<ResourceLocation> cir) {
        if ((Object) this instanceof IFusedSpellInfo fused) {
            ResourceLocation splitIcon = DistExecutor.unsafeCallWhenOn(
                    Dist.CLIENT,
                    () -> () -> FusedDynamicIconManager.getOrCreateSplitIcon(fused)
            );
            if (splitIcon != null) {
                cir.setReturnValue(splitIcon);
                return;
            }
            ResourceLocation fallback = fused.getFirstSpellIcon();
            if (fallback != null) {
                cir.setReturnValue(fallback);
            }
        }
    }
}
