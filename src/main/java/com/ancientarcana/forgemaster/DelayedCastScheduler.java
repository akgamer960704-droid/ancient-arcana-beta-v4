package com.ancientarcana.forgemaster;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.spell.FusedAncientSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Schedules the second spell of a Fused Ancient Spell with a 2-tick offset so dual projectiles
 * never collide in front of the caster, while preserving its isolated MagicData & live look-target.
 */
@Mod.EventBusSubscriber(modid = AncientArcana.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DelayedCastScheduler {
    private static final List<PendingCast> PENDING = new CopyOnWriteArrayList<>();

    private static class PendingCast {
        final UUID casterUUID;
        final AbstractSpell spell;
        final int spellLevel;
        final CastSource castSource;
        @Nullable
        final MagicData preservedData;
        int delayTicks;

        PendingCast(UUID casterUUID, AbstractSpell spell, int spellLevel, CastSource castSource, @Nullable MagicData preservedData, int delayTicks) {
            this.casterUUID = casterUUID;
            this.spell = spell;
            this.spellLevel = spellLevel;
            this.castSource = castSource;
            this.preservedData = preservedData;
            this.delayTicks = delayTicks;
        }
    }

    public static void schedule(
            ServerPlayer caster,
            AbstractSpell spell,
            int spellLevel,
            CastSource castSource,
            @Nullable MagicData preservedData,
            int delayTicks) {
        PENDING.add(new PendingCast(caster.getUUID(), spell, spellLevel, castSource, preservedData, Math.max(1, delayTicks)));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }

        Iterator<PendingCast> it = PENDING.iterator();
        while (it.hasNext()) {
            PendingCast job = it.next();
            job.delayTicks--;
            if (job.delayTicks <= 0) {
                PENDING.remove(job);
                ServerPlayer player = server.getPlayerList().getPlayer(job.casterUUID);
                if (player != null && player.isAlive() && player.level() instanceof ServerLevel serverLevel) {
                    MagicData data = job.preservedData != null
                            ? job.preservedData
                            : FusedAncientSpell.createIsolatedMagicData(player);
                    FusedAncientSpell.refreshLookTargetIfNeeded(serverLevel, player, job.spell, job.spellLevel, data);
                    job.spell.onCast(serverLevel, job.spellLevel, player, job.castSource, data);
                    job.spell.onServerCastComplete(serverLevel, job.spellLevel, player, data, false);
                }
            }
        }
    }
}
