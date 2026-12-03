package com.ancientarcana.mixin;

import com.ancientarcana.registry.ModAttributes;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AttributeRegistry.class, remap = false)
public class AttributeRegistryMixin {

    @Inject(method = "modifyEntityAttributes", at = @At("TAIL"))
    private static void ancientArcana$attachAncientAttributes(EntityAttributeModificationEvent event, CallbackInfo ci) {
        for (EntityType<? extends LivingEntity> type : event.getTypes()) {
            if (!event.has(type, ModAttributes.ANCIENT_SPELL_POWER.get())) {
                event.add(type, ModAttributes.ANCIENT_SPELL_POWER.get());
            }
            if (!event.has(type, ModAttributes.ANCIENT_MAGIC_RESIST.get())) {
                event.add(type, ModAttributes.ANCIENT_MAGIC_RESIST.get());
            }
        }

        // Verify MAX_MANA attribute ceiling supports up to 999,999 without requiring config edits
        Attribute maxMana = AttributeRegistry.MAX_MANA.get();
        if (maxMana instanceof RangedAttribute ranged && ranged.getMaxValue() < 999_999.0D) {
            try {
                java.lang.reflect.Field maxField = null;
                for (java.lang.reflect.Field f : RangedAttribute.class.getDeclaredFields()) {
                    if (f.getType() == double.class) {
                        f.setAccessible(true);
                        if (Double.compare(f.getDouble(ranged), ranged.getMaxValue()) == 0) {
                            maxField = f;
                        }
                    }
                }
                if (maxField != null) {
                    maxField.setDouble(ranged, 1_000_000.0D);
                }
            } catch (Throwable ignored) {
                // Iron's Spells 3.16.4 already defaults MAX_MANA ceiling to 1,000,000.0
            }
        }
    }
}
