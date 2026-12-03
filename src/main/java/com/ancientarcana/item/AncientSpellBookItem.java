package com.ancientarcana.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.item.SpellBook;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.SlotContext;

import java.util.List;
import java.util.UUID;

/**
 * Ancient Spellbook:
 * - 12 Spell Slots
 * - 500 base Max Mana (upgradeable with Ancient Mana Upgrade Orbs up to 999,999)
 * - +20% All-School Spell Power boost (AttributeRegistry.SPELL_POWER, MULTIPLY_BASE)
 */
public class AncientSpellBookItem extends SpellBook {
    public static final int SPELL_SLOTS = 12;
    public static final int BASE_MAX_MANA = 500;
    public static final int MAX_MANA_CAP = 999_999;
    public static final double ALL_SCHOOL_SPELL_POWER_BOOST = 0.20D;
    public static final String NBT_BONUS_MANA = "AncientBonusMana";
    public static final String NBT_UPGRADE_COUNT = "AncientManaUpgrades";

    private static final UUID ANCIENT_BOOK_MANA_UUID = UUID.fromString("a71c5e14-8b2d-4c4e-92a1-5b9d73f01201");
    private static final UUID ANCIENT_BOOK_POWER_UUID = UUID.fromString("b94e7a22-3d1f-4e8b-a610-9c2f81e45202");

    public AncientSpellBookItem() {
        super(SPELL_SLOTS, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    public static int getBonusMana(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return 0;
        }
        return Math.max(0, tag.getInt(NBT_BONUS_MANA));
    }

    public static int getUpgradeCount(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return 0;
        }
        return Math.max(0, tag.getInt(NBT_UPGRADE_COUNT));
    }

    public static int getTotalMaxMana(ItemStack stack) {
        return Math.min(MAX_MANA_CAP, BASE_MAX_MANA + getBonusMana(stack));
    }

    public static boolean canUpgradeMana(ItemStack stack) {
        return getTotalMaxMana(stack) < MAX_MANA_CAP;
    }

    public static void addBonusMana(ItemStack stack, int amount) {
        int currentTotal = getTotalMaxMana(stack);
        int newTotal = Math.min(MAX_MANA_CAP, currentTotal + amount);
        int newBonus = Math.max(0, newTotal - BASE_MAX_MANA);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(NBT_BONUS_MANA, newBonus);
        tag.putInt(NBT_UPGRADE_COUNT, getUpgradeCount(stack) + 1);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid, ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        int totalMana = getTotalMaxMana(stack);
        modifiers.put(
                AttributeRegistry.MAX_MANA.get(),
                new AttributeModifier(
                        ANCIENT_BOOK_MANA_UUID,
                        "Ancient Spellbook Max Mana",
                        totalMana,
                        AttributeModifier.Operation.ADDITION
                )
        );
        modifiers.put(
                AttributeRegistry.SPELL_POWER.get(),
                new AttributeModifier(
                        ANCIENT_BOOK_POWER_UUID,
                        "Ancient Spellbook All-School Spell Power",
                        ALL_SCHOOL_SPELL_POWER_BOOST,
                        AttributeModifier.Operation.MULTIPLY_BASE
                )
        );
        return modifiers;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.ancient_arcana.ancient_spell_book.exclusive")
                .withStyle(Style.EMPTY.withColor(0xD4AF37)));
        tooltip.add(Component.translatable("tooltip.ancient_arcana.ancient_spell_book.power_boost")
                .withStyle(Style.EMPTY.withColor(0x67E8F9)));
        int upgrades = getUpgradeCount(stack);
        if (upgrades > 0) {
            tooltip.add(Component.translatable(
                    "tooltip.ancient_arcana.ancient_spell_book.upgrades",
                    upgrades,
                    String.format("%,d", getTotalMaxMana(stack)),
                    String.format("%,d", MAX_MANA_CAP)
            ).withStyle(ChatFormatting.AQUA));
        }
    }
}
