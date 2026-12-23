package com.limelight.binding.video;

public interface PerfOverlayListener {
    void onPerfUpdate(final String text);

    // Called about once per second while video is being received, even if the overlay is disabled.
    // The latency values are negative if they are unknown.
    void onNetworkStats(int rttMs, int rttVarianceMs, float lossPercent);
}
