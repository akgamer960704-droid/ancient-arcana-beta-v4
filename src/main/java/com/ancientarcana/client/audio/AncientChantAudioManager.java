package com.ancientarcana.client.audio;

import com.ancientarcana.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AncientChantAudioManager {
    private static final Map<Integer, List<EntityChantSoundInstance>> ACTIVE_CHANTS = new ConcurrentHashMap<>();
    private static final Map<Integer, SpellCastAmbientSoundInstance> ACTIVE_CAST_BG = new ConcurrentHashMap<>();
    private static ForgemasterAmbientSoundInstance activeForgeMusic = null;

    /**
     * Plays a voice chant or commanding spell-name shout on the entity.
     * - When shoutBoost is true, plays a synchronized reinforcement layer and gently ducks ambient music
     *   so the spell name sounds noticeably louder than the chant (like shouting the spell).
     */
    public static void playForEntity(int entityId, ResourceLocation soundId, float volume, boolean startAmbientBg, boolean shoutBoost) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(entityId);
        if (entity == null) {
            return;
        }
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(soundId);
        if (sound == null) {
            return;
        }

        // Stop only previous voice lines on this entity (keep ambient music alive across chant -> shout)
        stopVoiceOnly(entityId);

        List<EntityChantSoundInstance> layers = new ArrayList<>(2);
        EntityChantSoundInstance primary = new EntityChantSoundInstance(sound, entity, volume, 1.0F);
        layers.add(primary);
        mc.getSoundManager().play(primary);

        // Clean OpenAL vocal reinforcement for the spell-name shout so it genuinely cuts above the chant
        if (shoutBoost) {
            EntityChantSoundInstance boostLayer = new EntityChantSoundInstance(sound, entity, 0.48F, 1.0F);
            layers.add(boostLayer);
            mc.getSoundManager().play(boostLayer);
            SpellCastAmbientSoundInstance bg = ACTIVE_CAST_BG.get(entityId);
            if (bg != null) {
                bg.setDucked(true);
            }
        }

        ACTIVE_CHANTS.put(entityId, layers);

        if (startAmbientBg) {
            startCastAmbientForEntity(entityId);
        }
    }

    public static void playForEntity(int entityId, ResourceLocation soundId, float volume, boolean startAmbientBg) {
        playForEntity(entityId, soundId, volume, startAmbientBg, false);
    }

    public static void playForEntity(int entityId, ResourceLocation soundId, float volume) {
        playForEntity(entityId, soundId, volume, false, false);
    }

    /**
     * Plays a crisp, heavy multi-layered impact bang directly on the caster's client when Disintegration strikes,
     * ensuring full punch even while the cinematic camera is pulled back behind the player.
     */
    public static void playImpactBangForLocalCaster() {
        Minecraft mc = Minecraft.getInstance();
        SoundManager sm = mc.getSoundManager();
        sm.play(SimpleSoundInstance.forUI(SoundEvents.GENERIC_EXPLODE, 0.56F, 0.90F));
        sm.play(SimpleSoundInstance.forUI(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.88F, 0.82F));
        sm.play(SimpleSoundInstance.forUI(ModSounds.DISINTEGRATION_IMPACT.get(), 0.96F, 0.72F));
    }

    public static void startCastAmbientForEntity(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(entityId);
        if (entity == null) {
            return;
        }
        SpellCastAmbientSoundInstance existing = ACTIVE_CAST_BG.get(entityId);
        if (existing != null && mc.getSoundManager().isActive(existing)) {
            existing.setDucked(false);
            return;
        }
        if (existing != null) {
            existing.forceStop();
            mc.getSoundManager().stop(existing);
        }
        mc.getMusicManager().stopPlaying();
        SpellCastAmbientSoundInstance bgInst = new SpellCastAmbientSoundInstance(entity);
        ACTIVE_CAST_BG.put(entityId, bgInst);
        mc.getSoundManager().play(bgInst);
    }

    /** Fades out ONLY the ambient background music without cutting off the tail of the spell-name shout. */
    public static void fadeAmbientForEntity(int entityId) {
        SpellCastAmbientSoundInstance previousBg = ACTIVE_CAST_BG.remove(entityId);
        if (previousBg != null) {
            previousBg.beginFadeOut();
        }
    }

    public static void stopForEntity(int entityId) {
        stopVoiceOnly(entityId);
        fadeAmbientForEntity(entityId);
    }

    private static void stopVoiceOnly(int entityId) {
        SoundManager sm = Minecraft.getInstance().getSoundManager();
        List<EntityChantSoundInstance> prev = ACTIVE_CHANTS.remove(entityId);
        if (prev != null) {
            for (EntityChantSoundInstance inst : prev) {
                inst.forceStop();
                sm.stop(inst);
            }
        }
    }

    public static void syncForgemasterMusic(boolean active) {
        Minecraft mc = Minecraft.getInstance();
        SoundManager soundManager = mc.getSoundManager();
        if (active) {
            if (activeForgeMusic == null || !soundManager.isActive(activeForgeMusic)) {
                mc.getMusicManager().stopPlaying();
                activeForgeMusic = new ForgemasterAmbientSoundInstance();
                soundManager.play(activeForgeMusic);
            }
        } else if (activeForgeMusic != null) {
            activeForgeMusic.beginFadeOut();
            activeForgeMusic = null;
        }
    }

    public static void stopAll() {
        SoundManager soundManager = Minecraft.getInstance().getSoundManager();
        for (List<EntityChantSoundInstance> list : ACTIVE_CHANTS.values()) {
            for (EntityChantSoundInstance inst : list) {
                inst.forceStop();
                soundManager.stop(inst);
            }
        }
        ACTIVE_CHANTS.clear();
        for (SpellCastAmbientSoundInstance bg : ACTIVE_CAST_BG.values()) {
            bg.forceStop();
            soundManager.stop(bg);
        }
        ACTIVE_CAST_BG.clear();
        if (activeForgeMusic != null) {
            soundManager.stop(activeForgeMusic);
            activeForgeMusic = null;
        }
    }
}
