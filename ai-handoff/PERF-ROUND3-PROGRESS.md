# Perf round 3: TO-DO LIST (full plan: PERF-ROUND3-PLAN.md)

Updated 14 Dec 2026. [x] = done and compiled, [t] = done AND seen working in the dev game, [-] = skipped (reason
given), [ ] = still to do.

## Phase 0: measure (baseline)
- [t] `perfdump` dev command → run/turtmod_perf.txt
- [t] Baseline taken in the dev world (works on D: now: temp files pointed at D:, Gradle --offline)
      Top costs per frame: CPS counter 277 µs, extra HUD 125 µs, TNT timer 25 µs; every other HUD ≤ 3 µs.
- [ ] Your 90 s JFR in the real game (after install)

## Measured result (dev, every module on, active scene: bow, totems, potions, damage)
| HUD | before | after |
|---|---|---|
| Inventory | 1282 µs | 72 µs |
| Panels | 412 | 145 |
| Item counter | 305 | 60 |
| Keystrokes | 225 | 37 |
| Coordinates | 217 | 78 |
| CPS | 277 (first baseline) | 16 |
| Extra HUD | 125–169 | 2 |
| All HUDs | ≈3.2 ms/frame | ≈0.55 ms/frame |
Enabled-but-idle HUDs (media, lyrics, bow boost, totem, combat info): 1–5 µs each (just the "anything to show?" check).

## Phase 1: HUD values on the tick, text cached
- [x] Real cause of the CPS (and every boxed HUD) cost: the smooth rounded box sent one draw element per screen
      row of its rounded ends (dozens per box, every frame). New `hud/GuiBatch.java` sends them as ONE element.
      Used by every HUD box, edge, and the small rounded parts. Same picture.
- [t] Every HUD label: prepared text cached per string (the game re-ran its text reordering for every label every
      frame) + plain widths cached. Biggest single win, all HUDs.
- [t] Small rounded keys/slots (keystrokes, inventory, item counter) batched like the big boxes
- [t] Box border: two-slot radius cache (inner/outer alternated every row → boxed map lookup per row)
- [t] Coordinates: XYZ split once per value (was a regex every frame)
- [x] Extra HUD: the totem item for the no-totem warning was rebuilt every frame → made once; its cross = 1 element
- [x] Feature timer (Guard): per-call stats no longer volatile (≈10 memory barriers per HUD per frame gone)
- [x] onHudRender lambdas: already pre-built (earlier round)
- [-] HudCache for HudPanels/CombatInfo/Cooldowns/FpsPing/Coords/Totem/Compass/Potion/Item/Saturation/Health:
      all measured ≤ 3 µs per frame, under the plan's "skip below 0.05%" line

## Phase 2: gradient caching
- [x] HUD gradient text: cache existed; now the width is only measured on a cache miss
- [x] UI gradient text (TurtUIUtils): one cached coloured string instead of one draw per letter
- [-] Hitbox gradient / EdgeDraw: not in the top costs

## Phase 3: cheap in-game mixins
- [x] Water FOV: already returns early when off (checked)
- [x] Colour filter upload: already only on change (checked)
- [x] Fog hook: exits before any copying when Fog Tweaks is off
- [x] Freelook yaw/pitch: one boolean (checked)
- [-] Heart data map: already reuses arrays and skips when empty, cheap

## Phase 4: background work calm-gated and sliced
- [x] `utils/Calm.java` (shared with the 360 background)
- [x] `utils/UploadQueue.java`: GPU uploads one per tick, waits for calm in a world (max 5 s)
- [x] Capes: PNG decode moved off the render thread; upload goes through the queue
- [x] Server pings / PlayData saves / gallery thumbnails: already off-thread (checked)

## Phase 5: startup warm-up
- [x] `utils/WarmUp.java`: 3 s after the title screen, menu classes load on a background thread, then the search
      index builds one module per tick while you're in a menu
- [ ] Measure first Right-Shift before/after (dev run)

## Phase 6: menus
- [x] rebuildList: only on typing / clicks (checked)
- [x] Paint.uiWidth + uiFit: cached (uiFit used a binary search of measurements every frame per label)
- [-] ShellIcons.drawOutline: doesn't exist anymore

## Phase 7: hidden detail budget
- [x] `utils/DetailBudget.java`: FPS < 80% of cap (60 if unlimited) for 2 s → level 1; back after 10 s good
- [x] Level 1: hitbox gradient 1 segment per edge, damage numbers max 15 (was 40)
- [-] Cape physics step-down: no clean knob in the cape code

## Phase 8: other mods' buttons on our pause and Home menus
- [t] `ui/ForeignButtons.java` (keeps icon-only and non-standard widgets too)
- [t] Pause: "From your mods" group above Quit (seen: Mods button)
- [t] Home: "From your mods" card, left column (seen: Mods button)

## Phase 9: OneClient changelog items
- [x] Vanilla "Reduce FPS": AFK → Minimized once (never again after)
- [x] Pack screen: lists/counts cached (were rebuilt every frame over every pack)
- [x] Wizard: real measured menu FPS shown next to the cost tag ("Tiny FPS cost · 240 FPS now")

## Your reports during this round
- [x] Default HUD sizes → 100% (inventory, coords, potions, clean F3, potion throw, keystrokes, CPS, health).
      Only new configs / Reset get them; your saved sizes stay.
- [t] Mods page Settings + gear per row (seen working with the mod-menu mod)
- [x] Mods page Settings WITHOUT the mod-menu mod (your pack): runtime hook loader, untested in dev (dev has it)
- [x] Module filter box filters the open module / General page
- [x] Old Animations: shield hidden whenever you hold sword + shield, not only while right-clicking
- [x] OneClient search: not AI. Fuzzy + typos + camelCase, with a plug-in slot others could use

## Verification / ship
- [x] Compile everything
- [t] Dev run: perfdump after (table above), HUD looks the same
- [x] Build + installed into "Simply Optimized & Up to Date (1)" 14 Dec 11:40 (md5 4c36c8e0b517, backup turtmod-before-perf3-*.jar)
- [ ] Your JFR after

## Round 3b (from the real-game recording, D:\turt-jfr\ANALYSIS.md) — installed 14 Dec 11:58
- [x] Real game 90 s JFR: 5.8% own (was 7.2%)
- [x] Hitbox: single visibility pass + behind-camera skip
- [x] Nick Hider: cache kept until names change
- [x] Pixel crosshair batched
- [x] Menu text: prepared text cached, no per-call key strings
- [x] "From your mods" hides the server-links button (Veqtora)
- [ ] Second real-game recording to confirm (~4.3–4.6% expected)

## User fixes 14 Dec 14:12 (installed, md5 cee944d5bf0c, backup turtmod-before-menus-20261214-1412.jar) — NOT tested in game yet
- [x] Chat search crash (turtmod$backup null: field made lazily; a chat mod skips our field init)
- [x] "From your mods": TurtMod's own buttons tagged (ForeignButtons.ours) -> Last 5 Servers no longer listed
- [x] Pause menu = vanilla's screen (turtPauseScreen default false + one-time migration vanillaPauseDefaulted)
- [x] Every menu switch in FPS & Window ("Main Menu: Use TurtMod Home" ...)
- [x] Highlighter: in-game "Your Items" list (old highlight.txt imported once) + per-item "Enchants" combos (mace + density), gradients, combos beat built-ins
- [x] Leaving a server: chat-history JSON built on the save thread
- [x] Chat hover buttons stay on their message (small chat scale made them jump)
- [x] Chat Tweaks: "Only Show Chat While It's Open (T)"
