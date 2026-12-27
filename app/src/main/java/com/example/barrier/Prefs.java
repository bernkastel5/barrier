package com.example.barrier;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Thin wrapper over SharedPreferences for the small bits of persisted state. */
public final class Prefs {

    private static final String NAME = "barrier_prefs";
    private static final String KEY_MARKED = "marked_packages";
    private static final String KEY_MONITORING = "monitoring_enabled";

    private Prefs() {
    }

    public static Set<String> getMarked(Context c) {
        SharedPreferences sp = c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
        // Copy: getStringSet returns a live set that must not be mutated.
        return new HashSet<>(sp.getStringSet(KEY_MARKED, Collections.emptySet()));
    }

    public static void setMarked(Context c, Set<String> set) {
        SharedPreferences sp = c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
        sp.edit().putStringSet(KEY_MARKED, new HashSet<>(set)).apply();
    }

    public static boolean isMonitoringEnabled(Context c) {
        SharedPreferences sp = c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
        return sp.getBoolean(KEY_MONITORING, false);
    }

    public static void setMonitoringEnabled(Context c, boolean v) {
        SharedPreferences sp = c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
        sp.edit().putBoolean(KEY_MONITORING, v).apply();
    }
}
