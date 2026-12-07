package com.turtmod.media.lyrics;

import java.util.List;

/**
 * Parsed lyrics with honest timing information.
 *
 * <ul>
 *   <li>{@link Sync#WORD}: real per-word timestamps from the source (Lyricsfile word sync or Enhanced LRC).</li>
 *   <li>{@link Sync#LINE}: line timestamps only. Word positions are <i>never</i> fabricated; renderers may offer
 *       an explicitly-labelled estimated sweep.</li>
 *   <li>{@link Sync#PLAIN}: text without timing (shown as a static card, not synchronised).</li>
 * </ul>
 */
public record Lyrics(Sync sync, List<Line> lines, String plain, boolean instrumental, String sourceName, long sourceId) {
    public enum Sync { WORD, LINE, PLAIN, NONE }

    public static final Lyrics NONE = new Lyrics(Sync.NONE, List.of(), "", false, "", -1);

    public static Lyrics instrumental(String source, long id) {
        return new Lyrics(Sync.NONE, List.of(), "", true, source, id);
    }

    /**
     * @param endMs  end of the line (next line's start, or the source's end time)
     * @param words  empty unless the source supplied real word timing
     */
    public record Line(long startMs, long endMs, String text, List<Word> words) {
        public boolean hasWords() { return !words.isEmpty(); }
    }

    /** @param text includes trailing whitespace exactly as the source provides it */
    public record Word(long startMs, long endMs, String text) { }

    public boolean synced() { return sync == Sync.WORD || sync == Sync.LINE; }

    /** Index of the line active at {@code positionMs}, or -1 before the first line. Binary search. */
    public int lineAt(long positionMs) {
        int lo = 0, hi = lines.size() - 1, found = -1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (lines.get(mid).startMs() <= positionMs) { found = mid; lo = mid + 1; } else hi = mid - 1;
        }
        return found;
    }
}
