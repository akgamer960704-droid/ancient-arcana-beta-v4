# Ancient Arcana (Beta 2 — `0.2.0-beta`)

Endgame addon for **Iron's Spells 'n Spellbooks** (Minecraft Forge `1.20.1`, targeting `irons_spellbooks-1.20.1-3.16.4` + `GeckoLib 4`).

## Features in Beta 2
- **Disintegration (GeckoLib 4 + Native Cinematic Camera):** Red-gold-white 6-pillar interlocking chain ritual (`ritual` 32s + `impact` 3s), opt-in F1 cinematic camera, clear Male/Female chants over soft ambient background music (`spell_cast_bg.ogg`).
- **3D Interactive Ancient Grimoire Entity:** Place closed on any solid block, Right-Click to unbuckle straps and open, browse 3 spells per page with transparent hand-inked sketches and folded page corners, hold Right-Click for 1s (requires 1,000 Max & Current Mana) to absorb a spell and dissolve the Grimoire into dust.
- **HD Ancient Forgemaster Altar & HUD:** Sculpted `222x252` HD Forgemaster GUI with rotating arcane rings, editable custom-name parchment banner, `ESC`-only manual close, real center output slot (force-closes & starts the 10-minute cooldown when claimed), themed HD top-right HUD loading bar, and gentle background music (`forgemaster_bg.ogg`).
- **Parallel Fused Spell Engine:** Supports Long-Cast/Continuous + Multicast parallel casting with live crosshair target tracking, dual Multicast + Multicast synergy under one unified recast bar, and single shared timers for Long + Long fusions.
- **Overhauled `32x32` Items, Dual Scrolls & Cauldron Fluid:** Native `32x32` textures for all 5 items plus distinct `scroll_ancient` and `scroll_fused` scrolls, 20-frame animated maroon/gold/blue Mythic Ink cauldron fluid, `+20%` all-school Spell Power on the Ancient Spellbook, and Survival cheats-off `/ancientvoice male|female` (silent Male default).

## Building via GitHub Actions
1. Extract this archive into your GitHub repository root and push to `main`.
2. Optional (for fastest offline-safe builds): place `irons_spellbooks-1.20.1-3.16.4.jar` inside a `libs/` folder in the repository root. Otherwise Gradle fetches it automatically from Iron's Maven.
3. Open the **Actions** tab and download the compiled `.jar` from the **ancient-arcana-1.20.1-beta2-jar** artifact.
