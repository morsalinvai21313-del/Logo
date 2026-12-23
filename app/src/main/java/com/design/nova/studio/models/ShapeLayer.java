package com.design.nova.studio.models;

import android.graphics.Color;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Vector shape layer matching all 23 Shapes Studio shapes + custom polygon/star parameters.
 */
public class ShapeLayer extends LayerModel {
    public String shapeKey = "rect";
    public ColorSpec fillColor = ColorSpec.solid(Color.parseColor("#1F8A78"));
    public float fillOpacity = 1.0f;    // 0..1 — independent of stroke opacity!
    public boolean transparentFill = false;
    public float cornerRadiusPct = 18f; // 0..100
    public int polygonSides = 6;        // for custom/polygon
    public int starPoints = 5;          // for star
    public float innerRadiusPct = 42f;  // 15..85

    public String textureId = "";
    public String texturePath = "";
    public float textureOpacity = 1f;

    public ShapeLayer() {
        this.type = LayerType.SHAPE;
        this.name = "Shape";
        this.width = 340f;
        this.height = 340f;
    }

    public ShapeLayer(String shapeKey, String displayName) {
        this();
        this.shapeKey = shapeKey;
        this.name = displayName;
        if ("arrow_right".equals(shapeKey) || "arrow_double".equals(shapeKey)
                || "chevron_tag".equals(shapeKey) || "pill_tag".equals(shapeKey)) {
            this.width = 400f;
            this.height = 170f;
        } else if ("arrow_down".equals(shapeKey)) {
            this.width = 170f;
            this.height = 380f;
        } else if ("semicircle".equals(shapeKey) || "speech_rect".equals(shapeKey)
                || "speech_round".equals(shapeKey) || "thought".equals(shapeKey)) {
            this.width = 380f;
            this.height = 250f;
        }
    }

    @Override
    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        writeBaseJson(o);
        o.put("shapeKey", shapeKey);
        o.put("fillColor", fillColor.toJson());
        o.put("fillOpacity", fillOpacity);
        o.put("transparentFill", transparentFill);
        o.put("cornerRadiusPct", cornerRadiusPct);
        o.put("polygonSides", polygonSides);
        o.put("starPoints", starPoints);
        o.put("innerRadiusPct", innerRadiusPct);
        o.put("textureId", textureId);
        o.put("texturePath", texturePath);
        o.put("textureOpacity", textureOpacity);
        return o;
    }

    public static ShapeLayer fromJson(JSONObject o) {
        ShapeLayer s = new ShapeLayer();
        s.readBaseJson(o);
        s.type = LayerType.SHAPE;
        s.shapeKey = o.optString("shapeKey", "rect");
        s.fillColor = ColorSpec.fromJson(o.optJSONObject("fillColor"));
        s.fillOpacity = (float) o.optDouble("fillOpacity", 1.0);
        s.transparentFill = o.optBoolean("transparentFill", false);
        s.cornerRadiusPct = (float) o.optDouble("cornerRadiusPct", 18);
        s.polygonSides = o.optInt("polygonSides", 6);
        s.starPoints = o.optInt("starPoints", 5);
        s.innerRadiusPct = (float) o.optDouble("innerRadiusPct", 42);
        s.textureId = o.optString("textureId", "");
        s.texturePath = o.optString("texturePath", "");
        s.textureOpacity = (float) o.optDouble("textureOpacity", 1);
        return s;
    }

    @Override
    public ShapeLayer deepCopy() {
        ShapeLayer c = new ShapeLayer();
        copyBaseTo(c);
        c.shapeKey = shapeKey;
        c.fillColor = fillColor.copy();
        c.fillOpacity = fillOpacity;
        c.transparentFill = transparentFill;
        c.cornerRadiusPct = cornerRadiusPct;
        c.polygonSides = polygonSides;
        c.starPoints = starPoints;
        c.innerRadiusPct = innerRadiusPct;
        c.textureId = textureId;
        c.texturePath = texturePath;
        c.textureOpacity = textureOpacity;
        return c;
    }
}
