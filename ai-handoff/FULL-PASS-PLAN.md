# FULL PASS: every bit of FPS + bug review (started 14 Dec 14:40)
User: "get it to the most you can, review everything, don't stop; no tests for me until it's all finished."
Baseline: real game, EVERY module + HUD on, 90 s JFR `D:\turt-jfr\real-1439.jfr` → TurtMod own code **7.26%**
of the render thread (inclusive incl. vanilla inside hooks 10.6%). Allocation: TurtMod 175 MB / 90 s (2.2%).
Legend: [ ] todo · [x] done (compiled) · [t] done + measured in the dev game

## A. Hot spots from the recording (biggest first)
- [x] A1 HUD list measured per HUD (hitbox 1.28, theme text 0.77, panels 0.57, inventory 0.51, hearts 0.38, item counter 0.32 ...)
- [x] A2 InventoryHud: 27 slot backgrounds = one batch (before items); count labels made once, not per slot per frame
- [x] A3 Gradient text: already cached; the remaining allocation is the game's own glyph objects (same as any text) → nothing to gain
- [x] A4 Hitbox: which entities to draw worked out once per game tick (was every frame over EVERY entity incl. items/orbs)
- [x] A5 Old glint: replaces vanilla's own new matrix one-for-one → no gain possible
- [x] A6 Heart sprites: render layer + sprites looked up once (was per heart, with a new key object each), no useless matrix push/pop
- [x] A7 Freelook / GUI shields / block-hit: already early-out; their samples are vanilla work inside → nothing to gain
- [x] A8 noWaterFov: the samples are vanilla's own camera check inside the hook (it runs anyway) → nothing to gain
- [x] A9 Crosshair: gradient rows + outline runs sent as one batch each
- [x] A10a Armor HUD: size, sample set and item list built ONCE per tick (was ~6 full layouts a frame + new sample items)
- [x] A10b Number labels (item counter, CPS, keystrokes, potion counter, totem, effect levels) from a shared cache; ping text rebuilt only when ping changes; potion HUD already light
- [x] A11 All hooks audited: every per-frame/per-entity hook checks its feature first. FOUND A BUG: the in-wall overlay hook replaced vanilla's 8-point check with a 1-point copy even with the feature off → now calls vanilla's own

## B. Bug review (code read, risky patterns)
- [x] B1 No other mixin field relies on its initialiser (the rest are set before use)
- [x] B2 (chat hover/copy/tabs/image now share vanilla's width formula) Hard-coded chat/GUI geometry that ignores scale (the chat-buttons pattern)
- [x] B3 Every thread that touches game classes sets the loader (the one that doesn't only writes to the media pipe)
- [x] B4 Reflection checked; dev "modcfg:" now uses the same settings finder as the Mods page
- [x] B5 Crash reports: chat search (fixed today), vanilla tab-list race (fixed 13 Dec), Entity Culling (other mod, removed) → none left
- [x] B6 (highlighter lists null-guarded on load) Config: missing null guards for maps/lists added in new versions (old configs)

## C. Finish
- [x] Compile after each group · one dev run with everything on: perfdump before/after + screenshots of HUD/menus
- [x] Build, install (game closed, backup first) → waiting on the user's final 90 s recording


## Done 14 Dec 15:00 — installed jar 1c2e75c1547f (backup in mods/turtmod-backups/turtmod-before-fullpass-*.jar)
- Extra: Coordinates measures its width only when lines change; Damage Numbers caches its texts
- Mods page: toasts now actually show; a mod whose settings fail to open (e.g. it crashed on start) gets its gear hidden
- Tested: "From your mods" shows Clip-It's button on Home
- Next (only if the 90 s test says it's worth it): draw HUDs into a cached image ~20x/s instead of every frame
