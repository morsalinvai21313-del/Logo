package com.design.nova.studio.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.design.nova.studio.R;

/**
 * Displays a crisp transparent checkerboard canvas surface with an optional
 * rule-of-thirds / alignment grid overlay. Properly clipped to view bounds.
 */
public class CheckerboardCanvasView extends View {

    private final Paint lightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint darkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int cellSizePx;
    private boolean showGrid = false;

    public CheckerboardCanvasView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public CheckerboardCanvasView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public CheckerboardCanvasView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(@NonNull Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        cellSizePx = Math.max(8, Math.round(12f * density));

        lightPaint.setColor(ContextCompat.getColor(context, R.color.checker_light));
        lightPaint.setStyle(Paint.Style.FILL);

        darkPaint.setColor(ContextCompat.getColor(context, R.color.checker_dark));
        darkPaint.setStyle(Paint.Style.FILL);

        gridPaint.setColor(ContextCompat.getColor(context, R.color.canvas_grid_line));
        gridPaint.setStrokeWidth(Math.max(1f, density));
        gridPaint.setStyle(Paint.Style.STROKE);

        borderPaint.setColor(ContextCompat.getColor(context, R.color.canvas_border));
        borderPaint.setStrokeWidth(Math.max(1f, density));
        borderPaint.setStyle(Paint.Style.STROKE);
    }

    public void setShowGrid(boolean showGrid) {
        if (this.showGrid != showGrid) {
            this.showGrid = showGrid;
            invalidate();
        }
    }

    public boolean isShowGrid() {
        return showGrid;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }

        // Fill base light layer
        canvas.drawRect(0, 0, width, height, lightPaint);

        // Draw crisp checkerboard squares
        int rows = (int) Math.ceil((double) height / cellSizePx);
        int cols = (int) Math.ceil((double) width / cellSizePx);
        for (int r = 0; r < rows; r++) {
            float top = r * cellSizePx;
            float bottom = Math.min(top + cellSizePx, height);
            for (int c = (r % 2); c < cols; c += 2) {
                float left = c * cellSizePx;
                float right = Math.min(left + cellSizePx, width);
                canvas.drawRect(left, top, right, bottom, darkPaint);
            }
        }

        // Optional alignment grid overlay (4x4 studio guide)
        if (showGrid) {
            for (int i = 1; i < 4; i++) {
                float x = (width * i) / 4f;
                float y = (height * i) / 4f;
                canvas.drawLine(x, 0, x, height, gridPaint);
                canvas.drawLine(0, y, width, y, gridPaint);
            }
        }

        // Crisp hairline canvas clipping border
        float inset = borderPaint.getStrokeWidth() / 2f;
        canvas.drawRect(inset, inset, width - inset, height - inset, borderPaint);
    }
}
