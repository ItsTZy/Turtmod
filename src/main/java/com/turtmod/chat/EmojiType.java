package com.turtmod.chat;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Emoji Type: ":code:" turns into a plain Unicode symbol while you type (everyone sees it, no textures), and typing
 * ":" + letters in chat lists matches in the vanilla suggestion popup. Own table: only BMP symbols, which the vanilla
 * font draws (unifont fallback), so nothing shows as a box. Custom codes: config/turtmod/emoji.txt, "code=symbol".
 */
public final class EmojiType {
   private EmojiType() {
   }

   private static final Map<String, String> BUILTIN = new LinkedHashMap<>();
   private static Map<String, String> all;
   /** Pack of each built-in code: 0 = symbols (PvP, marks, arrows), 1 = faces + hands, 2 = kaomoji. */
   private static final Map<String, Integer> PACK = new java.util.HashMap<>();
   private static int packKey = -1;

   static {
      String[][] t = {
         // PvP and Minecraft
         {"sword", "⚔"}, {"swords", "⚔"}, {"pickaxe", "⛏"}, {"axe", "🪓"}, {"bow", "🏹"},
         {"shield", "🛡"}, {"skull", "☠"}, {"crossbones", "☠"}, {"potion", "⚗"}, {"anchor", "⚓"},
         {"trident", "🔱"}, {"bomb", "💣"}, {"crown", "♛"}, {"gem", "◆"}, {"diamond", "♦"},
         {"heart", "❤"}, {"hearts", "♥"}, {"star", "★"}, {"star2", "☆"}, {"sparkle", "✨"},
         {"fire", "♨"}, {"zap", "⚡"}, {"bolt", "⚡"}, {"snow", "❄"}, {"sun", "☀"}, {"cloud", "☁"},
         {"umbrella", "☂"}, {"moon", "☽"}, {"comet", "☄"}, {"flower", "✿"}, {"clover", "☘"},
         {"music", "♫"}, {"note", "♪"}, {"flag", "⚑"}, {"hourglass", "⌛"}, {"watch", "⌚"},
         {"phone", "☎"}, {"mail", "✉"}, {"pencil", "✎"}, {"scissors", "✂"}, {"key", "⚿"},
         {"warning", "⚠"}, {"radioactive", "☢"}, {"biohazard", "☣"}, {"recycle", "♻"},
         {"wheelchair", "♿"}, {"coffee", "☕"}, {"chess", "♞"}, {"king", "♚"}, {"queen", "♛"},
         {"spade", "♠"}, {"club", "♣"},
         // faces and hands
         {"smile", "☺"}, {"happy", "☻"}, {"sad", "☹"}, {"peace", "☮"}, {"yinyang", "☯"},
         {"point_up", "☝"}, {"point_right", "☞"}, {"point_left", "☜"}, {"v", "✌"}, {"writing", "✍"},
         {"fist", "✊"}, {"hand", "✋"},
         // marks and arrows
         {"check", "✔"}, {"x", "✖"}, {"cross", "✘"}, {"plus", "➕"}, {"heavy_check", "✅"},
         {"no", "⊘"}, {"infinity", "∞"}, {"arrow_up", "↑"}, {"arrow_down", "↓"}, {"arrow_left", "←"},
         {"arrow_right", "→"}, {"arrows", "⇄"}, {"up", "▲"}, {"down", "▼"}, {"right", "▶"},
         {"left", "◀"}, {"dot", "•"}, {"circle", "●"}, {"square", "■"}, {"triangle", "▲"},
         {"degree", "°"}, {"copyright", "©"}, {"tm", "™"}, {"section", "§"}, {"pi", "π"},
         {"alpha", "α"}, {"beta", "β"}, {"omega", "Ω"}, {"sigma", "Σ"}, {"delta", "Δ"},
         // kaomoji
         {"shrug", "¯\\_(ツ)_/¯"}, {"tableflip", "(╯°□°)╯︵ ┻━┻"},
         {"unflip", "┬─┬ノ( º _ ºノ)"}, {"lenny", "( ͡° ͜ʖ ͡°)"},
         {"disapprove", "ಠ_ಠ"}, {"cry", "(╥﹏╥)"}, {"bear", "ʕ•ᴥ•ʔ"},
         {"gg", "ᴳᴳ"}, {"ez", "ᴱᶻ"}, {"owo", "(•ω•)"}, {"hug", "(づ￣ ³￣)づ"}};
      int pack = 0;
      for (String[] e : t) {
         if (e[0].equals("smile")) pack = 1;
         else if (e[0].equals("check")) pack = 0;
         else if (e[0].equals("shrug")) pack = 2;
         PACK.put(e[0], pack);
         // keep only Basic-Multilingual-Plane text (surrogate pairs = colour emoji the vanilla font can't draw)
         boolean bmp = true;
         for (int i = 0; i < e[1].length(); i++) if (Character.isSurrogate(e[1].charAt(i))) bmp = false;
         if (bmp) BUILTIN.put(e[0], e[1]);
      }
   }

   public static boolean enabled() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.misc.emojiType;
   }

   /** Built-in table plus the user's own codes (config/turtmod/emoji.txt). Reloaded when that file changes. */
   public static Map<String, String> table() {
      java.nio.file.Path p = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("turtmod").resolve("emoji.txt");
      long mod = 0;
      try {
         if (java.nio.file.Files.exists(p)) mod = java.nio.file.Files.getLastModifiedTime(p).toMillis();
      } catch (java.io.IOException ignored) {
      }
      TurtModConfig cfg = TurtModClient.getConfig();
      int key = cfg == null ? 7 : (cfg.misc.emojiSymbols ? 1 : 0) | (cfg.misc.emojiFaces ? 2 : 0) | (cfg.misc.emojiKaomoji ? 4 : 0);
      if (all == null || mod != customStamp || key != packKey) {
         packKey = key;
         Map<String, String> m = new LinkedHashMap<>();
         for (Map.Entry<String, String> e : BUILTIN.entrySet()) {
            if ((key & (1 << PACK.getOrDefault(e.getKey(), 0))) != 0) m.put(e.getKey(), e.getValue());
         }
         if (mod != 0) {
            try {
               for (String line : java.nio.file.Files.readAllLines(p)) {
                  int eq = line.indexOf('=');
                  if (line.startsWith("#") || eq <= 0) continue;
                  String code = line.substring(0, eq).trim().toLowerCase(java.util.Locale.ROOT);
                  String val = line.substring(eq + 1).trim();
                  if (code.matches("[a-z0-9_+-]+") && !val.isEmpty()) m.put(code, val);
               }
            } catch (java.io.IOException ignored) {
            }
         }
         all = m;
         customStamp = mod;
      }
      return all;
   }

   private static long customStamp = -1;
   private static long lastCheck;

   /** Cheap per-keystroke access: re-checks the custom file at most once a second. */
   static Map<String, String> fast() {
      long now = System.currentTimeMillis();
      if (all == null || now - lastCheck > 1000) {
         lastCheck = now;
         return table();
      }
      return all;
   }

   /** Replace every complete ":code:" with its symbol. "SYMBOL :code:" (what picking a suggestion inserts) becomes
    *  just the symbol. Unknown codes stay as typed. */
   public static String convert(String s) {
      if (s == null || s.indexOf(':') < 0) return s;
      Map<String, String> m = fast();
      StringBuilder out = new StringBuilder(s.length());
      int i = 0;
      while (i < s.length()) {
         char ch = s.charAt(i);
         if (ch == ':') {
            int end = s.indexOf(':', i + 1);
            if (end > i + 1) {
               String code = s.substring(i + 1, end).toLowerCase(java.util.Locale.ROOT);
               String sym = code.matches("[a-z0-9_+-]+") ? m.get(code) : null;
               if (sym != null) {
                  String suffix = sym + " ";
                  if (out.length() >= suffix.length() && out.substring(out.length() - suffix.length()).equals(suffix)) {
                     out.setLength(out.length() - 1);   // drop the space; keep the one symbol
                  } else {
                     out.append(sym);
                  }
                  i = end + 1;
                  continue;
               }
            }
         }
         out.append(ch);
         i++;
      }
      return out.toString();
   }

   /** Suggestions for a partial ":code" (prefix matches first, then anywhere), each "SYMBOL :code:". */
   public static List<String> suggest(String partial, int limit) {
      String q = partial.toLowerCase(java.util.Locale.ROOT);
      List<String> first = new ArrayList<>(), rest = new ArrayList<>();
      for (Map.Entry<String, String> e : fast().entrySet()) {
         String label = e.getValue() + " :" + e.getKey() + ":";
         if (e.getKey().startsWith(q)) first.add(label);
         else if (e.getKey().contains(q)) rest.add(label);
      }
      first.addAll(rest);
      return first.size() > limit ? first.subList(0, limit) : first;
   }
}
