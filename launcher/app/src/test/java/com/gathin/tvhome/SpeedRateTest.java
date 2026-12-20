package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class SpeedRateTest {
    @Test public void convertsByteDeltasUsingActualElapsedTime() {
        assertEquals("0.0 Kbps", SpeedRate.format(20, 20, 999));
        assertEquals("<0.1 Kbps", SpeedRate.format(0, 1, 1000));
        assertEquals("12.3 Kbps", SpeedRate.format(700, 3775, 2000));
        assertEquals("1.0 Mbps", SpeedRate.format(0, 125000, 1000));
        assertEquals("999 Mbps", SpeedRate.format(0, 124875000, 1000));
        assertEquals("1.0 Gbps", SpeedRate.format(0, 125000000, 1000));
    }
    @Test public void skipsUnavailableResetAndStaleSamples() {
        assertEquals("—", SpeedRate.format(-1, 1, 1000));
        assertEquals("—", SpeedRate.format(100, 20, 1000));
        assertEquals("—", SpeedRate.format(0, 100, 0));
        assertEquals("—", SpeedRate.format(0, 100, 20000));
    }
}
