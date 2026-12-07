package com.turtmod.media.lyrics;

import java.text.Normalizer;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns raw media-session strings (often browser tab / YouTube titles) into clean track metadata, and detects
 * version tags so a live or remixed recording is never matched with studio lyrics.
 */
public final class TitleCleaner {
    private TitleCleaner() { }

    public enum Version { LIVE, REMIX, ACOUSTIC, INSTRUMENTAL, KARAOKE, SPED_UP, SLOWED, COVER, DEMO, EXTENDED, ACAPELLA }

    public record Clean(String title, String artist, Set<Version> versions) { }

    private static final Pattern NOISE = Pattern.compile(
            "\\s*[(\\[【「]\\s*(?:official\\s*)?(?:hd|hq|4k|8k|uhd|mv|m/v|music\\s*video|video\\s*clip|clip\\s*officiel|video\\s*oficial|"
                    + "official|official\\s*(?:music\\s*)?(?:video|audio|visuali[sz]er|lyric\\s*video|lyrics?\\s*video)|"
                    + "lyric\\s*video|lyrics?|with\\s*lyrics|audio|visuali[sz]er|explicit|clean|color\\s*coded\\s*lyrics?|"
                    + "\\d{4}\\s*remaster(?:ed)?|remaster(?:ed)?(?:\\s*\\d{4})?|(?:\\d{4}\\s*)?(?:digital\\s*)?remaster(?:ed)?(?:\\s*version)?|"
                    + "single\\s*version|album\\s*version|original\\s*mix|mono|stereo|full\\s*song)\\s*[)\\]】」]",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TRAILING_NOISE = Pattern.compile(
            "\\s*(?:[|｜•·]\\s*|-\\s+)(?:official\\s*(?:music\\s*)?(?:video|audio)|lyrics?|lyric\\s*video|audio|hd|4k|youtube|youtube\\s*music)\\s*$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern FEAT = Pattern.compile("\\s*[(\\[]?\\s*(?:feat\\.?|ft\\.?|featuring|with)\\s+[^)\\]]*[)\\]]?", Pattern.CASE_INSENSITIVE);
    private static final Pattern ARTIST_SPLIT = Pattern.compile("\\s*(?:,|&|\\bx\\b|×|\\band\\b|;|/|\\bfeat\\.?|\\bft\\.?)\\s*", Pattern.CASE_INSENSITIVE);
    private static final Pattern DASH = Pattern.compile("\\s+[-–—]\\s+");

    public static Clean clean(String rawTitle, String rawArtist) {
        String title = rawTitle == null ? "" : rawTitle.strip();
        String artist = rawArtist == null ? "" : rawArtist.strip();
        title = title.replaceAll("\\s+-\\s+YouTube(?: Music)?$", "");

        // YouTube channel naming
        artist = artist.replaceAll("(?i)\\s*-\\s*topic$", "").replaceAll("(?i)vevo$", "").replaceAll("(?i)\\s*official$", "").strip();

        Set<Version> versions = versions(title);

        // "Artist - Title" titles (browsers, YouTube): split when the artist is empty or is the channel name
        Matcher dash = DASH.matcher(title);
        if (dash.find()) {
            String left = title.substring(0, dash.start()).strip(), right = title.substring(dash.end()).strip();
            String nl = normalize(left), na = normalize(artist);
            if (artist.isEmpty() || na.isEmpty() || nl.contains(na) || na.contains(nl)) {
                if (!left.isEmpty() && !right.isEmpty() && versions(left).isEmpty()) {
                    artist = artist.isEmpty() || na.length() < nl.length() ? left : artist;
                    title = right;
                }
            }
        }

        String prev;
        do {
            prev = title;
            title = NOISE.matcher(title).replaceAll("");
            title = TRAILING_NOISE.matcher(title).replaceAll("");
        } while (!title.equals(prev));
        title = FEAT.matcher(title).replaceAll("").replaceAll("\\s{2,}", " ").strip();
        title = title.replaceAll("^[\"'“”]+|[\"'“”]+$", "").strip();
        if (title.isEmpty()) title = rawTitle == null ? "" : rawTitle.strip();
        return new Clean(title, artist, versions);
    }

    /** First credited artist, used as a fallback search key ("A, B & C" → "A"). */
    public static String primaryArtist(String artist) {
        if (artist == null) return "";
        String[] parts = ARTIST_SPLIT.split(artist, 2);
        return parts.length == 0 ? artist : parts[0].strip();
    }

    public static Set<Version> versions(String title) {
        String t = title == null ? "" : title.toLowerCase(Locale.ROOT);
        Set<Version> v = EnumSet.noneOf(Version.class);
        if (Pattern.compile("\\blive\\b|\\ben vivo\\b|\\bao vivo\\b|\\(live").matcher(t).find() && !t.contains("live forever") && !t.contains("live your life")) v.add(Version.LIVE);
        if (Pattern.compile("\\bremix\\b|\\bmix\\)|\\bbootleg\\b|\\bflip\\b|\\brework\\b|\\bvip\\b").matcher(t).find() && !t.contains("original mix")) v.add(Version.REMIX);
        if (t.contains("acoustic") || t.contains("unplugged")) v.add(Version.ACOUSTIC);
        if (t.contains("instrumental")) v.add(Version.INSTRUMENTAL);
        if (t.contains("karaoke")) v.add(Version.KARAOKE);
        if (t.contains("sped up") || t.contains("speed up") || t.contains("nightcore")) v.add(Version.SPED_UP);
        if (t.contains("slowed")) v.add(Version.SLOWED);
        if (Pattern.compile("\\bcover\\b").matcher(t).find()) v.add(Version.COVER);
        if (Pattern.compile("\\bdemo\\b").matcher(t).find()) v.add(Version.DEMO);
        if (t.contains("extended")) v.add(Version.EXTENDED);
        if (t.contains("acapella") || t.contains("a cappella")) v.add(Version.ACAPELLA);
        return v;
    }

    /** Lower-case, strip accents/diacritics (incl. Arabic tashkeel) and punctuation; keeps letters of all scripts. */
    public static String normalize(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(n.length());
        boolean space = false;
        for (int i = 0; i < n.length(); ) {
            int cp = n.codePointAt(i);
            i += Character.charCount(cp);
            int type = Character.getType(cp);
            if (type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK || type == Character.FORMAT) continue;
            if (cp == '&') { if (!space && sb.length() > 0) sb.append(' '); sb.append("and"); space = false; continue; }
            if (Character.isLetterOrDigit(cp)) { sb.appendCodePoint(cp); space = false; }
            else if (!space && sb.length() > 0) { sb.append(' '); space = true; }
        }
        int len = sb.length();
        if (len > 0 && sb.charAt(len - 1) == ' ') sb.setLength(len - 1);
        return sb.toString();
    }
}
