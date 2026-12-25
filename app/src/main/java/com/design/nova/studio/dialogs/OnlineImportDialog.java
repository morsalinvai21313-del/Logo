package com.design.nova.studio.dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.design.nova.studio.utils.AssetUtils;

import org.json.JSONArray;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Online Import: browse Google Images, Pinterest and popular PNG / sticker /
 * emoji / background websites inside the app.
 *
 * Long-press any image on any site and two options appear:
 *   - "Select Image"  : starts multi-select mode. After that, a single tap on
 *                       any other image selects/deselects it (selected images
 *                       get a blue outline). "Import Selected" then adds all
 *                       of them to the canvas as layers at once.
 * The browsing session (page, scroll position, search, selection) is kept
 * while the app process lives, so reopening Online Import returns to the
 * exact same place instead of starting over.
 *   - "Import Image"  : import only that one image straight to the canvas.
 */
public final class OnlineImportDialog {

    public interface Callback {
        /** Local file paths of downloaded images, ready to become canvas layers. */
        void onImagesImported(@NonNull List<String> filePaths);
    }

    /** name, search-url prefix (query appended), home url */
    private static final String[][] SITES = {
            {"Google", "https://www.google.com/search?tbm=isch&q=", "https://www.google.com"},
            {"Pinterest", "https://www.pinterest.com/search/pins/?q=", "https://www.pinterest.com"},
            {"Pngtree", "https://pngtree.com/so/", "https://pngtree.com"},
            {"StickPNG", "https://www.stickpng.com/search?q=", "https://www.stickpng.com"},
            {"CleanPNG", "https://www.cleanpng.com/free/", "https://www.cleanpng.com"},
            {"PNGWing", "https://www.pngwing.com/en/search?q=", "https://www.pngwing.com"},
            {"Freepik", "https://www.freepik.com/search?format=search&query=", "https://www.freepik.com"},
            {"Unsplash", "https://unsplash.com/s/photos/", "https://unsplash.com"},
            {"Pexels", "https://www.pexels.com/search/", "https://www.pexels.com"},
            {"Emojipedia", "https://emojipedia.org/search/?q=", "https://emojipedia.org"},
    };

    private static final int ACCENT = 0xFF2F5AF6;
    private static final int INK = 0xFF181C24;
    private static final int MUTED = 0xFF6B7280;


    // ---- Retained browsing session (survives closing/reopening the dialog) ----
    private static WebView retainedWeb;
    private static final Set<String> selectedUrls = new LinkedHashSet<>();
    private static boolean selectionMode;
    private static int activeSiteIndex;
    private static String savedQuery = "";
    private static Runnable currentRefresh;

    /** Receives image taps from the page while multi-select mode is on. */
    public static final class ImageTapBridge {
        @JavascriptInterface
        public void onImageTap(String url) {
            if (url == null || !url.startsWith("http")) return;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (!selectionMode) return;
                if (selectedUrls.contains(url)) {
                    selectedUrls.remove(url);
                } else {
                    selectedUrls.add(url);
                }
                if (currentRefresh != null) currentRefresh.run();
            });
        }
    }

    private static final String INJECT_JS =
            "(function(){if(window.__dnOnlineInstalled){return;}"
            + "window.__dnOnlineInstalled=true;window.__dnSelectMode=false;window.__dnSelected={};"
            + "function abs(u){try{return new URL(u,location.href).href;}catch(e){return u;}}"
            + "function urlOf(img){if(!img)return '';var u=img.currentSrc||img.src"
            + "||img.getAttribute('data-src')||img.getAttribute('data-original')||'';"
            + "if(!u){var ss=img.getAttribute('srcset')||'';"
            + "if(ss){var parts=ss.split(',');u=parts[parts.length-1].trim().split(/\\s+/)[0];}}"
            + "return u?abs(u):'';}"
            + "function findImage(t){if(!t||!t.closest)return null;"
            + "if(t.tagName==='IMG')return t;"
            + "var p=t.closest('picture');if(p){var i=p.querySelector('img');if(i)return i;}"
            + "var a=t.closest('a');if(a){var j=a.querySelector('img');if(j)return j;}"
            + "return t.querySelector?t.querySelector('img'):null;}"
            + "function mark(){var imgs=document.querySelectorAll('img');"
            + "for(var i=0;i<imgs.length;i++){var u=urlOf(imgs[i]);"
            + "if(window.__dnSelected[u]){imgs[i].style.outline='4px solid #2F5AF6';"
            + "imgs[i].style.outlineOffset='-4px';imgs[i].dataset.dnMarked='1';}"
            + "else if(imgs[i].dataset.dnMarked){imgs[i].style.outline='';"
            + "imgs[i].style.outlineOffset='';delete imgs[i].dataset.dnMarked;}}}"
            + "window.__dnApplySelection=function(mode,urls){window.__dnSelectMode=!!mode;"
            + "window.__dnSelected={};(urls||[]).forEach(function(u){window.__dnSelected[u]=true;});mark();};"
            + "document.addEventListener('click',function(e){if(!window.__dnSelectMode)return;"
            + "var u=urlOf(findImage(e.target));"
            + "if(!u){var el=e.target;while(el&&el!==document.body){"
            + "var bg=getComputedStyle(el).backgroundImage;"
            + "var m=bg&&bg.match(/url\\([\"']?(.*?)[\"']?\\)/);"
            + "if(m&&m[1]&&m[1].indexOf('data:')!==0){u=abs(m[1]);break;}el=el.parentElement;}}"
            + "if(u&&u.indexOf('http')===0){e.preventDefault();e.stopPropagation();"
            + "e.stopImmediatePropagation();"
            + "if(window.DesignovaOnline)DesignovaOnline.onImageTap(u);}},true);"
            + "var timer=null;new MutationObserver(function(){clearTimeout(timer);"
            + "timer=setTimeout(mark,250);})"
            + ".observe(document.documentElement,{childList:true,subtree:true});"
            + "})();";

    private static void syncSelectionToPage(WebView web) {
        if (web == null) return;
        JSONArray arr = new JSONArray();
        for (String u : selectedUrls) arr.put(u);
        web.evaluateJavascript(INJECT_JS
                + "if(window.__dnApplySelection)__dnApplySelection("
                + selectionMode + "," + arr.toString() + ");", null);
    }

    private OnlineImportDialog() {
    }

    public static void show(@NonNull Context ctx, @NonNull Callback callback) {
        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);

        // ---- Header: title + close ----
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(ctx, 6), dp(ctx, 10), dp(ctx, 8), dp(ctx, 4));
        TextView btnBack = new TextView(ctx);
        btnBack.setText("  \u2190  ");
        btnBack.setTextSize(20);
        btnBack.setTypeface(null, Typeface.BOLD);
        btnBack.setTextColor(INK);
        btnBack.setGravity(Gravity.CENTER);
        btnBack.setContentDescription("Back");
        header.addView(btnBack);
        TextView title = new TextView(ctx);
        title.setText("Online Import");
        title.setTextSize(17);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(INK);
        header.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView hint = new TextView(ctx);
        hint.setText("Long-press image, then tap to select");
        hint.setTextSize(11);
        hint.setTextColor(MUTED);
        header.addView(hint);
        TextView close = new TextView(ctx);
        close.setText("  ✕  ");
        close.setTextSize(17);
        close.setTextColor(INK);
        close.setGravity(Gravity.CENTER);
        close.setOnClickListener(v -> dialog.dismiss());
        header.addView(close);
        root.addView(header);

        // ---- Search bar ----
        LinearLayout searchRow = new LinearLayout(ctx);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setPadding(dp(ctx, 12), dp(ctx, 4), dp(ctx, 12), dp(ctx, 6));
        EditText search = new EditText(ctx);
        search.setHint("Search PNG, sticker, emoji, background…");
        search.setSingleLine(true);
        search.setTextSize(13.5f);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setBackground(rounded(0xFFF1F3F8, 0xFFE2E6F0, dp(ctx, 12)));
        search.setPadding(dp(ctx, 12), dp(ctx, 9), dp(ctx, 12), dp(ctx, 9));
        search.setText(savedQuery);
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) {
                savedQuery = c.toString();
            }
            @Override public void afterTextChanged(android.text.Editable e) { }
        });
        searchRow.addView(search, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView btnSearch = pill(ctx, "Search", true);
        LinearLayout.LayoutParams bsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 40));
        bsLp.leftMargin = dp(ctx, 8);
        searchRow.addView(btnSearch, bsLp);
        root.addView(searchRow);

        // ---- Site chips ----
        HorizontalScrollView chipScroll = new HorizontalScrollView(ctx);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.setPadding(dp(ctx, 12), 0, dp(ctx, 12), dp(ctx, 6));
        LinearLayout chipRow = new LinearLayout(ctx);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipScroll.addView(chipRow);
        root.addView(chipScroll);

        ProgressBar progress = new ProgressBar(ctx, null,
                android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setVisibility(View.GONE);
        root.addView(progress, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 3)));

        // ---- WebView (retained: reopening returns to the same page/place) ----
        final boolean firstOpen = retainedWeb == null;
        if (firstOpen) {
            retainedWeb = new WebView(ctx);
            WebSettings ws = retainedWeb.getSettings();
            ws.setJavaScriptEnabled(true);
            ws.setDomStorageEnabled(true);
            ws.setLoadWithOverviewMode(true);
            ws.setUseWideViewPort(true);
            ws.setBuiltInZoomControls(true);
            ws.setDisplayZoomControls(false);
            ws.setMediaPlaybackRequiresUserGesture(true);
            CookieManager.getInstance().setAcceptCookie(true);
            CookieManager.getInstance().setAcceptThirdPartyCookies(retainedWeb, true);
            retainedWeb.addJavascriptInterface(new ImageTapBridge(), "DesignovaOnline");
        } else if (retainedWeb.getParent() instanceof ViewGroup) {
            ((ViewGroup) retainedWeb.getParent()).removeView(retainedWeb);
        }
        WebView web = retainedWeb;
        btnBack.setOnClickListener(v -> {
            if (web.canGoBack()) {
                web.goBack();
            } else {
                dialog.dismiss();
            }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                // Keep browsing inside the app; ignore app-store / intent links.
                return !(url.startsWith("http://") || url.startsWith("https://"));
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                syncSelectionToPage(view);
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progress.setProgress(newProgress);
                progress.setVisibility(newProgress >= 100 ? View.GONE : View.VISIBLE);
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // ---- Bottom selection bar (hidden until something is selected) ----
        LinearLayout bottomBar = new LinearLayout(ctx);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 10));
        bottomBar.setBackgroundColor(0xFFF7F8FC);
        bottomBar.setVisibility(View.GONE);
        TextView selLabel = new TextView(ctx);
        selLabel.setTextSize(13);
        selLabel.setTypeface(null, Typeface.BOLD);
        selLabel.setTextColor(INK);
        bottomBar.addView(selLabel, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView btnClear = pill(ctx, "Clear", false);
        bottomBar.addView(btnClear);
        TextView btnImportSel = pill(ctx, "Import Selected", true);
        LinearLayout.LayoutParams biLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 42));
        biLp.leftMargin = dp(ctx, 8);
        bottomBar.addView(btnImportSel, biLp);
        root.addView(bottomBar);

        // ---- State + actions ----
        Set<String> selected = selectedUrls;
        int[] activeSite = {activeSiteIndex};
        List<TextView> chips = new ArrayList<>();

        Runnable refreshSelection = () -> {
            int n = selected.size();
            bottomBar.setVisibility(selectionMode || n > 0 ? View.VISIBLE : View.GONE);
            selLabel.setText(n == 0
                    ? "Tap images to select"
                    : n + (n == 1 ? " image selected" : " images selected"));
            btnImportSel.setText("Import Selected (" + n + ")");
            btnImportSel.setAlpha(n == 0 ? 0.45f : 1f);
            syncSelectionToPage(web);
        };
        currentRefresh = refreshSelection;

        java.util.function.BiConsumer<List<String>, Boolean> importUrls = (urls, clearSelection) -> {
            if (urls.isEmpty()) return;
            Toast.makeText(ctx, urls.size() == 1
                    ? "Importing image…"
                    : "Importing " + urls.size() + " images…", Toast.LENGTH_SHORT).show();
            new Thread(() -> {
                List<String> paths = new ArrayList<>();
                for (String url : urls) {
                    String path = downloadImage(ctx, url);
                    if (path != null) paths.add(path);
                }
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    if (paths.isEmpty()) {
                        Toast.makeText(ctx,
                                "Could not import. Try another image.",
                                Toast.LENGTH_LONG).show();
                    } else {
                        if (clearSelection) {
                            selectedUrls.clear();
                            selectionMode = false;
                        }
                        dialog.dismiss();
                        callback.onImagesImported(paths);
                    }
                });
            }).start();
        };

        // Long-press an image on any site -> Select Image / Import Image
        web.setOnLongClickListener(v -> {
            WebView.HitTestResult hit = web.getHitTestResult();
            if (hit == null) return false;
            int type = hit.getType();
            String url = hit.getExtra();
            boolean isImage = type == WebView.HitTestResult.IMAGE_TYPE
                    || type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE;
            if (!isImage || url == null || !url.startsWith("http")) return false;
            boolean already = selected.contains(url);
            new AlertDialog.Builder(ctx)
                    .setTitle("Online Image")
                    .setItems(new CharSequence[]{
                                    already ? "Remove from Selection" : "Select Image",
                                    "Import Image"},
                            (d, which) -> {
                                if (which == 0) {
                                    selectionMode = true;
                                    if (already) {
                                        selected.remove(url);
                                    } else {
                                        selected.add(url);
                                        Toast.makeText(ctx,
                                                "Selected (" + selected.size()
                                                        + "). Now tap other images to select.",
                                                Toast.LENGTH_SHORT).show();
                                    }
                                    refreshSelection.run();
                                } else {
                                    List<String> one = new ArrayList<>();
                                    one.add(url);
                                    importUrls.accept(one, false);
                                }
                            })
                    .show();
            return true;
        });

        btnClear.setOnClickListener(v -> {
            selected.clear();
            selectionMode = false;
            refreshSelection.run();
        });
        btnImportSel.setOnClickListener(v -> {
            if (selected.isEmpty()) {
                Toast.makeText(ctx, "Tap images to select first",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            importUrls.accept(new ArrayList<>(selected), true);
        });

        Runnable doSearch = () -> {
            String q = search.getText().toString().trim();
            String[] site = SITES[activeSite[0]];
            if (q.isEmpty()) {
                web.loadUrl(site[2]);
            } else {
                web.loadUrl(site[1] + encodeQuery(site[0], q));
            }
        };
        btnSearch.setOnClickListener(v -> doSearch.run());
        search.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                doSearch.run();
                return true;
            }
            return false;
        });

        for (int i = 0; i < SITES.length; i++) {
            final int idx = i;
            TextView chip = pill(ctx, SITES[i][0], i == activeSiteIndex);
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 34));
            if (i > 0) cLp.leftMargin = dp(ctx, 6);
            chip.setLayoutParams(cLp);
            chip.setOnClickListener(v -> {
                activeSite[0] = idx;
                activeSiteIndex = idx;
                for (int j = 0; j < chips.size(); j++) {
                    stylePill(chips.get(j), j == idx);
                }
                doSearch.run();
            });
            chips.add(chip);
            chipRow.addView(chip);
        }

        dialog.setContentView(root);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.WHITE));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.setOnKeyListener((d, keyCode, event) -> {
            if (keyCode == android.view.KeyEvent.KEYCODE_BACK
                    && event.getAction() == android.view.KeyEvent.ACTION_UP
                    && web.canGoBack()) {
                web.goBack();
                return true;
            }
            return false;
        });
        dialog.setOnDismissListener(d -> {
            // Keep the WebView alive so reopening returns to the same
            // page and scroll position instead of starting over.
            if (web.getParent() instanceof ViewGroup) {
                ((ViewGroup) web.getParent()).removeView(web);
            }
            if (currentRefresh == refreshSelection) currentRefresh = null;
        });

        refreshSelection.run();
        dialog.show();
        if (firstOpen) {
            // Default: Google opens directly.
            web.loadUrl(SITES[0][2]);
        } else {
            syncSelectionToPage(web);
        }
    }

    private static String encodeQuery(String site, String q) {
        try {
            if ("CleanPNG".equals(site) || "Pngtree".equals(site)
                    || "Unsplash".equals(site)) {
                // These sites use hyphenated slugs in the path.
                return URLEncoder.encode(q.trim().toLowerCase().replace(' ', '-'),
                        "UTF-8") + ("CleanPNG".equals(site) ? ".html" : "");
            }
            if ("Pexels".equals(site)) {
                return URLEncoder.encode(q, "UTF-8") + "/";
            }
            return URLEncoder.encode(q, "UTF-8");
        } catch (Exception e) {
            return Uri.encode(q);
        }
    }

    /** Downloads one image, decodes it (max 1600px side) and saves it as PNG. */
    private static String downloadImage(Context ctx, String url) {
        HttpURLConnection conn = null;
        try {
            String current = url;
            for (int hop = 0; hop < 5; hop++) {
                conn = (HttpURLConnection) new URL(current).openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(20000);
                conn.setInstanceFollowRedirects(false);
                conn.setRequestProperty("User-Agent",
                        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 "
                                + "(KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36");
                conn.setRequestProperty("Accept", "image/*,*/*;q=0.8");
                int code = conn.getResponseCode();
                if (code >= 300 && code < 400) {
                    String loc = conn.getHeaderField("Location");
                    conn.disconnect();
                    if (loc == null) return null;
                    current = new URL(new URL(current), loc).toString();
                    continue;
                }
                if (code != 200) return null;
                try (InputStream in = new BufferedInputStream(conn.getInputStream())) {
                    byte[] bytes = readAll(in, 25 * 1024 * 1024);
                    if (bytes == null) return null;
                    Bitmap bmp = decodeSampled(bytes, 1600);
                    if (bmp == null) return null;
                    return AssetUtils.saveBitmapToInternal(ctx, bmp, "images", "online");
                }
            }
            return null;
        } catch (Throwable t) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static byte[] readAll(InputStream in, int maxBytes) throws java.io.IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int len;
        while ((len = in.read(buf)) > 0) {
            out.write(buf, 0, len);
            if (out.size() > maxBytes) return null;
        }
        return out.toByteArray();
    }

    private static Bitmap decodeSampled(byte[] bytes, int maxSide) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
    }

    private static TextView pill(Context ctx, String text, boolean filled) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(12.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(dp(ctx, 14), 0, dp(ctx, 14), 0);
        stylePill(tv, filled);
        return tv;
    }

    private static void stylePill(TextView tv, boolean filled) {
        Context ctx = tv.getContext();
        tv.setBackground(rounded(filled ? ACCENT : 0xFFF1F3F8,
                filled ? ACCENT : 0xFFE2E6F0, dp(ctx, 17)));
        tv.setTextColor(filled ? Color.WHITE : INK);
    }

    private static GradientDrawable rounded(int fill, int stroke, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        g.setStroke(1, stroke);
        return g;
    }

    private static int dp(Context ctx, int value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }
}
