package com.ancientarcana.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class AncientOrbItem extends Item {
    public static final int MAX_CHARGES = 3;
    public static final String NBT_CHARGES = "AncientOrbCharges";

    public AncientOrbItem(Properties properties) {
        super(properties);
    }

    public static int getCharges(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(NBT_CHARGES)) {
            return MAX_CHARGES;
        }
        return Mth.clamp(tag.getInt(NBT_CHARGES), 0, MAX_CHARGES);
    }

    public static void setCharges(ItemStack stack, int charges) {
        stack.getOrCreateTag().putInt(NBT_CHARGES, Mth.clamp(charges, 0, MAX_CHARGES));
    }

    public static void consumeCharge(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof AncientOrbItem)) {
            return;
        }
        int remaining = getCharges(stack) - 1;
        if (remaining <= 0) {
            stack.shrink(1);
        } else {
            setCharges(stack, remaining);
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getCharges(stack) < MAX_CHARGES;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * getCharges(stack) / (float) MAX_CHARGES);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x67E8F9;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.ancient_arcana.ancient_orb.charges", getCharges(stack), MAX_CHARGES)
                .withStyle(Style.EMPTY.withColor(0x67E8F9)));
        tooltip.add(Component.translatable("tooltip.ancient_arcana.ancient_orb.desc")
                .withStyle(Style.EMPTY.withColor(0xD4AF37)));
    }
}
