package com.ancientarcana.item;

import com.ancientarcana.registry.ModFluids;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.item.InkItem;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class MythicInkItem extends InkItem {
    public static final int MAROON_TEXT_COLOR = 0xB8294A;

    public MythicInkItem(Properties properties) {
        super(SpellRarity.LEGENDARY, () -> ModFluids.MYTHIC_INK.get(), properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ancient_arcana.mythic_ink.rarity")
                .withStyle(Style.EMPTY.withColor(MAROON_TEXT_COLOR)));
        tooltip.add(Component.translatable("tooltip.ancient_arcana.mythic_ink.desc")
                .withStyle(Style.EMPTY.withColor(0x9FA8DA)));
    }
}
