package com.ancientarcana.mixin;

import com.ancientarcana.client.ClientAncientState;
import com.ancientarcana.util.AncientSpellHelper;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import io.redspace.ironsspellbooks.player.ClientPlayerEvents;
import net.minecraftforge.client.event.ScreenEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientPlayerEvents.class, remap = false)
public class ClientSpellCastCancelMixin {

    @Inject(method = "onPlayerOpenScreen", at = @At("HEAD"), cancellable = true)
    private static void ancientArcana$preventScreenCancelOnMythic(ScreenEvent.Opening event, CallbackInfo ci) {
        if (ClientAncientState.isRitualLocked()) {
            ci.cancel();
            return;
        }
        if (ClientMagicData.isCasting()) {
            AbstractSpell spell = SpellRegistry.getSpell(ClientMagicData.getCastingSpellId());
            if (AncientSpellHelper.isUnstoppableSpell(spell)) {
                ci.cancel();
            }
        }
    }
}
