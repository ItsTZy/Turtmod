package com.turtmod.media.lyrics;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;



import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * Finds lyrics for the playing track on a background thread: manual pin → disk cache → LRCLIB exact lookup →
 * LRCLIB search with recording-aware scoring. Network failures back off and retry; a definitive "not found"
 * is cached for 12 hours. Also stores per-song sync offsets and manual lyric choices.
 */
public final class LyricsService implements AutoCloseable {
    public enum Status { DISABLED, NO_TRACK, SEARCHING, FOUND, INSTRUMENTAL, NOT_FOUND, OFFLINE }

    public record State(Status status, Lyrics lyrics, TrackInfo track, String detail, long generation) {
        static final State NO_TRACK = new State(Status.NO_TRACK, Lyrics.NONE, null, "", 0);
    }

    private static final long NEGATIVE_TTL_MS = 12 * 3600_000L;
    private static final int CACHE_LIMIT = 800;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();


    private final LrclibClient client;
    private final Path cacheDir;
    private final Path prefsFile;
    private final Consumer<String> log;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "TurtMod lyrics");
        t.setContextClassLoader(com.turtmod.TurtModClient.class.getClassLoader());   // knot loader: vanilla ServiceLoaders (address resolver) need it
        t.setDaemon(true);
        return t;
    });
    private final AtomicLong generation = new AtomicLong();
    private int writes;
    private final Map<String, Integer> offsets = new ConcurrentHashMap<>();
    private final Map<String, Long> pins = new ConcurrentHashMap<>();
    private volatile State state = State.NO_TRACK;
    private volatile boolean enabled = true;
    private volatile TrackInfo track;

    public LyricsService(LrclibClient client, Path dataDir, Consumer<String> log) {
        this.client = client;
        this.cacheDir = dataDir.resolve("lyrics");
        this.prefsFile = dataDir.resolve("lyrics-prefs.json");
        this.log = log == null ? s -> { } : log;
        loadPrefs();
    }

    public State state() { return state; }

    public void setEnabled(boolean value) {
        if (enabled == value) return;
        enabled = value;
        if (!value) state = new State(Status.DISABLED, Lyrics.NONE, track, "", generation.incrementAndGet());
        else trackChanged(track, false);
    }

    public void trackChanged(TrackInfo now) { trackChanged(now, false); }

    /** Re-resolves the current track, bypassing the cache. */
    public void reload() { trackChanged(track, true); }

    private void trackChanged(TrackInfo now, boolean bypassCache) {
        this.track = now;
        long gen = generation.incrementAndGet();
        if (!enabled) { state = new State(Status.DISABLED, Lyrics.NONE, now, "", gen); return; }
        if (now == null || now.title().isBlank()) { state = new State(Status.NO_TRACK, Lyrics.NONE, now, "", gen); return; }
        state = new State(Status.SEARCHING, Lyrics.NONE, now, "Looking up lyrics…", gen);
        worker.execute(() -> resolve(now, gen, bypassCache));
    }

    private boolean current(long gen) { return generation.get() == gen; }

    private void resolve(TrackInfo t, long gen, boolean bypassCache) {
        long[] backoff = {2_000, 5_000, 10_000, 20_000, 40_000, 60_000};
        for (int attempt = 0; current(gen); attempt++) {
            try {
                State result = lookup(t, gen, bypassCache);
                if (current(gen)) state = result;
                return;
            } catch (LrclibClient.NetworkException e) {
                if (!current(gen)) return;
                long wait = Math.max(e.retryAfterMs, backoff[Math.min(attempt, backoff.length - 1)]);
                state = new State(Status.OFFLINE, Lyrics.NONE, t, "LRCLIB unreachable (" + e.getMessage() + "), retrying", gen);
                log.accept("Lyrics lookup failed: " + e.getMessage());
                // keep retrying (capped backoff) for as long as this song is current: recovers when the network returns
                try { Thread.sleep(wait); } catch (InterruptedException ie) { return; }
            } catch (RuntimeException e) {
                log.accept("Lyrics error: " + e);
                if (current(gen)) state = new State(Status.NOT_FOUND, Lyrics.NONE, t, "Could not read lyrics data", gen);
                return;
            }
        }
    }

    private State lookup(TrackInfo t, long gen, boolean bypassCache) throws LrclibClient.NetworkException {
        String key = t.key();
        Long pinned = pins.get(key);
        if (pinned != null) {
            Optional<LrclibClient.Record> r = cacheGet(key, true).or(() -> Optional.empty());
            if (r.isEmpty() || r.get().id() != pinned) {
                r = client.byId(pinned);
                r.ifPresent(rec -> cachePut(key, rec));
            }
            if (r.isPresent()) return toState(t, r.get(), gen, "chosen manually");
        }
        if (!bypassCache) {
            CacheEntry ce = cacheRead(key);
            if (ce != null) {
                if (ce.record != null) return toState(t, ce.record, gen, "cached");
                if (System.currentTimeMillis() - ce.fetchedAt < NEGATIVE_TTL_MS)
                    return new State(Status.NOT_FOUND, Lyrics.NONE, t, "No lyrics on LRCLIB (cached)", gen);
            }
        }
        long dur = t.durationMs() > 0 ? Math.round(t.durationMs() / 1000.0) : 0;
        List<LrclibClient.Record> pool = new ArrayList<>();
        if (dur > 0) {
            client.get(t.title(), t.artist(), t.album(), dur).ifPresent(pool::add);
            if (!current(gen)) return state;
            if (pool.isEmpty() && !t.album().isBlank()) client.get(t.title(), t.artist(), "", dur).ifPresent(pool::add);
            LyricsMatcher.Scored direct = LyricsMatcher.best(t, pool);
            if (direct != null && (direct.record().hasSynced() || direct.record().instrumental())) {
                cachePut(key, direct.record());
                return toState(t, direct.record(), gen, "exact match");
            }
        }
        if (!current(gen)) return state;
        pool.addAll(client.search(t.title(), t.artist()));
        String primary = TitleCleaner.primaryArtist(t.artist());
        if (!primary.equals(t.artist()) && !primary.isBlank()) pool.addAll(client.search(t.title(), primary));
        LyricsMatcher.Scored best = LyricsMatcher.best(t, pool);
        if (best == null && current(gen)) {
            pool.addAll(client.searchFree(t.artist() + " " + t.title()));
            best = LyricsMatcher.best(t, pool);
        }
        if (best == null) {
            cacheNegative(key);
            return new State(Status.NOT_FOUND, Lyrics.NONE, t, "No matching recording on LRCLIB", gen);
        }
        cachePut(key, best.record());
        return toState(t, best.record(), gen, "search match");
    }

    /** Converts a record to lyrics, preferring real word timing, then line timing, then plain text. */
    public static Lyrics toLyrics(LrclibClient.Record r, long durationMs) {
        if (r.instrumental()) return Lyrics.instrumental("LRCLIB", r.id());
        if (r.hasWordSync() && r.hasLyricsfile()) {
            Lyrics l = LyricsfileParser.parse(r.lyricsfile(), durationMs, "LRCLIB", r.id());
            if (l.sync() == Lyrics.Sync.WORD) return l;
        }
        if (r.hasSynced()) {
            Lyrics l = LrcParser.parse(r.syncedLyrics(), durationMs, "LRCLIB", r.id());
            if (l.synced()) return l;
        }
        if (r.hasLyricsfile()) {
            Lyrics l = LyricsfileParser.parse(r.lyricsfile(), durationMs, "LRCLIB", r.id());
            if (l.synced()) return l;
        }
        if (r.hasPlain()) return new Lyrics(Lyrics.Sync.PLAIN, List.of(), r.plainLyrics(), false, "LRCLIB", r.id());
        return Lyrics.NONE;
    }

    private State toState(TrackInfo t, LrclibClient.Record r, long gen, String how) {
        Lyrics l = toLyrics(r, t.durationMs());
        if (l.instrumental()) return new State(Status.INSTRUMENTAL, l, t, "Instrumental", gen);
        if (l.sync() == Lyrics.Sync.NONE) return new State(Status.NOT_FOUND, Lyrics.NONE, t, "Entry has no lyrics", gen);
        String detail = switch (l.sync()) {
            case WORD -> "Word-synced";
            case LINE -> "Line-synced";
            default -> "Unsynced text";
        } + " · " + how;
        return new State(Status.FOUND, l, t, detail, gen);
    }

    // ---- manual search & pinning ---------------------------------------------------------------

    public CompletableFuture<List<LrclibClient.Record>> search(String query) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                List<LrclibClient.Record> list = client.searchFree(query);
                TrackInfo t = track;
                if (t != null) {
                    list.sort(Comparator.comparingDouble((LrclibClient.Record r) -> {
                        LyricsMatcher.Scored s = LyricsMatcher.score(t, r);
                        return s == null ? -10 : s.score();
                    }).reversed());
                }
                return list;
            } catch (LrclibClient.NetworkException e) {
                throw new RuntimeException(e.getMessage(), e);
            }
        }, worker);
    }

    /** Uses this record for the current track from now on. */
    public void pin(LrclibClient.Record r) {
        TrackInfo t = track;
        if (t == null) return;
        pins.put(t.key(), r.id());
        cachePut(t.key(), r);
        savePrefs();
        long gen = generation.incrementAndGet();
        state = toState(t, r, gen, "chosen manually");
    }

    public void unpin() {
        TrackInfo t = track;
        if (t == null) return;
        pins.remove(t.key());
        savePrefs();
        reload();
    }

    public boolean pinned() {
        TrackInfo t = track;
        return t != null && pins.containsKey(t.key());
    }

    public int offsetMs() {
        TrackInfo t = track;
        return t == null ? 0 : offsets.getOrDefault(t.key(), 0);
    }

    public void setOffsetMs(int ms) {
        TrackInfo t = track;
        if (t == null) return;
        ms = Math.max(-10_000, Math.min(10_000, ms));
        if (ms == 0) offsets.remove(t.key()); else offsets.put(t.key(), ms);
        savePrefs();
    }

    // ---- persistence ------------------------------------------------------------------------------

    private record CacheEntry(long fetchedAt, LrclibClient.Record record) { }

    private Path cacheFile(String key) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-1").digest(key.getBytes(StandardCharsets.UTF_8));
            return cacheDir.resolve(HexFormat.of().formatHex(h) + ".json");
        } catch (Exception e) {
            return cacheDir.resolve(Integer.toHexString(key.hashCode()) + ".json");
        }
    }

    private Optional<LrclibClient.Record> cacheGet(String key, boolean any) {
        CacheEntry e = cacheRead(key);
        return e == null || e.record == null ? Optional.empty() : Optional.of(e.record);
    }

    private CacheEntry cacheRead(String key) {
        Path f = cacheFile(key);
        if (!Files.isRegularFile(f)) return null;
        try {
            JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            long at = o.has("fetchedAt") ? o.get("fetchedAt").getAsLong() : 0;
            LrclibClient.Record r = o.has("record") && !o.get("record").isJsonNull() ? LrclibClient.fromJson(o.get("record").toString()) : null;
            return new CacheEntry(at, r);
        } catch (Exception e) {
            return null;
        }
    }

    private void cachePut(String key, LrclibClient.Record r) {
        write(key, "{\"key\":" + GSON.toJson(key) + ",\"fetchedAt\":" + System.currentTimeMillis() + ",\"record\":" + r.raw() + "}");
    }

    private void cacheNegative(String key) {
        write(key, "{\"key\":" + GSON.toJson(key) + ",\"fetchedAt\":" + System.currentTimeMillis() + ",\"record\":null}");
    }

    private void write(String key, String json) {
        try {
            Files.createDirectories(cacheDir);
            Path target = cacheFile(key);
            Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
            Files.writeString(tmp, json, StandardCharsets.UTF_8);
            Files.move(tmp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            if (++writes % 25 == 0) prune();   // listing the folder on every write was wasteful
        } catch (IOException e) {
            log.accept("Lyrics cache write failed: " + e.getMessage());
        }
    }

    private void prune() throws IOException {
        try (var files = Files.list(cacheDir)) {
            List<Path> all = files.filter(p -> p.toString().endsWith(".json")).toList();
            if (all.size() <= CACHE_LIMIT) return;
            List<Path> sorted = new ArrayList<>(all);
            sorted.sort(Comparator.comparingLong(p -> p.toFile().lastModified()));
            for (int i = 0; i < sorted.size() - CACHE_LIMIT; i++) Files.deleteIfExists(sorted.get(i));
        }
    }

    private static final class Prefs {
        Map<String, Integer> offsets = Map.of();
        Map<String, Long> pins = Map.of();
    }

    private void loadPrefs() {
        try {
            if (!Files.isRegularFile(prefsFile)) return;
            Prefs p = GSON.fromJson(Files.readString(prefsFile, StandardCharsets.UTF_8), new TypeToken<Prefs>() { }.getType());
            if (p != null) {
                if (p.offsets != null) offsets.putAll(p.offsets);
                if (p.pins != null) pins.putAll(p.pins);
            }
        } catch (Exception e) {
            log.accept("Could not read lyrics preferences: " + e.getMessage());
        }
    }

    private synchronized void savePrefs() {
        Prefs p = new Prefs();
        p.offsets = Map.copyOf(offsets);
        p.pins = Map.copyOf(pins);
        try {
            Files.createDirectories(prefsFile.getParent());
            Files.writeString(prefsFile, GSON.toJson(p), StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.accept("Could not save lyrics preferences: " + e.getMessage());
        }
    }

    @Override
    public void close() {
        generation.incrementAndGet();
        worker.shutdownNow();
    }
}
