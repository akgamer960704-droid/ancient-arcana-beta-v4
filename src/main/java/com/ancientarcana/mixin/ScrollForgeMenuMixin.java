package com.ancientarcana.mixin;

import com.ancientarcana.item.AncientOrbItem;
import com.ancientarcana.registry.ModItems;
import com.ancientarcana.util.AncientSpellHelper;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.block.scroll_forge.ScrollForgeTile;
import io.redspace.ironsspellbooks.gui.scroll_forge.ScrollForgeMenu;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.SlotItemHandler;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ScrollForgeMenu.class, remap = false)
public abstract class ScrollForgeMenuMixin extends AbstractContainerMenu {

    @Shadow
    @Final
    public ScrollForgeTile blockEntity;

    @Shadow
    @Final
    private Level level;

    @Shadow
    @Final
    private Slot inkSlot;

    @Shadow
    @Final
    private Slot blankScrollSlot;

    @Shadow
    @Final
    private Slot focusSlot;

    @Mutable
    @Shadow
    @Final
    private Slot resultSlot;

    @Unique
    private Player ancientArcana$player;

    protected ScrollForgeMenuMixin(@Nullable MenuType<?> menuType, int containerId) {
        super(menuType, containerId);
    }

    @Inject(
            method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/level/block/entity/BlockEntity;)V",
            at = @At("TAIL")
    )
    private void ancientArcana$wrapResultSlot(int containerId, Inventory inv, BlockEntity entity, CallbackInfo ci) {
        this.ancientArcana$player = inv.player;
        if (this.resultSlot == null) {
            return;
        }
        final int slotIndex = this.resultSlot.index;
        final int slotX = this.resultSlot.x;
        final int slotY = this.resultSlot.y;

        Slot wrappedResult = new SlotItemHandler(this.blockEntity.getItemHandler(), 3, slotX, slotY) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                inkSlot.remove(1);
                blankScrollSlot.remove(1);

                ItemStack focusStack = focusSlot.getItem();
                if (focusStack.is(ModItems.ANCIENT_ORB.get())) {
                    AncientOrbItem.consumeCharge(focusStack);
                    focusSlot.setChanged();
                } else {
                    focusSlot.remove(1);
                }

                level.playSound(null, blockEntity.getBlockPos(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, 0.8F, 1.1F);
                super.onTake(player, stack);
            }
        };
        wrappedResult.index = slotIndex;
        this.resultSlot = wrappedResult;
        if (slotIndex >= 0 && slotIndex < this.slots.size()) {
            this.slots.set(slotIndex, wrappedResult);
        }
    }

    @Inject(method = "setupResultSlot", at = @At("HEAD"), cancellable = true)
    private void ancientArcana$validateAncientScrollForge(AbstractSpell spell, CallbackInfo ci) {
        if (spell == null || spell == SpellRegistry.none()) {
            return;
        }
        ItemStack inkStack = this.inkSlot.getItem();
        ItemStack focusStack = this.focusSlot.getItem();

        boolean isAncient = AncientSpellHelper.isAncientSpell(spell);
        boolean hasMythicInk = inkStack.is(ModItems.MYTHIC_INK.get());
        boolean hasAncientOrb = focusStack.is(ModItems.ANCIENT_ORB.get()) && AncientOrbItem.getCharges(focusStack) > 0;

        if (isAncient) {
            boolean learned = this.ancientArcana$player != null && spell.canBeCraftedBy(this.ancientArcana$player);
            if (!hasMythicInk || !hasAncientOrb || !learned || AncientSpellHelper.isFusedSpell(spell)) {
                this.resultSlot.set(ItemStack.EMPTY);
                ci.cancel();
            }
        } else if (hasMythicInk) {
            // Prevent wasting Mythic Ink on non-Ancient spells
            this.resultSlot.set(ItemStack.EMPTY);
            ci.cancel();
        }
    }
}
