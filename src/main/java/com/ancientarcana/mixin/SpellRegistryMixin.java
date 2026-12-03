package com.ancientarcana.mixin;

import com.ancientarcana.forgemaster.FusedSpellManager;
import com.ancientarcana.spell.FusedAncientSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SpellRegistry.class, remap = false)
public class SpellRegistryMixin {

    @Inject(
            method = "getSpell(Lnet/minecraft/resources/ResourceLocation;)Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void ancientArcana$resolveFusedSpell(ResourceLocation resourceLocation, CallbackInfoReturnable<AbstractSpell> cir) {
        if (FusedSpellManager.isFusedResource(resourceLocation)) {
            FusedAncientSpell fused = FusedSpellManager.getOrCreateFusedSpell(resourceLocation);
            if (fused != null) {
                cir.setReturnValue(fused);
            }
        }
    }
}
