package com.ancientarcana.mixin;

import com.ancientarcana.util.AncientSpellHelper;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.network.casting.CancelCastPacket;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CancelCastPacket.class, remap = false)
public class CancelCastPacketMixin {

    @Inject(method = "cancelCast", at = @At("HEAD"), cancellable = true)
    private static void ancientArcana$blockUnstoppableMythicCancel(ServerPlayer serverPlayer, boolean triggerCooldown, CallbackInfo ci) {
        if (serverPlayer == null || !serverPlayer.isAlive() || serverPlayer.isRemoved()) {
            return;
        }
        MagicData magicData = MagicData.getPlayerMagicData(serverPlayer);
        if (magicData != null
                && magicData.isCasting()
                && magicData.getCastingSpell() != null
                && AncientSpellHelper.isUnstoppableSpell(magicData.getCastingSpell().getSpell())) {
            // Once an unstoppable Mythic ritual starts, it cannot be cancelled unless the caster dies or disconnects
            ci.cancel();
        }
    }
}
