package com.turtmod.ui.pet;

import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.shell.ShellIcons;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_591;
import net.minecraft.class_630;

/**
 * TurtPet: your own skin as a desktop companion on TurtMod's Home. It has its own copy of the player model and sets
 * every joint itself each frame (the GUI player-skin renderer draws the model's current pose as it is), so the moves
 * are real limb animation.
 *
 * <p>It is a character, not a loop: a small brain picks what to do from weighted wishes that change with its mood
 * (energy, happiness, boredom), the time of day and what it did lately. It is big (centre of Home), casts a soft
 * shadow on the "wall" behind it, climbs onto the cards and sits on their edge with its legs hanging, lies on its
 * tummy kicking its feet, peeks in from the edges, notices you, chases the cursor when bored, can be poked, petted
 * (wiggle the mouse on its head), grabbed, thrown, and has a right-click menu.
 *
 * <p>Coordinates are the screen's drawing units; {@code x, y} is the point between the feet. One pet is shared by
 * every screen (it keeps its mood and place when you move between menus).
 */
public final class TurtPet {
   public static final TurtPet INSTANCE = new TurtPet();

   enum State { IDLE, WALK, SIT, WAVE, HELD, AIR, LAND, DIZZY, POKED, PETTED, STRETCH, YAWN, LOOK, THINK, CHEER, DANCE, SHRUG, SLEEP, PREP, LIE, PEEK, POINT, NOD, CLAP, FACEPALM, FLEX, TRIP, EAT, MINE, SWORD, SNOWBALL, READ, HOLD, TNT, PEARL, BOW, ROCKET }

   /** Model box at size 1 (52 units tall). Square and roomy so a spinning or lying body is never cut off. */
   private static final float BOX0 = 124f, MODEL_H0 = 62f;
   private static final float GRAVITY = 900f;
   /** Head-turn direction for "look at the cursor" (model yaw sign as the GUI renderer shows it). */
   private static final float LOOK_SIGN = -1f;
   /** Body turn when walking (deg), sign = direction. Under 90 so you still see its face. */
   private static final float WALK_TURN = 55f;   // sign checked in game: -55 walked backwards
   /** Lying on its tummy: body pitch sign and side-view turn. */
   private static final float LIE_SIGN = 1f;
   private static final class_2960 SHADOW_TEX = class_2960.method_60655("turtmod", "textures/gui/pet/shadow.png");

   private final Random rnd = new Random();
   private class_591 wide, slim;
   private class_591 cape;
   // ── Minecraft props (items in its hands, a block to mine, flying snowballs, a picture to hold up) ──
   private net.minecraft.class_1799 prop, block, drop;
   private float dropX, dropY, dropVy, dropLife;
   private float propSide = 1f, mineHits;
   private int crumbColor = 0xFF7A5A3A;
   private final List<float[]> balls = new ArrayList<>();   // {x, y, vx, vy, life}
   private net.minecraft.class_2960 holdTex, tryTex;
   private boolean trySlim;
   private long holdNs, tryNs;
   private float holdAspect = 1.6f;
   private boolean ready;

   // size
   float S = 1f;
   private int box = Math.round(BOX0);

   // body
   float x = -1, y;   // feet; x < 0 = not placed yet
   float vx, vy, spin, spinV;
   float facing;
   private float facingTarget;
   State state = State.IDLE;
   private float stateTime, stateLen = 2f;
   private float walkTo, walkPhase;
   private boolean walkMayChangeMind, walkThenPeek;
   private float squash;
   private float lookX, lookY, attention;
   private float glanceIn = 6f, glanceLeft;
   private float breathe = new Random().nextFloat() * 6f;
   private final float breatheRate = 1.9f + new Random().nextFloat() * 0.5f;   // its own rhythm
   private float hoverTime;
   private boolean noticed;
   private boolean hopping;
   private int hopTarget = -2;   // perch index to land on (-1 = floor)
   private int perch = -1;       // -1 = standing on the floor
   private boolean follow;
   private float chaseLeft;      // plays with the cursor for a while
   private float pendingTarget = Float.NaN, targetX = Float.NaN;   // a screen wants it at this x (join bar)
   private float peekSide;       // -1 left edge, +1 right edge
   private float pointSide = 1f; // where it points: +1 right, -1 left

   // mood (0..1)
   private float energy = 0.85f, happy = 0.6f, bored = 0.2f;
   private final ArrayDeque<State> recent = new ArrayDeque<>();
   private boolean greeted;

   // input
   private boolean pressed, dragging;
   private float pressX, pressY, grabDX, grabDY;
   private long pressAt, lastPokeAt;
   private final ArrayDeque<float[]> trail = new ArrayDeque<>();
   private float lastMx = Float.NaN, lastMy, lastDir, mouseSpeed;
   private final ArrayDeque<Long> petStrokes = new ArrayDeque<>();
   private int mx, my;
   private float devMx, devMy, devMouseLeft;

   // stage (set by the screen every frame)
   private float groundY, minX, maxX, stageL, stageR;
   /** The open middle of the screen (between the cards) where it likes to be; NaN = everywhere. */
   private float zoneL = Float.NaN, zoneR = Float.NaN;
   private final List<float[]> perches = new ArrayList<>();   // {x0, x1, topY}

   // bubbles, particles, menu
   private String bubble;
   private float bubbleLeft, bubbleCool = 4f;
   private final List<float[]> parts = new ArrayList<>();   // {kind, x, y, vx, vy, life, max}
   private float zzIn;
   private boolean menuOpen;
   private float menuX, menuY;
   private static final String[] MENU = {"Wave", "Dance", "Cheer", "Sit", "Lounge", "Sleep", "Follow me", "Size", "Go away", "Clap", "Flex"};
   private static final float MENU_ROW = 14f;

   private TurtPet() {
   }

   public static boolean enabled() {
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      return c != null && c.misc.turtPet;
   }

   private static com.turtmod.config.TurtModConfig cfg() {
      return com.turtmod.TurtModClient.getConfig();
   }

   private void ensureModels() {
      if (this.ready) return;
      class_310 mc = class_310.method_1551();
      this.wide = new class_591(mc.method_31974().method_32072(net.minecraft.class_5602.field_27577), false);
      this.slim = new class_591(mc.method_31974().method_32072(net.minecraft.class_5602.field_27581), true);
      try {
         this.cape = new net.minecraft.class_9950(mc.method_31974().method_32072(net.minecraft.class_5602.field_52980));
      } catch (Throwable t) {
         this.cape = null;
      }
      com.turtmod.config.TurtModConfig c = cfg();
      if (c != null) {   // mood carried over from last time
         this.energy = Math.max(0.15f, Math.min(1f, c.misc.turtPetEnergy));
         this.happy = Math.max(0.3f, Math.min(1f, c.misc.turtPetHappy));
      }
      this.ready = true;
   }

   // ───────────────────────────── frame ─────────────────────────────

   /** Everything in one call (screens with no furniture to hide behind). */
   public void render(class_332 ctx, int mx, int my, float dt, float ground, float left, float right) {
      if (!this.update(mx, my, dt, ground, left, right, 52f)) return;
      this.drawBack(ctx);
      this.drawFront(ctx);
   }

   /**
    * Updates the pet for this frame. {@code ground} = y of the floor, {@code left/right} = where it may walk,
    * {@code tall} = its height at size "Normal", {@code perchList} = tops of cards it may climb on ({x0, x1, y}).
    * Returns false when it is off.
    */
   public boolean update(int mx, int my, float dt, float ground, float left, float right, float tall, float[]... perchList) {
      this.touched = true;
      if (!enabled()) {
         this.menuOpen = false;
         return false;
      }
      try {
         this.ensureModels();
      } catch (Throwable t) {
         return false;
      }
      com.turtmod.config.TurtModConfig c = cfg();
      float sizeK = c == null ? 1f : switch (c.misc.turtPetSize) {
         case 1 -> 0.7f;
         case 3 -> 1.25f;
         default -> 1f;
      };
      float ns = Math.max(0.5f, tall * sizeK / 52f);
      if (Math.abs(ns - this.S) > 0.01f) {   // new size only when the screen size or the setting changes
         this.S = ns;
         this.box = Math.round(BOX0 * ns);
         if (this.x >= 0 && this.state != State.HELD) {
            this.perch = -1;
            this.y = ground;
            this.vx = this.vy = 0;
            this.setState(State.IDLE, 1f);
         }
      }
      if (this.devMouseLeft > 0) {
         this.devMouseLeft -= dt;
         mx = Math.round(this.devMx);
         my = Math.round(this.devMy);
      }
      this.mx = mx;
      this.my = my;
      this.targetX = this.pendingTarget;   // only for frames where the screen set one
      this.pendingTarget = Float.NaN;
      dt = Math.min(dt, 0.05f);
      this.groundY = ground;
      this.stageL = left;
      this.stageR = right;
      this.minX = left + 14 * this.S;
      this.maxX = Math.max(this.minX, right - 14 * this.S);
      int oldCount = this.perches.size();
      this.perches.clear();
      for (float[] p : perchList) if (p != null && p[1] - p[0] > 30 * this.S) this.perches.add(p);
      if (this.perch >= 0 && (this.perch >= this.perches.size() || this.perches.size() != oldCount)) this.dropFromPerch();
      if (this.x < 0 || this.x < this.minX - 60 * this.S || this.x > this.maxX + 60 * this.S) {   // first time / screen got smaller
         this.x = this.minX + (this.maxX - this.minX) * 0.5f;
         this.y = this.groundY;
         this.vx = this.vy = 0;
         this.perch = -1;
         this.setState(State.IDLE, 1.2f);
      }
      if (this.perch >= 0 && this.state != State.AIR && this.state != State.HELD) this.y = this.perches.get(this.perch)[2];   // cards may move
      else if (this.perch < 0 && this.state != State.AIR && this.state != State.HELD && this.state != State.PREP && Math.abs(this.y - this.groundY) < 2 * this.S) this.y = this.groundY;
      this.tick(dt);
      return true;
   }

   private void dropFromPerch() {
      this.perch = -1;
      if (this.state != State.HELD) {
         this.hopping = false;
         this.setState(State.AIR, 99);
      }
   }

   private void setState(State s, float len) {
      this.state = s;
      this.stateTime = 0;
      this.stateLen = len;
   }

   private float surface() {
      return this.perch >= 0 ? this.perches.get(this.perch)[2] : this.groundY;
   }

   private float walkMin() {
      return this.perch >= 0 ? this.perches.get(this.perch)[0] + 10 * this.S : this.minX;
   }

   private float walkMax() {
      return this.perch >= 0 ? this.perches.get(this.perch)[1] - 10 * this.S : this.maxX;
   }

   /** This frame, the screen wants it to go to {@code x} (e.g. along a progress bar). Call before update. */
   /** Window mode: the pet lives on a panel's top edge (Desktop-pet style), set only while {@link #updateOnWindow} runs. */
   private boolean windowMode;
   private long windowNs;
   /** Set by every update(); the generic panel overlay uses it to skip screens that drive the pet themselves. */
   public boolean touched;
   private State comboNext;

   /**
    * Pet sitting on a panel ("window"): {@code x0..x1} = the panel's top edge at {@code top}. It walks along the edge,
    * sits with its legs over it, and if it lands on the floor (thrown, dropped) it jumps back up.
    */
   public boolean updateOnWindow(int mx, int my, float dt, float sw, float sh, float x0, float x1, float top, float tall) {
      long now = System.nanoTime();
      boolean fresh = now - this.windowNs > 400_000_000L;
      this.windowNs = now;
      float oldS = this.S;
      this.zone(x0, x1);
      this.bubbleBounds(4, sw - 4);
      this.windowMode = true;
      boolean on;
      try {
         on = this.update(mx, my, dt, sh - 4, 4, sw - 4, tall, new float[]{x0, x1, top});
      } finally {
         this.windowMode = false;
      }
      if (!on || this.perches.isEmpty()) return on;
      float[] p = this.perches.get(0);
      boolean free = this.state != State.AIR && this.state != State.HELD && this.state != State.PREP && !this.hopping;
      if (this.perch < 0 && free) {
         float tx = Math.max(p[0] + 30 * this.S, Math.min(p[1] - 30 * this.S, this.x));
         if (fresh || Math.abs(oldS - this.S) > 0.01f) {   // just arrived: already sitting on the window
            this.perch = 0;
            this.x = tx;
            this.y = p[2];
            this.setState(State.SIT, 3f + this.rnd.nextFloat() * 4f);
         } else if (this.state != State.LAND && this.state != State.DIZZY && this.state != State.POKED && this.state != State.TRIP && this.stateTime > 0.4f) {
            this.hop(0, tx);   // back up onto the window
            if (this.rnd.nextFloat() < 0.4f) this.say("hup!", false);
         }
      }
      return on;
   }

   /** Wardrobe: the pet wears the preset you are hovering (call every frame while hovered). */
   public void tryOn(net.minecraft.class_2960 tex, boolean slim) {
      if (tex == null) return;
      if (this.tryTex == null || !this.tryTex.equals(tex)) {
         if (this.isFree() || this.state == State.WALK) this.setState(State.FLEX, 1.4f);
         if (this.rnd.nextFloat() < 0.5f) this.say(this.rnd.nextBoolean() ? "how do I look?" : "ooh, this one", false);
      }
      this.tryTex = tex;
      this.trySlim = slim;
      this.tryNs = System.nanoTime();
   }

   /** Gallery: holds up the picture you are hovering (call every frame while hovered). */
   public void holdUp(net.minecraft.class_2960 tex, float aspect) {
      if (tex == null) return;
      boolean fresh = this.holdTex == null || !this.holdTex.equals(tex) || this.state != State.HOLD;
      this.holdTex = tex;
      this.holdAspect = Math.max(0.5f, Math.min(2.5f, aspect));
      this.holdNs = System.nanoTime();
      if (fresh && (this.isFree() || this.state == State.WALK || this.state == State.HOLD)) {
         this.setState(State.HOLD, 99f);
         if (this.rnd.nextFloat() < 0.35f) this.say(this.rnd.nextBoolean() ? "nice shot!" : "I remember this one", false);
      }
   }

   /** Saves its mood for next time (game closing). */
   public void saveMood() {
      com.turtmod.config.TurtModConfig c = cfg();
      if (c == null) return;
      c.misc.turtPetEnergy = this.energy;
      c.misc.turtPetHappy = this.happy;
   }

   public String debugState() {
      return this.state + " perch=" + this.perch + " x=" + (int) this.x + " y=" + (int) this.y + " S=" + this.S + " hop=" + this.hopping;
   }

   public void target(float x) {
      this.pendingTarget = x;
   }

   /** The open middle (between the cards): where it walks and lies down; the edges are for peeking. */
   public void zone(float left, float right) {
      this.zoneL = left;
      this.zoneR = right;
   }

   private float zoneMin() {
      return this.perch >= 0 || Float.isNaN(this.zoneL) ? this.walkMin() : Math.max(this.minX, Math.min(this.maxX, this.zoneL + 12 * this.S));
   }

   private float zoneMax() {
      return this.perch >= 0 || Float.isNaN(this.zoneR) ? this.walkMax() : Math.max(this.zoneMin(), Math.min(this.maxX, this.zoneR - 12 * this.S));
   }

   private boolean inZone() {
      return this.x >= this.zoneMin() - 2 && this.x <= this.zoneMax() + 2;
   }

   /** On a card or held / flying: drawn in front of the cards. */
   private boolean front() {
      return this.perch >= 0 || this.state == State.HELD || this.state == State.AIR && !(this.hopping && this.hopTarget == -1 && this.vy > 0 && this.groundY - this.y < 30 * this.S);
   }

   private void tick(float dt) {
      this.stateTime += dt;
      this.breathe += dt * (this.state == State.SLEEP ? 0.55f : 1f);
      int hour = java.time.LocalTime.now().getHour();
      boolean late = hour >= 23 || hour < 5;

      // mood drifts
      boolean active = this.state == State.WALK || this.state == State.DANCE || this.state == State.CHEER || this.state == State.AIR;
      if (this.state == State.SLEEP) this.energy = Math.min(1f, this.energy + dt * 0.05f);
      else this.energy = Math.max(0f, this.energy - dt * (active ? 0.012f : 0.003f) * (late ? 2.5f : 1f));
      this.bored = Math.min(1f, this.bored + dt * 0.006f);
      this.happy += (0.55f - this.happy) * dt * 0.01f;

      if (!this.greeted && this.state == State.IDLE && this.stateTime > 0.6f) {
         this.greeted = true;
         this.say(late ? "it's late..." : hour < 11 ? "morning!" : hour >= 18 ? "evening!" : "hi!", true);
         if (!late) this.setState(State.WAVE, 1.6f);
      }

      // the mouse
      float dxm = this.mx - this.x, dym = this.my - (this.y - 48 * this.S);
      float dist = (float) Math.hypot(dxm, dym);
      float moved = Float.isNaN(this.lastMx) ? 0f : (float) Math.hypot(this.mx - this.lastMx, this.my - this.lastMy);
      this.mouseSpeed += (moved / Math.max(dt, 1e-3f) - this.mouseSpeed) * Math.min(1f, dt * 5f);
      boolean mouseMoved = moved > 0.5f;
      this.chaseLeft = Math.max(0f, this.chaseLeft - dt);
      // bored + the cursor is busy close by: plays with it for a while
      if (this.chaseLeft <= 0 && this.bored > 0.45f && this.energy > 0.35f && dist < 200 * this.S && this.mouseSpeed > 120 * this.S && this.isFree() && this.rnd.nextFloat() < dt * 0.5f) {
         this.chaseLeft = 5f + this.rnd.nextFloat() * 3f;
         this.bored = 0.2f;
         this.say("gonna get you!", false);
         this.stateTime = this.stateLen;
      }

      // attention: a calm head. It looks at you when the cursor rests near it, or now and then glances over.
      this.glanceIn -= dt;
      if (this.glanceIn <= 0) {
         this.glanceIn = 6f + this.rnd.nextFloat() * 9f;
         this.glanceLeft = 1.2f + this.rnd.nextFloat();
      }
      this.glanceLeft -= dt;
      boolean wantsLook = this.follow || this.chaseLeft > 0 || this.glanceLeft > 0 || dist < 70 * this.S && this.hoverTime > 0.25f;
      if (this.state == State.SLEEP || this.state == State.LOOK || this.state == State.DANCE || this.state == State.HELD || this.state == State.AIR) wantsLook = false;
      this.attention += ((wantsLook ? 1f : 0f) - this.attention) * Math.min(1f, dt * (wantsLook ? 2.2f : 1.2f));
      float lx = Math.max(-1f, Math.min(1f, dxm / (160f * this.S)));
      float ly = Math.max(-1f, Math.min(1f, dym / (160f * this.S)));
      float k = Math.min(1f, dt * 3f);   // lazy, a little late
      this.lookX += (lx * this.attention - this.lookX) * k;
      this.lookY += (ly * this.attention - this.lookY) * k;

      boolean near = Math.abs(dxm) < 30 * this.S && this.my > this.y - 62 * this.S && this.my < this.y + 4;
      this.hoverTime = near ? this.hoverTime + dt : Math.max(0f, this.hoverTime - dt * 2f);
      if (near && mouseMoved) this.bored = Math.max(0f, this.bored - dt * 0.3f);
      this.trackPetting(mouseMoved);
      this.lastMx = this.mx;
      this.lastMy = this.my;

      switch (this.state) {
         case HELD -> {
            float tx = this.mx - this.grabDX, ty = this.my - this.grabDY;
            float nvx = (tx - this.x) / Math.max(dt, 1e-3f);
            this.vx += (nvx - this.vx) * Math.min(1f, dt * 10f);
            this.x = tx;
            this.y = ty;
            this.trail.addLast(new float[]{this.mx, this.my, System.nanoTime() / 1e9f});
            while (this.trail.size() > 6) this.trail.removeFirst();
            this.facingTarget = 0;
         }
         case AIR -> this.tickAir(dt);
         case PREP -> {
            if (this.stateTime >= this.stateLen) this.launchHop();
         }
         case WALK -> {
            boolean chasing = this.follow || this.chaseLeft > 0 || !Float.isNaN(this.targetX);
            if (!Float.isNaN(this.targetX)) this.walkTo = Math.max(this.walkMin(), Math.min(this.walkMax(), this.targetX));
            else if (chasing) this.walkTo = Math.max(this.walkMin(), Math.min(this.walkMax(), this.mx));
            float dir = Math.signum(this.walkTo - this.x);
            float speed = 34f * this.S * (chasing ? 1.7f : 1f) * (0.75f + this.energy * 0.4f);
            this.x += dir * speed * dt;
            this.walkPhase += dt * 9f / (float) Math.sqrt(this.S) * (chasing ? 1.5f : 1f);
            this.facingTarget = dir * WALK_TURN;
            if (this.perch >= 0 && (this.x < this.walkMin() - 2 || this.x > this.walkMax() + 2)) {   // walked off a card's edge
               this.dropFromPerch();
               break;
            }
            if (!chasing && this.perch < 0 && this.stateTime > 1f && this.rnd.nextFloat() < dt * 0.025f) {   // trips over nothing, now and then
               this.setState(State.TRIP, 1.4f);
               this.squash = 0.4f;
               this.say(this.rnd.nextBoolean() ? "oops" : "who put that there", false);
               this.sound("trip");
               break;
            }
            if (this.walkMayChangeMind && this.stateTime > 1.2f && this.rnd.nextFloat() < dt * 0.4f) {   // changes its mind
               this.walkMayChangeMind = false;
               this.setState(State.LOOK, 1.6f);
               break;
            }
            if (Math.abs(this.walkTo - this.x) < 2 * this.S || this.stateTime > 12) {
               if (this.walkThenPeek) {
                  this.walkThenPeek = false;
                  this.setState(State.PEEK, 3.5f + this.rnd.nextFloat() * 2f);
               } else if (chasing) {
                  this.setState(State.IDLE, 0.35f);
               } else {
                  this.setState(State.IDLE, 1.2f + this.rnd.nextFloat() * 2.5f);
               }
            }
         }
         default -> {
            if (this.y < this.surface() - 0.5f * this.S) {   // nothing under it any more: falls
               this.hopping = false;
               this.setState(State.AIR, 99);
               break;
            }
            if (this.state == State.HOLD && System.nanoTime() - this.holdNs > 250_000_000L) {   // stopped hovering the picture
               this.holdTex = null;
               this.setState(State.IDLE, 0.6f);
            }
            if (this.state == State.MINE || this.state == State.SWORD || this.state == State.SNOWBALL || this.state == State.PEARL || this.state == State.BOW) this.facingTarget = this.propSide * 62f;
            else if (this.state == State.TNT) this.facingTarget = this.stateTime < 1.2f ? this.propSide * 62f : this.stateTime < 1.9f ? -this.propSide * 70f : this.propSide * 20f;
            else if (this.state == State.LIE) this.facingTarget = 90f * this.peekSide;   // side-on, lying along the floor
            else if (this.state == State.PEEK) this.facingTarget = -this.peekSide * 20f;
            else if (this.state == State.POINT) this.facingTarget = this.pointSide * 30f;
            else if (this.state != State.LOOK && this.state != State.DANCE && this.state != State.MINE && this.state != State.SWORD && this.state != State.SNOWBALL && this.state != State.PEARL && this.state != State.BOW) this.facingTarget = 0;
            if (this.state == State.SLEEP) {
               this.zzIn -= dt;
               if (this.zzIn <= 0) {
                  this.zzIn = 1.3f;
                  this.particle(1, this.x + 6 * this.S, this.y - 46 * this.S, 6 * this.S, -14 * this.S, 2.2f);
               }
               if (this.hoverTime > 1.5f || this.energy > 0.98f) {   // wakes up
                  this.setState(State.YAWN, 1.8f);
                  this.say("*yawn*", false);
               }
               break;
            }
            if (this.state == State.DANCE && this.rnd.nextFloat() < dt * 1.5f) {
               this.particle(2, this.x + (this.rnd.nextFloat() - 0.5f) * 30 * this.S, this.y - 50 * this.S, (this.rnd.nextFloat() - 0.5f) * 20 * this.S, -22 * this.S, 1.6f);
            }
            if (this.state == State.PETTED && this.rnd.nextFloat() < dt * 3f) {
               this.particle(0, this.x + (this.rnd.nextFloat() - 0.5f) * 20 * this.S, this.y - 58 * this.S, (this.rnd.nextFloat() - 0.5f) * 14 * this.S, -24 * this.S, 1.3f);
            }
            if (this.state == State.CHEER && this.stateTime < 0.1f) {
               for (int i = 0; i < 4; i++) this.particle(3, this.x + (this.rnd.nextFloat() - 0.5f) * 40 * this.S, this.y - 60 * this.S, (this.rnd.nextFloat() - 0.5f) * 40 * this.S, -30 * this.S, 1.2f);
            }
            boolean free = this.state == State.IDLE || this.state == State.SIT || this.state == State.LOOK || this.state == State.LIE;
            if (free && this.hoverTime > 0.6f && !this.noticed) {   // notices you
               this.noticed = true;
               if (this.state != State.LIE && this.happy > 0.45f && this.rnd.nextFloat() < 0.6f) this.setState(State.WAVE, 1.6f);
               else this.glanceLeft = 2.5f;
            }
            if (this.hoverTime == 0) this.noticed = false;
            if (!Float.isNaN(this.targetX) && Math.abs(this.targetX - this.x) > 8 * this.S && (this.state == State.IDLE || this.state == State.LAND)) this.think();
            this.tickProps(dt);
            if (this.stateTime >= this.stateLen) {
               if (this.state == State.MINE && this.block != null) this.popBlock();
               if (this.state == State.EAT && this.prop != null) {
                  this.energy = Math.min(1f, this.energy + 0.25f);
                  if (this.rnd.nextFloat() < 0.3f) this.sound("burp");
                  if (this.prop.method_7909() == net.minecraft.class_1802.field_8463) {
                     this.happy = Math.min(1f, this.happy + 0.2f);
                     for (int i = 0; i < 6; i++) this.particle(3, this.x + (this.rnd.nextFloat() - 0.5f) * 30 * this.S, this.y - 40 * this.S, (this.rnd.nextFloat() - 0.5f) * 40 * this.S, -30 * this.S, 1.2f);
                  }
               }
               State nx = this.comboNext;
               this.comboNext = null;
               if (nx == State.POINT) this.pointSide = this.rnd.nextBoolean() ? 1 : -1;
               if (nx != null && this.chaseLeft <= 0 && !this.follow) this.setState(nx, nx == State.DANCE ? 3.2f : nx == State.YAWN ? 2.2f : 1.6f);
               else this.think();
               if (nx == null) this.combo();
            }
         }
      }
      if (this.state != State.WALK) this.walkPhase *= Math.max(0f, 1f - dt * 6f);
      this.facing += (this.facingTarget - this.facing) * Math.min(1f, dt * 6f);
      this.squash = Math.max(0f, this.squash - dt * 3.2f);
      this.bubbleLeft -= dt;
      this.bubbleCool -= dt;
      this.tickFlying(dt);
      for (int i = this.parts.size() - 1; i >= 0; i--) {
         float[] p = this.parts.get(i);
         p[1] += p[3] * dt;
         p[2] += p[4] * dt;
         p[3] *= Math.max(0f, 1f - dt * 1.5f);
         if (p[0] == 3) p[4] += 60 * this.S * dt;   // sparkles arc and fall
         p[5] -= dt;
         if (p[5] <= 0) this.parts.remove(i);
      }
   }

   private boolean isFree() {
      return this.state == State.IDLE || this.state == State.SIT || this.state == State.LOOK || this.state == State.LIE || this.state == State.THINK || this.state == State.PEEK;
   }

   private void tickAir(float dt) {
      float prevY = this.y;
      this.vy += GRAVITY * this.S * dt;
      this.x += this.vx * dt;
      this.y += this.vy * dt;
      if (!this.hopping) this.spin += this.spinV * dt;
      if (this.rocketLeft > 0) {   // riding the firework: sparks out the bottom
         this.rocketLeft -= dt;
         for (int i = 0; i < 2; i++) this.particle(8, this.x + (this.rnd.nextFloat() - 0.5f) * 6 * this.S, this.y + 2 * this.S, (this.rnd.nextFloat() - 0.5f) * 40 * this.S, 60 * this.S, 0.45f);
      }
      // falling fast towards the floor: sometimes pulls out a water bucket (MLG)
      if (!this.hopping && !this.mlgTried && this.vy > 480 * this.S && this.groundY - this.y < 90 * this.S && this.groundY - this.y > 25 * this.S) {
         this.mlgTried = true;
         if (this.rnd.nextFloat() < 0.45f) {
            this.mlg = true;
            this.say("MLG!", true);
         }
      }
      if (this.x < this.minX) { this.x = this.minX; this.vx = -this.vx * 0.5f; this.spinV = -this.spinV * 0.6f; }
      if (this.x > this.maxX) { this.x = this.maxX; this.vx = -this.vx * 0.5f; this.spinV = -this.spinV * 0.6f; }
      if (this.vy > 0) {   // lands on a card top when coming down onto it
         for (int i = 0; i < this.perches.size(); i++) {
            float[] p = this.perches.get(i);
            if (this.hopping && this.hopTarget != i) continue;
            if (prevY <= p[2] + 1 && this.y >= p[2] && this.x > p[0] + 6 * this.S && this.x < p[1] - 6 * this.S) {
               this.perch = i;
               this.land(p[2]);
               return;
            }
         }
      }
      if (this.y >= this.groundY) {
         this.perch = -1;
         this.land(this.groundY);
      }
   }

   private void land(float surfaceY) {
      this.y = surfaceY;
      this.rocketLeft = 0;
      if (this.mlg) {   // water bucket clutch: soft landing, splash, cheers
         this.mlg = false;
         this.mlgTried = false;
         for (int i = 0; i < 16; i++) this.particle(9, this.x + (this.rnd.nextFloat() - 0.5f) * 20 * this.S, surfaceY - 2 * this.S, (this.rnd.nextFloat() - 0.5f) * 120 * this.S, -(30 + this.rnd.nextFloat() * 90) * this.S, 0.7f);
         this.sound("splash");
         this.vy = 0;
         this.vx = 0;
         this.spin = 0;
         this.spinV = 0;
         this.hopping = false;
         this.squash = 0.3f;
         this.setState(State.CHEER, 1.8f);
         this.say(this.rnd.nextBoolean() ? "clutch!" : "too easy", true);
         return;
      }
      float impact = Math.min(1f, Math.abs(this.vy) / (700f * this.S));
      if (!this.hopping && Math.abs(this.vy) > 260 * this.S && this.perch < 0) {   // bounce
         this.vy = -this.vy * 0.35f;
         this.vx *= 0.6f;
         this.squash = Math.max(this.squash, impact);
         return;
      }
      this.vy = 0;
      this.vx = 0;
      this.spin = 0;
      this.spinV = 0;
      this.mlgTried = false;
      this.squash = Math.max(this.squash, this.hopping ? 0.35f : impact);
      boolean hard = !this.hopping && impact > 0.45f;
      this.hopping = false;
      if (hard) {
         this.happy = Math.max(0f, this.happy - 0.08f);
         this.setState(State.DIZZY, 2.2f);
         this.sound("bonk");
         this.say(this.rnd.nextBoolean() ? "whoa..." : "ow", false);
      } else {
         this.setState(State.LAND, 0.45f);
         this.sound("land");
      }
   }

   /** Crouch first (anticipation), then jump to {@code target} (perch index, -1 = floor) at {@code tx}. */
   private void hop(int target, float tx) {
      this.hopTarget = target;
      this.walkTo = tx;
      this.setState(State.PREP, 0.28f);
   }

   private void launchHop() {
      float ty = this.hopTarget >= 0 && this.hopTarget < this.perches.size() ? this.perches.get(this.hopTarget)[2] : this.groundY;
      float g = GRAVITY * this.S;
      float apex = Math.min(ty, this.y) - 16 * this.S;
      float up = this.y - apex, down = ty - apex;
      this.vy = -(float) Math.sqrt(2 * g * up);
      float t = (float) (Math.sqrt(2 * up / g) + Math.sqrt(2 * down / g));
      this.vx = (this.walkTo - this.x) / Math.max(0.2f, t);
      this.hopping = true;
      if (this.perch >= 0 && this.hopTarget != this.perch) this.perch = -1;
      this.setState(State.AIR, 99);
   }

   // ───────────────────────────── brain ─────────────────────────────

   /** Picks what to do next: weighted wishes from mood, time and place; recent picks count less. */
   /** Desktop-pet "combo" actions: one action sometimes flows straight into a fitting next one. */
   private void combo() {
      if (this.rnd.nextFloat() > 0.45f) return;
      this.comboNext = switch (this.state) {
         case STRETCH -> State.YAWN;
         case CHEER -> State.DANCE;
         case THINK -> this.rnd.nextBoolean() ? State.SHRUG : State.NOD;
         case LOOK -> State.POINT;
         case DANCE -> State.CHEER;
         case TRIP -> State.FACEPALM;
         case FLEX -> this.rnd.nextBoolean() ? State.CHEER : null;
         default -> null;
      };
      if (this.comboNext == State.YAWN && this.energy > 0.6f) this.comboNext = null;
   }

   /** Starts one of the Minecraft actions with its item(s). Items are made here, never in a static field. */
   private void startProp(State s) {
      net.minecraft.class_1792 it;
      float len;
      switch (s) {
         case EAT -> {
            float r = this.rnd.nextFloat();
            it = r < 0.08f ? net.minecraft.class_1802.field_8463 : r < 0.4f ? net.minecraft.class_1802.field_8279 : r < 0.7f ? net.minecraft.class_1802.field_8423 : net.minecraft.class_1802.field_8229;
            // bits in the food's own colour, like the game's eating particles
            this.crumbColor = r < 0.08f ? 0xFFF2C14E : r < 0.4f ? 0xFFC8302A : r < 0.7f ? 0xFF8A5A2B : 0xFFC9A061;
            len = 3.4f;
            this.propSide = 1f;
         }
         case MINE -> {
            it = net.minecraft.class_1802.field_8377;
            boolean stone = this.rnd.nextBoolean();
            this.block = new net.minecraft.class_1799(stone ? net.minecraft.class_1802.field_20391 : net.minecraft.class_1802.field_8270);
            this.crumbColor = stone ? 0xFF8A8A8A : 0xFF6E5038;
            this.mineHits = 0;
            float mid = (this.walkMin() + this.walkMax()) / 2f;
            this.propSide = this.x < mid ? 1f : -1f;   // mines towards the open side
            len = 4.6f;
         }
         case SWORD -> {
            it = this.rnd.nextFloat() < 0.3f ? net.minecraft.class_1802.field_8091 : net.minecraft.class_1802.field_8802;
            this.propSide = this.rnd.nextBoolean() ? 1f : -1f;
            len = 2.6f;
         }
         case SNOWBALL -> {
            it = net.minecraft.class_1802.field_8543;
            this.propSide = this.mx > this.x ? 1f : -1f;
            len = 1.3f;
         }
         case TNT -> {
            it = net.minecraft.class_1802.field_8884;   // flint and steel
            float mid = (this.walkMin() + this.walkMax()) / 2f;
            this.propSide = this.x < mid ? 1f : -1f;
            this.tntX = Math.max(this.walkMin(), Math.min(this.walkMax(), this.x + this.propSide * 17 * this.u()));
            this.tntItem = new net.minecraft.class_1799(net.minecraft.class_1802.field_8626);
            this.tntBoomed = false;
            len = 3.9f;
         }
         case PEARL -> {
            it = net.minecraft.class_1802.field_8634;
            float lo = this.zoneMin(), hi = this.zoneMax();
            float tx = lo + this.rnd.nextFloat() * Math.max(1f, hi - lo);
            if (Math.abs(tx - this.x) < 70 * this.S) tx = this.x + (this.x > (lo + hi) / 2 ? -110 : 110) * this.S;
            this.pearlTX = Math.max(lo, Math.min(hi, tx));
            this.propSide = Math.signum(this.pearlTX - this.x) == 0 ? 1f : Math.signum(this.pearlTX - this.x);
            this.shotFired = false;
            len = 3f;
         }
         case BOW -> {
            it = net.minecraft.class_1802.field_8102;
            this.propSide = this.mx > this.x ? 1f : -1f;
            this.shotFired = false;
            len = 2.6f;
         }
         case ROCKET -> {
            it = net.minecraft.class_1802.field_8639;
            this.propSide = 1f;
            this.shotFired = false;
            len = 1.4f;
         }
         default -> {   // READ
            it = net.minecraft.class_1802.field_8529;
            this.propSide = 1f;
            len = 5f + this.rnd.nextFloat() * 4f;
         }
      }
      this.prop = new net.minecraft.class_1799(it);
      this.setState(s, len);
      if (s == State.SNOWBALL && this.rnd.nextFloat() < 0.5f) this.say("heads up!", false);
      if (s == State.TNT) this.say(this.rnd.nextBoolean() ? "hehe" : "watch this", false);
      if (s == State.BOW && this.rnd.nextFloat() < 0.5f) this.say("hold still...", false);
      if (s == State.ROCKET) this.say(this.rnd.nextBoolean() ? "to the moon!" : "liftoff!", false);
      if (s == State.EAT && it == net.minecraft.class_1802.field_8463) this.say("ooh, shiny", false);
   }

   private void think() {
      if (this.follow || this.chaseLeft > 0 || !Float.isNaN(this.targetX)) {
         float target = Math.max(this.walkMin(), Math.min(this.walkMax(), Float.isNaN(this.targetX) ? this.mx : this.targetX));
         if (Math.abs(target - this.x) > 20 * this.S) {
            this.walkTo = target;
            this.walkMayChangeMind = false;
            this.walkThenPeek = false;
            this.setState(State.WALK, 99);
         } else {
            this.setState(State.IDLE, 0.35f);   // reached it: reaches up for the cursor (pose)
         }
         return;
      }
      boolean onCard = this.perch >= 0;
      float[] w = new float[State.values().length];
      w[State.WALK.ordinal()] = 2.6f + this.bored * 2f;
      w[State.SIT.ordinal()] = onCard ? 4f : 1.4f + (1f - this.energy) * 2.5f;
      w[State.IDLE.ordinal()] = 1.6f;
      w[State.LOOK.ordinal()] = 1.8f;
      w[State.STRETCH.ordinal()] = 0.8f + (1f - this.energy);
      w[State.YAWN.ordinal()] = (1f - this.energy) * 2.5f;
      w[State.THINK.ordinal()] = 0.8f + this.bored;
      w[State.DANCE.ordinal()] = this.happy > 0.65f ? 1.2f : 0.25f;
      w[State.CHEER.ordinal()] = this.happy * 0.6f;
      w[State.SHRUG.ordinal()] = 0.4f + this.bored * 0.6f;
      w[State.SLEEP.ordinal()] = this.energy < 0.25f ? 6f : 0f;
      w[State.LIE.ordinal()] = onCard || !this.inZone() ? 0f : 1.2f + (1f - this.energy) * 1.5f;
      if (!onCard && !this.inZone()) w[State.WALK.ordinal()] += 6f;   // out by a card (thrown there / peeked): goes back to the middle
      w[State.PEEK.ordinal()] = onCard ? 0f : 0.9f + this.bored;
      w[State.PREP.ordinal()] = onCard ? 1.3f : this.energy > 0.3f ? (this.perches.isEmpty() ? 0.5f : 1.4f + this.bored) : 0f;   // climb up / hop down / a happy hop
      w[State.CLAP.ordinal()] = 0.3f + this.happy * 0.6f;
      w[State.EAT.ordinal()] = this.energy < 0.5f ? 1.3f : 0.35f;
      w[State.MINE.ordinal()] = this.energy > 0.3f ? 0.8f + this.bored * 0.6f : 0f;
      w[State.SWORD.ordinal()] = this.energy > 0.45f ? 0.6f : 0f;
      w[State.SNOWBALL.ordinal()] = this.mx > -500 && Math.abs(this.mx - this.x) > 70 * this.S ? 0.4f + this.bored * 1.2f : 0f;
      w[State.READ.ordinal()] = (1f - this.energy) * 0.9f;
      w[State.FLEX.ordinal()] = this.energy > 0.5f ? 0.45f : 0.1f;
      w[State.FACEPALM.ordinal()] = 0.15f + this.bored * 0.4f;
      w[State.TNT.ordinal()] = !onCard && this.inZone() && this.energy > 0.35f ? 0.45f + this.bored * 0.4f : 0f;
      w[State.PEARL.ordinal()] = !onCard && this.inZone() ? 0.4f : 0f;
      w[State.BOW.ordinal()] = this.mx > -500 && Math.abs(this.mx - this.x) > 80 * this.S ? 0.45f + this.bored * 0.6f : 0f;
      w[State.ROCKET.ordinal()] = !onCard && this.energy > 0.45f ? 0.3f : 0f;
      if (this.windowMode) {   // on a window: no hopping down, no lying, no peeking from cards
         w[State.PREP.ordinal()] = 0f;
         w[State.LIE.ordinal()] = 0f;
         w[State.PEEK.ordinal()] = 0f;
         w[State.TNT.ordinal()] = 0f;
         w[State.PEARL.ordinal()] = 0f;
         w[State.ROCKET.ordinal()] = 0f;
         w[State.SIT.ordinal()] = 5f;
      }
      for (State s : this.recent) w[s.ordinal()] *= 0.3f;
      float sum = 0;
      for (float v : w) sum += v;
      float r = this.rnd.nextFloat() * sum;
      State pick = State.IDLE;
      for (State s : State.values()) {
         r -= w[s.ordinal()];
         if (r <= 0) {
            pick = s;
            break;
         }
      }
      this.recent.addLast(pick);
      while (this.recent.size() > 3) this.recent.removeFirst();
      switch (pick) {
         case WALK -> {
            float lo = this.zoneMin(), hi = this.zoneMax(), span = Math.max(1f, hi - lo);
            this.walkTo = lo + this.rnd.nextFloat() * span;
            if (Math.abs(this.walkTo - this.x) < 30 * this.S) this.walkTo = this.x + (this.x > lo + span / 2 ? -60 : 60) * this.S;
            this.walkTo = Math.max(lo, Math.min(hi, this.walkTo));
            this.walkMayChangeMind = this.rnd.nextFloat() < 0.25f;
            this.walkThenPeek = false;
            this.setState(State.WALK, 99);
         }
         case PEEK -> {   // goes to the nearer edge and peeks out from behind the card there
            this.peekSide = this.x < (this.minX + this.maxX) / 2 ? -1f : 1f;
            this.walkTo = this.peekSide < 0 ? this.minX : this.maxX;
            this.walkMayChangeMind = false;
            this.walkThenPeek = true;
            this.setState(State.WALK, 99);
         }
         case LIE -> {
            this.peekSide = this.x < (this.minX + this.maxX) / 2 ? 1f : -1f;   // faces the middle
            this.setState(State.LIE, 6f + this.rnd.nextFloat() * 8f);
         }
         case EAT, MINE, SWORD, SNOWBALL, READ, TNT, PEARL, BOW, ROCKET -> this.startProp(pick);
         case PREP -> {
            if (onCard) {   // hop down, towards the middle of the screen
               float[] p = this.perches.get(this.perch);
               float mid = (this.minX + this.maxX) / 2f;
               float tx = mid < (p[0] + p[1]) / 2 ? p[0] - 34 * this.S : p[1] + 34 * this.S;
               this.hop(-1, Math.max(this.minX, Math.min(this.maxX, tx)));
            } else if (this.perches.isEmpty()) {   // nothing to climb: a little hop on the spot
               this.hop(-1, this.x);
            } else {
               int i = this.rnd.nextInt(this.perches.size());
               float[] p = this.perches.get(i);
               float tx = Math.max(p[0] + 22 * this.S, Math.min(p[1] - 22 * this.S, this.x));
               if (Math.abs(tx - this.x) > 160 * this.S) {   // too far to jump: walk closer first
                  this.walkTo = Math.max(this.minX, Math.min(this.maxX, tx + (tx > this.x ? -90 : 90) * this.S));
                  this.walkMayChangeMind = false;
                  this.walkThenPeek = false;
                  this.setState(State.WALK, 99);
               } else {
                  this.hop(i, tx);
                  if (this.rnd.nextFloat() < 0.3f) this.say("hup!", false);
               }
            }
         }
         case SIT -> this.setState(State.SIT, 5f + this.rnd.nextFloat() * 7f);
         case SLEEP -> this.setState(State.SLEEP, 30f + this.rnd.nextFloat() * 30f);
         case STRETCH -> this.setState(State.STRETCH, 2.2f);
         case YAWN -> this.setState(State.YAWN, 1.8f);
         case LOOK -> this.setState(State.LOOK, 2.6f);
         case THINK -> {
            this.setState(State.THINK, 2.6f);
            if (this.rnd.nextFloat() < 0.3f) this.say("hmm...", false);
         }
         case DANCE -> this.setState(State.DANCE, 4f);
         case CHEER -> this.setState(State.CHEER, 1.6f);
         case SHRUG -> this.setState(State.SHRUG, 1.3f);
         default -> {
            this.setState(State.IDLE, 2f + this.rnd.nextFloat() * 3f);
            if (this.bored > 0.75f && this.rnd.nextFloat() < 0.4f) {
               this.say(this.rnd.nextBoolean() ? "play something?" : "...", false);
               this.bored = 0.5f;
            }
         }
      }
   }

   /**
    * The screen tells the pet what just happened: welcome, point (pointSide +1/-1), accent, style, nod, done, sad.
    * Ignored while it is held or flying.
    */
   public void react(String what) {
      if (!enabled() || this.x < 0 || this.state == State.HELD || this.state == State.AIR || this.state == State.PREP) return;
      this.bored = 0;
      switch (what) {
         case "welcome" -> this.setState(State.WAVE, 1.8f);
         case "pointRight", "pointLeft" -> {
            this.pointSide = what.equals("pointRight") ? 1f : -1f;
            this.setState(State.POINT, 1.8f);
         }
         case "accent" -> {
            this.setState(State.CHEER, 1.6f);
            this.happy = Math.min(1f, this.happy + 0.1f);
         }
         case "style" -> this.setState(State.STRETCH, 2.2f);
         case "nod" -> this.setState(State.NOD, 0.8f);
         case "cheer" -> {
            this.setState(State.CHEER, 2f);
            this.happy = Math.min(1f, this.happy + 0.15f);
            this.sound("heart");
         }
         case "done" -> {
            this.setState(State.DANCE, 5f);
            this.happy = 1f;
            for (int i = 0; i < 16; i++) {
               this.particle(i % 3 == 0 ? 0 : 3, this.x + (this.rnd.nextFloat() - 0.5f) * 30 * this.S, this.y - 62 * this.S,
                  (this.rnd.nextFloat() - 0.5f) * 120 * this.S, -(40 + this.rnd.nextFloat() * 50) * this.S, 1.8f);
            }
         }
         case "sad" -> {
            this.happy = 0.2f;
            this.setState(State.SIT, 20f);
            this.say(this.rnd.nextBoolean() ? "aw... we got kicked" : "that's sad", true);
         }
         default -> {
         }
      }
   }

   /** A line from the screen (wizard guide): always shown, for {@code secs}. */
   public void talk(String s, float secs) {
      com.turtmod.config.TurtModConfig c = cfg();
      if (!enabled() || c != null && !c.misc.turtPetBubbles) return;
      this.bubble = s;
      this.bubbleLeft = secs;
      this.bubbleCool = Math.max(this.bubbleCool, secs + 4f);
   }

   /** Very soft vanilla sounds (TurtPet Sounds switch). */
   private long lastSoundNs;

   private void sound(String what) {
      com.turtmod.config.TurtModConfig c = cfg();
      if (c == null || !c.misc.turtPetSounds) return;
      long now = System.nanoTime();
      if (now - this.lastSoundNs < 120_000_000L) return;
      this.lastSoundNs = now;
      try {
         float pitch = 0.9f + this.rnd.nextFloat() * 0.25f;
         net.minecraft.class_1109 snd = switch (what) {
            case "poke" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_15197, 1.5f + this.rnd.nextFloat() * 0.3f, 0.18f);
            case "heart" -> net.minecraft.class_1109.method_47978(net.minecraft.class_3417.field_14725, 1.4f + this.rnd.nextFloat() * 0.4f);
            case "bonk" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_15197, 0.6f, 0.22f);
            case "eat" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_20614.comp_349(), 0.9f + this.rnd.nextFloat() * 0.3f, 0.2f);
            case "burp" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_19149, 1f, 0.15f);
            case "hit" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_14658, 1f, 0.15f);
            case "throw" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_14873, 0.6f, 0.15f);
            case "flint" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_15145, 1f, 0.2f);
            case "hiss" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_15079, 1f, 0.18f);
            case "boom" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_15152.comp_349(), 1f, 0.22f);
            case "pearl" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_14757, 0.8f, 0.18f);
            case "teleport" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_14879, 1f, 0.18f);
            case "shoot" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_14600, 1f, 0.18f);
            case "arrowhit" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_15151, 1f, 0.15f);
            case "rocket" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_14702, 1f, 0.2f);
            case "splash" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_14834, 1f, 0.2f);
            case "trip", "land" -> net.minecraft.class_1109.method_4757(net.minecraft.class_3417.field_15197, 0.75f * pitch, 0.1f);
            default -> null;
         };
         if (snd != null) class_310.method_1551().method_1483().method_4873(snd);
      } catch (Throwable ignored) {
      }
   }

   private void say(String s, boolean always) {
      com.turtmod.config.TurtModConfig c = cfg();
      if (c != null && !c.misc.turtPetBubbles) return;
      if (!always && this.bubbleCool > 0) return;
      this.bubble = s;
      this.bubbleLeft = 2.2f;
      this.bubbleCool = 8f;
   }

   private float u() {
      return MODEL_H0 * this.S / 32f;   // screen px per model pixel
   }

   private void tickProps(float dt) {
      float st = this.stateTime, u = this.u();
      switch (this.state) {
         case EAT -> {   // three bites, crumbs
            int bites = (int) (st / 0.9f);
            if (st % 0.9f < dt && st > 0.5f) {
               for (int i = 0; i < 3; i++) this.particle(4, this.x + this.propSide * 3 * u, this.y - 25 * u, (this.rnd.nextFloat() - 0.5f) * 30 * this.S, -10 * this.S, 0.8f);
               if (bites == 1 && this.rnd.nextFloat() < 0.5f) this.say("nom", false);
               this.sound("eat");
            }
         }
         case MINE -> {
            if (st > 0.3f && (st - 0.3f) % 0.55f < dt) {   // pickaxe hits the block
               this.mineHits++;
               for (int i = 0; i < 2; i++) this.particle(4, this.x + this.propSide * 15 * u, this.y - 7 * u, this.propSide * (this.rnd.nextFloat() * 30) * this.S, -25 * this.S * this.rnd.nextFloat(), 0.6f);
               this.sound("hit");
            }
         }
         case TNT -> {
            if (st > 0.8f && st - dt <= 0.8f) this.sound("flint");
            if (st > 0.75f && st < 1.1f && this.rnd.nextFloat() < dt * 25f) this.particle(8, this.tntX, this.surface() - 14 * u, (this.rnd.nextFloat() - 0.5f) * 40 * this.S, -30 * this.S * this.rnd.nextFloat(), 0.4f);
            if (st > 1.15f && st - dt <= 1.15f) {
               this.prop = null;
               this.sound("hiss");
               this.say(this.rnd.nextBoolean() ? "RUN!" : "uh oh", true);
            }
            if (st > 1.2f && st < 1.9f) {   // runs away from it
               this.x = Math.max(this.walkMin(), Math.min(this.walkMax(), this.x - this.propSide * 80 * this.S * dt));
               this.walkPhase += dt * 15f;
            }
            if (st > 1.15f && this.rnd.nextFloat() < dt * 6f) this.particle(6, this.tntX, this.surface() - 16 * u, (this.rnd.nextFloat() - 0.5f) * 10 * this.S, -18 * this.S, 0.9f);
            if (st >= 3.2f && !this.tntBoomed) {   // BOOM: blasts it into the air
               this.tntBoomed = true;
               float bx = this.tntX, by = this.surface() - 8 * u;
               for (int i = 0; i < 14; i++) this.particle(6, bx + (this.rnd.nextFloat() - 0.5f) * 30 * u, by - this.rnd.nextFloat() * 20 * u, (this.rnd.nextFloat() - 0.5f) * 90 * this.S, -(20 + this.rnd.nextFloat() * 70) * this.S, 1.1f);
               for (int i = 0; i < 14; i++) this.particle(8, bx, by, (this.rnd.nextFloat() - 0.5f) * 220 * this.S, -(40 + this.rnd.nextFloat() * 160) * this.S, 0.6f);
               this.sound("boom");
               this.tntX = Float.NaN;
               this.perch = -1;
               this.hopping = false;
               this.vx = -this.propSide * (240 + this.rnd.nextFloat() * 120) * this.S;
               this.vy = -(430 + this.rnd.nextFloat() * 90) * this.S;
               this.spinV = -this.propSide * 7f;
               this.setState(State.AIR, 99);
               this.say(this.rnd.nextBoolean() ? "worth it" : "WHEEE", true);
            }
         }
         case PEARL -> {
            if (!this.shotFired && st >= 0.5f) {   // throws the pearl where it wants to be
               this.shotFired = true;
               float hx = this.x + this.propSide * 4 * u, hy = this.y - 30 * u;
               float tx = this.pearlTX, ty = this.surface() - 3 * u, time = 0.8f, g = 500 * this.S;
               this.shots.add(new float[]{hx, hy, (tx - hx) / time, (ty - hy) / time - 0.5f * g * time, time, 0, 0, 0});
               this.prop = null;
               this.sound("pearl");
            }
         }
         case BOW -> {
            if (!this.shotFired && st >= 1.5f) {   // lets the arrow go at the cursor
               this.shotFired = true;
               float hx = this.x + this.propSide * 10 * u, hy = this.y - 22 * u;
               float tx = Math.max(this.stageL, Math.min(this.stageR, this.mx)), ty = Math.max(20, Math.min(this.groundY, this.my));
               float time = 0.35f, g = 500 * this.S;
               this.shots.add(new float[]{hx, hy, (tx - hx) / time, (ty - hy) / time - 0.5f * g * time, time + 1.6f, 1, 0, 0});
               this.sound("shoot");
            }
         }
         case ROCKET -> {
            if (st > 0.6f && this.rnd.nextFloat() < dt * 20f) this.particle(8, this.x, this.y - 2 * u, (this.rnd.nextFloat() - 0.5f) * 30 * this.S, -10 * this.S, 0.4f);
            if (!this.shotFired && st >= 1f) {   // lights it and rides it up
               this.shotFired = true;
               this.prop = null;
               this.perch = -1;
               this.hopping = true;
               this.hopTarget = -1;
               this.vy = -(float) Math.sqrt(2 * GRAVITY * this.S * Math.min(95 * this.S, Math.max(20f, this.groundY - 130 * this.S)));
               this.vx = (this.rnd.nextFloat() - 0.5f) * 60 * this.S;
               this.rocketLeft = 0.7f;
               this.sound("rocket");
               this.setState(State.AIR, 99);
            }
         }
         case SNOWBALL -> {
            if (this.prop != null && st >= 0.5f) {   // let go
               float hx = this.x + this.propSide * 4 * u, hy = this.y - 30 * u;
               float tx = this.mx, ty = this.my;
               float time = 0.7f, g = 500 * this.S;
               this.balls.add(new float[]{hx, hy, (tx - hx) / time, (ty - hy) / time - 0.5f * g * time, 1.4f});
               this.prop = null;
               this.sound("throw");
            }
         }
         default -> {
         }
      }
      if (this.state != State.EAT && this.state != State.MINE && this.state != State.SWORD && this.state != State.SNOWBALL && this.state != State.READ && this.state != State.TNT && this.state != State.PEARL && this.state != State.BOW && this.state != State.ROCKET) this.prop = null;
      if (this.state != State.TNT && this.state != State.AIR) this.tntX = Float.NaN;
      if (this.state != State.MINE) this.block = null;
   }

   private void popBlock() {
      float u = this.u();
      this.dropX = this.x + this.propSide * 15 * u;
      this.dropY = this.surface() - 6 * u;
      this.dropVy = -160 * this.S;
      this.dropLife = 2.2f;
      float r = this.rnd.nextFloat();
      this.drop = new net.minecraft.class_1799(r < 0.25f ? net.minecraft.class_1802.field_8477 : this.block.method_7909());
      for (int i = 0; i < 6; i++) this.particle(4, this.dropX, this.dropY, (this.rnd.nextFloat() - 0.5f) * 60 * this.S, -40 * this.S * this.rnd.nextFloat(), 0.7f);
      if (r < 0.25f) {
         this.say(this.rnd.nextBoolean() ? "DIAMONDS!" : "yes!!", true);
         this.comboNext = State.CHEER;
      }
      this.block = null;
      this.prop = null;
   }

   /** Moves snowballs and the dropped item (called every frame from tick). */
   private void tickFlying(float dt) {
      float g = 500 * this.S;
      for (int i = this.balls.size() - 1; i >= 0; i--) {
         float[] b = this.balls.get(i);
         b[0] += b[2] * dt;
         b[1] += b[3] * dt;
         b[3] += g * dt;
         b[4] -= dt;
         if (b[4] <= 0.7f) {   // reached where the cursor was: poof
            for (int k = 0; k < 7; k++) this.particle(5, b[0], b[1], (this.rnd.nextFloat() - 0.5f) * 90 * this.S, (this.rnd.nextFloat() - 0.7f) * 70 * this.S, 0.6f);
            this.balls.remove(i);
         }
      }
      for (int i = this.shots.size() - 1; i >= 0; i--) {
         float[] b = this.shots.get(i);
         float flight = b[5] == 1 ? 1.6f : 0f;
         if (b[7] == 0) {
            b[0] += b[2] * dt;
            b[1] += b[3] * dt;
            b[3] += g * dt;
            b[6] = (float) Math.toDegrees(Math.atan2(b[3], b[2]));
            if (b[5] == 0 && this.rnd.nextFloat() < dt * 20f) this.particle(7, b[0], b[1], 0, 0, 0.5f);
         }
         b[4] -= dt;
         if (b[7] == 0 && b[4] <= flight) {   // arrived
            b[7] = 1;
            if (b[5] == 0) {   // ender pearl: teleports there
               for (int k = 0; k < 16; k++) this.particle(7, this.x + (this.rnd.nextFloat() - 0.5f) * 16 * this.S, this.y - this.rnd.nextFloat() * 60 * this.S, (this.rnd.nextFloat() - 0.5f) * 30 * this.S, -(10 + this.rnd.nextFloat() * 30) * this.S, 0.9f);
               if (this.state == State.PEARL && !Float.isNaN(this.pearlTX)) {
                  this.x = this.pearlTX;
                  this.squash = 0.5f;
                  this.setState(State.LAND, 0.6f);
                  if (this.rnd.nextFloat() < 0.5f) this.say(this.rnd.nextBoolean() ? "nyoom" : "teleported!", false);
               }
               this.pearlTX = Float.NaN;
               for (int k = 0; k < 16; k++) this.particle(7, b[0] + (this.rnd.nextFloat() - 0.5f) * 16 * this.S, b[1] - this.rnd.nextFloat() * 60 * this.S, (this.rnd.nextFloat() - 0.5f) * 30 * this.S, -(10 + this.rnd.nextFloat() * 30) * this.S, 0.9f);
               this.sound("teleport");
               this.shots.remove(i);
               continue;
            }
            this.sound("arrowhit");   // arrow: sticks where the cursor was
            if (this.rnd.nextFloat() < 0.5f) this.say(this.rnd.nextBoolean() ? "bullseye!" : "headshot", false);
         }
         if (b[4] <= 0) this.shots.remove(i);
      }
      if (this.drop != null) {
         this.dropLife -= dt;
         this.dropVy += g * dt;
         this.dropY += this.dropVy * dt;
         float floor = this.surface() - 5 * this.u();
         if (this.dropY > floor) {
            this.dropY = floor;
            this.dropVy = -this.dropVy * 0.35f;
         }
         if (this.dropLife <= 0) this.drop = null;
      }
   }

   private void item(class_332 ctx, net.minecraft.class_1799 st, float cx, float cy, float size, float rotDeg, boolean flip) {
      var m = ctx.method_51448();
      m.pushMatrix();
      m.translate(cx, cy);
      if (rotDeg != 0) m.rotate((float) Math.toRadians(rotDeg));
      m.scale((flip ? -1f : 1f) * size / 16f, size / 16f);
      ctx.method_51445(st, -8, -8);
      m.popMatrix();
   }

   /** Items in its hands etc., drawn right after the model. */
   private void drawProps(class_332 ctx) {
      float u = this.u(), st = this.stateTime, side = this.propSide;
      if (this.block != null) {   // the block being mined, shaking on each hit, cracking
         float shake = (float) Math.max(0, Math.sin((st - 0.3f) / 0.55f * Math.PI * 2)) * 0.6f * u;
         float bs = 15 * u, bx = this.x + side * 15 * u, by = this.surface() - bs / 2f;
         this.item(ctx, this.block, bx + shake, by, bs * 1.05f, 0, false);
         int cracks = (int) Math.min(5, this.mineHits);
         for (int i = 0; i < cracks; i++) {   // little dark cracks spreading
            float a = i * 1.7f;
            Paint.rect(ctx, bx - bs * 0.3f + (float) Math.cos(a) * bs * 0.2f, by - bs * 0.2f + (float) Math.sin(a * 1.3f) * bs * 0.25f, bs * 0.28f, Math.max(1f, u * 0.7f), 0x99000000);
         }
      }
      if (this.drop != null) {
         float bob = (float) Math.sin(st * 4) * 1.5f * u;
         this.item(ctx, this.drop, this.dropX, this.dropY + bob, 9 * u, 0, false);
      }
      for (float[] b : this.balls) this.item(ctx, new net.minecraft.class_1799(net.minecraft.class_1802.field_8543), b[0], b[1], 7 * u, b[4] * 400, false);
      if (!Float.isNaN(this.tntX) && this.tntItem != null && this.state == State.TNT) {   // the TNT block; flashes white once lit
         float bs = 15 * u, by = this.surface() - bs / 2f;
         float swell = st > 2.6f ? 1f + (st - 2.6f) * 0.15f : 1f;
         this.item(ctx, this.tntItem, this.tntX, by, bs * 1.05f * swell, 0, false);
         if (st > 1.15f && Math.sin(st * (8f + (st - 1.15f) * 7f)) > 0) Paint.rect(ctx, this.tntX - bs * swell / 2f, by - bs * swell / 2f, bs * swell, bs * swell, 0x99FFFFFF);
      }
      for (float[] b : this.shots) {   // pearls spin; arrows point along their flight and stay stuck
         if (b[5] == 0) {
            if (this.shotPearl == null) this.shotPearl = new net.minecraft.class_1799(net.minecraft.class_1802.field_8634);
            this.item(ctx, this.shotPearl, b[0], b[1], 7 * u, b[4] * 500, false);
         } else {
            if (this.shotArrow == null) this.shotArrow = new net.minecraft.class_1799(net.minecraft.class_1802.field_8107);
            this.item(ctx, this.shotArrow, b[0], b[1], 11 * u, b[6] + 45f, false);
         }
      }
      if (this.state == State.AIR && (this.mlg || this.rocketLeft > 0)) {
         if (this.mlg) {
            if (this.bucket == null) this.bucket = new net.minecraft.class_1799(net.minecraft.class_1802.field_8705);
            this.item(ctx, this.bucket, this.x + 6 * u, this.y - 4 * u, 10 * u, 0, false);
         } else {
            if (this.rocketItem == null) this.rocketItem = new net.minecraft.class_1799(net.minecraft.class_1802.field_8639);
            this.item(ctx, this.rocketItem, this.x + 5 * u, this.y - 40 * u, 11 * u, -45f, false);
         }
      }
      if (this.state == State.HOLD && this.holdTex != null) {   // the picture, held up in front of its chest
         float pw = 30 * u, ph = pw / this.holdAspect;
         float px = this.x - pw / 2f, py = this.y - 30 * u - ph / 2f + (float) Math.sin(st * 2) * 0.6f * u;
         Paint.rect(ctx, px - u, py - u, pw + 2 * u, ph + 2 * u, 0xFFEDEDED);
         ctx.method_25290(net.minecraft.class_10799.field_56883, this.holdTex, Math.round(px), Math.round(py), 0f, 0f, Math.round(pw), Math.round(ph), Math.round(pw), Math.round(ph));
         return;
      }
      if (this.prop == null) return;
      switch (this.state) {
         case EAT -> {   // food at its mouth, smaller with each bite
            float k = 1f - Math.min(0.6f, ((int) (st / 0.9f)) * 0.2f);
            float lift = Math.min(1f, st / 0.3f);
            this.item(ctx, this.prop, this.x + 3 * u, this.y - 18 * u - 6 * u * lift + (float) Math.abs(Math.sin(st * 9)) * u, 10 * u * k, 0, false);
         }
         case READ -> this.item(ctx, this.prop, this.x, this.y - 19 * u, 11 * u, 0, false);
         case TNT -> {   // flint and steel at the TNT
            if (st < 1.15f) {
               float turn = Math.abs((float) Math.sin(Math.toRadians(this.facing)));
               this.item(ctx, this.prop, this.x + side * 10 * u * turn, this.y - 13 * u, 9 * u, side * 20f, side < 0);
            }
         }
         case BOW -> {   // held upright in the front hand, string towards it, curve towards the target
            float turn = Math.abs((float) Math.sin(Math.toRadians(this.facing)));
            this.item(ctx, this.prop, this.x + side * 12 * u * turn, this.y - 23 * u, 14 * u, side > 0 ? 135f : -45f, false);
            if (!this.shotFired) {   // the arrow on the string, pulled back
               if (this.shotArrow == null) this.shotArrow = new net.minecraft.class_1799(net.minecraft.class_1802.field_8107);
               float pull = Math.min(1f, st / 1.2f) * 4 * u;
               this.item(ctx, this.shotArrow, this.x + side * (12 * u * turn - pull), this.y - 23 * u, 11 * u, side > 0 ? 45f : -135f, false);
            }
         }
         case ROCKET -> this.item(ctx, this.prop, this.x + 5 * u, this.y - 40 * u, 11 * u, -45f, false);
         case MINE, SWORD, SNOWBALL, PEARL -> {   // in the hand at the end of the swinging arm
            // the arm swings in the direction it faces, so on screen its sideways reach shrinks with the turn
            float a = this.armAngle;
            float turn = Math.abs((float) Math.sin(Math.toRadians(this.facing)));
            float sx = this.x, sy = this.y - 22 * u;
            float hx = sx + side * (float) Math.sin(a) * 9 * u * turn, hy = sy + (float) Math.cos(a) * 9 * u;
            if (this.state == State.SNOWBALL || this.state == State.PEARL) {
               this.item(ctx, this.prop, hx, hy, 6 * u, 0, false);
            } else {   // a tool: handle in the hand, pointing on along the arm
               float dirDeg = (float) Math.toDegrees(Math.atan2(hy - sy, hx - sx + side * 0.001f));
               float off = 2.5f * u;
               float cx = hx + (float) Math.cos(Math.toRadians(dirDeg)) * off, cy = hy + (float) Math.sin(Math.toRadians(dirDeg)) * off;
               this.item(ctx, this.prop, cx, cy, 12 * u, dirDeg + 45f, false);
            }
         }
         default -> {
         }
      }
   }

   // new Minecraft moves (TNT, ender pearl, bow, firework, MLG water bucket)
   private float tntX = Float.NaN;
   private boolean tntBoomed, shotFired, mlg, mlgTried;
   private float rocketLeft;
   private net.minecraft.class_1799 tntItem, shotPearl, shotArrow, bucket, rocketItem;
   /** Flying pearls / arrows: x, y, vx, vy, life, kind (0 pearl, 1 arrow), angle, stuck. */
   private final List<float[]> shots = new ArrayList<>();
   private float pearlTX = Float.NaN;

   /** The swinging arm's angle from hanging down (0) to straight up (PI), set by pose() for the hand items. */
   private float armAngle;

   /** kind: 0 heart, 1 Zz, 2 note, 3 sparkle, 4 crumb/chip, 5 snow. */
   private void particle(int kind, float px, float py, float pvx, float pvy, float life) {
      if (this.parts.size() > 60) return;
      this.parts.add(new float[]{kind, px, py, pvx, pvy, life, life});
   }

   /** Petting = wiggling the mouse back and forth on its head. */
   private void trackPetting(boolean moved) {
      if (!moved || this.pressed || this.state == State.HELD || this.state == State.AIR) return;
      boolean lying = this.state == State.LIE;
      float headTop = this.y - (lying ? 27 : this.state == State.SIT || this.state == State.SLEEP ? 50 : 62) * this.S;
      float headX = lying ? this.x + this.peekSide * 9 * this.u() : this.x;
      boolean onHead = Math.abs(this.mx - headX) < 9 * this.S && this.my > headTop && this.my < headTop + 22 * this.S;
      if (!onHead) {
         this.petStrokes.clear();
         return;
      }
      float dir = Math.signum(this.mx - this.lastMx);
      if (dir != 0 && dir != this.lastDir) {
         this.lastDir = dir;
         long now = System.currentTimeMillis();
         this.petStrokes.addLast(now);
         while (!this.petStrokes.isEmpty() && now - this.petStrokes.peekFirst() > 1200) this.petStrokes.removeFirst();
         if (this.petStrokes.size() >= 4 && this.state != State.PETTED) {
            this.petStrokes.clear();
            this.happy = Math.min(1f, this.happy + 0.15f);
            this.bored = 0f;
            if (this.state == State.SLEEP) this.energy = Math.max(this.energy, 0.5f);
            this.setState(State.PETTED, 2.2f); this.sound("heart");
            this.say(this.rnd.nextBoolean() ? "aww" : "hehe", false);
         }
      }
   }

   // ───────────────────────────── pose ─────────────────────────────

   private void pose(class_591 m) {
      m.method_63514();   // rest pose
      class_630 root = m.method_63512();
      class_630 head = m.field_3398, body = m.field_3391, ra = m.field_3401, la = m.field_27433, rl = m.field_3392, ll = m.field_3397;
      float t = this.breathe * this.breatheRate, st = this.stateTime;
      // breathing: slow in, quicker out; arms drift off the sides a little
      float br = (float) Math.sin(t + Math.sin(t) * 0.35f);
      ra.field_3674 += 0.05f + br * 0.025f;
      la.field_3674 -= 0.05f + br * 0.025f;
      head.field_3654 += br * 0.02f;
      root.field_3674 += (float) Math.sin(this.breathe * 0.23f) * 0.03f;   // slow weight shift
      // head: calm look at the cursor, limited
      head.field_3675 = LOOK_SIGN * this.lookX * 0.45f;
      head.field_3654 += this.lookY * 0.28f;

      switch (this.state) {
         case WALK -> {
            float s = (float) Math.sin(this.walkPhase), c = (float) Math.cos(this.walkPhase);
            boolean run = this.follow || this.chaseLeft > 0;
            float leg = run ? 1.05f : 0.75f, arm = run ? 0.95f : 0.6f;
            rl.field_3654 = s * leg;
            ll.field_3654 = -s * leg;
            ra.field_3654 = -s * arm;
            la.field_3654 = s * arm;
            root.field_3656 -= Math.abs(c) * (run ? 1.8f : 0.8f);
            if (run) {   // leans into the run, elbows out
               root.field_3654 = 0.16f;
               ra.field_3674 = 0.15f;
               la.field_3674 = -0.15f;
            }
            head.field_3675 *= 0.3f;
         }
         case IDLE -> {
            if (this.chaseLeft > 0 && this.my < this.y - 40 * this.S && Math.abs(this.mx - this.x) < 40 * this.S) {   // reaches for the cursor
               ra.field_3654 = -2.6f;
               ra.field_3674 = 0.1f + (float) Math.sin(st * 9f) * 0.12f;
               root.field_3656 -= (float) Math.abs(Math.sin(st * 6f)) * 1.5f;
            }
         }
         case SIT -> this.poseSit(m, root, br, st);
         case SLEEP -> {
            this.poseSit(m, root, br, st * 0.3f);
            head.field_3654 = 0.5f + br * 0.04f;
            head.field_3675 = 0;
            head.field_3674 = 0.12f;
            ra.field_3654 = -0.25f;
            la.field_3654 = -0.25f;
         }
         case LIE -> {   // Desktop Mate style: flat on its tummy along the floor, side-on, chin over the forearms, shins kicking
            root.field_3654 = 1.37f;                       // body almost flat, chest a little up
            root.field_3674 = 0f;
            root.field_3656 += 19.5f;                      // down onto the floor
            root.field_3655 -= 9f;                         // forward, so the body is centred on it
            float kick = (float) Math.sin(st * 2.4f);
            rl.field_3654 = 1.55f + kick * 0.4f;          // shins up behind, kicking
            ll.field_3654 = 1.55f - kick * 0.4f;
            rl.field_3675 = 0f;
            ll.field_3675 = 0f;
            ra.field_3654 = -2.2f;                         // forearms forward-down on the floor, below the chin
            la.field_3654 = -2.2f;
            ra.field_3674 = 0.1f;
            la.field_3674 = -0.1f;
            // the head is turned to look at you after the rest of the pose (see the end of pose())
         }
         case PEEK -> {   // leans in from the edge, curious
            float in = Math.min(1f, st / 0.6f) * Math.min(1f, (this.stateLen - st) / 0.5f);
            root.field_3674 = this.peekSide * 0.32f * in;
            head.field_3674 = this.peekSide * 0.22f * in;
            head.field_3654 -= 0.05f * in;
            if (st > 1.2f && st < 2.4f) {   // small wave with the inner hand
               float v = (1.6f + (float) Math.sin(st * 12f) * 0.25f) * Math.min(1f, (st - 1.2f) / 0.2f) * Math.min(1f, (2.4f - st) / 0.2f);
               if (this.peekSide > 0) ra.field_3674 += v;   // the hand nearer the middle of the screen
               else la.field_3674 -= v;
            }
         }
         case WAVE -> {
            float up = Math.min(1f, st / 0.18f) * Math.min(1f, (this.stateLen - st) / 0.2f);
            ra.field_3674 += up * (2.5f + (float) Math.sin(st * 13f) * 0.35f);
            body.field_3674 = up * 0.05f;
            head.field_3674 = up * -0.08f;
         }
         case HELD -> {
            float sway = Math.max(-0.6f, Math.min(0.6f, -this.vx * 0.0015f / this.S));
            root.field_3674 = sway;
            float k = (float) Math.sin(st * 11f);
            rl.field_3654 = 0.35f * k - sway * 0.8f;
            ll.field_3654 = -0.35f * k - sway * 0.8f;
            ra.field_3674 = 0.6f + 0.2f * (float) Math.sin(st * 9f);
            la.field_3674 = -0.6f - 0.2f * (float) Math.sin(st * 9f + 1);
            head.field_3654 = -0.25f;
         }
         case PREP -> {   // crouch, arms back
            float k = Math.min(1f, st / this.stateLen);
            root.field_3656 += 3f * k;
            ra.field_3654 = 0.7f * k;
            la.field_3654 = 0.7f * k;
            rl.field_3654 = -0.3f * k;
            ll.field_3654 = -0.3f * k;
            head.field_3654 = -0.15f * k;
         }
         case AIR -> {
            if (this.mlg) {   // bucket held down at the ground
               ra.field_3654 = -0.6f;
               la.field_3674 = -1.2f;
               head.field_3654 = 0.5f;
            } else if (this.rocketLeft > 0) {   // riding the firework: one arm up holding it
               ra.field_3654 = -2.95f;
               la.field_3674 = -0.9f;
               rl.field_3654 = -0.2f;
               ll.field_3654 = 0.2f;
            } else if (this.hopping) {   // a jump: arms up, legs tucked
               ra.field_3654 = -2.4f;
               la.field_3654 = -2.4f;
               ra.field_3674 = 0.3f;
               la.field_3674 = -0.3f;
               rl.field_3654 = -0.5f;
               ll.field_3654 = 0.2f;
            } else {
               root.field_3674 = this.spin;
               ra.field_3674 = 1.3f + (float) Math.sin(st * 20f) * 0.3f;
               la.field_3674 = -1.3f - (float) Math.sin(st * 20f + 1) * 0.3f;
               rl.field_3674 = 0.4f;
               ll.field_3674 = -0.4f;
            }
         }
         case DIZZY -> {
            root.field_3674 = (float) Math.sin(st * 5f) * 0.12f;
            head.field_3674 = (float) Math.sin(st * 6f) * 0.25f;
            head.field_3654 = 0.15f;
            ra.field_3674 = 0.25f;
            la.field_3674 = -0.25f;
         }
         case POKED -> {
            float k = Math.max(0f, 1f - st / 0.35f);
            root.field_3654 = 0.25f * k;
            ra.field_3654 = -1.1f * k;
            la.field_3654 = -1.1f * k;
            if (st > 0.35f) {   // then giggles
               float g = (float) Math.sin(st * 30f) * 0.05f * Math.max(0f, 1f - (st - 0.35f) / 0.8f);
               body.field_3674 = g;
               head.field_3674 = g * 2;
            }
         }
         case PETTED -> {   // leans into your hand
            head.field_3654 = 0.25f;
            head.field_3674 = (float) Math.sin(st * 4f) * 0.18f;
            root.field_3674 = (float) Math.sin(st * 4f) * 0.05f;
            ra.field_3654 = -0.3f;
            la.field_3654 = -0.3f;
         }
         case STRETCH -> {
            float up = Math.min(1f, st / 0.5f) * Math.min(1f, (this.stateLen - st) / 0.5f);
            ra.field_3674 += up * 2.75f;
            la.field_3674 -= up * 2.75f;
            head.field_3654 = -0.35f * up;
            root.field_37939 = 1f + 0.04f * up;
            root.field_3656 -= 1.5f * up;
         }
         case YAWN -> {
            float up = Math.min(1f, st / 0.3f) * Math.min(1f, (this.stateLen - st) / 0.4f);
            ra.field_3654 = -2.1f * up;
            ra.field_3675 = 0.35f * up;
            head.field_3654 = -0.3f * up;
            la.field_3674 -= 0.25f * up;
         }
         case LOOK -> {   // looks around
            head.field_3675 = (float) Math.sin(st * 1.5f) * 0.75f;
            head.field_3654 = -0.08f;
            this.facingTarget = (float) Math.sin(st * 1.5f) * 15f;
         }
         case THINK -> {   // hand on chin
            ra.field_3654 = -1.9f;
            ra.field_3675 = -0.5f;
            head.field_3674 = 0.15f;
            head.field_3654 = -0.15f + (float) Math.sin(st * 1.2f) * 0.05f;
            la.field_3654 = -0.5f;
            la.field_3675 = 0.6f;
         }
         case CHEER -> {
            float pump = (float) Math.abs(Math.sin(st * 8f));
            ra.field_3674 += 2.3f + pump * 0.4f;
            la.field_3674 -= 2.3f + pump * 0.4f;
            root.field_3656 -= pump * 3f;
            head.field_3654 = -0.2f;
         }
         case DANCE -> {
            float b = st * 6.5f;
            root.field_3674 = (float) Math.sin(b) * 0.14f;
            root.field_3656 -= (float) Math.abs(Math.sin(b)) * 1.5f;
            ra.field_3654 = -1.2f + (float) Math.sin(b) * 0.8f;
            la.field_3654 = -1.2f - (float) Math.sin(b) * 0.8f;
            rl.field_3654 = (float) Math.max(0, Math.sin(b)) * -0.5f;
            ll.field_3654 = (float) Math.max(0, -Math.sin(b)) * -0.5f;
            head.field_3674 = (float) Math.sin(b + 0.6f) * 0.15f;
            head.field_3675 = 0;
            this.facingTarget = (float) Math.sin(st * 1.6f) * 25f;
         }
         case POINT -> {   // points at what the screen is explaining (with the arm on that side)
            float up = Math.min(1f, st / 0.25f) * Math.min(1f, (this.stateLen - st) / 0.3f);
            class_630 arm = this.pointSide > 0 ? la : ra;
            arm.field_3654 = -1.5f * up;
            arm.field_3675 = this.pointSide * -0.35f * up;
            head.field_3675 = 0;
            head.field_3674 = this.pointSide * -0.08f * up;
         }
         case NOD -> {
            head.field_3654 = (float) Math.sin(st * 10f) * 0.22f * Math.max(0f, 1f - st / this.stateLen);
         }
         case EAT -> {   // hand to mouth, chewing
            float lift = Math.min(1f, st / 0.3f) * Math.min(1f, (this.stateLen - st) / 0.3f);
            ra.field_3654 = -1.75f * lift;
            ra.field_3675 = -0.45f * lift;
            head.field_3654 = 0.12f * lift + (float) Math.abs(Math.sin(st * 9f)) * 0.06f;
            head.field_3675 *= 0.3f;
         }
         case READ -> {   // a book in both hands, looking down, a page now and then
            ra.field_3654 = -0.95f;
            la.field_3654 = -0.95f;
            ra.field_3675 = -0.35f;
            la.field_3675 = 0.35f;
            head.field_3654 = 0.38f + (float) Math.sin(st * 0.8f) * 0.03f;
            head.field_3675 = (float) Math.sin(st * 0.5f) * 0.12f;
            if (st % 3f < 0.35f) la.field_3675 += 0.35f * (float) Math.sin(st % 3f / 0.35f * Math.PI);   // turns a page
         }
         case HOLD -> {   // holds a picture up for you to see
            ra.field_3654 = -1.45f;
            la.field_3654 = -1.45f;
            ra.field_3675 = -0.5f;
            la.field_3675 = 0.5f;
            head.field_3674 = (float) Math.sin(st * 1.3f) * 0.08f;
            head.field_3654 -= 0.05f;
         }
         case MINE, SWORD, SNOWBALL, PEARL -> {
            class_630 arm = this.propSide > 0 ? ra : la;
            float a;
            if (this.state == State.MINE) {   // overhead swing down onto the block
               float ph = st < 0.3f ? 0f : ((st - 0.3f) % 0.55f) / 0.55f;
               a = st < 0.3f ? 2.6f * st / 0.3f : ph < 0.45f ? 2.6f - 1.4f * (ph / 0.45f) * (ph / 0.45f) : 1.2f + 1.4f * (ph - 0.45f) / 0.55f;
               root.field_3654 = 0.08f + (ph < 0.45f ? 0.06f * ph / 0.45f : 0.06f);
            } else if (this.state == State.SWORD) {   // quick combo: up, slash, slash
               float ph = (st % 0.42f) / 0.42f;
               a = ph < 0.35f ? 0.6f + 2.2f * ph / 0.35f : 2.8f - 2.4f * (float) Math.sin((ph - 0.35f) / 0.65f * Math.PI / 2);
               root.field_3656 -= (float) Math.abs(Math.sin(st * 7.5f)) * 1.2f;
               if (st % 0.42f < 0.02f) this.particle(3, this.x + this.propSide * 14 * this.u(), this.y - 26 * this.u(), this.propSide * 30 * this.S, -10 * this.S, 0.35f);
            } else if (this.state == State.PEARL && st > 1.0f) {   // watches it fly
               a = 0.2f;
            } else {   // wind up behind, then throw
               a = st < 0.45f ? 2.9f * st / 0.45f : Math.max(0.9f, 2.9f - (st - 0.45f) * 14f);
               root.field_3654 = st < 0.45f ? -0.08f : 0.12f;
            }
            this.armAngle = a;
            arm.field_3654 = -a;
            head.field_3675 *= 0.2f;
         }
         case TNT -> {
            if (st < 0.6f) {   // crouches, sets the TNT down
               float k = Math.min(1f, st / 0.3f);
               root.field_3656 += 3f * k;
               root.field_3654 = 0.25f * k;
               (this.propSide > 0 ? ra : la).field_3654 = -0.9f * k;
            } else if (st < 1.15f) {   // strikes the flint and steel at it
               root.field_3656 += 3f;
               root.field_3654 = 0.25f;
               (this.propSide > 0 ? ra : la).field_3654 = -1.1f + (float) Math.sin(st * 26f) * 0.25f;
            } else if (st < 1.9f) {   // runs!
               float s2 = (float) Math.sin(this.walkPhase);
               rl.field_3654 = s2 * 1.05f;
               ll.field_3654 = -s2 * 1.05f;
               ra.field_3654 = -s2 * 0.95f;
               la.field_3654 = s2 * 0.95f;
               root.field_3654 = 0.16f;
               root.field_3656 -= Math.abs((float) Math.cos(this.walkPhase)) * 1.8f;
            } else {   // ducks, hands over its head
               root.field_3656 += 5f;
               rl.field_3654 = -0.6f;
               ll.field_3654 = -0.6f;
               ra.field_3654 = -2.75f;
               la.field_3654 = -2.75f;
               ra.field_3674 = -0.35f;
               la.field_3674 = 0.35f;
               head.field_3654 = 0.35f;
               head.field_3675 = 0f;
               root.field_3674 = (float) Math.sin(st * 30f) * 0.02f;   // shaking
            }
         }
         case BOW -> {   // the game's own bow pose: both arms forward along the look, one drawing the string
            float draw = Math.min(1f, st / 1.2f);
            head.field_3675 = 0f;
            head.field_3654 = -0.05f;
            ra.field_3654 = -(float) Math.PI / 2f + head.field_3654;
            la.field_3654 = -(float) Math.PI / 2f + head.field_3654;
            ra.field_3675 = -0.1f - (this.propSide > 0 ? 0f : 0.4f * draw);
            la.field_3675 = 0.1f + (this.propSide > 0 ? 0.4f * draw : 0f);
            if (st > 1.5f) {   // recoil
               float r = Math.max(0f, 1f - (st - 1.5f) / 0.3f);
               root.field_3654 = -0.06f * r;
            }
         }
         case ROCKET -> {   // holds the firework up, crouching to jump
            ra.field_3654 = -2.9f;
            ra.field_3674 = 0.15f;
            root.field_3656 += 2.5f * Math.min(1f, st / 0.8f);
            head.field_3654 = -0.35f;
         }
         case CLAP -> {   // claps in front of its chest
            float up = Math.min(1f, st / 0.2f) * Math.min(1f, (this.stateLen - st) / 0.25f);
            float c = (float) Math.abs(Math.sin(st * 11f));
            ra.field_3654 = -1.3f * up;
            la.field_3654 = -1.3f * up;
            ra.field_3675 = (-0.25f - 0.45f * c) * up;
            la.field_3675 = (0.25f + 0.45f * c) * up;
            root.field_3656 -= (float) Math.abs(Math.sin(st * 5.5f)) * 1.2f * up;
         }
         case FACEPALM -> {   // hand to the forehead, head drops
            float up = Math.min(1f, st / 0.25f) * Math.min(1f, (this.stateLen - st) / 0.35f);
            ra.field_3654 = -2.35f * up;
            ra.field_3675 = -0.55f * up;
            ra.field_3674 = 0.25f * up;
            head.field_3654 = 0.38f * up + (float) Math.sin(st * 3f) * 0.04f;
            head.field_3675 *= 1f - up;
            la.field_3674 = -0.1f * up;
         }
         case FLEX -> {   // both arms up, bent: strong!
            float up = Math.min(1f, st / 0.2f) * Math.min(1f, (this.stateLen - st) / 0.3f);
            float pump = (float) Math.sin(st * 7f) * 0.12f;
            ra.field_3674 = (1.45f + pump) * up;
            la.field_3674 = -(1.45f + pump) * up;
            ra.field_3654 = -0.35f * up;
            la.field_3654 = -0.35f * up;
            root.field_3654 = -0.06f * up;
            head.field_3654 -= 0.15f * up;
         }
         case TRIP -> {   // stumbles forward, arms flail, catches itself
            float k = st / this.stateLen;
            float lunge = k < 0.35f ? k / 0.35f : Math.max(0f, 1f - (k - 0.35f) / 0.65f);
            float fl = (float) Math.sin(st * 22f) * 0.5f * lunge;
            root.field_3654 = 0.55f * lunge;
            ra.field_3654 = -1.6f * lunge + fl;
            la.field_3654 = -1.6f * lunge - fl;
            ra.field_3674 = 0.5f * lunge;
            la.field_3674 = -0.5f * lunge;
            rl.field_3654 = -0.6f * lunge;
            ll.field_3654 = 0.35f * lunge;
            head.field_3654 -= 0.3f * lunge;
         }
         case SHRUG -> {
            float up = Math.min(1f, st / 0.2f) * Math.min(1f, (this.stateLen - st) / 0.3f);
            ra.field_3654 = -0.5f * up;
            la.field_3654 = -0.5f * up;
            ra.field_3674 += 0.55f * up;
            la.field_3674 -= 0.55f * up;
            ra.field_3656 -= 1f * up;
            la.field_3656 -= 1f * up;
            head.field_3674 = 0.2f * up;
         }
         default -> {
         }
      }
      if (this.state == State.SIT && this.happy < 0.3f) {   // sad: head hangs, shoulders drop
         head.field_3654 += 0.42f;
         head.field_3675 *= 0.4f;
         ra.field_3656 += 0.6f;
         la.field_3656 += 0.6f;
      }
      boolean calm = this.state == State.IDLE || this.state == State.LOOK || this.state == State.SIT || this.state == State.THINK;
      if (calm && this.bubble != null && this.bubbleLeft > 0.3f) {   // talking: small nods and a hand that talks along
         float tt = (float) (System.nanoTime() / 1e9);
         float on = Math.min(1f, this.bubbleLeft / 0.4f);
         head.field_3654 += (float) Math.abs(Math.sin(tt * 7.5f)) * 0.07f * on;
         head.field_3674 += (float) Math.sin(tt * 2.1f) * 0.05f * on;
         if (this.state != State.THINK) {
            ra.field_3654 += (-0.55f + (float) Math.sin(tt * 4.3f) * 0.18f) * on;
            ra.field_3674 += 0.12f * on;
         }
      }
      if (this.squash > 0f) {
         float q = this.squash * this.squash;
         root.field_37939 = 1f - 0.22f * q;
         root.field_37938 = 1f + 0.14f * q;
         root.field_37940 = 1f + 0.14f * q;
         root.field_3656 += 24f * 0.22f * q;
      }
      if (this.state == State.LIE) {   // head turned to the viewer whatever the body does: head = root^-1 * view-yaw * tilt
         float side = this.peekSide;
         org.joml.Quaternionf hq = new org.joml.Quaternionf().rotationZYX(root.field_3674, root.field_3675, root.field_3654).conjugate();
         hq.mul(new org.joml.Quaternionf().rotationY((float) Math.toRadians(this.facing) * 0.62f));   // three-quarter turn, not a snap
         hq.mul(new org.joml.Quaternionf().rotationZYX(side * 0.16f + (float) Math.sin(st * 0.45f) * 0.05f, (float) Math.sin(st * 0.4f) * 0.08f, 0.06f + br * 0.02f));
         org.joml.Vector3f e = hq.getEulerAnglesZYX(new org.joml.Vector3f());
         head.field_3654 = e.x;
         head.field_3675 = e.y;
         head.field_3674 = e.z;
      }
   }

   private void poseSit(class_591 m, class_630 root, float br, float st) {
      if (this.perch >= 0) {   // on a card's edge: legs hang down in front of the card and swing
         root.field_3656 += 12f;
         float sw = (float) Math.sin(st * 2.2f) * 0.25f;
         m.field_3392.field_3654 = -1.1f + sw;
         m.field_3397.field_3654 = -1.1f - sw;
         m.field_3401.field_3654 = -0.35f + br * 0.03f;
         m.field_27433.field_3654 = -0.35f + br * 0.03f;
         return;
      }
      m.field_3392.field_3654 = -1.45f;
      m.field_3397.field_3654 = -1.45f;
      m.field_3392.field_3675 = 0.15f;
      m.field_3397.field_3675 = -0.15f;
      m.field_3401.field_3654 = -0.55f + br * 0.03f;
      m.field_27433.field_3654 = -0.55f + br * 0.03f;
      root.field_3656 += 10f;
      float sw = (float) Math.sin(st * 2.4f) * 0.12f;
      m.field_3392.field_3654 += sw;
      m.field_3397.field_3654 -= sw;
   }

   // ───────────────────────────── draw ─────────────────────────────

   /** Draws the pet when it stands on the floor (call before the cards: they stand in front of it). */
   public void drawBack(class_332 ctx) {
      if (!enabled() || this.x < 0) return;
      if (!this.front()) this.drawModel(ctx);
   }

   /** Draws the pet when it is on a card or flying, then its bubbles, particles and menu (call after the cards). */
   public void drawFront(class_332 ctx) {
      if (!enabled() || this.x < 0) return;
      if (this.front()) this.drawModel(ctx);
      class_327 f = class_310.method_1551().field_1772;
      float isz = Math.max(8f, Math.min(16f, 4f + 2.4f * this.S));
      for (float[] p : this.parts) {
         float a = Math.min(1f, p[5] / p[6] * 2f);
         int kind = (int) p[0];
         int col = kind == 0 ? 0xFFFF6B8A : kind == 2 ? 0xFFFFFFFF : kind == 3 ? 0xFFF2C14E : 0xFFDDE6FF;
         col = Paint.alpha(col, a);
         if (kind >= 4) {   // 4 crumbs, 5 snow, 6 smoke, 7 portal, 8 sparks, 9 water
            float q = Math.max(1f, (kind == 6 ? 3.2f : kind == 7 ? 1.6f : 1.2f) * this.S);
            int pc = switch (kind) {
               case 4 -> this.crumbColor;
               case 6 -> 0xFF9A9A9A;
               case 7 -> (((int) (p[1] + p[2])) & 1) == 0 ? 0xFFB04CFF : 0xFFE0A0FF;
               case 8 -> (((int) (p[1] * 3)) & 1) == 0 ? 0xFFFFC23A : 0xFFFF7A1A;
               case 9 -> 0xFF4F8BFF;
               default -> 0xFFF4F8FF;
            };
            Paint.rect(ctx, p[1], p[2], q, q, Paint.alpha(pc, a));
            continue;
         }
         if (kind == 1) Paint.uiText(ctx, f, "z", p[1], p[2], col);
         else ShellIcons.drawCode(ctx, kind == 0 ? ShellIcons.HEART : kind == 2 ? ShellIcons.MUSIC : ShellIcons.SPARKLE, p[1], p[2], isz, col);
      }
      if (this.state == State.DIZZY) {   // little stars around the head
         float st = this.stateTime;
         for (int i = 0; i < 3; i++) {
            double a = st * 4 + i * Math.PI * 2 / 3;
            float sx = this.x + (float) Math.cos(a) * 12 * this.S - isz / 2, sy = this.y - 60 * this.S + (float) Math.sin(a) * 3 * this.S;
            ShellIcons.drawCode(ctx, ShellIcons.SPARKLE, sx, sy, isz, 0xFFF2C14E);
         }
      }
      if (this.bubble != null && this.bubbleLeft > 0) this.drawBubble(ctx, f);
      if (this.menuOpen) this.drawMenu(ctx, f);
   }

   private void drawModel(class_332 ctx) {
      net.minecraft.class_8685 skin = com.turtmod.cosmetics.SkinPreviewButton.wornSkin();
      if (skin == null) return;
      boolean trying = this.tryTex != null && System.nanoTime() - this.tryNs < 250_000_000L;
      if (!trying) this.tryTex = null;
      boolean isSlim = trying ? this.trySlim : skin.comp_1629() == net.minecraft.class_7920.field_41122;
      class_591 m = isSlim ? this.slim : this.wide;
      this.pose(m);

      // contact shadow on the floor, smaller and fainter the higher it is
      boolean onFloor = this.perch < 0 || this.state == State.AIR;
      if (onFloor) {
         float lift = Math.max(0f, this.groundY - this.y);
         float sw = Math.max(6f, (this.state == State.LIE ? 30f : 24f) * this.S - lift * 0.08f);
         int sa = Math.max(0, Math.min(110, (int) (110 - lift * 0.4f / this.S)));
         float sh = Math.max(3f, 3f * this.S);
         Paint.rect(ctx, this.x - sw / 2f, this.groundY - sh * 0.66f, sw, sh, sa << 24);
         Paint.rect(ctx, this.x - sw / 2f + sh * 0.66f, this.groundY - sh, sw - sh * 1.33f, sh * 1.66f, (sa / 2) << 24);
      }

      // The renderer puts the model's origin at the BOTTOM-centre of its box, so the box is anchored at the feet
      // (as with the old 44x62 box: bottom = feet + 3). It is wide and tall, and reaches DROP below the feet with the
      // model lifted by the same amount, so a tumbling, lying or arms-up body never gets cut off.
      float scale = 0.97f * MODEL_H0 * this.S / 2.125f;
      float drop = 44f * this.S;
      m.method_63512().field_3656 -= drop * 16f / scale;
      float bottom = this.y + 3 * this.S + drop;
      // soft silhouette shadow on the "wall" behind it (light from the front right), only when it is not flying
      if (PetPip.available() && this.state != State.AIR && this.state != State.HELD) {
         this.blit(ctx, m, SHADOW_TEX, scale * 1.02f, this.x - 9 * this.S, bottom - 2 * this.S);
      }
      net.minecraft.class_2960 capeTex = trying || skin.comp_1627() == null ? null : skin.comp_1627().comp_3627();
      boolean capeFront = Math.abs(this.facing) > 100f;
      if (capeTex != null && this.cape != null && !capeFront) this.drawCape(ctx, m, capeTex, scale, bottom);
      this.blit(ctx, m, trying ? this.tryTex : skin.comp_1626().comp_3627(), scale, this.x, bottom);
      if (capeTex != null && this.cape != null && capeFront) this.drawCape(ctx, m, capeTex, scale, bottom);
      this.drawProps(ctx);
   }

   /** The cape: a second model posed like the body, swinging out when it moves. */
   private void drawCape(class_332 ctx, class_591 m, net.minecraft.class_2960 tex, float scale, float bottom) {
      try {
         class_591 c = this.cape;
         c.method_63514();
         class_630 r0 = m.method_63512(), r1 = c.method_63512();
         r1.field_3657 = r0.field_3657; r1.field_3656 = r0.field_3656; r1.field_3655 = r0.field_3655;
         r1.field_3654 = r0.field_3654; r1.field_3675 = r0.field_3675; r1.field_3674 = r0.field_3674;
         r1.field_37938 = r0.field_37938; r1.field_37939 = r0.field_37939; r1.field_37940 = r0.field_37940;
         class_630 b0 = m.field_3391, b1 = c.field_3391;
         b1.field_3657 = b0.field_3657; b1.field_3656 = b0.field_3656; b1.field_3655 = b0.field_3655;
         b1.field_3654 = b0.field_3654; b1.field_3675 = b0.field_3675; b1.field_3674 = b0.field_3674;
         float swing = 6f + Math.min(70f, Math.abs(this.vx) / Math.max(1f, this.S) * 0.25f + (this.state == State.WALK ? 14f : 0f) + (this.state == State.AIR ? 40f : 0f));
         b1.method_32086("cape").method_62132(new org.joml.Quaternionf().rotateY((float) -Math.PI).rotateX(swing * (float) Math.PI / 180f).rotateY((float) Math.PI));
         this.blit(ctx, c, tex, scale, this.x, bottom);
      } catch (Throwable ignored) {
      }
   }

   private void blit(class_332 ctx, class_591 m, class_2960 tex, float scale, float cx, float bottom) {
      int w = this.box, h = Math.round(this.box * 1.13f);
      int x0 = Math.round(cx - w / 2f), y1 = Math.round(bottom), x1 = x0 + w, y0 = y1 - h;
      float k = Paint.guiK();
      if (k != 1f) {
         x0 = Math.round(x0 * k);
         y0 = Math.round(y0 * k);
         x1 = Math.round(x1 * k);
         y1 = Math.round(y1 * k);
         scale *= k;
      }
      if (PetPip.available()) PetPip.draw(ctx, m, tex, scale, this.facing, x0, y0, x1, y1);
      else ctx.method_70854(m, tex, scale, 0f, this.facing, -1.0625f, x0, y0, x1, y1);
   }

   private float bubbleL = Float.NaN, bubbleR = Float.NaN;

   /** Where speech bubbles may go (defaults to where it walks). */
   public void bubbleBounds(float left, float right) {
      this.bubbleL = left;
      this.bubbleR = right;
   }

   private void drawBubble(class_332 ctx, class_327 f) {
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      float a = Math.min(1f, this.bubbleLeft / 0.3f);
      // wrap long lines (wizard guide) at about 160 units
      List<String> lines = new ArrayList<>();
      StringBuilder cur = new StringBuilder();
      for (String word : this.bubble.split(" ")) {
         String next = cur.length() == 0 ? word : cur + " " + word;
         if (cur.length() > 0 && Paint.uiWidth(f, next) > 160) {
            lines.add(cur.toString());
            cur = new StringBuilder(word);
         } else {
            cur = new StringBuilder(next);
         }
      }
      if (cur.length() > 0) lines.add(cur.toString());
      float tw = 0;
      for (String l : lines) tw = Math.max(tw, Paint.uiWidth(f, l));
      float bw = tw + 12, bh = 6 + lines.size() * 10 + 1;
      float L = Float.isNaN(this.bubbleL) ? this.stageL : this.bubbleL, R = Float.isNaN(this.bubbleR) ? this.stageR : this.bubbleR;
      float bx = Math.max(L, Math.min(R - bw, this.x - bw / 2f));
      float headTop = this.state == State.LIE ? 30 : this.state == State.SIT || this.state == State.SLEEP ? 52 : 64;
      float by = Math.max(26, this.y - headTop * this.S - bh - 4);
      com.turtmod.ui.kit.PixelBox.box(ctx, bx, by, bw, bh, Paint.alpha(t.bg, 0.95f * a), Paint.alpha(t.line, a));
      for (int i = 0; i < lines.size(); i++) Paint.uiText(ctx, f, lines.get(i), bx + 6, by + 5 + i * 10, Paint.alpha(t.text, a));
   }

   private String menuLabel(int i) {
      if (i == 6) return this.follow ? "Stop following" : "Follow me";
      if (i == 7) {
         com.turtmod.config.TurtModConfig c = cfg();
         int s = c == null ? 2 : c.misc.turtPetSize;
         return "Size: " + (s == 1 ? "Small" : s == 3 ? "Big" : "Normal");
      }
      return MENU[i];
   }

   private float menuW(class_327 f) {
      float w = 0;
      for (int i = 0; i < MENU.length; i++) w = Math.max(w, Paint.uiWidth(f, this.menuLabel(i)));
      return w + 20;
   }

   private void drawMenu(class_332 ctx, class_327 f) {
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      float w = this.menuW(f), h = MENU.length * MENU_ROW + 6;
      this.menuX = Math.max(this.stageL, Math.min(this.stageR - w, this.menuX));
      this.menuY = Math.max(26, Math.min(this.groundY - h, this.menuY));
      com.turtmod.ui.kit.PixelBox.box(ctx, this.menuX, this.menuY, w, h, Paint.alpha(t.bg, 0.97f), t.line);
      for (int i = 0; i < MENU.length; i++) {
         float ry = this.menuY + 3 + i * MENU_ROW;
         boolean hov = this.mx >= this.menuX && this.mx < this.menuX + w && this.my >= ry && this.my < ry + MENU_ROW;
         if (hov) com.turtmod.ui.kit.PixelBox.shape(ctx, this.menuX + 2, ry, w - 4, MENU_ROW, 0, t.hover);
         int col = i == MENU.length - 1 ? t.danger : hov ? t.text : t.muted;
         Paint.uiText(ctx, f, this.menuLabel(i), this.menuX + 10, ry + 4, col);
      }
   }

   private void menuAction(int i) {
      com.turtmod.config.TurtModConfig c = cfg();
      this.menuOpen = false;
      this.bored = 0;
      this.chaseLeft = 0;
      boolean grounded = this.state != State.AIR && this.state != State.HELD && this.state != State.PREP;
      switch (i) {
         case 0 -> this.setState(State.WAVE, 1.6f);
         case 9 -> this.setState(State.CLAP, 2f);
         case 10 -> this.setState(State.FLEX, 1.8f);
         case 1 -> this.setState(State.DANCE, 4f);
         case 2 -> this.setState(State.CHEER, 1.6f);
         case 3 -> this.setState(State.SIT, 10f);
         case 4 -> {
            if (this.perch < 0) {
               this.peekSide = this.x < (this.minX + this.maxX) / 2 ? 1f : -1f;
               this.setState(State.LIE, 12f);
            } else {
               this.setState(State.SIT, 10f);
            }
         }
         case 5 -> this.setState(State.SLEEP, 40f);
         case 6 -> {
            this.follow = !this.follow;
            this.say(this.follow ? "coming!" : "ok!", true);
            this.setState(State.IDLE, 0.2f);
         }
         case 7 -> {
            if (c != null) {
               c.misc.turtPetSize = c.misc.turtPetSize % 3 + 1;
               com.turtmod.config.ConfigManager.save(c);
            }
         }
         case 8 -> {
            if (c != null) {
               c.misc.turtPet = false;
               com.turtmod.config.ConfigManager.save(c);
               com.turtmod.ui.shell.ShellToasts.push("TurtPet went home. Turn it back on in Menus > TurtPet", com.turtmod.ui.menu.TurtMenuScreen.ACCENT);
            }
         }
         default -> {
         }
      }
      if (!grounded && this.state != State.AIR) this.setState(State.AIR, 99);   // was in the air: keeps falling
   }

   // ───────────────────────────── input ─────────────────────────────

   /** Is the point on the pet's body? */
   public boolean hit(double mx, double my) {
      if (!enabled() || this.x < 0) return false;
      float top = this.state == State.SIT || this.state == State.SLEEP || this.state == State.LIE ? this.y - 50 * this.S : this.y - 62 * this.S;
      return Math.abs(mx - this.x) < 11 * this.S && my > top && my < this.y + 2 * this.S;
   }

   /** Should the pet get this click before the screen's own buttons (it is in front of them, or its menu is open)? */
   public boolean wantsFirst(double mx, double my) {
      return enabled() && (this.menuOpen || this.front() && this.hit(mx, my));
   }

   public boolean mouseDown(double mx, double my, int button) {
      if (!enabled()) return false;
      if (this.menuOpen) {
         class_327 f = class_310.method_1551().field_1772;
         float w = this.menuW(f);
         if (mx >= this.menuX && mx < this.menuX + w && my >= this.menuY + 3 && my < this.menuY + 3 + MENU.length * MENU_ROW) {
            this.menuAction((int) ((my - this.menuY - 3) / MENU_ROW));
            com.turtmod.ui.TurtSounds.click();
            return true;
         }
         this.menuOpen = false;
         return this.hit(mx, my);
      }
      if (!this.hit(mx, my)) return false;
      if (button == 1) {   // right-click menu
         this.menuOpen = true;
         this.menuX = (float) mx + 4;
         this.menuY = (float) my;
         return true;
      }
      if (button != 0) return false;
      this.pressed = true;
      this.dragging = false;
      this.pressX = (float) mx;
      this.pressY = (float) my;
      this.pressAt = System.currentTimeMillis();
      return true;
   }

   public boolean mouseDrag(double mx, double my) {
      if (!this.pressed) return false;
      if (!this.dragging && Math.hypot(mx - this.pressX, my - this.pressY) > 3) {
         this.dragging = true;
         this.grabDX = 0;
         this.grabDY = -52 * this.S;   // picked up by the head
         this.trail.clear();
         this.perch = -1;
         this.hopping = false;
         this.follow = false;
         this.chaseLeft = 0;
         this.setState(State.HELD, 99);
         if (this.rnd.nextFloat() < 0.5f) this.say("hey!", false);
      }
      return true;
   }

   public boolean mouseUp(double mx, double my) {
      if (!this.pressed) return false;
      this.pressed = false;
      this.bored = 0;
      if (this.dragging) {
         this.dragging = false;
         float tvx = 0, tvy = 0;
         if (this.trail.size() >= 2) {
            float[] a = this.trail.peekFirst(), b = this.trail.peekLast();
            float dtt = Math.max(0.016f, b[2] - a[2]);
            tvx = (b[0] - a[0]) / dtt;
            tvy = (b[1] - a[1]) / dtt;
         }
         this.vx = Math.max(-900 * this.S, Math.min(900 * this.S, tvx));
         this.vy = Math.max(-900 * this.S, Math.min(900 * this.S, tvy));
         this.spinV = this.vx * 0.012f / this.S;
         this.hopping = false;
         this.setState(State.AIR, 99);
         if (Math.abs(this.vx) > 300 * this.S) this.say("wheee!", false);
      } else if (System.currentTimeMillis() - this.pressAt < 400) {
         long now = System.currentTimeMillis();
         if (now - this.lastPokeAt < 350) {   // double-click: a little show
            State[] shows = {State.DANCE, State.CHEER, State.WAVE};
            State s = shows[this.rnd.nextInt(shows.length)];
            this.setState(s, s == State.DANCE ? 4f : 1.6f);
            this.lastPokeAt = 0;
         } else {
            this.lastPokeAt = now;
            boolean wasAsleep = this.state == State.SLEEP;
            this.setState(State.POKED, 1.2f);
            this.sound("poke");
            if (this.happy < 0.3f) {   // cheered up by a poke
               this.happy = 0.45f;
               this.say("hehe, ok", true);
            }
            this.happy = Math.min(1f, this.happy + 0.03f);
            if (wasAsleep) this.say("huh?!", true);
            else if (this.rnd.nextFloat() < 0.4f) this.say(this.rnd.nextBoolean() ? "hehe" : "that tickles", false);
         }
      }
      return true;
   }

   public boolean busy() {
      return this.pressed;
   }

   /** Dev tests: force a move. */
   public void dev(String what) {
      this.chaseLeft = 0;
      this.follow = false;
      switch (what) {
         case "TNT", "PEARL", "BOW", "ROCKET" -> this.startProp(State.valueOf(what));
         case "MLG" -> {   // high drop that always pulls the bucket
            this.perch = -1;
            this.hopping = false;
            this.y = this.groundY - 220 * this.S;
            this.vx = this.vy = 0;
            this.mlgTried = true;
            this.mlg = true;
            this.say("MLG!", true);
            this.setState(State.AIR, 99);
         }
         case "throw" -> {
            this.perch = -1;
            this.hopping = false;
            this.y = this.groundY - 120 * this.S;
            this.vx = 420 * this.S;
            this.vy = -300 * this.S;
            this.spinV = 5;
            this.setState(State.AIR, 99);
         }
         case "drop" -> {
            this.perch = -1;
            this.hopping = false;
            this.y = this.groundY - 160 * this.S;
            this.vx = this.vy = 0;
            this.setState(State.AIR, 99);
         }
         case "spin" -> {   // frozen mid-tumble upside down high up, to check nothing is cut off
            this.perch = -1;
            this.hopping = false;
            this.y = this.groundY - 140 * this.S;
            this.vx = this.vy = 0;
            this.spin = (float) Math.PI * 0.9f;
            this.spinV = 0;
            this.setState(State.AIR, 99);
         }
         case "WALK", "WALKR", "WALKL" -> {
            this.walkTo = what.equals("WALKR") ? this.maxX : what.equals("WALKL") ? this.minX : this.x > (this.minX + this.maxX) / 2 ? this.minX : this.maxX;
            this.walkMayChangeMind = false;
            this.walkThenPeek = false;
            this.setState(State.WALK, 99);
         }
         case "HELD" -> {
            this.perch = -1;
            this.setState(State.HELD, 99);
            this.grabDX = 0;
            this.grabDY = -52 * this.S;
            this.devMx = this.x;
            this.devMy = this.groundY - 100 * this.S;
            this.devMouseLeft = 3f;
         }
         case "mid" -> {
            this.perch = -1;
            this.y = this.groundY;
            this.x = (this.zoneMin() + this.zoneMax()) / 2f;
            this.setState(State.IDLE, 99);
         }
         case "lookR", "lookL" -> {   // a fake cursor resting beside its head
            this.devMx = this.x + (what.equals("lookR") ? 120 : -120) * this.S;
            this.devMy = this.y - 50 * this.S;
            this.devMouseLeft = 4f;
            this.glanceLeft = 4f;
            this.setState(State.IDLE, 99);
         }
         case "hop" -> {
            if (!this.perches.isEmpty()) {
               int i = this.perches.size() - 1;
               float[] p = this.perches.get(i);
               this.hop(i, (p[0] + p[1]) / 2f);
            }
         }
         case "perch" -> {   // straight onto the last card, sitting on its edge
            if (!this.perches.isEmpty()) {
               this.perch = this.perches.size() - 1;
               float[] p = this.perches.get(this.perch);
               this.x = (p[0] + p[1]) / 2f;
               this.y = p[2];
               this.setState(State.SIT, 99);
            }
         }
         case "peek" -> {
            this.perch = -1;
            this.y = this.groundY;
            this.peekSide = 1f;
            this.x = this.maxX;
            this.setState(State.PEEK, 99);
            this.stateTime = 1.5f;
         }
         case "LIE" -> {
            this.perch = -1;
            this.y = this.groundY;
            this.x = (this.zoneMin() + this.zoneMax()) / 2f;
            this.peekSide = 1f;
            this.setState(State.LIE, 99);
         }
         case "menu" -> {
            this.menuOpen = true;
            this.menuX = this.x + 14 * this.S;
            this.menuY = this.y - 50 * this.S;
         }
         case "say" -> this.say("hi!", true);
         case "tired" -> this.energy = 0.1f;
         default -> {
            try {
               State s = State.valueOf(what);
               if (s == State.EAT || s == State.MINE || s == State.SWORD || s == State.SNOWBALL || s == State.READ) {
                  if (s == State.SNOWBALL) {
                     this.devMx = this.x + 200 * this.S;
                     this.devMy = this.y - 120 * this.S;
                     this.devMouseLeft = 2f;
                     this.mx = Math.round(this.devMx);
                     this.my = Math.round(this.devMy);
                  }
                  this.startProp(s);
                  return;
               }
               this.setState(s, 99);
               if (s == State.PETTED) this.say("aww", true);
            } catch (IllegalArgumentException ignored) {
            }
         }
      }
   }
}
