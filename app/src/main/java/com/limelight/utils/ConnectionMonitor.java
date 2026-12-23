package com.limelight.utils;

/**
 * Turns the network statistics of one connection into a stable issue to show to the user, and
 * decides when lowering the bitrate is worth a reconnection. Expects one update per second, or
 * one stall report per second while no video arrives.
 * Not thread-safe.
 */
public class ConnectionMonitor {
    // From least to most severe
    public enum Issue { NONE, UNSTABLE, HIGH_LATENCY, PACKET_LOSS, NO_VIDEO }

    private static final float LOSS_THRESHOLD_PERCENT = 2;
    private static final float SEVERE_LOSS_THRESHOLD_PERCENT = 10;
    private static final int RTT_THRESHOLD_MS = 60;
    private static final int RTT_VARIANCE_THRESHOLD_MS = 20;

    // Time without video before the first stall report
    public static final int STALL_SECONDS = 3;

    // Issues must persist to appear (unless loss is severe) and stay away to disappear,
    // so the warning doesn't flicker
    private static final int BAD_SECONDS_TO_SHOW = 3;
    private static final int GOOD_SECONDS_TO_HIDE = 5;

    // Loss usually comes in bursts, so bad seconds don't need to be consecutive
    private static final int LOSS_SECONDS_TO_REDUCE = 5;
    private static final int LOSS_WINDOW_MASK = (1 << 30) - 1; // Last 30 seconds
    private static final int MIN_SECONDS_BETWEEN_REDUCTIONS = 60;
    private static final int MAX_REDUCTIONS = 3;
    private static final int MIN_BITRATE_KBPS = 5000;
    private static final int BITRATE_STEP_KBPS = 500;

    private final int[] badSeconds = new int[Issue.values().length];
    private final int[] goodSeconds = new int[Issue.values().length];
    private final boolean[] active = new boolean[Issue.values().length];
    private final float[] lastBadValue = new float[Issue.values().length];
    private int recentLoss; // One bit per second, the lowest is the latest
    private int recentStalls; // Seconds of recentLoss that are only known to have no video
    private int connectedSeconds;
    private boolean videoStalled;

    public void update(int rttMs, int rttVarianceMs, float lossPercent, boolean poorConnectionReported) {
        videoStalled = false;
        // The poor connection report lags behind, so it would count the same burst several times here
        recordSecond(lossPercent >= LOSS_THRESHOLD_PERCENT, false);
        track(Issue.PACKET_LOSS, lossPercent >= LOSS_THRESHOLD_PERCENT || poorConnectionReported, lossPercent);
        if (lossPercent >= SEVERE_LOSS_THRESHOLD_PERCENT) {
            active[Issue.PACKET_LOSS.ordinal()] = true;
        }
        track(Issue.HIGH_LATENCY, rttMs >= RTT_THRESHOLD_MS, rttMs);
        track(Issue.UNSTABLE, rttVarianceMs >= RTT_VARIANCE_THRESHOLD_MS, rttVarianceMs);
    }

    /**
     * Call after STALL_SECONDS without video and then every second until it comes back.
     */
    public void onVideoStalled() {
        for (int i = videoStalled ? 1 : STALL_SECONDS; i > 0; i--) {
            recordSecond(true, true);
        }
        videoStalled = true;
    }

    private void recordSecond(boolean lost, boolean stalled) {
        connectedSeconds++;
        recentLoss = (recentLoss << 1 | (lost ? 1 : 0)) & LOSS_WINDOW_MASK;
        recentStalls = (recentStalls << 1 | (stalled ? 1 : 0)) & LOSS_WINDOW_MASK;
    }

    private void track(Issue issue, boolean bad, float value) {
        int i = issue.ordinal();
        if (bad) {
            goodSeconds[i] = 0;
            // A poor connection can still be reported once the measured loss is back to 0
            if (value > 0) {
                lastBadValue[i] = value;
            }
            if (++badSeconds[i] >= BAD_SECONDS_TO_SHOW) {
                active[i] = true;
            }
        }
        else {
            badSeconds[i] = 0;
            if (++goodSeconds[i] >= GOOD_SECONDS_TO_HIDE) {
                active[i] = false;
            }
        }
    }

    public Issue getIssue() {
        if (videoStalled) {
            return Issue.NO_VIDEO;
        }
        for (int i = active.length - 1; i > 0; i--) {
            if (active[i]) {
                return Issue.values()[i];
            }
        }
        return Issue.NONE;
    }

    // Measurement from the last bad second, so a warning about to clear doesn't report a healthy value
    public float getIssueValue() {
        return lastBadValue[getIssue().ordinal()];
    }

    /**
     * @param reductions how many times the bitrate was already reduced in this session
     * @return the bitrate to reconnect with, or the current one if it should not change
     */
    public int getRecommendedBitrate(int currentKbps, int reductions) {
        // Don't reconnect if loss is already over. Loss can't be measured during a stall, so
        // require some before it, otherwise the host may have just paused the video.
        boolean losingNow = (videoStalled ? recentLoss & ~recentStalls : recentLoss & 1) != 0;
        if (!losingNow || Integer.bitCount(recentLoss) < LOSS_SECONDS_TO_REDUCE ||
                reductions >= MAX_REDUCTIONS ||
                currentKbps <= MIN_BITRATE_KBPS ||
                (reductions > 0 && connectedSeconds < MIN_SECONDS_BETWEEN_REDUCTIONS)) {
            return currentKbps;
        }
        int reduced = currentKbps * 7 / 10 / BITRATE_STEP_KBPS * BITRATE_STEP_KBPS;
        return Math.max(MIN_BITRATE_KBPS, reduced);
    }
}
