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

    // ---- game library (package names of the games added to the Game tab)

    synchronized List<String> games() {
        List<String> out = new ArrayList<String>();
        try {
            for (Object o : Json.arr(Json.parse(sp.getString("games", "[]")))) out.add(String.valueOf(o));
        } catch (RuntimeException e) {
            out.clear();
        }
        return out;
    }

    private void putGames(List<String> g) {
        sp.edit().putString("games", Json.write(new ArrayList<Object>(g))).apply();
    }

    synchronized void addGame(String pkg) {
        List<String> g = games();
        if (!g.contains(pkg)) {
            g.add(pkg);
            putGames(g);
        }
    }

    synchronized void removeGame(String pkg) {
        List<String> g = games();
        if (g.remove(pkg)) putGames(g);
        sp.edit().remove("gp_" + pkg).apply();
    }

    /** Name of the profile that this game starts with, "" for whichever is selected. */
    synchronized String gameProfile(String pkg) {
        return sp.getString("gp_" + pkg, "");
    }

    synchronized void setGameProfile(String pkg, String name) {
        sp.edit().putString("gp_" + pkg, name).apply();
    }

    /** Selects the profile of a game. Returns true when the selection changed. */
    synchronized boolean selectProfileOf(String pkg) {
        String n = gameProfile(pkg);
        if (n.isEmpty()) return false;
        for (int i = 0; i < profiles.size(); i++) {
            if (profiles.get(i).name.equals(n)) {
                boolean ch = current != i;
                current = i;
                if (ch) save();
                return ch;
            }
        }
        return false;
    }

    // ---- music app and the floating ball

    // ---- Gamespace: small settings and how often each game was played

    synchronized boolean flag(String k, boolean def) {
        return sp.getBoolean("f_" + k, def);
    }

    synchronized void setFlag(String k, boolean v) {
        sp.edit().putBoolean("f_" + k, v).apply();
    }

    synchronized int num(String k, int def) {
        return sp.getInt("n_" + k, def);
    }

    synchronized void setNum(String k, int v) {
        sp.edit().putInt("n_" + k, v).apply();
    }

    synchronized String str(String k, String def) {
        return sp.getString("s_" + k, def);
    }

    synchronized void setStr(String k, String v) {
        sp.edit().putString("s_" + k, v).apply();
    }

    /** Counts one start of the game from Gamespace and remembers when. */
    synchronized void noteLaunch(String pkg) {
        sp.edit().putInt("pl_" + pkg, sp.getInt("pl_" + pkg, 0) + 1).putLong("pt_" + pkg, System.currentTimeMillis()).apply();
    }

    synchronized int launches(String pkg) {
        return sp.getInt("pl_" + pkg, 0);
    }

    synchronized long lastPlayed(String pkg) {
        return sp.getLong("pt_" + pkg, 0L);
    }

    synchronized String musicPkg() {
        return sp.getString("music_pkg", "");
    }

    synchronized void setMusicPkg(String p) {
        sp.edit().putString("music_pkg", p).apply();
    }

    synchronized int[] ball() {
        return new int[]{sp.getInt("ball_x", -1), sp.getInt("ball_y", -1)};
    }

    synchronized void setBall(int x, int y) {
        sp.edit().putInt("ball_x", x).putInt("ball_y", y).apply();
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
