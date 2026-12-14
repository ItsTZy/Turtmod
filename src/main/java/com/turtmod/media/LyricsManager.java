package com.turtmod.media;

import com.turtmod.config.TurtModConfig;
import com.turtmod.media.lyrics.LrclibClient;
import com.turtmod.media.lyrics.LyricsService;
import com.turtmod.media.lyrics.TrackInfo;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Keeps the lyrics service (the user's Resonance engine: LRCLIB lookup, recording-aware matching, disk cache) in step
 * with what the Media Player sees. Runs only while Media Player + Lyrics are on. Only the song's title, artist,
 * album and length are sent to LRCLIB (lrclib.net), nothing else.
 */
public final class LyricsManager {
   private LyricsManager() {
   }

   private static LyricsService service;
   private static String identity;
   private static long lastSeen, trackChangedAt;

   public static boolean active(TurtModConfig c) {
      return c != null && c.misc.enabled && c.hud.mediaPlayer && c.hud.mediaLyrics;
   }

   private static String lastTitle, lastArtist;

   public static void tick(TurtModConfig c) {
      if (!active(c)) {
         if (service != null) service.setEnabled(false);
         identity = null;
         return;
      }
      if (service == null) {
         String version = FabricLoader.getInstance().getModContainer("turtmod").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("1");
         service = new LyricsService(new LrclibClient(version), FabricLoader.getInstance().getConfigDir().resolve("turtmod"),
            com.turtmod.utils.TurtLogger::info);
      }
      service.setEnabled(true);
      MediaHelper.Now n = MediaHelper.now();
      long now = System.currentTimeMillis();
      if (n != null) {
         lastSeen = now;
         if (identity != null && java.util.Objects.equals(n.title(), lastTitle) && java.util.Objects.equals(n.artist(), lastArtist)) return;   // same song: skip the title cleanup
         lastTitle = n.title();
         lastArtist = n.artist();
         TrackInfo t = TrackInfo.from(n);
         if (!t.identity().equals(identity)) {
            identity = t.identity();
            trackChangedAt = now;
            service.trackChanged(t);
         }
      } else if (identity != null && now - lastSeen > 2000) {   // one empty report is not a stop: wait 2 s
         identity = null;
         service.trackChanged(null);
      }
   }

   public static LyricsService.State state() {
      return service == null ? null : service.state();
   }

   public static long trackChangedAt() {
      return trackChangedAt;
   }

   /** Per-song timing offset in ms (saved by the service). */
   public static int offset() {
      return service == null ? 0 : service.offsetMs();
   }

   public static void setOffset(int ms) {
      if (service != null) service.setOffsetMs(ms);
   }
}
