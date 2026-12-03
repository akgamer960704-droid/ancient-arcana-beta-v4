package com.ancientarcana.spell;

import net.minecraft.resources.ResourceLocation;

public interface IAncientSpell {
    /** True if this spell is an unstoppable long-chant Mythic ritual (locks caster in place, cannot be cancelled). */
    default boolean isUnstoppableMythic() {
        return false;
    }

    /** True if this spell is the final-page ultimate unlocked only after learning all other Ancient spells. */
    default boolean isForgemasterUltimate() {
        return false;
    }

    /** True if this spell was forged via Ancient Forgemaster (uses dynamic split icon & fused scroll, no voice chant). */
    default boolean isFusedSpell() {
        return false;
    }

    /** True if this spell uses separate Male/Female chant + spell-name voice clips. */
    default boolean usesVoiceChant() {
        return false;
    }

    /**
     * Opt-in flag for the native Ancient Cinematic Camera (automatic F1 HUD hide + smooth choreographed angles).
     * Disabled by default; enabled only on specifically approved spells (e.g., Disintegration).
     */
    default boolean usesCinematicCamera() {
        return false;
    }

    /** Returns the transparent dark-ink sketch texture rendered directly onto the 3D Ancient Grimoire pages. */
    ResourceLocation getGrimoireSketchIcon();

    /** Short category label for Grimoire ordering. */
    default String getGrimoireCategory() {
        return "annihilation";
    }
}
