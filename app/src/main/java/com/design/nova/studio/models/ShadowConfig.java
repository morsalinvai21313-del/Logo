package com.design.nova.studio.models;

import android.graphics.Color;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Shadow / Inner Shadow configuration.
 */
public class ShadowConfig {
    public boolean enabled = false;
    public int color = Color.argb(140, 15, 23, 42);
    public float blur = 14f;
    public float offsetX = 0f;
    public float offsetY = 6f;

    public ShadowConfig() {
    }

    public ShadowConfig copy() {
        ShadowConfig s = new ShadowConfig();
        s.enabled = enabled;
        s.color = color;
        s.blur = blur;
        s.offsetX = offsetX;
        s.offsetY = offsetY;
        return s;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("enabled", enabled);
        o.put("color", color);
        o.put("blur", blur);
        o.put("offsetX", offsetX);
        o.put("offsetY", offsetY);
        return o;
    }

    public static ShadowConfig fromJson(JSONObject o) {
        ShadowConfig s = new ShadowConfig();
        if (o == null) return s;
        s.enabled = o.optBoolean("enabled", false);
        s.color = o.optInt("color", s.color);
        s.blur = (float) o.optDouble("blur", 14.0);
        s.offsetX = (float) o.optDouble("offsetX", 0.0);
        s.offsetY = (float) o.optDouble("offsetY", 6.0);
        return s;
    }
}
