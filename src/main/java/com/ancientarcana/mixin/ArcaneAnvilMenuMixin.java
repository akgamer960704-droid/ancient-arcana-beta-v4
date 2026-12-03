package com.ancientarcana.mixin;

import com.ancientarcana.item.AncientManaUpgradeOrbItem;
import com.ancientarcana.item.AncientOrbItem;
import com.ancientarcana.item.AncientSpellBookItem;
import com.ancientarcana.registry.ModItems;
import com.ancientarcana.util.AncientSpellHelper;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.gui.arcane_anvil.ArcaneAnvilMenu;
import io.redspace.ironsspellbooks.item.Scroll;
import io.redspace.ironsspellbooks.item.UpgradeOrbItem;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ArcaneAnvilMenu.class, remap = false)
public abstract class ArcaneAnvilMenuMixin extends ItemCombinerMenu {

    protected ArcaneAnvilMenuMixin(@Nullable MenuType<?> menuType, int containerId, Inventory playerInventory, ContainerLevelAccess access) {
        super(menuType, containerId, playerInventory, access);
    }

    @Inject(method = "createResult", at = @At("HEAD"), cancellable = true, remap = true)
    private void ancientArcana$handleCustomAnvilRecipes(CallbackInfo ci) {
        ItemStack base = this.inputSlots.getItem(0);
        ItemStack material = this.inputSlots.getItem(1);

        if (base.isEmpty() || material.isEmpty()) {
            return;
        }

        // 1. Ancient Codex + Ancient Grimoire -> Ancient Spellbook
        if (base.is(ItemRegistry.NETHERITE_SPELL_BOOK.get()) && material.is(ModItems.ANCIENT_GRIMOIRE.get())) {
            ItemStack result = new ItemStack(ModItems.ANCIENT_SPELL_BOOK.get());
            this.resultSlots.setItem(0, result);
            ci.cancel();
            return;
        }

        // 2. Mana Upgrade Orb + Ancient Orb (1 of 3 charges) -> Ancient Mana Upgrade Orb
        if (base.is(ItemRegistry.MANA_UPGRADE_ORB.get())
                && material.is(ModItems.ANCIENT_ORB.get())
                && AncientOrbItem.getCharges(material) > 0) {
            ItemStack result = new ItemStack(ModItems.ANCIENT_MANA_UPGRADE_ORB.get());
            this.resultSlots.setItem(0, result);
            ci.cancel();
            return;
        }

        // 3. Ancient Spellbook + Ancient Mana Upgrade Orb -> +1,000 Max Mana (exclusive cap 999,999)
        if (base.getItem() instanceof AncientSpellBookItem && material.is(ModItems.ANCIENT_MANA_UPGRADE_ORB.get())) {
            if (AncientSpellBookItem.canUpgradeMana(base)) {
                ItemStack result = base.copy();
                result.setCount(1);
                AncientSpellBookItem.addBonusMana(result, AncientManaUpgradeOrbItem.MANA_BONUS);
                this.resultSlots.setItem(0, result);
            } else {
                this.resultSlots.setItem(0, ItemStack.EMPTY);
            }
            ci.cancel();
            return;
        }

        // 4. Block Ancient Mana Upgrade Orb on any non-Ancient Spellbook item
        if (material.is(ModItems.ANCIENT_MANA_UPGRADE_ORB.get())) {
            this.resultSlots.setItem(0, ItemStack.EMPTY);
            ci.cancel();
            return;
        }

        // 5. Block standard Iron's Upgrade Orbs on Ancient Spellbook (no passives / only Ancient Mana Upgrade Orb)
        if (base.getItem() instanceof AncientSpellBookItem && material.getItem() instanceof UpgradeOrbItem) {
            this.resultSlots.setItem(0, ItemStack.EMPTY);
            ci.cancel();
            return;
        }

        // 6. Block imbuing or upgrading Ancient scrolls onto non-Ancient Spellbooks / weapons / armor
        if (material.getItem() instanceof Scroll) {
            SpellData scrollSpell = ISpellContainer.get(material).getSpellAtIndex(0);
            if (scrollSpell != null && AncientSpellHelper.isAncientSpell(scrollSpell.getSpell())) {
                this.resultSlots.setItem(0, ItemStack.EMPTY);
                ci.cancel();
                return;
            }
        }
        if (base.getItem() instanceof Scroll) {
            SpellData scrollSpell = ISpellContainer.get(base).getSpellAtIndex(0);
            if (scrollSpell != null && AncientSpellHelper.isAncientSpell(scrollSpell.getSpell())) {
                // Ancient spells are max Level 1 and cannot be ink-upgraded
                this.resultSlots.setItem(0, ItemStack.EMPTY);
                ci.cancel();
            }
        }
    }

    @Inject(method = "onTake", at = @At("HEAD"), cancellable = true, remap = true)
    private void ancientArcana$preserveAncientOrbCharges(Player player, ItemStack resultStack, CallbackInfo ci) {
        ItemStack base = this.inputSlots.getItem(0);
        ItemStack material = this.inputSlots.getItem(1);

        if (base.is(ItemRegistry.MANA_UPGRADE_ORB.get()) && material.is(ModItems.ANCIENT_ORB.get())) {
            base.shrink(1);
            AncientOrbItem.consumeCharge(material);
            this.access.execute((level, pos) ->
                    level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8F, 1.1F)
            );
            this.createResult();
            ci.cancel();
        }
    }
}
