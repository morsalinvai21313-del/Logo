package com.design.nova.studio.models;

import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;

/**
 * Represents either a solid color or a linear/radial gradient.
 */
public class ColorSpec {
    public static final int MODE_SOLID = 0;
    public static final int MODE_LINEAR = 1;
    public static final int MODE_RADIAL = 2;

    public int mode = MODE_SOLID;
    public int solidColor = Color.parseColor("#181C24");
    public int[] gradientColors = new int[]{Color.parseColor("#2F5AF6"), Color.parseColor("#7C3AED")};
    public float[] gradientStops = new float[]{0f, 1f};
    public float angleDeg = 45f;

    public ColorSpec() {
    }

    public static ColorSpec solid(int color) {
        ColorSpec spec = new ColorSpec();
        spec.mode = MODE_SOLID;
        spec.solidColor = color;
        return spec;
    }

    public static ColorSpec linear(int start, int end, float angleDeg) {
        ColorSpec spec = new ColorSpec();
        spec.mode = MODE_LINEAR;
        spec.gradientColors = new int[]{start, end};
        spec.gradientStops = new float[]{0f, 1f};
        spec.angleDeg = angleDeg;
        return spec;
    }

    public static ColorSpec radial(int center, int outer) {
        ColorSpec spec = new ColorSpec();
        spec.mode = MODE_RADIAL;
        spec.gradientColors = new int[]{center, outer};
        spec.gradientStops = new float[]{0f, 1f};
        return spec;
    }

    public ColorSpec copy() {
        ColorSpec c = new ColorSpec();
        c.mode = this.mode;
        c.solidColor = this.solidColor;
        c.gradientColors = Arrays.copyOf(this.gradientColors, this.gradientColors.length);
        c.gradientStops = Arrays.copyOf(this.gradientStops, this.gradientStops.length);
        c.angleDeg = this.angleDeg;
        return c;
    }

    public int primaryColor() {
        if (mode == MODE_SOLID || gradientColors == null || gradientColors.length == 0) {
            return solidColor;
        }
        return gradientColors[0];
    }

    public Shader createShader(float width, float height) {
        if (mode == MODE_SOLID || gradientColors == null || gradientColors.length < 2) {
            return null;
        }
        float w = Math.max(1f, width);
        float h = Math.max(1f, height);
        float[] stops = gradientStops;
        if (stops == null || stops.length != gradientColors.length) {
            stops = new float[gradientColors.length];
            for (int i = 0; i < stops.length; i++) {
                stops[i] = i / (float) Math.max(1, stops.length - 1);
            }
        }
        if (mode == MODE_RADIAL) {
            float radius = Math.max(w, h) * 0.65f;
            return new RadialGradient(w * 0.5f, h * 0.5f, radius,
                    gradientColors, stops, Shader.TileMode.CLAMP);
        }
        double rad = Math.toRadians(angleDeg);
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float halfDiag = (float) (Math.hypot(w, h) * 0.5);
        float dx = (float) Math.cos(rad) * halfDiag;
        float dy = (float) Math.sin(rad) * halfDiag;
        return new LinearGradient(cx - dx, cy - dy, cx + dx, cy + dy,
                gradientColors, stops, Shader.TileMode.CLAMP);
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("mode", mode);
        obj.put("solidColor", solidColor);
        obj.put("angleDeg", angleDeg);
        JSONArray colorsArr = new JSONArray();
        for (int col : gradientColors) colorsArr.put(col);
        obj.put("gradientColors", colorsArr);
        JSONArray stopsArr = new JSONArray();
        for (float st : gradientStops) stopsArr.put(st);
        obj.put("gradientStops", stopsArr);
        return obj;
    }

    public static ColorSpec fromJson(JSONObject obj) {
        if (obj == null) return solid(Color.parseColor("#181C24"));
        ColorSpec spec = new ColorSpec();
        spec.mode = obj.optInt("mode", MODE_SOLID);
        spec.solidColor = obj.optInt("solidColor", Color.parseColor("#181C24"));
        spec.angleDeg = (float) obj.optDouble("angleDeg", 45.0);
        JSONArray ca = obj.optJSONArray("gradientColors");
        if (ca != null && ca.length() >= 2) {
            spec.gradientColors = new int[ca.length()];
            for (int i = 0; i < ca.length(); i++) {
                spec.gradientColors[i] = ca.optInt(i, Color.BLACK);
            }
        }
        JSONArray sa = obj.optJSONArray("gradientStops");
        if (sa != null && sa.length() == spec.gradientColors.length) {
            spec.gradientStops = new float[sa.length()];
            for (int i = 0; i < sa.length(); i++) {
                spec.gradientStops[i] = (float) sa.optDouble(i, i / (float) Math.max(1, sa.length() - 1));
            }
        }
        return spec;
    }
}
