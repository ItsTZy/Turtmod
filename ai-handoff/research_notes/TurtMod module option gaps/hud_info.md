# TurtMod HUD/info module option gaps (ARMOR_HUD, POTION_HUD, EFFECT_TIMERS, INVENTORY_HUD, COOLDOWNS, ITEM_COUNTER, POTION_COUNTER, TOTEM_POPS, ELYTRA_HUD, MOUNTS, BOSS_BAR, SCOREBOARD, TITLES, LOCATOR_BAR)

These notes compare each module with TurtMod's current options in modules.txt. Items TurtMod already has are left out. The Armor HUD split layout is also left out: TurtMod now has "Split Around Hotbar", which matches Mcjunky's "Split Mode".

## Which popular mods cover each module?

### Takeaway
The useful reference mods are:
- **Armor:** Mcjunky33 Armor Hud, Customizable Armor HUD, and the ArmorHUD part of Inventory HUD+.
- **Inventory and potions:** Inventory HUD+ by DmitryLovin.
- **Effects:** Status Effect Bars, Stylish Effects, and VanillaHUD (Polyfrost).
- **Scoreboard:** Scoreboard Tweaks, Scoreboard Overhaul, VanillaHUD, and Badlion's Scoreboard Mod.
- **Elytra:** ElytraUtils and ElytraHud3.
- **Locator bar:** CrowBar.
- **Boss bar:** the boss-bar scale/position mods and Configurable Boss Bars.
- **Totems:** TotemCounter (uku), TotemCounterV2, Totem Counter++, and Sabas Totem Counter.

### Cited Findings
- Inventory HUD+ (DmitryLovin) has three HUDs: Inventory HUD, PotionHUD and ArmorHUD. Its config opens with O, and each HUD is dragged into place. — [Modrinth](https://modrinth.com/mod/Kp2uclYl)
- Armor Hud by Mcjunky33 (Fabric, 1.21.9 to 1.21.11): its options are Split Mode, Durability Display, Dark Mode, Vertical/Horizontal, and Box Size & Spacing. Version 0.8.0 added a texture mode and a "use the hotbar texture" option. — [Modrinth](https://modrinth.com/mod/armor-hud-by-mcjunky33), [CurseForge file 7553136](https://www.curseforge.com/minecraft/mc-mods/armor-hud-by-mcjunky33/files/7553136)
- Customizable Armor HUD has two layouts. "Vanilla" uses hotbar-texture slots and is inspired by uku's armor hud. "Normal" is a column pinned to one of 8 anchors. — [Modrinth](https://modrinth.com/project/cocPdiiZ)
- Status Effect Bars (A5b84) adds duration bars to effects in the HUD and the inventory. You can change bar colors and positions, and it auto-hides beacon effects and very long effects. — [Modrinth](https://modrinth.com/mod/status-effect-bars)
- Stylish Effects offers a choice of HUD widget mode, a compact inventory display that shows in every container, a screen side, rows and columns, alpha, text colors, and custom positions. — [Modrinth](https://modrinth.com/mod/stylish-effects)
- Scoreboard Tweaks (MicrocontrollersTV, about 530k downloads) has 13 listed features. — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/scoreboard-tweaks)
- Scoreboard Overhaul has an auto-hide sidebar, update highlighting, and a team-colored border. — [Modrinth](https://modrinth.com/mod/scoreboard-overhaul)
- VanillaHUD (Polyfrost) covers vanilla HUD tweaks for the scoreboard, boss bar, titles, effects and the locator bar. — [Modrinth](https://modrinth.com/mod/vanillahud)
- ElytraUtils (Fabric 1.21.11) is a full flight-instrument HUD. ElytraHud3 has 6 gauges that you can toggle one by one. — [ElytraUtils](https://modrinth.com/mod/elytrautils), [ElytraHud3](https://modrinth.com/project/elytrahud3)
- CrowBar (Fabric 1.21.6 to 26.2) extends the locator bar with names, skin faces and distance. — [Modrinth](https://modrinth.com/mod/CrowBar)
- Totem counters: uku's TotemCounter (about 2.1M downloads) shows pops over nametags and your inventory totem count. TotemCounterV2 has a resizable nametag and icon. Totem Counter++ adds a leaderboard and auto-resets. Sabas Totem Counter has a "max players displayed" limit. — [Minecraft Bible: TotemCounter](https://minecraftbible.com/mods/project/totemcounter), [TotemCounterV2](https://modrinth.com/project/iceQMr8c), [Totem Counter++](https://modrinth.com/project/v91PmmN4), [Sabas Totem Counter](https://skinmc.net/project/sabastotemcounter)

### Inferences
- I found no well-known standalone mod with extra options for COOLDOWNS, ITEM_COUNTER, POTION_COUNTER or MOUNTS beyond what TurtMod already has. TurtMod's MOUNTS module already includes the Better Mount HUD behaviours.

### Gaps
- I could not reach the Modrinth pages for Better Mount HUD, Effect Timer Plus or Chronos Timer, so I did not compare them.
- Lunar and Feather do not publish their module setting names in any source I found. Only Badlion's scoreboard settings were findable.

## What specific settings/layouts do they offer that TurtMod lacks?

### Takeaway
The best-sourced gaps are listed below by module. Each line gives the option, what it does, and which mod has it. The strongest picks:
- **Armor HUD:** a free-slot counter, an arrow count, per-slot visibility, a hotbar-texture slot style, and a fraction durability format.
- **Inventory HUD:** a mini/normal mode, a vertical layout, and a slide animation.
- **Scoreboard:** auto-hide until a score changes, highlighting changed lines, and hiding numbers only when they are sequential.
- **Elytra HUD:** per-line toggles for altitude, vertical speed and pitch, a time-to-impact readout, a durability caution, and a metric/imperial switch.
- **Locator bar:** player skin faces, dot color modes, fading distant markers, and hiding overlapping labels.
- **Boss bar:** an X/Y offset and a custom text or bar color.

### Cited Findings

**ARMOR_HUD**
- **Free Inventory Slots:** shows how many empty slots you have next to the armor HUD. Has it: Inventory HUD+ ArmorHUD. — [Modrinth](https://modrinth.com/mod/Kp2uclYl)
- **Arrow Count:** shows the total number of arrows next to the armor and hands. Has it: Inventory HUD+. — [Modrinth](https://modrinth.com/mod/Kp2uclYl)
- **Per-slot visibility** (helmet, chest, legs, boots each on/off): turn each piece on or off. Has it: Inventory HUD+ ("turn each equipment slot on or off"). — [Modrinth](https://modrinth.com/mod/Kp2uclYl)
- **Durability format "Fraction"** (current/max, e.g. 312/407): Has it: Customizable Armor HUD. Mcjunky also has an "All at once" mode that shows bar, number and percent together. — [Customizable Armor HUD](https://modrinth.com/project/cocPdiiZ), [Mcjunky](https://modrinth.com/mod/armor-hud-by-mcjunky33)
- **Hotbar-texture slot style** ("Vanilla" mode, also called "use hotbar texture"): draws each piece in a real vanilla hotbar slot frame. Has it: Customizable Armor HUD and Mcjunky 0.8.0. It may overlap TurtMod's "Style" option, so check what Style already offers. — [Customizable Armor HUD](https://modrinth.com/project/cocPdiiZ), [Mcjunky changelog](https://www.curseforge.com/minecraft/mc-mods/armor-hud-by-mcjunky33/files/7553136)
- **Box Size & Spacing:** sets the gap between pieces separately from the overall scale. Has it: Mcjunky. — [Modrinth](https://modrinth.com/mod/armor-hud-by-mcjunky33)
- **Dark / Light background:** a background theme toggle. Has it: Mcjunky. — [Modrinth](https://modrinth.com/mod/armor-hud-by-mcjunky33)
- **Per-piece free placement:** drag individual armor pieces, nudge them with the arrow keys, type exact X/Y, and right-click to snap a piece back to the auto layout. Has it: Customizable Armor HUD. — [Modrinth](https://modrinth.com/project/cocPdiiZ)

**INVENTORY_HUD**
- **Mini / Normal mode:** a compact layout with smaller slots. Has it: Inventory HUD+. — [Modrinth](https://modrinth.com/mod/Kp2uclYl)
- **Horizontal / Vertical layout:** shows the 27 slots as 9x3 or 3x9. Has it: Inventory HUD+. — [Modrinth](https://modrinth.com/mod/Kp2uclYl)
- **Background transparency:** a separate opacity setting, where TurtMod only has an on/off background. Has it: Inventory HUD+. — [Modrinth](https://modrinth.com/mod/Kp2uclYl)
- **Animation:** an on/off toggle for the HUD animation. Has it: Inventory HUD+. — [Modrinth](https://modrinth.com/mod/Kp2uclYl)

**POTION_HUD**
- **Gap Between Effects:** adjustable spacing between rows. Has it: Inventory HUD+ PotionHUD. — [Modrinth](https://modrinth.com/mod/Kp2uclYl)
- **Background transparency:** sets how see-through the effect list background is. Has it: Inventory HUD+. — [Modrinth](https://modrinth.com/mod/Kp2uclYl)
- **Inventory-screen effects:** a compact icon display that replaces the vanilla effect list in the inventory and shows in every container, not just the player inventory. Has it: Stylish Effects. Status Effect Bars also draws its bars in the inventory. — [Stylish Effects](https://modrinth.com/mod/stylish-effects), [Status Effect Bars](https://modrinth.com/mod/status-effect-bars)
- **Screen side:** anchors the effect list to the left or right edge. Has it: Stylish Effects. — [Modrinth](https://modrinth.com/mod/stylish-effects)
- **Hover tooltip with effect name:** hovering an effect shows its name. Has it: Stylish Effects. — [Modrinth](https://modrinth.com/mod/stylish-effects)

**EFFECT_TIMERS** (vanilla top-right icons)
- **Move / scale / hide effect icons:** lets the vanilla effect icons be moved or resized. Has it: VanillaHUD (Fabric). — [Modrinth](https://modrinth.com/mod/vanillahud)
- **Duration bar color and position:** a configurable color and position (for example under or beside the icon) for the time-left bar. TurtMod has "Time Left Bar" but no color option for it in EFFECT_TIMERS. Has it: Status Effect Bars. — [Modrinth](https://modrinth.com/mod/status-effect-bars)
- **Hide long effects:** auto-hides beacon effects and effects with very long durations from the timers. TurtMod's POTION_HUD has this but EFFECT_TIMERS does not. Has it: Status Effect Bars. — [Modrinth](https://modrinth.com/mod/status-effect-bars)

**SCOREBOARD**
- **Hide Numbers Only When Sequential:** hides the red numbers only when they are just a 1..N line counter, so real scores stay visible. Has it: Scoreboard Tweaks ("Remove Only Sequential Score") and VanillaHUD (hide when consecutive, or when every line has the same score). — [Scoreboard Tweaks](https://www.curseforge.com/minecraft/mc-mods/scoreboard-tweaks), [VanillaHUD](https://modrinth.com/mod/vanillahud)
- **Separate title/header background color:** gives the title row a different background from the body. Has it: Scoreboard Tweaks ("Header Color" / "Body Color") and VanillaHUD. — [Scoreboard Tweaks](https://www.curseforge.com/minecraft/mc-mods/scoreboard-tweaks), [VanillaHUD](https://modrinth.com/mod/vanillahud)
- **Separate shadow toggles:** Header Shadow, Body Shadow and Score Shadow. TurtMod only has one "No Text Shadow". Has it: Scoreboard Tweaks. — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/scoreboard-tweaks)
- **Hide In Debug HUD:** hides the scoreboard while F3 is open. Has it: Scoreboard Tweaks ("Remove Scoreboard in Debug HUD"). — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/scoreboard-tweaks)
- **Hide Title** (or keep the title visible when there are no lines). Has it: VanillaHUD. — [Modrinth](https://modrinth.com/mod/vanillahud)
- **Auto-hide until changed:** shows the sidebar only for a few seconds after a score changes or while Tab is held. Options: "Always show scoreboard", "Show scoreboard when changed", "Delay until the scoreboard hides". Has it: Scoreboard Overhaul. — [Modrinth](https://modrinth.com/mod/scoreboard-overhaul)
- **Highlight / flash changed lines:** "Highlight scores when changed", "Flash scores when changed", "Highlight color". Has it: Scoreboard Overhaul. — [Modrinth](https://modrinth.com/mod/scoreboard-overhaul)
- **Team-color border:** the scoreboard border takes your team color. Has it: Scoreboard Overhaul. — [Modrinth](https://modrinth.com/mod/scoreboard-overhaul)
- **Remove Numbers Width:** drops the empty space where the numbers used to be. This only matters if TurtMod's "Hide Numbers" leaves that gap. Has it: Badlion Scoreboard Mod. — [Badlion blog](https://www.badlion.net/minecraft-blog/minecraft-scoreboard-mod)

**BOSS_BAR**
- **Offset X / Y:** moves the boss bars by X/Y offsets. This mod scales from 0.1x to 3.0x. TurtMod already has "Move / Resize In HUD Editor", so only add this if the editor doesn't cover position. Has it: Boss bar scale/position mod. — [Modrinth WaXAHIO9](https://modrinth.com/project/WaXAHIO9)
- **Custom text color / health-bar color:** recolors the boss name text and the bar. Has it: Configurable Boss Bars. — [Modrinth](https://modrinth.com/mod/configurable-boss-bars)
- **Toggle hotkey:** a keybind to show or hide boss bars (default F7). Has it: Configurable Boss Bars. — [Modrinth](https://modrinth.com/mod/configurable-boss-bars)

**TITLES**
- **Auto-scale oversized titles:** shrinks titles that would run past the window edge. Has it: VanillaHUD. — [Modrinth](https://modrinth.com/mod/vanillahud)
- **Subtitle (closed caption) background color and text shadow:** TurtMod has caption size, move and color, but no background color or shadow for captions. Has it: VanillaHUD. — [Modrinth](https://modrinth.com/mod/vanillahud)
- **No rainbow "Now Playing" text:** turns off the rainbow jukebox text in the action bar. Has it: VanillaHUD. — [Modrinth](https://modrinth.com/mod/vanillahud)

**ELYTRA_HUD** (TurtMod has only Show Yaw and Size)
- **Per-line toggles:** separate on/off for each readout: airspeed, altitude, vertical speed, compass/heading, durability, and artificial horizon (pitch). The title and the value box can also be toggled for each gauge. Has it: ElytraHud3. — [Modrinth](https://modrinth.com/project/elytrahud3)
- **Units: Metric / Imperial.** Has it: ElytraHud3. — [Modrinth](https://modrinth.com/project/elytrahud3)
- **Flight status label:** shows LAUNCH / STALL / CLIMB / GLIDE / DIVE. Has it: ElytraUtils. — [Modrinth](https://modrinth.com/mod/elytrautils)
- **Impact Line:** distance to a wall horizontally and to the ground vertically. **Time To Ground** and **Range Line** show how far you can still glide. Has it: ElytraUtils ("Show Impact Line", "Show Range Line", "Show Flight Time Line"). — [Modrinth](https://modrinth.com/mod/elytrautils)
- **Durability caution:** a big warning when the elytra is about to break. Options: "Caution Threshold" (0 = off) and "Master Caution Color". Has it: ElytraUtils. — [Modrinth](https://modrinth.com/mod/elytrautils)
- **Altimeter Mode:** Radar (height above ground), Barometric (Y or sea level), or Auto with a "Switchover Height". Has it: ElytraUtils. — [Modrinth](https://modrinth.com/mod/elytrautils)
- **Firework / rocket count:** shows how many rockets you have left. Has it: ElytraHUD+ (the listing mentions durability, rockets and flight speed). Only add this if ITEM_COUNTER doesn't already cover rockets. — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/elytrahud-plus)

**LOCATOR_BAR** (TurtMod has Show Names and Show Distance)
- **Skin markers:** replaces locator dots with player skin faces. "Skin frame" is optional. Has it: CrowBar. — [Modrinth](https://modrinth.com/mod/CrowBar)
- **Dot colors mode:** Team, Unique per player, Per player ignoring teams, or Single color. Options: "Single color" and "Your dot color". Has it: CrowBar. — [Modrinth](https://modrinth.com/mod/CrowBar)
- **Label background:** a background behind the name labels. Has it: CrowBar. — [Modrinth](https://modrinth.com/mod/CrowBar)
- **Dim other labels / Hide overlapping labels:** reduces clutter when several players line up. Has it: CrowBar. — [Modrinth](https://modrinth.com/mod/CrowBar)
- **Fade distant markers:** fades markers between a start distance and an end distance. Has it: CrowBar. — [Modrinth](https://modrinth.com/mod/CrowBar)
- **Height arrows:** up and down arrows show whether a player is above or below you. Has it: CrowBar. — [Modrinth](https://modrinth.com/mod/CrowBar)
- **Raise HUD:** moves the bar up. Has it: CrowBar. — [Modrinth](https://modrinth.com/mod/CrowBar)
- **Toggle or Hold keys:** each feature (names, skins, distance) can be held to show it or toggled. Has it: CrowBar. — [Modrinth](https://modrinth.com/mod/CrowBar)

**TOTEM_POPS**
- **Pop count color by amount:** the count color changes as pops rise. Has it: the pop-counter mod at fsDp8XL8. — [Modrinth](https://modrinth.com/project/fsDp8XL8)
- **Auto-reset on death, opponent death, or server change:** TurtMod only has manual resets. Has it: Totem Counter++. Prism Totem Counter also resets on disconnect. — [Modrinth](https://modrinth.com/project/v91PmmN4), [Prism Totem Counter](https://www.modpackindex.com/mod/140791/prism-totem-counter)
- **Pop leaderboard:** a ranked list of the players with the most pops. Has it: Totem Counter++. — [Modrinth](https://modrinth.com/project/v91PmmN4)
- **Max players shown in the HUD:** caps how many players the HUD lists (default 5). Has it: Sabas Totem Counter. — [SkinMC](https://skinmc.net/project/sabastotemcounter)
- **Nametag counter size / icon size:** a separate scale for the nametag pop count and its icon. Has it: TotemCounterV2. — [Modrinth](https://modrinth.com/project/iceQMr8c)

### Inferences
- Most valuable for a PvP client, ranked by me rather than by any source:
  1. Armor: free-slot count and arrow count.
  2. Scoreboard: hide numbers only when sequential, and hide in F3.
  3. Totem pops: auto-reset on death or server change, and color by count.
  4. Locator bar: skin faces and height arrows.
  5. Elytra: per-line toggles, impact/time-to-ground, and durability caution.
  6. Inventory HUD: vertical and mini layouts.
- Several items may already be partly covered by TurtMod's generic Style, Theme or HUD-editor settings. These are boss bar X/Y, armor dark/light background, and the hotbar-texture slot style. Check the code before implementing them.

### Gaps
- I could not confirm exact config labels for Inventory HUD+, Status Effect Bars, Stylish Effects or Configurable Boss Bars. Their pages describe features in prose only, so the names above are paraphrased; the source would be their GitHub lang files.
- **COOLDOWNS, ITEM_COUNTER, POTION_COUNTER, MOUNTS:** I found no well-sourced missing options worth adding.
- I don't know what TurtMod's ELYTRA_HUD shows today besides Yaw. Some of the elytra items, such as speed or pitch, may already be on screen without a toggle.
