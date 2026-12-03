package com.ancientarcana.client.audio;

import com.ancientarcana.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/**
 * Low-volume atmospheric background music (spell_cast_bg.ogg) played during Ancient spell casting.
 * - Uses relative=true & Attenuation.NONE for the local caster so it stays steady during cinematic camera orbits.
 * - Capped at 0.18F (and ducks to 0.10F during the spell-name shout) so chant and shout stay crystal clear.
 */
public class SpellCastAmbientSoundInstance extends AbstractTickableSoundInstance {
    private static final float NORMAL_TARGET_VOLUME = 0.18F;
    private static final float DUCKED_TARGET_VOLUME = 0.10F;
    private static final float FADE_IN_STEP = 0.012F;
    private static final float FADE_OUT_STEP = 0.018F;

    private final Entity caster;
    private final boolean localCaster;
    private boolean ducked = false;
    private boolean fadingOut = false;

    public SpellCastAmbientSoundInstance(Entity caster) {
        super(ModSounds.SPELL_CAST_AMBIENT.get(), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
        this.caster = caster;
        Minecraft mc = Minecraft.getInstance();
        this.localCaster = (mc.player != null && caster != null && caster.getId() == mc.player.getId());
        this.looping = false;
        this.delay = 0;
        this.volume = 0.01F;
        this.pitch = 1.0F;
        if (this.localCaster) {
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.x = 0.0D;
            this.y = 0.0D;
            this.z = 0.0D;
        } else {
            this.relative = false;
            this.attenuation = Attenuation.LINEAR;
            this.x = caster.getX();
            this.y = caster.getY() + 1.2D;
            this.z = caster.getZ();
        }
    }

    @Override
    public void tick() {
        if (this.caster == null || this.caster.isRemoved() || !this.caster.isAlive()) {
            this.fadingOut = true;
        } else if (!this.localCaster) {
            this.x = this.caster.getX();
            this.y = this.caster.getY() + 1.2D;
            this.z = this.caster.getZ();
        }

        if (this.fadingOut) {
            this.volume = Math.max(0.0F, this.volume - FADE_OUT_STEP);
            if (this.volume <= 0.005F) {
                this.stop();
            }
            return;
        }

        float target = this.ducked ? DUCKED_TARGET_VOLUME : NORMAL_TARGET_VOLUME;
        if (this.volume < target) {
            this.volume = Math.min(target, this.volume + FADE_IN_STEP);
        } else if (this.volume > target) {
            this.volume = Math.max(target, this.volume - FADE_OUT_STEP);
        }
    }

    public void setDucked(boolean ducked) {
        this.ducked = ducked;
    }

    public void beginFadeOut() {
        this.fadingOut = true;
    }

    public void forceStop() {
        this.stop();
    }
}
