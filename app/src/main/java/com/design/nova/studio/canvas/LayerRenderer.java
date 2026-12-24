package com.design.nova.studio.canvas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.BlurMaskFilter;
import android.graphics.Camera;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Build;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import androidx.annotation.NonNull;

import com.design.nova.studio.models.ColorSpec;
import com.design.nova.studio.models.DrawStroke;
import com.design.nova.studio.models.DrawingLayer;
import com.design.nova.studio.models.GroupLayer;
import com.design.nova.studio.models.ImageAdjustments;
import com.design.nova.studio.models.ImageLayer;
import com.design.nova.studio.models.LayerModel;
import com.design.nova.studio.models.ProjectModel;
import com.design.nova.studio.models.ShapeLayer;
import com.design.nova.studio.models.StrokeConfig;
import com.design.nova.studio.models.TextLayer;
import com.design.nova.studio.utils.AssetUtils;
import com.design.nova.studio.utils.FontManager;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Single source of truth renderer for Designova Studio.
 * Used identically by: (1) live EditorCanvasView, (2) high-res PNG/JPEG Export, and (3) layer thumbnails.
 */
public final class LayerRenderer {

    private LayerRenderer() {
    }

    public static void renderProject(@NonNull Context context, @NonNull ProjectModel project,
                                     @NonNull Canvas canvas, boolean exportMode) {
        int docW = project.canvasWidth;
        int docH = project.canvasHeight;

        canvas.save();
        canvas.clipRect(0, 0, docW, docH);

        ImageAdjustments fx = project.globalEffects;
        boolean needGlobalFilter = fx != null && (fx.hasColorAdjustments() || Math.abs(fx.globalRotate) > 0.1f);
        Canvas targetCanvas = canvas;
        Bitmap offscreen = null;
        if (needGlobalFilter) {
            // Render document into an offscreen buffer so global color filters / rotate apply cleanly
            float scale = exportMode ? 1f : Math.min(1f, 1080f / Math.max(docW, docH));
            int bw = Math.max(1, Math.round(docW * scale));
            int bh = Math.max(1, Math.round(docH * scale));
            offscreen = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            targetCanvas = new Canvas(offscreen);
            targetCanvas.scale(scale, scale);
        }

        drawBackground(project, targetCanvas, docW, docH);

        for (LayerModel layer : project.layers) {
            if (!layer.visible) continue;
            drawLayer(context, layer, targetCanvas, exportMode);
        }

        if (offscreen != null) {
            Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            if (fx.hasColorAdjustments()) {
                fp.setColorFilter(buildColorMatrixFilter(fx));
            }
            canvas.save();
            if (Math.abs(fx.globalRotate) > 0.1f) {
                canvas.rotate(fx.globalRotate, docW * 0.5f, docH * 0.5f);
            }
            canvas.drawBitmap(offscreen, new Rect(0, 0, offscreen.getWidth(), offscreen.getHeight()),
                    new RectF(0, 0, docW, docH), fp);
            canvas.restore();
            offscreen.recycle();
        }

        if (fx != null) {
            drawGlobalOverlays(fx, canvas, docW, docH);
        }

        canvas.restore();
    }

    public static void drawBackground(ProjectModel project, Canvas canvas, int w, int h) {
        String bgType = project.backgroundType;
        if (ProjectModel.BG_SOLID.equals(bgType)) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(project.bgColor.solidColor);
            canvas.drawRect(0, 0, w, h, p);
        } else if (ProjectModel.BG_GRADIENT.equals(bgType)) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            Shader shader = project.bgColor.createShader(w, h);
            if (shader != null) {
                p.setShader(shader);
            } else {
                p.setColor(project.bgColor.primaryColor());
            }
            canvas.drawRect(0, 0, w, h, p);
        } else if (ProjectModel.BG_IMAGE.equals(bgType)) {
            Bitmap bmp = AssetUtils.loadBitmapCached(project.bgImagePath, 1600);
            if (bmp != null) {
                drawBitmapCenterCrop(canvas, bmp, new RectF(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG));
            } else {
                canvas.drawColor(Color.WHITE);
            }
        }
        // BG_TRANSPARENT leaves canvas alpha untouched
    }

    private static void drawGlobalOverlays(ImageAdjustments fx, Canvas canvas, int w, int h) {
        // Vignette
        if (fx.vignette > 0.5f) {
            float strength = Math.min(1f, fx.vignette / 100f);
            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float radius = (float) Math.hypot(cx, cy);
            Paint vp = new Paint(Paint.ANTI_ALIAS_FLAG);
            vp.setShader(new RadialGradient(cx, cy, radius,
                    new int[]{Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(Math.round(strength * 210), 0, 0, 0)},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, vp);
        }
        // Stripes
        if (fx.stripes > 0.5f) {
            float strength = Math.min(1f, fx.stripes / 100f);
            Paint sp = new Paint();
            sp.setColor(Color.argb(Math.round(strength * 65), 0, 0, 0));
            float step = Math.max(8f, Math.min(w, h) / 48f);
            sp.setStrokeWidth(step * 0.42f);
            for (float y = 0; y < h; y += step) {
                canvas.drawLine(0, y, w, y, sp);
            }
        }
        // Subtle procedural Noise
        if (fx.noise > 0.5f) {
            float strength = Math.min(1f, fx.noise / 100f);
            int alpha = Math.round(strength * 55);
            Paint np = new Paint();
            Random r = new Random(42L);
            int count = Math.min(3500, Math.round(strength * 3500));
            float dot = Math.max(2f, Math.min(w, h) / 260f);
            for (int i = 0; i < count; i++) {
                int v = r.nextBoolean() ? 255 : 0;
                np.setColor(Color.argb(alpha, v, v, v));
                canvas.drawRect(r.nextFloat() * w, r.nextFloat() * h,
                        r.nextFloat() * w + dot, r.nextFloat() * h + dot, np);
            }
        }
    }

    public static void drawLayer(@NonNull Context context, @NonNull LayerModel layer, @NonNull Canvas canvas) {
        drawLayer(context, layer, canvas, false);
    }

    public static void drawLayer(@NonNull Context context, @NonNull LayerModel layer,
                                 @NonNull Canvas canvas, boolean exportMode) {
        if (!layer.visible || layer.opacity <= 0.005f) return;

        int savedLayer = canvas.save();
        applyLayerTransform(canvas, layer);

        int alphaInt = Math.max(0, Math.min(255, Math.round(layer.opacity * 255f)));
        boolean needAlphaLayer = alphaInt < 255;
        if (needAlphaLayer) {
            float pad = Math.max(layer.width, layer.height) * 0.6f + 120f;
            canvas.saveLayerAlpha(-layer.width * 0.5f - pad, -layer.height * 0.5f - pad,
                    layer.width * 0.5f + pad, layer.height * 0.5f + pad, alphaInt);
        }

        if (layer instanceof TextLayer) {
            drawTextLayer(context, (TextLayer) layer, canvas, exportMode);
        } else if (layer instanceof ShapeLayer) {
            drawShapeLayer((ShapeLayer) layer, canvas, exportMode);
        } else if (layer instanceof ImageLayer) {
            drawImageLayer((ImageLayer) layer, canvas, exportMode);
        } else if (layer instanceof DrawingLayer) {
            drawDrawingLayer((DrawingLayer) layer, canvas);
        } else if (layer instanceof GroupLayer) {
            drawGroupLayer(context, (GroupLayer) layer, canvas, exportMode);
        }

        // Reflection effect (for Text, Shape, Image)
        if (layer.reflectionEnabled && !(layer instanceof GroupLayer) && !(layer instanceof DrawingLayer)) {
            canvas.save();
            float offsetY = layer.height + layer.reflectionOffset;
            canvas.translate(0f, offsetY);
            canvas.scale(1f, -0.58f);
            Paint fade = new Paint();
            RectF rBounds = new RectF(-layer.width * 0.7f, -layer.height * 0.7f,
                    layer.width * 0.7f, layer.height * 0.7f);
            canvas.saveLayerAlpha(rBounds, 110);
            boolean prevRefl = layer.reflectionEnabled;
            layer.reflectionEnabled = false;
            if (layer instanceof TextLayer) drawTextLayer(context, (TextLayer) layer, canvas, exportMode);
            else if (layer instanceof ShapeLayer) drawShapeLayer((ShapeLayer) layer, canvas, exportMode);
            else if (layer instanceof ImageLayer) drawImageLayer((ImageLayer) layer, canvas, exportMode);
            layer.reflectionEnabled = prevRefl;
            fade.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            fade.setShader(new LinearGradient(0, -layer.height * 0.5f, 0, layer.height * 0.5f,
                    new int[]{Color.TRANSPARENT, Color.WHITE}, null, Shader.TileMode.CLAMP));
            canvas.drawRect(rBounds, fade);
            canvas.restore();
            canvas.restore();
        }

        if (needAlphaLayer) {
            canvas.restore();
        }
        canvas.restoreToCount(savedLayer);
    }

    private static void applyLayerTransform(Canvas canvas, LayerModel layer) {
        canvas.translate(layer.x, layer.y);
        if (Math.abs(layer.rotation) > 0.01f) {
            canvas.rotate(layer.rotation);
        }
        if (Math.abs(layer.rotate3dX) > 0.1f || Math.abs(layer.rotate3dY) > 0.1f) {
            Camera cam = new Camera();
            cam.save();
            cam.rotateX(layer.rotate3dX);
            cam.rotateY(layer.rotate3dY);
            Matrix cm = new Matrix();
            cam.getMatrix(cm);
            cam.restore();
            canvas.concat(cm);
        }
        if (Math.abs(layer.perspectiveX) > 0.1f || Math.abs(layer.perspectiveY) > 0.1f) {
            canvas.skew(layer.perspectiveX * 0.012f, layer.perspectiveY * 0.012f);
        }
        if (Math.abs(layer.scaleX - 1f) > 0.001f || Math.abs(layer.scaleY - 1f) > 0.001f) {
            canvas.scale(layer.scaleX, layer.scaleY);
        }
    }

    public static void measureTextLayerBounds(@NonNull Context context, @NonNull TextLayer tl) {
        TextPaint tp = createTextPaint(context, tl);
        String text = (tl.content == null || tl.content.isEmpty()) ? " " : tl.content;

        if (Math.abs(tl.curveStrength) >= 1f) {
            float textWidth = measureGraphemeWidth(text, tp) + 40f;
            float baseW = Math.max(180f, textWidth);
            float baseH = Math.max(120f, tl.fontSize * 1.9f + Math.abs(tl.curveStrength) * 2.2f);
            tl.width = baseW + (tl.bgEnabled ? tl.bgPadLeft + tl.bgPadRight : 0f);
            tl.height = baseH + (tl.bgEnabled ? tl.bgPadTop + tl.bgPadBottom : 0f);
            return;
        }

        String[] lines = text.split("\n", -1);
        float maxLineW = 80f;
        for (String line : lines) {
            maxLineW = Math.max(maxLineW, tp.measureText(line));
        }
        float desiredW = Math.min(2000f, Math.max(100f, maxLineW + 24f));
        StaticLayout layout = buildStaticLayout(text, tp, Math.round(desiredW), tl);
        tl.width = desiredW + (tl.bgEnabled ? tl.bgPadLeft + tl.bgPadRight : 0f);
        tl.height = Math.max(60f, layout.getHeight() + 18f) + (tl.bgEnabled ? tl.bgPadTop + tl.bgPadBottom : 0f);
    }

    private static TextPaint createTextPaint(Context context, TextLayer tl) {
        TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        Typeface tf = FontManager.resolveTypeface(context, tl.fontId, tl.fontPath, tl.bold, tl.italic);
        tp.setTypeface(tf);
        tp.setTextSize(tl.fontSize);
        tp.setUnderlineText(tl.underline);
        tp.setStrikeThruText(tl.strikethrough);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            tp.setLetterSpacing(tl.letterSpacing);
        }
        tp.setColor(tl.color.primaryColor());
        return tp;
    }

    private static StaticLayout buildStaticLayout(String text, TextPaint tp, int widthPx, TextLayer tl) {
        Layout.Alignment align = Layout.Alignment.ALIGN_CENTER;
        if (tl.alignment == TextLayer.ALIGN_LEFT) align = Layout.Alignment.ALIGN_NORMAL;
        else if (tl.alignment == TextLayer.ALIGN_RIGHT) align = Layout.Alignment.ALIGN_OPPOSITE;
        int w = Math.max(40, widthPx);
        return StaticLayout.Builder.obtain(text, 0, text.length(), tp, w)
                .setAlignment(align)
                .setLineSpacing(0f, tl.lineSpacing)
                .setIncludePad(true)
                .build();
    }

    private static void drawTextLayer(Context context, TextLayer tl, Canvas canvas, boolean exportMode) {
        String text = (tl.content == null || tl.content.isEmpty()) ? " " : tl.content;
        float hw = tl.width * 0.5f;
        float hh = tl.height * 0.5f;

        canvas.save();
        // Optional mask clip
        Path mask = ShapePathBuilder.buildMask(tl.maskType, tl.width, tl.height, 20f);
        if (mask != null) {
            canvas.clipPath(mask);
        }

        // Background pill behind text
        if (tl.bgEnabled) {
            Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
            Shader bShader = tl.bgColor.createShader(tl.width, tl.height);
            if (bShader != null) {
                Matrix sm = new Matrix();
                sm.setTranslate(-hw, -hh);
                bShader.setLocalMatrix(sm);
                bp.setShader(bShader);
            } else {
                bp.setColor(tl.bgColor.solidColor);
            }
            bp.setAlpha(Math.round(Math.max(0f, Math.min(1f, tl.bgOpacity)) * 255f));
            canvas.drawRoundRect(new RectF(-hw, -hh, hw, hh), tl.bgRadius, tl.bgRadius, bp);
        }

        TextPaint tp = createTextPaint(context, tl);
        Shader fillShader = resolveFillShader(tl.color, tl.textureId, tl.texturePath,
                tl.width, tl.height, -hw, -hh);

        if (Math.abs(tl.curveStrength) >= 1f) {
            if (tl.emboss.enabled) {
                float pad = Math.max(24f, tl.emboss.bevel * 2.5f + (tl.stroke.enabled ? tl.stroke.width * 2.5f : 0f));
                RectF bounds = new RectF(-hw - pad, -hh - pad, hw + pad, hh + pad);
                renderCanvasOpWith3dEmboss(canvas, bounds, tl.emboss, exportMode, off -> {
                    boolean prevShadow = tl.shadow.enabled;
                    float prevDepth = tl.depth3d;
                    tl.shadow.enabled = false;
                    tl.depth3d = 0f;
                    drawCurvedText(tl, text, tp, fillShader, off);
                    tl.shadow.enabled = prevShadow;
                    tl.depth3d = prevDepth;
                });
            } else {
                drawCurvedText(tl, text, tp, fillShader, canvas);
            }
        } else {
            int layoutW = Math.max(40, Math.round(tl.width - (tl.bgEnabled ? tl.bgPadLeft + tl.bgPadRight : 0f)));
            StaticLayout layout = buildStaticLayout(text, tp, layoutW, tl);
            float tx = -layoutW * 0.5f + (tl.bgEnabled ? (tl.bgPadLeft - tl.bgPadRight) * 0.5f : 0f);
            float ty = -layout.getHeight() * 0.5f + (tl.bgEnabled ? (tl.bgPadTop - tl.bgPadBottom) * 0.5f : 0f);

            canvas.save();
            canvas.translate(tx, ty);

            // 1. 3D Extrusion
            if (tl.depth3d >= 1f) {
                TextPaint dp = new TextPaint(tp);
                dp.setShader(null);
                dp.setColor(tl.color3d);
                int steps = Math.min(24, Math.round(tl.depth3d));
                for (int i = steps; i >= 1; i--) {
                    canvas.save();
                    canvas.translate(i * 0.9f, i * 1.1f);
                    buildStaticLayout(text, dp, layoutW, tl).draw(canvas);
                    canvas.restore();
                }
            }

            // 2. Shadow
            if (tl.shadow.enabled) {
                TextPaint sp = new TextPaint(tp);
                sp.setShader(null);
                sp.setColor(tl.shadow.color);
                if (tl.shadow.blur > 0.5f) {
                    sp.setMaskFilter(new BlurMaskFilter(tl.shadow.blur, BlurMaskFilter.Blur.NORMAL));
                }
                canvas.save();
                canvas.translate(tl.shadow.offsetX, tl.shadow.offsetY);
                buildStaticLayout(text, sp, layoutW, tl).draw(canvas);
                canvas.restore();
            }

            // 3. Stroke outline behind fill
            if (tl.stroke.enabled && tl.stroke.width > 0.3f) {
                TextPaint stp = new TextPaint(tp);
                stp.setShader(null);
                stp.setStyle(Paint.Style.STROKE);
                stp.setStrokeJoin(Paint.Join.ROUND);
                stp.setStrokeCap(Paint.Cap.ROUND);
                stp.setStrokeWidth(tl.stroke.width * 2f);
                stp.setColor(tl.stroke.color);
                applyDashEffect(stp, tl.stroke);
                buildStaticLayout(text, stp, layoutW, tl).draw(canvas);
            }

            // 4. Main fill (solid / gradient / texture + hardware-safe 3D Emboss & Bevel)
            TextPaint fp = new TextPaint(tp);
            if (fillShader != null) {
                fp.setShader(fillShader);
            } else {
                fp.setColor(tl.color.primaryColor());
            }
            if (tl.emboss.enabled) {
                float pad = Math.max(16f, tl.emboss.bevel * 2.2f);
                RectF tBounds = new RectF(-pad, -pad, layoutW + pad, layout.getHeight() + pad);
                renderCanvasOpWith3dEmboss(canvas, tBounds, tl.emboss, exportMode, off ->
                        buildStaticLayout(text, fp, layoutW, tl).draw(off));
            } else {
                buildStaticLayout(text, fp, layoutW, tl).draw(canvas);
            }

            // 5. Inner shadow highlight simulation
            if (tl.innerShadow.enabled) {
                TextPaint isp = new TextPaint(tp);
                isp.setShader(null);
                isp.setColor(tl.innerShadow.color);
                isp.setAlpha(Math.min(180, Color.alpha(tl.innerShadow.color)));
                isp.setMaskFilter(new BlurMaskFilter(Math.max(1f, tl.innerShadow.blur * 0.4f), BlurMaskFilter.Blur.INNER));
                canvas.save();
                canvas.translate(tl.innerShadow.offsetX * 0.3f, tl.innerShadow.offsetY * 0.3f);
                buildStaticLayout(text, isp, layoutW, tl).draw(canvas);
                canvas.restore();
            }
            canvas.restore();
        }
        canvas.restore();
    }

    /** Grapheme-cluster-safe curved arc text so Bangla conjuncts do not split. */
    private static void drawCurvedText(TextLayer tl, String text, TextPaint basePaint,
                                       Shader fillShader, Canvas canvas) {
        List<String> clusters = splitGraphemes(text.replace('\n', ' '));
        if (clusters.isEmpty()) return;

        float totalWidth = measureGraphemeWidth(text.replace('\n', ' '), basePaint);
        float bend = Math.max(-100f, Math.min(100f, tl.curveStrength));
        float totalAngleDeg = bend * 2.8f; // -280° .. +280°
        float totalAngleRad = (float) Math.toRadians(Math.abs(totalAngleDeg));
        float radius = Math.max(40f, totalWidth / Math.max(0.08f, totalAngleRad));

        boolean curveDown = bend < 0;
        float centerY = curveDown ? -radius : radius;
        float currentX = -totalWidth * 0.5f;
        Paint.FontMetrics fm = basePaint.getFontMetrics();
        float baselineShift = -(fm.ascent + fm.descent) * 0.5f;

        TextPaint strokePaint = null;
        if (tl.stroke.enabled && tl.stroke.width > 0.3f) {
            strokePaint = new TextPaint(basePaint);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);
            strokePaint.setStrokeWidth(tl.stroke.width * 2f);
            strokePaint.setColor(tl.stroke.color);
            applyDashEffect(strokePaint, tl.stroke);
        }

        TextPaint fillPaint = new TextPaint(basePaint);
        if (fillShader != null) fillPaint.setShader(fillShader);
        if (tl.shadow.enabled) {
            fillPaint.setShadowLayer(Math.max(1f, tl.shadow.blur),
                    tl.shadow.offsetX, tl.shadow.offsetY, tl.shadow.color);
        }

        for (String cluster : clusters) {
            float cw = basePaint.measureText(cluster);
            float midArc = currentX + cw * 0.5f;
            float angleRad = midArc / radius;
            float angleDeg = (float) Math.toDegrees(angleRad) * (curveDown ? -1f : 1f);

            canvas.save();
            canvas.translate(0f, centerY);
            canvas.rotate(angleDeg);
            canvas.translate(-cw * 0.5f, (curveDown ? radius : -radius) + baselineShift);
            if (strokePaint != null) {
                canvas.drawText(cluster, 0f, 0f, strokePaint);
            }
            canvas.drawText(cluster, 0f, 0f, fillPaint);
            canvas.restore();
            currentX += cw;
        }
    }

    private static List<String> splitGraphemes(String s) {
        List<String> out = new ArrayList<>();
        BreakIterator it = BreakIterator.getCharacterInstance();
        it.setText(s);
        int start = it.first();
        for (int end = it.next(); end != BreakIterator.DONE; start = end, end = it.next()) {
            out.add(s.substring(start, end));
        }
        return out;
    }

    private static float measureGraphemeWidth(String s, TextPaint tp) {
        return Math.max(10f, tp.measureText(s));
    }

    private static void drawShapeLayer(ShapeLayer sl, Canvas canvas, boolean exportMode) {
        float w = sl.width;
        float h = sl.height;
        float hw = w * 0.5f;
        float hh = h * 0.5f;
        Path path = ShapePathBuilder.build(sl.shapeKey, w, h, sl.cornerRadiusPct,
                sl.polygonSides, sl.starPoints, sl.innerRadiusPct);
        boolean isWire = ShapePathBuilder.isWireframe(sl.shapeKey);

        if (isWire) {
            float wireWidth = Math.max(3f, Math.min(w, h) * 0.026f)
                    + (sl.stroke.enabled ? Math.max(0f, sl.stroke.width * 0.65f) : 0f);
            Paint wp = new Paint(Paint.ANTI_ALIAS_FLAG);
            wp.setStyle(Paint.Style.STROKE);
            wp.setStrokeJoin(Paint.Join.ROUND);
            wp.setStrokeCap(Paint.Cap.ROUND);
            wp.setStrokeWidth(wireWidth);

            // 1. 3D Extrusion for wireframe
            if (sl.depth3d >= 1f) {
                Paint dp = new Paint(wp);
                dp.setColor(sl.color3d);
                int steps = Math.min(20, Math.round(sl.depth3d));
                for (int i = steps; i >= 1; i--) {
                    canvas.save();
                    canvas.translate(i * 0.9f, i * 1.1f);
                    canvas.drawPath(path, dp);
                    canvas.restore();
                }
            }

            // 2. Outer Shadow for wireframe
            if (sl.shadow.enabled) {
                Paint sp = new Paint(wp);
                sp.setColor(sl.shadow.color);
                if (sl.shadow.blur > 0.5f) {
                    sp.setMaskFilter(new BlurMaskFilter(sl.shadow.blur, BlurMaskFilter.Blur.NORMAL));
                }
                canvas.save();
                canvas.translate(sl.shadow.offsetX, sl.shadow.offsetY);
                canvas.drawPath(path, sp);
                canvas.restore();
            }

            // 3. Optional crisp stroke backdrop if stroke color differs
            if (sl.stroke.enabled && sl.stroke.width > 0.3f) {
                Paint bp = new Paint(wp);
                bp.setStrokeWidth(wireWidth + sl.stroke.width);
                bp.setColor(sl.stroke.color);
                applyDashEffect(bp, sl.stroke);
                canvas.drawPath(path, bp);
            }

            // 4. Primary Wireframe edges (uses fillColor / gradient / texture, respects 0% opacity!)
            float fillAlpha = sl.transparentFill ? 0f : Math.max(0f, Math.min(1f, sl.fillOpacity));
            if (fillAlpha > 0.005f) {
                Shader shader = resolveFillShader(sl.fillColor, sl.textureId, sl.texturePath, w, h, -hw, -hh);
                if (shader != null) wp.setShader(shader);
                else wp.setColor(sl.fillColor.primaryColor());
                int baseAlpha = (shader != null) ? 255 : Color.alpha(sl.fillColor.primaryColor());
                wp.setAlpha(Math.round(baseAlpha * fillAlpha));
                if (sl.emboss.enabled) {
                    float pad = wireWidth * 1.6f + Math.max(14f, sl.emboss.bevel * 2.2f);
                    RectF sBounds = new RectF(-hw - pad, -hh - pad, hw + pad, hh + pad);
                    renderCanvasOpWith3dEmboss(canvas, sBounds, sl.emboss, exportMode, off ->
                            off.drawPath(path, wp));
                } else {
                    canvas.drawPath(path, wp);
                }
            }
            return;
        }

        // 1. 3D Extrusion
        if (sl.depth3d >= 1f) {
            Paint dp = new Paint(Paint.ANTI_ALIAS_FLAG);
            dp.setStyle(Paint.Style.FILL);
            dp.setColor(sl.color3d);
            int steps = Math.min(24, Math.round(sl.depth3d));
            for (int i = steps; i >= 1; i--) {
                canvas.save();
                canvas.translate(i * 0.9f, i * 1.1f);
                canvas.drawPath(path, dp);
                canvas.restore();
            }
        }

        // 2. Outer Shadow
        if (sl.shadow.enabled) {
            Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
            sp.setStyle(Paint.Style.FILL);
            sp.setColor(sl.shadow.color);
            if (sl.shadow.blur > 0.5f) {
                sp.setMaskFilter(new BlurMaskFilter(sl.shadow.blur, BlurMaskFilter.Blur.NORMAL));
            }
            canvas.save();
            canvas.translate(sl.shadow.offsetX, sl.shadow.offsetY);
            canvas.drawPath(path, sp);
            canvas.restore();
        }

        // 3. Fill (independent fillOpacity — 0% leaves stroke fully visible!)
        float fillAlpha = Math.max(0f, Math.min(1f, sl.fillOpacity));
        if (!sl.transparentFill && fillAlpha > 0.005f) {
            Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
            fp.setStyle(Paint.Style.FILL);
            Shader shader = resolveFillShader(sl.fillColor, sl.textureId, sl.texturePath, w, h, -hw, -hh);
            if (shader != null) fp.setShader(shader);
            else fp.setColor(sl.fillColor.primaryColor());
            int baseAlpha = (shader != null) ? 255 : Color.alpha(sl.fillColor.primaryColor());
            fp.setAlpha(Math.round(baseAlpha * fillAlpha));
            if (sl.emboss.enabled) {
                float pad = Math.max(16f, sl.emboss.bevel * 2.2f);
                RectF sBounds = new RectF(-hw - pad, -hh - pad, hw + pad, hh + pad);
                renderCanvasOpWith3dEmboss(canvas, sBounds, sl.emboss, exportMode, off ->
                        off.drawPath(path, fp));
            } else {
                canvas.drawPath(path, fp);
            }
        }

        // 4. Inner Shadow
        if (sl.innerShadow.enabled && !sl.transparentFill && fillAlpha > 0.05f) {
            canvas.save();
            canvas.clipPath(path);
            Paint isp = new Paint(Paint.ANTI_ALIAS_FLAG);
            isp.setStyle(Paint.Style.STROKE);
            isp.setStrokeWidth(Math.max(4f, sl.innerShadow.blur * 1.6f));
            isp.setColor(sl.innerShadow.color);
            isp.setMaskFilter(new BlurMaskFilter(Math.max(1f, sl.innerShadow.blur), BlurMaskFilter.Blur.NORMAL));
            canvas.translate(sl.innerShadow.offsetX, sl.innerShadow.offsetY);
            canvas.drawPath(path, isp);
            canvas.restore();
        }

        // 5. Stroke
        if (sl.stroke.enabled && sl.stroke.width > 0.3f) {
            Paint stp = new Paint(Paint.ANTI_ALIAS_FLAG);
            stp.setStyle(Paint.Style.STROKE);
            stp.setStrokeJoin(Paint.Join.ROUND);
            stp.setStrokeCap(Paint.Cap.ROUND);
            stp.setStrokeWidth(sl.stroke.width);
            stp.setColor(sl.stroke.color);
            applyDashEffect(stp, sl.stroke);
            canvas.drawPath(path, stp);
        }
    }

    private static void drawImageLayer(ImageLayer img, Canvas canvas, boolean exportMode) {
        float w = img.width;
        float h = img.height;
        float hw = w * 0.5f;
        float hh = h * 0.5f;
        RectF dst = new RectF(-hw, -hh, hw, hh);
        ImageAdjustments adj = img.adjustments;

        // Shadow behind image frame
        if (img.shadow.enabled) {
            Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
            sp.setColor(img.shadow.color);
            if (img.shadow.blur > 0.5f) {
                sp.setMaskFilter(new BlurMaskFilter(img.shadow.blur, BlurMaskFilter.Blur.NORMAL));
            }
            Path mPath = ShapePathBuilder.buildMask(adj.maskType, w, h, adj.maskCornerPct);
            canvas.save();
            canvas.translate(img.shadow.offsetX, img.shadow.offsetY);
            if (mPath != null) canvas.drawPath(mPath, sp);
            else canvas.drawRect(dst, sp);
            canvas.restore();
        }

        // Emoji/symbol sticker rendered ultra-crisp at exact proportional size regardless of zoom/export resolution
        if (img.stickerEmoji != null && !img.stickerEmoji.isEmpty() && (img.assetPath == null || img.assetPath.isEmpty())) {
            int renderPx = Math.max(128, Math.min(1024, Math.round(Math.max(w, h) * (exportMode ? 1.5f : 1.0f))));
            Bitmap emoBmp = Bitmap.createBitmap(renderPx, renderPx, Bitmap.Config.ARGB_8888);
            Canvas ec = new Canvas(emoBmp);
            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
            tp.setTextSize(renderPx * 0.78f);
            tp.setTextAlign(Paint.Align.CENTER);
            Paint.FontMetrics fm = tp.getFontMetrics();
            ec.drawText(img.stickerEmoji, renderPx * 0.5f,
                    renderPx * 0.5f - (fm.ascent + fm.descent) * 0.5f, tp);
            Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            canvas.drawBitmap(emoBmp, new Rect(0, 0, renderPx, renderPx), dst, bp);
            emoBmp.recycle();
            return;
        }

        Bitmap bmp = AssetUtils.loadBitmapCached(img.assetPath, exportMode ? 3200 : 1400);
        if (bmp == null) {
            Paint ph = new Paint(Paint.ANTI_ALIAS_FLAG);
            ph.setColor(Color.parseColor("#E5E8EE"));
            canvas.drawRoundRect(dst, 12f, 12f, ph);
            return;
        }

        // Apply optional chroma-key Erase Color cleanly
        Bitmap renderBmp = bmp;
        if (adj.eraseColorEnabled) {
            renderBmp = applyEraseColor(bmp, adj.eraseColorValue, adj.eraseColorTolerance,
                    exportMode ? 1200 : 800);
        }

        int saved = canvas.saveLayer(dst.left - 8f, dst.top - 8f, dst.right + 8f, dst.bottom + 8f, null);

        // Mask clip
        Path maskPath = ShapePathBuilder.buildMask(adj.maskType, w, h, adj.maskCornerPct);
        if (maskPath != null) {
            if (adj.maskInvert) {
                Path outer = new Path();
                outer.addRect(dst, Path.Direction.CW);
                outer.op(maskPath, Path.Op.DIFFERENCE);
                canvas.clipPath(outer);
            } else {
                canvas.clipPath(maskPath);
            }
        }

        canvas.save();
        canvas.scale(adj.flipH ? -1f : 1f, adj.flipV ? -1f : 1f);

        int sx = Math.max(0, Math.round(adj.cropLeft * renderBmp.getWidth()));
        int sy = Math.max(0, Math.round(adj.cropTop * renderBmp.getHeight()));
        int sr = Math.min(renderBmp.getWidth(), Math.max(sx + 1, Math.round(adj.cropRight * renderBmp.getWidth())));
        int sb = Math.min(renderBmp.getHeight(), Math.max(sy + 1, Math.round(adj.cropBottom * renderBmp.getHeight())));
        Rect srcRect = new Rect(sx, sy, sr, sb);

        Paint ip = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        if (adj.hasColorAdjustments()) {
            ip.setColorFilter(buildColorMatrixFilter(adj));
        }
        if (img.emboss.enabled) {
            final Bitmap bmpToDraw = renderBmp;
            renderCanvasOpWith3dEmboss(canvas, dst, img.emboss, exportMode, off ->
                    off.drawBitmap(bmpToDraw, srcRect, dst, ip));
        } else {
            canvas.drawBitmap(renderBmp, srcRect, dst, ip);
        }
        canvas.restore();

        // Manual eraser / restore strokes
        if (!img.eraserStrokes.isEmpty()) {
            Paint ep = new Paint(Paint.ANTI_ALIAS_FLAG);
            ep.setStyle(Paint.Style.STROKE);
            ep.setStrokeCap(Paint.Cap.ROUND);
            ep.setStrokeJoin(Paint.Join.ROUND);
            for (DrawStroke stroke : img.eraserStrokes) {
                if (stroke.points.isEmpty()) continue;
                ep.setStrokeWidth(stroke.width);
                if (DrawStroke.TOOL_RESTORE.equals(stroke.tool)) {
                    ep.setXfermode(null);
                    ep.setColor(Color.TRANSPARENT);
                } else {
                    ep.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
                    ep.setColor(Color.BLACK);
                }
                Path sp = buildSmoothPath(stroke.points, w, h, true);
                canvas.drawPath(sp, ep);
            }
        }

        canvas.restoreToCount(saved);
        if (renderBmp != bmp) {
            renderBmp.recycle();
        }

        // Image-level vignette/stripes
        if (adj.vignette > 0.5f) {
            float strength = Math.min(1f, adj.vignette / 100f);
            Paint vp = new Paint(Paint.ANTI_ALIAS_FLAG);
            vp.setShader(new RadialGradient(0, 0, Math.max(hw, hh) * 1.15f,
                    new int[]{Color.TRANSPARENT, Color.argb(Math.round(strength * 200), 0, 0, 0)},
                    new float[]{0.45f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(dst, vp);
        }

        // Stroke border
        if (img.stroke.enabled && img.stroke.width > 0.3f) {
            Paint stp = new Paint(Paint.ANTI_ALIAS_FLAG);
            stp.setStyle(Paint.Style.STROKE);
            stp.setStrokeWidth(img.stroke.width);
            stp.setColor(img.stroke.color);
            applyDashEffect(stp, img.stroke);
            if (maskPath != null && !adj.maskInvert) canvas.drawPath(maskPath, stp);
            else canvas.drawRect(dst, stp);
        }
    }

    public static Bitmap applyEraseColor(Bitmap src, int targetColor, float tolerancePct) {
        return applyEraseColor(src, targetColor, tolerancePct, 800);
    }

    public static Bitmap applyEraseColor(Bitmap src, int targetColor, float tolerancePct, int maxDim) {
        int maxSide = Math.max(src.getWidth(), src.getHeight());
        int w = src.getWidth();
        int h = src.getHeight();
        if (maxSide > maxDim && maxDim > 0) {
            float ratio = maxDim / (float) maxSide;
            w = Math.max(1, Math.round(w * ratio));
            h = Math.max(1, Math.round(h * ratio));
        }
        Bitmap work = Bitmap.createScaledBitmap(src, w, h, true).copy(Bitmap.Config.ARGB_8888, true);
        int[] pixels = new int[w * h];
        work.getPixels(pixels, 0, w, 0, 0, w, h);
        int tr = Color.red(targetColor);
        int tg = Color.green(targetColor);
        int tb = Color.blue(targetColor);
        float outerDist = Math.max(4f, (tolerancePct / 100f) * 260f);
        float feather = Math.max(10f, outerDist * 0.25f);
        float innerDist = Math.max(0f, outerDist - feather);
        float outerSq = outerDist * outerDist;
        float innerSq = innerDist * innerDist;
        float invSpan = 1f / Math.max(1f, outerDist - innerDist);

        for (int i = 0; i < pixels.length; i++) {
            int c = pixels[i];
            int a = (c >>> 24) & 0xFF;
            if (a == 0) continue;
            int dr = ((c >>> 16) & 0xFF) - tr;
            int dg = ((c >>> 8) & 0xFF) - tg;
            int db = (c & 0xFF) - tb;
            int dSq = dr * dr + dg * dg + db * db;
            if (dSq <= innerSq) {
                pixels[i] = 0;
            } else if (dSq < outerSq) {
                float d = (float) Math.sqrt(dSq);
                float t = (d - innerDist) * invSpan;
                float smooth = t * t * (3f - 2f * t);
                int newA = Math.round(a * smooth);
                pixels[i] = (newA << 24) | (c & 0x00FFFFFF);
            }
        }
        work.setPixels(pixels, 0, w, 0, 0, w, h);
        return work;
    }

    private static void drawDrawingLayer(DrawingLayer dl, Canvas canvas) {
        float hw = dl.width * 0.5f;
        float hh = dl.height * 0.5f;
        int saved = canvas.saveLayer(-hw, -hh, hw, hh, null);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);

        for (DrawStroke s : dl.strokes) {
            if (s.points.isEmpty()) continue;
            p.setMaskFilter(null);
            p.setXfermode(null);
            p.setStrokeWidth(s.width);
            if (DrawStroke.TOOL_ERASER.equals(s.tool)) {
                p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
                p.setColor(Color.BLACK);
            } else {
                p.setColor(s.color);
                float alpha = s.opacity;
                if (DrawStroke.TOOL_MARKER.equals(s.tool)) alpha *= 0.45f;
                else if (DrawStroke.TOOL_PENCIL.equals(s.tool)) alpha *= 0.72f;
                if (DrawStroke.TOOL_SOFT.equals(s.tool)) {
                    p.setMaskFilter(new BlurMaskFilter(Math.max(2f, s.width * 0.5f), BlurMaskFilter.Blur.NORMAL));
                }
                p.setAlpha(Math.round(Math.max(0f, Math.min(1f, alpha)) * 255f));
            }
            if (s.points.size() == 1) {
                float[] pt = s.points.get(0);
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(pt[0], pt[1], s.width * 0.5f, p);
                p.setStyle(Paint.Style.STROKE);
            } else {
                Path path = buildSmoothPath(s.points, 1f, 1f, false);
                canvas.drawPath(path, p);
            }
        }
        canvas.restoreToCount(saved);
    }

    private static void drawGroupLayer(Context context, GroupLayer gl, Canvas canvas, boolean exportMode) {
        float sx = (gl.baseWidth > 1f) ? (gl.width / gl.baseWidth) : 1f;
        float sy = (gl.baseHeight > 1f) ? (gl.height / gl.baseHeight) : 1f;
        boolean needScale = Math.abs(sx - 1f) > 0.001f || Math.abs(sy - 1f) > 0.001f;
        if (needScale) {
            canvas.save();
            canvas.scale(sx, sy);
        }
        for (LayerModel child : gl.children) {
            drawLayer(context, child, canvas, exportMode);
        }
        if (needScale) {
            canvas.restore();
        }
    }

    private static Path buildSmoothPath(List<float[]> pts, float sx, float sy, boolean centeredNorm) {
        Path path = new Path();
        if (pts.isEmpty()) return path;
        float x0 = pts.get(0)[0] * sx;
        float y0 = pts.get(0)[1] * sy;
        path.moveTo(x0, y0);
        if (pts.size() == 1) {
            path.lineTo(x0 + 0.5f, y0 + 0.5f);
            return path;
        }
        for (int i = 1; i < pts.size() - 1; i++) {
            float xi = pts.get(i)[0] * sx;
            float yi = pts.get(i)[1] * sy;
            float xn = pts.get(i + 1)[0] * sx;
            float yn = pts.get(i + 1)[1] * sy;
            path.quadTo(xi, yi, (xi + xn) * 0.5f, (yi + yn) * 0.5f);
        }
        float[] last = pts.get(pts.size() - 1);
        path.lineTo(last[0] * sx, last[1] * sy);
        return path;
    }

    private static Shader resolveFillShader(ColorSpec spec, String textureId, String texturePath,
                                            float w, float h, float offsetX, float offsetY) {
        Bitmap texBmp = null;
        if (texturePath != null && !texturePath.isEmpty()) {
            texBmp = AssetUtils.loadBitmapCached(texturePath, 640);
        } else if (textureId != null && !textureId.isEmpty()) {
            texBmp = AssetUtils.getBuiltinTexture(textureId);
        }
        if (texBmp != null) {
            BitmapShader bs = new BitmapShader(texBmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            Matrix m = new Matrix();
            float scale = Math.max(w / Math.max(1f, texBmp.getWidth()), h / Math.max(1f, texBmp.getHeight()));
            m.setScale(Math.max(0.5f, scale * 0.85f), Math.max(0.5f, scale * 0.85f));
            m.postTranslate(offsetX, offsetY);
            bs.setLocalMatrix(m);
            return bs;
        }
        Shader s = spec.createShader(w, h);
        if (s != null) {
            Matrix m = new Matrix();
            m.setTranslate(offsetX, offsetY);
            s.setLocalMatrix(m);
        }
        return s;
    }

    private static void applyDashEffect(Paint p, StrokeConfig sc) {
        float w = Math.max(2f, sc.width);
        if (sc.dashStyle == StrokeConfig.STYLE_DASHED) {
            p.setPathEffect(new DashPathEffect(new float[]{w * 3f, w * 1.8f}, 0f));
        } else if (sc.dashStyle == StrokeConfig.STYLE_DOTTED) {
            p.setPathEffect(new DashPathEffect(new float[]{w * 0.4f, w * 1.8f}, 0f));
        } else {
            p.setPathEffect(null);
        }
    }

    private interface DrawOp {
        void draw(Canvas offCanvas);
    }

    /**
     * Hardware-safe 3D Bevel & Emboss renderer.
     * Builds a smooth height map from the rendered alpha silhouette (via 2-pass separable box blur),
     * computes surface normal gradients against the directional light vector, and shades crisp
     * glossy specular highlights + deep chiseled shadows right onto the original RGB artwork.
     * Renders identically on hardware canvases, software canvases, thumbnails, PNG, JPG, and PDF exports.
     */
    private static void renderCanvasOpWith3dEmboss(Canvas target, RectF bounds,
                                                   com.design.nova.studio.models.EmbossConfig cfg,
                                                   boolean exportMode, DrawOp op) {
        float bwF = Math.max(1f, bounds.width());
        float bhF = Math.max(1f, bounds.height());
        float maxTex = exportMode ? 1400f : 720f;
        float scale = Math.min(1f, maxTex / Math.max(bwF, bhF));
        int bw = Math.max(4, Math.round(bwF * scale));
        int bh = Math.max(4, Math.round(bhF * scale));

        Bitmap work;
        try {
            work = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        } catch (OutOfMemoryError oom) {
            op.draw(target);
            return;
        }
        Canvas off = new Canvas(work);
        off.scale(scale, scale);
        off.translate(-bounds.left, -bounds.top);
        op.draw(off);

        int[] pixels = new int[bw * bh];
        work.getPixels(pixels, 0, bw, 0, 0, bw, bh);

        // Extract alpha height map (0..255)
        float[] hMap = new float[bw * bh];
        boolean hasAnyOpaque = false;
        for (int i = 0; i < pixels.length; i++) {
            int a = (pixels[i] >>> 24) & 0xFF;
            hMap[i] = a;
            if (a > 8) hasAnyOpaque = true;
        }
        if (!hasAnyOpaque) {
            work.recycle();
            return;
        }

        // Smooth bevel depth radius scaled relative to bitmap size so 3D relief looks bold at every zoom
        int radius = Math.max(2, Math.min(16, Math.round(cfg.bevel * 0.95f * scale + 1f)));
        float[] tmp = new float[bw * bh];
        boxBlurH(hMap, tmp, bw, bh, radius);
        boxBlurV(tmp, hMap, bw, bh, radius);
        // Second smoothing pass yields silky curved pillow bevels (instead of flat linear ramps)
        int r2 = Math.max(1, radius / 2);
        boxBlurH(hMap, tmp, bw, bh, r2);
        boxBlurV(tmp, hMap, bw, bh, r2);

        double rad = Math.toRadians(cfg.lightAngleDeg);
        float lx = (float) Math.cos(rad);
        float ly = (float) Math.sin(rad);

        float strength = Math.max(0.35f, Math.min(1.6f, cfg.intensity * 1.45f));
        float shadowPower = Math.max(0.40f, Math.min(1.0f, (1.15f - cfg.ambient) * 0.95f + 0.25f));
        float specGain = Math.max(0.55f, Math.min(1.65f, cfg.specular * 0.22f + 0.45f));
        // Slope boost proportional to bevel width so strong 3D ridges pop unmistakably
        float slopeScale = (0.042f + radius * 0.0055f) * strength;

        for (int y = 1; y < bh - 1; y++) {
            int row = y * bw;
            for (int x = 1; x < bw - 1; x++) {
                int idx = row + x;
                int c = pixels[idx];
                int a = (c >>> 24) & 0xFF;
                if (a < 6) continue;

                // Surface gradient (pointing uphill toward interior of letter/shape)
                float gx = (hMap[idx + 1] - hMap[idx - 1]);
                float gy = (hMap[idx + bw] - hMap[idx - bw]);
                float dot = (gx * lx + gy * ly) * slopeScale;

                if (Math.abs(dot) < 0.02f) continue;

                int r = (c >>> 16) & 0xFF;
                int g = (c >>> 8) & 0xFF;
                int b = c & 0xFF;

                if (dot > 0f) {
                    // Light-facing slope -> crisp bright highlight + glossy specular sheen
                    float hl = Math.min(1f, dot * 0.85f);
                    float gloss = (float) Math.pow(hl, 2.2) * 0.65f * specGain;
                    float mix = Math.min(0.92f, hl * 0.62f * specGain + gloss);
                    r = Math.min(255, Math.round(r + (255 - r) * mix));
                    g = Math.min(255, Math.round(g + (255 - g) * mix));
                    b = Math.min(255, Math.round(b + (255 - b) * mix));
                } else {
                    // Shadow-facing slope -> deep sculpted 3D shading
                    float sh = Math.min(0.88f, (-dot) * 0.78f * shadowPower);
                    float keep = 1f - sh;
                    r = Math.max(0, Math.round(r * keep));
                    g = Math.max(0, Math.round(g * keep));
                    b = Math.max(0, Math.round(b * keep));
                }
                pixels[idx] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }

        work.setPixels(pixels, 0, bw, 0, 0, bw, bh);

        // Subtle crisp raised 3D shadow rim opposite light direction so embossed object lifts off canvas
        float rimDist = Math.max(1.5f, Math.min(9f, cfg.bevel * 0.42f));
        Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        rimPaint.setColorFilter(new android.graphics.PorterDuffColorFilter(
                Color.argb(Math.round(135f * shadowPower), 0, 0, 0), PorterDuff.Mode.SRC_IN));
        target.save();
        target.translate(-lx * rimDist, -ly * rimDist);
        target.drawBitmap(work, new Rect(0, 0, bw, bh), bounds, rimPaint);
        target.restore();

        // Crisp subtle top light lip so edge catches light sharply
        Paint hiPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        hiPaint.setColorFilter(new android.graphics.PorterDuffColorFilter(
                Color.argb(Math.round(115f * Math.min(1f, specGain)), 255, 255, 255), PorterDuff.Mode.SRC_IN));
        target.save();
        target.translate(lx * Math.max(1f, rimDist * 0.48f), ly * Math.max(1f, rimDist * 0.48f));
        target.drawBitmap(work, new Rect(0, 0, bw, bh), bounds, hiPaint);
        target.restore();

        Paint outPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        target.drawBitmap(work, new Rect(0, 0, bw, bh), bounds, outPaint);
        work.recycle();
    }

    private static void boxBlurH(float[] src, float[] dst, int w, int h, int radius) {
        int win = radius * 2 + 1;
        float inv = 1f / win;
        for (int y = 0; y < h; y++) {
            int row = y * w;
            float sum = src[row] * (radius + 1);
            for (int x = 1; x <= radius; x++) {
                sum += src[row + Math.min(w - 1, x)];
            }
            for (int x = 0; x < w; x++) {
                dst[row + x] = sum * inv;
                int addIdx = Math.min(w - 1, x + radius + 1);
                int subIdx = Math.max(0, x - radius);
                sum += src[row + addIdx] - src[row + subIdx];
            }
        }
    }

    private static void boxBlurV(float[] src, float[] dst, int w, int h, int radius) {
        int win = radius * 2 + 1;
        float inv = 1f / win;
        for (int x = 0; x < w; x++) {
            float sum = src[x] * (radius + 1);
            for (int y = 1; y <= radius; y++) {
                sum += src[Math.min(h - 1, y) * w + x];
            }
            for (int y = 0; y < h; y++) {
                dst[y * w + x] = sum * inv;
                int addIdx = Math.min(h - 1, y + radius + 1) * w + x;
                int subIdx = Math.max(0, y - radius) * w + x;
                sum += src[addIdx] - src[subIdx];
            }
        }
    }

    public static ColorMatrixColorFilter buildColorMatrixFilter(ImageAdjustments adj) {
        ColorMatrix cm = new ColorMatrix();

        // Filter presets
        float fi = Math.max(0f, Math.min(1f, adj.filterIntensity / 100f));
        if (adj.filterType != null && fi > 0.01f) {
            ColorMatrix filter = new ColorMatrix();
            switch (adj.filterType) {
                case ImageAdjustments.FILTER_GRAYSCALE:
                    filter.setSaturation(0f);
                    break;
                case ImageAdjustments.FILTER_SEPIA:
                    filter.set(new float[]{
                            0.393f, 0.769f, 0.189f, 0, 0,
                            0.349f, 0.686f, 0.168f, 0, 0,
                            0.272f, 0.534f, 0.131f, 0, 0,
                            0, 0, 0, 1, 0
                    });
                    break;
                case ImageAdjustments.FILTER_VINTAGE:
                    filter.set(new float[]{
                            0.9f, 0.25f, 0.1f, 0, 12,
                            0.1f, 0.85f, 0.05f, 0, 8,
                            0.05f, 0.1f, 0.68f, 0, -5,
                            0, 0, 0, 1, 0
                    });
                    break;
                case ImageAdjustments.FILTER_WARM:
                    filter.setScale(1.12f, 1.02f, 0.88f, 1f);
                    break;
                case ImageAdjustments.FILTER_COOL:
                    filter.setScale(0.90f, 1.02f, 1.15f, 1f);
                    break;
                case ImageAdjustments.FILTER_FADE:
                    filter.set(new float[]{
                            0.85f, 0, 0, 0, 26,
                            0, 0.85f, 0, 0, 26,
                            0, 0, 0.88f, 0, 30,
                            0, 0, 0, 1, 0
                    });
                    break;
                case ImageAdjustments.FILTER_VIBRANT:
                    filter.setSaturation(1.45f);
                    break;
                case ImageAdjustments.FILTER_INVERT:
                    filter.set(new float[]{
                            -1, 0, 0, 0, 255,
                            0, -1, 0, 0, 255,
                            0, 0, -1, 0, 255,
                            0, 0, 0, 1, 0
                    });
                    break;
                case ImageAdjustments.FILTER_DRAMATIC:
                    filter.setSaturation(0.7f);
                    ColorMatrix dc = new ColorMatrix(new float[]{
                            1.35f, 0, 0, 0, -35,
                            0, 1.35f, 0, 0, -35,
                            0, 0, 1.35f, 0, -35,
                            0, 0, 0, 1, 0
                    });
                    filter.postConcat(dc);
                    break;
                case ImageAdjustments.FILTER_FILM:
                    filter.set(new float[]{
                            1.05f, 0.05f, 0, 0, 10,
                            0, 1.0f, 0.04f, 0, 6,
                            0, 0.05f, 0.92f, 0, 14,
                            0, 0, 0, 1, 0
                    });
                    break;
                default:
                    break;
            }
            cm.postConcat(filter);
        }

        // Saturation
        if (Math.abs(adj.saturation) > 0.1f) {
            ColorMatrix sat = new ColorMatrix();
            sat.setSaturation(Math.max(0f, 1f + adj.saturation / 100f));
            cm.postConcat(sat);
        }

        // Hue rotation
        if (Math.abs(adj.hue) > 0.1f) {
            float rad = (float) Math.toRadians(adj.hue);
            float cos = (float) Math.cos(rad);
            float sin = (float) Math.sin(rad);
            float lumR = 0.213f, lumG = 0.715f, lumB = 0.072f;
            ColorMatrix hm = new ColorMatrix(new float[]{
                    lumR + cos * (1 - lumR) + sin * (-lumR), lumG + cos * (-lumG) + sin * (-lumG), lumB + cos * (-lumB) + sin * (1 - lumB), 0, 0,
                    lumR + cos * (-lumR) + sin * (0.143f), lumG + cos * (1 - lumG) + sin * (0.140f), lumB + cos * (-lumB) + sin * (-0.283f), 0, 0,
                    lumR + cos * (-lumR) + sin * (-(1 - lumR)), lumG + cos * (-lumG) + sin * (lumG), lumB + cos * (1 - lumB) + sin * (lumB), 0, 0,
                    0, 0, 0, 1, 0
            });
            cm.postConcat(hm);
        }

        // Brightness + Exposure + Contrast + Temperature
        float contrast = 1f + adj.contrast / 100f;
        contrast = Math.max(0.2f, Math.min(2.5f, contrast));
        float translate = (adj.brightness + adj.exposure * 0.8f) * 1.4f + (-0.5f * contrast + 0.5f) * 255f;
        float tempShift = adj.temperature * 0.45f;
        ColorMatrix bc = new ColorMatrix(new float[]{
                contrast, 0, 0, 0, translate + tempShift,
                0, contrast, 0, 0, translate,
                0, 0, contrast, 0, translate - tempShift,
                0, 0, 0, 1, 0
        });
        cm.postConcat(bc);

        return new ColorMatrixColorFilter(cm);
    }

    private static void drawBitmapCenterCrop(Canvas canvas, Bitmap bmp, RectF dst, Paint p) {
        float srcRatio = bmp.getWidth() / (float) Math.max(1, bmp.getHeight());
        float dstRatio = dst.width() / Math.max(1f, dst.height());
        Rect src;
        if (srcRatio > dstRatio) {
            int cw = Math.round(bmp.getHeight() * dstRatio);
            int left = (bmp.getWidth() - cw) / 2;
            src = new Rect(left, 0, left + cw, bmp.getHeight());
        } else {
            int ch = Math.round(bmp.getWidth() / dstRatio);
            int top = (bmp.getHeight() - ch) / 2;
            src = new Rect(0, top, bmp.getWidth(), top + ch);
        }
        canvas.drawBitmap(bmp, src, dst, p);
    }

    public static Bitmap renderLayerThumbnail(@NonNull Context context, @NonNull LayerModel layer, int sizePx) {
        Bitmap bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float maxDim = Math.max(1f, Math.max(layer.width * Math.abs(layer.scaleX),
                layer.height * Math.abs(layer.scaleY)));
        float scale = (sizePx * 0.78f) / maxDim;
        c.save();
        c.translate(sizePx * 0.5f, sizePx * 0.5f);
        c.scale(scale, scale);
        c.translate(-layer.x, -layer.y);
        boolean oldRefl = layer.reflectionEnabled;
        boolean oldVis = layer.visible;
        layer.reflectionEnabled = false;
        layer.visible = true;
        drawLayer(context, layer, c);
        layer.reflectionEnabled = oldRefl;
        layer.visible = oldVis;
        c.restore();
        return bmp;
    }
}
