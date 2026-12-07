package com.turtmod.media.lyrics;




import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Scores LRCLIB candidates against the playing track so the right <i>recording</i> wins: title and artist
 * similarity, duration agreement (the strongest signal that it is the same cut), version consistency (a live,
 * remix, acoustic or sped-up track must not receive studio lyrics, and vice-versa) and sync quality.
 */
public final class LyricsMatcher {
    private LyricsMatcher() { }

    public record Scored(LrclibClient.Record record, double score, String reason) { }

    public static Scored best(TrackInfo track, List<LrclibClient.Record> candidates) {
        Scored best = null;
        for (LrclibClient.Record r : candidates) {
            Scored s = score(track, r);
            if (s != null && (best == null || s.score > best.score)) best = s;
        }
        return best;
    }

    /** Returns null when the candidate must be rejected. */
    public static Scored score(TrackInfo track, LrclibClient.Record r) {
        String candTitle = TitleCleaner.clean(r.trackName(), r.artistName()).title();
        double title = similarity(TitleCleaner.normalize(candTitle), TitleCleaner.normalize(track.title()));
        if (title < 0.62) return null;

        double artist = 1;
        if (!track.artist().isBlank()) {
            String ca = TitleCleaner.normalize(r.artistName()), ta = TitleCleaner.normalize(track.artist());
            String tp = TitleCleaner.normalize(TitleCleaner.primaryArtist(track.artist()));
            artist = Math.max(similarity(ca, ta), Math.max(ca.contains(tp) && !tp.isEmpty() ? 0.9 : 0, similarity(ca, tp)));
            if (artist < 0.5) return null;
        }

        double durationScore = 0;
        if (track.durationMs() > 0 && r.duration() > 0) {
            double diff = Math.abs(r.duration() - track.durationMs() / 1000.0);
            if (diff > 8) return null; // a different recording (edit / extended / live)
            durationScore = diff <= 2 ? 1.0 : diff <= 4 ? 0.6 : 0.2;
        }

        Set<TitleCleaner.Version> want = track.versions();
        Set<TitleCleaner.Version> have = TitleCleaner.versions(r.trackName() + " " + r.albumName());
        Set<TitleCleaner.Version> missing = new HashSet<>(want);
        missing.removeAll(have);
        Set<TitleCleaner.Version> extra = new HashSet<>(have);
        extra.removeAll(want);
        double version = 0;
        for (TitleCleaner.Version v : missing) version -= penalty(v);
        for (TitleCleaner.Version v : extra) version -= penalty(v) * 1.2;
        if (version <= -1.0) return null;

        if (r.instrumental() && !want.contains(TitleCleaner.Version.INSTRUMENTAL) && !r.hasSynced() && !r.hasPlain()) {
            // an "instrumental" marker is believable only if the title agrees strongly
            if (title < 0.9) return null;
        }

        double sync = r.hasWordSync() && r.hasLyricsfile() ? 0.45 : r.hasSynced() ? 0.3 : r.hasPlain() ? 0 : -0.2;
        double album = 0;
        if (!track.album().isBlank() && !r.albumName().isBlank()) {
            album = similarity(TitleCleaner.normalize(track.album()), TitleCleaner.normalize(r.albumName())) > 0.8 ? 0.15 : 0;
        }
        double total = 1.3 * title + 0.8 * artist + durationScore + version + sync + album;
        return new Scored(r, total, String.format(java.util.Locale.ROOT, "title %.2f artist %.2f duration %.1f version %.1f", title, artist, durationScore, version));
    }

    private static double penalty(TitleCleaner.Version v) {
        return switch (v) {
            case LIVE, REMIX, ACOUSTIC, KARAOKE, INSTRUMENTAL, ACAPELLA -> 1.0;
            case SPED_UP, SLOWED, EXTENDED -> 0.6;
            case COVER, DEMO -> 0.5;
        };
    }

    /** max(normalised Levenshtein, token-set overlap) in [0,1]. */
    public static double similarity(String a, String b) {
        if (a.isEmpty() || b.isEmpty()) return a.equals(b) ? 1 : 0;
        if (a.equals(b)) return 1;
        double lev = 1.0 - (double) levenshtein(a, b) / Math.max(a.length(), b.length());
        Set<String> ta = Set.of(a.split(" ")), tb = Set.of(b.split(" "));
        Set<String> inter = new HashSet<>(ta);
        inter.retainAll(tb);
        double token = (double) inter.size() / Math.min(ta.size(), tb.size());
        double tokenFull = (double) inter.size() / Math.max(ta.size(), tb.size());
        return Math.max(lev, 0.6 * token + 0.4 * tokenFull);
    }

    static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1], cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] t = prev; prev = cur; cur = t;
        }
        return prev[b.length()];
    }
}
