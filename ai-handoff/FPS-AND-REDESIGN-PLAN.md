# TurtMod: FPS to ~zero cost, then a full "team-designer" redesign of every screen

## Context
The user (plays 1.21.11 on a very weak PC: Intel HD 520) wants two things, in this order (user choice):
1. **FPS**: TurtMod must cost practically nothing. Real-game JFR profiles (11 Dec) showed TurtMod at 7.2% of the
   render thread in normal play and 10.4% with every module on. Batch 1 fixes are installed (13 Dec 01:10 build).
   User rules: no visual change at all, no "low-end mode" switch, keep every feature (unnoticeable cost, not a 0% number).
2. **Design**: the user doesn't like the current TurtMod screens. After trying OneClient (Polyfrost) for the first
   time they want that level of polish and consistency on **every** screen, plus OneClient-style replacements for the
   vanilla screens (per-screen TurtMod/Vanilla switch), a first-start setup wizard and a guided tour, while keeping
   TurtMod's own identity. Font: TurtMod's own crisp pixel font (user choice). Accent: keep turtle identity, let the
   player pick in the setup wizard (green default).
The user will /clear before starting: this plan must be enough on its own. Copy it to
`ai-handoff/FPS-AND-REDESIGN-PLAN.md` as the first step of execution and keep a progress checklist there.

## Ground rules (from memory, must follow)
- Real repo: `D:\downloads\turtmod-template-1.21.11 (1)` (Stonecutter node 1.21.11, intermediary names; decompiled MC at `_mcref/all/net/minecraft`).
- Build: `./gradlew.bat :1.21.11:build -q` -> `versions/1.21.11/build/libs/turtmod-1.0.0+1.21.11.jar`.
- Install ONLY with Minecraft closed (check no `Minecraft*` window), back up first, into
  `D:\Games\.minecraft\profiles\Simply Optimized & Up to Date (1)\mods` (backups in its `turtmod-backups\`).
- Dev client: smoke scripts write `versions/1.21.11/run/turtmod_devopen.txt` (`world:`, `module:`, `change:`, `shot:NAME`,
  `win:WxH` (send twice), `gui:N`, `fps:LABEL`, `cmd:`); dev config theme must not be See-Through when testing previews.
  Close only the dev client (match its command line containing `turtmod-template-1.21.11`), never the user's game.
- Never show other mod/client names in TurtMod UI text. OneClient/Lunar = inspiration only: never copy their code,
  fonts, icons or images (OneConfig is LGPL + extra terms). Design everything ourselves.
- Chain phases without stopping; short messages; one build + one smoke test per phase; update the progress file.
- C: drive was full once: put profiler output in `D:\turtmod-perf`.

## Part 0 — Design + perf toolkit (do before A; install with the user's OK)
1. **Install existing skills** (researched 13 Dec):
   - Anthropic `frontend-design` (https://github.com/anthropics/skills/tree/main/skills/frontend-design): copy the folder to
     `C:\Users\hp\.claude\skills\frontend-design\` (or `/plugin marketplace add anthropics/skills`). Gives: name the subject +
     job first, plan a named 4-6 colour palette + type roles + layout concept BEFORE drawing, spend boldness in one place,
     structure (borders/dividers/numbers) must encode information, motion only on user actions, visible focus, reduced
     motion, final "remove one accessory" pass.
   - `ui-ux-pro-max` (https://github.com/nextlevelbuilder/ui-ux-pro-max-skill, MIT): `/plugin marketplace add
     nextlevelbuilder/ui-ux-pro-max-skill` then `/plugin install ui-ux-pro-max@ui-ux-pro-max-skill`. Gives: contrast,
     not-colour-alone, no clipping at any scale, `+n` overflow, interrupted animations end in the correct state.
   - Borrow (don't install) the critique rubric from https://github.com/wholiver/swiftui-design-skill: score each screen
     1-10 on philosophy consistency, hierarchy, detail (spacing/type/colour), function, originality (one signature
     detail); ship only at >= 7 on all five; show 2-3 variants before picking one; ban the generic AI look.
   - Already installed here and useful: `motion-design` + `motion-design-critique` (timing/easing, "why does this look
     cheap" reviews), `game-feel` (press/hover feedback, easing), `anthropic-skills:skill-creator` (use it to write and
     test our own skill below).
   - Still to research during Part 0 (sources that failed this time): pixel-font design rules (cap/x-height, spacing for a
     5-7 px font), pixel UI in well-made indie games (9-slice, integer scale), Material 3 motion numbers, Game UI
     Database (site blocks bots: use other sources). Add findings to the skill.
2. **Write our own skill** `D:\downloads\turtmod-template-1.21.11 (1)\.claude\skills\turtmod-designer\SKILL.md` (project
   skill, travels with the repo) = the single place for: the designer process below, the Turtle Flat tokens, every
   numeric rule in Part B, pixel-UI rules, the critique rubric, how to screenshot-verify with the `shot:` dev hook, and
   where the reference shots live. Plus `.claude/skills/turtmod-perf/SKILL.md`: the Part A rules + JFR workflow + A0 script.
   Every later design/perf phase starts by loading these skills.
3. **Designer process** (pro team order, from Refactoring UI / Laws of UX / Hodent): audit each screen's job (what must
   the player do here, in priority order) -> references/moodboard (`ai-handoff/design/refs/`: the 42 OneClient shots +
   Lunar shots the user takes + our own current shots) -> information architecture (chunk to ~5-7 items per group, fewer
   choices per view, one primary action) -> wireframe (grey boxes, proximity grouping) -> tokens -> hi-fi -> motion ->
   test in game at GUI scale 2/3 -> critique (rubric) -> polish pass. Ask the user for Lunar screenshots (no public specs exist).

## Part A — Performance (do first)
Existing notes: `ai-handoff/PERFORMANCE-PLAN.md` (profiles 1-3, findings, done list).

**A0. Measuring kit** (keep it in the repo, not scratchpad)
- `ai-handoff/tools/jfr_turt.py`: main "Render thread" only; a sample counts as TurtMod if a frame's class OR method
  name contains `turtmod` (mixin handlers are `handler$/redirect$/wrapOperation$/localvar$...$turtmod$...`); prints
  entry points, inclusive %, allocation by TurtMod frame; also a "vanilla work inside our hooks" bucket so redirects
  that only pass through (e.g. `noWaterFov`) aren't blamed.
- Real-game profile: user plays, `jcmd <pid> JFR.start duration=90s settings=profile filename=D:\turtmod-perf\...`.
- Final proof: A/B average FPS, same spot, 30 s: TurtMod with all modules off / user's normal setup / TurtMod removed.

**A1. Hot-path hook sweep (every mixin).** List all mixins on hot classes and give each: first line = one
`Hot.*` boolean read (`utils/Hot.java`, refreshed on config save); no `CallbackInfo(Returnable)` on per-frame /
per-entity / per-text paths (use `@ModifyReturnValue`, `@WrapOperation`, `@ModifyExpressionValue`, `@WrapWithCondition`);
zero allocation. Hot classes: class_757 GameRenderer, class_759 held items, class_329 Hud, class_327/class_5223 text,
class_897/class_922/class_1007 entity+player renderers (render-state extraction), class_916 items, class_761 world,
class_1309/class_1297 entity tick, class_12205 env attributes, class_1959 biome colours, class_338 chat, class_312 mouse.
Pattern reference already in code: `WorldColorMixins$BiomeColors` (flag + plain int), `NickHiderTextMixin`.

**A2. HUD render path** (`TurtModClient.onHudRender`, `utils/Guard.java`, `hud/*`):
skip disabled HUDs before building the Guard lambda (non-capturing calls / per-site cached `Guard.Stat`);
every HUD caches its strings + measured widths and rebuilds only when inputs change (pattern done:
`FpsPingOverlayFeature.fpsText`, `SaturationFeature.satText`, `HudPanelsFeature.DURA_TEXT`);
`CustomThemeRenderer`: gradient text already one draw call (done) — also cache `textWidth` for non-bold, cache
bracketed/label strings; ArmorHud `getArmorHudScaledHeight` must not build text; `ReachDisplayFeature`,
`CoordinatesHudFeature`, `CombatInfo`, `CooldownsHud`, `KeystrokesFeature`, `CpsCounterFeature`, `MediaPlayerHud`,
`LyricsBar`, hearts (`PlayerHeartSpriteRenderer`), `EffectTimersMixin` (String.format per frame).
Rule: no `String.format`, concat, streams, boxing, lambdas capturing locals in any per-frame path.

**A3. Ticks**: `ShieldTracker.tick` (Integer boxing in map -> int map / fastutil `Object2IntOpenHashMap`), `PvpTracker.tick`,
`TurtKeys.accept` (check only bound keys), `TurtModClient.onClientTick` lambdas ($14, $30): run only when their module is on.

**A4. Menus** (feel laggy on a weak PC): `TurtMenuScreen.moduleCard/drawList/drawSidebar`, `Paint.text/fit/fillRounded/
roundCoarse/cornerMask`, `MenuSearch$Field.of`, `HomeScreen.drawContent/drawRecent`, `ShellScreen`, `ShellRail`,
`ShellImages.drawCover`, `JoinScreenArt.info`, `ServerNames.fromAddress/display` (parse once, cache), class_412 `turtmod$status`.
`moduleSwitchRows` (`ConfigManager.copyOf` via Gson per page open): cache per module kind.

**A5. Startup cost**: JFR the game start; move TurtMod texture/skin/gallery/font loading off the main thread
(remember: new threads MUST set the knot context class loader — see memory `turtmod-thread-classloader`).

**A6. Safe wins beyond "zero cost"** (no visual change): no TurtMod per-frame work while the window is minimized /
unfocused-and-paused; menus only rebuild layout when something changed (state-driven redraw); never run hidden-HUD logic.
Be honest with the user: TurtMod cannot out-optimize Sodium & co; goal = FPS with TurtMod == FPS without it.

**Targets**: TurtMod < 1% of render thread in normal play, < 2% with everything on; < 0.2% of allocations; A/B FPS
difference within noise. Re-profile after each batch; user confirms looks are identical.

## Part B — "Turtle Flat" design system (the base for every screen)
Measured from the user's OneClient screenshots (`C:\Users\hp\AppData\Roaming\Polyfrost\OneClient\.minecraft\screenshots\2026-12-13_01.3*.png`, 42 shots; re-read them when designing):
flat, square corners, 1 px borders, very dark low-saturation surfaces (panel #11171c, sidebar #15181f, card #1e2631,
border ~#292f33), ONE saturated accent (#2b4bff) used for "on/selected/primary" only, text = tinted white (#d5dbff),
muted grey secondary text, thin outline icons, generous spacing, a one-line description under every setting,
live preview images with an FPS-cost tag, blurred world/panorama behind menus.
TurtMod version (own identity, not a copy):
- **Palette** in `ui/kit/Tokens.java` (+ `ui/Palette.java`, `ui/shell/ShellTheme.java` read from it): dark default with a
  slight green-teal tint in the neutrals (e.g. bg #0f1513, panel #131a18, card #1a2320, border #26302c, text #dcefe6,
  muted #8a9a93), accent = player's colour, default turtle green (~#36c46a), accent-ink for text on accent;
  light theme counterpart; keep theme fade. Replace the current 4 themes + See-Through with: Dark, Light, Glass (see-through) — migrate old values.
- **Shape**: square corners, 1 px borders everywhere on chrome; drop bevels (`Tokens.BEVEL`), PixelBox stair corners and
  rounded rects from menu chrome (gradients stay for the user's HUD/text gradient features).
- **Font**: own bitmap pixel font `assets/turtmod/font/ui.json` (+ our own glyph PNG, drawn from scratch: thinner strokes,
  tighter spacing, ASCII + Latin-1 + arrows/symbols), used via `Style.withFont(turtmod:ui)` in menu text helpers
  (`ui/menu/Paint.text`, `ui/kit/*`); chat/HUD stay vanilla. Remember bold width gotcha (use measured widths).
- **Icons**: redraw `ui/shell/ShellIcons.java` + `ui/TurtIcons.java` as one 1-px outline icon set (same grid, same stroke).
- **Motion**: `ui/Motion.java` single source: hover 120 ms, press 80 ms, page/panel 180 ms ease-out, toasts 220 ms;
  Reduced Motion respected.
- **Components** in `ui/kit/` (one implementation each, used by every screen): Button (primary / secondary / ghost / danger),
  square Toggle, Segmented (On/Off pairs), Slider (value box + reset-to-default arrow), Dropdown, Search field (with
  Ctrl+K hint), Tabs with counts, Tile (icon + name bar filled with accent when on + favourite star), Setting Row
  (title + 1-line description + control), Section header, Toast, Tour popover ("Tour 2 of 5", Skip/Back/Next),
  Context menu with shortcuts, Empty state, Step dots, Preview card with FPS tag.
- `ui/kit/StyleGuideScreen.java` becomes the living reference; build it first and screenshot it.
- **Numeric rules** (researched; put in the skill): text contrast >= 4.5:1 (>= 3:1 for big text and for toggles,
  borders of controls, focus rings), measured against the real panel colour incl. blur/scrim; click targets >= 12 GUI px
  tall (= 24 px at GUI scale 2) with spacing; 4 px spacing grid (4/8/12/16/24/32), gaps inside a group smaller than
  between groups; one accent used ~10% (60 neutral / 30 secondary / 10 accent), semantic colours (danger/warn/ok) only
  for state; never colour alone for on/off (also fill/shape/text); "structure felt, not seen": low-contrast 1 px
  borders, separators only where they carry meaning, sidebar a notch dimmer than content; shadows (if any) one light
  direction, tinted with the background hue, never animated.
- **Motion rules**: hover 80-120 ms, press feedback instant (1 px inset), panels/popovers open 150-200 ms ease-out from the
  trigger side and close faster (~100-120 ms); nothing enters from zero size (start ~0.95); things used tens of times a
  day (search palette, context menu, keyboard actions, tab switches) do NOT animate; feedback < 400 ms or show progress;
  an interrupted animation always ends in the right final state; Reduced Motion = no movement.
- **Pixel-UI rules**: integer pixel scale only (never mix sizes within a screen), every line 1 px at the same scale,
  bitmap font on whole-pixel positions, icons on one grid with one stroke width, small palette (tokens only, no ad-hoc
  colours), 9-slice style panels built from rectangles (no textures needed).
- **Anti-slop list**: no rainbow/purple gradients on chrome, no emoji icons, no rounded cards with coloured left bars,
  no animation on every element, no labels where layout already says it, no grey text on coloured fills.

## Part C — Redesign every TurtMod screen (one phase each, in this order)
1. **Mods menu** (`ui/menu/TurtMenuScreen.java`, 2.5k lines: split into sidebar / grid / module page classes):
   left sidebar (logo, search Ctrl+K, Modules, Profiles, Keybinds, Screenshots, TurtMod settings group, Edit HUD,
   account at bottom); header with title, filter, sort; category tabs with counts; tile grid; module page = header with
   keybind button + tabs (Settings / Style / Layout where it applies) + Setting Rows + live preview pane (existing
   PreviewSim / RealPreviews keep working).
2. **HUD editor** (`hud/HudEditorScreen`/`HudEditorFeature`): top toolbar (Add HUD, Search, Preferences), HUD library
   panel with categories + live mini previews, right-click context menu (Settings, Hide, Lock, Copy/Paste/Duplicate,
   Reset position, Reset settings, Delete) with shortcuts, toolbar on the selected HUD, size labels + alignment guides
   while dragging, keep existing snapping/clamping and undo.
3. **Home / title screen** (`ui/shell/ShellScreen`, `HomeScreen`, `ShellRail`): top nav bar (logo; Play, Wardrobe, Servers,
   Mods, Settings; account right), blurred panorama, bottom-left media card (existing Media Player), bottom-right
   play card (Singleplayer/Multiplayer switch, last server/world + big Play, recent row), footer version line.
4. **Wardrobe** (`SkinsScreen`, `SkinFanScreen`, cape changer), **Servers** (`TurtServersScreen`), **Worlds**, **Gallery**
   (`GalleryScreen`: sort chips, search, albums, empty state), **Profiles**, **Keybinds** (visual keyboard + mouse
   diagram showing bound keys, conflicts), **Packs** (`TurtPackScreen`), **What's new**, **Toasts** (`ShellToasts`, `ModuleToastFeature`).
5. **Loading / startup screen**: TurtMod-styled loading overlay (logo, thin accent progress bar, tip line), same look
   for world loading / connecting screens.

## Part D — Setup wizard + tour (first start, re-runnable from Settings)
Centered panel over blurred background, step dots, Skip / Back / Next. Steps: Look & Feel (Dark/Light/Glass with
preview cards, accent picker, default turtle green) -> Screens (TurtMod/Vanilla per screen, "Use all"/"Use none")
-> Recommended modules (2 per page, live preview image + short description + FPS-cost tag measured on the player's PC
via the A0 kit) -> Menu key -> Done -> 4-step tour popovers on the Home and Mods screens. Saved flag `misc.setupDone`.

## Part E — Vanilla screen replacements (per-screen switch)
Config map `misc.screenStyle` (TurtMod/Vanilla per screen), all default TurtMod after the wizard. Screens: title, pause,
options + video/sound/controls/language/chat/skin/accessibility (re-skin the vanilla option widgets in the TurtMod
layout: sidebar groups + Setting Rows; other mods' config tabs appear as extra tabs), select/create/edit world,
multiplayer list / add-edit server / direct connect, connecting / disconnected / loading terrain, resource packs.
Approach: open our screen in place of the vanilla one via screen-open hooks; our screens call the same vanilla
actions/options so behaviour is identical; "Vanilla" = untouched vanilla screen. Never break other mods' buttons
(keep a "More" area that shows buttons added by other mods).

## Critical files
`ui/kit/Tokens.java`, `ui/kit/*` (components), `ui/Motion.java`, `ui/menu/Paint.java`, `ui/shell/*`, `ui/menu/TurtMenuScreen.java`,
`hud/HudEditor*`, `ui/menu/*Screen.java`, `config/TurtModConfig.java` (misc.screenStyle, misc.setupDone, theme migration),
`TurtModClient.java` (HUD render loop, tick), `utils/Hot.java`, `utils/Guard.java`, `hud/CustomThemeRenderer.java`,
`resources/assets/turtmod/font/*`, `resources/turtmod.client.mixins.json`.

## Verification
- Every phase: build clean; dev smoke with `shot:` screenshots of every touched screen at GUI scale 2 and 3 and
  1280x720 / 1920x1080; contact sheet via `ai-handoff/tools/sheet.py`; check `run/logs/latest.log` for mixin errors;
  close only the dev client.
- Perf batches: real-game JFR (A0) before/after; user confirms visuals identical; A/B FPS at the end.
- Design phases: compare against the OneClient reference shots for consistency (spacing, borders, one accent, every
  setting has a description); user checks in game; install with backup each phase.
- Pending from this session for the user to check: chat search no longer crashes; World Colors sky/fog; crosshair;
  nick hider; armor/FPS/saturation HUD text.

## Progress
### Part 0 - toolkit
- [x] frontend-design skill installed (~/.claude/skills)
- [x] ui-ux-pro-max: reviewed, NOT installed (32 MB web bundle + scripts); its pixel-relevant rules copied into our skill
- [x] Project skills: `.claude/skills/turtmod-designer`, `.claude/skills/turtmod-perf`
- [x] A0 kit: `ai-handoff/tools/jfr_turt.py` (own-code % vs vanilla-inside-hooks %)
      Baseline turt_real4 (all modules on, before fixes): 10.43% inclusive, 7.06% own code, 1.14% alloc
### Part A - performance
- [x] A1 hook sweep: measured CallbackInfo allocs in the real profile -> TurtMod's are tiny (biggest 1.4 MB/2 min);
      the big ones (550 MB + 139 MB) are another mod's. Converted shield arm-pose hook to @ModifyReturnValue + Hot.shieldPose
- [x] A2 HUD: effect timers (cached text), cooldowns (cached tenths), health number (no boxing) - via utils/Fmt
- [x] A3 ticks: ShieldTracker int map (fastutil), TurtKeys no list per tick
- [x] Build + dev smoke 13 Dec 02:18: title + world load, no mixin errors (dev start ~8 min: PC had 277 MB free RAM; Hotwire pre-launch file reads were the slow part, not TurtMod)
- [ ] A4 menus: folded into Part C (new screens written allocation-free)
- [ ] A5 startup: needs a JFR of the REAL game start (user launches with JFR) -> then move TurtMod loading off the main thread
- [x] Installed 13 Dec 02:18 (backup turtmod-backups/turtmod-before-perf2.jar)
- [ ] USER: play 90 s with a new JFR recording -> compare with baseline; then A/B FPS test
### Part B - Turtle Flat design system
- [x] Tokens: new tinted palette; themes Dark / Light / Glass (old 5 migrated once: misc.themesV3; See-Through -> Glass);
      default accent turtle green #36C46A (player's saved accent kept)
- [x] Shape: PixelBox square + 1 px borders, no bevels (Tokens.BEVEL = 0), cornerMask no-op; menu Paint.shadow = no-op
      (HUD keeps Paint.hudShadow); page titles plain (no gradient bands / diamonds / 3D drop)
- [x] Own pixel font turtmod:ui (ai-handoff/tools/make_ui_font.py, 103 glyphs, fallback to vanilla); Paint.ui/uiText/
      uiWidth/uiFit (cached Text per string); kit buttons/segmented/page header/headings use it. Silkscreen removed.
- [x] Motion timings in ui/Motion (HOVER 100, OPEN 180, CLOSE 110, TOAST 220, easeOut, openScale from 0.95)
- [x] Toggle: flat square knob
- [x] Smoke 13 Dec 02:49 (B_*.png in dev run/screenshots), no errors. Rubric: consistency 8, hierarchy 7, detail 7,
      function 8, originality 7 (scute). Not installed yet: install together with C1 so fonts are not half-switched.
- [ ] One outline icon set (ShellIcons + TurtIcons) - do with Part C1 (icons are drawn per screen)
- [ ] Missing kit parts (Setting Row, Dropdown, Search field, Tile, Toast, Tour popover, Context menu, Empty state,
      Step dots, Preview card) - built as each Part C/D screen needs them
### Part C - redesign every TurtMod screen
- [~] C1 Mods menu: step 1 done 13 Dec 03:05 (whole menu on the turtmod:ui font, flat kit) + INSTALLED with Part B
      (backup turtmod-before-flat.jar).
- [x] Deep reference research 13 Dec: all 42 shots + their design system sources (numbers only) -> design/REFERENCE-AUDIT.md
- [~] C1 step 2 (13 Dec): own UI scale (ui/kit/UiScale, 1080p = 2 px), Turtle Flat v2 tokens (layers + alpha borders),
      new shell: sidebar (wordmark, Search Ctrl K, foldable groups, accent nav bar, Edit HUD, account card), header
      (back/forward, 2x title, filter, switch, close), category tabs, tile grid (name bar = switch). Compiles; dev shots pending.
      INSTALLED 03:36 (backup turtmod-before-c1shell.jar). Setting rows: hairlines + reset arrow (compiled).
      Left in C1: outline icon pass, split TurtMenuScreen into files.
- [~] C2 HUD editor (13 Dec): chrome at own UiScale; top bar (mark, Add HUD, Undo/Redo, Grid, Menu, Reset all, Done);
      Add HUD library (turn on any HUD that is off); flat right-click menu with icons + shortcuts; flat icon bar,
      tooltips, X/Y/size field, tour card with step squares. Compiled; dev shots pending.
      INSTALLED 03:50 (backup turtmod-before-c2.jar). Dev hooks editor:lib / editor:ctx.
      Later: size chip while dragging, HUD settings side panel (Settings / Style / Layout tabs)
- [~] C3 Home (13 Dec): reference = screenshots only (their home is closed source). ShellScreen full-bleed mode
      (own UiScale, world fills the screen, top bar: wordmark, Home/Servers/Worlds/Wardrobe/Gallery tabs, Mods,
      TurtMod, More menu, you, hold-to-quit). Home: play card bottom-right (Singleplayer/Multiplayer, last one with
      ping, big Play, recent icons, All), What's new + You cards bottom-left, footer version + Classic menu. INSTALLED 07:31.
- [ ] C1 rest  - [ ] C2 HUD editor  - [ ] C3 Home/title  - [ ] C4 Wardrobe, Servers, Worlds, Gallery,
      Profiles, Keybinds, Packs, What's new, Toasts  - [ ] C5 Loading/connecting screens
### Part D - setup wizard + tour
- [ ] Look & Feel  - [ ] Screens  - [ ] Recommended modules  - [ ] Menu key  - [ ] Done + 4-step tour
### Part E - vanilla screen replacements (per-screen TurtMod/Vanilla switch)
- [x] title (Home)  - [~] pause (vanilla, restyled buttons/sliders/labels)  - [x] options + sub-pages (TurtOptionsScreen, 13 Dec)  - [x] worlds  - [x] multiplayer  - [x] connecting/loading  - [x] packs
- [x] 13 Dec: UI Style Pixel (default, = OneClient "Minecraft"/DARK_PIXEL: pixel font, radius 0, no shadows) / Smooth (Poppins, rounded, shadows); Lucide outline icons everywhere incl. every module tile; tiles 92/24/32/gap 12 from their source

### 13 Dec ~21:50 real-game JFR #5 (D:\turtmod-perf\turt_real5.jfr/.json, user on a server + Servers screen)
- Render thread: TurtMod own code 7.93% (baseline turt_real4: 7.06%) BUT this run includes menu time.
  jfr_turt.py now prints a game/screen split (run it: python ai-handoff/tools/jfr_turt.py D:/turtmod-perf/turt_real5.json).
- In-game entry points (small): crosshair 0.33%, onEndTick 0.33%, safeRender 0.26%, afterRender 0.26%, noWaterFov 0.20%,
  shield status colour 0.20%, customBackground 0.20%.
- Menu cost: TurtServersScreen (drawContent 1.77%: tile/drawGrid/drawFolders/count/wash/sparkline) + ShellScreen 1.70%.
- Allocations: PlayData.writeNow StringBuilder 11 MB + PlayData.history int[] 7.3 MB per 90 s; Paint.rect/PixelBox.fill
  Matrix3x2f + class_11242 ~16 MB; PixelCrosshair.runs 1.6 MB; ServerNames.fromAddress int[] 1.6 MB.
NEXT (perf): 1) PlayData: write only when dirty + reuse a buffer; history(): cache per address, no new int[] per frame.
 2) TurtServersScreen: cache count()/sparkline/wash per server (recompute on data change), not per frame.
 3) PixelCrosshair.runs: cache runs until the pattern/colour changes. 4) ServerNames.fromAddress: cache results.
 5) Paint.rect/PixelBox: batch fills (fewer pose pushes). Then record JFR #6 fully in-game (no menus) and A/B FPS.

### 14 Dec perf batch (after JFR #5)
- [x] PlayData: save only when ping data/motd/version/online really changed; history() cached per address+hour (same array until data changes)
- [x] TurtServersScreen: folder counts cached 1 s; favicon wash looked up by array identity; sparkline day averages cached per history array
- [x] ServerNames.fromAddress cached; Paint.rect skips matrix push at GUI px 1
- [ ] PixelCrosshair gradient outline: draw calls per row are the cost (different colour per row) - left as is
- [x] C2: size chip (W x H) on the dragged HUD's name label. Docked HUD settings panel already exists (dock dev cmd).
- Found already built (Progress above was stale): SetupWizardScreen (Look, Screens, 4 module pages, Keys, Done, pet guide), TurtPauseScreen.
- [x] 14 Dec dev check of every screen (P_*/Q_* shots): Paint.eff() fix - uiTextScaled rounds 0.7 -> 1 but 85 callers measured
      at 0.7 (right-aligned/centred labels overflowed: Esc to go back, server player counts, world tags). KeyboardMapScreen
      moved onto ScaledScreen (was the only big-font screen). Pet LIE arms + lower ROCKET verified. INSTALLED 09:10
      (md5 0d7c1c0ab02f, backup turtmod-before-perf3-ui-fix.jar).
- LEFT (needs the user): JFR #6 in-game + A/B FPS; A5 startup JFR of a real game start.
- [x] 14 Dec: preview CLIPS (ui/menu/ClipPreviews + tools/make_clip.py, dev rec:/orbit:/hidegui:/hurtshake: cmds):
      Freelook orbit (own nametag off), Hurt Cam split Normal|Hurt Cam. Wizard FPS tags. Home tour after setup
      (4 tips, misc.homeTourSeen, dev tour:N). INSTALLED (backup turtmod-before-clips.jar).
- [x] A5 startup: real-start JFR 14 Dec (D:\turtmod-perf\startup.jfr): TurtMod = 10 of 2061 samples (0.5%), 5 on main; nothing to move. DONE, no change needed.
- [x] 14 Dec JFR #6 (turt_real6, in game 99% of time): TurtMod own code 4.74% in game (was ~7%). Then fixed: hitbox outline
      allocs (reused painter + edge buffer, cached Grad per colour/stops; was 57 MB/90 s), EdgeDraw cuts buffer, Guard.run get-first,
      cape download retry backoff. noWaterFov 0.64% = vanilla getSubmersionType inside the redirect (not ours). Built, install when game closed.
- [x] 14 Dec: Settings rows (TurtOptionsScreen): every vanilla/Sodium option drawn as a Setting Row (switch / slider / value picker /
      open arrow + one-line description from the widget tooltip), real widgets underneath. Saving-screen missing texture fixed
      (JoinScreenArt only draws loaded pictures). 360 auto: scene score (OneClient lobby rules: ground survey r16 step2) + calm gate,
      captured on pause / 8 s idle, best of session kept, dull spot never replaces. INSTALLED (backup turtmod-before-settings-rows.jar).
