# TurtMod performance plan (written 11 Dec 2026, from 2 profiles of the REAL game)

Goal set by the user: TurtMod should cost ~0% FPS, and improve FPS where it can. No "low-end mode" switch
(user rejected that before): every fix must be invisible code work. User PC: Intel HD 520 (very weak GPU),
plays "D:\Games\.minecraft\profiles\Simply Optimized & Up to Date (1)" (Sodium 0.8.15, ImmediatelyFast, Lithium,
C2ME, MoreCulling, ModernFix, BadOptimizations, ScalableLux, FerriteCore, VMP, Krypton, WalksyLib...).
Settings: render distance 5, sim 5, particles minimal, vsync off, maxFps 260, gui scale 3.

## How it was measured
- JFR attached to the running game: `jcmd <pid> JFR.start duration=90s settings=profile filename=...`
  then `jfr print --json --events jdk.ExecutionSample,jdk.ObjectAllocationSample`.
- Aggregator: count only the thread named exactly "Render thread" (the "Render" match also catches Sodium's
  chunk-builder threads). A sample counts as TurtMod if any frame's class OR method name contains "turtmod"
  (mixin handlers live inside Minecraft classes as `handler$xxx$turtmod$name`, `redirect$...`, `localvar$...`).
  Script: session scratchpad agg2.py; rewrite it into ai-handoff/tools/jfr_turt.py next time so it survives.
- JFR "profile" costs ~1-2%, and it SAMPLES (every ~10-20 ms), so small items are noisy. For the final proof do an
  A/B FPS test: same spot, same view, 30 s average FPS with TurtMod vs TurtMod removed (and with all modules off).

## Results
Profile 1 (60 s, mixed menus + play): TurtMod = 5.1% of main render thread. Allocation 86 MB of 4315 MB (2%).
Profile 2 (90 s, gameplay): TurtMod = **7.2% of main render thread**. Allocation 67 MB of 8411 MB (0.8%).
7% of the frame is real: at 50 FPS that's ~3-4 FPS. Target: under 1%.

## Fix list, biggest first (P2 = profile 2 numbers, P1 = profile 1)
1. **HUD render wrapper: Guard.run + TurtModClient.safeRender + onHudRender = 1.5% inclusive (P2).**
   Includes the HUD contents. Check that Guard/safeRender do no per-call allocation (lambdas capturing state,
   try/catch building strings, timing). Skip disabled/empty HUD elements before any wrapper call.
2. **class_757 `turtmod$filter` handler = 0.5%, 1.9 MB alloc (P2).** GameRenderer hook (Color Filter?). Runs every
   frame even when the filter is off? Early-exit first; never allocate (cache matrices/arrays/uniform values).
3. **class_757 `turtmod$noWaterFov` redirect = 0.4%, 3.7 MB alloc (P2).** A FOV redirect should cost nothing.
   Something allocates on every call (boxing, Optional, config lookup creating objects?). Make it allocation-free.
   Also `turtmod$modifyFov` (0.1-0.2%).
4. **Client tick work = onEndTick 0.5% (P2):** ShieldTracker.tick 0.3%, PvpTracker.tick 0.2%, TurtKeys.accept 0.2%,
   plus lambdas $14/$30 in onClientTick. Run only when the owning module is on; avoid scanning all entities
   every tick (cache, or every N ticks); TurtKeys: check only bound keys.
5. **Armor HUD: HudPanelsFeature.render / renderArmorHud / drawArmorAt 0.3%;** getDurabilityText allocates and is
   even called from getArmorHudScaledHeight (layout measuring builds strings every frame). Cache text per item
   stack + durability; recompute only when it changes.
6. **Text with gradients: CustomThemeRenderer.drawGradientString ~10 MB alloc (P2)** (drawString,
   renderBracketedText, drawHudLabel). Per-character colour objects / substrings every frame. Cache the coloured
   text per (string, colours, time bucket) or draw without per-char allocation.
7. **Pixel crosshair: PixelCrosshair.runs <- layer 5.8 MB alloc + redirect `turtmod$crosshair` 0.2% (P2).**
   The crosshair's pixel runs are rebuilt every frame. Build once when settings change, cache.
8. **PixelBox.fill / shape / box / scute / cornerMask ~10 MB alloc (P1+P2)** and Paint.fillRounded/roundCoarse/
   cornerMask: shapes rebuilt each frame. Cache per size/radius.
9. **SaturationFeature.drawAt 1.6-2.1 MB alloc.** Same idea: cache strings/positions.
10. **ConfigManager.mergeInto: 29 MB (P1), 3 MB (P2) DURING PLAY.** The config is being re-merged from JSON
    repeatedly. Find who calls applyJson/mergeInto at runtime (save-on-change? menu peek? a timer?) and stop it:
    config should load once and save on change only.
11. **NickHider: class_5223 `localvar turtmod$nick` 0.4% + NickHider.replace/swap (P1).** Runs on EVERY text draw.
    Exit instantly when nick hider is off; when on, quick indexOf on the name before any work; cache results.
12. **WorldColors.attribute via class_12205 `turtmod$getAt` 0.3% (P1).** Environment-attribute lookups each call;
    exit when World Colors is off, cache values per tick.
13. **Hearts: PlayerHeartSpriteRenderer.drawHeart ~9 MB alloc (P1)** via class_922 `renderHeartSprites`, and
    class_1007 `setHeartsLine` 0.2%. Cache heart positions/colours per frame or per health change.
14. Smaller handlers seen once: class_312 freelook mouse wrap, class_1309 `oldHeadTurn` (Old Animations body turn:
    early-exit when off), class_5697 shield capture, class_922 noDeathTilt, class_437 customBackground.
15. **Menus only (not in-game FPS but laggy UI):** TurtMenuScreen.moduleCard/drawList/drawSidebar, Paint.text/fit,
    MenuSearch$Field.of, HomeScreen.drawContent/drawRecent, ShellScreen/ShellRail, ShellImages.drawCover,
    JoinScreenArt.info + Paint.cornerMask, ServerNames.fromAddress/display (per frame address parsing: cache),
    class_412 `turtmod$status` redirect.

## Rules for the fix pass
- Every hook: first line = cheap "is this module on" check, no allocation before it.
- No per-frame `new`, String.format, string concat, lambdas capturing locals, boxing, streams in render/tick paths.
- Cache anything derived from settings; rebuild on config change (one version counter bumped on save).
- After fixing: re-profile the same way (90 s gameplay), aim for TurtMod < 1% of main render thread and
  < 0.2% of allocations, then the A/B FPS test.

## Ways TurtMod could RAISE FPS (ideas, check each doesn't change looks)
- Skip drawing HUD elements fully hidden behind others/off-screen; draw static HUD parts into a cached layer.
- Don't hook anything for modules that are off (gate mixin work behind one boolean read).
- Free FPS for the user without code: Smooth Lighting off (AO lighting was a top cost in the world rendering).

## Profile 3 (120 s, user turned EVERY module on, played): TurtMod = **10.4% of main render thread**, 337 MB alloc (1.1%)
New / bigger items with everything on:
- **CustomThemeRenderer gradient text = the #1 allocator: ~143 MB in 2 min** (drawGradientString via drawString,
  drawHudLabel, renderBracketedText) + textWidth 6 MB + smoothRound->TurtUIUtils.drawRoundedRect 6.6 MB.
  0.7% CPU inclusive. Fix FIRST: zero-allocation gradient text (reuse buffers, cache widths per string).
- **Old Animations item pose: class_759 `turtmod$oldPositions` wrap 0.7% + OldAnimations.itemPose 0.6%.** Runs for
  every held item every frame: cache the computed Matrix4f per (class_804 display, hand) — the display objects are
  shared per model, so an IdentityHashMap cache makes it nearly free. Avoid `new Matrix4f` per call.
- **Held Item Scale: class_759 `turtmod$applyHeldItemScale` 0.3%.**
- **noWaterFov redirect 0.6%** (again: confirmed hot).
- **Pixel crosshair: 0.4% + layer 11 MB + runs 7 MB** (rebuilt every frame: cache).
- **HUD: Guard.run 2.3% / safeRender 1.7% inclusive; ArmorHud 0.6%; ReachDisplay 0.4%; FpsPingOverlay 0.3%;**
  HudPanelsFeature.drawTraySprite 7.7 MB alloc.
- **PlayData.writeNow 5.6 MB** from a scheduled task: writing the play-time file too often/in a big way.
- PixelBox.fill (shape/box/cornerMask) ~25 MB, hearts 6 MB: cache shapes.
Order for the fix pass: gradient text -> HUD wrapper/Guard -> item pose cache -> noWaterFov -> crosshair cache
-> armor/tray/reach/fps HUDs -> PixelBox/Paint shape caches -> config re-merge -> ticks -> nick/worldcolors -> menus.

## Done 11 Dec: fix #1 gradient text (CustomThemeRenderer, both drawGradientString overloads)
One draw call per string with per-letter colour Styles (class_5481 + class_332.method_51430) instead of one draw per
letter. Per-call style array (GUI text draws are deferred: a shared buffer would show wrong colours). Built 16:08,
INSTALLED 16:10 and USER CONFIRMED: looks identical. Next = fix #2 (HUD wrapper Guard.run/safeRender).
Rules from the user: no visual regressions at all (identical looks), no low-end mode, keep every feature.

## Fix #2 checked 11 Dec: Guard.run itself is NOT the cost
Guard.run/safeRender "2.3% inclusive" = the HUD features running INSIDE it. Guard's own work per call is tiny
(1 ConcurrentHashMap lookup, 2 nanoTime, a few field writes, one captured lambda); ~64 calls/frame = microseconds.
Keep Guard (it protects the game and feeds the Performance page). Optional micro-win later: per-call-site cached
Stat (skip the map lookup) and non-capturing calls. The REAL next targets are the features inside it:
HudPanelsFeature armor HUD (getDurabilityText built every frame, even for layout height), drawTraySprite allocs,
ReachDisplayFeature, FpsPingOverlayFeature, SaturationFeature, hearts. Then item-pose cache, noWaterFov, crosshair.
- Done 11 Dec 16:18 (built, NOT installed: game was open): armor HUD durability text cached (HudPanelsFeature
  getDurabilityText, key = mode+damage+max, identical strings). drawTraySprite allocs = vanilla blits, unavoidable.
- Profiler files live in D:\turtmod-perf (C: was full on 13 Dec). Write new recordings there.

## Batch 13 Dec (built 01:10, not installed yet)
- Chat search crash FIX: ProfileLookupCrashFixMixin (class_11784.method_73289 wraps class_634.method_73471, retries on CME).
  Vanilla race: name-based chat heads resolved off-thread while the tab list HashMap changes; chat search redraw triggered it.
- ColorAdjust.upload: Objects.hash (boxing every frame) -> manual hash.
- PixelCrosshair: solid-colour crosshair/outline drawn as cached merged rectangles (rectsOf, WeakHashMap per grid).
- OldAnimations.itemPose / thirdPersonPose cached per class_804 (IdentityHashMap, read-only results).
- FPS counter text + saturation text rebuilt only when the numbers change.
- NickHider.replace result cache (ConcurrentHashMap, cleared on settings change + every 1 s).
- WorldColorMixins$Colors: @Inject+CIR -> @ModifyReturnValue gated by Hot.worldAttr (no CIR allocation).
- Checked and left alone: noWaterFov (vanilla's own camera fluid check inside our redirect), PlayData (IO thread),
  ConfigManager.mergeInto (profile switch only), PixelBox/hearts/tray (vanilla per-fill cost), HeldItemScale (cheap).
- TODO: confirm in a dev launch that WorldColorMixins$Colors + ProfileLookupCrashFixMixin apply (no mixin errors).
- User wants more: sweep every hot-path hook (entities, held items, text, HUD, world, ticks) for early exits and
  zero per-frame allocation; then re-profile the real game; final A/B FPS test with vs without TurtMod.
  Told the user honestly: TurtMod cannot beat Sodium & co at raising FPS without changing visuals.
