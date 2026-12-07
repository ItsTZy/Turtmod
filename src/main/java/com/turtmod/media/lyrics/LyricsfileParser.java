package com.turtmod.media.lyrics;

import java.util.ArrayList;
import java.util.List;

/**
 * Reader for LRCLIB's YAML "Lyricsfile" format (independently implemented from the published structure):
 *
 * <pre>
 * metadata:
 *   instrumental: false
 * lines:
 * - text: White shirt now red, my bloody nose
 *   start_ms: 14030
 *   end_ms: 17670
 *   words:
 *   - text: 'White '
 *     start_ms: 14030
 * </pre>
 *
 * Supports plain, single-quoted ({@code ''} escapes) and double-quoted scalars plus {@code |} / {@code >} block
 * scalars. Words only get timing that the file actually contains.
 */
public final class LyricsfileParser {
    private LyricsfileParser() { }

    private static final class LineBuilder {
        String text = "";
        long start = -1, end = -1;
        final List<long[]> wordTimes = new ArrayList<>();
        final List<String> wordTexts = new ArrayList<>();
        int lineIndent;
        int wordsKeyIndent = -1;
        boolean inWords;
    }

    public static Lyrics parse(String yaml, long durationMs, String sourceName, long sourceId) {
        if (yaml == null || yaml.isBlank()) return Lyrics.NONE;
        String[] rows = yaml.split("\\R");
        List<LineBuilder> lines = new ArrayList<>();
        String section = "";
        boolean instrumental = false;
        LineBuilder cur = null;
        for (int i = 0; i < rows.length; i++) {
            String row = rows[i];
            if (row.isBlank() || row.stripLeading().startsWith("#")) continue;
            int indent = indentOf(row);
            String body = row.substring(indent);
            boolean item = body.startsWith("- ") || body.equals("-");
            if (item) body = body.length() > 2 ? body.substring(2) : "";
            int keyIndent = item ? indent + 2 : indent;

            if (indent == 0 && !item) {
                int c = body.indexOf(':');
                section = c > 0 ? body.substring(0, c).strip() : body;
                continue;
            }
            if (section.equals("metadata")) {
                if (body.startsWith("instrumental:")) instrumental = value(body.substring(13), rows, i, keyIndent).text.equalsIgnoreCase("true");
                continue;
            }
            if (!section.equals("lines")) continue;

            if (item && (cur == null || indent <= cur.lineIndent)) {
                cur = new LineBuilder();
                cur.lineIndent = indent;
                lines.add(cur);
            } else if (item && cur != null && cur.wordsKeyIndent >= 0 && indent >= cur.wordsKeyIndent) {
                cur.inWords = true;
                cur.wordTexts.add("");
                cur.wordTimes.add(new long[]{-1, -1});
            }
            if (cur == null || body.isEmpty()) continue;
            int colon = body.indexOf(':');
            if (colon <= 0) continue;
            String key = body.substring(0, colon).strip();
            Value v = value(body.substring(colon + 1), rows, i, keyIndent);
            i = v.lastRow;
            boolean wordKey = cur.inWords && keyIndent > cur.wordsKeyIndent;
            if (key.equals("words")) { cur.wordsKeyIndent = indent; cur.inWords = false; continue; }
            if (wordKey && !cur.wordTexts.isEmpty()) {
                int w = cur.wordTexts.size() - 1;
                switch (key) {
                    case "text" -> cur.wordTexts.set(w, v.text);
                    case "start_ms" -> cur.wordTimes.get(w)[0] = num(v.text);
                    case "end_ms" -> cur.wordTimes.get(w)[1] = num(v.text);
                    default -> { }
                }
            } else {
                switch (key) {
                    case "text" -> cur.text = v.text;
                    case "start_ms" -> cur.start = num(v.text);
                    case "end_ms" -> cur.end = num(v.text);
                    default -> { }
                }
            }
        }
        if (instrumental && lines.isEmpty()) return Lyrics.instrumental(sourceName, sourceId);

        lines.removeIf(l -> l.start < 0 || l.text.isBlank());
        lines.sort((a, b) -> Long.compare(a.start, b.start));
        List<Lyrics.Line> out = new ArrayList<>();
        boolean anyWords = false;
        for (int li = 0; li < lines.size(); li++) {
            LineBuilder l = lines.get(li);
            long next = li + 1 < lines.size() ? lines.get(li + 1).start : -1;
            long end = l.end > l.start ? l.end : next > l.start ? next : l.start + 5000;
            if (durationMs > 0 && end > durationMs + 2000) end = durationMs;
            List<Lyrics.Word> words = new ArrayList<>();
            for (int w = 0; w < l.wordTexts.size(); w++) {
                long ws = l.wordTimes.get(w)[0];
                if (ws < 0) { words.clear(); break; } // incomplete timing: don't pretend
                long we = l.wordTimes.get(w)[1];
                if (we <= ws) we = w + 1 < l.wordTexts.size() && l.wordTimes.get(w + 1)[0] > ws ? l.wordTimes.get(w + 1)[0] : Math.max(ws, end);
                words.add(new Lyrics.Word(ws, we, l.wordTexts.get(w)));
            }
            if (!words.isEmpty()) anyWords = true;
            out.add(new Lyrics.Line(l.start, Math.max(end, l.start), l.text.strip(), List.copyOf(words)));
        }
        if (out.isEmpty()) return instrumental ? Lyrics.instrumental(sourceName, sourceId) : Lyrics.NONE;
        return new Lyrics(anyWords ? Lyrics.Sync.WORD : Lyrics.Sync.LINE, List.copyOf(out), "", false, sourceName, sourceId);
    }

    private record Value(String text, int lastRow) { }

    private static Value value(String raw, String[] rows, int row, int keyIndent) {
        String s = raw.strip();
        if (s.equals("|") || s.equals(">") || s.equals("|-") || s.equals(">-")) {
            boolean fold = s.startsWith(">");
            StringBuilder sb = new StringBuilder();
            int i = row + 1;
            for (; i < rows.length; i++) {
                if (rows[i].isBlank()) { sb.append('\n'); continue; }
                if (indentOf(rows[i]) <= keyIndent) break;
                if (sb.length() > 0) sb.append(fold ? ' ' : '\n');
                sb.append(rows[i].strip());
            }
            return new Value(sb.toString().strip(), i - 1);
        }
        if (s.startsWith("'")) {
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c == '\'') {
                    if (i + 1 < s.length() && s.charAt(i + 1) == '\'') { sb.append('\''); i++; } else break;
                } else sb.append(c);
            }
            return new Value(sb.toString(), row);
        }
        if (s.startsWith("\"")) {
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c == '\\' && i + 1 < s.length()) {
                    char n = s.charAt(++i);
                    switch (n) {
                        case 'n' -> sb.append('\n');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (i + 4 < s.length()) { sb.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16)); i += 4; }
                        }
                        default -> sb.append(n);
                    }
                } else if (c == '"') break;
                else sb.append(c);
            }
            return new Value(sb.toString(), row);
        }
        int comment = s.indexOf(" #");
        if (comment >= 0) s = s.substring(0, comment).strip();
        return new Value(s, row);
    }

    private static int indentOf(String row) {
        int i = 0;
        while (i < row.length() && row.charAt(i) == ' ') i++;
        return i;
    }

    private static long num(String s) {
        try { return Long.parseLong(s.strip()); } catch (NumberFormatException e) {
            try { return (long) Double.parseDouble(s.strip()); } catch (NumberFormatException e2) { return -1; }
        }
    }
}
