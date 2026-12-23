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
            feed(2, 100, 50, 5);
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
        feed(4, 5, 1, 5);
        assertEquals(20000, monitor.getRecommendedBitrate(20000, 0));
        feed(1, 5, 1, 5);
        assertEquals(14000, monitor.getRecommendedBitrate(20000, 0));
    }

    // Seconds 16:15:25 to 16:15:40 of a real stream
    @Test
    public void lossBurstsWarnAtOnceAndDropBitrate() {
        float[] loss = {25, 0, 0, 0, 0, 14, 0, 50, 0, 1, 0, 98, 0, 0, 40};
        for (int i = 0; i < loss.length; i++) {
            feed(1, 5, 1, loss[i]);
            if (loss[i] >= 10) {
                assertEquals(Issue.PACKET_LOSS, monitor.getIssue());
                assertEquals(loss[i], monitor.getIssueValue(), 0);
            }
            assertEquals(i == loss.length - 1 ? 14000 : 20000, monitor.getRecommendedBitrate(20000, 0));
        }
    }

    @Test
    public void onlySevereLossWarnsAtOnce() {
        feed(1, 5, 1, 9.9f);
        assertEquals(Issue.NONE, monitor.getIssue());
        feed(5, 5, 1, 0);
        feed(1, 5, 1, 10);
        assertEquals(Issue.PACKET_LOSS, monitor.getIssue());
    }

    @Test
    public void lateReportKeepsMeasuredLoss() {
        feed(1, 5, 1, 40);
        monitor.update(5, 1, 0, true);
        assertEquals(Issue.PACKET_LOSS, monitor.getIssue());
        assertEquals(40, monitor.getIssueValue(), 0);
    }

    @Test
    public void stalledSecondsCountAsLoss() {
        monitor.onVideoStalled();
        feed(1, 5, 1, 90);
        assertEquals(20000, monitor.getRecommendedBitrate(20000, 0));
        monitor.onVideoStalled();
        assertEquals(14000, monitor.getRecommendedBitrate(20000, 0));
        feed(1, 5, 1, 0);
        assertEquals(20000, monitor.getRecommendedBitrate(20000, 0));
        feed(1, 5, 1, 90);
        assertEquals(14000, monitor.getRecommendedBitrate(20000, 0));
    }

    @Test
    public void stallWithoutMeasuredLossKeepsBitrate() {
        for (int i = 0; i < 40; i++) {
            monitor.onVideoStalled();
            assertEquals(20000, monitor.getRecommendedBitrate(20000, 0));
        }
        feed(1, 5, 1, 0);
        assertEquals(20000, monitor.getRecommendedBitrate(20000, 0));
    }

    @Test
    public void oldLossIsForgotten() {
        feed(4, 5, 1, 5);
        feed(26, 5, 1, 0);
        feed(1, 5, 1, 5);
        assertEquals(20000, monitor.getRecommendedBitrate(20000, 0));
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
