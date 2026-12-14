package com.turtmod.visual;

import com.mojang.authlib.GameProfile;
import com.turtmod.config.TurtModConfigScreenFactory.ModuleKind;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.class_1259;
import net.minecraft.class_1268;
import net.minecraft.class_1291;
import net.minecraft.class_1293;
import net.minecraft.class_1294;
import net.minecraft.class_1297;
import net.minecraft.class_1303;
import net.minecraft.class_1304;
import net.minecraft.class_1511;
import net.minecraft.class_1536;
import net.minecraft.class_1541;
import net.minecraft.class_1542;
import net.minecraft.class_1680;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_239;
import net.minecraft.class_2398;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_3417;
import net.minecraft.class_345;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_5498;
import net.minecraft.class_638;
import net.minecraft.class_6880;
import net.minecraft.class_745;
import net.minecraft.class_746;
import net.minecraft.class_9334;

/**
 * Menu live preview ("fake situations"): while you change a setting of a hand / world / HUD module, the situation
 * that setting is about plays on YOUR screen only, looping every {@link #CYCLE_MS} ms until the menu stops it.
 * Nothing is sent to the server and everything is undone in {@link #stop()}: fake items and armour, a raised
 * shield or drawn bow, effects, third person, zoom, a fake night, a looked-at block, a boss bar, a title, the tab
 * list, food values, and client-only entities (a dummy with your skin, orbs, dropped items, TNT, a bobber, a pearl).
 * Things that appear in the world are placed on the right, the side the see-through menu leaves open.
 */
public final class PreviewSim {
   private PreviewSim() {
   }

   public enum Sim {
      NONE, PUMPKIN, POWDER_SNOW, SPYGLASS, ELDER_GUARDIAN, NAUSEA, BLINDNESS, DARKNESS, FIRE, TOTEM, HOLD_TOTEM,
      HURT_SELF, HELD, HELD_OFFHAND, SHIELD, GLINT, THIRD_PERSON, ZOOM, NIGHT, BLOCK_TARGET,
      DUMMY, DUMMY_HIT, DUMMY_CRIT, DUMMY_TOTEM, DUMMY_DEATH, ORBS, DROPPED, THROWN, TNT, FISHING,
      HUD_ARMOR, HUD_EFFECTS, HUD_ELYTRA, BOW, BOSS_BAR, TITLE, TAB, FOOD,
      OLD_BLOCK, OLD_SNEAK, OLD_EQUIP, OLD_MISS, OLD_USE, OLD_BLOCK_3P, DUMMY_WALK
   }

   public static final long CYCLE_MS = 2400;
   private static final int BASE_ID = -424242;
   private static final UUID BOSS_ID = UUID.nameUUIDFromBytes("turtmod-preview-boss".getBytes());
   private static final UUID DUMMY_ID = UUID.nameUUIDFromBytes("turtmod-preview-dummy".getBytes());

   private static Sim sim = Sim.NONE;
   private static String option = "";
   private static long cycleStart;
   private static int steps, nextId;
   private static class_638 world;
   private static class_745 dummy;
   private static final List<class_1297> extras = new ArrayList<>();
   private static class_1297 cycleEntity;   // remade every cycle (thrown pearl, bobber, TNT)
   /** Fake equipment: slot -> {what was there, the fake}. Put back only if the fake is still there. */
   private static final Map<class_1304, class_1799[]> fakes = new EnumMap<>(class_1304.class);
   private static final List<class_6880<class_1291>> fakeEffects = new ArrayList<>();
   private static boolean using;
   private static class_1268 shieldHand = class_1268.field_5810;
   private static class_5498 savedPerspective;
   private static boolean zoom, tab, boss, title, night;
   private static long savedTimeOfDay, nightStart;
   private static int savedFood = -1;
   private static float savedSat;
   private static class_3965 target;

   // ------------------------------------------------------------------ which situation fits

   /** Which situation fits this module + the setting that changed. */
   public static Sim pick(ModuleKind kind, String opt) {
      String o = opt == null ? "" : opt.toLowerCase(java.util.Locale.ROOT);
      return switch (kind) {
         case OVERLAYS -> o.contains("powder") ? Sim.POWDER_SNOW : o.contains("spyglass") ? Sim.SPYGLASS
            : o.contains("elder") ? Sim.ELDER_GUARDIAN : o.contains("nausea") || o.contains("portal") ? Sim.NAUSEA
            : o.contains("warn") || o.contains("heart") ? Sim.HURT_SELF
            : o.contains("death") || o.contains("body") || o.contains("poof") || o.contains("frozen") || o.contains("mobs") ? Sim.DUMMY_DEATH
            : Sim.PUMPKIN;
         case LOW_FIRE -> Sim.FIRE;
         case SMALL_TOTEM -> o.contains("pop") || o.contains("particle") ? Sim.TOTEM : Sim.HOLD_TOTEM;
         case TOTEM_POPS -> Sim.DUMMY_TOTEM;
         case LOW_SHIELD -> Sim.SHIELD;
         case HELD_ITEM -> o.contains("offhand") ? Sim.HELD_OFFHAND : Sim.HELD;
         case ENCHANT_GLINT -> Sim.GLINT;
         case CAMERA_SETTINGS -> Sim.HURT_SELF;
         case HIT_COLOR, HEALTH_INDICATOR -> Sim.DUMMY_HIT;
         case CUSTOM_HITBOXES -> o.contains("damage") || o.contains("hurt") || o.contains("hit color") ? Sim.DUMMY_HIT : Sim.DUMMY;
         case CLEAR_VIEW, HIDE_PARTICLES -> Sim.DUMMY_CRIT;
         case CROSSHAIR -> o.contains("hitmarker") ? Sim.DUMMY_HIT : o.contains("elytra") || o.contains("rocket") ? Sim.HUD_ELYTRA
            : o.contains("shield") ? Sim.SHIELD : o.contains("draw") || o.contains("pixel") ? Sim.NONE : Sim.DUMMY;
         case FOG_CONTROLS -> o.contains("blind") ? Sim.BLINDNESS : o.contains("dark") ? Sim.DARKNESS : Sim.NONE;
         case FULLBRIGHT -> Sim.NIGHT;
         case WORLD_COLORS -> o.contains("night") || o.contains("dark") ? Sim.NIGHT : Sim.NONE;
         case BLOCK_OUTLINE -> Sim.BLOCK_TARGET;
         case ZOOM -> Sim.ZOOM;
         case FREELOOK, OWN_NAMETAG -> Sim.THIRD_PERSON;
         case XP_ORBS -> Sim.ORBS;
         case ITEM_SCALE -> o.contains("thrown") ? Sim.THROWN : Sim.DROPPED;
         case TNT_TIMER -> Sim.TNT;
         case FISHING_LINE -> Sim.FISHING;
         case ARMOR_HUD -> Sim.HUD_ARMOR;
         case POTION_HUD, EFFECT_TIMERS -> Sim.HUD_EFFECTS;
         case ELYTRA_HUD -> Sim.HUD_ELYTRA;
         case BOW_BOOST -> Sim.BOW;
         case BOSS_BAR -> Sim.BOSS_BAR;
         case TITLES -> Sim.TITLE;
         case TAB_TWEAKS -> Sim.TAB;
         case SATURATION -> Sim.FOOD;
         case OLD_ANIMATIONS -> o.contains("backwards") || o.contains("head snap") ? Sim.DUMMY_WALK
            : o.contains("blocking arm") || o.contains("free head") ? Sim.OLD_BLOCK_3P
            : o.contains("cape") ? Sim.DUMMY_WALK : o.contains("third-person items") ? Sim.DUMMY : o.contains("hurt tilt") ? Sim.HURT_SELF : o.contains("falling") ? Sim.NONE : o.contains("dropped") ? Sim.DROPPED
            : o.contains("sneak") ? Sim.OLD_SNEAK : o.contains("equip") ? Sim.OLD_EQUIP
            : o.contains("missed") ? Sim.OLD_MISS : o.contains("using items") || o.contains("dropping") ? Sim.OLD_USE
            : o.contains("glint") ? Sim.GLINT : o.contains("position") ? Sim.HELD : Sim.OLD_BLOCK;
         default -> Sim.NONE;
      };
   }

   /** Modules whose situation feeds a HUD: they keep their HUD preview box next to the live game. */
   public static boolean feedsHud(ModuleKind kind) {
      return switch (kind) {
         case ARMOR_HUD, POTION_HUD, EFFECT_TIMERS, ELYTRA_HUD, BOW_BOOST, BOSS_BAR, TITLES, TAB_TWEAKS, SATURATION -> true;
         default -> false;
      };
   }

   // ------------------------------------------------------------------ start / loop / stop

   public static void start(Sim s, String opt) {
      stop();
      class_310 mc = class_310.method_1551();
      class_746 p = mc.field_1724;
      sim = s == null ? Sim.NONE : s;
      option = opt == null ? "" : opt.toLowerCase(java.util.Locale.ROOT);
      if (p == null || mc.field_1687 == null || sim == Sim.NONE) {
         sim = Sim.NONE;
         return;
      }
      world = mc.field_1687;
      try {
         setUp(mc, p);
         cycleStart = System.currentTimeMillis();
         newCycle(mc, p);
      } catch (Throwable t) {
         com.turtmod.utils.TurtLogger.error("Preview situation failed: " + t);
         stop();
      }
   }

   /** Things that stay for the whole preview. */
   private static void setUp(class_310 mc, class_746 p) {
      switch (sim) {
         case HOLD_TOTEM -> {
            if (!p.method_6047().method_31574(class_1802.field_8288) && !p.method_6079().method_31574(class_1802.field_8288)) fake(p, class_1304.field_6171, item(class_1802.field_8288));
         }
         case NAUSEA -> effect(p, class_1294.field_5916, 200);
         case BLINDNESS -> effect(p, class_1294.field_5919, 200);
         case DARKNESS -> effect(p, class_1294.field_38092, 200);
         case HELD -> {
            if (p.method_6047().method_7960()) fake(p, class_1304.field_6173, item(class_1802.field_8802));
         }
         case HELD_OFFHAND -> {
            if (p.method_6079().method_7960()) fake(p, class_1304.field_6171, item(class_1802.field_8463));
         }
         case SHIELD -> {   // in the main hand (right side, not behind the menu) unless you already hold one
            if (p.method_6079().method_31574(class_1802.field_8255)) shieldHand = class_1268.field_5810;
            else {
               shieldHand = class_1268.field_5808;
               if (!p.method_6047().method_31574(class_1802.field_8255)) fake(p, class_1304.field_6173, item(class_1802.field_8255));
            }
         }
         case GLINT -> {
            class_1799 sword = item(class_1802.field_8802);
            sword.method_57379(class_9334.field_49641, true);
            fake(p, class_1304.field_6173, sword);
            fake(p, class_1304.field_6171, item(class_1802.field_8436));
         }
         case THIRD_PERSON -> {
            savedPerspective = mc.field_1690.method_31044();
            mc.field_1690.method_31043(class_5498.field_26665);
         }
         case ZOOM -> {
            ZoomFeature.previewForce = true;
            zoom = true;
         }
         case NIGHT -> {
            savedTimeOfDay = world.method_8532();
            nightStart = System.currentTimeMillis();
            night = true;
         }
         case DUMMY, DUMMY_HIT, DUMMY_CRIT, DUMMY_TOTEM, DUMMY_DEATH -> {
            spawnDummy(mc, p);
            if (sim != Sim.DUMMY_DEATH && sim != Sim.DUMMY_TOTEM && p.method_6047().method_7960()) fake(p, class_1304.field_6173, item(class_1802.field_8802));
         }
         case ORBS -> {
            for (int i = 0; i < 6; i++) {
               class_243 at = ahead(p, 2.6 + (i % 3) * 0.5, 1.1 + (i - 2.5) * 0.3);
               class_1303 orb = new class_1303(world, at.field_1352, at.field_1351 + 0.4 + (i / 3) * 0.4, at.field_1350, 7);
               orb.method_5875(true);
               add(orb);
            }
         }
         case DROPPED -> {
            class_1792[] items = {class_1802.field_8802, class_1802.field_8288, class_1802.field_8463};
            for (int i = 0; i < items.length; i++) {
               class_243 at = ahead(p, 2.6, 0.7 + i * 0.7);
               class_1542 it = new class_1542(world, at.field_1352, at.field_1351 + 0.25, at.field_1350, item(items[i]), 0, 0, 0);
               it.method_5875(true);   // no gravity: stays where it is shown
               add(it);
            }
            class_243 c = ahead(p, 4.5, 2.0);
            add(new class_1511(world, c.field_1352, c.field_1351, c.field_1350));
         }
         case FISHING -> fake(p, class_1304.field_6173, item(class_1802.field_8378));
         case DUMMY_WALK -> spawnDummy(mc, p);
         case OLD_BLOCK, OLD_BLOCK_3P -> {   // a sword that blocks like on 1.8-style servers (the shield's blocking component, client only)
            if (sim == Sim.OLD_BLOCK_3P) {
               savedPerspective = mc.field_1690.method_31044();
               mc.field_1690.method_31043(class_5498.field_26665);
            }
            class_1799 sword = item(class_1802.field_8802);
            sword.method_57379(class_9334.field_56396, item(class_1802.field_8255).method_58694(class_9334.field_56396));
            fake(p, class_1304.field_6173, sword);
         }
         case OLD_SNEAK, OLD_MISS -> {
            if (p.method_6047().method_7960()) fake(p, class_1304.field_6173, item(class_1802.field_8802));
         }
         case OLD_EQUIP -> fake(p, class_1304.field_6173, item(class_1802.field_8802));
         case OLD_USE -> fake(p, class_1304.field_6173, item(class_1802.field_8543));
         case HUD_ARMOR -> {
            fake(p, class_1304.field_6169, item(class_1802.field_8805));
            fake(p, class_1304.field_6174, item(class_1802.field_8058));
            fake(p, class_1304.field_6172, item(class_1802.field_8348));
            fake(p, class_1304.field_6166, item(class_1802.field_8285));
         }
         case HUD_EFFECTS -> {
            effect(p, class_1294.field_5904, 20 * 95);    // speed
            effect(p, class_1294.field_5910, 20 * 40);    // strength
            effect(p, class_1294.field_5918, 20 * 300);   // fire resistance
            effect(p, class_1294.field_5924, 20 * 8);     // regeneration (about to run out)
         }
         case HUD_ELYTRA -> fake(p, class_1304.field_6174, item(class_1802.field_8833));
         case BOW -> fake(p, class_1304.field_6173, item(class_1802.field_8102));
         case BOSS_BAR -> {
            var bars = ((com.turtmod.mixin.client.BossBarAccess) mc.field_1705.method_1740()).turtmod$bars();
            bars.put(BOSS_ID, new class_345(BOSS_ID, class_2561.method_43470("Preview Boss"), 0.65f,
               class_1259.class_1260.values()[0], class_1259.class_1261.values()[0], false, false, false));
            boss = true;
         }
         case TAB -> {
            mc.field_1690.field_1907.method_23481(true);
            tab = true;
         }
         case FOOD -> {
            var food = p.method_7344();
            savedFood = food.method_7586();
            savedSat = food.method_7589();
            food.method_7580(13);
            food.method_7581(3f);
            if (p.method_6047().method_7960()) fake(p, class_1304.field_6173, item(class_1802.field_8463));
         }
         default -> { }
      }
   }

   /** Things that happen again at the start of every loop. */
   private static void newCycle(class_310 mc, class_746 p) {
      steps = 0;
      if (cycleEntity != null) {
         cycleEntity.method_31472();
         extras.remove(cycleEntity);
         cycleEntity = null;
      }
      switch (sim) {
         case TOTEM -> popTotem(mc, p);
         case HURT_SELF -> hurt(p);
         case ELDER_GUARDIAN -> world.method_8406(class_2398.field_11250, p.method_23317(), p.method_23318(), p.method_23321(), 0, 0, 0);
         case HELD, GLINT, HOLD_TOTEM, FOOD -> dip(mc, class_1268.field_5808);   // equip animation
         case HELD_OFFHAND -> dip(mc, class_1268.field_5810);
         case OLD_BLOCK, OLD_BLOCK_3P -> {
            if (using) p.method_6021();
            using = false;
         }
         case OLD_SNEAK -> OldAnimations.previewSneak = false;
         case OLD_EQUIP -> fake(p, class_1304.field_6173, item(class_1802.field_8802));   // sword back
         case DUMMY_DEATH, DUMMY_TOTEM -> {
            if (dummy != null && (dummy.method_29504() || sim == Sim.DUMMY_DEATH)) {
               dummy.method_31472();
               spawnDummy(mc, p);
            }
         }
         case DUMMY_HIT, DUMMY_CRIT -> {
            if (dummy != null) dummy.method_6033(20f);
         }
         case TNT -> {
            class_243 at = ahead(p, 3.2, 1.3);
            class_1541 tnt = new class_1541(world, at.field_1352, at.field_1351, at.field_1350, null);
            tnt.method_6967(80);
            tnt.method_18799(class_243.field_1353);
            tnt.method_5875(true);
            cycleEntity = add(tnt);
         }
         case THROWN -> {
            class_243 eye = p.method_33571();
            class_1680 ball = new class_1680(world, eye.field_1352, eye.field_1351 - 0.1, eye.field_1350, item(thrownItem()));
            ball.method_18799(class_243.method_1030(p.method_36455() - 18f, p.method_36454() + 28f).method_1021(0.75));
            cycleEntity = add(ball);
         }
         case FISHING -> {
            if (p.field_7513 != null) p.field_7513.method_31472();
            cycleEntity = add(new class_1536(p, world, 0, 0));
         }
         case BOW -> {
            if (using) p.method_6021();
            p.method_6019(class_1268.field_5808);   // draw (client only)
            using = true;
         }
         case TITLE -> {
            var hud = mc.field_1705;
            hud.method_34001(5, 35, 8);
            hud.method_34004(class_2561.method_43470("Title"));
            hud.method_34002(class_2561.method_43470("Subtitle"));
            hud.method_1758(class_2561.method_43470("Action bar"), false);
            title = true;
         }
         default -> { }
      }
   }

   /** Called every menu frame while the preview runs. */
   public static void tick() {
      class_310 mc = class_310.method_1551();
      class_746 p = mc.field_1724;
      if (sim == Sim.NONE) return;
      if (p == null || mc.field_1687 != world) {   // left the world: nothing left to undo
         forget();
         return;
      }
      long now = System.currentTimeMillis();
      try {
         if (now - cycleStart > CYCLE_MS) {
            cycleStart = now;
            newCycle(mc, p);
         }
         long c = now - cycleStart;
         if (night) world.method_29089(world.method_8401().method_188(), 18000L, false);   // hold midnight
         if (sim == Sim.BLOCK_TARGET) target = findTarget(p);
         switch (sim) {
            case HELD, HELD_OFFHAND, GLINT, HOLD_TOTEM, FOOD -> {   // swing so the arm and item move
               if (steps < 2 && c > 450 + steps * 800L) {
                  steps++;
                  p.method_23667(sim == Sim.HELD_OFFHAND ? class_1268.field_5810 : class_1268.field_5808, false);
               }
            }
            case SHIELD -> {   // ready -> raised -> lowered again, every loop
               if (steps == 0 && c > 500) {
                  steps++;
                  p.method_6019(shieldHand);
                  using = true;
               } else if (steps == 1 && c > 1700) {
                  steps++;
                  p.method_6021();
                  using = false;
               }
            }
            case HURT_SELF -> {
               if (steps == 0 && c > 1200) {
                  steps++;
                  hurt(p);
               }
            }
            case OLD_BLOCK -> {   // two plain swings, then block and block-hit
               if (steps < 2 && c > 250 + steps * 450L) {
                  steps++;
                  p.method_23667(class_1268.field_5808, false);
               } else if (steps == 2 && c > 1150) {
                  steps++;
                  p.method_6019(class_1268.field_5808);
                  using = true;
               } else if (steps >= 3 && steps < 6 && c > 1350 + (steps - 3) * 300L) {
                  steps++;
                  if (OldAnimations.blockHit()) p.method_23667(class_1268.field_5808, false);
               }
            }
            case OLD_BLOCK_3P -> {
               if (steps == 0 && c > 300) {
                  steps++;
                  p.method_6019(class_1268.field_5808);
                  using = true;
               }
            }
            case DUMMY_WALK -> {   // walks away from you (backwards, still facing you) then back, turning its head
               if (dummy != null) {
                  class_243 base = ahead(p, 3.4, 2.4), away = ahead(p, 4.4, 3.6).method_1020(base);   // diagonal: back AND sideways
                  double f = c < CYCLE_MS / 2 ? c / (double) (CYCLE_MS / 2) : 2.0 - c / (double) (CYCLE_MS / 2);
                  class_243 at = base.method_1019(away.method_1021(f * 1.6));
                  float yaw = (float) Math.toDegrees(Math.atan2(p.method_23321() - at.field_1350, p.method_23317() - at.field_1352)) - 90f;
                  // move it the way the server moves players: smoothed INSIDE the tick, so the game sees it walk
                  // (setting the position between ticks reads as "not moving": no leg swing, no body turn)
                  var lerp = dummy.method_66233();
                  if (lerp != null) lerp.method_66267(at, yaw, 0f);
                  else dummy.method_5814(at.field_1352, at.field_1351, at.field_1350);
                  if (steps < 4 && c > steps * 600L) {   // head turns: glides normally, jumps with "Head Snap"
                     steps++;
                     dummy.method_5683(yaw + (steps % 2 == 0 ? -50f : 50f), 8);
                  }
               }
            }
            case OLD_SNEAK -> {
               if (steps == 0 && c > 400) {
                  steps++;
                  OldAnimations.previewSneak = true;
               } else if (steps == 1 && c > 1500) {
                  steps++;
                  OldAnimations.previewSneak = false;
               }
            }
            case OLD_EQUIP -> {   // swing (vanilla dips for the attack cooldown), then switch item (dips everywhere)
               if (steps == 0 && c > 300) {
                  steps++;
                  p.method_23667(class_1268.field_5808, false);
                  p.method_7350();
               } else if (steps == 1 && c > 1300) {
                  steps++;
                  fake(p, class_1304.field_6173, item(class_1802.field_8377));   // diamond pickaxe
               }
            }
            case OLD_MISS -> {   // you click 4 times fast after a miss: vanilla swings once, old versions every click
               if (steps < 4 && c > 300 + steps * 180L) {
                  if (steps == 0 || OldAnimations.missSwing()) p.method_23667(class_1268.field_5808, false);
                  steps++;
               }
            }
            case OLD_USE -> {   // throw a snowball: the arm swings only without the option
               if (steps == 0 && c > 500) {
                  steps++;
                  if (!OldAnimations.noUseSwing()) p.method_23667(class_1268.field_5808, false);
                  class_243 eye = p.method_33571();
                  class_1680 ball = new class_1680(world, eye.field_1352, eye.field_1351 - 0.1, eye.field_1350, item(class_1802.field_8543));
                  ball.method_18799(class_243.method_1030(p.method_36455() - 10f, p.method_36454() + 20f).method_1021(0.75));
                  cycleEntity = add(ball);
               }
            }
            case BOW -> {
               if (steps == 0 && c > 1800) {   // let go
                  steps++;
                  p.method_6021();
                  using = false;
               }
            }
            case DUMMY_HIT, DUMMY_CRIT -> {
               if (dummy != null && steps < 2 && c > 400 + steps * 900L) {
                  steps++;
                  hurt(dummy);
                  p.method_23667(class_1268.field_5808, false);
                  if (sim == Sim.DUMMY_HIT) {
                     dummy.method_6033(Math.max(1f, dummy.method_6032() - 7f));
                  } else {
                     mc.field_1713.method_3051(dummy, class_2398.field_11205, 20);
                     mc.field_1713.method_3051(dummy, class_2398.field_11208, 20);
                  }
               }
            }
            case DUMMY_TOTEM -> {
               if (dummy != null && steps == 0 && c > 450) {
                  steps++;
                  hurt(dummy);
                  popTotem(mc, dummy);
                  com.turtmod.combat.TotemPopCounter.previewPop(dummy);
               }
            }
            case DUMMY_DEATH -> {
               if (dummy != null && steps == 0 && c > 450) {
                  steps++;
                  hurt(dummy);
                  p.method_23667(class_1268.field_5808, false);
                  dummy.method_6033(0f);
               }
            }
            default -> { }
         }
      } catch (Throwable t) {
         com.turtmod.utils.TurtLogger.error("Preview situation failed: " + t);
         stop();
      }
   }

   public static void stop() {
      class_310 mc = class_310.method_1551();
      class_746 p = mc.field_1724;
      if (sim != Sim.NONE && p != null && mc.field_1687 == world) {
         try {
            if (dummy != null) {
               com.turtmod.combat.TotemPopCounter.previewClear(dummy.method_5667());
               dummy.method_31472();
            }
            for (class_1297 e : extras) e.method_31472();
            if (p.field_7513 != null && extras.contains(p.field_7513)) p.field_7513 = null;
            if (using) p.method_6021();
            for (var e : fakes.entrySet()) {
               if (p.method_6118(e.getKey()) == e.getValue()[1]) p.method_5673(e.getKey(), e.getValue()[0]);
            }
            for (var eff : fakeEffects) p.method_6016(eff);
            if (savedPerspective != null) mc.field_1690.method_31043(savedPerspective);
            if (tab) mc.field_1690.field_1907.method_23481(false);
            if (boss) ((com.turtmod.mixin.client.BossBarAccess) mc.field_1705.method_1740()).turtmod$bars().remove(BOSS_ID);
            if (title) mc.field_1705.method_34003();
            if (night) {   // back to the real time (the server corrects it within a second anyway)
               long passed = (System.currentTimeMillis() - nightStart) / 50L;
               world.method_29089(world.method_8401().method_188(), savedTimeOfDay + passed, true);
            }
            if (savedFood >= 0) {
               p.method_7344().method_7580(savedFood);
               p.method_7344().method_7581(savedSat);
            }
         } catch (Throwable t) {
            com.turtmod.utils.TurtLogger.error("Preview cleanup failed: " + t);
         }
      }
      forget();
   }

   /** Drops all state without touching the game (also used when the world is gone). */
   private static void forget() {
      if (zoom) ZoomFeature.previewForce = false;
      OldAnimations.previewSneak = null;
      dummy = null;
      extras.clear();
      cycleEntity = null;
      fakes.clear();
      fakeEffects.clear();
      using = false;
      savedPerspective = null;
      zoom = tab = boss = title = night = false;
      savedFood = -1;
      target = null;
      world = null;
      sim = Sim.NONE;
   }

   // ------------------------------------------------------------------ helpers

   private static class_1799 item(class_1792 i) {
      return new class_1799(i);
   }

   private static class_1792 thrownItem() {
      if (option.contains("snowball")) return class_1802.field_8543;
      if (option.contains("potion")) return class_1802.field_8436;
      return class_1802.field_8634;   // ender pearl
   }

   /** A point {@code dist} blocks ahead (flat), {@code side} blocks to the right, at the player's feet. */
   private static class_243 ahead(class_746 p, double dist, double side) {
      class_243 look = p.method_5828(1f);
      double len = Math.max(0.01, Math.hypot(look.field_1352, look.field_1350));
      double fx = look.field_1352 / len, fz = look.field_1350 / len;
      return new class_243(p.method_23317() + fx * dist - fz * side, p.method_23318(), p.method_23321() + fz * dist + fx * side);
   }

   private static class_1297 add(class_1297 e) {
      e.method_5838(BASE_ID - 1 - (nextId++ & 0xFFFF));
      world.method_53875(e);
      extras.add(e);
      return e;
   }

   private static void effect(class_746 p, class_6880<class_1291> type, int ticks) {
      if (p.method_6059(type)) return;   // really has it: nothing to fake
      p.method_37222(new class_1293(type, ticks), null);
      fakeEffects.add(type);
   }

   private static void dip(class_310 mc, class_1268 hand) {
      OldAnimations.previewDip = true;
      try {
         mc.field_1773.field_4012.method_3215(hand);
      } finally {
         OldAnimations.previewDip = false;
      }
   }

   /** Puts a fake item in a slot. Faking the same slot again keeps the real item as the one to give back. */
   private static void fake(class_746 p, class_1304 slot, class_1799 stack) {
      class_1799[] had = fakes.get(slot);
      if (had != null && p.method_6118(slot) == had[1]) {
         had[1] = stack;
         p.method_5673(slot, stack);
         return;
      }
      fakes.put(slot, new class_1799[]{p.method_6118(slot), stack});
      p.method_5673(slot, stack);
   }

   private static void hurt(net.minecraft.class_1309 e) {
      e.field_6235 = e.field_6254 = 10;
   }

   private static void popTotem(class_310 mc, class_1297 at) {
      mc.field_1713.method_3051(at, class_2398.field_11220, 30);
      world.method_8486(at.method_23317(), at.method_23318(), at.method_23321(), class_3417.field_14931, at.method_5634(), 1f, 1f, false);
      if (at == mc.field_1724) mc.field_1773.method_3189(item(class_1802.field_8288));
   }

   private static void spawnDummy(class_310 mc, class_746 p) {
      try {
         class_745 d = new class_745(world, new GameProfile(DUMMY_ID, "Dummy"));
         class_243 at = ahead(p, 3.4, 1.4);
         float yaw = (float) Math.toDegrees(Math.atan2(p.method_23321() - at.field_1350, p.method_23317() - at.field_1352)) - 90f;
         d.method_5838(BASE_ID);
         d.method_5808(at.field_1352, at.field_1351, at.field_1350, yaw, 0f);
         d.method_5847(yaw);
         d.method_5636(yaw);
         d.method_5673(class_1304.field_6169, item(class_1802.field_8805));
         d.method_5673(class_1304.field_6174, item(class_1802.field_8058));
         d.method_5673(class_1304.field_6172, item(class_1802.field_8348));
         d.method_5673(class_1304.field_6166, item(class_1802.field_8285));
         d.method_5673(class_1304.field_6173, item(class_1802.field_8802));
         d.method_5673(class_1304.field_6171, item(sim == Sim.DUMMY_TOTEM ? class_1802.field_8288 : class_1802.field_8255));
         world.method_53875(d);
         dummy = d;
      } catch (Throwable t) {
         dummy = null;
         com.turtmod.utils.TurtLogger.error("Preview dummy failed: " + t);
      }
   }

   /** A block on the right side of the view, a little below the crosshair (Block Outline preview). */
   private static class_3965 findTarget(class_746 p) {
      class_243 eye = p.method_33571();
      for (float down : new float[]{12f, 25f, 40f}) {
         class_243 end = eye.method_1019(class_243.method_1030(p.method_36455() + down, p.method_36454() + 26f).method_1021(6.0));
         class_3965 hit = world.method_17742(new class_3959(eye, end, class_3959.class_3960.field_17558, class_3959.class_242.field_1348, p));
         if (hit != null && hit.method_17783() == class_239.class_240.field_1332) return hit;
      }
      return null;
   }

   // ------------------------------------------------------------------ queries

   public static Sim active() {
      return sim;
   }

   public static boolean isDummy(Object e) {
      return e != null && e == dummy;
   }

   /** The looked-at block faked for the Block Outline preview (null = the real one). */
   public static class_3965 fakeTarget() {
      return sim == Sim.BLOCK_TARGET ? target : null;
   }

   /** The local player looks on fire (first-person fire overlay + third person). */
   public static boolean fakeFire(Object e) {
      return sim == Sim.FIRE && e == class_310.method_1551().field_1724;
   }
}
