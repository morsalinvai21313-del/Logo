package com.design.nova.studio.models;

import android.graphics.Color;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Text layer with full typography, Bangla-safe layout, curved text, gradient/texture fill,
 * background pill, spacing, shadow, inner shadow, stroke, emboss, mask, and reflection.
 */
public class TextLayer extends LayerModel {
    public static final int ALIGN_LEFT = 0;
    public static final int ALIGN_CENTER = 1;
    public static final int ALIGN_RIGHT = 2;

    public String content = "New Text";
    public String fontId = "plus_jakarta_sans";
    public String fontPath = ""; // custom imported .ttf/.otf path in filesDir/fonts
    public float fontSize = 84f; // in document pixels

    public boolean bold = true;
    public boolean italic = false;
    public boolean underline = false;
    public boolean strikethrough = false;

    public ColorSpec color = ColorSpec.solid(Color.parseColor("#181C24"));
    public int alignment = ALIGN_CENTER;

    public float letterSpacing = 0f; // em units (-0.2..0.8)
    public float lineSpacing = 1.15f; // multiplier (0.7..2.5)

    // Background pill behind text
    public boolean bgEnabled = false;
    public ColorSpec bgColor = ColorSpec.solid(Color.parseColor("#EEF2FF"));
    public float bgPadLeft = 28f;
    public float bgPadRight = 28f;
    public float bgPadTop = 18f;
    public float bgPadBottom = 18f;
    public float bgRadius = 24f;
    public float bgOpacity = 1f;

    // Curve bending (-100..100; 0 = straight)
    public float curveStrength = 0f;

    // Texture fill
    public String textureId = "";   // built-in texture key ("gold", "metal", "wood", ...)
    public String texturePath = ""; // imported texture image file
    public float textureOpacity = 1f;

    // Mask clipping
    public String maskType = ImageAdjustments.MASK_NONE;

    public TextLayer() {
        this.type = LayerType.TEXT;
        this.name = "New Text";
        this.width = 520f;
        this.height = 140f;
    }

    public TextLayer(String text) {
        this();
        this.content = text;
        this.name = text.length() > 20 ? text.substring(0, 20) + "…" : text;
    }

    @Override
    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        writeBaseJson(o);
        o.put("content", content);
        o.put("fontId", fontId);
        o.put("fontPath", fontPath);
        o.put("fontSize", fontSize);
        o.put("bold", bold);
        o.put("italic", italic);
        o.put("underline", underline);
        o.put("strikethrough", strikethrough);
        o.put("color", color.toJson());
        o.put("alignment", alignment);
        o.put("letterSpacing", letterSpacing);
        o.put("lineSpacing", lineSpacing);
        o.put("bgEnabled", bgEnabled);
        o.put("bgColor", bgColor.toJson());
        o.put("bgPadLeft", bgPadLeft);
        o.put("bgPadRight", bgPadRight);
        o.put("bgPadTop", bgPadTop);
        o.put("bgPadBottom", bgPadBottom);
        o.put("bgRadius", bgRadius);
        o.put("bgOpacity", bgOpacity);
        o.put("curveStrength", curveStrength);
        o.put("textureId", textureId);
        o.put("texturePath", texturePath);
        o.put("textureOpacity", textureOpacity);
        o.put("maskType", maskType);
        return o;
    }

    public static TextLayer fromJson(JSONObject o) {
        TextLayer t = new TextLayer();
        t.readBaseJson(o);
        t.type = LayerType.TEXT;
        t.content = o.optString("content", "New Text");
        t.fontId = o.optString("fontId", "plus_jakarta_sans");
        t.fontPath = o.optString("fontPath", "");
        t.fontSize = (float) o.optDouble("fontSize", 84);
        t.bold = o.optBoolean("bold", true);
        t.italic = o.optBoolean("italic", false);
        t.underline = o.optBoolean("underline", false);
        t.strikethrough = o.optBoolean("strikethrough", false);
        t.color = ColorSpec.fromJson(o.optJSONObject("color"));
        t.alignment = o.optInt("alignment", ALIGN_CENTER);
        t.letterSpacing = (float) o.optDouble("letterSpacing", 0);
        t.lineSpacing = (float) o.optDouble("lineSpacing", 1.15);
        t.bgEnabled = o.optBoolean("bgEnabled", false);
        t.bgColor = ColorSpec.fromJson(o.optJSONObject("bgColor"));
        t.bgPadLeft = (float) o.optDouble("bgPadLeft", 28);
        t.bgPadRight = (float) o.optDouble("bgPadRight", 28);
        t.bgPadTop = (float) o.optDouble("bgPadTop", 18);
        t.bgPadBottom = (float) o.optDouble("bgPadBottom", 18);
        t.bgRadius = (float) o.optDouble("bgRadius", 24);
        t.bgOpacity = (float) o.optDouble("bgOpacity", 1);
        t.curveStrength = (float) o.optDouble("curveStrength", 0);
        t.textureId = o.optString("textureId", "");
        t.texturePath = o.optString("texturePath", "");
        t.textureOpacity = (float) o.optDouble("textureOpacity", 1);
        t.maskType = o.optString("maskType", ImageAdjustments.MASK_NONE);
        return t;
    }

    @Override
    public TextLayer deepCopy() {
        TextLayer c = new TextLayer();
        copyBaseTo(c);
        c.content = content;
        c.fontId = fontId;
        c.fontPath = fontPath;
        c.fontSize = fontSize;
        c.bold = bold;
        c.italic = italic;
        c.underline = underline;
        c.strikethrough = strikethrough;
        c.color = color.copy();
        c.alignment = alignment;
        c.letterSpacing = letterSpacing;
        c.lineSpacing = lineSpacing;
        c.bgEnabled = bgEnabled;
        c.bgColor = bgColor.copy();
        c.bgPadLeft = bgPadLeft;
        c.bgPadRight = bgPadRight;
        c.bgPadTop = bgPadTop;
        c.bgPadBottom = bgPadBottom;
        c.bgRadius = bgRadius;
        c.bgOpacity = bgOpacity;
        c.curveStrength = curveStrength;
        c.textureId = textureId;
        c.texturePath = texturePath;
        c.textureOpacity = textureOpacity;
        c.maskType = maskType;
        return c;
    }
}
