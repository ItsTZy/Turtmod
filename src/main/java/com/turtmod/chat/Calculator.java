package com.turtmod.chat;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.turtmod.TurtModClient;
import com.turtmod.config.ConfigManager;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.TurtChat;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.class_124;
import net.minecraft.class_2558;
import net.minecraft.class_2561;
import net.minecraft.class_2568;
import net.minecraft.class_310;
import net.minecraft.class_5250;

/**
 * Calculator: {@code /calc <maths>} in chat (idea from CalcMod; own parser, no library).
 * Operators + - * / % (remainder) ^ (power) ! (factorial), brackets, functions sqrt cbrt abs floor ceil round
 * min max log ln sin cos tan, and Minecraft units: stack (64), sb (shulker box, 1728), dub (double chest, 3456),
 * the 16-stack forms stack16 / sb16 / dub16, min (60), hour (3600), x / y / z (your block position), health, pi, e.
 * Shortcuts: nether / overworld coords, items -> stacks / shulkers, distance, random, and saved custom functions
 * ("/calc custom add f [a]*2+[b]", then "f(3, 4)"). Results are green; click one to copy it.
 */
public final class Calculator {
   private Calculator() {
   }

   private static TurtModConfig cfg() {
      return TurtModClient.getConfig();
   }

   private static boolean on() {
      TurtModConfig c = cfg();
      return c != null && c.misc.enabled && c.misc.calculator;
   }

   public static void register(CommandDispatcher<FabricClientCommandSource> d) {
      var root = ClientCommandManager.literal("calc");
      root.executes(ctx -> { help(); return 1; });
      root.then(ClientCommandManager.literal("help").executes(ctx -> { help(); return 1; }));
      root.then(word("nether", a -> portal(a, true)));
      root.then(word("overworld", a -> portal(a, false)));
      root.then(word("dist", a -> dist(a, true)));
      root.then(word("dist2d", a -> dist(a, false)));
      root.then(word("items", Calculator::items));
      root.then(word("random", Calculator::random));
      root.then(word("custom", Calculator::custom));
      root.then(word("history", Calculator::history));
      root.then(ClientCommandManager.argument("maths", StringArgumentType.greedyString()).executes(ctx -> {
         run(() -> eval(StringArgumentType.getString(ctx, "maths")));
         return 1;
      }));
      d.register(root);
   }

   /** A sub-command with optional free text after it. */
   private static com.mojang.brigadier.builder.LiteralArgumentBuilder<FabricClientCommandSource> word(String name, java.util.function.Consumer<String> body) {
      return ClientCommandManager.literal(name)
         .executes(ctx -> { run(() -> body.accept("")); return 1; })
         .then(ClientCommandManager.argument("args", StringArgumentType.greedyString())
            .executes(ctx -> { run(() -> body.accept(StringArgumentType.getString(ctx, "args"))); return 1; }));
   }

   private static void run(Runnable r) {
      if (!on()) {
         say(class_2561.method_43470("The Calculator module is off.").method_27692(class_124.field_1080));
         return;
      }
      try {
         r.run();
      } catch (IllegalArgumentException | ArithmeticException e) {
         say(class_2561.method_43470(e.getMessage() == null ? "Can't work that out." : e.getMessage()).method_27692(class_124.field_1061));
      }
   }

   // ---------------------------------------------------------------- commands

   /** Last answer ("ans" in the next sum) and the last 10 sums (/calc history). */
   private static double ans = 0;
   private static final java.util.ArrayDeque<String> HISTORY = new java.util.ArrayDeque<>();

   private static void eval(String expr) {
      String e = expr.replaceAll("(?i)\\bans\\b", "(" + java.math.BigDecimal.valueOf(ans).toPlainString() + ")");
      double v = evaluate(e);
      ans = v;
      HISTORY.addFirst(expr.trim() + " = " + fmt(v));
      while (HISTORY.size() > 10) HISTORY.removeLast();
      say(class_2561.method_43470(expr.trim() + " = ").method_27692(class_124.field_1080).method_10852(result(v)));
   }

   private static void history(String args) {
      if (HISTORY.isEmpty()) {
         say(class_2561.method_43470("No sums yet.").method_27692(class_124.field_1080));
         return;
      }
      say(class_2561.method_43470("Last sums (click one to copy):").method_27692(class_124.field_1080));
      for (String h : HISTORY) say(copyable(h));
   }

   private static void portal(String args, boolean toNether) {
      double[] p = args.isBlank() ? here() : nums(args, 2, "x z");
      double k = toNether ? 1 / 8.0 : 8.0;
      double x = p.length == 3 ? p[0] : p[0], z = p.length == 3 ? p[2] : p[1];
      String to = (toNether ? "Nether" : "Overworld") + ": ";
      say(class_2561.method_43470(to).method_27692(class_124.field_1080).method_10852(copyable(fmt(Math.floor(x * k)) + " " + fmt(Math.floor(z * k)))));
   }

   private static void dist(String args, boolean threeD) {
      double[] here = here();
      double[] p = nums(args, threeD ? 3 : 2, threeD ? "x y z" : "x z");
      double dx = p[0] - here[0], dz = (threeD ? p[2] : p[1]) - here[2], dy = threeD ? p[1] - here[1] : 0;
      say(class_2561.method_43470("Distance: ").method_27692(class_124.field_1080).method_10852(result(Math.sqrt(dx * dx + dy * dy + dz * dz))));
   }

   private static void items(String args) {
      long n = Math.round(evaluate(args.isBlank() ? "0" : args));
      long stacks = n / 64, rest = n % 64;
      String s = fmt(n) + " = " + fmt(stacks) + " stacks + " + rest + "  ·  " + two(n / 1728.0) + " shulkers  ·  " + two(n / 3456.0) + " dubs";
      say(class_2561.method_43470(s).method_27692(class_124.field_1060));
   }

   private static void random(String args) {
      double[] p = nums(args, -1, "max  or  min max");
      long lo = p.length >= 2 ? Math.round(p[0]) : 1, hi = Math.round(p.length >= 2 ? p[1] : p[0]);
      if (hi < lo) throw new IllegalArgumentException("The max is smaller than the min.");
      say(class_2561.method_43470("Random " + lo + "-" + hi + ": ").method_27692(class_124.field_1080).method_10852(result(ThreadLocalRandom.current().nextLong(lo, hi + 1))));
   }

   private static void custom(String args) {
      Map<String, String> fns = cfg().misc.calcFunctions;
      String[] w = args.trim().split("\\s+", 3);
      String verb = w.length > 0 ? w[0].toLowerCase(Locale.ROOT) : "";
      switch (verb) {
         case "add" -> {
            if (w.length < 3 || !w[1].matches("[a-zA-Z_][a-zA-Z0-9_]*")) throw new IllegalArgumentException("Use: /calc custom add <name> <maths with [params]>");
            fns.put(w[1].toLowerCase(Locale.ROOT), w[2]);
            ConfigManager.save(cfg());
            say(class_2561.method_43470("Saved " + w[1] + "(" + String.join(", ", params(w[2])) + ") = " + w[2]).method_27692(class_124.field_1060));
         }
         case "remove" -> {
            if (w.length < 2 || fns.remove(w[1].toLowerCase(Locale.ROOT)) == null) throw new IllegalArgumentException("No function called that.");
            ConfigManager.save(cfg());
            say(class_2561.method_43470("Removed " + w[1]).method_27692(class_124.field_1080));
         }
         default -> {   // list
            if (fns.isEmpty()) { say(class_2561.method_43470("No saved functions. /calc custom add double [n]*2").method_27692(class_124.field_1080)); return; }
            for (var e : fns.entrySet()) say(class_2561.method_43470(e.getKey() + "(" + String.join(", ", params(e.getValue())) + ") = " + e.getValue()).method_27692(class_124.field_1080));
         }
      }
   }

   private static void help() {
      String[] lines = {
         "/calc 3*64+5   ·   + - * / % ^ !  ( )   sqrt abs round min max log sin...",
         "Units: stack sb dub (64 / 1728 / 3456), stack16 sb16 dub16, min hour, x y z, health",
         "/calc nether [x z]  ·  /calc overworld [x z]  ·  /calc dist x y z  ·  /calc dist2d x z",
         "/calc items <n>  ·  /calc random <max> | <min> <max>",
         "ans = your last answer (/calc ans*2)  ·  /calc history = last 10 sums",
         "/calc custom add <name> <maths with [a] [b]>  ·  then  /calc name(1, 2)  ·  custom list | remove <name>",
         "Click a green result to copy it."};
      for (String l : lines) say(class_2561.method_43470(l).method_27692(class_124.field_1080));
   }

   // ---------------------------------------------------------------- helpers

   private static double[] here() {
      var p = class_310.method_1551().field_1724;
      if (p == null) throw new IllegalArgumentException("Join a world first.");
      return new double[]{Math.floor(p.method_23317()), Math.floor(p.method_23318()), Math.floor(p.method_23321())};
   }

   /** Space-separated numbers (each may be maths). want = -1: 1 or more. */
   private static double[] nums(String args, int want, String usage) {
      String[] parts = args.trim().isEmpty() ? new String[0] : args.trim().split("\\s+");
      if (want > 0 && parts.length != want || want < 0 && parts.length == 0) throw new IllegalArgumentException("Use: " + usage);
      double[] out = new double[parts.length];
      for (int i = 0; i < parts.length; i++) out[i] = evaluate(parts[i]);
      return out;
   }

   private static void say(class_2561 msg) {
      var p = class_310.method_1551().field_1724;
      if (p != null) p.method_7353(TurtChat.prefix().method_10852(msg), false);
   }

   private static class_5250 result(double v) {
      return copyable(fmt(v));
   }

   private static class_5250 copyable(String s) {
      String raw = s.replace(",", "");
      return class_2561.method_43470(s).method_27694(st -> st.method_10977(class_124.field_1060)
         .method_10958(new class_2558.class_10606(raw))
         .method_10949(new class_2568.class_10613(class_2561.method_43470("Click to copy"))));
   }

   private static final ThreadLocal<DecimalFormat> FMT = ThreadLocal.withInitial(() -> new DecimalFormat("#,##0.###", DecimalFormatSymbols.getInstance(Locale.ROOT)));

   static String fmt(double v) {
      if (Double.isNaN(v) || Double.isInfinite(v)) throw new ArithmeticException("That has no answer.");
      return FMT.get().format(v);
   }

   private static String two(double v) {
      return String.format(Locale.ROOT, "%.2f", v);
   }

   private static List<String> params(String body) {
      List<String> out = new ArrayList<>();
      var m = java.util.regex.Pattern.compile("\\[([a-zA-Z0-9_]+)]").matcher(body);
      while (m.find()) if (!out.contains(m.group(1))) out.add(m.group(1));
      return out;
   }

   // ---------------------------------------------------------------- the parser

   public static double evaluate(String expr) {
      String s = expr.trim();
      if (s.isEmpty()) throw new IllegalArgumentException("Type some maths, e.g. /calc 3*64+5");
      if (!s.matches(".*[a-zA-Z_]\\s*\\(.*")) s = s.replaceAll("(?<=\\d),(?=\\d{3}(\\D|$))", "");   // 1,000 = 1000 (unless commas split function args)
      return new Parser(s, 0).parse();
   }

   private static final class Parser {
      private final String s;
      private final int depth;
      private int i;

      Parser(String s, int depth) {
         this.s = s;
         this.depth = depth;
         if (depth > 16) throw new IllegalArgumentException("Custom functions call each other too deep.");
      }

      double parse() {
         double v = this.sum();
         this.ws();
         if (this.i < this.s.length()) throw new IllegalArgumentException("Don't understand \"" + this.s.substring(this.i) + "\"");
         return v;
      }

      private void ws() {
         while (this.i < this.s.length() && Character.isWhitespace(this.s.charAt(this.i))) this.i++;
      }

      private boolean eat(char c) {
         this.ws();
         if (this.i < this.s.length() && this.s.charAt(this.i) == c) { this.i++; return true; }
         return false;
      }

      private double sum() {
         double v = this.product();
         while (true) {
            if (this.eat('+')) v += this.product();
            else if (this.eat('-')) v -= this.product();
            else return v;
         }
      }

      private double product() {
         double v = this.unary();
         while (true) {
            if (this.eat('*')) v *= this.unary();
            else if (this.eat('/')) {
               double d = this.unary();
               if (d == 0) throw new ArithmeticException("Can't divide by 0.");
               v /= d;
            } else if (this.eat('%')) v %= this.unary();
            else return v;
         }
      }

      private double unary() {
         if (this.eat('-')) return -this.unary();
         if (this.eat('+')) return this.unary();
         return this.power();
      }

      private double power() {
         double base = this.postfix();
         if (this.eat('^')) return Math.pow(base, this.unary());   // right-assoc: 2^3^2 = 2^9
         return base;
      }

      private double postfix() {
         double v = this.atom();
         while (this.eat('!')) {
            if (v < 0 || v != Math.floor(v) || v > 170) throw new IllegalArgumentException("Factorial needs a whole number 0-170.");
            double f = 1;
            for (int k = 2; k <= v; k++) f *= k;
            v = f;
         }
         return v;
      }

      private double atom() {
         this.ws();
         if (this.eat('(')) {
            double v = this.sum();
            if (!this.eat(')')) throw new IllegalArgumentException("Missing a ).");
            return v;
         }
         int st = this.i;
         if (this.i < this.s.length() && (Character.isDigit(this.s.charAt(this.i)) || this.s.charAt(this.i) == '.')) {
            while (this.i < this.s.length() && (Character.isDigit(this.s.charAt(this.i)) || this.s.charAt(this.i) == '.')) this.i++;
            if (this.i < this.s.length() && (this.s.charAt(this.i) == 'e' || this.s.charAt(this.i) == 'E') && this.i + 1 < this.s.length() && (Character.isDigit(this.s.charAt(this.i + 1)) || this.s.charAt(this.i + 1) == '-')) {
               this.i += 2;
               while (this.i < this.s.length() && Character.isDigit(this.s.charAt(this.i))) this.i++;
            }
            try {
               return Double.parseDouble(this.s.substring(st, this.i));
            } catch (NumberFormatException e) {
               throw new IllegalArgumentException("Bad number \"" + this.s.substring(st, this.i) + "\"");
            }
         }
         if (this.i < this.s.length() && (Character.isLetter(this.s.charAt(this.i)) || this.s.charAt(this.i) == '_')) {
            while (this.i < this.s.length() && (Character.isLetterOrDigit(this.s.charAt(this.i)) || this.s.charAt(this.i) == '_')) this.i++;
            String name = this.s.substring(st, this.i).toLowerCase(Locale.ROOT);
            if (this.eat('(')) {
               List<Double> args = new ArrayList<>();
               if (!this.eat(')')) {
                  do args.add(this.sum()); while (this.eat(','));
                  if (!this.eat(')')) throw new IllegalArgumentException("Missing a ) after " + name + "(");
               }
               return this.call(name, args);
            }
            return this.variable(name);
         }
         throw new IllegalArgumentException(this.i < this.s.length() ? "Don't understand \"" + this.s.substring(this.i) + "\"" : "The maths ends too early.");
      }

      private double variable(String n) {
         return switch (n) {
            case "stack" -> 64;
            case "stack16" -> 16;
            case "sb" -> 1728;
            case "sb16" -> 432;
            case "dub" -> 3456;
            case "dub16" -> 864;
            case "min" -> 60;
            case "hour" -> 3600;
            case "pi" -> Math.PI;
            case "e" -> Math.E;
            case "x" -> here()[0];
            case "y" -> here()[1];
            case "z" -> here()[2];
            case "health" -> {
               var p = class_310.method_1551().field_1724;
               if (p == null) throw new IllegalArgumentException("Join a world first.");
               yield p.method_6032();
            }
            default -> throw new IllegalArgumentException("Unknown name \"" + n + "\". /calc help lists them.");
         };
      }

      private double call(String n, List<Double> a) {
         String body = cfg() == null ? null : cfg().misc.calcFunctions.get(n);
         if (body != null) {   // saved function: fill its [params] in order, then work it out
            List<String> ps = params(body);
            if (ps.size() != a.size()) throw new IllegalArgumentException(n + " needs " + ps.size() + " number(s).");
            String filled = body;
            for (int k = 0; k < ps.size(); k++) filled = filled.replace("[" + ps.get(k) + "]", "(" + Double.toString(a.get(k)) + ")");
            return new Parser(filled, this.depth + 1).parse();
         }
         java.util.function.IntPredicate need = k -> {
            if (a.size() != k) throw new IllegalArgumentException(n + " needs " + k + " number(s).");
            return true;
         };
         return switch (n) {
            case "sqrt" -> { need.test(1); yield Math.sqrt(a.get(0)); }
            case "cbrt" -> { need.test(1); yield Math.cbrt(a.get(0)); }
            case "abs" -> { need.test(1); yield Math.abs(a.get(0)); }
            case "floor" -> { need.test(1); yield Math.floor(a.get(0)); }
            case "ceil" -> { need.test(1); yield Math.ceil(a.get(0)); }
            case "round" -> { need.test(1); yield (double) Math.round(a.get(0)); }
            case "ln" -> { need.test(1); yield Math.log(a.get(0)); }
            case "log" -> { need.test(1); yield Math.log10(a.get(0)); }
            case "sin" -> { need.test(1); yield Math.sin(a.get(0)); }
            case "cos" -> { need.test(1); yield Math.cos(a.get(0)); }
            case "tan" -> { need.test(1); yield Math.tan(a.get(0)); }
            case "min", "max" -> {
               if (a.isEmpty()) throw new IllegalArgumentException(n + " needs numbers.");
               double r = a.get(0);
               for (double d : a) r = n.equals("min") ? Math.min(r, d) : Math.max(r, d);
               yield r;
            }
            default -> throw new IllegalArgumentException("Unknown function \"" + n + "\". /calc help lists them.");
         };
      }
   }
}
