package com.design.nova.studio.canvas;

import android.graphics.Path;
import android.graphics.RectF;

import com.design.nova.studio.R;

/**
 * Generates crisp vector Paths for all 23 Shapes Studio shapes and mask clips.
 * Paths are constructed in local space centered at (0,0) covering [-w/2, w/2] x [-h/2, h/2].
 */
public final class ShapePathBuilder {

    private ShapePathBuilder() {
    }

    public static String shapeKeyForDrawable(int drawableRes) {
        if (drawableRes == R.drawable.shape_rect) return "rect";
        if (drawableRes == R.drawable.shape_circle) return "circle";
        if (drawableRes == R.drawable.shape_semicircle) return "semicircle";
        if (drawableRes == R.drawable.shape_arrow_right) return "arrow_right";
        if (drawableRes == R.drawable.shape_triangle) return "triangle";
        if (drawableRes == R.drawable.shape_right_triangle) return "right_triangle";
        if (drawableRes == R.drawable.shape_star) return "star";
        if (drawableRes == R.drawable.shape_heart) return "heart";
        if (drawableRes == R.drawable.shape_bolt) return "bolt";
        if (drawableRes == R.drawable.shape_diamond) return "diamond";
        if (drawableRes == R.drawable.shape_pentagon) return "pentagon";
        if (drawableRes == R.drawable.shape_hexagon) return "hexagon";
        if (drawableRes == R.drawable.shape_speech_rect) return "speech_rect";
        if (drawableRes == R.drawable.shape_speech_round) return "speech_round";
        if (drawableRes == R.drawable.shape_thought) return "thought";
        if (drawableRes == R.drawable.shape_arrow_double) return "arrow_double";
        if (drawableRes == R.drawable.shape_arrow_down) return "arrow_down";
        if (drawableRes == R.drawable.shape_octagon) return "octagon";
        if (drawableRes == R.drawable.shape_cross) return "cross";
        if (drawableRes == R.drawable.shape_chevron_tag) return "chevron_tag";
        if (drawableRes == R.drawable.shape_pill_tag) return "pill_tag";
        if (drawableRes == R.drawable.shape_teardrop) return "teardrop";
        if (drawableRes == R.drawable.shape_custom) return "custom";
        if (drawableRes == R.drawable.shape_wire_tetrahedron) return "wire_tetrahedron";
        if (drawableRes == R.drawable.shape_wire_cube) return "wire_cube";
        if (drawableRes == R.drawable.shape_wire_octahedron) return "wire_octahedron";
        if (drawableRes == R.drawable.shape_wire_nested_diamond) return "wire_nested_diamond";
        if (drawableRes == R.drawable.shape_wire_dodecahedron) return "wire_dodecahedron";
        if (drawableRes == R.drawable.shape_wire_icosahedron) return "wire_icosahedron";
        if (drawableRes == R.drawable.shape_wire_star_poly) return "wire_star_poly";
        if (drawableRes == R.drawable.shape_wire_sphere) return "wire_sphere";
        if (drawableRes == R.drawable.shape_wire_cube_front) return "wire_cube_front";
        if (drawableRes == R.drawable.shape_wire_prism_ramp) return "wire_prism_ramp";
        if (drawableRes == R.drawable.shape_wire_prism_tent) return "wire_prism_tent";
        if (drawableRes == R.drawable.shape_wire_cylinder) return "wire_cylinder";
        if (drawableRes == R.drawable.shape_wire_tall_box) return "wire_tall_box";
        if (drawableRes == R.drawable.shape_wire_pyramid) return "wire_pyramid";
        if (drawableRes == R.drawable.shape_wire_cone) return "wire_cone";
        if (drawableRes == R.drawable.shape_wire_slab) return "wire_slab";
        if (drawableRes == R.drawable.shape_wire_hex_prism) return "wire_hex_prism";
        if (drawableRes == R.drawable.shape_wire_hex_pyramid) return "wire_hex_pyramid";
        return "rect";
    }

    public static boolean isWireframe(String key) {
        return key != null && key.startsWith("wire_");
    }

    public static Path build(String key, float w, float h, float cornerRadiusPct,
                             int polygonSides, int starPoints, float innerRadiusPct) {
        Path p = new Path();
        float hw = Math.max(1f, w * 0.5f);
        float hh = Math.max(1f, h * 0.5f);
        float minHalf = Math.min(hw, hh);
        float r = minHalf * Math.max(0f, Math.min(1f, cornerRadiusPct / 100f));

        switch (key != null ? key : "rect") {
            case "circle":
                p.addOval(new RectF(-hw, -hh, hw, hh), Path.Direction.CW);
                break;

            case "semicircle":
                p.moveTo(-hw, hh);
                p.arcTo(new RectF(-hw, -hh, hw, hh * 3f), 180f, 180f, false);
                p.close();
                break;

            case "triangle":
                p.moveTo(0f, -hh);
                p.lineTo(hw, hh);
                p.lineTo(-hw, hh);
                p.close();
                break;

            case "right_triangle":
                p.moveTo(-hw, -hh);
                p.lineTo(hw, hh);
                p.lineTo(-hw, hh);
                p.close();
                break;

            case "star":
                addStarPath(p, hw, hh, Math.max(3, starPoints),
                        Math.max(0.15f, Math.min(0.85f, innerRadiusPct / 100f)));
                break;

            case "heart":
                p.moveTo(0f, hh * 0.92f);
                p.cubicTo(-hw * 1.15f, hh * 0.18f, -hw * 1.15f, -hh * 0.95f, 0f, -hh * 0.32f);
                p.cubicTo(hw * 1.15f, -hh * 0.95f, hw * 1.15f, hh * 0.18f, 0f, hh * 0.92f);
                p.close();
                break;

            case "bolt":
                p.moveTo(hw * 0.15f, -hh);
                p.lineTo(-hw * 0.65f, hh * 0.08f);
                p.lineTo(-hw * 0.02f, hh * 0.08f);
                p.lineTo(-hw * 0.25f, hh);
                p.lineTo(hw * 0.68f, -hh * 0.12f);
                p.lineTo(hw * 0.08f, -hh * 0.12f);
                p.close();
                break;

            case "diamond":
                p.moveTo(0f, -hh);
                p.lineTo(hw, 0f);
                p.lineTo(0f, hh);
                p.lineTo(-hw, 0f);
                p.close();
                break;

            case "pentagon":
                addPolygonPath(p, hw, hh, 5, -90f);
                break;

            case "hexagon":
                addPolygonPath(p, hw, hh, 6, -90f);
                break;

            case "octagon":
                addPolygonPath(p, hw, hh, 8, -22.5f);
                break;

            case "arrow_right":
                p.moveTo(-hw, -hh * 0.38f);
                p.lineTo(hw * 0.25f, -hh * 0.38f);
                p.lineTo(hw * 0.25f, -hh);
                p.lineTo(hw, 0f);
                p.lineTo(hw * 0.25f, hh);
                p.lineTo(hw * 0.25f, hh * 0.38f);
                p.lineTo(-hw, hh * 0.38f);
                p.close();
                break;

            case "arrow_double":
                p.moveTo(-hw, 0f);
                p.lineTo(-hw * 0.42f, -hh);
                p.lineTo(-hw * 0.42f, -hh * 0.36f);
                p.lineTo(hw * 0.42f, -hh * 0.36f);
                p.lineTo(hw * 0.42f, -hh);
                p.lineTo(hw, 0f);
                p.lineTo(hw * 0.42f, hh);
                p.lineTo(hw * 0.42f, hh * 0.36f);
                p.lineTo(-hw * 0.42f, hh * 0.36f);
                p.lineTo(-hw * 0.42f, hh);
                p.close();
                break;

            case "arrow_down":
                p.moveTo(-hw * 0.38f, -hh);
                p.lineTo(hw * 0.38f, -hh);
                p.lineTo(hw * 0.38f, hh * 0.25f);
                p.lineTo(hw, hh * 0.25f);
                p.lineTo(0f, hh);
                p.lineTo(-hw, hh * 0.25f);
                p.lineTo(-hw * 0.38f, hh * 0.25f);
                p.close();
                break;

            case "speech_rect": {
                float bodyBottom = hh * 0.58f;
                float rr = Math.min(minHalf * 0.22f, r);
                p.addRoundRect(new RectF(-hw, -hh, hw, bodyBottom), rr, rr, Path.Direction.CW);
                p.moveTo(-hw * 0.35f, bodyBottom - 2f);
                p.lineTo(-hw * 0.55f, hh);
                p.lineTo(-hw * 0.02f, bodyBottom - 2f);
                p.close();
                break;
            }

            case "speech_round":
                p.addOval(new RectF(-hw, -hh, hw, hh * 0.65f), Path.Direction.CW);
                p.moveTo(-hw * 0.38f, hh * 0.42f);
                p.lineTo(-hw * 0.62f, hh);
                p.lineTo(-hw * 0.04f, hh * 0.52f);
                p.close();
                break;

            case "thought":
                p.addOval(new RectF(-hw, -hh, hw, hh * 0.48f), Path.Direction.CW);
                p.addCircle(hw * 0.18f, hh * 0.66f, Math.max(4f, minHalf * 0.13f), Path.Direction.CW);
                p.addCircle(hw * 0.36f, hh * 0.88f, Math.max(3f, minHalf * 0.08f), Path.Direction.CW);
                break;

            case "cross": {
                float t = minHalf * 0.28f;
                p.moveTo(-hw + t, -hh);
                p.lineTo(0f, -t);
                p.lineTo(hw - t, -hh);
                p.lineTo(hw, -hh + t);
                p.lineTo(t, 0f);
                p.lineTo(hw, hh - t);
                p.lineTo(hw - t, hh);
                p.lineTo(0f, t);
                p.lineTo(-hw + t, hh);
                p.lineTo(-hw, hh - t);
                p.lineTo(-t, 0f);
                p.lineTo(-hw, -hh + t);
                p.close();
                break;
            }

            case "chevron_tag":
                p.moveTo(-hw, -hh);
                p.lineTo(hw * 0.62f, -hh);
                p.lineTo(hw, 0f);
                p.lineTo(hw * 0.62f, hh);
                p.lineTo(-hw, hh);
                p.close();
                break;

            case "pill_tag": {
                float rr = Math.min(hw, hh);
                p.moveTo(-hw + rr, -hh);
                p.lineTo(hw * 0.6f, -hh);
                p.lineTo(hw, 0f);
                p.lineTo(hw * 0.6f, hh);
                p.lineTo(-hw + rr, hh);
                p.arcTo(new RectF(-hw, -hh, -hw + 2f * rr, hh), 90f, 180f, false);
                p.close();
                break;
            }

            case "teardrop":
                p.moveTo(hw, -hh);
                p.lineTo(0f, -hh);
                p.cubicTo(-hw, -hh, -hw, hh, 0f, hh);
                p.cubicTo(hw, hh, hw, 0f, hw, -hh);
                p.close();
                break;

            case "custom":
                addStarPath(p, hw, hh, Math.max(3, starPoints > 0 ? starPoints : 8),
                        Math.max(0.2f, Math.min(0.95f, innerRadiusPct / 100f)));
                break;

            case "wire_tetrahedron":
                // Outer triangle + internal apex spokes + nested inner triangle
                addPoly(p, new float[]{0f, -0.88f, 0.88f, 0.72f, -0.88f, 0.72f}, hw, hh);
                addLine(p, 0f, -0.88f, 0f, 0.22f, hw, hh);
                addLine(p, -0.88f, 0.72f, 0f, 0.22f, hw, hh);
                addLine(p, 0.88f, 0.72f, 0f, 0.22f, hw, hh);
                addPoly(p, new float[]{0f, -0.52f, 0.56f, 0.54f, -0.56f, 0.54f}, hw, hh);
                break;

            case "wire_cube":
                // Isometric cube with front Y-edges and rear hidden Y-edges
                addRegularPoly(p, hw * 0.78f, hh * 0.88f, 6, -90f);
                float cyTop = -0.88f;
                float cyMid = 0.0f;
                float cyBot = 0.88f;
                float xR = 0.675f, yUR = -0.44f, yDR = 0.44f;
                // Front face Y
                addLine(p, -xR, yUR, 0f, cyMid, hw, hh);
                addLine(p, xR, yUR, 0f, cyMid, hw, hh);
                addLine(p, 0f, cyMid, 0f, cyBot, hw, hh);
                // Rear internal Y
                addLine(p, 0f, cyTop, 0f, 0.08f, hw, hh);
                addLine(p, -xR, yDR, 0f, 0.08f, hw, hh);
                addLine(p, xR, yDR, 0f, 0.08f, hw, hh);
                break;

            case "wire_octahedron":
                // Diamond outer frame + vertical & horizontal cross axes
                addPoly(p, new float[]{0f, -0.92f, 0.88f, 0f, 0f, 0.92f, -0.88f, 0f}, hw, hh);
                addLine(p, 0f, -0.92f, 0f, 0.92f, hw, hh);
                addLine(p, -0.88f, 0f, 0.88f, 0f, hw, hh);
                break;

            case "wire_nested_diamond":
                // Three layered nested diamonds for 3D depth effect
                addPoly(p, new float[]{0f, -0.92f, 0.86f, 0f, 0f, 0.92f, -0.86f, 0f}, hw, hh);
                addPoly(p, new float[]{0f, -0.64f, 0.62f, 0.02f, 0f, 0.72f, -0.62f, 0.02f}, hw, hh);
                addPoly(p, new float[]{0f, -0.36f, 0.36f, 0.04f, 0f, 0.46f, -0.36f, 0.04f}, hw, hh);
                break;

            case "wire_dodecahedron": {
                // Outer decagon shell + inner pentagon + 5 radial spokes
                addRegularPoly(p, hw * 0.86f, hh * 0.86f, 10, -90f);
                addRegularPoly(p, hw * 0.44f, hh * 0.44f, 5, -90f);
                for (int i = 0; i < 5; i++) {
                    double rad = Math.toRadians(-90.0 + i * 72.0);
                    float ox = (float) Math.cos(rad) * 0.86f;
                    float oy = (float) Math.sin(rad) * 0.86f;
                    float ix = (float) Math.cos(rad) * 0.44f;
                    float iy = (float) Math.sin(rad) * 0.44f;
                    addLine(p, ox, oy, ix, iy, hw, hh);
                }
                break;
            }

            case "wire_icosahedron": {
                // Outer hexagon + central inverted triangle + triangulated spokes
                float[][] hex = new float[6][2];
                for (int i = 0; i < 6; i++) {
                    double rad = Math.toRadians(-90.0 + i * 60.0);
                    hex[i][0] = (float) Math.cos(rad) * 0.86f;
                    hex[i][1] = (float) Math.sin(rad) * 0.86f;
                }
                addRegularPoly(p, hw * 0.86f, hh * 0.86f, 6, -90f);
                float[] t0 = {0f, -0.44f}, t1 = {0.42f, 0.26f}, t2 = {-0.42f, 0.26f};
                addPoly(p, new float[]{t0[0], t0[1], t1[0], t1[1], t2[0], t2[1]}, hw, hh);
                addLine(p, hex[0][0], hex[0][1], t0[0], t0[1], hw, hh);
                addLine(p, hex[1][0], hex[1][1], t0[0], t0[1], hw, hh);
                addLine(p, hex[5][0], hex[5][1], t0[0], t0[1], hw, hh);
                addLine(p, hex[1][0], hex[1][1], t1[0], t1[1], hw, hh);
                addLine(p, hex[2][0], hex[2][1], t1[0], t1[1], hw, hh);
                addLine(p, hex[3][0], hex[3][1], t1[0], t1[1], hw, hh);
                addLine(p, hex[3][0], hex[3][1], t2[0], t2[1], hw, hh);
                addLine(p, hex[4][0], hex[4][1], t2[0], t2[1], hw, hh);
                addLine(p, hex[5][0], hex[5][1], t2[0], t2[1], hw, hh);
                break;
            }

            case "wire_star_poly": {
                // Sacred geometry hexagram inscribed inside hexagon with diagonals
                float[][] hex = new float[6][2];
                for (int i = 0; i < 6; i++) {
                    double rad = Math.toRadians(-90.0 + i * 60.0);
                    hex[i][0] = (float) Math.cos(rad) * 0.86f;
                    hex[i][1] = (float) Math.sin(rad) * 0.86f;
                }
                addRegularPoly(p, hw * 0.86f, hh * 0.86f, 6, -90f);
                addPoly(p, new float[]{hex[0][0], hex[0][1], hex[2][0], hex[2][1], hex[4][0], hex[4][1]}, hw, hh);
                addPoly(p, new float[]{hex[1][0], hex[1][1], hex[3][0], hex[3][1], hex[5][0], hex[5][1]}, hw, hh);
                addLine(p, hex[0][0], hex[0][1], hex[3][0], hex[3][1], hw, hh);
                addLine(p, hex[1][0], hex[1][1], hex[4][0], hex[4][1], hw, hh);
                addLine(p, hex[2][0], hex[2][1], hex[5][0], hex[5][1], hw, hh);
                break;
            }

            case "wire_sphere":
                // Outer circle + vertical meridian ellipse + horizontal equator ellipse + axes
                p.addOval(new RectF(-hw * 0.86f, -hh * 0.86f, hw * 0.86f, hh * 0.86f), Path.Direction.CW);
                p.addOval(new RectF(-hw * 0.42f, -hh * 0.86f, hw * 0.42f, hh * 0.86f), Path.Direction.CW);
                p.addOval(new RectF(-hw * 0.86f, -hh * 0.36f, hw * 0.86f, hh * 0.36f), Path.Direction.CW);
                addLine(p, 0f, -0.86f, 0f, 0.86f, hw, hh);
                addLine(p, -0.86f, 0f, 0.86f, 0f, hw, hh);
                break;

            case "wire_cube_front":
                // Front & back offset squares + 4 corner connectors
                addPoly(p, new float[]{-0.76f, -0.38f, 0.36f, -0.38f, 0.36f, 0.76f, -0.76f, 0.76f}, hw, hh);
                addPoly(p, new float[]{-0.36f, -0.76f, 0.76f, -0.76f, 0.76f, 0.38f, -0.36f, 0.38f}, hw, hh);
                addLine(p, -0.76f, -0.38f, -0.36f, -0.76f, hw, hh);
                addLine(p, 0.36f, -0.38f, 0.76f, -0.76f, hw, hh);
                addLine(p, 0.36f, 0.76f, 0.76f, 0.38f, hw, hh);
                addLine(p, -0.76f, 0.76f, -0.36f, 0.38f, hw, hh);
                break;

            case "wire_prism_ramp":
                // Slanted 3D triangular ramp prism
                addPoly(p, new float[]{-0.76f, 0.62f, 0.08f, -0.72f, 0.28f, 0.42f}, hw, hh);
                addPoly(p, new float[]{-0.22f, 0.82f, 0.68f, -0.52f, 0.84f, 0.62f}, hw, hh);
                addLine(p, -0.76f, 0.62f, -0.22f, 0.82f, hw, hh);
                addLine(p, 0.08f, -0.72f, 0.68f, -0.52f, hw, hh);
                addLine(p, 0.28f, 0.42f, 0.84f, 0.62f, hw, hh);
                break;

            case "wire_prism_tent":
                // Horizontal tent-shaped triangular prism
                addPoly(p, new float[]{-0.86f, 0.56f, -0.44f, -0.32f, -0.02f, 0.34f}, hw, hh);
                addPoly(p, new float[]{0.06f, 0.24f, 0.46f, -0.62f, 0.86f, 0.02f}, hw, hh);
                addLine(p, -0.86f, 0.56f, 0.06f, 0.24f, hw, hh);
                addLine(p, -0.44f, -0.32f, 0.46f, -0.62f, hw, hh);
                addLine(p, -0.02f, 0.34f, 0.86f, 0.02f, hw, hh);
                break;

            case "wire_cylinder":
                // 3D wireframe cylinder with top & bottom ellipses
                p.addOval(new RectF(-hw * 0.68f, -hh * 0.84f, hw * 0.68f, -hh * 0.38f), Path.Direction.CW);
                p.addOval(new RectF(-hw * 0.68f, hh * 0.38f, hw * 0.68f, hh * 0.84f), Path.Direction.CW);
                addLine(p, -0.68f, -0.61f, -0.68f, 0.61f, hw, hh);
                addLine(p, 0.68f, -0.61f, 0.68f, 0.61f, hw, hh);
                break;

            case "wire_tall_box":
                // Tall vertical rectangular 3D box
                addPoly(p, new float[]{-0.52f, -0.46f, 0.22f, -0.46f, 0.22f, 0.86f, -0.52f, 0.86f}, hw, hh);
                addPoly(p, new float[]{-0.22f, -0.86f, 0.52f, -0.86f, 0.52f, 0.46f, -0.22f, 0.46f}, hw, hh);
                addLine(p, -0.52f, -0.46f, -0.22f, -0.86f, hw, hh);
                addLine(p, 0.22f, -0.46f, 0.52f, -0.86f, hw, hh);
                addLine(p, 0.22f, 0.86f, 0.52f, 0.46f, hw, hh);
                addLine(p, -0.52f, 0.86f, -0.22f, 0.46f, hw, hh);
                break;

            case "wire_pyramid":
                // Square-base 3D pyramid with visible back vertex
                addPoly(p, new float[]{-0.82f, 0.48f, 0f, 0.86f, 0.82f, 0.48f, 0f, 0.14f}, hw, hh);
                addLine(p, 0f, -0.86f, -0.82f, 0.48f, hw, hh);
                addLine(p, 0f, -0.86f, 0f, 0.86f, hw, hh);
                addLine(p, 0f, -0.86f, 0.82f, 0.48f, hw, hh);
                addLine(p, 0f, -0.86f, 0f, 0.14f, hw, hh);
                break;

            case "wire_cone":
                // 3D wireframe cone
                p.addOval(new RectF(-hw * 0.68f, hh * 0.36f, hw * 0.68f, hh * 0.86f), Path.Direction.CW);
                addLine(p, 0f, -0.86f, -0.68f, 0.61f, hw, hh);
                addLine(p, 0f, -0.86f, 0.68f, 0.61f, hw, hh);
                break;

            case "wire_slab":
                // Flat horizontal 3D slab/plate
                addPoly(p, new float[]{-0.86f, -0.06f, 0.46f, -0.06f, 0.46f, 0.56f, -0.86f, 0.56f}, hw, hh);
                addPoly(p, new float[]{-0.46f, -0.56f, 0.86f, -0.56f, 0.86f, 0.06f, -0.46f, 0.06f}, hw, hh);
                addLine(p, -0.86f, -0.06f, -0.46f, -0.56f, hw, hh);
                addLine(p, 0.46f, -0.06f, 0.86f, -0.56f, hw, hh);
                addLine(p, 0.46f, 0.56f, 0.86f, 0.06f, hw, hh);
                addLine(p, -0.86f, 0.56f, -0.46f, 0.06f, hw, hh);
                break;

            case "wire_hex_prism": {
                // Tilted hexagonal prism / barrel
                float[] f = {-0.62f, -0.38f, -0.26f, -0.70f, 0.14f, -0.62f, 0.24f, -0.20f, -0.12f, 0.12f, -0.52f, 0.04f};
                float[] b = {-0.24f, 0.20f, 0.12f, -0.12f, 0.52f, -0.04f, 0.62f, 0.38f, 0.26f, 0.70f, -0.14f, 0.62f};
                addPoly(p, f, hw, hh);
                addPoly(p, b, hw, hh);
                for (int i = 0; i < 6; i++) {
                    addLine(p, f[i * 2], f[i * 2 + 1], b[i * 2], b[i * 2 + 1], hw, hh);
                }
                break;
            }

            case "wire_hex_pyramid": {
                // Tall hexagonal crown pyramid
                float[] base = {-0.72f, 0.46f, -0.38f, 0.06f, 0.38f, 0.06f, 0.72f, 0.46f, 0.38f, 0.86f, -0.38f, 0.86f};
                addPoly(p, base, hw, hh);
                for (int i = 0; i < 6; i++) {
                    addLine(p, 0f, -0.86f, base[i * 2], base[i * 2 + 1], hw, hh);
                }
                break;
            }

            case "rect":
            default:
                p.addRoundRect(new RectF(-hw, -hh, hw, hh), r, r, Path.Direction.CW);
                break;
        }
        return p;
    }

    public static Path buildMask(String maskType, float w, float h, float cornerPct) {
        if (maskType == null || "none".equals(maskType)) return null;
        switch (maskType) {
            case "circle":
                return build("circle", w, h, 0, 0, 0, 0);
            case "rounded":
                return build("rect", w, h, cornerPct > 0 ? cornerPct : 24f, 0, 0, 0);
            case "rect":
                return build("rect", w, h, 0, 0, 0, 0);
            case "star":
                return build("star", w, h, 0, 5, 5, 44f);
            case "heart":
                return build("heart", w, h, 0, 0, 0, 0);
            case "hexagon":
                return build("hexagon", w, h, 0, 6, 0, 0);
            default:
                return null;
        }
    }

    private static void addPolygonPath(Path p, float hw, float hh, int sides, float startAngleDeg) {
        for (int i = 0; i < sides; i++) {
            double rad = Math.toRadians(startAngleDeg + (360.0 / sides) * i);
            float x = (float) Math.cos(rad) * hw;
            float y = (float) Math.sin(rad) * hh;
            if (i == 0) p.moveTo(x, y);
            else p.lineTo(x, y);
        }
        p.close();
    }

    private static void addStarPath(Path p, float hw, float hh, int points, float innerRatio) {
        int total = points * 2;
        for (int i = 0; i < total; i++) {
            double rad = Math.toRadians(-90.0 + (360.0 / total) * i);
            float scale = (i % 2 == 0) ? 1f : innerRatio;
            float x = (float) Math.cos(rad) * hw * scale;
            float y = (float) Math.sin(rad) * hh * scale;
            if (i == 0) p.moveTo(x, y);
            else p.lineTo(x, y);
        }
        p.close();
    }

    private static void addRegularPoly(Path p, float rx, float ry, int sides, float startAngleDeg) {
        Path sub = new Path();
        for (int i = 0; i < sides; i++) {
            double rad = Math.toRadians(startAngleDeg + (360.0 / sides) * i);
            float x = (float) Math.cos(rad) * rx;
            float y = (float) Math.sin(rad) * ry;
            if (i == 0) sub.moveTo(x, y);
            else sub.lineTo(x, y);
        }
        sub.close();
        p.addPath(sub);
    }

    private static void addPoly(Path p, float[] normCoords, float hw, float hh) {
        if (normCoords.length < 4) return;
        p.moveTo(normCoords[0] * hw, normCoords[1] * hh);
        for (int i = 2; i < normCoords.length; i += 2) {
            p.lineTo(normCoords[i] * hw, normCoords[i + 1] * hh);
        }
        p.close();
    }

    private static void addLine(Path p, float x1, float y1, float x2, float y2, float hw, float hh) {
        p.moveTo(x1 * hw, y1 * hh);
        p.lineTo(x2 * hw, y2 * hh);
    }
}
