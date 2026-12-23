package com.design.nova.studio.models;

import android.graphics.Color;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Non-destructive image and global canvas adjustments, filters, crop, mask, and erase color.
 */
public class ImageAdjustments {
    public static final String FILTER_NONE = "none";
    public static final String FILTER_GRAYSCALE = "grayscale";
    public static final String FILTER_SEPIA = "sepia";
    public static final String FILTER_VINTAGE = "vintage";
    public static final String FILTER_WARM = "warm";
    public static final String FILTER_COOL = "cool";
    public static final String FILTER_FADE = "fade";
    public static final String FILTER_VIBRANT = "vibrant";
    public static final String FILTER_INVERT = "invert";
    public static final String FILTER_DRAMATIC = "dramatic";
    public static final String FILTER_FILM = "film";

    public static final String MASK_NONE = "none";
    public static final String MASK_CIRCLE = "circle";
    public static final String MASK_ROUNDED = "rounded";
    public static final String MASK_RECT = "rect";
    public static final String MASK_STAR = "star";
    public static final String MASK_HEART = "heart";
    public static final String MASK_HEXAGON = "hexagon";

    // Sliders: -100..100 for most; 0..100 for vignette/noise/stripes/blur
    public float brightness = 0f;
    public float contrast = 0f;
    public float saturation = 0f;
    public float hue = 0f; // -180..180
    public float exposure = 0f;
    public float temperature = 0f;
    public float vignette = 0f;
    public float noise = 0f;
    public float stripes = 0f;
    public float blur = 0f;
    public float globalRotate = 0f;

    public String filterType = FILTER_NONE;
    public float filterIntensity = 100f;

    public boolean flipH = false;
    public boolean flipV = false;

    // Non-destructive normalized crop rect (0..1)
    public float cropLeft = 0f;
    public float cropTop = 0f;
    public float cropRight = 1f;
    public float cropBottom = 1f;

    public String maskType = MASK_NONE;
    public boolean maskInvert = false;
    public float maskCornerPct = 20f;

    // Erase Color (chroma key removal)
    public boolean eraseColorEnabled = false;
    public int eraseColorValue = Color.WHITE;
    public float eraseColorTolerance = 28f; // 0..100

    public ImageAdjustments() {
    }

    public boolean hasColorAdjustments() {
        return Math.abs(brightness) > 0.1f
                || Math.abs(contrast) > 0.1f
                || Math.abs(saturation) > 0.1f
                || Math.abs(hue) > 0.1f
                || Math.abs(exposure) > 0.1f
                || Math.abs(temperature) > 0.1f
                || (filterType != null && !FILTER_NONE.equals(filterType));
    }

    public ImageAdjustments copy() {
        ImageAdjustments a = new ImageAdjustments();
        a.brightness = brightness;
        a.contrast = contrast;
        a.saturation = saturation;
        a.hue = hue;
        a.exposure = exposure;
        a.temperature = temperature;
        a.vignette = vignette;
        a.noise = noise;
        a.stripes = stripes;
        a.blur = blur;
        a.globalRotate = globalRotate;
        a.filterType = filterType;
        a.filterIntensity = filterIntensity;
        a.flipH = flipH;
        a.flipV = flipV;
        a.cropLeft = cropLeft;
        a.cropTop = cropTop;
        a.cropRight = cropRight;
        a.cropBottom = cropBottom;
        a.maskType = maskType;
        a.maskInvert = maskInvert;
        a.maskCornerPct = maskCornerPct;
        a.eraseColorEnabled = eraseColorEnabled;
        a.eraseColorValue = eraseColorValue;
        a.eraseColorTolerance = eraseColorTolerance;
        return a;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("brightness", brightness);
        o.put("contrast", contrast);
        o.put("saturation", saturation);
        o.put("hue", hue);
        o.put("exposure", exposure);
        o.put("temperature", temperature);
        o.put("vignette", vignette);
        o.put("noise", noise);
        o.put("stripes", stripes);
        o.put("blur", blur);
        o.put("globalRotate", globalRotate);
        o.put("filterType", filterType);
        o.put("filterIntensity", filterIntensity);
        o.put("flipH", flipH);
        o.put("flipV", flipV);
        o.put("cropLeft", cropLeft);
        o.put("cropTop", cropTop);
        o.put("cropRight", cropRight);
        o.put("cropBottom", cropBottom);
        o.put("maskType", maskType);
        o.put("maskInvert", maskInvert);
        o.put("maskCornerPct", maskCornerPct);
        o.put("eraseColorEnabled", eraseColorEnabled);
        o.put("eraseColorValue", eraseColorValue);
        o.put("eraseColorTolerance", eraseColorTolerance);
        return o;
    }

    public static ImageAdjustments fromJson(JSONObject o) {
        ImageAdjustments a = new ImageAdjustments();
        if (o == null) return a;
        a.brightness = (float) o.optDouble("brightness", 0);
        a.contrast = (float) o.optDouble("contrast", 0);
        a.saturation = (float) o.optDouble("saturation", 0);
        a.hue = (float) o.optDouble("hue", 0);
        a.exposure = (float) o.optDouble("exposure", 0);
        a.temperature = (float) o.optDouble("temperature", 0);
        a.vignette = (float) o.optDouble("vignette", 0);
        a.noise = (float) o.optDouble("noise", 0);
        a.stripes = (float) o.optDouble("stripes", 0);
        a.blur = (float) o.optDouble("blur", 0);
        a.globalRotate = (float) o.optDouble("globalRotate", 0);
        a.filterType = o.optString("filterType", FILTER_NONE);
        a.filterIntensity = (float) o.optDouble("filterIntensity", 100);
        a.flipH = o.optBoolean("flipH", false);
        a.flipV = o.optBoolean("flipV", false);
        a.cropLeft = (float) o.optDouble("cropLeft", 0);
        a.cropTop = (float) o.optDouble("cropTop", 0);
        a.cropRight = (float) o.optDouble("cropRight", 1);
        a.cropBottom = (float) o.optDouble("cropBottom", 1);
        a.maskType = o.optString("maskType", MASK_NONE);
        a.maskInvert = o.optBoolean("maskInvert", false);
        a.maskCornerPct = (float) o.optDouble("maskCornerPct", 20);
        a.eraseColorEnabled = o.optBoolean("eraseColorEnabled", false);
        a.eraseColorValue = o.optInt("eraseColorValue", Color.WHITE);
        a.eraseColorTolerance = (float) o.optDouble("eraseColorTolerance", 28);
        return a;
    }
}
