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
                new ShapeOption(R.string.shape_custom, R.drawable.shape_custom)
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
        EditText inputWidth = dialog.findViewById(R.id.inputCanvasWidth);
        EditText inputHeight = dialog.findViewById(R.id.inputCanvasHeight);
        inputWidth.setText(String.valueOf(currentWidth));
        inputHeight.setText(String.valueOf(currentHeight));

        TextView presetSquare = dialog.findViewById(R.id.presetSizeSquare);
        TextView presetPortrait = dialog.findViewById(R.id.presetSizePortrait);
        TextView presetStory = dialog.findViewById(R.id.presetSizeStory);
        TextView presetLandscape = dialog.findViewById(R.id.presetSizeLandscape);
        TextView presetPost = dialog.findViewById(R.id.presetSizePost);
        TextView presetBanner = dialog.findViewById(R.id.presetSizeBanner);

        TextView[] allPresets = new TextView[]{
                presetSquare, presetPortrait, presetStory,
                presetLandscape, presetPost, presetBanner
        };

        bindPresetChip(context, presetSquare, allPresets, inputWidth, inputHeight, 1080, 1080);
        bindPresetChip(context, presetPortrait, allPresets, inputWidth, inputHeight, 1080, 1350);
        bindPresetChip(context, presetStory, allPresets, inputWidth, inputHeight, 1080, 1920);
        bindPresetChip(context, presetLandscape, allPresets, inputWidth, inputHeight, 1280, 720);
        bindPresetChip(context, presetPost, allPresets, inputWidth, inputHeight, 1200, 800);
        bindPresetChip(context, presetBanner, allPresets, inputWidth, inputHeight, 1600, 800);

        dialog.findViewById(R.id.btnSizeCancel).setOnClickListener(v -> dialog.dismiss());
        dialog.findViewById(R.id.btnSizeApply).setOnClickListener(v -> {
            int w = parsePositive(inputWidth.getText().toString(), currentWidth);
            int h = parsePositive(inputHeight.getText().toString(), currentHeight);
            dialog.dismiss();
            callback.onSizeSelected(w, h);
        });

        dialog.show();
        sizeDialogWidth(dialog, context, 0.90f);
    }

    public static void showAboutDialog(@NonNull Context context) {
        Dialog dialog = createRoundedDialog(context, R.layout.dialog_about);
        dialog.findViewById(R.id.btnAboutClose).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
        sizeDialogWidth(dialog, context, 0.88f);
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
