# OneConfig (Polyfrost, v1 branch, version 1.10.2) - full module inventory and notes

Source: `oneclient-src/OneConfig` (read-only, nothing was built or run). License: LGPL-3.0 plus the "Additional Terms Applicable to OneConfig". These notes record ideas only. No code was copied, and nothing here should be copied into TurtMod.

Scope: everything except `modules/internal` (the internal UI implementation: pages, theme impls, HUD editor UI). That covers `modules/{config, config-impl, events, hud, mod-toggles, notifications, relocator, ui, utils}`, the root build/CI/docs, `buildSrc`, `gradle/` version catalogs and `minecraft/` (the Stonecutter multi-version node source). **1074 files are covered.** There is no `versions/` folder and no root `src/` in this branch. The per-version code lives in `minecraft/src/main`, with Stonecutter comments.

Size: about 105k lines of Java/Kotlin/KTS outside `modules/internal`. The biggest files are Hud.kt (2523 lines), HudManager.kt (2335), ConfigManager.java (1635), KtConfig.kt (1421), WWaypointsCompat.kt (1182), YACLCompat.kt (1179), SvgRenderer.kt (1115) and RadialMenu.kt (1087).

Contents
1. Architecture in one page
2. Deep notes per module (features, APIs, UX, constants, animations, mixins, performance tricks, design decisions)
3. CHANGELOG summary (every notable feature 1.0.0-beta.1 -> 1.10.2)
4. Ideas for TurtMod (ranked 20)
5. Complete file inventory (every file, one line each)

---

## 1. Architecture in one page

- **What it is:** a config library and "one menu for every mod". Every installed mod gets a card on the Mods page, including mods that do not use OneConfig. Their settings are extracted from YACL, Cloth Config, MidnightLib, MoulConfig, ResourcefulConfig, ukulib, WalksyLib, AxolotlClient, OSL, tr7zw, Kaleido, Dandelion, wWaypoints and Mod Menu screens. It also has a HUD editor ("Edit HUD", now built around an "Island" bar), profiles, a keybinds page with a keyboard map, themes, notifications, community translations and controller support.
- **Rendering:** since 1.9.0 the UI is drawn with **PolyCompose**, Polyfrost's Compose-for-Minecraft renderer, shipped as a separate mod. Skia/Skiko was removed in 1.6.0. HUDs are composables too (`Hud.Content()`), and they run on a `PolyComposeRuntime` per HUD.
- **Layering:** the library modules are MC-free, using `org.polyfrost.oneconfig.api.*` and the platform bridges in `utils`. All Minecraft code is in `minecraft/src/main`. It talks to the modules through ServiceLoader bridges (`META-INF/services/*`: ScreenPlatform, I18nPlatform, LoaderPlatform, CompatibilityPlatform, DesktopPlatform, OneConfigUIBridge, KeybindCodec, ...). Module code can therefore be unit-tested without Minecraft, using fake services under `src/test/resources/META-INF/services`.
- **Multi-version:** Stonecutter 0.10 builds Fabric 26.3/26.2/26.1/1.21.11/1.21.10/1.21.8/1.21.5/1.21.4/1.21.1 and Ornithe 1.8.9 from one source tree. `stonecutter.gradle.kts` sets constants such as `yacl_compat` and `sdl`, and `skyblock` (>= 26.1). It also does string replacements: `GuiGraphics`->`GuiGraphicsExtractor` on >= 26.1, `mainRenderTarget`->`gameRenderer.mainRenderTarget()` on >= 26.2, `ResourceLocation as Identifier` below 1.21.11, `tell(`->`schedule(`, and on 1.8.9 a whole set of `internal.legacy.*` shims (Component, Style, InputConstants, NativeImage, a Brigadier command backport). The node buildscript is `fabric.gradle.kts` (unobfuscated, >= 26.1) or `fabric.obf.gradle.kts`.
- **Public API style:** everything is `@JvmStatic`/`@JvmOverloads` so Java and Kotlin both work. Experimental UI/HUD APIs need `@OptIn(ExperimentalOneConfigUiApi)`. Binary compatibility is enforced with `.api` dumps (the binary-compatibility validator), plus `@IntroducedAt` and `DeprecationLevel.HIDDEN` overloads "kept for binary compatibility".
- **Robustness culture:** a large test suite covers profiles, HUD persistence and the concurrency of saves and notifications. `MixinAuditTest` applies every mixin against the real game classes. `HotwireContractTest` pins reflective names. One corrupt option resets only that option (issue #706), saves are atomic, and every crash-prone path has a "log once" guard.

---

## 2. Deep notes per module

### 2.1 modules/config (tree API)
- The data model is `Node` -> `Property<T>` | `Tree`. Each node has an id, title, description and a free-form **metadata map**. 1.8.0 added typed keys: `MetaKey<T>`, `MetaKeys.TITLE`, read as `node[MetaKeys.X]`. Visualizers, dependencies, defaults and "profileLocal" flags are all stored as metadata.
- A **collector** builds a Tree from any object, a **backend** loads a stored Tree, and the two are **merged**. Changes are written to both the object and the backend. Their README describes enriching foreign mod configs with remote metadata (titles and descriptions from a GitHub repo).
- `Property.Display` plus display listeners give visible/disabled/hidden state per option, and display state is per-instance: a 1.3.0 fix stopped options that compare equal from sharing it. `isImmutable` exists.
- `ObjectSerializer` is a reflective serializer that skips synthetic, transient and static fields, with an Adapter API for readable output (the bundled ColorAdapter).
- Resilience: `Tree` overwrite is per-option. A stored value of the wrong type resets just that option (tests `TreeOverwriteResilienceTest` and `TreeLoadFromTest`, the latter guarding that `loadFrom` migrates every option once even when ids repeat across accordions).

### 2.2 modules/config-impl (default implementation)
- **Annotations:** Switch, Checkbox, Slider, Number, Dropdown, RadioButton, MultiSelectDropdown (with Select all, or a checkable `boolean[]`), Color (`gradient=true`, `swatch`), Text, Keybind, Button, Info, Accordion, File, FileList, TextList, NumberList, SliderList, RangeSlider, RangeNumber, RangeSliderList, RangeNumberList, ColorList, ItemList (`maxEntries`; unknown ids are kept when a content mod is missing), EffectList, DraggableList (reorder, or checkable), Submenu (opens its own page from an accordion-styled row), Primary (the option shows in the header row of its accordion), MasterToggle (a boolean becomes the card switch and is hidden from the page), DependsOn, PreviousNames (old paths for migration), Include (saved but not shown), TranslatedDefault. Titles that are translation keys are auto-translated, so the old `translate=` params are deprecated.
- **`Config` base:** id, title, icon, a `Category` (COMBAT, QOL, HYPIXEL, OTHER, PERFORMANCE, VISUALS, HUD, UTILITY), `addDependency`/hideIf, `addCallback(path)`, `addMigration(old->new)` with `loadFrom(path)`, captured **code defaults** (recorded before stored values load so "reset" really resets), and `onTreeBuilt` (also runs after a profile switch rebuilds the tree).
- **KtConfig:** property delegates (`by switch()`, ...), groups, transformed and observable entries, `masterToggle()`. There are API parity tests against the Java side. There is also a ConfigDSL (`.apply{}` style for Java compatibility) and annotation-free `Tree.switch/slider/dropdown/color/button/text/keybind/hidden/group` builders. A group can carry an enable toggle, and turning it off disables its children.
- **ValueFormatter:** custom display text for numbers, showing the plain number while editing. **SliderBounds:** runtime min/max.
- **Share codes:** `prefix + Base64(GZIP(minimal JSON))` of a tree, buttons excluded, with an include predicate. Applying one returns `Success(applied, skipped)`, `WrongPrefix` or `Corrupt`. The payload is capped at 4 MB and the code at 8 MB characters. The same mechanism shares custom themes.
- **Profiles (ConfigManager):** there are three managers (`config/` core, `oneconfig/` internal, `oneconfig/backup/` for reset-to-default) plus the active profile's manager under `profiles/`. Profile operations are switch, create, clone, rename (case-only renames on Windows/macOS are handled), delete (with confirmation), and export/import as zip. Exporting into the profiles folder is refused, and exporting Default excludes other mods' files. Names may not end with a dot or a space (both caused a Windows wrong-profile delete bug). All of this runs under a `ReentrantLock` with a 30 s budget and a 500 ms minimum wait, and is applied on the UI thread. Listeners: `ProfileChangeListener` (onProfileSaving, onProfileChanged), `TreeRegistrationListener`, `ConfigSubmissionListener` and `ProfileArchiveContributor` (lets HUDs and keybinds add files to the zip). Per-profile items include mod toggles, keybinds, HUD layouts and the theme/accent.
- **CompatSnapshots / CompatSnapshotStore:** these make profiles work for **non-OneConfig mods** by snapshotting their option values per profile and re-applying them on a switch. A "live value scope" makes reads see the user's real values while a mask is applied, so masks are never saved. Flushing is async with atomic files.
- **ConfigMigrations:** per-profile, one-shot migrations, recorded in `oneconfig-migrations.json`, with gates and a 30 s retry. `MigrationScope` gives access to old files as JSON.
- **FileBackend:** builds trees from every file in a directory, watches for external edits, and ignores its own writes and no-change saves (a 1.10.0 fix). `AtomicFiles` writes through a unique sibling temp file and then a move. An unreadable file is renamed `.corrupted`, or backed up first if the rename fails.
- **NightConfigSerializer:** JSON, YAML and TOML. YAML loading is made safe (1.10.0: it could previously instantiate arbitrary Java objects). It fixes TOML arrays that mix int and long, and has concurrency tests.

### 2.3 modules/events
- A singleton `EventManager` with `EventHandler.of(Class, Consumer)`, the Kotlin `eventHandler { e: KeyInputEvent -> }`, and `@Subscribe` methods dispatched via MethodHandles. Handlers must target a **concrete** event (`TickEvent.Start`, not `TickEvent`). This is a compile error in the Kotlin DSL and an exception elsewhere (`EventClassValidator`). Registration is thread-safe (1.10.0 fix). `EventDelay` runs code after N polls of an event.
- Events: Tick Start/End, Render Living Pre/Post, Hud (Tab/Debug), Chat Send/Receive (cancellable and editable), Packet Send/Receive, World Load/Unload, ServerJoin (fired once the play connection exists), Screen Open, Resize, Key/Mouse input (PRESSED/RELEASED/REPEAT), PlayerTurn, Attack, PlaceBlock, BlockUpdate, PlayerInteract, SoundPlayed, ResourceFinishedLoading, FramebufferRender, WindowFocus, MainMenuFps, Initialization, Shutdown (once per stop), JvmShutdown, HypixelLocation and HudEditorToggle.
- Performance: chat and sound events are skipped entirely when no listener exists (1.9.2).

### 2.4 modules/hud (the most important module for TurtMod)
**The Hud base class (Hud.kt)**
- **Position model:** the screen is split into a 3x3 grid (`GRID_SIZE = 3`). A HUD stores `section` (TopLeft..BottomRight), `relativeX/Y` within it, `posSchema` and the layout reference size. `placeAbsolute()` picks the section from the HUD's centre, so a HUD dragged to the right third stays glued to the right edge when the window resizes. `keepVisible` keeps at least `MIN_VISIBLE = 12` px on screen.
- **Growth anchor (`HudAnchor`: Auto plus 9 points):** this is the point that stays fixed when the content changes size. It defaults to the nearest edge. `snapEdgeX/Y` records which edge last snapped to a guide and takes priority, so a snapped HUD does not slide off its guide when it grows (#1391). `setGrowthAnchorKeepingPosition` changes the anchor without moving the HUD.
- **HUD-to-HUD anchoring:** `anchorTo(target, point, selfPoint)` pins one of the 9 points of this HUD to one of the 9 points of another, with offsets. Loops are refused (`anchorChainContains`, `MAX_ANCHOR_DEPTH = 16`). `clearAnchor` keeps the HUD where it currently is.
- **Background merge links:** fused HUDs hold each other per axis through transient `MergeLink`s. These are never saved and are rebuilt from the layout.
- **Collapsing:** `collapsesWhenNotShown()` makes an undrawn HUD measure 0x0, so HUDs anchored to it close the gap.
- **Visibility:** `hidden`, plus a per-HUD **visibility keybind** with `KeyPressMode` Held, Toggle or QuickPress (a tap toggles, a hold longer than `visibilityKeyHoldThreshold` = 300 ms acts as held). The key flips visibility without touching the saved `hidden` (`effectivelyHidden = hidden != keyActive`). Other flags: `showInF3`, `showInTab`, `showInScreens`, `showInChat`, `keepBgWhenHidden`, `shouldShow()` (has nothing to draw), `drawsWhileHidden()` (closing animations) and `previewsBehindMenu` (HUDs that appear only now and then, such as titles, stay live behind the config menu and preview only in the editor).
- **Style options built into every HUD:** font (Minecraft or Poppins with Weight), caseType, textScale, bold/italic/underline (1.10 uses real italic fonts), textAlign, `useGuiScale` plus `customScale` plus `fixedGuiScale` (keeps its size when it stops following the GUI scale), and background on/off, colour (`0x80000000`), chroma plus speed, radius 4. Merging has `mergeBackground`, `mergeDiagonally` and `mergeAcrossColours`. Text colour and chroma, shadow (offset 2,2, colour `0x40000000`), **fullShadow** (an outline on all sides), a border (colour, chroma, size) and padding per side complete the set. HUDs can be locked. `resizeAxes` (HudResize) controls which corner handles work, and resizing changes **scale, not text size** (1.7.0).
- **Static vs natural size:** `staticWidth`/`staticW/H`, with defaults captured from the *natural* content size so that reset is never a no-op.
- **Defaults:** `defaultPosition()` is optional. When it is null the editor offers no "reset position". `hasBeenMoved` and `isAtDefaultPosition` are tracked.
- **Multi-instance HUDs:** `multipleInstancesAllowed()`, `clone()`, `freeInstanceId()`, `deletable()`, `canDelete()`, `replacesIds`, `searchTags`, `externalPlacement` (reports "moved by mod X") and `HudViewport`, which draws HUDs into a sub-rectangle for replay editors.
- **Performance machinery:** all options are Compose `MutableState` with a revision counter. Class traits are cached in `ClassValue`s with bit flags (which getters a subclass overrides: external geometry, static size, redraw...). Per-frame geometry is cached with stamps (`geomStamp`, parent revs, gui scale) and `frameX/frameY/frameScale` are read from that cache. `frameMinimumSize` is computed once per frame, and `contentChanged()` bumps a content stamp.

**HudManager**
- Registration: `register(hud, configId, icon, supported)`, `registerLater(factory)`, providers vs instances, `hud-registry.json` with knownHuds and knownGroups (so a HUD that disappears because its mod failed to load does not hand its ID to a new HUD), `instanceById`, `zOrderedInstances` and `updateIfDue` (per-HUD `updateFrequency`).
- **Draw caching:** each HUD's draw is recorded (`HudDraw`: runtime revision, read count, epoch, key, captured commands) and replayed while its state reads are unchanged, with `drawReadObserver` observing Compose reads. A HUD that changes on consecutive frames is marked **volatile** and stops being cached until it has been stable for 60 hits (`VOLATILE_HITS`). Chroma reads are counted so animated colours invalidate correctly. Hover checks are skipped while no screen is open, and the HUD editor measures vanilla elements only while it is open.
- States: `isEditing` (editor or config UI open), `isPreviewing(hud)`, `isEditorOpen`, F1 `isGuiHidden`, a global "hide all HUDs" key with mode and hold threshold, and hidden HUDs drawn at `HIDDEN_HUD_ALPHA = 0.35` in the editor.
- Suppression: `Hud.suppress(otherId, reason)` lets one HUD hide another while it is active, and the reasons are shown to the user.
- Merge API: `mergeGroupOf`, `setMergeExclusions` (the editor excludes a HUD while you Ctrl-drag it out), `drawMergedBackgrounds` and `backgroundStylesMatch`. The editor explains *why* two HUDs will not merge.
- Profile reload runs on the UI thread with rollback. `syncWithMods` and `beforeModsOff` support Hotwire hot-unloading.

**HudBackgroundMerge (the fused background)**
- HUDs whose edges touch (`TOUCH_TOLERANCE = 2` gui px, `MIN_OVERLAP = 2`) and whose styles match (or with `mergeAcrossColours`, blended over `BLEND = 8` px in up to 8 gradient steps) become a group.
- The union of their rectangles is traced into closed outlines, with a corner radius per vertex. Shared edges lose their corners and steps between different widths get rounded concave and convex corners. Outlines are snapped to the pixel grid, and the group is drawn as one path. Spanning trees over the contacts give every HUD a parent to follow, so a column stays flush when one row grows (#1431). The outline is re-traced only when a position, size or background changes (`layoutKey`).

**HudGroups (1.9.1+)**
- Nested groups stored as `groupPath` on each HUD (`"a/b"`), so they are saved, copied and undone with the HUD. Operations: group, addTo, ungroup and removeFromGroup. Locking a group locks all its members. A HUD locked inside a group stays put but still moves with the group.
- Group scaling as one block about a pivot (`scaling(huds, pivotX, pivotY).apply(factor)`), clamped so every HUD stays inside its own scale range, and staying against the nearest screen edge. `matchScale`/`hasUniformScale`. When several HUDs are selected the editor shows **only the settings they have in common**, and editing one applies to all.
- `registerDefault(id, name, classes...)` groups a mod's HUDs the first time they all load and never forces it again. **Presets:** `registerPreset(HudPreset(id, members, layout, arrangements, initial action))` adds several HUDs as one group, with "Arrange" actions (Horizontal/Vertical) run as a single undo step. A group can have **one background** for the whole group (`setSingleBackground`).

**Other HUD pieces**
- **TextHud:** prefix/value/suffix with `concat()`, `brackets` (`[text]`), text rebuilt only when it changes, `TextHud.Simple` and `TextHud.DateTime` (a dev-only sample: the date/time HUDs were removed for players). Styled `TextRun`s are laid out by HudText (Minecraft font or Poppins 8 px, `LINE_GAP = 2`, legacy section-sign codes).
- **HudClickRegions:** clickable regions inside HUDs that work while chat is open. Regions expire after 250 ms or 2 updates. **HudStyles:** a per-mod default style that re-applies to HUDs still on the old default. **HudCloning:** reflective deep copy for duplicate and paste. **HudIcons:** SVG icons rasterised for HUDs, using pixel variants in the Minecraft theme.
- **OneConfigHudCompat:** wraps other mods' HUD elements (SkyHanni, Skyblocker, Firmament, Odin, Stella, Meowdding, Armor HUD) as movable OneConfig HUDs that keep the other mod's own position storage.
- **Vanilla HUD API (minecraft/VanillaHud.kt):** `hide`, `replace`, `interceptCrosshair` and `interceptAttackIndicator` for `VanillaHudElement` (CROSSHAIR, ATTACK_INDICATOR, STATUS_EFFECTS, SCOREBOARD, ACTION_BAR, TITLE, HELD_ITEM_NAME, VIGNETTE), plus `moveAttackIndicator`. Claims are a stack of owners released through `AutoCloseable`, and a claim that throws 3 times in a row is dropped. On 1.8.9 only the crosshair is supported.
- **Footprint mixins:** these record where vanilla HUD pieces actually draw (boss bar, scoreboard, action bar, titles) so the editor can show outlines of them, on every version including 1.8.9.

**HUD editor UX (from the lang file and changelog)**
- The Island bar at the top has Mods, Add HUD, Search, Preferences and collapse-to-pill. It shows keyboard shortcuts while you drag. The library has All/On screen/Mods tabs, preset cards, "click to add or drag to place", and faded entries for HUDs already on screen.
- Moving: drag; Alt disables snapping; arrows nudge 1 px and Shift+arrows 10 px; Ctrl-drag pulls a HUD out of a merged group; a corner-drag with a modifier resizes freely; G toggles the grid; vanilla outlines can be toggled. **Measure:** hold Alt to show the distance to a HUD. Live gap labels, snapping to **equal spacing** and equal padding, and X/Y fields that accept typed math.
- Selecting: marquee (drag on empty space, with a fade animation), Shift to add, toggle one HUD, select all. On overlapping HUDs, pressing keeps the current selection and a second click cycles to the HUD underneath.
- Editing: copy, cut, paste at the pointer, duplicate, lock, show/hide, reset, delete. **Undo/redo**, with "Undo all" returning to the layout as it was when the editor opened. All are rebindable keybinds, menus show the shortcut hints, and F1 or Ctrl+/ opens a shortcut sheet.
- An 8-step **guided Editor Tour** with interactive tasks ("stack a HUD until their backgrounds merge"), replayable from the right-click menu. Controller-specific text throughout.
- The game is paused while the editor is open. HUDs can be dragged directly in the main config UI too. A "Start in the HUD Editor" preference exists. If no HUD mods are installed, the editor suggests EvergreenHUD.

### 2.5 modules/notifications
- `Notifications.send/success/progress/sendOnce/builder`, with types INFO, SUCCESS, ERROR, PROGRESS and WARNING. Notifications can have an icon (a bitmap or a named icon), a duration (4000 ms default), be persistent, have a `progress` Callable, carry **action buttons** (`NotificationAction(label, primary, run)`), and run click and dismiss callbacks. A `NotificationHandle` updates or dismisses one later. History is kept (50) for a **notification centre** opened from a bell icon.
- Toast card: 340 px wide, 14/16 px padding, 24 px icon, title 14 and message 12. Enter and exit take 220 ms, and progress toasts linger 600 ms after finishing. Toasts pause on hover. Sending from any thread is safe (there is a concurrency test).
- Their own **CPU SVG rasteriser** (SvgRenderer/SvgGeometry: paths, strokes, gradients, scanline coverage) renders tinted icons without Skia.

### 2.6 modules/ui (public Compose kit - the implementation is in internal)
- **Themes:** Polyfrosted Dark/Light, PolyGlass Dark/Light (real frosted glass) and Minecraft Dark/Light (pixel style). The token set covers surfaces (page, sidebar, component, popup, modCard, chip), text (primary, secondary, muted, accent), state colours (error, warning, success, info, plus onError and onSuccess, auto-adjusted for contrast), focus ring, scrim, disabled/hover/pressed alphas, control track/thumb, onMedia and checker colours. `ThemeStyle` is Flat, Glass or Pixel. Shapes are small, medium, large, field, pill and circle (square under pixel). Typography: title 18, heading 15, body 14, label 13, small 12, caption 11, eyebrow 11 with 1.5 letter spacing, plus mono. Spacing runs 2/4/6/8/12/16/24 dp with a page gutter of 25. `legibleOn(surface, 4.5)` lerps a colour toward black or white in 20 steps until it reaches WCAG contrast. `Shape.concentric(inset)` gives the inner radius for nested shapes. Custom themes can start from any theme, carry a tint, be shared by code, and be used on every profile. The accent can be a gradient, there is a "favorite" colour, and the logo can be overridden.
- **Prefs:** animationsEnabled, **reducedMotion** (swaps slide/scale/bounce for quick fades), backgroundBlur, guiOpenAnimation, uiScale and reduceTransparency. `Motion.spec()` snaps, and `Motion.enter/exit` become a 150 ms fade, when motion is reduced. Durations: fast 120 ms, standard 150 ms, page placement uses a medium-low stiffness spring, the open animation is 250 ms, and the blur fades over 250 ms.
- **Components:** TextButton and IconButton (Ghost/Framed/Filled/Overlay), SplitButton, MoreButton, ArmedConfirmButton (a second click within 3 s, armed after 400 ms), Chip, LinkText, TextField, SearchField, **NumberField** (typed math expressions, drag-scrub at 3 px per step with Shift x10, wheel and arrow stepping, unit suffix, trailing zeros dropped), KeybindField, Switch, Checkbox (with a mixed state), Slider (tick sound every 70 ms, keyboard steps, PageUp x10), RangeSlider, Select/MultiSelect (opens toward the side with more space), RadioGroup, TabRow (Pill, Underline, Segmented with a sliding indicator and counts), ColorPicker (HSV with alpha, chroma, hex, swatches), Tooltip (300 ms delay), Badge, StatusDot, KeyCap, ArrowKeys, MouseGlyph, ShortcutSheet, CardGrid, GridReorder (lift scale 1.04 and auto-scroll that speeds up the longer you hold near an edge), Reorder (also Alt+Up/Down), ScrollContainer (smooth wheel, scrollbar at alpha 0.40 idle and 0.70 on hover, fading edges), ProgressBar (indeterminate 1200 ms), EmptyState (Idle/Loading/Error), StatusText (clears itself after 2 s), ModalDialog (scrim, Esc closes, scale-in 0.96), Dropdown (scale-in 0.95), TextPromptDialog with validate, Toasts (max 3 visible), MediaTile (16:9 with a scrim) and Filmstrip, PlayerHead/PlayerHeadStack (coloured initial fallback), ImageViewer, CodeBlock and NavItem.
- **RadialMenu:** a pie menu 240-340 dp across (34 % of the window) in Pointer or Steered (controller) mode. Number keys 1-9 and 0 pick a slice. It uses hysteresis (5 deg, 20 %), a dead zone of 45 % of the radius, a spring-driven knob, a 110 ms hover scale, glass in the Glass theme, page dots for more items, and sounds for open, highlight, select and dismiss.
- **Menus:** the `MenuEntry` model (Action with children for submenus, Separator, Heading, RadioGroup, IconRow, Custom), `Modifier.contextMenu{}` (the Menu key and Shift+F10 also open it), type-ahead that resets after 700 ms, and a 200 ms submenu delay. **Contributors** let other mods add entries to the menus of options and mod cards.
- **Interaction helpers:** `oneConfigClickable` (hover and press overlay, click sound, focus ring, hand cursor, narrator role), `focusRegion` and `focusRoot` for Tab and arrow focus, `captureKeybinds()` (mod keybinds do not fire while a field is focused or hovered), `EscapeCloses` (the innermost popup closes first) and `rememberAnchoredPosition` (flip and clamp to the window).
- **Controller:** `isControllerMode`, `keyNavigable`, `onArrowKeys`, `controllerShortcut`, `controllerAdjust`. Controlify integration (1.10.0): B goes back, X opens options, Y toggles. In the HUD editor the bumpers pick a HUD, the stick moves it and the triggers resize it.
- **Pages, navigation and search:** custom `OneConfigPage`s (namespaced id, `PageGroup` Mods & Options 100, Personalization 200, OneConfig 300) and typed destinations. Pluggable `SearchProvider`s work over a corpus of `SearchDocument`s with scopes MODS, OPTIONS, KEYBINDS, HUDS and `config:<id>`. Search has typo tolerance, which is a preference.
- **Mods page extension points:** `ModCardTypes` (categories), `ModSortModes`, `ModCardOrder`, `ModCardIcons`, `ModsPageDecorators`, `SettingRowDecorators`, `TreeHeaderDecorators`, `HudEditorLauncherButtons`, `ChangelogSources`, `ModToggles`/`ReadOnlyModToggle`.
- **Keybinds:** `OneConfigKeybind` supports **chords** (several keys and mouse buttons) plus modifiers (SHIFT 1, CTRL 2, ALT 4, META 8). The platform action modifier is Ctrl, or Cmd on macOS, and Meta shows as Cmd/Win. Keybinds can have a hold duration. Keys that cannot be resolved on the running version are preserved and written back. Keybinds are mirrored into the vanilla Controls menu (combos are displayed by mixins, conflicts are detected including combos, and they can be rebound from vanilla). The `NO_MIRROR` flag keeps one out. `BindNotInScreen` fires only in game. `TextInputFocus` means keybinds never fire while you type. Since 1.10, keybinds fire on the frame you press them instead of the next tick. `KeyPressState` implements the Held, Toggle and QuickPress modes.

### 2.7 modules/utils, mod-toggles, relocator
- **utils:** Platform bridges, `HypixelUtils` (the official Mod API: location, player and party info, requested only while on Hypixel and at most every 5 s), a cross-platform clipboard (SDL, GLFW, AWT, NSPasteboard; image copy; text/uri on Wayland), `NetworkUtils.downloadFile` (replaces the target only on completion), `OneImage`, `Multithreading`, `MHUtils` (trusted-lookup reflection), `LogScanner` (finds the culprit mod from a stack trace), localised `Formatters` ("just now", "%s seconds ago", counts, sizes) and `TableHelper`.
- **mod-toggles:** a single-interface artifact (`isEnabled`/`setEnabled`) published through the `oneconfig:toggle` entrypoint. It is loaded lazily, so a mod can ship a card switch without a hard dependency.
- **relocator:** a JavaAP and KSP processor that duplicates `@MoulConfig` sources and mixins for each relocated copy of MoulConfig, rewriting both dotted and slash (descriptor) package forms.

### 2.8 minecraft/ (internals, compat, mixins)
- **Universal mod toggles (ModGates + ConfigMask + 65 Mixin_Toggle_*):** every mod card gets an on/off switch, even for mods with no toggle of their own. There are two methods. (a) A **gate mixin** into the mod's own class checks `ModToggles.isEnabled(id)`. (b) A **ConfigMask** swaps the mod's config fields to "vanilla-like" values while it is off, re-masks after the mod reloads its config, and keeps the mask off disk with guard hooks into YACL, MidnightLib, EffectTimerPlus and ShulkerBoxTooltip saves. `ToggleHooks` checks at runtime that each hook actually fits the installed build of the mod (handler shape, ModifyReturnValue primitive) and reports "why this switch can't be relied on". Special cases: Freelook hands the camera back, Flashback ends a recording cleanly, and Animatium-style mods have their own static enable. Covered mods: AppleSkin, BetterHurtCam, Blur, Bobby, ChatBlock, Controlify, DetailArmorBar, EffectTimerPlus, Flashback, Freelook, GammaUtils, the Hy* Hypixel mods, Jade, LambDynamicLights, LambdaBetterGrass, SkinLayers 3D, WaveyCapes, MidnightLib and YACL configs, Mount Opacity, Presence Footsteps, Sciophobia, ShulkerBoxTooltip, StatusEffectBars, Tipper, TooltipScroll, Viewmodel, VignetteTweaks, wWaypoints and Zoomify.
- **Config extraction compat:** YACL, Cloth/AutoConfig, MidnightLib, MoulConfig (relocated copies), ResourcefulConfig, ukulib, WalksyLib, AxolotlClient, OSL, tr7zw, Kaleido, Dandelion, Odin and wWaypoints (reflective, closed-source; options the server has disabled are shown locked). The original screen stays reachable through an "Original menu" button, and a `oneconfig:config` entrypoint lets a mod replace the extraction. Mod Menu screens become cards and are warmed up in advance.
- **Keybind conflicts:** a newly installed mod's binds that clash with the OneConfig key (Right Shift) are unbound automatically, **once per keybind**, remembered across launches in `keybind-conflicts.json`, so a user who re-binds it keeps it. Odin's Click GUI is handled the same way.
- **Options.txt hardening fixes:** one malformed line no longer resets everything; unknown lines (from other MC versions) are remembered; 1.8.9 and modern resource-pack lists are kept apart; exclusive fullscreen and resolution are carried across versions (Sodium and CWB no longer turn exclusive fullscreen back on); the monitor picks the nearest refresh rate; scoreboard error spam is silenced; macOS gets a one-time exclusive-fullscreen reset.
- **Performance:** `ClassPreloader` preloads a **recorded list of classes** (`open-classes.txt`, recorded with `-Doneconfig.debug.recordOpenClasses`) and pre-rasterises **recorded glyphs** (`open-glyphs.txt`) at startup. A UI warm-up renders `WARM_FRAMES = 6` frames of a hidden scene at startup, removing the stutter on first open, and pre-rasters are dropped after 5 s. `MainMenuFpsSampler` uncaps the main-menu FPS to refresh + 60, ignoring unfocused frames and settling over 2 s. HUD geometry checks read the cached GUI-scale setting.
- **OneConfigUIScreen:** the warm scene, an open animation of 250 ms (close up to 0.16 s), a **Quick Search** mode (opened with `\`) that starts as just a search bar and expands into the full menu when a result is opened, mouse side buttons navigating page history like a browser, a failed scene being rebuilt without closing the menu, saves on close being serialized, and "remember last page" (Never, 15 s, 1 min, 5 min, Always).
- **Command palette (Ctrl/Cmd+K):** finds Pages, Mods, Mod settings, OneConfig settings and Keybinds, with hints for Up/Down to move, Enter to open and Esc to close. Page filter bars filter the current page.
- **Sounds:** UI sounds (click, open, close, slider ticks) and ambience loops (lullaby, moog, trees, pad) are **downloaded at runtime** against a SHA-1 manifest into a built-in pack, keeping the jar small (issue #627). Ambience fades in over 30 ticks and out over 80, music is ducked while ambience plays (400 ms fade), and a "Sound Theme" can be Match Theme, OneConfig or Minecraft.
- **Pause menu button**, a 20 px icon button next to Options. A **first-launch message** points to the key, or to the pause-menu button on a controller.
- **Community translations:** downloaded from `translations.r2.polyfrost.org/v1` for OneConfig and many other mods (Sodium included), injected through a ClientLanguage mixin, with translators credited.
- **Tests and dev:** `*_Test` classes are a dev-only test mod (TestConfig_Test exercises every option type, plus a ComposeUiHarness). `MixinAuditTest` applies every mixin and collects failures.

---

## 3. CHANGELOG summary (all notable features)

- **1.0.0-beta.1-7 (Jun-Jul 2026):** first release. A modid alias, new categories (Performance, Visuals, HUD, Utility) and a remote third-party mod category list. Description tooltips, **HUD snapping and arrow-key nudging**, a notification centre, **chord keybinds** and conflicts shown in Controls. OneConfig keybinds appear in vanilla Controls and all vanilla keybinds appear in OneConfig. VulkanMod and BlazeSDL support. Profiles for every mod including compat mods. Reset on corrupt data. Compose no longer bundled.
- **1.0.0 (16 Jul):** drag HUDs in the main UI, Right Shift opens the editor from the UI, a "hidden" HUD toggle, async profile loading without copying the whole folder.
- **1.0.4-1.0.14:** HUD locking, a main-menu FPS sampling event, WalksyLib and MidnightLib support, **auto-unbinding Right Shift conflicts once**, "Show in Chat", the editor chrome sliding away while dragging, Kaleido and wWaypoints compat, a growth-anchor design studio, F1 hide, favourites with A-Z sort and drag reorder, range and inheritable sliders, keybinds kept out of Controls, auto-translation, and the mod version in tooltips.
- **1.1.0:** **multi-select HUDs** (Shift or box), copy/cut/paste/duplicate/select all/lock/reset/delete with rebindable keys, shortcut hints in menus, square-bracket text HUDs, and reopening the editor where you left it.
- **1.1.1-1.1.3:** **HUD anchoring** to points on other HUDs, **merged backgrounds** (diagonal optional), a favourites category, padding icons, the keybind closing the menu, and merged HUDs moving as one.
- **1.1.4-1.1.17:** ItemList, mod card types, HUDs shown as mod cards, profile-isolated HUDs, a centralised search corpus, Stella compat, the range slider, `keepBgWhenHidden`, mouse binds, ukulib, no keybinds while typing, main menu FPS uncapped, dropdowns opening toward space, smooth reopen during the close animation, and uku Armor HUD compat.
- **1.2.x (Sep):** 26.3 support, the game paused in the editor, UI warm-up at startup, the `shouldShow` API, Meowdding HUDs, a KtConfig parity API, search and scroll restored on reopen, a remember-last-page dropdown, Compose confirmations replacing native dialogs, SDL dialogs on 26.3, and theme rounding values.
- **1.3.0:** **HUD editor undo/redo**, a Hidden mod category, value formatters, a favourite colour, smoother card drag with accelerating edge scroll.
- **1.4.x:** **universal mod toggles**, the `mod-toggles` API, `@MasterToggle`, HUD toggles, the LambDynamicLights and Armor HUD toggles, a config entrypoint, a generic tile picker, Range Number options, WalksyLib 2.0.
- **1.5.0:** community translations, a **gradient accent colour**, **profile-switch keybinds** with a toast, a Mods sort control, the **Full Shadow** text option, a **guided HUD editor tour**, a Search keybind, Select/Deselect all, the public UI API, SliderBounds, gradient colours, EffectList, item stack icons and full-width options.
- **1.6.x:** Skia removed (own Compose renderer, big performance gains), server-locked waypoint options, an external HUD move detection API, SkyBlock compat dropped below 26.1.
- **1.7.0:** **PolyGlass themes (real frosted glass)**, **custom themes shared by code**, theme tints, a Sound Theme, **precision editing** (math-capable X/Y fields, Alt distances, gap labels, equal-spacing snapping, G grid), **Reduced Motion**, Changelog and Credits pages, underline text, the public component kit, `@Submenu`/`@Primary`, foldable sidebar sections, percentages for volumes, modifier-only keybinds acting on release, Settings/Display tabs in the HUD panel, and resize changing scale.
- **1.8.0:** **Quick Search** (`\`), per-profile mod toggles, Alt+Up/Down card reorder, select-all rows, delete-profile confirmation, a **keyboard map Keybinds page** (US, UK, AZERTY, QWERTZ, Dvorak, Colemak, auto-detected), a **shortcut sheet** in the editor, merging across colours, vanilla element outlines in the editor, the full UI kit, theme tokens, share codes, migrations, the HUD styles/borders/cloning/click regions API, **vanilla HUD hide/replace**, new events, one control style everywhere, 300 ms tooltips, dimmed disabled labels, and trimmed number zeros.
- **1.9.x:** moved to PolyCompose. **HUD groups** (move, scale and lock together; common settings across a multi-selection). Per-frame HUD performance work: cached lookups, text rebuilt only on change, events skipped when unused. A HUD viewport API. Overlap click cycling. A sidebar with fading edges.
- **1.10.0 (1 Dec):** Hotwire hot-reload support, **controller support** (Controlify), a pause menu button, the **reworked menu with a Ctrl+K command palette**, mod page header menus (copy, paste, reset settings), collapsible sections, **"differs from default" markers**, Mods category tabs with counts, filter and sort, a redesigned Profiles page (zip import, favourites, per-profile keybinds), the **HUD editor Island** (collapsible to a pill), Start in HUD Editor, Undo all, **per-HUD visibility keybinds (Held/Toggle/Quick Press)**, a single group background, **HUD presets**, collapsing HUDs, reset an accordion, real italic fonts, and same-frame keybinds. Plus a long list of robustness fixes: atomic saves, safe YAML, profile-name edge cases on Windows, HUD ID reuse, and partial downloads.
- **1.10.1-1.10.2:** click fixes for section edges and the Island, no stealing of window focus, and the logo staying clickable under overlapping HUDs.

---

## 4. Ideas for TurtMod (ranked, ideas only - no code copying)

1. **The "differs from default" marker on every option, with a per-option and per-section reset in a right-click menu.** It is cheap and makes 60 modules easier to scan. Capture code defaults *before* loading saved values so that reset is never a no-op.
2. **Per-HUD visibility keybind with Held, Toggle or Quick Press**, plus a global "hide all HUDs" key. A tap toggles and a hold longer than 300 ms acts as held. The key flips visibility without touching the saved setting, which suits PvP (hold Tab-style for a stats HUD).
3. **HUD background merging.** Touching HUDs within 2 px fuse into one rounded outline: shared edges lose their corners and steps between widths get concave corners. TurtMod's HUD stacks (CPS, FPS, ping, armor) would read as one clean panel. Show *why* two HUDs will not merge, and Ctrl-drag to pull one out.
4. **3x3 section-relative HUD positions plus a growth anchor**, so HUDs stay glued to the nearest edge on resize and grow away from it. When the editor snaps a HUD to a guide, keep that edge fixed on later size changes. This prevents drift.
5. **HUD-to-HUD anchoring (9 points to 9 points) with loop protection and "collapse when not shown"**, so dependent HUDs close the gap when, for example, a potion HUD is empty.
6. **HUD editor power tools:** marquee multi-select, a common-settings panel for the selection, copy/paste/duplicate, undo/redo plus "Undo all to the layout on open", Alt to measure distance, equal-spacing snap, G for a grid, arrow nudge 1/10 px, and an F1 shortcut sheet. TurtMod has an editor already; these are the highest-value additions.
7. **HUD groups and presets:** "add the PvP pack" adds several HUDs as one group with Arrange Horizontal/Vertical. Groups scale as one block about a pivot and stay against the nearest screen edge.
8. **A Ctrl+K command palette that searches modules, options, keybinds and pages from anywhere**, with typo tolerance as a setting and grouped results with keyboard hints. TurtMod has Ctrl+K search; add option-level deep links and a "Quick Search" key that opens only the search bar and expands into the menu.
9. **A keyboard-map Keybinds page:** hover a key to see what uses it and click to bind, with layouts (QWERTY, AZERTY, QWERTZ...) and conflicts highlighted. Also auto-unbind vanilla or other mods' keys that clash with TurtMod's menu key *once per keybind*, remembered across launches.
10. **Reduced Motion and Reduce Transparency preferences** that swap slide and scale animations for 150 ms fades and make panels solid. A cheap accessibility and low-end win that matches the user's "invisible perf" rule.
11. **Startup warm-up:** render a hidden frame or two of the main menu at load and pre-rasterise its glyphs and icons, so the first Right Shift press has no hitch. Optionally, record the classes loaded on first open into a list and preload them.
12. **Per-HUD draw caching:** record a HUD's draw and replay it while its inputs are unchanged, marking HUDs that change every frame as "volatile" and skipping the cache for them. Text HUDs rebuild their strings only when values change. This is the FPS-neutral HUD rendering the user wants.
13. **Toasts with actions, progress and history:** "Profile switched - Undo", "Update available - Open", a progress toast for skin uploads or media, a notification centre panel, pause on hover, and a maximum of 3 visible.
14. **Profiles done robustly:** zip export/import, clone, favourites, a **keybind per profile** with a confirmation toast, per-profile module toggles and HUD layouts, atomic file writes, and rejecting names that end in a dot or a space.
15. **Share codes for HUD layouts, themes and per-module settings** (`TURT1:` + Base64(GZIP(JSON))), with an applied/skipped report and size caps. Easy to paste in Discord.
16. **NumberField upgrades:** type math (`12*2`), drag-scrub on the label (Shift for x10), wheel stepping, a unit suffix ("ms", "%", "px"), and trailing zeros dropped.
17. **Interactive editor tour:** a few steps, including "try stacking two HUDs", replayable from the right-click menu. It helps new users find anchoring and merging.
18. **An extension point for the vanilla HUD:** hide, replace or intercept the crosshair, attack indicator, scoreboard, titles and action bar through owned claims that auto-release, and are dropped after 3 consecutive failures. That suits TurtMod's crosshair and F3 modules and makes them coexist safely.
19. **An options.txt safety net:** skip malformed lines instead of resetting everything, and keep unknown keys. The user plays an FPS modpack across versions, so this prevents lost settings.
20. **A pause-menu button and a controller-friendly radial quick menu** (a pie of favourite module toggles, number keys 1-9, Esc to cancel) as an optional fast toggle layer on a key. Clean, no gimmick, and it reuses the module toggles.

Lower-priority mentions: a sound theme and UI ambience (probably a gimmick for the user's taste), a CPU SVG rasteriser for toast icons, and community translations.

---

## 5. Complete file inventory (1074 files)

Each line gives the path, its size (L = lines for code, B = bytes otherwise) and what the file does. The list is grouped by module.

### root / build / CI / docs (73 files)

| Path | Size | What it does |
|---|---|---|
| `.gitattributes` | 838B | Git attributes (line endings / binary handling). |
| `.github/ISSUE_TEMPLATE/bug_report.yml` | 1440B | GitHub bug report form (versions, logs, repro steps). |
| `.github/ISSUE_TEMPLATE/config.yml` | 166B | Issue chooser config (links to Discord / disables blank issues). |
| `.github/ISSUE_TEMPLATE/feature_request.md` | 646B | Feature request issue template. |
| `.github/crowdin/build_distribution.py` | 4583B | CI script: builds the community-translations distribution (per-mod lang bundles + manifest) uploaded to translations.r2.polyfrost.org. |
| `.github/crowdin/extract_mod_sources.py` | 9149B | CI script: extracts en_us lang sources from many third-party mods so Crowdin can translate them. |
| `.github/dependabot.yml` | 515B | Dependabot update schedule for Gradle / Actions. |
| `.github/pull_request_template.md` | 408B | PR description template (what/why, checklist). |
| `.github/workflows/build.yml` | 4230B | CI: builds every Stonecutter node (1.8.9 + 1.21.1..26.3), runs tests/lint, uploads jars. |
| `.github/workflows/crowdin.yml` | 3600B | CI: syncs lang sources/translations with Crowdin and publishes the translation distribution. |
| `.gitignore` | 6765B | Git ignore rules. |
| `.pre-commit-config.yaml` | 196B | pre-commit hooks (formatting / header checks). |
| `CHANGELOG.md` | 57372B | Keep-a-Changelog history 1.0.0-beta.1 .. 1.10.2 (summarised below). |
| `CODE_OF_CONDUCT.md` | 2795B | Contributor code of conduct. |
| `CONTRIBUTING.md` | 2963B | Dev setup (IntelliJ, JDKs, Loom runs, microsoftLogin task) + Conventional Commits rules. |
| `FILEHEADER` | 1140B | License header template stamped on every source file. |
| `LICENSE` | 49790B | LGPL-3.0 + GPL-3.0 text + 'Additional Terms Applicable to OneConfig'. |
| `README.md` | 3857B | Project overview: one settings screen for all mods, HUD editor, profiles; 1.8.9 Ornithe + 1.21.1-26.3 Fabric; needs PolyCompose. |
| `SECURITY.md` | 893B | Security disclosure policy. |
| `build.gradle.kts` | 39L | Root build script: applies buildSrc plugins, wires modules + minecraft nodes. |
| `buildSrc/README.md` | 312B | Explains buildSrc dependency helper. |
| `buildSrc/build.gradle.kts` | 102L | buildSrc's own build (Kotlin DSL plugins, ASM for relocation). |
| `buildSrc/settings.gradle.kts` | 15L | buildSrc settings (version catalog import). |
| `buildSrc/src/main/kotlin/OneConfigBridgePlugin.kt` | 29L | Gradle plugin: wires the module 'bridge' service interfaces to their per-version implementations. |
| `buildSrc/src/main/kotlin/OneConfigDistributionPlugin.kt` | 136L | Gradle plugin: builds the shipped dist jar (bundling modules, relocations, metadata, publish tasks). |
| `buildSrc/src/main/kotlin/OneConfigFabricPlugin.kt` | 69L | Gradle plugin: Fabric Loom setup per Minecraft node (mappings, run configs, dependency injection). |
| `buildSrc/src/main/kotlin/OneConfigLintPlugin.kt` | 49L | Gradle plugin: checkstyle/detekt + API dump (binary-compat) lint wiring. |
| `buildSrc/src/main/kotlin/OneConfigSetupPlugin.kt` | 475L | Gradle plugin (475 lines): common project setup - Kotlin/Java toolchains, repositories, publishing, test config, version catalogs per node. |
| `buildSrc/src/main/kotlin/gg/essential/gradle/util/RelocationTransform.kt` | 182L | Essential-derived Gradle artifact transform that relocates packages inside dependency jars. |
| `buildSrc/src/main/kotlin/gg/essential/gradle/util/prebundle.kt` | 127L | Essential-derived helper that pre-bundles (shades) deps into a jar before remapping. |
| `buildSrc/src/main/kotlin/gg/essential/gradle/util/relocate/KotlinClassMetadataRemappingAnnotationVisitor.kt` | 142L | ASM visitor rewriting Kotlin @Metadata strings during relocation. |
| `buildSrc/src/main/kotlin/gg/essential/gradle/util/relocate/KotlinClassRemapper.kt` | 184L | ASM remapper aware of Kotlin metadata for relocation. |
| `buildSrc/src/main/kotlin/gg/essential/gradle/util/relocate/KotlinMetadataRemappingClassVisitor.kt` | 64L | ASM class visitor applying Kotlin-metadata-aware remapping. |
| `buildSrc/src/main/kotlin/gg/essential/gradle/util/utils.kt` | 35L | Small Gradle utils used by relocation helpers. |
| `buildSrc/src/main/kotlin/root.kt` | 64L | Root-project helpers (forwarding version catalog per node, shared props). |
| `config/checkstyle/checkstyle.xml` | 1613B | Checkstyle rules for Java sources. |
| `config/detekt/detekt.yml` | 829B | Detekt rules for Kotlin sources. |
| `crowdin.yml` | 397B | Crowdin project mapping (source en_us.json -> translation paths). |
| `gradle.properties` | 145B | Gradle flags (config cache, 4 GB heap), group org.polyfrost.oneconfig, version 1.10.2. |
| `gradle/common/1.21.1.versions.toml` | 221B | Common (all loaders) dependency versions for MC 1.21.1 node (compat libs like ResourcefulConfig). |
| `gradle/common/1.21.10.versions.toml` | 222B | Common (all loaders) dependency versions for MC 1.21.10 node (compat libs like ResourcefulConfig). |
| `gradle/common/1.21.11.versions.toml` | 223B | Common (all loaders) dependency versions for MC 1.21.11 node (compat libs like ResourcefulConfig). |
| `gradle/common/1.21.4.versions.toml` | 222B | Common (all loaders) dependency versions for MC 1.21.4 node (compat libs like ResourcefulConfig). |
| `gradle/common/1.21.5.versions.toml` | 222B | Common (all loaders) dependency versions for MC 1.21.5 node (compat libs like ResourcefulConfig). |
| `gradle/common/1.21.8.versions.toml` | 222B | Common (all loaders) dependency versions for MC 1.21.8 node (compat libs like ResourcefulConfig). |
| `gradle/common/1.8.9.versions.toml` | 31B | Common (all loaders) dependency versions for MC 1.8.9 node (compat libs like ResourcefulConfig). |
| `gradle/common/26.1.versions.toml` | 242B | Common (all loaders) dependency versions for MC 26.1 node (compat libs like ResourcefulConfig). |
| `gradle/common/26.2.versions.toml` | 268B | Common (all loaders) dependency versions for MC 26.2 node (compat libs like ResourcefulConfig). |
| `gradle/common/26.3.versions.toml` | 80B | Common (all loaders) dependency versions for MC 26.3 node (compat libs like ResourcefulConfig). |
| `gradle/fabric.versions.toml` | 612B | Version catalog shared by all Fabric nodes (Fabric API, loader, Kotlin adapter, PolyCompose...). |
| `gradle/fabric/1.21.1.versions.toml` | 372B | Fabric-specific dependency versions for MC 1.21.1 node (Mod Menu, YACL, Dandelion, VulkanMod...). |
| `gradle/fabric/1.21.10.versions.toml` | 377B | Fabric-specific dependency versions for MC 1.21.10 node (Mod Menu, YACL, Dandelion, VulkanMod...). |
| `gradle/fabric/1.21.11.versions.toml` | 514B | Fabric-specific dependency versions for MC 1.21.11 node (Mod Menu, YACL, Dandelion, VulkanMod...). |
| `gradle/fabric/1.21.4.versions.toml` | 372B | Fabric-specific dependency versions for MC 1.21.4 node (Mod Menu, YACL, Dandelion, VulkanMod...). |
| `gradle/fabric/1.21.5.versions.toml` | 377B | Fabric-specific dependency versions for MC 1.21.5 node (Mod Menu, YACL, Dandelion, VulkanMod...). |
| `gradle/fabric/1.21.8.versions.toml` | 275B | Fabric-specific dependency versions for MC 1.21.8 node (Mod Menu, YACL, Dandelion, VulkanMod...). |
| `gradle/fabric/26.1.versions.toml` | 1206B | Fabric-specific dependency versions for MC 26.1 node (Mod Menu, YACL, Dandelion, VulkanMod...). |
| `gradle/fabric/26.2.versions.toml` | 1073B | Fabric-specific dependency versions for MC 26.2 node (Mod Menu, YACL, Dandelion, VulkanMod...). |
| `gradle/fabric/26.3.versions.toml` | 594B | Fabric-specific dependency versions for MC 26.3 node (Mod Menu, YACL, Dandelion, VulkanMod...). |
| `gradle/libs.versions.toml` | 8233B | Main version catalog (Kotlin, NightConfig, MixinExtras, LWJGL, test libs...). |
| `gradle/ornithe.versions.toml` | 337B | Version catalog shared by Ornithe (1.8.9) nodes (OSL etc.). |
| `gradle/ornithe/1.8.9.versions.toml` | 238B | 1.8.9 Ornithe-specific dependency versions. |
| `gradle/wrapper/gradle-wrapper.jar` | 49154B | Gradle wrapper binary. |
| `gradle/wrapper/gradle-wrapper.properties` | 281B | Gradle wrapper distribution URL/version. |
| `gradlew` | 8656B | Gradle wrapper launcher (POSIX). |
| `gradlew.bat` | 4888B | Gradle wrapper launcher (Windows). |
| `mappings/feather-overrides.tiny` | 3306B | Tiny mapping overrides for Ornithe's Feather mappings on 1.8.9. |
| `settings.gradle.kts` | 131L | Includes modules and declares Stonecutter nodes: Fabric 26.3/26.2/26.1/1.21.11/1.21.10/1.21.8/1.21.5/1.21.4/1.21.1 + Ornithe 1.8.9; picks fabric vs fabric.obf buildscript by version. |
| `sounds/ambient/lullaby.ogg` | 3341758B | Source ambience loop (not in jar; downloaded at runtime via ExternalSounds). |
| `sounds/ambient/moog_1.ogg` | 2828698B | Source ambience loop variant 1 (downloaded at runtime). |
| `sounds/ambient/moog_2.ogg` | 3011389B | Source ambience loop variant 2 (downloaded at runtime). |
| `sounds/ambient/trees.ogg` | 3252543B | Source nature ambience loop (downloaded at runtime). |
| `sounds/ui/pad_loop.ogg` | 726131B | Source UI pad loop for menu ambience (downloaded at runtime). |

### modules/ (shared files) (3 files)

| Path | Size | What it does |
|---|---|---|
| `modules/.editorconfig` | 184B | Editor formatting rules for modules. |
| `modules/README.md` | 1512B | Module overview: config, config-impl, events, hud, mod-toggles, ui, utils; decoupled design. |
| `modules/root.gradle.kts` | 217L | Shared build logic applied to every library module. |

### modules/config (20 files)

| Path | Size | What it does |
|---|---|---|
| `modules/config/README.md` | 1866B | Explains tree-based config: collect / backend / serialize, tree merging, metadata enrichment. |
| `modules/config/api/config.api` | 19318B | Binary-compatibility API dump of the config module. |
| `modules/config/build.gradle.kts` | 28L | Build for the config API module (depends on utils). |
| `modules/config/src/main/java/org/polyfrost/oneconfig/api/config/v1/Node.java` | 223L | Base of Tree/Property: id, title, description, metadata map, string validation helpers. |
| `modules/config/src/main/java/org/polyfrost/oneconfig/api/config/v1/Property.java` | 636L | A config value node: backing field/getter, type, callbacks, display state (Display + listeners), immutability, value set with in-place complex mutation. |
| `modules/config/src/main/java/org/polyfrost/oneconfig/api/config/v1/Tree.java` | 419L | Tree of Nodes (properties + subtrees): get/put/compare, overwrite/merge from stored tree with per-option resilience. |
| `modules/config/src/main/java/org/polyfrost/oneconfig/api/config/v1/backend/Backend.java` | 404L | Abstract storage of trees: register/load/save/flush, lastSaveFailure(), RegistrationResult, save error reporting. |
| `modules/config/src/main/java/org/polyfrost/oneconfig/api/config/v1/collect/PropertyCollector.java` | 53L | Functional interface turning an object into a Tree that writes back to the object. |
| `modules/config/src/main/java/org/polyfrost/oneconfig/api/config/v1/exceptions/SerializationException.java` | 37L | Exception for (de)serialization failures. |
| `modules/config/src/main/java/org/polyfrost/oneconfig/api/config/v1/serialize/ObjectSerializer.java` | 505L | Reflective object<->map serializer (skips synthetic/transient/static), adapters, enums, arrays. |
| `modules/config/src/main/java/org/polyfrost/oneconfig/api/config/v1/serialize/Serializer.java` | 71L | Interface: Tree <-> format type T (file text etc.). |
| `modules/config/src/main/java/org/polyfrost/oneconfig/api/config/v1/serialize/adapter/Adapter.java` | 97L | Custom type adapter API to make serialized objects readable. |
| `modules/config/src/main/java/org/polyfrost/oneconfig/api/config/v1/serialize/adapter/ComplexAdapter.java` | 11L | Marker adapter variant for complex (non-simple) values. |
| `modules/config/src/main/java/org/polyfrost/oneconfig/api/config/v1/serialize/adapter/impl/ColorAdapter.java` | 56L | Bundled adapter: java.awt.Color <-> readable value. |
| `modules/config/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/MetaKeys.kt` | 95L | Typed metadata keys (MetaKey<T>, MetaKeys.TITLE ...) read via node[MetaKeys.X]. |
| `modules/config/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/Properties.kt` | 110L | Factory functions for Property (field-backed, getter/setter, simple, functional). |
| `modules/config/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/extensions.kt` | 6L | Tiny Kotlin inline helpers for config nodes. |
| `modules/config/src/test/java/org/polyfrost/oneconfig/api/config/v1/ObjectSerializerTest.java` | 324L | Unit test: ObjectSerializer behaviour. |
| `modules/config/src/test/java/org/polyfrost/oneconfig/api/config/v1/TreeLoadFromTest.java` | 74L | Unit test: TreeLoadFrom behaviour. Migrating with Config.loadFrom must load every option once, even when IDs repeat in different accordions. |
| `modules/config/src/test/java/org/polyfrost/oneconfig/api/config/v1/TreeOverwriteResilienceTest.java` | 115L | Unit test: TreeOverwriteResilience behaviour. Regression tests for issue #706 <br> A single incompatible stored value must reset only that one option to its default rather than aborting the load o. |

### modules/config-impl (101 files)

| Path | Size | What it does |
|---|---|---|
| `modules/config-impl/.gitignore` | 32B | Ignore test output folders. |
| `modules/config-impl/README.md` | 1696B | Default config impl: files via NightConfig (json/yaml/toml), profiles, visualizers, @ItemList docs. |
| `modules/config-impl/api/config-impl.api` | 122143B | API dump of config-impl (122 KB - very large public surface). |
| `modules/config-impl/build.gradle.kts` | 38L | Build for config-impl (NightConfig, ui, utils, j21Tests source set). |
| `modules/config-impl/config-to-migrate-for-test/test_migration_mod.json` | 38B | Fixture: old-format mod config used by migration tests. |
| `modules/config-impl/src/j21Tests/kotlin/org/polyfrost/oneconfig/api/config/v1/KtConfigProfileRebindTest.kt` | 104L | Unit test: KtConfigProfileRebind behaviour. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/CompatSnapshotStore.java` | 422L | Persists per-profile snapshots of third-party (compat) mod option values; async flush via scheduled executor; atomic writes. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/CompatSnapshots.java` | 658L | Makes profiles work for non-OneConfig mods: captures/applies their option values per profile, live-value scopes so masked values are never saved as user's. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/Config.java` | 638L | Base class for annotation configs: id, title, icon, category (COMBAT/QOL/HYPIXEL/OTHER/PERFORMANCE/VISUALS/HUD/UTILITY), dependencies, callbacks, migrations, loadFrom, captured defaults. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/ConfigEntrypoint.java` | 79L | oneconfig:config entrypoint letting a mod supply its own OneConfig layout instead of screen extraction. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/ConfigManager.java` | 1635L | Central manager (1635 lines): config/oneconfig/backup managers, profiles dir, profile switch/rename/clone/delete/export(zip)/import with lifecycle lock + 30 s budget, listeners, Hotwire rebinding. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/SliderBounds.java` | 11L | Lets sliders change min/max at runtime. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/ValueFormatter.java` | 39L | Formats numeric option values for display (plain number while editing). |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Accordion.java` | 83L | Option annotation @Accordion. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Button.java` | 87L | Option annotation @Button. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Checkbox.java` | 83L | Option annotation @Checkbox. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Color.java` | 89L | Option annotation @Color. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/ColorList.java` | 108L | Option annotation @ColorList. Renders a user-editable list of colors with each row opening the usual color picker <p> The annotated field must be {@code int[]} or a {@code List<Integer>} of packed ARG |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/DependsOn.java` | 51L | Option annotation @DependsOn. Annotation used to specify conditions for this property <br> Apply this annotation to a field or button method <br> The value contains an array of strings with each strin |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/DraggableList.java` | 110L | Option annotation @DraggableList. Renders a reorderable list <p> The annotated field must be {@code String[]} <p> When {@code checkable = false} which is the default the property value is the full ordered |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Dropdown.java` | 94L | Option annotation @Dropdown. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/EffectList.java` | 73L | Option annotation @EffectList. Renders a searchable selector for status effects (potion effects) <p> The annotated field must be a {@code String[]} or {@code List<String>} containing namespaced effect |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/File.java` | 119L | Option annotation @File. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/FileList.java` | 130L | Option annotation @FileList. Renders a user-editable list of file (or directory) pickers <p> The annotated field must be {@code String[]} or a {@code List<String>} with each entry holding one path <p |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Include.java` | 35L | Marks a field to be saved but not shown in the UI. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Info.java` | 88L | Option annotation @Info. Title for the info block which due to Java annotation limitations is replaced with the actual type name when left unchanged |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/ItemList.java` | 103L | Option annotation @ItemList. Renders a searchable selector for Minecraft items <p> The annotated field must be a {@code String[]} or {@code List<String>} containing namespaced item registry IDs for e |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Keybind.java` | 85L | Option annotation @Keybind. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/MasterToggle.java` | 43L | Option annotation @MasterToggle. Makes a boolean field the switch that turns the whole mod on and off <br> The mod's card shows the switch. The field is saved with the config but never appears on the con |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/MultiSelectDropdown.java` | 106L | Option annotation @MultiSelectDropdown. Renders a dropdown that opens a selectable list <p> When {@code checkable = true} which is the default multiple items can be selected and the annotated field must be {@co |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Number.java` | 114L | Option annotation @Number. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/NumberList.java` | 113L | Option annotation @NumberList. Renders a user-editable list of numbers with each row being a number input with stepper arrows <p> The annotated field must be a numeric array such as {@code int[]} or {@ |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Option.java` | 41L | Meta-annotation marking option annotations (title, description, category...). |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/PreviousNames.java` | 45L | Option annotation @PreviousNames. Annotation used to specify previous names that this option was called before so that when the user updates their mod their config will be kept intact <br> The format is { |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Primary.java` | 40L | Option annotation @Primary. Shows the option on the header row of the accordion or submenu holding it instead of in its body <br> Works alongside any option annotation including {@link Button} metho |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/RadioButton.java` | 94L | Option annotation @RadioButton. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/RangeNumber.java` | 69L | Option annotation @RangeNumber. A start and end pair within {@link #min()} and {@link #max()} edited with two number inputs <br> This is {@link RangeSlider} without the track so it suits ranges too wide |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/RangeNumberList.java` | 78L | Option annotation @RangeNumberList. Renders a user-editable list of ranges with each row being a pair of number inputs <p> The annotated field must be a flat numeric array such as {@code int[]} or {@code fl |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/RangeSlider.java` | 69L | Option annotation @RangeSlider. A slider with two handles selecting a start and end pair within {@link #min()} and {@link #max()} <br> The annotated field holds both ends together as a two-element numer |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/RangeSliderList.java` | 81L | Option annotation @RangeSliderList. Renders a user-editable list of ranges with each row being a two-handle slider with a value field for each end <p> The annotated field must be a flat numeric array such a |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Slider.java` | 96L | Option annotation @Slider. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/SliderList.java` | 109L | Option annotation @SliderList. Renders a user-editable list of numbers with each row being a slider with a value field beside it <p> The annotated field must be a numeric array such as {@code int[]} or |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Submenu.java` | 47L | Option annotation @Submenu. Opens the options of the class on a page of their own from a row styled like an accordion |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Switch.java` | 83L | Option annotation @Switch. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/Text.java` | 102L | Option annotation @Text. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/TextList.java` | 115L | Option annotation @TextList. Renders a user-editable list of text inputs <p> The annotated field must be {@code String[]} <p> Unlike {@link DraggableList} the entries are not a fixed set <p> The user |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/annotations/TranslatedDefault.java` | 14L | Marks a default value that is a translation key resolved at load. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/backend/impl/FileBackend.java` | 337L | File backend: scans a directory, builds trees from files, file watcher for external edits, atomic save. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/collect/impl/DeclarationOrder.java` | 116L | Restores source declaration order of inner classes (reflection returns them reversed) via first line numbers. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/collect/impl/OneConfigCollector.java` | 373L | Annotation collector: @Option fields/@Button methods/inner classes -> Tree with visualizer metadata. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/collect/impl/ReflectiveCollector.java` | 96L | Base reflective collector walking fields/methods/inner classes. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/internal/AtomicFiles.java` | 70L | Atomic file replace via unique sibling temp file + move. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/serialize/adapter/impl/OneConfigKeybindAdapter.java` | 164L | Serializes OneConfigKeybind as stable key names (key.keyboard.*), keeps unresolvable keys across versions. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/serialize/adapter/impl/PolyColorAdapter.java` | 112L | Serializes PolyColor (ARGB, chroma flag+speed, gradient) to readable JSON. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/serialize/impl/FileSerializer.java` | 33L | Serializer contract for file-extension based formats. |
| `modules/config-impl/src/main/java/org/polyfrost/oneconfig/api/config/v1/serialize/impl/NightConfigSerializer.java` | 184L | NightConfig-backed serializer for .json/.yaml/.toml with safe YAML (no arbitrary objects) and concurrency guards. |
| `modules/config-impl/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/Dependencies.kt` | 104L | Kotlin API for self-updating option dependencies (show/enable conditions that re-evaluate on change). |
| `modules/config-impl/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/KtConfig.kt` | 1421L | Kotlin delegate config (by switch()/slider()/...), groups, transformed/observable properties, masterToggle(). |
| `modules/config-impl/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/PolyColors.kt` | 59L | PolyColor JSON helpers. |
| `modules/config-impl/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/ShareCodes.kt` | 315L | Share codes: Tree -> prefix + Base64(GZIP(minimal JSON)); apply with Success(applied, skipped)/WrongPrefix/Corrupt; 4 MB payload cap. |
| `modules/config-impl/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/TreeBuilders.kt` | 221L | Annotation-free tree DSL: Tree.switch/slider/dropdown/color/button/text/keybind/hidden/group (with group enable toggle). |
| `modules/config-impl/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/TreeObjects.kt` | 58L | Trees object helpers for building/looking up trees. |
| `modules/config-impl/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/Visualizer.kt` | 227L | Visualizer interface + built-ins (Button, Color, Dropdown, Keybind, Info, Slider, ItemList, ...) turning a Property into a composable. |
| `modules/config-impl/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/dsl/ConfigDSL.kt` | 491L | Experimental Kotlin/Java DSL to build config trees (IntProp, FloatProp, ColorProp, RunnableProp...). |
| `modules/config-impl/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/dsl/tree_extensions.kt` | 41L | Tree extension flags (e.g. transient tree shown but never saved). |
| `modules/config-impl/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/internal/ConfigVisualizer.kt` | 34L | Internal key/constants mapping options to their visualizer. |
| `modules/config-impl/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/migrate/ConfigMigrations.kt` | 179L | Per-profile one-shot config migrations with a store file (oneconfig-migrations.json), gates and 30 s retry. |
| `modules/config-impl/src/main/kotlin/org/polyfrost/oneconfig/api/config/v1/migrate/MigrationScope.kt` | 179L | DSL scope handed to migrations: read old files/JSON, rename/move values. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/CompatBackendPersistenceTest.java` | 63L | Unit test: CompatBackendPersistence behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/CompatSnapshotStoreTest.java` | 289L | Unit test: CompatSnapshotStore behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/CompatSnapshotsTest.java` | 240L | Unit test: CompatSnapshots behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/CompatTreeRebuildTest.java` | 100L | Unit test: CompatTreeRebuild behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/ConfigResetOnCorruptTest.java` | 226L | Unit test: ConfigResetOnCorrupt behaviour. Regression test for issue #706 where loading a corrupt on-disk value through {@link Config#initialize} crashed instead of resetting only the offending. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/ConstructorSetupDeferralTest.java` | 57L | Unit test: ConstructorSetupDeferral behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/CopyDefaultTest.java` | 105L | Unit test: CopyDefault behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/CorruptOptionLoadTest.java` | 158L | Unit test: CorruptOptionLoad behaviour. Regression test for issue #706 where an incompatible value stored where a {@link PolyColor} is expected used to crash the whole config load. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/DetachedRebindTest.java` | 348L | Unit test: DetachedRebind behaviour. What {@link ConfigManager#rebindDetached()} has to repair after Hotwire turned a mod off and on again: Hotwire takes the mod's config and trees out of. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/EffectListTest.java` | 111L | Unit test: EffectList behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/ItemListTest.java` | 119L | Unit test: ItemList behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/LateConfigSetupTest.java` | 46L | Unit test: LateConfigSetup behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/MainTest.java` | 55L | Unit test: Main behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/MasterToggleTest.java` | 180L | Unit test: MasterToggle behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/OneConfigKeybindAdapterTest.java` | 148L | Unit test: OneConfigKeybindAdapter behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/ProfileManagerTest.java` | 983L | Unit test: ProfileManager behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/RangeOptionsTest.java` | 151L | Unit test: RangeOptions behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/SharedColorDefaultTest.java` | 84L | Unit test: SharedColorDefault behaviour. {@code Property.Field#set0} mutates complex values in place so using the same PolyColor constant as the default of several options must not make a cha. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/TestConfig.java` | 139L | Unit test: Config behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/TomlMixedNumberArrayTest.java` | 59L | Unit test: TomlMixedNumberArray behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/Util.java` | 37L | Unit test: Util behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/ValueFormatterTest.java` | 53L | Unit test: ValueFormatter behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/backend/ConcurrentSaveTest.java` | 84L | Unit test: ConcurrentSave behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/backend/WatcherUpdateThreadTest.java` | 257L | Unit test: WatcherUpdateThread behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/backend/impl/file/FileBackendTest.java` | 128L | Unit test: FileBackend behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/serialize/adapter/impl/PolyColorAdapterTest.java` | 76L | Unit test: PolyColorAdapter behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/serialize/impl/NightConfigConcurrencyTest.java` | 95L | Unit test: NightConfigConcurrency behaviour. |
| `modules/config-impl/src/test/java/org/polyfrost/oneconfig/api/config/v1/serialize/impl/NightConfigYamlTest.java` | 78L | Unit test: NightConfigYaml behaviour. |
| `modules/config-impl/src/test/kotlin/org/polyfrost/oneconfig/api/config/v1/DetachedKtConfig.kt` | 31L | Unit test: DetachedKtConfig behaviour. |
| `modules/config-impl/src/test/kotlin/org/polyfrost/oneconfig/api/config/v1/KtApiParityTest.kt` | 142L | Unit test: KtApiParity behaviour. |
| `modules/config-impl/src/test/kotlin/org/polyfrost/oneconfig/api/config/v1/KtConfigTest.kt` | 47L | Unit test: KtConfig behaviour. |
| `modules/config-impl/src/test/kotlin/org/polyfrost/oneconfig/api/config/v1/ShareCodeClassNamesTest.kt` | 95L | Unit test: ShareCodeClassNames behaviour. Share codes while classes go by other names than the ones they are saved under, as those of a mod do that Hotwire runs as a copy. |
| `modules/config-impl/src/test/resources/META-INF/services/org.polyfrost.oneconfig.api.platform.v1.ScreenPlatform` | 91B | ServiceLoader binding for ScreenPlatform (interface -> per-version impl or test fake). |

### modules/events (43 files)

| Path | Size | What it does |
|---|---|---|
| `modules/events/README.md` | 1312B | EventHandler/EventManager docs, annotation vs lambda handlers, concrete-type rule. |
| `modules/events/api/events.api` | 18824B | API dump of events module. |
| `modules/events/build.gradle.kts` | 31L | Build for events module. |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/EventDelay.java` | 85L | Run a consumer after N polls of an event (tick delays). |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/EventException.java` | 48L | Exception that crashes the game deliberately from an event. |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/EventManager.java` | 293L | Singleton event bus: register/unregister handlers, post, concurrency-safe registration, priority ordering. |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/AttackEntityEvent.java` | 24L | Fired when the player attacks an entity (entity as Object for multi-version). |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/BlockUpdateEvent.java` | 24L | Fired on client block update packets. |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/ChatEvent.java` | 68L | Chat Send/Receive events, cancellable, message editable (Component). |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/Event.java` | 33L | Base Event + Cancellable interface. |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/FramebufferRenderEvent.java` | 43L | Start/End of framebuffer rendering each frame. |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/HudEvent.java` | 31L | HUD-related events (Tab list shown, Debug/F3 open). |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/HypixelLocationEvent.java` | 50L | Event class HypixelLocationEvent. Event that is fired when the player's location is changed |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/InitializationEvent.java` | 37L | Event class InitializationEvent. Called when the game is fully initialized |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/JvmShutdownEvent.java` | 46L | Event class JvmShutdownEvent. Called when the JVM is shutting down <br> This is called in a {@link Runtime#addShutdownHook(Thread) shutdown hook} @see ShutdownEvent |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/KeyInputEvent.java` | 74L | Event class KeyInputEvent. Raw key event dispatched by the Minecraft instance |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/MainMenuFpsEvent.java` | 57L | Lets mods change/inspect main-menu frame limit (sampling). |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/MouseInputEvent.java` | 87L | Event class MouseInputEvent. {@link #RELEASED} or {@link #PRESSED}. |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/PacketEvent.java` | 34L | Event class PacketEvent. This is a Duck method because Minecraft versions differ <br> It returns the {@code Packet} of the running Minecraft version |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/PlaceBlockEvent.java` | 38L | Fired when the player places a block. |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/PlayerInteractEvent.java` | 39L | Left/right interact actions with type (block/entity/air). |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/PlayerTurnEvent.java` | 30L | Fired on mouse look (yaw/pitch deltas) - cancellable. |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/RenderLivingEvent.java` | 49L | Pre/Post living entity render with position and partial ticks. |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/ResizeEvent.java` | 44L | Window resize event. |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/ResourceFinishedLoading.java` | 8L | Fired after a resource reload completes. |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/ScreenOpenEvent.java` | 58L | Event class ScreenOpenEvent. Called when a screen is opened or closed <br> When the screen is closed {@link ScreenOpenEvent#screen} will be null |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/ServerJoinEvent.java` | 36L | Event class ServerJoinEvent. Called when the client successfully logs into a server |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/ShutdownEvent.java` | 45L | Event class ShutdownEvent. Called when the game is shutting down <br> This is called even when the game crashes as long as it was initialized in the first place <br> Use it to d |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/SoundPlayedEvent.java` | 33L | Fired when a sound plays; replaceable sound. |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/TickEvent.java` | 44L | TickEvent.Start / TickEvent.End (parent never posted). |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/WindowFocusEvent.java` | 48L | Event class WindowFocusEvent. Events relating to window focus |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/events/WorldEvent.java` | 34L | Event class WorldEvent. This is a Duck method because Minecraft versions differ <br> It returns the client world of the running Minecraft version ({@code ClientLevel} in Moja |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/internal/EventClassValidator.java` | 75L | Validates that a class handlers are registered for is a concrete event type that can actually be posted. Abstract parent types such as {@code TickEvent} are never posted directly, so handlers for them |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/invoke/EventCollector.java` | 37L | Take an object and collect any valid event handlers that may exist inside the object @return a list of handlers or null if the object cannot be collected by this collector |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/invoke/EventHandler.java` | 171L | Class which represents an event handler @param <E> The event type @see #of(Class, Consumer) |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/invoke/impl/AnnotationEventMapper.java` | 112L | Collects @Subscribe methods and invokes via MethodHandles. |
| `modules/events/src/main/java/org/polyfrost/oneconfig/api/event/v1/invoke/impl/Subscribe.java` | 55L | Annotate a method as a subscriber to an event <br> The method should take one parameter which extends {@link Event} and return void @apiNote This mechanism should be replaced with the lambda-style for |
| `modules/events/src/main/kotlin/org/polyfrost/oneconfig/api/event/v1/extensions.kt` | 209L | Kotlin specific API for registering event handlers Intended usage ``` eventHandler { event: KeyInputEvent -> println("Key event: $event") } ``` |
| `modules/events/src/test/java/org/polyfrost/oneconfig/api/event/v1/EventClassValidationTest.java` | 101L | Unit test: EventClassValidation behaviour. |
| `modules/events/src/test/java/org/polyfrost/oneconfig/api/event/v1/EventDelayTest.java` | 47L | Unit test: EventDelay behaviour. |
| `modules/events/src/test/java/org/polyfrost/oneconfig/api/event/v1/EventRegisterConcurrencyTest.java` | 117L | Unit test: EventRegisterConcurrency behaviour. |
| `modules/events/src/test/java/org/polyfrost/oneconfig/api/event/v1/TestCompatibilityPlatform.java` | 67L | Unit test: CompatibilityPlatform behaviour. |
| `modules/events/src/test/resources/META-INF/services/org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform` | 64B | ServiceLoader binding for CompatibilityPlatform (interface -> per-version impl or test fake). |

### modules/hud (41 files)

| Path | Size | What it does |
|---|---|---|
| `modules/hud/.gitignore` | 21B | Ignore test output. |
| `modules/hud/README.md` | 1347B | HUD system overview (user-customisable HUDs w/o dev code, LegacyHud). |
| `modules/hud/api/hud.api` | 48404B | API dump of hud module. |
| `modules/hud/build.gradle.kts` | 39L | Build for hud module. |
| `modules/hud/src/main/java/org/polyfrost/oneconfig/api/hud/v1/events/HudEditorToggleEvent.java` | 22L | Event fired when the HUD editor opens/closes. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/ExternalPlacement.kt` | 40L | Reports another mod moving/scaling a HUD so the editor can explain it. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/Hud.kt` | 2523L | Core Hud base class (2523 lines) - see notes. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/HudBackgroundMerge.kt` | 832L | Fuses touching HUD backgrounds into one outlined shape - see notes. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/HudClickRegions.kt` | 431L | Clickable regions inside HUDs (pointer + button routing while chat/screens open), regions expire after 250 ms / 2 updates. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/HudCloning.kt` | 369L | Deep-copies HUD option values for duplicate/paste via cached reflective field lists (max nested depth 4). |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/HudColors.kt` | 18L | PolyColor <-> Compose Color conversion helpers. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/HudGroups.kt` | 976L | Nested HUD groups, group scaling, presets - see notes. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/HudIcons.kt` | 80L | Rasterises built-in SVG icons (pixel variants under Minecraft theme) for HUDs, max 2048 px. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/HudManager.kt` | 2335L | HUD registry/renderer/editor state (2335 lines) - see notes. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/HudPresets.kt` | 89L | HudPreset / HudPresetLayout / HudPresetArrangement / HudPresetAction types. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/HudPreview.kt` | 37L | HeldPreviews: freezes preview values per HUD per preview session so example content doesn't flicker. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/HudResize.kt` | 15L | Which axes the editor's corner handles may resize (Both/Horizontal/...). |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/HudStyle.kt` | 162L | HudStyle data class (font, colours, shadow, bg, border, radius, padding, scale, text style) + HudStyles per-mod default style applied to all HUDs of a mod. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/HudSuppression.kt` | 9L | Hud.suppress(otherHudId, reason): one HUD hides another while it is active. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/HudText.kt` | 377L | Styled text runs (TextRun) layout/render for HUDs: Minecraft font or Poppins 8px, legacy section-sign codes, line gap 2. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/HudViewport.kt` | 43L | Draw HUDs into a sub-rectangle of the window (replay editors etc.). |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/LegacyHudMarker.kt` | 7L | Internal marker for legacy (vanilla-rendered) HUDs. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/OneConfigHudCompat.kt` | 299L | Wrapper base turning other mods' HUD elements (compat) into OneConfig Huds with their own position storage. |
| `modules/hud/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/TextHud.kt` | 471L | Text HUD base: prefix/value/suffix, brackets, cached text rebuild only on change, Simple and DateTime variants. |
| `modules/hud/src/main/resources/assets/oneconfig/hud/align/background.svg` | 2288B | HUD editor alignment widget background art. |
| `modules/hud/src/main/resources/assets/oneconfig/hud/align/circle.svg` | 137B | HUD editor alignment dot. |
| `modules/hud/src/main/resources/assets/oneconfig/hud/en_default.lang` | 1999B | Default English strings for HUD module. |
| `modules/hud/src/main/resources/assets/oneconfig/hud/selector_curve.svg` | 182B | Curve graphic used by the HUD anchor/selector UI. |
| `modules/hud/src/test/java/org/polyfrost/oneconfig/api/hud/v1/HudBackgroundMergeTest.java` | 152L | Unit test: HudBackgroundMerge behaviour. |
| `modules/hud/src/test/java/org/polyfrost/oneconfig/api/hud/v1/HudCompatRegressionTest.java` | 135L | Unit test: HudCompatRegression behaviour. |
| `modules/hud/src/test/java/org/polyfrost/oneconfig/api/hud/v1/HudCompatRestartTest.java` | 183L | Unit test: HudCompatRestart behaviour. |
| `modules/hud/src/test/java/org/polyfrost/oneconfig/api/hud/v1/HudDeletionPersistenceTest.java` | 331L | Unit test: HudDeletionPersistence behaviour. Simulates a game restart by dropping everything HudManager holds in memory so the next initialize() sees only what was persisted to disk. |
| `modules/hud/src/test/java/org/polyfrost/oneconfig/api/hud/v1/HudExternalPlacementTest.java` | 32L | Unit test: HudExternalPlacement behaviour. |
| `modules/hud/src/test/java/org/polyfrost/oneconfig/api/hud/v1/HudFrameCacheTest.java` | 543L | Unit test: HudFrameCache behaviour. |
| `modules/hud/src/test/java/org/polyfrost/oneconfig/api/hud/v1/HudGroupsTest.java` | 1237L | Unit test: HudGroups behaviour. |
| `modules/hud/src/test/java/org/polyfrost/oneconfig/api/hud/v1/HudPartialFileTest.java` | 146L | Unit test: HudPartialFile behaviour. |
| `modules/hud/src/test/java/org/polyfrost/oneconfig/api/hud/v1/HudPivotTest.java` | 66L | Unit test: HudPivot behaviour. |
| `modules/hud/src/test/java/org/polyfrost/oneconfig/api/hud/v1/HudPositionMigrationTest.java` | 261L | Unit test: HudPositionMigration behaviour. |
| `modules/hud/src/test/java/org/polyfrost/oneconfig/api/hud/v1/HudProfileIsolationTest.java` | 998L | Unit test: HudProfileIsolation behaviour. Takes a provider and its HUDs out of the manager's collections the way Hotwire does when their mod goes off. |
| `modules/hud/src/test/java/org/polyfrost/oneconfig/api/hud/v1/HudSnapEdgeTest.java` | 168L | Unit test: HudSnapEdge behaviour. |
| `modules/hud/src/test/java/org/polyfrost/oneconfig/api/hud/v1/TextHudTest.java` | 150L | Unit test: TextHud behaviour. |

### modules/mod-toggles (5 files)

| Path | Size | What it does |
|---|---|---|
| `modules/mod-toggles/README.md` | 773B | Usage of oneconfig:toggle entrypoint with compileOnly dep. |
| `modules/mod-toggles/api/mod-toggles.api` | 499B | API dump (single interface). |
| `modules/mod-toggles/build.gradle.kts` | 33L | Build for the tiny standalone mod-toggles artifact. |
| `modules/mod-toggles/gradle.properties` | 39B | Own version (1.0.0) of mod-toggles artifact. |
| `modules/mod-toggles/src/main/java/org/polyfrost/oneconfig/api/toggle/v1/ModToggle.java` | 50L | Interface isEnabled/setEnabled for a mod's card switch, loaded lazily via fabric entrypoint. |

### modules/notifications (17 files)

| Path | Size | What it does |
|---|---|---|
| `modules/notifications/api/notifications.api` | 28672B | API dump of notifications. |
| `modules/notifications/build.gradle.kts` | 41L | Build for notifications (Skia stub source set). |
| `modules/notifications/src/main/kotlin/org/polyfrost/oneconfig/api/notifications/v1/Notification.kt` | 319L | Notification model: type INFO/SUCCESS/ERROR/PROGRESS/WARNING, icon, duration (4000 ms), persistent, progress callable, actions, click/dismiss callbacks. |
| `modules/notifications/src/main/kotlin/org/polyfrost/oneconfig/api/notifications/v1/NotificationHandle.kt` | 10L | Handle to update/dismiss a sent notification. |
| `modules/notifications/src/main/kotlin/org/polyfrost/oneconfig/api/notifications/v1/NotificationTheme.kt` | 198L | Theme colours for toasts (follows UI theme). |
| `modules/notifications/src/main/kotlin/org/polyfrost/oneconfig/api/notifications/v1/NotificationToasts.kt` | 305L | Toast card layout/animation: 340 px wide, 24 px icon, enter/exit 220 ms, progress linger 600 ms, hit-testing. |
| `modules/notifications/src/main/kotlin/org/polyfrost/oneconfig/api/notifications/v1/Notifications.kt` | 340L | Public API: send/success/progress/sendOnce/builder with actions; thread-safe push. |
| `modules/notifications/src/main/kotlin/org/polyfrost/oneconfig/api/notifications/v1/NotificationsManager.kt` | 165L | Live notification set + history (max 50) for the notification centre. |
| `modules/notifications/src/main/kotlin/org/polyfrost/oneconfig/api/notifications/v1/NotificationsRenderer.kt` | 170L | Renders the toast stack into a RenderContext (base scale 0.5). |
| `modules/notifications/src/main/kotlin/org/polyfrost/oneconfig/api/notifications/v1/SvgGeometry.kt` | 636L | Own CPU SVG path geometry: matrices, polylines, stroker, scanline coverage. |
| `modules/notifications/src/main/kotlin/org/polyfrost/oneconfig/api/notifications/v1/SvgMask.kt` | 34L | Renders an SVG to a tinted alpha mask at a target size. |
| `modules/notifications/src/main/kotlin/org/polyfrost/oneconfig/api/notifications/v1/SvgRenderer.kt` | 1115L | Own CPU SVG renderer (1115 lines): styles, solid/gradient/tile paints, document parsing, premultiplied output. |
| `modules/notifications/src/main/kotlin/org/polyfrost/oneconfig/api/notifications/v1/ToastInput.kt` | 77L | Pointer state fed to toasts (hover pause, click). |
| `modules/notifications/src/skiaStub/java/org/jetbrains/skia/Image.java` | 4L | Compile-only stub of Skia Image (Skia removed in 1.6.0). |
| `modules/notifications/src/test/kotlin/org/polyfrost/oneconfig/api/notifications/v1/NotificationsManagerConcurrencyTest.kt` | 495L | Unit test: NotificationsManagerConcurrency behaviour. |
| `modules/notifications/src/test/kotlin/org/polyfrost/oneconfig/api/notifications/v1/SvgMaskTest.kt` | 130L | Unit test: SvgMask behaviour. |
| `modules/notifications/src/test/resources/svgmask/test.svg` | 210B | Unit test: test behaviour. |

### modules/relocator (10 files)

| Path | Size | What it does |
|---|---|---|
| `modules/relocator/README.md` | 122B | Creates copies of mixins/utils for relocated libs like MoulConfig. |
| `modules/relocator/build.gradle.kts` | 23L | Build for the annotation processors. |
| `modules/relocator/src/main/kotlin/JApRelocator.kt` | 75L | Java annotation processor duplicating @MoulConfig-annotated sources per relocated package. |
| `modules/relocator/src/main/kotlin/KspRelocator.kt` | 138L | KSP processor doing the same for Kotlin sources. |
| `modules/relocator/src/main/kotlin/Locations.kt` | 61L | Known relocated package locations with version conditions (Exact/Older/Newer). |
| `modules/relocator/src/main/kotlin/annotations/MoulConfig.kt` | 8L | Annotation: source contains MoulConfig imports to duplicate per relocation. |
| `modules/relocator/src/main/kotlin/annotations/RelocatedMixin.kt` | 11L | Annotation for mixins needing relocation (auto-registered). |
| `modules/relocator/src/main/kotlin/utils.kt` | 47L | Rewrites package names in dotted and slash (descriptor) form. |
| `modules/relocator/src/main/resources/META-INF/services/com.google.devtools.ksp.processing.SymbolProcessorProvider` | 46B | ServiceLoader registration of the KSP relocator. |
| `modules/relocator/src/main/resources/META-INF/services/javax.annotation.processing.Processor` | 0B | Empty Java processor service file. |

### modules/ui (328 files)

| Path | Size | What it does |
|---|---|---|
| `modules/ui/README.md` | 16674B | Full UI kit guide: tokens, components, menus, dialogs, toasts, hosting (OneConfigComposeScreen, ComposeHudLayer, InlinePolyCanvas). |
| `modules/ui/api/ui.api` | 213044B | API dump of ui module (213 KB). |
| `modules/ui/build.gradle.kts` | 37L | Build for ui (Compose compiler plugin, PolyCompose). |
| `modules/ui/src/main/java/org/polyfrost/oneconfig/api/ui/v1/api/NanoSvgApi.java` | 23L | Interface to NanoSVG rasteriser natives. |
| `modules/ui/src/main/java/org/polyfrost/oneconfig/api/ui/v1/api/RendererExt.java` | 5L | Renderer extension marker. |
| `modules/ui/src/main/java/org/polyfrost/oneconfig/api/ui/v1/api/StbApi.java` | 72L | Interface to STB truetype font info. |
| `modules/ui/src/main/java/org/polyfrost/oneconfig/api/ui/v1/api/TinyFdApi.java` | 113L | Native file dialogs/message boxes (TinyFD < 26.3, SDL >= 26.3), blocking - call off-thread. |
| `modules/ui/src/main/java/org/polyfrost/oneconfig/api/ui/v1/api/TinyFdHolder.java` | 36L | Lazy holder of the TinyFdApi service. |
| `modules/ui/src/main/java/org/polyfrost/oneconfig/api/ui/v1/keybind/internal/KeybindCodec.java` | 17L | Service: platform key code <-> stable name. |
| `modules/ui/src/main/java/org/polyfrost/oneconfig/api/ui/v1/screen/BlurScreen.java` | 36L | Interface: screen asks for background blur. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/ChangelogSources.kt` | 44L | Pluggable changelog source for the Changelog page. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/ExperimentalOneConfigUiApi.kt` | 12L | Opt-in annotation for the UI/HUD kit. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/HudEditorLauncherButtons.kt` | 47L | Register buttons at start/end of HUD editor launcher. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/IconSpec.kt` | 46L | Icon from a sprite sheet region (path, x, y, w, h, sheet size). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/InternalOneConfigUiApi.kt` | 16L | Marker for internal-only API. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/ModCardIcons.kt` | 53L | Custom icon providers for mod cards. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/ModCardOrder.kt` | 14L | Read/replace the user's mod card order. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/ModCardType.kt` | 39L | Mod card category type + resolver. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/ModCardTypes.kt` | 146L | Registry resolving mod categories (Performance/Visuals/HUD/Utility...). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/ModSortModes.kt` | 99L | Pluggable mod sort modes (custom drag order, alphabetical) with optional confirmation. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/ModToggle.kt` | 11L | Kotlin ModToggle interface for card switches. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/ModToggles.kt` | 207L | Registry of card master switches: register, manage(modIds) stored by OneConfig, isEnabled cheap per frame. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/ModsPageDecorators.kt` | 43L | Wrap the Mods page content with mod-supplied composables. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/OneConfigPrefs.kt` | 44L | Read-only player prefs: animations, reducedMotion, blur, open anim, uiScale, reduceTransparency. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/OneConfigUI.kt` | 144L | Open/create the OneConfig UI on a route (falls back to mods page). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/OneConfigUIBridge.kt` | 27L | Platform bridge to build/show the UI screen. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/OptionWidgets.kt` | 12L | Force-refresh an option's widget. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/ReadOnlyModToggle.kt` | 21L | Card switch that only displays state. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/SettingRowDecorators.kt` | 44L | Wrap each setting row (badges, extra UI). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/TreeHeaderDecorators.kt` | 46L | Wrap config tree headers. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/a11y/A11y.kt` | 222L | Accessibility: roles, narrator announcements (repeat guard 1.5 s), focus halo. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/a11y/Motion.kt` | 82L | Reduced-motion aware animation specs (fast 120 ms, standard 150 ms; snap or fade when reduced). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Anchoring.kt` | 98L | Popup placement next to an anchor with flip + clamp, popupMaxHeight. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Borders.kt` | 20L | Modifier.fadingEdges for scroll containers. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Button.kt` | 86L | Legacy IconButton overloads (bare style, disabled alpha 0.35). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/ButtonDefaults.kt` | 111L | Button colour/alpha constants incl. glass edge brush (20 deg sheen). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Card.kt` | 56L | Themed card container. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/CardGrid.kt` | 95L | Responsive card grid with optional group headers. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Checkbox.kt` | 124L | Themed checkbox (tri-state mixed). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Checkerboard.kt` | 38L | Transparency checkerboard modifier. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Chips.kt` | 146L | Chip / filter chip component. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/CodeBlock.kt` | 135L | Monospace code block with copy. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/ColorPicker.kt` | 375L | ColorPickerModel, popup picker, swatch button, chroma capable, hex conversion. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Common.kt` | 28L | rememberInteractionSource helper. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Confirm.kt` | 370L | Confirm.ask queue from any thread, ConfirmPopover, ArmedConfirmButton (second click within 3 s, arm delay 400 ms). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/ContextMenu.kt` | 360L | Right-click context menus (Menu key / Shift+F10), host + state. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/ControlTypes.kt` | 114L | ControlSize (Compact 28/Regular 32/Large 38 dp), ControlStyle, ShapeToken, metrics. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/ControllerSupport.kt` | 115L | Controller-mode helpers: keyNavigable, onArrowKeys, controllerShortcut, controllerAdjust (step 0.02). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Controls.kt` | 292L | ToggleRow/ControlRow/IconButton variants. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Dialog.kt` | 432L | ModalDialog/ModalPanel/ConfirmDialog with scrim, Escape, scale-in 0.96. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Dropdown.kt` | 223L | DropdownMenu anchored to trigger, opens toward more space, scale-in 0.95. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/EmptyState.kt` | 147L | Empty/Loading/Error placeholder with icon. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/EscapeCloses.kt` | 65L | Escape closes the innermost popup first. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/FeedbackHosts.kt` | 116L | Hosts for confirm dialogs and toasts above content. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/FieldDefaults.kt` | 91L | Field visual states (normal/error/focused) defaults. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/FocusRegions.kt` | 215L | Tab/arrow focus regions, focusRoot, captureKeybinds (block mod keybinds while focused). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/FormControlSupport.kt` | 92L | Internal On/Off/Mixed labels and form frame drawing. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/GlassFrame.kt` | 52L | Internal frosted-glass frame modifier. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/GridReorder.kt` | 630L | Drag-to-reorder for grids/lists with lift scale 1.04 and edge auto-scroll. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/HoverTooltip.kt` | 300L | TooltipBox with 300 ms delay, placement, max width. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Icon.kt` | 113L | Icon by name/path; pixel-snapped 12-cell icons in Minecraft theme. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/IconButton.kt` | 311L | IconButton styles Ghost/Framed/Filled/Overlay, tooltip from contentDescription. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/ImageViewer.kt` | 140L | Zoom/pan image viewer. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Images.kt` | 174L | rememberImageBitmap off-thread decode, cache, reload on file change (3 s check), 128 MB cap. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Interaction.kt` | 222L | UiSound enum + playUiSound, hover/press overlays, ControlIndication, HoverState. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/InteractionStateSource.kt` | 91L | Shared hover/press state source. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/KeyCaps.kt` | 258L | KeyCap, ArrowKeys, MouseGlyph (Click/Drag/Hover) for shortcut hints. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/KeybindField.kt` | 275L | Keybind recorder field (recording fill, combos). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/KitShared.kt` | 32L | Internal swallowClicks + point popup positioner. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/LayoutPieces.kt` | 495L | Badge, StatusDot, SectionHeader (chevron), Divider, KeyValueRow, PageScaffold, CenteredPanel. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/LayoutSupport.kt` | 76L | Internal i18n fallback strings + pixel-snapped stroke widths. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/LinkText.kt` | 145L | Clickable link text. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/MediaTile.kt` | 261L | 16:9 media tile with scrim + Filmstrip (max 9 tiles). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Menu.kt` | 554L | MenuItem/MenuSurface/MenuList: hover 0.10, submenu delay 200 ms, type-ahead reset 700 ms. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/MenuContributors.kt` | 193L | Register extra entries for option menus and mod card menus. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/MenuEntries.kt` | 99L | MenuAction/Separator/Heading/RadioGroup/IconRow/CustomItem model. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/MenuNavigation.kt` | 345L | Keyboard navigation state for nested menus. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/MenuRendering.kt` | 270L | Menu surface drawing with outsets/shadows. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/MoreButton.kt` | 73L | Kebab 'more actions' button with menu. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/NavItem.kt` | 126L | Sidebar navigation item. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/NotificationsCenterPanel.kt` | 14L | Notification centre panel composable. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/NumberField.kt` | 494L | Number input: math expressions (NumberExpression), drag-scrub (3 px/step, Shift x10), wheel/arrow stepping, unit suffix. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/OptionWidth.kt` | 15L | Current option row width accessor. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/PanelLayout.kt` | 191L | PanelHeader/PanelSection/MasterDetailLayout. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/PlayerHead.kt` | 256L | Player head rendering (deprecated skin calls -> PolyCompose McPlayerFaces), initial fallback. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/PopupButton.kt` | 169L | AnchoredPopupButton + popup sounds. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/ProgressBar.kt` | 130L | Determinate/indeterminate (1200 ms) progress bar. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/RadialMenu.kt` | 1087L | Radial (pie) menu (1087 lines) - see notes. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/RadioGroup.kt` | 155L | Radio group control. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/RangeSlider.kt` | 352L | Two-thumb range slider (grabbed thumb scale 1.3). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Reorder.kt` | 278L | List reorder state (drag + Alt+Up/Down). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Scrolling.kt` | 295L | ScrollContainer, smooth wheel scroll, Scrollbar (idle 0.40 / hover 0.70 alpha). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/SearchField.kt` | 161L | Search input field. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Select.kt` | 359L | Select/MultiSelect dropdown fields. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Selection.kt` | 317L | Selectable rows/cards styling and SelectionBar. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/ShortcutSheet.kt` | 274L | Keyboard shortcut sheet (groups, density, dialog, hints). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Slider.kt` | 385L | Slider with ticks/sound tick every 70 ms, keyboard steps, page steps x10. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/SlidingIndicator.kt` | 220L | Internal sliding pill indicator for segmented tabs. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/SplitButton.kt` | 107L | Primary action + dropdown split button. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/StatusText.kt` | 83L | Self-clearing status line (2 s). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Surfaces.kt` | 152L | SurfaceKind Panel/Popup/Card/Field, ProvideThemeVariant (dark/light area). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Switch.kt` | 152L | Toggle switch. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Tabs.kt` | 429L | TabRow styles Pill/Underline/Segmented with badges/counts. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Text.kt` | 177L | Text accepting String/AnnotatedString/Adventure Component/lines. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/TextButton.kt` | 431L | TextButton with ControlStyle and icon. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/TextContextMenu.kt` | 50L | Themed cut/copy/paste text context menu. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/TextField.kt` | 532L | TextField/LabeledField/FieldLabel with validation states. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/TextPromptDialog.kt` | 88L | One-line text prompt dialog with validate(). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Toasts.kt` | 280L | Toasts.show queue (max 3 visible), pause on hover, styles, handle. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/components/Tooltip.kt` | 35L | Basic tooltip wrapper. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/config/PropertyState.kt` | 69L | Property.collectAsState / asFlow for Compose. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/internal/Bridges.kt` | 17L | Service lookups for UI bridges. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/internal/ModIds.kt` | 10L | Internal mod id constants. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/internal/OneConfigUIComponentsBridge.kt` | 198L | Bridge interface the internal module implements for themes/components. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/internal/OneConfigUIExtensionsBridge.kt` | 27L | Bridge for mod order, sort mode, option refresh. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/internal/OneConfigUIFeedbackBridge.kt` | 21L | Bridge for toasts/confirm feedback. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/internal/OneConfigUIGlassBridge.kt` | 48L | Bridge for backdrop glass rendering. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/internal/OneConfigUIKeybindBridge.kt` | 28L | Bridge for keybind interop. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/internal/OneConfigUIKeybindRecordingBridge.kt` | 22L | Bridge for key recording. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/internal/OneConfigUIPlayerHeadBridge.kt` | 37L | Bridge for player head images. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/internal/OneConfigUISearchBridge.kt` | 56L | Bridge for the search corpus/providers. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/keybind/BindNotInScreen.kt` | 26L | Keybind that only fires when no screen is open. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/keybind/ConfigKeybind.kt` | 14L | Config-backed keybind marker. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/keybind/KeyModifiers.kt` | 37L | Modifier bit flags SHIFT=1 CTRL=2 ALT=4 META=8 resolved via platform codes. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/keybind/KeyPressState.kt` | 82L | Held / Toggle / QuickPress edge state machine with hold threshold. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/keybind/KeybindHelper.kt` | 75L | Keybind builder (name, category in Controls menu, firesWhileTyping). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/keybind/KeybindManager.kt` | 281L | Registers OneConfig keybinds, chord matching, Controls-menu mirroring listeners. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/keybind/KeybindMetadata.kt` | 10L | NO_MIRROR metadata constant (keep out of vanilla Controls). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/keybind/KeybindUtils.kt` | 16L | Platform action modifier (Ctrl / Cmd) helpers. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/keybind/MinecraftKeybindBridge.kt` | 24L | Bridge mirroring keybinds into vanilla Controls menu. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/keybind/OneConfigKeybind.kt` | 174L | Multi-key/mouse chord keybind with modifiers, duration, unresolved-key preservation, display label. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/keybind/TextInputFocus.kt` | 79L | Tracks text-field focus so keybinds don't fire while typing. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/page/ModConfigTarget.kt` | 13L | Destination: a mod's config (+ category). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/page/OneConfigDestination.kt` | 17L | Typed destinations Page/ModConfig/Custom for OneConfigUI.open. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/page/OneConfigPage.kt` | 22L | Custom page base: id, title, icon, group, order, sidebar flag, search placeholder. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/page/OneConfigPages.kt` | 49L | Register custom pages (namespaced ids). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/page/PageGroup.kt` | 32L | Sidebar groups: Mods & Options(100), Personalization(200), OneConfig(300). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/page/PageSearchQuery.kt` | 14L | Current page filter query accessor. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/page/PageText.kt` | 40L | Literal/translatable text with fallback. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/search/SearchDocument.kt` | 8L | Indexed search document. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/search/SearchMetadata.kt` | 22L | Search metadata (title, desc, section, category, tags, mod title, path). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/search/SearchProvider.kt` | 14L | Pluggable search provider with priority. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/search/SearchProviders.kt` | 22L | Register search providers / query corpus. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/search/SearchScope.kt` | 29L | Scopes MODS/OPTIONS/KEYBINDS/HUDS/config:<id>. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/theme/OneConfigTheme.kt` | 157L | Built-in themes (Polyfrosted, Glass, Minecraft x dark/light), custom themes, pixel icons, logo override. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/theme/OneConfigUITheme.kt` | 109L | Theme token holder (surfaces, text, state colours, interaction alphas). |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/theme/Radii.kt` | 16L | Shape.concentric(inset) for nested rounded shapes. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/theme/ThemeBuilder.kt` | 23L | Mutable builder for custom theme overrides. |
| `modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/theme/ThemeTokens.kt` | 103L | ThemeStyle Flat/Glass/Pixel, shapes, typography (18/15/14/13/12/11 sp), spacing 2..24 dp, WCAG contrast helpers legibleOn(4.5). |
| `modules/ui/src/main/resources/assets/oneconfig/color/alpha.png` | 96B | Alpha strip texture for colour picker. |
| `modules/ui/src/main/resources/assets/oneconfig/color/hue.png` | 224B | Hue strip texture for colour picker. |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-Black.ttf` | 151396B | Poppins font face Black (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-BlackItalic.ttf` | 171604B | Poppins font face BlackItalic (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-Bold.ttf` | 153944B | Poppins font face Bold (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-BoldItalic.ttf` | 176588B | Poppins font face BoldItalic (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-ExtraBold.ttf` | 152764B | Poppins font face ExtraBold (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-ExtraBoldItalic.ttf` | 173916B | Poppins font face ExtraBoldItalic (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-ExtraLight.ttf` | 161456B | Poppins font face ExtraLight (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-ExtraLightItalic.ttf` | 186168B | Poppins font face ExtraLightItalic (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-Italic.ttf` | 182012B | Poppins font face Italic (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-Light.ttf` | 159892B | Poppins font face Light (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-LightItalic.ttf` | 184460B | Poppins font face LightItalic (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-Medium.ttf` | 156520B | Poppins font face Medium (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-MediumItalic.ttf` | 180444B | Poppins font face MediumItalic (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-Regular.ttf` | 158240B | Poppins font face Regular (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-SemiBold.ttf` | 155232B | Poppins font face SemiBold (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-SemiBoldItalic.ttf` | 178584B | Poppins font face SemiBoldItalic (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-Thin.ttf` | 161652B | Poppins font face Thin (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/Poppins/Poppins-ThinItalic.ttf` | 187044B | Poppins font face ThinItalic (UI + HUD Poppins font option). |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/minecraft/Minecraft-Bold.otf` | 11164B | Minecraft-style bold font for vector rendering. |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/minecraft/Minecraft-Regular.otf` | 11016B | Minecraft-style regular font for vector rendering. |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/unifont/LICENSE.txt` | 4731B | GNU Unifont license. |
| `modules/ui/src/main/resources/assets/oneconfig/fonts/unifont/unifont.otf` | 5321628B | GNU Unifont fallback font for full Unicode coverage. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/alert-circle.svg` | 344B | Flat/Glass theme SVG icon 'alert-circle'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/align-bottom.svg` | 252B | Flat/Glass theme SVG icon 'align-bottom'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/align-center.svg` | 258B | Flat/Glass theme SVG icon 'align-center'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/align-left.svg` | 252B | Flat/Glass theme SVG icon 'align-left'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/align-middle.svg` | 258B | Flat/Glass theme SVG icon 'align-middle'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/align-right.svg` | 252B | Flat/Glass theme SVG icon 'align-right'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/align-top.svg` | 252B | Flat/Glass theme SVG icon 'align-top'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/align.svg` | 1423B | Flat/Glass theme SVG icon 'align'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/bell.svg` | 841B | Flat/Glass theme SVG icon 'bell'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/bold.svg` | 346B | Flat/Glass theme SVG icon 'bold'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/capitalized.svg` | 1426B | Flat/Glass theme SVG icon 'capitalized'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/check-circle.svg` | 358B | Flat/Glass theme SVG icon 'check-circle'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/clipboard.svg` | 332B | Flat/Glass theme SVG icon 'clipboard'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/close.svg` | 220B | Flat/Glass theme SVG icon 'close'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/cloud.svg` | 508B | Flat/Glass theme SVG icon 'cloud'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/cog.svg` | 2322B | Flat/Glass theme SVG icon 'cog'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/combat.svg` | 1145B | Flat/Glass theme SVG icon 'combat'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/console.svg` | 1142B | Flat/Glass theme SVG icon 'console'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/copy-plus.svg` | 407B | Flat/Glass theme SVG icon 'copy-plus'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/copy.svg` | 317B | Flat/Glass theme SVG icon 'copy'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/dots-grid.svg` | 412B | Flat/Glass theme SVG icon 'dots-grid'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/dots-vertical.svg` | 260B | Flat/Glass theme SVG icon 'dots-vertical'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/down.svg` | 501B | Flat/Glass theme SVG icon 'down'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/external-link.svg` | 314B | Flat/Glass theme SVG icon 'external-link'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/eye-off.svg` | 1039B | Flat/Glass theme SVG icon 'eye-off'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/eye.svg` | 930B | Flat/Glass theme SVG icon 'eye'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/filter.svg` | 230B | Flat/Glass theme SVG icon 'filter'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/folder.svg` | 393B | Flat/Glass theme SVG icon 'folder'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/grid.svg` | 489B | Flat/Glass theme SVG icon 'grid'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/group.svg` | 462B | Flat/Glass theme SVG icon 'group'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/hud.svg` | 758B | Flat/Glass theme SVG icon 'hud'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/hypixel.svg` | 494B | Flat/Glass theme SVG icon 'hypixel'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/info.svg` | 338B | Flat/Glass theme SVG icon 'info'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/italic.svg` | 228B | Flat/Glass theme SVG icon 'italic'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/keyboard.svg` | 780B | Flat/Glass theme SVG icon 'keyboard'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/layers.svg` | 1105B | Flat/Glass theme SVG icon 'layers'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/left-arrow.svg` | 218B | Flat/Glass theme SVG icon 'left-arrow'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/lightning-01.svg` | 510B | Flat/Glass theme SVG icon 'lightning-01'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/list.svg` | 298B | Flat/Glass theme SVG icon 'list'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/lock.svg` | 537B | Flat/Glass theme SVG icon 'lock'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/lowercase.svg` | 2427B | Flat/Glass theme SVG icon 'lowercase'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/maximise.svg` | 719B | Flat/Glass theme SVG icon 'maximise'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/alert-circle.svg` | 299B | Pixel-art (Minecraft theme) variant of the 'alert-circle' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/align-center.svg` | 266B | Pixel-art (Minecraft theme) variant of the 'align-center' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/align-left.svg` | 270B | Pixel-art (Minecraft theme) variant of the 'align-left' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/align-right.svg` | 270B | Pixel-art (Minecraft theme) variant of the 'align-right' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/align.svg` | 261B | Pixel-art (Minecraft theme) variant of the 'align' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/bell.svg` | 340B | Pixel-art (Minecraft theme) variant of the 'bell' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/bold.svg` | 195B | Pixel-art (Minecraft theme) variant of the 'bold' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/capitalized.svg` | 363B | Pixel-art (Minecraft theme) variant of the 'capitalized' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/check-circle.svg` | 354B | Pixel-art (Minecraft theme) variant of the 'check-circle' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/clipboard.svg` | 264B | Pixel-art (Minecraft theme) variant of the 'clipboard' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/close.svg` | 351B | Pixel-art (Minecraft theme) variant of the 'close' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/cloud.svg` | 287B | Pixel-art (Minecraft theme) variant of the 'cloud' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/cog.svg` | 573B | Pixel-art (Minecraft theme) variant of the 'cog' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/combat.svg` | 311B | Pixel-art (Minecraft theme) variant of the 'combat' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/console.svg` | 311B | Pixel-art (Minecraft theme) variant of the 'console' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/copy-plus.svg` | 271B | Pixel-art (Minecraft theme) variant of the 'copy-plus' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/copy.svg` | 229B | Pixel-art (Minecraft theme) variant of the 'copy' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/dots-grid.svg` | 369B | Pixel-art (Minecraft theme) variant of the 'dots-grid' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/dots-vertical.svg` | 260B | Pixel-art (Minecraft theme) variant of the 'dots-vertical' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/down.svg` | 256B | Pixel-art (Minecraft theme) variant of the 'down' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/external-link.svg` | 247B | Pixel-art (Minecraft theme) variant of the 'external-link' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/eye-off.svg` | 468B | Pixel-art (Minecraft theme) variant of the 'eye-off' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/eye.svg` | 408B | Pixel-art (Minecraft theme) variant of the 'eye' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/group.svg` | 499B | Pixel-art (Minecraft theme) variant of the 'group' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/hud.svg` | 331B | Pixel-art (Minecraft theme) variant of the 'hud' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/hypixel.svg` | 216B | Pixel-art (Minecraft theme) variant of the 'hypixel' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/info.svg` | 301B | Pixel-art (Minecraft theme) variant of the 'info' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/italic.svg` | 210B | Pixel-art (Minecraft theme) variant of the 'italic' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/keyboard.svg` | 286B | Pixel-art (Minecraft theme) variant of the 'keyboard' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/layers.svg` | 217B | Pixel-art (Minecraft theme) variant of the 'layers' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/left-arrow.svg` | 270B | Pixel-art (Minecraft theme) variant of the 'left-arrow' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/lightning-01.svg` | 310B | Pixel-art (Minecraft theme) variant of the 'lightning-01' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/lock.svg` | 381B | Pixel-art (Minecraft theme) variant of the 'lock' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/lowercase.svg` | 469B | Pixel-art (Minecraft theme) variant of the 'lowercase' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/maximise.svg` | 270B | Pixel-art (Minecraft theme) variant of the 'maximise' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/minus.svg` | 190B | Pixel-art (Minecraft theme) variant of the 'minus' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/moon.svg` | 305B | Pixel-art (Minecraft theme) variant of the 'moon' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/move.svg` | 217B | Pixel-art (Minecraft theme) variant of the 'move' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/paintbrush.svg` | 325B | Pixel-art (Minecraft theme) variant of the 'paintbrush' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/plus.svg` | 173B | Pixel-art (Minecraft theme) variant of the 'plus' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/preferences.svg` | 342B | Pixel-art (Minecraft theme) variant of the 'preferences' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/profiles.svg` | 398B | Pixel-art (Minecraft theme) variant of the 'profiles' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/qol.svg` | 292B | Pixel-art (Minecraft theme) variant of the 'qol' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/refresh.svg` | 486B | Pixel-art (Minecraft theme) variant of the 'refresh' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/right-arrow.svg` | 277B | Pixel-art (Minecraft theme) variant of the 'right-arrow' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/scissors.svg` | 312B | Pixel-art (Minecraft theme) variant of the 'scissors' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/search.svg` | 302B | Pixel-art (Minecraft theme) variant of the 'search' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/select-all.svg` | 405B | Pixel-art (Minecraft theme) variant of the 'select-all' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/settings.svg` | 415B | Pixel-art (Minecraft theme) variant of the 'settings' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/shuffle.svg` | 328B | Pixel-art (Minecraft theme) variant of the 'shuffle' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/spanner.svg` | 292B | Pixel-art (Minecraft theme) variant of the 'spanner' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/star-filled.svg` | 301B | Pixel-art (Minecraft theme) variant of the 'star-filled' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/star.svg` | 397B | Pixel-art (Minecraft theme) variant of the 'star' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/strikethrough.svg` | 596B | Pixel-art (Minecraft theme) variant of the 'strikethrough' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/sun.svg` | 332B | Pixel-art (Minecraft theme) variant of the 'sun' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/text-input.svg` | 320B | Pixel-art (Minecraft theme) variant of the 'text-input' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/text.svg` | 239B | Pixel-art (Minecraft theme) variant of the 'text' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/tick.svg` | 254B | Pixel-art (Minecraft theme) variant of the 'tick' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/trash.svg` | 358B | Pixel-art (Minecraft theme) variant of the 'trash' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/underline.svg` | 203B | Pixel-art (Minecraft theme) variant of the 'underline' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/ungroup.svg` | 306B | Pixel-art (Minecraft theme) variant of the 'ungroup' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/unlock.svg` | 380B | Pixel-art (Minecraft theme) variant of the 'unlock' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/up.svg` | 258B | Pixel-art (Minecraft theme) variant of the 'up' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/upload.svg` | 266B | Pixel-art (Minecraft theme) variant of the 'upload' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/uppercase.svg` | 268B | Pixel-art (Minecraft theme) variant of the 'uppercase' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/warning.svg` | 336B | Pixel-art (Minecraft theme) variant of the 'warning' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minecraft/x-circle.svg` | 395B | Pixel-art (Minecraft theme) variant of the 'x-circle' icon. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/minus.svg` | 175B | Flat/Glass theme SVG icon 'minus'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/moon.svg` | 454B | Flat/Glass theme SVG icon 'moon'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/move.svg` | 1105B | Flat/Glass theme SVG icon 'move'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/pad-bottom.svg` | 319B | Flat/Glass theme SVG icon 'pad-bottom'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/pad-left.svg` | 319B | Flat/Glass theme SVG icon 'pad-left'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/pad-right.svg` | 319B | Flat/Glass theme SVG icon 'pad-right'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/pad-top.svg` | 319B | Flat/Glass theme SVG icon 'pad-top'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/paintbrush.svg` | 816B | Flat/Glass theme SVG icon 'paintbrush'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/plus.svg` | 185B | Flat/Glass theme SVG icon 'plus'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/profiles.svg` | 783B | Flat/Glass theme SVG icon 'profiles'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/qol.svg` | 1247B | Flat/Glass theme SVG icon 'qol'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/redo.svg` | 288B | Flat/Glass theme SVG icon 'redo'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/refresh.svg` | 507B | Flat/Glass theme SVG icon 'refresh'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/right-arrow.svg` | 222B | Flat/Glass theme SVG icon 'right-arrow'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/scissors.svg` | 355B | Flat/Glass theme SVG icon 'scissors'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/search.svg` | 397B | Flat/Glass theme SVG icon 'search'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/select-all.svg` | 1336B | Flat/Glass theme SVG icon 'select-all'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/settings.svg` | 521B | Flat/Glass theme SVG icon 'settings'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/shuffle.svg` | 826B | Flat/Glass theme SVG icon 'shuffle'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/sort.svg` | 246B | Flat/Glass theme SVG icon 'sort'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/spanner.svg` | 1236B | Flat/Glass theme SVG icon 'spanner'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/star-filled.svg` | 1807B | Flat/Glass theme SVG icon 'star-filled'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/star.svg` | 1792B | Flat/Glass theme SVG icon 'star'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/strikethrough.svg` | 421B | Flat/Glass theme SVG icon 'strikethrough'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/sun.svg` | 495B | Flat/Glass theme SVG icon 'sun'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/text-input.svg` | 877B | Flat/Glass theme SVG icon 'text-input'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/text.svg` | 916B | Flat/Glass theme SVG icon 'text'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/tick.svg` | 220B | Flat/Glass theme SVG icon 'tick'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/trash.svg` | 561B | Flat/Glass theme SVG icon 'trash'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/underline.svg` | 308B | Flat/Glass theme SVG icon 'underline'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/undo.svg` | 289B | Flat/Glass theme SVG icon 'undo'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/ungroup.svg` | 292B | Flat/Glass theme SVG icon 'ungroup'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/unlock.svg` | 538B | Flat/Glass theme SVG icon 'unlock'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/up.svg` | 321B | Flat/Glass theme SVG icon 'up'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/upload.svg` | 469B | Flat/Glass theme SVG icon 'upload'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/uppercase.svg` | 485B | Flat/Glass theme SVG icon 'uppercase'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/warning.svg` | 607B | Flat/Glass theme SVG icon 'warning'. |
| `modules/ui/src/main/resources/assets/oneconfig/ico/x-circle.svg` | 364B | Flat/Glass theme SVG icon 'x-circle'. |
| `modules/ui/src/main/resources/en_default.lang` | 707B | Default English strings for ui module. |
| `modules/ui/src/main/resources/info.svg` | 361B | Info icon. |
| `modules/ui/src/test/java/org/polyfrost/oneconfig/api/ui/v1/ModCardTypesTest.java` | 220L | Unit test: ModCardTypes behaviour. |
| `modules/ui/src/test/java/org/polyfrost/oneconfig/api/ui/v1/ModTogglesTest.java` | 246L | Unit test: ModToggles behaviour. |
| `modules/ui/src/test/java/org/polyfrost/oneconfig/api/ui/v1/keybind/KeyPressStateTest.java` | 113L | Unit test: KeyPressState behaviour. |
| `modules/ui/src/test/java/org/polyfrost/oneconfig/api/ui/v1/keybind/TestScreenPlatform.java` | 79L | Unit test: ScreenPlatform behaviour. |
| `modules/ui/src/test/java/org/polyfrost/oneconfig/api/ui/v1/keybind/TextInputFocusTest.java` | 82L | Unit test: TextInputFocus behaviour. |
| `modules/ui/src/test/resources/META-INF/services/org.polyfrost.oneconfig.api.platform.v1.ScreenPlatform` | 62B | ServiceLoader binding for ScreenPlatform (interface -> per-version impl or test fake). |

### modules/utils (43 files)

| Path | Size | What it does |
|---|---|---|
| `modules/utils/README.md` | 1364B | Utility list (Deprecator, IO/Network, JSON, LogScanner, Multithreading, OneImage, profiler, MHUtils, Platform). |
| `modules/utils/api/utils.api` | 21905B | API dump of utils. |
| `modules/utils/build.gradle.kts` | 37L | Build for utils. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/api/ClassHasOverwrites.java` | 50L | Navigation annotation: class has per-version overwrites. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/api/hypixel/v1/HypixelUtils.java` | 298L | Hypixel Mod API wrapper: location, player/party info (rate-limited 5 s, only on Hypixel). |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/api/hypixel/v1/internal/HypixelApiInternals.java` | 36L | Service interface implemented per version for Hypixel packets. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/api/platform/v1/CompatibilityPlatform.java` | 25L | Platform bridge: mod presence, options access, misc version quirks. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/api/platform/v1/DesktopPlatform.java` | 40L | Platform bridge: open URIs/files on background thread. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/api/platform/v1/I18nPlatform.java` | 59L | Platform bridge: translation lookup / translatable components. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/api/platform/v1/LoaderPlatform.java` | 46L | Platform bridge: loader + MC version string, mod list metadata. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/api/platform/v1/Platform.java` | 70L | Static access point to all platform bridges (ServiceLoader). |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/api/platform/v1/ScreenPlatform.java` | 109L | Platform bridge: screen open/close, UI thread run, gui size, pixel ratio, showMessage. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/ArrayCastUtils.java` | 196L | Primitive array cast utilities. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/ClipboardHelper.java` | 308L | Cross-platform clipboard (SDL/GLFW/AWT/NSPasteboard), image copy, Wayland quirks. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/Deprecator.java` | 73L | Reports deprecated API callers once. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/IOUtils.java` | 78L | File/stream helpers, SHA-256 checksum. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/JsonUtils.java` | 86L | Gson helpers (deprecated lenient parser). |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/LogScanner.java` | 222L | Finds the mod responsible for a stack trace (from NotEnoughCrashes, MIT). |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/MacOSClipboard.java` | 79L | NSPasteboard clipboard on macOS. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/Multithreading.java` | 123L | Thread pools / schedule / submit helpers. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/NetworkUtils.java` | 259L | HTTP GET/JSON/download with atomic replace on completion. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/OneImage.java` | 278L | BufferedImage wrapper: scale/flip/rotate/crop, Imgur upload. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/OverwriteMergeable.java` | 23L | Lets loaded values merge into existing objects preserving transient state (keybind actions). |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/SdlClipboard.java` | 55L | SDL clipboard interface for 26.3+/1.8.9-SDL windows. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/SimpleProfiler.java` | 83L | Push/pop timing profiler. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/TableHelper.java` | 58L | Formats rows into an ASCII table for logs. |
| `modules/utils/src/main/java/org/polyfrost/oneconfig/utils/v1/WrappingUtils.java` | 206L | Boxing/unboxing of arrays and lists (richCast). |
| `modules/utils/src/main/kotlin/org/polyfrost/oneconfig/api/platform/v1/DesktopHelper.kt` | 87L | Open/browse helpers without AWT, background thread. |
| `modules/utils/src/main/kotlin/org/polyfrost/oneconfig/api/platform/v1/Keys.kt` | 91L | Key-code constants/name lookups resolved through the platform (GLFW vs SDL). |
| `modules/utils/src/main/kotlin/org/polyfrost/oneconfig/api/platform/v1/ModInfo.kt` | 69L | Mod info (id, name, version, icon extracted to temp file). |
| `modules/utils/src/main/kotlin/org/polyfrost/oneconfig/api/platform/v1/Options.kt` | 4L | Interface over game options (gui scale etc.). |
| `modules/utils/src/main/kotlin/org/polyfrost/oneconfig/utils/v1/Formatters.kt` | 161L | Localised relative-time/count/size formatters ('just now', '%s seconds ago'). |
| `modules/utils/src/main/kotlin/org/polyfrost/oneconfig/utils/v1/MHUtils.kt` | 571L | Trusted-lookup MethodHandle reflection helpers with Result types. |
| `modules/utils/src/main/kotlin/org/polyfrost/oneconfig/utils/v1/dsl/io.kt` | 36L | Kotlin IO extensions (checksum). |
| `modules/utils/src/main/kotlin/org/polyfrost/oneconfig/utils/v1/dsl/multithreading.kt` | 47L | Kotlin async helpers. |
| `modules/utils/src/main/kotlin/org/polyfrost/oneconfig/utils/v1/dsl/network.kt` | 37L | Kotlin download helpers. |
| `modules/utils/src/test/java/org/polyfrost/oneconfig/api/hypixel/v1/HypixelUtilsTest.java` | 67L | Unit test: HypixelUtils behaviour. |
| `modules/utils/src/test/java/org/polyfrost/oneconfig/utils/v1/MHUtilsTest.java` | 133L | Unit test: MHUtils behaviour. |
| `modules/utils/src/test/java/org/polyfrost/oneconfig/utils/v1/NetworkUtilsTest.java` | 88L | Unit test: NetworkUtils behaviour. |
| `modules/utils/src/test/java/org/polyfrost/oneconfig/utils/v1/OneImageTest.java` | 97L | Unit test: OneImage behaviour. |
| `modules/utils/src/test/java/org/polyfrost/oneconfig/utils/v1/RichCastBoxedArrayTest.java` | 42L | Unit test: RichCastBoxedArray behaviour. |
| `modules/utils/src/test/java/org/polyfrost/oneconfig/utils/v1/WrappingUtilsTest.java` | 42L | Unit test: WrappingUtils behaviour. |
| `modules/utils/src/test/resources/META-INF/services/org.polyfrost.oneconfig.api.hypixel.v1.internal.HypixelApiInternals` | 71B | ServiceLoader binding (Hypixel internals impl / test fake). |

### minecraft (1.8.9 legacy shims) (41 files)

| Path | Size | What it does |
|---|---|---|
| `minecraft/src/main/java/com/mojang/blaze3d/platform/TextInputManager.java` | 21L | 1.8.9 shim of blaze3d TextInputManager toggling SDL text input (Pylon DisplaySdl). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/FabricClientAudiences.java` | 74L | 1.8.9 shim of Adventure FabricClientAudiences. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/InputConstants.java` | 588L | 1.8.9 shim of InputConstants (key table, 588 lines). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/InputQuirks.java` | 47L | 1.8.9 shim: macOS Cmd-as-Ctrl, shift-inverts-scroll quirks. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/KeyCodes.java` | 159L | 1.8.9 LWJGL2 <-> GLFW key code mapping. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/LegacyInputEvents.java` | 52L | 1.8.9 input event plumbing. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/LegacyOptionsFormat.java` | 228L | 1.8.9 options.txt read/write compatible with modern versions. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/LegacyPanoramaTracker.java` | 23L | 1.8.9: remembers title screen for panorama background. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/NativeImage.java` | 103L | 1.8.9 shim of NativeImage on BufferedImage. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/PlayerSkin.java` | 25L | 1.8.9 shim of PlayerSkin record. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/SimpleSoundInstance.java` | 42L | 1.8.9 shim of SimpleSoundInstance. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/SoundEvents.java` | 10L | 1.8.9 shim of SoundEvents. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/User.java` | 23L | 1.8.9 shim of User/session. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/Window.java` | 64L | 1.8.9 shim of Window (SDL display). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/chat/ChatFormatting.java` | 63L | 1.8.9 shim of ChatFormatting. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/chat/Component.java` | 254L | 1.8.9 shim of modern Component API. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/chat/ComponentContents.java` | 15L | 1.8.9 shim: component contents. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/chat/FormattedCharSequence.java` | 14L | 1.8.9 shim. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/chat/FormattedCharSink.java` | 8L | 1.8.9 shim. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/chat/FormattedText.java` | 59L | 1.8.9 shim. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/chat/MutableComponent.java` | 170L | 1.8.9 shim of MutableComponent. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/chat/PlainTextContents.java` | 40L | 1.8.9 shim. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/chat/StringDecomposer.java` | 125L | 1.8.9 shim: iterate styled chars. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/chat/Style.java` | 486L | 1.8.9 shim of Style (486 lines) incl. click/hover events. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/chat/TranslatableContents.java` | 181L | 1.8.9 shim. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/chat/TranslatableFormatException.java` | 19L | 1.8.9 shim. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/chat/Unit.java` | 7L | 1.8.9 shim of Unit. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/command/ClientCommandInternals.java` | 156L | 1.8.9 client command dispatcher (Brigadier backport). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/command/ClientCommandRegistrationCallback.java` | 57L | 1.8.9 shim of Fabric command callback. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/command/FabricClientCommandSource.java` | 21L | 1.8.9 shim of command source. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/compat/ClientPlayerCompat.java` | 12L | 1.8.9 compat accessor. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/compat/GameOptionsCompat.java` | 23L | 1.8.9 compat accessor. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/compat/HitResultCompat.java` | 11L | 1.8.9 compat accessor. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/compat/HttpTextureCompat.java` | 38L | 1.8.9 compat for skin textures. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/compat/ItemStackCompat.java` | 27L | 1.8.9 compat accessor. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/compat/KeyBindingCompat.java` | 22L | 1.8.9 compat accessor. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/compat/MinecraftCompat.java` | 127L | 1.8.9 compat: session cache, vanilla pack, debug overlay. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/compat/SkinManagerCompat.java` | 23L | 1.8.9 compat accessor. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/legacy/compat/SoundInstanceCompat.java` | 11L | 1.8.9 compat accessor. |
| `minecraft/src/test/java/org/polyfrost/oneconfig/internal/legacy/chat/ComponentTest.java` | 51L | Test: 1.8.9 Component shim. |
| `minecraft/src/test/java/org/polyfrost/oneconfig/internal/legacy/chat/MutableComponentTest.java` | 26L | Test: 1.8.9 MutableComponent shim. |

### minecraft (mixins) (105 files)

| Path | Size | What it does |
|---|---|---|
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/Mixin_CommunityTranslations.java` | 28L | Injects downloaded community translations into ClientLanguage. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/Mixin_LegacyCommunityTranslations.java` | 33L | 1.8.9 variant into Locale. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/Mixin_PackRepository.java` | 90L | Adds OneConfig's built-in sound pack source. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/Mixin_SimpleReloadInstance.java` | 45L | Posts ResourceFinishedLoading after resource reload completes. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/Mixin_VersionedResourcePacks.java` | 32L | Keeps 1.8.9 resource pack list separate so switching versions doesn't wipe it. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/command/Mixin_LegacyChatCompletion.java` | 87L | 1.8.9 Brigadier tab completion in chat (priority 1100). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/DandelionScreenImplMixin.java` | 36L | Captures Dandelion (Skyblocker) config screens for extraction. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/Mixin_ModMenu.java` | 21L | Hooks Mod Menu to route config buttons to OneConfig. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/armorhud/Mixin_ArmorHudWidgetShown.java` | 25L | Armor HUD compat: visibility hook. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/axolotlclient/Mixin_AxolotlClientConfigImpl.java` | 24L | Captures AxolotlClient config registrations. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/cloth/Mixin_ConfigBuilderImpl.java` | 24L | Captures Cloth Config builder for extraction. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/firmament/Mixin_FirmamentContentCapture.java` | 55L | Captures Firmament HUD draws for compat HUDs. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/firmament/Mixin_FirmamentHudMeta.java` | 20L | Firmament HUD position meta hook. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/midnightlib/Mixin_MidnightConfig.java` | 23L | Captures MidnightLib configs. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/midnightlib/SliderButtonAccessor.java` | 17L | Accessor for vanilla slider value. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/mlib/Mixin_MlibOverlays.java` | 30L | Meowdding lib overlay hook (compat HUDs). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/moulconfig/Mixin_ConfigProcessorDriver.java` | 37L | MoulConfig processor capture. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/moulconfig/Mixin_GuiOptionEditorDropdown.java` | 73L | MoulConfig dropdown values extraction. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/moulconfig/Mixin_GuiOptionEditorSlider.java` | 50L | MoulConfig slider bounds extraction. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/moulconfig/Mixin_MCConfigEditorIntegration_Firmament.java` | 32L | Firmament MoulConfig editor capture. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/moulconfig/Mixin_MoulConfigEditor.java` | 36L | MoulConfig editor capture. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/moulconfig/Mixin_MoulConfigProcessor.java` | 29L | MoulConfig processor capture. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/moulconfig/Mixin_PropertyImpl.java` | 31L | MoulConfig observable property sync. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/odin/Mixin_OdinModuleManager.java` | 30L | Odin modules capture + HUDs. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/osl/Mixin_OslConfigManager.java` | 25L | OSL (1.8.9) config capture. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/rconfig/Mixin_Configurations.java` | 29L | ResourcefulConfig capture. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/skyblocker/Mixin_SkyblockerFancyStatusBarsInstance.java` | 30L | Skyblocker status bars compat. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/skyblocker/Mixin_SkyblockerFancyStatusBarsStatic.java` | 30L | Skyblocker status bars compat (static). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/skyblocker/Mixin_SkyblockerLayerBuilder.java` | 25L | Skyblocker HUD layer compat. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/skyblocker/Mixin_SkyblockerWidgetManager.java` | 21L | Skyblocker tab widget compat. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/skyhanni/Mixin_SkyHanniRenderData.java` | 24L | SkyHanni GUI element compat. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/stella/Mixin_Stella.java` | 19L | Stella mod compat. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/tr7zw/Mixin_AbstractConfigScreen.java` | 24L | tr7zw config screen capture. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/ukulib/Mixin_BaseConfigScreen.java` | 28L | ukulib config screen capture. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/ukulib/ScreenAccessor.java` | 19L | Accessor for screen children. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/walksylib/Mixin_WalksyLib_ModEntryPointList.java` | 23L | WalksyLib mod entry capture. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/yacl/Mixin_YetAnotherConfigLib_Builder.java` | 25L | YACL builder capture. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_AttackEntityEvent.java` | 44L | Posts AttackEntityEvent from `MultiPlayerGameMode.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_BlockUpdateEvent.java` | 50L | Posts BlockUpdateEvent from `ClientPacketListener.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_ChatReceiveEvent.java` | 225L | Posts ChatReceiveEvent from `ChatComponent.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_ChatSendEvent.java` | 57L | Posts ChatSendEvent from `ClientPacketListener.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_DebugOpenEvent.java` | 52L | Posts DebugOpenEvent from `DebugScreenOverlay.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_FramebufferRenderEvent.java` | 55L | Posts FramebufferRenderEvent from `Minecraft.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_HudPrepareEvent.java` | 84L | Posts HudPrepareEvent from `Gui.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_HudRenderEvent.java` | 72L | Posts HudRenderEvent from `Hud.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_InitializationEvent.java` | 26L | Posts InitializationEvent from `Minecraft.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_KeyInputEvent.java` | 77L | Posts KeyInputEvent from `KeyboardHandler.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_ModernWindowFocusEvent.java` | 89L | Posts ModernWindowFocusEvent from `Window.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_MouseInputEvent.java` | 76L | Posts MouseInputEvent from `MouseHandler.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_MusicDucking.java` | 28L | Lowers music while OneConfig ambience plays. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_PlaceBlockEvent.java` | 54L | Posts PlaceBlockEvent from `BlockItem.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_PlayerInteractEvent_LeftAction.java` | 67L | Posts PlayerInteractEvent_LeftAction from `Minecraft.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_PlayerInteractEvent_RightAction.java` | 46L | Posts PlayerInteractEvent_RightAction from `Minecraft.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_PlayerTurnEvent.java` | 41L | Posts PlayerTurnEvent from `MouseHandler.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_ReceivePacketEvent.java` | 27L | Posts ReceivePacketEvent from `Connection.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_RenderLivingEntityEvent.java` | 119L | Posts RenderLivingEntityEvent from `LivingEntityRenderer.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_ResizeEvent.java` | 35L | Posts ResizeEvent from `Minecraft.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_ScreenOpenEvent_Fabric.java` | 31L | Posts ScreenOpenEvent_Fabric from `Gui.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_ServerJoinEvent.java` | 27L | Posts ServerJoinEvent from `ClientPacketListener.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_ShutdownEvent.java` | 23L | Posts ShutdownEvent from `Minecraft.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_SoundPlayedEvent.java` | 34L | Posts SoundPlayedEvent from `SoundManager.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_TickEvent.java` | 24L | Posts TickEvent from `Minecraft.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_WorldLoadEvent.java` | 45L | Posts WorldLoadEvent from `ClientLevel.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/events/Mixin_WorldUnloadEvent.java` | 82L | Posts WorldUnloadEvent from `Minecraft.class`. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/fixes/Mixin_CarryExclusiveFullscreen.java` | 31L | Carries exclusive-fullscreen setting across versions. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/fixes/Mixin_EffectTimerPlusLocation.java` | 40L | Fixes EffectTimerPlus crash recovery/location. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/fixes/Mixin_FixScoreboardErrorSpam.java` | 28L | Silences scoreboard error log spam. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/fixes/Mixin_KeepExclusiveFullscreen.java` | 50L | Stops Sodium/CWB re-enabling exclusive fullscreen at startup. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/fixes/Mixin_LegacyExclusiveFullscreen.java` | 48L | 1.8.9 fullscreen option compat. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/fixes/Mixin_LegacyVideoModeFormat.java` | 20L | 1.8.9 video mode string format compat. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/fixes/Mixin_MonitorNearestRefresh.java` | 59L | Picks nearest refresh-rate video mode. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/fixes/Mixin_RememberUnknownOptions.java` | 271L | Keeps unknown options.txt lines (from other versions) instead of wiping them. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/fixes/Mixin_SkipMalformedOptions.java` | 41L | One broken options.txt line no longer resets all options. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/init/package-info.java` | 3L | Package marker for init mixins. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/KeyMappingAccessor.java` | 20L | Accessor for KeyMapping key. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/KeyMappingCategoryAccessor.java` | 16L | Accessor for KeyMapping category. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/KeyMappingRegistryAccessor.java` | 28L | Accessor for KeyMapping registry map. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/Mixin_ControllingComboDisplay.java` | 49L | Shows combos in Controlling's keybind list. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/Mixin_ControllingKeyRecord.java` | 28L | Routes Controlling key recording to OneConfig recorder. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/Mixin_KeyBindsListRows.java` | 35L | 1.8.9 keybind list rows sizing. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/Mixin_KeyMappingResetDetect.java` | 33L | Detects vanilla reset of mirrored keybinds. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/Mixin_KeybindCategoryLabel.java` | 20L | Custom category labels in Controls. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/Mixin_KeybindComboDisplay.java` | 63L | Displays chord combos on vanilla key buttons. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/Mixin_KeybindConflictDetect.java` | 53L | Conflict detection incl. combos. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/Mixin_KeybindConflictScope.java` | 31L | Scopes conflict highlight per entry. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/Mixin_LegacySharedKeyCodes.java` | 42L | 1.8.9 shared key code handling. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/Mixin_OneConfigKeybindRebind.java` | 247L | Rebinding OneConfig keybinds from the vanilla Controls screen with combo recording. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/Mixin_OptionsLoadDetect.java` | 28L | Detects options.txt load. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/Mixin_OptionsSaveDetect.java` | 18L | Detects options.txt save. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/Mixin_OptionsSkipMirrors.java` | 32L | Keeps mirror keybinds out of options.txt. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/keybind/OptionsAccessor.java` | 14L | Accessor for Options internals. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/render/BossHealthOverlayAccessor.java` | 16L | Accessor for boss bars (editor footprint). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/render/HudSampleAccessor.java` | 113L | Accessor for vanilla Hud fields to sample positions. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/render/LegacyHudSampleAccessor.java` | 73L | 1.8.9 accessor variant. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/render/Mixin_HudFrameState.java` | 44L | Begins HUD frame (partial tick, pointer) before HUD render. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/render/Mixin_VanillaHudElements.java` | 283L | Hide/replace/intercept vanilla HUD elements (crosshair, attack indicator, effects, scoreboard, actionbar, title, held item name, vignette). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/render/Mixin_VanillaHudFootprint.java` | 79L | Records draw footprints of vanilla HUD elements (GuiRenderState) for editor outlines. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/render/Mixin_VanillaHudFootprintImmediate.java` | 108L | Same for immediate GuiGraphics drawing. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/render/Mixin_VanillaHudFootprintLegacyGameGui.java` | 38L | 1.8.9 footprint. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/render/Mixin_VanillaHudFootprintLegacyGuiElement.java` | 49L | 1.8.9 footprint. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/render/Mixin_VanillaHudFootprintLegacyItemRenderer.java` | 19L | 1.8.9 footprint. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/render/Mixin_VanillaHudFootprintLegacyTextRenderer.java` | 20L | 1.8.9 footprint. |
| `minecraft/src/test/java/org/polyfrost/oneconfig/test/mixin/MixinAuditErrorCollector.java` | 87L | Collects mixin apply errors in audit test. |
| `minecraft/src/test/java/org/polyfrost/oneconfig/test/mixin/MixinAuditTest.java` | 187L | Applies every mixin against MC classes to catch broken targets. |
| `minecraft/src/test/java/org/polyfrost/oneconfig/test/mixin/MixinTargetScanner.java` | 220L | Scans mixin targets for the audit. |

### minecraft (mixins: universal mod toggles) (65 files)

| Path | Size | What it does |
|---|---|---|
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_AppleSkinHud.java` | 22L | Universal mod-toggle gate for AppleSkinHud: hooks `squeek.appleskin.client.HUDOverlayHandler` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_AppleSkinTooltip.java` | 18L | Universal mod-toggle gate for AppleSkinTooltip: hooks `squeek.appleskin.client.TooltipOverlayHandler` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_BetterHurtCam.java` | 35L | Universal mod-toggle gate for BetterHurtCam: hooks `net.uku3lig.betterhurtcam.BetterHurtCam` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_Blur.java` | 28L | Universal mod-toggle gate for Blur: hooks `eu.midnightdust.blur.Blur` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_BlurAnimation.java` | 23L | Universal mod-toggle gate for BlurAnimation: hooks `eu.midnightdust.blur.animations.AbstractAnimationHandler` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_Bobby.java` | 22L | Universal mod-toggle gate for Bobby: hooks `de.johni0702.minecraft.bobby.Bobby` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_ChatBlockLegacy.java` | 23L | Universal mod-toggle gate for ChatBlockLegacy: hooks `tomeko.chatblock.chat.Chat` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_ChatBlockReceiving.java` | 18L | Universal mod-toggle gate for ChatBlockReceiving: hooks `tomeko.chatblock.chat.BlockReceivingMessages` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_ChatBlockSending.java` | 18L | Universal mod-toggle gate for ChatBlockSending: hooks `tomeko.chatblock.chat.BlockSendingWords` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_Controlify.java` | 21L | Universal mod-toggle gate for Controlify: hooks `dev.isxander.controlify.Controlify` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_DetailArmorBar.java` | 22L | Universal mod-toggle gate for DetailArmorBar: hooks `com.redlimerl.detailab.compat.ModCompatibility` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_DetailArmorBarDurability.java` | 22L | Universal mod-toggle gate for DetailArmorBarDurability: hooks `com.redlimerl.detailab.events.DurabilityNotificationHandler` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_DetailArmorBarInventory.java` | 22L | Universal mod-toggle gate for DetailArmorBarInventory: hooks `com.redlimerl.detailab.render.InventoryArmorOverlayRenderer` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_DetailArmorBarRenderer.java` | 22L | Universal mod-toggle gate for DetailArmorBarRenderer: hooks `com.redlimerl.detailab.render.ArmorBarRenderer` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_DetailArmorBarVanilla.java` | 30L | Universal mod-toggle gate for DetailArmorBarVanilla: hooks `Gui.class` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_EffectTimerPlusSave.java` | 18L | Universal mod-toggle gate for EffectTimerPlusSave: hooks `dev.terminalmc.effecttimerplus.config.Config` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_Flashback.java` | 18L | Universal mod-toggle gate for Flashback: hooks `com.moulberry.flashback.Flashback` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_Freelook.java` | 21L | Universal mod-toggle gate for Freelook: hooks `org.codeberg.chromatic.freelook.handler.FreelookHandler` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_GammaUtilsGamma.java` | 28L | Universal mod-toggle gate for GammaUtilsGamma: hooks `io.github.sjouwer.gammautils.config.ModConfig$GammaSettings` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_GammaUtilsGammaManager.java` | 18L | Universal mod-toggle gate for GammaUtilsGammaManager: hooks `io.github.sjouwer.gammautils.GammaManager` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_GammaUtilsNightVision.java` | 22L | Universal mod-toggle gate for GammaUtilsNightVision: hooks `io.github.sjouwer.gammautils.config.ModConfig$NightVisionSettings` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_GammaUtilsNightVisionManager.java` | 18L | Universal mod-toggle gate for GammaUtilsNightVisionManager: hooks `io.github.sjouwer.gammautils.NightVisionManager` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_HyBedWarsConfig.java` | 22L | Universal mod-toggle gate for HyBedWarsConfig: hooks `tomeko.hybedwars.config.HyBedWarsConfig` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_HyBedWarsHud.java` | 22L | Universal mod-toggle gate for HyBedWarsHud: hooks `tomeko.hybedwars.hud.BedwarsResourceDisplay` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_HyBedWarsLocation.java` | 22L | Universal mod-toggle gate for HyBedWarsLocation: hooks `tomeko.hybedwars.location.HypixelPackets` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_HyBridgeConfig.java` | 22L | Universal mod-toggle gate for HyBridgeConfig: hooks `tomeko.hybridge.config.HyBridgeConfig` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_HyBridgeLocation.java` | 22L | Universal mod-toggle gate for HyBridgeLocation: hooks `tomeko.hybridge.location.HypixelPackets` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_HyChatterConfig.java` | 22L | Universal mod-toggle gate for HyChatterConfig: hooks `tomeko.hychatter.config.HyChatterConfig` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_HyChatterLocation.java` | 22L | Universal mod-toggle gate for HyChatterLocation: hooks `tomeko.hychatter.utils.HypixelPackets` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_HyChatterWaypoints.java` | 22L | Universal mod-toggle gate for HyChatterWaypoints: hooks `tomeko.hychatter.waypoints.WaypointRenderer` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_HyInfoLocation.java` | 22L | Universal mod-toggle gate for HyInfoLocation: hooks `tomeko.hyinfo.location.HypixelPackets` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_HyInfoNametags.java` | 22L | Universal mod-toggle gate for HyInfoNametags: hooks `tomeko.hyinfo.stats.NametagStats` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_HyLobby.java` | 22L | Universal mod-toggle gate for HyLobby: hooks `tomeko.hylobby.location.HypixelPackets` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_Jade.java` | 25L | Universal mod-toggle gate for Jade: hooks Jade WailaConfig$General/ConfigGeneral so the card switch can hide its overlay. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_LambDynamicLights.java` | 25L | Universal mod-toggle gate for LambDynamicLights: hooks `dev.lambdaurora.lambdynlights.DynamicLightsConfig` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_LambdaBetterGrassLayer.java` | 22L | Universal mod-toggle gate for LambdaBetterGrassLayer: hooks `dev.lambdaurora.lambdabettergrass.LambdaBetterGrass` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_LambdaBetterGrassMode.java` | 25L | Universal mod-toggle gate for LambdaBetterGrassMode: hooks `dev.lambdaurora.lambdabettergrass.LBGConfig` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_LegacySkinLayers.java` | 22L | Universal mod-toggle gate for LegacySkinLayers: hooks `org.polyfrost.skinlayers.skin.SkinMeshCache` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_LegacyWaveyCapes.java` | 22L | Universal mod-toggle gate for LegacyWaveyCapes: hooks `org.polyfrost.waveycapes.CapeLayer` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_MidnightLoad.java` | 18L | Universal mod-toggle gate for MidnightLoad: hooks `eu.midnightdust.lib.config.MidnightConfig` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_MidnightSave.java` | 19L | Universal mod-toggle gate for MidnightSave: hooks `eu.midnightdust.lib.config.MidnightConfig` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_MountOpacity.java` | 22L | Universal mod-toggle gate for MountOpacity: hooks `dev.microcontrollers.mountopacity.hook.EntityHook` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_PresenceFootsteps.java` | 22L | Universal mod-toggle gate for PresenceFootsteps: hooks `eu.ha3.presencefootsteps.PFConfig` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_Sciophobia.java` | 22L | Universal mod-toggle gate for Sciophobia: hooks `dev.microcontrollers.sciophobia.config.SciophobiaConfig` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_ShulkerBoxTooltip.java` | 29L | Universal mod-toggle gate for ShulkerBoxTooltip: hooks `com.misterpemodder.shulkerboxtooltip.ShulkerBoxTooltipClient` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_ShulkerBoxTooltipJoin.java` | 19L | Universal mod-toggle gate for ShulkerBoxTooltipJoin: hooks `com.misterpemodder.shulkerboxtooltip.impl.network.ClientNetworking` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_ShulkerBoxTooltipSave.java` | 23L | Universal mod-toggle gate for ShulkerBoxTooltipSave: hooks `com.misterpemodder.shulkerboxtooltip.impl.config.ConfigurationHandler` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_SkinLayers.java` | 27L | Universal mod-toggle gate for SkinLayers: hooks `dev.tr7zw.skinlayers.SkinUtil` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_SkinLayersHeads.java` | 22L | Universal mod-toggle gate for SkinLayersHeads: hooks `dev.tr7zw.skinlayers.SkullRendererCache$ItemSettings` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_SkinLayersSkulls.java` | 29L | Universal mod-toggle gate for SkinLayersSkulls: hooks `SkullBlockEntity.class` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_StatusEffectBars.java` | 22L | Universal mod-toggle gate for StatusEffectBars: hooks `io.github.a5b84.statuseffectbars.StatusEffectBarRenderer` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_Tipper.java` | 20L | Universal mod-toggle gate for Tipper: hooks `org.codeberg.awruff.tipper.Tipper` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_TooltipScroll.java` | 33L | Universal mod-toggle gate for TooltipScroll: hooks `com.provismet.tooltipscroll.ScrollTracker` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_Viewmodel.java` | 22L | Universal mod-toggle gate for Viewmodel: hooks `net.cyberflame.viewmodel.settings.SettingType` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_VignetteAir.java` | 22L | Universal mod-toggle gate for VignetteAir: hooks `org.codeberg.chromatic.vignettetweaks.config.VignetteConfig$Air` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_VignetteHealth.java` | 22L | Universal mod-toggle gate for VignetteHealth: hooks `org.codeberg.chromatic.vignettetweaks.config.VignetteConfig$Health` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_VignetteHunger.java` | 22L | Universal mod-toggle gate for VignetteHunger: hooks `org.codeberg.chromatic.vignettetweaks.config.VignetteConfig$Hunger` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_VignetteTotem.java` | 22L | Universal mod-toggle gate for VignetteTotem: hooks `org.codeberg.chromatic.vignettetweaks.config.VignetteConfig$Totem` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_WWaypoints.java` | 17L | Universal mod-toggle gate for WWaypoints: hooks `com.wwaypoints.client.ServerFeaturePolicy` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_WWaypointsToasts.java` | 22L | Universal mod-toggle gate for WWaypointsToasts: hooks `com.wwaypoints.client.screen.UiToastRenderer` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_WaveyCapes.java` | 79L | Universal mod-toggle gate for WaveyCapes: hooks `dev.tr7zw.waveycapes.renderlayers.CustomCapeRenderLayer` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_YaclLoad.java` | 18L | Universal mod-toggle gate for YaclLoad: hooks `dev.isxander.yacl3.config.v2.impl.ConfigClassHandlerImpl` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_YaclSave.java` | 18L | Universal mod-toggle gate for YaclSave: hooks `dev.isxander.yacl3.config.v2.impl.ConfigClassHandlerImpl` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_Zoomify.java` | 37L | Universal mod-toggle gate for Zoomify: hooks `dev.isxander.zoomify.Zoomify` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/compat/toggle/Mixin_Toggle_ZoomifySpyglass.java` | 29L | Universal mod-toggle gate for ZoomifySpyglass: hooks `AbstractClientPlayer.class` so OneConfig's card switch (ModToggles.isEnabled) can switch the mod off. |

### minecraft (platform impl, UI hosting, internals, build) (71 files)

| Path | Size | What it does |
|---|---|---|
| `minecraft/.gitignore` | 19B | Ignore per-node build dirs. |
| `minecraft/README.md` | 732B | Explains the Stonecutter single-source multi-version setup. |
| `minecraft/build.gradle.kts` | 3L | Stub build for the minecraft parent project. |
| `minecraft/fabric.gradle.kts` | 9L | Node buildscript for unobfuscated Fabric (>= 26.1, official names). |
| `minecraft/fabric.obf.gradle.kts` | 11L | Node buildscript for obfuscated Fabric (< 26.1, intermediary/Mojmap remap). |
| `minecraft/gradle.properties` | 187B | Per-node gradle properties. |
| `minecraft/ornithe.gradle.kts` | 66L | Node buildscript for Ornithe 1.8.9 (Feather mappings, OSL, injected interfaces). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/api/commands/v1/factories/annotated/Command.java` | 52L | @Command annotation (class = command). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/api/commands/v1/factories/annotated/Handler.java` | 24L | @Handler executor method annotation. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/api/commands/v1/factories/annotated/Param.java` | 50L | @Param named parameter annotation. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/api/hypixel/v1/internal/HypixelApiInternalsImpl.java` | 69L | Hypixel Mod API packet handlers per version. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/api/platform/v1/internal/CompatibilityPlatformImpl.java` | 135L | Impl: mod loaded checks, options, version quirks. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/api/platform/v1/internal/DesktopPlatformImpl.java` | 65L | Impl: open URI/file off-thread via OS commands. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/api/platform/v1/internal/I18nPlatformImpl.java` | 83L | Impl: I18n lookups. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/api/platform/v1/internal/KeysImpl.java` | 444L | Impl: GLFW/SDL key codes + names (444 lines). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/api/platform/v1/internal/LoaderPlatformImpl.java` | 49L | Impl: Fabric/OSL loader info. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/api/platform/v1/internal/OptionsImpl.java` | 13L | Impl: gui scale etc. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/api/platform/v1/internal/ScreenPlatformImpl.java` | 171L | Impl: screens, UI thread, window metrics, message boxes. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/api/ui/v1/api/internal/TinyFdApiImpl.java` | 580L | Native dialogs impl (TinyFD or SDL_Dialog callbacks) - 580 lines. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/api/ui/v1/keybind/internal/MinecraftKeybindBridgeImpl.java` | 485L | Mirrors OneConfig keybinds as vanilla KeyMappings in Controls menu (combos shown via mixins). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/api/ui/v1/keybind/internal/MinecraftKeybindCodec.java` | 227L | Key code <-> key.keyboard.* names; GLFW vs SDL scancodes. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/ClassPreloader.java` | 161L | Preloads classes (open-classes.txt) and glyphs (open-glyphs.txt) recorded from a menu open, to kill first-open stutter. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/LegacyVanillaHudSampler.java` | 204L | 1.8.9: samples vanilla HUD element bounds for the editor. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/MainMenuFpsSampler.java` | 181L | Uncaps main-menu FPS (refresh+60), ignores unfocused, settles 2 s; PolyPlus aware. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/OneConfig.java` | 494L | Client entrypoint: init order, keybinds, tab-list check, HUD render hooks, Gnetum ordering. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/OneConfigEarlyMixinInit.java` | 77L | Mixin plugin for early init mixins. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/OneConfigMixinInit.java` | 263L | Mixin plugin: applies compat/toggle mixins only when target mods/versions are present. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/OneConfigPreLaunch.java` | 16L | Fabric preLaunch entrypoint (early setup). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/VanillaHudSampler.java` | 152L | Samples vanilla HUD element bounds (boss bar, scoreboard, action bar, titles) for editor outlines. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/ui/keybind/KeybindConflicts.java` | 184L | Auto-unbinds keys conflicting with OneConfig's key once per keybind (remembered in keybind-conflicts.json). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/ui/keybind/OneConfigKeybindRecorder.java` | 15L | Interface so external recorders push keys into combo recording. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/ui/sound/OneConfigSoundPackSource.java` | 135L | Built-in pack exposing downloaded UI sounds to the sound engine. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/utils/ArgentumFullscreen.java` | 42L | Argentum (1.8.9 window lib) fullscreen sync. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/utils/ComponentHelper.java` | 114L | Component <-> Adventure conversion helpers. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/utils/LegacyVideoModeFormat.java` | 62L | Parse/format video modes across versions. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/utils/MacExclusiveFullscreenReset.java` | 50L | One-time macOS exclusive fullscreen reset. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/utils/MoulConfigGuiOptionEditorDropdownAccessor.java` | 16L | Duck interface for MoulConfig dropdown. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/utils/MoulConfigProcessorAccessor.java` | 12L | Duck interface for MoulConfig processor. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/utils/SdlClipboardImpl.java` | 119L | SDL clipboard implementation. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/api/commands/v1/CommandManager.kt` | 122L | Registers OneConfig commands (Brigadier). |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/api/commands/v1/factories/CommandFactory.kt` | 13L | Interface to create commands from objects. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/api/commands/v1/factories/annotated/AnnotationCommandFactory.kt` | 232L | @Command/@Handler/@Param annotation -> Brigadier tree with aliases/subcommands. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/api/hud/v1/LegacyHud.kt` | 25L | LegacyHud: HUD drawn with vanilla rendering (limited customisation). |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/internal/OneConfigUIBridgeImpl.kt` | 96L | Builds/shows OneConfigUIScreen. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/internal/OneConfigUIPlayerHeadBridgeImpl.kt` | 61L | Player head images from skin manager. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/platform/HudFrameHooks.kt` | 57L | Per-frame HUD hooks: partial tick + pointer feeding with failure guard. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/platform/OneConfigComposeOptions.kt` | 74L | Compose host options (focus ring halo etc.). |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/platform/OneConfigComposeScreen.kt` | 162L | Public full-window Compose screen base (theme, Escape, hosts, blur fade 250 ms, RenderMode). |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/platform/OneConfigScreens.kt` | 73L | display/current/preventReplacement for screens on every version. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/platform/VanillaHud.kt` | 204L | API: hide/replace vanilla HUD elements, intercept crosshair/attack indicator, move attack indicator (AutoCloseable claims). |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/platform/VanillaKeybinds.kt` | 16L | Expose vanilla KeyMapping as a OneConfig Property. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ComponentUtil.kt` | 51L | Component helpers. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/l10n/CommunityTranslations.kt` | 207L | Downloads community translations manifest/files from translations.r2.polyfrost.org. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/components/effect/MinecraftEffectCatalogService.kt` | 139L | Status effect registry catalog for @EffectList. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/components/item/MinecraftItemCatalogService.kt` | 65L | Item registry catalog for @ItemList. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/compose/McFontService.kt` | 24L | Loads Poppins weights/italics and fonts into the font manager. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/compose/OneConfigComposeHooks.kt` | 64L | Feeds toast/HUD-click input from Minecraft into Compose. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/compose/impls/HudEditorUIScreen.kt` | 281L | HUD editor screen (warm scene, undo reset, no-world HUD prep). |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/compose/impls/OneConfigUIScreen.kt` | 629L | Main menu screen (warm scene, open animation 250 ms, quick-search mode, mouse back/forward history). |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/hud/CompatOverlayRenderer.kt` | 41L | Renders compat overlay HUDs. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/hud/LegacyHudRenderer.kt` | 146L | Renders legacy HUDs with a reused frame list (no CME). |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/keybind/MinecraftKeybindModeTransitions.kt` | 173L | Reentrant-locked options.save capture during keybind mode transitions. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/keybind/MinecraftKeybindProfiles.kt` | 179L | Per-profile vanilla keybinds. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/keybind/MinecraftKeybindProvider.kt` | 221L | Discovers all vanilla/mod KeyMappings into groups for Keybinds page. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/keybind/VanillaKeyMappingProperties.kt` | 152L | Property wrappers over vanilla KeyMappings. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/sound/ExternalSounds.kt` | 142L | Downloads large UI sounds (SHA-1 manifest) into a built-in pack. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/sound/McUiSoundService.kt` | 376L | UI sound + ambience playback with fades (80/30 ticks), stall detection. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/sound/UiSoundDucking.kt` | 29L | Ducks other audio while UI ambience plays (400 ms fade). |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/utils/v1/dsl/mc.kt` | 33L | mc DSL: Minecraft instance shortcuts. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/utils/v1/dsl/screens.kt` | 89L | Screen open/close DSL helpers. |
| `minecraft/stonecutter.gradle.kts` | 286L | Stonecutter controller: active node 26.3-fabric, compat constants (yacl_compat, sdl, skyblock...), string replacements per version (GuiGraphics->GuiGraphicsExtractor, Identifier/ResourceLocation, 1.8.9 legacy shims). |

### minecraft (resources) (43 files)

| Path | Size | What it does |
|---|---|---|
| `minecraft/src/main/resources/META-INF/licenses/twelvemonkeys.txt` | 1545B | TwelveMonkeys ImageIO license. |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.hypixel.v1.internal.HypixelApiInternals` | 71B | ServiceLoader binding (Hypixel internals impl / test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform` | 76B | ServiceLoader binding for CompatibilityPlatform (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.platform.v1.DesktopPlatform` | 68B | ServiceLoader binding for DesktopPlatform (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.platform.v1.I18nPlatform` | 65B | ServiceLoader binding for I18nPlatform (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.platform.v1.LoaderPlatform` | 67B | ServiceLoader binding for LoaderPlatform (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.platform.v1.ScreenPlatform` | 67B | ServiceLoader binding for ScreenPlatform (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.ui.v1.OneConfigUIBridge` | 66B | ServiceLoader binding for OneConfigUIBridge (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.ui.v1.api.TinyFdApi` | 62B | ServiceLoader binding for TinyFdApi (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.ui.v1.internal.OneConfigUIComponentsBridge` | 76B | ServiceLoader binding for OneConfigUIComponentsBridge (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.ui.v1.internal.OneConfigUIExtensionsBridge` | 76B | ServiceLoader binding for OneConfigUIExtensionsBridge (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.ui.v1.internal.OneConfigUIFeedbackBridge` | 74B | ServiceLoader binding for OneConfigUIFeedbackBridge (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.ui.v1.internal.OneConfigUIGlassBridge` | 71B | ServiceLoader binding for OneConfigUIGlassBridge (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.ui.v1.internal.OneConfigUIKeybindBridge` | 73B | ServiceLoader binding for OneConfigUIKeybindBridge (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.ui.v1.internal.OneConfigUIKeybindRecordingBridge` | 82B | ServiceLoader binding for OneConfigUIKeybindRecordingBridge (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.ui.v1.internal.OneConfigUIPlayerHeadBridge` | 76B | ServiceLoader binding for OneConfigUIPlayerHeadBridge (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.ui.v1.internal.OneConfigUISearchBridge` | 72B | ServiceLoader binding for OneConfigUISearchBridge (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.ui.v1.keybind.MinecraftKeybindBridge` | 79B | ServiceLoader binding for MinecraftKeybindBridge (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.api.ui.v1.keybind.internal.KeybindCodec` | 74B | ServiceLoader binding for KeybindCodec (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.internal.ui.components.effect.EffectCatalogService` | 85B | ServiceLoader binding for EffectCatalogService (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.internal.ui.components.item.ItemCatalogService` | 81B | ServiceLoader binding for ItemCatalogService (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.internal.ui.sound.UiSoundService` | 60B | ServiceLoader binding for UiSoundService (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/META-INF/services/org.polyfrost.oneconfig.utils.v1.SdlClipboard` | 57B | ServiceLoader binding for SdlClipboard (interface -> per-version impl or test fake). |
| `minecraft/src/main/resources/assets/minecraft/shaders/post/fade_in_blur.json` | 1224B | Post-effect chain: fade-in blur behind menus. |
| `minecraft/src/main/resources/assets/minecraft/shaders/program/fade_in_blur.fsh` | 918B | Fade-in blur fragment shader. |
| `minecraft/src/main/resources/assets/minecraft/shaders/program/fade_in_blur.json` | 833B | Shader program definition. |
| `minecraft/src/main/resources/assets/oneconfig/lang/en_us.json` | 71657B | 1172 English strings (HUD 242, prefs 140, pages, themes, profiles, palette, keymap, tour...). |
| `minecraft/src/main/resources/assets/oneconfig/open-classes.txt` | 136473B | Recorded class list preloaded at startup (136 KB). |
| `minecraft/src/main/resources/assets/oneconfig/open-glyphs.txt` | 29023B | Recorded glyph list pre-rasterised at startup. |
| `minecraft/src/main/resources/assets/oneconfig/sounds.json` | 1168B | Sound event definitions for UI sounds. |
| `minecraft/src/main/resources/assets/oneconfig/sounds/external_sounds.json` | 592B | Manifest (SHA-1) of externally downloaded sounds. |
| `minecraft/src/main/resources/assets/oneconfig/sounds/ui/click.ogg` | 5203B | UI click sound. |
| `minecraft/src/main/resources/assets/oneconfig/sounds/ui/close.ogg` | 34762B | Menu close sound. |
| `minecraft/src/main/resources/assets/oneconfig/sounds/ui/open.ogg` | 34420B | Menu open sound. |
| `minecraft/src/main/resources/assets/oneconfig/sounds/ui/slider.ogg` | 5240B | Slider tick sound. |
| `minecraft/src/main/resources/assets/oneconfig/textures/gui/sprites/pause_menu.png` | 662B | Pause menu button sprite. |
| `minecraft/src/main/resources/fabric.mod.json` | 1433B | Mod metadata: id oneconfig, provides oneconfigv1, entrypoints client/modmenu/preLaunch, breaks old versions of Polyfrost mods. |
| `minecraft/src/main/resources/mixins.oneconfigv1.init.json` | 237B | Early init mixin config. |
| `minecraft/src/main/resources/mixins.oneconfigv1.json` | 1902B | Main mixin config (plugin OneConfigMixinInit, events/fixes/keybind mixins). |
| `minecraft/src/main/resources/oneconfig-icon.png` | 451592B | Mod icon. |
| `minecraft/src/main/resources/oneconfigv1.classtweaker` | 7839B | Access widener/class tweaker entries. |
| `minecraft/src/main/resources/pack.mcmeta` | 233B | Built-in resource pack metadata. |
| `minecraft/src/test/resources/log4j2.xml` | 17B | Test logging config. |

### minecraft (tests + dev-only test mods) (17 files)

| Path | Size | What it does |
|---|---|---|
| `minecraft/src/main/java/org/polyfrost/oneconfig/test/TestCommand_Test.java` | 115L | Dev-only test command. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/test/TestConfig_Test.java` | 943L | Dev-only giant config exercising every option type (943 lines). |
| `minecraft/src/main/java/org/polyfrost/oneconfig/test/TestLegacyHud_Test.java` | 113L | Dev-only legacy HUD sample. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/test/TestMod_Test.java` | 54L | Dev-only test mod entry. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/test/package-info.java` | 31L | Test package doc: *_Test classes excluded from builds. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/test/ComposeUiCheck_Test.kt` | 116L | Dev-only UI check screen. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/test/ComposeUiHarness_Test.kt` | 471L | Dev-only harness rendering every kit component. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/test/TestItemHud_Test.kt` | 93L | Dev-only item HUD sample. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/test/TestKtConfig.kt` | 38L | Dev-only KtConfig sample. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/test/TestTilePicker_Test.kt` | 128L | Dev-only tile picker sample. |
| `minecraft/src/test/java/org/polyfrost/oneconfig/api/ui/v1/api/internal/TinyFdApiImplTest.java` | 81L | Test: native dialog impl filter parsing. |
| `minecraft/src/test/java/org/polyfrost/oneconfig/api/ui/v1/keybind/internal/MinecraftKeybindCodecTest.java` | 72L | Test: key name codec. |
| `minecraft/src/test/java/org/polyfrost/oneconfig/internal/utils/LegacyVideoModeFormatTest.java` | 46L | Test: video mode format. |
| `minecraft/src/test/kotlin/org/polyfrost/oneconfig/api/commands/v1/factories/annotated/AnnotationCommandFactorySubcommandTest.kt` | 47L | Test: subcommands. |
| `minecraft/src/test/kotlin/org/polyfrost/oneconfig/api/commands/v1/factories/annotated/AnnotationCommandFactoryTest.kt` | 47L | Test: annotated commands. |
| `minecraft/src/test/kotlin/org/polyfrost/oneconfig/api/commands/v1/factories/annotated/AnnotationCommandFactoryUnknownParamTest.kt` | 36L | Test: unknown param skipping. |
| `minecraft/src/test/kotlin/org/polyfrost/oneconfig/internal/ui/keybind/MinecraftKeybindModeTransitionsTest.kt` | 316L | Test: keybind mode transitions. |

### minecraft (third-party compat) (48 files)

| Path | Size | What it does |
|---|---|---|
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/compat/ConfigEntrypoints.java` | 630L | Runs oneconfig:config entrypoints, tracks construction depth/caller, skip/retry logic. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/compat/HotwireLifecycle.java` | 196L | Keeps configs/cards/HUDs/handlers intact when Hotwire hot-unloads/reloads mods. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/compat/ModMenuShimLoader.java` | 48L | Loads the bundled Mod Menu API shim when Mod Menu is absent. |
| `minecraft/src/main/java/org/polyfrost/oneconfig/internal/compat/toggle/ToggleHooks.java` | 298L | Validates that toggle mixins fit installed mod builds; guard hooks that keep masks off disk. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/ArmorHudCompat.kt` | 538L | uku's Armor HUD as OneConfig HUD. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/AxolotlClientConfigCompat.kt` | 385L | AxolotlClient config -> OneConfig tree. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/ClothConfigCompat.kt` | 672L | Cloth Config / AutoConfig -> OneConfig tree (672 lines). |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/CompatHudToggle.kt` | 22L | Finds enabled/show/visible boolean in compat HUD options. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/CompatIds.kt` | 43L | Stable ids for compat mods. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/CompatItems.kt` | 14L | Item <-> id helpers for compat. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/CompatLoader.kt` | 253L | Orchestrates compat extraction per mod, skip/retry, mod list reload. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/DandelionCompat.kt` | 391L | Dandelion (Skyblocker) config -> tree. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/FirmamentHudCompat.kt` | 399L | Firmament HUDs as OneConfig HUDs. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/GuiOptionEditorSliderAccessor.kt` | 6L | MoulConfig slider accessor. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/HotwireBridgeImpl.kt` | 149L | Hotwire API bridge (only loaded with Hotwire). |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/KaleidoCompat.kt` | 424L | Kaleido config -> tree. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/MidnightLibCompat.kt` | 599L | MidnightLib config -> tree. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/MlibCompat.kt` | 201L | Meowdding lib HUD compat. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/ModMenuCompat.kt` | 200L | Mod Menu config screens as cards; warm-up of screens. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/ModMenuEntrypoint.kt` | 67L | OneConfig's own Mod Menu entry. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/MoulConfigCompat.kt` | 497L | MoulConfig -> tree with visibility wiring. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/MoulConfigDispatch.kt` | 60L | Dispatch to relocated MoulConfig compat copies. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/MoulPropertyBuilder.kt` | 159L | Builds properties from MoulConfig options. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/OdinCompat.kt` | 373L | Odin modules/HUDs/keybind conflicts. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/OslConfigCompat.kt` | 291L | OSL config -> tree (1.8.9). |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/PauseMenuButton.kt` | 44L | OneConfig icon button next to Options in pause menu (20 px, 16 px icon, 4 px gap). |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/RConfigCompat.kt` | 544L | ResourcefulConfig -> tree. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/SkyHanniHudCompat.kt` | 363L | SkyHanni HUDs as OneConfig HUDs. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/SkyblockerCompat.kt` | 608L | Skyblocker bars compat. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/SkyblockerWidgetCompat.kt` | 320L | Skyblocker tab widgets compat. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/StellaCompat.kt` | 316L | Stella HUDs compat. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/Tr7zwConfigCompat.kt` | 239L | tr7zw mods config -> tree. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/UkulibCompat.kt` | 595L | ukulib WidgetCreator screens -> tree. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/WWaypointsBridge.kt` | 361L | Reflective bridge into closed-source wWaypoints. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/WWaypointsCompat.kt` | 1182L | wWaypoints options as native page (1182 lines), server-locked options shown locked. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/WalksyLibCompat.kt` | 569L | WalksyLib config -> tree. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/YACLCompat.kt` | 1179L | YACL -> tree (1179 lines), change flags, live updates. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/toggle/ConfigMask.kt` | 385L | Turns mods 'off' by swapping their config fields to vanilla-like values while off, without saving the mask. |
| `minecraft/src/main/kotlin/org/polyfrost/oneconfig/internal/compat/toggle/ModGates.kt` | 695L | Universal card switch for 40+ mods without their own toggle (gates + masks + special cases like Freelook, Flashback). |
| `minecraft/src/modMenuShim/java/com/terraformersmc/modmenu/api/ConfigScreenFactory.java` | 8L | Mod Menu API shim interface. |
| `minecraft/src/modMenuShim/java/com/terraformersmc/modmenu/api/ModMenuApi.java` | 45L | Mod Menu API shim interface. |
| `minecraft/src/modMenuShim/java/com/terraformersmc/modmenu/api/UpdateChannel.java` | 23L | Mod Menu API shim enum. |
| `minecraft/src/modMenuShim/java/com/terraformersmc/modmenu/api/UpdateChecker.java` | 8L | Mod Menu API shim interface. |
| `minecraft/src/modMenuShim/java/com/terraformersmc/modmenu/api/UpdateInfo.java` | 17L | Mod Menu API shim interface. |
| `minecraft/src/modMenuShim/java/org/polyfrost/oneconfig/internal/compat/ModMenuApiCompat.java` | 146L | Reads modmenu entrypoints without Mod Menu installed. |
| `minecraft/src/test/java/org/polyfrost/oneconfig/internal/compat/ConfigEntrypointsTest.java` | 190L | Test: config entrypoint handling. |
| `minecraft/src/test/java/org/polyfrost/oneconfig/internal/compat/HotwireContractTest.java` | 74L | Test: reflective names Hotwire relies on stay stable. |
| `minecraft/src/test/java/org/polyfrost/oneconfig/internal/compat/toggle/ToggleHooksTest.java` | 100L | Test: toggle hook fitting logic. |
