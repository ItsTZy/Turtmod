# 🐢 TurtMod

**TurtMod** is a client-side Fabric mod for Minecraft **1.21.11** that bundles dozens of visual, PvP and HUD quality-of-life features into one mod. Every feature is its own module you switch on, and new modules start **off**.

> Client-side only. Works on any server, doesn't change game mechanics.

## ✨ Features

**⚔️ PvP**
- **Crosshair**: draw your own pixel crosshair (presets, share codes, Lunar codes work), plus target, arrow-hit, shield, shield-break, elytra and rocket-boost icons stacked under it, all redrawable
- **Hitboxes**: colors, width, per-entity colors, target / hurt / in-reach colors
- **Totem Pop Counter**: pops on nametags, the tab list and a movable Target Pops HUD (`/turtmod pops debug|list|reset`)
- **Totems Left** HUD with a last-totem warning, **Totem Tweaks** (fewer, smaller, recolored pop particles)
- **Bow Boost Trainer**: helps you learn bow boosting without reading anything. Corners around your crosshair turn green when letting go would boost you, a small arrow shows if you should aim higher or lower, a tick sound plays when it's time, and a short result shows after each try (like "✓ 7 blocks" or "✗ aim lower"). Needs a Punch bow. It never shoots or aims for you
- **Combat Info**: mace fall meter (fall distance + smash bonus), distance to the visible player you look at (red in reach), spear charge window. Only shows when it matters
- **Cooldowns**: pearl, wind charge, chorus, shield, mace, totem and golden apple cooldowns as small icons with seconds left, only while cooling
- **Hit Color**, **Shield Tweaks**, **Low Fire**, **Item Scale**, **TNT Timer**, **Health Indicator**

**🧩 HUD**
- **HUD Editor**: drag, resize (corner handle or scroll) and snap every HUD, Ctrl+Z / Ctrl+Y undo and redo, right-click to reset one
- **HUD & Screen Tweaks**: move and resize the whole hotbar in the HUD editor, Inventory Size (own GUI size for inventories and chests), smooth slot selection, confirm disconnect, click outside to close, keep cursor position, keep chat open, background dim, hide recipe book, enchant levels as numbers
- **Saturation**: hidden saturation and exhaustion on the food bar, in your own color (pauses when AppleSkin is installed)
- **Titles**: move, resize or hide titles, subtitles and the action bar
- **Armor**, **Potions**, **Keystrokes & CPS**, **FPS / Ping**, **Reach**, **Coordinates**, **Inventory HUD**, **Item Counter**, **Clean F3**

**🎨 Visual**
- **World Colors**: sky, fog, clouds, water, grass blocks, grass plants, other plants, leaves, fire and lava colors, plus your own time and weather (only on your screen)
- **XP Orbs**: recolor, resize or hide
- **Particle Tweaks**: hide particles, or recolor the types you pick (one color, two colors or rainbow)
- **Fog Tweaks**: fog distance + start per dimension (overworld / nether / end / other), cloud fog, water / lava / powder snow / blindness / darkness fog
- **Overlays**: hide pumpkin / snow / portal / water overlays, low health warning, no underwater zoom
- **Fullbright** (gamma or night-vision method), **Zoom**, **Freelook**, **Block Outline**, **Hurt Cam** (no hand bob / damage tilt), **Menu Background**

**💬 Chat & Utility**
- **Shulker Tooltips** (and your ender chest), **Sprint Display** (keeps toggle sprint after respawn, no double-tap W, creative fly boost)
- **Kits**: save / load, share codes (`/turtmod kit share|import`), a key per kit (`/turtmod kit bind <kit> ctrl+k`)
- **Media Player**: what's playing on your PC in any app (Spotify, YouTube, Apple Music...) with cover, title, artist and progress. Play / pause / next / previous with keys or buttons while chat is open. Synced lyrics (from lrclib.net) where each word fills in the album's colour as it's sung, with Stage, Compact and Line styles; dims while you fight, hides in menus. Windows only (uses a tiny helper that reads Windows media info; no account)
- **Slot Lock**: lock slots with Alt + click or a key; locked items can't be dropped, picked up, shift-clicked, swapped or dragged, with a padlock on the hotbar. Saved per server
- **Chat Tweaks**, **Screenshot Gallery & Editor**, **Command Keys**, **Skin & Cape Changer**, **Profiles**, **Discord RPC**
- **Keybinds**: Ctrl / Alt / Shift combos for every module, a TurtMod keys page and search in vanilla Controls

## 📦 Installation

1. Install **Fabric Loader** for Minecraft 1.21.11.
2. Add **[Fabric API](https://modrinth.com/mod/fabric-api)** to your `mods/` folder ([Mod Menu](https://modrinth.com/mod/modmenu) is optional).
3. Drop the TurtMod `.jar` into `mods/` and launch.

Open the menu with **Right Shift** (rebindable) or the TurtMod button on the title / pause screen. Press **\\** for quick search.

TurtMod is one jar with no extra libraries to install.

## 🌐 Network use

Nothing is sent anywhere except by features you turn on:

- the Skin & Cape Changer talks to Mojang's official API (only when you use it);
- Media Player lyrics send the song's title, artist, album and length to lrclib.net to find its lyrics (only when Lyrics are on);
- an update check on Modrinth;
- Discord RPC only talks to your local Discord app.

## ❓ FAQ

**My game crashes with VulkanMod.** That crash comes from VulkanMod, not TurtMod. Use Sodium instead; TurtMod is made and tested with it.

## 🔧 Building from source

```bash
./gradlew :1.21.11:build
```

The built jar is written to `versions/1.21.11/build/libs/`.

## 💚 Credits & Thanks

TurtMod was inspired and helped by several amazing mods and their creators. Huge thanks to every project whose ideas and hard work shaped this one, and to the wider Fabric modding community. 🙏

Thank you to everyone who tested TurtMod and sent feedback, and a **big thank you to Veqtora** for all the help along the way. 💛

## 📜 License

Licensed under the **GNU General Public License v3.0**, see [`LICENSE`](LICENSE). This mod reuses ideas and, where applicable, code from other open-source Fabric mods; GPL-3.0 keeps the project open and ensures those contributions are credited and shared alike.
