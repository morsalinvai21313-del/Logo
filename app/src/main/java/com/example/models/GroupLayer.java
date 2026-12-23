package com.example.models;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Group layer containing child layers (ordered bottom-to-top) that move/scale/rotate together.
 */
public class GroupLayer extends LayerModel {
    public final List<LayerModel> children = new ArrayList<>();

    public GroupLayer() {
        this.type = LayerType.GROUP;
        this.name = "Group";
    }

    @Override
    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        writeBaseJson(o);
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
        for (LayerModel child : children) {
            c.children.add(child.deepCopy());
        }
        return c;
    }
}
