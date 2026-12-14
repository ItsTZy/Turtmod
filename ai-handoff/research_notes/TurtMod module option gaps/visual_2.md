# TurtMod module option gaps: visual modules, part 2 (OVERLAYS, CAMERA_SETTINGS, XP_ORBS, HIDE_PARTICLES, CLEAR_VIEW, FISHING_LINE, WORLD_COLORS, COLOR_FILTER)

Checked against TurtMod's current option list in modules.txt. Everything below is missing from the TurtMod module named. Nothing on the user's rejected list is included (FOV changer, time/weather, motion blur, low-end mode, and so on).

## Which popular mods cover each module, and what options do they have that TurtMod lacks?

### Takeaway
The biggest gap is COLOR_FILTER. TurtMod has one toggle, while Color Filters and GrimColors each offer 9 to 12 sliders, presets, a World Only / Whole Screen choice, and a toggle key. The next biggest gaps are opacity sliders in OVERLAYS (TurtMod only has on/off), water/lava/blindness fog sliders for CLEAR_VIEW, and gradient/animated colour for FISHING_LINE. XP_ORBS already matches Walksy's Custom Experience Orbs, so it has only small gaps.

### Cited Findings

**OVERLAYS** (main source: Overlay Tweaks, 27 options)
- **Pumpkin Overlay Opacity** (slider, not just on/off): sets how see-through the carved-pumpkin overlay is. From Overlay Tweaks — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks)
- **Powder Snow (Freezing) Overlay Opacity**: a slider for the freezing overlay. TurtMod only has "Disable Powder Snow". From Overlay Tweaks — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks)
- **Spyglass Overlay Opacity** and **Spyglass Background Color**: fades the spyglass scope and recolours the black area around it. From Overlay Tweaks — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks)
- **Constant Vignette Darkness** plus a darkness value: keeps the vignette at one fixed strength, so it doesn't change with light level. TurtMod can only hide it. From Overlay Tweaks — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks)
- **Suffocation (In-Wall) Overlay Brightness**: brightens the block texture you see when your head is inside a block. From Overlay Tweaks — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks)
- **Elder Guardian Curse Overlay Opacity / Scale**: shrinks or fades the elder guardian jump-scare. From Overlay Tweaks — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks)
- **No Hand Sway**: turns off the hand lagging behind when you turn the camera. This is separate from the walk bobbing that TurtMod's "No Hand Bobbing" covers. From Overlay Tweaks — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks)
- **Container Background Opacity**: sets how dark the world gets behind open inventories and chests. From Overlay Tweaks — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/overlay-tweaks)
- **Remove Blindness Fog**: removes the black screen from Blindness. TurtMod only removes Darkness. From FogBeGone — [Modrinth](https://modrinth.com/mod/fogbegone)
- **Hide Lava Overlay / Lava Overlay Offset** (with a fire-resistance variant). From Fog Overrides — [Modrinth](https://modrinth.com/mod/fogoverrides)

**CAMERA_SETTINGS** (sources: BetterHurtCam, BestHurtCam)
- **Classic (Non-Directional) Damage Tilt**: brings back the old hurt tilt that always tilts the same way, no matter which direction the hit came from. From BetterHurtCam — [Modrinth](https://modrinth.com/mod/o4y0N2hu)
- **Any Multiplier** (above 100% or below 0): makes the shake stronger than vanilla or flips its direction. From BetterHurtCam — [Modrinth](https://modrinth.com/mod/o4y0N2hu). BestHurtCam allows a rotation from -360 to 360, where negative values tilt left — [GitHub](https://github.com/RayDeeUx/BestHurtCam)
- **Intensity Keybind**: changes the hurt-cam strength with a key, without opening the menu. From BetterHurtCam — [Modrinth](https://modrinth.com/mod/o4y0N2hu)
- **Per Damage Source Strength**: a different shake for each damage source, such as fall, fire or player hits. From BestHurtCam — [GitHub](https://github.com/RayDeeUx/BestHurtCam)
- **Per Player Condition Multipliers** and a **Separate In-Water Value**. From BestHurtCam — [GitHub](https://github.com/RayDeeUx/BestHurtCam)
- **Earthquake Mode**: a jittery camera shake. From BestHurtCam — [GitHub](https://github.com/RayDeeUx/BestHurtCam). This is a gimmick, so leave it out given the user's dislike of gimmicks.

**XP_ORBS** (sources: Custom Experience Orbs by Walksy, AdvancedXP, Colorful Orbs)
- Walksy's Custom Experience Orbs offers two colours, pulse speed (0 = no pulse) and scale. TurtMod already has all of these — [Modrinth](https://modrinth.com/mod/m840q3Zf)
- **Orb Height / Offset XYZ**: moves where the orb is drawn relative to the entity. From AdvancedXP — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/advancedxp)
- **Sync All Orbs vs Colour By Orb Age**: either every orb flashes in step, or each orb's colour follows its own lifetime. From AdvancedXP (`globalColor`) — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/advancedxp)
- **Hard Flash (square wave)**: jumps between colours instead of fading smoothly. From AdvancedXP (`SquareWave`) — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/advancedxp)
- **Per-channel RGB cycling** (speed, offset, multiplier), which together make a rainbow cycle. From AdvancedXP — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/advancedxp). This page was last updated in 2017.
- Colorful Orbs only does a single solid colour, so it adds nothing TurtMod lacks — [mado-hosting](https://www.mado-hosting.com/minecraft-mods/colorful-orbs)

**HIDE_PARTICLES** (source: Particle Core)
- **Per-Type Spawn Chance (0–100%)**: reduces one particle type instead of hiding it completely, for example 30% of smoke. TurtMod's "Pick Particles to Hide" can only turn a type fully on or off. From Particle Core (`reduceParticlesByType`) — [Modrinth](https://modrinth.com/mod/particle-core)
- **Hide All Potion Particles** (everyone's, not just your own). From Particle Core (`turnOffPotionParticles`) — [Modrinth](https://modrinth.com/mod/particle-core). TurtMod only has "Hide Own Potion Particles", in CLEAR_VIEW.
- **Fine Density Dials**: smooth sliders between vanilla's All, Decreased and Minimal settings. From Particle Core — [Modrinth](https://modrinth.com/mod/particle-core)
- **Off-Screen Particle Culling**: skips particles outside your view. From Particle Core — [Modrinth](https://modrinth.com/mod/particle-core). This is a speed-up, so build it in without a switch (the user rejected a low-end mode).
- Visuality only adds new particles (crystal sparkles, hit particles, slime blobs). It is not a hide/tweak mod, so it adds no options here — [Modrinth](https://modrinth.com/mod/visuality)

**CLEAR_VIEW** (TurtMod's version is all about particles and has no fog controls)
- **Underwater Fog %** (0 = fully clear, 100 = vanilla) and **Lava Fog %**. From FogBeGone — [Modrinth](https://modrinth.com/mod/fogbegone). FogCustomizer and Clear Water have the same kind of control, and Clear Water also covers fog inside powder snow — [search summary of Modrinth/CurseForge listings](https://modrinth.com/mod/clear-water/version/1.3)
- **Separate value with Water Breathing / Fire Resistance**: for example, clear lava only while you have fire resistance. From Fog Overrides — [Modrinth](https://modrinth.com/mod/fogoverrides)
- **Nether / End / Overworld Distance Fog Removal** and **Render-Distance Edge Fog**. From FogBeGone — [Modrinth](https://modrinth.com/mod/fogbegone)
- **Powder Snow Fog**. From Clear Water (per the search snippet only; I did not open the page) — [Modrinth](https://modrinth.com/mod/clear-water/version/1.3)

**FISHING_LINE** (sources: Better Fishing, Render Tweaks)
- **Gradient Line Colour**. From Better Fishing — [Modrinth](https://modrinth.com/mod/betterfishing)
- **Smooth Colour Animation / Chroma**. From Better Fishing — [Modrinth](https://modrinth.com/mod/betterfishing). Render Tweaks also has chroma — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/render-tweaks)
- **Hide All Fishing Lines** (everyone's). From Render Tweaks — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/render-tweaks)
- **Per-Segment Colour Patterns** (stripes). From Custom Fishing Lines, which only supports 1.19 and has not been updated in about 3 years — [Modrinth](https://modrinth.com/mod/custom-fishing-lines)

**WORLD_COLORS** (sources: Fog Overrides, Render Tweaks)
- **Per-Dimension / Per-Biome Colours**: different sky and fog colours in the Nether, End and individual biomes. From Fog Overrides — [Modrinth](https://modrinth.com/mod/fogoverrides)
- **Underwater Fog Colour** and **Under-Lava Fog Colour**. From Fog Overrides — [Modrinth](https://modrinth.com/mod/fogoverrides)
- **Fog Distance** (fog range). From Fog Overrides — [Modrinth](https://modrinth.com/mod/fogoverrides)
- **Cloud Height**. From Fog Overrides — [Modrinth](https://modrinth.com/mod/fogoverrides)
- **Lightning Colour / Hide Lightning**. From Render Tweaks — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/render-tweaks)
- **World Border Colour / Hide**, with separate colours for still, growing and shrinking borders. From Render Tweaks — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/render-tweaks)

**COLOR_FILTER** (TurtMod has only one toggle; sources: Color Filters, GrimColors, Colorly)
- **Sliders**: Vibrance, Saturation, Brightness, Contrast, Temperature, Highlights, Shadows, Gamma, Sharpness, each with a reset button. From Color Filters — [Modrinth](https://modrinth.com/project/qYwk68wo)
- **Presets**: Vibrant, PvP, Crisp, Warm, Cool, Cinematic, Vanilla. From Color Filters — [Modrinth](https://modrinth.com/project/qYwk68wo)
- **World Only vs Whole Screen** mode (whether the HUD gets filtered too). From Color Filters — [Modrinth](https://modrinth.com/project/qYwk68wo)
- **Toggle Filter Key** (keeps your settings) and an **Open Settings Key**. From Color Filters — [Modrinth](https://modrinth.com/project/qYwk68wo)
- **Hue, Exposure, Tint, RGB Colour Balance**, gamma above the vanilla limit, and optional **Bloom**. From GrimColors — [Modrinth](https://modrinth.com/mod/grimcolors)
- **Save / Load / Import / Export Custom Presets**, with a live preview. From GrimColors — [Modrinth](https://modrinth.com/mod/grimcolors)
- Colorly offers hue, saturation, brightness and contrast and has a 1.21.11 Fabric build. This comes from the search summary only (skinmc.net); I did not open the page — [Modrinth](https://modrinth.com/mod/colorly)

### Inferences
- The most worthwhile additions, in order: COLOR_FILTER sliders + presets + toggle key, CLEAR_VIEW water/lava fog %, OVERLAYS opacity sliders (pumpkin/snow/spyglass/vignette), FISHING_LINE gradient/chroma, HIDE_PARTICLES spawn-chance %, CAMERA_SETTINGS classic tilt + keybind.
- TurtMod's existing Photoshop-style colour picker already supports gradients (it is used for hitboxes). It could probably give the fishing line a gradient cheaply.
- Fog sliders in CLEAR_VIEW are not the rejected "FOV changer". They are a different feature.
- "Earthquake mode" and the per-RGB-channel orb controls feel like gimmicks or overly technical settings. A plain "Rainbow" orb colour toggle is the simple version of the AdvancedXP idea.

### Gaps
- I found no mod with a dedicated **bobber colour** option, and no fishing line mod with a separate colour for other players' lines.
- I did not open the full config lists for Visuality, Better Fishing (line thickness?) or BetterHurtCam (exact option names). Their pages only describe features in general terms.
- I did not research Lunar, Feather, Badlion or OneConfig settings pages for these modules because I ran out of tool-call budget.
- I did not verify which Minecraft versions FogBeGone, Color Filters and GrimColors support. API differences on 1.21.11 may affect fog and post-effect hooks.
