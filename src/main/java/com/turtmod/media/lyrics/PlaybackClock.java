package com.turtmod.media.lyrics;

/**
 * A smooth playback-position clock built from sparse player reports.
 *
 * <p>Players update their timeline rarely (Spotify only on play/pause/seek), so the position is extrapolated
 * from {@code position + (now - lastUpdated) * rate}. The displayed clock then <i>slews</i> toward that target so
 * small reporting jitter never makes lyrics stutter, while a real seek (a jump beyond {@link #SEEK_THRESHOLD_MS})
 * snaps immediately. Pauses freeze the clock. All times are injectable for tests.
 */
public final class PlaybackClock {
    public static final long SEEK_THRESHOLD_MS = 900;

    private long reportedPos;
    private long reportedEpoch;
    private double rate = 1;
    private boolean playing;
    private boolean valid;

    private double displayed;
    private long lastNanos;
    private long seekCount;

    /** Feeds a player report. */
    public synchronized void report(long positionMs, long updatedEpochMs, boolean playing, double rate, long nowEpochMs, long nowNanos) {
        boolean wasValid = valid;
        long before = wasValid ? position(nowEpochMs, nowNanos) : 0; // advance with the *old* report first
        this.reportedPos = positionMs;
        this.reportedEpoch = updatedEpochMs > 0 ? updatedEpochMs : nowEpochMs;
        this.rate = rate > 0 && rate < 8 ? rate : 1;
        this.playing = playing;
        this.valid = true;
        double target = target(nowEpochMs);
        if (!wasValid) {
            displayed = target;
            lastNanos = nowNanos;
        } else if (Math.abs(target - before) > SEEK_THRESHOLD_MS) {
            displayed = target;
            lastNanos = nowNanos;
            seekCount++;
        } else if (!playing) {
            displayed = target; // paused: show the exact reported position
        }
    }

    /** Resets for a new track, starting at a known position. */
    public synchronized void reset(long positionMs, boolean playing, long nowEpochMs, long nowNanos) {
        reportedPos = positionMs;
        reportedEpoch = nowEpochMs;
        this.playing = playing;
        this.rate = 1;
        this.valid = true;
        displayed = positionMs;
        lastNanos = nowNanos;
    }

    public synchronized void invalidate() { valid = false; }

    private double target(long nowEpochMs) {
        if (!playing) return reportedPos;
        return reportedPos + Math.max(0, nowEpochMs - reportedEpoch) * rate;
    }

    /** Smoothed current position in milliseconds. */
    public synchronized long position(long nowEpochMs, long nowNanos) {
        if (!valid) return 0;
        double elapsedMs = (nowNanos - lastNanos) / 1e6;
        lastNanos = nowNanos;
        if (elapsedMs < 0 || elapsedMs > 5000) elapsedMs = 0;
        if (playing) displayed += elapsedMs * rate;
        double error = target(nowEpochMs) - displayed;
        if (Math.abs(error) > SEEK_THRESHOLD_MS) {
            displayed += error;
        } else {
            double k = Math.min(1.0, elapsedMs / 400.0); // ~0.4 s slew constant
            displayed += error * k;
        }
        return (long) Math.max(0, displayed);
    }

    public synchronized boolean playing() { return playing; }

    public synchronized boolean valid() { return valid; }

    public synchronized long seekCount() { return seekCount; }
}
