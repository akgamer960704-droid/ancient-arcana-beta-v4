package com.ancientarcana.client.grimoire;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.entity.AncientGrimoireEntity;
import com.ancientarcana.item.AncientGrimoireItem;
import com.ancientarcana.network.ModNetwork;
import com.ancientarcana.network.packet.GrimoirePageTurnPacket;
import com.ancientarcana.network.packet.LearnAncientSpellPacket;
import com.ancientarcana.util.AncientSpellHelper;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Handles direct in-world crosshair interaction with open 3D Ancient Grimoire entities:
 * - Right-Click bottom-left / bottom-right corner ornaments OR use Mouse Scroll Wheel to flip pages (1..20)
 * - Hold Right-Click for 1.0 second (20 ticks) anywhere on a spell page to absorb that spell
 *   (requires >= 1,000 Max & Current Mana in Survival)
 */
@Mod.EventBusSubscriber(modid = AncientArcana.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class AncientGrimoireClientInteract {
    public static final int HOLD_TICKS_REQUIRED = 20; // 1.0 second

    private static AncientGrimoirePageHitbox.PageHit currentHit = AncientGrimoirePageHitbox.PageHit.EMPTY;
    private static int holdingEntityId = -1;
    private static String holdingSpellId = "";
    private static int holdTicks = 0;
    private static boolean sentForCurrentPress = false;
    private static int pageTurnCooldown = 0;

    public static AncientGrimoirePageHitbox.PageHit getCurrentHit() {
        return currentHit;
    }

    public static float getHoldProgress(int entityId, String spellId) {
        if (holdingEntityId == entityId && holdingSpellId.equals(spellId) && holdTicks > 0) {
            return Math.min(1.0F, holdTicks / (float) HOLD_TICKS_REQUIRED);
        }
        return 0.0F;
    }

    public static void reset() {
        currentHit = AncientGrimoirePageHitbox.PageHit.EMPTY;
        holdingEntityId = -1;
        holdingSpellId = "";
        holdTicks = 0;
        sentForCurrentPress = false;
        pageTurnCooldown = 0;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null || mc.player.isShiftKeyDown()) {
            return;
        }
        if (currentHit.type() == AncientGrimoirePageHitbox.HitType.NONE) {
            return;
        }
        double scroll = event.getScrollDelta();
        if (Math.abs(scroll) > 0.01D) {
            event.setCanceled(true);
            if (pageTurnCooldown <= 0) {
                int delta = scroll < 0 ? 1 : -1;
                ModNetwork.sendToServer(new GrimoirePageTurnPacket(currentHit.entityId(), delta));
                pageTurnCooldown = 6;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteractionTriggered(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null || mc.player.isShiftKeyDown()) {
            return;
        }
        if (currentHit.type() == AncientGrimoirePageHitbox.HitType.NONE) {
            return;
        }

        event.setSwingHand(false);
        event.setCanceled(true);

        if (pageTurnCooldown <= 0) {
            if (currentHit.type() == AncientGrimoirePageHitbox.HitType.CORNER_NEXT) {
                ModNetwork.sendToServer(new GrimoirePageTurnPacket(currentHit.entityId(), 1));
                pageTurnCooldown = 8;
            } else if (currentHit.type() == AncientGrimoirePageHitbox.HitType.CORNER_PREV) {
                ModNetwork.sendToServer(new GrimoirePageTurnPacket(currentHit.entityId(), -1));
                pageTurnCooldown = 8;
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (pageTurnCooldown > 0) {
            pageTurnCooldown--;
        }

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null || mc.screen != null) {
            reset();
            return;
        }

        Vec3 eyePos = player.getEyePosition(1.0F);
        Vec3 lookDir = player.getViewVector(1.0F);
        AABB search = player.getBoundingBox().inflate(7.0D);
        List<AncientGrimoireEntity> books = mc.level.getEntitiesOfClass(AncientGrimoireEntity.class, search);

        AncientGrimoirePageHitbox.PageHit bestHit = AncientGrimoirePageHitbox.PageHit.EMPTY;
        AncientGrimoireEntity hitBook = null;
        for (AncientGrimoireEntity book : books) {
            if (book.getBookState() != AncientGrimoireEntity.STATE_OPEN) {
                continue;
            }
            AncientGrimoirePageHitbox.PageHit hit = AncientGrimoirePageHitbox.raycast(book, eyePos, lookDir, 6.5D);
            if (hit.type() != AncientGrimoirePageHitbox.HitType.NONE && hit.distance() < bestHit.distance()) {
                bestHit = hit;
                hitBook = book;
            }
        }
        currentHit = bestHit;

        boolean rightMouseHeld = mc.options.keyUse.isDown();
        if (!rightMouseHeld) {
            holdingEntityId = -1;
            holdingSpellId = "";
            holdTicks = 0;
            sentForCurrentPress = false;
            return;
        }

        if (hitBook == null || bestHit.type() != AncientGrimoirePageHitbox.HitType.SPELL || player.isShiftKeyDown()) {
            holdingEntityId = -1;
            holdingSpellId = "";
            holdTicks = 0;
            return;
        }

        AbstractSpell targetSpell = AncientGrimoireEntity.resolveSpellForPage(bestHit.pageNumber());
        if (targetSpell == null) {
            holdingEntityId = -1;
            holdingSpellId = "";
            holdTicks = 0;
            return;
        }

        if (AncientSpellHelper.isSpellLearned(player, targetSpell)) {
            if (!sentForCurrentPress) {
                player.displayClientMessage(
                        Component.translatable("message.ancient_arcana.already_learned", targetSpell.getDisplayName(player))
                                .withStyle(ChatFormatting.GOLD),
                        true
                );
                sentForCurrentPress = true;
            }
            holdTicks = 0;
            return;
        }

        if (AncientSpellHelper.isForgemasterSpell(targetSpell)
                && !AncientSpellHelper.hasLearnedAllPrerequisiteAncientSpells(player)) {
            if (!sentForCurrentPress) {
                player.displayClientMessage(
                        Component.translatable("message.ancient_arcana.forgemaster_locked").withStyle(ChatFormatting.RED),
                        true
                );
                sentForCurrentPress = true;
            }
            holdTicks = 0;
            return;
        }

        if (!player.getAbilities().instabuild) {
            double maxMana = player.getAttributeValue(AttributeRegistry.MAX_MANA.get());
            float currentMana = ClientMagicData.getPlayerMana();
            if (maxMana < AncientGrimoireItem.REQUIRED_MANA) {
                if (!sentForCurrentPress) {
                    player.displayClientMessage(
                            Component.translatable("message.ancient_arcana.grimoire_max_mana_required", AncientGrimoireItem.REQUIRED_MANA)
                                    .withStyle(ChatFormatting.RED),
                            true
                    );
                    sentForCurrentPress = true;
                }
                holdTicks = 0;
                return;
            }
            if (currentMana < AncientGrimoireItem.REQUIRED_MANA) {
                if (!sentForCurrentPress) {
                    player.displayClientMessage(
                            Component.translatable("message.ancient_arcana.grimoire_mana_required", AncientGrimoireItem.REQUIRED_MANA)
                                    .withStyle(ChatFormatting.RED),
                            true
                    );
                    sentForCurrentPress = true;
                }
                holdTicks = 0;
                return;
            }
        }

        String sid = targetSpell.getSpellId();
        if (holdingEntityId != hitBook.getId() || !holdingSpellId.equals(sid)) {
            holdingEntityId = hitBook.getId();
            holdingSpellId = sid;
            holdTicks = 1;
            sentForCurrentPress = false;
        } else if (!sentForCurrentPress) {
            holdTicks++;
            if (holdTicks == 6 || holdTicks == 13) {
                player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.4F, 0.9F + (holdTicks / 25.0F));
            }
            if (holdTicks >= HOLD_TICKS_REQUIRED) {
                sentForCurrentPress = true;
                ModNetwork.sendToServer(new LearnAncientSpellPacket(sid, hitBook.getId()));
                holdTicks = 0;
            }
        }
    }
}
