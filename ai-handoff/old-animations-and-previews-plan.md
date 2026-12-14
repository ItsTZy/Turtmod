# Plan: Fake Situations v2 + Old Animations module (9 Dec 2026)

Sources: `ai-handoff/reports/OverflowAnimations deep dig.md`, `ai-handoff/reports/Animatium deep dig.md`.
Rule: re-implement from the old 1.7/1.8 vanilla numbers only (Animatium licence forbids reuse; no other mod names in UI).

## Phase 1 — Fake Situations v2 (engine)
1. **One situation per OPTION, not per module.** A table: option → situation, with a module default. Every option of every live-preview module gets a fitting one.
2. **Loops while you edit.** It keeps playing while you drag a slider or click through options, and stops ~1.5 s after the last change (no fixed 2 s one-shot).
3. **Before / After flip.** On a change it shows ~0.6 s with the OLD value, then the NEW value, with a small "Before → After" tag.
4. **Staged on the visible side.** The menu slides left, so the dummy, items, TNT, etc. are placed in the right half of the view, facing you, at a good distance.
5. **Better dummy.** Wears diamond armour, holds a sword + shield, can strafe, block, get hit, crit, pop a totem, burn, die and respawn so it can loop.
6. **Safety.** Client-only, never sends a packet, everything undone on stop / closing the menu / leaving the world / a crash in the situation. Real items and effects are always put back.

## Phase 2 — Situations for every module
| Module | Situation (by option) |
|---|---|
| Held Item | sword or your item: equip + swing loop; offhand options use the offhand; swing speed shows repeated swings |
| Totem Tweaks | hold totem (size/position) · pop (pop options, particle colours/size/lifetime) |
| Shield Tweaks | raise shield (blocking colour) · ready shield (usable colour) · disabled shield with the axe cooldown (broken colour) |
| Enchant Glint | enchanted sword + armour on the dummy + potion (potion glint / old potion colours per effect) |
| Hurt Cam | get hit from the left, right, front in turn |
| Hit Color | dummy hit + you hit (own hurt overlay) |
| Health Indicator | dummy health drops step by step to almost dead, absorption hearts |
| Hitboxes | dummy + a flying arrow + a mob; gradient/corner/taper options shown up close |
| Death animation | dummy dies, respawns, dies (loop) — flash, frozen pose, poof |
| Totem Pop Counter | dummy pops; count shows in the HUD and is removed again afterwards |
| Clear View / Particle Tweaks | crits, sharpness, explosion, totem, potion splash — whichever particles the option names |
| Crosshair | dummy (target icon), hitmarker on hit, shield icon (dummy blocks), elytra/rocket icons (fake elytra flag) |
| Overlays | pumpkin, powder snow, spyglass, nausea/portal, low-health warning |
| Low Fire | on fire (first person) |
| Fog Tweaks | blindness, darkness; water/lava fog shown via a fake fog override (no real submersion) |
| Fullbright / World Colors / Colour Filter | brief fake night (client-only time of day) so the change is visible |
| Block Outline | a block on the right side gets targeted (fake crosshair target) |
| Zoom / Freelook | fake zoom key hold · slow camera orbit |
| Own Nametag | third person, front and back |
| XP Orbs | orbs drifting toward you |
| Item Scale | dropped items, end crystal, thrown pearl / snowball / potion arcs (per option) |
| TNT Timer | several TNT with different fuses (decimals / max shown) |
| Fishing Line | fake bobber cast in front |
| HUDs (Armor, Potion, Effect Timers, Elytra, Bow Boost, Boss Bar, Titles, Scoreboard, Saturation, Item/Potion Counter) | fake data so the real HUD has something to show: armour, effects, elytra, bow draw, boss bar, title/subtitle/action bar, sidebar, food |

## Phase 3 — "Old Animations" module, part 1
Preset row: **1.7 / 1.8 / Vanilla / Custom**. Each option gets its own fake situation from Phase 1.
1. Block-hit (swing while using an item) — M
2. 1.7/1.8 sword-block pose (when the server allows blocking) — S/M
3. 1.7 item positions, first person (backs off if a resource pack changes the item) — M
4. Old sneak camera (1.7 instant / 1.8 smooth) — M
5. Old equip (item switch) animation versions — M
6. Swing on a missed hit, no swing on drop/use — S
7. Old glint speed — S

## Phase 4 — "Old Animations" module, part 2
8. Backwards walking (1.8 / 1.12), head snap on other players, uncapped blocking head — S each
9. Old third-person poses (bow arms, blocking arm) — M
10. Cape physics — S/M
11. Camera extras (view-bob fall tilt, damage tilt offset) — S each
12. Hurt-tint presets — S/M
13. 1.7 third-person item positions — L
14. Old fishing rod + line — M
15. 2D dropped items — S/M
Skipped: anything server-gated (no hit delay, mining while using, wider hitboxes, old sneak hitbox) and the legacy lightmap (clashes with Fullbright).

## Each phase
One build → one dev smoke test (F2 shots) → close dev client → install only with Minecraft closed (backup first).
