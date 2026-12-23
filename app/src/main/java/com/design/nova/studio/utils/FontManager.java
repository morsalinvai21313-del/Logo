package com.design.nova.studio.utils;

import android.content.Context;
import android.graphics.Typeface;
import android.net.Uri;

import androidx.core.content.res.ResourcesCompat;

import com.design.nova.studio.R;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Manages built-in fonts, imported user fonts (.ttf/.otf), and recently used fonts.
 */
public final class FontManager {

    public static class FontItem {
        public final String id;
        public final String name;
        public final String customPath;
        public final String sample;

        public FontItem(String id, String name, String customPath, String sample) {
            this.id = id;
            this.name = name;
            this.customPath = customPath;
            this.sample = sample;
        }

        public boolean isCustom() {
            return customPath != null && !customPath.isEmpty();
        }
    }

    private FontManager() {
    }

    public static List<FontItem> getBuiltinFonts() {
        return Arrays.asList(
                new FontItem("plus_jakarta_sans", "Plus Jakarta Sans", "", "Modern Display"),
                new FontItem("inter", "Inter", "", "Clean Geometric"),
                new FontItem("sans", "Sans Serif", "", "Classic Sans"),
                new FontItem("sans_light", "Sans Light", "", "Minimal Light"),
                new FontItem("sans_medium", "Sans Medium", "", "Balanced UI"),
                new FontItem("sans_condensed", "Condensed", "", "Poster Title"),
                new FontItem("sans_black", "Black Heavy", "", "BOLD IMPACT"),
                new FontItem("serif", "Serif Editorial", "", "Editorial Headline"),
                new FontItem("monospace", "Monospace", "", "CODE & DATA"),
                new FontItem("casual", "Casual Hand", "", "Friendly Note"),
                new FontItem("cursive", "Script Cursive", "", "Signature Style"),
                new FontItem("smallcaps", "Bangla + Latin", "", "আমার বাংলা Design")
        );
    }

    public static List<FontItem> getMyFonts(Context context) {
        List<FontItem> items = new ArrayList<>();
        File dir = AssetUtils.getAssetsDir(context, "fonts");
        File[] files = dir.listFiles();
        if (files == null) return items;
        Arrays.sort(files);
        for (File f : files) {
            String low = f.getName().toLowerCase();
            if (low.endsWith(".ttf") || low.endsWith(".otf")) {
                String label = f.getName().replaceAll("\\.(ttf|otf|TTF|OTF)$", "").replace('_', ' ');
                items.add(new FontItem("file:" + f.getName(), label, f.getAbsolutePath(), label));
            }
        }
        return items;
    }

    public static List<FontItem> getRecentFonts(Context context) {
        List<String> recentIds = PrefsStore.getRecentFonts(context);
        List<FontItem> all = new ArrayList<>(getBuiltinFonts());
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
            String label = f.getName().replaceAll("\\.(ttf|otf|TTF|OTF)$", "").replace('_', ' ');
            return new FontItem("file:" + f.getName(), label, f.getAbsolutePath(), label);
        } catch (Exception e) {
            //noinspection ResultOfMethodCallIgnored
            new File(path).delete();
            return null;
        }
    }

    public static Typeface resolveTypeface(Context context, String fontId, String customPath, boolean bold, boolean italic) {
        int style = Typeface.NORMAL;
        if (bold && italic) style = Typeface.BOLD_ITALIC;
        else if (bold) style = Typeface.BOLD;
        else if (italic) style = Typeface.ITALIC;

        Typeface base = null;
        if (customPath != null && !customPath.isEmpty()) {
            File f = new File(customPath);
            if (f.exists()) {
                try {
                    base = Typeface.createFromFile(f);
                } catch (Exception ignored) {
                }
            }
        }
        if (base == null) {
            switch (fontId != null ? fontId : "plus_jakarta_sans") {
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
        }
        if (base == null) base = Typeface.SANS_SERIF;
        return Typeface.create(base, style);
    }
}
