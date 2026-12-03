package com.ancientarcana.event;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.registry.ModDamageTypes;
import com.ancientarcana.registry.ModEffects;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LootingLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = AncientArcana.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DisintegrationEvents {
    private static final int MAX_LOOTING_LEVEL = 3;
    private static final int LOOT_SAMPLE_ROLLS = 96;
    private static final long TRACK_WINDOW_TICKS = 400L; // Covers instant deaths + multi-tick boss death animations

    private static final Map<UUID, Long> DISINTEGRATED_TARGETS = new ConcurrentHashMap<>();
    private static final ThreadLocal<Boolean> FORCE_MAX_LOOTING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    public static void markDisintegrated(UUID entityUuid, long currentGameTime) {
        if (entityUuid != null) {
            DISINTEGRATED_TARGETS.put(entityUuid, currentGameTime + TRACK_WINDOW_TICKS);
            // Opportunistically prune old entries
            DISINTEGRATED_TARGETS.entrySet().removeIf(e -> e.getValue() < currentGameTime);
        }
    }

    public static boolean isDisintegrated(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        Long expiry = DISINTEGRATED_TARGETS.get(entity.getUUID());
        if (expiry == null) {
            return false;
        }
        if (entity.level().getGameTime() > expiry) {
            DISINTEGRATED_TARGETS.remove(entity.getUUID());
            return false;
        }
        return true;
    }

    private static boolean wasKilledByDisintegration(LivingEntity entity, DamageSource source) {
        return isDisintegrated(entity) || (source != null && source.is(ModDamageTypes.DISINTEGRATION));
    }

    /** Guarantee Max Looting III during Disintegration's rare-drop sampling and death loot evaluation. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLootingLevel(LootingLevelEvent event) {
        if (Boolean.TRUE.equals(FORCE_MAX_LOOTING.get())
                || wasKilledByDisintegration(event.getEntity(), event.getDamageSource())) {
            event.setLootingLevel(Math.max(event.getLootingLevel(), MAX_LOOTING_LEVEL));
        }
    }

    /** Entities killed by Disintegration drop ZERO experience orbs. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity != null && !entity.level().isClientSide && isDisintegrated(entity)) {
            event.setDroppedExperience(0);
            event.setCanceled(true);
        }
    }

    /**
     * Non-player entities killed by Disintegration drop ONLY 1 single unit of their rarest drop
     * (evaluated under Max Looting III) and zero other drops.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity target = event.getEntity();
        if (target == null || target.level().isClientSide || target instanceof Player) {
            return;
        }
        if (!wasKilledByDisintegration(target, event.getSource())) {
            return;
        }
        if (!(target.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        ItemStack rarestDrop = pickSingleRarestDrop(serverLevel, target, event.getSource(), event.getDrops());
        event.getDrops().clear();

        if (!rarestDrop.isEmpty()) {
            ItemStack single = rarestDrop.copy();
            single.setCount(1);
            ItemEntity dropEntity = new ItemEntity(
                    serverLevel,
                    target.getX(),
                    target.getY() + 0.25D,
                    target.getZ(),
                    single
            );
            dropEntity.setDefaultPickUpDelay();
            event.getDrops().add(dropEntity);
        }
    }

    private static ItemStack pickSingleRarestDrop(
            ServerLevel serverLevel,
            LivingEntity target,
            DamageSource damageSource,
            Collection<ItemEntity> existingDrops) {
        Map<Item, Integer> dropFrequency = new HashMap<>();
        Map<Item, ItemStack> sampleStacks = new HashMap<>();

        // 1. Empirically sample the entity's loot table under Max Looting III to find true drop rarities
        ResourceLocation tableId = target.getLootTable();
        LootTable lootTable = serverLevel.getServer().getLootData().getLootTable(tableId);
        if (lootTable != LootTable.EMPTY) {
            LootParams.Builder builder = new LootParams.Builder(serverLevel)
                    .withParameter(LootContextParams.THIS_ENTITY, target)
                    .withParameter(LootContextParams.ORIGIN, target.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, damageSource)
                    .withOptionalParameter(LootContextParams.KILLER_ENTITY, damageSource.getEntity())
                    .withOptionalParameter(LootContextParams.DIRECT_KILLER_ENTITY, damageSource.getDirectEntity())
                    .withLuck((float) MAX_LOOTING_LEVEL);

            if (damageSource.getEntity() instanceof Player killerPlayer) {
                builder.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, killerPlayer);
            }
            LootParams params = builder.create(LootContextParamSets.ENTITY);

            FORCE_MAX_LOOTING.set(Boolean.TRUE);
            try {
                for (int roll = 0; roll < LOOT_SAMPLE_ROLLS; roll++) {
                    List<ItemStack> rolled = lootTable.getRandomItems(params);
                    Set<Item> seenThisRoll = new HashSet<>();
                    for (ItemStack stack : rolled) {
                        if (stack.isEmpty()) {
                            continue;
                        }
                        Item item = stack.getItem();
                        if (seenThisRoll.add(item)) {
                            dropFrequency.merge(item, 1, Integer::sum);
                        }
                        sampleStacks.putIfAbsent(item, stack.copy());
                    }
                }
            } finally {
                FORCE_MAX_LOOTING.set(Boolean.FALSE);
            }
        }

        // 2. Include special non-loot-table boss/custom drops (avoid letting damaged junk mob equipment beat true rare drops)
        boolean hadLootTableCandidates = !sampleStacks.isEmpty();
        if (existingDrops != null) {
            for (ItemEntity ie : existingDrops) {
                ItemStack st = ie.getItem();
                if (st.isEmpty()) {
                    continue;
                }
                Item item = st.getItem();
                if (sampleStacks.containsKey(item)) {
                    continue;
                }
                boolean isSpecialCustomDrop = st.getRarity() != Rarity.COMMON || !st.isDamaged();
                if (!hadLootTableCandidates || isSpecialCustomDrop) {
                    dropFrequency.put(item, 1);
                    sampleStacks.put(item, st.copy());
                }
            }
        }

        // 3. Pick the single rarest candidate:
        //    Lowest frequency first -> highest Item Rarity -> non-stackable / special items over stackables
        Item bestItem = null;
        int bestFreq = Integer.MAX_VALUE;
        int bestRarityRank = -1;
        int bestMaxStack = Integer.MAX_VALUE;

        for (Map.Entry<Item, Integer> entry : dropFrequency.entrySet()) {
            Item item = entry.getKey();
            int freq = entry.getValue();
            ItemStack sample = sampleStacks.get(item);
            if (sample == null || sample.isEmpty()) {
                continue;
            }
            int rarityRank = sample.getRarity().ordinal();
            int maxStack = sample.getMaxStackSize();

            boolean better = false;
            if (bestItem == null) {
                better = true;
            } else if (freq != bestFreq) {
                better = freq < bestFreq;
            } else if (rarityRank != bestRarityRank) {
                better = rarityRank > bestRarityRank;
            } else if (maxStack != bestMaxStack) {
                better = maxStack < bestMaxStack;
            }

            if (better) {
                bestItem = item;
                bestFreq = freq;
                bestRarityRank = rarityRank;
                bestMaxStack = maxStack;
            }
        }

        return bestItem != null ? sampleStacks.get(bestItem) : ItemStack.EMPTY;
    }

    /** Block trapped players from casting any magic spells while sealed inside Disintegration. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onSpellPreCast(SpellPreCastEvent event) {
        if (event.getEntity() != null && event.getEntity().hasEffect(ModEffects.SACRED_DAZE.get())) {
            event.setCanceled(true);
            if (event.getEntity() instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(
                        Component.translatable("message.ancient_arcana.magic_sealed").withStyle(ChatFormatting.GOLD),
                        true
                );
            }
        }
    }

    /** Keep trapped targets frozen in place (allowing ranged weapon aim/shots, blocking magic). */
    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity living = event.getEntity();
        if (living.level().isClientSide || !living.hasEffect(ModEffects.SACRED_DAZE.get())) {
            return;
        }

        living.setDeltaMovement(0.0D, Math.min(0.0D, living.getDeltaMovement().y), 0.0D);

        if (living instanceof Mob mob) {
            mob.getNavigation().stop();
        }

        if (living instanceof ServerPlayer serverPlayer) {
            MagicData magicData = MagicData.getPlayerMagicData(serverPlayer);
            if (magicData != null && magicData.isCasting()) {
                Utils.serverSideCancelCast(serverPlayer, true);
            }
        }
    }

    /** Add projectile spread/inaccuracy when an AI mob fires ranged attacks from inside Sacred Daze. */
    @SubscribeEvent
    public static void onProjectileSpawn(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) {
            return;
        }
        if (!(event.getEntity() instanceof Projectile projectile)) {
            return;
        }
        Entity owner = projectile.getOwner();
        if (owner instanceof Mob mob && mob.hasEffect(ModEffects.SACRED_DAZE.get())) {
            Vec3 vel = projectile.getDeltaMovement();
            double speed = vel.length();
            if (speed > 0.05D) {
                RandomSource rng = mob.getRandom();
                double spread = 0.24D * speed;
                Vec3 perturbed = new Vec3(
                        vel.x + (rng.nextGaussian() * spread),
                        vel.y + (rng.nextGaussian() * spread * 0.65D),
                        vel.z + (rng.nextGaussian() * spread)
                );
                projectile.setDeltaMovement(perturbed.normalize().scale(speed));
            }
        }
    }
}
