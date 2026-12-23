package com.limelight.utils;

import static org.junit.Assert.assertEquals;

import com.limelight.utils.ConnectionMonitor.Issue;

import org.junit.Test;

public class ConnectionMonitorTest {
    private final ConnectionMonitor monitor = new ConnectionMonitor();

    private void feed(int seconds, int rtt, int variance, float loss) {
        for (int i = 0; i < seconds; i++) {
            monitor.update(rtt, variance, loss, false);
        }
    }

    @Test
    public void issueAppearsAfterThreeBadSecondsAndClearsAfterFiveGoodOnes() {
        feed(2, 5, 1, 4);
        assertEquals(Issue.NONE, monitor.getIssue());
        feed(1, 5, 1, 4);
        assertEquals(Issue.PACKET_LOSS, monitor.getIssue());
        feed(4, 5, 1, 0);
        assertEquals(Issue.PACKET_LOSS, monitor.getIssue());
        assertEquals(4, monitor.getIssueValue(), 0);
        feed(1, 5, 1, 0);
        assertEquals(Issue.NONE, monitor.getIssue());
    }

    @Test
    public void isolatedBadSecondsAreIgnored() {
        for (int i = 0; i < 10; i++) {
            feed(2, 100, 50, 10);
            feed(1, 5, 1, 0);
        }
        assertEquals(Issue.NONE, monitor.getIssue());
    }

    @Test
    public void mostSevereIssueWins() {
        feed(3, 5, 20, 0);
        assertEquals(Issue.UNSTABLE, monitor.getIssue());
        feed(3, 60, 20, 0);
        assertEquals(Issue.HIGH_LATENCY, monitor.getIssue());
        feed(3, 60, 20, 2);
        assertEquals(Issue.PACKET_LOSS, monitor.getIssue());
        monitor.onVideoStalled();
        assertEquals(Issue.NO_VIDEO, monitor.getIssue());
        feed(1, 60, 20, 2);
        assertEquals(Issue.PACKET_LOSS, monitor.getIssue());
    }

    @Test
    public void unknownLatencyIsNotAnIssue() {
        feed(5, -1, -1, 0);
        assertEquals(Issue.NONE, monitor.getIssue());
    }

    @Test
    public void poorConnectionReportCountsAsLoss() {
        for (int i = 0; i < 3; i++) {
            monitor.update(5, 1, 0, true);
        }
        assertEquals(Issue.PACKET_LOSS, monitor.getIssue());
    }

    @Test
    public void bitrateDropsOnlyAfterSustainedLoss() {
        feed(14, 5, 1, 5);
        assertEquals(20000, monitor.getRecommendedBitrate(20000, 0));
        feed(1, 5, 1, 5);
        assertEquals(14000, monitor.getRecommendedBitrate(20000, 0));
    }

    @Test
    public void latencyAloneNeverDropsBitrate() {
        feed(100, 200, 100, 0);
        assertEquals(20000, monitor.getRecommendedBitrate(20000, 0));
    }

    @Test
    public void bitrateReductionsAreLimited() {
        feed(59, 5, 1, 5);
        assertEquals(20000, monitor.getRecommendedBitrate(20000, 1));
        feed(1, 5, 1, 5);
        assertEquals(14000, monitor.getRecommendedBitrate(20000, 1));
        assertEquals(20000, monitor.getRecommendedBitrate(20000, 3));
        assertEquals(5000, monitor.getRecommendedBitrate(6000, 1));
        assertEquals(3000, monitor.getRecommendedBitrate(3000, 1));
    }
}
