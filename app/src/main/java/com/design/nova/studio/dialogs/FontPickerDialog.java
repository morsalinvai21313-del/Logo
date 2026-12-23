package com.design.nova.studio.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.design.nova.studio.R;
import com.design.nova.studio.utils.FontManager;
import com.design.nova.studio.utils.PrefsStore;

import java.util.List;

/**
 * Font Picker dialog mirroring the reference tabs: FONTS / MY FONTS / RECENT,
 * with live preview of the selected text and Import .ttf/.otf font action.
 */
public final class FontPickerDialog {

    public interface Callback {
        void onFontSelected(@NonNull FontManager.FontItem item);
        void onRequestImportFont();
    }

    private FontPickerDialog() {
    }

    public static void show(@NonNull Context ctx, @NonNull String previewText,
                            @NonNull String currentFontId, @NonNull Callback callback) {
        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        final int[] activeTab = {0};
        final FontManager.FontItem[] chosen = {null};
        String sample = (previewText == null || previewText.trim().isEmpty())
                ? "Designova Studio • বাংলা" : previewText.trim();

        int pad = dp(ctx, 18);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_card_rounded);
        root.setPadding(pad, pad, pad, pad);

        // Live preview header card
        TextView tvPreview = new TextView(ctx);
        tvPreview.setText(sample);
        tvPreview.setMaxLines(2);
        tvPreview.setGravity(Gravity.CENTER);
        tvPreview.setTextSize(20);
        tvPreview.setPadding(dp(ctx, 12), dp(ctx, 14), dp(ctx, 12), dp(ctx, 14));
        tvPreview.setBackgroundResource(R.drawable.bg_shape_cell);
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
        tabRow.addView(tFonts, new LinearLayout.LayoutParams(0, dp(ctx, 38), 1f));
        tabRow.addView(tMy, new LinearLayout.LayoutParams(0, dp(ctx, 38), 1f));
        tabRow.addView(tRecent, new LinearLayout.LayoutParams(0, dp(ctx, 38), 1f));
        root.addView(tabRow);

        // Import custom font button (shown in MY FONTS)
        TextView btnImport = new TextView(ctx);
        btnImport.setText("+ Import .TTF / .OTF Font");
        btnImport.setGravity(Gravity.CENTER);
        btnImport.setTextSize(12);
        btnImport.setTypeface(null, Typeface.BOLD);
        btnImport.setBackgroundResource(R.drawable.bg_pill_accent_soft);
        btnImport.setTextColor(ContextCompat.getColor(ctx, R.color.accent_primary));
        LinearLayout.LayoutParams impLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 42));
        impLp.topMargin = dp(ctx, 10);
        btnImport.setLayoutParams(impLp);
        btnImport.setOnClickListener(v -> {
            dialog.dismiss();
            callback.onRequestImportFont();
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
            styleTab(ctx, tFonts, activeTab[0] == 0);
            styleTab(ctx, tMy, activeTab[0] == 1);
            styleTab(ctx, tRecent, activeTab[0] == 2);
            btnImport.setVisibility(activeTab[0] == 1 ? View.VISIBLE : View.GONE);

            list.removeAllViews();
            List<FontManager.FontItem> items;
            if (activeTab[0] == 0) items = FontManager.getBuiltinFonts();
            else if (activeTab[0] == 1) items = FontManager.getMyFonts(ctx);
            else items = FontManager.getRecentFonts(ctx);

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
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
                row.setBackgroundResource(item.id.equals(activeId)
                        ? R.drawable.bg_card_selected : R.drawable.bg_menu_row_ripple);

                TextView label = new TextView(ctx);
                label.setText(item.name);
                label.setTextSize(16);
                label.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
                label.setTypeface(FontManager.resolveTypeface(ctx, item.id, item.customPath, false, false));
                row.addView(label);

                TextView sub = new TextView(ctx);
                sub.setText(item.sample);
                sub.setTextSize(11);
                sub.setTextColor(ContextCompat.getColor(ctx, R.color.text_tertiary));
                row.addView(sub);

                row.setOnClickListener(v -> {
                    chosen[0] = item;
                    tvPreview.setTypeface(FontManager.resolveTypeface(ctx, item.id, item.customPath, true, false));
                    PrefsStore.addRecentFont(ctx, item.id);
                    dialog.dismiss();
                    callback.onFontSelected(item);
                });
                list.addView(row);
            }
        };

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
        btnCancel.setBackgroundResource(R.drawable.bg_pill_subtle);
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
        dialog.show();
    }

    private static TextView makeTab(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(11.5f);
        tv.setTypeface(null, Typeface.BOLD);
        return tv;
    }

    private static void styleTab(Context ctx, TextView tv, boolean active) {
        tv.setBackgroundResource(active ? R.drawable.bg_pill_accent_soft : R.drawable.bg_pill_subtle);
        tv.setTextColor(ContextCompat.getColor(ctx, active ? R.color.accent_primary : R.color.text_secondary));
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
