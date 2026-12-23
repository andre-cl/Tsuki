package com.limelight.utils;

/**
 * Turns the network statistics of one connection into a stable issue to show to the user, and
 * decides when lowering the bitrate is worth a reconnection. Expects one update per second.
 * Not thread-safe.
 */
public class ConnectionMonitor {
    // From least to most severe
    public enum Issue { NONE, UNSTABLE, HIGH_LATENCY, PACKET_LOSS, NO_VIDEO }

    private static final float LOSS_THRESHOLD_PERCENT = 2;
    private static final int RTT_THRESHOLD_MS = 60;
    private static final int RTT_VARIANCE_THRESHOLD_MS = 20;

    // Issues must persist to appear and stay away to disappear, so the warning doesn't flicker
    private static final int BAD_SECONDS_TO_SHOW = 3;
    private static final int GOOD_SECONDS_TO_HIDE = 5;

    private static final int LOSS_SECONDS_TO_REDUCE = 15;
    private static final int MIN_SECONDS_BETWEEN_REDUCTIONS = 60;
    private static final int MAX_REDUCTIONS = 3;
    private static final int MIN_BITRATE_KBPS = 5000;
    private static final int BITRATE_STEP_KBPS = 500;

    private final int[] badSeconds = new int[Issue.values().length];
    private final int[] goodSeconds = new int[Issue.values().length];
    private final boolean[] active = new boolean[Issue.values().length];
    private final float[] lastBadValue = new float[Issue.values().length];
    private int connectedSeconds;
    private boolean videoStalled;

    public void update(int rttMs, int rttVarianceMs, float lossPercent, boolean poorConnectionReported) {
        connectedSeconds++;
        videoStalled = false;
        track(Issue.PACKET_LOSS, lossPercent >= LOSS_THRESHOLD_PERCENT || poorConnectionReported, lossPercent);
        track(Issue.HIGH_LATENCY, rttMs >= RTT_THRESHOLD_MS, rttMs);
        track(Issue.UNSTABLE, rttVarianceMs >= RTT_VARIANCE_THRESHOLD_MS, rttVarianceMs);
    }

    public void onVideoStalled() {
        videoStalled = true;
    }

    private void track(Issue issue, boolean bad, float value) {
        int i = issue.ordinal();
        if (bad) {
            goodSeconds[i] = 0;
            lastBadValue[i] = value;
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
        if (badSeconds[Issue.PACKET_LOSS.ordinal()] < LOSS_SECONDS_TO_REDUCE ||
                reductions >= MAX_REDUCTIONS ||
                currentKbps <= MIN_BITRATE_KBPS ||
                (reductions > 0 && connectedSeconds < MIN_SECONDS_BETWEEN_REDUCTIONS)) {
            return currentKbps;
        }
        int reduced = currentKbps * 7 / 10 / BITRATE_STEP_KBPS * BITRATE_STEP_KBPS;
        return Math.max(MIN_BITRATE_KBPS, reduced);
    }
}
