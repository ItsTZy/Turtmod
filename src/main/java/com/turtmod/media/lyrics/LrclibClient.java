package com.turtmod.media.lyrics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Minimal client for the documented LRCLIB API (https://lrclib.net/docs). Read-only, no scraping. Blocking
 * calls; the {@link LyricsService} runs them on its own background thread.
 */
public final class LrclibClient {
    public static final String BASE = "https://lrclib.net/api";

    /** One LRCLIB record. {@code raw} is the original JSON so it can be cached verbatim. */
    public record Record(long id, String trackName, String artistName, String albumName, double duration,
                         boolean instrumental, String plainLyrics, String syncedLyrics, String lyricsfile,
                         boolean hasWordSync, String raw) {
        public boolean hasSynced() { return syncedLyrics != null && !syncedLyrics.isBlank(); }
        public boolean hasPlain() { return plainLyrics != null && !plainLyrics.isBlank(); }
        public boolean hasLyricsfile() { return lyricsfile != null && !lyricsfile.isBlank(); }
    }

    /** Thrown for transport problems (offline, timeouts, 5xx, 429). 404 is not an error. */
    public static final class NetworkException extends IOException {
        public final long retryAfterMs;
        public NetworkException(String m, long retryAfterMs) { super(m); this.retryAfterMs = retryAfterMs; }
    }

    private final HttpClient http;
    private final String userAgent;

    public LrclibClient(String version) {
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).followRedirects(HttpClient.Redirect.NORMAL).build();
        this.userAgent = "TurtMod/" + version + " (https://github.com/ItsTZy/Turtmod)";
    }

    public Optional<Record> get(String title, String artist, String album, long durationSec) throws NetworkException {
        StringBuilder q = new StringBuilder("/get?track_name=").append(enc(title)).append("&artist_name=").append(enc(artist));
        if (album != null && !album.isBlank()) q.append("&album_name=").append(enc(album));
        if (durationSec > 0) q.append("&duration=").append(durationSec);
        String body = fetch(q.toString());
        return body == null ? Optional.empty() : Optional.ofNullable(record(JsonParser.parseString(body)));
    }

    public Optional<Record> byId(long id) throws NetworkException {
        String body = fetch("/get/" + id);
        return body == null ? Optional.empty() : Optional.ofNullable(record(JsonParser.parseString(body)));
    }

    public List<Record> search(String title, String artist) throws NetworkException {
        String q = "/search?track_name=" + enc(title) + (artist == null || artist.isBlank() ? "" : "&artist_name=" + enc(artist));
        return list(fetch(q));
    }

    public List<Record> searchFree(String query) throws NetworkException {
        return list(fetch("/search?q=" + enc(query)));
    }

    private List<Record> list(String body) {
        List<Record> out = new ArrayList<>();
        if (body == null) return out;
        JsonElement e = JsonParser.parseString(body);
        if (!e.isJsonArray()) return out;
        JsonArray arr = e.getAsJsonArray();
        for (JsonElement el : arr) {
            Record r = record(el);
            if (r != null) out.add(r);
        }
        return out;
    }

    /** Parses a record previously stored by the cache. */
    public static Record fromJson(String json) {
        try { return record(JsonParser.parseString(json)); } catch (RuntimeException e) { return null; }
    }

    private static Record record(JsonElement e) {
        if (e == null || !e.isJsonObject()) return null;
        JsonObject o = e.getAsJsonObject();
        if (!o.has("id")) return null;
        return new Record(o.get("id").getAsLong(), s(o, "trackName"), s(o, "artistName"), s(o, "albumName"),
                o.has("duration") && !o.get("duration").isJsonNull() ? o.get("duration").getAsDouble() : 0,
                o.has("instrumental") && !o.get("instrumental").isJsonNull() && o.get("instrumental").getAsBoolean(),
                s(o, "plainLyrics"), s(o, "syncedLyrics"), s(o, "lyricsfile"),
                o.has("hasWordSync") && !o.get("hasWordSync").isJsonNull() && o.get("hasWordSync").getAsBoolean(),
                o.toString());
    }

    private String fetch(String path) throws NetworkException {
        HttpRequest req = HttpRequest.newBuilder(URI.create(BASE + path))
                .header("User-Agent", userAgent)
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(12))
                .GET().build();
        HttpResponse<String> res;
        try {
            res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new NetworkException(e.getClass().getSimpleName() + ": " + e.getMessage(), 0);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NetworkException("interrupted", 0);
        }
        int code = res.statusCode();
        if (code == 200) {
            // error pages can come back as text: only hand JSON to the parser
            String type = res.headers().firstValue("Content-Type").orElse("application/json");
            if (!type.contains("json")) throw new NetworkException("unexpected " + type, 30_000L);
            return res.body();
        }
        if (code == 404) return null;
        long retry = 0;
        if (code == 429 || code == 503) {   // LRCLIB asks clients to honour Retry-After (+ a little jitter)
            retry = res.headers().firstValue("Retry-After").map(v -> {
                try { return Long.parseLong(v.trim()) * 1000; } catch (NumberFormatException ex) { return 30_000L; }
            }).orElse(30_000L);
            retry += (long) (retry * 0.3 * Math.random());
        }
        throw new NetworkException("HTTP " + code, retry);
    }

    private static String s(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? "" : e.getAsString();
    }

    private static String enc(String s) { return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8); }
}
