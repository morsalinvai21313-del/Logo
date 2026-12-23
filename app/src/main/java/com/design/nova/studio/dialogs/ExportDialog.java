package com.design.nova.studio.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.design.nova.studio.R;
import com.design.nova.studio.export.ExportManager;
import com.design.nova.studio.utils.AppThemeManager;

/**
 * White Studio Export dialog for PNG (transparent by default) / JPEG (with quality slider),
 * optional Transparent vs White background choice, resolution scaling presets, Save & Share.
 */
public final class ExportDialog {

    public interface Callback {
        void onExport(int format, int quality, int width, int height, boolean share, boolean transparentBg);
    }

    private ExportDialog() {
    }

    public static void show(@NonNull Context ctx, int docW, int docH, boolean defaultShare,
                            @NonNull Callback callback) {
        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        AppThemeManager.StudioTheme theme = AppThemeManager.getCurrent(ctx);

        final int[] format = {ExportManager.FORMAT_PNG};
        final int[] quality = {95};
        final float[] scale = {1.0f};
        final boolean[] transparentBg = {true}; // Default transparent on PNG save

        int pad = dp(ctx, 18);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_card_rounded);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(ctx);
        title.setText(defaultShare ? "Share Image" : "Export Image");
        title.setTextSize(17);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        root.addView(title);

        // Format selector
        root.addView(label(ctx, "Format"));
        LinearLayout fmtRow = new LinearLayout(ctx);
        fmtRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView btnPng = tab(ctx, "PNG (Default)");
        TextView btnJpg = tab(ctx, "JPG (Compact)");
        fmtRow.addView(btnPng, new LinearLayout.LayoutParams(0, dp(ctx, 38), 1f));
        LinearLayout.LayoutParams jpgLp = new LinearLayout.LayoutParams(0, dp(ctx, 38), 1f);
        jpgLp.leftMargin = dp(ctx, 8);
        fmtRow.addView(btnJpg, jpgLp);
        root.addView(fmtRow);

        // Background mode selector (PNG only — Transparent by default)
        TextView lblBg = label(ctx, "Background (when default canvas)");
        root.addView(lblBg);
        LinearLayout bgRow = new LinearLayout(ctx);
        bgRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView btnBgTrans = tab(ctx, "Transparent");
        TextView btnBgWhite = tab(ctx, "White Fill");
        bgRow.addView(btnBgTrans, new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f));
        LinearLayout.LayoutParams bwLp = new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f);
        bwLp.leftMargin = dp(ctx, 8);
        bgRow.addView(btnBgWhite, bwLp);
        root.addView(bgRow);

        // Quality slider (for JPG)
        TextView lblQual = label(ctx, "Quality: 95%");
        SeekBar seekQual = new SeekBar(ctx);
        seekQual.setMax(90);
        seekQual.setProgress(85);
        seekQual.setProgressTintList(ColorStateList.valueOf(theme.accent));
        seekQual.setThumbTintList(ColorStateList.valueOf(theme.accent));
        root.addView(lblQual);
        root.addView(seekQual);

        // Resolution selector
        TextView lblRes = label(ctx, "Resolution: " + docW + " × " + docH + " px");
        root.addView(lblRes);
        LinearLayout resRow = new LinearLayout(ctx);
        resRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView r1 = tab(ctx, "1x");
        TextView r15 = tab(ctx, "1.5x");
        TextView r2 = tab(ctx, "2x");
        TextView rHD = tab(ctx, "HD");
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f);
        rLp.rightMargin = dp(ctx, 4);
        LinearLayout.LayoutParams rLpEnd = new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f);
        resRow.addView(r1, rLp);
        resRow.addView(r15, new LinearLayout.LayoutParams(rLp));
        resRow.addView(r2, new LinearLayout.LayoutParams(rLp));
        resRow.addView(rHD, rLpEnd);
        root.addView(resRow);

        final int[] outDims = {docW, docH};
        Runnable refresh = () -> {
            boolean isPng = format[0] == ExportManager.FORMAT_PNG;
            styleTab(ctx, btnPng, isPng, theme);
            styleTab(ctx, btnJpg, !isPng, theme);
            lblBg.setVisibility(isPng ? View.VISIBLE : View.GONE);
            bgRow.setVisibility(isPng ? View.VISIBLE : View.GONE);
            styleTab(ctx, btnBgTrans, transparentBg[0], theme);
            styleTab(ctx, btnBgWhite, !transparentBg[0], theme);

            lblQual.setVisibility(!isPng ? View.VISIBLE : View.GONE);
            seekQual.setVisibility(!isPng ? View.VISIBLE : View.GONE);
            lblQual.setText("Quality: " + quality[0] + "%");

            styleTab(ctx, r1, Math.abs(scale[0] - 1.0f) < 0.01f, theme);
            styleTab(ctx, r15, Math.abs(scale[0] - 1.5f) < 0.01f, theme);
            styleTab(ctx, r2, Math.abs(scale[0] - 2.0f) < 0.01f, theme);
            styleTab(ctx, rHD, scale[0] < 0f, theme);
            if (scale[0] > 0f) {
                outDims[0] = Math.min(4096, Math.round(docW * scale[0]));
                outDims[1] = Math.min(4096, Math.round(docH * scale[0]));
            } else {
                float hdRatio = 1920f / Math.max(docW, docH);
                outDims[0] = Math.round(docW * hdRatio);
                outDims[1] = Math.round(docH * hdRatio);
            }
            lblRes.setText("Resolution: " + outDims[0] + " × " + outDims[1] + " px");
        };

        btnPng.setOnClickListener(v -> { format[0] = ExportManager.FORMAT_PNG; refresh.run(); });
        btnJpg.setOnClickListener(v -> { format[0] = ExportManager.FORMAT_JPEG; refresh.run(); });
        btnBgTrans.setOnClickListener(v -> { transparentBg[0] = true; refresh.run(); });
        btnBgWhite.setOnClickListener(v -> { transparentBg[0] = false; refresh.run(); });
        r1.setOnClickListener(v -> { scale[0] = 1.0f; refresh.run(); });
        r15.setOnClickListener(v -> { scale[0] = 1.5f; refresh.run(); });
        r2.setOnClickListener(v -> { scale[0] = 2.0f; refresh.run(); });
        rHD.setOnClickListener(v -> { scale[0] = -1f; refresh.run(); });
        seekQual.setOnSeekBarChangeListener(new ColorPickerDialog.SimpleSeek(p -> {
            quality[0] = 10 + p;
            refresh.run();
        }));
        refresh.run();

        // Action Buttons
        LinearLayout actions = new LinearLayout(ctx);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actLp.topMargin = dp(ctx, 16);
        actions.setLayoutParams(actLp);

        TextView btnShare = new TextView(ctx);
        btnShare.setText("Share");
        btnShare.setGravity(Gravity.CENTER);
        btnShare.setTextSize(13);
        btnShare.setTypeface(null, Typeface.BOLD);
        btnShare.setBackground(AppThemeManager.createRoundedPill(
                defaultShare ? theme.accent : 0xFFF3F5F8,
                defaultShare ? theme.accent : 0xFFE5E8EE, dp(ctx, 12), defaultShare ? 0 : dp(ctx, 1)));
        btnShare.setTextColor(defaultShare ? Color.WHITE : ContextCompat.getColor(ctx, R.color.text_primary));
        btnShare.setOnClickListener(v -> {
            dialog.dismiss();
            callback.onExport(format[0], quality[0], outDims[0], outDims[1], true, transparentBg[0]);
        });

        TextView btnSave = new TextView(ctx);
        btnSave.setText("Save to Gallery");
        btnSave.setGravity(Gravity.CENTER);
        btnSave.setTextSize(13);
        btnSave.setTypeface(null, Typeface.BOLD);
        btnSave.setBackground(AppThemeManager.createRoundedPill(
                !defaultShare ? theme.accent : theme.accentSoft,
                theme.accent, dp(ctx, 12), 0));
        btnSave.setTextColor(!defaultShare ? Color.WHITE : theme.accent);
        btnSave.setOnClickListener(v -> {
            dialog.dismiss();
            callback.onExport(format[0], quality[0], outDims[0], outDims[1], false, transparentBg[0]);
        });

        actions.addView(btnShare, new LinearLayout.LayoutParams(0, dp(ctx, 44), 1f));
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(0, dp(ctx, 44), 1.4f);
        saveLp.leftMargin = dp(ctx, 8);
        actions.addView(btnSave, saveLp);
        root.addView(actions);

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int targetW = Math.min(dp(ctx, 420),
                    Math.round(ctx.getResources().getDisplayMetrics().widthPixels * 0.90f));
            w.setLayout(targetW, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private static TextView label(Context ctx, String t) {
        TextView tv = new TextView(ctx);
        tv.setText(t);
        tv.setTextSize(11.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 10);
        lp.bottomMargin = dp(ctx, 4);
        tv.setLayoutParams(lp);
        return tv;
    }

    private static TextView tab(Context ctx, String t) {
        TextView tv = new TextView(ctx);
        tv.setText(t);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(11.5f);
        tv.setTypeface(null, Typeface.BOLD);
        return tv;
    }

    private static void styleTab(Context ctx, TextView tv, boolean active, AppThemeManager.StudioTheme theme) {
        tv.setBackground(AppThemeManager.createRoundedPill(
                active ? theme.accentSoft : 0xFFF3F5F8,
                active ? theme.accent : 0xFFE5E8EE, dp(ctx, 10), active ? 0 : dp(ctx, 1)));
        tv.setTextColor(active ? theme.accent : ContextCompat.getColor(ctx, R.color.text_secondary));
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
