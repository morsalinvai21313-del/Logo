package com.design.nova.studio.ui;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.design.nova.studio.R;
import com.design.nova.studio.model.ShapeOption;

import java.util.Arrays;
import java.util.List;

/**
 * Reusable dialog builders for Shapes Studio, Canvas Size, and About UI screens.
 * Keeps MainActivity focused strictly on editor chrome navigation and UI state.
 */
public final class StudioDialogs {

    public interface CanvasSizeCallback {
        void onSizeSelected(int widthPx, int heightPx);
    }

    private StudioDialogs() {
    }

    public static List<ShapeOption> createShapeOptions() {
        return Arrays.asList(
                new ShapeOption(R.string.shape_rectangle, R.drawable.shape_rect),
                new ShapeOption(R.string.shape_circle, R.drawable.shape_circle),
                new ShapeOption(R.string.shape_semicircle, R.drawable.shape_semicircle),
                new ShapeOption(R.string.shape_arrow_right, R.drawable.shape_arrow_right),
                new ShapeOption(R.string.shape_triangle, R.drawable.shape_triangle),
                new ShapeOption(R.string.shape_right_triangle, R.drawable.shape_right_triangle),
                new ShapeOption(R.string.shape_star, R.drawable.shape_star),
                new ShapeOption(R.string.shape_heart, R.drawable.shape_heart),
                new ShapeOption(R.string.shape_lightning, R.drawable.shape_bolt),
                new ShapeOption(R.string.shape_diamond, R.drawable.shape_diamond),
                new ShapeOption(R.string.shape_pentagon, R.drawable.shape_pentagon),
                new ShapeOption(R.string.shape_hexagon, R.drawable.shape_hexagon),
                new ShapeOption(R.string.shape_speech_rect, R.drawable.shape_speech_rect),
                new ShapeOption(R.string.shape_speech_round, R.drawable.shape_speech_round),
                new ShapeOption(R.string.shape_thought, R.drawable.shape_thought),
                new ShapeOption(R.string.shape_arrow_double, R.drawable.shape_arrow_double),
                new ShapeOption(R.string.shape_arrow_down, R.drawable.shape_arrow_down),
                new ShapeOption(R.string.shape_octagon, R.drawable.shape_octagon),
                new ShapeOption(R.string.shape_cross, R.drawable.shape_cross),
                new ShapeOption(R.string.shape_tag_chevron, R.drawable.shape_chevron_tag),
                new ShapeOption(R.string.shape_tag_pill, R.drawable.shape_pill_tag),
                new ShapeOption(R.string.shape_teardrop, R.drawable.shape_teardrop),
                new ShapeOption(R.string.shape_custom, R.drawable.shape_custom),
                new ShapeOption(R.string.shape_wire_tetrahedron, R.drawable.shape_wire_tetrahedron),
                new ShapeOption(R.string.shape_wire_cube, R.drawable.shape_wire_cube),
                new ShapeOption(R.string.shape_wire_octahedron, R.drawable.shape_wire_octahedron),
                new ShapeOption(R.string.shape_wire_nested_diamond, R.drawable.shape_wire_nested_diamond),
                new ShapeOption(R.string.shape_wire_dodecahedron, R.drawable.shape_wire_dodecahedron),
                new ShapeOption(R.string.shape_wire_icosahedron, R.drawable.shape_wire_icosahedron),
                new ShapeOption(R.string.shape_wire_star_poly, R.drawable.shape_wire_star_poly),
                new ShapeOption(R.string.shape_wire_sphere, R.drawable.shape_wire_sphere),
                new ShapeOption(R.string.shape_wire_cube_front, R.drawable.shape_wire_cube_front),
                new ShapeOption(R.string.shape_wire_prism_ramp, R.drawable.shape_wire_prism_ramp),
                new ShapeOption(R.string.shape_wire_prism_tent, R.drawable.shape_wire_prism_tent),
                new ShapeOption(R.string.shape_wire_cylinder, R.drawable.shape_wire_cylinder),
                new ShapeOption(R.string.shape_wire_tall_box, R.drawable.shape_wire_tall_box),
                new ShapeOption(R.string.shape_wire_pyramid, R.drawable.shape_wire_pyramid),
                new ShapeOption(R.string.shape_wire_cone, R.drawable.shape_wire_cone),
                new ShapeOption(R.string.shape_wire_slab, R.drawable.shape_wire_slab),
                new ShapeOption(R.string.shape_wire_hex_prism, R.drawable.shape_wire_hex_prism),
                new ShapeOption(R.string.shape_wire_hex_pyramid, R.drawable.shape_wire_hex_pyramid)
        );
    }

    public static void showShapePicker(
            @NonNull Context context,
            @NonNull ShapePickerAdapter.OnShapeSelectedListener listener
    ) {
        Dialog dialog = createRoundedDialog(context, R.layout.dialog_shape_picker);
        RecyclerView recyclerView = dialog.findViewById(R.id.recyclerShapes);
        recyclerView.setLayoutManager(new GridLayoutManager(context, 3));
        ShapePickerAdapter adapter = new ShapePickerAdapter(createShapeOptions(), shape -> {
            dialog.dismiss();
            listener.onShapeSelected(shape);
        });
        recyclerView.setAdapter(adapter);

        View btnClose = dialog.findViewById(R.id.btnCloseShapePicker);
        View btnCancel = dialog.findViewById(R.id.btnCancelShapePicker);
        if (btnClose != null) btnClose.setOnClickListener(v -> dialog.dismiss());
        if (btnCancel != null) btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
        sizeDialogWidth(dialog, context, 0.90f);
    }

    public static void showCanvasSizeDialog(
            @NonNull Context context,
            int currentWidth,
            int currentHeight,
            @NonNull CanvasSizeCallback callback
    ) {
        Dialog dialog = createRoundedDialog(context, R.layout.dialog_canvas_size);
        com.design.nova.studio.utils.AppThemeManager.StudioTheme theme =
                com.design.nova.studio.utils.AppThemeManager.getCurrent(context);

        EditText inputWidth = dialog.findViewById(R.id.inputCanvasWidth);
        EditText inputHeight = dialog.findViewById(R.id.inputCanvasHeight);
        TextView txtRatio = dialog.findViewById(R.id.txtCanvasAspectRatio);
        View btnPresetPicker = dialog.findViewById(R.id.btnCanvasPresetPicker);
        TextView txtPresetName = dialog.findViewById(R.id.txtSelectedCanvasPreset);
        TextView txtPresetDims = dialog.findViewById(R.id.txtSelectedCanvasDims);
        TextView btnApply = dialog.findViewById(R.id.btnSizeApply);
        btnApply.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                theme.accent, theme.accent, Math.round(12 * context.getResources().getDisplayMetrics().density), 0));

        txtRatio.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                theme.accentSoft, theme.accent, Math.round(12 * context.getResources().getDisplayMetrics().density), 0));
        txtRatio.setTextColor(theme.accent);

        final String[] presetLabels = {
                "Custom",
                "Square 1:1",
                "Profile 1:1",
                "YT Thumb",
                "YT Banner",
                "FB Cover",
                "X Header",
                "Story 9:16",
                "Post 4:5",
                "Poster A4"
        };
        final String[] presetDimHints = {
                "",
                "1080×1080",
                "1000×1000",
                "1280×720",
                "2560×1440",
                "820×312",
                "1500×500",
                "1080×1920",
                "1080×1350",
                "1414×2000"
        };
        final int[][] presetSizes = {
                {0, 0},
                {1080, 1080},
                {1000, 1000},
                {1280, 720},
                {2560, 1440},
                {820, 312},
                {1500, 500},
                {1080, 1920},
                {1080, 1350},
                {1414, 2000}
        };

        final boolean[] programmatic = {false};
        final int[] selectedPresetIdx = {0};

        Runnable syncPresetLabel = () -> {
            int idx = selectedPresetIdx[0];
            txtPresetName.setText(presetLabels[idx]);
            txtPresetDims.setText(presetDimHints[idx]);
        };

        Runnable updateRatio = () -> {
            int w = parsePositive(inputWidth.getText().toString(), currentWidth);
            int h = parsePositive(inputHeight.getText().toString(), currentHeight);
            txtRatio.setText("Ratio " + formatAspectRatio(w, h));
        };

        inputWidth.setText(String.valueOf(currentWidth));
        inputHeight.setText(String.valueOf(currentHeight));
        updateRatio.run();

        for (int i = 1; i < presetSizes.length; i++) {
            if (presetSizes[i][0] == currentWidth && presetSizes[i][1] == currentHeight) {
                selectedPresetIdx[0] = i;
                break;
            }
        }
        syncPresetLabel.run();

        btnPresetPicker.setOnClickListener(v ->
                com.design.nova.studio.dialogs.ExportDialog.showSlimDropdown(
                        context, btnPresetPicker, presetLabels, presetDimHints,
                        selectedPresetIdx[0], 204, theme, pos -> {
                            selectedPresetIdx[0] = pos;
                            syncPresetLabel.run();
                            if (pos > 0) {
                                programmatic[0] = true;
                                inputWidth.setText(String.valueOf(presetSizes[pos][0]));
                                inputHeight.setText(String.valueOf(presetSizes[pos][1]));
                                programmatic[0] = false;
                                updateRatio.run();
                            }
                        }));

        android.text.TextWatcher watcher = new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                if (programmatic[0]) return;
                updateRatio.run();
                int w = parsePositive(inputWidth.getText().toString(), 0);
                int h = parsePositive(inputHeight.getText().toString(), 0);
                int match = 0;
                for (int i = 1; i < presetSizes.length; i++) {
                    if (presetSizes[i][0] == w && presetSizes[i][1] == h) {
                        match = i;
                        break;
                    }
                }
                if (selectedPresetIdx[0] != match) {
                    selectedPresetIdx[0] = match;
                    syncPresetLabel.run();
                }
            }
        };
        inputWidth.addTextChangedListener(watcher);
        inputHeight.addTextChangedListener(watcher);

        TextView presetSquare = dialog.findViewById(R.id.presetSizeSquare);
        TextView presetPortrait = dialog.findViewById(R.id.presetSizePortrait);
        TextView presetStory = dialog.findViewById(R.id.presetSizeStory);
        TextView presetLandscape = dialog.findViewById(R.id.presetSizeLandscape);
        TextView presetPost = dialog.findViewById(R.id.presetSizePost);
        TextView presetBanner = dialog.findViewById(R.id.presetSizeBanner);

        TextView[] allPresets = new TextView[]{
                presetSquare, presetPortrait, presetStory,
                presetLandscape, presetBanner, presetPost
        };

        bindPresetChip(context, presetSquare, allPresets, inputWidth, inputHeight, 1080, 1080);
        bindPresetChip(context, presetPortrait, allPresets, inputWidth, inputHeight, 820, 312);
        bindPresetChip(context, presetStory, allPresets, inputWidth, inputHeight, 1080, 1920);
        bindPresetChip(context, presetLandscape, allPresets, inputWidth, inputHeight, 1280, 720);
        bindPresetChip(context, presetBanner, allPresets, inputWidth, inputHeight, 2560, 1440);
        bindPresetChip(context, presetPost, allPresets, inputWidth, inputHeight, 1500, 500);

        dialog.findViewById(R.id.btnSizeCancel).setOnClickListener(v -> dialog.dismiss());
        btnApply.setOnClickListener(v -> {
            int w = parsePositive(inputWidth.getText().toString(), currentWidth);
            int h = parsePositive(inputHeight.getText().toString(), currentHeight);
            dialog.dismiss();
            callback.onSizeSelected(w, h);
        });

        dialog.show();
        sizeDialogWidth(dialog, context, 0.92f);
    }

    private static String formatAspectRatio(int w, int h) {
        if (w <= 0 || h <= 0) return "1:1";
        int a = w, b = h;
        while (b != 0) {
            int t = a % b;
            a = b;
            b = t;
        }
        int rw = w / a;
        int rh = h / a;
        if (rw > 30 || rh > 30) {
            if (w >= h) {
                return String.format(java.util.Locale.US, "%.1f:1", w / (float) h);
            } else {
                return String.format(java.util.Locale.US, "1:%.1f", h / (float) w);
            }
        }
        return rw + ":" + rh;
    }

    public static void showAboutDialog(@NonNull Context context) {
        if (context instanceof android.app.Activity && ((android.app.Activity) context).isFinishing()) {
            return;
        }
        Dialog dialog = createRoundedDialog(context, R.layout.dialog_about);
        com.design.nova.studio.utils.AppThemeManager.StudioTheme theme =
                com.design.nova.studio.utils.AppThemeManager.getCurrent(context);
        float d = context.getResources().getDisplayMetrics().density;

        TextView versionBadge = dialog.findViewById(R.id.txtAboutVersion);
        if (versionBadge != null) {
            versionBadge.setTextColor(theme.accent);
            versionBadge.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                    theme.accentSoft, theme.divider, Math.round(14 * d), 0));
        }

        View btnTelegram = dialog.findViewById(R.id.btnAboutTelegram);
        if (btnTelegram != null) {
            btnTelegram.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                    0xFFF0F9FF, 0xFFBAE6FD, Math.round(14 * d), Math.round(1 * d)));
            if (btnTelegram instanceof android.view.ViewGroup && ((android.view.ViewGroup) btnTelegram).getChildCount() > 0) {
                View iconBox = ((android.view.ViewGroup) btnTelegram).getChildAt(0);
                iconBox.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                        0xFF0284C7, 0xFF0284C7, Math.round(12 * d), 0));
            }
            btnTelegram.setOnClickListener(v -> openExternalUrl(context,
                    context.getString(R.string.about_telegram_url)));
        }

        View btnYoutube = dialog.findViewById(R.id.btnAboutYoutube);
        if (btnYoutube != null) {
            btnYoutube.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                    0xFFFEF2F2, 0xFFFECACA, Math.round(14 * d), Math.round(1 * d)));
            if (btnYoutube instanceof android.view.ViewGroup && ((android.view.ViewGroup) btnYoutube).getChildCount() > 0) {
                View iconBox = ((android.view.ViewGroup) btnYoutube).getChildAt(0);
                iconBox.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                        0xFFDC2626, 0xFFDC2626, Math.round(12 * d), 0));
            }
            btnYoutube.setOnClickListener(v -> openExternalUrl(context,
                    context.getString(R.string.about_youtube_url)));
        }

        View closeBtn = dialog.findViewById(R.id.btnAboutClose);
        if (closeBtn != null) {
            closeBtn.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                    theme.accent, theme.accent, Math.round(24 * d), 0));
            closeBtn.setOnClickListener(v -> dialog.dismiss());
        }

        try {
            dialog.show();
            sizeDialogWidth(dialog, context, 0.90f);
        } catch (WindowManager.BadTokenException ignored) {
        }
    }

    private static void openExternalUrl(@NonNull Context context, @NonNull String url) {
        try {
            android.content.Intent intent = new android.content.Intent(
                    android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url));
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            android.widget.Toast.makeText(context,
                    "Unable to open link: " + url, android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private static void bindPresetChip(
            Context context,
            TextView chip,
            TextView[] allChips,
            EditText inputW,
            EditText inputH,
            int w,
            int h
    ) {
        chip.setOnClickListener(v -> {
            for (TextView other : allChips) {
                other.setBackgroundResource(R.drawable.bg_pill_subtle);
                other.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
            }
            chip.setBackgroundResource(R.drawable.bg_pill_accent_soft);
            chip.setTextColor(ContextCompat.getColor(context, R.color.accent_primary));
            inputW.setText(String.valueOf(w));
            inputH.setText(String.valueOf(h));
        });
    }

    private static int parsePositive(String value, int fallback) {
        try {
            int parsed = Integer.parseInt(value.trim());
            return Math.max(100, Math.min(parsed, 8000));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static Dialog createRoundedDialog(Context context, int layoutRes) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(context).inflate(layoutRes, null, false);
        dialog.setContentView(view);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        return dialog;
    }

    private static void sizeDialogWidth(Dialog dialog, Context context, float fraction) {
        Window window = dialog.getWindow();
        if (window == null) return;
        int maxWidth = Math.round(460f * context.getResources().getDisplayMetrics().density);
        int targetWidth = Math.min(
                maxWidth,
                Math.round(context.getResources().getDisplayMetrics().widthPixels * fraction)
        );
        window.setLayout(targetWidth, WindowManager.LayoutParams.WRAP_CONTENT);
    }
}
