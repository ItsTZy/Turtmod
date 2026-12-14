# Old Animations + Fake Situations: progress

Plan: `ai-handoff/old-animations-and-previews-plan.md`. This file is updated as work happens.
Legend: [x] done · [~] in progress · [ ] not started · (T) = tested in the dev client · (I) = installed in the FPS Modpack

## Phase 1: Fake Situations v2 (engine)
- [x] (T)(I) One situation per option, loops while editing, Before → After flip, staged on the right side
- [x] (T)(I) Dummy with diamond armour, sword and shield, your skin, hit flash
- [x] (T)(I) Safety: client-only, everything undone on stop/close/leave

## Phase 2: Situations for every module
- [x] Situations written for every module in the plan table
- [x] (T) Checked in game 9 Dec: night, block target, zoom, titles, thrown, dropped, fishing, TNT, orbs, food, glint, totem pop counter all show. The boss bar was hidden only by the dev config's "Hide Boss Bars".

## Phase 3: "Old Animations" module, part 1 (9 Dec)
Rebuilt from the old 1.7.10 / 1.8.9 vanilla numbers, with no code copied from other mods. Visual only: no extra packets are sent.
- [x] Config: module switch, preset row **1.7 / 1.8 / Vanilla / Custom**, one option per feature
- [x] Block-hit: the arm swings while you use an item and hold attack on a block, with block-crack particles (optional: in the air too)
- [x] 1.7/1.8 sword-block pose (only when the server lets swords block)
- [x] 1.7 first-person item positions: only for standard flat items. Blocks, shields, rods and resource-pack models with their own display are left alone.
- [x] Old sneak camera: 1.7 drops at once and eases back up, 1.8 snaps both ways
- [x] Old equip animation: 1.7 dips on every slot change, 1.8 only when the item changes, no attack-cooldown dip, no dip on use (except creative block placing)
- [x] Swing on missed clicks; no swing on item use / entity interact / drop (the swing packet is still sent)
- [x] Old glint speed (held and inventory items)
- [x] Menu wiring: "Old Animations" row (Visual tab), settings page, reset, peek/see-through
- [x] Live-preview situations: blocking sword + block-hit swings, sneak down/up, swing then item switch (equip), fast clicks (miss swing), snowball throw (use swing); item positions = held swing, glint = glint
- [x] Build OK (9 Dec)
- [x] (T) Dev smoke test (run 2): no mixin errors; 1.7 item positions visibly change the sword; vanilla vs 1.7 block poses differ; sneak camera moves; equip / miss / glint previews run. New dev hooks: `shot:NAME`, `change:Enabled`.
- [x] (I) Installed 9 Dec ~03:50 (backup: FPS Modpack/turtmod-backups/turtmod-before-oldanims.jar)

## Phase 4: "Old Animations" module, part 2 (the items marked (code) below are INSTALLED in the same jar)
- [x] (T) previews run; Backwards walking (body turns toward the walk direction, max 75° from the head), head snap on other players, free head while blocking
- [x] (code) Old third-person blocking arm (1.7 / 1.8: doesn't follow the head)
- [-] Old third-person bow arms: not needed (modern vanilla uses the same arm numbers as 1.8)
- [x] (code) Old cape movement (plain lerp, no lean damping or caps)
- [x] (code) Camera extras: tilt when falling (with view bobbing), 1.7 hurt-tilt timing
- [-] Hurt-tint presets: not needed (modern red = 1.8 at about 30%; 1.7's 40% red can be set in Hit Color)
- [x] 1.7 third-person item positions (see part B)
- [x] Old fishing rod (pose; line colours are the Fishing Line module) (see part B)
- [x] (code) 2D dropped items (flat items face you like 1.7; blocks stay 3D; Item Scale "Lie Flat" wins)

## Notes
- Files: `visual/OldAnimations.java`, `mixin/client/OldAnimHeldMixin.java`, `OldAnimClientMixin.java`, `OldAnimCameraMixin.java`,
  `OldGlintSpeedMixin.java`, `ItemRenderStateAccess.java`, `ItemLayerAccess.java`.
- Skipped on purpose: anything that changes gameplay on the server (no hit delay, old sneak hitbox, etc.).

## Phase 4 test notes
- Steady 1.7 sword-block shot looks right. Backwards-walk dummy preview runs.
- Not verified yet: 2D dropped items (dev config has Item Scale "Lie Flat" on, which wins), cape movement, falling tilt, third-person blocking arm (hidden behind the menu).
- Remaining to build: old fishing rod, 1.7 third-person item positions.

## Phase 4 part B (installed 9 Dec ~14:35, backup turtmod-before-oldanims-p4b.jar)
- [x] Old fishing rod: 1.7 first-person rod pose (part of "1.7 Item Positions")
- [x] "1.7 Third-Person Items" option (OldThirdPersonItemMixin on class_989.method_4192); only seen small in a shot so far
- [x] Menu footer: "What's new" link replaced by "Keybinds" (user request); What's new still on the About page; removed from the Ctrl+K list
- [x] Fix: 2D dropped items faced sideways when Item Scale "No Spin" was on (undid the wrong spin angle)
- [x] Fix: preview dummy now walks for real (moved through its lerp inside the tick, so limbs swing and the body turns), walks a diagonal so Backwards Walking shows
- [x] (T) Backwards Walking verified: on = body sideways, off = faces you
- [ ] Head Snap: only timing differs, not judged from screenshots
- Dev test notes: dev config theme set to 0 (See-Through keeps the menu over the preview); win: resize can fail on a file-lock clash, send it twice
- User asked whether this is 100% Animatium: answered no guarantee (rebuilt from old vanilla numbers, no Animatium code); offered a side-by-side test in a separate profile

## 11 Dec: shield fix + FPS (user has ~5% weekly usage left: keep work cheap)
- Block-hit now never swings while using a SHIELD (user: it never did). Eating/bow swing only when aiming at a block (1.7 rule, user confirmed).
- New options, OFF by default and not in presets: "Shield + Sword Shows The Sword Block (hides the shield)" (oldShieldSword), "Sword Block Without A Shield (looks only)" (oldFakeSwordBlock).
- Old Animations icon = diamond_sword (TurtModuleIcons); user rejected/interrupted a change to clock, ask before changing.
- User now plays "D:\Games\.minecraft\profiles\Simply Optimized & Up to Date (1)" (Sodium, ImmediatelyFast, Lithium, C2ME, MoreCulling...). PC = Intel HD 520 (very weak). FPS 30-60.
- NEXT: FPS pass on the REAL game (user says dev client isn't representative): user launches that pack and plays, then attach JDK21 jcmd <pid> JFR.start duration=60s settings=profile, jfr print --json, aggregate with ai-handoff/tools/jfr_agg.py (also count mixin handler frames: method names containing "turtmod$"). Fix TurtMod's top costs. No low-end-mode switch (user rejected); perf must be invisible.

## 11 Dec REAL-GAME PROFILE (Simply Optimized pack, JFR 60 s, user playing)
- TurtMod = only ~3.5% of sampled render/chunk-thread time. Most time = Sodium chunk meshing (block models, smooth-lighting AO) and vanilla world code. The HD 520 GPU is probably the main limit, so TurtMod is NOT the main cause of 30-60 FPS.
- Note: the agg filter "Render" also matches Sodium's chunk-builder threads; next time split the main "Render thread" from the workers.
- TurtMod's biggest costs (each ~0.2-0.4%, worth trimming):
  1. NickHider: class_5223 text-visitor hook (turtmod$nick) + NickHider.replace/swap run on EVERY text draw -> skip instantly when nick hider is off or no name is in the string, and cache per-string results.
  2. Guard.run / TurtModClient.safeRender wrappers around every HUD render.
  3. HudPanelsFeature.renderArmorHud/render.
  4. WorldColors.attribute (class_12205 getAt handler): per-lookup cost -> cache per tick.
  5. ServerNames.fromAddress/display, JoinScreenArt.info, class_412 status redirect, HomeScreen/ShellScreen drawing (menus only, not in-game).
  6. Paint.text/circle/fillRounded/roundCoarse (menus).
- 15 GCs in 60 s: check allocations next time (add jdk.ObjectAllocationSample to the jfr print).
- Raw recording: %TEMP%\turt_real.jfr (may get cleaned). Aggregator: session scratchpad agg.py (copy of jfr_agg idea with turtmod$ handler names).
- Tips for the user that cost nothing in code: vanilla smooth lighting off (AO was a top cost), Sodium settings (chunk-builder threads, entity culling), keep render distance 5.
