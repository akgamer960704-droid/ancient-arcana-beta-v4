package com.ancientarcana.mixin;

import com.ancientarcana.registry.ModFluids;
import com.ancientarcana.util.IAlchemistCauldronExt;
import io.redspace.ironsspellbooks.block.alchemist_cauldron.AlchemistCauldronTile;
import io.redspace.ironsspellbooks.registries.FluidRegistry;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AlchemistCauldronTile.class, remap = false)
public abstract class AlchemistCauldronTileMixin implements IAlchemistCauldronExt {
    @Unique
    private static final int MYTHIC_BREW_DURATION_TICKS = 2400; // 2 real-life minutes
    @Unique
    private static final int LEGENDARY_REQUIRED_MB = 1000;      // 4 bottles of Legendary Ink
    @Unique
    private static final int MYTHIC_OUTPUT_MB = 250;            // 1 bottle of Mythic Ink
    @Unique
    private static final String NBT_MYTHIC_BREW_TICKS = "AncientArcanaMythicBrewTicks";

    @Unique
    private static final DustParticleOptions INDIGO_DUST = new DustParticleOptions(new Vector3f(0.28F, 0.24F, 0.65F), 1.15F);
    @Unique
    private static final DustParticleOptions GOLD_DUST = new DustParticleOptions(new Vector3f(0.85F, 0.70F, 0.22F), 1.0F);
    @Unique
    private static final DustParticleOptions MAROON_DUST = new DustParticleOptions(new Vector3f(0.55F, 0.08F, 0.18F), 1.3F);

    @Shadow
    @Final
    public NonNullList<ItemStack> inputItems;

    @Shadow
    @Final
    private int[] cooktimes;

    @Shadow
    public AlchemistCauldronTile.AlchemistCauldronFluidHandler fluidInventory;

    @Unique
    private int ancientArcana$mythicBrewTicks = 0;

    @Override
    public int ancientArcana$getMythicBrewTicks() {
        return this.ancientArcana$mythicBrewTicks;
    }

    @Override
    public void ancientArcana$setMythicBrewTicks(int ticks) {
        this.ancientArcana$mythicBrewTicks = ticks;
    }

    @Override
    public void ancientArcana$resetCookTime(int slot) {
        if (slot >= 0 && slot < this.cooktimes.length) {
            this.cooktimes[slot] = 0;
        }
    }

    @Inject(method = "isValidInput", at = @At("HEAD"), cancellable = true)
    private void ancientArcana$allowAncientKnowledgeFragment(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.is(ItemRegistry.LOST_KNOWLEDGE_FRAGMENT.get())) {
            FluidStack legendaryRequired = new FluidStack(FluidRegistry.LEGENDARY_INK.get(), LEGENDARY_REQUIRED_MB);
            boolean hasLegendary = this.fluidInventory.contains(legendaryRequired, LEGENDARY_REQUIRED_MB);
            boolean alreadyHasFragment = false;
            for (ItemStack existing : this.inputItems) {
                if (existing.is(ItemRegistry.LOST_KNOWLEDGE_FRAGMENT.get())) {
                    alreadyHasFragment = true;
                    break;
                }
            }
            cir.setReturnValue(hasLegendary && !alreadyHasFragment);
        }
    }

    @Inject(method = "tryMeltInput", at = @At("HEAD"), cancellable = true)
    private void ancientArcana$preventEarlyFragmentMelt(ItemStack itemStack, CallbackInfo ci) {
        if (itemStack.is(ItemRegistry.LOST_KNOWLEDGE_FRAGMENT.get())) {
            ci.cancel();
        }
    }

    @Inject(method = "serverTick", at = @At("TAIL"))
    private static void ancientArcana$tickMythicInkBrewing(
            Level level, BlockPos pos, BlockState state, AlchemistCauldronTile cauldron, CallbackInfo ci) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        IAlchemistCauldronExt ext = (IAlchemistCauldronExt) cauldron;

        int fragmentSlot = -1;
        for (int i = 0; i < cauldron.inputItems.size(); i++) {
            ItemStack item = cauldron.inputItems.get(i);
            if (!item.isEmpty() && item.is(ItemRegistry.LOST_KNOWLEDGE_FRAGMENT.get())) {
                fragmentSlot = i;
                break;
            }
        }

        if (fragmentSlot == -1) {
            if (ext.ancientArcana$getMythicBrewTicks() != 0) {
                ext.ancientArcana$setMythicBrewTicks(0);
            }
            return;
        }

        // Prevent Iron's default 100-tick cooktime from firing on the fragment
        ext.ancientArcana$resetCookTime(fragmentSlot);

        FluidStack legendaryInk = new FluidStack(FluidRegistry.LEGENDARY_INK.get(), LEGENDARY_REQUIRED_MB);
        if (!cauldron.fluidInventory.contains(legendaryInk, LEGENDARY_REQUIRED_MB)) {
            ext.ancientArcana$setMythicBrewTicks(0);
            return;
        }

        // Fire / heat check below the cauldron — pauses without losing progress if heat goes out
        if (!ancientArcana$hasHeatBelow(level, pos)) {
            if (level.getGameTime() % 30 == 0) {
                serverLevel.sendParticles(
                        ParticleTypes.SMOKE,
                        pos.getX() + 0.5D,
                        pos.getY() + 0.85D,
                        pos.getZ() + 0.5D,
                        1, 0.15D, 0.05D, 0.15D, 0.01D
                );
            }
            return;
        }

        int ticks = ext.ancientArcana$getMythicBrewTicks() + 1;
        ext.ancientArcana$setMythicBrewTicks(ticks);

        // Escalating active brewing particles (royal indigo, antique gold, shifting toward deep maroon)
        if (ticks % 4 == 0) {
            float progress = ticks / (float) MYTHIC_BREW_DURATION_TICKS;
            double cx = pos.getX() + 0.5D + (level.random.nextDouble() - 0.5D) * 0.45D;
            double cy = pos.getY() + 0.85D;
            double cz = pos.getZ() + 0.5D + (level.random.nextDouble() - 0.5D) * 0.45D;

            DustParticleOptions primary = progress < 0.5F ? INDIGO_DUST : MAROON_DUST;
            serverLevel.sendParticles(primary, cx, cy, cz, 2, 0.08D, 0.12D, 0.08D, 0.02D);
            if (ticks % 8 == 0) {
                serverLevel.sendParticles(GOLD_DUST, pos.getX() + 0.5D, cy + 0.1D, pos.getZ() + 0.5D,
                        1, 0.2D, 0.18D, 0.2D, 0.02D);
            }
            if (ticks % 20 == 0) {
                serverLevel.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5D, cy + 0.2D, pos.getZ() + 0.5D,
                        2, 0.22D, 0.25D, 0.22D, 0.05D);
            }
        }

        if (ticks % 80 == 0) {
            level.playSound(null, pos, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.65F, 0.8F + (ticks / (float) MYTHIC_BREW_DURATION_TICKS) * 0.4F);
        }

        if (ticks >= MYTHIC_BREW_DURATION_TICKS) {
            cauldron.inputItems.get(fragmentSlot).shrink(1);
            cauldron.fluidInventory.drain(legendaryInk, IFluidHandler.FluidAction.EXECUTE);
            cauldron.fluidInventory.fill(new FluidStack(ModFluids.MYTHIC_INK.get(), MYTHIC_OUTPUT_MB), IFluidHandler.FluidAction.EXECUTE);
            ext.ancientArcana$setMythicBrewTicks(0);

            cauldron.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
            level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.0F, 0.85F);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.75F);

            serverLevel.sendParticles(MAROON_DUST, pos.getX() + 0.5D, pos.getY() + 0.95D, pos.getZ() + 0.5D,
                    22, 0.25D, 0.2D, 0.25D, 0.04D);
            serverLevel.sendParticles(GOLD_DUST, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                    14, 0.25D, 0.25D, 0.25D, 0.04D);
        }
    }

    @Unique
    private static boolean ancientArcana$hasHeatBelow(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        if (below.is(BlockTags.FIRE)) {
            return true;
        }
        if (below.is(BlockTags.CAMPFIRES)) {
            return !below.hasProperty(CampfireBlock.LIT) || below.getValue(CampfireBlock.LIT);
        }
        return below.is(Blocks.MAGMA_BLOCK) || below.is(Blocks.LAVA);
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"), remap = true)
    private void ancientArcana$saveMythicBrew(CompoundTag tag, CallbackInfo ci) {
        if (this.ancientArcana$mythicBrewTicks > 0) {
            tag.putInt(NBT_MYTHIC_BREW_TICKS, this.ancientArcana$mythicBrewTicks);
        }
    }

    @Inject(method = "load", at = @At("TAIL"), remap = true)
    private void ancientArcana$loadMythicBrew(CompoundTag tag, CallbackInfo ci) {
        this.ancientArcana$mythicBrewTicks = tag.getInt(NBT_MYTHIC_BREW_TICKS);
    }
}
