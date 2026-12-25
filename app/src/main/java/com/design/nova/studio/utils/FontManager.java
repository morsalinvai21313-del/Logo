package com.design.nova.studio.utils;

import android.content.Context;
import android.graphics.Typeface;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;

import com.design.nova.studio.R;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages bundled multilingual asset fonts (English, Bangla, Arabic, Hindi),
 * imported user fonts (.ttf/.otf), and recently used fonts with an in-memory Typeface cache.
 */
public final class FontManager {

    public static final String CAT_ALL = "all";
    public static final String CAT_EN = "en";
    public static final String CAT_BN = "bn";
    public static final String CAT_AR = "ar";
    public static final String CAT_HI = "hi";

    public static class FontItem {
        public final String id;
        public final String name;
        public final String customPath;
        public final String sample;
        public final String category;   // en, bn, ar, hi, custom
        public final String assetFile;  // file inside assets/fonts/ or ""

        public FontItem(String id, String name, String customPath, String sample) {
            this(id, name, customPath, sample, CAT_EN, "");
        }

        public FontItem(String id, String name, String customPath, String sample,
                        String category, String assetFile) {
            this.id = id;
            this.name = name;
            this.customPath = customPath;
            this.sample = sample;
            this.category = category;
            this.assetFile = assetFile;
        }

        public boolean isCustom() {
            return customPath != null && !customPath.isEmpty();
        }
    }

    private static final Map<String, Typeface> TYPEFACE_CACHE =
            Collections.synchronizedMap(new HashMap<>());

    private static final List<FontItem> BUILTIN_FONTS = Arrays.asList(
            // English — bundled in assets/fonts/ + existing res/font/
            new FontItem("plus_jakarta_sans", "Plus Jakarta Sans", "", "Modern Display Studio", CAT_EN, ""),
            new FontItem("inter", "Inter", "", "Clean Geometric UI", CAT_EN, ""),
            new FontItem("montserrat", "Montserrat", "", "Creative Headline", CAT_EN, "montserrat.ttf"),
            new FontItem("poppins", "Poppins", "", "Friendly Minimal Sans", CAT_EN, "poppins.ttf"),
            new FontItem("playfair_display", "Playfair Display", "", "Luxury Editorial Serif", CAT_EN, "playfair_display.ttf"),
            new FontItem("abril_fatface", "Abril Fatface", "", "Bold Magazine Title", CAT_EN, "abril_fatface.ttf"),
            new FontItem("oswald", "Oswald", "", "CONDENSED POSTER", CAT_EN, "oswald.ttf"),
            new FontItem("bebas_neue", "Bebas Neue", "", "IMPACT BANNER TEXT", CAT_EN, "bebas_neue.ttf"),
            new FontItem("pacifico", "Pacifico", "", "Brush Script Vibe", CAT_EN, "pacifico.ttf"),
            new FontItem("lobster", "Lobster", "", "Retro Signature", CAT_EN, "lobster.ttf"),

            // Bangla (বাংলা) — full Bengali glyph fonts in assets/fonts/
            new FontItem("hind_siliguri", "Hind Siliguri", "", "আমার সোনার বাংলা", CAT_BN, "hind_siliguri.ttf"),
            new FontItem("noto_serif_bengali", "Noto Serif Bengali", "", "ডিজাইনোভা বাংলা স্টুডিও", CAT_BN, "noto_serif_bengali.ttf"),
            new FontItem("tiro_bangla", "Tiro Bangla", "", "সাহিত্য ও পোস্টার ফন্ট", CAT_BN, "tiro_bangla.ttf"),
            new FontItem("galada", "Galada", "", "শৈল্পিক বাংলা ক্যালিগ্রাফি", CAT_BN, "galada.ttf"),
            new FontItem("mina", "Mina", "", "আধুনিক সুন্দর বাংলা", CAT_BN, "mina.ttf"),

            // Arabic (العربية) — full Arabic glyph fonts in assets/fonts/
            new FontItem("cairo", "Cairo", "", "تصميم إبداعي عصري", CAT_AR, "cairo.ttf"),
            new FontItem("tajawal", "Tajawal", "", "أهلاً بك في ديزاينوفا", CAT_AR, "tajawal.ttf"),
            new FontItem("amiri", "Amiri", "", "خط عربي كلاسيكي أصيل", CAT_AR, "amiri.ttf"),
            new FontItem("reem_kufi", "Reem Kufi", "", "عنوان كوفي أنيق", CAT_AR, "reem_kufi.ttf"),

            // Hindi (हिन्दी) — full Devanagari glyph fonts in assets/fonts/
            new FontItem("noto_sans_devanagari", "Noto Sans Hindi", "", "डिज़ाइनोवा हिंदी स्टूडियो", CAT_HI, "noto_sans_devanagari.ttf"),
            new FontItem("rozha_one", "Rozha One", "", "शानदार पोस्टर शीर्षक", CAT_HI, "rozha_one.ttf"),
            new FontItem("yatra_one", "Yatra One", "", "कलात्मक देवनागरी शैली", CAT_HI, "yatra_one.ttf"),
            new FontItem("kalam", "Kalam", "", "सुंदर हस्तलिखित हिंदी", CAT_HI, "kalam.ttf"),

            // System classics (fallback & lightweight)
            new FontItem("serif", "Classic Serif", "", "Editorial Headline", CAT_EN, ""),
            new FontItem("monospace", "Monospace", "", "CODE & DATA 123", CAT_EN, ""),
            new FontItem("sans_black", "Black Heavy", "", "HEAVY IMPACT", CAT_EN, ""),
            new FontItem("cursive", "System Script", "", "Elegant Script", CAT_EN, "")
    );

    private static final Map<String, String> ASSET_LOOKUP = new HashMap<>();

    static {
        for (FontItem item : BUILTIN_FONTS) {
            if (item.assetFile != null && !item.assetFile.isEmpty()) {
                ASSET_LOOKUP.put(item.id, item.assetFile);
            }
        }
    }

    private FontManager() {
    }

    public static List<FontItem> getBuiltinFonts() {
        return new ArrayList<>(BUILTIN_FONTS);
    }

    public static List<FontItem> getBuiltinFontsByCategory(String category) {
        if (category == null || category.isEmpty() || CAT_ALL.equals(category)) {
            return getBuiltinFonts();
        }
        List<FontItem> filtered = new ArrayList<>();
        for (FontItem item : BUILTIN_FONTS) {
            if (category.equals(item.category)) {
                filtered.add(item);
            }
        }
        return filtered;
    }

    public static List<FontItem> getMyFonts(Context context) {
        List<FontItem> items = new ArrayList<>();
        if (context == null) return items;
        File dir = AssetUtils.getAssetsDir(context, "fonts");
        File[] files = dir.listFiles();
        if (files == null) return items;
        Arrays.sort(files);
        for (File f : files) {
            String low = f.getName().toLowerCase();
            if (low.endsWith(".ttf") || low.endsWith(".otf")) {
                String label = f.getName().replaceAll("\\.(ttf|otf|TTF|OTF)$", "").replace('_', ' ');
                items.add(new FontItem("file:" + f.getName(), label, f.getAbsolutePath(), label, "custom", ""));
            }
        }
        return items;
    }

    public static List<FontItem> getRecentFonts(Context context) {
        List<String> recentIds = PrefsStore.getRecentFonts(context);
        List<FontItem> all = new ArrayList<>(BUILTIN_FONTS);
        all.addAll(getMyFonts(context));
        List<FontItem> result = new ArrayList<>();
        for (String id : recentIds) {
            for (FontItem item : all) {
                if (item.id.equals(id)) {
                    result.add(item);
                    break;
                }
            }
        }
        return result;
    }

    public static FontItem importFont(Context context, Uri uri) {
        if (context == null || uri == null) return null;
        String name = AssetUtils.queryDisplayName(context, uri);
        if (name == null || name.isEmpty()) {
            name = "custom_font_" + System.currentTimeMillis() + ".ttf";
        }
        String low = name.toLowerCase();
        if (!low.endsWith(".ttf") && !low.endsWith(".otf")) {
            name = name + ".ttf";
        }
        String path = AssetUtils.copyUriToFile(context, uri, "fonts", name);
        if (path == null) return null;
        try {
            Typeface tf = Typeface.createFromFile(path);
            if (tf == null) return null;
            File f = new File(path);
            TYPEFACE_CACHE.put("path:" + f.getAbsolutePath(), tf);
            String label = f.getName().replaceAll("\\.(ttf|otf|TTF|OTF)$", "").replace('_', ' ');
            return new FontItem("file:" + f.getName(), label, f.getAbsolutePath(), label, "custom", "");
        } catch (Throwable e) {
            //noinspection ResultOfMethodCallIgnored
            new File(path).delete();
            return null;
        }
    }

    /**
     * Imports every .ttf/.otf font found inside a user-picked ZIP (any folder
     * depth) into MY FONTS in one tap. Invalid font files are skipped.
     * Returns how many fonts were added.
     */
    public static int importFontZip(Context context, Uri uri) {
        if (context == null || uri == null) return 0;
        File dir = AssetUtils.getAssetsDir(context, "fonts");
        int added = 0;
        byte[] buf = new byte[16384];
        try (InputStream raw = context.getContentResolver().openInputStream(uri);
             ZipInputStream zis = new ZipInputStream(new BufferedInputStream(raw))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                try {
                    String name = new File(entry.getName().replace('\\', '/')).getName();
                    String low = name.toLowerCase();
                    if (entry.isDirectory() || name.startsWith(".")
                            || entry.getName().contains("__MACOSX/")
                            || (!low.endsWith(".ttf") && !low.endsWith(".otf"))) {
                        continue;
                    }
                    File out = new File(dir, name);
                    if (out.exists() && out.length() == entry.getSize()) {
                        continue; // already imported
                    }
                    if (out.exists()) {
                        int dot = name.lastIndexOf('.');
                        out = new File(dir, name.substring(0, dot) + "_"
                                + System.currentTimeMillis() % 100000 + name.substring(dot));
                    }
                    try (FileOutputStream fos = new FileOutputStream(out)) {
                        int len;
                        while ((len = zis.read(buf)) > 0) fos.write(buf, 0, len);
                    }
                    try {
                        Typeface tf = Typeface.createFromFile(out);
                        if (tf == null) throw new IllegalStateException("bad font");
                        TYPEFACE_CACHE.put("path:" + out.getAbsolutePath(), tf);
                        added++;
                    } catch (Throwable bad) {
                        //noinspection ResultOfMethodCallIgnored
                        out.delete();
                    }
                } finally {
                    zis.closeEntry();
                }
            }
        } catch (Throwable t) {
            return added;
        }
        return added;
    }

    @NonNull
    public static Typeface resolveTypeface(Context context, String fontId, String customPath,
                                           boolean bold, boolean italic) {
        int style = Typeface.NORMAL;
        if (bold && italic) style = Typeface.BOLD_ITALIC;
        else if (bold) style = Typeface.BOLD;
        else if (italic) style = Typeface.ITALIC;

        Typeface base = null;

        // 1. Custom imported file path (cached)
        if (customPath != null && !customPath.isEmpty()) {
            String key = "path:" + customPath;
            base = TYPEFACE_CACHE.get(key);
            if (base == null) {
                File f = new File(customPath);
                if (f.exists() && f.length() > 0) {
                    try {
                        base = Typeface.createFromFile(f);
                        if (base != null) TYPEFACE_CACHE.put(key, base);
                    } catch (Throwable ignored) {
                    }
                }
            }
        }

        // 2. Bundled asset font inside assets/fonts/ (cached)
        String safeId = fontId != null ? fontId : "plus_jakarta_sans";
        if (base == null && context != null) {
            String assetFile = ASSET_LOOKUP.get(safeId);
            if (assetFile != null) {
                String key = "asset:" + assetFile;
                base = TYPEFACE_CACHE.get(key);
                if (base == null) {
                    try {
                        base = Typeface.createFromAsset(context.getAssets(), "fonts/" + assetFile);
                        if (base != null) TYPEFACE_CACHE.put(key, base);
                    } catch (Throwable ignored) {
                    }
                }
            }
        }

        // 3. Built-in res/font/ or system Typeface (cached)
        if (base == null) {
            String key = "builtin:" + safeId;
            base = TYPEFACE_CACHE.get(key);
            if (base == null && context != null) {
                try {
                    switch (safeId) {
                        case "plus_jakarta_sans":
                            base = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans);
                            break;
                        case "inter":
                            base = ResourcesCompat.getFont(context, R.font.inter);
                            break;
                        case "sans_light":
                            base = Typeface.create("sans-serif-light", Typeface.NORMAL);
                            break;
                        case "sans_medium":
                            base = Typeface.create("sans-serif-medium", Typeface.NORMAL);
                            break;
                        case "sans_condensed":
                            base = Typeface.create("sans-serif-condensed", Typeface.NORMAL);
                            break;
                        case "sans_black":
                            base = Typeface.create("sans-serif-black", Typeface.NORMAL);
                            break;
                        case "serif":
                            base = Typeface.SERIF;
                            break;
                        case "monospace":
                            base = Typeface.MONOSPACE;
                            break;
                        case "casual":
                            base = Typeface.create("casual", Typeface.NORMAL);
                            break;
                        case "cursive":
                            base = Typeface.create("cursive", Typeface.NORMAL);
                            break;
                        case "smallcaps":
                        case "sans":
                        default:
                            base = Typeface.SANS_SERIF;
                            break;
                    }
                } catch (Throwable ignored) {
                }
                if (base != null) TYPEFACE_CACHE.put(key, base);
            }
        }

        if (base == null) base = Typeface.SANS_SERIF;
        return style == Typeface.NORMAL ? base : Typeface.create(base, style);
    }

    public static void clearCache() {
        TYPEFACE_CACHE.clear();
    }
}
