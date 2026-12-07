package com.turtmod.media.lyrics;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * LRC parser with support for multiple time tags per line, the {@code [offset:]} tag, empty "gap" lines and
 * Enhanced LRC word tags ({@code <mm:ss.xx>word}). Word timing is only produced when the file contains it.
 */
public final class LrcParser {
    private static final Pattern LINE_TAG = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]");
    private static final Pattern WORD_TAG = Pattern.compile("<(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?>");
    private static final Pattern OFFSET = Pattern.compile("\\[offset:\\s*([+-]?\\d+)\\s*]", Pattern.CASE_INSENSITIVE);
    private static final long LAST_LINE_MS = 5_000;

    private LrcParser() { }

    private record Raw(long start, String text) { }

    public static Lyrics parse(String source, long durationMs, String sourceName, long sourceId) {
        if (source == null || source.isBlank()) return Lyrics.NONE;
        long offset = 0;
        Matcher om = OFFSET.matcher(source);
        if (om.find()) offset = Long.parseLong(om.group(1));

        List<Raw> raw = new ArrayList<>();
        for (String line : source.split("\\R")) {
            Matcher m = LINE_TAG.matcher(line);
            int end = 0;
            List<Long> times = new ArrayList<>(2);
            while (m.find() && m.start() == end) {
                times.add(time(m.group(1), m.group(2), m.group(3)) - offset);
                end = m.end();
            }
            if (times.isEmpty()) continue;
            String text = line.substring(end);
            for (long t : times) raw.add(new Raw(Math.max(0, t), text));
        }
        raw.sort((a, b) -> Long.compare(a.start, b.start));

        List<Lyrics.Line> lines = new ArrayList<>();
        boolean anyWords = false;
        for (int i = 0; i < raw.size(); i++) {
            Raw r = raw.get(i);
            long nextStart = i + 1 < raw.size() ? raw.get(i + 1).start : -1;
            long endMs = nextStart > r.start ? nextStart : r.start + LAST_LINE_MS;
            if (nextStart < 0 && durationMs > r.start) endMs = Math.min(endMs, durationMs);
            List<Lyrics.Word> words = words(r.text, r.start, endMs, offset);
            String text = WORD_TAG.matcher(r.text).replaceAll("").strip();
            if (text.isEmpty()) continue; // gap marker: it only ends the previous line
            if (!words.isEmpty()) anyWords = true;
            lines.add(new Lyrics.Line(r.start, endMs, text, words));
        }
        if (lines.isEmpty()) return Lyrics.NONE;
        return new Lyrics(anyWords ? Lyrics.Sync.WORD : Lyrics.Sync.LINE, List.copyOf(lines), "", false, sourceName, sourceId);
    }

    /** Enhanced LRC: "<00:01.00>Hello <00:01.50>world". Returns empty when the line has no word tags. */
    private static List<Lyrics.Word> words(String text, long lineStart, long lineEnd, long offset) {
        Matcher m = WORD_TAG.matcher(text);
        List<long[]> tags = new ArrayList<>();
        List<int[]> spans = new ArrayList<>();
        while (m.find()) {
            tags.add(new long[]{time(m.group(1), m.group(2), m.group(3)) - offset});
            spans.add(new int[]{m.start(), m.end()});
        }
        if (tags.isEmpty()) return List.of();
        List<Lyrics.Word> out = new ArrayList<>();
        // text before the first tag belongs to the line start
        String lead = text.substring(0, spans.get(0)[0]);
        if (!lead.isBlank()) out.add(new Lyrics.Word(lineStart, tags.get(0)[0], lead));
        for (int i = 0; i < tags.size(); i++) {
            int from = spans.get(i)[1];
            int to = i + 1 < spans.size() ? spans.get(i + 1)[0] : text.length();
            String w = text.substring(from, to);
            long start = Math.max(lineStart, tags.get(i)[0]);
            long end = i + 1 < tags.size() ? tags.get(i + 1)[0] : lineEnd;
            if (w.isEmpty()) continue; // a trailing tag marks the end of the previous word
            out.add(new Lyrics.Word(start, Math.max(start, end), w));
        }
        // a trailing timestamp after the last word ("<..>word<00:05.00>") ends that word
        if (!out.isEmpty() && spans.get(spans.size() - 1)[1] == text.length() && tags.size() >= 2) {
            Lyrics.Word last = out.get(out.size() - 1);
            out.set(out.size() - 1, new Lyrics.Word(last.startMs(), tags.get(tags.size() - 1)[0], last.text()));
        }
        return List.copyOf(out);
    }

    static long time(String min, String sec, String frac) {
        long ms = 0;
        if (frac != null) {
            ms = Long.parseLong(frac);
            if (frac.length() == 1) ms *= 100;
            else if (frac.length() == 2) ms *= 10;
        }
        return Long.parseLong(min) * 60_000 + Long.parseLong(sec) * 1000 + ms;
    }
}
