# TurtMod module option gaps: HUD / stats modules

Scope: FPS_PING, PING_DISPLAY, CPS_COUNTER, KEYSTROKES, SPRINT_HUD, REACH, COORDINATES_HUD, DEATH_COORDS, COMBAT_INFO, HEALTH_INDICATOR, TRUE_HEALTH, OWN_NAMETAG, MEDIA_PLAYER, MODULE_TOASTS, BOW_BOOST. Each finding below was checked against TurtMod's current option list (scratchpad modules.txt). Items TurtMod already has are left out.

## Which popular mods cover each module?

### Takeaway
Reference mods: Lunar Client's built-in Keystrokes/CPS; Modern Keystrokes, YAKO and Keystrokes (Fabric) for keystrokes; Better Ping Display (Fabric) and Better Ping Display+ for ping; Player Reach Display for reach; Combo Counter (Pokato) and ComboCounter for combos; Coordinates Display (Boxadactle) and CoordsOnScreen for coords and death position; Neat, ToroHealth and New Health Bars for health indicators; Toggle Sprint Sneak Keybind, Toggle Sprint Display and ToggleSP for sprint HUDs; Now Playing IRL and SpotiHUD for media.

### Cited Findings
- Lunar Client Keystrokes and CPS mods (RShift > Mods) — [Lunar: Keystrokes explained](https://lunarclient.com/news/lunar-clients-keystrokes-mod-explained); [search summary of Lunar CPS guide](https://www.lunarclient.com/news/lunar-client-mods-for-the-best-pvp-experience)
- Fabric keystrokes mods: Modern Keystrokes (1.20.1 to 26.3), YAKO (1.20.1, saved layouts), kiluho's Keystrokes (extra movement keys), Visual Keystrokes — [Modern Keystrokes](https://www.curseforge.com/minecraft/mc-mods/modern-keystrokes); [YAKO](https://www.curseforge.com/minecraft/mc-mods/yako); [kiluho's](https://modrinth.com/mod/kiluhos-keystrokes)
- Better Ping Display (Fabric). It has 4 options and got a YACL GUI in 1.2.0 for 1.21.11 — [GitHub README](https://github.com/vladmarica/better-ping-display-fabric); [Modrinth](https://modrinth.com/mod/better-ping-display-fabric)
- Player Reach Display: a Fabric HUD showing the distance of your latest hit — [Modrinth](https://modrinth.com/mod/player-reach-display)
- Coordinates Display (Boxadactle) and CoordsOnScreen — [Coordinates Display](https://modrinth.com/mod/coordinates-display); [CoordsOnScreen](https://modrinth.com/mod/coordsonscreen)
- Now Playing IRL: a desktop media widget for any app, 1.21.4 to 1.21.11 and 26.x — [Modrinth](https://modrinth.com/mod/now-playing-irl)

### Inferences
- No reference mod gave a worthwhile gap for TRUE_HEALTH, OWN_NAMETAG, MODULE_TOASTS, BOW_BOOST, FPS_PING or CPS_COUNTER. TurtMod's versions already match or beat what I found (CPS already has Show Both, Peak and Rainbow; FPS_PING already has 1% lows, signal bars and spike flash).

### Gaps
- I found no public settings lists for Feather or Badlion reach and combo modules. Feather's page shows no reach or combo HUD.

## What specific settings/layouts do they offer that TurtMod lacks?

### Takeaway
The most useful gaps:
- KEYSTROKES: arrow labels, key fade time, key size and gap, saved layouts, FPS/Ping rows.
- REACH: unit format, distance colour bands, entity filter.
- PING_DISPLAY: format string, keep the vanilla bars, a 0 ms placeholder.
- COORDINATES_HUD: compass and hotbar layouts, corner snap, biome colouring.
- HEALTH_INDICATOR: only the looked-at entity, colours per mob type, toggle key.
- MEDIA_PLAYER: hide when idle, scrolling titles, compact mode, app exclude list.

### Cited Findings

**KEYSTROKES**
- *Replace Names With Arrows*: shows arrows instead of W/A/S/D letters. Lunar Client — [Lunar](https://lunarclient.com/news/lunar-clients-keystrokes-mod-explained)
- *Key Fade Delay*: how long a pressed key takes to fade back. TurtMod's Smooth Press is on/off only. Lunar Client — [Lunar](https://lunarclient.com/news/lunar-clients-keystrokes-mod-explained)
- *Box Size*: the padding around every key box. Lunar Client — [Lunar](https://lunarclient.com/news/lunar-clients-keystrokes-mod-explained)
- *Key Size / Gap Between Keys / Border on-off*: separate key size and spacing, plus a border toggle. Search summary of a Fabric 1.20 to 26.1 keystrokes mod (exact project not pinned) — [search results incl. Modrinth keystrokes mods](https://modrinth.com/project/nZRqvUH2)
- *Chroma* (rainbow key colours): Lunar's colour pickers have chroma, Modern Keystrokes has "Animated RGB" and 8 colour presets. TurtMod's keystrokes have no rainbow (only CPS_COUNTER does) — [Lunar](https://lunarclient.com/news/lunar-clients-keystrokes-mod-explained); [Modern Keystrokes](https://www.curseforge.com/minecraft/mc-mods/modern-keystrokes)
- *FPS and Ping rows inside the keystrokes widget*: these sit inside the widget, and turning a row off closes the gap ("Dynamic Positioning"). Modern Keystrokes — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/modern-keystrokes)
- *Saved layouts*: save several keystroke layouts and switch between them. YAKO (/yako) — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/yako)

**PING_DISPLAY** (tab and nametag ping)
- *Ping Text Format* (`pingTextFormatString`, default `%dms`): a custom format such as "42 ms" or "[42]". Better Ping Display — [GitHub](https://github.com/vladmarica/better-ping-display-fabric)
- *Also Show Vanilla Ping Bars* (`renderPingBars`): draws the number and the bars together. Better Ping Display — [GitHub](https://github.com/vladmarica/better-ping-display-fabric)
- *0 ms Placeholder*: shows "N/A" (or custom text) instead of 0 ms. TAB_TWEAKS can only hide fake 0 ms. Better Ping Display+ — [search summary](https://www.modpackindex.com/mod/116572/better-ping-display)

**SPRINT_HUD**
- *Custom Status Text*: the user writes the HUD message for each state (e.g. "Sprint (Toggled)"). Toggle Sprint Sneak Keybind ("customizable messages") — [Modrinth search summary](https://modrinth.com/mod/toggle-sprint-display); ToggleSP shows an on-screen notice when the mode changes — [Modrinth](https://modrinth.com/mod/togglesp)

**REACH**
- *Display Format*: `2.88`, `2.88 blocks` or `2.88 M`. Player Reach Display — [Modrinth](https://modrinth.com/mod/player-reach-display)
- *Distance Colour Bands*: add or remove distance ranges, each with its own colour (e.g. green under 2.5, red over 3). Player Reach Display — [Modrinth](https://modrinth.com/mod/player-reach-display)
- *Entity Whitelist / Blacklist*: picks which entities count for reach. Player Reach Display — [Modrinth](https://modrinth.com/mod/player-reach-display)
- *Keep Last Distance* (never reset) as its own mode, next to the reset delay. TurtMod's "Show For (ticks)" covers the delay only. Player Reach Display — [Modrinth](https://modrinth.com/mod/player-reach-display)
- *Text Shadow, Main, Shadow and Background colours* for this HUD alone (TurtMod uses the global theme). Player Reach Display — [Modrinth](https://modrinth.com/mod/player-reach-display)

**COORDINATES_HUD**
- *Compass mode* and *Hotbar mode* layouts (coords in a strip beside the hotbar), plus *Min mode*. Coordinates Display (Boxadactle). Check these against TurtMod's existing "Display Mode" values — [Modrinth](https://modrinth.com/mod/coordinates-display)
- *Snap To Corner* (4 corners) with *X/Y padding*. CoordsOnScreen — [Modrinth](https://modrinth.com/mod/coordsonscreen)
- *Biome Colouring*: the biome name is drawn in that biome's colour. CoordsOnScreen — [Modrinth](https://modrinth.com/mod/coordsonscreen)
- *Colour-coded labels* (X/Y/Z labels in their own colours). CoordsOnScreen; Coordinates Display has "configurable color" — [CoordsOnScreen](https://modrinth.com/mod/coordsonscreen); [Coordinates Display](https://modrinth.com/mod/coordinates-display)
- *Share coords in chat* keybind (Coordinates Display "share marked positions with other players"). Only the share-current-position part is suggested; marking or saving positions would be a waypoint (rejected) — [Modrinth](https://modrinth.com/mod/coordinates-display)

**DEATH_COORDS**
- *Show On Death Screen* + *Post In Chat On Respawn*: shows the death position on the death screen and writes it to chat after respawn. Coordinates Display — [Modrinth](https://modrinth.com/mod/coordinates-display)

**COMBAT_INFO**
- *Best Combo* (session best) and *Crit Counter*: Combo Counter (Pokato) counts only hits that land and shows reach, crits and best combo. *Toggle each counter separately* + *full colour customisation*: ComboCounter. Source is a search-result summary; the page fetch was blocked (403) — [Combo Counter](https://www.modpackindex.com/mod/211779/combo-counter); [ComboCounter](https://www.modpackindex.com/mod/92833/combocounter)

**HEALTH_INDICATOR**
- *Only The Entity You're Looking At* and *Hide At Full Health*. Neat (guide describes them; the exact key names were not confirmed) — [holy.gg Neat guide](https://www.holy.gg/en/post/install-configure-neat-minecraft-mod)
- *Colours Per Mob Type* (monsters, animals, bosses, water mobs). New Health Bars — [Modrinth](https://modrinth.com/mod/new-health-bars)
- *Distance Scaling*: bar size changes with distance. New Health Bars — [Modrinth](https://modrinth.com/mod/new-health-bars)
- *Quick Toggle Keybind*: turns all bars on or off. New Health Bars — [Modrinth](https://modrinth.com/mod/new-health-bars)
- *HUD target panel*: a fixed on-screen panel with the target's name, health, armour and the damage you dealt (as well as in-world bars). New Health Bars; ToroHealth has the same idea — [New Health Bars](https://modrinth.com/mod/new-health-bars); [ToroHealth](https://www.curseforge.com/minecraft/mc-mods/torohealth-damage-indicators)
- *Bar style: smooth / segmented / hearts*. Health Bar (Original). Check against TurtMod's existing "Style" values — [search summary](https://www.curseforge.com/minecraft/mc-mods/health-bar-original)

**MEDIA_PLAYER** (no visualiser items)
- *Hide When Nothing Is Playing*. Now Playing IRL — [Modrinth](https://modrinth.com/mod/now-playing-irl)
- *Scrolling (marquee) titles* for long song names. Now Playing IRL — [Modrinth](https://modrinth.com/mod/now-playing-irl)
- *Compact Mode* and *Opacity*. Now Playing IRL — [Modrinth](https://modrinth.com/mod/now-playing-irl)
- *Show Source App* (Spotify, browser...) and *Ignored Apps list* (`disabledApps`). Now Playing IRL — [Modrinth](https://modrinth.com/mod/now-playing-irl)
- *Show/Hide Widget keybind* (N) and *Cycle Theme keybind*. Now Playing IRL — [Modrinth](https://modrinth.com/mod/now-playing-irl)
- *Show Minecraft's own music track* when no desktop media is playing. SpotiHUD — [search summary](https://modrinth.com/mod/spotihud)
- (Vinyl-spin cover art is also in Now Playing IRL. It is listed for completeness only: it is a gimmick the user would likely reject.)

### Inferences
- Best value for little work: Reach Display Format plus Colour Bands; Keystrokes Arrows, Fade Time and Key Gap; Ping Format String; Media "Hide When Idle" and marquee titles; Sprint custom text; Death coords in chat on respawn.
- "Saved keystroke layouts" and an "HUD target panel" are bigger jobs.

### Gaps
- I could not get exact config key or lang names for Neat, ToroHealth or Coordinates Display (GitHub raw fetches returned 404). The option names above for those are descriptive, not verbatim.
- TurtMod's "Display Mode" (coords) and "Style" (health indicator, sprint) values are not in modules.txt. Check the compass, hotbar and segmented items against the code before adding them.
- I found nothing worthwhile for TRUE_HEALTH, OWN_NAMETAG, MODULE_TOASTS, BOW_BOOST, FPS_PING or CPS_COUNTER.
