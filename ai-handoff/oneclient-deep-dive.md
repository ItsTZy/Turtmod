# OneClient / OneConfig / PolyCompose / PolyPlus: source deep-dive (2 Dec 2026)

Read-only shallow clones; nothing was built or run. **Licences:** OneConfig and PolyCompose are LGPL-3.0 plus
Polyfrost Additional Terms; PolyPlus, OneClient, OneLauncher and VanillaHUD are GPL-3.0; MediaSession is **Apache-2.0**.
So: take ideas only, never copy code. MediaSession is the exception: it may be reused with attribution.

| Repo @ commit | What it is |
|---|---|
| Polyfrost/OneConfig `v1` @ 24190bf | Config library, HUD system, the whole menu UI |
| Polyfrost/PolyCompose `main` @ f21711c | Jetpack-Compose renderer for Minecraft; **it replaced PolyUI** (that repo now redirects to an unrelated one) |
| Polyfrost/PolyPlus `main` @ 849d413 | OneClient's in-game companion: main menu, onboarding, wardrobe |
| Polyfrost/OneClient `main` @ c2b2bff | Now only a title-screen replacement (5 Kotlin files) |
| Polyfrost/OneLauncher `main` @ 55be479 | Launcher in Rust (Freya/Skia UI) |
| Polyfrost/MediaSession `master` @ 7df809d | OS now-playing + lyrics |
| Polyfrost/VanillaHUD `main` @ 187ef64 | Vanilla HUD pieces as movable HUDs; shows preview data in use |

Link bases:
- OC = https://github.com/Polyfrost/OneConfig/blob/24190bf0f20c468ac3c72df3162d9452536445dc/
- PC = https://github.com/Polyfrost/PolyCompose/blob/f21711c93b79574919f9976572d8938545032949/
- PP = https://github.com/Polyfrost/PolyPlus/blob/849d4133cd2960b67e539f695e4bfb51e9b7d97a/

## 1. Rendering (PolyCompose)
- **Screens redraw only when state changes**; continuous redraw is opt-in.
- `retainsScene` keeps a closed menu alive so reopening is instant.
- `preventReplacement` stops other screens replacing yours while there are unsaved changes.
- A back-stack: Esc closes the newest popup first.
- **HUD layers share one recorded scene**, so idle HUDs cost almost nothing. A layer that keeps throwing gets moved out on its own.
- **Hook guard:** a hook that throws 5 times in a minute is switched off for the rest of the session.
- Other tools:
  - `requestFramerate` (highest request wins)
  - an overlay renderer for toasts (can show when the GUI is hidden)
  - `ScreenBlur` (safe if another mod already blurred this frame)
  - an F9 frame-time profiler
- **Warm-up:** preload classes, pre-rasterise glyphs and warm the GPU so the first menu open doesn't hitch. Previews are off while warming.
- Minecraft content in the UI:
  - `McItemIcon`, with a max-scale hint so hover zoom stays sharp
  - `McPlayerFace`, with the hat layer drawn at 9/8 size
  - `McGuiSprite`, which respects nine-slice
  - `rememberImage`, for URLs/files with retry backoff
- Files: PC docs/screens.md, docs/hud.md, docs/hooks.md, docs/content.md, src/.../warmup/

## 2. Menu, mod cards and options (OneConfig)
- **Mod grid cards** (140dp):
  - The top shows `mod.preview` if one exists, else an SVG icon, else the title.
  - The footer is the on/off switch, with an animated accent gradient.
  - Right-click opens a context menu; Y on a controller toggles.
  - If a mod is on but needs setup, a click opens its page instead of toggling.
  - File: OC Mods.kt L608-760.
- **Only HUD cards get a preview.** Every other mod in OneClient just shows an SVG icon (PP PolyPlusOneConfigIntegration.kt). **TurtMod's per-module previews already go further.**
- **Options:**
  - Declared by annotations (`@Slider @Switch @Dropdown @Color @Keybind @Accordion @Submenu @DependsOn @MasterToggle @ItemList @PreviousNames @TranslatedDefault`) or a Kotlin DSL.
  - Both build a tree of properties.
  - A pluggable `Visualizer` draws each property, with FULL_WIDTH / HIDE_LABEL / controlWidth metadata. A preview can therefore be a full-width row placed among the options.
- **Extension points:** decorators for setting rows, tree headers and the mods page.
- **Settings page** (ConfigScreen.kt):
  - Category tabs that slide in the direction you move.
  - Each tab remembers its own scroll.
  - Collapsible sections with option counts.
  - A **locked mode**: a module that's off shows all its options dimmed instead of hiding them.
  - Per-group reset.
  - **Options that differ from their default are marked.**
  - Copy / paste / reset of a mod's settings from its header menu.
- **Search jump:** clicking a search hit opens its tab, expands the section, scrolls the row to about a third of the way down, then fades an accent outline over it (L248-340).

## 3. Search and Ctrl+K
- **Index:** builds incrementally in the background (250 ms debounce), with pluggable sources: configs, keybinds, HUDs, presets, cards.
- **Matching:** substring first, then capped Levenshtein against the whole name, each word, and **each camelCase part** (allowed distance = length / 4). The distance is a user setting.
- HUDs have synonym `searchTags`.
- **Palette:**
  - Results grouped as Pages / Mods / Mod settings / OneConfig settings / Keybinds.
  - 760dp wide, with a scrim and a 0.97 scale-in.
  - Mouse hover is ignored for 400 ms after a keyboard move.

## 4. HUD system and editor ("Design Studio")
- **Each HUD is its own config.**
  - `update()` refreshes data; `shouldShow`, `defaultPosition`.
  - `drawsWhileHidden` allows closing animations.
- **Anchoring:** a HUD can snap to another HUD and remembers which edge, so growing keeps that edge in place.
- **Scaling:** follow the GUI scale, or a fixed scale that holds its size when GUI scale changes.
- A badge appears when another mod moved a HUD.
- **Editor:**
  - Snapping to 4px screen padding, an 8px grid, and equal-gap guides.
  - Alt+hover **measures** the distance to another HUD.
  - **Dashed "vanilla ghost" outlines** show where vanilla HUD parts are (V).
  - Grid on/off (G).
  - **Undo/redo by polling layout snapshots**, recorded when the layout stops changing (100 steps).
  - Nudging: arrows 1px, Shift+arrows 10px. Alt+drag skips snapping. Marquee select.
  - A shortcut sheet and a guided tour.
- **Presets:** named groups of HUDs with a layout computed from sizes only, so a preset can be previewed without placing it.
- **Background merge:** neighbouring HUDs with the same background fuse into one panel, with concave fillets at the steps.
- **Hidden HUDs while editing** are drawn at 35% alpha, not removed.
- **HudViewport** draws all HUDs into a mini screen at any scale.

## 5. Profiles, storage, keybinds
- **Profiles:** folders under profiles/, with config/ as the Default.
  - **Drop a .zip in to import it.**
  - Favourites, a keybind per profile, clone, icons.
  - **A file watcher reloads a config when its file changes on disk.**
- **Storage:** json/yaml/toml via NightConfig, with migrations (`@PreviousNames`, ConfigMigrations).
- **Keybinds:** a visual keyboard map page (861 lines) and on-screen keycaps.

## 6. Notifications
- A notification can have a type, icon and duration (0 = stays), a **progress bar that dismisses itself at 100%**, action buttons (primary/secondary) and onClick. Its state can be updated in place.
- **History of 50 with an unread count**, feeding a Notifications Center page.

## 7. Theme, motion, sound, accessibility
- **Tokens:**
  - Theme styles Flat / Glass / Pixel.
  - A shape scale.
  - A type scale: 18/15/14/13/12/11.
  - A spacing scale from 2 to 24, page gutter 25.
  - A WCAG contrast helper.
- **Theme picker** uses thumbnails. Onboarding draws a **mini mock UI** in each candidate theme's colours.
- **One Motion object** holds all durations (120/150 ms). **Reduced motion** turns every animation into an instant snap and freezes loops.
- **UI sounds**, each category togglable: menu, click, slider tick, HUD drag, plus an ambience loop. A sample plays when you pick a sound theme.
- **Translation and controllers:** Crowdin translation, full Controlify controller support.

## 8. Other
- **Hotwire bridge:** turn mods on/off and install or update them from Modrinth while the game runs, with changelog dialogs.
- **MediaSession (Apache-2.0):**
  - Windows now-playing through **WinRT via JNA, with no helper exe**; Linux via MPRIS/DBus; macOS via MediaRemote.
  - Polls once a second, shared by reference count.
  - **Synced lyrics** from lrclib.net, lrc.red and Kugou.
  - **Album-art accent colour** (`vividColor`).
- **Skins:**
  - Disk cache keyed by hash.
  - Vanilla-style alpha cleanup.
  - Legacy 64x32 skins converted to 64x64.
- **Launcher:** Rust, a player model renderer, a changelog page fed by changesets, a crash dialog, a log viewer.

## 9. How OneClient does previews (6 techniques)
**A. Live HUD in its own small runtime, fitted to the card** (OC .../hud/components/HudPreview.kt)
- Measure the HUD's natural size once (in a large 2000x2000 frame).
- Then **scale = min(2x, box / natural)**, centred.
- **The measured size never shrinks**, so the preview doesn't jump when "99" becomes "100".
- It redraws only when a `previewRevision` counter changes, which happens when a setting or the data changes (HudManager.kt L963).
- Cached per HUD. Shows the title until the first measure arrives.

**B. Live data if you have some, demo data if not, frozen per menu open** (OC .../hud/v1/HudPreview.kt)
- Code: `previewValue(key, live, demo)`. VanillaHUD's boss bar uses live boss bars, or demo ones if there are none.
- Pieces that only appear now and then (titles, chat, tab) are previewed only in the editor, not over the game behind the menu.

**C. Minecraft rendered offscreen, then blitted** (PC preview/McContent.kt, EntityPreview.kt, canvas/PolyOffscreen.kt)
- Renders in a pre-GUI frame hook.
- Texture size = the slot's share of the window, capped at 1024px.
- A slot not drawn for 250 ms goes idle; its target is freed after 1 s.
- **Fades in over 150 ms.**
- Re-renders only when its key (entity, yaw, pitch, scale, nametag…) changes, unless the content is animated.
- On failure, waits 1 s and doubles each time, up to 60 s.
- 1.21.10+ path: `extractEntity` → set full-bright light and body rotation → `submit` → `renderAllFeatures` → `endBatch`, into their own colour and depth target with an ortho projection. Lights, fog and scissor are restored afterwards.

**D. Player and cosmetic previews** (PP preview/PlayerPreview*.kt, wardrobe/WardrobeThumbnails.kt)
- Two modes: Live (redrawn every frame) or Bitmap (captured once, re-captured when the skin changes).
- **Drag to rotate** (0.5°/px, pitch ±45°), auto-spin, soft fade at the edges.
- **Camera framing per item type**, e.g. a cape is shown from behind at 0.68 scale.
- **Without a world** they build a tiny stub world so the player model still renders.

**E. Screenshot scene plus layers driven by the setting** (PP PolyPlusOnboardingScreen.kt L2136-2400)
- **Gamma:** crossfades a dark and a bright screenshot by the setting.
- **Shield:** a shield image over a scene, moved down by the height setting.
- **Fire:** the real `fire_0` texture, moved by height and faded by opacity.
- **Horse opacity:** a horse layer faded by the setting.
- **Wavey cape:** frame animation.
- Skin layers and dynamic lights: on/off image pairs. Better grass: one picture per mode. Motion blur: a smear effect on a still image.
- **Every one has an FPS-cost badge** (green / amber / red), and all changes are animated.

**F. Block outline on a procedural cube** (PP preview/BlockHighlightRenderer.kt)
- A cube built from vanilla textures, faces shaded 1.0 / 0.8 / 0.6 / 0.5, slowly spinning, with the outline style drawn on it. No world needed.

## 10. Top 15 ideas for TurtMod (ranked)
1. Measure each preview at its natural size and fit it (max 2x); never shrink the measured size, so it doesn't jitter.
2. A "live else demo" value per module, frozen when the menu opens.
3. Skip previews while the menu warms up, and pre-warm the menu at game load.
4. Offscreen render targets for entity previews: idle after 250 ms, freed after 1 s, 150 ms fade-in, re-render only when the key changes.
5. **Screenshot-composite previews** for world effects (gamma/fullbright, fire height, shield drop, pumpkin/overlays, mount opacity), with animated changes.
6. An FPS-cost badge on performance-related modules.
7. Search jump: open the right tab, expand the section, scroll to the row, flash an outline.
8. Fuzzy search: Levenshtein on words and camelCase parts, synonym tags, results grouped by type in Ctrl+K.
9. Mark settings changed from their default; copy / paste / reset per module.
10. Locked mode: a disabled module's options shown dimmed instead of hidden.
11. HUD editor: vanilla ghost outlines, grid toggle, Alt-measure, equal-gap guides, undo by snapshots, shortcut sheet.
12. Profiles: drop a zip to import, favourites, a keybind per profile, reload when the file changes on disk.
13. A notification centre: history of 50, unread count, progress toasts, action buttons.
14. One central Motion object plus a reduced-motion setting.
15. Media player via JNA (the MediaSession approach, Apache-2.0) to drop the helper exe; add lrclib lyrics and album-art colours.

## 11. How TurtMod should redo its previews
TurtMod already uses real renderers. The redo is about **structure, sizing, update cost and fallbacks**.
1. **One `PreviewSpec` per module, in a registry.** It holds the kind (HUD, real vanilla piece, entity, scene composite, procedural, icon), its natural size, whether it's animated, whether it needs a world, and a key made of only the settings it reads.
2. **Sizing:** natural size × min(2, box / natural), centred, never shrinking within a session.
3. **Redraw:** entity and scene previews go into a texture only when the key changes or the content is animated.
4. **Live vs demo:** `Preview.value(key, live, demo)`, captured once per menu open.
5. **Fallbacks:** show the module's icon and title, never a blank box. Retry 1 s → 60 s; skip a preview for the session after 5 failures.
6. **Composite previews** for overlays, fire, shield and fullbright: a real screenshot plus the real texture layer, moved, faded or tinted by the setting, with animated changes.
7. **Block outline:** a procedural isometric cube with your gradient lines.
8. **Player, skin, cape:** framing per item, drag to rotate, edge fades, a still image unless animated.
9. **Module cards** reuse the same previews as small frozen thumbnails.
10. **Disabled modules** show the preview at about 35% alpha instead of nothing.
