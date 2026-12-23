package com.design.nova.studio.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.design.nova.studio.R;
import com.design.nova.studio.export.ExportManager;
import com.design.nova.studio.utils.AppThemeManager;

/**
 * Refined Designova Export dialog supporting PNG (optional transparent bg), JPG (quality slider),
 * and PDF export, plus Quality/Dimensions presets: Default, Custom, Low, Medium, High, Very High, Ultra HD.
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
        final boolean[] transparentBg = {true};
        final int[] outDims = {docW, docH};

        final String[] dimLabels = {
                "Default (1×)",
                "Custom",
                "Low (0.5×)",
                "Medium (0.75×)",
                "High (1.5×)",
                "Very High (2×)",
                "Ultra HD (3×)"
        };
        final float[] dimScales = {1.0f, -1f, 0.5f, 0.75f, 1.5f, 2.0f, 3.0f};

        int pad = dp(ctx, 18);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_card_rounded);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(ctx);
        title.setText(defaultShare ? "Share Design" : "Export Image");
        title.setTextSize(17.5f);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        root.addView(title);

        // Format Selector: PNG | JPG | PDF
        root.addView(label(ctx, "Format"));
        LinearLayout fmtRow = new LinearLayout(ctx);
        fmtRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView btnPng = tab(ctx, "PNG");
        TextView btnJpg = tab(ctx, "JPG");
        TextView btnPdf = tab(ctx, "PDF");
        LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(0, dp(ctx, 38), 1f);
        fLp.rightMargin = dp(ctx, 6);
        fmtRow.addView(btnPng, new LinearLayout.LayoutParams(fLp));
        fmtRow.addView(btnJpg, new LinearLayout.LayoutParams(fLp));
        fmtRow.addView(btnPdf, new LinearLayout.LayoutParams(0, dp(ctx, 38), 1f));
        root.addView(fmtRow);

        // Background mode selector (PNG only)
        TextView lblBg = label(ctx, "Background");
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

        // Quality slider (JPG only)
        TextView lblQual = label(ctx, "JPEG Quality: 95%");
        SeekBar seekQual = new SeekBar(ctx);
        seekQual.setMax(90);
        seekQual.setProgress(85);
        seekQual.setProgressTintList(ColorStateList.valueOf(theme.accent));
        seekQual.setThumbTintList(ColorStateList.valueOf(theme.accent));
        root.addView(lblQual);
        root.addView(seekQual);

        // Dimensions / Quality Tier Dropdown
        TextView lblDimHeader = label(ctx, "Dimensions / Quality");
        root.addView(lblDimHeader);
        Spinner dimSpinner = new Spinner(ctx);
        dimSpinner.setMinimumHeight(dp(ctx, 44));
        dimSpinner.setBackground(AppThemeManager.createRoundedPill(
                theme.surfaceWorkspace, theme.divider, dp(ctx, 12), dp(ctx, 1)));
        dimSpinner.setPadding(dp(ctx, 12), 0, dp(ctx, 12), 0);
        ArrayAdapter<String> dimAdapter = new ArrayAdapter<>(
                ctx, android.R.layout.simple_spinner_dropdown_item, dimLabels);
        dimSpinner.setAdapter(dimAdapter);
        root.addView(dimSpinner);

        // Custom Width / Height inputs (shown only when Custom selected)
        LinearLayout customRow = new LinearLayout(ctx);
        customRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams crLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        crLp.topMargin = dp(ctx, 8);
        customRow.setLayoutParams(crLp);
        customRow.setVisibility(View.GONE);

        EditText etW = numInput(ctx, String.valueOf(docW), "Width", theme);
        EditText etH = numInput(ctx, String.valueOf(docH), "Height", theme);
        LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(0, dp(ctx, 42), 1f);
        wLp.rightMargin = dp(ctx, 8);
        customRow.addView(etW, wLp);
        customRow.addView(etH, new LinearLayout.LayoutParams(0, dp(ctx, 42), 1f));
        root.addView(customRow);

        // Output size readout badge
        TextView txtOutSize = new TextView(ctx);
        txtOutSize.setTextSize(12);
        txtOutSize.setTypeface(null, Typeface.BOLD);
        txtOutSize.setTextColor(theme.accent);
        txtOutSize.setGravity(Gravity.CENTER);
        txtOutSize.setBackground(AppThemeManager.createRoundedPill(theme.accentSoft, theme.accent, dp(ctx, 10), 0));
        txtOutSize.setPadding(dp(ctx, 12), dp(ctx, 7), dp(ctx, 12), dp(ctx, 7));
        LinearLayout.LayoutParams osLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        osLp.topMargin = dp(ctx, 10);
        root.addView(txtOutSize, osLp);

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
                defaultShare ? theme.accent : theme.surfaceWorkspace,
                defaultShare ? theme.accent : theme.divider, dp(ctx, 12), defaultShare ? 0 : dp(ctx, 1)));
        btnShare.setTextColor(defaultShare ? Color.WHITE : ContextCompat.getColor(ctx, R.color.text_primary));

        TextView btnSave = new TextView(ctx);
        btnSave.setText("Save to Gallery");
        btnSave.setGravity(Gravity.CENTER);
        btnSave.setTextSize(13);
        btnSave.setTypeface(null, Typeface.BOLD);
        btnSave.setBackground(AppThemeManager.createRoundedPill(
                !defaultShare ? theme.accent : theme.accentSoft,
                theme.accent, dp(ctx, 12), 0));
        btnSave.setTextColor(!defaultShare ? Color.WHITE : theme.accent);

        actions.addView(btnShare, new LinearLayout.LayoutParams(0, dp(ctx, 44), 1f));
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(0, dp(ctx, 44), 1.45f);
        saveLp.leftMargin = dp(ctx, 8);
        actions.addView(btnSave, saveLp);
        root.addView(actions);

        Runnable refresh = () -> {
            boolean isPng = format[0] == ExportManager.FORMAT_PNG;
            boolean isJpg = format[0] == ExportManager.FORMAT_JPEG;
            boolean isPdf = format[0] == ExportManager.FORMAT_PDF;
            styleTab(ctx, btnPng, isPng, theme);
            styleTab(ctx, btnJpg, isJpg, theme);
            styleTab(ctx, btnPdf, isPdf, theme);

            lblBg.setVisibility(isPng ? View.VISIBLE : View.GONE);
            bgRow.setVisibility(isPng ? View.VISIBLE : View.GONE);
            styleTab(ctx, btnBgTrans, transparentBg[0], theme);
            styleTab(ctx, btnBgWhite, !transparentBg[0], theme);

            lblQual.setVisibility(isJpg ? View.VISIBLE : View.GONE);
            seekQual.setVisibility(isJpg ? View.VISIBLE : View.GONE);
            lblQual.setText("JPEG Quality: " + quality[0] + "%");

            int selIdx = dimSpinner.getSelectedItemPosition();
            float s = (selIdx >= 0 && selIdx < dimScales.length) ? dimScales[selIdx] : 1.0f;
            boolean isCustom = s < 0f;
            customRow.setVisibility(isCustom ? View.VISIBLE : View.GONE);
            if (isCustom) {
                outDims[0] = clampDim(parseDim(etW.getText().toString(), docW));
                outDims[1] = clampDim(parseDim(etH.getText().toString(), docH));
            } else {
                outDims[0] = clampDim(Math.round(docW * s));
                outDims[1] = clampDim(Math.round(docH * s));
                // Keep exact aspect ratio when clamping ultra-large outputs
                float maxSide = Math.max(docW * s, docH * s);
                if (maxSide > 4096f) {
                    float fit = 4096f / maxSide;
                    outDims[0] = clampDim(Math.round(docW * s * fit));
                    outDims[1] = clampDim(Math.round(docH * s * fit));
                }
            }

            String fmtName = isPdf ? "PDF" : (isPng ? "PNG" : "JPG");
            txtOutSize.setText("Output: " + outDims[0] + " × " + outDims[1] + " px  •  " + fmtName);
            btnSave.setText(isPdf ? "Save PDF" : "Save to Gallery");
        };

        btnPng.setOnClickListener(v -> { format[0] = ExportManager.FORMAT_PNG; refresh.run(); });
        btnJpg.setOnClickListener(v -> { format[0] = ExportManager.FORMAT_JPEG; refresh.run(); });
        btnPdf.setOnClickListener(v -> { format[0] = ExportManager.FORMAT_PDF; refresh.run(); });
        btnBgTrans.setOnClickListener(v -> { transparentBg[0] = true; refresh.run(); });
        btnBgWhite.setOnClickListener(v -> { transparentBg[0] = false; refresh.run(); });

        dimSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                refresh.run();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { refresh.run(); }
        };
        etW.addTextChangedListener(watcher);
        etH.addTextChangedListener(watcher);

        seekQual.setOnSeekBarChangeListener(new ColorPickerDialog.SimpleSeek(p -> {
            quality[0] = 10 + p;
            refresh.run();
        }));

        btnShare.setOnClickListener(v -> {
            refresh.run();
            dialog.dismiss();
            callback.onExport(format[0], quality[0], outDims[0], outDims[1], true, transparentBg[0]);
        });
        btnSave.setOnClickListener(v -> {
            refresh.run();
            dialog.dismiss();
            callback.onExport(format[0], quality[0], outDims[0], outDims[1], false, transparentBg[0]);
        });

        refresh.run();

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int targetW = Math.min(dp(ctx, 430),
                    Math.round(ctx.getResources().getDisplayMetrics().widthPixels * 0.92f));
            w.setLayout(targetW, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private static EditText numInput(Context ctx, String initial, String hint, AppThemeManager.StudioTheme theme) {
        EditText et = new EditText(ctx);
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setText(initial);
        et.setHint(hint);
        et.setTextSize(13.5f);
        et.setGravity(Gravity.CENTER);
        et.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        et.setBackground(AppThemeManager.createRoundedPill(
                theme.surfaceWorkspace, theme.divider, dp(ctx, 10), dp(ctx, 1)));
        return et;
    }

    private static int parseDim(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static int clampDim(int v) {
        return Math.max(100, Math.min(4096, v));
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
        tv.setTextSize(12f);
        tv.setTypeface(null, Typeface.BOLD);
        return tv;
    }

    private static void styleTab(Context ctx, TextView tv, boolean active, AppThemeManager.StudioTheme theme) {
        tv.setBackground(AppThemeManager.createRoundedPill(
                active ? theme.accentSoft : theme.surfaceWorkspace,
                active ? theme.accent : theme.divider, dp(ctx, 10), active ? dp(ctx, 1) : dp(ctx, 1)));
        tv.setTextColor(active ? theme.accent : ContextCompat.getColor(ctx, R.color.text_secondary));
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
