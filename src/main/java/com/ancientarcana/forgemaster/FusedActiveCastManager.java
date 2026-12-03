package com.ancientarcana.forgemaster;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.spell.FusedAncientSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Runs the Long-Cast or Continuous half of a (Long/Continuous + Multicast) Fused Spell
 * cleanly in parallel on the server without locking MagicData.isCasting().
 * - Allows the player to immediately fire all Multicast charges while the Long/Continuous spell runs.
 * - Continuously refreshes the live crosshair look-target so whichever entity the player is looking at gets hit.
 */
@Mod.EventBusSubscriber(modid = AncientArcana.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class FusedActiveCastManager {
    private static final List<ActiveParallelCast> ACTIVE = new CopyOnWriteArrayList<>();

    private static class ActiveParallelCast {
        final UUID casterUUID;
        final AbstractSpell spell;
        final int spellLevel;
        final CastSource castSource;
        final MagicData subData;
        final boolean continuous;
        final int totalTicks;
        int elapsedTicks = 0;

        ActiveParallelCast(
                UUID casterUUID,
                AbstractSpell spell,
                int spellLevel,
                CastSource castSource,
                MagicData subData,
                boolean continuous,
                int totalTicks) {
            this.casterUUID = casterUUID;
            this.spell = spell;
            this.spellLevel = spellLevel;
            this.castSource = castSource;
            this.subData = subData;
            this.continuous = continuous;
            this.totalTicks = Math.max(10, totalTicks);
        }
    }

    public static void startParallelCast(
            ServerPlayer player,
            AbstractSpell spell,
            int spellLevel,
            CastSource castSource,
            MagicData subData) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        // Cancel any previous parallel cast of the same spell for this player
        ACTIVE.removeIf(c -> c.casterUUID.equals(player.getUUID()) && c.spell.equals(spell));

        boolean isContinuous = spell.getCastType() == CastType.CONTINUOUS;
        int duration = Math.max(20, spell.getEffectiveCastTime(spellLevel, player));

        FusedAncientSpell.refreshLookTargetIfNeeded(serverLevel, player, spell, spellLevel, subData);
        spell.onServerPreCast(serverLevel, spellLevel, player, subData);

        if (isContinuous) {
            // Fire initial tick of continuous spell right away
            spell.onCast(serverLevel, spellLevel, player, castSource, subData);
        }

        ACTIVE.add(new ActiveParallelCast(player.getUUID(), spell, spellLevel, castSource, subData, isContinuous, duration));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }

        Iterator<ActiveParallelCast> it = ACTIVE.iterator();
        while (it.hasNext()) {
            ActiveParallelCast cast = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(cast.casterUUID);
            if (player == null || !player.isAlive() || player.isRemoved() || !(player.level() instanceof ServerLevel serverLevel)) {
                ACTIVE.remove(cast);
                continue;
            }

            cast.elapsedTicks++;
            // Continuously refresh the entity under the player's crosshair so whichever entity they look at gets hit!
            FusedAncientSpell.refreshLookTargetIfNeeded(serverLevel, player, cast.spell, cast.spellLevel, cast.subData);
            cast.spell.onServerCastTick(serverLevel, cast.spellLevel, player, cast.subData);

            if (cast.continuous) {
                if (cast.elapsedTicks % 10 == 0 && cast.elapsedTicks < cast.totalTicks) {
                    cast.spell.onCast(serverLevel, cast.spellLevel, player, cast.castSource, cast.subData);
                }
                if (cast.elapsedTicks >= cast.totalTicks) {
                    cast.spell.onServerCastComplete(serverLevel, cast.spellLevel, player, cast.subData, false);
                    ACTIVE.remove(cast);
                }
            } else {
                // Long-Cast finishes once its single charge timer elapses — hits whatever entity player is looking at!
                if (cast.elapsedTicks >= cast.totalTicks) {
                    cast.spell.onCast(serverLevel, cast.spellLevel, player, cast.castSource, cast.subData);
                    cast.spell.onServerCastComplete(serverLevel, cast.spellLevel, player, cast.subData, false);
                    ACTIVE.remove(cast);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.removeIf(c -> c.casterUUID.equals(event.getEntity().getUUID()));
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ACTIVE.removeIf(c -> c.casterUUID.equals(sp.getUUID()));
        }
    }
}
