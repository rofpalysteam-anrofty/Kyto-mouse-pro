// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.Context;
import android.content.SharedPreferences;

import org.kyto.mouse.core.Json;
import org.kyto.mouse.core.Profile;

import java.util.ArrayList;
import java.util.List;

/** Keeps the profiles on the phone (private to this app). */
final class Store {
    private static Store inst;
    private final SharedPreferences sp;
    final List<Profile> profiles = new ArrayList<Profile>();
    int current;

    static synchronized Store get(Context c) {
        if (inst == null) inst = new Store(c.getApplicationContext());
        return inst;
    }

    private Store(Context c) {
        sp = c.getSharedPreferences("kyto", Context.MODE_PRIVATE);
        try {
            for (Object o : Json.arr(Json.parse(sp.getString("profiles", "[]")))) profiles.add(Profile.fromMap(Json.obj(o)));
        } catch (RuntimeException e) {
            profiles.clear();
        }
        if (profiles.isEmpty()) profiles.add(Profile.defaultProfile());
        current = Math.max(0, Math.min(profiles.size() - 1, sp.getInt("current", 0)));
    }

    synchronized Profile cur() {
        return profiles.get(current);
    }

    synchronized void save() {
        List<Object> a = new ArrayList<Object>();
        for (Profile p : profiles) a.add(p.toMap());
        sp.edit().putString("profiles", Json.write(a)).putInt("current", current).apply();
    }

    // ---- small settings of the app itself

    synchronized boolean methodChosen() {
        return sp.contains("method");
    }

    /** shizuku | shizuku_legacy | root | cable | wireless */
    synchronized String method() {
        return sp.getString("method", "shizuku");
    }

    synchronized void setMethod(String m) {
        sp.edit().putString("method", m).apply();
    }

    /** red | blue */
    synchronized String theme() {
        return sp.getString("theme", "red");
    }

    synchronized void setTheme(String t) {
        sp.edit().putString("theme", t).apply();
    }

    synchronized String uniqueName(String base) {
        String n = base;
        int k = 2;
        while (has(n)) n = base + " " + (k++);
        return n;
    }

    private boolean has(String n) {
        for (Profile p : profiles) if (p.name.equals(n)) return true;
        return false;
    }
}
