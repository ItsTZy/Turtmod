# TurtMod TODO (updated 1 Dec 2026)

[x] done   [~] doing now   [ ] to do

## Done
- [x] Server join / ping fix (installed in FPS Modpack). Please confirm servers work.
- [x] Home "Practice" button renamed "Singleplayer" (opens the Worlds list)
- [x] Module improvements: crosshair crit colour, item cooldown ring, freelook scroll distance,
      hitbox fade with distance, zoom spyglass overlay (built; needs an in-game check)
- [x] HUD previews drawn by the real renderers (scoreboard, boss bar, titles, chat, tab, saturation,
      item counter, elytra, slot lock, shulker tooltip, glint, death coords, totem pops)
- [x] World previews: your real world picture (or the title panorama) behind the real 3D player model,
      3D items and 3D blocks. No drawn sky/grass, no "world behind the menu".
- [x] Crosshair: arrow hitmarker now comes from the server's hit packet + arrow damage (mobs too)
- [x] Crosshair editor: shield-break no longer drawn inside the shield; live preview puts each
      indicator where it really shows; gap under the vanilla crosshair fixed for pixel sizes
- [x] Skin changer: capes shown as pictures of the cape (can't test here: dev account has no capes)
- [x] "(like BetterF3)" removed from the Clean F3 option

- [x] Loading screens: TurtMod logo walks the REAL progress bar (start-up + joining), lobby card with the
      server's MOTD + last ping/players, picture brightens as the world really loads, tips only after 2 s,
      saving/disconnected screens show your last picture + "You played Xm on NAME", Reconnect + Copy reason
- [x] Server packs (General > Menus > Server packs):
      - Keep server packs after leaving: rejoining the same server = no download, no reload (on by default;
        a different server or singleplayer drops them first)
      - Move or turn off server packs in the pack screen (Pack Unlocker)
      - Skip server packs (opt-in, warned: some servers still kick)
      - Per-server Accept/Skip/Ask: already in vanilla (edit a server > Server Resource Packs)
      - Download popup: vanilla already shows one (pack N/M + real %), nothing to add
- [x] Test server locked to this PC only (127.0.0.1)

## Doing now
- [x] Dev client test pass (fixed a startup crash in the new server-pack code before install)
- [x] Installed in FPS Modpack (old jar: turtmod-backups/turtmod-1.0.0+1.21.11.before-previews-redo.jar)

## 2 Dec
- [x] Reconnect overlap: TurtMod already had its own Reconnect (with auto-reconnect); the new duplicate is removed,
      "Copy reason" sits above it
- [x] Dev client now logs every optional mixin that applied 0 times (-Dmixin.debug.countInjections)
- [~] git: all real work staged (376 files, no secrets/junk). The commit was blocked by the permission check:
      run  ! git commit -m "TurtMod rounds 9-12"  yourself
- [~] Deep dive into OneClient's code (everything + how they do previews) - running
- [ ] Previews: redo after the OneClient research (you liked the older ones better than the 3D ones)
- [ ] Your play-test list: servers join?, server packs, crit colour, cooldown ring, freelook scroll, hitbox fade,
      capes, loading screens

## 6 Dec (handoff before /clear) - NEXT SESSION START HERE
Installed: build with OneClient-style screenshot previews (fullbright/overlay/colour filter), plain HUD previews,
server rows tinted by icon, Reconnect overlap fix (backup: turtmod-backups/...before-oneclient-batch.jar). NOT play-tested.
- [ ] BUG starred servers "don't save": real cause = config file found EMPTY at load (6x turtmod-broken-*.json, all 0 bytes,
      latest 2 Dec 20:10) -> TurtMod resets config -> stars + settings lost. ConfigManager.save is already tmp+ATOMIC_MOVE,
      so find the OTHER writer that can leave turtmod.json empty (ProfileManager? any Files.write/newBufferedWriter on
      CONFIG_PATH), and on load fall back to turtmod.json.tmp / last good backup instead of resetting.
- [ ] BUG thin line above pictures is back (ShellImages.drawCover half-texel inset / 1px trim; check server pictures + Home)
- [ ] Server pictures as FULL background of server tiles/detail (not the right-side strip)
- [ ] Smarter server pictures: OneClient LobbyCapture rules (ai-handoff/oneclient-deep-dive.md + 05 report): capture only when
      calm (still 3s, 10s after join, every 5 min or moved 24 blocks), spot score >= 34: sky >= 40%, flat ground, variety,
      relief, builds/lights; reject water > 65%, lava, void, unloaded, Nether roof; per-server off, off while server pack.
- [ ] Redesign in OneClient style (user likes it): Phase A design tokens + animated soft background, Phase B module cards
      (preview top, toggle footer), dimmed disabled options, changed-setting marks, Phase C three-column Home, D connect card.
- [ ] Read background reports when done (ai-handoff/): punchy-ui.md (Jacaranda UI), perf-audit.md (performance),
      oneclient/01,02,05,06 (03 + 04 done). Then do the perf fixes.
- [ ] git commit still blocked for Claude: user runs  ! git commit -m "TurtMod rounds 9-12"

## 6 Dec (session 2)
- [x] Config reset bug: real cause = turtmod.json full of ZERO bytes after a hard shutdown (data never flushed).
      Save now fsyncs before the swap + keeps turtmod.json.bak; a damaged file is restored from .bak/.tmp, not reset.
- [x] Capes stuck on "Loading your capes": HTTP client shared the 2-thread NET pool its callers block in -> deadlock.
      HTTP client now has its own pool; loader always finishes and says why it failed.
- [x] Keys page + keyboard map now list and edit every Minecraft / other-mod key (TurtKeys.GameEntry, everything()).
- [x] Built + installed (backup: turtmod-backups/...before-config-capes-keys.jar). [ ] in-game check of the 3 fixes.
- [x] All research reports done: oneclient/01,02,05,06 + punchy-ui.md (perf-audit.md never got written).

## 6 Dec (session 3)
- [x] Thin line above pictures: drawCover placed images on truncated GUI units; now exact device pixels like Paint.
- [x] Server pictures = full background of tiles + detail header (ShellImages.fullBackdrop), checked in dev client.
- [x] Smarter pictures: SpotScore (flat/sky/variety/relief/builds/lights; refuses void/lava/water/no sky/looking down),
      only when calm (still 3 s, not hurt 10 s), 10 s after join, every 5 min or 24 blocks; keeps the nicer picture (.score).
      Skipped OneClient "off while server pack" (a server picture SHOULD show that server's textures).
- [x] Classic title screen: TurtMod buttons anchor to the real rows (Mod Menu moved them); Last servers list no longer
      overlaps the TurtMod Home button.
- [x] Keys page order: TurtMod keys, Minecraft keys, module toggles; other mods keep their own category name.
- [x] Installed (backup: turtmod-backups/...before-pictures-titlebtns.jar). NOT play-tested.
- [ ] BIG UI PLAN: ai-handoff/ui-plan-turtle-pixel.md (OneClient layout + Jacaranda craft). Waiting on 4 answers, then Phase 1.
- [ ] Check join/leave screens (Reconnect / Copy reason) with Mod Menu in the real modpack.

## 6 Dec (session 4) - UI Phase 1 DONE
- [x] ui/kit/: Tokens (Night Pond + Paper Sand, 350 ms fade, Tokens.force for side-by-side), Kit (Hit, State, pixel heading font, anim),
  PixelBox (2-step corners, flat box, pressable bevel, scute + spinner), TurtButton, IOToggle, Segmented, PageHeader.
- [x] Heading font: assets/turtmod/font/heading.json (Silkscreen ttf, files renamed lowercase). Config misc.uiTheme (0 dark, 1 paper).
- [x] Dev hooks: `style` (Style guide, both themes side by side), `theme:dark|paper`. Smoke-tested at GUI 3 + 1600x900: all good.
- [ ] Not installed (nothing user-visible yet). NEXT = Phase 2: TurtMenu module grid + module page on the kit (needs SettingRow, ThinSlider, Swatch).

## 6 Dec (session 4b) - UI Phase 2 DONE + installed
- [x] Menu colours now come from the kit (TurtMenuScreen.syncTokens via ShellTheme.refresh): every screen using PANEL/TEXT/... follows Night Pond / Paper Sand.
- [x] Module grid: 16:9 cards (category-tinted well + real item sprite, category chip, gold favourite badge, accent stripe when on, dimmed when off, 1 px hover lift), up to 4 per row; drag-reorder works in 2D.
- [x] Module page is full width: back / Preview / Hide / star / I-O switch, pixel title + one line; preview column on the right when content >= 420 px, else a "Preview" button.
- [x] Setting rows: name + dim subtitle (tooltip only when cut), changed = accent square (click or right-click row to reset), I/O toggles, segmented enums (<=4 values), thin slider + value bubble, pixel swatches. Footer: kit buttons + "Saved ✓" for 2 s after each change (changes now save at once).
- [x] Icon-rail sidebar under 460 px panel width. Tested GUI 2/3 + 900x520 window, both themes. Backup: turtmod-backups/...before-ui-phase2.jar. NOT play-tested by user.
- [ ] Card pictures are item sprites, not real per-module screenshots yet (needs a capture pass in a world).
- [ ] NEXT = Phase 3: Home + Play + Worlds restyle on the kit.

## 6 Dec (session 4c) - UI Phase 3 DONE + installed
- [x] Shell (Home/Play/Worlds + rail, palette, toasts, images): pixel corners everywhere (PixelBox.round / cornerMask drop-ins), flat cards with hover border (no shadows), pixel-font captions + page titles (PLAY, WORLDS), kit bevel buttons for pills, Play size switch = Segmented, hard-coded greys -> theme colours, ShellScreen.CARD follows the theme.
- [x] Paper Sand: sand wash over the menu background so dark text reads; rail follows the theme. Backup: ...before-ui-phase3.jar.
- [ ] Paper: server tile pictures look washed (tile fade blends into a light card) - fix in Phase 7.
- [ ] NEXT = Phase 4: editors (SaveFooter, KeyHints, PreviewPane) for crosshair, hitbox, skins.

## 6 Dec (session 4d) - UI Phase 4 DONE + installed
- [x] Kit: EditSession (JSON snapshot of a config section; dirty / saved / revert, refills final maps+lists in place), SaveFooter ("Not saved yet" / "Saved ✓" / "No changes" + Cancel / Save), KeyHints (key caps), PreviewPane (well + context Segmented; not used by a screen yet).
- [x] Crosshair editor: SaveFooter (Cancel reverts cfg.visual + reloads grid), KeyHints line, pixel shapes, LIVE preview over the real day.png screenshot.
- [x] Hitbox colours: SaveFooter (Cancel reverts cfg.hud) + Clear all; pixel shapes. Skins: pixel shapes. All three follow the theme (ShellTheme.refresh in render).
- [x] Dev hooks: xhair, hitboxes, skins. Backup: ...before-ui-phase4.jar.
- [ ] Verify in game: Cancel really reverts (synthetic clicks via bg.ps1 didn't reach the buttons; dirty status verified). Cancel does not revert gradient defs (cfg.gradients).
- [ ] Skins 3-column rework + PreviewPane use (plan item 4) not done yet.
- [ ] NEXT = Phase 5: HUD editor island + snapping + undo.

## 6 Dec (session 4e) - UI Phase 5 DONE + installed
- [x] HUD editor: island toolbar (Undo / Redo / Grid on-off | Mod menu / Reset all / Done) as kit bevel buttons in a pixel box; moves to the top when a HUD sits under it.
- [x] Bottom-left hint pill -> KeyHints key caps (Drag, Alt, G, Ctrl+Z, F1). Stale colour alias class M removed (it copied menu colours once at class load), so the editor follows the theme. Pixel shapes.
- [x] Snapping, guides, measure, vanilla ghosts, undo already existed (no change). Backup: ...before-ui-phase5.jar.
- [ ] Not done from the plan: right-side inspector with SettingRows (still the icon bar + Settings button), equal-gap snap badges, multi-select "Mixed" values.
- [ ] NEXT = Phase 6: keyboard map key caps, Profiles chips, Packs two-list, Clean F3 two-list.

## 6 Dec (session 4f) - UI Phases 6 + 7 DONE + installed
- [x] Phase 6: every remaining TurtMod screen (keybinds, keyboard map, command keys, F3 order, nick, registry picker, kits, gallery, mods, Modrinth packs, profiles, packs, what's new, colour picker) on pixel shapes + theme refresh; keyboard map = bevel key caps (selected = pressed); profiles = preset chips with a colour stripe. Dev hooks: keymap, keys, profiles, f3order.
- [x] Phase 7: General > Appearance > "Menu Theme" (Night Pond / Paper Sand, segmented) - Paper Sand is now a real user setting. Remaining smooth bordered boxes -> pixel boxes; tooltip follows the theme.
- [x] Small window (854x480) check: menu (icon rail + Preview button), Worlds, crosshair editor (key hints hide when the panel is short). Backup: ...before-ui-phase6-7.jar.
- [ ] Paper: server tiles with pictures still look washed (picture fades into a light card); keyboard map arrow keys slightly past the panel edge at GUI 3 / 1600 wide; F3 order still has the old pill switches; Packs/F3 not reworked beyond the kit look.
- [ ] Phase 8 (quality gate) partly done via the contact sheets; still to do: Reduced Motion pass, GUI 4 sweep, real per-module card screenshots, the user's in-game play test.

## How I work on it
- One dev client stays open; changes go in through Hotwire (no restarts unless needed).
- Research first when I don't know how something is done (other clients/mods).
- No hand-drawn art: real textures, real models, the TurtMod logo.

## 6 Dec (session 5): "make it better" polish + wardrobe
- Done+installed: plain switches (no letters/grip), real item icons in sidebar/rail (kit/ItemIcon, pixel-exact scale),
  compact module cards (item tile), font symbols -> ShellIcons via TurtButton.glyphFor, no green selected dot,
  HUD editor icon bar smaller + kit look, TurtButton.legacy/chip on 14 leftover screens, F3 kit switches,
  vanilla buttons = kit bevel (VanillaButtonLook). In-game HUD look left alone (user: don't change it).
- Fixed: keyboard map width from widest row; paper server pictures (pale scrim, right side clear);
  hitbox Cancel reverts gradients (EditSession map mode).
- Wardrobe (SkinsScreen) re-laid out Quick-Skin style (layout ideas only, QS is ARR): skins grid w/ heads + fav star,
  model on turntable, name tag click=rename, tools (arms/cape/import/delete), big Apply.
- NEXT: armour-hide pieces round the ring, favourites fan hotkey, poses, skin history, local (only-you) mode;
  then perf plan (ai-handoff/perf-plan.md).
- Wardrobe part 2 DONE+installed: 3D bust cards (drawBust), poses (Stand/Walk/Run/Sneak), armour slots round the
  turntable -> hud.hideArmor (HideOwnArmorMixin on class_909.method_62461, own player, your screen only),
  "Only me" skin (hud.localSkinFile via AbstractClientPlayerEntityMixin), Starred/Recent sort (lastUsed = history),
  Skin Fan key (SkinFanScreen, unbound by default, Wardrobe group). Removed module-page title shell dot.
- Untested in a world: fan, armour hiding, Only me on your player. NEXT = perf plan.
