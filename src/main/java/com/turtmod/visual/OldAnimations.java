package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.config.TurtModConfig.OldAnimPreset;
import com.turtmod.config.TurtModConfig.OldVersion;
import net.minecraft.class_1268;
import net.minecraft.class_239;
import net.minecraft.class_2879;
import net.minecraft.class_310;
import net.minecraft.class_3965;
import net.minecraft.class_4050;
import net.minecraft.class_746;
import net.minecraft.class_804;
import org.joml.Matrix4f;
import org.joml.Vector3fc;

/**
 * Old Animations: the 1.7 / 1.8 look of hands, swings, sneaking and glint. Everything here is visual and local:
 * fake swings only write the local swing fields, and "no swing" options still send the normal swing packet, so
 * the server sees exactly what vanilla would send. Numbers come from the old vanilla renderers (1.7.10 / 1.8.9).
 */
public final class OldAnimations {
   private OldAnimations() {
   }

   private static TurtModConfig.Visual v() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.visual.oldAnimEnabled ? c.visual : null;
   }

   public static boolean blockHit() {
      var v = v();
      return v != null && v.oldBlockHit;
   }

   public static boolean swordBlock() {
      var v = v();
      return v != null && v.oldSwordBlock;
   }

   /** A sword (any item in the vanilla "swords" tag). */
   public static boolean isSword(net.minecraft.class_1799 s) {
      return s != null && !s.method_7960() && s.method_31573(net.minecraft.class_3489.field_42611);
   }

   /**
    * Sword blocking the way it works on modern servers: blocking with a shield in the offhand while holding a sword
    * shows the old sword-block pose and hides the shield (the server still sees a real shield block).
    */
   public static boolean shieldSwordBlock(net.minecraft.class_1309 e) {
      var v = v();
      if (v == null || !v.oldShieldSword || e == null || !e.method_6115() || e.method_6058() != class_1268.field_5810) return false;
      return e.method_6079().method_7909() instanceof net.minecraft.class_1819 && isSword(e.method_6047());
   }

   /**
    * The offhand shield stays out of sight whenever you hold a sword with it (1.8 look), not only while blocking.
    * Only your own first-person view; the server still sees a normal shield.
    */
   public static boolean hideOffhandShield(net.minecraft.class_1309 e) {
      var v = v();
      if (v == null || !v.oldShieldSword || e == null) return false;
      return e.method_6079().method_7909() instanceof net.minecraft.class_1819 && isSword(e.method_6047());
   }

   /** No shield: holding use with a sword shows the sword-block pose anyway (looks only, nothing is blocked). */
   public static boolean fakeSwordBlock(net.minecraft.class_1309 e) {
      var v = v();
      if (v == null || !v.oldSwordBlock || !v.oldFakeSwordBlock) return false;
      class_310 mc = class_310.method_1551();
      if (e != mc.field_1724 || mc.field_1755 != null || e.method_6115() || e.method_7325()) return false;
      return mc.field_1690.field_1904.method_1434() && isSword(e.method_6047());
   }

   /** Any sword-block look right now (real sword block, shield + sword, or the no-shield look). */
   public static boolean swordBlocking(net.minecraft.class_1309 e) {
      return shieldSwordBlock(e) || fakeSwordBlock(e);
   }

   /**
    * Block-hit on a click: called for every attack click the game swallows because an item is in use. Like 1.7 it
    * swings only when you aim at a block (or anywhere with "Keep Swinging While Held"), so quick taps are not missed.
    */
   public static void blockHitClick(class_746 p) {
      var v = v();
      class_310 mc = class_310.method_1551();
      if (v == null || !v.oldBlockHit || p == null || p.method_7325() || mc.field_1687 == null || usingShield(p)) return;
      class_239 hit = mc.field_1765;
      boolean block = hit instanceof class_3965 bh && hit.method_17783() == class_239.class_240.field_1332
         && !mc.field_1687.method_8320(bh.method_17777()).method_26215();
      if (!block && !v.oldBlockHitAir) return;
      localSwing(p, class_1268.field_5808);
   }

   /** Shield blocking never swings (it never did); only eating, drinking, bows and sword blocks block-hit. */
   private static boolean usingShield(class_746 p) {
      return p.method_6115() && p.method_6030().method_7909() instanceof net.minecraft.class_1819;
   }

   public static boolean itemPositions() {
      var v = v();
      return v != null && v.oldItemPositions;
   }

   public static boolean missSwing() {
      var v = v();
      return v != null && v.oldMissSwing;
   }

   public static boolean noUseSwing() {
      var v = v();
      return v != null && v.oldNoUseSwing;
   }

   public static boolean noDropSwing() {
      var v = v();
      return v != null && v.oldNoDropSwing;
   }

   public static boolean glintSpeed() {
      var v = v();
      return v != null && v.oldGlintSpeed;
   }

   public static OldVersion equip() {
      var v = v();
      return v == null ? OldVersion.VANILLA : v.oldEquip;
   }

   public static OldVersion sneak() {
      var v = v();
      return v == null ? OldVersion.VANILLA : v.oldSneak;
   }

   /** Fills every option from a preset row click. CUSTOM keeps what is there. */
   public static void applyPreset(TurtModConfig.Visual v, OldAnimPreset p) {
      v.oldAnimPreset = p;
      switch (p) {
         case V1_7 -> {
            set(v, true, true, true, OldVersion.V1_7, OldVersion.V1_7, true, true, true, true);
            set2(v, true, true, true, OldVersion.V1_7, true, true);
            v.oldFlatDrops = true;
            v.oldCape = true;
            v.oldItemPositions3P = true;
            v.oldFakeSwordBlock = false;
         }
         case V1_8 -> {
            set(v, false, true, false, OldVersion.V1_8, OldVersion.V1_8, true, true, true, true);
            set2(v, true, false, true, OldVersion.V1_8, false, true);
            v.oldFlatDrops = false;
            v.oldCape = true;
            v.oldItemPositions3P = false;
            v.oldFakeSwordBlock = false;
         }
         case VANILLA -> {
            set(v, false, false, false, OldVersion.VANILLA, OldVersion.VANILLA, false, false, false, false);
            set2(v, false, false, false, OldVersion.VANILLA, false, false);
            v.oldFlatDrops = false;
            v.oldCape = false;
            v.oldItemPositions3P = false;
            v.oldFakeSwordBlock = false;
         }
         default -> { }
      }
   }

   private static void set(TurtModConfig.Visual v, boolean blockHit, boolean swordBlock, boolean positions, OldVersion sneak,
                           OldVersion equip, boolean miss, boolean noUse, boolean noDrop, boolean glint) {
      v.oldBlockHit = blockHit;
      v.oldSwordBlock = swordBlock;
      v.oldItemPositions = positions;
      v.oldSneak = sneak;
      v.oldEquip = equip;
      v.oldMissSwing = miss;
      v.oldNoUseSwing = noUse;
      v.oldNoDropSwing = noDrop;
      v.oldGlintSpeed = glint;
   }

   private static void set2(TurtModConfig.Visual v, boolean backwards, boolean headSnap, boolean blockingHead, OldVersion blockingArm,
                            boolean hurtTilt, boolean fallTilt) {
      v.oldBackwardsWalk = backwards;
      v.oldHeadSnap = headSnap;
      v.oldBlockingHead = blockingHead;
      v.oldBlockingArm = blockingArm;
      v.oldHurtTilt = hurtTilt;
      v.oldFallTilt = fallTilt;
   }

   public static boolean backwardsWalk() {
      var v = v();
      return v != null && v.oldBackwardsWalk;
   }

   public static boolean headSnap() {
      var v = v();
      return v != null && v.oldHeadSnap;
   }

   public static boolean blockingHead() {
      var v = v();
      return v != null && v.oldBlockingHead;
   }

   /** 2D dropped items; "Lie Flat" from Item Scale wins when both are on. */
   public static boolean flatDrops() {
      var v = v();
      TurtModConfig c = TurtModClient.getConfig();
      return v != null && v.oldFlatDrops && !c.visual.droppedFlat;
   }

   /** Vanilla's ground display for flat items (item/generated): translation (0, 2, 0)/16, scale 0.5, no rotation. */
   public static boolean flatGroundDisplay(class_804 d) {
      if (d == null) return false;
      Vector3fc r = d.comp_3747(), t = d.comp_3748(), s = d.comp_3749();
      return near(r.x(), 0f) && near(r.y(), 0f) && near(r.z(), 0f) && near(t.x(), 0f) && near(t.y(), 2f / 16f) && near(t.z(), 0f)
         && near(s.x(), 0.5f) && near(s.y(), 0.5f) && near(s.z(), 0.5f);
   }

   public static boolean oldCape() {
      var v = v();
      return v != null && v.oldCape;
   }

   public static boolean hurtTilt() {
      var v = v();
      return v != null && v.oldHurtTilt;
   }

   public static OldVersion blockingArm() {
      var v = v();
      return v == null ? OldVersion.VANILLA : v.oldBlockingArm;
   }

   // ------------------------------------------------------------------ falling camera tilt (removed in 1.14, MC-225335)

   private static float tilt, tiltO;

   /** Per client tick: the camera pitches a little while you fall or fly up (old view bobbing). */
   private static void tickTilt(class_746 p) {
      var v = v();
      tiltO = tilt;
      if (v == null || !v.oldFallTilt || p == null) {
         tilt = tiltO = 0f;
         return;
      }
      double vy = p.method_18798().field_1351;
      float target = p.method_24828() || p.method_29504() ? 0f : (float) (Math.atan(-vy * 0.2) * 15.0);
      tilt += (target - tilt) * 0.8f;
   }

   /** Degrees to pitch the view this frame (0 when off). */
   public static float fallTilt(float pt) {
      return tiltO + (tilt - tiltO) * pt;
   }

   // ------------------------------------------------------------------ swings

   /** A swing you see but the server never hears about (client world: no packet, no broadcast). */
   public static void localSwing(class_746 p, class_1268 hand) {
      p.method_23667(hand, false);
   }

   /** "No swing" options: send the same swing packet vanilla would, but skip the arm animation. */
   public static void packetOnlySwing(class_746 p, class_1268 hand) {
      p.field_3944.method_52787(new class_2879(hand));
   }

   /** Client tick: 1.7 block-hitting. Using an item + holding attack on a block swings the arm and chips the block. */
   public static void tick(class_310 mc) {
      tickTilt(mc.field_1724);
      var v = v();
      class_746 p = mc.field_1724;
      if (v == null || !v.oldBlockHit || p == null || mc.field_1687 == null || mc.field_1755 != null) return;
      if (!(p.method_6115() || fakeSwordBlock(p)) || !mc.field_1690.field_1886.method_1434() || p.method_7325() || usingShield(p)) return;
      class_239 hit = mc.field_1765;
      boolean block = hit instanceof class_3965 bh && hit.method_17783() == class_239.class_240.field_1332
         && !mc.field_1687.method_8320(bh.method_17777()).method_26215();
      if (!block && !v.oldBlockHitAir) return;   // clicks are handled by blockHitClick; this is the held-down swing
      localSwing(p, class_1268.field_5808);
      if (block) {
         class_3965 bh = (class_3965) hit;
         mc.field_1687.method_74254(bh.method_17777(), bh.method_17780());   // client-only crack particles
      }
   }

   // ------------------------------------------------------------------ sneak camera

   /** Set by the menu preview: pretend the sneak key is held (no input, nothing sent). Null = not previewing. */
   public static Boolean previewSneak;
   private static float decay, decayO, lastEye = Float.NaN;

   /**
    * Camera eye height for this tick as {old, new}, or null to keep vanilla's. 1.7: drops at once, eases back up.
    * 1.8: snaps both ways. While previewing in Vanilla mode it plays vanilla's smooth crouch so before/after differ.
    */
   public static float[] sneakEye(Object focused) {
      OldVersion mode = sneak();
      Boolean pv = previewSneak;
      if (!(focused instanceof class_746 p) || mode == OldVersion.VANILLA && pv == null) {
         lastEye = Float.NaN;
         decay = decayO = 0f;
         return null;
      }
      class_4050 pose = p.method_18376();
      if (pose != class_4050.field_18076 && pose != class_4050.field_18081) {
         lastEye = Float.NaN;
         decay = decayO = 0f;
         return null;
      }
      float stand = p.method_18381(class_4050.field_18076), crouch = p.method_18381(class_4050.field_18081);
      boolean sneaking = pv != null ? pv : class_310.method_1551().field_1690.field_1832.method_1434() || pose == class_4050.field_18081;
      float old = Float.isNaN(lastEye) ? p.method_5751() : lastEye, now;
      switch (mode) {
         case V1_7 -> {
            decayO = decay;
            decay = sneaking ? stand - crouch : decay * 0.4f;
            old = stand - decayO;
            now = stand - decay;
         }
         case V1_8 -> {
            now = sneaking ? crouch : stand;
            old = now;
         }
         default -> now = old + ((sneaking ? crouch : stand) - old) * 0.5f;
      }
      lastEye = now;
      return new float[]{old, now};
   }

   // ------------------------------------------------------------------ 1.7 first-person item positions

   private static final float D2R = (float) (Math.PI / 180.0);

   /**
    * The extra pose that turns a modern flat held item (generated / handheld / bow display) into the 1.7 pose, or
    * null when the item's display isn't the standard one (blocks, shields, rods, resource-pack models: left as is).
    * 1.7 drew a flat item as: yaw 45, scale 0.4, down 0.3, scale 1.5, yaw 50, roll 335, shift (-0.9375, -0.0625)
    * on a 1x1 square whose visible side faced -Z. We build that, then undo the modern display transform.
    */
   /** Item pose maths depends only on the model's display (shared, never changes) and the hand: work it out once. */
   private static final java.util.Map<class_804, Matrix4f[]> POSE_CACHE = new java.util.IdentityHashMap<>();
   private static final Matrix4f NONE = new Matrix4f();

   /** Cached 1.7 first-person pose (read-only result: callers only multiply by it). */
   public static Matrix4f itemPose(class_804 display, boolean leftHand) {
      if (display == null) return null;
      Matrix4f[] slot = POSE_CACHE.get(display);
      if (slot == null) {
         if (POSE_CACHE.size() > 4096) POSE_CACHE.clear();   // resource reloads make new displays
         slot = new Matrix4f[2];
         POSE_CACHE.put(display, slot);
      }
      int i = leftHand ? 1 : 0;
      if (slot[i] == null) {
         Matrix4f m = computeItemPose(display, leftHand);
         slot[i] = m == null ? NONE : m;
      }
      return slot[i] == NONE ? null : slot[i];
   }

   private static Matrix4f computeItemPose(class_804 display, boolean leftHand) {
      boolean rod = standardRod(display);
      if (!rod && !standard(display)) return null;
      Matrix4f old = new Matrix4f().rotateY(45f * D2R).scale(0.4f);
      if (rod) old.rotateY((float) Math.PI);   // 1.7 turned rods (and carrots on sticks) around
      old.mul(OLD_FLAT_ITEM);
      if (leftHand) old = mirror(old);
      return old.mul(displayMatrix(display, leftHand).invert());
   }

   /** 1.7 drew every flat item as: down 0.3, scale 1.5, yaw 50, roll 335, shift (-0.9375, -0.0625), on a 1x1 square
    *  seen from -Z. The last two steps map the modern centred model onto that old square. */
   private static final Matrix4f OLD_FLAT_ITEM = new Matrix4f()
      .translate(0f, -0.3f, 0f).scale(1.5f)
      .rotateY(50f * D2R).rotateZ(335f * D2R)
      .translate(-0.9375f, -0.0625f, 0f)
      .translate(0.5f, 0.5f, -1f / 32f).rotateY((float) Math.PI);

   /** The display transform exactly as vanilla applies it (class_804.method_23075), without the final -0.5 centring. */
   private static Matrix4f displayMatrix(class_804 display, boolean leftHand) {
      Vector3fc r = display.comp_3747(), t = display.comp_3748(), s = display.comp_3749();
      return new Matrix4f()
         .translate(leftHand ? -t.x() : t.x(), t.y(), t.z())
         .rotateXYZ(r.x() * D2R, (leftHand ? -r.y() : r.y()) * D2R, (leftHand ? -r.z() : r.z()) * D2R)
         .scale(s.x(), s.y(), s.z());
   }

   private static Matrix4f mirror(Matrix4f m) {
      Matrix4f mirror = new Matrix4f().scaling(-1f, 1f, 1f);
      return new Matrix4f(mirror).mul(m).mul(mirror);
   }

   /** Rod first-person display (item/handheld_rod): rotation (0, +-90, +-25), translation (0, 1.6, 0.8)/16, scale 0.68. */
   private static boolean standardRod(class_804 d) {
      Vector3fc r = d.comp_3747(), t = d.comp_3748(), s = d.comp_3749();
      return near(r.x(), 0f) && near(Math.abs(r.y()), 90f) && near(Math.abs(r.z()), 25f)
         && near(t.x(), 0f) && near(t.y(), 1.6f / 16f) && near(t.z(), 0.8f / 16f) && near(s.x(), 0.68f);
   }

   public static boolean itemPositions3P() {
      var v = v();
      return v != null && v.oldItemPositions3P;
   }

   /**
    * 1.7 third-person held items, inserted right after vanilla's hand frame (rotate X -90, Y 180, shift (+-1, 2, -10)/16).
    * 1.7 instead shifted (-1, 7, 1)/16 from the arm and then posed tools/swords ("full 3D") or flat items its own way.
    * Null for anything without vanilla's handheld / rod / flat third-person display (blocks, bows, shields, packs).
    */
   private static final java.util.Map<class_804, Matrix4f[]> POSE3P_CACHE = new java.util.IdentityHashMap<>();

   /** Cached 1.7 third-person pose per (display, hand, blocking); read-only result. */
   public static Matrix4f thirdPersonPose(class_804 display, boolean leftHand, boolean blocking) {
      if (display == null) return null;
      Matrix4f[] slot = POSE3P_CACHE.get(display);
      if (slot == null) {
         if (POSE3P_CACHE.size() > 4096) POSE3P_CACHE.clear();
         slot = new Matrix4f[4];
         POSE3P_CACHE.put(display, slot);
      }
      int i = (leftHand ? 1 : 0) | (blocking ? 2 : 0);
      if (slot[i] == null) {
         Matrix4f m = computeThirdPersonPose(display, leftHand, blocking);
         slot[i] = m == null ? NONE : m;
      }
      return slot[i] == NONE ? null : slot[i];
   }

   private static Matrix4f computeThirdPersonPose(class_804 display, boolean leftHand, boolean blocking) {
      if (display == null) return null;
      Vector3fc r = display.comp_3747(), t = display.comp_3748(), s = display.comp_3749();
      boolean tool = near(r.x(), 0f) && near(Math.abs(r.y()), 90f) && near(Math.abs(r.z()), 55f) && near(t.x(), 0f) && near(t.y(), 4f / 16f) && near(s.x(), 0.85f);
      boolean handheld = tool && near(t.z(), 0.5f / 16f), rod = tool && near(t.z(), 2.5f / 16f);
      boolean flat = near(r.x(), 0f) && near(r.y(), 0f) && near(r.z(), 0f) && near(t.x(), 0f) && near(t.y(), 3f / 16f) && near(t.z(), 1f / 16f) && near(s.x(), 0.55f);
      if (!handheld && !rod && !flat) return null;
      Matrix4f old = new Matrix4f().translate(-1f / 16f, 7f / 16f, 1f / 16f);
      if (flat) {
         old.translate(0.25f, 0.1875f, -0.1875f).scale(0.375f).rotateZ(60f * D2R).rotateX(-90f * D2R).rotateZ(20f * D2R);
      } else {
         if (rod) old.rotateZ((float) Math.PI).translate(0f, -0.125f, 0f);
         if (blocking) old.translate(0.05f, 0f, -0.1f).rotateY(-50f * D2R).rotateX(-10f * D2R).rotateZ(-60f * D2R);
         old.translate(0f, 0.1875f, 0f).scale(0.625f, -0.625f, 0.625f).rotateX(-100f * D2R).rotateY(45f * D2R);
      }
      old.mul(OLD_FLAT_ITEM);
      if (leftHand) old = mirror(old);
      Matrix4f hand = new Matrix4f().rotateX(-90f * D2R).rotateY((float) Math.PI).translate((leftHand ? -1f : 1f) / 16f, 0.125f, -0.625f);
      return hand.invert().mul(old).mul(displayMatrix(display, leftHand).invert());
   }

   /** True for vanilla's flat first-person display: rotation (0, +-90, +-25), translation (1.13, 3.2, 1.13)/16, scale 0.68. */
   private static boolean standard(class_804 d) {
      Vector3fc r = d.comp_3747(), t = d.comp_3748(), s = d.comp_3749();
      return near(r.x(), 0f) && near(Math.abs(r.y()), 90f) && near(Math.abs(r.z()), 25f)
         && near(Math.abs(t.x()), 1.13f / 16f) && near(t.y(), 3.2f / 16f) && near(t.z(), 1.13f / 16f)
         && near(s.x(), 0.68f) && near(s.y(), 0.68f) && near(s.z(), 0.68f);
   }

   private static boolean near(float a, float b) {
      return Math.abs(a - b) < 1.0e-3f;
   }

   /** Equip dips from item use are skipped on 1.7/1.8 (except creative block placing); the preview needs one anyway. */
   public static boolean previewDip;
}
