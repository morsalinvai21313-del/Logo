package com.design.nova.studio.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Dynamically loads stickers from assets/stickers/stickers.zip.
 * If the user deletes assets/stickers/stickers.zip and drops a brand-new ZIP file
 * with the same name (even with different folders/images), the CRC32 + size fingerprint
 * automatically invalidates the cache and extracts all new stickers seamlessly.
 */
public final class StickerPackManager {

    public static final String ASSET_ZIP_PATH = "stickers/stickers.zip";
    private static final String CACHE_DIR_NAME = "stickers_zip_cache";
    private static final String CUSTOM_DIR_NAME = "custom_stickers";
    private static final String PREFS_NAME = "lumina_editor_prefs";
    private static final String PREF_FINGERPRINT = "stickers_zip_fingerprint";

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Object LOCK = new Object();

    private static String cachedFingerprint = null;
    private static List<StickerItem> cachedItems = null;

    private static final LruCache<String, Bitmap> THUMB_CACHE = new LruCache<String, Bitmap>(8 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value == null ? 0 : value.getByteCount();
        }
    };

    public static class StickerItem {
        public final File file;
        public final String name;
        public final String category;
        public final String relPath;

        public StickerItem(@NonNull File file, @NonNull String name,
                           @NonNull String category, @NonNull String relPath) {
            this.file = file;
            this.name = name;
            this.category = category;
            this.relPath = relPath;
        }
    }

    public interface LoadCallback {
        void onLoaded(@NonNull List<StickerItem> items, @NonNull List<String> categories);
    }

    private StickerPackManager() {
    }

    public static void loadAsync(@NonNull Context context, @NonNull LoadCallback callback) {
        Context appCtx = context.getApplicationContext();
        AssetUtils.IO_EXECUTOR.execute(() -> {
            List<StickerItem> items = ensureExtractedAndList(appCtx);
            List<String> categories = collectCategories(items);
            MAIN.post(() -> callback.onLoaded(items, categories));
        });
    }

    @NonNull
    public static List<StickerItem> ensureExtractedAndList(@NonNull Context context) {
        synchronized (LOCK) {
            File cacheDir = new File(context.getFilesDir(), CACHE_DIR_NAME);
            String fingerprint = computeAssetZipFingerprint(context);

            // If user deleted stickers.zip from assets, clear cache and return empty gracefully
            if (fingerprint == null) {
                deleteRecursive(cacheDir);
                cachedFingerprint = null;
                cachedItems = Collections.emptyList();
                THUMB_CACHE.evictAll();
                saveFingerprint(context, "");
                return cachedItems;
            }

            // Fast path: already loaded in memory for the exact same ZIP fingerprint
            if (fingerprint.equals(cachedFingerprint) && cachedItems != null && cacheDir.exists()) {
                return new ArrayList<>(cachedItems);
            }

            String savedFp = loadFingerprint(context);
            boolean needExtract = !fingerprint.equals(savedFp) || !cacheDir.exists() || !hasAnyImageFile(cacheDir);

            if (needExtract) {
                THUMB_CACHE.evictAll();
                deleteRecursive(cacheDir);
                //noinspection ResultOfMethodCallIgnored
                cacheDir.mkdirs();
                extractZipFromAssets(context, cacheDir);
                saveFingerprint(context, fingerprint);
            }

            List<StickerItem> items = new ArrayList<>();
            scanDirectory(cacheDir, cacheDir, items);
            File customDir = new File(context.getFilesDir(), CUSTOM_DIR_NAME);
            if (customDir.exists()) {
                scanDirectory(customDir, customDir, items);
            }
            items.sort(Comparator.comparing((StickerItem s) -> s.category.toLowerCase(Locale.ROOT))
                    .thenComparing(s -> s.name.toLowerCase(Locale.ROOT)));

            cachedFingerprint = fingerprint;
            cachedItems = items;
            return new ArrayList<>(items);
        }
    }

    /**
     * Imports a user-picked sticker ZIP in one tap. Folder names inside the ZIP
     * become categories (a single wrapper folder around the categories is
     * detected and stripped). Original image bytes are kept unchanged.
     * Returns how many stickers were added.
     */
    public static int importStickerZip(@NonNull Context context, @NonNull Uri uri) {
        synchronized (LOCK) {
            try {
                // First pass: list image entries to detect a wrapper folder.
                List<String> names = new ArrayList<>();
                try (InputStream raw = context.getContentResolver().openInputStream(uri);
                     ZipInputStream zis = new ZipInputStream(new BufferedInputStream(raw))) {
                    ZipEntry e;
                    while ((e = zis.getNextEntry()) != null) {
                        String n = decodeZipName(e.getName().replace('\\', '/'));
                        if (!e.isDirectory() && isSupportedImage(n)
                                && !new File(n).getName().startsWith(".")
                                && !n.contains("__MACOSX/")) {
                            names.add(n);
                        }
                        zis.closeEntry();
                    }
                }
                if (names.isEmpty()) return 0;
                String wrapper = null;
                String first = names.get(0).split("/")[0];
                boolean allWrapped = true;
                for (String n : names) {
                    String[] parts = n.split("/");
                    if (parts.length < 3 || !parts[0].equals(first)) { allWrapped = false; break; }
                }
                if (allWrapped) wrapper = first + "/";

                File customDir = new File(context.getFilesDir(), CUSTOM_DIR_NAME);
                String rootCanonical = customDir.getCanonicalPath() + File.separator;
                int added = 0;
                try (InputStream raw = context.getContentResolver().openInputStream(uri);
                     ZipInputStream zis = new ZipInputStream(new BufferedInputStream(raw))) {
                    ZipEntry entry;
                    byte[] buf = new byte[16384];
                    while ((entry = zis.getNextEntry()) != null) {
                        try {
                            String name = decodeZipName(entry.getName().replace('\\', '/'));
                            if (entry.isDirectory() || name.contains("..")
                                    || name.contains("__MACOSX/")
                                    || !isSupportedImage(name)
                                    || new File(name).getName().startsWith(".")) {
                                continue;
                            }
                            if (wrapper != null && name.startsWith(wrapper)) {
                                name = name.substring(wrapper.length());
                            }
                            if (!name.contains("/")) {
                                name = "Imported/" + name;
                            }
                            File target = new File(customDir, name);
                            if (!target.getCanonicalPath().startsWith(rootCanonical)) continue;
                            if (target.exists() && target.length() == entry.getSize()) {
                                continue; // already imported
                            }
                            if (target.exists()) {
                                String fn = target.getName();
                                int dot = fn.lastIndexOf('.');
                                String base = dot > 0 ? fn.substring(0, dot) : fn;
                                String ext = dot > 0 ? fn.substring(dot) : "";
                                target = new File(target.getParentFile(),
                                        base + "_" + System.currentTimeMillis() % 100000 + ext);
                            }
                            File parent = target.getParentFile();
                            if (parent != null && !parent.exists()) parent.mkdirs();
                            try (FileOutputStream fos = new FileOutputStream(target)) {
                                int len;
                                while ((len = zis.read(buf)) > 0) fos.write(buf, 0, len);
                            }
                            added++;
                        } finally {
                            zis.closeEntry();
                        }
                    }
                }
                if (added > 0) {
                    cachedFingerprint = null;
                    cachedItems = null;
                    THUMB_CACHE.evictAll();
                }
                return added;
            } catch (Throwable t) {
                return 0;
            }
        }
    }

    /** Decodes #Uxxxx escapes some ZIP tools use for non-ASCII folder names. */
    private static String decodeZipName(String name) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("#U([0-9a-fA-F]{4})").matcher(name);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(
                    String.valueOf((char) Integer.parseInt(m.group(1), 16))));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    @NonNull
    public static List<String> collectCategories(@NonNull List<StickerItem> items) {
        Set<String> set = new LinkedHashSet<>();
        set.add("All");
        for (StickerItem item : items) {
            if (!item.category.isEmpty()) {
                set.add(item.category);
            }
        }
        return new ArrayList<>(set);
    }

    @Nullable
    public static Bitmap decodeThumbnail(@NonNull File file, int maxPx) {
        String key = file.getAbsolutePath() + "@" + maxPx;
        Bitmap cached = THUMB_CACHE.get(key);
        if (cached != null && !cached.isRecycled()) return cached;

        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

            int sample = 1;
            int maxDim = Math.max(bounds.outWidth, bounds.outHeight);
            while (maxDim / sample > maxPx * 2) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
            if (bmp != null) {
                THUMB_CACHE.put(key, bmp);
            }
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * Copies the chosen sticker from cache into filesDir/images/ so saved .dsn projects
     * remain intact even if assets/stickers/stickers.zip is later replaced.
     */
    @Nullable
    public static String copyStickerToLayerFile(@NonNull Context context, @NonNull StickerItem item) {
        try {
            File imagesDir = AssetUtils.getAssetsDir(context, "images");
            String ext = getExtension(item.file.getName());
            String safeBase = item.file.getName().replaceAll("[^a-zA-Z0-9._-]", "_");
            if (safeBase.length() > 36) safeBase = safeBase.substring(0, 36);
            File out = new File(imagesDir, "stk_" + System.currentTimeMillis() + "_" + safeBase);
            if (!out.getName().toLowerCase(Locale.ROOT).endsWith(ext)) {
                out = new File(imagesDir, "stk_" + System.currentTimeMillis() + ext);
            }
            try (InputStream in = new FileInputStream(item.file);
                 FileOutputStream fos = new FileOutputStream(out)) {
                byte[] buf = new byte[8192];
                int len;
                while ((len = in.read(buf)) > 0) {
                    fos.write(buf, 0, len);
                }
            }
            return out.getAbsolutePath();
        } catch (Throwable t) {
            return item.file.getAbsolutePath();
        }
    }

    @Nullable
    private static String computeAssetZipFingerprint(@NonNull Context context) {
        CRC32 crc = new CRC32();
        long total = 0L;
        byte[] buf = new byte[16384];
        try (InputStream is = context.getAssets().open(ASSET_ZIP_PATH)) {
            int n;
            while ((n = is.read(buf)) > 0) {
                crc.update(buf, 0, n);
                total += n;
            }
            if (total == 0L) return null;
            return total + ":" + crc.getValue();
        } catch (Throwable t) {
            return null;
        }
    }

    private static void extractZipFromAssets(@NonNull Context context, @NonNull File outRoot) {
        String rootCanonical;
        try {
            rootCanonical = outRoot.getCanonicalPath() + File.separator;
        } catch (Exception e) {
            return;
        }

        try (InputStream raw = context.getAssets().open(ASSET_ZIP_PATH);
             ZipInputStream zis = new ZipInputStream(new BufferedInputStream(raw))) {
            ZipEntry entry;
            byte[] buf = new byte[8192];
            while ((entry = zis.getNextEntry()) != null) {
                try {
                    String name = entry.getName().replace('\\', '/');
                    if (entry.isDirectory() || name.contains("..")
                            || name.startsWith("__MACOSX/") || name.contains("/__MACOSX/")) {
                        continue;
                    }
                    String baseName = new File(name).getName();
                    if (baseName.startsWith(".") || !isSupportedImage(baseName)) {
                        continue;
                    }
                    File target = new File(outRoot, name);
                    if (!target.getCanonicalPath().startsWith(rootCanonical)) {
                        continue; // zip-slip safety
                    }
                    File parent = target.getParentFile();
                    if (parent != null && !parent.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        parent.mkdirs();
                    }
                    try (FileOutputStream fos = new FileOutputStream(target)) {
                        int len;
                        while ((len = zis.read(buf)) > 0) {
                            fos.write(buf, 0, len);
                        }
                    }
                } finally {
                    zis.closeEntry();
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void scanDirectory(@NonNull File root, @NonNull File dir, @NonNull List<StickerItem> out) {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isDirectory()) {
                scanDirectory(root, f, out);
            } else if (isSupportedImage(f.getName()) && !f.getName().startsWith(".")) {
                String rel = f.getAbsolutePath().substring(root.getAbsolutePath().length());
                if (rel.startsWith(File.separator)) rel = rel.substring(1);
                String cat = extractCategory(rel);
                String label = formatLabel(f.getName());
                out.add(new StickerItem(f, label, cat, rel));
            }
        }
    }

    private static boolean hasAnyImageFile(@NonNull File dir) {
        File[] files = dir.listFiles();
        if (files == null) return false;
        for (File f : files) {
            if (f.isDirectory() && hasAnyImageFile(f)) return true;
            if (!f.isDirectory() && isSupportedImage(f.getName())) return true;
        }
        return false;
    }

    private static boolean isSupportedImage(@NonNull String name) {
        String low = name.toLowerCase(Locale.ROOT);
        return low.endsWith(".png") || low.endsWith(".webp")
                || low.endsWith(".jpg") || low.endsWith(".jpeg");
    }

    private static String getExtension(@NonNull String name) {
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot).toLowerCase(Locale.ROOT) : ".png";
    }

    private static String extractCategory(@NonNull String relPath) {
        String norm = relPath.replace('\\', '/');
        int slash = norm.indexOf('/');
        if (slash <= 0) return "General";
        String folder = norm.substring(0, slash).replace('_', ' ').replace('-', ' ').trim();
        return toTitleCase(folder);
    }

    private static String formatLabel(@NonNull String fileName) {
        String base = fileName.replaceFirst("\\.[^.]+$", "");
        base = base.replace('_', ' ').replace('-', ' ').trim();
        return base.isEmpty() ? "Sticker" : toTitleCase(base);
    }

    private static String toTitleCase(@NonNull String s) {
        if (s.isEmpty()) return s;
        String[] parts = s.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0)));
            if (p.length() > 1) sb.append(p.substring(1).toLowerCase(Locale.ROOT));
        }
        return sb.toString();
    }

    private static void deleteRecursive(@Nullable File file) {
        if (file == null || !file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) {
            for (File c : children) deleteRecursive(c);
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    private static String loadFingerprint(@NonNull Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(PREF_FINGERPRINT, "");
    }

    private static void saveFingerprint(@NonNull Context ctx, @NonNull String fp) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putString(PREF_FINGERPRINT, fp).apply();
    }
}
