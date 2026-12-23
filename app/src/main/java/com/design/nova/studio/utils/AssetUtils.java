package com.design.nova.studio.utils;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.media.ExifInterface;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.util.LruCache;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Utility helpers for safe bitmap decoding with EXIF rotation, private asset storage,
 * procedural texture generation, and shared background thread pool.
 */
public final class AssetUtils {
    public static final ExecutorService IO_EXECUTOR = Executors.newFixedThreadPool(2);

    private static final LruCache<String, Bitmap> BITMAP_CACHE = new LruCache<>(24 * 1024) {
        @Override
        protected int sizeOf(@NonNull String key, @NonNull Bitmap value) {
            return Math.max(1, value.getByteCount() / 1024);
        }
    };

    private static final LruCache<String, Bitmap> TEXTURE_CACHE = new LruCache<>(12);

    public static final String[] BUILTIN_TEXTURES = {
            "gold", "silver", "rose_gold", "wood", "brushed_metal", "stone", "fabric", "paper"
    };

    private AssetUtils() {
    }

    public static File getAssetsDir(Context context, String subDir) {
        File dir = new File(context.getFilesDir(), subDir);
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    public static void clearCachedBitmap(String path) {
        if (path != null) {
            BITMAP_CACHE.remove(path);
        }
    }

    public static void putCachedBitmap(String key, Bitmap bmp) {
        if (key != null && bmp != null && !bmp.isRecycled()) {
            BITMAP_CACHE.put(key, bmp);
        }
    }

    @Nullable
    public static Bitmap loadBitmapCached(String path, int maxSide) {
        if (path == null || path.isEmpty()) return null;
        String key = path + "@" + maxSide;
        Bitmap cached = BITMAP_CACHE.get(key);
        if (cached != null && !cached.isRecycled()) {
            return cached;
        }
        File file = new File(path);
        if (!file.exists()) return null;
        Bitmap decoded = decodeSampledFile(file, maxSide);
        if (decoded != null) {
            BITMAP_CACHE.put(key, decoded);
        }
        return decoded;
    }

    @Nullable
    public static String importImageFromUri(Context context, Uri uri, int maxSide) {
        try {
            File outFile = new File(getAssetsDir(context, "images"),
                    "img_" + UUID.randomUUID().toString().substring(0, 8) + ".png");
            Bitmap bmp = decodeUriWithExif(context, uri, maxSide);
            if (bmp == null) return null;
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 95, fos);
            }
            String path = outFile.getAbsolutePath();
            BITMAP_CACHE.put(path + "@" + maxSide, bmp);
            return path;
        } catch (Exception e) {
            return null;
        }
    }

    @Nullable
    public static String importTextureFromUri(Context context, Uri uri) {
        try {
            File outFile = new File(getAssetsDir(context, "textures"),
                    "tex_" + UUID.randomUUID().toString().substring(0, 8) + ".png");
            Bitmap bmp = decodeUriWithExif(context, uri, 720);
            if (bmp == null) return null;
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 90, fos);
            }
            return outFile.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    @Nullable
    public static String saveBitmapToInternal(Context context, Bitmap bmp, String subDir, String prefix) {
        try {
            File outFile = new File(getAssetsDir(context, subDir),
                    prefix + "_" + UUID.randomUUID().toString().substring(0, 8) + ".png");
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 96, fos);
            }
            return outFile.getAbsolutePath();
        } catch (IOException e) {
            return null;
        }
    }

    @Nullable
    public static String copyUriToFile(Context context, Uri uri, String subDir, String fallbackName) {
        String name = queryDisplayName(context, uri);
        if (name == null || name.isEmpty()) name = fallbackName;
        name = name.replaceAll("[^a-zA-Z0-9._-]", "_");
        File outFile = new File(getAssetsDir(context, subDir), name);
        try (InputStream is = context.getContentResolver().openInputStream(uri);
             OutputStream os = new FileOutputStream(outFile)) {
            if (is == null) return null;
            byte[] buf = new byte[8192];
            int len;
            while ((len = is.read(buf)) > 0) {
                os.write(buf, 0, len);
            }
            return outFile.getAbsolutePath();
        } catch (IOException e) {
            return null;
        }
    }

    public static String queryDisplayName(Context context, Uri uri) {
        try (Cursor c = context.getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return c.getString(idx);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    @Nullable
    public static Bitmap decodeUriWithExif(Context context, Uri uri, int maxSide) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            BitmapFactory.decodeStream(is, null, bounds);
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSide);
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap raw;
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            raw = BitmapFactory.decodeStream(is, null, opts);
        }
        if (raw == null) return null;

        int orientation = ExifInterface.ORIENTATION_NORMAL;
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is != null) {
                ExifInterface exif = new ExifInterface(is);
                orientation = exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            }
        } catch (Exception ignored) {
        }
        Bitmap rotated = applyExifOrientation(raw, orientation);
        return scaleDownIfNeeded(rotated, maxSide);
    }

    @Nullable
    public static Bitmap decodeSampledFile(File file, int maxSide) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSide);
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
        if (bmp == null) return null;
        return scaleDownIfNeeded(bmp, maxSide);
    }

    private static int calculateInSampleSize(int w, int h, int maxSide) {
        int sample = 1;
        while (Math.max(w / sample, h / sample) > maxSide * 1.5f) {
            sample *= 2;
        }
        return sample;
    }

    private static Bitmap scaleDownIfNeeded(Bitmap bmp, int maxSide) {
        int max = Math.max(bmp.getWidth(), bmp.getHeight());
        if (max <= maxSide) return bmp;
        float ratio = maxSide / (float) max;
        int tw = Math.max(1, Math.round(bmp.getWidth() * ratio));
        int th = Math.max(1, Math.round(bmp.getHeight() * ratio));
        Bitmap scaled = Bitmap.createScaledBitmap(bmp, tw, th, true);
        if (scaled != bmp) bmp.recycle();
        return scaled;
    }

    private static Bitmap applyExifOrientation(Bitmap src, int orientation) {
        Matrix m = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                m.postRotate(90);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                m.postRotate(180);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                m.postRotate(270);
                break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                m.postScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                m.postScale(1, -1);
                break;
            default:
                return src;
        }
        Bitmap out = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);
        if (out != src) src.recycle();
        return out;
    }

    /** Generates crisp procedural textures (Gold, Silver, Wood, Metal, Stone, Fabric, Paper). */
    public static Bitmap getBuiltinTexture(String textureId) {
        if (textureId == null || textureId.isEmpty()) return null;
        Bitmap cached = TEXTURE_CACHE.get(textureId);
        if (cached != null && !cached.isRecycled()) return cached;

        int size = 256;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Random r = new Random(textureId.hashCode());

        switch (textureId) {
            case "gold":
                p.setShader(new LinearGradient(0, 0, size, size,
                        new int[]{0xFF8C6218, 0xFFF7D469, 0xFFC89B2B, 0xFFFFEBA1, 0xFF966B1D},
                        null, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, size, size, p);
                break;
            case "silver":
                p.setShader(new LinearGradient(0, 0, size, size,
                        new int[]{0xFF6B7280, 0xFFF3F4F6, 0xFF9CA3AF, 0xFFFFFFFF, 0xFF64748B},
                        null, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, size, size, p);
                break;
            case "rose_gold":
                p.setShader(new LinearGradient(0, 0, size, size,
                        new int[]{0xFF9A5B56, 0xFFF4C4B6, 0xFFC9837C, 0xFFFEE0D5, 0xFF8B4F4B},
                        null, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, size, size, p);
                break;
            case "wood":
                c.drawColor(0xFF9C6644);
                for (int y = 0; y < size; y += 3) {
                    p.setColor(Color.argb(36 + r.nextInt(32), 62, 34, 18));
                    p.setStrokeWidth(1.5f + r.nextFloat() * 2.5f);
                    float wave = (float) Math.sin(y * 0.08) * 14f;
                    c.drawLine(0, y, size, y + wave * 0.25f, p);
                }
                break;
            case "brushed_metal":
                p.setShader(new LinearGradient(0, 0, 0, size,
                        new int[]{0xFF475569, 0xFFCBD5E1, 0xFF64748B, 0xFFE2E8F0},
                        null, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, size, size, p);
                for (int y = 0; y < size; y += 2) {
                    p.setShader(null);
                    p.setColor(Color.argb(26, r.nextBoolean() ? 255 : 0, 255, 255));
                    c.drawLine(0, y, size, y, p);
                }
                break;
            case "stone":
                c.drawColor(0xFF94A3B8);
                for (int i = 0; i < 2400; i++) {
                    int v = 90 + r.nextInt(130);
                    p.setColor(Color.argb(65, v, v, v));
                    c.drawCircle(r.nextInt(size), r.nextInt(size), 1f + r.nextFloat() * 2.5f, p);
                }
                break;
            case "fabric":
                c.drawColor(0xFF334155);
                p.setStrokeWidth(2f);
                for (int i = 0; i < size; i += 6) {
                    p.setColor(Color.argb(45, 255, 255, 255));
                    c.drawLine(i, 0, i, size, p);
                    p.setColor(Color.argb(40, 0, 0, 0));
                    c.drawLine(0, i, size, i, p);
                }
                break;
            case "paper":
            default:
                c.drawColor(0xFFF5F1E6);
                for (int i = 0; i < 1800; i++) {
                    int v = 180 + r.nextInt(60);
                    p.setColor(Color.argb(38, v, v - 8, v - 18));
                    c.drawPoint(r.nextInt(size), r.nextInt(size), p);
                }
                break;
        }
        TEXTURE_CACHE.put(textureId, bmp);
        return bmp;
    }

    public static String getTextureLabel(String id) {
        switch (id) {
            case "gold": return "Gold";
            case "silver": return "Silver";
            case "rose_gold": return "Rose Gold";
            case "wood": return "Wood";
            case "brushed_metal": return "Metal";
            case "stone": return "Stone";
            case "fabric": return "Fabric";
            case "paper": return "Paper";
            default: return id;
        }
    }
}
