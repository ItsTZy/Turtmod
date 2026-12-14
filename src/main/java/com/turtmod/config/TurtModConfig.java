package com.turtmod.config;

import com.turtmod.visual.HitColorConfig;
import java.util.HashMap;
import java.util.Map;

public final class TurtModConfig {
   /** Config format version, bumped when a migration is needed (see ConfigManager.migrate). */
   public int schemaVersion = 1;
   public final Visual visual = new Visual();
   public final Combat combat = new Combat();
   public final Hud hud = new Hud();
   public final CustomTheme theme = new CustomTheme();
   public final Misc misc = new Misc();
   public final Map<String, ShieldColorConfig> perPlayerShieldColors = new HashMap();

   /** Per-colour-field gradient definitions, keyed by a stable colour id (see GradientKeys). A field with a
    *  gradient here (>=2 stops) renders as a multi-stop gradient/chroma instead of its flat colour. */
   public final Map<String, GradientDef> gradients = new HashMap<>();

   /** User-saved swatches (ARGB) shown in the colour picker's "Saved" row — persist across sessions. */
   public final java.util.List<Integer> savedPickerColors = new java.util.ArrayList<>();
   /** Colour picker: last used colours, newest first (auto, max 12). */
   public final java.util.List<Integer> recentPickerColors = new java.util.ArrayList<>();

   /** A multi-stop gradient: ARGB stops evenly spaced, optionally animated (flowing chroma). */
   public static class GradientDef {
      public int[] stops = new int[0];
      public boolean animate = false;
      public float speed = 1.0f;

      public GradientDef() {
      }

      public GradientDef(int[] stops, boolean animate, float speed) {
         this.stops = stops;
         this.animate = animate;
         this.speed = speed;
      }

      public boolean isGradient() {
         return this.stops != null && this.stops.length >= 2;
      }

      /**
       * SPATIAL sampler: colour at position t across the (evenly-spaced) stops, clean linear blend.
       * t is CLAMPED to [0,1] so t=0 is the first stop and t=1 is the LAST stop (no wrap-around) —
       * this is what the bg fill / per-glyph text / hit-colour rows want, so the end never snaps back
       * to the first colour.
       */
      public int colorAt(float t) {
         if (this.stops == null || this.stops.length == 0) {
            return 0xFFFFFFFF;
         }
         if (this.stops.length == 1) {
            return this.stops[0];
         }
         t = Math.max(0f, Math.min(1f, t));          // clamp into [0,1]
         float scaled = t * (this.stops.length - 1);
         int i = (int) Math.floor(scaled);
         if (i >= this.stops.length - 1) {
            return this.stops[this.stops.length - 1];
         }
         float f = scaled - i;
         return lerpArgb(this.stops[i], this.stops[i + 1], f);
      }

      /**
       * CYCLIC sampler for animation: a seamless loop that treats the stops as
       * {@code [s0, s1, … sN-1, s0]} (N segments, wraps) so chroma flows smoothly back to the start.
       * Always cycles over time regardless of the {@code animate} flag.
       */
      public int flowColor(long timeMs) {
         if (this.stops == null || this.stops.length == 0) {
            return 0xFFFFFFFF;
         }
         if (this.stops.length == 1) {
            return this.stops[0];
         }
         float period = Math.max(500f, 6000f / Math.max(0.1f, this.speed));
         float t = (timeMs % (long) period) / period;   // [0,1)
         int n = this.stops.length;                      // N segments back to s0
         float scaled = t * n;
         int i = (int) Math.floor(scaled) % n;
         float f = scaled - (float) Math.floor(scaled);
         int next = (i + 1) % n;
         return lerpArgb(this.stops[i], this.stops[next], f);
      }

      /** Current animated colour (flows through the stops over time when animate is on; else stops[0]). */
      public int animatedColor(long timeMs) {
         if (!this.animate) {
            return this.stops.length > 0 ? this.stops[0] : 0xFFFFFFFF;
         }
         return flowColor(timeMs);
      }

      private static int lerpArgb(int a, int b, float t) {
         t = Math.max(0f, Math.min(1f, t));
         int aa = a >>> 24 & 255, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
         int ba = b >>> 24 & 255, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
         int oa = Math.round(aa + (ba - aa) * t);
         int or = Math.round(ar + (br - ar) * t);
         int og = Math.round(ag + (bg - ag) * t);
         int ob = Math.round(ab + (bb - ab) * t);
         return (oa << 24) | (or << 16) | (og << 8) | ob;
      }
   }

   public static class ShieldColorConfig {
      public int usableColor = -16711936;
      public int brokenColor = -53200;
      public boolean useCustomColors = false;

      public ShieldColorConfig() {
      }

      public ShieldColorConfig(int usableColor, int brokenColor, boolean useCustomColors) {
         this.usableColor = usableColor;
         this.brokenColor = brokenColor;
         this.useCustomColors = useCustomColors;
      }
   }

   public static final class Visual {
      public final ToggleWithSlider fullbright = new ToggleWithSlider(true, (double)16.0F, (double)1.0F, (double)32.0F);
      public int fullbrightPercent = 1500;
      public boolean fullbrightNightVision = false;
      public boolean fullbrightSmooth = true;
      public int fullbrightFadeMs = 400;
      public boolean fullbrightRemoveDarkness = true;
      /** Overlays module master switch: every overlay option below only applies while this is on. */
      public boolean overlaysEnabled = false;
      public boolean disablePumpkinBlur = true;
      /** Overlay opacity % when not hidden (100 = vanilla). */
      public int pumpkinOverlayOpacity = 100, powderSnowOverlayOpacity = 100;
      /** Boss Bar tweaks. */
      public boolean bossBarTweaks = false;
      public boolean titleTweaks = false;
      public boolean titleHide = false;
      public boolean subtitleHide = false;
      public boolean actionBarHide = false;
      public int titleScalePercent = 100;
      public int titleOpacity = 100;
      public boolean titleNoShadow = false;
      public boolean titleShrinkLong = true, noRainbowNowPlaying = false;
      public int actionBarScalePercent = 100;
      public int titleX = -1;
      public int titleY = -1;
      public int actionBarX = -1;
      public int actionBarY = -1;
      public int bossBarX = -1;
      public int bossBarY = -1;
      public boolean bossBarHideText = false;
      public boolean bossBarHideBar = false;
      public boolean bossBarOwnColor = false;
      public int bossBarColor = 0xFF55AA;
      public int bossBarMax = 0;
      public boolean bossBarHide = false;
      public int bossBarScalePercent = 100;
      public boolean disablePowderSnowOverlay = true;
      public boolean disableDarknessOverlay = true;
      public boolean disableNauseaDistortion = false;
       public boolean disableLavaFog = true;
       public boolean disableWaterFog = true;
       public boolean disableNetherFog = true;
       public boolean disableAllFog = true;
       public boolean disableBlindnessFog = true;
       public boolean disablePowderSnowFog = false;
       public boolean disableAtmosphericFog = false;
       public int fogDensityPercent = 100;
       // Fog Tweaks v2 (round 6, Sodium-Extra-like): terrain fog per dimension in chunks (0 = vanilla, -1 = off)
       // with a start %, cloud fog %, and water / lava / powder snow / blindness / darkness in blocks (0 = vanilla, -1 = off).
       public boolean fogV2 = false;
       public boolean fogSameAllDims = true;
       public int fogDistOverworld = 0, fogDistNether = 0, fogDistEnd = 0, fogDistOther = 0;
       public int fogStartOverworld = 100, fogStartNether = 100, fogStartEnd = 100, fogStartOther = 100;
       public int fogCloudPercent = 100;
       public int fogWater = 0, fogLava = 0, fogPowderSnow = 0, fogBlindness = 0, fogDarkness = 0;
       // Dedicated module master switch. The Fog Tweaks card used to alias disableAllFog, so toggling
       // "Disable All Fog" off wrongly turned the whole card off. This flag is the card's real on/off.
       // Java default is true so existing configs (which lack this field) keep their prior fog behavior;
       // the bundled turtmod.default.json sets it false so FRESH installs start with the module off.
       public boolean fogTweaksEnabled = true;
      public int fireYOffset = -40;
      /** Low Fire: how far apart the two flames sit (%, 100 = vanilla, 0 = both in the middle). */
      public int fireSpreadPercent = 100;
      /** Low Fire: overlay opacity (vanilla 90) and only lower the fire while you have Fire Resistance. */
      public int fireOpacity = 90;
      public boolean fireOnlyWithFireRes = false;
      public int shieldYOffset = -1;
      /** Shield Tweaks module master switch (status colors, size/offset, blocking fixes). */
      public boolean shieldTweaksEnabled = false;
      public boolean shieldStatusRecolor = true;
      public boolean shieldUseUsableColor = true;
      public boolean shieldUseBrokenColor = true;
      public int shieldUsableColor = -16711936;
      public int shieldBrokenColor = -53200;
      public int shieldUsingColor = -11141291;
      public boolean shieldUseUsingColor = false;
      public boolean shieldColorInterpolation = true;
      public boolean shieldGrayscaleTexture = false;
      public boolean shieldSelfOnly = false;
      public boolean customShieldSize = false;
      public float selfShieldScale = 1.0F;
      public float selfShieldOffsetX = 0.0F;
      public float selfShieldOffsetY = 0.0F;
      public float othersShieldScale = 1.0F;
      public boolean shieldFixBlockingAnim = true;
      public boolean shieldFixSounds = true;
      public boolean shieldFix5TickDelay = false;
      public boolean hideFishingBobber = true;
      public int heldItemScalePercent = 100;
      /** Master switch for the pop animation scale/offset/rotation tweaks (off = vanilla pop). */
      public boolean totemPopTweaks = false;
      public int totemPopScalePercent = 36;
      public int totemPopOffsetX = 1;
      public int totemPopOffsetY = -34;
      public int totemPopOffsetZ = 1;
      public boolean disableTotemPopRotation = true;
      public boolean totemPopHideAnimation = false;
      public int totemPopParticlesPercent = 100;
      public int totemPopParticleSize = 100;
      public int totemPopParticleLife = 100;
      // Totem Recolor: replaces the green/yellow pop particles (like Custom Totem Particles / Totem Particles Color Changer).
      public boolean totemRecolor = false;
      public TotemColorMode totemRecolorMode = TotemColorMode.TWO_COLORS;
      public int totemRecolorColor1 = 0xFF4FC3F7;
      public int totemRecolorColor2 = 0xFFB388FF;
      public boolean totemRecolorSelf = true;
      public boolean totemRecolorOthers = true;
      // XP Orbs (like Custom Experience Orbs): recolor / resize / hide experience orbs. Defaults = vanilla look.
      public boolean xpOrbsEnabled = false;
      public boolean xpOrbsHide = false;
      public int xpOrbScalePercent = 100;
      public XpOrbColorMode xpOrbColorMode = XpOrbColorMode.PULSE;
      public int xpOrbColor1 = 0xFF19FF19;
      public int xpOrbColor2 = 0xFFFFFF19;
      public int xpOrbOpacityPercent = 50;
      public int xpOrbPulseSpeedPercent = 100;
      public boolean xpOrbGlow = false;
      // World Colors: your own time + weather, on your screen only.
      public boolean worldColorsEnabled = false;
      public boolean worldBorderOn = false;
      public int worldBorderColor = 0x55AAFF;
      /** World Colors (round 9): moss-type blocks, a picked list of blocks, and "every block" — repainted at texture load. */
      /** Floating damage numbers above hurt mobs / players (and optionally healing, and yourself). */
      public boolean damageNumbers = false, damageNumbersHeal = false, damageNumbersSelf = false;
      /** Overlays: dying mobs / players don't tip over. */
      public boolean noDeathAnimation = false;
      public java.util.List<String> noDeathAnimMobs = new java.util.ArrayList<>();   // empty = every mob
      public int noDeathRedTicks = 20;    // red death flash length (20 = vanilla, the whole death)
      public int noDeathBodyTicks = 20;   // body vanishes after this many ticks (20 = vanilla)
      public boolean noDeathFreezePose = true;   // Walksy: the body stays frozen in its last pose
      public boolean noDeathPoof = true;         // white poof when the body is hidden early
      /** Totem pop ghost: a fading gold outline where a player popped a totem. */
      public boolean totemPopGhost = false;
      /** End crystals: no bob / spin, and their size in %. */
      public boolean crystalStill = false;
      /** Subtitles size (%) and offset from the bottom-right corner (GUI px). */
      public int subtitleScalePercent = 100, subtitleOffsetX = 0, subtitleOffsetY = 0;
      public int crystalScalePercent = 100;
      /** Enchant glint colour (repainted on texture reload). */
      public boolean glintColorOn = false;
      public int glintColor = 0xFF8A5CFF;
      /** Old (pre-1.19.4) item glint: items use the bolder armour-glint pattern again. Custom colour stays optional. */
      public boolean oldGlint = false, glintCustomColor = true;
      /** Old Animations: 1.7 / 1.8 look for hands, swings, sneaking and glint. Visual only, never sends extra packets. */
      public boolean oldAnimEnabled = false;
      public OldAnimPreset oldAnimPreset = OldAnimPreset.VANILLA;
      public boolean oldBlockHit = false, oldBlockHitAir = false, oldSwordBlock = false, oldFakeSwordBlock = false, oldShieldSword = false, oldItemPositions = false;
      public OldVersion oldSneak = OldVersion.VANILLA, oldEquip = OldVersion.VANILLA;
      public boolean oldMissSwing = false, oldNoUseSwing = false, oldNoDropSwing = false, oldGlintSpeed = false;
      public boolean oldBackwardsWalk = false, oldHeadSnap = false, oldBlockingHead = false, oldHurtTilt = false, oldFallTilt = false;
      public OldVersion oldBlockingArm = OldVersion.VANILLA;
      public boolean oldFlatDrops = false, oldCape = false, oldItemPositions3P = false;
      /** Glint style: one colour, two colours blended, or rainbow bands. */
      public GlintPattern glintPattern = GlintPattern.SOLID;
      public int glintColor2 = 0xFF55D4FF;
      /** Spyglass overlay opacity (%, 100 = vanilla). */
      public int spyglassOverlayOpacity = 100;
      /** Hide the Elder Guardian curse face (Mining Fatigue still applies). */
      public boolean hideElderGuardian = false;
      /** No hand lag when you turn; container darkness also behind every in-game menu. */
      public boolean noHandSway = false, screenDimAllMenus = false;
      public boolean zoomNoBob = false;
      /** Potions with effects shine again (1.19.4 removed it). Separate from Old Glint (armour glint look). */
      public boolean potionGlint = false;
      /** Potion bottles in the colours from before 1.19.4. */
      public boolean oldPotionColors = false;
      /** Nametags: height offset in tenths of a block. */
      public int nametagHeight = 0;
      /** Nametag size in percent (100 = vanilla). */
      public int nametagSizePercent = 100;
      /** Colour Filter (world only, HUD untouched): hue shift in degrees (0 = none), saturation / brightness / contrast in % (100 = unchanged). */
      public float colorHueDeg = 0f, colorSaturationPct = 100f, colorBrightnessPct = 100f, colorContrastPct = 100f;
      public boolean colorGrayscale = false;
      /** Module switch (so it gets a toggle key); the chosen filter is kept while off. */
      public boolean colorFilterOn = true;
      /** Nametag background opacity % (-1 = vanilla's Text Background Opacity setting). */
      public int nametagBackgroundPercent = -1;
      public boolean subtitleColorOn = false;
      public int subtitleColor = 0xFFFFFFFF;
      public boolean hideCrosshairInMenus = false, smoothHotbar = false, droppedFlat = false, hideMountFirstPerson = false;
      /** Mount info (speed, jump, health) above the hotbar while riding; shield-down hint for axe then mace. */
      public boolean mountInfo = false, axeMaceHint = false;
      /** Better Mount HUD: food stays while riding, mount hearts one row up, XP bar until you charge a jump. */
      public boolean betterMountHud = true;
      /** Highlighter: coloured slot behind PvP items (see visual/Highlighter.java for the item list). */
      public boolean highlighter = false, highlighterHotbar = false;
      public int highlighterOpacity = 100;
      /** FILL = solid slot (Highlighter), BORDER = 1px outline (Item Borders look). */
      public boolean highlighterBorder = false;
      public boolean[] highlighterOn = {true, true, true, true, true, true, true, true, true, true, true, true, true, true};
      public int[] highlighterColors = com.turtmod.visual.Highlighter.DEFAULTS.clone();
      /** Your own items: item id -> ARGB colour (edited in the Highlighter's "Your Items" list). */
      public java.util.Map<String, Integer> highlighterCustom = new java.util.LinkedHashMap<>();
      /** highlight.txt (the old way) was copied into highlighterCustom once. */
      public boolean highlighterFileImported = false;
      /** Enchantment id -> ARGB colour: any item carrying it gets that colour (the "Enchantments" list). */
      public java.util.Map<String, Integer> highlighterEnchants = new java.util.LinkedHashMap<>();
      /** Item id -> (enchantment id -> ARGB): an item WITH that enchantment (mace + density...). Beats the item's own colour. */
      public java.util.Map<String, java.util.Map<String, Integer>> highlighterItemEnchants = new java.util.LinkedHashMap<>();
      /** Horse stats: in the mount inventory, sneak-look at a mount, colour by quality, % score, count potion/armour modifiers. */
      public boolean mountStatsInventory = true, mountStatsLook = true, mountStatsColors = true, mountStatsPercent = false, mountStatsModifiers = false;
      public MountJumpBar mountJumpBar = MountJumpBar.AUTO;
      public boolean worldMossOn = false;
      public int worldMossColor = 0xFF6FBF4A;
      public boolean worldPickedOn = false;
      public java.util.List<String> worldPickedBlocks = new java.util.ArrayList<>();
      public int worldPickedColor = 0xFFB070FF;
      public boolean worldAllBlocksOn = false;
      public int worldAllColor = 0xFF7CC35A;
      public int worldAllStrength = 40;
      public boolean worldAllMono = false;
      /** Parts of block names never recoloured by "every block" (so ores, TNT and redstone stay readable). */
      public java.util.List<String> worldKeepBlocks = new java.util.ArrayList<>(java.util.List.of("ore", "tnt", "redstone", "debris"));
      public boolean worldCustomTime = true;
      public int worldTime = 6000;
      public WorldWeather worldWeather = WorldWeather.REAL;
      // World Colors: recolor the sky, fog, clouds, water, grass and leaves.
      public boolean worldSkyOn = false;
      public int worldSkyColor = 0xFF7FA1FF;
      public boolean worldFogOn = false;
      public int worldFogColor = 0xFFC0D8FF;
      public boolean worldCloudOn = false;
      public int worldCloudColor = 0xFFFFFFFF;
      public boolean worldWaterOn = false;
      public int worldWaterColor = 0xFF3F76E4;
      public boolean worldGrassOn = false;
      public int worldGrassColor = 0xFF91BD59;
      public boolean worldGrassPlantsOn = false;
      public int worldGrassPlantsColor = 0xFF91BD59;
      public boolean worldPlantsOn = false;
      public int worldPlantsColor = 0xFF5FA03A;
      public boolean worldFireOn = false;
      public int worldFireColor = 0xFF4FC3FF;
      public boolean worldLavaOn = false;
      public int worldLavaColor = 0xFFB03CFF;
      public boolean worldLeavesOn = false;
      public int worldLeavesColor = 0xFF77AB2F;
      // Crosshair (like Walksy's Crosshair Addons): vanilla crosshair + small indicators around it.
      // Shulker Tooltips (like ShulkerBoxTooltip): item grid when hovering shulker boxes / container items.
      public boolean shulkerTooltips = false;
      public boolean shulkerNeedAlt = false;
      public boolean shulkerShortCounts = true;
      public boolean shulkerCompact = false;      // merged + sorted list instead of the slot layout (Shift flips it)
      public boolean shulkerTint = true;
      public boolean shulkerHideText = true;
      public boolean shulkerEnderChest = true;
      public boolean crosshairEnabled = false;
      public boolean crosshairCustom = true;                 // draw your own pixel crosshair (off = vanilla + indicators)
      public java.util.Map<String, String> crosshairLayers = new java.util.HashMap<>();   // layer -> 441 x '0'/'1'
      public int crosshairPixelSize = 0;                     // 0 = like vanilla (1 GUI pixel), else real screen pixels
      public boolean crosshairOutline = false;
      public int crosshairOutlineColor = 0xFF000000;
      public boolean crosshairTargetColorOn = false;
      public int crosshairTargetColor = 0xFFFF5555;
      public boolean crosshairLowHealth = false;
      public boolean crosshairTargetIndicator = true;
      public boolean crosshairTargetAll = false;
      public boolean crosshairHitmarker = true;
      public int crosshairHitmarkerTicks = 8;
      public boolean crosshairShieldIndicator = true;
      public boolean crosshairShieldBreak = true;
      public boolean crosshairElytra = false;
      public boolean crosshairRocketBar = false;
      public boolean crosshairElytraOnlyGliding = false;
      public boolean crosshairArtV2 = false;
      // Screen Tweaks (containers / pause / chat)
      public boolean camNoHandBob = false, camNoHandTilt = false, camNoScreenTilt = false;
      public boolean noUnderwaterFov = false, hideWaterOverlay = false;
      public boolean droppedNoBob = false, droppedNoSpin = false;
      public boolean nightVisionSmoothEnd = false;
      public boolean lowHealthWarning = false, lowHealthSound = false;
      public int lowHealthHearts = 4;
      public boolean screenTweaks = false;
      /** Scoreboard: own background colour (can be a gradient). */
      public boolean scoreboardCustomBg = false;
      public int scoreboardBgColor = 0x66000000;
      public boolean screenConfirmDisconnect = true;
      public boolean screenClickOut = true;
      public boolean screenKeepCursor = true;
      public boolean screenKeepChat = true;
      public int screenDimPercent = 100;
      public boolean screenTitleColorOn = false;
      public int screenTitleColor = 0xFF404040;
      public boolean screenHideRecipeBook = false;
      public boolean screenEnchantNumbers = false;
      public boolean slotLock = true;
      public java.util.Map<String, java.util.List<Integer>> lockedSlots = new java.util.HashMap<>();          // one-time reset of old indicator art (round 6)
      public int crosshairIndicatorGap = 2;            // pixels between the crosshair and the stacked icons
      public boolean crosshairHitmarkerFade = true;
      public boolean crosshairPushAttackIndicator = true;
      /** Round 12: crosshair colour when your next hit would be a critical (falling, charged, not sprinting). */
      public boolean crosshairCritColorOn = false;
      public int crosshairCritColor = 0xFFFFAA00;
      /** Round 12: ring around the crosshair while the held item (pearl, wind charge, mace...) is on cooldown. */
      public boolean crosshairCooldownRing = false;
      public java.util.List<String> crosshairTargetIds = new java.util.ArrayList<>();   // extra entity types for target / shield
      public int crosshairTargetX = 0, crosshairTargetY = 0, crosshairHitX = 0, crosshairHitY = 0;
      public int crosshairShieldX = 0, crosshairShieldY = 0, crosshairElytraX = 0, crosshairElytraY = 0;
      public int crosshairRocketX = 0, crosshairRocketY = 0;
      public boolean crosshairBlend = true;
      public int crosshairColor = 0xFFFFFFFF;
      public int crosshairHitColor = 0xFFFF5555;
      /** Own colours for every crosshair indicator (were stuck on the crosshair / hit colour). */
      public int crosshairTargetIndColor = 0xFFFFFFFF;
      public int crosshairShieldColor = 0xFFFFFFFF;
      public int crosshairShieldBreakColor = 0xFFFF5555;
      public int crosshairElytraColor = 0xFFFFFFFF;
      public int crosshairRocketColor = 0xFFFFFFFF;
      public int crosshairCooldownColor = 0xC0FFFFFF;
      public int crosshairLowHealthColor = 0xFFFF3C3C;
      public boolean crosshairThirdPerson = false;
      public boolean hurtCamEnabled = true;
      public int hurtCameraShakePercent = 0;
      /** Hurt Cam: Shake % also scales the camera roll while you die (BetterHurtCam scales every hurt-cam angle). */
      public boolean hurtCamDeathRoll = true;
      public boolean oldHurtCameraStyle = false;
      public HurtCamMode hurtCamMode;
      public boolean armorDamageTint = true;
      public boolean armorDamageTintTrim = true;
      public boolean disableHeartBlink = true;
      public boolean disableScreenShake;
       public boolean recolorBlockOutline;
       public int blockOutlineColor;
       public float blockOutlineWidth = 2f;
       /** Tint the faces of the looked-at block with the outline color. */
       public boolean blockOutlineFill = false;
       public int blockOutlineFillAlpha = 50;
       public boolean blockOutlineFillOwnColor = false;
       public int blockOutlineFillColor = 0xFFFFFF;
       /** Normal / Through Walls / Hidden Parts Only (outline and fill). */
       public OutlineDepth blockOutlineDepth = OutlineDepth.NORMAL;
       /** Corners only: piece kept at each end of an edge, % of the edge (0 = full edges). */
       public int blockOutlineCornerPercent = 0;
       /** Tapered lines: width in the middle, % of the corner width (100 = even). */
       public int blockOutlineTaperPercent = 100;
       /** Which faces get the fill. */
       public FillFaces blockOutlineFillFaces = FillFaces.ALL;
       public int blockOutlineAlpha = 255;
       public boolean blockOutlineRainbow = false;
       public float blockOutlineRainbowSpeed = 5.0F;
      public boolean freelookEnabled;
      public int freelookSensitivityPercent;
      /** Press once to start looking around, press again to stop (instead of holding). */
      public boolean freelookToggleMode = false;
      public boolean freelookInvertY = false;
      /** Freelook: max degrees left/right of where you face (0 = no limit). */
      public int freelookYawLimit = 0;
      public boolean freelookFrontView = false;
      /** Round 12: scroll while freelooking to move the camera closer / further. */
      public boolean freelookScrollDistance = true;
      public boolean pearlDetectorEnabled = false;
      /** Item Scale module. */
      public boolean itemScaleEnabled = false;
      public boolean itemScaleGrow = true;
      public int itemScaleGrowTicks = 6;
      public final java.util.Map<String, Float> thrownItemScale = new java.util.LinkedHashMap<>(java.util.Map.of(
         "ender_pearl", 1.5F, "wind_charge", 1.0F, "experience_bottle", 1.0F, "splash_potion", 1.0F,
         "lingering_potion", 1.0F, "snowball", 1.0F, "egg", 1.0F));
      public final java.util.Map<String, Float> droppedItemScale = new java.util.LinkedHashMap<>(java.util.Map.of(
         "ender_pearl", 1.0F, "golden_apple", 1.0F, "enchanted_golden_apple", 1.0F, "wind_charge", 1.0F,
         "experience_bottle", 1.0F, "splash_potion", 1.0F, "totem_of_undying", 1.0F));
      public boolean pearlPlaySound = true;
      public float pearlSoundVolume = 1.0F;
      public float pearlSoundPitch = 1.0F;
      public float pearlMinDistance = 3.5F;
      public float pearlMaxDistance = 1000.0F;
      public boolean tntTimer;
      public int tntTimerScalePercent;
      public int tntTimerMaxDistance;
      /** Show timers on at most this many TNT (closest first, 0 = all). */
      public int tntTimerMaxShown = 0;
      public int tntTimerDecimals;
      public boolean tntTimerBackground;
      public boolean disableFireOverlay;
      public boolean hideFireOverlay;
      public boolean fireHiddenWarning = true;
      public boolean zoomEnabled;
      public boolean zoomToggleMode;
      public float zoomBaseLevel;
      public float zoomInPerScroll;
      public float zoomOutPerScroll;
      public boolean zoomSmoothInOut;
      /** How the zoom eases in/out (when Smooth Zoom is on). */
      public ZoomTransition zoomTransition = ZoomTransition.SMOOTH;
      public int zoomTransitionMs = 160;
      public int zoomOutTransitionMs = 160;
      public boolean zoomHideHud = false;
      public boolean zoomHideCrosshair = false;
      public boolean zoomHideArms;
      /** Round 12: vanilla spyglass scope over the screen while zooming. */
      public boolean zoomSpyglassOverlay = false;
      public boolean zoomNormalizeSensitivity;
      public boolean zoomSmoothCamera;
      public boolean zoomResetOnStop;
      public int zoomLevel;
      /** Scoreboard Tweaks module master switch; "hide" is a normal option inside it. */
      public boolean scoreboardTweaksEnabled = false;
      public boolean hideScoreboard;
      public boolean scoreboardHideWithF3 = false;
      /** Hide Numbers only when they are a plain 1..N counter (real scores stay visible). */
      public boolean scoreboardHideOnlySequential = false;
      /** Hide the title line; show the sidebar only N seconds after a change or while Tab is held (0 = always). */
      public boolean scoreboardHideTitle = false;
      public boolean scoreboardTitleBgOn = false;
      public int scoreboardTitleBgColor = 0x80000000;
      public int scoreboardShowSeconds = 0;
      public boolean scoreboardHideNumbers = false;
      public boolean scoreboardHideBackground = false;
      public boolean scoreboardNumberColorOn = false;
      public int scoreboardNumberColor = 0xFFFF5555;
      public boolean scoreboardNoShadow = false;
      public int scoreboardScalePercent = 100;
      public int scoreboardOffsetX = 0;
      public int scoreboardOffsetY = 0;
      public final HitColorConfig hitColor;
      public boolean enableSmallTotem;
      public float totemScale;
      public float totemOffsetX;
      public float totemOffsetY;
      public float totemOffsetZ;
      public boolean heldItemTweaksEnabled;
      public boolean heldItemNoEquipBob = false;
      public int heldItemSwingPercent = 100;
      public boolean customHeldItemSize;
      public float heldItemScaleX;
      public float heldItemScaleY;
      public float heldItemScaleZ;
      public float heldItemPosX;
      public float heldItemPosY;
      public float heldItemPosZ;
      public float heldItemRotX;
      public float heldItemRotY;
      public float heldItemRotZ;
      public boolean customOffhandHeldItemSize;
      public float offhandHeldItemScaleX;
      public float offhandHeldItemScaleY;
      public float offhandHeldItemScaleZ;
      public float offhandHeldItemPosX;
      public float offhandHeldItemPosY;
      public float offhandHeldItemPosZ;
      public float offhandHeldItemRotX;
      public float offhandHeldItemRotY;
      public float offhandHeldItemRotZ;
      public boolean fishingRodOverlay;
      public int fishingRodOverlayColor;
      public boolean fishingLineGradient = false;
      public int fishingLineColor2 = 0x55FFFF;
      public float fishingRodOverlayAlpha;
      public boolean hidePortalOverlay = true;
      public boolean disableSpyglassOverlay = false;
      public boolean disableVignette = false;
      public boolean showOwnNametag = true;
      /** Locator Bar (1.21.6+ player bar): player faces instead of dots, optional name + distance. */
      public boolean locatorHeads = false;
      public boolean locatorFadeFar = false;
      public boolean locatorNames = false;
      public boolean locatorDistance = true;
      public boolean elytraPitchHud = false;
      public boolean elytraPitchShowYaw = false;
      /** Elytra HUD extra parts (one line) and the low-durability warning % (text turns red; 0 = off). */
      public boolean elytraShowStatus = false, elytraShowGroundTime = false;   // speed / height / durability toggles are below (round 10b fields)
      public int elytraWarnPercent = 10;
      /** Elytra HUD (round 10b). Good-glide pitch band in degrees (negative = nose up). */
      public int elytraGoodPitchMin = -10, elytraGoodPitchMax = 30;
      public boolean elytraShowSpeed = true, elytraShowClimb = true, elytraShowHeight = true, elytraShowDurability = true, elytraShowRockets = true;
      public int elytraHudScalePercent = 100, elytraHudOffsetX = 0, elytraHudOffsetY = 0, elytraHudX = -1, elytraHudY = -1;
      public boolean pingOnNametag = false;
      public boolean pingNametagAutoColor = true;
      public String pingNametagFormat = "%dms";
      public PingTextPosition pingNametagPosition = TurtModConfig.PingTextPosition.RIGHT;

      public Visual() {
         this.hurtCamMode = TurtModConfig.HurtCamMode.OLD_NON_DIRECTIONAL;
         this.disableScreenShake = false;
          this.recolorBlockOutline = true;
          this.blockOutlineColor = -14803426;
          this.blockOutlineWidth = 10;
          this.blockOutlineAlpha = 175;
          this.blockOutlineRainbow = false;
          this.blockOutlineRainbowSpeed = 5.0F;
         this.freelookEnabled = true;
         this.freelookSensitivityPercent = 85;
         this.pearlDetectorEnabled = false;
         this.pearlPlaySound = true;
         this.pearlSoundVolume = 3.0F;
         this.pearlSoundPitch = 3.0F;
         this.pearlMinDistance = 2.0183487F;
         this.pearlMaxDistance = 1000.0F;
         this.tntTimer = false;
         this.tntTimerScalePercent = 100;
         this.tntTimerMaxDistance = 64;
         this.tntTimerDecimals = 2;
         this.tntTimerBackground = false;
         this.disableFireOverlay = true;
         this.zoomEnabled = true;
         this.zoomToggleMode = false;
         this.zoomBaseLevel = 2.733945F;
         this.zoomInPerScroll = 0.09273395F;
         this.zoomOutPerScroll = 0.06427523F;
         this.zoomSmoothInOut = true;
         this.zoomHideArms = true;
         this.zoomNormalizeSensitivity = false;   // default OFF: zoom keeps normal look speed (user request)
         this.zoomSmoothCamera = false;
         this.zoomResetOnStop = true;
         this.zoomLevel = 5;
         this.hideScoreboard = false;
         this.scoreboardHideNumbers = false;
         this.scoreboardHideBackground = false;
         this.scoreboardScalePercent = 100;
         this.scoreboardOffsetX = 0;
         this.scoreboardOffsetY = 0;
         this.hitColor = new HitColorConfig();
         this.enableSmallTotem = true;
         this.totemScale = 0.7F;
         this.totemOffsetX = 0.01F;
         this.totemOffsetY = 0.01F;
         this.totemOffsetZ = 0.01F;
         this.heldItemTweaksEnabled = false;
         this.customHeldItemSize = false;
         this.heldItemScaleX = 1.0F;
         this.heldItemScaleY = 1.0F;
         this.heldItemScaleZ = 1.0F;
         this.heldItemPosX = 0.0F;
         this.heldItemPosY = 0.0F;
         this.heldItemPosZ = 0.0F;
         this.customOffhandHeldItemSize = false;
         this.offhandHeldItemScaleX = 1.0F;
         this.offhandHeldItemScaleY = 1.0F;
         this.offhandHeldItemScaleZ = 1.0F;
         this.offhandHeldItemPosX = 0.0F;
         this.offhandHeldItemPosY = 0.0F;
         this.offhandHeldItemPosZ = 0.0F;
         this.heldItemRotX = 0.0F;
         this.heldItemRotY = 0.0F;
         this.heldItemRotZ = 0.0F;
         this.offhandHeldItemRotX = 0.0F;
         this.offhandHeldItemRotY = 0.0F;
         this.offhandHeldItemRotZ = 0.0F;
         this.fishingRodOverlay = false;
         this.fishingRodOverlayColor = -16711936;
         this.fishingRodOverlayAlpha = 1.0F;
      }
   }

public static final class Combat {
       public boolean totemCounterHud = false;
       /** Warn (never swap) when you carry totems but none is in your offhand. */
       public boolean noTotemWarning = false;
       /** Soft tick on each confirmed hit (pitch rises with combo) and a chime on a kill. */
       public boolean hitSounds = false;
       public TotemLabelStyle totemLabelStyle;
       public boolean totemColorByCount = true;
       public boolean totemNametagPops = true;
       public boolean totemShowPopCounter = false;
       public boolean totemColoredXpBar = false;
       public boolean totemAlwaysShowXpBar = false;
       public boolean totemShowInTab = false;
       public boolean totemSeparator = false;
       public boolean totemCounterColors = false;
       public boolean potionThrowCounterHud = false;
       public boolean potionThrowNametagPots = true;
       public boolean potionThrowShowInTab = true;
       public boolean potionThrowColoredXpBar = false;
       public boolean potionThrowAlwaysShowXpBar = true;
       public boolean potionThrowSeparator = false;
       public boolean potionThrowCounterColors = false;
       public boolean potionThrowShowPotCounter = false;
       public boolean potionThrowColorByCount = true;
       public boolean playerHealthIndicator;
       public boolean playerHealthIndicatorArmorOnly = false;
       public PlayerHealthIndicatorStyle playerHealthIndicatorStyle;
       /** Totem Pop Counter: "-N" after a player's name (+ optional chat note). */
       public boolean totemPopCounter = false;
       public boolean totemPopChat = false;
       public boolean totemPopSeparator = true;
       public boolean totemPopInTab = false;
       public boolean totemPopTargetLine = true;
       public boolean totemPopIgnoreSelf = false;
       public boolean totemHudShowZero = false;
       public boolean totemHudShowPops = false;
       public boolean totemHudXpBar = false;
       public boolean totemPopEditChat = true;
       public TurtModConfig.PopReset totemPopReset = TurtModConfig.PopReset.PER_LIFE;
       public int totemPopRange = 0;
       public boolean totemPopSound = false;
       public boolean totemOffhandWarning = false;
       public boolean totemLowAlert = false;
       public int playerHealthIndicatorMaxHearts;
       public int healthIndicatorMaxDistance = 0;
       public boolean healthIndicatorOnlyDamaged = false;
       public boolean healthIndicatorLookAtOnly = false;
       public boolean showExactHealthNumber;
       public int healthOffsetX;
       public int healthOffsetY;
       public int healthScalePercent;
       /** Health number (True Health style): decimals 0-2, absorption 0 = hearts only / 1 = gold "+N" / 2 = added, colour by health, number only. */
       public int healthDecimals = 1;
       public int healthAbsorptionMode = 1;
       public boolean healthColorByHealth = false;
       public boolean healthNumberOnly = false;
       /** True Health: show only your health, not " / 20". */
       public boolean healthHideMax = false;
       public float playerHealthIndicatorYOffset;
       public int playerHealthIndicatorSpriteScalePercent;
       public boolean compactHeartsMode;

       public Combat() {
          this.totemLabelStyle = TurtModConfig.TotemLabelStyle.TOTEMS;
          this.playerHealthIndicator = false;
          this.playerHealthIndicatorStyle = TurtModConfig.PlayerHealthIndicatorStyle.SPRITE;
          this.playerHealthIndicatorMaxHearts = 40;
          this.showExactHealthNumber = false;
          this.healthOffsetX = -320;
          this.healthOffsetY = -156;
          this.healthScalePercent = 100;
          this.playerHealthIndicatorYOffset = 0.47339442F;
          this.playerHealthIndicatorSpriteScalePercent = 75;
          this.compactHeartsMode = false;
       }
    }

   public static final class Hud {
      public boolean compactChat = true;
      public boolean chatTimestamps = true;
      public String chatTimestampFormat = "HH:mm";
      /** Timestamp colour (was always gray); keep messages servers delete; a divider line when you join. */
      public int chatTimestampColor = 0xAAAAAA;
      public boolean chatKeepDeleted = false, chatRejoinDivider = false;
      public int compactChatDistance = 1;
      public boolean compactChatCheckStyle = true;
      public boolean betterScreenshotActions = true;
      // Animated corner preview shown after taking a screenshot (F2), with inline view/copy/upload/delete.
      public boolean screenshotPreview = true;
      public ScreenshotCorner screenshotPreviewCorner = ScreenshotCorner.BOTTOM_RIGHT;
      public int screenshotPreviewSeconds = 4;
      public int screenshotPreviewScalePercent = 100;   // size of the corner preview card
      public boolean screenshotShutterSound = true;
      public boolean screenshotFlash = true;
      public boolean screenshotAutoCopy = false;
      public boolean screenshotMenuButton = true;
      public boolean skinChangerMenuButton = true;
      // Wardrobe: hide your own armour pieces (only on your screen; the armour stays on). 0 head, 1 chest, 2 legs, 3 feet.
      public boolean[] hideArmor = new boolean[4];
      // Wardrobe "Only me" skin: shown on your player on your screen only (null = your real skin)
      public String localSkinFile = null;
      public boolean localSkinSlim = false;
      // Animated toast shown when a module toggles on/off in-game.
      public boolean moduleToasts = true;
      public ScreenshotCorner moduleToastCorner = ScreenshotCorner.TOP_RIGHT;
      public int moduleToastSeconds = 2;
      public int moduleToastMaxVisible = 4;
      // Nudge the toast stack away from its corner, for lining it up with other HUDs.
      public int moduleToastOffsetX = 0;
      public int moduleToastOffsetY = 0;
      public boolean inventoryHudEnabled = false;
      /** Scaled screen size the HUD layout was authored at (0 = not set yet). HUD positions are anchored
       *  to the screen third they sit in, relative to this size, so they stay put across GUI scales. */
      public int layoutRefWidth = 0;
      public int layoutRefHeight = 0;
      public int inventoryHudX = 445;
      public int inventoryHudY = 291;
      public int inventoryHudScalePercent = 100;
      public boolean inventoryHudBackground = true;
      public boolean coordinatesHud = false;
      /** Keystrokes: extra Sneak key row. */
      public boolean keystrokesShowSneak = false;
      /** Keystrokes rows that can each be hidden. */
      public boolean keystrokesShowWasd = true;
      public boolean keystrokesShowSpace = true;
      public boolean keystrokesShowMouse = true;
      public boolean keystrokesSmoothPress = false;
      /** Smooth Press release fade in ms; WASD keys as arrows. */
      public int keystrokesFadeMs = 80;
      public boolean keystrokesArrows = false;
      public int keystrokesGap = 2;
      /** An extra key in the bottom row (next to Sneak when both are on). */
      public KeystrokeExtra keystrokesExtraKey = KeystrokeExtra.NONE;
      /** Potion HUD: timer turns red and blinks in the last 10 seconds. */
      public boolean potionBlinkWhenEnding = true;
      /** Also show the matching Nether / Overworld position (x/8 or x*8). */
      public boolean coordsShowNetherConversion = false;
      public int coordinatesHudX = 5;
      public int coordinatesHudY = 200;
      public int coordinatesHudScalePercent = 100;
      public CoordinatesHudMode coordinatesHudMode = CoordinatesHudMode.DEFAULT;
      public boolean coordsShowChunk = true;
      public boolean coordsShowDirection = true;
      public boolean coordsShowBiome = true;
      public boolean coordsShowDimension = true;
      public boolean coordsShowDay = true;
      /** Biome name in the biome's grass colour; own colours for the X / Y / Z numbers. */
      public boolean coordsBiomeColor = false, coordsAxisColors = false;
      public int coordsXColor = 0xFF6B6B, coordsYColor = 0x6BFF8A, coordsZColor = 0x6BB5FF;
      public boolean potionHideAmbient = false;
      public boolean cpsShowMax = false;
      public boolean reachShowAverage = false;
      /** Reach number style: 2.88 / 2.88 blocks / 2.88 m; colour green-yellow-red by how close to max reach. */
      public ReachFormat reachFormat = ReachFormat.PLAIN;
      public boolean reachColorByDistance = true;
      /** Keep showing the last hit distance instead of clearing it after the display time. */
      public boolean reachKeepLast = false;
      public boolean armorHudWarnSound = false;
      /** Armor alert: warning beep volume 0-100 and how far the warning icon shakes (0 = still). */
      public int armorHudWarnVolume = 70;
      public int armorHudShake = 3;
      /** Potion Counter: one row per splash potion kind (PotionCounterFeature). */
      public boolean potionCounter = false;
      public int potionCounterX = -1;
      public int potionCounterY = -1;
      public int potionCounterScalePercent = 100;
      public boolean potionCounterUpgrades = false;
      public java.util.List<String> potionCounterHidden = new java.util.ArrayList<>();
      /** Item Counter (next to the hotbar). */
      public boolean itemCounter = false;
      public int itemCounterX = -1;
      public int itemCounterY = -1;
      public int itemCounterScalePercent = 100;
      public boolean itemCounterHorizontal = false;
      public boolean itemCounterSound = false;
      public boolean itemCounterAnchors = false;
      public boolean itemCounterGlowstone = false;
      public boolean itemCounterXpBottles = false;
      public boolean itemCounterWindCharges = false;
      public boolean itemCounterCobwebs = false;
      public boolean itemCounterArrows = false;
      public boolean itemCounterShowZero = false;
      public boolean itemCounterCooldowns = true;
      public int itemCounterLowAt = 2;
      public boolean itemCounterTotems = true;
      public boolean itemCounterCrystals = true;
      public boolean itemCounterObsidian = true;
      public boolean itemCounterGapples = true;
      public boolean itemCounterPearls = true;
      public boolean itemCounterPotions = true;
      /** Saturation HUD (gold outlines on the food bar). */
      public boolean saturationHud = false;
      public boolean saturationShowNumber = false;
      public boolean saturationShowExhaustion = true;
      public boolean saturationFoodPreview = true;
      public int saturationColor = 0xFFFFD633;
      public boolean saturationIgnoreAppleSkin = false;
      // HUD Tweaks (vanilla HUD): hotbar scale / raise, hotbar look, xp level colour, hide armor / air, hp numbers
      public boolean hudTweaks = false;
      public int hudHotbarScale = 100;
      public int hudHotbarRaise = 0;
      public int hudHotbarX = 0;
      public boolean hudSlimV1 = false;
      public int hudHotbarOpacity = 100;
      public boolean hudSelectionTint = false;
      public int hudSelectionColor = 0xFF5EC8FF;
      public boolean hudXpTextTint = false;
      public int hudXpTextColor = 0xFF80FF20;
      public boolean hudHideArmor = false;
      public boolean hudHideAir = false;
      public boolean hudHealthNumbers = false;
      public java.util.Map<String, TurtModConfig.HudPart> hudParts = new java.util.LinkedHashMap<>();
      public boolean hudSmoothSelection = false;
      public boolean hudNoHeartShake = false;
      public boolean hudNoHeartFlash = false;
      public boolean hudNoHungerShake = false;
      public boolean hudAutoHide = false;
      public boolean hudScrollDisable = false, hudScrollReverse = false, hudScrollNoWrap = false;
      // Tab Tweaks (player list)
      public boolean tabTweaks = false;
      public boolean tabPingNumbers = true;
      public boolean tabHidePing = false;
      public boolean tabHideHeads = false;
      public boolean tabSelfOnTop = true;
      public TabSort tabSort = TabSort.SERVER;
      public boolean tabHideHeader = false;
      public boolean tabHideFooter = false;
      public int tabMaxPlayers = 80;
      public int tabBgColor = 0x80000000;
      public int tabRowColor = 0x20FFFFFF;
      public int tabHeaderColor = 0x80000000, tabFooterColor = 0x80000000;
      public int tabScalePercent = 100, tabOffsetX = 0, tabOffsetY = 0;
      public boolean tabHideFakePing = true;
      public int[] tabPingColors = {0xFF55FF55, 0xFFB6FF55, 0xFFFFFF55, 0xFFFFC055, 0xFFFFAA00, 0xFFFF5555};
      public int hudAutoHideSeconds = 3;
      public boolean coordsShowBackground = true;
      // Per-HUD frame toggles, so individual HUDs can go frameless without dropping the global alpha.
      public boolean fpsPingShowBackground = true;
      public boolean reachShowBackground = true;
      public boolean sprintShowBackground = true;
      /** Sprint HUD: your own text per state (empty = default). */
      public String sprintTextSprinting = "", sprintTextIdle = "", sprintTextSneak = "", sprintTextSwim = "";
      public boolean pingInTab = false;
      public boolean pingTabAutoColor = true;
      public String pingTabFormat = "%dms";
      public int pingTabColor = -1;
      /** FPS HUD: add the "1% low" (FPS of the slowest frames, last 10 s). */
      public boolean fpsShowLows = false;
      /** Ping HUD: signal bars, and a short red flash when ping spikes. */
      public boolean pingBars = false, pingSpikeFlash = false;
      /** Ping HUD text, %d = the number (e.g. "%dms", "[%d]"). */
      public String pingHudFormat = "Ping %dms";
      /** Cooldowns: clock-style circle sweep instead of a draining shade. */
      public boolean cooldownsCircle = false;
      /** Enchantments listed above the item name when you switch items. */
      public boolean heldItemEnchants = false;
      /** "+12 Ender Pearl" toasts when items enter your inventory. */
      public boolean pickupToasts = false;
      /** Time left under vanilla's effect icons. */
      public boolean vanillaEffectTimers = false;
      /** Effect Timers module (time on the vanilla effect icons). */
      public boolean effectTimerLevel = true;
      public int effectTimerSizePercent = 60;
      public int effectTimerColor = 0xFFFFFFFF;
      public boolean effectTimerWarn = true;
      public boolean effectTimerBar = false;
      public boolean effectTimerInside = false;
      public boolean effectTimerHideAmbient = false, effectTimerBarTop = false, effectTimerBarOwnColor = false;
      public int effectTimerBarColor = 0x55FF55;
      /** Scroll long tooltips with the mouse wheel. */
      public boolean tooltipScroll = false;
      /** Numbers on damaged items in slots: 0 off, 1 uses left, 2 percent. */
      public int durabilityNumbers = 0;
      /** Coordinates HUD extra info lines (round 9). */
      public boolean coordsShowSpeed = false, coordsShowLight = false, coordsShowClock = false, coordsShowSession = false,
         coordsShowServer = false, coordsShowMemory = false;
      public boolean snapToGrid = false;
      public int gridSize = 16;
      /** HUD editor: anchors (enum names) the user locked so they can't be dragged/resized by accident. */
      public java.util.List<String> lockedHuds = new java.util.ArrayList<>();
      /** HUD editor groups: anchor enum name -> group id. Members move, nudge and get selected together. */
      public java.util.Map<String, String> hudGroups = new java.util.LinkedHashMap<>();
      /** HUD editor: the 3-step first-open tour was shown. */
      public boolean editorTourSeen = false;
      public boolean movableArmorHud = true;
      public int armorHudX = 67;
      public int armorHudY = 316;
      public boolean armorHudVertical = true;
      public boolean armorHudHotbarStyle = true;
      public boolean armorHudShowDurability = true;
      // When on, armour pieces at FULL durability show their number in the theme's Text colour instead of the
      // vanilla green bar-colour; damaged pieces still fade green→red so wear is still visible at a glance.
      public boolean armorHudFullDurabilityTextColor = true;
      public int armorHudScalePercent = 100;
      public ArmorHudStyle armorHudStyle = ArmorHudStyle.HOTBAR;
      public ArmorHudSide armorHudSide = ArmorHudSide.RIGHT;
      public ArmorHudDurabilityMode armorHudDurabilityMode = ArmorHudDurabilityMode.REMAINING;
      public boolean armorHudShowMainHand = false;
      public boolean armorHudShowOffhand = false;
      public boolean armorHudReserveOffhandSpace = true;
      /** Armor HUD: hide it while you wear no armor at all. */
      public boolean armorHudHideNoArmor = false;
      /** Armor HUD: leave out the slots of pieces you aren't wearing. */
      public boolean armorHudHideEmptySlots = true;
      public boolean armorHudWarnings = true;
      /** Armor HUD: boots first instead of helmet first. */
      public boolean armorHudReverse = false;
      /** Armor HUD: helmet + chestplate left of the hotbar, leggings + boots right of it (in a world; off by default). */
      public boolean armorHudSplit = false;
      /** Armor HUD extra slots: total arrows, free inventory slots. */
      public boolean armorHudArrowCount = false, armorHudFreeSlots = false;
      public boolean armorHudShowHelmet = true, armorHudShowChest = true, armorHudShowLegs = true, armorHudShowBoots = true;
      /** Extra px between armor pieces (not used by the one-piece Hotbar tray). */
      public int armorHudGap = 0;
      public int armorHudWarningThresholdPercent = 20;
      public boolean movablePotionHud = true;
      public int potionHudX = 640;
      public int potionHudY = 0;
      public int potionHudColumns = 1;
      public boolean potionHudHorizontal = false;   // false = vertical (stacked), true = single row
      public int potionGap = 0;
      public boolean potionShowFlags = true;
      public boolean potionTimerCompact = true;
      public PotionFrame potionFrame = PotionFrame.VANILLA_LOOK;
      public PotionLabelPos potionLevelPos = PotionLabelPos.TOP_RIGHT;
      public PotionLabelPos potionTimerPos = PotionLabelPos.BOTTOM_LEFT;
      public int potionLabelScale = 70;
      public int potionLabelColor = 0xBBFFFFFF;
      public boolean potionLabelShadow = true;
      public boolean potionLabelBackground = false;
      public int potionWarnSeconds = 20;
      public int potionWarnColor = 0xFFFF0000;
      public boolean potionBeaconTimers = false;
      public PotionBarColor potionBarColorMode = PotionBarColor.EFFECT;
      public PotionBarDirection potionBarDirection = PotionBarDirection.LEFT_TO_RIGHT;
      public boolean potionTimerClock = false;   // true = "1:30" (m:ss) instead of "1m"/"30"
      public boolean hideVanillaPotionHud = true;
      public PotionSortMode potionSortMode;
      public PotionHudStyle potionHudStyle;
      public int potionHudScalePercent;
      public boolean minimalFpsPingOverlay;   // FPS HUD (Lunar-style: FPS is its own movable HUD)
      public boolean pingHudEnabled;          // Ping HUD — a SEPARATE, independently-placeable HUD
      public int pingHudX;
      public int pingHudY;
      public int pingHudScalePercent;
      public boolean fpsColorCoded;
      public int minimalOverlayX;
      public int minimalOverlayY;
      public int overlayScalePercent;
      public boolean cleanF3Mode;
      public boolean cleanF3ShowFpsPing;
      public boolean cleanF3ShowPosition;
      public boolean cleanF3ShowFacing;
      public boolean cleanF3ShowBiome;
      public boolean cleanF3ShowLookingAt;
      public boolean cleanF3ShowLight;
      public boolean cleanF3ShowBlock = true;   // block coords line (split from XYZ so each is independent)
      public boolean cleanF3ShowChunk;
      public boolean cleanF3ShowBackground;
      public int cleanF3BackgroundAlpha = 111;
      public boolean cleanF3Shadow = true;
      public boolean cleanF3Animate = true;
      /** Clean F3: group lines into sections with small headers (BetterF3 modules idea). */
      public boolean cleanF3Sections = true;
      /** Clean F3: show every vanilla F3 line (BetterF3 style) instead of the short TurtMod list. */
      public boolean cleanF3AllLines = true;
      public boolean cleanF3ShowSpeed;
      public boolean cleanF3ShowDayTime;
      public boolean cleanF3ShowMemory;
      public boolean cleanF3ShowHeldItem;
      public boolean cleanF3ShowDimension;
      public boolean cleanF3ShowFpsExtremes;
      // Vanilla-style right-hand column (Java / memory / CPU / display / what you are looking at).
      public boolean cleanF3RightColumn = true;
      // Use the HUD theme's accent/text colours for F3 instead of the custom cleanF3 colours.
      public boolean cleanF3ThemeColors = true;
      // BetterF3-style two-tone colouring + the line order (list of line keys, see DebugHudMixin).
      public int cleanF3LabelColor = 0xFF7FE08A;
      public int cleanF3ValueColor = 0xFFE6E6E6;
      public java.util.List<String> cleanF3Order;
      public int cleanF3X;
      public int cleanF3Y;
      public int cleanF3ScalePercent;

      // Chat Tweaks: keep more chat history than vanilla's 100-message cap.
      public boolean chatTweaksEnabled = true;
      public boolean chatKeepOnLeave = false;
      /** Chat Tweaks: save chat lines + sent-message history per account/server and bring them back on join. */
      public boolean chatSaveHistory = false;
      /** Chat Tweaks: Ctrl + click a message to copy it. */
      public boolean chatCopy = true;
      /** Hover a chat message: Copy / Image / Link chips. */
      public boolean chatHoverButtons = true;
      /** Chat stays hidden until you open it (T / /), new messages included. */
      public boolean chatOnlyWhenOpen = false;
      /** Chat tabs (All / Players / Server) + "Copy as image" chips above the chat box. */
      public boolean chatTabs = false;
      /** Auto HUD: TurtMod HUDs fade while nothing happens. */
      public boolean autoHud = false;
      public int autoHudSeconds = 5, autoHudIdlePercent = 25;
      /** Player heads in front of player messages; smooth chat (new lines slide in). */
      public boolean chatHeads = false, chatSmooth = false;
      /** Image preview when hovering an image link (downloads it) or a screenshot line; any host or known image hosts only. */
      public boolean chatImagePreview = false, chatImageAnyHost = false;
      public int chatHistoryLength = 250;

      /** Fills in Clean F3 fields that GSON left unset (older configs) so colours/order are valid. */
      public void ensureCleanF3() {
         if (this.cleanF3Order == null || this.cleanF3Order.isEmpty()) {
            this.cleanF3Order = defaultCleanF3Order();
         }
         if ((this.cleanF3LabelColor & 0xFF000000) == 0) {
            this.cleanF3LabelColor = 0xFF7FE08A;
         }
         if ((this.cleanF3ValueColor & 0xFF000000) == 0) {
            this.cleanF3ValueColor = 0xFFE6E6E6;
         }
      }

      /** Canonical default order of Clean F3 line keys. */
      public static java.util.List<String> defaultCleanF3Order() {
         return new java.util.ArrayList<>(java.util.List.of(
            "fps", "pos", "block", "chunk", "light", "facing", "speed",
            "biome", "dim", "daytime", "held", "mem", "look"));
      }
      public boolean customHitboxes;
      public boolean hitboxPlayers;
      public boolean hitboxHostile;
      public boolean hitboxPassive;
      public boolean hitboxOthers;
      public boolean hitboxSelf;
      public int hitboxMaxDistance;
      public int hitboxColor;
      public boolean hitboxChangeTargetColor;
      public int hitboxTargetColor;
      public boolean hitboxHurtColorEnabled;
      public int hitboxHurtColor;
      public boolean hitboxHideFireworks;
      public boolean hitboxInRangeOn = false;
      public int hitboxInRangeColor = 0xFF55FF55;
      // Reveal an invisible player's hitbox ONLY while they wear armour (armored-invisible reveal).
      public boolean hitboxShowInvisible = false;
      /** Hitbox line width in tenths of a pixel (25 = vanilla 2.5). */
      public int hitboxLineWidth = 25;
      public int hitboxCornerPercent = 0;
      public int hitboxTaperPercent = 100;
      /** Round 12: far hitboxes fade out (from 30% of the max distance). */
      public boolean hitboxDistanceFade = false;
      /** Hitboxes "Gradient" mode (round 9): TurtMod draws its own hitboxes with gradients instead of recolouring vanilla's. */
      public boolean hitboxGradientMode = false;
      public boolean hitboxAlwaysShow = false;
      public int hitboxFillAlpha = 0;
      /** Fill opacity per hitbox state (-1 = same as Fill Opacity, 0 = no fill). */
      public int hitboxFillHurt = -1, hitboxFillTarget = -1, hitboxFillInRange = -1;
      public boolean hitboxEyeLine = true;
      /** Look vector length in tenths of a block (0 = off). */
      public int hitboxLookLength = 20;
      public boolean hitboxWeaponOnly = false;
      public boolean cleanDebugHitboxes = false;
      // User-picked per-entity hitbox colours: entity-type id (e.g. "minecraft:zombie") -> ARGB colour.
      // Any entity in this map draws its hitbox in the chosen colour instead of the default one.
      public final java.util.Map<String, Integer> hitboxEntityColors = new java.util.LinkedHashMap<>();
      public int totemHudX;
      public int totemHudY;
      public int totemPopLineX = -1, totemPopLineY = -1, totemPopLineScalePercent = 100;
      // Bow Boost Trainer (coaching only: never presses, aims or releases anything)
      public boolean bowBoostTrainer = false, bowBoostCrosshairGuide = true, bowBoostGrades = true, bowBoostStats = false, bowBoostSound = true;
      public int bowBoostHudX = -1, bowBoostHudY = -1, bowBoostHudScalePercent = 100;
      // Media Player (what's playing on your PC, any app; Windows helper, no network)
      public boolean mediaPlayer = false, mediaShowArt = true, mediaShowProgress = true, mediaHideIdle = true;
      public int mediaHudX = -1, mediaHudY = -1, mediaHudScalePercent = 100;
      public MediaStyle mediaStyle = MediaStyle.CARD;
      /** Media: app name after the artist; apps to ignore (comma separated, e.g. "chrome, edge"). */
      public boolean mediaShowApp = false;
      public String mediaIgnoreApps = "";
      // Lyrics (Media Player): one clean line, LRCLIB lookup
      public boolean mediaLyrics = true, mediaLyricsNext = true, mediaLyricsBg = true;
      public LyricsStyle lyricsStyle = LyricsStyle.BAR;
      /** Lyrics: highlight in the album cover's colour instead of the theme accent; Bar capsule under the sung word; progress line. */
      public boolean lyricsCoverHighlight = false, lyricsCapsule = true, lyricsProgress = true;
      /** Lyrics Bar: the round ♪ badge on both ends (balanced), only the left end, or none. */
      public LyricsIcon lyricsIcon = LyricsIcon.BOTH;
      // Combat Info (fall meter / target distance / spear charge) and Cooldowns HUD
      public boolean combatInfo = false, combatFallMeter = true, combatTargetDistance = true, combatSpear = true;
      /** Combat Info: combo counter and session stats (server-confirmed hits only). */
      public boolean combatCombo = false, combatStats = false;
      /** Combat Info: estimated mace hit on the target under your crosshair, "POP" when it beats their health. */
      public boolean combatMaceEstimate = false;
      /** Screenshot Tools: F1 hides the HUD but keeps your hand. */
      public boolean f1KeepHand = false;
      /** Coordinates: server TPS line. */
      public boolean coordsShowTps = false;
      /** Coordinates: a compass strip (N . . NE . . E). */
      public boolean coordsShowCompass = false;
      public int combatInfoX = -1, combatInfoY = -1, combatInfoScalePercent = 100;
      public boolean cooldownsHud = false;
      public int cooldownsX = -1, cooldownsY = -1, cooldownsScalePercent = 100;
      public int lyricsHudX = -1, lyricsHudY = -1, lyricsScalePercent = 100;
      // Slot Lock (own module since round 7)
      public int inventoryGuiScale = 0;   // HUD & Screen Tweaks: 0 = same as the game, 1-4 = own size for inventories
      public boolean potionTimeBar = true;          // Potion HUD: thin time-left bar on each effect icon
      public boolean inventoryHudHideEmpty = true;  // Inventory HUD: nothing to show when the inventory is empty
      public boolean saturationFoodTooltip = true;  // Saturation: hunger + saturation in food tooltips
      public boolean slotLockEnabled = false, slotLockAltClick = true, slotLockHotbarIcon = true, slotLockSound = true, slotLockV1 = false;
      public int totemHudScalePercent;
      public int potionThrowHudX;
      public int potionThrowHudY;
      public int potionThrowHudScalePercent;
      public boolean reachDisplay;
      public int reachHudX;
      public int reachHudY;
      public int reachHudScalePercent;
      public boolean reachShowTypeTag;
      public boolean reachShowEntityName;
      public boolean reachTrackNearestPlayer;
      public int reachMaxSearchDistance;
      public int reachDecimals;
      public int reachDisplayTicks;
      public boolean toggleSprintHud;
      public int toggleSprintHudX;
      public int toggleSprintHudY;
      public int toggleSprintHudScalePercent;
      public SprintDisplayStyle sprintDisplayStyle = SprintDisplayStyle.VERBOSE;
      public boolean sprintShowSneaking = true;
      public boolean sprintShowSwimming = true;
      public boolean keystrokesHud;
      public boolean keystrokesShowCps;
      public int keystrokesHudX;
      public int keystrokesHudY;
      public int keystrokesHudScalePercent;
      public boolean keystrokesUsePressedColor = true;
      public int keystrokesPressedColor = -7815081;
      public int keystrokesPressedTextColor = -1;
      public boolean cpsCounterHud;
      public int cpsCounterX;
      public int cpsCounterY;
      public int cpsCounterScalePercent;
      public boolean cpsShowBoth;
      public boolean cpsShowRightClick;
      public boolean cpsShowBackground;
      public boolean cpsRainbow;
      public int globalHudScalePercent;
      public int globalHudOpacityPercent;

      public Hud() {
         this.coordinatesHud = false;
         this.coordinatesHudX = 267;
         this.coordinatesHudY = 302;
         this.coordinatesHudScalePercent = 100;
         this.coordinatesHudMode = TurtModConfig.CoordinatesHudMode.COMPACT;
         this.coordsShowChunk = true;
         this.coordsShowDirection = true;
         this.coordsShowBiome = true;
         this.coordsShowDimension = true;
         this.coordsShowDay = true;
         this.coordsShowBackground = true;
         this.potionSortMode = TurtModConfig.PotionSortMode.DURATION_DESC;
         this.potionHudStyle = TurtModConfig.PotionHudStyle.ICONS_ONLY;
         this.potionHudScalePercent = 100;
         this.minimalFpsPingOverlay = true;
         this.pingHudEnabled = true;
         this.pingHudX = 0;
         this.pingHudY = 366;
         this.pingHudScalePercent = 100;
         this.fpsColorCoded = false;
         this.minimalOverlayX = 0;
         this.minimalOverlayY = 352;
         this.overlayScalePercent = 100;
         this.cleanF3Mode = false;
         this.cleanF3ShowFpsPing = true;
         this.cleanF3ShowPosition = true;
         this.cleanF3ShowFacing = true;
         this.cleanF3ShowBiome = true;
         this.cleanF3ShowLookingAt = true;
         this.cleanF3ShowLight = true;
         this.cleanF3ShowChunk = true;
         this.cleanF3ShowBackground = true;
         this.cleanF3ShowSpeed = false;
         this.cleanF3ShowDayTime = false;
         this.cleanF3ShowMemory = false;
         this.cleanF3ShowHeldItem = false;
         this.cleanF3ShowDimension = false;
         this.cleanF3ShowFpsExtremes = false;
         this.cleanF3LabelColor = 0xFF7FE08A;
         this.cleanF3ValueColor = 0xFFE6E6E6;
         this.cleanF3Order = defaultCleanF3Order();
         this.cleanF3X = 0;
         this.cleanF3Y = 25;
         this.cleanF3ScalePercent = 100;
         this.customHitboxes = true;
         this.hitboxPlayers = true;
         this.hitboxHostile = true;
         this.hitboxPassive = true;
         this.hitboxOthers = true;
         this.hitboxSelf = true;
         this.hitboxMaxDistance = 158;
         this.hitboxColor = -1;
         this.hitboxChangeTargetColor = true;
         this.hitboxTargetColor = -43691;
         this.hitboxHurtColorEnabled = true;
         this.hitboxHurtColor = -10158080;
         this.hitboxHideFireworks = true;
         this.cleanDebugHitboxes = true;
         this.totemHudX = -1;
         this.totemHudY = -1;
         this.totemHudScalePercent = 100;
         this.potionThrowHudX = 505;
         this.potionThrowHudY = 190;
         this.potionThrowHudScalePercent = 100;
         this.reachDisplay = false;
         this.reachHudX = 0;
         this.reachHudY = 182;
         this.reachHudScalePercent = 100;
         this.reachShowTypeTag = true;
         this.reachShowEntityName = true;
         this.reachTrackNearestPlayer = false;
         this.reachMaxSearchDistance = 50;
         this.reachDecimals = 2;
         this.reachDisplayTicks = 60;
         this.toggleSprintHud = false;
         this.toggleSprintHudX = 0;
         this.toggleSprintHudY = 0;
         this.toggleSprintHudScalePercent = 100;
         this.keystrokesHud = false;
         this.keystrokesShowCps = false;
         this.keystrokesHudX = 582;
         this.keystrokesHudY = 171;
         this.keystrokesHudScalePercent = 100;
         this.cpsCounterHud = false;
         this.cpsCounterX = 597;
         this.cpsCounterY = 249;
         this.cpsCounterScalePercent = 100;
         this.cpsShowBoth = true;
         this.cpsShowRightClick = false;
         this.cpsShowBackground = true;
         this.cpsRainbow = false;
         this.globalHudScalePercent = 100;
         this.globalHudOpacityPercent = 100;
      }
   }

   public static final class CustomTheme {
      // Clean, Lunar-style look: the user-facing theme is just background (colour + opacity), text colour,
      // accent colour, and a text shadow. Everything below marked "removed" is no longer user-facing and is
      // hard-forced to a clean value by forceCleanTheme() so old configs can't keep the HUD cluttered.
      public int hudBackgroundColor = 0xFF14181F;
      public int hudBackgroundAlpha = 170;
      public int hudTextColor = -1;
      public int hudAccentColor = -11296965;
      /** Use the playing song cover colour as the HUD accent (falls back to the accent colour). */
      public boolean accentFromAlbum = false;
      public boolean enableShadows = true;
      /** HUD box corner roundness (0 = square). */
      public int hudRoundness = 3;
      /** Thin clean edge around HUD boxes; its colour can be a gradient (GradientKeys.HUD_EDGE). */
      public boolean hudEdge = false;
      public int hudEdgeColor = 0xFFFFFFFF;
      public int hudEdgeAlpha = 90;
      /** Edge width in half GUI pixels (1 = thin hairline, 4 = 2px). */
      public int hudEdgeThickness = 2;
      // ── removed from the UI (kept for code refs, forced clean) ──
      public int hudBorderColor = 0xFFFFFFFF;
      public int hudBorderThickness = 0;
      public boolean hudShowBorders = false;
      public boolean slotOutlines = false;
      public boolean hudTextBold = false;
      public int cornerRadius = 3;
      public boolean hudGlass = false;
      public boolean hudAccentBar = false;
      public int themeAlphaPercent = 100;

      /** Force the removed decorative options to their clean values so pre-revamp configs load clean. */
      public void forceCleanTheme() {
         this.hudShowBorders = false;
         this.slotOutlines = false;
         this.hudGlass = false;
         this.hudAccentBar = false;
         this.hudTextBold = false;
         this.hudBorderThickness = 0;
         this.themeAlphaPercent = 100;
         this.cornerRadius = 3;
      }
   }

   public static final class DiscordRpc {
      public boolean enabled = false;
      /** In-world text lines; empty = default. {server} / {world}, {version}, {name}. */
      public String customDetails = "", customState = "";
      public boolean showUsername = false;
      public boolean showServerName = false;
      public boolean showDimension = false;
   }

   public static enum ZoomTransition {
      SMOOTH,
      LINEAR,
      SNAPPY
   }

   public static enum PopReset {
      PER_LIFE,
      UNTIL_I_DIE,
      MANUAL;
   }

   public static enum LyricsIcon { BOTH, LEFT, OFF }

   public static enum ReachFormat { PLAIN, BLOCKS, METRES }

   public static enum LyricsStyle {
      /** A capsule under the boss bars (old "Line" saves load as this). */
      @com.google.gson.annotations.SerializedName(value = "BAR", alternate = {"LINE"}) BAR,
      STAGE,
      /** A small card on the side (old "Compact" saves load as this). */
      @com.google.gson.annotations.SerializedName(value = "SIDE", alternate = {"COMPACT"}) SIDE;
   }

   /** Old Animations preset row. Picking 1.7 / 1.8 / Vanilla fills every option; changing one option makes it Custom. */
   public static enum OldAnimPreset {
      V1_7("1.7"), V1_8("1.8"), VANILLA("Vanilla"), CUSTOM("Custom");

      private final String label;

      OldAnimPreset(String label) {
         this.label = label;
      }

      @Override
      public String toString() {
         return this.label;
      }
   }

   /** Which game version an Old Animations option copies. */
   public static enum OldVersion {
      V1_7("1.7"), V1_8("1.8"), VANILLA("Vanilla");

      private final String label;

      OldVersion(String label) {
         this.label = label;
      }

      @Override
      public String toString() {
         return this.label;
      }
   }

   public static enum HurtCamMode {
      VANILLA,
      OLD_NON_DIRECTIONAL,
      OFF;

      // $FF: synthetic method
      private static HurtCamMode[] $values() {
         return new HurtCamMode[]{VANILLA, OLD_NON_DIRECTIONAL, OFF};
      }
   }

   /** A server you joined recently (title screen quick join). */
   public static class RecentServer {
      public String name = "";
      public String address = "";
      public long time;

      public RecentServer() {
      }

      public RecentServer(String name, String address, long time) {
         this.name = name;
         this.address = address;
         this.time = time;
      }
   }

   /** One line of a command-key macro: text to send (or "/cmd") plus a delay (in ticks) before it. */
   public static class CmdMsg {
      public String text = "";
      public int delay = 0;

      public CmdMsg() {
      }

      public CmdMsg(String text, int delay) {
         this.text = text;
         this.delay = delay;
      }
   }

   /** A bindable command-key macro: an ordered list of messages, a fire mode, and a send/type flag. */
   public static class CommandKey {
      public java.util.List<CmdMsg> messages = new java.util.ArrayList<>();
      // SEND = fire all messages once (honouring delays); CYCLE = each press fires the next message;
      // REPEAT = keep firing the whole sequence on a loop until the key is pressed again.
      public String mode = "SEND";
      // When true, the (first) message is typed into the chat box instead of being sent immediately.
      public boolean typeInChat = false;
      /** Per-macro on/off and an optional name shown on its card (round 10). */
      public boolean enabled = true;
      public String name = "";
   }

   public static enum PotionSortMode {
      DURATION_DESC,
      DURATION_ASC,
      AMPLIFIER_DESC,
      AMPLIFIER_ASC,
      NAME_ASC,
      NAME_DESC;

      // $FF: synthetic method
      private static PotionSortMode[] $values() {
         return new PotionSortMode[]{DURATION_DESC, DURATION_ASC, AMPLIFIER_DESC, AMPLIFIER_ASC, NAME_ASC, NAME_DESC};
      }
   }

   public static enum PotionHudStyle {
      FULL,
      ICONS_ONLY,
      COMPACT,
      /** Exactly like the effect panels next to the vanilla inventory. */
      INVENTORY,
      /** Icon tile + timer pill per effect. */
      CARDS,
      /** Small icon tile + draining duration bar. */
      CARDS_MINI,
      /** Vanilla effect frame + icon with Effect-Timer-Plus labels (small level + timer on the frame). */
      VANILLA,
      /** Vanilla effect frame + icon with Status-Effect-Timer text (time centred low, level top-right). */
      VANILLA_CLASSIC;

      // $FF: synthetic method
      private static PotionHudStyle[] $values() {
         return new PotionHudStyle[]{FULL, ICONS_ONLY, COMPACT, INVENTORY, CARDS, CARDS_MINI, VANILLA, VANILLA_CLASSIC};
      }
   }

   public static enum TotemLabelStyle {
      TOTEMS,
      TOTEM,
      ICON;

      // $FF: synthetic method
      private static TotemLabelStyle[] $values() {
         return new TotemLabelStyle[]{TOTEMS, TOTEM, ICON};
      }
   }

   public static enum PlayerHealthIndicatorStyle {
      HOTBAR,
      COMPACT,
      NUMBER,
      SPRITE;

      // $FF: synthetic method
      private static PlayerHealthIndicatorStyle[] $values() {
         return new PlayerHealthIndicatorStyle[]{HOTBAR, COMPACT, NUMBER, SPRITE};
      }
   }

   public static enum ArmorHudStyle {
      CLASSIC,
      HOTBAR,
      MINIMAL;
   }

   // Durability-text placement. LEFT/RIGHT apply to the VERTICAL layout (text beside the column);
   // TOP/BOTTOM apply to the HORIZONTAL layout (text above/below the row). Each layout falls back
   // to its natural default if given a position that doesn't fit it.
   /** Where a label sits on the 24x24 effect frame (order matters: renderer uses ordinal). */
   public static enum PotionLabelPos { TOP_LEFT, TOP, TOP_RIGHT, RIGHT, BOTTOM_RIGHT, BOTTOM, BOTTOM_LEFT, LEFT, OFF }

   /** Effect frame source: our drawn copy (immune to packs that blank it), the pack's sprite, or none. */
   public static enum PotionFrame { VANILLA_LOOK, RESOURCE_PACK, NONE }

   public static enum PotionBarColor { EFFECT, CATEGORY, TIME_LEFT }

   public static enum PotionBarDirection { LEFT_TO_RIGHT, RIGHT_TO_LEFT, BOTTOM_TO_TOP, TOP_TO_BOTTOM }

   /** Riding: when the jump bar replaces the XP bar. */
   /** Media Player looks: cover + two lines (CARD), one-line pill (COMPACT), big cover on top (COVER), text only (MINIMAL). */
   public static enum MediaStyle { CARD, COMPACT, COVER, MINIMAL }

   public static enum MountJumpBar { AUTO, ALWAYS_JUMP, ALWAYS_XP }

   public static enum ArmorHudSide {
      LEFT,
      RIGHT,
      TOP,
      BOTTOM;
   }

   public static enum MenuBackgroundSource {
      FOLDER,
      SCREENSHOTS,
      BOTH;
   }

   public static enum ArmorHudDurabilityMode {
      OFF,
      REMAINING,
      PERCENT,
      DAMAGE,
      /** "remaining/max", e.g. 212/363. */
      FRACTION;
   }

   public static enum CoordinatesHudMode {
      DEFAULT,
      COMPACT,
      LINE;
   }

   /** Which screen corner the post-screenshot preview animates into. */
   public static enum ScreenshotCorner {
      BOTTOM_RIGHT,
      BOTTOM_LEFT,
      TOP_RIGHT,
      TOP_LEFT;
   }

   // Sprint-display text style (ported from toggle-sprint-display). VERBOSE = "Sprint Held/Toggled",
   // SHORT = "Sprinting", ICON = emoji glyphs merged onto one line.
   public static enum KeystrokeExtra {
      NONE, SPRINT, DROP, INVENTORY, SWAP_HANDS, PICK_BLOCK, PLAYER_LIST, PERSPECTIVE
   }

   public static enum BackgroundReloadStyle {
      BAR, TEXT, NONE
   }

   public static enum GlintPattern {
      SOLID,
      TWO_COLOURS,
      RAINBOW;
   }

   public static enum OutlineDepth {
      NORMAL,
      THROUGH_WALLS,
      HIDDEN_ONLY;
   }

   public static enum FillFaces {
      ALL,
      TOUCHING_AIR,
      LOOKED_AT;
   }

   public static enum TabSort {
      SERVER,
      NAME,
      PING;
   }

   public static enum SprintDisplayStyle {
      VERBOSE,
      SHORT,
      ICON;
   }

   public static enum PingTextPosition {
      LEFT,
      RIGHT;
   }

   public enum WorldWeather {
      REAL,
      CLEAR,
      RAIN,
      THUNDER
   }

   public enum XpOrbColorMode {
      VANILLA,
      ONE_COLOR,
      PULSE,
      RAINBOW
   }

   public enum TotemColorMode {
      ONE_COLOR,
      TWO_COLORS,
      RAINBOW
   }

   public static final class Misc {
      /** Emoji Type: ":code:" becomes a symbol while typing; ":" + letters lists them in chat. */
      public boolean emojiType = true;
      /** Built-in emoji packs on/off (your own emoji.txt codes always work). */
      public boolean emojiSymbols = true, emojiFaces = true, emojiKaomoji = true;
      /** Calculator: /calc in chat (chat/Calculator). */
      public boolean calculator = true;
      /** Background Reload: F3+T / pack changes run behind the game (BackgroundReloadMixins). */
      public boolean backgroundReload = false;
      public BackgroundReloadStyle backgroundReloadStyle = BackgroundReloadStyle.BAR;
      public int backgroundReloadFadeMs = 400;
      public java.util.Map<String, String> calcFunctions = new java.util.LinkedHashMap<>();
      public boolean enabled = true;
      // Keybinds: module toggle keys (module.<kind> -> "k:72:2" = key code 72 + Ctrl) and the Shift/Ctrl/Alt
      // modifier of each vanilla-registered TurtMod key (translation key -> bitmask: 1 shift, 2 ctrl, 4 alt).
      public java.util.Map<String, String> moduleKeys = new java.util.HashMap<>();
      public java.util.Map<String, Integer> keyMods = new java.util.HashMap<>();
      public java.util.Map<String, String> kitKeys = new java.util.HashMap<>();   // kit name -> combo
      public boolean keysMigratedR4 = false;   // one-time: move "Open Menu" off C when it clashes with Zoom
      // Lets the F3+F4 gamemode switcher work without the local op-permission gate (sends a
      // /gamemode command). Server still decides — works in singleplayer / where you have perms.
      public boolean noOpGamemodeSwitcher = false;
      public final DiscordRpc discordRpc = new DiscordRpc();
      // Utility features (ported from fireclient / command-key mods).
      public boolean deathCoords = true;
      public boolean deathCompass = true;
      // Sprint Display extras: keep toggle sprint (and sneak) after respawn / dimension change, no double-tap W,
      // stop sneaking when you start flying, faster creative flight while sprinting (singleplayer only).
      public boolean sprintFix = false;
      public boolean sprintFixSneak = true;
      public boolean sprintNoDoubleTap = false;
      public boolean sprintUnsneakFlying = false;
      public int sprintFlyBoost = 100;
      // Module master switches: when false the whole module does nothing (incl. the per-id lists).
      public boolean hideParticlesEnabled = true;
      public boolean muteSoundsEnabled = true;
      public int muteVolumePercent = 0;   // 0 = silent, else listed sounds play at this % volume
      public boolean hideParticles = false;
      // Particle Recolor (Particle Tweaks page): chosen particle types get one colour, two colours or rainbow.
      public boolean particleRecolor = false;
      public java.util.List<String> particleRecolorIds = new java.util.ArrayList<>(java.util.List.of(
         "minecraft:crit", "minecraft:enchanted_hit", "minecraft:damage_indicator", "minecraft:sweep_attack"));
      public TurtModConfig.TotemColorMode particleRecolorMode = TurtModConfig.TotemColorMode.ONE_COLOR;
      public int particleRecolorColor1 = 0xFF55E0FF;
      public int particleRecolorColor2 = 0xFFFF55D4;
      public boolean particlesFast = false;      // don't hide — just shorten particle lifetime (quick fade)
      public int particleLifePercent = 25;       // % of a particle's normal lifetime when Fast Particles is on
      /** Keep only this % of new particles (100 = all). */
      public int particleKeepPercent = 100;
      public boolean muteAnvil = false;
      public boolean muteNoteBlocks = false;
      public boolean muteTotemPop = false;
      public boolean muteXpOrb = false;
      // Clear View: a cleaner first-person look. Hides YOUR OWN potion swirls (first person only) and
      // trims/hides the eating "crumbs". Others / third-person are unaffected.
      public boolean clearViewEnabled = true;
      public boolean clearViewHidePotionParticles = true;
      public boolean clearViewReduceEatingParticles = true;
      public boolean clearViewHideEatingParticles = false;
      // Hide combat crit sparkles. Note: crit/enchanted_hit particles are spawned server-side and arrive as
      // packets, so the client can't tell "your" crit from another player's — these hide the particle TYPE.
      public boolean clearViewHideCritParticles = false;
      public int particleSizePercent = 100;
      /** Crit / sharpness / damage-indicator particles spawn this many times (1 = normal). */
      public int hitParticleMultiplier = 1;   // Particle Tweaks: size of every particle
      public boolean clearViewHideEnchantHitParticles = false;
      public int critMultiplier = 1;
      public boolean critAlways = false;
      public boolean commandKeysEnabled = true;
      // Legacy: one command/message per slot (migrated into commandKeyMacros on load; kept for
      // backwards compatibility so old configs don't get wiped). "/" prefix = command, else chat.
      public String[] commandKeys = new String[]{"", "", "", "", ""};
      // Rich macros: each bindable slot can fire a sequence of messages with per-message delays,
      // in one of several modes. Populated by ensureCommandKeys() (migrates legacy commandKeys).
      public CommandKey[] commandKeyMacros;

      /** Ensures commandKeyMacros has one entry per slot and migrates any legacy single-string slot. */
      public void ensureCommandKeys() {
         int slots = com.turtmod.hud.CommandKeysFeature.SLOTS;
         if (this.commandKeyMacros == null) {
            this.commandKeyMacros = new CommandKey[slots];
         } else if (this.commandKeyMacros.length < slots) {
            CommandKey[] grown = new CommandKey[slots];
            System.arraycopy(this.commandKeyMacros, 0, grown, 0, this.commandKeyMacros.length);
            this.commandKeyMacros = grown;
         }
         for (int i = 0; i < slots; i++) {
            if (this.commandKeyMacros[i] == null) {
               this.commandKeyMacros[i] = new CommandKey();
            }
            CommandKey key = this.commandKeyMacros[i];
            if (key.messages == null) {
               key.messages = new java.util.ArrayList<>();
            }
            if (key.mode == null) {
               key.mode = "SEND";
            }
            // Migrate a legacy single-string slot into the first message.
            if (key.messages.isEmpty() && this.commandKeys != null && i < this.commandKeys.length
                  && this.commandKeys[i] != null && !this.commandKeys[i].trim().isEmpty()) {
               CmdMsg m = new CmdMsg();
               m.text = this.commandKeys[i].trim();
               key.messages.add(m);
            }
         }
      }
      // Per-id granular lists (managed via /turtmod particle|sound commands). hideParticles above is
      // the "hide everything" master switch; these hide/mute only the listed registry ids.
      public java.util.List<String> hiddenParticleIds = new java.util.ArrayList<>();
      public java.util.List<String> mutedSoundIds = new java.util.ArrayList<>();
      // Module display names the user pinned; they float to a "★ Pinned" group at the top of the grid.
      public java.util.List<String> pinnedModules = new java.util.ArrayList<>();
      /** Reduced Motion: no sliding / bouncing in TurtMod's UI (menus, editor, toasts), only quick fades. */
      public boolean reducedMotion = false;
      /** Shell UI accent colour (RGB), General › Appearance. Every TurtMod menu follows it. */
      public int shellAccent = 0x36C46A;
      /** Menu look = Tokens.Theme ordinal: 0 Dark (default), 1 Light, 2 Glass. */
      public int uiTheme = 0;
      /** One-time move from the old five themes to Dark / Light / Glass (Dec 2026 redesign). */
      public boolean themesV3 = false;
      /** One-time switch of existing configs to the See-Through theme + see-through live preview (Dec 2026). */
      public boolean seeThroughDefaultSet = false;
      /** Home: the first-visit card ("prefer the vanilla menu?") was answered. */
      public boolean homeIntroSeen = false;
      /** The 4-step Home tour shown once after setup. */
      public boolean homeTourSeen = false;
      /** Play: tile size (0 = list, 1 = medium, 2 = large). */
      public int playDensity = 1;
      /** TurtMod Worlds browser instead of vanilla's world list. */
      public boolean shellWorlds = true;
      /** Live preview style on hand / world module pages: false = the menu steps away for 2 s after a change, true = the menu stays see-through. */
      public boolean livePreviewSeeThrough = true;
      /** World thumbnails (saves/<world>/turtmod_thumb.png) for Worlds and Home. */
      public boolean worldThumbs = true;
      /** Round 12: server pictures (config/turtmod/server-pictures/<server>.png, world-only, never uploaded). */
      public boolean serverPictures = true;
      /** Round 12 server packs: keep them loaded after leaving (rejoining the same server = no download, no reload). */
      public boolean serverPacksKeep = true;
      /** Server packs can be moved / turned off in the pack screen. */
      public boolean serverPacksUnlock = false;
      /** Opt-in: never download server packs; the server is told the pack was loaded. Some servers still kick. */
      public boolean serverPacksSkip = false;
      /** First-run: the menu tour was shown / the "press Right Shift" welcome line was shown. */
      public boolean menuTourSeen = false, welcomeShown = false;
      /** TurtMod menus draw at their own pixel scale (1080p = 2 screen px per menu px); this nudges it: -1 smaller, 0 normal, +1 larger. */
      public int menuSize = 0;
      /** The first-launch setup (look, screens, a few modules, keys) was finished or skipped. */
      public boolean setupDone = false;
      /** Vanilla "Reduce FPS" set to Minimized once (was: AFK caps FPS while you stand still). */
      public boolean reduceFpsDefaulted = false;
      public boolean vanillaPauseDefaulted = false;
      /** Menu style: 0 = Pixel (pixel font, square corners, no shadows), 1 = Smooth (smooth font, rounded, soft shadows). */
      public int uiStyle = 0;
      /** Utility (round 9): Reconnect button + auto-reconnect seconds (0 = off), title-screen "last server" button, FPS caps (0 = off). */
      public boolean reconnectButton = true;
      public int autoReconnectSeconds = 0;
      /** Auto reconnect waits longer after each failed try; text or /command sent after a reconnect. */
      public boolean autoReconnectBackoff = true;
      public String reconnectCommand = "";
      public boolean lastServerButton = true;
      /** Search box on the multiplayer screen. */
      public boolean serverSearch = true;
      /** Server list cards + favourite stars (favourites = saved addresses, kept at the top). */
      public boolean serverCards = true;
      /** TurtMod server browser (cards grid, hero card, favourites) instead of vanilla's multiplayer screen. */
      public boolean turtServerScreen = true;
      /** World list cards + favourite stars + sort (0 last played, 1 name, 2 favourites only). */
      public boolean worldCards = true;
      public java.util.List<String> favoriteWorlds = new java.util.ArrayList<>();
      public int worldSort = 0;
      public java.util.List<String> favoriteServers = new java.util.ArrayList<>();
      public String lastServerAddress = "";
      /** Last 5 servers you joined, newest first (title screen quick join). */
      public java.util.List<RecentServer> recentServers = new java.util.ArrayList<>();
      public String lastServerName = "";
      public int backgroundFps = 0;
      /** The click that brings the game window back into focus doesn't attack / use (Dynamic FPS idea). */
      public boolean ignoreFocusClick = true;
      /** Volume while tabbed out (%, 100 = no change); window title (empty = vanilla, {default} = the normal title); hide the Saved-screenshot chat line. */
      public int unfocusedVolumePercent = 100;
      public String windowTitle = "";
      public boolean hideScreenshotMessage = false;
      /** Hide title / pause menu buttons. */
      public boolean hideRealmsButton = false, hideFeedbackButtons = false, hideReportingButton = false, hideLanButton = false;
      public int menuFps = 0;
      /** TurtMod resource pack screen instead of vanilla's (vanilla stays underneath and does the real work). */
      public boolean turtPackScreen = true;
      /** TurtMod loading screen: dark background, accent progress bar, a tip line. */
      public boolean turtLoadingScreen = true;
      /** Round 12: TurtMod's join screen (connecting / loading terrain) with the place's picture and real progress. */
      public boolean turtJoinScreen = true;
      /** TurtMod main menu instead of vanilla's title screen. */
      public boolean turtTitleScreen = true;
      /** TurtMod Settings (sidebar + boxed groups) instead of vanilla's Options screen; vanilla still does the work. */
      public boolean turtOptionsScreen = true;
      /** TurtMod pause screen (left panel, the game stays visible); vanilla's buttons still do the work. */
      public boolean turtPauseScreen = false;   // vanilla layout by default: every mod's buttons sit where they expect
      /** TurtPet: your skin as a little living pet on the menus (ui/pet/TurtPet). */
      public boolean turtPet = true;
      /** TurtPet size on Home: 1 small, 2 normal, 3 big. */
      public int turtPetSize = 2;
      /** TurtPet says short things now and then. */
      public boolean turtPetBubbles = true;
      public boolean turtPetSounds = true;
      public float turtPetEnergy = 0.8f;
      public float turtPetHappy = 0.6f;
      /** Home parts: menuShowIsland = the You card (skin + profile), menuShowContinue = Continue + Recent (names kept from round 10). */
      public boolean menuShowIsland = true, menuShowContinue = true;
      /** Fullscreen as a borderless window covering the monitor. */
      public boolean borderlessFullscreen = false;
      /** Find resource packs inside sub-folders of resourcepacks/ (ids keep the folder: file/PvP/pack.zip). */
      public boolean packFolders = false;
      /** Turtmod pack screen sets: 3 saved lists of enabled pack ids (top first). */
      public java.util.List<java.util.List<String>> packSets = new java.util.ArrayList<>();
      /** Newest "What's new" release the player has opened (empty = never). */
      public String lastSeenRelease = "";
      /** Module names hidden from the menu list (still found by search; a "Hidden" chip shows them again). */
      public java.util.List<String> hiddenModules = new java.util.ArrayList<>();
      /** Your own module order in the menu (drag a module to move it). Empty = default order. */
      public java.util.List<String> moduleOrder = new java.util.ArrayList<>();
      /** Draw every vanilla button in the TurtMod style. */
      public boolean turtButtons = true;
      /** The (vanilla-layout) pause menu: TurtMod-style buttons + a TurtMod button, even with TurtMod Buttons off. */
      public boolean turtPauseButtons = true;
      /** Nick Hider (your name -> nickname, only on your screen). */
      public boolean nickHider = false;
      public String nickHiderName = "You";
      public String nickHiderServerNick = "";
      /** Also show other players' names as \"Player\". */
      public boolean nickHiderOthers = false;
      public boolean nickHiderSkin = false;
      /** Custom main-menu background (images in config/turtmod/backgrounds). */
      public boolean menuBackgroundEnabled = true;
      public String menuBackgroundFile = "";
      public boolean menuBackgroundZoom = true;
      public boolean menuBackground360 = false;
      public boolean menuBackground360Auto = true;
      public int menuBackgroundDarkenPercent = 0;
      public int menuBackgroundSlideSeconds = 0;
      public MenuBackgroundSource menuBackgroundSource = MenuBackgroundSource.FOLDER;
      public boolean menuBackgroundRandom = false;

      /** Null-guards the pinned list for configs written before this field existed. */
      public void ensurePinned() {
         if (this.pinnedModules == null) {
            this.pinnedModules = new java.util.ArrayList<>();
         }
         if (this.hiddenModules == null) {
            this.hiddenModules = new java.util.ArrayList<>();
         }
      }
   }

   public static final class ToggleWithSlider {
      public boolean enabled;
      public double value;
      public double min;
      public double max;

      public ToggleWithSlider(boolean enabled, double value, double min, double max) {
         this.enabled = enabled;
         this.value = value;
         this.min = min;
         this.max = max;
      }
   }

   /** One vanilla HUD part in HUD Tweaks: shown, size %, and offset from where vanilla draws it. */
   public static final class HudPart {
      public boolean show = true;
      public int size = 100;
      public int x = 0;
      public int y = 0;
   }

}
