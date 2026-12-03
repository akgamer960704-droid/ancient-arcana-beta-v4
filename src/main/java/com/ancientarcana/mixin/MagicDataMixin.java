package com.ancientarcana.mixin;

import com.ancientarcana.util.RitualLockManager;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MagicData.class, remap = false)
public class MagicDataMixin {

    @Shadow
    private ServerPlayer serverPlayer;

    @Inject(method = "resetCastingState", at = @At("HEAD"))
    private void ancientArcana$releaseRitualLockOnReset(CallbackInfo ci) {
        if (this.serverPlayer != null && RitualLockManager.isLocked(this.serverPlayer.getUUID())) {
            RitualLockManager.unlockPlayer(this.serverPlayer);
        }
    }
}
