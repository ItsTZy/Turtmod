package com.turtmod.hud;

import com.turtmod.media.lyrics.Lyrics;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_5481;

/**
 * Render-ready layout for every lyric line, built once per song (ported from the user's Resonance project, MIT):
 * per-word widths and offsets, right-to-left text shaped by Minecraft's own text pipeline, and an honest
 * "estimated" word sweep for songs that only have line timing (spread over the line by word length).
 */
public final class LyricsLayout {
   public static final class Word {
      public final class_5481 text;
      public final int width;
      public int x;
      public final long startMs, endMs;
      public final boolean estimated, backing;

      Word(class_5481 text, int width, long startMs, long endMs, boolean estimated, boolean backing) {
         this.text = text;
         this.width = width;
         this.startMs = startMs;
         this.endMs = endMs;
         this.estimated = estimated;
         this.backing = backing;
      }
   }

   public static final class Line {
      public final Lyrics.Line line;
      public final class_5481 text;
      public final int width;
      public final boolean rtl, realWords;
      public final List<Word> words;

      Line(Lyrics.Line line, class_5481 text, int width, boolean rtl, boolean realWords, List<Word> words) {
         this.line = line;
         this.text = text;
         this.width = width;
         this.rtl = rtl;
         this.realWords = realWords;
         this.words = words;
      }
   }

   private Lyrics source;
   private final List<Line> lines = new ArrayList<>();

   public List<Line> lines() {
      return lines;
   }

   public void update(Lyrics lyrics, class_327 tr) {
      if (lyrics == source) return;
      source = lyrics;
      lines.clear();
      for (Lyrics.Line l : lyrics.lines()) lines.add(layout(l, tr));
   }

   private static Line layout(Lyrics.Line line, class_327 tr) {
      String text = clean(line.text());
      boolean rtl = isRtl(text);
      class_5481 lineText = class_2561.method_43470(rtl ? tr.method_1721(text) : text).method_30937();
      List<Word> words = new ArrayList<>();
      boolean real = line.hasWords();
      int depth = 0;
      if (real) {
         for (Lyrics.Word w : line.words()) {
            boolean backing = depth > 0 || w.text().strip().startsWith("(");
            depth = Math.max(0, depth + parenDelta(w.text()));
            words.add(word(w.text(), w.startMs(), w.endMs(), false, backing, rtl, tr));
         }
      } else {
         // line timing only: spread 85% of the line over its words by length (shown as an estimate, never as exact)
         String[] parts = text.split("(?<= )");
         int total = 0;
         for (String p : parts) total += Math.max(1, p.strip().length());
         long dur = Math.max(400, Math.min(line.endMs() - line.startMs(), 12_000)) * 85 / 100;
         long t = line.startMs();
         for (String p : parts) {
            long d = dur * Math.max(1, p.strip().length()) / Math.max(1, total);
            boolean backing = depth > 0 || p.strip().startsWith("(");
            depth = Math.max(0, depth + parenDelta(p));
            words.add(word(p, t, t + d, true, backing, rtl, tr));
            t += d;
         }
      }
      int sum = 0;
      for (Word w : words) sum += w.width;
      int x = rtl ? sum : 0;
      for (Word w : words) {
         if (rtl) {
            x -= w.width;
            w.x = x;
         } else {
            w.x = x;
            x += w.width;
         }
      }
      return new Line(line, lineText, Math.max(tr.method_30880(lineText), sum), rtl, real, List.copyOf(words));
   }

   /** Section labels like "[Chorus]" are not sung: drop them from the shown text. */
   private static String clean(String s) {
      String t = s.replaceAll("\\[[^\\]]{1,24}\\]", "").strip();
      return t.isEmpty() ? s.strip() : t;
   }

   private static Word word(String raw, long start, long end, boolean estimated, boolean backing, boolean rtl, class_327 tr) {
      String s = raw;
      if (rtl) {
         boolean trailing = s.endsWith(" ");
         s = tr.method_1721(s.strip());
         if (trailing) s = " " + s;
      }
      class_5481 t = class_2561.method_43470(s).method_30937();
      return new Word(t, tr.method_30880(t), start, end, estimated, backing);
   }

   private static int parenDelta(String s) {
      int d = 0;
      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         if (c == '(') d++;
         else if (c == ')') d--;
      }
      return d;
   }

   /** True when the first strong directional character is right-to-left (Arabic, Hebrew, ...). */
   public static boolean isRtl(String s) {
      for (int i = 0; i < s.length(); ) {
         int cp = s.codePointAt(i);
         i += Character.charCount(cp);
         byte d = Character.getDirectionality(cp);
         if (d == Character.DIRECTIONALITY_RIGHT_TO_LEFT || d == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC) return true;
         if (d == Character.DIRECTIONALITY_LEFT_TO_RIGHT) return false;
      }
      return false;
   }
}
