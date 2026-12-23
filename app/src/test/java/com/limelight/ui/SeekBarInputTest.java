package com.limelight.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SeekBarInputTest {
    private static int parseBitrate(String text) {
        return SeekBarInput.parse(text, 500, 150000, 1000);
    }

    @Test
    public void acceptsBothDecimalSeparators() {
        assertEquals(12300, parseBitrate("12.3"));
        assertEquals(12300, parseBitrate("12,3"));
        assertEquals(20000, parseBitrate("20"));
    }

    @Test
    public void acceptsLimitsAndRejectsBeyond() {
        assertEquals(500, parseBitrate("0.5"));
        assertEquals(150000, parseBitrate("150"));
        assertEquals(SeekBarInput.INVALID, parseBitrate("0.4999"));
        assertEquals(SeekBarInput.INVALID, parseBitrate("150.0001"));
        assertEquals(SeekBarInput.INVALID, parseBitrate("99999999999999"));
        assertEquals(0, SeekBarInput.parse("0", 0, 100, 1));
    }

    @Test
    public void rejectsMalformedText() {
        for (String text : new String[] {"", " ", ".", ",", "1.2.3", "1,000.5", "abc"}) {
            assertEquals(text, SeekBarInput.INVALID, parseBitrate(text));
        }
    }

    @Test
    public void formatRoundTrips() {
        assertEquals("20", SeekBarInput.format(20000, 1000));
        assertEquals("12.345", SeekBarInput.format(12345, 1000));
        assertEquals("100", SeekBarInput.format(100, 1));
        assertEquals("0", SeekBarInput.format(0, 1));
        for (int value = 500; value <= 150000; value += 7) {
            assertEquals(value, parseBitrate(SeekBarInput.format(value, 1000)));
        }
    }
}
