package com.ancientarcana.item;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class AncientManaUpgradeOrbItem extends Item {
    public static final int MANA_BONUS = 1000;

    public AncientManaUpgradeOrbItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.ancient_arcana.ancient_mana_upgrade_orb.bonus", MANA_BONUS)
                .withStyle(Style.EMPTY.withColor(0x67E8F9)));
        tooltip.add(Component.translatable("tooltip.ancient_arcana.ancient_mana_upgrade_orb.target")
                .withStyle(Style.EMPTY.withColor(0xD4AF37)));
    }
}
