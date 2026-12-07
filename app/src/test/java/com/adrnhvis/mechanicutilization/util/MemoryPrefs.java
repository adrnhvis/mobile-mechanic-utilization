package com.adrnhvis.mechanicutilization.util;

import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * SharedPreferences di memori untuk tes JVM. Hanya mendukung String, sesuai pemakaian TokenManager.
 */
public final class MemoryPrefs implements SharedPreferences {

    private final Map<String, Object> isi = new HashMap<>();

    @Override public Map<String, ?> getAll() { return isi; }

    @Override public String getString(String key, String def) {
        Object v = isi.get(key);
        return v == null ? def : (String) v;
    }

    @Override public Set<String> getStringSet(String key, Set<String> def) { return def; }
    @Override public int getInt(String key, int def) { return def; }
    @Override public long getLong(String key, long def) { return def; }
    @Override public float getFloat(String key, float def) { return def; }
    @Override public boolean getBoolean(String key, boolean def) { return def; }
    @Override public boolean contains(String key) { return isi.containsKey(key); }
    @Override public Editor edit() { return new Editor(isi); }
    @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
    @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}

    /** Editor yang menulis ke map induk saat apply/commit. */
    public static final class Editor implements SharedPreferences.Editor {
        private final Map<String, Object> target;
        private final Map<String, Object> tulis = new HashMap<>();
        private boolean hapus;

        Editor(Map<String, Object> target) { this.target = target; }

        @Override public SharedPreferences.Editor putString(String k, String v) { tulis.put(k, v); return this; }
        @Override public SharedPreferences.Editor putStringSet(String k, Set<String> v) { return this; }
        @Override public SharedPreferences.Editor putInt(String k, int v) { return this; }
        @Override public SharedPreferences.Editor putLong(String k, long v) { return this; }
        @Override public SharedPreferences.Editor putFloat(String k, float v) { return this; }
        @Override public SharedPreferences.Editor putBoolean(String k, boolean v) { return this; }
        @Override public SharedPreferences.Editor remove(String k) { tulis.put(k, null); return this; }
        @Override public SharedPreferences.Editor clear() { hapus = true; return this; }
        @Override public boolean commit() { apply(); return true; }

        @Override
        public void apply() {
            if (hapus) { target.clear(); }
            for (Map.Entry<String, Object> e : tulis.entrySet()) {
                if (e.getValue() == null) { target.remove(e.getKey()); } else { target.put(e.getKey(), e.getValue()); }
            }
        }
    }
}
