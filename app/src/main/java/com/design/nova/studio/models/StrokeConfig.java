package com.design.nova.studio.models;

import android.graphics.Color;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Stroke / outline configuration for text, shapes, and images.
 */
public class StrokeConfig {
    public static final int STYLE_SOLID = 0;
    public static final int STYLE_DASHED = 1;
    public static final int STYLE_DOTTED = 2;

    public boolean enabled = false;
    public int color = Color.WHITE;
    public float width = 6f;
    public int dashStyle = STYLE_SOLID;

    public StrokeConfig() {
    }

    public StrokeConfig copy() {
        StrokeConfig s = new StrokeConfig();
        s.enabled = enabled;
        s.color = color;
        s.width = width;
        s.dashStyle = dashStyle;
        return s;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("enabled", enabled);
        o.put("color", color);
        o.put("width", width);
        o.put("dashStyle", dashStyle);
        return o;
    }

    public static StrokeConfig fromJson(JSONObject o) {
        StrokeConfig s = new StrokeConfig();
        if (o == null) return s;
        s.enabled = o.optBoolean("enabled", false);
        s.color = o.optInt("color", Color.WHITE);
        s.width = (float) o.optDouble("width", 6.0);
        s.dashStyle = o.optInt("dashStyle", STYLE_SOLID);
        return s;
    }
}
