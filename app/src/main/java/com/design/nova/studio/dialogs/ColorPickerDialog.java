package com.design.nova.studio.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.design.nova.studio.R;
import com.design.nova.studio.models.ColorSpec;
import com.design.nova.studio.utils.AppThemeManager;
import com.design.nova.studio.utils.PrefsStore;

import java.util.List;
import java.util.Locale;

/**
 * Compact bottom-docked Designova Studio Color & Gradient Picker with zero dim scrim
 * so the real canvas above stays bright and unobstructed while choosing colors.
 * Includes deep/dark, normal/vivid, pastel, and neutral swatches plus -/+ precision steppers.
 */
public final class ColorPickerDialog {

    public interface Callback {
        void onColorPicked(@NonNull ColorSpec spec);
    }

    private static final int[] PRESET_COLORS = {
            // Neutrals
            0xFF000000, 0xFF181C24, 0xFF334155, 0xFF64748B, 0xFFCBD5E1, 0xFFFFFFFF,
            // Deep / Dark rich tones
            0xFF0F172A, 0xFF0F2C59, 0xFF1E3A8A, 0xFF134E4A, 0xFF064E3B, 0xFF14532D,
            0xFF4C1D95, 0xFF581C87, 0xFF701A75, 0xFF7F1D1D, 0xFF881337, 0xFF78350F,
            // Normal / Vivid tones
            0xFF2563EB, 0xFF0EA5E9, 0xFF0D9488, 0xFF16A34A, 0xFF7C3AED, 0xFFD946EF,
            0xFFE11D48, 0xFFDC2626, 0xFFEA580C, 0xFFD97706, 0xFFFACC15, 0xFF84CC16,
            // Soft Pastels
            0xFFDBEAFE, 0xFFCCFBF1, 0xFFFCE7F3, 0xFFFEF3C7, 0xFFEDE9FE, 0xFFE2E8F0
    };

    private ColorPickerDialog() {
    }

    public static void show(@NonNull Context ctx, @NonNull String title,
                            @NonNull ColorSpec initial, boolean allowGradient,
                            @NonNull Callback callback) {
        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        AppThemeManager.StudioTheme theme = AppThemeManager.getCurrent(ctx);
        ColorStateList accentList = ColorStateList.valueOf(theme.accent);

        ColorSpec spec = initial.copy();
        if (!allowGradient) spec.mode = ColorSpec.MODE_SOLID;

        final int[] activeStop = {0}; // 0 = solid/start, 1 = end
        final boolean[] updating = {false};

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(theme.surfacePrimary);
        float rad = dp(ctx, 20);
        bg.setCornerRadii(new float[]{rad, rad, rad, rad, 0, 0, 0, 0});
        bg.setStroke(dp(ctx, 1), theme.divider);
        root.setBackground(bg);
        root.setElevation(dp(ctx, 14));
        root.setPadding(dp(ctx, 14), dp(ctx, 10), dp(ctx, 14), dp(ctx, 12));

        // Compact Header: Title + Inline Slim Color Pill (no oversized preview block)
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextSize(15);
        tvTitle.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        tvTitle.setTypeface(null, Typeface.BOLD);
        header.addView(tvTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        View previewChip = new View(ctx);
        header.addView(previewChip, new LinearLayout.LayoutParams(dp(ctx, 64), dp(ctx, 22)));
        root.addView(header);

        // Mode tabs (Solid / Linear / Radial)
        LinearLayout modeRow = new LinearLayout(ctx);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams modeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        modeLp.topMargin = dp(ctx, 8);
        modeRow.setLayoutParams(modeLp);

        TextView tabSolid = makePillTab(ctx, "Solid");
        TextView tabLinear = makePillTab(ctx, "Linear");
        TextView tabRadial = makePillTab(ctx, "Radial");
        LinearLayout.LayoutParams tLp0 = new LinearLayout.LayoutParams(0, dp(ctx, 30), 1f);
        tLp0.rightMargin = dp(ctx, 4);
        LinearLayout.LayoutParams tLp1 = new LinearLayout.LayoutParams(0, dp(ctx, 30), 1f);
        tLp1.leftMargin = dp(ctx, 2);
        tLp1.rightMargin = dp(ctx, 2);
        LinearLayout.LayoutParams tLp2 = new LinearLayout.LayoutParams(0, dp(ctx, 30), 1f);
        tLp2.leftMargin = dp(ctx, 4);
        modeRow.addView(tabSolid, tLp0);
        modeRow.addView(tabLinear, tLp1);
        modeRow.addView(tabRadial, tLp2);
        if (allowGradient) root.addView(modeRow);

        // Gradient stop selector row
        LinearLayout gradControls = new LinearLayout(ctx);
        gradControls.setOrientation(LinearLayout.VERTICAL);
        LinearLayout stopRow = new LinearLayout(ctx);
        stopRow.setOrientation(LinearLayout.HORIZONTAL);
        stopRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stopLp.topMargin = dp(ctx, 6);
        stopRow.setLayoutParams(stopLp);

        TextView btnStop0 = makePillTab(ctx, "Color 1");
        TextView btnStop1 = makePillTab(ctx, "Color 2");
        TextView btnReverse = makePillTab(ctx, "Swap");
        LinearLayout.LayoutParams sLp0 = new LinearLayout.LayoutParams(0, dp(ctx, 28), 1f);
        sLp0.rightMargin = dp(ctx, 4);
        LinearLayout.LayoutParams sLp1 = new LinearLayout.LayoutParams(0, dp(ctx, 28), 1f);
        sLp1.leftMargin = dp(ctx, 2);
        sLp1.rightMargin = dp(ctx, 2);
        LinearLayout.LayoutParams sLp2 = new LinearLayout.LayoutParams(0, dp(ctx, 28), 0.9f);
        sLp2.leftMargin = dp(ctx, 4);
        stopRow.addView(btnStop0, sLp0);
        stopRow.addView(btnStop1, sLp1);
        stopRow.addView(btnReverse, sLp2);
        gradControls.addView(stopRow);

        SeekBar seekAngle = new SeekBar(ctx);
        seekAngle.setMax(360);
        seekAngle.setProgress(Math.round(spec.angleDeg));
        seekAngle.setProgressTintList(accentList);
        seekAngle.setThumbTintList(accentList);
        TextView tvAngle = new TextView(ctx);
        LinearLayout angleRow = makeCompactSliderRow(ctx, tvAngle, "Angle", seekAngle, 1, null);
        gradControls.addView(angleRow);
        root.addView(gradControls);

        // Quick Swatches (Recent + Deep/Vivid/Pastel) right near top for fast picking
        HorizontalScrollView hsvSwatches = new HorizontalScrollView(ctx);
        hsvSwatches.setHorizontalScrollBarEnabled(false);
        LinearLayout swatchRow = new LinearLayout(ctx);
        swatchRow.setOrientation(LinearLayout.HORIZONTAL);
        swatchRow.setPadding(0, dp(ctx, 8), 0, dp(ctx, 4));
        hsvSwatches.addView(swatchRow);
        root.addView(hsvSwatches);

        // HSV + Alpha sliders with compact -/+ steppers
        float[] hsv = new float[3];
        Color.colorToHSV(getActiveColor(spec, activeStop[0]), hsv);
        int initAlpha = Color.alpha(getActiveColor(spec, activeStop[0]));

        SeekBar seekHue = makeSeek(360, Math.round(hsv[0]), ctx, accentList);
        TextView tvHue = new TextView(ctx);
        SeekBar seekSat = makeSeek(100, Math.round(hsv[1] * 100f), ctx, accentList);
        TextView tvSat = new TextView(ctx);
        SeekBar seekVal = makeSeek(100, Math.round(hsv[2] * 100f), ctx, accentList);
        TextView tvVal = new TextView(ctx);
        SeekBar seekAlpha = makeSeek(255, initAlpha, ctx, accentList);
        TextView tvAlpha = new TextView(ctx);

        // HEX input row
        LinearLayout hexRow = new LinearLayout(ctx);
        hexRow.setOrientation(LinearLayout.HORIZONTAL);
        hexRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hexRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hexRowLp.topMargin = dp(ctx, 6);
        hexRow.setLayoutParams(hexRowLp);

        TextView hexLbl = new TextView(ctx);
        hexLbl.setText("HEX");
        hexLbl.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        hexLbl.setTextSize(11);
        hexLbl.setTypeface(null, Typeface.BOLD);
        hexRow.addView(hexLbl);

        EditText etHex = new EditText(ctx);
        etHex.setText(toHex(getActiveColor(spec, activeStop[0])));
        etHex.setSingleLine(true);
        etHex.setTextSize(12);
        etHex.setPadding(dp(ctx, 8), dp(ctx, 4), dp(ctx, 8), dp(ctx, 4));
        etHex.setBackground(AppThemeManager.createRoundedPill(0xFFF3F5F8, 0xFFE2E6EE, dp(ctx, 8), dp(ctx, 1)));
        etHex.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(0, dp(ctx, 32), 1f);
        etLp.leftMargin = dp(ctx, 8);
        etLp.rightMargin = dp(ctx, 8);
        etHex.setLayoutParams(etLp);
        hexRow.addView(etHex);

        TextView btnCancel = makeActionBtn(ctx, ctx.getString(R.string.action_cancel), false, theme);
        TextView btnApply = makeActionBtn(ctx, "Done", true, theme);
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 34));
        cancelLp.rightMargin = dp(ctx, 6);
        hexRow.addView(btnCancel, cancelLp);
        hexRow.addView(btnApply, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 34)));

        Runnable[] refreshHolder = new Runnable[1];
        Runnable applySliders = () -> {
            if (updating[0]) return;
            float[] nh = new float[]{seekHue.getProgress(), seekSat.getProgress() / 100f, seekVal.getProgress() / 100f};
            int c = Color.HSVToColor(seekAlpha.getProgress(), nh);
            setActiveColor(spec, activeStop[0], c);
            if (refreshHolder[0] != null) refreshHolder[0].run();
        };

        root.addView(makeCompactSliderRow(ctx, tvHue, "Hue", seekHue, 2, applySliders));
        root.addView(makeCompactSliderRow(ctx, tvSat, "Sat", seekSat, 2, applySliders));
        root.addView(makeCompactSliderRow(ctx, tvVal, "Bright", seekVal, 2, applySliders));
        root.addView(makeCompactSliderRow(ctx, tvAlpha, "Alpha", seekAlpha, 5, applySliders));
        root.addView(hexRow);

        Runnable refreshUi = () -> {
            updating[0] = true;
            styleTab(ctx, tabSolid, spec.mode == ColorSpec.MODE_SOLID, theme);
            styleTab(ctx, tabLinear, spec.mode == ColorSpec.MODE_LINEAR, theme);
            styleTab(ctx, tabRadial, spec.mode == ColorSpec.MODE_RADIAL, theme);
            boolean isGrad = spec.mode != ColorSpec.MODE_SOLID;
            gradControls.setVisibility(isGrad ? View.VISIBLE : View.GONE);
            styleTab(ctx, btnStop0, activeStop[0] == 0, theme);
            styleTab(ctx, btnStop1, activeStop[0] == 1, theme);
            angleRow.setVisibility(spec.mode == ColorSpec.MODE_LINEAR ? View.VISIBLE : View.GONE);
            tvAngle.setText(Math.round(spec.angleDeg) + "°");

            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(ctx, 11));
            gd.setStroke(dp(ctx, 1), theme.divider);
            if (isGrad) {
                gd.setColors(spec.gradientColors);
                gd.setGradientType(spec.mode == ColorSpec.MODE_RADIAL
                        ? GradientDrawable.RADIAL_GRADIENT : GradientDrawable.LINEAR_GRADIENT);
                gd.setGradientRadius(dp(ctx, 40));
                int a = (((Math.round(spec.angleDeg) % 360) + 360) % 360) / 45 * 45;
                GradientDrawable.Orientation ori = GradientDrawable.Orientation.LEFT_RIGHT;
                if (a == 45) ori = GradientDrawable.Orientation.TL_BR;
                else if (a == 90) ori = GradientDrawable.Orientation.TOP_BOTTOM;
                else if (a == 135) ori = GradientDrawable.Orientation.TR_BL;
                else if (a == 180) ori = GradientDrawable.Orientation.RIGHT_LEFT;
                else if (a == 225) ori = GradientDrawable.Orientation.BR_TL;
                else if (a == 270) ori = GradientDrawable.Orientation.BOTTOM_TOP;
                else if (a == 315) ori = GradientDrawable.Orientation.BL_TR;
                gd.setOrientation(ori);
            } else {
                gd.setColor(spec.solidColor);
            }
            previewChip.setBackground(gd);

            int cur = getActiveColor(spec, activeStop[0]);
            float[] ch = new float[3];
            Color.colorToHSV(cur, ch);
            seekHue.setProgress(Math.round(ch[0]));
            seekSat.setProgress(Math.round(ch[1] * 100f));
            seekVal.setProgress(Math.round(ch[2] * 100f));
            seekAlpha.setProgress(Color.alpha(cur));
            tvHue.setText("H " + Math.round(ch[0]) + "°");
            tvSat.setText("S " + Math.round(ch[1] * 100f) + "%");
            tvVal.setText("B " + Math.round(ch[2] * 100f) + "%");
            tvAlpha.setText("A " + Math.round(Color.alpha(cur) * 100 / 255f) + "%");
            String hex = toHex(cur);
            if (!etHex.hasFocus() && !hex.equalsIgnoreCase(etHex.getText().toString().trim())) {
                etHex.setText(hex);
            }
            updating[0] = false;
        };
        refreshHolder[0] = refreshUi;

        // Populate recent + expanded deep/normal/pastel swatches
        List<Integer> recents = PrefsStore.getRecentColors(ctx);
        for (int col : recents) addSwatch(ctx, swatchRow, col, spec, activeStop, refreshUi);
        for (int col : PRESET_COLORS) addSwatch(ctx, swatchRow, col, spec, activeStop, refreshUi);

        tabSolid.setOnClickListener(v -> { spec.mode = ColorSpec.MODE_SOLID; activeStop[0] = 0; refreshUi.run(); });
        tabLinear.setOnClickListener(v -> { spec.mode = ColorSpec.MODE_LINEAR; refreshUi.run(); });
        tabRadial.setOnClickListener(v -> { spec.mode = ColorSpec.MODE_RADIAL; refreshUi.run(); });
        btnStop0.setOnClickListener(v -> { activeStop[0] = 0; refreshUi.run(); });
        btnStop1.setOnClickListener(v -> { activeStop[0] = 1; refreshUi.run(); });
        btnReverse.setOnClickListener(v -> {
            if (spec.gradientColors.length >= 2) {
                int tmp = spec.gradientColors[0];
                spec.gradientColors[0] = spec.gradientColors[1];
                spec.gradientColors[1] = tmp;
                refreshUi.run();
            }
        });

        seekAngle.setOnSeekBarChangeListener(new SimpleSeek(p -> {
            if (updating[0]) return;
            spec.angleDeg = p;
            refreshUi.run();
        }));
        seekHue.setOnSeekBarChangeListener(new SimpleSeek(p -> applySliders.run()));
        seekSat.setOnSeekBarChangeListener(new SimpleSeek(p -> applySliders.run()));
        seekVal.setOnSeekBarChangeListener(new SimpleSeek(p -> applySliders.run()));
        seekAlpha.setOnSeekBarChangeListener(new SimpleSeek(p -> applySliders.run()));

        etHex.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (updating[0]) return;
                String raw = s.toString().trim();
                if (!raw.startsWith("#")) raw = "#" + raw;
                if (raw.length() == 7 || raw.length() == 9) {
                    try {
                        int parsed = Color.parseColor(raw);
                        setActiveColor(spec, activeStop[0], parsed);
                        refreshUi.run();
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        });

        final boolean[] handled = {false};
        Runnable commitColor = () -> {
            if (handled[0]) return;
            handled[0] = true;
            PrefsStore.addRecentColor(ctx, spec.primaryColor());
            callback.onColorPicked(spec);
        };
        btnCancel.setOnClickListener(v -> { handled[0] = true; dialog.dismiss(); });
        btnApply.setOnClickListener(v -> { dialog.dismiss(); commitColor.run(); });
        dialog.setOnCancelListener(di -> commitColor.run());

        refreshUi.run();
        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0f);
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private static SeekBar makeSeek(int max, int progress, Context ctx, ColorStateList tint) {
        SeekBar sb = new SeekBar(ctx);
        sb.setMax(max);
        sb.setProgress(Math.max(0, Math.min(max, progress)));
        sb.setProgressTintList(tint);
        sb.setThumbTintList(tint);
        return sb;
    }

    private static LinearLayout makeCompactSliderRow(Context ctx, TextView valLabel, String fallback,
                                                     SeekBar seek, int step, Runnable onChanged) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 29));
        rLp.topMargin = dp(ctx, 3);
        row.setLayoutParams(rLp);

        valLabel.setText(fallback);
        valLabel.setTextSize(10.5f);
        valLabel.setTypeface(null, Typeface.BOLD);
        valLabel.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        row.addView(valLabel, new LinearLayout.LayoutParams(dp(ctx, 48), ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView minus = miniStep(ctx, "−");
        TextView plus = miniStep(ctx, "+");
        minus.setOnClickListener(v -> {
            seek.setProgress(Math.max(0, seek.getProgress() - step));
            if (onChanged != null) onChanged.run();
        });
        plus.setOnClickListener(v -> {
            seek.setProgress(Math.min(seek.getMax(), seek.getProgress() + step));
            if (onChanged != null) onChanged.run();
        });
        row.addView(minus, new LinearLayout.LayoutParams(dp(ctx, 28), dp(ctx, 26)));
        row.addView(seek, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(plus, new LinearLayout.LayoutParams(dp(ctx, 28), dp(ctx, 26)));
        return row;
    }

    private static TextView miniStep(Context ctx, String sym) {
        TextView tv = new TextView(ctx);
        tv.setText(sym);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(14);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        tv.setBackground(AppThemeManager.createRoundedPill(0xFFF3F5F8, 0xFFE2E6EE, dp(ctx, 7), dp(ctx, 1)));
        return tv;
    }

    private static void addSwatch(Context ctx, LinearLayout row, int color, ColorSpec spec,
                                  int[] activeStop, Runnable refreshUi) {
        View chip = new View(ctx);
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(color);
        gd.setStroke(dp(ctx, 1), color == Color.WHITE ? 0xFFCBD5E1 : 0x33000000);
        chip.setBackground(gd);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(ctx, 27), dp(ctx, 27));
        lp.rightMargin = dp(ctx, 6);
        chip.setLayoutParams(lp);
        chip.setOnClickListener(v -> {
            setActiveColor(spec, activeStop[0], color);
            refreshUi.run();
        });
        row.addView(chip);
    }

    private static int getActiveColor(ColorSpec spec, int stop) {
        if (spec.mode == ColorSpec.MODE_SOLID) return spec.solidColor;
        int idx = Math.min(spec.gradientColors.length - 1, Math.max(0, stop));
        return spec.gradientColors[idx];
    }

    private static void setActiveColor(ColorSpec spec, int stop, int color) {
        if (spec.mode == ColorSpec.MODE_SOLID) {
            spec.solidColor = color;
        } else {
            int idx = Math.min(spec.gradientColors.length - 1, Math.max(0, stop));
            spec.gradientColors[idx] = color;
        }
    }

    private static TextView makePillTab(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(11);
        tv.setTypeface(null, Typeface.BOLD);
        return tv;
    }

    private static void styleTab(Context ctx, TextView tv, boolean active, AppThemeManager.StudioTheme theme) {
        tv.setBackground(AppThemeManager.createRoundedPill(
                active ? theme.accentSoft : 0xFFF3F5F8,
                active ? theme.accent : 0xFFE5E8EE, dp(ctx, 10), active ? 0 : dp(ctx, 1)));
        tv.setTextColor(active ? theme.accent : ContextCompat.getColor(ctx, R.color.text_secondary));
    }

    private static TextView makeActionBtn(Context ctx, String text, boolean primary,
                                          AppThemeManager.StudioTheme theme) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(11.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(dp(ctx, 14), 0, dp(ctx, 14), 0);
        if (primary) {
            tv.setBackground(AppThemeManager.createRoundedPill(theme.accent, theme.accent, dp(ctx, 10), 0));
            tv.setTextColor(Color.WHITE);
        } else {
            tv.setBackground(AppThemeManager.createRoundedPill(0xFFF3F5F8, 0xFFE2E6EE, dp(ctx, 10), dp(ctx, 1)));
            tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        }
        return tv;
    }

    private static String toHex(int color) {
        return String.format(Locale.US, "#%08X", color);
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    static class SimpleSeek implements SeekBar.OnSeekBarChangeListener {
        interface Change { void onChange(int p); }
        private final Change cb;
        SimpleSeek(Change cb) { this.cb = cb; }
        @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            if (fromUser) cb.onChange(progress);
        }
        @Override public void onStartTrackingTouch(SeekBar seekBar) {}
        @Override public void onStopTrackingTouch(SeekBar seekBar) {}
    }
}
