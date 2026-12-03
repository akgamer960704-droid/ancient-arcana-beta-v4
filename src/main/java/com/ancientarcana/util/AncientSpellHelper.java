package com.ancientarcana.util;

import com.ancientarcana.registry.ModSchools;
import com.ancientarcana.spell.IAncientSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.capabilities.magic.SyncedSpellData;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AncientSpellHelper {

    public static boolean isAncientSpell(AbstractSpell spell) {
        if (spell == null || spell == SpellRegistry.none()) {
            return false;
        }
        if (spell instanceof IAncientSpell) {
            return true;
        }
        return ModSchools.ANCIENT.isPresent() && ModSchools.ANCIENT.get().equals(spell.getSchoolType());
    }

    public static boolean isUnstoppableSpell(AbstractSpell spell) {
        return spell instanceof IAncientSpell ancient && ancient.isUnstoppableMythic();
    }

    public static boolean isForgemasterSpell(AbstractSpell spell) {
        return spell instanceof IAncientSpell ancient && ancient.isForgemasterUltimate();
    }

    public static boolean isFusedSpell(AbstractSpell spell) {
        return spell instanceof IAncientSpell ancient && ancient.isFusedSpell();
    }

    public static boolean usesCinematicCamera(AbstractSpell spell) {
        return spell instanceof IAncientSpell ancient && ancient.usesCinematicCamera();
    }

    public static List<AbstractSpell> getGrimoireSpells() {
        List<AbstractSpell> spells = new ArrayList<>();
        if (!ModSchools.ANCIENT.isPresent()) {
            return spells;
        }
        for (AbstractSpell spell : SpellRegistry.getEnabledSpells()) {
            if (isAncientSpell(spell) && !isFusedSpell(spell)) {
                spells.add(spell);
            }
        }
        spells.sort(Comparator
                .comparing((AbstractSpell s) -> isForgemasterSpell(s) ? 1 : 0)
                .thenComparing(AbstractSpell::getSpellId));
        return spells;
    }

    public static boolean isSpellLearned(Player player, AbstractSpell spell) {
        if (player == null || spell == null) {
            return false;
        }
        if (player.level().isClientSide) {
            SyncedSpellData synced = ClientMagicData.getSyncedSpellData(player);
            return synced != null && synced.isSpellLearned(spell);
        }
        MagicData magicData = MagicData.getPlayerMagicData(player);
        return magicData != null && magicData.getSyncedData().isSpellLearned(spell);
    }

    public static boolean hasLearnedAllPrerequisiteAncientSpells(Player player) {
        List<AbstractSpell> spells = getGrimoireSpells();
        boolean foundAnyPrereq = false;
        for (AbstractSpell spell : spells) {
            if (isForgemasterSpell(spell)) {
                continue;
            }
            foundAnyPrereq = true;
            if (!isSpellLearned(player, spell)) {
                return false;
            }
        }
        return foundAnyPrereq;
    }
}
