package com.design.nova.studio.canvas;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.design.nova.studio.R;
import com.design.nova.studio.models.DrawStroke;
import com.design.nova.studio.models.DrawingLayer;
import com.design.nova.studio.models.ImageLayer;
import com.design.nova.studio.models.LayerModel;
import com.design.nova.studio.models.ProjectModel;
import com.design.nova.studio.models.TextLayer;

/**
 * Interactive document canvas view for Designova Studio.
 * Handles document-to-screen mapping, zoom/pan, selection, drag move, corner resize,
 * rotation handle with snapping, alignment snap guides, grid overlay, drawing mode, and eraser mode.
 */
public class EditorCanvasView extends View {

    public enum InteractionMode {
        SELECT, DRAW, ERASER, ZOOM
    }

    public interface CanvasListener {
        void onSelectionChanged(@Nullable LayerModel selected);
        void onLayerDoubleTapped(@NonNull LayerModel layer);
        void onTransformStarted();
        void onTransformFinished();
        void onZoomChanged(float zoomFactor);
        void onStrokeFinished(@NonNull DrawStroke stroke);
    }

    private ProjectModel project = new ProjectModel();
    private String selectedLayerId = null;
    private CanvasListener listener;

    private boolean showGrid = false;
    private int gridDivisions = 4;
    private boolean snapEnabled = true;

    private float zoom = 1.0f;
    private float panX = 0f;
    private float panY = 0f;
    private float baseFitScale = 1.0f;

    private InteractionMode mode = InteractionMode.SELECT;
    private String activeBrushTool = DrawStroke.TOOL_PEN;
    private int activeBrushColor = Color.parseColor("#2F5AF6");
    private float activeBrushWidth = 14f;
    private float activeBrushOpacity = 1f;
    private DrawStroke liveStroke = null;
    private DrawingLayer activeDrawLayer = null;
    private ImageLayer activeEraserLayer = null;

    // Active drag state
    private enum DragKind {
        NONE, MOVE,
        RESIZE_TL, RESIZE_TR, RESIZE_BL, RESIZE_BR,
        RESIZE_T, RESIZE_B, RESIZE_L, RESIZE_R,
        ROTATE, PAN
    }
    private DragKind dragKind = DragKind.NONE;
    private float startDocX, startDocY;
    private float startScreenX, startScreenY;
    private float origLayerX, origLayerY, origLayerW, origLayerH, origRot, origFontSize;
    private float origStrokeWidth = 0f;
    private float origShadowBlur = 0f, origShadowOx = 0f, origShadowOy = 0f;
    private float origScaleX = 1f, origScaleY = 1f;
    private float origPanX, origPanY;
    private float startAngleDeg;
    private float startDistFromCenter;
    private boolean didModifyTransform = false;

    // Snap guide lines in doc coordinates
    private boolean showSnapX = false;
    private boolean showSnapY = false;
    private float snapLineX = 0f;
    private float snapLineY = 0f;

    private final Paint transparentBackdropPaint = new Paint();
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handleFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handleStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint snapGuidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Matrix docToView = new Matrix();
    private final Matrix viewToDoc = new Matrix();

    private ScaleGestureDetector scaleDetector;
    private GestureDetector gestureDetector;
    private boolean isScaling = false;

    public EditorCanvasView(Context context) {
        super(context);
        init(context);
    }

    public EditorCanvasView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public EditorCanvasView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        float d = context.getResources().getDisplayMetrics().density;
        // Calm stationary neutral tint so both white & dark objects pop clearly while real BG stays transparent
        transparentBackdropPaint.setColor(Color.parseColor("#E6ECF2"));
        transparentBackdropPaint.setStyle(Paint.Style.FILL);

        gridPaint.setColor(ContextCompat.getColor(context, R.color.canvas_grid_line));
        gridPaint.setStrokeWidth(Math.max(1f, d));
        gridPaint.setStyle(Paint.Style.STROKE);

        borderPaint.setColor(ContextCompat.getColor(context, R.color.canvas_border));
        borderPaint.setStrokeWidth(Math.max(1f, d));
        borderPaint.setStyle(Paint.Style.STROKE);

        int accent = ContextCompat.getColor(context, R.color.accent_primary);
        selectPaint.setColor(accent);
        selectPaint.setStrokeWidth(1.8f * d);
        selectPaint.setStyle(Paint.Style.STROKE);

        handleFillPaint.setColor(Color.WHITE);
        handleFillPaint.setStyle(Paint.Style.FILL);
        handleStrokePaint.setColor(accent);
        handleStrokePaint.setStrokeWidth(2f * d);
        handleStrokePaint.setStyle(Paint.Style.STROKE);

        snapGuidePaint.setColor(Color.parseColor("#E11D48"));
        snapGuidePaint.setStrokeWidth(1.2f * d);
        snapGuidePaint.setStyle(Paint.Style.STROKE);
        snapGuidePaint.setPathEffect(new DashPathEffect(new float[]{6f * d, 5f * d}, 0f));

        badgeBgPaint.setColor(Color.argb(225, 24, 28, 36));
        badgeTextPaint.setColor(Color.WHITE);
        badgeTextPaint.setTextSize(11f * context.getResources().getDisplayMetrics().scaledDensity);
        badgeTextPaint.setTextAlign(Paint.Align.CENTER);

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScaleBegin(@NonNull ScaleGestureDetector detector) {
                isScaling = true;
                return true;
            }

            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                float factor = detector.getScaleFactor();
                if (!Float.isNaN(factor) && factor > 0f) {
                    setZoomInternal(zoom * factor);
                }
                return true;
            }

            @Override
            public void onScaleEnd(@NonNull ScaleGestureDetector detector) {
                isScaling = false;
            }
        });

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDoubleTap(@NonNull MotionEvent e) {
                if (mode != InteractionMode.SELECT) return false;
                float[] docPt = screenToDoc(e.getX(), e.getY());
                LayerModel hit = hitTestLayer(docPt[0], docPt[1]);
                if (hit != null) {
                    if (listener != null) listener.onLayerDoubleTapped(hit);
                    return true;
                } else {
                    resetZoomAndPan();
                    return true;
                }
            }
        });
    }

    public void setListener(CanvasListener listener) {
        this.listener = listener;
    }

    public void setProject(@NonNull ProjectModel project) {
        this.project = project;
        if (selectedLayerId != null && project.findLayerById(selectedLayerId) == null) {
            selectedLayerId = null;
        }
        invalidate();
    }

    public ProjectModel getProject() {
        return project;
    }

    public void setSelectedLayerId(@Nullable String id) {
        this.selectedLayerId = id;
        invalidate();
    }

    @Nullable
    public String getSelectedLayerId() {
        return selectedLayerId;
    }

    @Nullable
    public LayerModel getSelectedLayer() {
        return project.findLayerById(selectedLayerId);
    }

    public boolean isShowGrid() {
        return showGrid;
    }

    public void setShowGrid(boolean show) {
        this.showGrid = show;
        invalidate();
    }

    public void setGridDivisions(int divisions) {
        this.gridDivisions = Math.max(2, Math.min(12, divisions));
        invalidate();
    }

    public int getGridDivisions() {
        return gridDivisions;
    }

    public void setSnapEnabled(boolean enabled) {
        this.snapEnabled = enabled;
    }

    public boolean isSnapEnabled() {
        return snapEnabled;
    }

    public float getZoom() {
        return zoom;
    }

    public void setAccentColor(int accentColor) {
        selectPaint.setColor(accentColor);
        handleStrokePaint.setColor(accentColor);
        invalidate();
    }

    public void setWorkspaceBgColor(int color) {
        this.workspaceBgColor = color;
        invalidate();
    }

    public void setTransparentBackdropColor(int color) {
        transparentBackdropPaint.setColor(color);
        invalidate();
    }

    private int workspaceBgColor = Color.parseColor("#ECEFF4");

    public void setZoomMode(boolean enabled) {
        this.mode = enabled ? InteractionMode.ZOOM : InteractionMode.SELECT;
        this.dragKind = DragKind.NONE;
        invalidate();
    }

    public void setZoom(float z) {
        setZoomInternal(z);
    }

    private void setZoomInternal(float z) {
        // Lock minimum zoom-out to 100% (default full-fit canvas size); zoom in freely up to 10,000%
        zoom = Math.max(1.0f, Math.min(100.0f, z));
        if (zoom <= 1.001f) {
            zoom = 1.0f;
            panX = 0f;
            panY = 0f;
        } else {
            clampPan();
        }
        invalidate();
        if (listener != null) listener.onZoomChanged(zoom);
    }

    private void clampPan() {
        if (zoom <= 1.001f) {
            panX = 0f;
            panY = 0f;
            return;
        }
        int vw = getWidth();
        int vh = getHeight();
        if (vw <= 0 || vh <= 0 || project.canvasWidth <= 0 || project.canvasHeight <= 0) return;
        float totalScale = baseFitScale * zoom;
        float docW = project.canvasWidth * totalScale;
        float docH = project.canvasHeight * totalScale;
        float maxPanX = Math.max(0f, (docW - vw) * 0.5f);
        float maxPanY = Math.max(0f, (docH - vh) * 0.5f);
        panX = Math.max(-maxPanX, Math.min(maxPanX, panX));
        panY = Math.max(-maxPanY, Math.min(maxPanY, panY));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateMatrices();
        clampPan();
    }

    public void resetZoomAndPan() {
        zoom = 1.0f;
        panX = 0f;
        panY = 0f;
        invalidate();
        if (listener != null) listener.onZoomChanged(zoom);
    }

    public void enterDrawMode(DrawingLayer drawLayer) {
        this.mode = InteractionMode.DRAW;
        this.activeDrawLayer = drawLayer;
        this.activeEraserLayer = null;
        invalidate();
    }

    public void enterEraserMode(ImageLayer imageLayer) {
        this.mode = InteractionMode.ERASER;
        this.activeEraserLayer = imageLayer;
        this.activeDrawLayer = null;
        this.activeBrushTool = DrawStroke.TOOL_ERASER;
        invalidate();
    }

    public void exitSpecialMode() {
        this.mode = InteractionMode.SELECT;
        this.activeDrawLayer = null;
        this.activeEraserLayer = null;
        this.liveStroke = null;
        invalidate();
    }

    public InteractionMode getMode() {
        return mode;
    }

    public void setBrushConfig(String tool, int color, float width, float opacity) {
        this.activeBrushTool = tool;
        this.activeBrushColor = color;
        this.activeBrushWidth = Math.max(2f, width);
        this.activeBrushOpacity = Math.max(0.05f, Math.min(1f, opacity));
    }

    private void updateMatrices() {
        int vw = getWidth();
        int vh = getHeight();
        if (vw <= 0 || vh <= 0 || project.canvasWidth <= 0 || project.canvasHeight <= 0) {
            baseFitScale = 1f;
            docToView.reset();
            viewToDoc.reset();
            return;
        }
        float sx = vw / (float) project.canvasWidth;
        float sy = vh / (float) project.canvasHeight;
        baseFitScale = Math.min(sx, sy);
        float totalScale = baseFitScale * zoom;
        float cx = vw * 0.5f + panX;
        float cy = vh * 0.5f + panY;

        docToView.reset();
        docToView.postTranslate(-project.canvasWidth * 0.5f, -project.canvasHeight * 0.5f);
        docToView.postScale(totalScale, totalScale);
        docToView.postTranslate(cx, cy);
        docToView.invert(viewToDoc);
    }

    private float[] screenToDoc(float sx, float sy) {
        float[] pt = new float[]{sx, sy};
        viewToDoc.mapPoints(pt);
        return pt;
    }

    private float[] docToScreen(float dx, float dy) {
        float[] pt = new float[]{dx, dy};
        docToView.mapPoints(pt);
        return pt;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        updateMatrices();

        // Fill outer viewport softly using current theme tint
        boolean isDefaultTransparent = ProjectModel.BG_TRANSPARENT.equals(project.backgroundType);
        if (isDefaultTransparent) {
            // Stationary editing canvas backdrop — NEVER pans, rotates, or slides with design layers
            canvas.drawColor(transparentBackdropPaint.getColor());
        } else {
            canvas.drawColor(workspaceBgColor);
        }

        // Compute document screen rect
        RectF docRect = new RectF(0, 0, project.canvasWidth, project.canvasHeight);
        docToView.mapRect(docRect);

        // Render document layers via unified renderer (true transparent when BG_TRANSPARENT)
        canvas.save();
        canvas.concat(docToView);
        LayerRenderer.renderProject(getContext(), project, canvas, false);
        canvas.restore();

        // Optional grid overlay (preview only)
        if (showGrid) {
            drawGrid(canvas, docRect);
        }

        // Crisp document boundary (visible especially when zoomed out)
        canvas.drawRect(docRect, borderPaint);

        // Alignment snap guides (preview only)
        if (showSnapX) {
            float[] p = docToScreen(snapLineX, 0);
            canvas.drawLine(p[0], docRect.top, p[0], docRect.bottom, snapGuidePaint);
        }
        if (showSnapY) {
            float[] p = docToScreen(0, snapLineY);
            canvas.drawLine(docRect.left, p[1], docRect.right, p[1], snapGuidePaint);
        }

        // Selection box + corner resize + rotation handle (preview only)
        if (mode == InteractionMode.SELECT) {
            LayerModel selected = getSelectedLayer();
            if (selected != null && selected.visible) {
                drawSelectionOverlay(canvas, selected);
            }
        }
    }

    private void drawGrid(Canvas canvas, RectF rect) {
        for (int i = 1; i < gridDivisions; i++) {
            float x = rect.left + (rect.width() * i / gridDivisions);
            float y = rect.top + (rect.height() * i / gridDivisions);
            canvas.drawLine(x, rect.top, x, rect.bottom, gridPaint);
            canvas.drawLine(rect.left, y, rect.right, y, gridPaint);
        }
    }

    private void drawSelectionOverlay(Canvas canvas, LayerModel layer) {
        float d = getResources().getDisplayMetrics().density;
        float hw = layer.width * Math.abs(layer.scaleX) * 0.5f;
        float hh = layer.height * Math.abs(layer.scaleY) * 0.5f;

        float[][] localCorners = new float[][]{
                {-hw, -hh}, {hw, -hh}, {hw, hh}, {-hw, hh}
        };
        Matrix m = new Matrix();
        m.setRotate(layer.rotation);
        m.postTranslate(layer.x, layer.y);
        m.postConcat(docToView);

        float[] pts = new float[8];
        for (int i = 0; i < 4; i++) {
            pts[i * 2] = localCorners[i][0];
            pts[i * 2 + 1] = localCorners[i][1];
        }
        m.mapPoints(pts);

        // Outline
        canvas.drawLine(pts[0], pts[1], pts[2], pts[3], selectPaint);
        canvas.drawLine(pts[2], pts[3], pts[4], pts[5], selectPaint);
        canvas.drawLine(pts[4], pts[5], pts[6], pts[7], selectPaint);
        canvas.drawLine(pts[6], pts[7], pts[0], pts[1], selectPaint);

        // Corner & edge handles (skipped if locked)
        float hr = 6.5f * d;
        if (!layer.locked) {
            // 4 sleek pill edge handles for stretching taller/shorter/wider/narrower
            float pillLong = 18f * d;
            float pillShort = 6f * d;
            float pillR = pillShort * 0.5f;
            float[][] edgeMidpoints = new float[][]{
                    {0f, -hh}, {hw, 0f}, {0f, hh}, {-hw, 0f}
            };
            boolean[] edgeHorizontal = new boolean[]{true, false, true, false};
            for (int i = 0; i < 4; i++) {
                float[] ep = new float[]{edgeMidpoints[i][0], edgeMidpoints[i][1]};
                m.mapPoints(ep);
                canvas.save();
                canvas.translate(ep[0], ep[1]);
                canvas.rotate(layer.rotation);
                float rw = edgeHorizontal[i] ? pillLong * 0.5f : pillShort * 0.5f;
                float rh = edgeHorizontal[i] ? pillShort * 0.5f : pillLong * 0.5f;
                RectF pill = new RectF(-rw, -rh, rw, rh);
                canvas.drawRoundRect(pill, pillR, pillR, handleFillPaint);
                canvas.drawRoundRect(pill, pillR, pillR, handleStrokePaint);
                canvas.restore();
            }

            // 4 corner circle handles for proportional resize
            for (int i = 0; i < 4; i++) {
                canvas.drawCircle(pts[i * 2], pts[i * 2 + 1], hr, handleFillPaint);
                canvas.drawCircle(pts[i * 2], pts[i * 2 + 1], hr, handleStrokePaint);
            }

            // Bottom-center rotation handle (spaced cleanly past the bottom stretch pill)
            float rotLocalY = hh + (40f * d) / Math.max(0.05f, baseFitScale * zoom);
            float[] rPts = new float[]{0f, hh, 0f, rotLocalY};
            m.mapPoints(rPts);
            canvas.drawLine(rPts[0], rPts[1], rPts[2], rPts[3], selectPaint);
            canvas.drawCircle(rPts[2], rPts[3], hr + 1.5f * d, handleFillPaint);
            canvas.drawCircle(rPts[2], rPts[3], hr + 1.5f * d, handleStrokePaint);
        }

        // Degree pill while rotating
        if (dragKind == DragKind.ROTATE) {
            float[] cPt = docToScreen(layer.x, layer.y);
            String label = Math.round(layer.rotation) + "°";
            float tw = badgeTextPaint.measureText(label) + 18f * d;
            float bh = 24f * d;
            float bx = cPt[0];
            float by = Math.max(bh, cPt[1] - 48f * d);
            canvas.drawRoundRect(new RectF(bx - tw * 0.5f, by - bh * 0.5f,
                    bx + tw * 0.5f, by + bh * 0.5f), bh * 0.5f, bh * 0.5f, badgeBgPaint);
            Paint.FontMetrics fm = badgeTextPaint.getFontMetrics();
            canvas.drawText(label, bx, by - (fm.ascent + fm.descent) * 0.5f, badgeTextPaint);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        updateMatrices();
        gestureDetector.onTouchEvent(event);

        // Zoom & pan are strictly active ONLY when the Zoom toggle button is enabled
        if (mode == InteractionMode.ZOOM) {
            scaleDetector.onTouchEvent(event);
            if (event.getPointerCount() >= 2) {
                if (dragKind != DragKind.PAN) {
                    dragKind = DragKind.PAN;
                    origPanX = panX;
                    origPanY = panY;
                    startScreenX = avgX(event);
                    startScreenY = avgY(event);
                } else if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
                    panX = origPanX + (avgX(event) - startScreenX);
                    panY = origPanY + (avgY(event) - startScreenY);
                    clampPan();
                    invalidate();
                }
                return true;
            }
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dragKind = DragKind.PAN;
                    origPanX = panX;
                    origPanY = panY;
                    startScreenX = event.getX();
                    startScreenY = event.getY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (dragKind == DragKind.PAN && !isScaling) {
                        panX = origPanX + (event.getX() - startScreenX);
                        panY = origPanY + (event.getY() - startScreenY);
                        clampPan();
                        invalidate();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragKind = DragKind.NONE;
                    return true;
            }
            return true;
        }

        // Ignore extra fingers outside Zoom mode so accidental pinches never zoom the canvas
        isScaling = false;
        if (event.getPointerCount() >= 2) {
            return true;
        }

        float sx = event.getX();
        float sy = event.getY();
        float[] docPt = screenToDoc(sx, sy);

        // Freehand Drawing Mode
        if (mode == InteractionMode.DRAW && activeDrawLayer != null && !isScaling) {
            return handleDrawTouch(event, docPt[0], docPt[1]);
        }

        // Image Eraser Mode
        if (mode == InteractionMode.ERASER && activeEraserLayer != null && !isScaling) {
            return handleEraserTouch(event, docPt[0], docPt[1]);
        }

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                handleSelectDown(sx, sy, docPt[0], docPt[1]);
                return true;

            case MotionEvent.ACTION_MOVE:
                if (!isScaling) {
                    handleSelectMove(sx, sy, docPt[0], docPt[1]);
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                showSnapX = false;
                showSnapY = false;
                if (didModifyTransform && listener != null) {
                    listener.onTransformFinished();
                }
                didModifyTransform = false;
                dragKind = DragKind.NONE;
                invalidate();
                return true;
        }
        return true;
    }

    private boolean handleDrawTouch(MotionEvent event, float docX, float docY) {
        float lx = docX - activeDrawLayer.x;
        float ly = docY - activeDrawLayer.y;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (listener != null) listener.onTransformStarted();
                liveStroke = new DrawStroke(activeBrushTool, activeBrushColor, activeBrushWidth, activeBrushOpacity);
                liveStroke.points.add(new float[]{lx, ly});
                activeDrawLayer.strokes.add(liveStroke);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (liveStroke != null) {
                    liveStroke.points.add(new float[]{lx, ly});
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (liveStroke != null && listener != null) {
                    listener.onStrokeFinished(liveStroke);
                    listener.onTransformFinished();
                }
                liveStroke = null;
                invalidate();
                return true;
        }
        return true;
    }

    private boolean handleEraserTouch(MotionEvent event, float docX, float docY) {
        float[] local = new float[]{docX, docY};
        Matrix inv = new Matrix();
        inv.setRotate(-activeEraserLayer.rotation, activeEraserLayer.x, activeEraserLayer.y);
        inv.mapPoints(local);
        float nx = (local[0] - activeEraserLayer.x) / Math.max(1f, activeEraserLayer.width);
        float ny = (local[1] - activeEraserLayer.y) / Math.max(1f, activeEraserLayer.height);

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (listener != null) listener.onTransformStarted();
                liveStroke = new DrawStroke(activeBrushTool, Color.BLACK, activeBrushWidth, 1f);
                liveStroke.points.add(new float[]{nx, ny});
                activeEraserLayer.eraserStrokes.add(liveStroke);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (liveStroke != null) {
                    liveStroke.points.add(new float[]{nx, ny});
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (liveStroke != null && listener != null) {
                    listener.onStrokeFinished(liveStroke);
                    listener.onTransformFinished();
                }
                liveStroke = null;
                invalidate();
                return true;
        }
        return true;
    }

    private void handleSelectDown(float sx, float sy, float docX, float docY) {
        LayerModel selected = getSelectedLayer();
        float d = getResources().getDisplayMetrics().density;
        float handleHitPx = 24f * d;

        if (selected != null && selected.visible && !selected.locked) {
            DragKind handle = hitTestHandles(sx, sy, selected, handleHitPx);
            if (handle != DragKind.NONE) {
                dragKind = handle;
                beginLayerDrag(selected, sx, sy, docX, docY);
                return;
            }
        }

        LayerModel hit = hitTestLayer(docX, docY);
        if (hit != null) {
            if (!hit.id.equals(selectedLayerId)) {
                selectedLayerId = hit.id;
                if (listener != null) listener.onSelectionChanged(hit);
            }
            if (!hit.locked) {
                dragKind = DragKind.MOVE;
                beginLayerDrag(hit, sx, sy, docX, docY);
            } else {
                dragKind = DragKind.NONE;
            }
        } else {
            if (selectedLayerId != null) {
                selectedLayerId = null;
                if (listener != null) listener.onSelectionChanged(null);
            }
            dragKind = DragKind.NONE;
        }
        invalidate();
    }

    private void beginLayerDrag(LayerModel l, float sx, float sy, float docX, float docY) {
        startDocX = docX;
        startDocY = docY;
        startScreenX = sx;
        startScreenY = sy;
        origLayerX = l.x;
        origLayerY = l.y;
        origLayerW = l.width;
        origLayerH = l.height;
        origScaleX = l.scaleX;
        origScaleY = l.scaleY;
        origRot = l.rotation;
        origFontSize = (l instanceof TextLayer) ? ((TextLayer) l).fontSize : 0f;
        origStrokeWidth = (l.stroke != null) ? l.stroke.width : 0f;
        origShadowBlur = (l.shadow != null) ? l.shadow.blur : 0f;
        origShadowOx = (l.shadow != null) ? l.shadow.offsetX : 0f;
        origShadowOy = (l.shadow != null) ? l.shadow.offsetY : 0f;
        startAngleDeg = (float) Math.toDegrees(Math.atan2(docY - l.y, docX - l.x));
        startDistFromCenter = Math.max(20f, (float) Math.hypot(docX - l.x, docY - l.y));
        didModifyTransform = false;
        if (listener != null) listener.onTransformStarted();
    }

    private void handleSelectMove(float sx, float sy, float docX, float docY) {
        if (dragKind == DragKind.NONE) return;
        if (dragKind == DragKind.PAN) {
            panX = origPanX + (sx - startScreenX);
            panY = origPanY + (sy - startScreenY);
            clampPan();
            invalidate();
            return;
        }
        LayerModel l = getSelectedLayer();
        if (l == null || l.locked) return;

        showSnapX = false;
        showSnapY = false;

        if (dragKind == DragKind.MOVE) {
            float nx = origLayerX + (docX - startDocX);
            float ny = origLayerY + (docY - startDocY);
            if (snapEnabled) {
                float tol = 18f;
                float cx = project.canvasWidth * 0.5f;
                float cy = project.canvasHeight * 0.5f;
                if (Math.abs(nx - cx) < tol) {
                    nx = cx;
                    snapLineX = cx;
                    showSnapX = true;
                }
                if (Math.abs(ny - cy) < tol) {
                    ny = cy;
                    snapLineY = cy;
                    showSnapY = true;
                }
            }
            l.x = nx;
            l.y = ny;
            didModifyTransform = true;
        } else if (dragKind == DragKind.ROTATE) {
            float curAngle = (float) Math.toDegrees(Math.atan2(docY - l.y, docX - l.x));
            float rot = origRot + (curAngle - startAngleDeg);
            // Normalize -180..180
            while (rot > 180f) rot -= 360f;
            while (rot < -180f) rot += 360f;
            // Snap to 0/45/90/-45/-90/-180/180
            if (snapEnabled) {
                int[] snaps = {0, 45, 90, 135, 180, -45, -90, -135, -180};
                for (int s : snaps) {
                    if (Math.abs(rot - s) < 4.5f) {
                        rot = s;
                        break;
                    }
                }
            }
            l.rotation = rot;
            didModifyTransform = true;
        } else if (dragKind == DragKind.RESIZE_T || dragKind == DragKind.RESIZE_B
                || dragKind == DragKind.RESIZE_L || dragKind == DragKind.RESIZE_R) {
            // Independent edge stretching (taller/shorter or wider/narrower) with opposite edge anchored
            float dx = docX - startDocX;
            float dy = docY - startDocY;
            double invRad = Math.toRadians(-origRot);
            float invCos = (float) Math.cos(invRad);
            float invSin = (float) Math.sin(invRad);
            float localDx = dx * invCos - dy * invSin;
            float localDy = dx * invSin + dy * invCos;

            double wRad = Math.toRadians(origRot);
            float wCos = (float) Math.cos(wRad);
            float wSin = (float) Math.sin(wRad);

            float absSx = Math.max(0.01f, Math.abs(origScaleX));
            float absSy = Math.max(0.01f, Math.abs(origScaleY));
            float signX = origScaleX < 0f ? -1f : 1f;
            float signY = origScaleY < 0f ? -1f : 1f;
            float origVisW = origLayerW * absSx;
            float origVisH = origLayerH * absSy;

            if (dragKind == DragKind.RESIZE_R || dragKind == DragKind.RESIZE_L) {
                float delta = (dragKind == DragKind.RESIZE_R) ? localDx : -localDx;
                float newVisW = Math.max(40f, Math.min(4000f, origVisW + delta));
                float shiftLocalX = ((dragKind == DragKind.RESIZE_R) ? 1f : -1f) * (newVisW - origVisW) * 0.5f;
                if (l instanceof TextLayer) {
                    l.scaleX = signX * (newVisW / Math.max(1f, origLayerW));
                } else {
                    l.width = newVisW / absSx;
                }
                l.x = origLayerX + shiftLocalX * wCos;
                l.y = origLayerY + shiftLocalX * wSin;
            } else {
                float delta = (dragKind == DragKind.RESIZE_B) ? localDy : -localDy;
                float newVisH = Math.max(32f, Math.min(4000f, origVisH + delta));
                float shiftLocalY = ((dragKind == DragKind.RESIZE_B) ? 1f : -1f) * (newVisH - origVisH) * 0.5f;
                if (l instanceof TextLayer) {
                    l.scaleY = signY * (newVisH / Math.max(1f, origLayerH));
                } else {
                    l.height = newVisH / absSy;
                }
                l.x = origLayerX - shiftLocalY * wSin;
                l.y = origLayerY + shiftLocalY * wCos;
            }
            didModifyTransform = true;
        } else {
            // Corner resize preserving aspect + stroke/shadow thickness proportionally
            float curDist = Math.max(24f, (float) Math.hypot(docX - l.x, docY - l.y));
            float ratio = curDist / startDistFromCenter;
            float newW = Math.max(40f, Math.min(4000f, origLayerW * ratio));
            float newH = Math.max(32f, Math.min(4000f, origLayerH * ratio));
            float appliedRatio = newW / Math.max(1f, origLayerW);
            l.width = newW;
            l.height = newH;
            if (l instanceof TextLayer && origFontSize > 0f) {
                TextLayer tl = (TextLayer) l;
                tl.fontSize = Math.max(16f, Math.min(360f, origFontSize * appliedRatio));
            }
            if (l.stroke != null && l.stroke.enabled && origStrokeWidth > 0f) {
                l.stroke.width = Math.max(1f, Math.min(300f, origStrokeWidth * appliedRatio));
            }
            if (l.shadow != null && l.shadow.enabled) {
                l.shadow.blur = Math.max(0f, Math.min(180f, origShadowBlur * appliedRatio));
                l.shadow.offsetX = Math.max(-180f, Math.min(180f, origShadowOx * appliedRatio));
                l.shadow.offsetY = Math.max(-180f, Math.min(180f, origShadowOy * appliedRatio));
            }
            didModifyTransform = true;
        }
        invalidate();
    }

    private DragKind hitTestHandles(float sx, float sy, LayerModel layer, float radius) {
        float d = getResources().getDisplayMetrics().density;
        float hw = layer.width * Math.abs(layer.scaleX) * 0.5f;
        float hh = layer.height * Math.abs(layer.scaleY) * 0.5f;
        float rotLocalY = hh + (40f * d) / Math.max(0.05f, baseFitScale * zoom);

        Matrix m = new Matrix();
        m.setRotate(layer.rotation);
        m.postTranslate(layer.x, layer.y);
        m.postConcat(docToView);

        float[] pts = new float[]{
                -hw, -hh, hw, -hh, hw, hh, -hw, hh, 0f, rotLocalY,
                0f, -hh, hw, 0f, 0f, hh, -hw, 0f
        };
        m.mapPoints(pts);

        if (Math.hypot(sx - pts[8], sy - pts[9]) <= radius) return DragKind.ROTATE;
        if (Math.hypot(sx - pts[0], sy - pts[1]) <= radius) return DragKind.RESIZE_TL;
        if (Math.hypot(sx - pts[2], sy - pts[3]) <= radius) return DragKind.RESIZE_TR;
        if (Math.hypot(sx - pts[4], sy - pts[5]) <= radius) return DragKind.RESIZE_BR;
        if (Math.hypot(sx - pts[6], sy - pts[7]) <= radius) return DragKind.RESIZE_BL;
        float edgeRadius = radius * 0.95f;
        if (Math.hypot(sx - pts[10], sy - pts[11]) <= edgeRadius) return DragKind.RESIZE_T;
        if (Math.hypot(sx - pts[12], sy - pts[13]) <= edgeRadius) return DragKind.RESIZE_R;
        if (Math.hypot(sx - pts[14], sy - pts[15]) <= edgeRadius) return DragKind.RESIZE_B;
        if (Math.hypot(sx - pts[16], sy - pts[17]) <= edgeRadius) return DragKind.RESIZE_L;
        return DragKind.NONE;
    }

    @Nullable
    private LayerModel hitTestLayer(float docX, float docY) {
        float pad = 14f / Math.max(0.1f, baseFitScale * zoom);
        for (int i = project.layers.size() - 1; i >= 0; i--) {
            LayerModel l = project.layers.get(i);
            if (!l.visible) continue;
            if (l.containsPoint(docX, docY, pad)) {
                return l;
            }
        }
        return null;
    }

    private float avgX(MotionEvent ev) {
        int n = ev.getPointerCount();
        float sum = 0f;
        for (int i = 0; i < n; i++) sum += ev.getX(i);
        return sum / Math.max(1, n);
    }

    private float avgY(MotionEvent ev) {
        int n = ev.getPointerCount();
        float sum = 0f;
        for (int i = 0; i < n; i++) sum += ev.getY(i);
        return sum / Math.max(1, n);
    }
}
