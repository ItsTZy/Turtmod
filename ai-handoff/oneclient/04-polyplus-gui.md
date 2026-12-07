# 04 - PolyPlus GUI / screens / previews / wardrobe / onboarding (read-only inventory)

Source: `oneclient-src/PolyPlus` (Polyfrost PolyPlus, GPL-3.0). **Ideas only, no code copying.**
Everything below is my own description of what the code does; no source was run.

Scope: every file under a `gui` / `ui` / `screen(s)` / `preview` / `wardrobe` / `menu` / `onboarding` path.
That is **315 files**: 272 Kotlin/Java sources (all under `src/main/{kotlin,java}/org/polyfrost/polyplus/client/gui/`, ~83.5k lines) plus 43 resource files (`assets/polyplus/onboarding/**` and `assets/polyplus/textures/gui/pause/*`).
Tech stack note: the whole UI is **Jetpack Compose (Compose Multiplatform) running inside Minecraft** through OneConfig's `OneConfigComposeScreen` / `HudLayer`, drawn with Polyfrost's own Skia-like `PolyCanvas`. Multi-version via Stonecutter comments (`//? if >= 1.21.11`), from 1.8.9 to 26.3. TurtMod can't copy any of this (different stack, GPL), but the **design decisions** carry over.

Paths below are relative to `src/main/kotlin/org/polyfrost/polyplus/client/gui/` unless noted.

---

## Part 1 - Every file, one line each

### 1.1 Root `gui/` (44 files, plus the one Java accessor from `pausescreen/`)
| File | What it does |
|---|---|
| `java/.../gui/SensitivityConverterScreen.java` | Old-style (vanilla widgets) screen: converts old mouse sensitivity % + Windows pointer speed (auto-detected, warns if "Enhance pointer precision" on) into the equivalent raw-input sensitivity. |
| `java/.../gui/pausescreen/ClientTranslationsAccess.java` | Mixin accessor interface: what a lang key translates to WITHOUT server resource packs (so the custom pause menu shows clean labels). |
| `A11y.kt` | Focus regions enum (Tour, Nav, Tools, Banner, Play, Page, Bar, Scene), Tab/Shift-Tab focus wrapping, region modifiers for keyboard/narrator navigation. |
| `AccountActions.kt` | Coroutine-backed actions for the account switcher (switch, add Microsoft, add offline, remove), with idle/busy state. |
| `AccountSwitcher.kt` | Account panel (pages: Accounts, Add Microsoft, Add offline, Online services): list of MC accounts with heads, drill rows, "Connected" section (Discord link needs consent). |
| `BadModsDialog.kt` | Dialog listing known-problematic mods ("N problematic mods detected... we recommend removing them"), "Get X" replacement links, "Don't show again". |
| `ClientWatermark.kt` | In-inventory / options-screen watermark (logo + wordmark, 8 anchor positions, shadow, size/color configurable). |
| `ControllerFocus.kt` | Modifiers that make things focusable only when a game controller is active. |
| `CoverImageCache.kt` | LRU caches for cosmetic cover art and remote images, with spaced-out retries for failing images. |
| `EmojiAtlas.kt` | Emoji sprite atlas, glyph drawing, emoji-aware text wrapping for chat. |
| `EmojiPicker.kt` | Emoji picker popup button + grid panel for social chat. |
| `EmoteWheelScreen.kt` | Emote radial wheel overlay: multiple wheels, solo/duo emotes ("Release to pick a partner"), load-failed states, partner picker pages. |
| `HudComposeHost.kt` | Tiny host for Compose HUD layers across versions. |
| `MainMenuBackground.kt` | Enum of main-menu background choices (default animated FX vs panorama variants). |
| `MainMenuFx.kt` | **Animated main-menu backdrop**: 6 drifting soft radial "blobs" cycling 3 blues, an aurora sweep, 44 twinkling rising particles, mouse parallax with easing, vignette; frosted panels punch holes in the particle layer. |
| `MainMenuReplacement.kt` | Decides which main menu opens (Lobby / PolyPlus v1 menu / Vanilla), fallback to vanilla if the 3D lobby fails, swaps vanilla Multiplayer/Singleplayer screens for lobby pages. |
| `MenuBackgroundPass.kt` | Inline canvas pass that draws dark overlay + blue glow mask over the vanilla panorama when panorama backdrop mode is chosen. |
| `MenuPanorama.kt` | Which screens get the custom backdrop, panorama-ready checks, loading-screen backdrop (dark base + white wash), list tint. |
| `MenuScale.kt` | One scaling rule for menus: fit-to-design size times user UI-scale factor (0.5-2x), clamped. |
| `MenuWidgets.kt` | Shared main-menu kit: asset preloader, `PillButton`, frosted modifiers, 3D player preview spec (taller if wearing a hat), Social/Wardrobe/Host World pills, fullscreen + theme toggles, footer/copyright text, Outfit font. |
| `ModIntegrationButtons.kt` | Bottom icon bar buttons for other mods (Mod Menu, Screenshots...) found reflectively. |
| `ModpackChangelog.kt` | Changelog source for modpack updates (feeds notifications). |
| `OverlayScreen.kt` | Abstract Compose screen drawn over the previous screen (used by Social overlay). |
| `PauseMenuPanel.kt` | Adds the 3D player preview + extra buttons (Social, Wardrobe, Host World, playtime) INTO the vanilla pause menu, matching its grid exactly. |
| `PolyPlusCosmeticsScreen.kt` | Older full cosmetics screen (cart, checkout, equip/unequip with status strings). |
| `PolyPlusLobbyScreen.kt` | The Compose screen hosting the 3D "Lobby" main menu (`LobbyShell`). |
| `PolyPlusMainMenuScreen.kt` | **The v1 custom main menu** (layout notes in Part 2.1). |
| `PolyPlusOnboardingScreen.kt` | **2,906-line first-run onboarding wizard** (Part 2.2). |
| `PolyPlusOneConfigIntegration.kt` | Bridges to OneConfig: open mods page, cosmetics, screens settings, branded HUD-editor centre mark. |
| `PolyPlusShapes.kt` | Theme family variants (light/dark), pixel-art icon versions for the "Minecraft" UI style, `ThemedIcon`. |
| `RamGuideScreen.kt` | Step-by-step "Allocating RAM in OneClient" / JVM-args guide dialog with numbered steps, shown when JVM advice triggers. |
| `SocialAddFriend.kt` | Add-friend dialog. |
| `SocialConversation.kt` | Chat cooldown timers, world-invite banner in conversations. |
| `SocialCreateGroup.kt` | Create group chat dialog (name + member picker). |
| `SocialHostFlow.kt` | 3-step Host World flow (SelectWorld -> Configure -> InviteFriends), P2P vs LAN modes. |
| `SocialInviteToGroup.kt` | Invite friend to group dialog + shared dialog hint text. |
| `SocialOverlayScreen.kt` | Social overlay screen with an open animation. |
| `SocialPresence.kt` | Presence dot, "Appear offline" status picker. |
| `SocialPrimitives.kt` | Player avatar (head) and group avatar (stacked heads) components. |
| `SocialTheme.kt` | Social colors with WCAG contrast checks (`readableText`, `legibleOn` auto-picks legible ink over the scene). |
| `SocialToasts.kt` | Social notices toast host. |
| `VanillaMenuButton.kt` | Small "OneClient settings" button injected into vanilla options screens. |
| `WebpLossless.kt` | Hand-written WebP-lossless decoder (for remote images). |
| `WheelOverlay.kt` | Generic HUD radial menu (`HudRadialMenu`) + session handling used by emote wheel. |
| `WidgetPress.kt` | Helper to press vanilla widgets programmatically (for mirrored menus). |

### 1.2 `events/` (8)
| File | What it does |
|---|---|
| `events/ClaimReveal.kt` | Animated reward "reveal" when claiming an event day (timeline, equip-now button). |
| `events/EventEntry.kt` | Text for event pills ("Ready", tasks left, next unlock) on the lobby. |
| `events/EventGrid.kt` | Calendar-style slot grid for timed events + summary + task nudges. |
| `events/EventRewards.kt` | Reward cards (cosmetic thumbnails, titles). |
| `events/EventStage.kt` | Host layer that stages the reveal over the lobby. |
| `events/EventText.kt` | Date/time formatting helpers for events. |
| `events/EventWorld.kt` | Event header with back + event picker. |
| `events/EventsPage.kt` | Full Events lobby page. |

### 1.3 `gamesocial/` (10) - in-game social window
| File | What it does |
|---|---|
| `gamesocial/InvitesCard.kt` | Invites bell + invite rows. |
| `gamesocial/LeftPane.kt` | Left column: self header + thread tabs (All/Direct/Groups/Special). |
| `gamesocial/OverviewPane.kt` | Overview pane (quiet state, add-friend button). |
| `gamesocial/PartyPane.kt` | Party room: header + room chat. |
| `gamesocial/SocialMenuSize.kt` | Size enum (factor) for the in-game social window. |
| `gamesocial/SocialWindow.kt` | In-game social window layout/state (Party / Voice / World views). |
| `gamesocial/SoundboardPane.kt` | Soundboard sound list, delete confirm rows. |
| `gamesocial/VoicePane.kt` | Party voice chat settings (mic/speaker). |
| `gamesocial/VoiceStrip.kt` | Compact voice status strip. |
| `gamesocial/WorldPane.kt` | Hosted-world status pane (LAN status, heading). |

### 1.4 `lobbyshell/` (38) - the 3D lobby main menu
| File | What it does |
|---|---|
| `lobbyshell/LobbyChat.kt` | Player bar / roster (solo roster with your head). |
| `lobbyshell/LobbyChrome.kt` | **Lobby chrome**: top nav tabs (Play, Wardrobe, Marketplace, Social, Stats, News), right icon buttons (Discord, Mods, MC settings, fullscreen, notifications, More), quit with "click again to quit" arming (3 s) + quit confirm showing "Played today / Last played", accounts dock, reveal animations. |
| `lobbyshell/LobbyConsent.kt` | Inline consent card ("X needs online services") with accept/dismiss. |
| `lobbyshell/LobbyCustomize.kt` | "Customize your lobby" docked panel: scenes, widgets, opening animation, music, switch main menu style. |
| `lobbyshell/LobbyCustomizeKit.kt` | Docked panel + header + drill-row kit for customize panels. |
| `lobbyshell/LobbyCustomizePages.kt` | Music page (lobby music, volume, ambience), time-of-day. |
| `lobbyshell/LobbyCustomizeScene.kt` | Scene mode (Automatic / Pick / Follow server), your scenes vs bundled scenes, server-scene mapping. |
| `lobbyshell/LobbyDarkChrome.kt` | Forces dark chrome over the 3D scene, user theme for popups. |
| `lobbyshell/LobbyDock.kt` | Bottom dock tiles ("Customize lobby", events). |
| `lobbyshell/LobbyFeaturedCard.kt` | Corner card: featured/sponsored server or "prefer vanilla?" offer card. |
| `lobbyshell/LobbyKit.kt` | Layout constants (design 1600x900, margin 28, gap 16, nav 64, play unit 350x340...), glass-panel registration so the 3D scene can blur behind each panel. |
| `lobbyshell/LobbyLinkedMod.kt` | Notices/menu for linked companion mods. |
| `lobbyshell/LobbyMultiplayerPage.kt` | Full Multiplayer page: search, filters (All/Recent/...), grid/list toggle, folders (move/rename/delete), sort (Custom/A-Z/Z-A), online friends side panel. |
| `lobbyshell/LobbyMusicButton.kt` | Music mute/volume popup with ambience slider. |
| `lobbyshell/LobbyOnboarding.kt` | Runs the onboarding flow inside the lobby as a growing card. |
| `lobbyshell/LobbyPageKit.kt` | Page scrim, page title, lobby icon set. |
| `lobbyshell/LobbyPageScaffold.kt` | Page grid, header, underline tabs. |
| `lobbyshell/LobbyParty.kt` | Party roster/seats with tiered widths. |
| `lobbyshell/LobbyPartyPlay.kt` | "Play together" hooks, leader-moved card, follow leader's hosted world. |
| `lobbyshell/LobbyPinnedServers.kt` | Pinned-server chips on Home, drag-reorder, move left/right, unpin. |
| `lobbyshell/LobbyPlayUnit.kt` | **Play unit** (bottom-right card): source tabs (Singleplayer/Multiplayer/Replays), quick rows, big Play button, hero wash image from the server icon, status line (Offline/Incompatible/N online/Checking), Play together / Host world tiles. |
| `lobbyshell/LobbyRealms.kt` | Realms fetch/state (Open/Closed/Expired), invites count. |
| `lobbyshell/LobbySceneBrowser.kt` | Scene browser (captured lobby backdrops) with tools. |
| `lobbyshell/LobbySceneKit.kt` | Scene deletion model, notes, favourite star. |
| `lobbyshell/LobbySceneList.kt` | Scene sort/filter/search. |
| `lobbyshell/LobbySceneRename.kt` | Rename scene dialog. |
| `lobbyshell/LobbySceneRow.kt` | Scene card + swatch. |
| `lobbyshell/LobbySceneText.kt` | Scene mood gradient per biome/time, human-readable scene facts. |
| `lobbyshell/LobbyServerReorder.kt` | Drag-reorder state for server grid/list. |
| `lobbyshell/LobbyServerRow.kt` | **Server row**: 64dp row, favicon, name + pinned star + INCOMPATIBLE tag, MOTD, player count with hover sample tooltip, ping, Join button, More menu; folder rows; Realms group row. |
| `lobbyshell/LobbyServerTint.kt` | **Dominant-colour extraction from server favicon** -> tinted backdrop/wash per server. |
| `lobbyshell/LobbyServers.kt` | Server list model: kinds (Saved/Unsaved/LAN/Featured/Sponsored), slots (entry/folder/section), LAN discovery, pinging. |
| `lobbyshell/LobbyShell.kt` | Lobby state machine: pages enum, play source, server edit, accounts, join/host/play actions. |
| `lobbyshell/LobbyTour.kt` | First-visit coach-mark tour (4 stops: Play, Wardrobe, Social, Tools) anchored to real element rects. |
| `lobbyshell/LobbyWorlds.kt` | Singleplayer world list loader for the lobby. |
| `lobbyshell/MenuChrome.kt` | Wordmark, nav tab row with unread dots. |
| `lobbyshell/ServerListModButtons.kt` | Buttons other mods add to the vanilla server list, re-exposed in the lobby. |
| `lobbyshell/StartupAccessibility.kt` | Pre-onboarding accessibility step controllable fully by keyboard (narrator, sounds, reduced motion, language, "use standard startup"). |

### 1.5 `lobbysocial/` (13)
| File | What it does |
|---|---|
| `lobbysocial/SocialChatLink.kt` | Chat conversation interface + cooldown reasons. |
| `lobbysocial/SocialConversationPane.kt` | Conversation pane header/body. |
| `lobbysocial/SocialDirectory.kt` | Friends/threads directory page with toggle icon buttons. |
| `lobbysocial/SocialHost.kt` | Interface for "where social is hosted" (lobby vs pause), join helpers, Esc handling. |
| `lobbysocial/SocialHosting.kt` | Hosting state (current world name). |
| `lobbysocial/SocialListState.kt` | Friend filters (All/Online/Requests/Blocked) and thread filters. |
| `lobbysocial/SocialLiveSource.kt` | Live data adapter: relative times, invite labels. |
| `lobbysocial/SocialLook.kt` | Social look options (glass vs none, bubbles vs rows, relative vs clock time, group face style). |
| `lobbysocial/SocialModel.kt` | Social data classes (person, request, thread, world, party invite). |
| `lobbysocial/SocialPage.kt` | Availability states (Ready/Connecting/SignedOut/Declined) and page state. |
| `lobbysocial/SocialParts.kt` | Scroll fade edges, infinite-scroll paging. |
| `lobbysocial/SocialParty.kt` | Party menu (mic/speaker/voice/soundboard pages), member cells with location labels. |
| `lobbysocial/SocialRows.kt` | Thread list rows, "chat as" picker, reply filter. |

### 1.6 `marketplace/` (6)
| File | What it does |
|---|---|
| `marketplace/MarketplaceFraming.kt` | Computes how far worn cosmetics reach sideways so the preview camera frames them. |
| `marketplace/MarketplaceKit.kt` | Category rail. |
| `marketplace/MarketplaceLayouts.kt` | Marketplace layout with rail that jumps to grid sections and highlights the section on screen. |
| `marketplace/MarketplacePage.kt` | Marketplace page entry. |
| `marketplace/MarketplacePreview.kt` | Try-on 3D preview for the store. |
| `marketplace/MarketplaceState.kt` | Store state, ownership filter, bundles, cart. |

### 1.7 `menuwardrobe/` (6) - the lobby wardrobe
| File | What it does |
|---|---|
| `menuwardrobe/MenuWardrobeArt.kt` | Bakes cosmetic **portrait thumbnails** (384px) by rendering on a bare skin, auto-cropping by alpha, LRU 48. |
| `menuwardrobe/MenuWardrobeDrawer.kt` | Right-side drawer with page stack (Home / Slot / Library), 180ms page slide, "Wearing: X" + Unequip footer. |
| `menuwardrobe/MenuWardrobeLibrary.kt` | Library views: Outfits, Skins, Emote wheel, Purchase history (2 columns). |
| `menuwardrobe/MenuWardrobePage.kt` | **Wardrobe page** (Part 2.4). |
| `menuwardrobe/MenuWardrobePanels.kt` | Left "Equipped" rail grouped Main / Accessories, seasonal bundle offer, "Save this look", capes-only fallback panel. |
| `menuwardrobe/MenuWardrobePicker.kt` | Slot picker grid (3 cols), filters (Equipped/PolyPlus/Minecraft), search, double-click to equip, "Get more" tile, variants/colours, Apply button that reads Equip X / Unequip X / Equipped. |

### 1.8 `news/` (3), `panorama/` (2), `replays/` (3), `singleplayer/` (5), `stats/` (2), `serveredit/` (5), `widgets/` (7)
| File | What it does |
|---|---|
| `news/NewsCards.kt` | News cover image + kicker with unread dot. |
| `news/NewsFeed.kt` | News post model + feed fetch + unread state. |
| `news/NewsPage.kt` | News page with header and status. |
| `panorama/CustomPanorama.kt` | Downloads a remote **panorama pack** (sha1-verified, cached on disk, no retry storm), uses it as the main-menu cubemap unless a resource pack already provides one. |
| `panorama/DiskCubeMapTexture.kt` | Cubemap texture loaded from disk files. |
| `replays/ReplayLibrary.kt` | Replay list, thumbnails (downscaled), watch/open folder safely. |
| `replays/ReplaysCards.kt` | Replay thumb + context menu. |
| `replays/ReplaysPage.kt` | Replays page. |
| `singleplayer/SingleplayerCards.kt` | World banner/tile with icon, click to select, double-click to play. |
| `singleplayer/SingleplayerFlows.kt` | Create/edit/delete/backup world flows (modern). |
| `singleplayer/SingleplayerFlowsLegacy.kt` | Same for 1.8.9. |
| `singleplayer/SingleplayerPage.kt` | Singleplayer page with header. |
| `singleplayer/SingleplayerWorlds.kt` | World list with **tags** (Corrupted, Locked, Needs conversion, Incompatible, Newer/Older version, Hardcore, Experimental) coloured by tone, filters, "played 2 days ago". |
| `stats/StatsFormat.kt` | Count/duration/distance formatting. |
| `stats/StatsPage.kt` | Player stats page (totals rows). |
| `serveredit/ServerEditDialog.kt` | Add/Edit server dialog: name, address (validated), server resource packs, folder, delete confirm. |
| `serveredit/ServerEditStore.kt` | Saves server edits. |
| `serveredit/ServerPreviewCard.kt` | **Live preview card** inside the edit dialog: shows the server row as it will look, status Checking/Online/Incompatible/Offline. |
| `serveredit/ServerProbeDriver.kt` | Debounced live ping while typing an address. |
| `serveredit/ServerStatusProbe.kt` | Pings the typed address into a temp ServerData. |
| `widgets/BuiltinWidgets.kt` | Built-in pause/lobby widgets: Performance, Recording, Scene check, spark. |
| `widgets/ClockWidget.kt` | Clock widget with a sky gradient that follows real time of day + stars at night. |
| `widgets/LegacyPauseShellWidget.kt` | Adapter for older pause widgets API. |
| `widgets/MediaCardWidget.kt` | Now-playing media card widget. |
| `widgets/ShellWidget.kt` | Widget API: surfaces (LOBBY, PAUSE), sizes, scope. |
| `widgets/ShellWidgetRegistry.kt` | Widget registry for other mods (id validation, crash guard: a failing widget hides until reopen, then until restart). |
| `widgets/WidgetColumn.kt` | Drag-reorderable widget column. |

### 1.9 `pausescreen/` (21: 20 Kotlin here + the Java accessor in 1.1) - custom pause menu
| File | What it does |
|---|---|
| `pausescreen/OneClientPauseScreen.kt` | The Compose pause screen, router, world access. |
| `pausescreen/PauseAvatar.kt` | In-world avatar during pause: head/body follow the mouse with lead/limits, breathing, uses world light level. |
| `pausescreen/PauseCapture.kt` | Captures the vanilla pause screen's buttons (Resume/Options/Advancements/Stats/Quit/mod buttons) so the custom menu mirrors them, including modded buttons. |
| `pausescreen/PauseClassic.kt` | "Classic" style: vanilla-like 2-column grid + extra icon buttons row. |
| `pausescreen/PauseCustomize.kt` | Customize popup: pick pause style, toggle player preview, widgets, "All settings". |
| `pausescreen/PauseEvergreenMedia.kt` | Fallback media source. |
| `pausescreen/PauseKit.kt` | Shared pause kit: scale (min 0.72), compact breakpoint 1300, settings slide 240ms, danger tints, live state helpers. |
| `pausescreen/PauseMediaWidget.kt` | Media widget: colour pulled from album art, marquee titles, player name mapping (Spotify/Chrome/...), "Right-click to move or remove" learning hint. |
| `pausescreen/PauseModSource.kt` | Which mod owns a captured button. |
| `pausescreen/PausePerformance.kt` | Performance widget: FPS gauge (270 deg sweep, full at 240), frame time, server TPS/MSPT, CPU, spark profiler actions. |
| `pausescreen/PausePlace.kt` | "Where you are" text (server/world/realm, eyebrow/title/detail). |
| `pausescreen/PausePlatform.kt` | Version glue (vectors, world access). |
| `pausescreen/PauseQuickDock.kt` | "Compact" style: bottom dock of icon items (Social, Wardrobe, Mods, Options, World options, Host, More, Quit/Leave) + big Resume. |
| `pausescreen/PauseRecording.kt` | Recording widget (replay start/stop, elapsed). |
| `pausescreen/PauseSceneCheck.kt` | "Scene check": scores your current spot as a lobby backdrop (0-100) with tips ("Add some lights", "Move out from under trees"...). |
| `pausescreen/PauseScreenStyle.kt` | Enums: STEP_BACK_FLAT, STEP_BACK, COMPACT, CLASSIC, VANILLA; widget corner. |
| `pausescreen/PauseStage.kt` | **"Step back" camera**: on pause, camera glides out of first person into a framed third-person shot beside the player, hand sinks, HUD hides, slow drift + parallax, then returns. |
| `pausescreen/PauseStepBack.kt` | Step-back style layout: tabs Game/Wardrobe/Social, menu rows, Play/Resume button, flat avatar variant. |
| `pausescreen/PauseText.kt` | Resolves button text without server packs. |
| `pausescreen/PauseWidgetHost.kt` | Widget column host for the pause screen + widget face. |

### 1.10 `preview/` (9)
| File | What it does |
|---|---|
| `preview/BlockHighlightRenderer.kt` | Pure-2D isometric block renderer (real vanilla block textures, rotating cube) that draws the block-outline style (edge gradients, width, fill, rainbow, through-walls) for the onboarding/settings preview. |
| `preview/PlayerPreview.kt` | **3D player preview composable**: live offscreen render or cached bitmap, drag to rotate (0.5 deg/px, pitch +-45), controller pan, auto-spin, edge + bottom alpha fades via DstIn masks. |
| `preview/PlayerPreviewOffscreen.kt` | Registry of live preview entries; renders them all into offscreen targets once per frame (spin 37.5 deg/s), releases idle ones. |
| `preview/PlayerPreviewRenderer.kt` | 1,872-line renderer: dummy player entity in a stub ClientLevel (works off-world), ortho projection, custom UI lighting, cosmetics/pet/cape/skin overrides, try-on animation signals, GPU readback with edge fade, 3 code paths (26.x, 1.21.x, legacy). |
| `preview/PlayerPreviewSource.kt` | `LocalLive` or `Override(equipment, pet, cape, mojangCape, skin, tint)`, plus key/fill light vectors. |
| `preview/PreviewRotation.kt` | Shared yaw/pitch state + "user rotated" flag. |
| `preview/PreviewTryOn.kt` | Simulated movement for try-on: jump (physics), sneak/sprint/swim/glide signals, pulses (600ms), walk-leg speed. |
| `preview/UnityMotionBlur.kt` | CPU motion-blur smear of a screenshot (4-16 samples, premultiplied, cached) for the motion-blur strength preview. |
| `preview/VanillaTextures.kt` | Loads vanilla textures (fire, blocks) from the game jar for previews. |

### 1.11 `screens/` (71: 4 root, 5 connection, 14 packs, 4 realms, 28 settings, 9 world, 7 worldoptions) - replacement vanilla screens ("Screens")
| File | What it does |
|---|---|
| `screens/ScreenRouter.kt` | Which shell a replaced screen lives in (Lobby / Menu / InGame) and routing. |
| `screens/ShellFrame.kt` | Common frame for replaced screens: 220ms reveal + 12px lift, world dim 0.45 in-game, close button, "Switch to the vanilla screen" button, a one-time hint "Prefer the vanilla screen? You can switch back in OneClient > Screens" shown 3 times. |
| `screens/ShellModal.kt` | Modal sizing/scale constant. |
| `screens/ShellScreen.kt` | Base Compose screen class with `ScreenHost`. |
| `screens/connection/ConnectingScreen.kt` | Replaces vanilla ConnectScreen: "Joining server" card with server title, address hidden option, narration delay. |
| `screens/connection/ConnectionCard.kt` | **Connecting/loading card**: server icon + title, step progress (5 steps, terrain is step 4), pulse 900ms, scene dim, settle/cover animations; `TerrainCard` keeps the same card through "Loading terrain" so joining is one continuous card. |
| `screens/connection/ConnectionRoutes.kt` | Routes vanilla connection screens to shells. |
| `screens/connection/DisconnectedShellScreen.kt` | Disconnected screen in the same card style, "Rejoin world" primary for P2P. |
| `screens/connection/StatusMessageScreen.kt` | Generic message screen in card style. |
| `screens/packs/PackBody.kt` | **Resource pack screen**: two columns Available/Selected, breadcrumbs, folders, multi-pick + transfer arrows, "turn on/off every pack shown", badges ("From server"), required/locked tooltips, drag hints. |
| `screens/packs/PackBridges.kt` | Online pack actions from other mods + detours. |
| `screens/packs/PackDrag.kt` | Drag-and-drop between columns and into folders (drop targets, landing positions). |
| `screens/packs/PackFiles.kt` | File operations on pack folder. |
| `screens/packs/PackFolders.kt` | Real sub-folders as pack folders (with meta: description/hidden/icon). |
| `screens/packs/PackLinks.kt` | Linked packs. |
| `screens/packs/PackPage.kt` | Pack page header. |
| `screens/packs/PackProfiles.kt` | **Pack profiles** (named sets of enabled packs) save/load. |
| `screens/packs/PackRoutes.kt` | Routes vanilla pack screen + settings page provider. |
| `screens/packs/PackSession.kt` | 1,640-line pack session: sort, filter, placement, dialogs, move plans, apply. |
| `screens/packs/PackShellScreen.kt` | Pack screen shell. |
| `screens/packs/PackSources.kt` | Pack sources. |
| `screens/packs/PackToolbar.kt` | Search, filter counts, overflow menu with profiles. |
| `screens/packs/PackTreeWatcher.kt` | Watches the packs folder for changes live. |
| `screens/realms/RealmsBody.kt` | Realms list body with state blocks / unavailable reasons. |
| `screens/realms/RealmsCompat.kt` | Realms API version glue. |
| `screens/realms/RealmsRoutes.kt` | Realms routing. |
| `screens/realms/RealmsShellScreen.kt` | Realms shell with Realms/Invites tabs + notices. |
| `screens/settings/ArgentumBridge.kt` | Bridge that renders another mod's (Argentum) option pages natively. |
| `screens/settings/ArgentumSettingsPages.kt` | Pages for it, plus FOV group. |
| `screens/settings/GeneralOptions.kt` | Vanilla options regrouped into sensible sections (Sound: Volume/Output/Music; Mouse: Movement/Scrolling/Cursor; Chat: Messages/Appearance/Other; Online: Servers/Realms/Privacy). |
| `screens/settings/GeneralSettingsPages.kt` | Renders those sections in 1-2 columns. |
| `screens/settings/InputSettingsPages.kt` | Controls/Language pages, page header with actions. |
| `screens/settings/InputSettingsPlatform.kt` | Language list with search terms. |
| `screens/settings/KeyBindsPlatform.kt` | Keybind rows, key capture. |
| `screens/settings/KeyBindsSection.kt` | **Keybinds**: search by Name/Key/Category/Everything, views All / Clashing (n) / Not bound (n), category dropdown, sort (default, name, key), "Showing key binds on [key]". |
| `screens/settings/Keymap.kt` | **Visual keyboard + mouse map** (US/UK QWERTY, AZERTY, QWERTZ, Dvorak, Colemak, auto-detected) showing what each key is bound to; click a key to filter. |
| `screens/settings/OneClientSettingsPages.kt` | Shows the client's own config trees inside the same settings shell, with search; fallback "Open in OneConfig". |
| `screens/settings/SettingsBody.kt` | **Settings shell**: left category list grouped Game / OneClient, search box, tab segments, horizontal wheel scrolling fix, "jump to setting" focus highlight (alpha 0.14, holds 2.5 s), Reset to default per row. |
| `screens/settings/SettingsHeader.kt` | Page header + owner eyebrow ("from Sodium"). |
| `screens/settings/SettingsLabels.kt` | Option label translation. |
| `screens/settings/SettingsLegacyOptions.kt` | 1.8.9 options. |
| `screens/settings/SettingsLobbyPage.kt` | Settings as a lobby page. |
| `screens/settings/SettingsMemory.kt` | Remembers last category/tab. |
| `screens/settings/SettingsModel.kt` | Categories: Video, Sound, Controls, Mouse, Skin, Accessibility, Language, Chat, Online, Resource packs, More from mods; row kinds. |
| `screens/settings/SettingsOptionRows.kt` | Turns any vanilla `OptionInstance` into a row (slider/cycle/toggle) via reflection. |
| `screens/settings/SettingsPages.kt` | Page provider API, owners (Minecraft / OneClient / mod), placement. |
| `screens/settings/SettingsPauseLayer.kt` | Settings sliding over the pause screen. |
| `screens/settings/SettingsPlatform.kt` | Video settings session (mipmaps, filtering...). |
| `screens/settings/SettingsRoutes.kt` | Routes vanilla options screens. |
| `screens/settings/SettingsScreen.kt` | Settings shell screen. |
| `screens/settings/SettingsSearch.kt` | Search across every option with "Category › Section › Option" paths, 80 results. |
| `screens/settings/SkinSettingsPage.kt` | Skin layers page. |
| `screens/settings/SodiumBridge.kt` | Renders Sodium's option pages natively in the shell. |
| `screens/settings/SodiumLegacyBridge.kt` | Same for older Sodium. |
| `screens/settings/SodiumSettingsPages.kt` | Sodium pages + FOV (since Sodium replaces video page and FOV lives on vanilla main options). |
| `screens/world/CreateWorldPage.kt` | Step-by-step create-world wizard with footer and blocked reasons. |
| `screens/world/EditWorldPage.kt` | Edit world page. |
| `screens/world/WorldDialogs.kt` | Confirm dialog + Direct Join dialog shells. |
| `screens/world/WorldDraft.kt` | World draft interface, sections, game modes, difficulty. |
| `screens/world/WorldDraft189.kt` | 1.8.9 implementation. |
| `screens/world/WorldDraft26.kt` | Modern implementation over vanilla CreateWorldScreen state. |
| `screens/world/WorldKit.kt` | World page kit (content column, section spacing, actions). |
| `screens/world/WorldRoutes.kt` | World screens routing. |
| `screens/world/WorldShellScreen.kt` | World shell base. |
| `screens/worldoptions/WorldOptionsMultiplayer.kt` | Open-to-LAN options (port, mode, commands). |
| `screens/worldoptions/WorldOptionsParts.kt` | Options card rows. |
| `screens/worldoptions/WorldOptionsPlatform.kt` | Snapshot/changes of in-world options. |
| `screens/worldoptions/WorldOptionsRoutes.kt` | Routing. |
| `screens/worldoptions/WorldOptionsRules.kt` | Game rules editor. |
| `screens/worldoptions/WorldOptionsSession.kt` | Session: Main/Rules pages, sections, items. |
| `screens/worldoptions/WorldOptionsShell.kt` | Shell screen. |

### 1.12 `wardrobe/` (19) - wardrobe/store building blocks
| File | What it does |
|---|---|
| `wardrobe/AuraColorPicker.kt` | Aura particle colour swatches + HSB custom picker (pad 0.05 / hue 10 steps for keyboard). |
| `wardrobe/CustomColours.kt` | "Try your own colors" per cosmetic slot: draft, start over, save, locked slots. |
| `wardrobe/LocalSkinModel.kt` | Polls whether local skin is slim. |
| `wardrobe/WardrobeActions.kt` | All equip/unequip/outfit/skin/aura/wheel actions with progress + result messages, one-change-at-a-time lock. |
| `wardrobe/WardrobeCapes.kt` | Cape group heading + "Show over other mods" force toggle explaining cape priority. |
| `wardrobe/WardrobeCommon.kt` | Card label. |
| `wardrobe/WardrobeGrid.kt` | Store/wardrobe grid cards with action button + context menu (Preview / Equip / Add to cart / Buy now / Wear / Rename / Delete), badges (NEW, SAVE x%, BUNDLE). |
| `wardrobe/WardrobeHeader.kt` | Header: anchor chips, cart button, history, refresh, Character/Emote wheel mode toggle. |
| `wardrobe/WardrobeHistory.kt` | Purchase history list. |
| `wardrobe/WardrobeLibrary.kt` | Outfit thumbnails, outfit cycler, **Add skin dialog with three sources: Username / URL / File**. |
| `wardrobe/WardrobeLoading.kt` | Loading/failed cosmetics screen with retry. |
| `wardrobe/WardrobeModels.kt` | Cart entries, variants, error->message mapping, store sections (Featured/Outfits/Skins/Emotes/Cosmetics), sort. |
| `wardrobe/WardrobePreview.kt` | Preview panel (variants, colors, outfit bonuses text, "Reset view"). |
| `wardrobe/WardrobeShell.kt` | Older wardrobe shell, return point, capes-only screen. |
| `wardrobe/WardrobeStoreData.kt` | Builds the wardrobe list sections (Popular, Bundles, Minecraft capes "everyone sees this", PolyPlus capes "only PolyPlus users see"). |
| `wardrobe/WardrobeStorePanels.kt` | Price label (FREE, discount), cart panel with totals, item detail panel. |
| `wardrobe/WardrobeThumbnails.kt` | Live/baked cosmetic thumbnails with per-type framing (yaw/scale/anchor), OWNED badge. |
| `wardrobe/WardrobeTryOn.kt` | "Try it" bar: actions Jump, Sneak, Sprint, Swim, Glide, Get hurt, Wear again; plain-English lines ("Swings as you move", "Plays when you put it on"). |
| `wardrobe/WardrobeWheelEditor.kt` | Emote wheel editor: multiple wheels, slots, clear slot, new/remove wheel. |

### 1.13 Resources (43)
| Files | What |
|---|---|
| `onboarding/bettergrass/grass-{off,fastest,fast,fancy}.png` | 4 pre-rendered screenshots, one per Better Grass mode (preview swaps image). |
| `onboarding/dynamiclights/{off,on}.png` | Before/after screenshots. |
| `onboarding/gamma/gamma-{dark,bright}.png` | Two shots crossfaded by the brightness slider value. |
| `onboarding/guides/{better-grass,block-outline,mount-opacity,overlay-fire,overlay-shield}.png` | "Where to change this later" screenshots of the config UI. |
| `onboarding/hudfirst/{hud-editor,mods-menu}.png` | Screenshots for "what the keybind opens first". |
| `onboarding/motion-test.png` | Generic scene used for motion-blur and fire previews. |
| `onboarding/mountopacity/{mount-scene,mount-full}.png` | Scene + horse-head layer, alpha-faded by slider. |
| `onboarding/shield/{shield-scene,shield-layer}.png` | Scene + shield layer, translated down by slider. |
| `onboarding/skinlayers/{off,on}.png` | Before/after. |
| `onboarding/waveycapes/off.png` + `wave-0..7.png` | 8-frame cape animation loop (1080 ms). |
| `onboarding/*.svg` (check-verified, chevron-selector, compass, diamond, flash-off, shopping-bag, sun, zap) | Icons. |
| `textures/gui/pause/{host-world,settings,social,wardrobe}.png` | Pixel icons for vanilla-styled pause buttons. |
(Not in scope but used: `assets/polyplus/mainmenu/` holds ~55 untitled-UI SVG icons + `server.png`, `hypixel.png`, `avatar.png`, `logo.svg`, `footer-logo.svg`.)

---

## Part 2 - Deep notes on the important screens

### 2.1 v1 main menu (`PolyPlusMainMenuScreen` + `MenuWidgets` + `MainMenuFx`)
- **Design canvas 1240 x 720**, scaled to fit the window ("contain"), multiplied by MC GUI scale / 2 x 0.88 trim and the user UI scale (0.5-2x), never above fit. Edges use a helper so margins shrink with the scale but stick to the real window edge on wide screens.
- **Layout (3 columns + chrome)**:
  - Center column 440 wide, pinned to bottom with inset `(720-446)/2`: 96px logo with a 3px-offset 20% shadow copy, "ONECLIENT" wordmark 42sp bold, letter spacing 2.5, same drop-shadow trick; 48 gap; full-width pill buttons 14 apart: Singleplayer, Multiplayer, Realms (hideable/version-gated), then a row Settings | Mods (15 gap).
  - Left column 300 wide: **Featured/Sponsored server card** (SPONSORED caption, Dismiss ghost button if allowed, 42px icon, title 16sp, 2-line description, full-width primary CTA 34 high) then **Quickplay** dropdown pill (chevron rotates 180) listing up to 3 most-recent servers AND worlds merged by last-played; each row 64 high: 42px favicon (fallback art, special Hypixel art), title, "12,345 players online" or "Singleplayer · Survival", hover chevron. Empty state: "Nothing played yet / Recents show up here".
  - Right column 300 wide: **live 3D player preview** (210 tall, scale 0.96; becomes 270 tall/0.82 if wearing a hat so it doesn't clip), yaw 180+22.9 (3/4 view), bottom fade so the feet dissolve; then Account pill (your head + name, opens account switcher), Host World, Social (unread dot), Wardrobe.
  - Option `swapMainMenuSideColumns` mirrors left/right.
  - Top-right window controls row (framed icon buttons, tooltips below): switch to Lobby, switch to vanilla menu, theme toggle, notifications bell (popup), fullscreen (not on Mac), Quit (turns red on hover). Quit is ignored for the first 500 ms after opening (stops accidental quit from a double click carried over).
  - Bottom center: mod integration icon bar (Mod Menu, Screenshots). Bottom-left brand + platform label, bottom-right "Copyright Mojang AB" 70% alpha.
  - Every block is individually hideable by config (realms, quickplay, mod buttons, footer, alt manager, host world, social, cosmetics).
- **Loading**: first frame first (`withFrameNanos`), then on IO: featured servers warm-up, saved server list + recent servers, worlds, raster assets preload. Server pings only re-run after 5 minutes per server (weak map), pinger ticked every 200 ms.
- **Background** (`MainMenuFx`): base `#11171C`; 6 big soft radial blobs (radius 45-60% of width) drifting on sin/cos, breathing radius +-12%, alpha pulse, colors cycle through `#1878F1` / `#24D3EE` / `#6D5EF6`; a diagonal aurora band sweeping slowly; 44 tiny particles rising and twinkling (hash-seeded, deterministic); mouse parallax eased at 2% per frame with different depth per blob; optional vignette. Glass panels register their rects and the particle layer is clipped OUT of them so particles never show through frosted cards. Reduced motion freezes time and centers the mouse.
- Alternatives: panorama backdrop (vanilla or downloaded **custom panorama pack**, verified by sha1, skipped if a resource pack has one) with a dark overlay + blue glow mask on top.
- Also injects a vanilla-pause-menu version of the preview/buttons (`PauseMenuPanel`) aligned to vanilla's 24px grid.

### 2.2 Onboarding wizard (`PolyPlusOnboardingScreen`)
**Shell**: one 880x660 panel (design 1920x1080, scaled to fit and GUI scale) on blurred panorama. Panel **springs its size** between pages (Terms/Accessibility use a compact 620-wide panel; height animates). In the lobby variant the panel **grows out of a 300x84 pill** in sync with the startup animation, content fades in after 35% of the grow.
**Bottom navigation** (y = height-56): left Skip (page 1) or Back + ghost "Skip setup"; center page dots (12px active, 10px others, 5 gap); right primary Next/Finish (100 wide, arrow icon). Labels change per page: "Agree" + secondary "Decline" on terms, "Got it" on guides. Next can be blocked with a spoken reason ("Choose a mode to continue"); hint text appears left of Next. Esc is swallowed (no accidental exit). Every page announces "Step N. ..." to the narrator.
**Pages are built dynamically** - only what is still unanswered is shown, so updates can show just the new questions:
1. Accessibility (pre-step, keyboard driven: narrator, sounds, accessibility, reduced motion, language as chips in rows of 2; "Use Minecraft's standard startup" link).
2. Terms: "Agree to the Terms of Service and Privacy Policy to use online features." Decline is allowed and explains what turns off.
3. **Look & Feel**: UI Colors (Dark/Light chips), **UI Style** cards (Polyfrosted / PolyGlass / Minecraft) each with a **tiny drawn mock window** (sidebar, accent bar, 2x3 mod cards, glass sheen) rendered with that theme's real colours, GUI Scale slider (Auto at the end) with value badge, applied live on release.
4. Screens: table of 6 replaceable screens (Settings, Create/edit world, Connecting, Realms, Pause screen, Loading screen), each row title + one-line description + OneClient/Vanilla chips; "Use all"/"Use none" buttons.
5. Mod Sorting: two cards showing a **real scaled-down mod-grid** (2x4 real mod cards at 0.x scale) for Recommended vs Alphabetical.
6. Toggle Sprint: Enabled/Disabled chips with description.
7. **Mod cards, 2 per page** (card 386x430): icon + title, **preview 150 high**, one-line plain-English description, then controls (label 94 wide, slider, value badge 62 wide; or On/Off chips; or dropdown opening upward). Cards:
   - Better Grass: dropdown Off/Fastest/Fast/Fancy -> swaps one of 4 screenshots + **FPS badge** (400/300/200/100 coloured green->red).
   - Fire Overlay: Height + Fade sliders -> the **real vanilla fire texture** drawn twice over a scene, moved/faded live (animated).
   - Shield Height: slider -> shield layer image translated down over a scene.
   - Mount Opacity: slider -> horse-head layer alpha over a scene.
   - Wavey Capes: toggle -> 8-frame looping animation vs still image.
   - Skin Layers: toggle -> on/off image.
   - Dynamic Lights: dropdown -> on/off image + FPS badge per mode.
   - Fullbright: Brightness + "Toggles to" sliders, Smooth toggle, **inline key-binding chip** ("Press a key") -> crossfade dark/bright screenshots by value.
8. **Block Highlight editor page**: rotating isometric block preview (real textures, spins slowly; frozen when reduced motion) next to: Preset stepper (< Name >, shows "Custom" once edited), outline colour swatches (8 named colours + rainbow), Opacity, Thickness (0.5 steps), Through walls, Animations, Fill (+ fill colour/opacity revealed only when on).
9. Watermark: live HUD-style preview pill + Show/Hide.
10. OneConfig keybind opens: two screenshot cards "Mods Menu" vs "HUD Editor".
11. **Motion Blur**: first a 6-10 s automatic **FPS measuring page** (spinner "Checking your frame rate... about 6 seconds", "Pick manually" appears after timeout), then 3 mode cards (Disabled / Performance / Quality) each showing a **fake Minecraft-font "FPS: 300/225/200" HUD** coloured by cost and a "Recommended" tag from the measurement; Blur Strength slider 1-10 disabled when off; live **CPU-smeared screenshot** shows the strength.
12. **Guide pages** ("Where to change this later: Fire Overlay" + route "Mods -> Overlay Tweaks -> HUD -> Fire" + options + screenshot) are added ONLY for cards the user actually touched.
13. Done: big check icon, "All Done!".
**Data rules**: values are only written on Finish; "touched" tracking means untouched cards keep the mod's own value; per-card "settled" flags + a settings version let new cards appear later without re-asking old ones; current values are read back from the installed mods first (`ModReads`) so the wizard shows reality.

### 2.3 Previews (technique summary)
- **Screenshot-swap previews** (grass, lights, layers, capes): cheapest, honest, paired with an FPS-cost badge.
- **Layered composites** (shield, mount, gamma, fire): background scene + one transparent layer whose offset/alpha/crossfade is bound to the slider with `animateFloatAsState` so it eases instead of jumping.
- **Real-asset draw** (fire overlay uses the game's fire texture with nearest filtering; block highlight renders real block textures in a hand-rolled isometric projector).
- **Procedural** (UI style mock windows; motion-blur smear done on CPU and cached per strength).
- **Live 3D player** (offscreen FBO each frame, ortho camera, custom key/fill light, drag to rotate, auto-spin, DstIn alpha masks to fade edges/feet). Wardrobe auto-turns the model to show the back when the cape/back slot is picked unless the user already rotated it (300 ms tween, shortest path).
- **Try-on simulation**: buttons make the preview jump (real gravity numbers), sneak, sprint, swim, glide, get hurt, re-equip, so animated cosmetics can be seen reacting.
- **Live server preview** in the add-server dialog (debounced ping while typing).

### 2.4 Wardrobe / cosmetics flow (lobby `WardrobePage`)
- Layout: left **Equipped rail** (groups Main / Accessories, each slot shows current item name or "Empty"; refresh + back), center free area = the model (in the 3D lobby the real lobby avatar is driven; otherwise a PlayerPreview with soft oval ground shadow, side scrims 62% black at edges), right **drawer** (panel width) with page stack.
- Drawer Home: Outfits row ("Save this look", cycle outfits) or consent card, libraries (Outfits, Skins, Emote wheel, Purchase history), seasonal bundle / "Not in your collection yet" offer -> Open Marketplace.
- Slot page: grid of owned items for that slot (Mojang capes + PolyPlus items mixed, filters Equipped/PolyPlus/Minecraft, search), **hover = instant preview on the model**, leaving hover keeps it 600 ms so you can reach the Try bar; click selects; double-click equips; footer "Wearing: X  [Unequip]"; Apply button text matches the action.
- Variants / custom colours / aura colour picker live in the slot page.
- Status messages ("Equipping X...", "Equipped X.") appear as a badge under the model for 4 s; only one look change runs at a time ("Another change is still running").
- Offline/no consent: Wardrobe still works for **Minecraft capes only** with an explanation and "Turn on online services".
- Capes UX explains priority clearly: "Minecraft capes: everyone sees this cape" vs "PolyPlus capes: players with PolyPlus see this instead"; toggle "Show over other mods".
- Skins library: Add skin from **Username / Image URL / PNG file**, with inline validation, Wear / Rename / Favourite / Delete (confirm).

### 2.5 Lobby main menu (the newer default)
- A real 3D world scene behind the UI (captured "scenes" from your own gameplay, scored by Scene check), frosted glass panels that register their rects so the scene is blurred only behind them.
- Design 1600x900; nav bar 64 with tabs Play / Wardrobe / Marketplace / Social / Stats / News (+ Events when running); right side icon buttons; bottom-right Play unit 350x340; chat/party 340x236 bottom-left.
- Play unit: tabs Singleplayer / Multiplayer / Replays, 3 quick rows, big Play (label changes "Choose a server" / "Play"), **hero wash = blurred server favicon or world icon** cross-faded behind the card with accent tint and bell-curve scrim; status line coloured.
- Server rows get a **left-to-right wash in the favicon's dominant colour** (bucketed 3-bit colour histogram weighted by saturation, brightness lifted to >= 0.45, LRU 256).
- Multiplayer page: folders, pinning to home (star), drag reorder, sort, grid/list, search, recent filter, friends-online side panel, player-sample tooltip on the player count, Realms as a collapsible group.
- Quit: optional confirm card showing "Played today" and "Last played", or arm-and-click-again.
- First-visit tour with 4 coach marks; can be skipped.
- Customize lobby: scene mode (Automatic / Pick / Follow server), music + ambience, time of day, widgets, opening animation, switch to v1 menu or vanilla.

### 2.6 Pause screen
- 5 styles: Step back (flat or 3D camera), Compact dock, Classic grid, Vanilla. Chosen in onboarding "Screens" and in a Customize popup.
- **Step back**: camera glides (0.45 s) from first person to a framed third-person shot beside you (lens 50-80, picks a side with room, avoids walls), hand sinks first, HUD hides, then a 14 s slow drift + mouse parallax; your avatar's head/body follow the mouse with breathing. Returns smoothly on resume.
- Captures the vanilla pause buttons (including modded ones) and re-presents them, so mod buttons are never lost.
- Widget column (drag-reorderable, other mods can register): Performance gauge, media now-playing (colours from album art), recording, scene check, clock with real-time sky.

### 2.7 Settings shell
- Left list grouped "Game" (Video, Sound, Controls, Mouse, Skin, Accessibility, Language, Chat, Online, Resource packs) and "OneClient" (own config) + "More from mods" (Sodium and others rendered natively).
- Global search over every option with breadcrumb path; picking a result scrolls to and highlights the row for 2.5 s.
- Per-row Reset to default; "Changes apply as you make them" header copy; vanilla options regrouped into human sections.
- Keybinds: search mode dropdown, Clashing (n) and Not bound (n) views, sort, **visual keyboard map** with layout auto-detect; click a key to see what uses it.
- Resource packs: two columns, folders, drag and drop, multi-select, **profiles**, live folder watcher.
- Every replaced screen has a "switch to the vanilla screen" escape hatch and a 3-times hint.

### 2.8 Notable design decisions (cross-cutting)
- **Accessibility first**: every control has a content description, narrator announcements per page, keyboard Tab wrapping, controller focus, reduced motion respected everywhere (animations freeze, spinners stop), contrast checked at runtime (4.5:1) and text colour auto-corrected.
- **Honest copy**: short, plain sentences describing the effect and its cost ("Costs frame rate in busy scenes").
- **Show cost**: FPS badges and recommended mode from a real FPS sample.
- **Never strand the user**: vanilla fallback for every screen, lobby falls back to vanilla on failure, Esc can't nuke onboarding, quit cooldown.
- **Only ask what's new**: onboarding pages are computed from what's unanswered, guides only for touched settings.
- **Everything hideable** on the main menu.
- **Load first frame, then data**; cache pings and images with LRU + retry backoff.
- Fixed design canvas + uniform scale (not responsive reflow) for menus; responsive breakpoints only on pause (compact < 1300).

---

## Part 3 - Ideas for TurtMod (ranked, ideas only)

1. **"Only ask what's new" first-run setup**: a short wizard of 6-8 pages (theme, GUI scale, which screens to replace, toggle sprint, 2 PvP module cards per page) whose page list is computed from unanswered questions and a settings version, so updates show just the new cards.
2. **Module cards with a real preview + cost badge**: every module card in the TurtMod menu gets a 16:10 preview area and an "FPS cost" pill (green/amber/red) next to its toggle; reuse the same card in onboarding and in the module grid.
3. **Layered live previews for overlay modules**: for Shield/Fire/Totem/Hand-height style modules, draw a static scene screenshot plus one layer that moves/fades with the slider value (eased), instead of a static picture.
4. **Real-texture previews**: block outline / hit colour / crosshair previews drawn from the game's own textures in a small rotating isometric block, frozen when reduced-motion is on.
5. **"Where to change this later" page**: after setup, show a single screen listing the menu path for each setting the user changed (with a screenshot), only for what they touched.
6. **Server list with favicon-tinted rows**: extract each server icon's dominant colour (saturation-weighted, brightness floor) and wash the row from the left; blurred enlarged favicon as the hero background of the selected server; pinned servers as chips on the main menu.
7. **Live server preview in Add/Edit Server**: debounce-ping the address while typing and show the finished row (icon, MOTD, players, ping, status tag) before saving; add folders field.
8. **Quickplay on the main menu**: merge the last 3 servers AND singleplayer worlds by last-played into one list with favicons and "N players online" / "Singleplayer · Survival".
9. **3D skin preview that knows about hats/capes**: make the menu preview taller when a hat is worn, auto-turn to the back when the cape tab is opened (unless the user rotated), drag to rotate with pitch clamp, fade the feet into the panel.
10. **Skin presets: add from Username / URL / File** with inline validation messages, and Wear / Rename / Favourite / Delete per preset; one change at a time with "Equipping..." -> "Equipped." status under the model.
11. **Cape priority explained in one line each**: "Minecraft cape: everyone sees it" vs other cape sources; a "show over other mods" toggle.
12. **Try-it buttons in the skin/cape preview**: Jump / Sneak / Sprint / Swim to see capes and skin layers move (WaveyCapes-like physics showcase).
13. **Connecting/loading card that persists into terrain loading**: one continuous card (server icon, name, step x of 5, cancel) from "Resolving" through "Loading terrain", over the main-menu background; same card style for Disconnected with a primary "Rejoin".
14. **Screens page with per-screen OneClient/Vanilla chips** plus a "Switch to vanilla screen" button on every replaced screen and a 3-times hint where to switch back.
15. **Settings search that jumps and highlights**: search every module option with "Category › Module › Option" path; selecting scrolls there and flashes the row; per-option "Reset to default".
16. **Keybind conflicts view + visual keyboard**: filters "Clashing (n)" and "Not bound (n)", and a keyboard/mouse map (auto-detect QWERTY/AZERTY/QWERTZ) showing which TurtMod/vanilla binds sit on each key; click a key to filter.
17. **Animated but cheap main-menu backdrop**: drifting soft blobs in TurtMod's palette + slow particles + eased mouse parallax, clipped out of glass panels, frozen under reduced motion; optional downloadable panorama with hash check.
18. **Pause menu "step back" camera (optional style)**: on Esc, glide the camera to a framed third-person shot beside the player with HUD hidden; pause widgets column (FPS gauge with frame time, now playing, clock).
19. **Measured recommendation**: sample real FPS for a few seconds during setup (with "pick manually" escape) and pre-select a recommended preset for heavy visual modules, labelled "Recommended".
20. **Quality-of-life guards**: quit button ignores clicks for 0.5 s after the menu opens; Esc can't close setup; every main-menu block individually hideable; problematic-mods dialog with "Don't show again"; accessibility basics (tooltips/labels on every icon button, Tab focus order, reduced-motion switch).
