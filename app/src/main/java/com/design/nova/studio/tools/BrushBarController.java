package com.design.nova.studio.tools;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.design.nova.studio.R;
import com.design.nova.studio.dialogs.ColorPickerDialog;
import com.design.nova.studio.models.ColorSpec;
import com.design.nova.studio.models.DrawStroke;

/**
 * Compact pure-white docked toolbar shown above bottom nav during Freehand Draw or Image Eraser mode.
 */
public class BrushBarController {

    public interface Callback {
        void onBrushChanged(String tool, int color, float size, float opacity);
        void onUndoStroke();
        void onClearStrokes();
        void onDone();
    }

    private final Context ctx;
    private final LinearLayout container;
    private final Callback callback;
    private String activeTool = DrawStroke.TOOL_PEN;
    private int activeColor = Color.parseColor("#2F5AF6");
    private float brushSize = 14f;
    private float opacity = 1f;
    private boolean eraserOnly = false;

    public BrushBarController(Context ctx, Callback callback) {
        this.ctx = ctx;
        this.callback = callback;
        this.container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(ContextCompat.getColor(ctx, R.color.surface_primary));
        container.setPadding(dp(12), dp(8), dp(12), dp(8));
        container.setVisibility(View.GONE);
    }

    public View getView() {
        return container;
    }

    public void show(boolean eraserOnly) {
        this.eraserOnly = eraserOnly;
        this.activeTool = eraserOnly ? DrawStroke.TOOL_ERASER : DrawStroke.TOOL_PEN;
        rebuild();
        container.setVisibility(View.VISIBLE);
        notifyBrush();
    }

    public void hide() {
        container.setVisibility(View.GONE);
    }

    private void rebuild() {
        container.removeAllViews();

        // Row 1: Title + Undo + Clear + Done
        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(ctx);
        title.setText(eraserOnly ? "Eraser Brush" : "Draw Studio");
        title.setTextSize(13.5f);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView btnUndo = pill("Undo", false);
        TextView btnClear = pill("Clear", false);
        TextView btnDone = pill("Done", true);
        btnUndo.setOnClickListener(v -> callback.onUndoStroke());
        btnClear.setOnClickListener(v -> callback.onClearStrokes());
        btnDone.setOnClickListener(v -> callback.onDone());

        top.addView(btnUndo, ml(dp(6), dp(36)));
        top.addView(btnClear, ml(dp(6), dp(36)));
        top.addView(btnDone, ml(dp(6), dp(36)));
        container.addView(top);

        // Row 2: Tool chips (if drawing) + Color button
        if (!eraserOnly) {
            HorizontalScrollView hsv = new HorizontalScrollView(ctx);
            hsv.setHorizontalScrollBarEnabled(false);
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, dp(6), 0, dp(2));

            String[] tools = {
                    DrawStroke.TOOL_PEN, DrawStroke.TOOL_PENCIL,
                    DrawStroke.TOOL_MARKER, DrawStroke.TOOL_SOFT, DrawStroke.TOOL_ERASER
            };
            String[] labels = {"Pen", "Pencil", "Marker", "Soft", "Eraser"};
            for (int i = 0; i < tools.length; i++) {
                String t = tools[i];
                TextView c = pill(labels[i], t.equals(activeTool));
                c.setOnClickListener(v -> {
                    activeTool = t;
                    rebuild();
                    notifyBrush();
                });
                row.addView(c, mr(dp(6), dp(34)));
            }

            TextView btnColor = pill("Color", false);
            btnColor.setOnClickListener(v ->
                    ColorPickerDialog.show(ctx, "Brush Color", ColorSpec.solid(activeColor), false, spec -> {
                        activeColor = spec.solidColor;
                        notifyBrush();
                    }));
            row.addView(btnColor, mr(dp(6), dp(34)));
            hsv.addView(row);
            container.addView(hsv);
        }

        // Row 3: Size slider
        LinearLayout sRow = new LinearLayout(ctx);
        sRow.setOrientation(LinearLayout.HORIZONTAL);
        sRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView lbl = new TextView(ctx);
        lbl.setText("Size: " + Math.round(brushSize));
        lbl.setTextSize(11.5f);
        lbl.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        sRow.addView(lbl, new LinearLayout.LayoutParams(dp(68), ViewGroup.LayoutParams.WRAP_CONTENT));

        SeekBar seek = new SeekBar(ctx);
        seek.setMax(96);
        seek.setProgress(Math.max(0, Math.round(brushSize) - 4));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                brushSize = 4f + progress;
                lbl.setText("Size: " + Math.round(brushSize));
                notifyBrush();
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        sRow.addView(seek, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        container.addView(sRow);

        // Divider hairline
        View div = new View(ctx);
        div.setBackgroundColor(ContextCompat.getColor(ctx, R.color.divider_hairline));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        dlp.topMargin = dp(4);
        container.addView(div, dlp);
    }

    private void notifyBrush() {
        callback.onBrushChanged(activeTool, activeColor, brushSize, opacity);
    }

    private TextView pill(String text, boolean primary) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(11.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(dp(12), 0, dp(12), 0);
        tv.setBackgroundResource(primary ? R.drawable.bg_pill_primary : R.drawable.bg_pill_subtle);
        tv.setTextColor(ContextCompat.getColor(ctx, primary ? R.color.text_on_accent : R.color.text_primary));
        return tv;
    }

    private LinearLayout.LayoutParams ml(int left, int h) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, h);
        lp.leftMargin = left;
        return lp;
    }

    private LinearLayout.LayoutParams mr(int right, int h) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, h);
        lp.rightMargin = right;
        return lp;
    }

    private int dp(int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
