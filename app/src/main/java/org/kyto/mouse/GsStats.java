// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.TrafficStats;
import android.os.BatteryManager;
import android.os.SystemClock;

/** What the Gamespace screens show about the phone: RAM, temperature, battery, network speed. */
final class GsStats {
    int ramPct;
    long ramTotal, ramFree;
    float tempC = -1;
    int battery = -1;
    boolean charging;
    long kbPerSec = -1;

    private static long lastBytes = -1, lastAt, lastSpeed = -1;

    static synchronized GsStats read(Context c) {
        GsStats s = new GsStats();
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            if (am != null) am.getMemoryInfo(mi);
            s.ramTotal = mi.totalMem;
            s.ramFree = mi.availMem;
            s.ramPct = mi.totalMem > 0 ? (int) Math.round(mi.availMem * 100.0 / mi.totalMem) : 0;
        } catch (Throwable ignore) {
        }
        try {
            Intent i = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i != null) {
                int t = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
                s.tempC = t < 0 ? -1 : t / 10f;
                int lv = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                s.battery = lv < 0 ? -1 : Math.round(lv * 100f / Math.max(1, sc));
                int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                s.charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
            }
        } catch (Throwable ignore) {
        }
        try {
            long rx = TrafficStats.getTotalRxBytes(), tx = TrafficStats.getTotalTxBytes();
            if (rx != TrafficStats.UNSUPPORTED && tx != TrafficStats.UNSUPPORTED) {
                long total = rx + tx, now = SystemClock.elapsedRealtime();
                if (lastBytes >= 0 && now - lastAt >= 400) {
                    lastSpeed = Math.max(0, (total - lastBytes) * 1000L / Math.max(1, now - lastAt) / 1024L);
                    lastBytes = total;
                    lastAt = now;
                } else if (lastBytes < 0) {
                    lastBytes = total;
                    lastAt = now;
                }
                s.kbPerSec = lastSpeed;
            }
        } catch (Throwable ignore) {
        }
        return s;
    }

    static String size(long bytes) {
        double mb = bytes / 1048576.0;
        if (mb >= 1024) return String.format(java.util.Locale.getDefault(), "%.2f GB", mb / 1024.0);
        return String.format(java.util.Locale.getDefault(), "%d MB", Math.round(mb));
    }

    int tempColor() {
        return tempC < 0 ? Hole.DIM : (tempC <= 38 ? Hole.GREEN : (tempC <= 43 ? Hole.YELLOW : Hole.RED));
    }

    int ramColor() {
        return Hole.level(ramPct / 60f);
    }
}
