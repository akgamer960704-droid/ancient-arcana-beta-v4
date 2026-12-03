package com.ancientarcana.spell;

import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import net.minecraft.world.entity.LivingEntity;

import java.util.UUID;

public class DisintegrationCastData extends TargetEntityCastData {
    private UUID circleEntityUUID;
    private boolean namePlayed = false;

    public DisintegrationCastData(LivingEntity target) {
        super(target);
    }

    public UUID getCircleEntityUUID() {
        return this.circleEntityUUID;
    }

    public void setCircleEntityUUID(UUID uuid) {
        this.circleEntityUUID = uuid;
    }

    public boolean isNamePlayed() {
        return this.namePlayed;
    }

    public void markNamePlayed() {
        this.namePlayed = true;
    }
}
