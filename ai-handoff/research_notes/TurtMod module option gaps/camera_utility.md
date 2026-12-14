# TurtMod module option gaps: camera / control / utility modules

Scope: FREELOOK, ZOOM, SLOT_LOCK, COMMAND_KEYS, KIT_LOADER, GAMEMODE_SWITCHER, CALCULATOR, MUTE_SOUNDS, GAME_WINDOW, BETTER_SCREENSHOT, EMOJI_TYPE. I checked every item below against modules.txt and left out anything TurtMod already has. Option names come from each mod's en_us.json unless the line says otherwise.

## Which popular mods cover each module, and what options do they have that TurtMod lacks?

### Takeaway
ZOOM (Zoomify, Ok Zoomer), COMMAND_KEYS (CommandKeys), MUTE_SOUNDS (Extreme Sound Muffler), GAME_WINDOW (Dynamic FPS, Borderless Mining, Custom Window Title) and BETTER_SCREENSHOT (Screenshot Viewer) have the most missing options. FREELOOK, SLOT_LOCK, CALCULATOR and EMOJI_TYPE have a few. I found nothing worthwhile for KIT_LOADER or GAMEMODE_SWITCHER.

### Cited Findings

**ZOOM** (TurtMod has: Toggle Mode, Smooth Zoom, Zoom Animation, In/Out Time, Hide HUD, Spyglass Overlay, Hide Arms, Slow/Precise Aim, Smooth Camera, Reset Scroll Zoom On Release)
- "Initial Zoom": sets the zoom amount before any scrolling. TurtMod lists no zoom-amount slider. — [Zoomify en_us.json](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json)
- "Zoom In Transition" / "Zoom Out Transition": a separate easing curve for zoom in and zoom out. Ok Zoomer's curves are Instant, Linear, Smooth, Sine, Balanced and Spring, and it adds "Invert Start/End Transition". — [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json); [Ok Zoomer en_us.json](https://github.com/Up-Mods/OkZoomer/blob/HEAD/mod_common/src/main/resources/assets/ok_zoomer/lang/en_us.json)
- Scroll tuning: "Scroll Step Count", "Zoom Per Step" and "Scroll Zoom Smoothness" (Zoomify), plus "Scroll Step Limit" and "Default Scroll Step" (Ok Zoomer). These control how many scroll steps there are and how far each one zooms. — [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json); [Ok Zoomer](https://github.com/Up-Mods/OkZoomer/blob/HEAD/mod_common/src/main/resources/assets/ok_zoomer/lang/en_us.json)
- "Remember Zoom Steps": keeps the last scroll level for the next zoom. This is the opposite of TurtMod's Reset-on-release, so it could become a mode. — [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json)
- "Affect Hand FOV": the held item zooms along with the view. — [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json)
- "Relative View Bobbing" / "Reduce View Bobbing": scales view bobbing down while zoomed, so the zoomed image does not shake. — [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json); [Ok Zoomer](https://github.com/Up-Mods/OkZoomer/blob/HEAD/mod_common/src/main/resources/assets/ok_zoomer/lang/en_us.json)
- "Hide Crosshair" while zoomed, and "Zoom Overlay: Off / Vignette / Spyglass". TurtMod only has the Spyglass overlay. — [Ok Zoomer](https://github.com/Up-Mods/OkZoomer/blob/HEAD/mod_common/src/main/resources/assets/ok_zoomer/lang/en_us.json)
- Zoom Mode "Persistent": zoom is always on and the key only changes the level. TurtMod has only hold and toggle. — [Ok Zoomer](https://github.com/Up-Mods/OkZoomer/blob/HEAD/mod_common/src/main/resources/assets/ok_zoomer/lang/en_us.json)
- "Spyglass Mode" / "Zoom Behavior": Off, Require Item (zoom only with a spyglass in the inventory), Replace Zoom, or Both. Also "Spyglass Sounds" / "Scroll Sounds" (zoom in, zoom out and scroll sounds). — [Ok Zoomer](https://github.com/Up-Mods/OkZoomer/blob/HEAD/mod_common/src/main/resources/assets/ok_zoomer/lang/en_us.json); [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json)
- "See Distant Entities": keeps far entities drawn while zoomed. — [Ok Zoomer](https://github.com/Up-Mods/OkZoomer/blob/HEAD/mod_common/src/main/resources/assets/ok_zoomer/lang/en_us.json)
- "Secondary Zoom": a second toggle-only zoom key with its own "Zoom Amount", in/out time and "Hide HUD On Zoom". — [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json)
- Extra keybinds: "Increase Zoom", "Decrease Zoom" and "Reset Zoom", for zooming without the scroll wheel. — [Ok Zoomer](https://github.com/Up-Mods/OkZoomer/blob/HEAD/mod_common/src/main/resources/assets/ok_zoomer/lang/en_us.json)
- "Presets": one-click profiles. Zoomify has Default, OptiFine and OK Zoomer. Ok Zoomer has Camera, Competitive, Classic, Zoominator, Persistent and Spyglass. — [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json); [Ok Zoomer](https://github.com/Up-Mods/OkZoomer/blob/HEAD/mod_common/src/main/resources/assets/ok_zoomer/lang/en_us.json)

**FREELOOK** (TurtMod has: Sensitivity, Toggle Mode, Invert Up/Down, Scroll Distance, Look From The Front)
- "Default Perspective: First / Second / Third Person": picks the camera that freelook starts in. The same mod also has separate keybinds per perspective ("Enable First Person Freelook" and so on). — [Freelook (Celibistrial) en_us.json](https://github.com/Celibistrial/freelook/blob/HEAD/src/main/resources/assets/freelook/lang/en_us.json)
- "Head Rotation Limit: N° (360 = full)": caps how far the camera can turn away from the body. — [same](https://github.com/Celibistrial/freelook/blob/HEAD/src/main/resources/assets/freelook/lang/en_us.json)
- "Disabled Servers" (Add/Remove IP): turns freelook off on servers that ban it. — [same](https://github.com/Celibistrial/freelook/blob/HEAD/src/main/resources/assets/freelook/lang/en_us.json). The user may see this as close to the rejected "mod-detection guard", so offer it only as a plain manual list.

**SLOT_LOCK** (TurtMod has: Alt+Click lock, Lock Icon, Lock Sound, Unlock All (This Server))
- Hotbar drop protection with no setup: Drop Prevent blocks the drop key for chosen slots and protects all hotbar items by default. — [Drop Prevent (Modrinth)](https://modrinth.com/mod/drop-prevent)
- Also block swapping and sorting into a locked slot, not just dropping it. — [Slot Shield (Modrinth)](https://modrinth.com/mod/slot-shield); [HotbarLock (Modrinth)](https://modrinth.com/mod/hotbarlock)
- Escape hatch: pick the item up in the inventory and click outside the window to drop it anyway. — [Lockslot (Modrinth)](https://modrinth.com/mod/lockslot)
- "Toggle Slot Lock" keybind: lock the selected hotbar slot with a key instead of a click. — [ItemLock en_us.json](https://github.com/whoisabz/ItemLock)
- Lock by item: Drop Guard protects chosen item types rather than slot numbers, so the lock moves with the item. — [Drop Guard (Modrinth)](https://modrinth.com/project/drop-guard-fabric)

**COMMAND_KEYS** (TurtMod has: Enabled, Edit Command Keys... The per-key details of TurtMod's editor are not in modules.txt, so check them before adding anything below.)
- "Send Mode": Send, Type (fill chat without sending), Edit, Cycle (one message per press, in turn), Random, Repeat (on an interval), with "Max Repeats". — [CommandKeys en_us.json](https://github.com/TerminalMC/CommandKeys/blob/HEAD/common/src/main/resources/assets/commandkeys/lang/en_us.json)
- "Activation Type": Hold, Release or Vanilla, i.e. whether the macro fires on press or on release. — [same](https://github.com/TerminalMC/CommandKeys/blob/HEAD/common/src/main/resources/assets/commandkeys/lang/en_us.json)
- Per-message delay: several commands per key, each with an optional delay. — [CommandKeys (Modrinth)](https://modrinth.com/mod/commandkeys)
- "Conflict Strategy": Submit, Assert, Veto or Avoid. This decides what happens when the macro key is also a Minecraft key. — [CommandKeys en_us.json](https://github.com/TerminalMC/CommandKeys/blob/HEAD/common/src/main/resources/assets/commandkeys/lang/en_us.json)
- Profiles linked to servers ("Active Profile", "Link", Singleplayer/Multiplayer): a different macro set per server. — [same](https://github.com/TerminalMC/CommandKeys/blob/HEAD/common/src/main/resources/assets/commandkeys/lang/en_us.json)
- "Ratelimit" (N presses in M ticks, "Strict" mode) and "Chat Length Limit": anti-spam safety that helps avoid kicks. — [same](https://github.com/TerminalMC/CommandKeys/blob/HEAD/common/src/main/resources/assets/commandkeys/lang/en_us.json)
- Cooldown per macro. — [Chatmacros (Modrinth)](https://modrinth.com/mod/chatmacros)

**MUTE_SOUNDS** (TurtMod has: Muted Volume %, 4 quick mutes, Pick Sounds to Mute...)
- Volume per sound: each muffled sound gets its own volume slider instead of one global "Muted Volume %" ("Default Mute Volume" is only the starting value). — [Extreme Sound Muffler en_us.json](https://github.com/LeoBeliik/ExtremeSoundMuffler/blob/HEAD/common/src/main/resources/assets/extremesoundmuffler/lang/en_us.json); [ESM Modrinth, ~5.4M downloads](https://modrinth.com/mod/extreme_sound_muffler)
- "Recent" sounds list: shows the sounds that just played, so you can mute what you just heard without searching the registry. — [ESM en_us.json](https://github.com/LeoBeliik/ExtremeSoundMuffler/blob/HEAD/common/src/main/resources/assets/extremesoundmuffler/lang/en_us.json)
- "Global Muffled list" vs local: one mute list for every server, or a separate list per server or world. — [same](https://github.com/LeoBeliik/ExtremeSoundMuffler/blob/HEAD/common/src/main/resources/assets/extremesoundmuffler/lang/en_us.json)
- "Start/Stop muffling" toggle and an "Open sound muffler screen" keybind, so the module can be paused or opened without the menu. — [same](https://github.com/LeoBeliik/ExtremeSoundMuffler/blob/HEAD/common/src/main/resources/assets/extremesoundmuffler/lang/en_us.json)
- Filter by group (Blocks, Mods, All, Muffled). — [same](https://github.com/LeoBeliik/ExtremeSoundMuffler/blob/HEAD/common/src/main/resources/assets/extremesoundmuffler/lang/en_us.json)
- (Lower value) "Anchors": mute sounds only within a radius of a point ("Max range for Anchors"). — [same](https://github.com/LeoBeliik/ExtremeSoundMuffler/blob/HEAD/common/src/main/resources/assets/extremesoundmuffler/lang/en_us.json)

**GAME_WINDOW** (TurtMod has: Background FPS, Menu FPS, Borderless Fullscreen)
- Separate window states: Hovered (visible but not focused), Unfocused, Invisible/minimised, and Idle ("Idle Timeout" in minutes). Each has its own "Frame Rate Target". — [Dynamic FPS en_us.json](https://github.com/juliand665/Dynamic-FPS/blob/HEAD/platforms/common/src/main/resources/assets/dynamic_fps/lang/en_us.json)
- "Volume Multiplier" per state, i.e. lower the sound when tabbed out. It comes with "Upward/Downward Volume Transition Speed" (fade). — [same](https://github.com/juliand665/Dynamic-FPS/blob/HEAD/platforms/common/src/main/resources/assets/dynamic_fps/lang/en_us.json)
- "Show Toasts" per state (pause toasts while tabbed out) and "Invoke Garbage Collector" when tabbed out. — [same](https://github.com/juliand665/Dynamic-FPS/blob/HEAD/platforms/common/src/main/resources/assets/dynamic_fps/lang/en_us.json)
- "Ignore Initial Click" (Disabled / In World / Constant): the click that refocuses the window does not attack or place. This is useful for PvP. — [same](https://github.com/juliand665/Dynamic-FPS/blob/HEAD/platforms/common/src/main/resources/assets/dynamic_fps/lang/en_us.json)
- Borderless "Monitor" (choose which monitor) and "Use custom dimensions" (X, Y, Width, Height): a borderless window that does not fill the screen. — [Borderless Mining en_us.json](https://github.com/comp500/BorderlessMining/blob/HEAD/src/main/resources/assets/borderlessmining/lang/en_us.json)
- Custom window title with tokens `{mcversion}`, `{username}`, `{modversion:id}`, plus a custom window icon PNG. — [Custom Window Title (chylex)](https://github.com/chylex/Minecraft-Window-Title)

**BETTER_SCREENSHOT** (TurtMod has: F1 hand, Chat Actions, Corner Preview + position/time/size, Shutter Sound, Flash, Copy Automatically, Pause-Menu Gallery Button)
- Gallery features: Delete (with "Prompt When Deleting Screenshot"), "Fast Delete Mode" (pick many, delete all), "Rename screenshot", "Open file", "Copy Image". — [Screenshot Viewer en_us.json](https://github.com/LGatodu47/ScreenshotViewer/blob/HEAD/src/main/resources/assets/screenshot_viewer/lang/en_us.json)
- Sorting: "Default Screenshot List Sorting Criterion" (Name / Date / Type / Size) and ascending/descending order. — [same](https://github.com/LGatodu47/ScreenshotViewer/blob/HEAD/src/main/resources/assets/screenshot_viewer/lang/en_us.json)
- "Zoom Mode (Hold CTRL then scroll)" on the enlarged screenshot, and "Invert Zoom Direction". — [same](https://github.com/LGatodu47/ScreenshotViewer/blob/HEAD/src/main/resources/assets/screenshot_viewer/lang/en_us.json)
- "Show Button On Title Screen" (plus its position), "Open Screenshot Manager" keybind, "Initial Screenshot Amount Per Row" (grid size), "Screenshot Names Visibility". — [same](https://github.com/LGatodu47/ScreenshotViewer/blob/HEAD/src/main/resources/assets/screenshot_viewer/lang/en_us.json)
- "Saved Screenshot Message State": hide or keep the vanilla "Saved screenshot as..." chat line. — [same](https://github.com/LGatodu47/ScreenshotViewer/blob/HEAD/src/main/resources/assets/screenshot_viewer/lang/en_us.json)
- "Screenshots Folder": a custom save folder. — [same](https://github.com/LGatodu47/ScreenshotViewer/blob/HEAD/src/main/resources/assets/screenshot_viewer/lang/en_us.json)

**EMOJI_TYPE** (TurtMod has: Enabled, Open custom emoji file)
- Emoji packs that can be turned on or off: Minecraft Essentials, Text Art (Kaomoji), Letter Emojis. Users can share their own `.yaml` packs. — [Emoji Type (Modrinth, ~3.9M downloads)](https://modrinth.com/mod/emoji-type)
- An in-game visual pack editor ("Create New Pack", "Edit Pack", emoji/code fields, "Delete Pack", "Restore to Default", "Reload Packs", "Open Folder") instead of editing a raw file. — [Emoji Type en_us.json](https://github.com/Norbiros/emojitype/blob/HEAD/common/src/main/resources/assets/emojitype/lang/en_us.json)
- `:` autocomplete popup in chat, using arrow keys or the mouse, and `:code:` converts on signs, books and anvils too. Check whether TurtMod's version already does this; modules.txt does not show it. — [Emoji Type (Modrinth)](https://modrinth.com/mod/emoji-type)

**CALCULATOR** (TurtMod has: /calc with units, shortcuts, custom functions, Forget Custom Functions)
- Calculation history (`/calchist`, `/calcclear`, Ctrl+Z recall) and an `ans` variable for the last result. — [Not Enough Calculator en_us.json](https://github.com/Rijzzz/NotEnoughCalculator/blob/HEAD/src/main/resources/assets/notenoughcalculator/lang/en_us.json)
- Click a result to copy it ("Copied X to clipboard!"). — [same](https://github.com/Rijzzz/NotEnoughCalculator/blob/HEAD/src/main/resources/assets/notenoughcalculator/lang/en_us.json)
- Custom variables (`/calcset buy 50m`, then `$buy`) alongside the custom functions TurtMod already has. — [same](https://github.com/Rijzzz/NotEnoughCalculator/blob/HEAD/src/main/resources/assets/notenoughcalculator/lang/en_us.json)
- Inline calculator bar in inventory screens: type a sum in a search field and see the result live. — [Not Enough Calculator (Modrinth)](https://modrinth.com/mod/notenoughcalculator)

### Inferences
- Most useful and cheapest for a PvP user: ZOOM (zoom amount, transition curves, scroll step tuning, hide crosshair, increase/decrease keybinds), GAME_WINDOW ("Ignore Initial Click", volume while unfocused), MUTE_SOUNDS (volume per sound, Recent list), COMMAND_KEYS (send modes Type/Cycle, delay, rate limit).
- Ok Zoomer and Zoomify both ship presets, so a small preset dropdown for ZOOM (e.g. "OptiFine-like", "Competitive") fits TurtMod's simple-UI goal better than exposing every scroll setting.
- Dynamic FPS's battery features probably do not matter on the user's desktop, so I left them out.

### Gaps
- KIT_LOADER: I found no popular client-side kit loader mod to compare against. Lunar, Feather and Badlion kit features were not researched, so I have no proposals.
- GAMEMODE_SWITCHER: Persistent Gamemode Switcher (the main mod) only skips the op check, which TurtMod already does ([Modrinth](https://modrinth.com/mod/persistentgamemodeswitcher)). Nothing missing.
- I did not reach the Lunar, Feather, Badlion or OneClient settings pages for these modules. Their freelook and zoom options (e.g. Lunar "Smooth Zoom" variants) are unverified, so I did not include them.
- The Slot Lock alternatives (Drop Prevent, Slot Shield, HotbarLock, Lockslot, Drop Guard) are cited from Modrinth search summaries, not from fetched pages or config files.
- I could not find Perspective Mod Redux's lang file (1.21.11 fork repo had no en_us.json at HEAD).
