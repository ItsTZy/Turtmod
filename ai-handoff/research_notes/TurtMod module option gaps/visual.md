# TurtMod module option gaps: visual and render modules

Compared against C:\Users\hp\AppData\Local\Temp\claude\s\536860168540\scratchpad\modules.txt. Only options that TurtMod's module lacks are listed. Research used about 20 tool calls, mostly Modrinth and CurseForge listing pages. GitHub lang files were not read, so option names are the listing's wording.

## Which popular mods cover each module, and what options do they have that TurtMod lacks?

### Takeaway
The clearest gaps are these:
- **Hit Color:** chroma mode, plus tinting held items and capes.
- **Enchant Glint:** rainbow and two-colour cycle modes, and per-item colours.
- **Block Outline:** through walls, pulse animation, rainbow speed, and showing only exposed faces.
- **Fullbright:** brighter and darker keys, and an on-screen status.
- **Low Fire:** overlay width and side offset.
- **Held Item:** rotation sliders and a filter by item type.
- **TNT Timer:** colour by time left, and a HUD list mode.

I found nothing worth adding for Small Totem, Overlays, Camera Settings, XP Orbs, Hide Particles, Clear View, Fishing Line, World Colors or Color Filter.

### Cited Findings

**FULLBRIGHT** (TurtMod has: Night Vision Method, Brightness %, Smooth Fade, Fade Time, Remove Darkness)
- **Increase / Decrease Gamma keys + Gamma Percentage Step:** keys that raise or lower brightness in set steps while playing. From Gamma Utils — [Gamma Utils](https://modrinth.com/mod/gamma-utils)
- **Show Gamma Message:** shows the new brightness % on the action bar when it changes. From Gamma Utils — [Gamma Utils](https://modrinth.com/mod/gamma-utils)
- **Show Status Effect:** puts a fake "fullbright" icon in the effect list while it is on. From Gamma Utils — [Gamma Utils](https://modrinth.com/mod/gamma-utils)
- **Default vs Toggled Gamma %:** two saved levels that the toggle switches between, for example 100% and 1500%. Gamma Utils also has a **Reset on Close** option. From Gamma Utils — [Gamma Utils](https://modrinth.com/mod/gamma-utils)

**HIT_COLOR** (TurtMod has: Color, Alpha, Armor Damage Tint, Armor Trim Tint)
- **Held Items tint toggle:** the hurt flash also tints held items. From HitColor X — [HitColor X](https://modrinth.com/mod/hitcolorx)
- **Cape tint toggle:** the hurt flash also tints capes. From HitColor X — [HitColor X](https://modrinth.com/mod/hitcolorx)
- **Body toggle:** recolour only the armor and not the skin, or the other way round. From HitColor X — [HitColor X](https://modrinth.com/mod/hitcolorx)
- **Chroma mode + Chroma Speed:** the hurt flash cycles through rainbow colours. From HitColor X — [HitColor X](https://modrinth.com/mod/hitcolorx)
- **Preset colours:** 27 named presets. From HitColor X — [HitColor X](https://modrinth.com/mod/hitcolorx)
- **Colour by damage type:** a different flash for fire, fall, player hits and so on. From Mind Your Bruises (I saw it only in a search snippet) — [search listing / Damage Tint mods](https://modrinth.com/mod/damage-tint)
- **Colour per entity type:** from Visual Health (CurseForge) — [Visual Health](https://www.curseforge.com/minecraft/mc-mods/visual-health/files/8194192)

**LOW_FIRE** (TurtMod has: Offset Y, Opacity, Only With Fire Resistance, Hide, Small)
- **Width:** makes the overlay narrower. From NoFireOverlay and a similar reduced-overlay mod. The skinmc listing shows 1.21.11 builds — [NoFireOverlay](https://skinmc.net/project/nofireoverlay); [Modrinth project 5jQdfzpK](https://modrinth.com/project/5jQdfzpK)
- **Side offset:** moves the two fire sprites sideways, out of the middle of the screen. From the same mods — [NoFireOverlay](https://skinmc.net/project/nofireoverlay)
- **Burning-entity fire model scale:** shrinks the fire drawn on burning players and mobs in the world, not the screen overlay. From Low Fire Model, which supports 1.21.11 only — [Fire overlay search result](https://modrinth.com/mod/fire-overlay-controller)

**BLOCK_OUTLINE** (TurtMod has: Color, Width, Opacity, Rainbow, Fill Faces/Strength/Color)
- **Through walls / draw above terrain:** the outline shows even when blocks cover it. From Custom Block Highlight and Block Outline FX — [Custom Block Highlight](https://www.curseforge.com/minecraft/mc-mods/custom-block-highlight); [Block Outline FX](https://modrinth.com/project/ee0CFxRE)
- **Only exposed faces:** draws only the sides that face air. From Custom Block Highlight — [Custom Block Highlight](https://www.curseforge.com/minecraft/mc-mods/custom-block-highlight)
- **Corner / centre cutaways:** draws only the corners, a "bracket" look. From Custom Block Highlight — [Custom Block Highlight](https://www.curseforge.com/minecraft/mc-mods/custom-block-highlight)
- **Animations (scale / move / fade):** the outline slides or fades between blocks. From Custom Block Highlight — [Custom Block Highlight](https://www.curseforge.com/minecraft/mc-mods/custom-block-highlight)
- **Pulse effect:** the outline breathes in and out. From Block Outline FX. Only a hosting-mirror listing confirms this — [Mado mirror](https://www.mado-hosting.com/minecraft-mods/block-outline-fx)
- **Rainbow speed:** sets how fast the RGB mode cycles. From Block Outline Customizer, which supports 1.21.1 to 1.21.11 — [Block Outline Customizer](https://www.curseforge.com/minecraft/mc-mods/block-outline-customizer)
- **Outline scale:** grows or shrinks the box. Custom Block Highlight also has **connected blocks**, which outlines things like a double chest or bed as one shape — [Custom Block Highlight](https://www.curseforge.com/minecraft/mc-mods/custom-block-highlight)

**HELD_ITEM** (TurtMod has: Scale %, No Re-Equip Bob, Swing Speed %, Main/Offhand XYZ position)
- **Rotation sliders (yaw / pitch / roll) per hand:** tilts the held item. From Cactus View Model, Custom Item Model In Hands, and a minimalist viewmodel mod — [search listings](https://modrinth.com/project/Ti4g0vLT); [Custom Item Model In Hands](https://modrinth.com/mod/cimih)
- **Item filter:** applies the transform to all items, only swords, only tools, only blocks, or just the current item. From Cactus View Model — [project 79KEoMa9 listing](https://modrinth.com/project/79KEoMa9)
- **Per-item settings:** for example, swords sit differently from potions. The listing says a 1.21.11 PvP viewmodel mod covers swords, tools and consumables, but I did not confirm whether each item has its own setting — [project z45MJCFV](https://modrinth.com/project/z45MJCFV)

**ENCHANT_GLINT** (TurtMod has: Old Glint, Custom Colour, Glint Color)
- **Cycle mode Static / Rainbow / Duo-Tone + Speed:** Rainbow cycles through colours, Duo-Tone fades between two colours, and Speed goes from 1 to 100. From ZEEG — [ZEEG](https://modrinth.com/mod/zeeg)
- **Per-item glint colours:** for example, a red sword and a blue chestplate. From ZEEG, Glintsmith and Pixelated Enchants — [ZEEG](https://modrinth.com/mod/zeeg); [Glintsmith](https://www.modpackindex.com/mod/219999/glintsmith)
- **Colour by item name:** colours the glint by the item's anvil name. From ZEEG — [ZEEG](https://modrinth.com/mod/zeeg)
- **Glint scale and rotation:** changes the size and angle of the glint texture. From Glintsmith (1.21.1) and Glint Customizer — [Glintsmith](https://www.modpackindex.com/mod/219999/glintsmith); [Glint Customizer](https://www.curseforge.com/minecraft/mc-mods/glint-customizer)

**CROSSHAIR** (TurtMod has a very complete option set)
- **Import a PNG crosshair, and presets:** load a crosshair image or pick a built-in preset. From Simple Crosshair / Crosshair Customizer — [project fUJeJSEL](https://modrinth.com/project/fUJeJSEL)
- **Crosshair opacity and scale:** Fancy Crosshair has both. TurtMod has Pixel Size and Blend Like Vanilla but no clear opacity slider — [Fancy Crosshair search result](https://modrinth.com/mod/crosshairx)

**TNT_TIMER** (TurtMod has: Decimals, Max Distance, Size %, Background)
- **Colour by time left:** the text is white above 2 s, orange under 2 s and red under 1 s. TNTimer has this colour change but the colours are fixed. TNTs Timer fades from green to red — [TNTimer](https://modrinth.com/mod/tntimer)
- **HUD timer mode:** a list on the screen with 7 positions, including "under cursor", as well as or instead of the text above the TNT. From TNTimer — [TNTimer](https://modrinth.com/mod/tntimer)
- **Tracked TNT count (1-10):** caps how many timers are shown. From TNTimer — [TNTimer](https://modrinth.com/mod/tntimer)

### Inferences
- The best value for little work is Hit Color held-item and cape tint, Glint Rainbow/Duo-Tone, Block Outline through walls and rainbow speed, Fire overlay width and side offset, TNT colour by time, and Fullbright step keys with a message.
- Glint cycle modes could reuse TurtMod's existing gradient/colour picker.
- Hit Color chroma and Block Outline pulse are animations. They are probably fine because the user rejected motion blur, not colour animation.
- Low Fire's "Small" option is cut off in modules.txt. Check whether it already covers width before adding a Width option.
- The "Different Fill Color" option and the round's gradient work may already cover block outline gradients, so gradients are not proposed here.

### Gaps
- **Small Totem:** Totem Tweaks is a resource pack with fixed behaviour, and TurtMod already covers more than it does. I found no mod with extra options.
- **Overlays, Camera Settings, XP Orbs, Hide Particles, Clear View, Fishing Line, World Colors, Color Filter:** I did not research these because of the tool-call limit. TurtMod's options already look broad.
- **Lunar, Feather, Badlion and OneClient:** I did not check their settings pages.
- **Exact option names:** I read listing pages, not GitHub lang files, so names may differ slightly from each mod's in-game labels.
- **Unconfirmed claims:** Block Outline FX "pulse" is confirmed only by a hosting mirror. Mind Your Bruises and Low Fire Model come from search snippets only.
