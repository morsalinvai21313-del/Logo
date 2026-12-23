package com.design.nova.studio.project;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.design.nova.studio.canvas.LayerRenderer;
import com.design.nova.studio.models.GroupLayer;
import com.design.nova.studio.models.ImageLayer;
import com.design.nova.studio.models.LayerModel;
import com.design.nova.studio.models.ProjectModel;
import com.design.nova.studio.models.ShapeLayer;
import com.design.nova.studio.models.TextLayer;
import com.design.nova.studio.utils.AssetUtils;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Real .dsn ZIP container persistence:
 *   manifest.json, document.json, assets/images/*, assets/fonts/*, assets/textures/*, thumbnails/project_preview.png
 * Supports SAF export/import, internal My Projects library, and atomic Autosave / Recovery.
 * Also reads legacy .pixprj archives transparently for backwards compatibility.
 */
public final class ProjectManager {

    public static final String AUTOSAVE_FILE = "autosave.dsn";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Object AUTOSAVE_LOCK = new Object();

    public static class SavedProjectInfo {
        public final File file;
        public final String displayName;
        public final long lastModified;
        public final long sizeBytes;

        public SavedProjectInfo(File file, String displayName, long lastModified, long sizeBytes) {
            this.file = file;
            this.displayName = displayName;
            this.lastModified = lastModified;
            this.sizeBytes = sizeBytes;
        }
    }

    public interface ProjectLoadCallback {
        void onLoaded(ProjectModel project);
        void onError(String message);
    }

    public interface SimpleCallback {
        void onDone(String message);
        void onError(String message);
    }

    private ProjectManager() {
    }

    public static File getProjectsDir(Context context) {
        return AssetUtils.getAssetsDir(context, "projects");
    }

    public static File getAutosaveFile(Context context) {
        return new File(context.getFilesDir(), AUTOSAVE_FILE);
    }

    public static boolean hasAutosave(Context context) {
        File f = getAutosaveFile(context);
        return f.exists() && f.length() > 32;
    }

    public static long getAutosaveLastModified(Context context) {
        File f = getAutosaveFile(context);
        return f.exists() ? f.lastModified() : 0L;
    }

    public static boolean hasMeaningfulContent(@Nullable ProjectModel project) {
        if (project == null) return false;
        if (!project.layers.isEmpty()) return true;
        if (ProjectModel.BG_SOLID.equals(project.backgroundType)
                || ProjectModel.BG_IMAGE.equals(project.backgroundType)) return true;
        if (!project.isThemeDefaultBg && !ProjectModel.BG_TRANSPARENT.equals(project.backgroundType)) return true;
        return project.canvasWidth != 1080 || project.canvasHeight != 1080;
    }

    public static void clearAutosave(Context context) {
        AssetUtils.IO_EXECUTOR.execute(() -> {
            synchronized (AUTOSAVE_LOCK) {
                File target = getAutosaveFile(context);
                File tmp = new File(context.getFilesDir(), AUTOSAVE_FILE + ".tmp");
                if (target.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    target.delete();
                }
                if (tmp.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    tmp.delete();
                }
            }
        });
    }

    public static void autosaveAsync(@NonNull Context context, @NonNull ProjectModel project) {
        String snapshotJson = project.toJsonString();
        AssetUtils.IO_EXECUTOR.execute(() -> {
            synchronized (AUTOSAVE_LOCK) {
                try {
                    ProjectModel copy = ProjectModel.fromJsonString(snapshotJson);
                    File tmp = new File(context.getFilesDir(), AUTOSAVE_FILE + ".tmp");
                    try (FileOutputStream fos = new FileOutputStream(tmp)) {
                        writeProjectZip(context, copy, fos, false);
                    }
                    File target = getAutosaveFile(context);
                    if (target.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        target.delete();
                    }
                    //noinspection ResultOfMethodCallIgnored
                    tmp.renameTo(target);
                } catch (Exception ignored) {
                }
            }
        });
    }

    public static void saveInternalProject(@NonNull Context context, @NonNull ProjectModel project,
                                           @NonNull String name, @NonNull SimpleCallback cb) {
        project.name = name.trim().isEmpty() ? "Untitled Design" : name.trim();
        project.lastModified = System.currentTimeMillis();
        String safe = project.name.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (safe.isEmpty()) safe = "designova_project";
        File outFile = new File(getProjectsDir(context), safe + ".dsn");
        String snapshotJson = project.toJsonString();

        AssetUtils.IO_EXECUTOR.execute(() -> {
            try {
                ProjectModel copy = ProjectModel.fromJsonString(snapshotJson);
                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                    writeProjectZip(context, copy, fos, true);
                }
                MAIN.post(() -> cb.onDone("Saved project: " + outFile.getName()));
            } catch (Exception e) {
                MAIN.post(() -> cb.onError("Save failed: " + e.getMessage()));
            }
        });
    }

    public static void exportToUri(@NonNull Context context, @NonNull ProjectModel project,
                                   @NonNull Uri uri, @NonNull SimpleCallback cb) {
        String snapshotJson = project.toJsonString();
        AssetUtils.IO_EXECUTOR.execute(() -> {
            try (OutputStream os = context.getContentResolver().openOutputStream(uri)) {
                if (os == null) throw new IOException("Cannot open destination URI");
                ProjectModel copy = ProjectModel.fromJsonString(snapshotJson);
                writeProjectZip(context, copy, os, true);
                MAIN.post(() -> cb.onDone("Project exported (.dsn)"));
            } catch (Exception e) {
                MAIN.post(() -> cb.onError("Export failed: " + e.getMessage()));
            }
        });
    }

    public static void loadFromFile(@NonNull Context context, @NonNull File file,
                                    @NonNull ProjectLoadCallback cb) {
        AssetUtils.IO_EXECUTOR.execute(() -> {
            try (FileInputStream fis = new FileInputStream(file)) {
                ProjectModel model = readProjectZip(context, fis);
                MAIN.post(() -> cb.onLoaded(model));
            } catch (Exception e) {
                MAIN.post(() -> cb.onError("Open failed: " + e.getMessage()));
            }
        });
    }

    public static void importFromUri(@NonNull Context context, @NonNull Uri uri,
                                     @NonNull ProjectLoadCallback cb) {
        AssetUtils.IO_EXECUTOR.execute(() -> {
            try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                if (is == null) throw new IOException("Cannot open selected file");
                ProjectModel model = readProjectZip(context, is);
                MAIN.post(() -> cb.onLoaded(model));
            } catch (Exception e) {
                MAIN.post(() -> cb.onError("Import failed: " + e.getMessage()));
            }
        });
    }

    public static List<SavedProjectInfo> listInternalProjects(Context context) {
        List<SavedProjectInfo> list = new ArrayList<>();
        File[] files = getProjectsDir(context).listFiles();
        if (files == null) return list;
        Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());
        for (File f : files) {
            String lower = f.getName().toLowerCase();
            if (lower.endsWith(".dsn") || lower.endsWith(".pixprj")) {
                String label = f.getName().replaceAll("(?i)\\.(dsn|pixprj)$", "").replace('_', ' ');
                list.add(new SavedProjectInfo(f, label, f.lastModified(), f.length()));
            }
        }
        return list;
    }

    private static void writeProjectZip(Context context, ProjectModel project, OutputStream os,
                                        boolean includeThumb) throws Exception {
        Map<String, String> pathMap = new HashMap<>(); // absolute -> zip relative
        collectAndRewritePaths(project, pathMap);

        try (ZipOutputStream zos = new ZipOutputStream(os)) {
            // manifest.json
            JSONObject manifest = new JSONObject();
            manifest.put("format", "DesignovaDSN");
            manifest.put("version", ProjectModel.SCHEMA_VERSION);
            manifest.put("name", project.name);
            manifest.put("canvasWidth", project.canvasWidth);
            manifest.put("canvasHeight", project.canvasHeight);
            manifest.put("savedAt", System.currentTimeMillis());
            putBytes(zos, "manifest.json", manifest.toString().getBytes(StandardCharsets.UTF_8));

            // document.json
            putBytes(zos, "document.json", project.toJsonString().getBytes(StandardCharsets.UTF_8));

            // Embedded assets
            for (Map.Entry<String, String> entry : pathMap.entrySet()) {
                File f = new File(entry.getKey());
                if (!f.exists()) continue;
                try (FileInputStream fis = new FileInputStream(f)) {
                    zos.putNextEntry(new ZipEntry(entry.getValue()));
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = fis.read(buf)) > 0) {
                        zos.write(buf, 0, len);
                    }
                    zos.closeEntry();
                }
            }

            // Optional preview thumbnail
            if (includeThumb) {
                try {
                    int tw = 320;
                    int th = Math.max(120, Math.round(tw * (project.canvasHeight / (float) Math.max(1, project.canvasWidth))));
                    Bitmap thumb = Bitmap.createBitmap(tw, th, Bitmap.Config.ARGB_8888);
                    Canvas c = new Canvas(thumb);
                    c.drawColor(Color.WHITE);
                    c.scale(tw / (float) project.canvasWidth, th / (float) project.canvasHeight);
                    LayerRenderer.renderProject(context, project, c, true);
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    thumb.compress(Bitmap.CompressFormat.PNG, 85, baos);
                    thumb.recycle();
                    putBytes(zos, "thumbnails/project_preview.png", baos.toByteArray());
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static void collectAndRewritePaths(ProjectModel p, Map<String, String> map) {
        if (p.bgImagePath != null && !p.bgImagePath.isEmpty()) {
            p.bgImagePath = registerAsset(p.bgImagePath, "assets/images/", map);
        }
        rewriteLayerPaths(p.layers, map);
    }

    private static void rewriteLayerPaths(List<LayerModel> layers, Map<String, String> map) {
        for (LayerModel l : layers) {
            if (l instanceof ImageLayer) {
                ImageLayer il = (ImageLayer) l;
                if (il.assetPath != null && !il.assetPath.isEmpty()) {
                    il.assetPath = registerAsset(il.assetPath, "assets/images/", map);
                }
            } else if (l instanceof TextLayer) {
                TextLayer tl = (TextLayer) l;
                if (tl.fontPath != null && !tl.fontPath.isEmpty()) {
                    tl.fontPath = registerAsset(tl.fontPath, "assets/fonts/", map);
                }
                if (tl.texturePath != null && !tl.texturePath.isEmpty()) {
                    tl.texturePath = registerAsset(tl.texturePath, "assets/textures/", map);
                }
            } else if (l instanceof ShapeLayer) {
                ShapeLayer sl = (ShapeLayer) l;
                if (sl.texturePath != null && !sl.texturePath.isEmpty()) {
                    sl.texturePath = registerAsset(sl.texturePath, "assets/textures/", map);
                }
            } else if (l instanceof GroupLayer) {
                rewriteLayerPaths(((GroupLayer) l).children, map);
            }
        }
    }

    private static String registerAsset(String absPath, String prefix, Map<String, String> map) {
        if (absPath.startsWith("assets/")) return absPath;
        String existing = map.get(absPath);
        if (existing != null) return existing;
        File f = new File(absPath);
        if (!f.exists()) return absPath;
        String rel = prefix + f.getName();
        map.put(absPath, rel);
        return rel;
    }

    private static ProjectModel readProjectZip(Context context, InputStream is) throws Exception {
        String documentJson = null;
        Map<String, String> extractedMap = new HashMap<>();

        try (ZipInputStream zis = new ZipInputStream(is)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                String name = entry.getName();
                if (name.contains("..")) continue; // path traversal guard
                if ("document.json".equals(name)) {
                    documentJson = new String(readAll(zis), StandardCharsets.UTF_8);
                } else if (name.startsWith("assets/images/") && !entry.isDirectory()) {
                    File out = new File(AssetUtils.getAssetsDir(context, "images"), new File(name).getName());
                    extractToFile(zis, out);
                    extractedMap.put(name, out.getAbsolutePath());
                } else if (name.startsWith("assets/fonts/") && !entry.isDirectory()) {
                    File out = new File(AssetUtils.getAssetsDir(context, "fonts"), new File(name).getName());
                    extractToFile(zis, out);
                    extractedMap.put(name, out.getAbsolutePath());
                } else if (name.startsWith("assets/textures/") && !entry.isDirectory()) {
                    File out = new File(AssetUtils.getAssetsDir(context, "textures"), new File(name).getName());
                    extractToFile(zis, out);
                    extractedMap.put(name, out.getAbsolutePath());
                }
                zis.closeEntry();
            }
        }

        if (documentJson == null || documentJson.isEmpty()) {
            throw new IOException("Invalid .dsn project archive (missing document.json)");
        }
        ProjectModel model = ProjectModel.fromJsonString(documentJson);
        restoreAssetPaths(model, extractedMap);
        return model;
    }

    private static void restoreAssetPaths(ProjectModel p, Map<String, String> map) {
        if (map.containsKey(p.bgImagePath)) p.bgImagePath = map.get(p.bgImagePath);
        restoreLayerPaths(p.layers, map);
    }

    private static void restoreLayerPaths(List<LayerModel> layers, Map<String, String> map) {
        for (LayerModel l : layers) {
            if (l instanceof ImageLayer) {
                ImageLayer il = (ImageLayer) l;
                if (map.containsKey(il.assetPath)) il.assetPath = map.get(il.assetPath);
            } else if (l instanceof TextLayer) {
                TextLayer tl = (TextLayer) l;
                if (map.containsKey(tl.fontPath)) tl.fontPath = map.get(tl.fontPath);
                if (map.containsKey(tl.texturePath)) tl.texturePath = map.get(tl.texturePath);
            } else if (l instanceof ShapeLayer) {
                ShapeLayer sl = (ShapeLayer) l;
                if (map.containsKey(sl.texturePath)) sl.texturePath = map.get(sl.texturePath);
            } else if (l instanceof GroupLayer) {
                restoreLayerPaths(((GroupLayer) l).children, map);
            }
        }
    }

    private static void putBytes(ZipOutputStream zos, String name, byte[] data) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(data);
        zos.closeEntry();
    }

    private static byte[] readAll(InputStream is) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int len;
        while ((len = is.read(buf)) > 0) baos.write(buf, 0, len);
        return baos.toByteArray();
    }

    private static void extractToFile(InputStream is, File outFile) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = is.read(buf)) > 0) fos.write(buf, 0, len);
        }
    }
}
