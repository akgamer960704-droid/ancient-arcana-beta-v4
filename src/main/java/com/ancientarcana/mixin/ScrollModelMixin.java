package com.ancientarcana.mixin;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.util.AncientSpellHelper;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.render.ScrollModel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Gives all Fused Ancient Spells their distinct forged maroon scroll model (ancient_arcana:item/scroll_fused),
 * while standard Grimoire Ancient spells resolve automatically to ancient_arcana:item/scroll_ancient.
 */
@Mixin(value = ScrollModel.class, remap = false)
public class ScrollModelMixin {
    private static final ResourceLocation FUSED_SCROLL_MODEL = AncientArcana.id("item/scroll_fused");

    @Inject(method = "getModelFromTag", at = @At("HEAD"), cancellable = true)
    private void ancientArcana$useFusedScrollModel(
            ItemStack itemStack,
            CompoundTag tag,
            CallbackInfoReturnable<Optional<ResourceLocation>> cir) {
        if (itemStack == null || itemStack.isEmpty() || !ISpellContainer.isSpellContainer(itemStack)) {
            return;
        }
        SpellData spellData = ISpellContainer.get(itemStack).getSpellAtIndex(0);
        if (spellData != null && spellData != SpellData.EMPTY && AncientSpellHelper.isFusedSpell(spellData.getSpell())) {
            cir.setReturnValue(Optional.of(FUSED_SCROLL_MODEL));
        }
    }
}
