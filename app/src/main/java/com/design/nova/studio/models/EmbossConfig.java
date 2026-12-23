package com.design.nova.studio.models;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Emboss / bevel configuration for text and shapes.
 */
public class EmbossConfig {
    public boolean enabled = false;
    public float lightAngleDeg = 135f;
    public float intensity = 0.7f;
    public float ambient = 0.35f;
    public float specular = 4.5f;
    public float bevel = 4.5f;

    public EmbossConfig() {
    }

    public EmbossConfig copy() {
        EmbossConfig e = new EmbossConfig();
        e.enabled = enabled;
        e.lightAngleDeg = lightAngleDeg;
        e.intensity = intensity;
        e.ambient = ambient;
        e.specular = specular;
        e.bevel = bevel;
        return e;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("enabled", enabled);
        o.put("lightAngleDeg", lightAngleDeg);
        o.put("intensity", intensity);
        o.put("ambient", ambient);
        o.put("specular", specular);
        o.put("bevel", bevel);
        return o;
    }

    public static EmbossConfig fromJson(JSONObject o) {
        EmbossConfig e = new EmbossConfig();
        if (o == null) return e;
        e.enabled = o.optBoolean("enabled", false);
        e.lightAngleDeg = (float) o.optDouble("lightAngleDeg", 135.0);
        e.intensity = (float) o.optDouble("intensity", 0.7);
        e.ambient = (float) o.optDouble("ambient", 0.35);
        e.specular = (float) o.optDouble("specular", 4.5);
        e.bevel = (float) o.optDouble("bevel", 4.5);
        return e;
    }
}
