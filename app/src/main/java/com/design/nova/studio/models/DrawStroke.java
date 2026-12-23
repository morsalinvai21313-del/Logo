package com.design.nova.studio.models;

import android.graphics.Color;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a single vector/freehand/eraser stroke in document or local layer coordinates.
 */
public class DrawStroke {
    public static final String TOOL_PEN = "pen";
    public static final String TOOL_PENCIL = "pencil";
    public static final String TOOL_MARKER = "marker";
    public static final String TOOL_SOFT = "soft";
    public static final String TOOL_HARD = "hard";
    public static final String TOOL_ERASER = "eraser";
    public static final String TOOL_BEZIER = "bezier";
    public static final String TOOL_RESTORE = "restore";

    public String tool = TOOL_PEN;
    public int color = Color.parseColor("#2F5AF6");
    public float width = 12f;
    public float opacity = 1.0f;
    public final List<float[]> points = new ArrayList<>();

    public DrawStroke() {
    }

    public DrawStroke(String tool, int color, float width, float opacity) {
        this.tool = tool;
        this.color = color;
        this.width = width;
        this.opacity = opacity;
    }

    public DrawStroke copy() {
        DrawStroke s = new DrawStroke(tool, color, width, opacity);
        for (float[] pt : points) {
            s.points.add(new float[]{pt[0], pt[1]});
        }
        return s;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("tool", tool);
        o.put("color", color);
        o.put("width", width);
        o.put("opacity", opacity);
        JSONArray pts = new JSONArray();
        for (float[] p : points) {
            JSONArray pair = new JSONArray();
            pair.put(p[0]);
            pair.put(p[1]);
            pts.put(pair);
        }
        o.put("points", pts);
        return o;
    }

    public static DrawStroke fromJson(JSONObject o) {
        DrawStroke s = new DrawStroke();
        if (o == null) return s;
        s.tool = o.optString("tool", TOOL_PEN);
        s.color = o.optInt("color", Color.BLACK);
        s.width = (float) o.optDouble("width", 12);
        s.opacity = (float) o.optDouble("opacity", 1.0);
        JSONArray pts = o.optJSONArray("points");
        if (pts != null) {
            for (int i = 0; i < pts.length(); i++) {
                JSONArray pair = pts.optJSONArray(i);
                if (pair != null && pair.length() >= 2) {
                    s.points.add(new float[]{
                            (float) pair.optDouble(0, 0),
                            (float) pair.optDouble(1, 0)
                    });
                }
            }
        }
        return s;
    }
}
