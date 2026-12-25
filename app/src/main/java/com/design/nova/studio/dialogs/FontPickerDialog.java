package com.design.nova.studio.dialogs;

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
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.design.nova.studio.R;
import com.design.nova.studio.utils.AppThemeManager;
import com.design.nova.studio.utils.FontManager;
import com.design.nova.studio.utils.PrefsStore;

import java.util.List;

/**
 * Multilingual Font Picker dialog with FONTS / MY FONTS / RECENT tabs,
 * language filter chips (All, English, বাংলা, العربية, हिन्दी),
 * live preview card, and Import .ttf/.otf font support.
 */
public final class FontPickerDialog {

    private static final String[][] LANG_CHIPS = {
            {FontManager.CAT_ALL, "All"},
            {FontManager.CAT_EN, "English"},
            {FontManager.CAT_BN, "বাংলা"},
            {FontManager.CAT_AR, "العربية"},
            {FontManager.CAT_HI, "हिन्दी"}
    };

    public interface Callback {
        void onFontSelected(@NonNull FontManager.FontItem item);
        void onRequestImportFont();
        void onRequestImportFontZip();
    }

    private FontPickerDialog() {
    }

    public static void show(@NonNull Context ctx, @NonNull String previewText,
                            @NonNull String currentFontId, @NonNull Callback callback) {
        if (ctx instanceof Activity && ((Activity) ctx).isFinishing()) return;

        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        AppThemeManager.StudioTheme theme = AppThemeManager.getCurrent(ctx);
        final int[] activeTab = {0};
        final String[] activeCat = {FontManager.CAT_ALL};
        final FontManager.FontItem[] chosen = {null};
        String userText = (previewText == null) ? "" : previewText.trim();
        String defaultSample = userText.isEmpty() ? "Designova Studio • বাংলা" : userText;

        int pad = dp(ctx, 16);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_card_rounded);
        root.setPadding(pad, pad, pad, pad);

        // Live preview header card
        TextView tvPreview = new TextView(ctx);
        tvPreview.setText(defaultSample);
        tvPreview.setMaxLines(2);
        tvPreview.setGravity(Gravity.CENTER);
        tvPreview.setTextSize(20);
        tvPreview.setPadding(dp(ctx, 12), dp(ctx, 14), dp(ctx, 12), dp(ctx, 14));
        tvPreview.setBackground(AppThemeManager.createRoundedPill(
                theme.surfaceWorkspace, theme.divider, dp(ctx, 14), dp(ctx, 1)));
        tvPreview.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        tvPreview.setTypeface(FontManager.resolveTypeface(ctx, currentFontId, "", true, false));
        root.addView(tvPreview);

        // Tabs row: FONTS / MY FONTS / RECENT
        LinearLayout tabRow = new LinearLayout(ctx);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tabLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tabLp.topMargin = dp(ctx, 12);
        tabRow.setLayoutParams(tabLp);

        TextView tFonts = makeTab(ctx, "FONTS");
        TextView tMy = makeTab(ctx, "MY FONTS");
        TextView tRecent = makeTab(ctx, "RECENT");
        LinearLayout.LayoutParams eachTab = new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f);
        eachTab.rightMargin = dp(ctx, 6);
        tabRow.addView(tFonts, eachTab);
        LinearLayout.LayoutParams midTab = new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f);
        midTab.rightMargin = dp(ctx, 6);
        tabRow.addView(tMy, midTab);
        tabRow.addView(tRecent, new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f));
        root.addView(tabRow);

        // Language filter chips (shown only in FONTS tab)
        HorizontalScrollView chipScroll = new HorizontalScrollView(ctx);
        chipScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams csLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        csLp.topMargin = dp(ctx, 10);
        chipScroll.setLayoutParams(csLp);

        LinearLayout chipRow = new LinearLayout(ctx);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipScroll.addView(chipRow);
        root.addView(chipScroll);

        TextView[] chipViews = new TextView[LANG_CHIPS.length];
        for (int i = 0; i < LANG_CHIPS.length; i++) {
            TextView chip = new TextView(ctx);
            chip.setText(LANG_CHIPS[i][1]);
            chip.setTextSize(12);
            chip.setTypeface(null, Typeface.BOLD);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(ctx, 14), dp(ctx, 7), dp(ctx, 14), dp(ctx, 7));
            LinearLayout.LayoutParams chLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 32));
            if (i < LANG_CHIPS.length - 1) chLp.rightMargin = dp(ctx, 6);
            chipRow.addView(chip, chLp);
            chipViews[i] = chip;
        }

        // Import custom font button (shown in MY FONTS)
        TextView btnImport = new TextView(ctx);
        btnImport.setText("+ Import Font");
        btnImport.setGravity(Gravity.CENTER);
        btnImport.setTextSize(12);
        btnImport.setTypeface(null, Typeface.BOLD);
        btnImport.setBackground(AppThemeManager.createRoundedPill(
                theme.accentSoft, theme.accent, dp(ctx, 12), dp(ctx, 1)));
        btnImport.setTextColor(theme.accent);
        LinearLayout.LayoutParams impLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 42));
        impLp.topMargin = dp(ctx, 10);
        btnImport.setLayoutParams(impLp);
        btnImport.setOnClickListener(v -> {
            // Two import choices: one custom font file, or a ZIP with many fonts.
            new android.app.AlertDialog.Builder(ctx)
                    .setTitle("Import Font")
                    .setItems(new CharSequence[]{
                                    "Import Custom Font (.TTF / .OTF)",
                                    "Import Font ZIP (many fonts)"},
                            (d, which) -> {
                                dialog.dismiss();
                                if (which == 0) {
                                    callback.onRequestImportFont();
                                } else {
                                    callback.onRequestImportFontZip();
                                }
                            })
                    .show();
        });
        root.addView(btnImport);

        // Scrollable list
        ScrollView scroll = new ScrollView(ctx);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 290));
        sLp.topMargin = dp(ctx, 10);
        scroll.setLayoutParams(sLp);
        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll);

        Runnable renderList = () -> {
            styleTab(tFonts, activeTab[0] == 0, theme);
            styleTab(tMy, activeTab[0] == 1, theme);
            styleTab(tRecent, activeTab[0] == 2, theme);
            chipScroll.setVisibility(activeTab[0] == 0 ? View.VISIBLE : View.GONE);
            btnImport.setVisibility(activeTab[0] == 1 ? View.VISIBLE : View.GONE);

            for (int i = 0; i < LANG_CHIPS.length; i++) {
                boolean selected = LANG_CHIPS[i][0].equals(activeCat[0]);
                chipViews[i].setBackground(AppThemeManager.createRoundedPill(
                        selected ? theme.accent : theme.surfaceWorkspace,
                        selected ? theme.accent : theme.divider,
                        dp(ctx, 16), dp(ctx, 1)));
                chipViews[i].setTextColor(selected ? Color.WHITE : 0xFF475569);
            }

            if (activeTab[0] == 0 && userText.isEmpty()) {
                if (FontManager.CAT_BN.equals(activeCat[0])) {
                    tvPreview.setText("আমার সোনার বাংলা • ডিজাইনোভা");
                } else if (FontManager.CAT_AR.equals(activeCat[0])) {
                    tvPreview.setText("تصميم إبداعي • ديزاينوفا");
                } else if (FontManager.CAT_HI.equals(activeCat[0])) {
                    tvPreview.setText("डिज़ाइनोवा हिंदी स्टूडियो");
                } else if (FontManager.CAT_EN.equals(activeCat[0])) {
                    tvPreview.setText("Designova Studio");
                } else {
                    tvPreview.setText(defaultSample);
                }
            }

            list.removeAllViews();
            List<FontManager.FontItem> items;
            if (activeTab[0] == 0) {
                items = FontManager.getBuiltinFontsByCategory(activeCat[0]);
            } else if (activeTab[0] == 1) {
                items = FontManager.getMyFonts(ctx);
            } else {
                items = FontManager.getRecentFonts(ctx);
            }

            if (items.isEmpty()) {
                TextView empty = new TextView(ctx);
                empty.setText(activeTab[0] == 1
                        ? "No custom fonts yet. Tap above to import a .ttf or .otf file."
                        : "No recent fonts yet.");
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(dp(ctx, 16), dp(ctx, 32), dp(ctx, 16), dp(ctx, 32));
                empty.setTextColor(ContextCompat.getColor(ctx, R.color.text_tertiary));
                empty.setTextSize(12);
                list.addView(empty);
                return;
            }

            String activeId = chosen[0] != null ? chosen[0].id : currentFontId;
            for (FontManager.FontItem item : items) {
                boolean isSelected = item.id.equals(activeId);
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
                row.setBackground(AppThemeManager.createRoundedPill(
                        isSelected ? theme.accentSoft : Color.WHITE,
                        isSelected ? theme.accent : theme.divider,
                        dp(ctx, 12), dp(ctx, isSelected ? 2 : 1)));

                LinearLayout textCol = new LinearLayout(ctx);
                textCol.setOrientation(LinearLayout.VERTICAL);
                Typeface tf = FontManager.resolveTypeface(ctx, item.id, item.customPath, false, false);

                TextView label = new TextView(ctx);
                label.setText(item.name);
                label.setTextSize(15);
                label.setTextColor(isSelected ? theme.accent : 0xFF181C24);
                label.setTypeface(tf);
                textCol.addView(label);

                TextView sub = new TextView(ctx);
                sub.setText(item.sample);
                sub.setTextSize(13);
                sub.setTextColor(0xFF475569);
                sub.setTypeface(tf);
                textCol.addView(sub);

                row.addView(textCol, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                // Compact script badge
                String badgeText = getBadgeText(item.category);
                if (!badgeText.isEmpty()) {
                    TextView badge = new TextView(ctx);
                    badge.setText(badgeText);
                    badge.setTextSize(9.5f);
                    badge.setTypeface(null, Typeface.BOLD);
                    badge.setTextColor(isSelected ? theme.accent : 0xFF64748B);
                    GradientDrawable bg = AppThemeManager.createRoundedPill(
                            isSelected ? Color.WHITE : theme.surfaceWorkspace,
                            theme.divider, dp(ctx, 8), 0);
                    badge.setBackground(bg);
                    badge.setPadding(dp(ctx, 7), dp(ctx, 3), dp(ctx, 7), dp(ctx, 3));
                    row.addView(badge);
                }

                LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rLp.bottomMargin = dp(ctx, 6);
                row.setLayoutParams(rLp);

                row.setOnClickListener(v -> {
                    chosen[0] = item;
                    tvPreview.setTypeface(FontManager.resolveTypeface(ctx, item.id, item.customPath, true, false));
                    PrefsStore.addRecentFont(ctx, item.id);
                    dialog.dismiss();
                    callback.onFontSelected(item);
                });
                list.addView(row);
            }
            scroll.scrollTo(0, 0);
        };

        for (int i = 0; i < LANG_CHIPS.length; i++) {
            final String cat = LANG_CHIPS[i][0];
            chipViews[i].setOnClickListener(v -> {
                activeCat[0] = cat;
                renderList.run();
            });
        }

        tFonts.setOnClickListener(v -> { activeTab[0] = 0; renderList.run(); });
        tMy.setOnClickListener(v -> { activeTab[0] = 1; renderList.run(); });
        tRecent.setOnClickListener(v -> { activeTab[0] = 2; renderList.run(); });
        renderList.run();

        // Bottom Cancel
        TextView btnCancel = new TextView(ctx);
        btnCancel.setText(R.string.action_cancel);
        btnCancel.setGravity(Gravity.CENTER);
        btnCancel.setTextSize(13);
        btnCancel.setTypeface(null, Typeface.BOLD);
        btnCancel.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        btnCancel.setBackground(AppThemeManager.createRoundedPill(
                theme.surfaceWorkspace, theme.divider, dp(ctx, 22), dp(ctx, 1)));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 44));
        cLp.topMargin = dp(ctx, 10);
        btnCancel.setLayoutParams(cLp);
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        root.addView(btnCancel);

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int maxW = dp(ctx, 430);
            int targetW = Math.min(maxW, Math.round(ctx.getResources().getDisplayMetrics().widthPixels * 0.92f));
            w.setLayout(targetW, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        try {
            dialog.show();
        } catch (WindowManager.BadTokenException ignored) {
        }
    }

    private static String getBadgeText(String category) {
        if (category == null) return "";
        switch (category) {
            case FontManager.CAT_BN:
                return "BN";
            case FontManager.CAT_AR:
                return "AR";
            case FontManager.CAT_HI:
                return "HI";
            case "custom":
                return "TTF";
            default:
                return "EN";
        }
    }

    private static TextView makeTab(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(11.5f);
        tv.setTypeface(null, Typeface.BOLD);
        return tv;
    }

    private static void styleTab(TextView tv, boolean active, AppThemeManager.StudioTheme theme) {
        tv.setBackground(AppThemeManager.createRoundedPill(
                active ? theme.accentSoft : theme.surfaceWorkspace,
                active ? theme.accent : theme.divider,
                dp(tv.getContext(), 18), dp(tv.getContext(), active ? 1 : 0)));
        tv.setTextColor(active ? theme.accent : 0xFF64748B);
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
