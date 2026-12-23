package com.design.nova.studio.utils;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.design.nova.studio.R;

/**
 * Manages light, airy white-tinted pastel studio themes (Classic, Soft Cyan, Soft Pink, Rose, Mint).
 * Every theme stays predominantly bright white without harsh dark chrome.
 */
public final class AppThemeManager {

    public static class StudioTheme {
        public final String id;
        public final String label;
        public final int surfacePrimary;   // toolbar & bottom chrome (soft white tint)
        public final int surfaceWorkspace; // subtle area around canvas
        public final int accent;           // active icons / buttons
        public final int accentSoft;       // soft active pill background
        public final int divider;          // hairline divider
        public final int canvasBgCenter;   // default theme-matched canvas radial center
        public final int canvasBgEdge;     // default theme-matched canvas radial outer edge

        StudioTheme(String id, String label, int surfacePrimary, int surfaceWorkspace,
                    int accent, int accentSoft, int divider,
                    int canvasBgCenter, int canvasBgEdge) {
            this.id = id;
            this.label = label;
            this.surfacePrimary = surfacePrimary;
            this.surfaceWorkspace = surfaceWorkspace;
            this.accent = accent;
            this.accentSoft = accentSoft;
            this.divider = divider;
            this.canvasBgCenter = canvasBgCenter;
            this.canvasBgEdge = canvasBgEdge;
        }
    }

    public static final StudioTheme[] THEMES = {
            new StudioTheme("classic", "Classic White",
                    0xFFFFFFFF, 0xFFF3F5F8, 0xFF2F5AF6, 0xFFEEF2FF, 0xFFE5E8EE,
                    0xFFCBD5F5, 0xFF6474A8),
            new StudioTheme("cyan", "Soft Cyan",
                    0xFFF8FEFF, 0xFFEAF8FB, 0xFF0891B2, 0xFFDCF5FA, 0xFFD4EEF4,
                    0xFFC6E8EE, 0xFF4F8794),
            new StudioTheme("pink", "Soft Pink",
                    0xFFFFF8FB, 0xFFFCEEF4, 0xFFDB2777, 0xFFFCE4F0, 0xFFF5D8E7,
                    0xFFF0C9DA, 0xFF9C667E),
            new StudioTheme("rose", "Rose Blush",
                    0xFFFFF9FA, 0xFFFCEFF1, 0xFFE11D48, 0xFFFFE4E8, 0xFFF6DAE0,
                    0xFFE7BCB5, 0xFF9A6857),
            new StudioTheme("mint", "Fresh Mint",
                    0xFFF7FFFC, 0xFFEAF7F2, 0xFF0D9488, 0xFFD8F6F0, 0xFFCFECE5,
                    0xFFC4DFD2, 0xFF567D6C)
    };

    private static final String PREF_KEY = "lumina_theme_id";

    public interface ThemeCallback {
        void onThemeSelected(@NonNull StudioTheme theme);
    }

    private AppThemeManager() {
    }

    @NonNull
    public static StudioTheme getCurrent(Context ctx) {
        String saved = ctx.getSharedPreferences("lumina_editor_prefs", Context.MODE_PRIVATE)
                .getString(PREF_KEY, "classic");
        for (StudioTheme t : THEMES) {
            if (t.id.equals(saved)) return t;
        }
        return THEMES[0];
    }

    public static void saveTheme(Context ctx, @NonNull String id) {
        ctx.getSharedPreferences("lumina_editor_prefs", Context.MODE_PRIVATE)
                .edit().putString(PREF_KEY, id).apply();
    }

    public static GradientDrawable createRoundedPill(int fillColor, int strokeColor, int radiusPx, int strokePx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0) {
            gd.setStroke(strokePx, strokeColor);
        }
        return gd;
    }

    public static void showThemeDialog(@NonNull Context ctx, @NonNull ThemeCallback callback) {
        Dialog d = new Dialog(ctx);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        StudioTheme current = getCurrent(ctx);

        int pad = dp(ctx, 18);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_card_rounded);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(ctx);
        title.setText("Studio Theme");
        title.setTextSize(17);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(0xFF181C24);
        root.addView(title);

        TextView sub = new TextView(ctx);
        sub.setText("Soft white pastel themes for your workspace");
        sub.setTextSize(12);
        sub.setTextColor(0xFF64748B);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(ctx, 2);
        subLp.bottomMargin = dp(ctx, 12);
        root.addView(sub, subLp);

        for (StudioTheme theme : THEMES) {
            boolean active = theme.id.equals(current.id);
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
            row.setBackground(createRoundedPill(
                    active ? theme.accentSoft : theme.surfacePrimary,
                    active ? theme.accent : theme.divider,
                    dp(ctx, 12),
                    dp(ctx, active ? 2 : 1)));

            // Two-circle soft pastel preview swatch
            View swatchMain = new View(ctx);
            GradientDrawable gd1 = new GradientDrawable();
            gd1.setShape(GradientDrawable.OVAL);
            gd1.setColor(theme.surfaceWorkspace);
            gd1.setStroke(dp(ctx, 2), theme.accent);
            swatchMain.setBackground(gd1);
            row.addView(swatchMain, new LinearLayout.LayoutParams(dp(ctx, 30), dp(ctx, 30)));

            View swatchDot = new View(ctx);
            GradientDrawable gd2 = new GradientDrawable();
            gd2.setShape(GradientDrawable.OVAL);
            gd2.setColor(theme.accent);
            swatchDot.setBackground(gd2);
            LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(ctx, 14), dp(ctx, 14));
            dotLp.leftMargin = dp(ctx, -8);
            row.addView(swatchDot, dotLp);

            TextView name = new TextView(ctx);
            name.setText(theme.label);
            name.setTextSize(14);
            name.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
            name.setTextColor(active ? theme.accent : 0xFF181C24);
            LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            nLp.leftMargin = dp(ctx, 12);
            row.addView(name, nLp);

            if (active) {
                TextView badge = new TextView(ctx);
                badge.setText("Active");
                badge.setTextSize(11);
                badge.setTypeface(null, Typeface.BOLD);
                badge.setTextColor(theme.accent);
                row.addView(badge);
            }

            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = dp(ctx, 8);
            row.setLayoutParams(rLp);

            row.setOnClickListener(v -> {
                saveTheme(ctx, theme.id);
                d.dismiss();
                callback.onThemeSelected(theme);
            });
            root.addView(row);
        }

        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int tw = Math.min(dp(ctx, 390),
                    Math.round(ctx.getResources().getDisplayMetrics().widthPixels * 0.88f));
            w.setLayout(tw, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        d.show();
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
