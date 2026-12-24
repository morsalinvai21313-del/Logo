package com.design.nova.studio.utils;

import android.app.Activity;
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
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.design.nova.studio.R;

/**
 * Manages 14 light, airy white-tinted pastel studio themes with matched radial canvas backdrops.
 * Every theme stays predominantly bright, clean, and comfortable for extended graphic design work.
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
                    0xFFC4DFD2, 0xFF567D6C),
            new StudioTheme("lavender", "Lavender Dream",
                    0xFFFBFAFF, 0xFFF2EEFC, 0xFF7C3AED, 0xFFECE5FF, 0xFFE4DBF7,
                    0xFFDAD0F4, 0xFF705D9E),
            new StudioTheme("peach", "Peach Blossom",
                    0xFFFFFAF7, 0xFFFCF0E8, 0xFFEA580C, 0xFFFFE8DA, 0xFFF6DFCF,
                    0xFFF2D2BC, 0xFFA16F4F),
            new StudioTheme("amber", "Amber Cream",
                    0xFFFFFDF6, 0xFFFAF3E3, 0xFFD97706, 0xFFFEF0D1, 0xFFF3E5C3,
                    0xFFEEE0BB, 0xFF9A7B40),
            new StudioTheme("sky", "Sky Breeze",
                    0xFFF7FBFF, 0xFFEAF3FC, 0xFF0284C7, 0xFFDDF0FD, 0xFFD2E6F7,
                    0xFFC4DDF2, 0xFF4F7B9E),
            new StudioTheme("emerald", "Emerald Mist",
                    0xFFF6FEFA, 0xFFE8F7EF, 0xFF059669, 0xFFD5F5E7, 0xFFCAEBD9,
                    0xFFBEE3CE, 0xFF4D8063),
            new StudioTheme("indigo", "Royal Indigo",
                    0xFFF8F9FF, 0xFFECEFFD, 0xFF4F46E5, 0xFFE4E6FE, 0xFFDADDF6,
                    0xFFCDD2F3, 0xFF5B619C),
            new StudioTheme("slate", "Slate Frost",
                    0xFFF9FAFB, 0xFFEEF1F4, 0xFF334155, 0xFFE3E8EE, 0xFFD8DEE6,
                    0xFFD0D7E0, 0xFF64748B),
            new StudioTheme("coral", "Coral Sunset",
                    0xFFFFF8F7, 0xFFFCEEEB, 0xFFE05246, 0xFFFFE4DF, 0xFFF5D8D3,
                    0xFFF0C9C2, 0xFF9F5E54),
            new StudioTheme("berry", "Berry Milk",
                    0xFFFDF8FC, 0xFFF7ECF5, 0xFFA21CAF, 0xFFF5E0F8, 0xFFECD5EF,
                    0xFFE4C6E8, 0xFF885691)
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
        if (ctx instanceof Activity && ((Activity) ctx).isFinishing()) return;

        Dialog d = new Dialog(ctx);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        StudioTheme current = getCurrent(ctx);

        int pad = dp(ctx, 18);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_card_rounded);
        root.setPadding(pad, pad, pad, pad);

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(ctx);
        title.setText("Studio Theme");
        title.setTextSize(17);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(0xFF181C24);
        header.addView(title, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView countBadge = new TextView(ctx);
        countBadge.setText(THEMES.length + " themes");
        countBadge.setTextSize(11);
        countBadge.setTypeface(null, Typeface.BOLD);
        countBadge.setTextColor(current.accent);
        countBadge.setBackground(createRoundedPill(current.accentSoft, current.divider, dp(ctx, 10), 0));
        countBadge.setPadding(dp(ctx, 9), dp(ctx, 4), dp(ctx, 9), dp(ctx, 4));
        header.addView(countBadge);
        root.addView(header);

        TextView sub = new TextView(ctx);
        sub.setText("Choose a pastel workspace & matching canvas tone");
        sub.setTextSize(12);
        sub.setTextColor(0xFF64748B);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(ctx, 3);
        subLp.bottomMargin = dp(ctx, 12);
        root.addView(sub, subLp);

        ScrollView scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(true);
        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);

        int maxScrollH = Math.min(dp(ctx, 390),
                Math.round(ctx.getResources().getDisplayMetrics().heightPixels * 0.56f));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, maxScrollH));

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

            // Triple swatch preview: workspace + radial canvas + accent dot
            View swatchCanvas = new View(ctx);
            GradientDrawable gdCanvas = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{theme.canvasBgCenter, theme.canvasBgEdge});
            gdCanvas.setShape(GradientDrawable.OVAL);
            gdCanvas.setStroke(dp(ctx, 2), Color.WHITE);
            swatchCanvas.setBackground(gdCanvas);
            row.addView(swatchCanvas, new LinearLayout.LayoutParams(dp(ctx, 30), dp(ctx, 30)));

            View swatchDot = new View(ctx);
            GradientDrawable gd2 = new GradientDrawable();
            gd2.setShape(GradientDrawable.OVAL);
            gd2.setColor(theme.accent);
            gd2.setStroke(dp(ctx, 1), Color.WHITE);
            swatchDot.setBackground(gd2);
            LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(ctx, 15), dp(ctx, 15));
            dotLp.leftMargin = dp(ctx, -9);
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
            list.addView(row);
        }

        TextView closeBtn = new TextView(ctx);
        closeBtn.setText(R.string.action_cancel);
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setTextSize(13);
        closeBtn.setTypeface(null, Typeface.BOLD);
        closeBtn.setTextColor(0xFF475569);
        closeBtn.setBackground(createRoundedPill(current.surfaceWorkspace, current.divider, dp(ctx, 22), dp(ctx, 1)));
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 44));
        closeLp.topMargin = dp(ctx, 12);
        closeBtn.setLayoutParams(closeLp);
        closeBtn.setOnClickListener(v -> d.dismiss());
        root.addView(closeBtn);

        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int tw = Math.min(dp(ctx, 390),
                    Math.round(ctx.getResources().getDisplayMetrics().widthPixels * 0.90f));
            w.setLayout(tw, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        try {
            d.show();
        } catch (WindowManager.BadTokenException ignored) {
        }
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
