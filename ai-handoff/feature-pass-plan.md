# TurtMod feature pass: research findings + implementation task list (6 Dec 2026)

Rule for every item: match the real thing (vanilla code in `_mcref/all`, or the referenced mod's source), never
guess; previews draw the REAL feature code path where possible and have no backdrop when the real HUD element has
none. Each phase = one build + one smoke test (contact sheet at GUI 2/3 + small window), then install.

Priority key: P1 = broken / user called out as wrong, P2 = accuracy upgrade, P3 = nice-to-have.

---------------------------------------------------------------------------------------------------------------
## Leftovers from earlier rounds (finish first, small)
- [ ] P1 In-world check of Skin Fan, armour hiding, "Only me" skin (dev world).
- [ ] P2 GUI scale 4 + Reduced Motion sweep of the new kit screens.
- [ ] P2 Crosshair editor Cancel: click-verify in dev client.
- [ ] P3 Wardrobe: immersive mode (phase 2, later).

---------------------------------------------------------------------------------------------------------------
## 1. Emoji Type (P1, new module "Emoji Type")
### Findings (source: Norbiros/emojitype, GPL-3.0, Modrinth "emoji-type")
- Output is plain **Unicode** typed into the text field: no textures. Everyone sees it (if their font has the glyph).
- Conversion happens **while typing**: after every typed char, every complete `:code:` in the field is replaced
  (cursor moved by the length difference). Not on send.
- Autocomplete: typing `:` + letters (no space after the colon) feeds suggestions into the **vanilla chat
  suggestion popup** (same look/keys as command suggestions: Tab / arrows / Enter). Picking one deletes the typed
  `:partial` and inserts the emoji. Slash commands are skipped.
- Works in chat, signs, books, anvils (conversion); autocomplete only in chat.
- 200+ emojis in packs: "Minecraft Essentials" (⚔ ⛏ 🏹 ☀ ❄ …), "Text Art (Kaomoji)", "Letter Emojis" (ⓐ Ⓑ …);
  custom packs = YAML in `config/emojitype/emoji_packs/`; packs on/off in config. No keybinds.
- It's GPL: we write our own code + our own emoji table (no copying their pack files).
### Steps
1. `chat/EmojiType.java`: our table (shortcode -> Unicode), only code points the vanilla font renders
   (check against `assets/minecraft/font` unifont/default providers; drop ones that show as boxes).
2. Mixin on `class_342` (EditBox) `charTyped` RETURN: replace complete `:code:` occurrences, fix cursor.
   Same for the multi-line field (books/signs).
3. Mixin on the chat suggestions (`class_4717` CommandSuggestions `updateCommandInfo` TAIL): when the current word
   starts with `:` and it's not a command, build vanilla `Suggestions` from matching shortcodes (label `😀 :smile:`).
4. Hook the suggestion-apply so it inserts the emoji, not the label.
5. Config: module on/off, packs on/off, custom packs folder (`config/turtmod/emoji/*.txt`, `code=emoji` lines).
6. Preview: a fake chat box typing `:sword:` showing the real popup look and the conversion.

---------------------------------------------------------------------------------------------------------------
## 2. Preview fixes (P1)  [ScenePreviews / RealPreviews / MenuPreviews]
- **Held Item:** current preview isn't the feature. Draw a first-person hand + held item using the module's real
  transform values (heldItemPos/Rot/Scale X-Y-Z, swing %, no-equip-bob) so sliders move it live. Step: reuse the
  item-in-hand transform math from the held-item mixin in a GUI item render (pose stack translate/rotate/scale).
- **Name Tag:** background "doesn't work". Vanilla name tag = text on a see-through black plate
  (`Options.getBackgroundColor(0.25f)` → alpha ~64) above the head. Preview: player model + real name tag drawn
  with our nametagBackgroundPercent / nametagSizePercent / nametagHeight, so the plate visibly changes.
- **Back Fishing:** fix + improve: show the bobber line from the rod tip with the real fishingRodOverlay
  colour/alpha, animated sway; no fake box.
- **Armor HUD:** see section 3 (warning must be the real in-game warning, not only the preview).
- **XP Orbs:** remove the backdrop; orbs floating over transparent pane using the real colour/pulse/scale.
- **Health Indicator:** add one: player model + the real indicator (hearts/number) above it, respecting
  onlyDamaged + style.
- **Totem Tweaks:** draw the real small-totem pop (scale/offset X-Y-Z) and recolour; no backdrop.

---------------------------------------------------------------------------------------------------------------
## 3. Armor HUD (P1)  [hud/HudPanelsFeature + ArmorAlert]
### Findings (uku3lig/armor-hud source, branch 26.3)
- Options: anchor (TOP_CENTER/TOP/VERT_CENTER/BOTTOM/HOTBAR), side LEFT/RIGHT, offsets (always move AWAY from the
  anchor edge), style (HOTBAR / rounded / none), orientation HORIZONTAL/VERTICAL, widgetShown (ALWAYS /
  IF_ANY_PRESENT / NOT_EMPTY / DAMAGED_PIECES), offhand behaviour (IGNORE / ADHERE / LEAVE_SPACE), durability
  BAR / NUMERIC / PERCENTAGE, reversed.
- Geometry: slot 22 px, step 20 px, hotbar offset 98 px from centre, +29 px if the offhand slot is on that side,
  +23 px if the attack indicator is on that side.
- **Order:** index 0 is always left-most (horizontal) / top-most (vertical). So on the hotbar's RIGHT side index 0
  is nearest the hotbar; on the LEFT side the LAST index is nearest. `reversed` flips it.
  (Which piece is index 0 — the order of the slot-id array — still to confirm from InventoryMenuAccessor;
  vanilla armour slot order in the inventory menu is helmet(5), chest(6), legs(7), boots(8).)
- Durability text: horizontal = centred above the slot (below for top anchors); vertical = beside the slot on
  the "extras side" (= side when on hotbar, else the opposite side). Colour = the item's vanilla bar colour.
- **Warning:** shown when remaining <= 20 OR remaining% <= 10% (i.e. at max(20, 10%)). 8x8 icon right above the
  slot (1 px gap), above the number if both; vertical = beside the slot. "Bob" = random 0..-2 px jitter every
  frame (intensity 3; 0 = off). Optional break sound when a warned piece takes damage.
### Steps
1. Rewrite layout into one function: anchor + side + orientation + reversed + offhand/attack-indicator offsets,
   exactly as above; test all 4 combos (H/V x L/R) at GUI 2/3/4.
2. Durability modes BAR/NUMBER/PERCENT with vanilla bar colour; text placement per orientation/side.
3. Warning (the IN-GAME warning, not just the preview): draw a clear warning icon (pixel "!" sign, red/yellow) above/beside the slot + jitter + the item
   slot tinted red; threshold = value OR percent (two settings, defaults 20 / 10%); optional sound.
4. Preview = the real renderer fed fake damaged stacks (one at warning level) so every setting shows.

---------------------------------------------------------------------------------------------------------------
## 4. Potion HUD (P1)  [hud potion module]
### Findings (vanilla 1.21.11 `class_329` Gui, effects method)
- Vanilla HUD: top-right, 24x24 frame sprite `hud/effect_background` (ambient = `hud/effect_background_ambient`),
  18x18 icon at +3,+3; beneficial row at y=1, harmful row at y=27 (both +15 if the demo bar shows);
  columns step 25 px leftwards; NO timer on the HUD (timers only in the inventory list).
- Blink: when <= 200 ticks left, alpha pulses (vanilla formula, copy behaviour not code).
- Inventory text style: "Speed II" + "0:45" in grey under it; infinite = "∞".
### Findings: Status Effect Timer (magicus, LGPL-3.0, 4.5M downloads; Modrinth "statuseffecttimer")
- Draws ON the vanilla HUD icon, right after vanilla blits it (mixin on the Gui effects method, priority 500).
- Time text: vanilla font, no scale, centred at x+13, top at y+14 (lower half of the 24x24 frame), colour
  0x99FFFFFF (white, ~60%). Format: seconds as a plain number ("42"), >=60 s as minutes "5m", >=1 h as "2h",
  infinite = vanilla "effect.duration.infinite" (∞). No m:ss.
- Level: only when amplifier > 0, Roman numeral (vanilla enchantment.level.N), right edge at x+22, y+3
  (top-right corner); amplifier >= 10 shows "**". Same colour.
- Leaves vanilla blinking alone; ambient (beacon) effects get the same text; no config at all.
### Findings: Effect Timer Plus (TerminalMC, LGPL-3.0, 2.4M; "an update of Status Effect Timer ... customizability")
Read from source (Config.java, IndicatorUtil.java, HudMixin.java):
- Two labels on each vanilla icon: potency (level) + timer. Defaults: potency top-right (slot 2), timer
  bottom-left (slot 6). 8 slots: 0 TL, 1 T, 2 TR, 3 R, 4 BR, 5 B, 6 BL, 7 L.
  Offsets: 3 px sprite border; right-aligned x = 24 - 3 - (w - 1); bottom y = 24 - 3 - (lineHeight - 2).
- Both labels drawn at **0.7 scale** (scaled toward their anchor corner), colour **0xBBFFFFFF**, **shadow on**,
  optional background fill behind the text (off; 0xBBFFFFFF when on).
- Time format: <60 s "42"; 1-10 min "m:ss" ("4:05"); >=10 min "12m"; >=1 h "2h"; infinite or >=100 h "∞".
- Level: Roman numeral via vanilla "enchantment.level.N" (only when level >= II).
- Low-time warning: when <= 20 s left the timer turns **red 0xFFFF0000**; flash on = red only in the second half
  of each second (duration % 20 >= 10), so it blinks once per second.
- Ambient (beacon) effects: timer hidden by default (timerEnabledAmbient = false).
- Icon scale option (whole effect row, default 1.0, scaled from the top-right corner); potency/timer can be turned
  off separately; text scales 0.7 each, adjustable.

### Findings: Status Effect Bars (A5b84, LGPL-3.0, 4.3M downloads) — the "timer bar" companion
- A 1 px duration bar ON the HUD icon: 3 px in from each side (18 px long), 2 px above the bottom edge
  (y=21 of 24). Fill = effect colour (opaque), rest = 0x80000000; drains left-to-right. Same in the inventory
  (4 px padding, 3 px up).
- Fill = remaining / MAX duration; the max is remembered per effect instance when it is created/refreshed
  (refresh with a shorter time keeps the bigger max). Hidden for infinite effects, for beacon effects younger
  than 90 ticks, and above an optional max-duration threshold.
- Options: colour mode (effect colour / category colour / custom per beneficial-harmful-neutral), background
  colour, direction (L→R, R→L, B→T, T→B), side (end/start), thickness, padding, offsets, inventory on/off.
### Steps
0. Track each effect's max duration ourselves (mixin on the effect instance: remember duration on create /
   copy / update; keep the larger max on same-amplifier refresh) — needed for any correct bar.
1a. Default style = **Effect Timer Plus** defaults exactly (0.7-scale labels, level top-right, timer bottom-left,
   0xBBFFFFFF + shadow, m:ss / 12m / 2h / ∞, red flashing under 20 s, beacon timers hidden), with its options:
   8 positions per label, label scales, colours, shadow, text background, warn time/colour/flash, icon scale.
1. Alternative style "Classic" = Status-Effect-Timer look exactly: vanilla frame + icon + blink, time (s / m / h / ∞) centred
   in the frame's lower half, Roman level top-right, 0x99FFFFFF, no extra panel background.
   Our extra option: "m:ss" format (Status Effect Timer only does 42 / 5m / 2h).
1b. Optional duration bar = Status-Effect-Bars look (1 px, effect colour, 0x80000000 track, 3/2 px insets),
   also in the inventory list; colour modes + direction options.
2. Respect potionBlinkWhenEnding with the vanilla pulse; level numerals; hide ambient option.
3. Preview: real renderer with fake effects (Speed II 0:45, Strength 3:00, Poison 0:08 blinking).

---------------------------------------------------------------------------------------------------------------
## 5. Media Player (P2)
### Research to do (not done yet)
- Look at real media HUD styles: Lunar "Spotify" mod, Feather music, Badlion, plus desktop widgets (album art
  left / text right; compact pill; vertical card; minimal text line). Collect screenshots first.
### Steps
1. Define each style as a layout (art size, text rows, progress bar, controls) and make all of them complete.
2. Preview renders the actual style renderer with the current track (or a sample track), on a proper
   background where that style has one.

---------------------------------------------------------------------------------------------------------------
## 6. Shield Tweaks (P1)
- Preview must show the real options: status recolour (usable / using / broken colours, interpolation),
  low-shield / cooldown indicator, grayscale texture, Y offset, self-only. No backdrop.
- Steps: render the shield item in first person in the preview with our real tint path, cycle states
  usable → blocking → broken (cooldown bar) on a timer; each colour picker updates it live.
- "Saturation should support a gradient": add a gradient option (TurtColorPicker gradient mode, like hitbox
  gradients) where the module has a colour; confirm with the user which "saturation" control is meant.

---------------------------------------------------------------------------------------------------------------
## 7. Crosshair / XP-orb recolour (P1, investigate first)
- Current XP orb tint path: `XpOrbRendererMixin` swaps the vertex colour using a blue-channel MARKER trick.
- Likely cause (unverified): Sodium/other renderers replace the vertex-consumer path, so the marker never hits →
  no recolour in the FPS modpack. Test in dev with and without Sodium.
- Steps: reproduce, then move the tint to the render state (colour field on the orb state) or the
  RenderType colour, which Sodium honours; list every crosshair element and check each recolour works.

---------------------------------------------------------------------------------------------------------------
## 8. Better Mount HUD (P2)
### Findings (Lortseam/better-mount-hud HudMixin, GPL-3.0; Shamanalle/mount-hud README, MIT)
- Food bar stays visible while riding; mount hearts move one row (10 px) ABOVE the food bar; air bubbles move up
  above the mount hearts.
- XP bar + level stay; the jump bar replaces them only while charging a jump (jump key held or jump scale > 0),
  or always when the game mode has no XP.
- Shamanalle adds: hearts position (above hunger / left above armour), jump bar AUTO / ALWAYS_JUMP /
  ALWAYS_XP, mount stats (speed in blocks/s, jump height in blocks) as rating bars in the horse inventory and
  optionally on the HUD.
### Steps
1. Mixins on Gui (1.21.11 names from `_mcref`): keep food while riding, move vehicle hearts up 10 px, shift air,
   jump-bar-only-while-charging (+ AUTO/ALWAYS options).
2. Mount stats: compute speed (attribute movement_speed x 42.16 blocks/s) and jump height (from jump_strength,
   standard formula) and show them in the horse screen + optional HUD line.
3. Preview: vanilla-style bars showing food + mount hearts above + jump/XP switching.

---------------------------------------------------------------------------------------------------------------
## Order of work
1. Armor HUD (3) + its preview  →  2. Potion HUD (4)  →  3. Preview fixes (2)  →  4. Shield Tweaks (6)
5. XP orb / crosshair recolour (7)  →  6. Emoji Type (1)  →  7. Better Mount HUD (8)  →  8. Media Player (5)
Then the perf plan (`ai-handoff/perf-plan.md`).

Sources: modrinth.com/mod/emoji-type, github.com/Norbiros/emojitype, modrinth.com/mod/ukus-armor-hud,
github.com/uku3lig/armor-hud, modrinth.com/mod/better-mount-hud, github.com/Lortseam/better-mount-hud,
github.com/Shamanalle/mount-hud, vanilla 1.21.11 sources (loom cache).

## Armor HUD — SIDE CONFIG research (6 Dec, session 5 end) — START HERE NEXT SESSION
User: "me talkin abot side config" — the Side option (LEFT/RIGHT/TOP/BOTTOM) must change the real arrangement in
BOTH orientations, not just move the box. Test all 8 combos (L/R/T/B x Horizontal/Vertical). Also "not only uku mod".
Sources read (code): uku3lig/armor-hud, SaolGhra/Armor-Hud (1.4M), Mcjunky33/ArmorHudMod (split mode),
txnimc/ImmersiveArmorHUD. Customizable Armor HUD = ARR, description only (8 anchor points).
- Vanilla slot order (class_1723.field_7832): HEAD, CHEST, LEGS, FEET. Every mod draws helmet first
  (leftmost / topmost); NONE mirror order by side. uku has a separate "reversed" option.
- uku: SIZE 22, STEP 20; vertical = same tray rotated 90deg. "Extras side" (durability text + warning) =
  config side when anchored to hotbar, else the opposite side. Horizontal: text centred above the slot (below if
  anchored top), warning 8x8 above the text. Vertical: text beside the slot (left/right by side), warning beyond
  the text. Text colour = item bar colour. Warning bob = random jitter, intensity 3.
- uku warn.png 8x8: round red badge (0x9d0d0d rim, 0xd22323/0xb90f0f fill, 0xe4b9b9 highlight "!") — draw our own.
- SaolGhra: 11x11 "!" bobbing sin(t/200)*2 at slot top-left, <20%; durability = 13px hue bar in slot bottom or
  number top-right 0x88FFFFFF. Gaps kept for empty slots.
- Mcjunky: split mode = helmet+chest group left of hotbar, legs+boots right; text colour steps
  >70 green, >40 yellow, >20 orange, >5 red, else dark red. No warning.
- Immersive: row above vanilla armour bar, packed, bar only under 50% (orange/red). rightAligned flag.
### Decided design for TurtMod (implement next)
- Order always helmet→boots (top→bottom / left→right), plus "Reverse order" toggle.
- Side = where each slot's extras go: Horizontal+TOP text above slots, +BOTTOM below, +LEFT/+RIGHT text beside
  each slot (slot stride widened by text width). Vertical+LEFT/RIGHT text beside, +TOP/BOTTOM text above/below
  each slot (stride grows by line height). Warning sits beyond the text on the same side; size/offset per combo.
- HUD box size + editor bounds must include extras for each combo (current getArmorHudDrawOffsetX/Y only handle
  vertical+LEFT and horizontal+TOP — that's the bug). Code: hud/HudPanelsFeature.java renderArmorHotbarTray /
  renderArmorHotbarTrayVertical / renderArmorThemed / getArmorHudSize / drawLowDurabilityWarning; ArmorAlert.java.
- Warning: replace ring+"!" with pixel red badge (uku-like, own art), jitter, optional sound (ArmorAlert has
  shake+beep already), text turns warn colour; threshold = 20 remaining OR configurable %.
- Then screenshot all 8 combos via dev hook (module:Armor HUD + HUD editor), one contact sheet.

## Gradients everywhere (user answer, 6 Dec)
- "Saturation" = the Saturation module colour (hud.saturationColor 0xFFFFD633, used in hud/SaturationFeature.java:92,
  option in TurtModConfigScreenFactory.java:1084) -> must support a gradient (TurtModConfig.GradientDef, same system
  as CustomThemeRenderer / TurtColorPicker gradient mode).
- User rule: ANY colour option that can reasonably take a gradient should get one (audit every color(...) option in
  TurtModConfigScreenFactory + module pages; HUD bars/text/outlines yes; single-pixel/solid fills where a gradient
  makes no sense = skip and say why).

## User additions (6 Dec, end of session 5)
- Cape picker didn't show all owned capes: strip was one row + `break`. FIXED + installed: wrapping grid that shrinks
  tiles to fit (SkinsScreen capesOpen block + capeTile art scales). Not verified with a real multi-cape account
  (dev has no MS token) — ask user to check.
- Do the PERF PLAN (ai-handoff/perf-plan.md) too, as part of this pass. User: "finish everything without stopping"
  -> chain all items, no pausing between phases.

## ===== MASTER TO-DO LIST (6 Dec, end of session 5) — next session: do ALL of it, in order, no stopping =====
User's corrected meaning (re-read of the original message):
- CROSSHAIR item = some crosshair parts had NO colour option (shield break, shield, target, elytra, rocket,
  cooldown ring, low-health red). NOT about XP orbs.
- XP ORBS item = just "XP Orbs preview: no background". HEALTH INDICATOR = preview, no background.
- "no background" applies to the previews: Held Item, Name Tag, Back Fishing, XP Orbs, Health Indicator,
  Totem Tweaks, Shield Tweaks (the Pumpkin preview's background is the example of the useless one).
- Held Item preview "doesn't fit / not related" -> make it show the actual held-item feature accurately.
- Totem Tweaks + Shield Tweaks previews: not functional -> make them really work (recolour, low-shield, options).

[x] 0a Cape picker shows every cape (wrapping grid) — built + INSTALLED. User to verify with real account.
[x] 0b Crosshair: own colour + gradient for every indicator — BUILT + smoke-tested + INSTALLED 6 Dec s6. Was: CODE WRITTEN (PixelCrosshair.layerColor/
       setLayerColor/layerGradKey, 7 new visual.crosshair*Color fields, 5 GradientKeys, 7 options in
       TurtModConfigScreenFactory, CrosshairEditorScreen uses per-layer colour). Build was started but NOT
       confirmed -> rebuild, fix errors, smoke test crosshair editor, install.
[x] 1  Armor HUD (INSTALLED s6; 23:59 = text room per real number, user idea): Side x Orientation, all 8 combos (see "SIDE CONFIG research" section) + uku-style warning.
       s6: DONE in code (ArmorLayout in HudPanelsFeature, Reverse Order option, own 8x8 badge). User feedback
       fixed: less space between slots, badge overlays slot corner when text is between slots (not between),
       shake -> smooth sine bob (sub-pixel). Dev hooks: armor:V|H:SIDE[:STYLE], potion:STYLE[:H].
[x] 2  Potion HUD (INSTALLED s6, 23:38; user to play-test): VANILLA = Effect Timer Plus labels, new VANILLA_CLASSIC = Status Effect Timer,
       Status-Effect-Bars bar (colour mode/direction), frame drawn by us (user's pack "coldified 200k" blanks
       hud/effect_background -> that's why no background), max tracked + pruned (no mixin needed). Verify shots.
       ORIGINAL: Effect Timer Plus default style + Status Effect Timer "Classic" + Status Effect Bars bar;
       max-duration tracking mixin.
       USER (6 Dec s6): the VANILLA style must draw the real vanilla effect background (it currently doesn't).
[x] 3  (INSTALLED s6 23:59: no backgrounds; Held Item = first-person hands w/ scale/XYZ/swing; Totem = real pop
       w/ offset/spin/hide/particle colours; health label room; fishing line visible) Previews: Held Item, Name Tag, Back Fishing, XP Orbs,
       Health Indicator (add one), Totem Tweaks, Shield Tweaks.
[x] 4  Shield Tweaks preview (INSTALLED s6): Ready/Blocking/Broken in your colours, size, broken cooldown bar.
[x] 5  (s6, installing 7 Dec) gradients added: Saturation, Tab bg/row/header/footer (vertical), Tab ping text,
       crosshair crit/low-health/cooldown ring, vanilla effect-timer text (drawGradientString helper).
       Skipped on purpose: world colours (per-block biome tints), shield/glint/hit colour (texture/shader tints),
       ping-threshold colours (each colour = a meaning), 2-colour particle/orb options (already blend), tiny
       potion labels/warn colour. Gradients: Saturation module colour, then audit EVERY colour option and add gradient where it can work.
[x] 6  Emoji Type (INSTALLED s6 7 Dec): chat/EmojiType.java + EmojiTypeMixins (EditBox onValueChange convert,
       chat popup ":par"), BMP-only table ~110 codes + kaomoji, custom config/turtmod/emoji.txt. Tested in chat.
       Not done: books/signs (multi-line fields) + module preview.
[x] 7  Better Mount HUD (deep: Lortseam + Shamanalle features). DONE+installed 7 Dec 00:32: food stays, mount hearts
       one row up, air above them, Jump Bar AUTO/ALWAYS_JUMP/ALWAYS_XP (Mounts module). Mount stats = existing Mount Info.
[~] 8  Media Player styles (research first) + accurate preview with proper background. 4 styles DONE+installed
       (CARD / COMPACT pill / COVER vertical / MINIMAL line; Style option). LEFT: module-page preview should draw the chosen style.
[ ] 9  Perf plan (ai-handoff/perf-plan.md) — step 1 needs the user to play with JFR recording; ping them.
[x] 10 Leftover in-world checks: Skin Fan, armour hide, Only me, GUI scale 4 / Reduced Motion sweep. DONE 7 Dec:
       fan + armour hide + GUI4/RM fine. Only me was BROKEN (mixin target method_52810 gone -> method_52814, and
       ClientAsset 1-arg ctor rewrote the id to textures/..png) -> fixed + installed.
       FOUND (not fixed yet): mixins failing to apply at startup: ArrowHitPacketMixin, ChatHeadsMixin,
       EquipmentLayerRendererMixin (swapArmor64), TweaksBatchMixins$DroppedItems (bob).
[x] extra: clicking a category while a module page is open now closes the page (user bug, s6 23:59).
Rules: one build + one smoke test per phase, kill dev client after, never copy jar while javaw runs (backup to
turtmod-backups first), short messages, don't change in-game HUD looks unless the item asks for it.
[x] 11 (tested+installed 7 Dec ~02:05; all mixins apply now) Test + install the session-7b batch (Horse Stats, 7 hook fixes, book/sign emoji, media preview) - see memory.
[x] 12 Highlighter (built: 14 PvP items, colours+gradients, opacity, hotbar/offhand, border style)
[x] 13 (done: config/turtmod/highlight.txt item_id=#RRGGBB, button on module page) Highlighter: own custom item list with colours (CPvP Utils / Items Highlighter idea). Was: Highlighter (https://modrinth.com/mod/highlighter): research what it does exactly (user wants it like that),
       then build our own version (own code, check its license). Same batch as 11 if small.
[x] 14 (fixed: wrap class_4722.method_48480 trim atlas layer) Armour damage tint on TRIMS: 1.21.11 renders trims via class_12249.method_75989() (atlas, no id) - needs a new approach (option "Trim" currently does nothing).
[x] 15 Old Glint toggle (Enchant Glint module): armour uses the item glint pattern again (wiki: 23w04a/05a darkened
       ARMOUR glint, item glint still = 1.15-pre1 texture) + effect potions shine again. Installed 7 Dec ~02:25.
[~] 9  Perf (code-only, user can't record JFR): per-frame String.format -> utils/Fmt in Coordinates, Clean F3,
       nametag health, potion/armour HUD, Reach, Mount stats. Rest of perf-plan step 2 needs measuring first.
