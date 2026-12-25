package com.design.nova.studio.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.design.nova.studio.R;
import com.design.nova.studio.models.ImageAdjustments;
import com.design.nova.studio.models.LayerModel;
import com.design.nova.studio.models.ProjectModel;
import com.design.nova.studio.project.ProjectManager;
import com.design.nova.studio.utils.AppThemeManager;
import com.design.nova.studio.utils.AssetUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Reusable pure-white Designova Studio dialogs for Text editing, Position, Grid, Mask,
 * Filters, Textures, Stickers, Background, My Projects, Merge Confirmation, and Live Sliders.
 */
public final class StudioFeatureDialogs {

    public interface TextCallback { void onText(String text); }
    public interface PositionCallback { void onApply(float x, float y, float w, float h, float rot); }
    public interface GridCallback { void onApply(boolean showGrid, int divisions, boolean snap); }
    public interface MaskCallback { void onSelect(String maskType, boolean invert); }
    public interface FilterCallback { void onSelect(String filterType, float intensity); }
    public interface TextureCallback {
        void onBuiltinSelected(String textureId);
        void onRequestGalleryTexture();
        void onClear();
    }
    public interface StickerCallback {
        void onStickerFileSelected(String filePath, String label);
        void onEmojiSelected(String emoji, String label);
        void onRequestCustomSticker();
        void onRequestImportStickerZip();
    }
    public interface BackgroundCallback {
        void onTransparent();
        void onSolid();
        void onGradient();
        void onImage();
    }
    public interface ProjectSelectCallback { void onSelect(ProjectManager.SavedProjectInfo info); }
    public interface SimpleAction { void run(); }

    public static class SliderSpec {
        public final String label;
        public final int min;
        public final int max;
        public int value;
        public final String suffix;
        public interface OnSlide { void onChanged(int value); }
        public final OnSlide onSlide;

        public SliderSpec(String label, int min, int max, int value, String suffix, OnSlide onSlide) {
            this.label = label;
            this.min = min;
            this.max = max;
            this.value = value;
            this.suffix = suffix;
            this.onSlide = onSlide;
        }
    }

    private StudioFeatureDialogs() {
    }

    public static void showTextEditor(@NonNull Context ctx, @NonNull String initial,
                                      @NonNull String title, @NonNull TextCallback cb) {
        AppThemeManager.StudioTheme theme = AppThemeManager.getCurrent(ctx);
        Dialog d = baseDialog(ctx);
        LinearLayout root = whiteCard(ctx);

        // Top toolbar row: Title + TT case toggle + Clear/Trash icon
        LinearLayout topBar = new LinearLayout(ctx);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = dialogTitle(ctx, title);
        topBar.addView(tvTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // TT Case Toggle pill (switches lowercase <-> UPPERCASE smoothly)
        TextView btnCase = new TextView(ctx);
        btnCase.setText("TT");
        btnCase.setTextSize(13);
        btnCase.setTypeface(null, Typeface.BOLD);
        btnCase.setGravity(Gravity.CENTER);
        btnCase.setContentDescription("Toggle uppercase and lowercase");
        LinearLayout.LayoutParams caseLp = new LinearLayout.LayoutParams(dp(ctx, 42), dp(ctx, 36));
        caseLp.rightMargin = dp(ctx, 6);
        topBar.addView(btnCase, caseLp);

        // Clear/Delete text icon button
        android.widget.ImageButton btnTrash = new android.widget.ImageButton(ctx);
        btnTrash.setImageResource(R.drawable.ic_delete);
        btnTrash.setColorFilter(ContextCompat.getColor(ctx, R.color.danger));
        btnTrash.setBackground(AppThemeManager.createRoundedPill(
                theme.surfaceWorkspace, theme.divider, dp(ctx, 10), dp(ctx, 1)));
        btnTrash.setPadding(dp(ctx, 8), dp(ctx, 8), dp(ctx, 8), dp(ctx, 8));
        btnTrash.setContentDescription("Clear text");
        topBar.addView(btnTrash, new LinearLayout.LayoutParams(dp(ctx, 38), dp(ctx, 36)));
        root.addView(topBar);

        EditText et = new EditText(ctx);
        et.setText(initial);
        et.setSelection(initial.length());
        et.setHint("Type English or বাংলা text...");
        et.setMinLines(4);
        et.setMaxLines(7);
        et.setTextSize(15);
        et.setGravity(Gravity.TOP | Gravity.START);
        et.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        et.setBackground(AppThemeManager.createRoundedPill(
                theme.surfaceWorkspace, theme.divider, dp(ctx, 14), dp(ctx, 1)));
        et.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        etLp.topMargin = dp(ctx, 12);
        root.addView(et, etLp);

        TextView tvCount = new TextView(ctx);
        tvCount.setTextSize(11);
        tvCount.setTextColor(ContextCompat.getColor(ctx, R.color.text_tertiary));
        LinearLayout.LayoutParams cntLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cntLp.topMargin = dp(ctx, 6);
        tvCount.setText(initial.length() + " chars");
        root.addView(tvCount, cntLp);

        final boolean[] isUpper = {false};
        Runnable styleCaseBtn = () -> {
            btnCase.setBackground(AppThemeManager.createRoundedPill(
                    isUpper[0] ? theme.accentSoft : theme.surfaceWorkspace,
                    isUpper[0] ? theme.accent : theme.divider,
                    dp(ctx, 10), isUpper[0] ? dp(ctx, 1) : dp(ctx, 1)));
            btnCase.setTextColor(isUpper[0] ? theme.accent : ContextCompat.getColor(ctx, R.color.text_primary));
        };
        styleCaseBtn.run();

        btnCase.setOnClickListener(v -> {
            String cur = et.getText().toString();
            if (cur.isEmpty()) return;
            String upper = cur.toUpperCase(Locale.getDefault());
            String lower = cur.toLowerCase(Locale.getDefault());
            if (!cur.equals(upper)) {
                et.setText(upper);
                isUpper[0] = true;
            } else {
                et.setText(lower);
                isUpper[0] = false;
            }
            et.setSelection(et.getText().length());
            styleCaseBtn.run();
        });

        et.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                tvCount.setText(s.length() + " chars");
            }
        });

        btnTrash.setOnClickListener(v -> {
            et.setText("");
            isUpper[0] = false;
            styleCaseBtn.run();
        });

        final boolean[] handled = {false};
        LinearLayout row = actionRow(ctx);
        TextView btnCancel = pillBtn(ctx, ctx.getString(R.string.action_cancel), false);
        TextView btnOk = pillBtn(ctx, "OK", true);
        btnOk.setBackground(AppThemeManager.createRoundedPill(theme.accent, theme.accent, dp(ctx, 12), 0));
        btnOk.setTextColor(Color.WHITE);
        btnCancel.setOnClickListener(v -> { handled[0] = true; d.dismiss(); });
        btnOk.setOnClickListener(v -> {
            if (handled[0]) return;
            handled[0] = true;
            String out = et.getText().toString();
            d.dismiss();
            cb.onText(out);
        });
        d.setOnCancelListener(di -> {
            if (handled[0]) return;
            handled[0] = true;
            String out = et.getText().toString();
            if (!out.trim().isEmpty() && !out.equals(initial)) {
                cb.onText(out);
            }
        });
        row.addView(btnCancel, marginEnd(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 42), 8));
        row.addView(btnOk, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 42)));
        root.addView(row);

        showCard(d, ctx, root, 0.92f);
        Window w = d.getWindow();
        if (w != null) {
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    public static void showConfirmDialog(@NonNull Context ctx, @NonNull String title,
                                         @NonNull String message, @NonNull String positiveLabel,
                                         @NonNull SimpleAction onConfirm) {
        Dialog d = baseDialog(ctx);
        LinearLayout root = whiteCard(ctx);
        root.addView(dialogTitle(ctx, title));

        TextView msg = new TextView(ctx);
        msg.setText(message);
        msg.setTextSize(14);
        msg.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mLp.topMargin = dp(ctx, 10);
        root.addView(msg, mLp);

        LinearLayout row = actionRow(ctx);
        TextView cancel = pillBtn(ctx, "CANCEL", false);
        TextView ok = pillBtn(ctx, positiveLabel, true);
        cancel.setOnClickListener(v -> d.dismiss());
        ok.setOnClickListener(v -> { d.dismiss(); onConfirm.run(); });
        row.addView(cancel, marginEnd(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 42), 8));
        row.addView(ok, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 42)));
        root.addView(row);

        showCard(d, ctx, root, 0.86f);
    }

    public static void showPositionDialog(@NonNull Context ctx, @NonNull LayerModel l,
                                          @NonNull PositionCallback cb) {
        Dialog d = baseDialog(ctx);
        LinearLayout root = whiteCard(ctx);
        root.addView(dialogTitle(ctx, "Position & Transform"));

        EditText etX = numField(ctx, root, "Center X (px)", Math.round(l.x));
        EditText etY = numField(ctx, root, "Center Y (px)", Math.round(l.y));
        EditText etW = numField(ctx, root, "Width (px)", Math.round(l.width));
        EditText etH = numField(ctx, root, "Height (px)", Math.round(l.height));
        EditText etR = numField(ctx, root, "Rotation (°)", Math.round(l.rotation));

        final boolean[] handled = {false};
        Runnable commitPos = () -> {
            if (handled[0]) return;
            handled[0] = true;
            float nx = parseFloat(etX.getText().toString(), l.x);
            float ny = parseFloat(etY.getText().toString(), l.y);
            float nw = Math.max(24f, Math.min(4000f, parseFloat(etW.getText().toString(), l.width)));
            float nh = Math.max(24f, Math.min(4000f, parseFloat(etH.getText().toString(), l.height)));
            float nr = parseFloat(etR.getText().toString(), l.rotation);
            cb.onApply(nx, ny, nw, nh, nr);
        };
        LinearLayout row = actionRow(ctx);
        TextView cancel = pillBtn(ctx, ctx.getString(R.string.action_cancel), false);
        TextView apply = pillBtn(ctx, "Done", true);
        cancel.setOnClickListener(v -> { handled[0] = true; d.dismiss(); });
        apply.setOnClickListener(v -> { d.dismiss(); commitPos.run(); });
        d.setOnCancelListener(di -> commitPos.run());
        row.addView(cancel, marginEnd(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 42), 8));
        row.addView(apply, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 42)));
        root.addView(row);

        showCard(d, ctx, root, 0.88f);
    }

    public static void showGridDialog(@NonNull Context ctx, boolean showGrid, int divisions,
                                      boolean snap, @NonNull GridCallback cb) {
        Dialog d = baseDialog(ctx);
        LinearLayout root = whiteCard(ctx);
        root.addView(dialogTitle(ctx, "Grid & Snap Guides"));

        Switch swGrid = new Switch(ctx);
        swGrid.setText("Show Grid Lines");
        swGrid.setChecked(showGrid);
        swGrid.setPadding(0, dp(ctx, 10), 0, dp(ctx, 6));
        root.addView(swGrid);

        Switch swSnap = new Switch(ctx);
        swSnap.setText("Magnetic Center Snap");
        swSnap.setChecked(snap);
        swSnap.setPadding(0, dp(ctx, 6), 0, dp(ctx, 10));
        root.addView(swSnap);

        TextView tvDiv = label(ctx, "Divisions: " + divisions + " × " + divisions);
        SeekBar seek = new SeekBar(ctx);
        seek.setMax(10); // 2..12
        seek.setProgress(Math.max(0, divisions - 2));
        seek.setOnSeekBarChangeListener(new ColorPickerDialog.SimpleSeek(p ->
                tvDiv.setText("Divisions: " + (p + 2) + " × " + (p + 2))));
        root.addView(tvDiv);
        root.addView(seek);

        final boolean[] handled = {false};
        Runnable commitGrid = () -> {
            if (handled[0]) return;
            handled[0] = true;
            cb.onApply(swGrid.isChecked(), seek.getProgress() + 2, swSnap.isChecked());
        };
        LinearLayout row = actionRow(ctx);
        TextView apply = pillBtn(ctx, "Done", true);
        apply.setOnClickListener(v -> { d.dismiss(); commitGrid.run(); });
        d.setOnCancelListener(di -> commitGrid.run());
        row.addView(apply, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 42)));
        root.addView(row);

        showCard(d, ctx, root, 0.86f);
    }

    public static void showMaskDialog(@NonNull Context ctx, String currentMask, boolean currentInvert,
                                      @NonNull MaskCallback cb) {
        Dialog d = baseDialog(ctx);
        LinearLayout root = bottomSheetCard(ctx);
        root.addView(dialogTitle(ctx, "Mask Shape"));

        CheckBox cbInv = new CheckBox(ctx);
        cbInv.setText("Invert Mask (cut out center)");
        cbInv.setChecked(currentInvert);
        cbInv.setPadding(0, dp(ctx, 4), 0, dp(ctx, 4));
        root.addView(cbInv);

        String[] keys = {
                ImageAdjustments.MASK_NONE, ImageAdjustments.MASK_CIRCLE,
                ImageAdjustments.MASK_ROUNDED, ImageAdjustments.MASK_RECT,
                ImageAdjustments.MASK_STAR, ImageAdjustments.MASK_HEART,
                ImageAdjustments.MASK_HEXAGON
        };
        String[] labels = {"None", "Circle", "Rounded", "Square", "Star", "Heart", "Hexagon"};

        AppThemeManager.StudioTheme theme = AppThemeManager.getCurrent(ctx);
        GridLayout grid = new GridLayout(ctx);
        grid.setColumnCount(4);
        for (int i = 0; i < keys.length; i++) {
            String key = keys[i];
            TextView chip = new TextView(ctx);
            chip.setText(labels[i]);
            chip.setGravity(Gravity.CENTER);
            chip.setTextSize(11.5f);
            chip.setTypeface(null, Typeface.BOLD);
            boolean active = key.equals(currentMask);
            chip.setBackground(AppThemeManager.createRoundedPill(
                    active ? theme.accentSoft : 0xFFF3F5F8,
                    active ? theme.accent : 0xFFE5E8EE, dp(ctx, 10), active ? 0 : dp(ctx, 1)));
            chip.setTextColor(active ? theme.accent : ContextCompat.getColor(ctx, R.color.text_primary));
            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = 0;
            glp.height = dp(ctx, 36);
            glp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            glp.setMargins(dp(ctx, 3), dp(ctx, 3), dp(ctx, 3), dp(ctx, 3));
            chip.setLayoutParams(glp);
            chip.setOnClickListener(v -> {
                d.dismiss();
                cb.onSelect(key, cbInv.isChecked());
            });
            grid.addView(chip);
        }
        root.addView(grid);
        showBottomSheetCard(d, ctx, root);
    }

    public static void showFilterDialog(@NonNull Context ctx, String currentFilter,
                                        @NonNull FilterCallback cb) {
        Dialog d = baseDialog(ctx);
        LinearLayout root = bottomSheetCard(ctx);
        root.addView(dialogTitle(ctx, "Color Filters"));

        String[] keys = {
                ImageAdjustments.FILTER_NONE, ImageAdjustments.FILTER_GRAYSCALE,
                ImageAdjustments.FILTER_SEPIA, ImageAdjustments.FILTER_VINTAGE,
                ImageAdjustments.FILTER_WARM, ImageAdjustments.FILTER_COOL,
                ImageAdjustments.FILTER_FADE, ImageAdjustments.FILTER_VIBRANT,
                ImageAdjustments.FILTER_DRAMATIC, ImageAdjustments.FILTER_FILM,
                ImageAdjustments.FILTER_INVERT
        };
        String[] labels = {
                "Original", "B&W", "Sepia", "Vintage", "Warm", "Cool",
                "Fade", "Vibrant", "Dramatic", "Film", "Invert"
        };

        AppThemeManager.StudioTheme theme = AppThemeManager.getCurrent(ctx);
        GridLayout grid = new GridLayout(ctx);
        grid.setColumnCount(4);
        LinearLayout.LayoutParams gridLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gridLp.topMargin = dp(ctx, 6);
        for (int i = 0; i < keys.length; i++) {
            String key = keys[i];
            TextView chip = new TextView(ctx);
            chip.setText(labels[i]);
            chip.setGravity(Gravity.CENTER);
            chip.setTextSize(11.5f);
            chip.setTypeface(null, Typeface.BOLD);
            boolean active = key.equals(currentFilter);
            chip.setBackground(AppThemeManager.createRoundedPill(
                    active ? theme.accentSoft : 0xFFF3F5F8,
                    active ? theme.accent : 0xFFE5E8EE, dp(ctx, 10), active ? 0 : dp(ctx, 1)));
            chip.setTextColor(active ? theme.accent : ContextCompat.getColor(ctx, R.color.text_primary));
            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = 0;
            glp.height = dp(ctx, 36);
            glp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            glp.setMargins(dp(ctx, 3), dp(ctx, 3), dp(ctx, 3), dp(ctx, 3));
            chip.setLayoutParams(glp);
            chip.setOnClickListener(v -> {
                d.dismiss();
                cb.onSelect(key, 100f);
            });
            grid.addView(chip);
        }
        root.addView(grid, gridLp);
        showBottomSheetCard(d, ctx, root);
    }

    /**
     * Interactive bottom-docked Color Filters & Adjustments studio.
     * Combines quick filter preset pills with live Hue, Saturation, Brightness, and Contrast sliders,
     * -/+ steppers, Reset button, and auto-apply on dismiss.
     */
    public static void showFilterStudio(@NonNull Context ctx, @NonNull ImageAdjustments adj,
                                        @NonNull Runnable onLiveChange,
                                        @NonNull Runnable onCommit,
                                        @NonNull Runnable onResetRestore) {
        AppThemeManager.StudioTheme theme = AppThemeManager.getCurrent(ctx);
        Dialog d = baseDialog(ctx);
        LinearLayout root = bottomSheetCard(ctx);

        // Header row: Title + Reset + Done
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(dialogTitle(ctx, "Color Filters"),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView btnReset = pillBtn(ctx, "Reset", false);
        LinearLayout.LayoutParams rstLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 34));
        rstLp.rightMargin = dp(ctx, 6);
        header.addView(btnReset, rstLp);

        TextView btnDone = new TextView(ctx);
        btnDone.setText("Done");
        btnDone.setTextSize(12);
        btnDone.setTypeface(null, Typeface.BOLD);
        btnDone.setGravity(Gravity.CENTER);
        btnDone.setPadding(dp(ctx, 14), 0, dp(ctx, 14), 0);
        btnDone.setTextColor(Color.WHITE);
        btnDone.setBackground(AppThemeManager.createRoundedPill(theme.accent, theme.accent, dp(ctx, 10), 0));
        header.addView(btnDone, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 34)));
        root.addView(header);

        // Horizontal Preset Chips Row
        String[] keys = {
                ImageAdjustments.FILTER_NONE, ImageAdjustments.FILTER_VIBRANT,
                ImageAdjustments.FILTER_WARM, ImageAdjustments.FILTER_COOL,
                ImageAdjustments.FILTER_GRAYSCALE, ImageAdjustments.FILTER_SEPIA,
                ImageAdjustments.FILTER_VINTAGE, ImageAdjustments.FILTER_FADE,
                ImageAdjustments.FILTER_DRAMATIC, ImageAdjustments.FILTER_FILM,
                ImageAdjustments.FILTER_INVERT
        };
        String[] labels = {
                "Original", "Vibrant", "Warm", "Cool",
                "B&W", "Sepia", "Vintage", "Fade",
                "Dramatic", "Film", "Invert"
        };
        android.widget.HorizontalScrollView hsv = new android.widget.HorizontalScrollView(ctx);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(ctx);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView[] chips = new TextView[keys.length];

        Runnable refreshChips = () -> {
            for (int i = 0; i < keys.length; i++) {
                boolean active = keys[i].equals(adj.filterType);
                chips[i].setBackground(AppThemeManager.createRoundedPill(
                        active ? theme.accentSoft : theme.surfaceWorkspace,
                        active ? theme.accent : theme.divider,
                        dp(ctx, 10), active ? dp(ctx, 1) : dp(ctx, 1)));
                chips[i].setTextColor(active ? theme.accent : ContextCompat.getColor(ctx, R.color.text_primary));
            }
        };

        for (int i = 0; i < keys.length; i++) {
            String key = keys[i];
            TextView chip = new TextView(ctx);
            chip.setText(labels[i]);
            chip.setGravity(Gravity.CENTER);
            chip.setTextSize(11.5f);
            chip.setTypeface(null, Typeface.BOLD);
            chip.setPadding(dp(ctx, 12), 0, dp(ctx, 12), 0);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 32));
            clp.rightMargin = dp(ctx, 6);
            chip.setLayoutParams(clp);
            chip.setOnClickListener(v -> {
                adj.filterType = key;
                adj.filterIntensity = 100f;
                refreshChips.run();
                onLiveChange.run();
            });
            chips[i] = chip;
            chipRow.addView(chip);
        }
        hsv.addView(chipRow);
        LinearLayout.LayoutParams hsvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hsvLp.topMargin = dp(ctx, 8);
        root.addView(hsv, hsvLp);
        refreshChips.run();

        // Scrollable 4 Live Sliders: Hue, Saturation, Brightness, Contrast
        ScrollView sv = new ScrollView(ctx);
        LinearLayout sliders = new LinearLayout(ctx);
        sliders.setOrientation(LinearLayout.VERTICAL);

        final List<SeekBar> seekRefs = new java.util.ArrayList<>();
        final List<TextView> valRefs = new java.util.ArrayList<>();
        final int[] mins = {-180, -100, -100, -100};
        final int[] maxs = {180, 100, 100, 100};
        final String[] names = {"Hue", "Saturation", "Brightness", "Contrast"};
        final String[] suffixes = {"°", "", "", ""};
        final int[] initialVals = {
                Math.round(adj.hue),
                Math.round(adj.saturation),
                Math.round(adj.brightness),
                Math.round(adj.contrast)
        };
        final boolean[] suppress = {false};

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout lr = new LinearLayout(ctx);
            lr.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams lrLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lrLp.topMargin = dp(ctx, i == 0 ? 10 : 6);
            lr.setLayoutParams(lrLp);
            TextView lbl = new TextView(ctx);
            lbl.setText(names[i]);
            lbl.setTextSize(12);
            lbl.setTypeface(null, Typeface.BOLD);
            lbl.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            lr.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView tvVal = new TextView(ctx);
            tvVal.setText(initialVals[i] + suffixes[i]);
            tvVal.setTextSize(12);
            tvVal.setTypeface(null, Typeface.BOLD);
            tvVal.setTextColor(theme.accent);
            lr.addView(tvVal);
            sliders.addView(lr);

            LinearLayout sr = new LinearLayout(ctx);
            sr.setOrientation(LinearLayout.HORIZONTAL);
            sr.setGravity(Gravity.CENTER_VERTICAL);
            TextView minus = miniStepBtn(ctx, "−", theme);
            SeekBar seek = new SeekBar(ctx);
            seek.setMax(maxs[i] - mins[i]);
            seek.setProgress(initialVals[i] - mins[i]);
            seek.setProgressTintList(android.content.res.ColorStateList.valueOf(theme.accent));
            seek.setThumbTintList(android.content.res.ColorStateList.valueOf(theme.accent));
            TextView plus = miniStepBtn(ctx, "+", theme);
            sr.addView(minus, new LinearLayout.LayoutParams(dp(ctx, 34), dp(ctx, 34)));
            sr.addView(seek, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            sr.addView(plus, new LinearLayout.LayoutParams(dp(ctx, 34), dp(ctx, 34)));
            sliders.addView(sr);

            java.util.function.IntConsumer applyVal = v -> {
                int clamped = Math.max(mins[idx], Math.min(maxs[idx], v));
                tvVal.setText(clamped + suffixes[idx]);
                if (idx == 0) adj.hue = clamped;
                else if (idx == 1) adj.saturation = clamped;
                else if (idx == 2) adj.brightness = clamped;
                else adj.contrast = clamped;
                onLiveChange.run();
            };

            seek.setOnSeekBarChangeListener(new ColorPickerDialog.SimpleSeek(p -> {
                if (suppress[0]) return;
                applyVal.accept(mins[idx] + p);
            }));
            minus.setOnClickListener(v -> {
                int next = Math.max(mins[idx], mins[idx] + seek.getProgress() - (idx == 0 ? 5 : 4));
                seek.setProgress(next - mins[idx]);
                applyVal.accept(next);
            });
            plus.setOnClickListener(v -> {
                int next = Math.min(maxs[idx], mins[idx] + seek.getProgress() + (idx == 0 ? 5 : 4));
                seek.setProgress(next - mins[idx]);
                applyVal.accept(next);
            });

            seekRefs.add(seek);
            valRefs.add(tvVal);
        }
        sv.addView(sliders);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 212));
        root.addView(sv, svLp);

        final boolean[] resetPressed = {false};
        btnReset.setOnClickListener(v -> {
            adj.filterType = ImageAdjustments.FILTER_NONE;
            adj.filterIntensity = 100f;
            adj.hue = 0f;
            adj.saturation = 0f;
            adj.brightness = 0f;
            adj.contrast = 0f;
            suppress[0] = true;
            for (int i = 0; i < 4; i++) {
                seekRefs.get(i).setProgress(-mins[i]);
                valRefs.get(i).setText("0" + suffixes[i]);
            }
            suppress[0] = false;
            refreshChips.run();
            onLiveChange.run();
        });
        btnDone.setOnClickListener(v -> d.dismiss());

        d.setOnDismissListener(di -> {
            if (!resetPressed[0]) {
                onLiveChange.run();
                onCommit.run();
            } else {
                onResetRestore.run();
            }
        });
        showBottomSheetCard(d, ctx, root);
    }

    private static TextView miniStepBtn(Context ctx, String label, AppThemeManager.StudioTheme theme) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextSize(16);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        tv.setBackground(AppThemeManager.createRoundedPill(
                theme.surfaceWorkspace, theme.divider, dp(ctx, 9), dp(ctx, 1)));
        return tv;
    }

    public static void showTextureDialog(@NonNull Context ctx, @NonNull TextureCallback cb) {
        Dialog d = baseDialog(ctx);
        LinearLayout root = whiteCard(ctx);
        root.addView(dialogTitle(ctx, "Texture Fill"));

        TextView btnGallery = pillBtn(ctx, "+ Pick Texture from Gallery", false);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 42));
        glp.topMargin = dp(ctx, 10);
        glp.bottomMargin = dp(ctx, 8);
        btnGallery.setBackgroundResource(R.drawable.bg_pill_accent_soft);
        btnGallery.setTextColor(ContextCompat.getColor(ctx, R.color.accent_primary));
        btnGallery.setOnClickListener(v -> {
            d.dismiss();
            cb.onRequestGalleryTexture();
        });
        root.addView(btnGallery, glp);

        GridLayout grid = new GridLayout(ctx);
        grid.setColumnCount(3);
        for (String id : AssetUtils.BUILTIN_TEXTURES) {
            LinearLayout cell = new LinearLayout(ctx);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(dp(ctx, 6), dp(ctx, 6), dp(ctx, 6), dp(ctx, 6));
            cell.setBackgroundResource(R.drawable.bg_shape_cell);
            ImageView iv = new ImageView(ctx);
            Bitmap bmp = AssetUtils.getBuiltinTexture(id);
            if (bmp != null) iv.setImageBitmap(bmp);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cell.addView(iv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 44)));
            TextView tv = new TextView(ctx);
            tv.setText(AssetUtils.getTextureLabel(id));
            tv.setTextSize(11);
            tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            cell.addView(tv);

            GridLayout.LayoutParams clp = new GridLayout.LayoutParams();
            clp.width = 0;
            clp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            clp.setMargins(dp(ctx, 4), dp(ctx, 4), dp(ctx, 4), dp(ctx, 4));
            cell.setLayoutParams(clp);
            cell.setOnClickListener(v -> {
                d.dismiss();
                cb.onBuiltinSelected(id);
            });
            grid.addView(cell);
        }
        root.addView(grid);

        LinearLayout row = actionRow(ctx);
        TextView btnClear = pillBtn(ctx, "Remove Texture", false);
        btnClear.setOnClickListener(v -> { d.dismiss(); cb.onClear(); });
        row.addView(btnClear, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 42)));
        root.addView(row);

        showCard(d, ctx, root, 0.90f);
    }

    public static void showStickerDialog(@NonNull Context ctx, @NonNull StickerCallback cb) {
        Dialog d = baseDialog(ctx);
        LinearLayout root = whiteCard(ctx);
        com.design.nova.studio.utils.AppThemeManager.StudioTheme theme =
                com.design.nova.studio.utils.AppThemeManager.getCurrent(ctx);

        // Header row with title + pack count badge
        LinearLayout hdr = new LinearLayout(ctx);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = dialogTitle(ctx, "Stickers Studio");
        hdr.addView(title, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView badgeCount = new TextView(ctx);
        badgeCount.setText("Loading...");
        badgeCount.setTextSize(10.5f);
        badgeCount.setTypeface(null, Typeface.BOLD);
        badgeCount.setTextColor(theme.accent);
        badgeCount.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                theme.accentSoft, theme.divider, dp(ctx, 10), 0));
        badgeCount.setPadding(dp(ctx, 9), dp(ctx, 4), dp(ctx, 9), dp(ctx, 4));
        hdr.addView(badgeCount);
        root.addView(hdr);

        // Import custom PNG sticker button
        TextView btnImport = pillBtn(ctx, "+ Import Sticker", false);
        btnImport.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                theme.accentSoft, theme.accent, dp(ctx, 12), dp(ctx, 1)));
        btnImport.setTextColor(theme.accent);
        LinearLayout.LayoutParams impLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 40));
        impLp.topMargin = dp(ctx, 10);
        btnImport.setOnClickListener(v -> {
            // Two import choices: a single PNG sticker, or a whole sticker ZIP pack.
            new android.app.AlertDialog.Builder(ctx)
                    .setTitle("Import Sticker")
                    .setItems(new CharSequence[]{"Import PNG Sticker", "Import Sticker ZIP"},
                            (dialog, which) -> {
                                d.dismiss();
                                if (which == 0) {
                                    cb.onRequestCustomSticker();
                                } else {
                                    cb.onRequestImportStickerZip();
                                }
                            })
                    .show();
        });
        root.addView(btnImport, impLp);

        // Tabs: STICKERS (ZIP) / EMOJIS
        LinearLayout tabRow = new LinearLayout(ctx);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tabLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tabLp.topMargin = dp(ctx, 10);
        tabRow.setLayoutParams(tabLp);
        TextView tabStickers = pillBtn(ctx, "STICKERS", true);
        TextView tabEmojis = pillBtn(ctx, "EMOJIS", false);
        LinearLayout.LayoutParams tl1 = new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f);
        tl1.rightMargin = dp(ctx, 6);
        tabRow.addView(tabStickers, tl1);
        tabRow.addView(tabEmojis, new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f));
        root.addView(tabRow);

        // Dynamic category chips row (auto-built from folders inside stickers.zip)
        android.widget.HorizontalScrollView chipScroll = new android.widget.HorizontalScrollView(ctx);
        chipScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams csLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        csLp.topMargin = dp(ctx, 8);
        chipScroll.setLayoutParams(csLp);
        LinearLayout chipRow = new LinearLayout(ctx);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipScroll.addView(chipRow);
        root.addView(chipScroll);

        // Scrollable content area
        ScrollView scroll = new ScrollView(ctx);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 276));
        sLp.topMargin = dp(ctx, 8);
        GridLayout grid = new GridLayout(ctx);
        grid.setColumnCount(4);
        scroll.addView(grid);
        root.addView(scroll, sLp);

        TextView emptyMsg = new TextView(ctx);
        emptyMsg.setGravity(Gravity.CENTER);
        emptyMsg.setTextSize(12.5f);
        emptyMsg.setTextColor(ContextCompat.getColor(ctx, R.color.text_tertiary));
        emptyMsg.setPadding(dp(ctx, 16), dp(ctx, 28), dp(ctx, 16), dp(ctx, 28));
        emptyMsg.setVisibility(View.GONE);
        root.addView(emptyMsg);

        final int[] activeTab = {0}; // 0 = ZIP stickers, 1 = Emojis
        final String[] activeCat = {"All"};
        final List<com.design.nova.studio.utils.StickerPackManager.StickerItem> loadedItems =
                new java.util.ArrayList<>();
        final List<String> loadedCats = new java.util.ArrayList<>();
        final boolean[] isLoading = {true};
        final android.os.Handler uiHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        final int[] renderToken = {0};

        String[] emojis = {
                "✨", "🔥", "⭐", "❤️", "👑", "🎉",
                "🚀", "💎", "🎯", "⚡", "🌙", "☀️",
                "🎨", "📸", "🎬", "🎵", "🏆", "💯",
                "✅", "📌", "💡", "🦋", "🌸", "🍀"
        };

        Runnable[] renderHolder = new Runnable[1];
        renderHolder[0] = () -> {
            renderToken[0]++;
            final int myToken = renderToken[0];

            // Style tabs
            tabStickers.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                    activeTab[0] == 0 ? theme.accentSoft : theme.surfaceWorkspace,
                    activeTab[0] == 0 ? theme.accent : theme.divider,
                    dp(ctx, 18), dp(ctx, activeTab[0] == 0 ? 1 : 0)));
            tabStickers.setTextColor(activeTab[0] == 0 ? theme.accent : 0xFF64748B);
            tabEmojis.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                    activeTab[0] == 1 ? theme.accentSoft : theme.surfaceWorkspace,
                    activeTab[0] == 1 ? theme.accent : theme.divider,
                    dp(ctx, 18), dp(ctx, activeTab[0] == 1 ? 1 : 0)));
            tabEmojis.setTextColor(activeTab[0] == 1 ? theme.accent : 0xFF64748B);

            grid.removeAllViews();
            chipRow.removeAllViews();
            emptyMsg.setVisibility(View.GONE);
            scroll.setVisibility(View.VISIBLE);

            if (activeTab[0] == 1) {
                chipScroll.setVisibility(View.GONE);
                badgeCount.setText(emojis.length + " emojis");
                for (String emo : emojis) {
                    TextView tv = new TextView(ctx);
                    tv.setText(emo);
                    tv.setTextSize(28);
                    tv.setGravity(Gravity.CENTER);
                    tv.setBackgroundResource(R.drawable.bg_shape_cell);
                    GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
                    glp.width = 0;
                    glp.height = dp(ctx, 60);
                    glp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                    glp.setMargins(dp(ctx, 4), dp(ctx, 4), dp(ctx, 4), dp(ctx, 4));
                    tv.setLayoutParams(glp);
                    tv.setOnClickListener(v -> {
                        d.dismiss();
                        cb.onEmojiSelected(emo, "Sticker " + emo);
                    });
                    grid.addView(tv);
                }
                return;
            }

            // Tab 0: Dynamic ZIP Stickers
            if (isLoading[0]) {
                chipScroll.setVisibility(View.GONE);
                scroll.setVisibility(View.GONE);
                emptyMsg.setText("Loading stickers from stickers.zip...");
                emptyMsg.setVisibility(View.VISIBLE);
                return;
            }

            if (loadedItems.isEmpty()) {
                chipScroll.setVisibility(View.GONE);
                scroll.setVisibility(View.GONE);
                badgeCount.setText("0 stickers");
                emptyMsg.setText("No stickers found.\nPlace PNG/JPG/WEBP images inside:\nassets/stickers/stickers.zip");
                emptyMsg.setVisibility(View.VISIBLE);
                return;
            }

            badgeCount.setText(loadedItems.size() + " stickers");
            if (loadedCats.size() > 1) {
                chipScroll.setVisibility(View.VISIBLE);
                for (int i = 0; i < loadedCats.size(); i++) {
                    String cat = loadedCats.get(i);
                    boolean sel = cat.equals(activeCat[0]);
                    TextView chip = new TextView(ctx);
                    chip.setText(cat);
                    chip.setTextSize(11.5f);
                    chip.setTypeface(null, Typeface.BOLD);
                    chip.setGravity(Gravity.CENTER);
                    chip.setPadding(dp(ctx, 13), dp(ctx, 6), dp(ctx, 13), dp(ctx, 6));
                    chip.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                            sel ? theme.accent : theme.surfaceWorkspace,
                            sel ? theme.accent : theme.divider,
                            dp(ctx, 15), dp(ctx, 1)));
                    chip.setTextColor(sel ? Color.WHITE : 0xFF475569);
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 30));
                    if (i < loadedCats.size() - 1) clp.rightMargin = dp(ctx, 6);
                    chip.setOnClickListener(v -> {
                        activeCat[0] = cat;
                        renderHolder[0].run();
                    });
                    chipRow.addView(chip, clp);
                }
            } else {
                chipScroll.setVisibility(View.GONE);
            }

            int thumbPx = dp(ctx, 62);
            for (com.design.nova.studio.utils.StickerPackManager.StickerItem item : loadedItems) {
                if (!"All".equals(activeCat[0]) && !item.category.equals(activeCat[0])) {
                    continue;
                }
                android.widget.FrameLayout cell = new android.widget.FrameLayout(ctx);
                cell.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                        0xFFF1F5F9, theme.divider, dp(ctx, 12), dp(ctx, 1)));
                cell.setPadding(dp(ctx, 6), dp(ctx, 6), dp(ctx, 6), dp(ctx, 6));
                android.widget.ImageView iv = new android.widget.ImageView(ctx);
                iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
                iv.setContentDescription(item.name);
                cell.addView(iv, new android.widget.FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

                GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
                glp.width = 0;
                glp.height = dp(ctx, 68);
                glp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                glp.setMargins(dp(ctx, 4), dp(ctx, 4), dp(ctx, 4), dp(ctx, 4));
                cell.setLayoutParams(glp);

                cell.setOnClickListener(v -> {
                    com.design.nova.studio.utils.AssetUtils.IO_EXECUTOR.execute(() -> {
                        String path = com.design.nova.studio.utils.StickerPackManager
                                .copyStickerToLayerFile(ctx, item);
                        uiHandler.post(() -> {
                            d.dismiss();
                            if (path != null) {
                                cb.onStickerFileSelected(path, item.name);
                            }
                        });
                    });
                });
                grid.addView(cell);

                // Decode thumbnail asynchronously for smooth 60fps scrolling
                com.design.nova.studio.utils.AssetUtils.IO_EXECUTOR.execute(() -> {
                    android.graphics.Bitmap bmp = com.design.nova.studio.utils.StickerPackManager
                            .decodeThumbnail(item.file, thumbPx);
                    if (bmp != null) {
                        uiHandler.post(() -> {
                            if (renderToken[0] == myToken && d.isShowing()) {
                                iv.setImageBitmap(bmp);
                            }
                        });
                    }
                });
            }
            scroll.scrollTo(0, 0);
        };

        tabStickers.setOnClickListener(v -> { activeTab[0] = 0; renderHolder[0].run(); });
        tabEmojis.setOnClickListener(v -> { activeTab[0] = 1; renderHolder[0].run(); });

        renderHolder[0].run();
        try {
            showCard(d, ctx, root, 0.92f);
        } catch (WindowManager.BadTokenException ignored) {
            return;
        }

        com.design.nova.studio.utils.StickerPackManager.loadAsync(ctx, (items, cats) -> {
            if (!d.isShowing()) return;
            isLoading[0] = false;
            loadedItems.clear();
            loadedItems.addAll(items);
            loadedCats.clear();
            loadedCats.addAll(cats);
            if (!loadedCats.contains(activeCat[0])) activeCat[0] = "All";
            renderHolder[0].run();
        });
    }

    public static void showBackgroundDialog(@NonNull Context ctx, ProjectModel project,
                                            @NonNull BackgroundCallback cb) {
        Dialog d = baseDialog(ctx);
        LinearLayout root = whiteCard(ctx);
        root.addView(dialogTitle(ctx, "Canvas Background"));
        root.addView(menuChoice(ctx, "Transparent (Checkerboard)", ProjectModel.BG_TRANSPARENT.equals(project.backgroundType),
                () -> { d.dismiss(); cb.onTransparent(); }));
        root.addView(menuChoice(ctx, "Solid Color", ProjectModel.BG_SOLID.equals(project.backgroundType),
                () -> { d.dismiss(); cb.onSolid(); }));
        root.addView(menuChoice(ctx, "Gradient Color", ProjectModel.BG_GRADIENT.equals(project.backgroundType),
                () -> { d.dismiss(); cb.onGradient(); }));
        root.addView(menuChoice(ctx, "Image from Gallery", ProjectModel.BG_IMAGE.equals(project.backgroundType),
                () -> { d.dismiss(); cb.onImage(); }));
        showCard(d, ctx, root, 0.86f);
    }

    public static void showMyProjectsDialog(@NonNull Context ctx,
                                            @NonNull ProjectSelectCallback cb) {
        Dialog d = baseDialog(ctx);
        LinearLayout root = whiteCard(ctx);
        root.addView(dialogTitle(ctx, "My Projects (.dsn)"));

        List<ProjectManager.SavedProjectInfo> items = ProjectManager.listInternalProjects(ctx);
        if (items.isEmpty()) {
            TextView empty = new TextView(ctx);
            empty.setText("No saved projects yet.\nTap Save → Save as Project to store your design.");
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(ctx, 16), dp(ctx, 28), dp(ctx, 16), dp(ctx, 28));
            empty.setTextColor(ContextCompat.getColor(ctx, R.color.text_tertiary));
            root.addView(empty);
        } else {
            ScrollView scroll = new ScrollView(ctx);
            LinearLayout list = new LinearLayout(ctx);
            list.setOrientation(LinearLayout.VERTICAL);
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, HH:mm", Locale.US);
            for (ProjectManager.SavedProjectInfo info : items) {
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(dp(ctx, 12), dp(ctx, 12), dp(ctx, 12), dp(ctx, 12));
                row.setBackgroundResource(R.drawable.bg_card_rounded);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.topMargin = dp(ctx, 8);
                row.setLayoutParams(rlp);

                TextView name = new TextView(ctx);
                name.setText(info.displayName);
                name.setTextSize(14);
                name.setTypeface(null, Typeface.BOLD);
                name.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
                row.addView(name);

                TextView meta = new TextView(ctx);
                meta.setText(sdf.format(new Date(info.lastModified)) + " • " + (info.sizeBytes / 1024) + " KB");
                meta.setTextSize(11);
                meta.setTextColor(ContextCompat.getColor(ctx, R.color.text_tertiary));
                row.addView(meta);

                row.setOnClickListener(v -> { d.dismiss(); cb.onSelect(info); });
                list.addView(row);
            }
            scroll.addView(list);
            root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 280)));
        }

        LinearLayout row = actionRow(ctx);
        TextView close = pillBtn(ctx, ctx.getString(R.string.action_close), false);
        close.setOnClickListener(v -> d.dismiss());
        row.addView(close, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 42)));
        root.addView(row);
        showCard(d, ctx, root, 0.90f);
    }

    /** Multi-slider live property dialog docked cleanly at the bottom with zero dim scrim and -/+ steppers. */
    public static void showSlidersDialog(@NonNull Context ctx, @NonNull String title,
                                         boolean showToggle, boolean initialEnabled,
                                         String colorBtnLabel, SimpleAction onColorClick,
                                         @NonNull List<SliderSpec> sliders,
                                         java.util.function.Consumer<Boolean> onToggle,
                                         @NonNull SimpleAction onApply,
                                         @NonNull SimpleAction onCancel) {
        Dialog d = baseDialog(ctx);
        d.setCancelable(true);
        AppThemeManager.StudioTheme theme = AppThemeManager.getCurrent(ctx);
        ColorStateList accentList = ColorStateList.valueOf(theme.accent);
        LinearLayout root = bottomSheetCard(ctx);

        // Compact header row with Title + optional inline toggle
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView tvTitle = dialogTitle(ctx, title);
        tvTitle.setTextSize(15);
        header.addView(tvTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final boolean[] isEnabled = {!showToggle || initialEnabled};
        final java.util.List<View> gatedViews = new java.util.ArrayList<>();
        final java.util.List<View> gatedRows = new java.util.ArrayList<>();
        final java.util.List<TextView> gatedLabels = new java.util.ArrayList<>();

        Switch toggleSwitch = null;
        if (showToggle) {
            toggleSwitch = new Switch(ctx);
            toggleSwitch.setChecked(initialEnabled);
            toggleSwitch.setText(initialEnabled ? "On" : "Off");
            toggleSwitch.setSwitchPadding(dp(ctx, 6));
            toggleSwitch.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            header.addView(toggleSwitch);
        }
        root.addView(header);

        TextView cbBtn = null;
        if (colorBtnLabel != null && onColorClick != null) {
            cbBtn = pillBtn(ctx, colorBtnLabel, false);
            cbBtn.setBackground(AppThemeManager.createRoundedPill(theme.accentSoft, theme.accent, dp(ctx, 10), 0));
            cbBtn.setTextColor(theme.accent);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 34));
            lp.topMargin = dp(ctx, 6);
            lp.bottomMargin = dp(ctx, 2);
            cbBtn.setOnClickListener(v -> {
                if (!isEnabled[0]) return;
                onColorClick.run();
            });
            root.addView(cbBtn, lp);
            gatedViews.add(cbBtn);
            gatedRows.add(cbBtn);
        }

        for (SliderSpec spec : sliders) {
            TextView tv = label(ctx, spec.label + ": " + spec.value + spec.suffix);
            LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tvLp.topMargin = dp(ctx, 6);
            tv.setTextSize(11.5f);
            tv.setTypeface(null, Typeface.BOLD);
            root.addView(tv, tvLp);
            gatedLabels.add(tv);

            LinearLayout sliderRow = new LinearLayout(ctx);
            sliderRow.setOrientation(LinearLayout.HORIZONTAL);
            sliderRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView btnMinus = stepBtn(ctx, "−");
            SeekBar seek = new SeekBar(ctx);
            seek.setMax(Math.max(1, spec.max - spec.min));
            seek.setProgress(Math.max(0, Math.min(seek.getMax(), spec.value - spec.min)));
            seek.setProgressTintList(accentList);
            seek.setThumbTintList(accentList);
            TextView btnPlus = stepBtn(ctx, "+");

            Runnable applyStep = () -> {
                if (!isEnabled[0]) return;
                int val = spec.min + seek.getProgress();
                spec.value = val;
                tv.setText(spec.label + ": " + val + spec.suffix);
                spec.onSlide.onChanged(val);
            };
            seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                    if (!fromUser || !isEnabled[0]) return;
                    applyStep.run();
                }
                @Override public void onStartTrackingTouch(SeekBar sb) {}
                @Override public void onStopTrackingTouch(SeekBar sb) {}
            });
            btnMinus.setOnClickListener(v -> {
                if (!isEnabled[0]) return;
                int next = Math.max(0, seek.getProgress() - 1);
                seek.setProgress(next);
                applyStep.run();
            });
            btnPlus.setOnClickListener(v -> {
                if (!isEnabled[0]) return;
                int next = Math.min(seek.getMax(), seek.getProgress() + 1);
                seek.setProgress(next);
                applyStep.run();
            });

            sliderRow.addView(btnMinus, new LinearLayout.LayoutParams(dp(ctx, 34), dp(ctx, 32)));
            LinearLayout.LayoutParams skLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            skLp.leftMargin = dp(ctx, 4);
            skLp.rightMargin = dp(ctx, 4);
            sliderRow.addView(seek, skLp);
            sliderRow.addView(btnPlus, new LinearLayout.LayoutParams(dp(ctx, 34), dp(ctx, 32)));
            root.addView(sliderRow);

            gatedViews.add(btnMinus);
            gatedViews.add(seek);
            gatedViews.add(btnPlus);
            gatedRows.add(sliderRow);
        }

        TextView tvHintOff = null;
        if (showToggle) {
            tvHintOff = new TextView(ctx);
            tvHintOff.setText("Turn switch ON above to adjust");
            tvHintOff.setTextSize(11f);
            tvHintOff.setTextColor(ContextCompat.getColor(ctx, R.color.text_tertiary));
            LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hLp.topMargin = dp(ctx, 6);
            root.addView(tvHintOff, hLp);
        }

        final TextView hintRef = tvHintOff;
        final Switch swRef = toggleSwitch;
        Runnable syncGateState = () -> {
            boolean en = isEnabled[0];
            for (View v : gatedViews) v.setEnabled(en);
            for (View r : gatedRows) r.setAlpha(en ? 1f : 0.40f);
            for (TextView lbl : gatedLabels) lbl.setAlpha(en ? 1f : 0.50f);
            if (swRef != null) swRef.setText(en ? "On" : "Off");
            if (hintRef != null) hintRef.setVisibility(en ? View.GONE : View.VISIBLE);
        };
        syncGateState.run();

        if (toggleSwitch != null) {
            toggleSwitch.setOnCheckedChangeListener((b, isChecked) -> {
                isEnabled[0] = isChecked;
                syncGateState.run();
                if (onToggle != null) onToggle.accept(isChecked);
            });
        }

        final boolean[] handled = {false};
        LinearLayout row = actionRow(ctx);
        ((LinearLayout.LayoutParams) row.getLayoutParams()).topMargin = dp(ctx, 10);
        TextView cancel = pillBtn(ctx, "Reset", false);
        TextView apply = pillBtn(ctx, "Done", true);
        apply.setBackground(AppThemeManager.createRoundedPill(theme.accent, theme.accent, dp(ctx, 12), 0));
        cancel.setOnClickListener(v -> {
            if (handled[0]) return;
            handled[0] = true;
            d.dismiss();
            onCancel.run();
        });
        apply.setOnClickListener(v -> {
            if (handled[0]) return;
            handled[0] = true;
            d.dismiss();
            onApply.run();
        });
        row.addView(cancel, marginEnd(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 36), 8));
        row.addView(apply, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 36)));
        root.addView(row);

        // Auto-apply live edits when tapping outside or pressing Back (no forced Apply tap)
        d.setOnCancelListener(di -> {
            if (handled[0]) return;
            handled[0] = true;
            onApply.run();
        });
        showBottomSheetCard(d, ctx, root);
    }

    private static TextView stepBtn(Context ctx, String symbol) {
        TextView tv = new TextView(ctx);
        tv.setText(symbol);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(17);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        tv.setBackground(AppThemeManager.createRoundedPill(0xFFF3F5F8, 0xFFE2E6EE, dp(ctx, 9), dp(ctx, 1)));
        return tv;
    }

    private static View menuChoice(Context ctx, String text, boolean active, SimpleAction action) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER_VERTICAL);
        tv.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        tv.setTextSize(14);
        tv.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        tv.setBackgroundResource(active ? R.drawable.bg_card_selected : R.drawable.bg_card_rounded);
        tv.setTextColor(ContextCompat.getColor(ctx, active ? R.color.accent_primary : R.color.text_primary));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 8);
        tv.setLayoutParams(lp);
        tv.setOnClickListener(v -> action.run());
        return tv;
    }

    private static EditText numField(Context ctx, LinearLayout parent, String hint, int val) {
        parent.addView(label(ctx, hint));
        EditText et = new EditText(ctx);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setText(String.valueOf(val));
        et.setSingleLine(true);
        et.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 10), dp(ctx, 8));
        et.setBackgroundResource(R.drawable.bg_shape_cell);
        parent.addView(et);
        return et;
    }

    private static Dialog baseDialog(Context ctx) {
        Dialog d = new Dialog(ctx);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        return d;
    }

    private static LinearLayout whiteCard(Context ctx) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setBackgroundResource(R.drawable.bg_card_rounded);
        int p = dp(ctx, 18);
        ll.setPadding(p, p, p, p);
        return ll;
    }

    private static TextView dialogTitle(Context ctx, String t) {
        TextView tv = new TextView(ctx);
        tv.setText(t);
        tv.setTextSize(17);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        return tv;
    }

    private static TextView label(Context ctx, String t) {
        TextView tv = new TextView(ctx);
        tv.setText(t);
        tv.setTextSize(12);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 10);
        tv.setLayoutParams(lp);
        return tv;
    }

    private static LinearLayout actionRow(Context ctx) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.END);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 14);
        row.setLayoutParams(lp);
        return row;
    }

    private static TextView pillBtn(Context ctx, String t, boolean primary) {
        TextView tv = new TextView(ctx);
        tv.setText(t);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(12.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(dp(ctx, 16), 0, dp(ctx, 16), 0);
        tv.setBackgroundResource(primary ? R.drawable.bg_pill_primary : R.drawable.bg_pill_subtle);
        tv.setTextColor(ContextCompat.getColor(ctx, primary ? R.color.text_on_accent : R.color.text_primary));
        return tv;
    }

    private static LinearLayout.LayoutParams marginEnd(Context ctx, int w, int h, int endDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, h);
        lp.rightMargin = dp(ctx, endDp);
        return lp;
    }

    private static LinearLayout bottomSheetCard(Context ctx) {
        AppThemeManager.StudioTheme theme = AppThemeManager.getCurrent(ctx);
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(theme.surfacePrimary);
        float r = dp(ctx, 20);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        bg.setStroke(dp(ctx, 1), theme.divider);
        ll.setBackground(bg);
        ll.setElevation(dp(ctx, 14));
        ll.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 14));
        return ll;
    }

    private static void showBottomSheetCard(Dialog d, Context ctx, View root) {
        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0f);
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        d.show();
    }

    private static void showCard(Dialog d, Context ctx, View root, float fraction) {
        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int tw = Math.min(dp(ctx, 430), Math.round(ctx.getResources().getDisplayMetrics().widthPixels * fraction));
            w.setLayout(tw, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        d.show();
    }

    private static float parseFloat(String s, float fallback) {
        try { return Float.parseFloat(s.trim()); } catch (Exception e) { return fallback; }
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
