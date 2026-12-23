package com.design.nova.studio.models;

import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.RectF;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

/**
 * Base document model for every layer on the Designova canvas.
 * Coordinates (x, y) represent the layer's CENTER in document pixel space.
 */
public abstract class LayerModel {
    public enum LayerType {
        TEXT, SHAPE, IMAGE, DRAWING, GROUP
    }

    public String id = UUID.randomUUID().toString();
    public String name = "Layer";
    public LayerType type = LayerType.TEXT;

    // Transform in document pixels
    public float x = 540f;
    public float y = 540f;
    public float width = 320f;
    public float height = 160f;
    public float rotation = 0f;
    public float scaleX = 1f;
    public float scaleY = 1f;

    // Visibility & interaction
    public float opacity = 1f; // 0..1
    public boolean visible = true;
    public boolean locked = false;

    // Common styling / effects
    public ShadowConfig shadow = new ShadowConfig();
    public ShadowConfig innerShadow = new ShadowConfig();
    public StrokeConfig stroke = new StrokeConfig();
    public EmbossConfig emboss = new EmbossConfig();

    public boolean reflectionEnabled = false;
    public float reflectionOffset = 8f;

    // Perspective / 3D transform
    public float perspectiveX = 0f; // -45..45 skew/tilt
    public float perspectiveY = 0f;
    public float rotate3dX = 0f;    // -60..60 degrees
    public float rotate3dY = 0f;
    public float depth3d = 0f;      // 0..30 pixels extrusion
    public int color3d = Color.parseColor("#334155");

    // Transient UI state (not persisted in document JSON)
    public boolean multiSelected = false;

    protected void writeBaseJson(JSONObject o) throws JSONException {
        o.put("id", id);
        o.put("name", name);
        o.put("type", type.name());
        o.put("x", x);
        o.put("y", y);
        o.put("width", width);
        o.put("height", height);
        o.put("rotation", rotation);
        o.put("scaleX", scaleX);
        o.put("scaleY", scaleY);
        o.put("opacity", opacity);
        o.put("visible", visible);
        o.put("locked", locked);
        o.put("shadow", shadow.toJson());
        o.put("innerShadow", innerShadow.toJson());
        o.put("stroke", stroke.toJson());
        o.put("emboss", emboss.toJson());
        o.put("reflectionEnabled", reflectionEnabled);
        o.put("reflectionOffset", reflectionOffset);
        o.put("perspectiveX", perspectiveX);
        o.put("perspectiveY", perspectiveY);
        o.put("rotate3dX", rotate3dX);
        o.put("rotate3dY", rotate3dY);
        o.put("depth3d", depth3d);
        o.put("color3d", color3d);
    }

    protected void readBaseJson(JSONObject o) {
        id = o.optString("id", UUID.randomUUID().toString());
        name = o.optString("name", "Layer");
        x = (float) o.optDouble("x", 540);
        y = (float) o.optDouble("y", 540);
        width = Math.max(20f, (float) o.optDouble("width", 320));
        height = Math.max(20f, (float) o.optDouble("height", 160));
        rotation = (float) o.optDouble("rotation", 0);
        scaleX = (float) o.optDouble("scaleX", 1);
        scaleY = (float) o.optDouble("scaleY", 1);
        opacity = (float) o.optDouble("opacity", 1);
        visible = o.optBoolean("visible", true);
        locked = o.optBoolean("locked", false);
        shadow = ShadowConfig.fromJson(o.optJSONObject("shadow"));
        innerShadow = ShadowConfig.fromJson(o.optJSONObject("innerShadow"));
        stroke = StrokeConfig.fromJson(o.optJSONObject("stroke"));
        emboss = EmbossConfig.fromJson(o.optJSONObject("emboss"));
        reflectionEnabled = o.optBoolean("reflectionEnabled", false);
        reflectionOffset = (float) o.optDouble("reflectionOffset", 8);
        perspectiveX = (float) o.optDouble("perspectiveX", 0);
        perspectiveY = (float) o.optDouble("perspectiveY", 0);
        rotate3dX = (float) o.optDouble("rotate3dX", 0);
        rotate3dY = (float) o.optDouble("rotate3dY", 0);
        depth3d = (float) o.optDouble("depth3d", 0);
        color3d = o.optInt("color3d", color3d);
    }

    protected void copyBaseTo(LayerModel dest) {
        dest.id = UUID.randomUUID().toString();
        dest.name = name;
        dest.type = type;
        dest.x = x;
        dest.y = y;
        dest.width = width;
        dest.height = height;
        dest.rotation = rotation;
        dest.scaleX = scaleX;
        dest.scaleY = scaleY;
        dest.opacity = opacity;
        dest.visible = visible;
        dest.locked = locked;
        dest.shadow = shadow.copy();
        dest.innerShadow = innerShadow.copy();
        dest.stroke = stroke.copy();
        dest.emboss = emboss.copy();
        dest.reflectionEnabled = reflectionEnabled;
        dest.reflectionOffset = reflectionOffset;
        dest.perspectiveX = perspectiveX;
        dest.perspectiveY = perspectiveY;
        dest.rotate3dX = rotate3dX;
        dest.rotate3dY = rotate3dY;
        dest.depth3d = depth3d;
        dest.color3d = color3d;
    }

    public RectF getUnrotatedBounds() {
        float hw = (width * Math.abs(scaleX)) * 0.5f;
        float hh = (height * Math.abs(scaleY)) * 0.5f;
        return new RectF(x - hw, y - hh, x + hw, y + hh);
    }

    public RectF getBoundingBoxInDoc() {
        RectF local = getUnrotatedBounds();
        if (Math.abs(rotation) < 0.01f) {
            return local;
        }
        Matrix m = new Matrix();
        m.setRotate(rotation, x, y);
        RectF out = new RectF();
        m.mapRect(out, local);
        return out;
    }

    public boolean containsPoint(float docX, float docY, float hitPad) {
        float[] pt = new float[]{docX, docY};
        Matrix inv = new Matrix();
        inv.setRotate(-rotation, x, y);
        inv.mapPoints(pt);
        float hw = (width * Math.abs(scaleX)) * 0.5f + hitPad;
        float hh = (height * Math.abs(scaleY)) * 0.5f + hitPad;
        return pt[0] >= x - hw && pt[0] <= x + hw && pt[1] >= y - hh && pt[1] <= y + hh;
    }

    public abstract JSONObject toJson() throws JSONException;

    public abstract LayerModel deepCopy();

    public static LayerModel fromJson(JSONObject o) {
        if (o == null) return null;
        String typeStr = o.optString("type", LayerType.TEXT.name());
        LayerType t;
        try {
            t = LayerType.valueOf(typeStr);
        } catch (IllegalArgumentException e) {
            return null;
        }
        switch (t) {
            case TEXT:
                return TextLayer.fromJson(o);
            case SHAPE:
                return ShapeLayer.fromJson(o);
            case IMAGE:
                return ImageLayer.fromJson(o);
            case DRAWING:
                return DrawingLayer.fromJson(o);
            case GROUP:
                return GroupLayer.fromJson(o);
            default:
                return null;
        }
    }
}
