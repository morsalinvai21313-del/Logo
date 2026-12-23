package com.design.nova.studio.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight local preferences store for recent colors, recent fonts, grid options, and style presets.
 */
public final class PrefsStore {
    private static final String PREF_NAME = "lumina_editor_prefs";
    private static final String KEY_RECENT_COLORS = "recent_colors";
    private static final String KEY_RECENT_FONTS = "recent_fonts";
    private static final String KEY_GRID_DIVISIONS = "grid_divisions";
    private static final String KEY_SNAP_ENABLED = "snap_enabled";

    private PrefsStore() {
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static List<Integer> getRecentColors(Context ctx) {
        List<Integer> list = new ArrayList<>();
        String raw = prefs(ctx).getString(KEY_RECENT_COLORS, null);
        if (raw != null) {
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    list.add(arr.getInt(i));
                }
            } catch (JSONException ignored) {
            }
        }
        if (list.isEmpty()) {
            list.add(Color.parseColor("#181C24"));
            list.add(Color.parseColor("#2F5AF6"));
            list.add(Color.parseColor("#1F8A78"));
            list.add(Color.parseColor("#DC3545"));
            list.add(Color.parseColor("#D97706"));
            list.add(Color.WHITE);
        }
        return list;
    }

    public static void addRecentColor(Context ctx, int color) {
        List<Integer> list = getRecentColors(ctx);
        list.remove(Integer.valueOf(color));
        list.add(0, color);
        while (list.size() > 10) list.remove(list.size() - 1);
        JSONArray arr = new JSONArray();
        for (int c : list) arr.put(c);
        prefs(ctx).edit().putString(KEY_RECENT_COLORS, arr.toString()).apply();
    }

    public static List<String> getRecentFonts(Context ctx) {
        List<String> list = new ArrayList<>();
        String raw = prefs(ctx).getString(KEY_RECENT_FONTS, null);
        if (raw != null) {
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    list.add(arr.getString(i));
                }
            } catch (JSONException ignored) {
            }
        }
        return list;
    }

    public static void addRecentFont(Context ctx, String fontId) {
        if (fontId == null || fontId.isEmpty()) return;
        List<String> list = getRecentFonts(ctx);
        list.remove(fontId);
        list.add(0, fontId);
        while (list.size() > 10) list.remove(list.size() - 1);
        JSONArray arr = new JSONArray();
        for (String id : list) arr.put(id);
        prefs(ctx).edit().putString(KEY_RECENT_FONTS, arr.toString()).apply();
    }

    public static int getGridDivisions(Context ctx) {
        return prefs(ctx).getInt(KEY_GRID_DIVISIONS, 4);
    }

    public static void setGridDivisions(Context ctx, int divisions) {
        prefs(ctx).edit().putInt(KEY_GRID_DIVISIONS, Math.max(2, Math.min(12, divisions))).apply();
    }

    public static boolean isSnapEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_SNAP_ENABLED, true);
    }

    public static void setSnapEnabled(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_SNAP_ENABLED, enabled).apply();
    }
}
