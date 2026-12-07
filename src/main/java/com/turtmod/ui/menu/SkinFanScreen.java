package com.turtmod.ui.menu;

import com.turtmod.TurtModClient;
import com.turtmod.config.ConfigManager;
import com.turtmod.cosmetics.PresetStore;
import com.turtmod.cosmetics.SkinPreset;
import com.turtmod.cosmetics.skin.SkinLoader;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * Skin fan (its own key): your starred skins (else your most recent) as a row of cards above the hotbar. Click one
 * to wear it at once on your screen ("Only me" mode, no rejoin). Your real skin is the first card. The game keeps
 * running behind it; the key again, Esc or a right click closes it.
 */
public class SkinFanScreen extends class_437 {
   private final List<SkinPreset> cards = new ArrayList<>();
   private final SkinsScreen art = new SkinsScreen(null);
   private float open;
   private long lastNs = System.nanoTime();

   public SkinFanScreen() {
      super(class_2561.method_43470("Skins"));
      List<SkinPreset> all = PresetStore.load();
      for (SkinPreset p : all) if (p.favourite && p.skinFile != null) this.cards.add(p);
      if (this.cards.isEmpty()) {
         all.sort((a, b) -> Long.compare(b.lastUsed, a.lastUsed));
         for (SkinPreset p : all) if (p.skinFile != null && this.cards.size() < 6) this.cards.add(p);
      }
      while (this.cards.size() > 8) this.cards.remove(this.cards.size() - 1);
   }

   @Override
   public boolean method_25421() {
      return false;   // don't pause
   }

   @Override
   public void method_25420(class_332 ctx, int mx, int my, float d) {
      // no blur / dim: the game stays visible
   }

   private float cardX(int i, int n, float cw) {
      return this.field_22789 / 2f - (n * (cw + 6) - 6) / 2f + i * (cw + 6);
   }

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.open = Paint.approach(this.open, 1f, dt, 16f);
      class_327 f = this.field_22793;
      int n = this.cards.size() + 1;
      float cw = 44, ch = 58, y = this.field_22790 - 34 - ch + (1f - this.open) * 20f;
      String cur = TurtModClient.getConfig().hud.localSkinFile;
      for (int i = 0; i < n; i++) {
         float x = this.cardX(i, n, cw);
         boolean hov = mx >= x && mx < x + cw && my >= y && my < y + ch;
         float lift = hov ? 4 : 0;
         SkinPreset p = i == 0 ? null : this.cards.get(i - 1);
         boolean worn = p == null ? cur == null : p.skinFile.equals(cur);
         com.turtmod.ui.kit.PixelBox.box(ctx, x, y - lift, cw, ch, Paint.alpha(TurtMenuScreen.PANEL, 0.92f), worn ? TurtMenuScreen.ACCENT : hov ? TurtMenuScreen.TEXT : TurtMenuScreen.LINE);
         class_2960 tex = p == null ? com.turtmod.cosmetics.CosmeticManager.getCurrentSkinId() : SkinLoader.getTexture(Paths.get(p.skinFile));
         if (tex != null) {
            this.art.drawBust(ctx, tex, p != null && p.slim, x + 3, y - lift + 3, cw - 6, ch - 15);
         }
         String name = Paint.fit(f, p == null ? "My skin" : p.name, (cw - 4) / 0.65f, 1f);
         Paint.textScaled(ctx, f, name, x + cw / 2f - f.method_1727(name) * 0.325f, y - lift + ch - 9, 0.65f, worn ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
      }
      if (this.cards.isEmpty()) {
         String m = "Star skins in the Wardrobe to see them here";
         Paint.textScaled(ctx, f, m, this.field_22789 / 2f - f.method_1727(m) * 0.375f, y - 12, 0.75f, TurtMenuScreen.MUTED);
      }
   }

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      if (click.method_74245() == 1) { this.method_25419(); return true; }
      int n = this.cards.size() + 1;
      float cw = 44, ch = 58, y = this.field_22790 - 34 - ch;
      for (int i = 0; i < n; i++) {
         float x = this.cardX(i, n, cw);
         if (mx >= x && mx < x + cw && my >= y - 4 && my < y + ch) {
            var hc = TurtModClient.getConfig().hud;
            if (i == 0) hc.localSkinFile = null;
            else {
               SkinPreset p = this.cards.get(i - 1);
               hc.localSkinFile = p.skinFile;
               hc.localSkinSlim = p.slim;
            }
            ConfigManager.save(TurtModClient.getConfig());
            com.turtmod.hud.ModuleToastFeature.notifyKey(i == 0 ? "My skin" : this.cards.get(i - 1).name, true);
            this.method_25419();
            return true;
         }
      }
      this.method_25419();
      return true;
   }

   @Override
   public boolean method_25404(class_11908 key) {
      if (TurtModClient.skinFanKey != null && TurtModClient.skinFanKey.method_1417(key)) { this.method_25419(); return true; }
      return super.method_25404(key);
   }
}
