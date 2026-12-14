# Reference audit: the "polished launcher client" look, measured (13 Dec 2026)

Sources: all 42 reference shots (`refs/`, contact sheets `audit/sheet01-11.png`) + the reference client's public design
system read for numbers only (`D:\turtmod-refsrc`: OneConfig, design-tokens/design-ui 0.1.0 sources). Their code is
LGPL + "Additional Terms" that force a "Powered by ..." line on every screen that adapts it, so: **we take numbers and
structure only, write every line ourselves, copy no code, icons, fonts or images, never show their name.**

## 1. Why ours didn't look like theirs (root causes, in order of impact)
1. **Density.** They draw UI at their own scale: at 1080p one font pixel = 2 screen px (we follow MC GUI scale, usually
   3 -> everything 1.5x chunkier, fewer things fit, looks "Minecraft-y", not "app-y").
2. **Structure.** Sidebar nav with groups + solid accent selection bar; header with back/forward + big title + filter;
   tile grid where the tile footer IS the on/off switch. Ours: search bar header, MC-item sidebar, horizontal cards.
3. **Surfaces.** Layered near-black tints (page darkest, chrome/surface/control lighter), borders = text colour at low
   alpha (10 % structure, 42 % controls), hover = 8 % text wash. Ours: fixed greys, opaque, heavier borders.
4. **Restraint.** One accent, used for: selected nav item (solid bar), "on" tile footers, primary button, switches.
   Category colours, item-tinted wells, gradients = none.
5. **Icons.** One thin 1-px outline set everywhere (nav, header, tile body). We mix MC items + pixel glyphs.
6. **Copy.** Every setting row: title + one plain sentence (+ breadcrumb path in search). Sentence case everywhere.

## 2. Their tokens (dp) -> ours (u = one menu-font pixel; at 1080p 1 u = 2 screen px; 1 u ~ 1.5 dp)
| thing | theirs (dp) | ours (u) |
|---|---|---|
| spacing scale | 2 4 6 8 10 12 16 20 24 32 | 1 2 4 6 8 10 12 16 20 |
| row gap / pad / section / page gutter | 12 / 16 / 24 / 25 | 8 / 10 / 16 / 16 |
| sidebar width / entry width | 264 / 225 | 176 / 150 |
| nav item height / h-padding / icon gap | 33 / 12 / 16 | 22 / 8 / 10 |
| sidebar group gap | 28 | 18 |
| header height / icon button | 36 / 32 | 24 / 22 |
| filter field width | 256 | 170 |
| mod grid gap / min cell width | 19 / 180 | 12 / 120 |
| mod card height / footer / icon | 140 / 36 / 48 | 92 / 24 / 32 (= MC item at 2x, exact) |
| switch track | 42 x 21, thumb inset 3 | 28 x 14, inset 2 |
| checkbox | 24 | 16 |
| control heights SM/MD/LG | 28 / 32 / 38 | 18 / 22 / 26 |
| toast max width / margin | 360 / 16 | 240 / 10 |
| tooltip max width / pad | 240 / 12x8 | 160 / 8x5 |
| empty state icon / text max | 32 / 420 | 22 / 280 |
| focus ring / selected border | 2 / 2 | 1 / 1 (pixel) |
| hit target | 32 | >= 22 |
Motion: FAST 120, STANDARD 150, MODERATE 240, SLOW 300, PAGE 450 ms; exit = 0.75 x enter; ease-out
cubic-bezier(0.33, 1, 0.68, 1); popups enter from scale 0.96 + fade, menus offset 6, toasts 14.
Disabled = 50 % opacity. Hover wash 8 %, pressed 14 % (text colour over the surface).

### Their dark "Pixel" theme (opaque, square, no shadows, pixel font)
well #1F262C, page #11171C, chrome(sidebar) #141B21, surface #171F24, control #1A2229, overlay #1A2229,
text #D5DBFF, secondary #959CBA, disabled = text 50 %, border subtle = text 10 %, border control = text 42 %,
accent #405DFF (on-accent white), danger #D93637, success #00864F, warning #FFA908, scrim #05080B @ 62 %.
Glass variant: page #16181D @ 55 %, sidebar #121419 @ 60 %, card #20232A @ 40 %, border white 8 %, text white,
secondary white 70 %, + blurred world behind.

## 3. Turtle Flat v2 (ours: same discipline, turtle identity)
Same structure and ratios, our own hues (green-teal tinted neutrals, turtle-green accent with DARK ink, not white:
#36C46A + white text fails contrast). Values live in `ui/kit/Tokens.java`.
Dark: well #1D2622, page #0F1513, chrome #131A17, surface #161E1B, control #19221E, text #D6EFE3,
secondary #92A89D, border subtle = text 10 %, border control = text 42 %, accent = player colour (default #36C46A),
accent ink #06130B. Light + Glass fill the same roles.
Signature (our "one bold thing"): the turtle-shell scute (logo tile, selected-nav marker, loading, empty states).

## 4. Screen specs (what each must have)
- **Shell panel**: centred panel, 1 px border subtle, page gutter 16, blurred world/panorama behind (Glass) or scrim.
- **Sidebar** (176 wide): wordmark/logo top; Search row with `Ctrl K` key chip; groups "Mods & options" (Modules,
  Profiles, Keybinds, Screenshots) and "TurtMod" (General, Appearance, Menus, Performance...) with collapsible headers
  (muted small label + chevron); items 22 tall, outline icon + label, selected = solid accent bar + ink text;
  "+n more"; bottom: Edit HUD row, then account card (head 22, name, "Fabric 1.21.11" muted, bell/info icons).
- **Header** (24 tall): back / forward arrows (icon buttons), page title (2x font), right: filter field (170, funnel
  icon, placeholder "Filter mods"), sort dropdown ("Recommended order"), close X.
- **Tabs row** under header: underline tabs with counts ("All 66  Favourites 3  Visual 23 ..."), 1 px hairline below.
- **Mods grid**: tiles 92 tall, min 120 wide, gap 12; body = centred icon 32 (our MC item at 2x); footer 24 = the
  switch: on = accent fill + ink name, off = text 8 % wash + secondary name; hover = 8 % wash on the body + star
  (favourite) top-left; click body = open settings; right-click = context menu (Open, Favourite, Hide, Reset).
- **Module page**: header title = module name (+ small muted "by TurtMod" not needed), tabs (Settings / Style /
  Layout when they exist), setting rows: title (text), one sentence (secondary), control right-aligned in an outlined
  control box; reset arrow appears when changed; live preview pane on wide screens.
- **Setting row**: min 30 tall, pad 10 x 6, divider = border subtle between rows; search results add a breadcrumb
  line ("General / GUI") in secondary.
- **Empty state**: outline icon 22, bold line, one muted hint; centred.
- **Toast**: max 240, icon 10, text, 1 px border, slides 14 u + fade in 240 ms.
- **Tour popover**: "Tour . 3 of 4" small label, bold title, 2-3 lines, Skip tour (ghost) / Next (primary); step squares.
- **Wizard**: centred panel over blurred world; small "Continuing with" + 2x title; content; footer Back / Skip setup /
  step squares / Next (primary, arrow icon). Pages: Look & Feel (Dark/Light, style cards), Screens (TurtMod/Vanilla
  per row + Use all/Use none), module pages with live preview + FPS tag + 1-3 controls, Menu key (two picture cards).
- **Home**: the world/panorama IS the screen; thin top nav (logo, Play, Wardrobe, Servers, Mods, Settings, account);
  bottom-left media card; bottom-right play card (Singleplayer/Multiplayer segmented, last server/world, big Play,
  Recent row); footer version line. No white dashboard cards.
- **HUD editor**: compact top bar (logo, Add HUD (primary), Search, Preferences); library popup (left list with
  counts, right live tiles); right-click menu with shortcuts (Settings, Hide, Lock, Copy/Cut/Paste/Duplicate,
  Undo/Redo, Reset position, Reset settings, Delete in danger); selected HUD toolbar (Settings / Hide / Remove);
  size label + distance guides while dragging; settings panel with Settings / Style / Layout tabs.
- **Vanilla Options** (Part E): sidebar groups (Game: Video, Sound, Controls, Skin, Accessibility, Language, Chat,
  Online, Resource packs; TurtMod: ...), mod tabs across the top, options as 2-column boxed groups, reset arrow per
  option, Apply button for video changes.

## 5. Decisions for TurtMod
- **D1 Own UI scale.** TurtMod menus draw at their own integer pixel scale `ui = clamp(round(fbHeight / 540), 1, 4)`
  (720p = 1, 1080p = 2, 1440p = 3), independent of the GUI scale, with a Menu size option (Smaller / Normal / Larger
  = -1 / 0 / +1). Implemented once in a base screen (`ui/kit/TurtScreen`): pose scale `ui / guiScale`, our width/height
  in u, mouse converted. Everything stays on whole screen pixels (crisp).
- **D2 Turtle Flat v2 tokens** (section 3) replace v1 values; roles renamed to page/chrome/surface/control/well.
- **D3 One outline icon set** drawn by us on a 9 u grid, 1 u stroke (ShellIcons redrawn); MC items only inside tiles.
- **D4 Tile = switch** (section 4) replaces horizontal cards.
- **D5 Build order**: TurtScreen + tokens v2 -> sidebar -> header + tabs -> tile grid -> module page rows ->
  then the other screens. Compile per step; one dev run + screenshots before the install.
