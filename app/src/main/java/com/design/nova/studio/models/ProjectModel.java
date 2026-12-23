package com.design.nova.studio.models;

import android.graphics.Color;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Root document model representing a Designova Studio project (.dsn).
 * Layers are stored in rendering order: index 0 = bottom-most, last = top-most.
 */
public class ProjectModel {
    public static final int SCHEMA_VERSION = 2;

    public static final String BG_TRANSPARENT = "transparent";
    public static final String BG_SOLID = "solid";
    public static final String BG_GRADIENT = "gradient";
    public static final String BG_IMAGE = "image";

    public String id = UUID.randomUUID().toString();
    public String name = "Untitled Design";
    public int version = SCHEMA_VERSION;
    public long lastModified = System.currentTimeMillis();

    public int canvasWidth = 1080;
    public int canvasHeight = 1080;

    public String backgroundType = BG_GRADIENT;
    public ColorSpec bgColor = ColorSpec.radial(0xFFCBD5F5, 0xFF6474A8);
    public String bgImagePath = "";
    public boolean isThemeDefaultBg = true;

    public ImageAdjustments globalEffects = new ImageAdjustments();

    // Bottom-to-top render order
    public final List<LayerModel> layers = new ArrayList<>();

    public ProjectModel() {
    }

    public LayerModel findLayerById(String layerId) {
        if (layerId == null) return null;
        for (LayerModel l : layers) {
            if (layerId.equals(l.id)) return l;
        }
        return null;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("name", name);
        o.put("version", version);
        o.put("lastModified", lastModified);
        o.put("canvasWidth", canvasWidth);
        o.put("canvasHeight", canvasHeight);
        o.put("backgroundType", backgroundType);
        o.put("bgColor", bgColor.toJson());
        o.put("bgImagePath", bgImagePath);
        o.put("isThemeDefaultBg", isThemeDefaultBg);
        o.put("globalEffects", globalEffects.toJson());
        JSONArray arr = new JSONArray();
        for (LayerModel l : layers) {
            arr.put(l.toJson());
        }
        o.put("layers", arr);
        return o;
    }

    public String toJsonString() {
        try {
            return toJson().toString();
        } catch (JSONException e) {
            return "{}";
        }
    }

    public static ProjectModel fromJson(JSONObject o) {
        ProjectModel p = new ProjectModel();
        if (o == null) return p;
        p.id = o.optString("id", UUID.randomUUID().toString());
        p.name = o.optString("name", "Untitled Design");
        p.version = o.optInt("version", SCHEMA_VERSION);
        p.lastModified = o.optLong("lastModified", System.currentTimeMillis());
        p.canvasWidth = Math.max(100, Math.min(8000, o.optInt("canvasWidth", 1080)));
        p.canvasHeight = Math.max(100, Math.min(8000, o.optInt("canvasHeight", 1080)));
        p.backgroundType = o.optString("backgroundType", BG_TRANSPARENT);
        p.bgColor = ColorSpec.fromJson(o.optJSONObject("bgColor"));
        p.bgImagePath = o.optString("bgImagePath", "");
        p.isThemeDefaultBg = o.optBoolean("isThemeDefaultBg", false);
        p.globalEffects = ImageAdjustments.fromJson(o.optJSONObject("globalEffects"));
        JSONArray arr = o.optJSONArray("layers");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                LayerModel l = LayerModel.fromJson(arr.optJSONObject(i));
                if (l != null) p.layers.add(l);
            }
        }
        return p;
    }

    public static ProjectModel fromJsonString(String json) {
        if (json == null || json.isEmpty()) return new ProjectModel();
        try {
            return fromJson(new JSONObject(json));
        } catch (JSONException e) {
            return new ProjectModel();
        }
    }
}
