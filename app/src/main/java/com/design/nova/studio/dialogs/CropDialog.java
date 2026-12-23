package com.design.nova.studio.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.design.nova.studio.R;
import com.design.nova.studio.models.ImageLayer;
import com.design.nova.studio.utils.AssetUtils;

/**
 * Interactive non-destructive Image Crop & Flip dialog with aspect ratio presets.
 */
public final class CropDialog {

    public interface Callback {
        void onApplied(float l, float t, float r, float b, boolean flipH, boolean flipV, float rotDelta);
    }

    private CropDialog() {
    }

    public static void show(@NonNull Context ctx, @NonNull ImageLayer layer, @NonNull Callback cb) {
        Bitmap bmp = AssetUtils.loadBitmapCached(layer.assetPath, 960);
        if (bmp == null) return;

        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        final boolean[] flipH = {layer.adjustments.flipH};
        final boolean[] flipV = {layer.adjustments.flipV};
        final float[] rotDelta = {0f};

        int pad = dp(ctx, 16);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_card_rounded);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(ctx);
        title.setText("Crop & Flip Image");
        title.setTextSize(16);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        root.addView(title);

        CropOverlayView cropView = new CropOverlayView(ctx, bmp,
                layer.adjustments.cropLeft, layer.adjustments.cropTop,
                layer.adjustments.cropRight, layer.adjustments.cropBottom);
        LinearLayout.LayoutParams cvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 280));
        cvLp.topMargin = dp(ctx, 10);
        root.addView(cropView, cvLp);

        // Aspect ratios row
        LinearLayout aspectRow = new LinearLayout(ctx);
        aspectRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams arLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        arLp.topMargin = dp(ctx, 10);
        aspectRow.setLayoutParams(arLp);
        String[] labels = {"Free", "1:1", "4:3", "16:9", "3:4"};
        float[] ratios = {0f, 1f, 4f / 3f, 16f / 9f, 3f / 4f};
        for (int i = 0; i < labels.length; i++) {
            float r = ratios[i];
            TextView chip = smallBtn(ctx, labels[i]);
            chip.setOnClickListener(v -> cropView.setAspectRatio(r));
            aspectRow.addView(chip, new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f));
        }
        root.addView(aspectRow);

        // Flip / Rotate / Reset row
        LinearLayout toolsRow = new LinearLayout(ctx);
        toolsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trLp.topMargin = dp(ctx, 8);
        toolsRow.setLayoutParams(trLp);

        TextView btnFlipH = smallBtn(ctx, "Flip H");
        TextView btnFlipV = smallBtn(ctx, "Flip V");
        TextView btnRot90 = smallBtn(ctx, "Rot 90°");
        TextView btnReset = smallBtn(ctx, "Reset");
        btnFlipH.setOnClickListener(v -> { flipH[0] = !flipH[0]; cropView.setFlip(flipH[0], flipV[0]); });
        btnFlipV.setOnClickListener(v -> { flipV[0] = !flipV[0]; cropView.setFlip(flipH[0], flipV[0]); });
        btnRot90.setOnClickListener(v -> rotDelta[0] = (rotDelta[0] + 90f) % 360f);
        btnReset.setOnClickListener(v -> {
            flipH[0] = false;
            flipV[0] = false;
            rotDelta[0] = 0f;
            cropView.resetCrop();
        });
        toolsRow.addView(btnFlipH, new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f));
        toolsRow.addView(btnFlipV, new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f));
        toolsRow.addView(btnRot90, new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f));
        toolsRow.addView(btnReset, new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f));
        root.addView(toolsRow);

        // Actions
        LinearLayout actions = new LinearLayout(ctx);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        aLp.topMargin = dp(ctx, 14);
        actions.setLayoutParams(aLp);

        final boolean[] handled = {false};
        Runnable commitCrop = () -> {
            if (handled[0]) return;
            handled[0] = true;
            cb.onApplied(cropView.cropL, cropView.cropT, cropView.cropR, cropView.cropB,
                    flipH[0], flipV[0], rotDelta[0]);
        };
        TextView cancel = pill(ctx, ctx.getString(R.string.action_cancel), false);
        TextView apply = pill(ctx, "Done", true);
        cancel.setOnClickListener(v -> { handled[0] = true; dialog.dismiss(); });
        apply.setOnClickListener(v -> { dialog.dismiss(); commitCrop.run(); });
        dialog.setOnCancelListener(di -> commitCrop.run());
        actions.addView(cancel, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 44)));
        LinearLayout.LayoutParams appLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 44));
        appLp.leftMargin = dp(ctx, 8);
        actions.addView(apply, appLp);
        root.addView(actions);

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int tw = Math.min(dp(ctx, 430), Math.round(ctx.getResources().getDisplayMetrics().widthPixels * 0.92f));
            w.setLayout(tw, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private static TextView smallBtn(Context ctx, String t) {
        TextView tv = new TextView(ctx);
        tv.setText(t);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(11.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setBackgroundResource(R.drawable.bg_pill_subtle);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        return tv;
    }

    private static TextView pill(Context ctx, String t, boolean primary) {
        TextView tv = new TextView(ctx);
        tv.setText(t);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(13);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(dp(ctx, 20), 0, dp(ctx, 20), 0);
        tv.setBackgroundResource(primary ? R.drawable.bg_pill_primary : R.drawable.bg_pill_subtle);
        tv.setTextColor(ContextCompat.getColor(ctx, primary ? R.color.text_on_accent : R.color.text_primary));
        return tv;
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    private static class CropOverlayView extends View {
        final Bitmap bmp;
        float cropL, cropT, cropR, cropB;
        boolean flipH, flipV;
        final RectF imgRect = new RectF();
        final Paint scrim = new Paint();
        final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint handle = new Paint(Paint.ANTI_ALIAS_FLAG);
        int dragCorner = -1; // 0=TL,1=TR,2=BR,3=BL,4=MOVE
        float lastX, lastY;

        CropOverlayView(Context ctx, Bitmap bmp, float l, float t, float r, float b) {
            super(ctx);
            this.bmp = bmp;
            this.cropL = l;
            this.cropT = t;
            this.cropR = r;
            this.cropB = b;
            scrim.setColor(Color.argb(140, 15, 23, 42));
            border.setColor(Color.WHITE);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(4f);
            handle.setColor(ContextCompat.getColor(ctx, R.color.accent_primary));
            handle.setStyle(Paint.Style.FILL);
        }

        void setFlip(boolean h, boolean v) { flipH = h; flipV = v; invalidate(); }

        void resetCrop() { cropL = 0; cropT = 0; cropR = 1; cropB = 1; flipH = false; flipV = false; invalidate(); }

        void setAspectRatio(float ratio) {
            if (ratio <= 0f) { resetCrop(); return; }
            float imgRatio = bmp.getWidth() / (float) Math.max(1, bmp.getHeight());
            if (imgRatio > ratio) {
                float normW = ratio / imgRatio;
                cropL = (1f - normW) * 0.5f;
                cropR = 1f - cropL;
                cropT = 0f;
                cropB = 1f;
            } else {
                float normH = imgRatio / ratio;
                cropT = (1f - normH) * 0.5f;
                cropB = 1f - cropT;
                cropL = 0f;
                cropR = 1f;
            }
            invalidate();
        }

        @Override
        protected void onDraw(@NonNull Canvas c) {
            super.onDraw(c);
            c.drawColor(Color.parseColor("#F1F5F9"));
            float vw = getWidth(), vh = getHeight();
            float scale = Math.min(vw / bmp.getWidth(), vh / bmp.getHeight());
            float dw = bmp.getWidth() * scale, dh = bmp.getHeight() * scale;
            imgRect.set((vw - dw) * 0.5f, (vh - dh) * 0.5f, (vw + dw) * 0.5f, (vh + dh) * 0.5f);

            c.save();
            c.scale(flipH ? -1f : 1f, flipV ? -1f : 1f, imgRect.centerX(), imgRect.centerY());
            c.drawBitmap(bmp, null, imgRect, null);
            c.restore();

            float cl = imgRect.left + cropL * imgRect.width();
            float ct = imgRect.top + cropT * imgRect.height();
            float cr = imgRect.left + cropR * imgRect.width();
            float cb = imgRect.top + cropB * imgRect.height();

            // Scrim outside crop box
            c.drawRect(imgRect.left, imgRect.top, imgRect.right, ct, scrim);
            c.drawRect(imgRect.left, cb, imgRect.right, imgRect.bottom, scrim);
            c.drawRect(imgRect.left, ct, cl, cb, scrim);
            c.drawRect(cr, ct, imgRect.right, cb, scrim);

            c.drawRect(cl, ct, cr, cb, border);
            float hr = 14f;
            c.drawCircle(cl, ct, hr, handle);
            c.drawCircle(cr, ct, hr, handle);
            c.drawCircle(cr, cb, hr, handle);
            c.drawCircle(cl, cb, hr, handle);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float cl = imgRect.left + cropL * imgRect.width();
            float ct = imgRect.top + cropT * imgRect.height();
            float cr = imgRect.left + cropR * imgRect.width();
            float cb = imgRect.top + cropB * imgRect.height();
            float x = e.getX(), y = e.getY();

            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                lastX = x; lastY = y;
                float hit = 42f;
                if (Math.hypot(x - cl, y - ct) < hit) dragCorner = 0;
                else if (Math.hypot(x - cr, y - ct) < hit) dragCorner = 1;
                else if (Math.hypot(x - cr, y - cb) < hit) dragCorner = 2;
                else if (Math.hypot(x - cl, y - cb) < hit) dragCorner = 3;
                else if (x >= cl && x <= cr && y >= ct && y <= cb) dragCorner = 4;
                else dragCorner = -1;
                return true;
            } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE && dragCorner >= 0 && imgRect.width() > 0) {
                float dx = (x - lastX) / imgRect.width();
                float dy = (y - lastY) / imgRect.height();
                lastX = x; lastY = y;
                float minSpan = 0.12f;
                if (dragCorner == 0) { cropL = clamp(cropL + dx, 0, cropR - minSpan); cropT = clamp(cropT + dy, 0, cropB - minSpan); }
                else if (dragCorner == 1) { cropR = clamp(cropR + dx, cropL + minSpan, 1); cropT = clamp(cropT + dy, 0, cropB - minSpan); }
                else if (dragCorner == 2) { cropR = clamp(cropR + dx, cropL + minSpan, 1); cropB = clamp(cropB + dy, cropT + minSpan, 1); }
                else if (dragCorner == 3) { cropL = clamp(cropL + dx, 0, cropR - minSpan); cropB = clamp(cropB + dy, cropT + minSpan, 1); }
                else if (dragCorner == 4) {
                    float w = cropR - cropL, h = cropB - cropT;
                    float nl = clamp(cropL + dx, 0, 1 - w);
                    float nt = clamp(cropT + dy, 0, 1 - h);
                    cropL = nl; cropR = nl + w;
                    cropT = nt; cropB = nt + h;
                }
                invalidate();
                return true;
            }
            return true;
        }

        private float clamp(float v, float min, float max) {
            return Math.max(min, Math.min(max, v));
        }
    }
}
