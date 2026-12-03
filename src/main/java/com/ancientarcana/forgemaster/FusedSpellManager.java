package com.ancientarcana.forgemaster;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.spell.FusedAncientSpell;
import com.ancientarcana.util.AncientSpellHelper;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolves and caches Fused Ancient Spells deterministically from ResourceLocations:
 *   ancient_arcana:fused/<nsA>.<pathA>__<nsB>.<pathB>
 *   ancient_arcana:fused/<nsA>.<pathA>__<nsB>.<pathB>__<custom_slug>
 *
 * Because the two component spells are encoded directly in the ResourceLocation,
 * fused scrolls & Ancient Spellbooks persist safely across saves and multiplayer without mutating Forge registries.
 */
public class FusedSpellManager {
    public static final String FUSED_PREFIX = "fused/";
    private static final String PAIR_SEP = "__";

    private static final Map<ResourceLocation, FusedAncientSpell> CACHE = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, String> CUSTOM_DISPLAY_NAMES = new ConcurrentHashMap<>();

    public static boolean isFusedResource(ResourceLocation id) {
        return id != null
                && AncientArcana.MOD_ID.equals(id.getNamespace())
                && id.getPath().startsWith(FUSED_PREFIX);
    }

    public static boolean isEligibleForFusion(AbstractSpell spell, int spellLevel) {
        if (spell == null || spell == SpellRegistry.none()) {
            return false;
        }
        if (AncientSpellHelper.isAncientSpell(spell) || AncientSpellHelper.isFusedSpell(spell)) {
            return false;
        }
        if (spell.getRarity(spellLevel) != SpellRarity.LEGENDARY) {
            return false;
        }
        return spellLevel >= spell.getMaxLevel();
    }

    public static ResourceLocation buildFusedId(AbstractSpell first, AbstractSpell second, @Nullable String customName) {
        ResourceLocation idA = first.getSpellResource();
        ResourceLocation idB = second.getSpellResource();
        String base = FUSED_PREFIX
                + idA.getNamespace() + "." + idA.getPath()
                + PAIR_SEP
                + idB.getNamespace() + "." + idB.getPath();

        if (customName != null && !customName.isBlank()) {
            String slug = sanitizeSlug(customName);
            if (!slug.isEmpty()) {
                base = base + PAIR_SEP + slug;
            }
        }
        ResourceLocation result = AncientArcana.id(base);
        if (customName != null && !customName.isBlank()) {
            CUSTOM_DISPLAY_NAMES.put(result, customName.trim());
        }
        return result;
    }

    @Nullable
    public static FusedAncientSpell getOrCreateFusedSpell(ResourceLocation id) {
        if (!isFusedResource(id)) {
            return null;
        }
        FusedAncientSpell cached = CACHE.get(id);
        if (cached != null) {
            return cached;
        }

        String raw = id.getPath().substring(FUSED_PREFIX.length());
        String[] parts = raw.split(PAIR_SEP);
        if (parts.length < 2) {
            return null;
        }

        ResourceLocation rlA = parseEncodedResource(parts[0]);
        ResourceLocation rlB = parseEncodedResource(parts[1]);
        if (rlA == null || rlB == null) {
            return null;
        }

        AbstractSpell spellA = SpellRegistry.getSpell(rlA);
        AbstractSpell spellB = SpellRegistry.getSpell(rlB);
        if (spellA == null || spellA == SpellRegistry.none() || spellB == null || spellB == SpellRegistry.none()) {
            return null;
        }

        String customLabel = CUSTOM_DISPLAY_NAMES.get(id);
        if (customLabel == null && parts.length >= 3 && !parts[2].isEmpty()) {
            customLabel = humanizeSlug(parts[2]);
        }

        FusedAncientSpell fused = new FusedAncientSpell(id, spellA, spellB, customLabel);
        CACHE.put(id, fused);
        return fused;
    }

    public static void registerCustomName(ResourceLocation id, String customName) {
        if (id != null && customName != null && !customName.isBlank()) {
            CUSTOM_DISPLAY_NAMES.put(id, customName.trim());
            FusedAncientSpell existing = CACHE.get(id);
            if (existing != null) {
                existing.setCustomName(customName.trim());
            }
        }
    }

    @Nullable
    private static ResourceLocation parseEncodedResource(String encoded) {
        int dot = encoded.indexOf('.');
        if (dot <= 0 || dot >= encoded.length() - 1) {
            return null;
        }
        String ns = encoded.substring(0, dot);
        String path = encoded.substring(dot + 1);
        return ResourceLocation.tryParse(ns + ":" + path);
    }

    private static String sanitizeSlug(String name) {
        String lower = name.trim().toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        boolean prevUnderscore = false;
        for (int i = 0; i < lower.length() && sb.length() < 32; i++) {
            char c = lower.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                sb.append(c);
                prevUnderscore = false;
            } else if ((c == ' ' || c == '-' || c == '_') && !prevUnderscore && sb.length() > 0) {
                sb.append('_');
                prevUnderscore = true;
            }
        }
        while (sb.length() > 0 && sb.charAt(sb.length() - 1) == '_') {
            sb.deleteCharAt(sb.length() - 1);
        }
        return sb.toString();
    }

    private static String humanizeSlug(String slug) {
        String[] words = slug.split("_");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0)));
            if (w.length() > 1) sb.append(w.substring(1));
        }
        return sb.toString();
    }
}
