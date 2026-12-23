package com.design.nova.studio.dialogs;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.design.nova.studio.R;
import com.design.nova.studio.canvas.LayerRenderer;
import com.design.nova.studio.models.ColorSpec;
import com.design.nova.studio.models.ImageAdjustments;
import com.design.nova.studio.models.ImageLayer;
import com.design.nova.studio.utils.AppThemeManager;
import com.design.nova.studio.utils.AssetUtils;

import java.util.Locale;

/**
 * Interactive Eyedropper Pen Background / Color Removal dialog.
 * Works on both imported photos and merged layers converted from 2+ objects.
 * Dragging the pen/eyedropper reticle over any color samples that pixel and removes it live
 * with smooth anti-aliased edge feathering. Auto-applies on dismiss/Back/tap-outside.
 */
public final class RemoveBgDialog {

    private RemoveBgDialog() {
    }

    public static void show(@NonNull Context ctx, @NonNull ImageLayer layer,
                            @NonNull Runnable onLiveChange,
                            @NonNull Runnable onCommit,
                            @NonNull Runnable onResetRestore) {
        ImageAdjustments adj = layer.adjustments;
        Bitmap loaded = loadLayerPreviewBitmap(layer);
        if (loaded == null) return;

        // Keep an untouched preview copy scaled down for smooth 60fps interactive color picking
        final Bitmap baseBmp = scaleToMax(loaded, 520);
        if (loaded != baseBmp) {
            // Do not recycle cached bitmaps returned by AssetUtils; only recycle temp emoji bitmaps
            if (layer.stickerEmoji != null && !layer.stickerEmoji.isEmpty() && !loaded.isRecycled()) {
                loaded.recycle();
            }
        }

        final boolean initialEnabled = adj.eraseColorEnabled;
        final int initialColor = adj.eraseColorValue;
        final float initialTolerance = adj.eraseColorTolerance;

        AppThemeManager.StudioTheme theme = AppThemeManager.getCurrent(ctx);

        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(ctx, 16), dp(ctx, 14), dp(ctx, 16), dp(ctx, 14));
        root.setBackground(AppThemeManager.createRoundedPill(
                theme.surfacePrimary, theme.divider, dp(ctx, 22), dp(ctx, 1)));

        // Header Row: Title + ON/OFF Switch
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(ctx);
        title.setText("Remove BG");
        title.setTextSize(17);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        SwitchCompat enableSwitch = new SwitchCompat(ctx);
        enableSwitch.setChecked(adj.eraseColorEnabled);
        enableSwitch.setText(adj.eraseColorEnabled ? "On" : "Off");
        enableSwitch.setSwitchPadding(dp(ctx, 6));
        enableSwitch.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        enableSwitch.setContentDescription("Toggle background removal");
        header.addView(enableSwitch);
        root.addView(header);

        // Live color readout + instruction chip
        LinearLayout infoRow = new LinearLayout(ctx);
        infoRow.setOrientation(LinearLayout.HORIZONTAL);
        infoRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        infoLp.topMargin = dp(ctx, 8);
        infoRow.setLayoutParams(infoLp);

        View swatchView = new View(ctx);
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(dp(ctx, 22), dp(ctx, 22));
        swatchView.setLayoutParams(swLp);
        infoRow.addView(swatchView);

        TextView hexText = new TextView(ctx);
        hexText.setTextSize(12);
        hexText.setTypeface(null, Typeface.BOLD);
        hexText.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        LinearLayout.LayoutParams hxLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hxLp.leftMargin = dp(ctx, 8);
        hexText.setLayoutParams(hxLp);
        infoRow.addView(hexText);

        TextView hintText = new TextView(ctx);
        hintText.setText(" • Drag pen on any color");
        hintText.setTextSize(12);
        hintText.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        infoRow.addView(hintText);
        root.addView(infoRow);

        // Interactive Checkerboard + Eyedropper Pen Preview
        EyedropperPreviewView preview = new EyedropperPreviewView(ctx, baseBmp, adj, theme.accent);
        LinearLayout.LayoutParams prevLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 276));
        prevLp.topMargin = dp(ctx, 10);
        preview.setLayoutParams(prevLp);
        root.addView(preview);

        // Action Pills Row: Eyedropper Pen | Pick Color | Reset
        LinearLayout pillRow = new LinearLayout(ctx);
        pillRow.setOrientation(LinearLayout.HORIZONTAL);
        pillRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams pillRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pillRowLp.topMargin = dp(ctx, 10);
        pillRow.setLayoutParams(pillRowLp);

        LinearLayout penBtn = new LinearLayout(ctx);
        penBtn.setOrientation(LinearLayout.HORIZONTAL);
        penBtn.setGravity(Gravity.CENTER);
        penBtn.setMinimumHeight(dp(ctx, 42));
        penBtn.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
        ImageView penIcon = new ImageView(ctx);
        penIcon.setImageResource(R.drawable.ic_eyedropper);
        penIcon.setContentDescription("Eyedropper pen");
        penBtn.addView(penIcon, new LinearLayout.LayoutParams(dp(ctx, 18), dp(ctx, 18)));
        TextView penLabel = new TextView(ctx);
        penLabel.setText("Pick Pen");
        penLabel.setTextSize(12.5f);
        penLabel.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams plLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plLp.leftMargin = dp(ctx, 6);
        penBtn.addView(penLabel, plLp);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(0, dp(ctx, 42), 1.3f);
        pillRow.addView(penBtn, pbLp);

        TextView colorBtn = new TextView(ctx);
        colorBtn.setText("Color");
        colorBtn.setTextSize(12.5f);
        colorBtn.setTypeface(null, Typeface.BOLD);
        colorBtn.setGravity(Gravity.CENTER);
        colorBtn.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        colorBtn.setBackground(AppThemeManager.createRoundedPill(
                theme.surfaceWorkspace, theme.divider, dp(ctx, 12), dp(ctx, 1)));
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(0, dp(ctx, 42), 1f);
        cbLp.leftMargin = dp(ctx, 8);
        pillRow.addView(colorBtn, cbLp);

        TextView resetBtn = new TextView(ctx);
        resetBtn.setText("Reset");
        resetBtn.setTextSize(12.5f);
        resetBtn.setTypeface(null, Typeface.BOLD);
        resetBtn.setGravity(Gravity.CENTER);
        resetBtn.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        resetBtn.setBackground(AppThemeManager.createRoundedPill(
                theme.surfaceWorkspace, theme.divider, dp(ctx, 12), dp(ctx, 1)));
        LinearLayout.LayoutParams rbLp = new LinearLayout.LayoutParams(0, dp(ctx, 42), 0.9f);
        rbLp.leftMargin = dp(ctx, 8);
        pillRow.addView(resetBtn, rbLp);
        root.addView(pillRow);

        // Tolerance Slider Row with - / + steppers
        LinearLayout tolLabelRow = new LinearLayout(ctx);
        tolLabelRow.setOrientation(LinearLayout.HORIZONTAL);
        tolLabelRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams tlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlLp.topMargin = dp(ctx, 12);
        tolLabelRow.setLayoutParams(tlLp);

        TextView tolTitle = new TextView(ctx);
        tolTitle.setText("Tolerance");
        tolTitle.setTextSize(13);
        tolTitle.setTypeface(null, Typeface.BOLD);
        tolTitle.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        tolLabelRow.addView(tolTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tolVal = new TextView(ctx);
        tolVal.setTextSize(13);
        tolVal.setTypeface(null, Typeface.BOLD);
        tolVal.setTextColor(theme.accent);
        tolLabelRow.addView(tolVal);
        root.addView(tolLabelRow);

        LinearLayout sliderRow = new LinearLayout(ctx);
        sliderRow.setOrientation(LinearLayout.HORIZONTAL);
        sliderRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srLp.topMargin = dp(ctx, 4);
        sliderRow.setLayoutParams(srLp);

        TextView minusBtn = stepBtn(ctx, "−", theme);
        SeekBar seek = new SeekBar(ctx);
        seek.setMax(80); // 5..85
        int startTol = Math.max(5, Math.min(85, Math.round(adj.eraseColorTolerance)));
        seek.setProgress(startTol - 5);
        TextView plusBtn = stepBtn(ctx, "+", theme);

        sliderRow.addView(minusBtn, new LinearLayout.LayoutParams(dp(ctx, 40), dp(ctx, 40)));
        sliderRow.addView(seek, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        sliderRow.addView(plusBtn, new LinearLayout.LayoutParams(dp(ctx, 40), dp(ctx, 40)));
        root.addView(sliderRow);

        // Done Button
        TextView doneBtn = new TextView(ctx);
        doneBtn.setText("Done");
        doneBtn.setTextSize(14);
        doneBtn.setTypeface(null, Typeface.BOLD);
        doneBtn.setGravity(Gravity.CENTER);
        doneBtn.setTextColor(Color.WHITE);
        doneBtn.setBackground(AppThemeManager.createRoundedPill(theme.accent, theme.accent, dp(ctx, 14), 0));
        LinearLayout.LayoutParams dbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 46));
        dbLp.topMargin = dp(ctx, 14);
        doneBtn.setLayoutParams(dbLp);
        root.addView(doneBtn);

        final boolean[] penActive = {true};
        final boolean[] resetPressed = {false};

        Runnable syncVisuals = () -> {
            GradientDrawable sw = new GradientDrawable();
            sw.setShape(GradientDrawable.OVAL);
            sw.setColor(adj.eraseColorValue | 0xFF000000);
            sw.setStroke(dp(ctx, 1.5f), Color.parseColor("#CBD5E1"));
            swatchView.setBackground(sw);
            hexText.setText(String.format(Locale.US, "#%06X", adj.eraseColorValue & 0xFFFFFF));

            if (enableSwitch.isChecked() != adj.eraseColorEnabled) {
                enableSwitch.setChecked(adj.eraseColorEnabled);
            }
            enableSwitch.setText(adj.eraseColorEnabled ? "On" : "Off");

            int tolInt = Math.max(5, Math.min(85, Math.round(adj.eraseColorTolerance)));
            tolVal.setText(tolInt + "%");
            if (seek.getProgress() != tolInt - 5) {
                seek.setProgress(tolInt - 5);
            }

            // Strictly gate Tolerance controls & pen UI behind the top ON/OFF switch
            boolean en = adj.eraseColorEnabled;
            seek.setEnabled(en);
            minusBtn.setEnabled(en);
            plusBtn.setEnabled(en);
            colorBtn.setEnabled(en);
            sliderRow.setAlpha(en ? 1f : 0.40f);
            tolTitle.setAlpha(en ? 1f : 0.50f);
            tolVal.setAlpha(en ? 1f : 0.50f);
            colorBtn.setAlpha(en ? 1f : 0.45f);
            hintText.setText(en ? " • Drag pen on any color" : " • Turn switch On first");

            // Style Pick Pen button
            if (penActive[0] && en) {
                penBtn.setBackground(AppThemeManager.createRoundedPill(theme.accentSoft, theme.accent, dp(ctx, 12), dp(ctx, 1.5f)));
                penLabel.setTextColor(theme.accent);
                penIcon.setColorFilter(theme.accent);
            } else {
                penBtn.setBackground(AppThemeManager.createRoundedPill(theme.surfaceWorkspace, theme.divider, dp(ctx, 12), dp(ctx, 1)));
                penLabel.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
                penIcon.setColorFilter(ContextCompat.getColor(ctx, R.color.text_primary));
            }
            penBtn.setAlpha(en ? 1f : 0.55f);
            preview.setPenActive(penActive[0] && en);
            preview.rebuildPreview();
        };

        preview.setListener(new EyedropperPreviewView.Listener() {
            @Override
            public void onColorPicked(int pickedColor, boolean finished) {
                if (!adj.eraseColorEnabled) return;
                adj.eraseColorValue = pickedColor | 0xFF000000;
                syncVisuals.run();
                if (finished) {
                    onLiveChange.run();
                }
            }
        });

        enableSwitch.setOnCheckedChangeListener((btn, checked) -> {
            adj.eraseColorEnabled = checked;
            syncVisuals.run();
            onLiveChange.run();
        });

        penBtn.setOnClickListener(v -> {
            if (!adj.eraseColorEnabled) {
                android.widget.Toast.makeText(ctx, "Turn switch ON first", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            penActive[0] = !penActive[0];
            syncVisuals.run();
        });

        colorBtn.setOnClickListener(v -> {
            if (!adj.eraseColorEnabled) return;
            ColorPickerDialog.show(ctx, "Color to Remove",
                    ColorSpec.solid(adj.eraseColorValue), false, c -> {
                        adj.eraseColorValue = c.solidColor | 0xFF000000;
                        syncVisuals.run();
                        onLiveChange.run();
                    });
        });

        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser || !adj.eraseColorEnabled) return;
                adj.eraseColorTolerance = progress + 5;
                syncVisuals.run();
            }

            @Override public void onStartTrackingTouch(SeekBar sb) {}

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
                if (!adj.eraseColorEnabled) return;
                onLiveChange.run();
            }
        });

        minusBtn.setOnClickListener(v -> {
            if (!adj.eraseColorEnabled) return;
            adj.eraseColorTolerance = Math.max(5f, adj.eraseColorTolerance - 3f);
            syncVisuals.run();
            onLiveChange.run();
        });
        plusBtn.setOnClickListener(v -> {
            if (!adj.eraseColorEnabled) return;
            adj.eraseColorTolerance = Math.min(85f, adj.eraseColorTolerance + 3f);
            syncVisuals.run();
            onLiveChange.run();
        });

        resetBtn.setOnClickListener(v -> {
            resetPressed[0] = true;
            adj.eraseColorEnabled = initialEnabled;
            adj.eraseColorValue = initialColor;
            adj.eraseColorTolerance = initialTolerance;
            dialog.dismiss();
            onResetRestore.run();
        });

        doneBtn.setOnClickListener(v -> dialog.dismiss());

        // Auto-apply changes when dismissing via Done, Back button, or tapping outside
        dialog.setOnDismissListener(d -> {
            preview.release();
            if (!baseBmp.isRecycled()) {
                baseBmp.recycle();
            }
            if (!resetPressed[0]) {
                onLiveChange.run();
                onCommit.run();
            }
        });

        // Initial render
        syncVisuals.run();

        dialog.setContentView(root);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = Math.round(ctx.getResources().getDisplayMetrics().widthPixels * 0.92f);
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.28f);
        }
        dialog.show();
    }

    @Nullable
    private static Bitmap loadLayerPreviewBitmap(ImageLayer layer) {
        if (layer.stickerEmoji != null && !layer.stickerEmoji.isEmpty()) {
            int sz = 400;
            Bitmap emoBmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
            Canvas ec = new Canvas(emoBmp);
            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
            tp.setTextSize(sz * 0.72f);
            tp.setTextAlign(Paint.Align.CENTER);
            Paint.FontMetrics fm = tp.getFontMetrics();
            ec.drawText(layer.stickerEmoji, sz * 0.5f,
                    sz * 0.5f - (fm.ascent + fm.descent) * 0.5f, tp);
            return emoBmp;
        }
        return AssetUtils.loadBitmapCached(layer.assetPath, 960);
    }

    private static Bitmap scaleToMax(Bitmap src, int maxDim) {
        int maxSide = Math.max(src.getWidth(), src.getHeight());
        if (maxSide <= maxDim) {
            return src.copy(Bitmap.Config.ARGB_8888, false);
        }
        float ratio = maxDim / (float) maxSide;
        int w = Math.max(1, Math.round(src.getWidth() * ratio));
        int h = Math.max(1, Math.round(src.getHeight() * ratio));
        return Bitmap.createScaledBitmap(src, w, h, true);
    }

    private static TextView stepBtn(Context ctx, String label, AppThemeManager.StudioTheme theme) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextSize(18);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        tv.setBackground(AppThemeManager.createRoundedPill(
                theme.surfaceWorkspace, theme.divider, dp(ctx, 12), dp(ctx, 1)));
        return tv;
    }

    private static int dp(Context ctx, float v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    /**
     * Interactive preview canvas with checkerboard transparency backdrop and draggable eyedropper pen.
     */
    private static class EyedropperPreviewView extends View {

        interface Listener {
            void onColorPicked(int pickedColor, boolean finished);
        }

        private final Bitmap baseBmp;
        private final ImageAdjustments adj;
        private final int accentColor;
        private final Drawable penDrawable;
        private Bitmap processedBmp;
        private Listener listener;
        private boolean penActive = true;
        private boolean dragging = false;

        private final Rect srcRect = new Rect();
        private final RectF dstRect = new RectF();
        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint checkerA = new Paint();
        private final Paint checkerB = new Paint();
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringOuter = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringColor = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringInner = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipPath = new Path();

        // Reticle normalized inside dstRect (0..1)
        private float reticleNx = 0.5f;
        private float reticleNy = 0.5f;
        private int hoveredColor = Color.WHITE;

        EyedropperPreviewView(Context ctx, Bitmap baseBmp, ImageAdjustments adj, int accentColor) {
            super(ctx);
            this.baseBmp = baseBmp;
            this.adj = adj;
            this.accentColor = accentColor;
            this.hoveredColor = adj.eraseColorValue | 0xFF000000;

            Drawable d = ContextCompat.getDrawable(ctx, R.drawable.ic_eyedropper);
            this.penDrawable = d != null ? DrawableCompat.wrap(d.mutate()) : null;

            checkerA.setColor(Color.parseColor("#FFFFFF"));
            checkerB.setColor(Color.parseColor("#E5E7EB"));

            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dp(ctx, 1));
            borderPaint.setColor(Color.parseColor("#CBD5E1"));

            ringOuter.setStyle(Paint.Style.STROKE);
            ringOuter.setStrokeWidth(dp(ctx, 4.5f));
            ringOuter.setColor(Color.WHITE);
            ringOuter.setShadowLayer(dp(ctx, 3), 0, dp(ctx, 1), Color.argb(90, 0, 0, 0));

            ringColor.setStyle(Paint.Style.STROKE);
            ringColor.setStrokeWidth(dp(ctx, 3f));

            ringInner.setStyle(Paint.Style.STROKE);
            ringInner.setStrokeWidth(dp(ctx, 1.5f));
            ringInner.setColor(Color.parseColor("#111827"));

            setLayerType(LAYER_TYPE_SOFTWARE, null);
        }

        void setListener(Listener l) {
            this.listener = l;
        }

        void setPenActive(boolean active) {
            this.penActive = active;
            invalidate();
        }

        void rebuildPreview() {
            if (processedBmp != null && processedBmp != baseBmp && !processedBmp.isRecycled()) {
                processedBmp.recycle();
            }
            if (adj.eraseColorEnabled) {
                processedBmp = LayerRenderer.applyEraseColor(
                        baseBmp, adj.eraseColorValue, adj.eraseColorTolerance, 480);
            } else {
                processedBmp = baseBmp;
            }
            invalidate();
        }

        void release() {
            if (processedBmp != null && processedBmp != baseBmp && !processedBmp.isRecycled()) {
                processedBmp.recycle();
            }
            processedBmp = null;
        }

        private void computeRects(int vw, int vh) {
            int cw = baseBmp.getWidth();
            int ch = baseBmp.getHeight();
            int sx = Math.max(0, Math.round(adj.cropLeft * cw));
            int sy = Math.max(0, Math.round(adj.cropTop * ch));
            int sr = Math.min(cw, Math.max(sx + 1, Math.round(adj.cropRight * cw)));
            int sb = Math.min(ch, Math.max(sy + 1, Math.round(adj.cropBottom * ch)));
            srcRect.set(sx, sy, sr, sb);

            float cropW = Math.max(1f, sr - sx);
            float cropH = Math.max(1f, sb - sy);
            float pad = dp(getContext(), 10);
            float availW = Math.max(1f, vw - pad * 2f);
            float availH = Math.max(1f, vh - pad * 2f);
            float scale = Math.min(availW / cropW, availH / cropH);
            float dw = cropW * scale;
            float dh = cropH * scale;
            float left = (vw - dw) * 0.5f;
            float top = (vh - dh) * 0.5f;
            dstRect.set(left, top, left + dw, top + dh);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            int vw = getWidth();
            int vh = getHeight();
            if (vw <= 0 || vh <= 0) return;

            float radius = dp(getContext(), 14);
            clipPath.reset();
            clipPath.addRoundRect(0, 0, vw, vh, radius, radius, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clipPath);

            // Subtle checkerboard so removed background clearly shows transparency
            int tile = dp(getContext(), 12);
            for (int y = 0; y < vh; y += tile) {
                for (int x = 0; x < vw; x += tile) {
                    boolean even = ((x / tile) + (y / tile)) % 2 == 0;
                    canvas.drawRect(x, y, x + tile, y + tile, even ? checkerA : checkerB);
                }
            }

            computeRects(vw, vh);

            Bitmap toDraw = processedBmp != null ? processedBmp : baseBmp;
            if (!toDraw.isRecycled()) {
                // Scale srcRect if processedBmp has different dimensions than baseBmp
                Rect drawSrc = new Rect(
                        Math.round(adj.cropLeft * toDraw.getWidth()),
                        Math.round(adj.cropTop * toDraw.getHeight()),
                        Math.max(1, Math.round(adj.cropRight * toDraw.getWidth())),
                        Math.max(1, Math.round(adj.cropBottom * toDraw.getHeight()))
                );
                canvas.save();
                if (adj.flipH || adj.flipV) {
                    canvas.scale(adj.flipH ? -1f : 1f, adj.flipV ? -1f : 1f,
                            dstRect.centerX(), dstRect.centerY());
                }
                canvas.drawBitmap(toDraw, drawSrc, dstRect, bmpPaint);
                canvas.restore();
            }

            // Draw interactive Eyedropper Pen Reticle
            if (penActive) {
                float rx = dstRect.left + reticleNx * dstRect.width();
                float ry = dstRect.top + reticleNy * dstRect.height();
                float rOuter = dp(getContext(), dragging ? 20 : 16);

                ringColor.setColor(hoveredColor | 0xFF000000);
                canvas.drawCircle(rx, ry, rOuter, ringOuter);
                canvas.drawCircle(rx, ry, rOuter - dp(getContext(), 1.5f), ringColor);
                canvas.drawCircle(rx, ry, dp(getContext(), 3.5f), ringInner);

                // Precision crosshair ticks
                float tick = dp(getContext(), 5);
                canvas.drawLine(rx - rOuter - tick, ry, rx - rOuter + dp(getContext(), 2), ry, ringInner);
                canvas.drawLine(rx + rOuter - dp(getContext(), 2), ry, rx + rOuter + tick, ry, ringInner);
                canvas.drawLine(rx, ry - rOuter - tick, rx, ry - rOuter + dp(getContext(), 2), ringInner);
                canvas.drawLine(rx, ry + rOuter - dp(getContext(), 2), rx, ry + rOuter + tick, ringInner);

                // Floating Eyedropper Pen badge above-right of the reticle tip
                if (penDrawable != null) {
                    int iconSz = dp(getContext(), 26);
                    int ix = Math.round(Math.min(vw - iconSz - dp(getContext(), 4), rx + dp(getContext(), 6)));
                    int iy = Math.round(Math.max(dp(getContext(), 4), ry - rOuter - iconSz + dp(getContext(), 6)));
                    Paint pillBg = new Paint(Paint.ANTI_ALIAS_FLAG);
                    pillBg.setColor(Color.WHITE);
                    pillBg.setShadowLayer(dp(getContext(), 3), 0, dp(getContext(), 1), Color.argb(95, 0, 0, 0));
                    float cx = ix + iconSz * 0.5f;
                    float cy = iy + iconSz * 0.5f;
                    canvas.drawCircle(cx, cy, iconSz * 0.56f, pillBg);

                    Paint accentRing = new Paint(Paint.ANTI_ALIAS_FLAG);
                    accentRing.setStyle(Paint.Style.STROKE);
                    accentRing.setStrokeWidth(dp(getContext(), 1.5f));
                    accentRing.setColor(accentColor);
                    canvas.drawCircle(cx, cy, iconSz * 0.56f, accentRing);

                    DrawableCompat.setTint(penDrawable, accentColor);
                    int pad = dp(getContext(), 5);
                    penDrawable.setBounds(ix + pad, iy + pad, ix + iconSz - pad, iy + iconSz - pad);
                    penDrawable.draw(canvas);
                }
            }

            canvas.restore();
            canvas.drawRoundRect(0.5f, 0.5f, vw - 0.5f, vh - 0.5f, radius, radius, borderPaint);
        }

        @SuppressLint("ClickableViewAccessibility")
        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!penActive || dstRect.width() <= 1f || dstRect.height() <= 1f) {
                return super.onTouchEvent(event);
            }
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                getParent().requestDisallowInterceptTouchEvent(true);
                dragging = true;
                sampleAt(event.getX(), event.getY(), false);
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                sampleAt(event.getX(), event.getY(), false);
                return true;
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                dragging = false;
                sampleAt(event.getX(), event.getY(), true);
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            }
            return super.onTouchEvent(event);
        }

        private void sampleAt(float x, float y, boolean finished) {
            reticleNx = Math.max(0f, Math.min(1f, (x - dstRect.left) / dstRect.width()));
            reticleNy = Math.max(0f, Math.min(1f, (y - dstRect.top) / dstRect.height()));

            float u = adj.flipH ? (1f - reticleNx) : reticleNx;
            float v = adj.flipV ? (1f - reticleNy) : reticleNy;
            int px = srcRect.left + Math.round(u * Math.max(1, srcRect.width() - 1));
            int py = srcRect.top + Math.round(v * Math.max(1, srcRect.height() - 1));
            px = Math.max(0, Math.min(baseBmp.getWidth() - 1, px));
            py = Math.max(0, Math.min(baseBmp.getHeight() - 1, py));

            int c = baseBmp.getPixel(px, py);
            int alpha = (c >>> 24) & 0xFF;
            if (alpha > 20) {
                hoveredColor = c | 0xFF000000;
                if (listener != null) {
                    listener.onColorPicked(hoveredColor, finished);
                }
            } else {
                invalidate();
            }
        }
    }
}
