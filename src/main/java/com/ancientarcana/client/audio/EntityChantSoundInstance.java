package com.ancientarcana.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/**
 * Plays Ancient spell chants and shout lines cleanly without distance cut-out during cinematic cameras.
 * - For the local casting player: relative=true & Attenuation.NONE so moving the camera away NEVER fades the voice.
 * - For other nearby spectators in multiplayer: spatialized with extended range around the caster.
 */
public class EntityChantSoundInstance extends AbstractTickableSoundInstance {
    private final Entity caster;
    private final boolean localCaster;

    public EntityChantSoundInstance(SoundEvent soundEvent, Entity caster, float volume, float pitch) {
        super(soundEvent, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.caster = caster;
        Minecraft mc = Minecraft.getInstance();
        this.localCaster = (mc.player != null && caster != null && caster.getId() == mc.player.getId());
        this.looping = false;
        this.delay = 0;
        this.volume = volume;
        this.pitch = pitch;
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
            this.y = caster.getY() + 1.4D;
            this.z = caster.getZ();
        }
    }

    public EntityChantSoundInstance(SoundEvent soundEvent, Entity caster, float volume) {
        this(soundEvent, caster, volume, 1.0F);
    }

    @Override
    public void tick() {
        if (this.caster == null || this.caster.isRemoved() || !this.caster.isAlive()) {
            this.stop();
            return;
        }
        if (!this.localCaster) {
            this.x = this.caster.getX();
            this.y = this.caster.getY() + 1.4D;
            this.z = this.caster.getZ();
        }
    }

    public void forceStop() {
        this.stop();
    }
}
