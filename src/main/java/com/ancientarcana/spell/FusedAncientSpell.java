package com.ancientarcana.spell;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.forgemaster.DelayedCastScheduler;
import com.ancientarcana.forgemaster.FusedActiveCastManager;
import com.ancientarcana.registry.ModSchools;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.ICastData;
import io.redspace.ironsspellbooks.api.spells.ICastDataSerializable;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.PlayerRecasts;
import io.redspace.ironsspellbooks.capabilities.magic.RecastInstance;
import io.redspace.ironsspellbooks.capabilities.magic.RecastResult;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Dynamic Level 1 Ancient School spell created by fusing 2 max-level Legendary spells in Ancient Forgemaster:
 * 1. Long-Cast / Continuous + Multicast:
 *    - Launches the Long/Continuous spell in parallel via FusedActiveCastManager (live look-target tracking)
 *      so you can immediately start firing all Multicast charges under ONE unified Fused Recast bar!
 * 2. Multicast + Multicast:
 *    - Both spells continuously fire together on every multicast charge under ONE unified Fused Recast bar!
 * 3. Long-Cast + Long-Cast (or Continuous + Continuous):
 *    - Single shared timer (Math.max) forwarding pre-cast, tick, live targets, and synchronized execution together!
 */
public class FusedAncientSpell extends AbstractSpell implements IAncientSpell, IFusedSpellInfo {
    private static final ResourceLocation FALLBACK_SKETCH = AncientArcana.id("textures/gui/grimoire/ancient_forgemaster_sketch.png");
    private static final int DEFAULT_RECAST_WINDOW_TICKS = 200; // 10 seconds to spend multicast charges

    private final ResourceLocation fusedId;
    private final AbstractSpell firstSpell;
    private final AbstractSpell secondSpell;
    private final int firstMaxLevel;
    private final int secondMaxLevel;
    private final boolean firstIsMulticast;
    private final boolean secondIsMulticast;
    private final CastType combinedCastType;
    private final DefaultConfig config;
    private String customName;

    /** Isolated PlayerRecasts that never syncs duplicate sub-spell recast bars to the client HUD. */
    private static class SilentPlayerRecasts extends PlayerRecasts {
        @Override
        public void syncAllToPlayer() {
        }

        @Override
        public void syncToPlayer(RecastInstance recastInstance) {
        }

        @Override
        public void syncRemoveToPlayer(String spellId) {
        }
    }

    public static class FusedCastData implements ICastData {
        public boolean firedOneShot = false;
        public int channelTicks = 0;
        public MagicData firstSubData;
        public MagicData secondSubData;

        @Override
        public void reset() {
            this.firedOneShot = false;
            this.channelTicks = 0;
            this.firstSubData = null;
            this.secondSubData = null;
        }
    }

    public FusedAncientSpell(ResourceLocation fusedId, AbstractSpell firstSpell, AbstractSpell secondSpell, @Nullable String customName) {
        this.fusedId = fusedId;
        this.firstSpell = firstSpell;
        this.secondSpell = secondSpell;
        this.firstMaxLevel = Math.max(1, firstSpell.getMaxLevel());
        this.secondMaxLevel = Math.max(1, secondSpell.getMaxLevel());
        this.firstIsMulticast = firstSpell.getRecastCount(this.firstMaxLevel, null) > 1;
        this.secondIsMulticast = secondSpell.getRecastCount(this.secondMaxLevel, null) > 1;
        this.customName = (customName != null && !customName.isBlank()) ? customName.trim() : null;
        this.combinedCastType = resolveCombinedCastType();

        this.baseManaCost = firstSpell.getManaCost(firstMaxLevel) + secondSpell.getManaCost(secondMaxLevel);
        this.manaCostPerLevel = 0;
        this.baseSpellPower = 100;
        this.spellPowerPerLevel = 0;
        this.castTime = resolveCombinedCastTime();

        double combinedCooldownSec = (firstSpell.getSpellCooldown() + secondSpell.getSpellCooldown()) / 20.0D;
        this.config = new DefaultConfig()
                .setMinRarity(SpellRarity.LEGENDARY)
                .setSchoolResource(ModSchools.ANCIENT_RESOURCE)
                .setMaxLevel(1)
                .setCooldownSeconds(Math.max(1.0D, combinedCooldownSec))
                .setAllowCrafting(false)
                .build();
    }

    private CastType resolveCombinedCastType() {
        // Any fusion involving a Multicast spell executes via INSTANT so MagicData.isCasting() never blocks multicasting!
        if (this.firstIsMulticast || this.secondIsMulticast) {
            return CastType.INSTANT;
        }
        CastType a = this.firstSpell.getCastType();
        CastType b = this.secondSpell.getCastType();
        if (a == CastType.CONTINUOUS || b == CastType.CONTINUOUS) {
            return CastType.CONTINUOUS;
        }
        if (a == CastType.LONG || b == CastType.LONG) {
            return CastType.LONG;
        }
        return CastType.INSTANT;
    }

    private int resolveCombinedCastTime() {
        if (this.combinedCastType == CastType.INSTANT) {
            return 0;
        }
        // Single shared timer for Long+Long, Continuous+Continuous, or Long+Instant!
        return Math.max(
                this.firstSpell.getCastTime(this.firstMaxLevel),
                this.secondSpell.getCastTime(this.secondMaxLevel)
        );
    }

    public static MagicData createIsolatedMagicData(LivingEntity entity) {
        MagicData sub = (entity instanceof ServerPlayer sp) ? new MagicData(sp) : new MagicData();
        sub.setPlayerRecasts(new SilentPlayerRecasts());
        return sub;
    }

    /**
     * Ensures targeted spells always receive the entity currently under the player's crosshair
     * (prevents "This spell requires a target." failures when combined with multicast or dual casts).
     */
    public static void refreshLookTargetIfNeeded(
            Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, MagicData subData) {
        HitResult hit = Utils.raycastForEntity(level, caster, 36.0F, true, 0.35F);
        if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity living && living.isAlive()) {
            subData.setAdditionalCastData(new TargetEntityCastData(living));
        } else if (subData.getAdditionalCastData() == null) {
            // Fall back to sub-spell's own pre-cast check cleanly without spamming chat errors
            spell.checkPreCastConditions(level, spellLevel, caster, subData);
        }
    }

    public AbstractSpell getFirstSpell() {
        return this.firstSpell;
    }

    public AbstractSpell getSecondSpell() {
        return this.secondSpell;
    }

    public void setCustomName(@Nullable String name) {
        this.customName = (name != null && !name.isBlank()) ? name.trim() : null;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return this.fusedId;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return this.config;
    }

    @Override
    public SchoolType getSchoolType() {
        return ModSchools.ANCIENT.get();
    }

    @Override
    public CastType getCastType() {
        return this.combinedCastType;
    }

    @Override
    public int getRecastCount(int spellLevel, @Nullable LivingEntity entity) {
        int a = this.firstSpell.getRecastCount(this.firstMaxLevel, entity);
        int b = this.secondSpell.getRecastCount(this.secondMaxLevel, entity);
        if (a > 1 || b > 1) {
            return Math.max(a, b);
        }
        return 0;
    }

    @Override
    public int getMaxLevel() {
        return 1;
    }

    @Override
    public int getMinRarity() {
        return SpellRarity.LEGENDARY.getValue();
    }

    @Override
    public SpellRarity getRarity(int level) {
        return SpellRarity.LEGENDARY;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public boolean allowLooting() {
        return false;
    }

    @Override
    public boolean allowCrafting() {
        return false;
    }

    @Override
    public boolean requiresLearning() {
        return false;
    }

    @Override
    public boolean isFusedSpell() {
        return true;
    }

    @Override
    public boolean usesVoiceChant() {
        return false;
    }

    @Override
    public ResourceLocation getGrimoireSketchIcon() {
        return FALLBACK_SKETCH;
    }

    @Override
    @Nullable
    public ResourceLocation getFirstSpellIcon() {
        return this.firstSpell.getSpellIconResource();
    }

    @Override
    @Nullable
    public ResourceLocation getSecondSpellIcon() {
        return this.secondSpell.getSpellIconResource();
    }

    @Override
    public int getManaCost(int level) {
        return this.firstSpell.getManaCost(this.firstMaxLevel) + this.secondSpell.getManaCost(this.secondMaxLevel);
    }

    @Override
    public int getSpellCooldown() {
        return this.firstSpell.getSpellCooldown() + this.secondSpell.getSpellCooldown();
    }

    @Override
    public int getCastTime(int spellLevel) {
        return resolveCombinedCastTime();
    }

    @Override
    public MutableComponent getDisplayName(Player player) {
        if (this.customName != null && !this.customName.isEmpty()) {
            return Component.literal(this.customName);
        }
        return this.firstSpell.getDisplayName(player)
                .copy()
                .append(Component.literal(" + "))
                .append(this.secondSpell.getDisplayName(player));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return this.firstSpell.getCastStartSound().isPresent()
                ? this.firstSpell.getCastStartSound()
                : this.secondSpell.getCastStartSound();
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return this.firstSpell.getCastFinishSound().isPresent()
                ? this.firstSpell.getCastFinishSound()
                : this.secondSpell.getCastFinishSound();
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        List<MutableComponent> info = new ArrayList<>();
        info.add(Component.translatable("ui.ancient_arcana.fused_components",
                firstSpell.getDisplayName(caster instanceof Player p ? p : null),
                secondSpell.getDisplayName(caster instanceof Player p ? p : null)));
        return info;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        FusedCastData data = new FusedCastData();
        data.firstSubData = createIsolatedMagicData(entity);
        data.secondSubData = createIsolatedMagicData(entity);

        // Pre-populate look target for targeted sub-spells; never block the entire fusion if at least one spell can cast
        boolean firstOk = checkSubPreCast(level, entity, this.firstSpell, this.firstMaxLevel, data.firstSubData);
        boolean secondOk = checkSubPreCast(level, entity, this.secondSpell, this.secondMaxLevel, data.secondSubData);

        if (!firstOk && !secondOk && !(this.firstIsMulticast || this.secondIsMulticast)) {
            return false;
        }
        playerMagicData.setAdditionalCastData(data);
        return true;
    }

    private boolean checkSubPreCast(Level level, LivingEntity entity, AbstractSpell spell, int maxLvl, MagicData subData) {
        // Inject current look target first if looking at a living entity
        HitResult hit = Utils.raycastForEntity(level, entity, 36.0F, true, 0.35F);
        if (hit instanceof EntityHitResult ehr && ehr.getEntity() instanceof LivingEntity target && target.isAlive()) {
            subData.setAdditionalCastData(new TargetEntityCastData(target));
        }
        return spell.checkPreCastConditions(level, maxLvl, entity, subData);
    }

    @Override
    public void onServerPreCast(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        super.onServerPreCast(level, spellLevel, entity, playerMagicData);
        if (this.combinedCastType == CastType.INSTANT) {
            return;
        }
        FusedCastData data = getOrCreateData(entity, playerMagicData);
        this.firstSpell.onServerPreCast(level, this.firstMaxLevel, entity, data.firstSubData);
        this.secondSpell.onServerPreCast(level, this.secondMaxLevel, entity, data.secondSubData);
    }

    @Override
    public void onServerCastTick(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        super.onServerCastTick(level, spellLevel, entity, playerMagicData);
        if (this.combinedCastType == CastType.INSTANT) {
            return;
        }
        FusedCastData data = getOrCreateData(entity, playerMagicData);
        refreshLookTargetIfNeeded(level, entity, this.firstSpell, this.firstMaxLevel, data.firstSubData);
        refreshLookTargetIfNeeded(level, entity, this.secondSpell, this.secondMaxLevel, data.secondSubData);
        this.firstSpell.onServerCastTick(level, this.firstMaxLevel, entity, data.firstSubData);
        this.secondSpell.onServerCastTick(level, this.secondMaxLevel, entity, data.secondSubData);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        FusedCastData data = getOrCreateData(entity, playerMagicData);

        // =========================================================================
        // CASE A: MULTICAST FUSIONS (Multicast + Multicast OR Long/Continuous + Multicast)
        // =========================================================================
        if (this.firstIsMulticast || this.secondIsMulticast) {
            PlayerRecasts recasts = playerMagicData.getPlayerRecasts();
            boolean isInitialCast = !recasts.hasRecastForSpell(this.getSpellId());

            if (isInitialCast) {
                int totalCharges = Math.max(2, getRecastCount(spellLevel, entity));
                int durationTicks = Math.max(
                        DEFAULT_RECAST_WINDOW_TICKS,
                        Math.max(
                                this.firstSpell.getCastTime(this.firstMaxLevel) + 60,
                                this.secondSpell.getCastTime(this.secondMaxLevel) + 60
                        )
                );
                RecastInstance unified = new RecastInstance(
                        this.getSpellId(),
                        spellLevel,
                        totalCharges,
                        durationTicks,
                        castSource,
                        null
                );
                recasts.addRecast(unified, playerMagicData);
            }

            if (this.firstIsMulticast && this.secondIsMulticast) {
                // BOTH are multicast -> fire BOTH together on every single multicast press!
                refreshLookTargetIfNeeded(level, entity, this.firstSpell, this.firstMaxLevel, data.firstSubData);
                this.firstSpell.onCast(level, this.firstMaxLevel, entity, castSource, data.firstSubData);
                if (entity instanceof ServerPlayer sp && !level.isClientSide) {
                    DelayedCastScheduler.schedule(sp, this.secondSpell, this.secondMaxLevel, castSource, data.secondSubData, 2);
                } else {
                    this.secondSpell.onCast(level, this.secondMaxLevel, entity, castSource, data.secondSubData);
                }
            } else {
                // ONE is Multicast + ONE is Long / Continuous / Instant:
                AbstractSpell multiSpell = this.firstIsMulticast ? this.firstSpell : this.secondSpell;
                int multiLvl = this.firstIsMulticast ? this.firstMaxLevel : this.secondMaxLevel;
                MagicData multiData = this.firstIsMulticast ? data.firstSubData : data.secondSubData;

                AbstractSpell otherSpell = this.firstIsMulticast ? this.secondSpell : this.firstSpell;
                int otherLvl = this.firstIsMulticast ? this.secondMaxLevel : this.firstMaxLevel;
                MagicData otherData = this.firstIsMulticast ? data.secondSubData : data.firstSubData;

                // Always fire the multicast spell immediately on every press
                refreshLookTargetIfNeeded(level, entity, multiSpell, multiLvl, multiData);
                multiSpell.onCast(level, multiLvl, entity, castSource, multiData);

                // On the initial cast, launch the Long/Continuous spell in parallel so the player can keep multicasting!
                if (isInitialCast && entity instanceof ServerPlayer sp && !level.isClientSide) {
                    if (otherSpell.getCastType() == CastType.LONG || otherSpell.getCastType() == CastType.CONTINUOUS) {
                        FusedActiveCastManager.startParallelCast(sp, otherSpell, otherLvl, castSource, otherData);
                    } else {
                        DelayedCastScheduler.schedule(sp, otherSpell, otherLvl, castSource, otherData, 2);
                    }
                }
            }

            super.onCast(level, spellLevel, entity, castSource, playerMagicData);
            return;
        }

        // =========================================================================
        // CASE B: CONTINUOUS FUSIONS (Continuous + Continuous OR Continuous + Long/Instant)
        // =========================================================================
        CastType typeA = this.firstSpell.getCastType();
        CastType typeB = this.secondSpell.getCastType();

        if (this.combinedCastType == CastType.CONTINUOUS) {
            refreshLookTargetIfNeeded(level, entity, this.firstSpell, this.firstMaxLevel, data.firstSubData);
            refreshLookTargetIfNeeded(level, entity, this.secondSpell, this.secondMaxLevel, data.secondSubData);

            if (typeA == CastType.CONTINUOUS && typeB == CastType.CONTINUOUS) {
                int maxA = Math.max(10, this.firstSpell.getCastTime(this.firstMaxLevel));
                int maxB = Math.max(10, this.secondSpell.getCastTime(this.secondMaxLevel));
                if (data.channelTicks <= maxA) {
                    this.firstSpell.onCast(level, this.firstMaxLevel, entity, castSource, data.firstSubData);
                }
                if (data.channelTicks <= maxB) {
                    this.secondSpell.onCast(level, this.secondMaxLevel, entity, castSource, data.secondSubData);
                }
            } else {
                if (!data.firedOneShot) {
                    data.firedOneShot = true;
                    if (typeA != CastType.CONTINUOUS) {
                        this.firstSpell.onCast(level, this.firstMaxLevel, entity, castSource, data.firstSubData);
                    } else {
                        this.secondSpell.onCast(level, this.secondMaxLevel, entity, castSource, data.secondSubData);
                    }
                }
                if (typeA == CastType.CONTINUOUS) {
                    this.firstSpell.onCast(level, this.firstMaxLevel, entity, castSource, data.firstSubData);
                } else if (typeB == CastType.CONTINUOUS) {
                    this.secondSpell.onCast(level, this.secondMaxLevel, entity, castSource, data.secondSubData);
                }
            }
            data.channelTicks += 10;
            super.onCast(level, spellLevel, entity, castSource, playerMagicData);
            return;
        }

        // =========================================================================
        // CASE C: LONG + LONG (Single Shared Timer!) / LONG + INSTANT / INSTANT + INSTANT
        // =========================================================================
        refreshLookTargetIfNeeded(level, entity, this.firstSpell, this.firstMaxLevel, data.firstSubData);
        refreshLookTargetIfNeeded(level, entity, this.secondSpell, this.secondMaxLevel, data.secondSubData);

        this.firstSpell.onCast(level, this.firstMaxLevel, entity, castSource, data.firstSubData);
        if (entity instanceof ServerPlayer serverPlayer && !level.isClientSide) {
            DelayedCastScheduler.schedule(serverPlayer, this.secondSpell, this.secondMaxLevel, castSource, data.secondSubData, 2);
        } else {
            this.secondSpell.onCast(level, this.secondMaxLevel, entity, castSource, data.secondSubData);
        }

        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    public void onServerCastComplete(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData, boolean cancelled) {
        if (this.combinedCastType != CastType.INSTANT && playerMagicData.getAdditionalCastData() instanceof FusedCastData data) {
            if (data.firstSubData != null) {
                this.firstSpell.onServerCastComplete(level, this.firstMaxLevel, entity, data.firstSubData, cancelled);
            }
            if (data.secondSubData != null) {
                this.secondSpell.onServerCastComplete(level, this.secondMaxLevel, entity, data.secondSubData, cancelled);
            }
        }
        super.onServerCastComplete(level, spellLevel, entity, playerMagicData, cancelled);
    }

    @Override
    public void onRecastFinished(
            ServerPlayer serverPlayer,
            RecastInstance recastInstance,
            RecastResult recastResult,
            ICastDataSerializable castDataSerializable) {
        super.onRecastFinished(serverPlayer, recastInstance, recastResult, castDataSerializable);
    }

    private FusedCastData getOrCreateData(LivingEntity entity, MagicData playerMagicData) {
        FusedCastData data = (playerMagicData.getAdditionalCastData() instanceof FusedCastData fcd) ? fcd : new FusedCastData();
        if (data.firstSubData == null) {
            data.firstSubData = createIsolatedMagicData(entity);
        }
        if (data.secondSubData == null) {
            data.secondSubData = createIsolatedMagicData(entity);
        }
        return data;
    }
}
