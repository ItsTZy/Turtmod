# TurtMod UI plan: "Turtle Pixel" (OneClient layout + Jacaranda craft)

Written 6 Dec 2026. Covers every TurtMod screen (30 screens + 3 vanilla screens TurtMod adds to).
Sources: ai-handoff/punchy-ui.md (Jacaranda), oneclient/01-06, oneclient-deep-dive.md. Ideas only, no copied code or art.

---

## 1. The idea in one line

**OneClient's layout and comfort, with Jacaranda's hand-crafted pixel details, in TurtMod's own colours.**

| Taken from OneClient | Taken from Jacaranda | TurtMod's own |
|---|---|---|
| Dark theme, sidebar rail, 3-column Home, cards with pictures | Every page and setting explains itself in one plain sentence | Turtle green accent (#7CC35A, still user-pickable) |
| Search everywhere (Ctrl+K), "jump to option" | Segmented controls instead of cycling buttons | Shell/scute shapes: the corner style and the logo tile |
| Changed-from-default dot, right-click reset | I/O power-switch toggles | Moss/sand second theme (light "Paper" mode) |
| Smooth fades (respecting Reduced motion) | Pressable bottom bevel on buttons and chips | Real Minecraft items/blocks as icons, never hand-drawn art |
| Undo, snapping, measurements in the HUD editor | Preset chips with a colour stripe | Turtle-shell "scute" loading spinner |
| | Live preview column on editing pages | |
| | Footer with "Not saved yet" + Cancel / Save in editors | |

### How the two styles are mixed (the rules)

1. **Shapes: "pixel-rounded" corners.** Not OneClient's smooth 8 px round, not Jacaranda's square. Corners are cut as
   a 2-step staircase (1 px + 1 px at GUI scale), drawn on exact device pixels (Paint already works this way). Crisp
   like pixel art, soft like a card. One helper: `Paint.pixelBox(x, y, w, h, fill, border)`.
2. **Depth: bevel, not blur.** Cards and buttons get a 2 px darker strip on the bottom edge (Jacaranda's "pressable
   key"). Pressed = content moves down 1 px and the bevel shrinks to 1 px. Blur stays only on the big background
   behind menus (already cheap, only runs while needed). That is also faster than blur on every card.
3. **Colour: dark by default, light theme optional.**
   - Dark "Night Pond" (default): background #0F1216, card #171B21, raised #1F242C, line #2A313B, text #E9EDF1,
     muted #8D97A6, accent = your colour (turtle green).
   - Light "Paper Sand" (new theme, the Jacaranda feel): background #F3EFE6, card #FFFDF8, raised #ECE6D8, line
     #D9D1BF, text #2A2418, muted #7A715F, accent stays your colour, darkened for contrast. Reuse the theme fade (350 ms).
4. **Fonts: two roles.** Headings in a chunky pixel display face (bundle an OFL-licensed pixel font, or make our own
   with a free pixel-font tool, never Jacaranda's), uppercase, letter-spaced. Body stays the current font so text
   widths stay predictable.
5. **Words: every screen talks.** Page title + one-line description; each setting = name + dim subtitle
   ("Hit Color / Tints players red when you hit them"). Disabled things say why ("Needs Fullbright on").
6. **Motion: small and quick.** 120 ms hover, 180 ms press, 350 ms theme fade. All off with Reduced motion.
7. **Icons: real game things.** Item/block sprites (sword, totem, compass, clock) in a dark icon well. The colour
   stripe under the well carries meaning (preset colour, module category colour).

---

## 2. New shared building blocks (build these first, once)

Everything else is assembling these. One file each in `ui/kit/`.

| Widget | What it looks like | Used on |
|---|---|---|
| `PixelBox` | Pixel-rounded card, optional 1 px border, bottom bevel | everywhere |
| `TurtButton` (primary / secondary / ghost / danger) | Bevel button; primary = accent fill + dark ink text | everywhere |
| `IOToggle` | 30x14 two-cell switch, "I" in accent cell when on, "O" when off, bevel | every on/off |
| `Segmented` | 2-4 cells, selected cell = accent-weak fill + accent text | replaces cycle buttons |
| `PresetChip` + `ChipGrid` | Icon well + name + 2 px colour stripe; "+ New" chip | crosshair, hit colour, hitbox, themes, kits, skins |
| `SettingRow` | `[toggle] Name / subtitle   [swatch] [slider] [More ▾]` + changed dot + right-click reset | every module page |
| `ThinSlider` | 4 px track, square thumb with outline, value bubble while dragging | all sliders |
| `Swatch` | Flat rectangle; gradients drawn as gradients | all colours |
| `PreviewPane` | Dark vignette box + context switch (`Hand / Ground / Slot`) + `‹ item ›` cycler | editing pages |
| `SaveFooter` | `More options ▾` · "Not saved yet" / "Saved ✓" · Cancel · **Save** | editors |
| `PageHeader` | Pixel title + one-line description + optional tabs | every page |
| `KeyHints` | Slim status line: `Esc Close · Ctrl+Z Undo · Shift Snap` | HUD editor, screenshot editor, crosshair editor |
| `Toast` (reused, never stacked) | Small pixel card bottom-right, ✓ / ! icon | all actions |

Also: one `Tokens` class (colours, spacing 4/8/12/16, radius steps, bevel sizes, motion times) that both themes fill,
so nothing hard-codes `0xFF1A1E25` any more.

---

## 3. Screen by screen

Legend: **Keep** = layout stays, restyle with the kit. **Rework** = layout changes. Effort: S (hours), M (a session), L (2+ sessions).

### A. Main menus (OneClient-style shell)

1. **Home** (`HomeScreen`), Rework, M
   - 3 columns: Continue (big picture card: last server/world, full-bleed picture, Play) · Recent + Pinned · You (skin, profile, What's new).
   - Each card has a pixel header strip with its name ("CONTINUE", "RECENT"), Jacaranda-style uppercase.
   - Server/world pictures full-bleed (same `fullBackdrop` as the server list).
   - Top right: Singleplayer / Classic menu as segmented-looking ghost buttons; greeting stays.
2. **Play / servers** (`TurtServersScreen`), Keep + polish, M
   - Tiles: full picture background (done), name in pixel heading font, ping as bars + number, star = I/O-style pin.
   - Left filter list = Jacaranda "list rows": icon + title + dim subtitle ("3 servers"), selected row = card with border.
   - Detail panel: picture header, then stat cards (ping graph, players, version, last played).
   - Size switch S/M/L becomes a `Segmented`.
3. **Worlds** (`WorldsScreen`), Keep + polish, S: same tile + detail pattern as servers.
4. **Wardrobe / Skins** (`SkinsScreen`), Rework, M
   - Jacaranda 3-column layout: left = preset list (icon, name, "In use"/"Saved"), centre = editor (source: IGN / file /
     drag-drop; cape chip grid with colour stripes), right = big live player preview with `Front / Back / Walk` segmented.
   - Footer: "Not applied yet" · Cancel · **Apply to account**. Cape loading shows a progress line or the error (fixed today).
5. **Gallery** (`GalleryScreen`, `ScreenshotViewScreen`), Keep, S: thumbnails in PixelBoxes, filter segmented (All / Starred / This week).
6. **Screenshot editor** (`ScreenshotEditorScreen`), Keep + footer, S: tool rail with icon wells, `SaveFooter`, `KeyHints`.
7. **Mods** (`ModsScreen`) and **Modrinth packs** (`ModrinthPacksScreen`), Keep, M
   - Mod rows = SettingRow look (icon, name, one-line summary, I/O toggle where possible).
   - Add OneLauncher's "known-bad mod" warning chip later (research 06).
8. **Packs** (`TurtPackScreen`), Rework, M: Jacaranda/vanilla two-list layout (Available → In use, drag to order), file drop onto the window.
9. **What's new** (`WhatsNewScreen`), Keep, S: collapsible version cards, "(current)" tag, marks newest as seen (OneLauncher idea).
10. **Classic title screen** (vanilla + TurtMod buttons), Fix done today. Optional: restyle TurtMod's 3 extra buttons with the bevel look.

### B. The TurtMod menu (Right Shift) — biggest change

11. **TurtMod menu** (`TurtMenuScreen`), Rework, L
    - Keep: sidebar (Modules: All / Visual / HUD / Combat / Utility / Favourites / Hidden; General pages), search bar, On switch.
    - New **module grid**: `PresetChip`-style cards with a preview picture on top (Phase B in TODO), name in pixel font,
      one-line description, I/O toggle in the footer, category colour stripe under the icon well.
    - New **module page**: Jacaranda 3 columns. Left = the module's sections ("LOOK", "WHEN", "ADVANCED"), centre =
      SettingRows (advanced ones under "More ▾"), right = live `PreviewPane` where it makes sense (crosshair, hit colour,
      block outline, hitbox, held item, particles, fog, zoom).
    - Every setting: subtitle, changed dot, right-click "Reset to default (shows the value)".
    - Footer: "34 of 59 on" · Ctrl+K hint · What's new · Edit HUD (primary) · Reset all (hidden under "More options").
    - Optional **Overview** page (Jacaranda): every feature area as one card with its own switch.
12. **Quick search / Ctrl+K** (`QuickSearchScreen`), Keep + polish, S: result rows = SettingRows (live controls),
    "Jump to option" pulse outline (OneConfig idea), typed hints ("@conflicts", "@changed").
13. **Profiles** (`ProfilesScreen`), Rework, M: preset chips per profile with colour stripe, hotkey per profile, share code Copy/Paste, two-list order.
14. **Keybinds** (`KeybindsScreen`), Keep, S: filters as `Segmented` (All / Bound / Conflicts / Unbound / Keyboard), key caps with bevel, Minecraft keys included (done today).
15. **Keyboard map** (`KeyboardMapScreen`), Rework, M: keys drawn as bevel key caps (free / TurtMod / Minecraft / clash colours), click key then action, legend at the bottom.
16. **Key listen popup** (`KeybindListenScreen`), Keep, S: big key cap preview + "Press a key · Esc cancel · Backspace unbind".
17. **Command keys** (`CommandKeysScreen`), Keep, S: rows = SettingRow with a text field.
18. **Clean F3 order** (`CleanF3OrderScreen`), Keep, S: two-list (Shown / Hidden), drag to order.
19. **Nick name** (`NickNameScreen`), **Registry picker** (`RegistryPickerScreen`), Keep, S: kit restyle, item icons in wells.

### C. Editors

20. **HUD editor** (`HudEditorScreen`), Rework, L
    - Top "island" bar (OneConfig): Undo / Redo / Grid / Snap / Search / Done.
    - Snapping with measurement badges and equal-gap snap, dashed outlines of vanilla HUD parts, snapshot undo (100 steps).
    - Selected HUD: right-side inspector = SettingRows for that HUD (no separate screen).
    - `KeyHints` status line. Multi-select with "Mixed" values.
21. **Crosshair editor** (`CrosshairEditorScreen`), Rework, M: pixel grid centre, preset ChipGrid left, preview right
    over a real world screenshot, `SaveFooter`.
22. **Hitbox colours** (`HitboxColorsScreen`), Keep, S: SettingRows + gradient Swatches + PreviewPane (a player hitbox).
23. **Kit manager / preview** (`KitManagerScreen`, `KitPreviewScreen`), Keep, M: kits as PresetChips (stripe = kit colour), share via Copy, file drop.

### D. In-game screens TurtMod touches

24. **Pause menu** (`GameMenuScreenMixin`), Keep, S: TurtMod buttons get the bevel style; keep vanilla layout.
25. **Connecting / loading terrain / disconnected** (`JoinScreenArt`, Reconnect, Copy reason), Keep, S: place picture
    full-bleed with dark scrim, status in pixel font, buttons as TurtButtons, no overlaps (check with Mod Menu + other mods).
26. **Chat search** (`ChatSearchSendMixin`), Keep, S.
27. **Toasts** (module toggles etc.), Rework, S: one Toast style, reused, never stacked.

---

## 4. Order of work (phases)

| Phase | What | Why first | Size |
|---|---|---|---|
| 1 | `Tokens` + both themes + `PixelBox`, `TurtButton`, `IOToggle`, `Segmented`, `PageHeader` | Everything else uses them | M |
| 2 | TurtMenu: module grid + module page with SettingRow, subtitles, changed dot, reset | Most-used screen | L |
| 3 | Home + Play + Worlds restyle (pictures full-bleed, pixel headers) | First thing you see | M |
| 4 | Editors: SaveFooter + KeyHints + PreviewPane; crosshair, hitbox, skins | Big "feel" win | L |
| 5 | HUD editor island + snapping + undo | Hardest, own phase | L |
| 6 | Keyboard map key caps, Profiles chips, Packs two-list, Clean F3 two-list | Smaller screens | M |
| 7 | Light "Paper Sand" theme pass + pixel heading font | Needs all screens on Tokens | M |
| 8 | Polish: motion, Reduced motion check, every screen at GUI scale 2/3/4 + small window, screenshots sheet | Quality gate | M |

Each phase: one build, one dev-client smoke test with a contact sheet of every touched screen, then install.

---

## 5. Things NOT to do (your earlier rules + what would clash)

- No square corners everywhere, no pure Jacaranda lilac/violet palette, no copying their fonts, art, names or wording.
- No new blur on cards (bevel instead); no motion blur; no gimmicks; no low-end mode switch.
- No hand-drawn art: real item/block sprites, real screenshots, the TurtMod logo.
- Don't hide basic settings: only advanced ones go under "More ▾".

## 6. Open questions for you

1. Default theme: dark "Night Pond" with the light "Paper Sand" as an option (recommended), or light by default?
2. Corner style: pixel-rounded 2-step (recommended), or fully square like Jacaranda?
3. Save model on normal module pages: keep instant apply + "Saved ✓" status (recommended), or Jacaranda's explicit Save everywhere?
   (Editors like crosshair/skins get the explicit Save either way.)
4. Pixel heading font: bundle an open-licence pixel font, or make a TurtMod one?

## 7. Decisions (user, 6 Dec 2026)
1. Dark "Night Pond" default; light "Paper Sand" as an option.
2. Pixel-rounded 2-step corners + bottom bevel.
3. Module pages: instant apply + "Saved ✓" status; editors (crosshair, skins, HUD, screenshot) get Cancel / Save.
4. Headings: bundle a free OFL-licensed pixel font (headings only).

## 8. Changes after review (6 Dec 2026)
1. **Pixel font is for titles only:** page titles, section labels ("LOOK", "WHEN") and tiny decorative tags. All body
   text, setting names, subtitles and values stay in the readable regular font. No pixel font in long text, ever.
2. **Bevels only on things you can press:** buttons, chips, toggles, key caps, segmented cells. Cards, panels, containers
   and dividers stay flat (1 px line or none). If you can't click it, it has no bevel.
3. **Responsive 3 columns:** the settings column always wins. Breakpoints by usable width (GUI px):
   - >= 620: sidebar + settings + preview;
   - 460-619: sidebar + settings, preview collapses to a small "Preview" button (pops over);
   - < 460: sidebar becomes an icon rail, settings full width.
   Test every screen at GUI scale 2/3/4 and a small window as part of each phase.
4. **The module grid is the flagship screen; its spec:**
   - Every card the same 16:9 preview picture (same crop rule, real screenshots), name, one-line description.
   - Clear on/off: on = accent stripe + I/O toggle "I" + full-colour picture; off = picture desaturated/dimmed, muted name.
   - Category colour chip (Visual / HUD / Combat / Utility) in the corner of the picture.
   - Favourite = filled gold star badge on the picture, always visible (not only on hover); favourites sort first.
   - Hover: card lifts 1 px, border brightens, picture brightens; no scaling, no wobble.
   - Spacing: at least 8 px gaps, max 4 cards per row at large widths, never text over text.
5. **Design system before screens (Phase 1 gets bigger):** Tokens + kit + a dev-only "Style guide" screen that shows
   every widget in every state (normal / hover / pressed / disabled / on / off) in both themes. Every later screen may
   only use kit widgets and tokens; no hard-coded colours or one-off widgets.
6. **TurtMod identity, not "OneClient with a turtle":** signature elements nobody else has:
   - the turtle-shell "scute" shape: hexagon-ish pixel tiles used for the logo tile, the loading spinner, empty states
     and the selected-sidebar marker;
   - pond palette: deep pond blue-green darks (not neutral grey) with turtle green accent, and sand for the light theme;
   - real Minecraft sprites in icon wells (turtle scute, sea grass, items) instead of generic line icons where it fits;
   - TurtMod voice in descriptions: short, friendly, plain words.
   Test: cover the logo; the screen should still read as TurtMod.
