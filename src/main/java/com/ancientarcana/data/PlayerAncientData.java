package com.ancientarcana.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

public class PlayerAncientData {
    private static final String ROOT_TAG = "AncientArcanaData";
    private static final String KEY_VOICE = "VoiceProfile";

    private static CompoundTag getOrCreateRoot(Player player) {
        CompoundTag persisted = player.getPersistentData();
        CompoundTag forgePersisted = persisted.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains(Player.PERSISTED_NBT_TAG)) {
            persisted.put(Player.PERSISTED_NBT_TAG, forgePersisted);
        }
        if (!forgePersisted.contains(ROOT_TAG)) {
            forgePersisted.put(ROOT_TAG, new CompoundTag());
        }
        return forgePersisted.getCompound(ROOT_TAG);
    }

    /** Silently defaults to MALE without ever interrupting gameplay with a popup. */
    public static VoiceProfile getVoiceProfile(Player player) {
        CompoundTag root = getOrCreateRoot(player);
        if (!root.contains(KEY_VOICE)) {
            return VoiceProfile.MALE;
        }
        return VoiceProfile.fromId(root.getString(KEY_VOICE));
    }

    public static void setVoiceProfile(Player player, VoiceProfile profile) {
        CompoundTag root = getOrCreateRoot(player);
        root.putString(KEY_VOICE, profile.getId());
    }

    public static void copyFrom(Player oldPlayer, Player newPlayer) {
        CompoundTag oldRoot = getOrCreateRoot(oldPlayer);
        CompoundTag newPersisted = newPlayer.getPersistentData();
        CompoundTag newForge = newPersisted.getCompound(Player.PERSISTED_NBT_TAG);
        newForge.put(ROOT_TAG, oldRoot.copy());
        newPersisted.put(Player.PERSISTED_NBT_TAG, newForge);
    }
}
