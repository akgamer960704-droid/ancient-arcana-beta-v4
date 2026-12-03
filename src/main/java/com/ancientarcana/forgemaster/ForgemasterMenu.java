package com.ancientarcana.forgemaster;

import com.ancientarcana.registry.ModMenuTypes;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.item.Scroll;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Container menu aligned pixel-perfectly to the 222x252 HD Ancient Forgemaster GUI:
 * - Slot 0 (Left Scroll Pedestal):  (33, 78)
 * - Slot 1 (Right Scroll Pedestal): (173, 78)
 * - Slot 2 (Center Output Socket):  (103, 77) — holds the finished Fused Scroll; removing it force-closes & starts cooldown
 * - Slots 3..29 (9x3 Inventory):    (29 + col*18, 164 + row*18)
 * - Slots 30..38 (9x1 Hotbar):      (29 + col*18, 222)
 */
public class ForgemasterMenu extends AbstractContainerMenu {
    public static final int FORGE_IDLE = 0;
    public static final int FORGE_RUNNING = 1;
    public static final int FORGE_READY = 2;

    private final SimpleContainer inputContainer = new SimpleContainer(2);
    private final SimpleContainer outputContainer = new SimpleContainer(1);
    private final ContainerData forgeData = new SimpleContainerData(3);
    private final CastSource castSource;
    private final Player ownerPlayer;

    public ForgemasterMenu(int containerId, Inventory playerInv, FriendlyByteBuf extraData) {
        this(containerId, playerInv, extraData != null ? extraData.readEnum(CastSource.class) : CastSource.SPELLBOOK);
    }

    public ForgemasterMenu(int containerId, Inventory playerInv, CastSource castSource) {
        super(ModMenuTypes.FORGEMASTER_MENU.get(), containerId);
        this.castSource = castSource;
        this.ownerPlayer = playerInv.player;

        // Slot 0 & 1: Left & Right Max-Level Legendary Scroll Pedestals
        this.addSlot(new LegendaryScrollSlot(this.inputContainer, 0, 33, 78));
        this.addSlot(new LegendaryScrollSlot(this.inputContainer, 1, 173, 78));

        // Slot 2: Central Magic-Circle Output Socket (real claimable scroll slot!)
        this.addSlot(new ForgedOutputSlot(this.outputContainer, 0, 103, 77));

        // Slots 3..29: Player inventory (9x3)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 29 + col * 18, 164 + row * 18));
            }
        }
        // Slots 30..38: Player hotbar (9x1)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 29 + col * 18, 222));
        }

        this.addDataSlots(this.forgeData);

        if (!playerInv.player.level().isClientSide) {
            syncForgeProgressFromPlayer(playerInv.player);
            if (ForgemasterForgeManager.isReadyToClaim(playerInv.player)) {
                populateCompletedOutput(ForgemasterForgeManager.buildPendingScrollStack(playerInv.player));
            }
        }
    }

    public void syncForgeProgressFromPlayer(Player player) {
        if (ForgemasterForgeManager.isReadyToClaim(player)) {
            this.forgeData.set(0, FORGE_READY);
            this.forgeData.set(1, 0);
            this.forgeData.set(2, ForgemasterForgeManager.FORGE_DURATION_TICKS);
        } else if (ForgemasterForgeManager.hasActiveForge(player)) {
            this.forgeData.set(0, FORGE_RUNNING);
            this.forgeData.set(1, ForgemasterForgeManager.getTicksRemaining(player));
            this.forgeData.set(2, ForgemasterForgeManager.FORGE_DURATION_TICKS);
        } else {
            this.forgeData.set(0, FORGE_IDLE);
            this.forgeData.set(1, 0);
            this.forgeData.set(2, ForgemasterForgeManager.FORGE_DURATION_TICKS);
        }
    }

    public void populateCompletedOutput(ItemStack stack) {
        this.outputContainer.setItem(0, stack);
        this.outputContainer.setChanged();
        this.broadcastChanges();
    }

    public int getForgeStatus() {
        return this.forgeData.get(0);
    }

    public int getForgeTicksRemaining() {
        return this.forgeData.get(1);
    }

    public int getForgeTotalTicks() {
        return Math.max(1, this.forgeData.get(2));
    }

    public boolean isIdle() {
        return getForgeStatus() == FORGE_IDLE;
    }

    public boolean isForging() {
        return getForgeStatus() == FORGE_RUNNING;
    }

    public boolean isReadyToClaim() {
        return getForgeStatus() == FORGE_READY;
    }

    public CastSource getCastSource() {
        return this.castSource;
    }

    public ItemStack getFirstScroll() {
        return this.inputContainer.getItem(0);
    }

    public ItemStack getSecondScroll() {
        return this.inputContainer.getItem(1);
    }

    public void consumeInputs() {
        this.inputContainer.getItem(0).shrink(1);
        this.inputContainer.getItem(1).shrink(1);
        this.inputContainer.setChanged();
        this.broadcastChanges();
    }

    public static boolean isValidLegendaryMaxScroll(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof Scroll)) {
            return false;
        }
        SpellData data = ISpellContainer.get(stack).getSpellAtIndex(0);
        if (data == null || data == SpellData.EMPTY) {
            return false;
        }
        return FusedSpellManager.isEligibleForFusion(data.getSpell(), data.getLevel());
    }

    @Nullable
    public AbstractSpell getFirstSpell() {
        ItemStack stack = getFirstScroll();
        if (!isValidLegendaryMaxScroll(stack)) return null;
        return ISpellContainer.get(stack).getSpellAtIndex(0).getSpell();
    }

    @Nullable
    public AbstractSpell getSecondSpell() {
        ItemStack stack = getSecondScroll();
        if (!isValidLegendaryMaxScroll(stack)) return null;
        return ISpellContainer.get(stack).getSpellAtIndex(0).getSpell();
    }

    public boolean canStartForge() {
        if (!isIdle()) {
            return false;
        }
        AbstractSpell a = getFirstSpell();
        AbstractSpell b = getSecondSpell();
        return a != null && b != null && !a.equals(b);
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        // Only return unconsumed input scrolls; completed output stays safely persisted in player NBT until claimed
        this.clearContainer(player, this.inputContainer);
        this.outputContainer.clearContent();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index == 2) {
            // Shift-click claiming the completed Fused Scroll from the center output slot!
            if (!this.moveItemStackTo(stack, 3, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, copy);
        } else if (index < 2) {
            if (!this.moveItemStackTo(stack, 3, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!isIdle() || !isValidLegendaryMaxScroll(stack)) {
                return ItemStack.EMPTY;
            }
            if (!this.moveItemStackTo(stack, 0, 2, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    private class LegendaryScrollSlot extends Slot {
        public LegendaryScrollSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isIdle() && isValidLegendaryMaxScroll(stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return isIdle();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    private class ForgedOutputSlot extends Slot {
        public ForgedOutputSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return isReadyToClaim() && this.hasItem();
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            super.onTake(player, stack);
            if (!player.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                ForgemasterForgeManager.onClaimCompletedScroll(serverPlayer, castSource);
            }
        }
    }
}
