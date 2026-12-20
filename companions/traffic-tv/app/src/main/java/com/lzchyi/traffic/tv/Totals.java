package com.lzchyi.traffic.tv;

import java.util.Locale;

/** Values in bytes, stored separately to avoid inventing background data. */
final class Totals {
    long down, up, foregroundDown, foregroundUp, otherDown, otherUp;
    void add(long rx, long tx, boolean foreground, boolean other) {
        down += rx;
        up += tx;
        if (foreground) { foregroundDown += rx; foregroundUp += tx; }
        else if (other) { otherDown += rx; otherUp += tx; }
    }
    void clear() { down=up=foregroundDown=foregroundUp=otherDown=otherUp=0; }
    String snapshot() {
        return down+","+up+","+foregroundDown+","+foregroundUp+","+otherDown+","+otherUp;
    }
    // Never convert a reset or an expired history bucket into measured usage.
    boolean subtract(String snapshot) {
        if (snapshot==null) return true;
        String[] values=snapshot.split(",");
        if (values.length!=6) return false;
        long[] delta={down,up,foregroundDown,foregroundUp,otherDown,otherUp};
        for (int i=0;i<delta.length;i++) {
            delta[i]-=Long.parseLong(values[i]);
            if (delta[i]<0) return false;
        }
        if (delta[0]<delta[2]+delta[4] || delta[1]<delta[3]+delta[5]) return false;
        down=delta[0]; up=delta[1]; foregroundDown=delta[2]; foregroundUp=delta[3];
        otherDown=delta[4]; otherUp=delta[5];
        return true;
    }
    long total() { return down + up; }
    long other() { return otherDown + otherUp; }
    long unclassified() { return total() - foregroundDown - foregroundUp - other(); }
    long by(int sort) {
        switch (sort) {
            case 1: return up;
            case 2: return other();
            case 3: return down;
            default: return total();
        }
    }
    static String bytes(long n) {
        if (n < 0) return "—";
        String[] units = {"B","KB","MB","GB","TB"};
        double value = n;
        int i = 0;
        while (value >= 999.95 && i < units.length-1) { value /= 1000; i++; }
        return String.format(Locale.US, i == 0 || value >= 100 ? "%.0f %s" : "%.1f %s", value, units[i]);
    }
    static String rate(double bits) {
        if (bits < 0) return "— Mbps";
        if (bits == 0) return "0.0 Kbps";
        if (bits < 50) return "<0.1 Kbps";
        double v = bits/1000;
        String unit = "Kbps";
        if (v >= 999.95) { v /= 1000; unit = "Mbps"; }
        if (v >= 999.95) { v /= 1000; unit = "Gbps"; }
        return String.format(Locale.US, v >= 100 ? "%.0f %s" : "%.1f %s",v,unit);
    }
    static double perSecond(long before, long after, long ms) {
        return before < 0 || after < before || ms <= 0 || ms > 5000 ? -1 : (after-before)*8000.0/ms;
    }
}
