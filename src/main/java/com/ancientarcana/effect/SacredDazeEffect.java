package com.ancientarcana.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.List;

/**
 * Applied to a target trapped inside Disintegration's 5x5 Sacred Prism.
 * - Cannot be cured by milk buckets while the ritual is active.
 * - Silences magic casting, freezes movement, adds projectile spread to mobs,
 *   and pulls a dense luminous white-gold fog (blindness-like, no shader) over trapped players.
 */
public class SacredDazeEffect extends MobEffect {
    public SacredDazeEffect() {
        super(MobEffectCategory.HARMFUL, 0xFFF3C8);
    }

    @Override
    public List<ItemStack> getCurativeItems() {
        return Collections.emptyList();
    }
}
