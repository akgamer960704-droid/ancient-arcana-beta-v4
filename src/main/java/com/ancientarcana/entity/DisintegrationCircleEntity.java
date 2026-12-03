package com.ancientarcana.entity;

import com.ancientarcana.event.DisintegrationEvents;
import com.ancientarcana.registry.ModDamageTypes;
import com.ancientarcana.registry.ModEffects;
import com.ancientarcana.registry.ModEntities;
import com.ancientarcana.registry.ModSounds;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/**
 * 5x5 (2.5-block radius) Disintegration GeckoLib entity.
 * Plays the 32.0s 'ritual' animation synced to the voice chant, then switches to
 * the 3.0s 'impact' annihilation & telescoping collapse animation on execution.
 */
public class DisintegrationCircleEntity extends Entity implements GeoEntity {
    public static final float CIRCLE_RADIUS = 2.5F;       // 5x5 total diameter
    public static final int DEFAULT_CAST_TICKS = 640;     // 32.0 seconds
    public static final int POST_IMPACT_VISUAL_TICKS = 62; // 3.1s so the full 3.0s impact animation finishes cleanly

    private static final RawAnimation ANIM_RITUAL = RawAnimation.begin().thenPlay("ritual");
    private static final RawAnimation ANIM_IMPACT = RawAnimation.begin().thenPlay("impact");

    private static final EntityDataAccessor<Integer> DATA_TARGET_ID =
            SynchedEntityData.defineId(DisintegrationCircleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_AGE_TICKS =
            SynchedEntityData.defineId(DisintegrationCircleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DURATION_TICKS =
            SynchedEntityData.defineId(DisintegrationCircleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_EXECUTED =
            SynchedEntityData.defineId(DisintegrationCircleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_IMPACT_AGE =
            SynchedEntityData.defineId(DisintegrationCircleEntity.class, EntityDataSerializers.INT);

    private static final DustParticleOptions CRIMSON_MOTE = new DustParticleOptions(new Vector3f(0.92F, 0.12F, 0.18F), 1.4F);
    private static final DustParticleOptions GOLD_MOTE = new DustParticleOptions(new Vector3f(0.98F, 0.80F, 0.28F), 1.3F);
    private static final DustParticleOptions WHITE_MOTE = new DustParticleOptions(new Vector3f(1.0F, 0.99F, 0.97F), 1.5F);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private UUID casterUUID;
    private UUID targetUUID;
    private Vec3 trappedAnchorPos;

    public DisintegrationCircleEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public DisintegrationCircleEntity(Level level, LivingEntity caster, LivingEntity target, int castDurationTicks) {
        this(ModEntities.DISINTEGRATION_CIRCLE.get(), level);
        this.casterUUID = caster.getUUID();
        this.targetUUID = target.getUUID();
        this.trappedAnchorPos = target.position();
        this.setPos(target.getX(), target.getY(), target.getZ());
        this.entityData.set(DATA_TARGET_ID, target.getId());
        this.entityData.set(DATA_DURATION_TICKS, Math.max(20, castDurationTicks));
        this.entityData.set(DATA_AGE_TICKS, 0);
        this.entityData.set(DATA_EXECUTED, false);
        this.entityData.set(DATA_IMPACT_AGE, 0);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TARGET_ID, -1);
        this.entityData.define(DATA_AGE_TICKS, 0);
        this.entityData.define(DATA_DURATION_TICKS, DEFAULT_CAST_TICKS);
        this.entityData.define(DATA_EXECUTED, false);
        this.entityData.define(DATA_IMPACT_AGE, 0);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "disintegration_controller", 0, this::animationPredicate));
    }

    private PlayState animationPredicate(AnimationState<DisintegrationCircleEntity> state) {
        if (this.isExecuted()) {
            state.getController().setAnimation(ANIM_IMPACT);
        } else {
            state.getController().setAnimation(ANIM_RITUAL);
        }
        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public int getTargetId() {
        return this.entityData.get(DATA_TARGET_ID);
    }

    public int getRitualAge() {
        return this.entityData.get(DATA_AGE_TICKS);
    }

    public int getDurationTicks() {
        return this.entityData.get(DATA_DURATION_TICKS);
    }

    public boolean isExecuted() {
        return this.entityData.get(DATA_EXECUTED);
    }

    public int getImpactAge() {
        return this.entityData.get(DATA_IMPACT_AGE);
    }

    public float getProgress() {
        return Math.min(1.0F, getRitualAge() / (float) Math.max(1, getDurationTicks()));
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) {
            return;
        }

        ServerLevel serverLevel = (ServerLevel) this.level();

        if (isExecuted()) {
            int impactAge = getImpactAge() + 1;
            this.entityData.set(DATA_IMPACT_AGE, impactAge);
            if (impactAge >= POST_IMPACT_VISUAL_TICKS) {
                this.discard();
            }
            return;
        }

        LivingEntity caster = getCaster(serverLevel);
        if (caster == null || !caster.isAlive() || caster.isRemoved()) {
            releaseTarget(serverLevel);
            this.discard();
            return;
        }

        LivingEntity target = getTarget(serverLevel);
        if (target == null || !target.isAlive() || target.isRemoved()) {
            this.discard();
            return;
        }

        // Hold target frozen in place inside the 5x5 circle while still allowing ranged counterplay
        if (this.trappedAnchorPos == null) {
            this.trappedAnchorPos = target.position();
        }
        target.setDeltaMovement(Vec3.ZERO);
        target.hurtMarked = true;
        target.fallDistance = 0.0F;
        if (target.distanceToSqr(this.trappedAnchorPos) > 0.0025D) {
            if (target instanceof ServerPlayer targetPlayer) {
                targetPlayer.teleportTo(
                        serverLevel,
                        this.trappedAnchorPos.x,
                        this.trappedAnchorPos.y,
                        this.trappedAnchorPos.z,
                        targetPlayer.getYRot(),
                        targetPlayer.getXRot()
                );
            } else {
                target.setPos(this.trappedAnchorPos.x, this.trappedAnchorPos.y, this.trappedAnchorPos.z);
            }
        }
        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
        }

        // Refresh Sacred Daze (blindness-like haze + magic silence + mob ranged inaccuracy)
        target.addEffect(new MobEffectInstance(ModEffects.SACRED_DAZE.get(), 25, 0, false, false, true));

        if (target instanceof ServerPlayer targetPlayer) {
            MagicData md = MagicData.getPlayerMagicData(targetPlayer);
            if (md != null && md.isCasting()) {
                Utils.serverSideCancelCast(targetPlayer, true);
            }
        }

        int age = getRitualAge() + 1;
        this.entityData.set(DATA_AGE_TICKS, age);

        if (age == 100 || age == 320 || age == 560) {
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.15F + (age / 1200.0F));
        }

        if (age > getDurationTicks() + 40) {
            releaseTarget(serverLevel);
            this.discard();
        }
    }

    public void triggerExecution(ServerLevel serverLevel, LivingEntity caster) {
        if (isExecuted()) {
            return;
        }
        this.entityData.set(DATA_EXECUTED, true);
        this.entityData.set(DATA_IMPACT_AGE, 0);

        LivingEntity target = getTarget(serverLevel);

        // Heavy layered impact bang audible across the battlefield (caster also receives non-attenuated bang packet)
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.6F, 0.56F);
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.2F, 0.88F);
        serverLevel.playSound(null, this.blockPosition(), ModSounds.DISINTEGRATION_IMPACT.get(), SoundSource.PLAYERS, 2.4F, 0.96F);

        if (target != null && target.isAlive()) {
            target.removeEffect(ModEffects.SACRED_DAZE.get());
            DisintegrationEvents.markDisintegrated(target.getUUID(), serverLevel.getGameTime());

            DamageSource disintegrationSource = new DamageSource(
                    serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ModDamageTypes.DISINTEGRATION),
                    this,
                    caster
            );

            if (caster instanceof ServerPlayer serverPlayer) {
                target.setLastHurtByPlayer(serverPlayer);
            }
            target.setLastHurtByMob(caster);
            target.invulnerableTime = 0;

            target.hurt(disintegrationSource, 1_000_000.0F);

            if (target.isAlive()) {
                target.invulnerableTime = 0;
                if (caster instanceof ServerPlayer serverPlayer) {
                    target.setLastHurtByPlayer(serverPlayer);
                }
                target.setHealth(0.0F);
                target.die(disintegrationSource);
            }

            // Crimson, gold, and white impact burst (zero block griefing)
            double tx = target.getX();
            double ty = target.getY() + target.getBbHeight() * 0.5D;
            double tz = target.getZ();
            serverLevel.sendParticles(WHITE_MOTE, tx, ty, tz, 55, 1.2D, 2.2D, 1.2D, 0.08D);
            serverLevel.sendParticles(GOLD_MOTE, tx, ty, tz, 65, 1.5D, 2.4D, 1.5D, 0.1D);
            serverLevel.sendParticles(CRIMSON_MOTE, tx, ty, tz, 65, 1.6D, 2.2D, 1.6D, 0.09D);
            serverLevel.sendParticles(ParticleTypes.FLASH, tx, ty + 0.5D, tz, 3, 0.2D, 0.4D, 0.2D, 0.0D);
        }
    }

    public void abortRitual(ServerLevel serverLevel) {
        releaseTarget(serverLevel);
        this.discard();
    }

    private void releaseTarget(ServerLevel serverLevel) {
        LivingEntity target = getTarget(serverLevel);
        if (target != null) {
            target.removeEffect(ModEffects.SACRED_DAZE.get());
        }
    }

    private LivingEntity getCaster(ServerLevel level) {
        if (this.casterUUID == null) {
            return null;
        }
        Entity e = level.getEntity(this.casterUUID);
        return e instanceof LivingEntity living ? living : null;
    }

    private LivingEntity getTarget(ServerLevel level) {
        if (this.targetUUID == null) {
            return null;
        }
        Entity e = level.getEntity(this.targetUUID);
        return e instanceof LivingEntity living ? living : null;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Caster")) {
            this.casterUUID = tag.getUUID("Caster");
        }
        if (tag.hasUUID("Target")) {
            this.targetUUID = tag.getUUID("Target");
        }
        if (tag.contains("AnchorX")) {
            this.trappedAnchorPos = new Vec3(tag.getDouble("AnchorX"), tag.getDouble("AnchorY"), tag.getDouble("AnchorZ"));
        }
        this.entityData.set(DATA_AGE_TICKS, tag.getInt("AgeTicks"));
        this.entityData.set(DATA_DURATION_TICKS, Math.max(20, tag.getInt("DurationTicks")));
        this.entityData.set(DATA_EXECUTED, tag.getBoolean("Executed"));
        this.entityData.set(DATA_IMPACT_AGE, tag.getInt("ImpactAge"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.casterUUID != null) {
            tag.putUUID("Caster", this.casterUUID);
        }
        if (this.targetUUID != null) {
            tag.putUUID("Target", this.targetUUID);
        }
        if (this.trappedAnchorPos != null) {
            tag.putDouble("AnchorX", this.trappedAnchorPos.x);
            tag.putDouble("AnchorY", this.trappedAnchorPos.y);
            tag.putDouble("AnchorZ", this.trappedAnchorPos.z);
        }
        tag.putInt("AgeTicks", getRitualAge());
        tag.putInt("DurationTicks", getDurationTicks());
        tag.putBoolean("Executed", isExecuted());
        tag.putInt("ImpactAge", getImpactAge());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160.0D * 160.0D;
    }
}
