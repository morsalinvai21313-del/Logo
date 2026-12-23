package com.design.nova.studio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Color;

import com.design.nova.studio.history.HistoryManager;
import com.design.nova.studio.models.ColorSpec;
import com.design.nova.studio.models.DrawStroke;
import com.design.nova.studio.models.DrawingLayer;
import com.design.nova.studio.models.GroupLayer;
import com.design.nova.studio.models.ImageLayer;
import com.design.nova.studio.models.ProjectModel;
import com.design.nova.studio.models.ShapeLayer;
import com.design.nova.studio.models.TextLayer;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

@RunWith(RobolectricTestRunner.class)
public class LuminaEditorUnitTest {

    @Test
    public void projectModelRoundTrip_preservesAllLayerTypesAndBanglaText() {
        ProjectModel p = new ProjectModel();
        p.name = "Bangla Poster";
        p.canvasWidth = 1080;
        p.canvasHeight = 1350;
        p.backgroundType = ProjectModel.BG_GRADIENT;
        p.bgColor = ColorSpec.linear(Color.RED, Color.BLUE, 90f);

        TextLayer tl = new TextLayer("আমার সোনার বাংলা");
        tl.curveStrength = 35f;
        tl.fontSize = 92f;
        tl.stroke.enabled = true;
        tl.stroke.width = 6f;
        p.layers.add(tl);

        ShapeLayer sl = new ShapeLayer("star", "Star");
        sl.cornerRadiusPct = 25f;
        sl.fillOpacity = 0f;
        p.layers.add(sl);

        ImageLayer il = new ImageLayer("/tmp/sample.png", "Photo", 600, 400);
        il.adjustments.filterType = "sepia";
        il.adjustments.cropLeft = 0.1f;
        p.layers.add(il);

        DrawingLayer dl = new DrawingLayer(1080, 1350);
        DrawStroke st = new DrawStroke(DrawStroke.TOOL_PEN, Color.BLACK, 12f, 1f);
        st.points.add(new float[]{10, 20});
        st.points.add(new float[]{30, 40});
        dl.strokes.add(st);
        p.layers.add(dl);

        GroupLayer gl = new GroupLayer();
        gl.name = "Badge Group";
        gl.children.add(new TextLayer("VIP"));
        p.layers.add(gl);

        String json = p.toJsonString();
        ProjectModel restored = ProjectModel.fromJsonString(json);

        assertEquals("Bangla Poster", restored.name);
        assertEquals(1080, restored.canvasWidth);
        assertEquals(1350, restored.canvasHeight);
        assertEquals(5, restored.layers.size());
        assertEquals("আমার সোনার বাংলা", ((TextLayer) restored.layers.get(0)).content);
        assertEquals(35f, ((TextLayer) restored.layers.get(0)).curveStrength, 0.01f);
        assertEquals("star", ((ShapeLayer) restored.layers.get(1)).shapeKey);
        assertEquals(0f, ((ShapeLayer) restored.layers.get(1)).fillOpacity, 0.001f);
        assertEquals("sepia", ((ImageLayer) restored.layers.get(2)).adjustments.filterType);
        assertEquals(1, ((DrawingLayer) restored.layers.get(3)).strokes.size());
        assertEquals(1, ((GroupLayer) restored.layers.get(4)).children.size());
    }

    @Test
    public void historyManager_undoRedoAndTransactions() {
        ProjectModel p = new ProjectModel();
        HistoryManager history = new HistoryManager();
        history.reset(p);
        assertFalse(history.canUndo());
        assertFalse(history.canRedo());

        // Single transaction batches multiple edits into one undo step
        history.beginTransaction(p);
        TextLayer tl = new TextLayer("Hello");
        p.layers.add(tl);
        tl.x = 200f;
        tl.x = 400f;
        history.commitTransaction(p);

        assertTrue(history.canUndo());
        assertFalse(history.canRedo());

        ProjectModel undone = history.undo();
        assertNotNull(undone);
        assertEquals(0, undone.layers.size());
        assertTrue(history.canRedo());

        ProjectModel redone = history.redo();
        assertNotNull(redone);
        assertEquals(1, redone.layers.size());
        assertEquals(400f, redone.layers.get(0).x, 0.01f);
    }

    @Test
    public void projectManager_hasMeaningfulContentDetection() {
        ProjectModel blank = new ProjectModel();
        assertFalse(com.design.nova.studio.project.ProjectManager.hasMeaningfulContent(blank));

        ProjectModel withLayer = new ProjectModel();
        withLayer.layers.add(new TextLayer("Hello"));
        assertTrue(com.design.nova.studio.project.ProjectManager.hasMeaningfulContent(withLayer));

        ProjectModel withBg = new ProjectModel();
        withBg.backgroundType = ProjectModel.BG_SOLID;
        assertTrue(com.design.nova.studio.project.ProjectManager.hasMeaningfulContent(withBg));

        ProjectModel resized = new ProjectModel();
        resized.canvasWidth = 1920;
        assertTrue(com.design.nova.studio.project.ProjectManager.hasMeaningfulContent(resized));
    }
}
