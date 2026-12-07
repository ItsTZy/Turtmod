# OneConfig `modules/internal` - full code inventory and notes

Source: Polyfrost OneConfig v1 branch, `OneConfig/modules/internal` (LGPL-3.0 + Additional Terms). Read-only research, ideas only, no code copied into TurtMod.

What this module is: the whole OneConfig in-game UI (Compose for Minecraft via "polycompose"), built on top of the hud / events / notifications modules but without depending on Minecraft classes. The pages are Mods, Profiles, Keybinds, Hotwire (live mod manager), Themes, Preferences, Changelog and Credits. Beside them sit a HUD "Design Studio" editor, Ctrl+K command palette, a minimal search-only menu, a themes system with liquid glass, UI sounds, and a background search index.

Coverage: **226 files** in total. 176 main sources (174 Kotlin + 2 Java), 24 resources, 23 test files and 3 root files. Every file is listed below with a one-line description, grouped by package. Detailed notes follow each group.

Size hot spots: `HudDesignStudio.kt` 6061 lines, `ConfigScreen.kt` 1920, `Profiles.kt` 1182, `OneConfigConfig.java` 1085, `Mods.kt` 975, `ColorOption.kt` 966, `Hotwire.kt` 882, `HudIsland.kt` 868, `KeybindKeymap.kt` 861.

---

## Area: module root, build, configs (Java), API bridge impls

### Files
- `.gitignore` - ignores `/config` and `/oneconfig` run folders.
- `README.md` - says module is the actual OneConfig UI implementation, fully internal/volatile, not MC-dependent (faster builds); package is `org.polyfrost.oneconfig.internal` not `api`.
- `build.gradle.kts` - Compose compiler plugin + kotlinx-serialization; depends on hud/events/notifications modules, polycompose (Compose-for-Minecraft), JetBrains compose navigation/lifecycle/viewmodel, commonmark (Markdown parser for changelog). Copies root CHANGELOG.md into assets at build. Java 21 toolchain; tests run in a wiped `build/test-run` dir.
- `src/main/java/.../internal/OneConfigConfig.java` - the "Preferences" config (oneconfig.json): open keybinds, ~17 HUD-editor keybinds, HUD toggle-all key, search/palette keys, sounds, remember-last-page, first-launch message, migrations.
- `src/main/java/.../internal/ThemeConfig.java` - "Themes" config (themes.json): active theme, accent color, master Animations switch, UI scale, reduce transparency, reduced motion, open/close anim + duration, page anims, pixel grid, page/sidebar/glow opacity, background blur, sound theme, glass tint, palette accents; migration of these keys out of oneconfig.json.
- `src/main/kotlin/.../api/ui/v1/internal/OneConfigUIComponentsBridgeImpl.kt` - implements the public UI API bridge: theme provider, themed shapes, icon overrides per theme, Text (legacy section-sign strings, AnnotatedString, MC Component), Chip, IconButton (auto tooltip label), Tooltip, onClick modifier that plays click sound, popup surfaces (glass/blur), fading edges, colour picker model (chroma, chroma speed, gradient), option width/page search query locals.
- `.../OneConfigUIExtensionsBridgeImpl.kt` - exposes mod order, sort mode and "refreshOption" (bump reset epoch so a property row recomposes) to the public API.
- `.../OneConfigUIFeedbackBridgeImpl.kt` - exposes the in-UI NotificationsCenter composable.
- `.../OneConfigUIGlassBridgeImpl.kt` - exposes glass hover, liquid glass, animated frame, backdrop blur, hover glow, wheel scroll; `ProvideThemeVariant(dark, keepAccent)` builds the opposite light/dark sibling of the current theme (same palette group, or same "family name" minus " Light"/" Dark", or same base style), keeping shapes, animating the swap.
- `.../OneConfigUIKeybindBridgeImpl.kt` - lists every config keybind (title, path, mod id/title) for third-party consumers.
- `.../OneConfigUIKeybindRecordingBridgeImpl.kt` - lets external code hook Escape/mouse during key recording through KeybindRecordingBus.
- `.../OneConfigUISearchBridgeImpl.kt` - adapts public SearchProviders into the internal search registry (dedupe by ConcurrentHashMap, scope mapping, documents exposed by id).

### Notes - OneConfigConfig (Preferences)
- Default open key: Right Shift. "Minimal menu" key: Backslash = opens a search-bar-only mini menu; opening a result expands into the full menu.
- HUD editor keybinds all default to action-mod (Ctrl / Cmd on mac via `KeybindUtils.getActionModifier()`): Ctrl+E settings, Ctrl+H visibility, Ctrl+L lock, Ctrl+C/X/V copy/cut/paste, Ctrl+D duplicate, Ctrl+R reset, Delete delete, Ctrl+A select all, Ctrl+Z undo, Ctrl+Shift+Z redo and Ctrl+Y alt redo, F1 and Ctrl+/ shortcuts overlay. Search = Ctrl+F, command palette = Ctrl+K.
- Undo keybind is registered with `strictShift`: keybind matching normally tolerates extra modifiers, so Ctrl+Shift+Z would trigger undo AND redo; override `test()` rejects when an extra Shift is held.
- Search & palette keybinds `setFiresWhileTyping(true)` so they work while a text field has focus.
- "Toggle all HUDs" key: unbound by default, modes Held / Toggle / QuickPress with hold threshold 300 ms (50-1000), registered as `BindNotInScreen` so it never fires in a screen. Threshold slider only enabled in QuickPress mode (dependency -> DISABLED rather than hidden).
- `hudDragUiOpacity` 60%: while dragging a HUD from the menu, the whole menu fades to 60% so you can see the game.
- Marquee (rubber-band) selection animation toggle + duration 150 ms (50-500).
- `showKeybindHints` in HUD editor; `showOptionActionButtons` (per-option reset/etc. buttons).
- `rememberLastPage` dropdown: Never / 15 s / 1 min / 5 min / Always (default 15 s). `remembersPageClosedAt(closedAt)` compares closing timestamp. `restoreHudEditor` only enabled when remember != Never.
- Migration code: old `openingBehavior` enum -> new dropdown ("smart reset" maps to 15 s or 1 min depending on whether old timer > 37.5 s, the midpoint). 0-1 float -> 0-100 percent migration with `percentMigrated` flag and reading the legacy value from themes.json.
- Keybind-close grace: when the open key closes the GUI, record time; the keybind manager evaluates presses at frame end, so the same press would reopen the GUI if close anim is off -> drop the first press within 300 ms (`consumeKeybindClose`).
- Actions are not serialized on keybinds: every keybind is rebuilt from the config field's keys + a static action and re-registered whenever the property changes (callback) and once at init (loaded keybind has null action).
- Sound options hidden unless master UI sounds on; ambience volume/ducking hidden unless ambience on. Sound set: menu sounds, click sounds, slider ticks, HUD editor sounds, ambience loop, music ducking during ambience, volumes 0-100.
- `KEYBINDS_PAGE_ONLY` metadata: editor keybinds appear only on the Keybinds page, not in the Preferences list (declutter).
- First-launch toast ("Press '%s' to open OneConfig") shown once then persisted off; `hudEditorTourSeen` flag for a one-time HUD editor tour. `profileSwitchToast` toggle.
- `keybindClosesGui` (open key also closes) and `hudFirst` (open straight into HUD editor) switches.

### Notes - ThemeConfig
- Default theme "Polyfrosted Dark", accent 0xFF2B4BFF with gradient support.
- Master `animations` switch hides all animation sub-options; `reducedMotion` effective = reducedMotion || !animations.
- `reduceTransparency` forces page/sidebar to 100% and glow 0, hides transparency sliders, makes surfaces opaque.
- UI scale 50-200% (100 = fit window). Pixel grid: Auto (only for Minecraft theme) / Always / Never - rounds the UI scale so pixel fonts stay crisp.
- Opacities: page 88, sidebar 80, glow 25. Background blur on. Open anim 0.6 s (0.05-2), close anim capped to 160 ms in code, page transitions 0.3 s (0.1-0.6). Opening-page animation off by default.
- Sound theme: Match theme / OneConfig / Minecraft. Glass tint modes. "palette accents" = per-palette remembered accent string.
- `PrefsSync` mirrors some prefs to another store; migration copies moved keys out of oneconfig.json once and retries next load on failure.

### Notes - bridges
- Clicks route through one modifier that plays the UI click sound -> every clickable gets sound consistently.
- Icon button tooltip only when "hoverBorder" (regular size); compact icon buttons have no tooltip.
- Theme variant: lets a sub-tree render in the opposite light/dark variant (e.g. a light preview card inside a dark UI) while keeping accent and shapes; animated swap.
## Area: ui root + ui/api (data layer behind the menu)

### Files
- `ui/OneConfigInterface.kt` - root composable: attaches nav controller to the shared ShellController, navigates to initial route (or restores previous page with no transition), scales the whole UI to fit a 1391x700 dp design canvas at 90% of window (min 0.25), open/close animation via RetainedVisibility, fades menu while dragging a HUD, wraps in Theme(pixelGrid) and FeedbackHosts.
- `ui/UiErrors.kt` - log-dedup helper: logs a given failure signature (context+class+message+first frame+root cause) once at error level, repeats at debug; caps tracked signatures at 512 then clears.
- `ui/api/ChangelogData.kt` - parses the bundled CHANGELOG.md (Keep-a-Changelog format) with commonmark into releases -> groups (Added/Changed/Deprecated/Removed/Fixed/Security) -> nested entries; "API: " prefix marks developer-only entries; skips "Unreleased"; optional remote ChangelogSource with 30 s timeout falling back to bundled; installed version cleaned of "+build" suffix.
- `ui/api/CollapseStore.kt` - abstract persisted map of "collapsed" overrides; only stores entries that differ from the default (sparse), `revision` counter for recomposition, atomic file write.
- `ui/api/ConfigData.kt` - interface for a mod card: id, title, icon, authors, credits, version, description, source (OC/Command/Compat), category, onOpen, toggle, optional preview composable.
- `ui/api/ConfigRegistry.kt` - snapshot-state list of all config cards; hides library/config-lib mods (cloth-config, midnightlib, architectury, modmenu, fzzy_config, libjf..., etc.) from the grid; listens for new trees and profile changes and marshals to UI thread; upsert dedup; invalidates search corpus.
- `ui/api/HotwireBridge.kt` - abstract bridge to "Hotwire" (Polyfrost's live mod switcher / Modrinth installer): mod states, plan->accept/acceptAtNextStart flows, download progress with pause/stop per tag, store search, update checks, self-update at next launch, bug-report zip, safe icon cache.
- `ui/api/ModCardGrouping.kt` - comparator + grid entry builder for the Mods page: group by card type (with collapsible headers + count), favourites first, enabled/disabled-first sort, custom drag order, HUD cards after, then case-insensitive title; computes whether a dropped card becomes favourite based on drop index.
- `ui/api/ModCardTypeCollapseStore.kt` - CollapseStore for card-type groups (default from type's collapsedByDefault).
- `ui/api/ModFavorites.kt` - ModIdStore "favorite-mods".
- `ui/api/ModHidden.kt` - ModIdStore "hidden-mods" (user can hide mod cards).
- `ui/api/ModIdStore.kt` - persisted set of ids (one per line) with coalesced async writes (sequence number: only latest queued write runs) and atomic file writes.
- `ui/api/ModOrder.kt` - user drag order, one id per line; never-dragged mods are unknown and sort ahead alphabetically; `reorder(visible, all)` rewrites only the visible slots so filtered views do not scramble hidden mods.
- `ui/api/ModSortStore.kt` - persisted sort mode: custom / alphabetical / enabled-first / disabled-first.
- `ui/api/ModToggleSupport.kt` - master-switch detection (@MasterToggle metadata, or a root boolean named enabled/enable/modEnabled/isEnabled), "held value" (shows the user's own value for options forcibly overwritten while mod is off), lock-exempt metadata, per-profile disabled-mods store with coalesced writes and profile-switch handling.
- `ui/api/ModrinthChangelogs.kt` - turns modrinth.com/.../version/X links into API calls, fetches changelog Markdown + project title, strips a duplicate leading version heading, caches per link.
- `ui/api/TextComponentRenderer.kt` - renders Adventure/Kyori Components into Compose AnnotatedString with style inheritance (color, bold, italic, underline, strikethrough) and legacy section-sign codes; Tooltip wrapper mapping alignment -> 6 placements.
- `ui/api/ThirdPartyModCategories.kt` - fetches a remote JSON mapping mod ids -> category (hypixel/performance/visuals/hud/utility/qol) so third-party mods get sensible categories without code changes.
- `ui/api/TranslationCredits.kt` - list of translation packs to credit (e.g. Sodium translations by robotkoer) + loaded namespaces.
- `ui/api/TreeConfigData.kt` - ConfigData from a config Tree: metadata overrides (mod_card_title/icon/authors/credits/version/description, on_click) falling back to loader ModInfo; ModInfo resolution cached per loaded-mods set identity and re-resolved by id after hot updates.
- `ui/api/settings/BuiltinVisualizers.kt` - registers the composable for each option annotation type (switch, checkbox, slider, range slider/number, inheritable slider, number chain, number, text, text list, item list, effect list, file, file list, color list, number list, slider list, range lists, dropdown, radio, color, keybind, button, draggable list, multi-select dropdown, info); "enabled aware" ones read LocalOptionEnabled.

### Notes
- Responsive scaling: design canvas 1391x700 dp; scale = min(0.9*W/designW, 0.9*H/designH, 1) clamped >= 0.25, applied by overriding LocalDensity (everything scales uniformly, never upscales beyond 1).
- Open animation: tween(animationTime, EaseOutExpo `1 - 2^(-10x)`), close: tween(<=160 ms, EaseOutCubic). Close is deliberately capped short so closing feels instant.
- Before closing, clears focus so any text field being edited commits before configs save (except search field, kept focused for reopen).
- Waits for NavHost graph before navigating (polls up to 600 frames or 10 s) to avoid "must call setGraph() before getGraph()" crash; falls back to Mods page on failure.
- `shell.warming`: the shell can be composed once off-screen ("warming") to pre-JIT/pre-layout so the first real open is fast; drag layer & feedback hosts skipped while warming. Shell content is `movableContentOf` so it is not recreated when wrapped differently.
- Changelog: one bundled Markdown file, parsed into structured release cards; developer ("API: ") entries can be filtered out for players.
- Mods hidden from grid are config libraries, so users only see real mods. Search still indexes Preferences/Themes configs even though they have dedicated screens.
- Registry changes coming from background (profile rebind) threads are marshalled with runOnUiThread and checked against the active profile so a stale registration cannot overwrite.
- Favourites: drag a card above the favourites boundary to favourite it, below to unfavourite (drop position decides).
- Disabled-mod list is per profile; profile switch waits on the UI thread with a 30 s budget; "keepEnabled" lets a mod refuse to be disabled.
- Hotwire UX ideas: every change is a reviewable "plan" (lines of what will happen) with Apply now / Apply at next launch / Save to Downloads; partial-restart plans are labelled honestly; batch updates that get refused are re-planned one by one; progress bar never goes backwards when a finished download leaves the set (`shownAfter`); icons cached in a private temp dir, https-only, 8 MB cap, atomic move, name derived from URL hash (path-traversal safe); SVG-vs-PNG sniffed from first bytes.
- Persistence pattern everywhere: tiny line-based files in an internal folder, AtomicFiles.write, `revision` mutable int bumped to drive recomposition, lazy `ensureLoaded`.
- `ui/api/settings/OptionData.kt` - typed view-models over a config Property for each widget: Boolean (switch/checkbox), Slider (min/max/step, dynamic `SliderBounds`, custom ValueFormatter), Range (2-element array/list, writes back in the same container type), NumberChain (ordered chip list with lockedLeading entries, maxEntries, per-entry label function, "nextValue" function for Add), InheritableSlider (sentinel value means "inherit from a broader setting", inherited value can be a live Supplier, shown greyed), Number (unit, placeholder), Text (regex, multiline), TextList, Tile/Item/Effect lists (id normalization), File/FileList (directory mode, "png" -> "*.png" filter patterns), ColorList (alpha, per-index defaults), NumberList, RangeList (flat array of pairs; odd trailing start gets end=max), Dropdown (labels/optionsKey/optionValues, enums), Radio, Color (alpha, gradient, swatch), Keybind, Button (text, confirmText -> asks before running), Info (Info/Success/Warning/Error; title-less infos split description into heading + body), DraggableList (checkable), MultiSelectDropdown.

### Notes - OptionData
- Defensive numeric I/O: clamps without throwing when a misconfigured min > max; rounds half-up when writing whole-number types; preserves the field's container (FloatArray, IntArray, List<Double>...), reconstructs custom List subclasses via reflection.
- Translation everywhere: each label can be a literal or translation key (`titleKey`, `optionsKey`, `unitKey`, `placeholderKey`, `addTextKey`), bare-key auto-detection (contains '.', no whitespace, has a translation).
- Inherit pattern ("Inherit" chip greys the slider and shows the parent's live value) is a neat UX for per-element overrides of a global value.

## Area: ui/components (shared widgets, effects, motion)

### Files
- `components/BackdropBlur.kt` - modifier that draws the blurred game backdrop clipped to a rounded rect; `BackdropUsers` ref-counts composed users so the screen only renders the expensive blurred copy while at least one surface needs it.
- `components/Borders.kt` - `animatedFrame` (fill + accent gradient overlay + accent "sheen" + crisp border drawn inset by half stroke so it never gets clipped; all values are lambdas so they animate without recomposition), per-side border modifiers, `fadingEdges` (top/bottom gradient scrims that fade in only when that direction can scroll).
- `components/Button.kt` - maps icon names to accessible labels (left-arrow -> "Back", trash -> "Remove", else title-cased name).
- `components/Common.kt` - `keepSearchFocus` modifier node (clicking a control while search is focused does not steal focus, but Tab can still focus it); `blockInteraction` swallows press/release in the Initial pass (hover + scroll still pass; optional keyboard block except Tab/Esc) for disabled overlays.
- `components/ContentSlide.kt` - standard page/tab transition: slide 1/5 of the width + fade, direction-aware (forward comes from the right), duration from prefs, fade-only under reduced motion, instant if page animations off; `tabSlide` = manual graphicsLayer version for moving only part of the content.
- `components/GlassHover.kt` - cursor-reactive "glass" hover: element drifts up to `pull` dp toward the cursor (spring), scales to 1.03 on press with bouncy release, radial white "bloom" from the press point (520 ms LinearOutSlowIn), plus hover glow; off when theme has no cursor effects; reduced motion disables translation.
- `components/GlassSurface.kt` - `liquidGlass` / `splitFrostedGlass` wrappers (tint, rim and light colours from GlassTintColor, opaque when reduce-transparency); `drawLive` helper draws into the renderer's per-frame "live" layer.
- `components/Header.kt` - top bar of the content area: back/forward buttons (browser-like history), animated breadcrumb title (mod > submenu > submenu; earlier segments are clickable links with hover colour), "by X and N more..." byline, info tooltip (author/credits/version), page filter bar, sort control on Mods page, "more" menu, close button. `GlobalSearchBar` syncs with shell search state and handles focus requests (focus/select-all/unfocus) one frame later.
- `components/HeaderActions.kt` - page filter bar (240 dp field with filter icon), kebab "more" menu; per-mod menu: Copy settings code / Paste settings code (enabled only if clipboard starts with `oneconfig:<id>:`, otherwise disabled with a reason tooltip) / Open original menu / Reset to defaults (danger, confirm). Paste asks for confirmation, then reports "Applied N settings", wrong-mod and corrupt-code errors via notifications.
- `components/HeaderMenu.kt` - registry letting any page contribute entries to the header "more" menu, keyed by back-stack entry id (last registration wins, auto-unregister on dispose).
- `components/I18n.kt` - translation helpers: `translated(key, fallback, args)`, auto-detect bare translation keys in mod strings, localized title/description/group for config nodes.
- `components/Icon.kt` - universal icon composable: names -> bundled `/assets/oneconfig/ico/<name>.svg`, theme icon overrides, absolute file paths (svg or raster) loaded from disk keyed by lastModified; raster decode on IO thread with a placeholder box reserving space; pixel-art detection picks nearest-neighbour filtering; oversampled SVG painter; aspect-ratio-preserving size from viewBox (sqrt scaling keeps area constant); `warmIconCache` background preloading; brand-logo tint via luminance colour matrix normalised to the brightest non-grey fill; accent gradient fill via Modulate blend; `IconWithIndicator` (blurred accent dot badge).
- `components/ModToggleState.kt` - `rememberModEnabled`: a MutableState that tracks a mod's toggle even when flipped elsewhere (property callback), packing (value, observed-at-write) into bits so an external change overrides a stale local write.
- `components/NotificationsCenter.kt` - notification history popover (368 dp wide, max 420 dp scroll with fading edges): icon tinted by type, title, relative time, unread dot, message, live progress bar (polls every 50 ms while < 1), action buttons (primary/secondary/danger-filled for errors, dismissOnClick), right-click menu (Dismiss / Copy text / Clear all), "You're all caught up." empty state, clear-all footer.
- `components/PixelArt.kt` - heuristic: <= 64x64 is pixel art; else take the smallest prime grid size dividing both dims and sample 10 columns for uniform vertical blocks.
- `components/ReducedMotion.kt` - `AnimationsMotionScale` (MotionDurationScale = 0 when animations off, so every Compose animation finishes instantly) and `ReducedMotion` spec wrappers.
- `components/RetainedVisibility.kt` - the open/close animation container: Animatable progress 0..1, alpha + scale from 0.9 (1.0 under reduced motion); provides `LocalShellTransition` so popups follow the shell's open/close; `ShellPopup` computes a pivot so popups scale from their anchor; alignment popup provider flips above the anchor when it would overflow the window bottom and clamps into the window.
- `components/ScrollFade.kt` - list edge fade using a DstIn gradient mask on an offscreen layer; offscreen only while an edge is actually faded, and disabled while dragging a mod card (the offscreen layer would clip the dragged card).
- `components/Sidebar.kt` - 264 dp sidebar: accent-tinted logo, scrollable nav with a Search entry (shows the palette shortcut as a keycap), collapsible sections, "+N more" link when entries overflow below the fold (counts entry centres below the viewport; click scrolls to bottom), Edit HUD entry, account footer (player head, name, version), About button (changelog/credits menu), notification bell with blurred unread dot; marks all read when the panel opens. Clicking the current page's entry clears search instead of re-navigating.
- `components/TabStrip.kt` - horizontally scrollable underline tab row with count badges and trailing slot, hairline bottom border.
- `components/Text.kt` - text rendering for String/Component/ComponentLike/Iterable; full legacy section-sign parser (colour codes reset formatting, l/o/m/n styles, r reset, k swallowed); warns once per unsupported type.
- `components/VerticalScrollContainment.kt` - stops scroll chaining: a nested list consumes leftover scroll at its edges so the outer page does not scroll when the inner list hits its end.
- `components/WheelGlide.kt` - custom smooth wheel scrolling: notch = 96 dp, glide 0.2 s using cubic Hermite interpolation that keeps velocity across rapid notches, capped at one viewport per glide, reverse direction resets target, precise touchpads pass through unsmoothed (except on Windows where precise = notch), router picks the innermost scrollable that can scroll that way (else blocks if it is "containing"), fallback spring for non-node scrollers; reduced motion = instant steps.

### Notes / tricks
- Blur cost control: a count of on-screen blur users gates the backdrop pass.
- Crisp borders: stroke inset by half its width, corner radius reduced by half too.
- Smooth-scroll math: Hermite p(t) = p0 + v0*d*(t^3-2t^2+t) + (target-p0)*(3t^2-2t^3); start velocity = max(kept same-direction velocity, eased span*2/duration), capped at 3x span/duration. Glide stops if scrolling got blocked (scrollBy returned < requested by > 0.5 px).
- Popups inherit the shell's scale/alpha animation and scale from their anchor point.
- Sidebar overflow "+N more" hint is a nice discoverability touch.
- Header breadcrumb doubles as navigation; author byline condenses long author lists.
- Settings share codes: per-mod string prefixed `oneconfig:<modid>:` so pasting into the wrong mod is detected; partial codes leave unspecified settings untouched.
- Notification centre keeps history, unread count, per-notification actions; toasts are not fire-and-forget.
## Area: ui/components/effect, item, layout, picker, settings (option widgets)

### Files
- `components/effect/EffectCatalogService.kt` - ServiceLoader interface for status effects (id, localized name, Beneficial/Neutral/Harmful category, icon bitmap); `normalizeEffectId` adds `minecraft:` namespace and lowercases.
- `components/effect/EffectVisuals.kt` - effect catalog sorted by display name (stable grid positions), `EffectIcon` with nearest-neighbour filtering and "eye-off" placeholder for unknown ids, default translation keys.
- `components/item/ItemCatalogService.kt` - ServiceLoader interface for the MC item registry + renderer-backed icon handles (`ItemIconHandle` AutoCloseable); handle is only held while the enclosing HUD is visible and icons are available, and requests icon baking lazily.
- `components/item/ItemVisuals.kt` - sorted item catalog, `ItemIcon` (optional chip frame, draws real item render via the renderer, placeholder until resolved).
- `components/layout/Flex.kt` - simple flow/wrap layout (rows wrap at max width with h/v spacing).
- `components/picker/TilePicker.kt` - generic searchable tile grid picker (items/effects): 44 dp tiles, selected = 18% accent tint + accent border + tick badge, name/id tooltip, adaptive LazyVerticalGrid, multi-term AND search over name + id, maxEntries (0 = unlimited, 1 = radio-style auto-replace, N = shows "n/N" and disables extra tiles but keeps selected clickable), auto-fitted height (`fittedGridHeight`) so a small list does not leave a big empty popup, empty state message.
- `components/settings/Options.kt` - the generic option row machinery: visualizer lookup, `LocalOptionEnabled` (disabled = dim to theme.disabledAlpha + block pointer/keyboard), per-property "reset epoch" (bumping recomposes the control with fresh key so it re-reads after reset), `resetOption` (restores captured default, follows `resetWith` links, cycle-safe identity sets), `resetTree`, option context menu (Jump to option [from search], Reset to default with the default value shown as detail text e.g. "On"/"#FF00FF"/"0.5", Unbind for keybinds, contributor entries), `OptionMoreButton` (kebab at 60% alpha, full on hover/open; accent dot when changed from default), `rememberChangedFromDefault`; BooleanOption listens for external flips and display changes; fallback shows read-only value text.
- `components/settings/OptionDefaults.kt` - value-vs-default comparison (PolyColor incl. chroma/gradient, numbers by double, primitive arrays deep, simple collections) and human label for the default (choice label for dropdown/radio, decimals trimmed, colour hex, strings <= 24 chars).
- `components/settings/ButtonOption.kt` - button option; with confirmText uses an "armed" two-click confirm button (first click arms and changes label, second runs).
- `components/settings/ColorListOption.kt` - list of colour swatches (hex label with auto-readable text colour), each opens picker popup; per-entry reset to per-index default; copy/paste colour context menu.
- `components/settings/ColorOption.kt` - full colour picker: 160 dp SV square + hue bar + checkerboard alpha bar, opacity % field, chroma (rainbow) toggle with speed 0.1-4x, gradient toggle with second colour (auto-picks hue+40 deg when first enabled), hex fields (6 or 8 digit ARGB), controller-adjust support (gamepad deltas), swatch mode, context menu with copy/paste/reset; chroma only offered for PolyColor fields since other types cannot persist the flag; chroma animation keeps saved hue separate from displayed turned hue.
- `components/settings/DraggableListOption.kt` - reorderable list of string options (optionally checkable: enabled items first, disabled appended), stable per-slot ids so duplicates reorder independently, spring offsets, Alt+Up/Down keyboard reorder with tick sound, context menu Move up/down.
- `components/settings/DropdownOption.kt` - enum/int/string dropdown with styled (legacy-colour) labels, re-labels on language change via `languageStamp`, supports "Mixed" state for multi-selection editing.
- `components/settings/EffectListOption.kt` - TileListOption specialised for effects.
- `components/settings/FileListOption.kt` - list of paths with Browse buttons (native TinyFD dialogs on IO thread; ignore clicks while a dialog is open; cancel leaves entry untouched).
- `components/settings/FileOption.kt` - single path field with clear + browse; path visual transformation greys the directory part and highlights the file name.
- `components/settings/InfoOption.kt` - coloured info/success/warning/error callout row with icon, heading, body.
- `components/settings/InheritableSliderOption.kt` - slider + number field + "Inherit" chip; muted track while inheriting; touching the control takes ownership.
- `components/settings/ItemListOption.kt` - TileListOption specialised for items.
- `components/settings/KeybindConflicts.kt` - O(n^2) conflict map across all bound keybinds, cached by a combined revision key; ignores context-gated vanilla binds (debug F3 combos, spectator).
- `components/settings/KeybindOption.kt` - keybind field with conflict highlight, single-key mode; `writeKeybind` keeps runtime subtype (e.g. BindNotInScreen) via copyWith and re-registers with KeybindManager; reset/unbind helpers.
- `components/settings/ListOptionScaffold.kt` - shared editable list container: working-copy state with stable row ids, add/insert-above (insertion cursor continues below the inserted row), duplicate, remove, drag reorder (commit on drop), Alt+Up/Down, per-row validation red border, max entries hides Add, 280 dp max height with scroll + fading edges, concentric inner corner radius.
- `components/settings/MultiSelectDropdownOption.kt` - multi-select (boolean array) dropdown with "select all", or single-select index fallback.
- `components/settings/NumberChainOption.kt` - ordered number chips: drag handle reorder with live neighbour shifting + tick sound per slot crossed, click to edit inline (commits on blur/enter, guarded so only the still-editing row writes), locked leading rows, Add uses nextValue(); re-reads after write because the setter may normalise.
- `components/settings/NumberListOption.kt` - list of numbers (slider+spinner or spinner).
- `components/settings/NumberOption.kt` - number spinner; helpers: `filterNumberInput` (one leading minus, one dot), `spinnerStep` (no step -> 1 for whole bounds else 0.1), `formatSpinnerValue` (integers without decimals, else max(2, step decimals)), unit suffix visual transformation.
- `components/settings/RadioButtonOption.kt` - horizontal radio group for enums/ints.
- `components/settings/RangeListOption.kt` - list of ranges.
- `components/settings/RangeOption.kt` - two-thumb range slider + two spinners; typing may cross the other end mid-typing and is reordered on blur; arrows stop at the other end.
- `components/settings/SliderOption.kt` - slider + numeric field side by side (value always editable by typing).
- `components/settings/TextListOption.kt` - list of strings with regex validation (invalid rows red and not saved).
- `components/settings/TextOption.kt` - text field with regex validation (invalid not saved), multiline mode 96 dp.
- `components/settings/TileListOption.kt` - list of chosen items/effects shown as rows (icon + name + id), Add opens a 436 dp TilePicker popup pinned to the anchor (pinned rect so the popup does not jump as the list grows), Escape closes, radio-style auto-closes.

### Notes / UX details
- Every option row has: right-click context menu, a kebab "more" button that is faint at rest, an accent dot when changed from default, Reset shows the default value inline. Reset is greyed if no default.
- "Jump to option" in menus when shown outside its page (search results).
- Keyboard accessibility throughout (Alt+Arrow reorder, focus rings, a11y roles/labels).
- Sliders always paired with an editable number field; typed input filtered.
- Input never clamps mid-typing; reorders/validates on blur.
- Item/effect pickers show unknown ids as "Unavailable" with eye-off icon rather than dropping them (keeps config from other versions).
- Sounds: slider tick on drag reorder crossing slots.
## Area: ui/hud (HUD cards, previews, reset, editor support)

### Files
- `hud/BuiltinHudConfig.kt` - registers a pseudo-config "oneconfig.builtin" that owns HUDs with no mod config (including HUDs registered later by other mods), adds the "HUDs" mod-card type (priority 100) and resolver.
- `hud/HudModCardData.kt` - each HUD provider becomes its own mod card ("<Title> HUD" suffix added unless present): id `oneconfig.hud:<owner>:<hudId>:<class>`, icon from owner mod, live preview composable on the card, toggle = enable/disable all placed instances, `needsSetup()` when none placed; opening the card opens the HUD editor with that HUD preselected (or queued to be added if none placed). Cached card objects keyed by id so search corpus reuses them; compat HUD cards supersede their owner mod's card.
- `hud/HudModInfo.kt` - resolves a HUD's owning config/mod name (by id, id.json, or id prefix) and a preset's library config id.
- `hud/HudVisibility.kt` - editor show/hide: hides all targets if any is visible; cancels any keybind-driven temporary flip.
- `hud/VanillaHudFootprint.kt` - captures rectangles of vanilla HUD elements drawn during a frame (begin/add/end; up to 1024 rects; ignores rects > 40% of screen and rects under our own HUDs) so the editor can draw "ghost" outlines of vanilla hotbar/health etc. and avoid overlaps; separate "sample" mode.
- `hud/components/AlignmentPicker.kt` - 3x3 alignment grid (125 dp): corner brackets, edge ticks, centre plus-in-box; selected pops to 1.15x with bouncy spring, hover overlay fade; radio a11y role.
- `hud/components/HudPreview.kt` - live HUD previews for mod cards / library: each HUD's composable content runs in its own off-screen PolyCompose runtime, measured once in a 2000x2000 box (or its static size), scaled to fit (max 2x, min 0.05), only ever grows (FPS digit-count changes do not reflow the grid), re-layout on `previewRevision`, per-frame redraw only for `alwaysRedraw` HUDs, cache invalidated on HUD registry revision and explicitly released before Hotwire disables mods; preset preview composites several HUD parts; intrinsic-safe measure policy; fallback shows the title text until ready.
- `hud/HudSettingsReset.kt` - HUD reset logic and HUD canvas context menu: per-option reset (with linked ids), reset-all excluding position/group fields, separate "Reset position" (only enabled if not at default or anchored), static size reseed, `hudUiEpoch` recompose keys; right-click menu: Settings, Show/Hide, Lock/Unlock, align icon row (align left/centre/right/top/middle/bottom as units), Anchor, Remove anchor, Detach from group / Allow merging (backgrounds), Group / Ungroup / Add to <group> / Remove from group, Copy/Cut/Paste/Duplicate, Undo/Redo/Undo all, Reset position, Reset HUD settings, Delete HUD (danger); each with the bound keybind shown as shortcut hint (toggleable). Empty-canvas menu: undo/redo/paste/select all/tour/keyboard shortcuts.

## Area: ui/hud/screens (the HUD "Design Studio")

### Files (small)
- `hud/screens/HudAdditions.kt` - empty placeholder composable (Column {}) - stub for future additions.
- `hud/screens/HudDesignSession.kt` - global session state of the editor (active selection, entered group, active group, island collapsed) and an unlimited Channel of StudioCommands (Select, OpenSettings, Copy, Cut, Paste, Delete, SelectAll, Lock, Undo, Redo, UndoAll, Search, Shortcuts); static keybind handlers validate (editor open, selection non-empty, not locked) then post; the studio suspends on the channel so commands are handled immediately, stale commands drained on reopen.
- `hud/screens/HudGeometry.kt` - movement helpers: draggable = not fully locked unit; `moveHudsBy` clamps the group delta so every HUD keeps at least 12 px visible on screen; anchored HUDs follow their anchor; positions applied in anchor-chain order and repeated until stable; merge exclusions during moves.
- `hud/screens/HudGroupLabels.kt` - group names: explicit name, or "A, B +N"; member list collapses duplicates "Text Hud x3".
- `hud/screens/HudHistory.kt` - undo/redo by whole-layout snapshots (every HUD's option values + own state hidden/locked/x/y/scale), 100 steps, float tolerance 1e-3; a step is recorded only once the layout has stopped changing for one poll ("settling") or when a gesture starts; busy gestures hold the step open; ignores window-dependent fields (layoutRefW/H, posSchema) and derived x/y when anchored; undo can revive deleted HUDs (recreate from provider) and delete added ones; Undo all goes back to the start with one redo per step; resets when the config profile changes.
- `hud/screens/HudMeasure.kt` - measurement overlays: distance from a HUD to nearest neighbours / screen edges on each side (dashed lines with value badges), Alt-hover measurement between two HUDs (Figma style, with dashed extension lines when not overlapping), grid drawing (7% alpha lines, skipped when < 2 px), badges with 0.1 px precision text clamped inside screen.
- `hud/screens/HudShortcuts.kt` - keyboard shortcut sheet (Moving / Selecting / Editing groups): arrows nudge 1 px, Shift+arrows 10 px, Alt+drag no snap, Ctrl+drag pull out of merged group, Shift+drag corner free resize, G grid, V vanilla outlines, drag empty = marquee, Shift+click add, Ctrl+click toggle, Alt+hover measure, Esc deselect; bound keybinds listed dynamically; Cmd on mac.
- `hud/screens/HudSnapping.kt` - Figma-like snapping: snap lines from screen edges, screen centre, 4 px screen padding, every other HUD's start/centre/end; equal-gap snapping (matches existing gaps between other HUDs and centres between two neighbours); grid fallback (8 px) when no guide within threshold; guides merged into spans; gap markers shown when equal spacing found; dragging a group snaps either the group union or the grabbed HUD, whichever is closer; snapped edge recorded (Start/Center/End per axis) so the HUD's growth anchor follows the edge it was aligned to.
- `hud/screens/HudVanillaGhosts.kt` - draws merged (touching rects joined) vanilla HUD footprints as 5% fill + 30% dashed outline, only when the GUI size matches the captured one.
### Files (large / sections)
- `hud/screens/HudTour.kt` - 10-step guided onboarding tour of the HUD editor (Welcome, Adding, Dragging, Merging [interactive task], Anchoring, Settings, Style, Fonts, Layout, Done) with spotlight cut-out scrim (EvenOdd path, animated hole + accent ring, 220 ms), card auto-placed beside the focus (right, left, below, above, else bottom centre; avoids a given rect), progress dots, task chip with tick when done (Next disabled until done), animated ghost drag hint looping every 2.2 s, Skip/Back/Next/Finish; controller-specific body text when a gamepad is active.
- `hud/screens/HudIsland.kt` - the editor's floating top "island" bar (620 dp, widens to 740 dp when a panel is open, glass + backdrop blur): idle row (logo, Add HUD primary, Search, Preferences, collapse), HUD row when one is selected (title/subtitle, Settings, Show/Hide, Remove), drag row (title, live X/Y, key-cap hints e.g. Alt = Stop snapping), field row (search). Collapses into a small pill (logo + chevron) with cross-fade and size lerp over 280 ms. Library sidebar (All / On screen / per-mod with counts), unified search across HUDs, HUD presets, mods, settings and keybinds grouped by kind with section headers, Enter activates first hit; launcher (big brand mark + side buttons with staged rise/slide/scale intro 560 ms).
- `hud/screens/HudDesignStudio.kt` (6061 lines) - the full HUD editor; see notes below.
- `hud/screens/sections/Cards.kt` - layout primitives of the editor panel: 3-column grid (flex col1 + 112 dp + 96 dp, 12 dp gaps), `CardSection` accordion (optional header switch that also folds/unfolds; dimmed + blocked body when off; reset icon in header only when something differs; search keeps cards open; filtered by search labels), `LabeledControl` (label above, "Mixed" note), SwitchRow, `RowWithFold` (rows unfold with a spring so nothing jumps), `FadingCell` (cell keeps its place while content fades).
- `hud/screens/sections/GroupSettings.kt` - settings tab for a group: preset "Arrange" actions (e.g. stack layouts provided by the preset), list of members/sub-groups to step into, then settings shared by all members.
- `hud/screens/sections/Layout.kt` - Layout tab: Position & Scale card (X/Y scrub fields acting on the whole selection's top-left, live values while dragging, lock notice toast when pressing a locked field, scale 0.25-4x step 0.25, "Moved by <mod>" note when another mod moved it, Lock position, Follow GUI scale that keeps on-screen size when toggled), Size & Alignment (Static size switch unfolds W/H fields 20-2000/8-2000 px; content alignment picker when static else "growth anchor" picker "Pins this corner or edge in place; the HUD only grows away from it"), Padding (linked horizontal/vertical until "Per side" is switched on; switching off evens the sides).
- `hud/screens/sections/Settings.kt` - Settings tab: the HUD's own mod options, Visibility card (Show in F3 / Tab list / GUIs / Chat; collapsed by default unless changed), Visibility keybind card (key, Held/Toggle/Quick Press mode, hold threshold 50-1000 ms only for quick press).
- `hud/screens/sections/SharedSettings.kt` - multi-selection editing: Layout/Style/Settings tabs show only options every selected HUD has; values that differ show "Mixed" (number fields read "Mixed" until focused, switches show mixed state); one edit writes all HUDs in one snapshot = one undo step; mod-defined options shared when id + type + visualizer match.
- `hud/screens/sections/SharedSettingsModel.kt` - model for the above: SharedValue Single/Mixed, option kinds (toggle, amount, flag, modifiers, color w/ chroma + speed, choice as dropdown or icon row), applicability (only HUDs that draw that option; dependency switches), proxy Property that shows first HUD's value and writes through each HUD's property so callbacks run; excludes identity text fields.
- `hud/screens/sections/Style.kt` - Style tab: Text card (font dropdown, size 25-500%, Bold/Italic/Underline icon toggles, weight, case Aa/AA/aa icons, text colour swatch with chroma, Shadow Off/Normal/Full + shadow colour that fades in), Background card with header switch (radius 0-32, colour, border on/size 0-10 step 0.5/colour, merge with neighbours Off/Normal/Diagonal, keep hidden, merge with different colours).

### HudDesignStudio notes (features, constants, tricks)
- Constants: drag slop 3 px; double-click 400 ms (double-click a group = step inside it, Esc steps out); stick pan 1.4 px; scale step 0.25; width step 10; nudge burst 700 ms (a burst of arrow-key nudges is one move session = one undo step, stick 200 ms); panel nudge 24 px; controller nudge 4 px; snap distance 6 px; selection handle reach 4 px; badge gap 9 px; size badge above selection.
- Selection uses a custom SnapshotMutationPolicy that treats a set as changed if its last element (the "primary" HUD driving the settings panel) changes even if contents equal.
- Canvas visuals: idle HUD boxes at 20% alpha, hovered 50%, hidden HUDs 40% dashed, keybind-temporarily-shown 80%, locked HUDs dashed amber box, dragged HUD fill 10%, marquee fill 15% (animated marquee optional), group member boxes 45%, entered group 35%, group hover dashed.
- Locked HUDs: still hoverable for the lock toggle but never steal hover from unlocked ones; clicking picks unlocked first; a far-enough drag on a locked HUD shows a single reused toast "HUD element locked - Unlock in settings to change its position." (toast reused while visible, no stacking).
- "All HUDs hidden" toast with a "Show HUDs" action when the global hide key is active.
- Every pointer handler wrapped in `safePointerEvent` (logs instead of crashing the editor).
- Canvas hint placement (`pickHintSlot`): 6 candidate slots (bottom centre, top centre, corners) scored by overlap area with HUDs/panels + slot index as tie-break; picks clearest; does not slide the first time.
- Context hints: "Drag to move the group · Drag a corner to scale it · Double-click to edit inside it", "Editing inside a group · Esc to step out", merge-blocker explanations ("won't merge because it has a border / its background is off / colours differ - turn on Merge with different colours / edges don't line up - turn on diagonal merging"), anchor-picking instructions; controller variants (d-pad, A/B, bumpers).
- Hover action bar above a HUD (3 icons: settings, lock, group/ungroup) placed outside the box so small HUDs do not swallow icons; falls back to sides or bottom edge clamped to screen; hover "corridor" between box and bar is claimed so neighbouring HUDs do not steal hover mid-travel; right-click menu mirrors the bar for tightly packed HUDs.
- Resize: corner handles scale uniformly by projecting the cursor onto the fixed-corner-to-dragged-corner diagonal (avoids jumpy per-axis factors); Shift = free W/H resize (switches HUD to static size with minimum size); width-only HUDs resize width; scale clamped 0.25-4.
- Anchoring: 9 anchor points per HUD; two-step pick (point on this HUD, then point on target); dashed line traces anchored HUD back to its parent on hover; targets cycle in reading order (rows of 16 px then x) with controller bumpers; right-click removes anchor.
- Merge (fused backgrounds): adjacent HUDs whose edges touch (2 px) fuse into one background shape; grabbing an unselected HUD drags the whole fused shape, grabbing a selected one pulls it out; Ctrl+drag pulls out; fused outline computed as a polygon.
- Groups: nested groups, step into/out, group gets one box with handles that scale the whole group around a pivot, Group/Ungroup/Add to/Remove from.
- Align: Align left/centre/right/top/middle/bottom; one unit aligns to the screen, several align to their combined bounds; aligned HUDs adopt the matching growth edge so they stay aligned when their size changes.
- Snapping edges persist: dropped HUD grows from the edge it snapped to (`settleSnapEdges`).
- Duplicate/paste: needs provider allowing multiple instances; copies option values (detached tree) + hidden/locked/size/scale; offset +32 px or centred at the cursor clamped to screen; group copies keep relative layout and group paths.
- Opening a HUD card from the Mods page opens the editor with that HUD selected and the panel open, or places it centred if not yet on screen ("pendingAdd").
- Library: masonry-style packing of preview cards (sorted tallest first, row accepts a card if it fits and is >= 60% of the row height, then stretch row up to 1.35x to fill width); max card height 160 dp, preview scale 2x; placed (already on screen, single-instance) cards drawn at 55% alpha with hint "Faded HUDs are on screen and can only be added once"; mod icon column on the side scroll-syncs sections; "Click to add · Drag to place it yourself"; empty state suggests installing EvergreenHUD (opens Modrinth).
- Settings panel: tabs Settings / Style / Layout; floating draggable panel whose x is stored as a fraction of free width (keeps to its screen edge) and y in px (grows downward until the screen bottom pushes it up); sidesteps to avoid covering the selected HUD ("dodge") only if that hides clearly less; search button morphs into a search field that spans all tabs; legacy HUDs hide empty Settings tab.
- Viewport toggles: G grid (8 px), V vanilla HUD ghost outlines.
- Controller support throughout (virtual cursor, stick pan, d-pad anchor picking, A/B/X hints).
- `HudDragLayer`: HUDs can also be dragged directly while the main OneConfig menu is open (outside the studio), with snapping, action bar, and the menu fading to `hudDragUiOpacity`.
## Area: ui/keybind

### Files
- `keybind/KeybindCatalog.kt` - collects every keybind property from all configs (plus registered providers, e.g. vanilla MC keys) into groups per mod with category/subcategory; mod ids made unique with `~2` suffixes; `isKeybindProperty` via visualizer metadata.
- `keybind/KeybindGroupCollapseStore.kt` - collapse state for keybind groups; vanilla Minecraft groups collapsed by default.
- `keybind/KeybindRecordingBus.kt` - while a keybind field is recording, Escape and mouse buttons are routed to the recorder instead of closing the screen / clicking (`consumeEscape`, `consumeMouse`).
- `keybind/MinecraftKeybindRegistrar.kt` - mirrors every config keybind into Minecraft's own Controls screen under category "<Mod> (OneConfig)" (unless `noMirror`/`mirrorToVanilla=false`); two-way sync: rebinding in vanilla Controls writes back into the config property (rebind and menu-edit listeners), weak maps to avoid leaks.
- `keybind/ProfileKeybinds.kt` - a hotkey per profile to switch to it instantly (BindNotInScreen so never fires in menus); stored tab-separated in an internal file; renames/deletes follow profile changes; switch runs on a daemon thread with a re-entrancy guard and shows "Profile switched - Now using X." toast (toggleable) or an error toast.

## Area: ui/navigation

### Files
- `navigation/Navigation.kt` - registers every nav graph (mods, profiles, keybinds, themes, preferences, changelog, credits, hotwire, custom pages).
- `navigation/Pages.kt` - built-in pages (Mods, Profiles, Keybinds, Hotwire [only if installed], Themes, Preferences, Changelog, Credits) as `OneConfigPage`s with groups and order; third-party mods can register their own pages (`PageRoute(pageId)`), reserved `oneconfig:` namespace; `resolveOpenTarget` maps string ids / page objects / mod targets to routes with safe fallback to Mods; `PageArguments` delivers a one-shot argument to a page (10 s TTL, retained while page is live); sidebar sections derived from page groups; per-page search placeholder ("Filter mods", "Filter this mod", "Search mods..." on Hotwire add).
- `navigation/Routes.kt` - NavigationGroup/NavigationRoute built from registered pages (excluding About-menu pages).
- `navigation/graph/Changelog.kt`, `Credits.kt`, `Hotwire.kt` (Hotwire + Add route), `Keybinds.kt`, `Mods.kt` (Mods + `ModConfigRoute(id, category, submenu)` where submenu is a "/"-joined path), `Preferences.kt`, `Profiles.kt`, `Themes.kt` - serializable type-safe routes and composable destinations, one file per graph.

### Notes
- Vanilla Controls mirroring is a great compatibility trick: users who look for binds in vanilla Controls still find the mod's keys, edits sync both ways.
- Per-profile hotkeys: switch whole configuration sets in game (e.g. "Bedwars" vs "Practice").
- Pages are an extension point (other mods add sidebar pages), with resilient fallbacks when a page vanishes.
## Area: ui/search

### Files
- `search/ConfigDocuments.kt` - document sources: every mod card, every renderable option (walks config trees, inherits category/subcategory/section, `searchTags` metadata), keybinds from outside configs (vanilla), HUD providers, HUD presets, HUD mod cards; HUD sources depend on the config source and re-index when HUDs register.
- `search/DefaultSearchProvider.kt` - scope-aware matching (mod cards match title/tags only; options match title/description/tags; inside a mod also category/subcategory/id; HUDs also mod title; keybinds also path) + fuzzy matcher: substring, else Levenshtein (with early exit when row minimum exceeds max) against whole text, each word (split on space . _ - /), and camelCase parts (part distance limited to len/4); distance from prefs (default 2).
- `search/SearchCorpus.kt` - background incremental corpus: sources marked dirty, 250 ms debounce, dependency expansion, unchanged documents keep identity (equivalence check) so providers only get real upserts/removals; non-cancellable commit; provider failure falls back to default provider; results re-resolved against current corpus to avoid stale payloads; `revision` state for UI; deferred until resources loaded (`init`).
- `search/SearchDocument.kt` - scopes (Mods, Options, Keybinds, Huds, Config(id)), metadata (title, id, description, section, category, subcategory, tags, modTitle, modDescription, path), payload back-reference.
- `search/SearchProvider.kt` - pluggable search provider interface with priority, availability, grouped search, `onCorpusUpdate` incremental feed (lets a third party plug e.g. an embedding/semantic search).
- `search/SearchProviderRegistry.kt` - sorted provider list, highest-priority available wins, new providers are seeded with the existing corpus.
- `search/SettingIndex.kt` - turns a config tree into renderable rows: categories -> subcategories -> nodes (Leaf, Accordion with optional head switch, Submenu that opens its own page with a "/" path); header-only-when-needed flattening; maps every searchable node back to the row that renders it (with "Mod > Submenu / Subcategory" labels) so search results render real live controls; narrowing an accordion to just matched children; hidden/keybinds-page-only options excluded; `GlobalSettingIndex` for cross-mod search.

### Notes
- Search results are the real controls (you can toggle a setting straight from search), with breadcrumb label and "Jump to option".
- Fuzzy matching tolerant of typos and camelCase ids; configurable distance.
- Incremental, debounced, background indexing keeps the UI thread free even with hundreds of mods.
## Area: ui/shell (window chrome, navigation state, palette)

### Files
- `shell/Data.kt` - `SearchFocus` (SelectAll/Focus/Unfocus) and `ShellState` keybind handlers: search key (works in HUD editor too, ignored while recording a key), palette key (not in editor or minimal mode).
- `shell/ScrollMemory.kt` - scroll position that survives the Compose scene being disposed (e.g. another screen opened over the menu): saves first-visible index + offset per page key, tagged with a token (search query) so the anchor only restores when the content is the same; `ScrollToTopOnChange` jumps to top when the content token changes; grid variant.
- `shell/ShellController.kt` - shared controller object (session, search, appearance, layout, transitions, scroll, navigation, palette). `ShellSession` = lifecycle/viewmodel owner + player name + version label + last-closed timestamp. `ShellSearch` = query per back-stack entry, one-shot focus requests. `ShellAppearance` = live page/sidebar/glow opacity. `ShellLayout` = hudDragging, modDragging (unclip page for drag overlay), shell bounds, minimal mode. `ShellTransitions` = awaitingInitialRoute (hide placeholder until first navigation), lastNavWasBack. `ShellNavigation` = custom browser-like history over the NavHost: entries remember route + selected settings tab + search query + page argument; tab switches inside a page are history steps too (back restores the tab without a page transition); `jumpTo(anchor)` makes the next page scroll to and highlight an option; queued jump/search for opening from outside; `discard` for vanished pages; instant search focuses + selects all on each navigation (pref).
- `shell/Shell.kt` - the main window: fixed 1391x700 design canvas, cached drop shadow (with hole when glow is drawn), liquid glass + split frosted glass (sidebar vs page opacities), 3 animated accent glows (each drifts on two slow sine periods 17-31 s, "breathes" 9-13 s, parallax against the pointer with depth 0.04-0.11, eased 4/s) drawn from one pre-baked 512 px radial sprite tinted at draw time; the window shadow is baked analytically with an erf-based Gaussian box-blur into a 256 px bitmap only when its key changes; reduced motion freezes glows. NavHost with ContentSlide transitions mirrored on back. `MinimalShell` = Spotlight-style search-only window (760 dp at top 120, results in 2 columns, Settings / Edit HUD quick actions with key hint; the nav graph is composed but unplaced so a result can expand into the full menu).
- `shell/CommandPalette.kt` - Ctrl+K palette: dimmed scrim (click to close), 760 dp panel at top 70 with fade + 0.97 scale, groups Pages / Mods / Mod settings / OneConfig settings / Keybinds, rank = group then prefix match < word-prefix < contains, matched substring bolded, arrow keys wrap, Enter opens (queued if results still computing: generation counters), hover only selects 400 ms after the last key press (prevents mouse stealing selection while typing), keyboard selection auto-scrolls with header row awareness, footer key hints (arrows Move, Enter Open), "Nothing matches "x"" empty state; results computed on Dispatchers.Default; closes on navigation.

## Area: ui/sound

### Files
- `sound/UiSoundEvent.kt` - OPEN, CLOSE, CLICK, SLIDER_TICK, HUD_SELECT, HUD_DRAG_START/END, HUD_RESIZE_START/END.
- `sound/UiSoundService.kt` - platform service (ServiceLoader): play(event, theme, volume), startAmbience, stopAmbience(setDucking).
- `sound/UiSoundTheme.kt` - MODERN vs MINECRAFT sound sets; follow theme or forced by pref.
- `sound/UiSounds.kt` - gatekeeper: master switch + per-category switches + volume; ambience loop acquired while menu/editor open, restarted on theme change; previewing the new sound theme plays a sample immediately.

## Area: ui/util

### Files
- `util/CachedDropShadow.kt` - shadow drawn natively by the renderer (with optional hole so translucent windows do not show the shadow through themselves).
- `util/LayoutRef.kt` - tiny mutable holder used during layout passes.
## Area: ui/themes

### Files
- `themes/AccentColorAnimation.kt` - `animateAccentColorAsState(key, target)`: only a change of `key` animates (from wherever the colour was shown); otherwise it tracks the target exactly, so colours derived from a chroma (rainbow) accent never lag behind it.
- `themes/AnimatedTheme.kt` - `animateTheme(target)`: every theme colour and corner radius tweens over 350 ms on theme switch (circles/fonts/flags switch instantly); snaps instead while live-editing a custom theme (no lag while dragging colour pickers).
- `themes/CustomTheme.kt` - user-made themes: spec = name, base (Polyfrosted / PolyGlass / Minecraft), light/dark, background, surface, text, secondary text, border, optional accent, corners (Rounded / Soft / Square), glass 0-100; surfaces derived from these (alphas scale with glass amount); compact share code = JSON -> Deflate (best) -> URL-safe Base64 with a prefix; max count, ids sanitised (alnum, 16 chars); corrupt file backed up; delayed/coalesced save + shutdown-hook flush; custom themes embedded into profile export archives and adopted on import; WCAG contrast ratio helper, `readableOn` picks black/white, accent text auto-swaps if contrast < 3.
- `themes/GlassTintColor.kt` - glass tint modes: Clear, Stained (accent-tinted glass), Biome (samples the blurred game backdrop every 250 ms, computes a saturation-weighted dominant colour, boosts saturation x1.6+0.1 capped 0.85, min value 0.65, fades in with smoothstep on how colourful the scene is 0.05-0.25), eased with exponential follow (rate 5/s) and an idle loop that sleeps until the target changes; one "driver" composable owns the animation.
- `themes/Impls.kt` - built-in themes: Polyfrosted Dark/Light, PolyGlass Dark/Light (liquid glass), Minecraft Dark/Light (pixel style, icon overrides to MC-looking icons), Catppuccin Latte/Frappe/Macchiato/Mocha and Nord Dark/Light as "palette themes" with their own named accent choices (default accent index, group shared between light/dark).
- `themes/ModTheme.kt` - API for mods to derive a theme from a built-in one with overrides (`mod-<id>`).
- `themes/PrefsSync.kt` - pushes animation/blur/scale/transparency prefs into a shared prefs object used by the lower-level UI kit.
- `themes/Provider.kt` - accent resolution (palette accent > player accent; gradient end; liquid-glass sheen brush), `LocalTheme`, `Theme`/`ThemeWith` providers (applies accent text, opaque surfaces under reduce-transparency, animated theme, glass driver, scrollbar style), UI scale + pixel-grid density: scale fits window, then for pixel fonts snaps so a 14 sp reference "em" lands on a multiple of 5 px (min 10 px); user UI-scale slider changes are applied 400 ms after the last change (no relayout storm while dragging); toast theme synced (min alpha 0.92).
- `themes/Radii.kt` - corner-radius scale XS 6 / SM 8 / MD 16 / LG 20 dp; `cornerRadiusOrNull`; `concentric(inset)` = outer - padding for nested shapes; `themedShape` scales radii by the theme's button radius (pixel theme -> square).
- `themes/Structs.kt` - `UITheme` data class (all colours, shapes, flags: liquidGlass, minecraft style, cursorEffects, glow, shadow, isLight, typography, branding, icon overrides), opacity helpers (page default 88, sidebar 80); extra shapes stored outside the constructor by theme id because a dependent mod calls the generated `copy()` with a fixed signature (binary-compat trick).
- `themes/ThemeExtras.kt` - GlassTint mode, ReduceTransparency flag, palette accent choices per palette group ("player" accent, "recommended", or index) encoded as "group=idx,...".
- `themes/ThemeRegistry.kt` - registers built-ins + custom themes, activation (saves config, plays sound-theme preview or click), reload on profile change, renamed-theme migration ("PolyGlass Dark" -> "Polyfrosted Dark"), safe fallback to default.

### Notes
- Theme switch is a 350 ms crossfade of every token, including corner radii.
- "Biome glass" (tint follows the colours of the world behind the menu) is a distinctive, cheap effect (sampled 4x/s from the already-blurred backdrop).
- Accessibility: reduce transparency, reduced motion, contrast-checked accent text.
## Area: ui/screens (the pages)

### Files
- `screens/Changelog.kt` - Changelog page: 200 dp version list on the left (scroll fade), release card on the right grouped by Added/Changed/Fixed..., "Installed" badge on the running version, collapsible "For mod developers" section with the "API:" entries, page filter searches release text ("No releases match "x""), links clickable, loading/empty states.
- `screens/ChangelogDialog.kt` - modal (max 680 dp, 90% x 85% of window) that renders a Modrinth version's Markdown changelog in-game when a changelog/notification links to modrinth.com/.../version/...; "Open on Modrinth", loading/failed/empty states.
- `screens/ConfigScreen.kt` (1920 lines) - generic mod settings page renderer: category tabs (slide transition only when switching category; search lists every category at once), per-category scroll memory, subcategory headers, accordion cards (header switch + fold, 150 ms fold, option count "N options", reset-group in menu with reasons why disabled: "can't be reset while switched off" / "nothing has a default"), submenus (own page with breadcrumb, or expand-in-place when no page), live search narrowing to matching rows ("No settings match"), jump-to-option from search: opens correct tab, scrolls the row to a third from the top, highlights with an accent tint + outline (fade in 150 ms, hold 700 ms, fade out 900 ms), manual scroll cancels the scroll but keeps the highlight; label beside control or stacked above when the title would not fit; width reservation per control type; a compact variant (`HudConfigScreen`) used inside the HUD editor's narrow column; display-state listener counter re-flattens the list when options get hidden/shown by dependencies.
- `screens/Credits.kt` - Credits page: people (role groups), "Special thanks" (team, translators incl. third-party translation packs, contributors/testers), legal/corporate footer, searchable.
- `screens/CustomThemeEditor.kt` - custom theme creator: start from any theme (menu with preview thumbnails), name, base, colours (background, surface, text, secondary text, border) with live WCAG contrast warnings ("Text is hard to read on this background", threshold 4.5; secondary 3.0) and a one-click "Fix", accent (own or "Use my accent"), corners, glass amount; copy/paste theme share codes with an "Add "X" to your themes?" confirmation and "That isn't a theme code" error; duplicate ("X copy #2" naming), reset to base, armed delete ("Click again to delete"), max count message.
- `screens/Hotwire.kt` - Hotwire (live mod manager) page: dense grid/list toggle of installed mods, pick several and switch them on/off live, filter chips "Has update" / "Libraries" (libraries hidden by default), update check once per session (+ manual "Check for updates" when auto checks are off), "Review these updates" dialog listing everything a batch would change, apply live or next launch, notifications with "Copy bug report" action (report zip copied to clipboard as a file), jar icons read once off the UI thread and cached per mod+version.
- `screens/HotwireAdd.kt` - "Add mods" page: sources Modrinth search (category groups, debounced, Load more with de-dup across pages, installed mods hidden), Updates, From file (system file dialog), open Downloads folder; each hit shows author, description, download count, Install/Update; plan preview card with download progress, Pause/Resume/Cancel; leaving the page cancels unused plan downloads.
- `screens/KeybindKeymap.kt` - visual keyboard + mouse map of all keybinds: keys coloured In use (accent) / Clashing (error) / Free; hover tooltip lists up to 5 bindings then "and N more"; click a key -> popup to bind something to it (search all keybinds, Hold mode, Unbind), unavailable keys greyed ("Minecraft can't use this key"); auto-detected keyboard layout with override; mouse buttons as targets; text shrinks 12 -> 7 sp to fit keycaps.
- `screens/Keybinds.kt` - Keybinds page: groups per mod (collapsible with "N keybinds" counts; vanilla collapsed by default), search through the corpus, conflict line "Conflicts with X, Y" under clashing binds, plus the keymap view.
- `screens/ModConfig.kt` - opens a mod's config page; "Mod not found" state; mods with their own screen show "This mod opens its own settings screen" + Open settings button; page rebuilt after toggling a mod because values may swap.
- `screens/ModSortControl.kt` - sort dropdown in the header (Custom "Drag cards to reorder", Alphabetical, Enabled first, Disabled first) with a confirmation when switching would discard a custom order.
- `screens/Mods.kt` - Mods page: grid of mod cards grouped by type with collapsible headers; filter tabs (All / categories / Favorites / Hidden with empty-state hints "Star a mod on its card to keep it here."); drag to reorder with a floating overlay card (page unclips while dragging), dashed slot outline that turns favourite-coloured when the drop would make it a favourite; card = icon or live preview, name, footer band that fills with accent when enabled (text contrast checked), toggle dot+ring with glow, star (hover hint), "needs setup" for HUDs not placed; read-only toggles polled every 250 ms; right-click menu: Open settings, Add/Remove favorite, Hide/Show mod, Enable/Disable (disabled with reason "switched on and off somewhere else"), Open HUD editor, Reset to defaults (confirm "can't be undone"), Copy mod id; cards never take focus (avoids slide-in when scrolled back).
- `screens/Preferences.kt` - Preferences page rendering OneConfigConfig through ConfigScreen.
- `screens/Profiles.kt` - Profiles page: profile cards (140 dp, icon band, star favourite, active marker), New profile (name, icon picker), Rename, Clone, Change icon, Change keybind ("Press it anywhere in game to switch to this profile"), Export as zip, Import zip (validates "isn't a OneConfig profile", name/file clash messages), Open profiles folder, Delete (confirm), "Separate controls per profile" toggle (each profile keeps its own vanilla controls); busy overlay "Applying profile changes... The game will stop responding until it finishes." only after 400 ms; switching done in a non-cancellable section so closing the UI mid-switch cannot strand state.
- `screens/SearchResultsScreen.kt` - global search results: matching mods as a 4-column card grid header, then options grouped by owning mod (live controls, mod order = order of best hit), "Searching..." / "No results for "x"" states; optional reveal animation (fade + rise 14 dp + scale 0.94, 520 ms, 45 ms stagger capped at 360 ms; items scrolled into view reveal faster 260 ms; already-revealed results do not re-animate as the query changes); opening a result navigates to its page/tab and highlights it.
- `screens/Themes.kt` - Themes page: 3-column theme cards with SVG previews, grouped by family with Dark/Light toggle per family, palette accent swatches (recommended / each named accent / "Use my accent"), "Make a custom copy", custom themes section, glass tint picker (Clear / Stained / Biome), sound theme card (Match theme / OneConfig / Minecraft), appearance options.

## Area: resources (`src/main/resources/assets/oneconfig`)

### Files
- `brand/atmofrost.svg` - Atmofrost brand mark (small SVG).
- `brand/by-polyfrost.svg` - "by Polyfrost" wordmark.
- `brand/oneconfig-icon.svg` - OneConfig icon. It is used as the built-in HUD owner icon, the island brand mark and the minimal-search leading icon.
- `brand/oneconfig-light.svg`, `brand/oneconfig-white.svg`, `brand/oneconfig.svg` - full OneConfig wordmarks for dark, white and default backgrounds. The sidebar logo is tinted with the accent by a luminance colour matrix.
- `brand/oneconfig-mc.svg`, `brand/oneconfig-mc-light.svg` - Minecraft-style (pixel) logo variants for the Minecraft themes.
- `brand/polyfrost.png` - Polyfrost raster logo, used on the Credits page.
- `en_default.lang` - English fallback strings (sidebar titles, mod categories, preference titles and descriptions, picker strings, first-launch toast). Most other strings live inline as `translated(key, fallback)`, so the mod works without lang entries.
- `ico/default_mod.svg` - placeholder icon for mods without an icon.
- `images/catppuccin-frappe.svg`, `catppuccin-latte.svg`, `catppuccin-macchiato.svg`, `catppuccin-mocha.svg`, `minecraft-dark.svg`, `minecraft-light.svg`, `nord.svg`, `nord-light.svg`, `polyfrosted-dark.svg`, `polyfrosted-light.svg`, `polyglass-dark.svg`, `polyglass-light.svg` - vector mini-mockups of the UI in each theme's colours, used as theme card previews on the Themes page (custom themes reuse their base theme's preview).
- `images/head.png` - default player head for the sidebar account footer.

## Area: tests (`src/test`)

### Files
- `java/.../TestCompatibilityPlatform.java`, `TestI18nPlatform.java` - stub platform services so UI logic runs headless.
- `resources/META-INF/services/...CompatibilityPlatform`, `...I18nPlatform` - ServiceLoader registrations for those stubs.
- `api/ModCardGroupingTest.java` - untyped mods rank first, headers are inserted at group changes, collapsed groups keep their header, favourite boundary on drop, group bounds.
- `api/ModToggleStoreTest.java` - a mod kept on for this run stays off on disk.
- `api/ModToggleSupportTest.java` - finds the root "enabled" option, copes with Kotlin-style and differently cased names, ignores feature switches, a @MasterToggle marker wins, the toggle writes through.
- `api/TreeConfigDataTest.java` - a card shows the new version after a live update and keeps its own mod info while that mod is switched off.
- `api/settings/DropdownOptionDataTest.java` - blank labels keep their positions.
- `api/settings/ItemListOptionDataTest.java` - id normalisation keeps array, list and concrete list field types.
- `api/settings/RangeOptionDataTest.java` - clamping and half-up rounding for ranges.
- `api/settings/TileListOptionDataTest.java` - list metadata and ids are kept as given.
- `components/effect/EffectIdTest.java` - bare ids get a namespace, and dedup keeps the order.
- `components/picker/TilePickerSelectionTest.java` - multi-term search, single and multiple limits, selected tiles stay clickable when full, fitted grid height.
- `components/settings/SpinnerFormatTest.java` - spinner precision and whole steps for integer fields.
- `hud/HudModCardDataTest.java` - a HUD becomes a card, the "HUD" suffix is added once, card ids are unique, owner resolution.
- `hud/HudSettingsResetTest.java` - the epoch map drops removed HUDs.
- `hud/screens/HudHistoryTest.java` - undo/redo of moves and options, unsettled changes, one gesture = one step, a new change clears redo.
- `search/SearchMatchesTest.java` - fuzzy camelCase matching.
- `themes/GlassOpacityTest.java` - 0% opacity removes the glass and the default keeps it.
- `themes/PixelGridScaleTest.java` - pixel-grid scale cases for 4K and 8K screens and windows with no spare room.
- `themes/ThemeMigrationTest.java` - theme rename migration across profile switches.
- `kotlin/.../api/HotwireBridgeTest.kt` - plan to action labelling and batch re-planning with a fake bridge.
- `kotlin/.../hud/screens/HudSnapEdgesTest.kt` - which edge a dropped HUD keeps (centre, end, free drop, existing edge preferred).
- `kotlin/.../screens/HotwireTest.kt` - you cannot pick more mods than one switch takes.

Notable: the tests cover the pure logic: ordering, snapping, undo history, scaling maths, migrations and value round-tripping. None of them need a running game.

---

## Cross-cutting design decisions worth noting

1. **Everything is undoable or confirmable.** HUD edits use snapshot undo (100 steps). Destructive actions use confirm dialogs or "armed" two-click buttons. Paste-settings and theme codes ask "Add/Paste ...?" first.
2. **Explain, don't just block.** Locked HUDs say why (one toast, reused). Disabled menu items carry a `disabledReason` tooltip. Merge failures name the exact setting to change. Reset is greyed with a reason.
3. **Discoverability.** Shortcut hints sit inside every context menu. There is a keyboard-shortcut sheet (F1), a first-run tour, and canvas hints placed where they cover the least. The sidebar shows the palette key as a keycap and a "+N more" overflow link.
4. **Search everywhere.** One background corpus feeds the page filter, global results, the Ctrl+K palette, the HUD-editor island search and the minimal Spotlight menu. Results are live controls with "Jump to option" plus a highlight.
5. **History like a browser.** Back/forward covers pages, in-page tabs, each page's search query and scroll position (which survives the scene being rebuilt).
6. **Accessibility and comfort switches.** Master animations off, reduced motion, reduce transparency, UI scale with a pixel grid, sound categories plus volume, a fuzzy search distance, and "remember last page" timing.
7. **Performance hygiene.** Blur only while blur users exist. Baked glow sprites and shadows. Icons decode off-thread and preload ("warm"). Search indexing is debounced, incremental and off-thread. Writes are coalesced and atomic. Previews re-measure only when values grow. Option menus build lazily. Log spam is deduplicated.
8. **Robustness.** Every pointer handler is try/catch-wrapped in the editor. Missing pages, graphs and mods fall back safely. Config migrations are versioned with flags. Corrupt files get backed up. A binary-compat trick protects `UITheme.copy()`.

---

## Ideas for TurtMod (ranked, ideas only - no code copying)

1. **Snapshot-based undo/redo in the HUD editor.** Each step records the whole layout once it "settles", and a drag or nudge burst counts as one step. Add Ctrl+Z / Ctrl+Shift+Z / "Undo all". This beats recording every edit by hand and also catches edits made from the settings panel.
2. **Figma-style smart snapping and measurements.** Snap to screen edges, the screen centre, a 4 px safe padding and other HUDs' edges and centres. Add equal-gap snapping and distance badges to neighbours. Alt disables snapping, Alt+hover measures, and the 8 px grid toggles with G. The dropped HUD then grows from the edge it snapped to, so it stays aligned when its width changes (FPS digits, CPS).
3. **Vanilla HUD ghost outlines in the editor.** Record the rectangles vanilla draws (hotbar, hearts, XP, boss bar) during a frame. Show them as faint dashed boxes (toggle with V) so players can avoid overlaps.
4. **Ctrl+K palette polish.** Group results into Pages / Modules / Settings / Keybinds. Rank by prefix, then word-prefix, then contains, and bold the matched text. Ignore hover for about 400 ms after a key press. If Enter is pressed while results are still computing, queue it. Show footer key hints. TurtMod already has Ctrl+K, so these are cheap wins.
5. **"Jump to option" with a highlight.** A search hit opens the module page on the right tab, scrolls the row to about a third from the top, and pulses an accent outline (in 150 ms, hold 700 ms, out 900 ms).
6. **Changed-from-default dot plus reset that shows the default.** A small accent dot on any option that differs from its default. The right-click menu offers "Reset to default" with the default value shown inline ("On", "#FF00FF", "0.5"), and a per-card reset icon appears only when something changed.
7. **Per-module settings share codes.** Copy a compact code prefixed with the module id. Paste checks that the code belongs to this module, asks for confirmation, applies only the keys present and reports "Applied N settings". Theme codes work the same way (JSON, Deflate, URL-safe Base64).
8. **Profile hotkeys plus a "Profile switched" toast.** Bind a key per profile (never fires in menus). Offer an optional "separate vanilla controls per profile" setting. Support zip export/import with validation messages.
9. **Mirror TurtMod keybinds into vanilla Controls** under a "TurtMod" category, with two-way sync. Pair it with a **visual keyboard map** (keys coloured used / clashing / free, click a key to bind) and inline "Conflicts with X" lines.
10. **Multi-select editing with a "Mixed" state.** Select several HUDs and edit the settings they all share. Differing values read "Mixed", and one edit writes to all of them as one undo step.
11. **HUD groups and fused backgrounds.** HUDs whose edges touch merge into one background shape. Ctrl+drag pulls a HUD out. Double-click a group to edit inside it, and Esc steps out. Clear hints explain why two HUDs won't merge.
12. **Live previews on module cards plus a masonry HUD library.** Render each HUD in an offscreen preview that only grows, never shrinks (no reflow when the FPS digit count changes). Pack the library cards tallest-first and fade out HUDs that are already placed.
13. **First-run HUD editor tour.** Use a spotlight cut-out scrim, a card placed next to the focused element, progress dots, an interactive task step with an animated ghost-drag hint, and Skip/Back/Next. Store a seen-flag and add a "Show tour" menu entry.
14. **Smooth wheel scrolling (WheelGlide-style).** Make one notch about 96 dp and glide over 200 ms on a Hermite curve that keeps velocity across quick notches, capped at one viewport. Touchpads stay raw. Inner lists contain their scroll so the page does not jump.
15. **Remember last page with a time window** (Never / 15 s / 1 min / 5 min / Always). Restore it without a transition and keep the old search query. Also add a 300 ms "keybind close grace" so the same key press can't instantly reopen the menu.
16. **Notification centre (history) behind a bell in the menu.** Show an unread dot, relative times, action buttons on toasts (for example "Show HUDs", "Copy bug report") and right-click Dismiss / Copy text / Clear all. Reuse one toast instead of stacking duplicates.
17. **Theme polish.** Crossfade every colour and corner radius over 350 ms on theme change. Check contrast with WCAG: auto-flip accent text and warn in a custom theme editor with a one-click "Fix". Use a corner-radius scale with concentric nested radii. Add a "Biome glass" tint that samples the blurred world behind the menu (TurtMod's taste for real visual features fits this).
18. **UI sounds with categories** (open/close, click, slider tick, HUD drag/resize) plus volume, an optional ambience with music ducking, and a "Minecraft vs modern" sound set that follows the theme. A tick also plays when a drag-reorder crosses a slot.
19. **Minimal "Spotlight" menu on a separate key.** It shows just a search bar with results in two columns. Opening a result expands into the full menu, and Settings / Edit HUD quick actions show their key hints.
20. **Robustness and performance patterns.** Count blur users before rendering blur. Pre-bake glow and shadow sprites. Decode icons off-thread with a reserved placeholder box, and detect pixel art to pick nearest filtering. Coalesce atomic writes for small state files (favourites, order, collapsed groups). Wrap editor input handlers in try/catch with deduplicated logging, and close settings fields (commit focus) before saving on close.

Smaller nice touches you can take at no extra cost: a "+N more" sidebar overflow link; collapsible sidebar sections; "by X and N more" author bylines; a path field that greys the folder and highlights the file name; sliders always paired with a typed field that never clamps mid-typing; number fields that read "Mixed" until focused; Alt+Up/Down to reorder list rows; an "Inherit" chip for per-module overrides of a global value (for example per-HUD text colour inheriting the theme colour); a 3x3 alignment/growth-anchor picker with "Pins this corner; the HUD only grows away from it"; and a hover action bar above a HUD that stays reachable across the gap.
