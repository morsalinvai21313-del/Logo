package com.design.nova.studio.models;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Freehand / Bezier drawing layer storing vector strokes in local coordinates (-width/2 .. width/2).
 */
public class DrawingLayer extends LayerModel {
    public final List<DrawStroke> strokes = new ArrayList<>();

    public DrawingLayer() {
        this.type = LayerType.DRAWING;
        this.name = "Drawing";
        this.width = 1080f;
        this.height = 1080f;
    }

    public DrawingLayer(float docW, float docH) {
        this();
        this.x = docW * 0.5f;
        this.y = docH * 0.5f;
        this.width = docW;
        this.height = docH;
    }

    @Override
    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        writeBaseJson(o);
        JSONArray arr = new JSONArray();
        for (DrawStroke s : strokes) {
            arr.put(s.toJson());
        }
        o.put("strokes", arr);
        return o;
    }

    public static DrawingLayer fromJson(JSONObject o) {
        DrawingLayer d = new DrawingLayer();
        d.readBaseJson(o);
        d.type = LayerType.DRAWING;
        JSONArray arr = o.optJSONArray("strokes");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                d.strokes.add(DrawStroke.fromJson(arr.optJSONObject(i)));
            }
        }
        return d;
    }

    @Override
    public DrawingLayer deepCopy() {
        DrawingLayer c = new DrawingLayer();
        copyBaseTo(c);
        for (DrawStroke s : strokes) {
            c.strokes.add(s.copy());
        }
        return c;
    }
}
