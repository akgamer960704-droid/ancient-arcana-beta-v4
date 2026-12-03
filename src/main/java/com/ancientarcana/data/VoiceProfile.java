package com.ancientarcana.data;

public enum VoiceProfile {
    MALE("male"),
    FEMALE("female");

    private final String id;

    VoiceProfile(String id) {
        this.id = id;
    }

    public String getId() {
        return this.id;
    }

    public static VoiceProfile fromId(String id) {
        if ("female".equalsIgnoreCase(id)) {
            return FEMALE;
        }
        return MALE;
    }
}
