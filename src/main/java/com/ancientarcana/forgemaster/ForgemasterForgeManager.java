package com.ancientarcana.forgemaster;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.network.ModNetwork;
import com.ancientarcana.network.packet.SyncForgeStatePacket;
import com.ancientarcana.registry.ModSpells;
import com.ancientarcana.spell.AncientForgemasterSpell;
import com.ancientarcana.item.MythicInkItem;
import com.ancientarcana.spell.FusedAncientSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.magic.MagicHelper;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.network.SyncManaPacket;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import io.redspace.ironsspellbooks.setup.PacketDistributor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Persistent 1-minute (1,200-tick) Forgemaster ritual manager:
 * - Clicking Forge deducts 5,000 mana & consumes both input scrolls while KEEPING the GUI open.
 * - Players may press ESC to close and move/fight safely while the HUD bar tracks progress.
 * - When the timer finishes, the finished Fused Scroll materializes in the central output slot.
 * - Removing the completed scroll from the center slot forcefully closes the GUI and starts the 10-minute cooldown.
 */
@Mod.EventBusSubscriber(modid = AncientArcana.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ForgemasterForgeManager {
    public static final int FORGE_DURATION_TICKS = 1200; // 1 real-time minute

    private static final String TAG_FORGE = "AncientArcanaActiveForge";
    private static final String KEY_ACTIVE = "Active";
    private static final String KEY_READY = "ReadyToClaim";
    private static final String KEY_FUSED_ID = "FusedId";
    private static final String KEY_CUSTOM_NAME = "CustomName";
    private static final String KEY_REMAINING = "TicksRemaining";

    private static final DustParticleOptions GOLD_SPARK = new DustParticleOptions(new Vector3f(0.92F, 0.76F, 0.24F), 1.0F);
    private static final DustParticleOptions INDIGO_SPARK = new DustParticleOptions(new Vector3f(0.32F, 0.26F, 0.76F), 1.1F);

    private static CompoundTag getForgeRoot(Player player) {
        CompoundTag persisted = player.getPersistentData();
        CompoundTag forgePersisted = persisted.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains(Player.PERSISTED_NBT_TAG)) {
            persisted.put(Player.PERSISTED_NBT_TAG, forgePersisted);
        }
        if (!forgePersisted.contains(TAG_FORGE)) {
            forgePersisted.put(TAG_FORGE, new CompoundTag());
        }
        return forgePersisted.getCompound(TAG_FORGE);
    }

    public static boolean hasActiveForge(Player player) {
        return getForgeRoot(player).getBoolean(KEY_ACTIVE);
    }

    public static boolean isReadyToClaim(Player player) {
        return getForgeRoot(player).getBoolean(KEY_READY);
    }

    public static boolean hasActiveOrReadyForge(Player player) {
        CompoundTag tag = getForgeRoot(player);
        return tag.getBoolean(KEY_ACTIVE) || tag.getBoolean(KEY_READY);
    }

    public static int getTicksRemaining(Player player) {
        return Math.max(0, getForgeRoot(player).getInt(KEY_REMAINING));
    }

    public static ItemStack buildPendingScrollStack(Player player) {
        CompoundTag tag = getForgeRoot(player);
        if (!tag.getBoolean(KEY_READY)) {
            return ItemStack.EMPTY;
        }
        String idStr = tag.getString(KEY_FUSED_ID);
        String customName = tag.getString(KEY_CUSTOM_NAME);
        ResourceLocation fusedId = ResourceLocation.tryParse(idStr);
        if (fusedId != null && !customName.isBlank()) {
            FusedSpellManager.registerCustomName(fusedId, customName);
        }
        FusedAncientSpell fusedSpell = fusedId != null ? FusedSpellManager.getOrCreateFusedSpell(fusedId) : null;
        if (fusedSpell == null) {
            return ItemStack.EMPTY;
        }

        ItemStack scrollStack = new ItemStack(ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(fusedSpell, 1, scrollStack);
        if (!customName.isBlank()) {
            scrollStack.setHoverName(Component.literal(customName).withStyle(Style.EMPTY.withColor(MythicInkItem.MAROON_TEXT_COLOR)));
        }
        return scrollStack;
    }

    public static void tryBeginForge(ServerPlayer player, String customName) {
        if (!(player.containerMenu instanceof ForgemasterMenu menu)) {
            return;
        }
        if (hasActiveOrReadyForge(player)) {
            player.displayClientMessage(
                    Component.translatable("message.ancient_arcana.forge_already_active").withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }

        AbstractSpell first = menu.getFirstSpell();
        AbstractSpell second = menu.getSecondSpell();
        if (first == null || second == null || first.equals(second)) {
            player.displayClientMessage(
                    Component.translatable("message.ancient_arcana.forge_invalid_scrolls").withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }

        MagicData magicData = MagicData.getPlayerMagicData(player);
        AbstractSpell forgemasterSpell = ModSpells.ANCIENT_FORGEMASTER.get();
        if (magicData.getPlayerCooldowns().isOnCooldown(forgemasterSpell)) {
            player.displayClientMessage(
                    Component.translatable("message.ancient_arcana.forge_on_cooldown").withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }
        if (!player.getAbilities().instabuild && magicData.getMana() < AncientForgemasterSpell.FORGE_MANA_COST) {
            player.displayClientMessage(
                    Component.translatable("message.ancient_arcana.forge_no_mana", AncientForgemasterSpell.FORGE_MANA_COST)
                            .withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }

        // Deduct 5,000 mana (10-minute cooldown is deferred until the finished scroll is claimed from the center slot!)
        if (!player.getAbilities().instabuild) {
            magicData.setMana(Math.max(0.0F, magicData.getMana() - AncientForgemasterSpell.FORGE_MANA_COST));
            PacketDistributor.sendToPlayer(player, new SyncManaPacket(magicData));
        }

        // Consume both input scrolls — DO NOT close the GUI so the player can watch or press ESC manually
        menu.consumeInputs();

        String cleanName = (customName == null) ? "" : customName.trim();
        if (cleanName.length() > 36) {
            cleanName = cleanName.substring(0, 36);
        }

        ResourceLocation fusedId = FusedSpellManager.buildFusedId(first, second, cleanName);
        FusedAncientSpell fusedSpell = FusedSpellManager.getOrCreateFusedSpell(fusedId);
        String label = !cleanName.isEmpty()
                ? cleanName
                : (fusedSpell != null ? fusedSpell.getDisplayName(player).getString() : "Fused Spell");

        CompoundTag tag = getForgeRoot(player);
        tag.putBoolean(KEY_ACTIVE, true);
        tag.putBoolean(KEY_READY, false);
        tag.putString(KEY_FUSED_ID, fusedId.toString());
        tag.putString(KEY_CUSTOM_NAME, cleanName);
        tag.putInt(KEY_REMAINING, FORGE_DURATION_TICKS);

        menu.syncForgeProgressFromPlayer(player);

        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.85F, 0.9F);
        sendSyncPacket(player, tag, label);
        player.displayClientMessage(
                Component.translatable("message.ancient_arcana.forge_started", label).withStyle(ChatFormatting.GOLD),
                true
        );
    }

    /**
     * Called the instant the player removes the completed Fused Scroll from the central output slot:
     * clears forge state, starts the 10-minute Ancient Forgemaster cooldown, and forcefully closes the GUI.
     */
    public static void onClaimCompletedScroll(ServerPlayer player, CastSource castSource) {
        CompoundTag tag = getForgeRoot(player);
        if (!tag.getBoolean(KEY_READY)) {
            return;
        }
        String label = resolveLabel(player, tag);

        tag.putBoolean(KEY_ACTIVE, false);
        tag.putBoolean(KEY_READY, false);
        tag.remove(KEY_FUSED_ID);
        tag.remove(KEY_CUSTOM_NAME);
        tag.remove(KEY_REMAINING);

        // Start 10-minute cooldown NOW that the forged spell has been claimed
        MagicHelper.MAGIC_MANAGER.addCooldown(player, ModSpells.ANCIENT_FORGEMASTER.get(), castSource);
        ModNetwork.sendToPlayer(player, SyncForgeStatePacket.inactive());

        ServerLevel serverLevel = player.serverLevel();
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 0.95F);
        serverLevel.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2D, player.getZ(), 24, 0.45D, 0.45D, 0.45D, 0.08D);

        player.displayClientMessage(
                Component.translatable("message.ancient_arcana.forge_claimed", label).withStyle(ChatFormatting.GOLD),
                true
        );

        // Forcefully close the Forgemaster GUI
        player.closeContainer();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        CompoundTag tag = getForgeRoot(player);
        if (!tag.getBoolean(KEY_ACTIVE)) {
            if (player.containerMenu instanceof ForgemasterMenu menu) {
                menu.syncForgeProgressFromPlayer(player);
            }
            return;
        }

        int remaining = Math.max(0, tag.getInt(KEY_REMAINING) - 1);
        tag.putInt(KEY_REMAINING, remaining);

        if (player.containerMenu instanceof ForgemasterMenu menu) {
            menu.syncForgeProgressFromPlayer(player);
        }

        if (remaining % 4 == 0 && player.level() instanceof ServerLevel serverLevel) {
            double angle = player.tickCount * 0.22D;
            double radius = 0.85D;
            double ox = player.getX() + Math.cos(angle) * radius;
            double oz = player.getZ() + Math.sin(angle) * radius;
            double oy = player.getY() + 1.05D + Math.sin(angle * 1.5D) * 0.25D;
            serverLevel.sendParticles(GOLD_SPARK, ox, oy, oz, 1, 0.02D, 0.02D, 0.02D, 0.01D);
            serverLevel.sendParticles(
                    INDIGO_SPARK,
                    player.getX() - Math.cos(angle) * radius,
                    oy,
                    player.getZ() - Math.sin(angle) * radius,
                    1, 0.02D, 0.02D, 0.02D, 0.01D
            );
        }

        if (remaining > 0 && remaining % 20 == 0) {
            sendSyncPacket(player, tag, resolveLabel(player, tag));
        }

        if (remaining <= 0) {
            markReadyToClaim(player, tag);
        }
    }

    private static void markReadyToClaim(ServerPlayer player, CompoundTag tag) {
        tag.putBoolean(KEY_ACTIVE, false);
        tag.putBoolean(KEY_READY, true);
        tag.putInt(KEY_REMAINING, 0);

        String label = resolveLabel(player, tag);
        sendSyncPacket(player, tag, label);

        // If the Forgemaster GUI is currently open, drop the finished Fused Scroll right into the center output slot!
        if (player.containerMenu instanceof ForgemasterMenu menu) {
            menu.populateCompletedOutput(buildPendingScrollStack(player));
            menu.syncForgeProgressFromPlayer(player);
        }

        ServerLevel serverLevel = player.serverLevel();
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.7F, 1.25F);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1F, 0.85F);

        player.displayClientMessage(
                Component.translatable("message.ancient_arcana.forge_ready", label).withStyle(ChatFormatting.GOLD),
                true
        );
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        CompoundTag tag = getForgeRoot(player);
        if (tag.getBoolean(KEY_ACTIVE) || tag.getBoolean(KEY_READY)) {
            sendSyncPacket(player, tag, resolveLabel(player, tag));
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        CompoundTag oldTag = getForgeRoot(event.getOriginal());
        if (oldTag.getBoolean(KEY_ACTIVE) || oldTag.getBoolean(KEY_READY)) {
            CompoundTag newTag = getForgeRoot(event.getEntity());
            newTag.merge(oldTag.copy());
        }
    }

    private static void sendSyncPacket(ServerPlayer player, CompoundTag tag, String label) {
        boolean active = tag.getBoolean(KEY_ACTIVE);
        boolean ready = tag.getBoolean(KEY_READY);
        int remaining = Math.max(0, tag.getInt(KEY_REMAINING));
        FusedAncientSpell spell = resolveFusedSpell(tag);
        ResourceLocation iconA = spell != null ? spell.getFirstSpellIcon() : null;
        ResourceLocation iconB = spell != null ? spell.getSecondSpellIcon() : null;
        ModNetwork.sendToPlayer(player, new SyncForgeStatePacket(active, ready, remaining, FORGE_DURATION_TICKS, label, iconA, iconB));
    }

    @Nullable
    private static FusedAncientSpell resolveFusedSpell(CompoundTag tag) {
        ResourceLocation rl = ResourceLocation.tryParse(tag.getString(KEY_FUSED_ID));
        return rl != null ? FusedSpellManager.getOrCreateFusedSpell(rl) : null;
    }

    private static String resolveLabel(ServerPlayer player, CompoundTag tag) {
        String custom = tag.getString(KEY_CUSTOM_NAME);
        if (!custom.isBlank()) {
            return custom;
        }
        FusedAncientSpell spell = resolveFusedSpell(tag);
        return spell != null ? spell.getDisplayName(player).getString() : "Fused Spell";
    }
}
