package com.ancientarcana.client;

import com.ancientarcana.data.VoiceProfile;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class ClientAncientState {
    private static boolean ritualLocked = false;
    private static double lockX, lockY, lockZ;
    private static VoiceProfile voiceProfile = VoiceProfile.MALE;

    private static boolean forgeActive = false;
    private static boolean forgeReadyToClaim = false;
    private static int forgeTicksRemaining = 0;
    private static int forgeTotalTicks = 1200;
    private static String forgeLabel = "";
    @Nullable
    private static ResourceLocation forgeFirstIcon = null;
    @Nullable
    private static ResourceLocation forgeSecondIcon = null;

    public static void setRitualLocked(boolean locked, double x, double y, double z) {
        ritualLocked = locked;
        lockX = x;
        lockY = y;
        lockZ = z;
    }

    public static boolean isRitualLocked() {
        return ritualLocked;
    }

    public static double getLockX() {
        return lockX;
    }

    public static double getLockY() {
        return lockY;
    }

    public static double getLockZ() {
        return lockZ;
    }

    public static VoiceProfile getVoiceProfile() {
        return voiceProfile;
    }

    public static void setVoiceProfile(VoiceProfile profile) {
        voiceProfile = profile == null ? VoiceProfile.MALE : profile;
    }

    public static void updateForgeState(
            boolean active,
            boolean readyToClaim,
            int remaining,
            int total,
            String label,
            @Nullable ResourceLocation firstIcon,
            @Nullable ResourceLocation secondIcon) {
        forgeActive = active;
        forgeReadyToClaim = readyToClaim;
        forgeTicksRemaining = Math.max(0, remaining);
        forgeTotalTicks = Math.max(1, total);
        forgeLabel = label == null ? "" : label;
        forgeFirstIcon = firstIcon;
        forgeSecondIcon = secondIcon;
    }

    /** True while actively forging (countdown > 0). */
    public static boolean isForgeActive() {
        return forgeActive && !forgeReadyToClaim && forgeTicksRemaining > 0;
    }

    /** True while either actively forging OR completed & waiting to be claimed from the center slot. */
    public static boolean shouldShowForgeHud() {
        return forgeActive || forgeReadyToClaim;
    }

    public static boolean isForgeReadyToClaim() {
        return forgeReadyToClaim;
    }

    public static int getForgeTicksRemaining() {
        return forgeTicksRemaining;
    }

    public static int getForgeTotalTicks() {
        return forgeTotalTicks;
    }

    public static String getForgeLabel() {
        return forgeLabel;
    }

    @Nullable
    public static ResourceLocation getForgeFirstIcon() {
        return forgeFirstIcon;
    }

    @Nullable
    public static ResourceLocation getForgeSecondIcon() {
        return forgeSecondIcon;
    }

    public static void tickForgeCountdownClient() {
        if (forgeActive && !forgeReadyToClaim && forgeTicksRemaining > 0) {
            forgeTicksRemaining--;
        }
    }

    public static void resetAll() {
        ritualLocked = false;
        forgeActive = false;
        forgeReadyToClaim = false;
        forgeTicksRemaining = 0;
        forgeLabel = "";
        forgeFirstIcon = null;
        forgeSecondIcon = null;
    }
}
