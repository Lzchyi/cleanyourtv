package com.lzchyi.traffic.tv;

import android.app.AppOpsManager;
import android.app.usage.NetworkStats;
import android.app.usage.NetworkStatsManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.os.Process;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

final class Report {
    static final class Entry {
        final int uid;
        final Totals data = new Totals();
        String name, pkg, description;
        Entry(int id) { uid=id; }
        void resolve(PackageManager manager) {
            String[] names = uid >= 0 ? manager.getPackagesForUid(uid) : null;
            name = uid == -4 ? "Removed apps" : uid == -5 ? "Tethering" :
                    uid == 1000 ? "Android system" : uid == 0 ? "System services" : "Unresolved UID " + uid;
            description = "Android network accounting  ·  UID " + uid;
            if (names == null || names.length == 0) {
                if (uid>0) description="No visible app for this ID. It may belong to an earlier installation.";
                return;
            }
            if (names.length > 1) {
                if (uid != 1000) name = "Shared UID " + uid;
                description = names.length + " packages share this UID  ·  " + uid;
                return;
            }
            pkg=names[0];
            description=pkg+"  ·  UID "+uid;
            try {
                ApplicationInfo info=manager.getApplicationInfo(pkg,0);
                name=manager.getApplicationLabel(info).toString();
            } catch (PackageManager.NameNotFoundException ignored) { name=pkg; }
        }
    }

    final ArrayList<Entry> apps = new ArrayList<>();
    long down, up, start, end;
    boolean permitted, wifi, ethernet, incomplete;

    static boolean allowed(Context c) {
        AppOpsManager ops=c.getSystemService(AppOpsManager.class);
        return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(),c.getPackageName())
                == AppOpsManager.MODE_ALLOWED;
    }

    static long start(int days) {
        return LocalDate.now().minusDays(days-1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    static Report read(Context c,long start,boolean watch,boolean reset) {
        SharedPreferences snapshots=c.getSharedPreferences("interval",Context.MODE_PRIVATE);
        if (watch && !reset) start=snapshots.getLong("base",start);
        Report r = new Report();
        r.start=start;
        r.end=System.currentTimeMillis();
        r.permitted=allowed(c);
        if (!r.permitted) return r;
        NetworkStatsManager manager=c.getSystemService(NetworkStatsManager.class);
        Map<Integer,Entry> map=new HashMap<>();
        r.wifi=r.collect(manager, ConnectivityManager.TYPE_WIFI, map);
        r.ethernet=r.collect(manager, ConnectivityManager.TYPE_ETHERNET, map);
        if (watch && (r.wifi || r.ethernet)) {
            if (reset) {
                SharedPreferences.Editor save=snapshots.edit().clear().putLong("base",start)
                        .putLong("when",r.end).putString("links",r.networks());
                for (Entry app:map.values()) save.putString("uid"+app.uid,app.data.snapshot());
                save.apply();
            }
            r.start=snapshots.getLong("when",0);
            if (r.start<=0 || r.start>r.end || !r.networks().equals(snapshots.getString("links",""))) {
                r.incomplete=true;
                return r;
            }
            for (String key:snapshots.getAll().keySet()) {
                if (key.startsWith("uid") && !map.containsKey(Integer.parseInt(key.substring(3))))
                    r.incomplete=true;
            }
            for (Entry app:map.values()) {
                if (!app.data.subtract(snapshots.getString("uid"+app.uid,null))) {
                    app.data.clear();
                    r.incomplete=true;
                }
            }
        }
        PackageManager pm=c.getPackageManager();
        for (Entry entry:map.values()) {
            if (entry.data.total()==0) continue;
            entry.resolve(pm);
            r.apps.add(entry);
            r.down+=entry.data.down;
            r.up+=entry.data.up;
        }
        return r;
    }

    // Include the entire current accounting bucket. An end time of "now" prorates
    // past bytes differently every second, even for apps that are already gone.
    static long throughCurrentBucket(long now) {
        return now + 24L * 60 * 60 * 1000;
    }

    private boolean collect(NetworkStatsManager manager,int transport,Map<Integer,Entry> map) {
        ArrayList<NetworkStats.Bucket> buckets=new ArrayList<>();
        try (NetworkStats stats=manager.querySummary(transport,null,start,throughCurrentBucket(end))) {
            if (stats==null) return false;
            while (stats.hasNextBucket()) {
                NetworkStats.Bucket b=new NetworkStats.Bucket();
                if (!stats.getNextBucket(b)) break;
                if (b.getTag()==NetworkStats.Bucket.TAG_NONE) buckets.add(b);
            }
        } catch (android.os.RemoteException | RuntimeException unavailable) { return false; }
        for (NetworkStats.Bucket b:buckets) {
            Entry entry=map.computeIfAbsent(b.getUid(), Entry::new);
            entry.data.add(b.getRxBytes(),b.getTxBytes(),
                    b.getState()==NetworkStats.Bucket.STATE_FOREGROUND,
                    b.getState()==NetworkStats.Bucket.STATE_DEFAULT);
        }
        return true;
    }
    String networks() { return wifi ? (ethernet ? "Wi-Fi + Ethernet" : "Wi-Fi") : ethernet ? "Ethernet" : "Unavailable"; }
}
