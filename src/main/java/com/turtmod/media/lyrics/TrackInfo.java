package com.turtmod.media.lyrics;

import java.util.Set;

/** A cleaned, identified track. {@link #key()} identifies the recording for caches and per-song settings. */
public record TrackInfo(String title, String artist, String album, long durationMs, String sourceId,
                        String rawTitle, String rawArtist, Set<TitleCleaner.Version> versions) {

    public static TrackInfo from(com.turtmod.media.MediaHelper.Now s) {
        TitleCleaner.Clean c = TitleCleaner.clean(s.title(), s.artist());
        String album = s.album() == null ? "" : s.album().strip();
        return new TrackInfo(c.title(), c.artist(), album, s.durationMs(), s.id(), s.title(), s.artist(), c.versions());
    }

    /** artist|title|duration (rounded to 2 s) — distinguishes radio edits from extended versions. */
    public String key() {
        long d = durationMs > 0 ? Math.round(durationMs / 2000.0) * 2 : 0;
        return TitleCleaner.normalize(artist) + "|" + TitleCleaner.normalize(title) + "|" + d;
    }

    /** Identity used to detect a track change (duration excluded: some players report it late). */
    public String identity() {
        return TitleCleaner.normalize(rawArtist) + "|" + TitleCleaner.normalize(rawTitle);
    }

    public String display() {
        return artist.isBlank() ? title : artist + " — " + title;
    }
}
