package com.design.nova.studio.models;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Image or Sticker layer with non-destructive crop, adjustments, filters, mask, and manual eraser strokes.
 */
public class ImageLayer extends LayerModel {
    public String assetPath = "";     // private file path copied from Photo Picker or merged bitmap
    public boolean isSticker = false;
    public int stickerColor = 0;      // optional tint for vector sticker icons (0 = none)
    public String stickerEmoji = "";  // optional crisp built-in badge/sticker key
    public ImageAdjustments adjustments = new ImageAdjustments();

    // Eraser / Restore strokes recorded in normalized local space (-0.5..0.5 of layer w/h)
    public final List<DrawStroke> eraserStrokes = new ArrayList<>();

    public ImageLayer() {
        this.type = LayerType.IMAGE;
        this.name = "Image";
        this.width = 480f;
        this.height = 480f;
    }

    public ImageLayer(String assetPath, String name, float w, float h) {
        this();
        this.assetPath = assetPath;
        this.name = name;
        this.width = w;
        this.height = h;
    }

    @Override
    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        writeBaseJson(o);
        o.put("assetPath", assetPath);
        o.put("isSticker", isSticker);
        o.put("stickerColor", stickerColor);
        o.put("stickerEmoji", stickerEmoji);
        o.put("adjustments", adjustments.toJson());
        JSONArray arr = new JSONArray();
        for (DrawStroke s : eraserStrokes) {
            arr.put(s.toJson());
        }
        o.put("eraserStrokes", arr);
        return o;
    }

    public static ImageLayer fromJson(JSONObject o) {
        ImageLayer img = new ImageLayer();
        img.readBaseJson(o);
        img.type = LayerType.IMAGE;
        img.assetPath = o.optString("assetPath", "");
        img.isSticker = o.optBoolean("isSticker", false);
        img.stickerColor = o.optInt("stickerColor", 0);
        img.stickerEmoji = o.optString("stickerEmoji", "");
        img.adjustments = ImageAdjustments.fromJson(o.optJSONObject("adjustments"));
        JSONArray arr = o.optJSONArray("eraserStrokes");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                img.eraserStrokes.add(DrawStroke.fromJson(arr.optJSONObject(i)));
            }
        }
        return img;
    }

    @Override
    public ImageLayer deepCopy() {
        ImageLayer c = new ImageLayer();
        copyBaseTo(c);
        c.assetPath = assetPath;
        c.isSticker = isSticker;
        c.stickerColor = stickerColor;
        c.stickerEmoji = stickerEmoji;
        c.adjustments = adjustments.copy();
        for (DrawStroke s : eraserStrokes) {
            c.eraserStrokes.add(s.copy());
        }
        return c;
    }
}
