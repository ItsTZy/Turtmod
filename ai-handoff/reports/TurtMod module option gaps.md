# Popular mods reveal TurtMod's missing options

The biggest gaps are in **Color Filter**, **Zoom**, **Elytra HUD**, **Scoreboard**, **Chat Tweaks** and **Shulker Tooltips**. In each of these, popular single-purpose mods offer 5 to 12 concrete settings that TurtMod's module does not have yet. Color Filter has a single toggle, while Color Filters and GrimColors each give 9 to 12 sliders plus presets. Elytra HUD has only Yaw and Size, while ElytraHud3 and ElytraUtils turn it into a full flight panel. Most other modules are already close to the best mods, so their gaps are small extras. About 13 modules have nothing worth adding. Option names come from each mod's lang file where the notes had it, and from its listing page otherwise. Some listings use different names in game. Options that TurtMod already has were removed: Armor HUD's Fraction durability, hotbar tray style and Split Around Hotbar; Media Player's hide-when-idle and scrolling titles; and the Old Armour Glint and Potion Glint toggles. Lines marked "check" might overlap an existing TurtMod option such as "Style" or "Display Mode", whose values are not in the option list.

## Best quick wins

These are small changes, mostly one toggle or slider each, and each fits a PvP player.

| Module | Option | Why it is a quick win | Source |
|---|---|---|---|
| CHAT_TWEAKS | Message Drafting (only when chat closed by death / server GUI) | Keeps half-typed text when you die mid-message | [Chat Patches](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json) |
| GAME_WINDOW | Ignore Initial Click | The click that refocuses the window does not attack or place | [Dynamic FPS](https://github.com/juliand665/Dynamic-FPS/blob/HEAD/platforms/common/src/main/resources/assets/dynamic_fps/lang/en_us.json) |
| SCOREBOARD | Hide Numbers Only When Sequential | Hides the 1..N red numbers but keeps real scores | [Scoreboard Tweaks](https://www.curseforge.com/minecraft/mc-mods/scoreboard-tweaks) |
| ARMOR_HUD | Free Slots + Arrow Count | Shows empty inventory slots and total arrows next to armor | [Inventory HUD+](https://modrinth.com/mod/Kp2uclYl) |
| REACH | Distance Colour Bands + Display Format | Green under 2.5, red over 3; "2.88 blocks" | [Player Reach Display](https://modrinth.com/mod/player-reach-display) |
| ZOOM | Zoom Amount + Hide Crosshair | Sets the starting zoom; hides the crosshair while zoomed | [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json), [Ok Zoomer](https://github.com/Up-Mods/OkZoomer/blob/HEAD/mod_common/src/main/resources/assets/ok_zoomer/lang/en_us.json) |
| CLEAR_VIEW | Underwater Fog % / Lava Fog % | 0 = clear, 100 = vanilla | [FogBeGone](https://modrinth.com/mod/fogbegone) |
| OVERLAYS | Opacity sliders (pumpkin, powder snow, spyglass) | Fade instead of only on/off | [Overlay Tweaks](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks) |
| TNT_TIMER | Colour By Time Left | White, then orange under 2 s, then red under 1 s | [TNTimer](https://modrinth.com/mod/tntimer) |
| HIT_COLOR | Tint Held Items + Tint Capes | The hurt flash also covers items and capes | [HitColor X](https://modrinth.com/mod/hitcolorx) |
| KEYSTROKES | Key Fade Time + Arrows Instead Of WASD | A fade-time slider instead of on/off Smooth Press | [Lunar Client](https://lunarclient.com/news/lunar-clients-keystrokes-mod-explained) |
| SHULKER_TOOLTIPS | Preview Key / Always On + Lock Tooltip key | Show the preview only on Shift, and freeze it to inspect items | [ShulkerBoxTooltip](https://raw.githubusercontent.com/MisterPeModder/ShulkerBoxTooltip/1.21/common/src/main/resources/assets/shulkerboxtooltip/lang/en_us.json) |
| SERVER_TOOLS | Per-attempt reconnect delays + command after reconnect | 3, 10, 30, 60 s; then send `/login` | [AutoReconnect Reforged](https://modrinth.com/mod/autoreconnectrf) |
| DEATH_COORDS | Post In Chat On Respawn | Writes the death position to chat | [Coordinates Display](https://modrinth.com/mod/coordinates-display) |
| COLOR_FILTER | Presets (PvP, Vibrant, Crisp...) + Toggle Key | Turns a single toggle into a useful module | [Color Filters](https://modrinth.com/project/qYwk68wo) |

## HUD modules: armor, effects, scoreboard and elytra have the most gaps

**ARMOR_HUD**

| Option | What it does | Mod |
|---|---|---|
| Free Inventory Slots | Shows the number of empty slots | [Inventory HUD+](https://modrinth.com/mod/Kp2uclYl) |
| Arrow Count | Shows total arrows | [Inventory HUD+](https://modrinth.com/mod/Kp2uclYl) |
| Per-slot visibility | Helmet / chest / legs / boots each on or off | [Inventory HUD+](https://modrinth.com/mod/Kp2uclYl) |
| Durability "All at once" | Bar, number and percent together | [Mcjunky Armor Hud](https://modrinth.com/mod/armor-hud-by-mcjunky33) |
| Box Size & Spacing | Gap between pieces, separate from scale | [Mcjunky Armor Hud](https://modrinth.com/mod/armor-hud-by-mcjunky33) |
| Per-piece free placement | Drag each piece alone; right-click snaps it back | [Customizable Armor HUD](https://modrinth.com/project/cocPdiiZ) |

**INVENTORY_HUD**

| Option | What it does | Mod |
|---|---|---|
| Mini / Normal mode | Smaller compact slots | [Inventory HUD+](https://modrinth.com/mod/Kp2uclYl) |
| Vertical layout | 3x9 instead of 9x3 | [Inventory HUD+](https://modrinth.com/mod/Kp2uclYl) |
| Background opacity | A slider instead of on/off | [Inventory HUD+](https://modrinth.com/mod/Kp2uclYl) |

**POTION_HUD**

| Option | What it does | Mod |
|---|---|---|
| Gap Between Effects | Row spacing | [Inventory HUD+](https://modrinth.com/mod/Kp2uclYl) |
| Background opacity | How see-through the list is | [Inventory HUD+](https://modrinth.com/mod/Kp2uclYl) |
| Effects in every container | Compact effect icons in chests etc., not only the inventory | [Stylish Effects](https://modrinth.com/mod/stylish-effects) |
| Hover shows effect name | Tooltip on an effect icon | [Stylish Effects](https://modrinth.com/mod/stylish-effects) |

**EFFECT_TIMERS**

| Option | What it does | Mod |
|---|---|---|
| Bar Color + Bar Position | Colour and place of the time-left bar | [Status Effect Bars](https://modrinth.com/mod/status-effect-bars) |
| Hide Beacon / Very Long Effects | POTION_HUD has this; EFFECT_TIMERS does not | [Status Effect Bars](https://modrinth.com/mod/status-effect-bars) |
| Move / scale the vanilla icons | Reposition the top-right effect icons | [VanillaHUD](https://modrinth.com/mod/vanillahud) |

**SCOREBOARD**

| Option | What it does | Mod |
|---|---|---|
| Hide Numbers Only When Sequential | Keeps real scores visible | [Scoreboard Tweaks](https://www.curseforge.com/minecraft/mc-mods/scoreboard-tweaks), [VanillaHUD](https://modrinth.com/mod/vanillahud) |
| Hide In F3 | Hides the sidebar while the debug screen is open | [Scoreboard Tweaks](https://www.curseforge.com/minecraft/mc-mods/scoreboard-tweaks) |
| Title (header) background colour | Different colour for the title row | [Scoreboard Tweaks](https://www.curseforge.com/minecraft/mc-mods/scoreboard-tweaks) |
| Separate shadows | Header / body / score shadow toggles | [Scoreboard Tweaks](https://www.curseforge.com/minecraft/mc-mods/scoreboard-tweaks) |
| Hide Title | Hides only the title line | [VanillaHUD](https://modrinth.com/mod/vanillahud) |
| Show Only When Changed | Shows the sidebar for a few seconds after a change, or while Tab is held | [Scoreboard Overhaul](https://modrinth.com/mod/scoreboard-overhaul) |
| Highlight Changed Lines | Flash / colour a line that just changed | [Scoreboard Overhaul](https://modrinth.com/mod/scoreboard-overhaul) |
| Remove number width | No empty gap where hidden numbers were (check: TurtMod may already do this) | [Badlion](https://www.badlion.net/minecraft-blog/minecraft-scoreboard-mod) |

**ELYTRA_HUD** (has only Show Yaw and Size today)

| Option | What it does | Mod |
|---|---|---|
| Per-line toggles | Speed, altitude, vertical speed, heading, durability, pitch | [ElytraHud3](https://modrinth.com/project/elytrahud3) |
| Units: Metric / Imperial | Unit switch | [ElytraHud3](https://modrinth.com/project/elytrahud3) |
| Flight status | LAUNCH / STALL / CLIMB / GLIDE / DIVE label | [ElytraUtils](https://modrinth.com/mod/elytrautils) |
| Time To Ground / Impact Line | Distance to a wall or the ground, and time left | [ElytraUtils](https://modrinth.com/mod/elytrautils) |
| Durability caution | Big warning under a threshold, with its own colour | [ElytraUtils](https://modrinth.com/mod/elytrautils) |
| Altimeter Mode | Height above ground vs Y level, or auto | [ElytraUtils](https://modrinth.com/mod/elytrautils) |

**LOCATOR_BAR** (has Show Names and Show Distance)

| Option | What it does | Mod |
|---|---|---|
| Skin faces | Player heads instead of dots | [CrowBar](https://modrinth.com/mod/CrowBar) |
| Height arrows | Up / down arrow if a player is above or below | [CrowBar](https://modrinth.com/mod/CrowBar) |
| Dot colour mode | Team / unique per player / single colour | [CrowBar](https://modrinth.com/mod/CrowBar) |
| Fade distant markers | Fade between a start and end distance | [CrowBar](https://modrinth.com/mod/CrowBar) |
| Hide overlapping labels | Less clutter when players line up | [CrowBar](https://modrinth.com/mod/CrowBar) |
| Label background | Background behind names | [CrowBar](https://modrinth.com/mod/CrowBar) |

**TOTEM_POPS**

| Option | What it does | Mod |
|---|---|---|
| Auto-reset (on death, target death, server change) | No manual reset needed (check "Reset Counts" values) | [Totem Counter++](https://modrinth.com/project/v91PmmN4) |
| Colour by pop count | Count changes colour as pops rise | [pop counter fsDp8XL8](https://modrinth.com/project/fsDp8XL8) |
| Max players shown | Caps the HUD list (default 5) | [Sabas Totem Counter](https://skinmc.net/project/sabastotemcounter) |
| Pop leaderboard | Ranked list of the most pops | [Totem Counter++](https://modrinth.com/project/v91PmmN4) |

**BOSS_BAR**: Text / bar colour, plus a show/hide key ([Configurable Boss Bars](https://modrinth.com/mod/configurable-boss-bars)).

**TITLES**: Auto-shrink titles that run off screen. Subtitle background colour and shadow. Turn off the rainbow "Now Playing" action-bar text ([VanillaHUD](https://modrinth.com/mod/vanillahud)).

## Stats HUDs: reach, keystrokes and coordinates need formatting and colour options

**REACH**

| Option | What it does | Mod |
|---|---|---|
| Display Format | `2.88` / `2.88 blocks` / `2.88 M` | [Player Reach Display](https://modrinth.com/mod/player-reach-display) |
| Distance Colour Bands | Own colour per distance range | [Player Reach Display](https://modrinth.com/mod/player-reach-display) |
| Keep Last Distance | Never clear the value | [Player Reach Display](https://modrinth.com/mod/player-reach-display) |
| Entity filter | Which entities count | [Player Reach Display](https://modrinth.com/mod/player-reach-display) |

**KEYSTROKES**

| Option | What it does | Mod |
|---|---|---|
| Arrows Instead Of Letters | Arrow glyphs for W/A/S/D | [Lunar Client](https://lunarclient.com/news/lunar-clients-keystrokes-mod-explained) |
| Key Fade Time | How long a key takes to fade back | [Lunar Client](https://lunarclient.com/news/lunar-clients-keystrokes-mod-explained) |
| Key Size / Gap / Border | Separate size, spacing and border toggle | [Lunar Client](https://lunarclient.com/news/lunar-clients-keystrokes-mod-explained) |
| Rainbow keys | Chroma colour for keys | [Modern Keystrokes](https://www.curseforge.com/minecraft/mc-mods/modern-keystrokes) |
| FPS / Ping rows | Inside the widget; the gap closes when a row is off | [Modern Keystrokes](https://www.curseforge.com/minecraft/mc-mods/modern-keystrokes) |
| Saved layouts | Several layouts to switch between (bigger job) | [YAKO](https://www.curseforge.com/minecraft/mc-mods/yako) |

**PING_DISPLAY / TAB_TWEAKS**

| Option | What it does | Mod |
|---|---|---|
| Ping Text Format | `%dms`, `[42]` and so on | [Better Ping Display](https://github.com/vladmarica/better-ping-display-fabric) |
| Show Vanilla Bars Too | Number plus bars | [Better Ping Display](https://github.com/vladmarica/better-ping-display-fabric) |
| Sort Mode | Default / name / ping / session time | [Tab+](https://modrinth.com/mod/tabplus) |
| Scroll + rows per column | For big lobbies | [Better Tab Info](https://www.curseforge.com/minecraft/mc-mods/bettertabinfo) |
| Estimated TPS in footer | Coloured TPS estimate | [Better Tab Info](https://www.curseforge.com/minecraft/mc-mods/bettertabinfo) |

**COORDINATES_HUD**

| Option | What it does | Mod |
|---|---|---|
| Hotbar layout | Coords in a strip beside the hotbar (check "Display Mode") | [Coordinates Display](https://modrinth.com/mod/coordinates-display) |
| Snap To Corner + padding | 4 corners with X/Y padding | [CoordsOnScreen](https://modrinth.com/mod/coordsonscreen) |
| Biome colouring | Biome name in its own colour | [CoordsOnScreen](https://modrinth.com/mod/coordsonscreen) |
| Coloured X/Y/Z labels | Own colour per axis | [CoordsOnScreen](https://modrinth.com/mod/coordsonscreen) |
| Share Coords key | Puts your position in chat | [Coordinates Display](https://modrinth.com/mod/coordinates-display) |

**DEATH_COORDS**: Show the position on the death screen and post it in chat on respawn ([Coordinates Display](https://modrinth.com/mod/coordinates-display)).

**COMBAT_INFO**: Best Combo for the session, a Crit Counter, and a toggle for each counter ([Combo Counter](https://www.modpackindex.com/mod/211779/combo-counter), [ComboCounter](https://www.modpackindex.com/mod/92833/combocounter)). Combo Counter also counts only hits that land. These sources are search summaries only.

**HEALTH_INDICATOR**

| Option | What it does | Mod |
|---|---|---|
| Only The Entity You Look At | One bar, not every mob | [Neat guide](https://www.holy.gg/en/post/install-configure-neat-minecraft-mod) |
| Colour per mob type | Monsters / animals / bosses | [New Health Bars](https://modrinth.com/mod/new-health-bars) |
| Toggle key | Turns all bars on or off | [New Health Bars](https://modrinth.com/mod/new-health-bars) |
| Target panel on HUD | Fixed panel with target name, health, armour, damage dealt (bigger job) | [New Health Bars](https://modrinth.com/mod/new-health-bars) |

**SPRINT_HUD**: Custom text for each state, for example "Sprint (Toggled)" ([Toggle Sprint Display](https://modrinth.com/mod/toggle-sprint-display)).

**MEDIA_PLAYER**: Compact mode and opacity. Show the source app and a list of apps to ignore. Show/hide key. Show Minecraft's own music track when nothing else plays ([Now Playing IRL](https://modrinth.com/mod/now-playing-irl), [SpotiHUD](https://modrinth.com/mod/spotihud)).

## Visual modules: Color Filter is nearly empty, the rest need sliders instead of toggles

**COLOR_FILTER** (has one toggle)

| Option | What it does | Mod |
|---|---|---|
| Sliders | Saturation, brightness, contrast, temperature, vibrance, gamma, sharpness | [Color Filters](https://modrinth.com/project/qYwk68wo) |
| Presets | Vibrant, PvP, Crisp, Warm, Cool, Vanilla | [Color Filters](https://modrinth.com/project/qYwk68wo) |
| World Only / Whole Screen | Whether the HUD gets filtered too | [Color Filters](https://modrinth.com/project/qYwk68wo) |
| Toggle Filter key | Turns it off without losing settings | [Color Filters](https://modrinth.com/project/qYwk68wo) |
| Hue / Tint / RGB balance + save own presets | Extra controls | [GrimColors](https://modrinth.com/mod/grimcolors) |

**OVERLAYS**

| Option | What it does | Mod |
|---|---|---|
| Pumpkin / Powder Snow / Spyglass opacity | Sliders instead of hide | [Overlay Tweaks](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks) |
| Spyglass background colour | Recolours the black ring | [Overlay Tweaks](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks) |
| Constant vignette darkness | Fixed strength, not light-based | [Overlay Tweaks](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks) |
| No Hand Sway | Hand does not lag behind on turn | [Overlay Tweaks](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks) |
| Container background opacity | How dark the world is behind chests | [Overlay Tweaks](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks) |
| Remove Blindness fog | Only Darkness is removed today | [FogBeGone](https://modrinth.com/mod/fogbegone) |
| Elder Guardian curse opacity / scale | Tones down the jump scare | [Overlay Tweaks](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks) |

**CLEAR_VIEW**: Water fog % and lava fog % ([FogBeGone](https://modrinth.com/mod/fogbegone)). A separate value while you have water breathing or fire resistance ([Fog Overrides](https://modrinth.com/mod/fogoverrides)). Nether / End distance fog removal ([FogBeGone](https://modrinth.com/mod/fogbegone)).

**BLOCK_OUTLINE**

| Option | What it does | Mod |
|---|---|---|
| Through walls | Outline drawn over terrain | [Custom Block Highlight](https://www.curseforge.com/minecraft/mc-mods/custom-block-highlight) |
| Rainbow speed | Speed of the RGB cycle | [Block Outline Customizer](https://www.curseforge.com/minecraft/mc-mods/block-outline-customizer) |
| Only exposed faces | Sides facing air only | [Custom Block Highlight](https://www.curseforge.com/minecraft/mc-mods/custom-block-highlight) |
| Corners only | "Bracket" look | [Custom Block Highlight](https://www.curseforge.com/minecraft/mc-mods/custom-block-highlight) |
| Connected blocks | Double chest / bed outlined as one shape | [Custom Block Highlight](https://www.curseforge.com/minecraft/mc-mods/custom-block-highlight) |
| Move animation | Outline slides or fades between blocks | [Custom Block Highlight](https://www.curseforge.com/minecraft/mc-mods/custom-block-highlight) |

**HIT_COLOR**: Tint held items, tint capes, and armor-only or skin-only tint ([HitColor X](https://modrinth.com/mod/hitcolorx)). A chroma mode with speed ([HitColor X](https://modrinth.com/mod/hitcolorx)). A colour per entity type ([Visual Health](https://www.curseforge.com/minecraft/mc-mods/visual-health/files/8194192)).

**ENCHANT_GLINT**: Mode Static / Rainbow / Duo-Tone with speed. Per-item glint colours, for example a red sword and a blue chestplate ([ZEEG](https://modrinth.com/mod/zeeg)). Glint scale and rotation ([Glint Customizer](https://www.curseforge.com/minecraft/mc-mods/glint-customizer)).

**HELD_ITEM**: Rotation sliders (yaw / pitch / roll) per hand ([Custom Item Model In Hands](https://modrinth.com/mod/cimih)). An item filter (all / swords / tools / blocks) for the transform ([Cactus View Model](https://modrinth.com/project/79KEoMa9)).

**LOW_FIRE**: Width and side offset, which push the two flames out of the middle ([NoFireOverlay](https://skinmc.net/project/nofireoverlay)). Check whether "Small" already covers width.

**FULLBRIGHT**: Brighter / darker keys with a step %, and an action-bar % message ([Gamma Utils](https://modrinth.com/mod/gamma-utils)).

**TNT_TIMER**: Colour by time left ([TNTimer](https://modrinth.com/mod/tntimer)). A HUD list mode with a choice of 7 positions, and a cap on how many TNT are tracked ([TNTimer](https://modrinth.com/mod/tntimer)).

**CAMERA_SETTINGS**: Classic (non-directional) hurt tilt and an intensity key ([BetterHurtCam](https://modrinth.com/mod/o4y0N2hu)). Strength per damage source ([BestHurtCam](https://github.com/RayDeeUx/BestHurtCam)).

**HIDE_PARTICLES**: Spawn chance % per particle type instead of only on/off, and hide everyone's potion particles ([Particle Core](https://modrinth.com/mod/particle-core)).

**FISHING_LINE**: Gradient line colour and chroma ([Better Fishing](https://modrinth.com/mod/betterfishing)). Hide all fishing lines ([Render Tweaks](https://www.curseforge.com/minecraft/mc-mods/render-tweaks)).

**WORLD_COLORS**: Underwater and under-lava fog colour, and colours per dimension ([Fog Overrides](https://modrinth.com/mod/fogoverrides)). World border colour and lightning colour ([Render Tweaks](https://www.curseforge.com/minecraft/mc-mods/render-tweaks)).

**XP_ORBS**: Hard flash (snap between colours, no fade) and every orb in sync vs colour by orb age ([AdvancedXP](https://www.curseforge.com/minecraft/mc-mods/advancedxp)). AdvancedXP is an old 2017 mod.

**CROSSHAIR**: Import a PNG crosshair and built-in presets ([Simple Crosshair](https://modrinth.com/project/fUJeJSEL)). An opacity slider ([Fancy Crosshair](https://modrinth.com/mod/crosshairx)).

## Controls, chat and menus: Zoom and Chat Tweaks have the longest lists

**ZOOM**

| Option | What it does | Mod |
|---|---|---|
| Zoom Amount | Starting zoom level | [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json) |
| Hide Crosshair | While zoomed | [Ok Zoomer](https://github.com/Up-Mods/OkZoomer/blob/HEAD/mod_common/src/main/resources/assets/ok_zoomer/lang/en_us.json) |
| In / Out easing curve | Linear / Smooth / Sine / Spring per direction | [Ok Zoomer](https://github.com/Up-Mods/OkZoomer/blob/HEAD/mod_common/src/main/resources/assets/ok_zoomer/lang/en_us.json) |
| Scroll steps + zoom per step | Tunes scroll zoom | [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json) |
| Remember Zoom Level | Opposite of reset-on-release; could be a mode | [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json) |
| Reduce View Bobbing | Less shake while zoomed | [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json) |
| Zoom Hand Too | Held item zooms with the view | [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json) |
| Increase / Decrease / Reset keys | Zoom without the scroll wheel | [Ok Zoomer](https://github.com/Up-Mods/OkZoomer/blob/HEAD/mod_common/src/main/resources/assets/ok_zoomer/lang/en_us.json) |
| Vignette overlay | Off / Vignette / Spyglass | [Ok Zoomer](https://github.com/Up-Mods/OkZoomer/blob/HEAD/mod_common/src/main/resources/assets/ok_zoomer/lang/en_us.json) |
| Presets | e.g. OptiFine-like, Competitive | [Zoomify](https://github.com/isXander/Zoomify/blob/HEAD/src/main/resources/assets/zoomify/lang/en_us.json) |

**FREELOOK**: Start perspective (first / second / third person) and a head rotation limit ([Freelook](https://github.com/Celibistrial/freelook/blob/HEAD/src/main/resources/assets/freelook/lang/en_us.json)). Its "Disabled Servers" list is close to the rejected mod-detection idea, so add it only as a plain manual list.

**SLOT_LOCK**: A key that locks the selected hotbar slot ([ItemLock](https://github.com/whoisabz/ItemLock)). Also block swaps and sorting into a locked slot ([Slot Shield](https://modrinth.com/mod/slot-shield)). Lock by item type, so the lock moves with the item ([Drop Guard](https://modrinth.com/project/drop-guard-fabric)).

**COMMAND_KEYS** (check the editor first): send modes Type (fill chat without sending) / Cycle / Repeat. Fire on press or on release. A delay between messages, and a rate limit that avoids spam kicks. Profiles per server ([CommandKeys](https://github.com/TerminalMC/CommandKeys/blob/HEAD/common/src/main/resources/assets/commandkeys/lang/en_us.json)).

**MUTE_SOUNDS**: A volume per muted sound and a "Recent sounds" list, so you can mute what you just heard. A mute list per server, and a pause key ([Extreme Sound Muffler](https://github.com/LeoBeliik/ExtremeSoundMuffler/blob/HEAD/common/src/main/resources/assets/extremesoundmuffler/lang/en_us.json)).

**GAME_WINDOW**: Ignore Initial Click. A volume multiplier while tabbed out, with a fade. An idle FPS limit after N minutes ([Dynamic FPS](https://github.com/juliand665/Dynamic-FPS/blob/HEAD/platforms/common/src/main/resources/assets/dynamic_fps/lang/en_us.json)). Choose the borderless monitor ([Borderless Mining](https://github.com/comp500/BorderlessMining/blob/HEAD/src/main/resources/assets/borderlessmining/lang/en_us.json)). Custom window title ([Custom Window Title](https://github.com/chylex/Minecraft-Window-Title)).

**BETTER_SCREENSHOT**: Delete, rename and multi-delete in the gallery. Sort by name, date or size. Ctrl+scroll zoom on an opened screenshot. Grid size. Hide the vanilla "Saved screenshot" chat line. A custom save folder ([Screenshot Viewer](https://github.com/LGatodu47/ScreenshotViewer/blob/HEAD/src/main/resources/assets/screenshot_viewer/lang/en_us.json)).

**CHAT_TWEAKS**

| Option | What it does | Mod |
|---|---|---|
| Message Drafting | Keeps unsent text when chat is closed by death or a server GUI | [Chat Patches](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json) |
| Block Server Deletion | Ignores server "delete message" packets | same |
| Session Divider | A line in chat when you rejoin, with the world name | same |
| Timestamp Format + Colour | Not just on/off | same |
| Chat Search | Search bar with case and regex options | same |
| Max Stored Messages | More than vanilla's 100 lines | same |
| Shift Chat Up | Chat does not cover the armor and health bars | same |
| Reply button | Puts `/msg <sender> ` in the chat box | same |
| Stack counter format / colour | Style of "(x3)" | same |

**SHULKER_TOOLTIPS**: Preview key or always on, a full-preview key, and a lock-tooltip key. Preview position (inside / outside / top / bottom). Max row size. Abbreviate large counts (1.2k). Vanilla bundle theme. A "Hold Shift" hint line ([ShulkerBoxTooltip](https://raw.githubusercontent.com/MisterPeModder/ShulkerBoxTooltip/1.21/common/src/main/resources/assets/shulkerboxtooltip/lang/en_us.json)).

**DISCORD_RPC**: Custom details text with placeholders (`{serverip}`, `{dimension}`...). Show elapsed time, server IP and game mode toggles. Up to 2 buttons (label + URL). Update interval ([LuminRPC](https://www.curseforge.com/minecraft/mc-mods/luminrpc)).

**NICK_HIDER**: Hide other players' names (`Player[ID]`). Use a skin or cape from another username. Hide your own cape ([Nick Hider](https://modrinth.com/mod/nick-hider)).

**SERVER_TOOLS**: Per-attempt reconnect delays with an "infinite" option, and a message or command after reconnect ([AutoReconnect Reforged](https://modrinth.com/mod/autoreconnectrf)).

**RESOURCE_PACKS**: Pack search ([Resource Pack Organizer](https://modrinth.com/mod/MFYWYS0q)). Keep "incompatible" packs on, restore packs after a failed reload, and lock a pack in place ([Resource Pack Overrides](https://modrinth.com/mod/resource-pack-overrides)).

**TURT_BUTTONS**: Separate hide toggles for title-screen buttons (Realms, Accessibility, Language), splash text and copyright. Hide the pause-menu Feedback / Report Bugs / Open to LAN buttons ([Minimal Menu](https://www.curseforge.com/minecraft/mc-mods/minimal-menu)).

**CALCULATOR**: An `ans` variable and calculation history. Click a result to copy it. Custom variables (`$buy`) ([Not Enough Calculator](https://github.com/Rijzzz/NotEnoughCalculator/blob/HEAD/src/main/resources/assets/notenoughcalculator/lang/en_us.json)).

**EMOJI_TYPE**: Packs you can turn on or off (Kaomoji, letters) and an in-game pack editor ([Emoji Type](https://github.com/Norbiros/emojitype/blob/HEAD/common/src/main/resources/assets/emojitype/lang/en_us.json)). Also a `:` autocomplete popup, and `:code:` working on signs, books and anvils (check if TurtMod already does this) ([Emoji Type](https://modrinth.com/mod/emoji-type)).

**MENU_BACKGROUND**: "Capture panorama here" to use your current view as a rotating menu background ([Panorium](https://modrinth.com/mod/panorium)).

## Conclusion

Many gaps follow one pattern: TurtMod has an on/off toggle where the best mod has a slider, a format string or a colour. Examples are overlay opacity, key fade time, reach format, timestamp format, and colour by time left on TNT. Changing toggles into sliders and colours, using the existing colour picker, would fill a large part of this list with little new code. Bigger gaps, such as a full Elytra HUD, Color Filter sliders, a health target panel or saved keystroke layouts, need real design work.

Nothing worthwhile was found for COOLDOWNS, ITEM_COUNTER, POTION_COUNTER, MOUNTS, TRUE_HEALTH, OWN_NAMETAG, MODULE_TOASTS, BOW_BOOST, FPS_PING, CPS_COUNTER, SMALL_TOTEM, KIT_LOADER, GAMEMODE_SWITCHER or THEME_SETTINGS. In these modules TurtMod already matches or beats the mods that were checked. The research could not see the settings of Lunar, Feather or Badlion (only Badlion's scoreboard was found), so client-only ideas are missing. A few entries rest on search snippets only: Combo Counter, Fancy Crosshair and Clear Water.
