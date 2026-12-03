package com.ancientarcana.client.audio;

import com.ancientarcana.client.ClientAncientState;
import com.ancientarcana.registry.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/**
 * Gentle background music (forgemaster_bg.ogg) while Ancient Forgemaster is actively forging.
 * Tuned softly to 0.28F with gradual fade-in/fade-out so it stays pleasant and non-intrusive.
 */
public class ForgemasterAmbientSoundInstance extends AbstractTickableSoundInstance {
    private static final float TARGET_VOLUME = 0.28F;
    private static final float FADE_IN_STEP = 0.010F;
    private static final float FADE_OUT_STEP = 0.018F;
    private boolean fadingOut = false;

    public ForgemasterAmbientSoundInstance() {
        super(ModSounds.FORGEMASTER_AMBIENT.get(), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.looping = true;
        this.delay = 0;
        this.volume = 0.01F;
        this.pitch = 1.0F;
        this.relative = true;
        this.attenuation = Attenuation.NONE;
    }

    @Override
    public void tick() {
        if (!ClientAncientState.isForgeActive()) {
            this.fadingOut = true;
        }
        if (this.fadingOut) {
            this.volume = Math.max(0.0F, this.volume - FADE_OUT_STEP);
            if (this.volume <= 0.005F) {
                this.stop();
            }
        } else if (this.volume < TARGET_VOLUME) {
            this.volume = Math.min(TARGET_VOLUME, this.volume + FADE_IN_STEP);
        }
    }

    public void beginFadeOut() {
        this.fadingOut = true;
    }
}
