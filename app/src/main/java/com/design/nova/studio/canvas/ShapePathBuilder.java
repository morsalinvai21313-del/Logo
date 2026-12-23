package com.design.nova.studio.canvas;

import android.graphics.Path;
import android.graphics.RectF;

import com.design.nova.studio.R;

/**
 * Generates crisp vector Paths for all 23 Shapes Studio shapes and mask clips.
 * Paths are constructed in local space centered at (0,0) covering [-w/2, w/2] x [-h/2, h/2].
 */
public final class ShapePathBuilder {

    private ShapePathBuilder() {
    }

    public static String shapeKeyForDrawable(int drawableRes) {
        if (drawableRes == R.drawable.shape_rect) return "rect";
        if (drawableRes == R.drawable.shape_circle) return "circle";
        if (drawableRes == R.drawable.shape_semicircle) return "semicircle";
        if (drawableRes == R.drawable.shape_arrow_right) return "arrow_right";
        if (drawableRes == R.drawable.shape_triangle) return "triangle";
        if (drawableRes == R.drawable.shape_right_triangle) return "right_triangle";
        if (drawableRes == R.drawable.shape_star) return "star";
        if (drawableRes == R.drawable.shape_heart) return "heart";
        if (drawableRes == R.drawable.shape_bolt) return "bolt";
        if (drawableRes == R.drawable.shape_diamond) return "diamond";
        if (drawableRes == R.drawable.shape_pentagon) return "pentagon";
        if (drawableRes == R.drawable.shape_hexagon) return "hexagon";
        if (drawableRes == R.drawable.shape_speech_rect) return "speech_rect";
        if (drawableRes == R.drawable.shape_speech_round) return "speech_round";
        if (drawableRes == R.drawable.shape_thought) return "thought";
        if (drawableRes == R.drawable.shape_arrow_double) return "arrow_double";
        if (drawableRes == R.drawable.shape_arrow_down) return "arrow_down";
        if (drawableRes == R.drawable.shape_octagon) return "octagon";
        if (drawableRes == R.drawable.shape_cross) return "cross";
        if (drawableRes == R.drawable.shape_chevron_tag) return "chevron_tag";
        if (drawableRes == R.drawable.shape_pill_tag) return "pill_tag";
        if (drawableRes == R.drawable.shape_teardrop) return "teardrop";
        if (drawableRes == R.drawable.shape_custom) return "custom";
        return "rect";
    }

    public static Path build(String key, float w, float h, float cornerRadiusPct,
                             int polygonSides, int starPoints, float innerRadiusPct) {
        Path p = new Path();
        float hw = Math.max(1f, w * 0.5f);
        float hh = Math.max(1f, h * 0.5f);
        float minHalf = Math.min(hw, hh);
        float r = minHalf * Math.max(0f, Math.min(1f, cornerRadiusPct / 100f));

        switch (key != null ? key : "rect") {
            case "circle":
                p.addOval(new RectF(-hw, -hh, hw, hh), Path.Direction.CW);
                break;

            case "semicircle":
                p.moveTo(-hw, hh);
                p.arcTo(new RectF(-hw, -hh, hw, hh * 3f), 180f, 180f, false);
                p.close();
                break;

            case "triangle":
                p.moveTo(0f, -hh);
                p.lineTo(hw, hh);
                p.lineTo(-hw, hh);
                p.close();
                break;

            case "right_triangle":
                p.moveTo(-hw, -hh);
                p.lineTo(hw, hh);
                p.lineTo(-hw, hh);
                p.close();
                break;

            case "star":
                addStarPath(p, hw, hh, Math.max(3, starPoints),
                        Math.max(0.15f, Math.min(0.85f, innerRadiusPct / 100f)));
                break;

            case "heart":
                p.moveTo(0f, hh * 0.92f);
                p.cubicTo(-hw * 1.15f, hh * 0.18f, -hw * 1.15f, -hh * 0.95f, 0f, -hh * 0.32f);
                p.cubicTo(hw * 1.15f, -hh * 0.95f, hw * 1.15f, hh * 0.18f, 0f, hh * 0.92f);
                p.close();
                break;

            case "bolt":
                p.moveTo(hw * 0.15f, -hh);
                p.lineTo(-hw * 0.65f, hh * 0.08f);
                p.lineTo(-hw * 0.02f, hh * 0.08f);
                p.lineTo(-hw * 0.25f, hh);
                p.lineTo(hw * 0.68f, -hh * 0.12f);
                p.lineTo(hw * 0.08f, -hh * 0.12f);
                p.close();
                break;

            case "diamond":
                p.moveTo(0f, -hh);
                p.lineTo(hw, 0f);
                p.lineTo(0f, hh);
                p.lineTo(-hw, 0f);
                p.close();
                break;

            case "pentagon":
                addPolygonPath(p, hw, hh, 5, -90f);
                break;

            case "hexagon":
                addPolygonPath(p, hw, hh, 6, -90f);
                break;

            case "octagon":
                addPolygonPath(p, hw, hh, 8, -22.5f);
                break;

            case "arrow_right":
                p.moveTo(-hw, -hh * 0.38f);
                p.lineTo(hw * 0.25f, -hh * 0.38f);
                p.lineTo(hw * 0.25f, -hh);
                p.lineTo(hw, 0f);
                p.lineTo(hw * 0.25f, hh);
                p.lineTo(hw * 0.25f, hh * 0.38f);
                p.lineTo(-hw, hh * 0.38f);
                p.close();
                break;

            case "arrow_double":
                p.moveTo(-hw, 0f);
                p.lineTo(-hw * 0.42f, -hh);
                p.lineTo(-hw * 0.42f, -hh * 0.36f);
                p.lineTo(hw * 0.42f, -hh * 0.36f);
                p.lineTo(hw * 0.42f, -hh);
                p.lineTo(hw, 0f);
                p.lineTo(hw * 0.42f, hh);
                p.lineTo(hw * 0.42f, hh * 0.36f);
                p.lineTo(-hw * 0.42f, hh * 0.36f);
                p.lineTo(-hw * 0.42f, hh);
                p.close();
                break;

            case "arrow_down":
                p.moveTo(-hw * 0.38f, -hh);
                p.lineTo(hw * 0.38f, -hh);
                p.lineTo(hw * 0.38f, hh * 0.25f);
                p.lineTo(hw, hh * 0.25f);
                p.lineTo(0f, hh);
                p.lineTo(-hw, hh * 0.25f);
                p.lineTo(-hw * 0.38f, hh * 0.25f);
                p.close();
                break;

            case "speech_rect": {
                float bodyBottom = hh * 0.58f;
                float rr = Math.min(minHalf * 0.22f, r);
                p.addRoundRect(new RectF(-hw, -hh, hw, bodyBottom), rr, rr, Path.Direction.CW);
                p.moveTo(-hw * 0.35f, bodyBottom - 2f);
                p.lineTo(-hw * 0.55f, hh);
                p.lineTo(-hw * 0.02f, bodyBottom - 2f);
                p.close();
                break;
            }

            case "speech_round":
                p.addOval(new RectF(-hw, -hh, hw, hh * 0.65f), Path.Direction.CW);
                p.moveTo(-hw * 0.38f, hh * 0.42f);
                p.lineTo(-hw * 0.62f, hh);
                p.lineTo(-hw * 0.04f, hh * 0.52f);
                p.close();
                break;

            case "thought":
                p.addOval(new RectF(-hw, -hh, hw, hh * 0.48f), Path.Direction.CW);
                p.addCircle(hw * 0.18f, hh * 0.66f, Math.max(4f, minHalf * 0.13f), Path.Direction.CW);
                p.addCircle(hw * 0.36f, hh * 0.88f, Math.max(3f, minHalf * 0.08f), Path.Direction.CW);
                break;

            case "cross": {
                float t = minHalf * 0.28f;
                p.moveTo(-hw + t, -hh);
                p.lineTo(0f, -t);
                p.lineTo(hw - t, -hh);
                p.lineTo(hw, -hh + t);
                p.lineTo(t, 0f);
                p.lineTo(hw, hh - t);
                p.lineTo(hw - t, hh);
                p.lineTo(0f, t);
                p.lineTo(-hw + t, hh);
                p.lineTo(-hw, hh - t);
                p.lineTo(-t, 0f);
                p.lineTo(-hw, -hh + t);
                p.close();
                break;
            }

            case "chevron_tag":
                p.moveTo(-hw, -hh);
                p.lineTo(hw * 0.62f, -hh);
                p.lineTo(hw, 0f);
                p.lineTo(hw * 0.62f, hh);
                p.lineTo(-hw, hh);
                p.close();
                break;

            case "pill_tag": {
                float rr = Math.min(hw, hh);
                p.moveTo(-hw + rr, -hh);
                p.lineTo(hw * 0.6f, -hh);
                p.lineTo(hw, 0f);
                p.lineTo(hw * 0.6f, hh);
                p.lineTo(-hw + rr, hh);
                p.arcTo(new RectF(-hw, -hh, -hw + 2f * rr, hh), 90f, 180f, false);
                p.close();
                break;
            }

            case "teardrop":
                p.moveTo(hw, -hh);
                p.lineTo(0f, -hh);
                p.cubicTo(-hw, -hh, -hw, hh, 0f, hh);
                p.cubicTo(hw, hh, hw, 0f, hw, -hh);
                p.close();
                break;

            case "custom":
                addStarPath(p, hw, hh, Math.max(3, starPoints > 0 ? starPoints : 8),
                        Math.max(0.2f, Math.min(0.95f, innerRadiusPct / 100f)));
                break;

            case "rect":
            default:
                p.addRoundRect(new RectF(-hw, -hh, hw, hh), r, r, Path.Direction.CW);
                break;
        }
        return p;
    }

    public static Path buildMask(String maskType, float w, float h, float cornerPct) {
        if (maskType == null || "none".equals(maskType)) return null;
        switch (maskType) {
            case "circle":
                return build("circle", w, h, 0, 0, 0, 0);
            case "rounded":
                return build("rect", w, h, cornerPct > 0 ? cornerPct : 24f, 0, 0, 0);
            case "rect":
                return build("rect", w, h, 0, 0, 0, 0);
            case "star":
                return build("star", w, h, 0, 5, 5, 44f);
            case "heart":
                return build("heart", w, h, 0, 0, 0, 0);
            case "hexagon":
                return build("hexagon", w, h, 0, 6, 0, 0);
            default:
                return null;
        }
    }

    private static void addPolygonPath(Path p, float hw, float hh, int sides, float startAngleDeg) {
        for (int i = 0; i < sides; i++) {
            double rad = Math.toRadians(startAngleDeg + (360.0 / sides) * i);
            float x = (float) Math.cos(rad) * hw;
            float y = (float) Math.sin(rad) * hh;
            if (i == 0) p.moveTo(x, y);
            else p.lineTo(x, y);
        }
        p.close();
    }

    private static void addStarPath(Path p, float hw, float hh, int points, float innerRatio) {
        int total = points * 2;
        for (int i = 0; i < total; i++) {
            double rad = Math.toRadians(-90.0 + (360.0 / total) * i);
            float scale = (i % 2 == 0) ? 1f : innerRatio;
            float x = (float) Math.cos(rad) * hw * scale;
            float y = (float) Math.sin(rad) * hh * scale;
            if (i == 0) p.moveTo(x, y);
            else p.lineTo(x, y);
        }
        p.close();
    }
}
