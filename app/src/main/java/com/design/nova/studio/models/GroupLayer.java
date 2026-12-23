package com.design.nova.studio.models;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Group layer containing child layers (ordered bottom-to-top) that move/scale/stretch/rotate together.
 */
public class GroupLayer extends LayerModel {
    public final List<LayerModel> children = new ArrayList<>();
    /** Original unscaled box dimensions of children so changing width/height scales content in lockstep. */
    public float baseWidth = 0f;
    public float baseHeight = 0f;

    public GroupLayer() {
        this.type = LayerType.GROUP;
        this.name = "Group";
    }

    @Override
    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        writeBaseJson(o);
        o.put("baseWidth", baseWidth > 1f ? baseWidth : width);
        o.put("baseHeight", baseHeight > 1f ? baseHeight : height);
        JSONArray arr = new JSONArray();
        for (LayerModel child : children) {
            arr.put(child.toJson());
        }
        o.put("children", arr);
        return o;
    }

    public static GroupLayer fromJson(JSONObject o) {
        GroupLayer g = new GroupLayer();
        g.readBaseJson(o);
        g.type = LayerType.GROUP;
        g.baseWidth = (float) o.optDouble("baseWidth", g.width);
        g.baseHeight = (float) o.optDouble("baseHeight", g.height);
        if (g.baseWidth <= 1f) g.baseWidth = g.width;
        if (g.baseHeight <= 1f) g.baseHeight = g.height;
        JSONArray arr = o.optJSONArray("children");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                LayerModel child = LayerModel.fromJson(arr.optJSONObject(i));
                if (child != null) g.children.add(child);
            }
        }
        return g;
    }

    @Override
    public GroupLayer deepCopy() {
        GroupLayer c = new GroupLayer();
        copyBaseTo(c);
        c.baseWidth = baseWidth > 1f ? baseWidth : width;
        c.baseHeight = baseHeight > 1f ? baseHeight : height;
        for (LayerModel child : children) {
            c.children.add(child.deepCopy());
        }
        return c;
    }
}
