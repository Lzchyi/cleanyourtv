package com.gathin.tvhome;

final class SpeedRate {
    private static final String[] UNITS = {" Kbps", " Mbps", " Gbps"};

    static String format(long before, long after, long millis) {
        if (before < 0 || after < before || millis <= 0 || millis > 5000) return "—";
        double value = (after - before) * 8.0 / millis;
        int unit = 0;
        while (value >= 999.5 && unit < 2) {
            value /= 1000;
            unit++;
        }
        long tenths = Math.round(value * 10);
        String number = value > 0 && tenths == 0 ? "<0.1" : tenths < 1000
                ? tenths / 10 + "." + tenths % 10 : Long.toString(Math.min(999, Math.round(value)));
        return number + UNITS[unit];
    }
}
