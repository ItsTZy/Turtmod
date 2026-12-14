# TurtMod — Performance round 3 + other mods' menu buttons

Repo: `D:\downloads\turtmod-template-1.21.11 (1)` (Fabric 1.21.11, intermediary names; verify names in the loom
sources jar, extracted copy of GUI classes at `D:\claude-tmp\mcref2\net\minecraft`).
Copy this file to `ai-handoff/PERF-ROUND3-PLAN.md` as the first step, and tick phases there as they finish.

## Context
- The user wants TurtMod's in-game cost as close to 0% as possible, with no features removed and nothing visible
  changed (memory: perf-keep-features, no-low-end-mode).
- **Last real recording** (`D:\turtmod-perf\turt_real6.jfr`, 14 Dec): any TurtMod frame shows up in 7.0% of in-game
  render-thread samples (4.7% counting only TurtMod's own code). Breakdown:
  - The Guard→hitbox outline path was the biggest. Fixed and installed (md5 89f9bcb39514), not re-measured yet.
  - The `noWaterFov` redirect, 0.65%. Most of it is the vanilla fluid lookup we call.
  - The colour filter `ColorAdjust.upload`, 0.26%.
  - The HUD list (`onHudRender`, 30 features).
  - Old-animations / heart / fog mixins, about 0.1% each.
  - Menus only while open.
- **Research results** (OneClient source at `D:\turtmod-refsrc`, plus the vanilla 1.21.11 GUI renderer):
  - *OneClient HUDs* (`OneConfig/modules/hud/.../HudManager.kt`, `TextHud.kt`):
    - each HUD has `updateFrequency()` (ns between updates; for example clock 1 s, or 100 ms with millis)
    - `update()` rebuilds the text only when the value changed, then calls `contentChanged()`
    - text width is cached by (text, style, font revision)
    - a draw is replayed from a cache unless the HUD is "volatile"
    - only animated (chroma) parts draw "live"
  - *Vanilla 1.21.11 already batches menu draws*: `class_11228` (GuiRenderer) sorts each layer by scissor →
    pipeline → texture and merges them. So "menu draw batching" is NOT needed and is dropped. The real cost is CPU
    work done *before* submitting: string building, `Style` arrays, widths, lambdas.
  - Vanilla rebuilds the GUI render state every frame (`class_11246`), so we can't replay GPU commands. Our version
    of "record & replay" is: **cache everything that's computed and only re-submit**. The text/Style/width objects
    are immutable, so they're safe to keep between frames.
  - *Other mods' buttons*: OneClient keeps the vanilla `PauseScreen` and adds its button in Fabric
    `ScreenEvents.AFTER_INIT` (`OneConfig/minecraft/.../compat/PauseMenuButton.kt`). TurtMod *replaces* the
    screens in `mixin/client/PackScreenSwapMixin.java` (`class_433` → `TurtPauseScreen`, `class_442` →
    `HomeScreen`). The vanilla screen is never `init`'d, so Fabric `AFTER_INIT` listeners and `initWidgets` mixins
    from other mods never run, and their buttons (Mods, Replay, voice chat settings…) disappear. **The user
    noticed this and wants it fixed.**

## Rules while executing
- Compile with `./gradlew ":1.21.11:compileJava" --offline -q` after each step.
- One dev run (`runClient`) per phase. Kill it by PID right after (the process whose command line contains
  `fabric.dli.config`). Never kill the user's javaw.
- Install only when javaw isn't running. Back up to `mods/turtmod-backups/` first.
- No git push, don't ask "proceed?", chain the phases, give short status lines.
- No visual change from any perf phase: compare screenshots before and after.

---

## Phase 0 — Measure per feature (baseline)
- `utils/Guard.java` already times every feature (`Guard.snapshot()`, used by the Performance page).
- Add a dev command `perfdump` in `TurtModClient` dev commands. It writes `Guard.snapshot()` (name, avg µs,
  peak µs) sorted by cost to `run/turtmod_perf.txt`.
- Ask the user for a fresh 90 s JFR in the real game (`jcmd <pid> JFR.start duration=90s settings=profile ...`,
  analysed with `ai-handoff/tools/jfr_turt.py`). This gives the after-hitbox-fix number.
- Output: a ranked list in the plan file. Phases 1–5 work down that list; skip anything under 0.05%.

## Phase 1 — HUD values on the tick, text cached (OneClient's update/contentChanged idea)
- New small helper `hud/HudCache.java`:
  - `HudCache.Line` holds the last input key (int/long/String) plus the cached `String`/`class_2561`/width.
  - `get(key, Supplier)` rebuilds only when the key changes.
  - Cached objects are immutable, so they're safe because the GUI draws later in the frame.
- Apply it to the heaviest HUDs from the Phase 0 list. Expected:
  - `HudPanelsFeature` (armour/potions/effects loops, 10 format calls)
  - `CombatInfo`, `CooldownsHud`, `FpsPingOverlayFeature`, `CoordinatesHudFeature`
  - `TotemPopCounter.renderHud/renderTarget`, `DeathCoordsFeature.renderCompass`
  - `PotionCounterFeature`, `ItemCounterFeature`, `SaturationFeature`, `HealthNumberFeature`
- Values that only change per tick (armour, items, potions, coords, ping, totems) are read in `onClientTick` into
  fields. Render only draws. FPS/CPS/clock keep their own rate (CPS per frame is fine, just cached text).
- `TurtModClient.onHudRender`:
  - replace the 30 capturing lambdas that are allocated every frame with pre-built `Runnable` fields (created once)
  - skip features whose module is disabled *before* calling `Guard.run`, through a cheap boolean array refreshed on
    config change

## Phase 2 — Gradient text and gradient shapes cached
- `hud/CustomThemeRenderer.drawGradientString` (two versions, about lines 440 and 519) builds a new `class_2583[]`
  plus `withColor` styles plus a lambda `class_5481` for every string, every frame.
  - Cache the finished `class_5481` in a small LRU (about 256 entries) keyed by (string, gradient id/colours,
    bold).
  - Animated gradients: key on the animation step (quantised to 20 steps a second), not every frame.
- `ui/TurtUIUtils.drawGradientText`: same cache.
- `visual/HitboxGradientRenderer` / `visual/EdgeDraw` were already de-allocated in round 2. Re-check them in the
  Phase 0 numbers and only touch them again if they still show up.

## Phase 3 — Cheap in-game mixins
- `class_757` `noWaterFov` redirect: early-out when the feature is off, *before* any fluid lookup. When it's on,
  reuse the camera's submersion type, which the game already computes once per frame (`class_4184`), instead of a
  second `method_15767` lookup.
- `ColorAdjust.upload` (colour filter): upload the uniforms only when the values changed (keep the last values in
  fields).
- `OldAnimations.sneak`, `setHeartsLine` / `renderHeartSprites` (WeakHashMap per frame), `fogValues`,
  `freelookYaw`:
  - check the module-enabled flag first
  - replace WeakHashMap lookups with a field on the player via a duck interface, or a last-entity cache

## Phase 4 — Background work calm-gated and sliced (OneClient's calm + slices)
- Reuse `ui/Panorama360.calm()` (no hurt for 10 s, not fast, FPS ≥ 20) as a shared `utils/Calm.java`.
- Gallery thumbnail decoding, cape downloads (`cosmetics/CapeTextureCache`), server pings, PlayData saves:
  - run on a background thread (set the knot context class loader — memory: thread-classloader)
  - upload textures at most 1 per tick, and only when calm

## Phase 5 — Startup warm-up (first Right-Shift with no stutter)
- On the first title-screen tick, run on a background thread (knot class loader set):
  - `Class.forName` the menu classes: `TurtMenuScreen`, `HomeScreen`, `ShellScreen`, `TurtPauseScreen`, kit
    classes
  - build the module/search index (`MenuSearch`)
- Measure: the time of the first `TurtMenuScreen` open in the dev log, before vs after.

## Phase 6 — Menus (only while open, no in-game cost)
- `TurtMenuScreen.rebuildList` / `MenuSearch.lev`: run only when the query changes, never per frame.
- `Paint.uiText` / `uiWidth`: cache widths per (string, scale) (identity map, cleared on resource reload).
- `ShellIcons.drawOutline`: precompute the icon rectangles once per icon/size.
- Module previews (`MenuPreviews`) keep redrawing live. They're the point of the menu, and that's fine.

## Phase 7 — Detail budget (invisible auto-adjust, not a setting)
- `Guard` already knows per-feature µs. When a frame is over budget (FPS under the user's cap × 0.8 for 2 s),
  expensive optional visuals step down one detail level automatically:
  - cape physics steps
  - damage-number count
  - hitbox gradient segments → solid
- Restore after 10 s good. Hidden; the user never sees a toggle (respects no-low-end-mode).

## Phase 8 — Other mods' buttons on our pause and main menus (user-reported bug)
- New `ui/ForeignButtons.java`:
  - `harvest(Screen vanilla, int w, int h)`: calls `vanilla.method_25423(mc, w, h)` (init) on the real vanilla
    screen, so Fabric `ScreenEvents.AFTER_INIT` and other mods' `init` mixins run.
  - Then it reads `Screens.getButtons(vanilla)` (Fabric screen API) / children.
  - It drops vanilla's own widgets by message translation key:
    - Pause: `menu.returnToGame`, `gui.advancements`, `gui.stats`, `menu.sendFeedback`, `menu.reportBugs`,
      `menu.options`, `menu.shareToLan`, `menu.playerReporting`, `menu.returnToMenu`, `menu.disconnect`,
      `menu.server_links`, `menu.feedback`, `menu.game`
    - Title: `menu.singleplayer`, `menu.multiplayer`, `menu.online`, `menu.options`, `menu.quit`,
      accessibility/language icon buttons, copyright text
  - It also drops TurtMod's own (`TurtLogoButton` and the gallery/skins buttons from `GameMenuScreenMixin`).
  - Result: a list of foreign `class_339` widgets.
- `TurtPauseScreen` already holds the vanilla `class_433`.
  - Harvest in `init`.
  - Show a "From your mods" row in our style: our button tile showing the widget's message or icon. For icon-only
    widgets, render the real widget scaled into the tile.
  - Click → forward `mouseClicked` to the real widget at its own coordinates (or `onPress` for `class_4185`).
- `HomeScreen`: create a throwaway `class_442`, harvest it the same way, and show the extras in the same style in
  the Home side column.
- Screens those buttons open with parent = vanilla screen still work: going back calls `setScreen(vanilla)`, which
  `PackScreenSwapMixin` swaps back to ours.
- Safety:
  - each harvest goes through `Guard.run("foreign buttons", …)`
  - widgets that throw get hidden
  - no other mod names in our own text (we show their own button labels only)
- Test: add Mod Menu (and one more mod that adds a pause button) to the dev `run/mods` folder. Check that the
  buttons show and open their screens, and that Back returns to our screen.

## Phase 9 — Extra FPS items found in OneClient's changelog (14 Dec, after re-check)
OneClient's own FPS gains = making their own code cheap (HUD cache, font speed, warm-up — Phases 1-6 here)
plus these small game-wide ones:
- Vanilla "Reduce FPS" (inactivity FPS limit, `class_315` option, 1.21.11 values AFK / Minimized): set default
  to Minimized once (first launch only, never override a user change) so FPS isn't capped while you stand still.
- Resource-pack screen lag with unzipped pack folders: our pack screen (PackScreenSwapMixin) must load pack
  icons/metadata off-thread + cache by folder lastModified (check first if it actually lags).
- Wizard: measure real menu FPS (2 s settle, focused only, like their MainMenuFpsSampler) and show the measured
  number next to the "No/Tiny FPS cost" tags; never auto-change settings.

---

## Verification (end-to-end)
1. Each phase: compile. Then one dev run with screenshots of the in-game HUD and the menus, compared with the
   before images (no visual change). Also `perfdump` before and after: per-feature µs must go down.
2. Phase 8: dev run with Mod Menu installed → pause menu and Home show its "Mods" button. Click it, then Back.
3. Final: build. Install when javaw is closed (back up first). The user records a 90 s JFR in a normal game. Target:
   TurtMod's own code ≤ 2% of in-game render-thread samples (from 4.7%). Report the per-feature table.
4. Update `ai-handoff/FPS-AND-REDESIGN-PLAN.md` progress and the memory file `turtmod-fps-redesign-plan.md`.

## Dropped, with reason
- Menu draw batching: vanilla `class_11228` already sorts and merges.
- Shadow textures: we don't draw shadows.
- Blur reuse: we use vanilla's blur, which is limited to once per frame.
- Rendering HUDs to an offscreen texture: high risk (pixel crispness, GUI scale), and Phases 1–2 get most of the
  gain.
