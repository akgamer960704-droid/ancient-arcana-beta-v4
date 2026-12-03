package com.ancientarcana.mixin;

import com.ancientarcana.item.AncientSpellBookItem;
import com.ancientarcana.util.AncientSpellHelper;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.gui.inscription_table.InscriptionTableMenu;
import io.redspace.ironsspellbooks.item.Scroll;
import io.redspace.ironsspellbooks.item.SpellBook;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = InscriptionTableMenu.class, remap = false)
public abstract class InscriptionTableMenuMixin {

    @Shadow
    @Final
    private Player player;

    @Shadow
    public abstract Slot getSpellBookSlot();

    @Shadow
    public abstract Slot getScrollSlot();

    @Inject(method = "doInscription", at = @At("HEAD"), cancellable = true)
    private void ancientArcana$enforceSchoolExclusivity(int index, CallbackInfo ci) {
        ItemStack bookStack = this.getSpellBookSlot().getItem();
        ItemStack scrollStack = this.getScrollSlot().getItem();

        if (bookStack.isEmpty() || scrollStack.isEmpty()) {
            return;
        }
        if (!(bookStack.getItem() instanceof SpellBook) || !(scrollStack.getItem() instanceof Scroll)) {
            return;
        }

        SpellData spellData = ISpellContainer.get(scrollStack).getSpellAtIndex(0);
        if (spellData == null || spellData == SpellData.EMPTY) {
            return;
        }

        boolean isAncientBook = bookStack.getItem() instanceof AncientSpellBookItem;
        boolean isAncientSpell = AncientSpellHelper.isAncientSpell(spellData.getSpell());

        if (isAncientSpell && !isAncientBook) {
            if (this.player != null && !this.player.level().isClientSide) {
                this.player.displayClientMessage(
                        Component.translatable("message.ancient_arcana.requires_ancient_spellbook")
                                .withStyle(ChatFormatting.RED),
                        true
                );
            }
            ci.cancel();
        } else if (!isAncientSpell && isAncientBook) {
            if (this.player != null && !this.player.level().isClientSide) {
                this.player.displayClientMessage(
                        Component.translatable("message.ancient_arcana.ancient_spellbook_only_ancient")
                                .withStyle(ChatFormatting.RED),
                        true
                );
            }
            ci.cancel();
        }
    }
}
