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
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;

import com.design.nova.studio.R;
import com.design.nova.studio.models.LayerModel;
import com.design.nova.studio.utils.AppThemeManager;

/**
 * Compact bottom-docked Relative Size studio matching Designova's light pastel theme.
 * One-tap scaling relative to canvas width/height with Maintain Ratio lock toggle,
 * precision -/+ steppers, quick presets (50%, 75%, Full, Reset), and live canvas preview.
 */
public final class RelativeSizeDialog {

    private RelativeSizeDialog() {
    }

    public static void show(@NonNull Context ctx, @NonNull LayerModel layer,
                            int canvasW, int canvasH,
                            @NonNull Runnable onLiveChange,
                            @NonNull Runnable onCommit,
                            @NonNull Runnable onResetRestore) {
        AppThemeManager.StudioTheme theme = AppThemeManager.getCurrent(ctx);

        final float origW = Math.max(1f, layer.width * Math.abs(layer.scaleX));
        final float origH = Math.max(1f, layer.height * Math.abs(layer.scaleY));
        final float aspect = origW / Math.max(1f, origH);
        final int safeDocW = Math.max(100, canvasW);
        final int safeDocH = Math.max(100, canvasH);

        final boolean[] maintainRatio = {true};
        final int[] pctW = {clampPct(Math.round((origW / safeDocW) * 100f))};
        final int[] pctH = {clampPct(Math.round((origH / safeDocH) * 100f))};
        final boolean[] resetPressed = {false};

        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(ctx, 16), dp(ctx, 14), dp(ctx, 16), dp(ctx, 14));
        root.setBackground(AppThemeManager.createRoundedPill(
                theme.surfacePrimary, theme.divider, dp(ctx, 20), dp(ctx, 1)));

        // Header Row: Title + Maintain Ratio toggle
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(ctx);
        title.setText("Relative Size");
        title.setTextSize(15.5f);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView ratioLbl = new TextView(ctx);
        ratioLbl.setText("Keep Ratio");
        ratioLbl.setTextSize(12);
        ratioLbl.setTypeface(null, Typeface.BOLD);
        ratioLbl.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        LinearLayout.LayoutParams rlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlLp.rightMargin = dp(ctx, 6);
        header.addView(ratioLbl, rlLp);

        SwitchCompat ratioSwitch = new SwitchCompat(ctx);
        ratioSwitch.setChecked(true);
        ratioSwitch.setContentDescription("Maintain aspect ratio");
        header.addView(ratioSwitch);
        root.addView(header);

        // Quick Preset Chips: 50% | 75% | Full 100% | Reset
        LinearLayout presetRow = new LinearLayout(ctx);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 36));
        prLp.topMargin = dp(ctx, 10);
        presetRow.setLayoutParams(prLp);

        TextView p50 = presetPill(ctx, "50%", false, theme);
        TextView p75 = presetPill(ctx, "75%", false, theme);
        TextView p100 = presetPill(ctx, "Full 100%", true, theme);
        TextView pReset = presetPill(ctx, "Reset", false, theme);
        LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        cellLp.rightMargin = dp(ctx, 6);
        presetRow.addView(p50, new LinearLayout.LayoutParams(cellLp));
        presetRow.addView(p75, new LinearLayout.LayoutParams(cellLp));
        LinearLayout.LayoutParams fullLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.25f);
        fullLp.rightMargin = dp(ctx, 6);
        presetRow.addView(p100, fullLp);
        presetRow.addView(pReset, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        root.addView(presetRow);

        // Width Slider Section
        LinearLayout wLabelRow = new LinearLayout(ctx);
        wLabelRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams wlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wlLp.topMargin = dp(ctx, 12);
        wLabelRow.setLayoutParams(wlLp);
        TextView wTitle = new TextView(ctx);
        wTitle.setText("Width");
        wTitle.setTextSize(12.5f);
        wTitle.setTypeface(null, Typeface.BOLD);
        wTitle.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        wLabelRow.addView(wTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView wVal = new TextView(ctx);
        wVal.setTextSize(12.5f);
        wVal.setTypeface(null, Typeface.BOLD);
        wVal.setTextColor(theme.accent);
        wLabelRow.addView(wVal);
        root.addView(wLabelRow);

        LinearLayout wSliderRow = new LinearLayout(ctx);
        wSliderRow.setOrientation(LinearLayout.HORIZONTAL);
        wSliderRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView wMinus = stepBtn(ctx, "−", theme);
        SeekBar wSeek = new SeekBar(ctx);
        wSeek.setMax(190); // 10..200
        wSeek.setProgressTintList(ColorStateList.valueOf(theme.accent));
        wSeek.setThumbTintList(ColorStateList.valueOf(theme.accent));
        TextView wPlus = stepBtn(ctx, "+", theme);
        wSliderRow.addView(wMinus, new LinearLayout.LayoutParams(dp(ctx, 38), dp(ctx, 38)));
        wSliderRow.addView(wSeek, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        wSliderRow.addView(wPlus, new LinearLayout.LayoutParams(dp(ctx, 38), dp(ctx, 38)));
        root.addView(wSliderRow);

        // Height Label (always shows height % readout; slider shown when Keep Ratio is OFF)
        LinearLayout hLabelRow = new LinearLayout(ctx);
        hLabelRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams hlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlLp.topMargin = dp(ctx, 8);
        hLabelRow.setLayoutParams(hlLp);
        TextView hTitle = new TextView(ctx);
        hTitle.setText("Height");
        hTitle.setTextSize(12.5f);
        hTitle.setTypeface(null, Typeface.BOLD);
        hTitle.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        hLabelRow.addView(hTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView hVal = new TextView(ctx);
        hVal.setTextSize(12.5f);
        hVal.setTypeface(null, Typeface.BOLD);
        hVal.setTextColor(theme.accent);
        hLabelRow.addView(hVal);
        root.addView(hLabelRow);

        LinearLayout hSliderRow = new LinearLayout(ctx);
        hSliderRow.setOrientation(LinearLayout.HORIZONTAL);
        hSliderRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView hMinus = stepBtn(ctx, "−", theme);
        SeekBar hSeek = new SeekBar(ctx);
        hSeek.setMax(190); // 10..200
        hSeek.setProgressTintList(ColorStateList.valueOf(theme.accent));
        hSeek.setThumbTintList(ColorStateList.valueOf(theme.accent));
        TextView hPlus = stepBtn(ctx, "+", theme);
        hSliderRow.addView(hMinus, new LinearLayout.LayoutParams(dp(ctx, 38), dp(ctx, 38)));
        hSliderRow.addView(hSeek, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hSliderRow.addView(hPlus, new LinearLayout.LayoutParams(dp(ctx, 38), dp(ctx, 38)));
        root.addView(hSliderRow);

        // Done button
        TextView doneBtn = new TextView(ctx);
        doneBtn.setText("Done");
        doneBtn.setTextSize(13.5f);
        doneBtn.setTypeface(null, Typeface.BOLD);
        doneBtn.setGravity(Gravity.CENTER);
        doneBtn.setTextColor(Color.WHITE);
        doneBtn.setBackground(AppThemeManager.createRoundedPill(theme.accent, theme.accent, dp(ctx, 12), 0));
        LinearLayout.LayoutParams dbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 42));
        dbLp.topMargin = dp(ctx, 12);
        doneBtn.setLayoutParams(dbLp);
        root.addView(doneBtn);

        final boolean[] suppress = {false};

        Runnable applyToLayer = () -> {
            float newW = Math.max(24f, safeDocW * (pctW[0] / 100f));
            float newH;
            if (maintainRatio[0]) {
                newH = Math.max(24f, newW / Math.max(0.05f, aspect));
                pctH[0] = clampPct(Math.round((newH / safeDocH) * 100f));
            } else {
                newH = Math.max(24f, safeDocH * (pctH[0] / 100f));
            }
            float signX = layer.scaleX < 0 ? -1f : 1f;
            float signY = layer.scaleY < 0 ? -1f : 1f;
            layer.width = newW;
            layer.height = newH;
            layer.scaleX = signX;
            layer.scaleY = signY;

            suppress[0] = true;
            wVal.setText(pctW[0] + "% (" + Math.round(newW) + " px)");
            hVal.setText(pctH[0] + "% (" + Math.round(newH) + " px)");
            wSeek.setProgress(pctW[0] - 10);
            hSeek.setProgress(pctH[0] - 10);
            hSliderRow.setVisibility(maintainRatio[0] ? View.GONE : View.VISIBLE);
            suppress[0] = false;
            onLiveChange.run();
        };

        ratioSwitch.setOnCheckedChangeListener((btn, checked) -> {
            maintainRatio[0] = checked;
            if (checked) {
                float curW = Math.max(24f, safeDocW * (pctW[0] / 100f));
                pctH[0] = clampPct(Math.round((curW / Math.max(0.05f, aspect)) / safeDocH * 100f));
            }
            applyToLayer.run();
        });

        wSeek.setOnSeekBarChangeListener(new ColorPickerDialog.SimpleSeek(p -> {
            if (suppress[0]) return;
            pctW[0] = 10 + p;
            applyToLayer.run();
        }));
        hSeek.setOnSeekBarChangeListener(new ColorPickerDialog.SimpleSeek(p -> {
            if (suppress[0]) return;
            pctH[0] = 10 + p;
            applyToLayer.run();
        }));

        wMinus.setOnClickListener(v -> { pctW[0] = clampPct(pctW[0] - 2); applyToLayer.run(); });
        wPlus.setOnClickListener(v -> { pctW[0] = clampPct(pctW[0] + 2); applyToLayer.run(); });
        hMinus.setOnClickListener(v -> { pctH[0] = clampPct(pctH[0] - 2); applyToLayer.run(); });
        hPlus.setOnClickListener(v -> { pctH[0] = clampPct(pctH[0] + 2); applyToLayer.run(); });

        p50.setOnClickListener(v -> { pctW[0] = 50; if (!maintainRatio[0]) pctH[0] = 50; applyToLayer.run(); });
        p75.setOnClickListener(v -> { pctW[0] = 75; if (!maintainRatio[0]) pctH[0] = 75; applyToLayer.run(); });
        p100.setOnClickListener(v -> { pctW[0] = 100; if (!maintainRatio[0]) pctH[0] = 100; applyToLayer.run(); });

        pReset.setOnClickListener(v -> {
            resetPressed[0] = true;
            dialog.dismiss();
            onResetRestore.run();
        });
        doneBtn.setOnClickListener(v -> dialog.dismiss());

        dialog.setOnDismissListener(d -> {
            if (!resetPressed[0]) {
                onLiveChange.run();
                onCommit.run();
            }
        });

        // Initial display sync without mutating layer unnecessarily
        suppress[0] = true;
        wVal.setText(pctW[0] + "% (" + Math.round(origW) + " px)");
        hVal.setText(pctH[0] + "% (" + Math.round(origH) + " px)");
        wSeek.setProgress(pctW[0] - 10);
        hSeek.setProgress(pctH[0] - 10);
        hSliderRow.setVisibility(View.GONE);
        suppress[0] = false;

        dialog.setContentView(root);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM);
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            int width = Math.min(dp(ctx, 460),
                    Math.round(ctx.getResources().getDisplayMetrics().widthPixels * 0.96f));
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.width = width;
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            lp.y = dp(ctx, 10);
            w.setAttributes(lp);
        }
        dialog.show();
    }

    private static int clampPct(int v) {
        return Math.max(10, Math.min(200, v));
    }

    private static TextView presetPill(Context ctx, String text, boolean accent, AppThemeManager.StudioTheme theme) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(11.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(accent ? theme.accent : ContextCompat.getColor(ctx, R.color.text_primary));
        tv.setBackground(AppThemeManager.createRoundedPill(
                accent ? theme.accentSoft : theme.surfaceWorkspace,
                accent ? theme.accent : theme.divider, dp(ctx, 10), accent ? 0 : dp(ctx, 1)));
        return tv;
    }

    private static TextView stepBtn(Context ctx, String label, AppThemeManager.StudioTheme theme) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextSize(17);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        tv.setBackground(AppThemeManager.createRoundedPill(
                theme.surfaceWorkspace, theme.divider, dp(ctx, 10), dp(ctx, 1)));
        return tv;
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
