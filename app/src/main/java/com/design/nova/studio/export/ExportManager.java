package com.design.nova.studio.export;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;

import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;

import com.design.nova.studio.canvas.LayerRenderer;
import com.design.nova.studio.models.ProjectModel;
import com.design.nova.studio.utils.AssetUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Exports clean high-resolution PNG (true alpha transparency) or JPEG images
 * directly from the document model — never including checkerboard, grid, guides, or selection handles.
 */
public final class ExportManager {

    public static final int FORMAT_PNG = 0;
    public static final int FORMAT_JPEG = 1;
    public static final int FORMAT_PDF = 2;

    public interface ExportCallback {
        void onSuccess(Uri uri, String message);
        void onError(String error);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private ExportManager() {
    }

    public static Bitmap renderExportBitmap(@NonNull Context context, @NonNull ProjectModel project,
                                            int targetW, int targetH, int format, int jpegBgColor) {
        return renderExportBitmap(context, project, targetW, targetH, format, jpegBgColor, true);
    }

    public static Bitmap renderExportBitmap(@NonNull Context context, @NonNull ProjectModel project,
                                            int targetW, int targetH, int format, int jpegBgColor,
                                            boolean transparentPng) {
        int safeW = Math.max(100, Math.min(4096, targetW));
        int safeH = Math.max(100, Math.min(4096, targetH));
        Bitmap bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        if (format == FORMAT_JPEG || format == FORMAT_PDF || !transparentPng) {
            canvas.drawColor(jpegBgColor == 0 ? Color.WHITE : jpegBgColor);
        } else {
            canvas.drawColor(Color.TRANSPARENT);
        }
        float sx = safeW / (float) Math.max(1, project.canvasWidth);
        float sy = safeH / (float) Math.max(1, project.canvasHeight);
        canvas.save();
        canvas.scale(sx, sy);
        LayerRenderer.renderProject(context, project, canvas, true);
        canvas.restore();
        return bmp;
    }

    public static void saveToGallery(@NonNull Context context, @NonNull ProjectModel project,
                                     int format, int quality, int targetW, int targetH,
                                     @NonNull ExportCallback callback) {
        saveToGallery(context, project, format, quality, targetW, targetH, true, callback);
    }

    public static void saveToGallery(@NonNull Context context, @NonNull ProjectModel project,
                                     int format, int quality, int targetW, int targetH,
                                     boolean transparentPng,
                                     @NonNull ExportCallback callback) {
        ProjectModel snapshot = ProjectModel.fromJsonString(project.toJsonString());
        AssetUtils.IO_EXECUTOR.execute(() -> {
            Bitmap bmp = null;
            try {
                bmp = renderExportBitmap(context, snapshot, targetW, targetH, format, Color.WHITE, transparentPng);
                String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());

                if (format == FORMAT_PDF) {
                    String fileName = "Designova_" + ts + ".pdf";
                    Uri savedUri;
                    String locationMsg;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ContentResolver resolver = context.getContentResolver();
                        ContentValues cv = new ContentValues();
                        cv.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                        cv.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
                        cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/Designova");
                        cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                        savedUri = resolver.insert(MediaStore.Files.getContentUri("external"), cv);
                        if (savedUri == null) {
                            throw new IllegalStateException("Could not create PDF file");
                        }
                        try (OutputStream os = resolver.openOutputStream(savedUri)) {
                            if (os == null) throw new IllegalStateException("Could not open PDF stream");
                            writeBitmapPdf(bmp, os);
                        }
                        ContentValues done = new ContentValues();
                        done.put(MediaStore.MediaColumns.IS_PENDING, 0);
                        resolver.update(savedUri, done, null, null);
                        locationMsg = "Saved PDF to Documents/Designova/" + fileName;
                    } else {
                        File dir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "Designova");
                        if (!dir.exists()) {
                            //noinspection ResultOfMethodCallIgnored
                            dir.mkdirs();
                        }
                        File pdfFile = new File(dir, fileName);
                        try (FileOutputStream fos = new FileOutputStream(pdfFile)) {
                            writeBitmapPdf(bmp, fos);
                        }
                        savedUri = FileProvider.getUriForFile(
                                context, context.getPackageName() + ".fileprovider", pdfFile);
                        locationMsg = "Saved PDF: " + fileName;
                    }
                    final Uri finalUri = savedUri;
                    final String finalMsg = locationMsg;
                    MAIN.post(() -> callback.onSuccess(finalUri, finalMsg));
                    return;
                }

                String ext = (format == FORMAT_PNG) ? "png" : "jpg";
                String mime = (format == FORMAT_PNG) ? "image/png" : "image/jpeg";
                String fileName = "Designova_" + ts + "." + ext;

                ContentResolver resolver = context.getContentResolver();
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
                cv.put(MediaStore.Images.Media.MIME_TYPE, mime);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cv.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Designova");
                    cv.put(MediaStore.Images.Media.IS_PENDING, 1);
                }

                Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) {
                    throw new IllegalStateException("Could not create gallery entry");
                }
                try (OutputStream os = resolver.openOutputStream(uri)) {
                    if (os == null) throw new IllegalStateException("Could not open output stream");
                    Bitmap.CompressFormat cf = (format == FORMAT_PNG)
                            ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG;
                    bmp.compress(cf, Math.max(10, Math.min(100, quality)), os);
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentValues done = new ContentValues();
                    done.put(MediaStore.Images.Media.IS_PENDING, 0);
                    resolver.update(uri, done, null, null);
                }
                MAIN.post(() -> callback.onSuccess(uri, "Saved to Pictures/Designova/" + fileName));
            } catch (Throwable t) {
                MAIN.post(() -> callback.onError("Export failed: " + t.getMessage()));
            } finally {
                if (bmp != null && !bmp.isRecycled()) bmp.recycle();
            }
        });
    }

    public static void shareImage(@NonNull Context context, @NonNull ProjectModel project,
                                  int format, int quality, int targetW, int targetH,
                                  @NonNull ExportCallback callback) {
        shareImage(context, project, format, quality, targetW, targetH, true, callback);
    }

    public static void shareImage(@NonNull Context context, @NonNull ProjectModel project,
                                  int format, int quality, int targetW, int targetH,
                                  boolean transparentPng,
                                  @NonNull ExportCallback callback) {
        ProjectModel snapshot = ProjectModel.fromJsonString(project.toJsonString());
        AssetUtils.IO_EXECUTOR.execute(() -> {
            Bitmap bmp = null;
            try {
                bmp = renderExportBitmap(context, snapshot, targetW, targetH, format, Color.WHITE, transparentPng);
                File dir = new File(context.getCacheDir(), "exports");
                if (!dir.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    dir.mkdirs();
                }
                String ext = (format == FORMAT_PDF) ? "pdf" : (format == FORMAT_PNG ? "png" : "jpg");
                String mime = (format == FORMAT_PDF) ? "application/pdf"
                        : (format == FORMAT_PNG ? "image/png" : "image/jpeg");
                File outFile = new File(dir, "designova_share." + ext);
                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                    if (format == FORMAT_PDF) {
                        writeBitmapPdf(bmp, fos);
                    } else {
                        Bitmap.CompressFormat cf = (format == FORMAT_PNG)
                                ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG;
                        bmp.compress(cf, Math.max(10, Math.min(100, quality)), fos);
                    }
                }
                Uri shareUri = FileProvider.getUriForFile(
                        context, context.getPackageName() + ".fileprovider", outFile);
                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.setType(mime);
                intent.putExtra(Intent.EXTRA_STREAM, shareUri);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                Intent chooser = Intent.createChooser(intent, "Share Design");
                MAIN.post(() -> {
                    try {
                        if (!(context instanceof android.app.Activity)) {
                            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        }
                        context.startActivity(chooser);
                        callback.onSuccess(shareUri, "Ready to share");
                    } catch (Throwable launchErr) {
                        callback.onError("No app available to share this file.");
                    }
                });
            } catch (Throwable t) {
                MAIN.post(() -> callback.onError("Share failed: " + t.getMessage()));
            } finally {
                if (bmp != null && !bmp.isRecycled()) bmp.recycle();
            }
        });
    }

    private static void writeBitmapPdf(Bitmap bmp, OutputStream os) throws Exception {
        PdfDocument doc = new PdfDocument();
        try {
            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(
                    bmp.getWidth(), bmp.getHeight(), 1).create();
            PdfDocument.Page page = doc.startPage(info);
            page.getCanvas().drawBitmap(bmp, 0f, 0f, null);
            doc.finishPage(page);
            doc.writeTo(os);
        } finally {
            doc.close();
        }
    }
}
