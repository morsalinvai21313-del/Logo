package com.design.nova.studio.tools;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.design.nova.studio.R;
import com.design.nova.studio.canvas.LayerRenderer;
import com.design.nova.studio.dialogs.ColorPickerDialog;
import com.design.nova.studio.dialogs.CropDialog;
import com.design.nova.studio.dialogs.FontPickerDialog;
import com.design.nova.studio.dialogs.RemoveBgDialog;
import com.design.nova.studio.dialogs.StudioFeatureDialogs;
import com.design.nova.studio.dialogs.StudioFeatureDialogs.SliderSpec;
import com.design.nova.studio.models.ColorSpec;
import com.design.nova.studio.models.ImageAdjustments;
import com.design.nova.studio.models.ImageLayer;
import com.design.nova.studio.models.LayerModel;
import com.design.nova.studio.models.ProjectModel;
import com.design.nova.studio.models.ShapeLayer;
import com.design.nova.studio.models.TextLayer;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Houses real interactive tool handlers for Text Studio, Shapes Studio, Image Studio,
 * and Effects Studio so MainActivity stays focused on lifecycle, chrome, and routing.
 */
public final class EditorToolActions {

    public interface Host {
        Context context();
        ProjectModel project();
        LayerModel selectedLayer();
        void beginHistory();
        void commitHistory();
        void cancelHistoryAndRestore(String beforeJson);
        void redrawCanvasAndSync();
        void requestPickFont();
        void requestPickFontZip();
        void requestPickTexture(LayerModel target);
        void enterEraserMode(ImageLayer layer);
    }

    private EditorToolActions() {
    }

    public static void applyRelativePosition(Host host, LayerModel l) {
        openQuickPosition(host, l, 0xFF2F5AF6, 0xFFEEF2FF);
    }

    public static void openQuickPosition(Host host, LayerModel l, int accentColor, int accentSoftColor) {
        if (l == null || l.locked) {
            toast(host.context(), l == null ? "Select a layer first" : "Layer is locked");
            return;
        }
        Context ctx = host.context();
        ProjectModel p = host.project();
        Dialog d = simpleDialog(ctx);
        LinearLayout root = bottomSheetCard(ctx);

        // Header row with title + optional Exact X/Y link
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView hdrTitle = title(ctx, "Position & Align");
        hdrTitle.setTextSize(15f);
        header.addView(hdrTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView exactBtn = new TextView(ctx);
        exactBtn.setText("Exact X/Y");
        exactBtn.setTextSize(11.5f);
        exactBtn.setTypeface(null, Typeface.BOLD);
        exactBtn.setTextColor(accentColor);
        exactBtn.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                accentSoftColor, accentColor, dp(ctx, 16), 0));
        exactBtn.setPadding(dp(ctx, 11), dp(ctx, 6), dp(ctx, 11), dp(ctx, 6));
        exactBtn.setOnClickListener(v -> {
            d.dismiss();
            StudioFeatureDialogs.showPositionDialog(ctx, l, (x, y, w, h, rot) -> {
                host.beginHistory();
                l.x = x;
                l.y = y;
                l.width = w;
                l.height = h;
                l.rotation = rot;
                host.commitHistory();
                host.redrawCanvasAndSync();
            });
        });
        header.addView(exactBtn);
        root.addView(header);

        // Live coordinate subtitle
        TextView coords = new TextView(ctx);
        coords.setTextSize(11.5f);
        coords.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.topMargin = dp(ctx, 2);
        cLp.bottomMargin = dp(ctx, 6);
        Runnable updateCoords = () -> coords.setText(
                "X: " + Math.round(l.x) + " px   •   Y: " + Math.round(l.y)
                        + " px   •   " + Math.round(l.width) + "×" + Math.round(l.height));
        updateCoords.run();
        root.addView(coords, cLp);

        // Prominent 1-Tap Center Screen button
        TextView centerBtn = new TextView(ctx);
        centerBtn.setText("Center Screen");
        centerBtn.setGravity(Gravity.CENTER);
        centerBtn.setTextSize(12.5f);
        centerBtn.setTypeface(null, Typeface.BOLD);
        centerBtn.setTextColor(Color.WHITE);
        centerBtn.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                accentColor, accentColor, dp(ctx, 10), 0));
        centerBtn.setOnClickListener(v -> {
            host.beginHistory();
            l.x = p.canvasWidth * 0.5f;
            l.y = p.canvasHeight * 0.5f;
            host.commitHistory();
            updateCoords.run();
            host.redrawCanvasAndSync();
        });
        LinearLayout.LayoutParams ctrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 36));
        ctrLp.bottomMargin = dp(ctx, 6);
        root.addView(centerBtn, ctrLp);

        // 6 Quick-Align Snaps (3 x 2 Grid)
        GridLayout grid = new GridLayout(ctx);
        grid.setColumnCount(3);
        String[] labels = {"Left", "Center H", "Right", "Top", "Center V", "Bottom"};
        for (int i = 0; i < 6; i++) {
            final int action = i;
            TextView btn = new TextView(ctx);
            btn.setText(labels[i]);
            btn.setGravity(Gravity.CENTER);
            btn.setTextSize(12f);
            btn.setTypeface(null, Typeface.BOLD);
            btn.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            btn.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                    0xFFF3F5F8, 0xFFE5E8EE, dp(ctx, 10), dp(ctx, 1)));
            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = 0;
            glp.height = dp(ctx, 34);
            glp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            glp.setMargins(dp(ctx, 2), dp(ctx, 2), dp(ctx, 2), dp(ctx, 2));
            btn.setLayoutParams(glp);
            btn.setOnClickListener(v -> {
                host.beginHistory();
                float hw = l.width * Math.abs(l.scaleX) * 0.5f;
                float hh = l.height * Math.abs(l.scaleY) * 0.5f;
                if (action == 0) l.x = hw;
                else if (action == 1) l.x = p.canvasWidth * 0.5f;
                else if (action == 2) l.x = p.canvasWidth - hw;
                else if (action == 3) l.y = hh;
                else if (action == 4) l.y = p.canvasHeight * 0.5f;
                else if (action == 5) l.y = p.canvasHeight - hh;
                host.commitHistory();
                updateCoords.run();
                host.redrawCanvasAndSync();
            });
            grid.addView(btn);
        }
        root.addView(grid);

        // Nudge Step Slider (1 .. 50 px) with -/+ buttons
        final int[] stepPx = {10};
        LinearLayout stepRow = new LinearLayout(ctx);
        stepRow.setOrientation(LinearLayout.HORIZONTAL);
        stepRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams sRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sRowLp.topMargin = dp(ctx, 6);
        TextView stepLabel = new TextView(ctx);
        stepLabel.setText("Move: 10px");
        stepLabel.setTextSize(11f);
        stepLabel.setTypeface(null, Typeface.BOLD);
        stepLabel.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        stepRow.addView(stepLabel, new LinearLayout.LayoutParams(dp(ctx, 68), ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView stepMinus = smallStepBtn(ctx, "−");
        android.widget.SeekBar stepSeek = new android.widget.SeekBar(ctx);
        stepSeek.setMax(49);
        stepSeek.setProgress(9);
        stepSeek.setProgressTintList(android.content.res.ColorStateList.valueOf(accentColor));
        stepSeek.setThumbTintList(android.content.res.ColorStateList.valueOf(accentColor));
        TextView stepPlus = smallStepBtn(ctx, "+");

        Runnable applyStepPx = () -> {
            stepPx[0] = Math.max(1, stepSeek.getProgress() + 1);
            stepLabel.setText("Move: " + stepPx[0] + "px");
        };
        stepSeek.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(android.widget.SeekBar sb, int prog, boolean fromUser) {
                applyStepPx.run();
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar sb) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar sb) {}
        });
        stepMinus.setOnClickListener(v -> {
            stepSeek.setProgress(Math.max(0, stepSeek.getProgress() - 1));
            applyStepPx.run();
        });
        stepPlus.setOnClickListener(v -> {
            stepSeek.setProgress(Math.min(49, stepSeek.getProgress() + 1));
            applyStepPx.run();
        });
        stepRow.addView(stepMinus, new LinearLayout.LayoutParams(dp(ctx, 30), dp(ctx, 28)));
        stepRow.addView(stepSeek, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stepRow.addView(stepPlus, new LinearLayout.LayoutParams(dp(ctx, 30), dp(ctx, 28)));
        root.addView(stepRow, sRowLp);

        // Directional D-Pad Row (↑, ↓, ←, →)
        LinearLayout dpad = new LinearLayout(ctx);
        dpad.setOrientation(LinearLayout.HORIZONTAL);
        dpad.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dLp.topMargin = dp(ctx, 8);

        String[] arrows = {"←", "↑", "↓", "→"};
        int[] dx = {-1, 0, 0, 1};
        int[] dy = {0, -1, 1, 0};
        for (int i = 0; i < 4; i++) {
            final int ix = dx[i], iy = dy[i];
            TextView ab = new TextView(ctx);
            ab.setText(arrows[i]);
            ab.setGravity(Gravity.CENTER);
            ab.setTextSize(20f);
            ab.setTypeface(null, Typeface.BOLD);
            ab.setTextColor(accentColor);
            ab.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                    accentSoftColor, accentColor, dp(ctx, 12), dp(ctx, 1)));
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(0, dp(ctx, 40), 1f);
            alp.leftMargin = dp(ctx, 3);
            alp.rightMargin = dp(ctx, 3);
            ab.setLayoutParams(alp);
            ab.setOnClickListener(v -> {
                host.beginHistory();
                l.x += ix * stepPx[0];
                l.y += iy * stepPx[0];
                host.commitHistory();
                updateCoords.run();
                host.redrawCanvasAndSync();
            });
            dpad.addView(ab);
        }
        root.addView(dpad, dLp);

        // Quick 1-tap Size (- / +) Row
        LinearLayout sizeRow = new LinearLayout(ctx);
        sizeRow.setOrientation(LinearLayout.HORIZONTAL);
        sizeRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams szLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        szLp.topMargin = dp(ctx, 8);

        TextView szMinus = new TextView(ctx);
        szMinus.setText("− Size");
        szMinus.setGravity(Gravity.CENTER);
        szMinus.setTextSize(12.5f);
        szMinus.setTypeface(null, Typeface.BOLD);
        szMinus.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        szMinus.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                0xFFF3F5F8, 0xFFE5E8EE, dp(ctx, 10), dp(ctx, 1)));
        szMinus.setOnClickListener(v -> {
            host.beginHistory();
            l.width = Math.max(32f, l.width * 0.92f);
            l.height = Math.max(32f, l.height * 0.92f);
            if (l instanceof TextLayer) {
                TextLayer tl = (TextLayer) l;
                tl.fontSize = Math.max(14f, tl.fontSize * 0.92f);
                LayerRenderer.measureTextLayerBounds(ctx, tl);
            }
            host.commitHistory();
            updateCoords.run();
            host.redrawCanvasAndSync();
        });

        TextView szPlus = new TextView(ctx);
        szPlus.setText("+ Size");
        szPlus.setGravity(Gravity.CENTER);
        szPlus.setTextSize(12.5f);
        szPlus.setTypeface(null, Typeface.BOLD);
        szPlus.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        szPlus.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                0xFFF3F5F8, 0xFFE5E8EE, dp(ctx, 10), dp(ctx, 1)));
        szPlus.setOnClickListener(v -> {
            host.beginHistory();
            l.width = Math.min(4000f, l.width * 1.08f);
            l.height = Math.min(4000f, l.height * 1.08f);
            if (l instanceof TextLayer) {
                TextLayer tl = (TextLayer) l;
                tl.fontSize = Math.min(360f, tl.fontSize * 1.08f);
                LayerRenderer.measureTextLayerBounds(ctx, tl);
            }
            host.commitHistory();
            updateCoords.run();
            host.redrawCanvasAndSync();
        });

        LinearLayout.LayoutParams smLp = new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f);
        smLp.rightMargin = dp(ctx, 4);
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f);
        spLp.leftMargin = dp(ctx, 4);
        sizeRow.addView(szMinus, smLp);
        sizeRow.addView(szPlus, spLp);
        root.addView(sizeRow, szLp);

        TextView done = new TextView(ctx);
        done.setText("Done");
        done.setGravity(Gravity.CENTER);
        done.setTextSize(12.5f);
        done.setTypeface(null, Typeface.BOLD);
        done.setTextColor(accentColor);
        done.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                accentSoftColor, accentColor, dp(ctx, 10), 0));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 36));
        dlp.topMargin = dp(ctx, 8);
        done.setOnClickListener(v -> d.dismiss());
        root.addView(done, dlp);
        showBottomDialog(d, root);
    }

    public static void editTextStyle(Host host, TextLayer tl) {
        Context ctx = host.context();
        Dialog d = simpleDialog(ctx);
        LinearLayout root = bottomSheetCard(ctx);
        root.addView(title(ctx, "Text Style"));

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(ctx, 12);
        row.setLayoutParams(rlp);

        TextView b = chip(ctx, "B", tl.bold);
        TextView i = chip(ctx, "I", tl.italic);
        TextView u = chip(ctx, "U", tl.underline);
        TextView s = chip(ctx, "S", tl.strikethrough);
        TextView clr = chip(ctx, "Clear", false);

        Runnable refresh = () -> {
            styleChip(ctx, b, tl.bold);
            styleChip(ctx, i, tl.italic);
            styleChip(ctx, u, tl.underline);
            styleChip(ctx, s, tl.strikethrough);
            LayerRenderer.measureTextLayerBounds(ctx, tl);
            host.redrawCanvasAndSync();
        };

        host.beginHistory();
        b.setOnClickListener(v -> { tl.bold = !tl.bold; refresh.run(); });
        i.setOnClickListener(v -> { tl.italic = !tl.italic; refresh.run(); });
        u.setOnClickListener(v -> { tl.underline = !tl.underline; refresh.run(); });
        s.setOnClickListener(v -> { tl.strikethrough = !tl.strikethrough; refresh.run(); });
        clr.setOnClickListener(v -> {
            tl.bold = false; tl.italic = false; tl.underline = false; tl.strikethrough = false;
            refresh.run();
        });

        row.addView(b, new LinearLayout.LayoutParams(0, dp(ctx, 44), 1f));
        row.addView(i, new LinearLayout.LayoutParams(0, dp(ctx, 44), 1f));
        row.addView(u, new LinearLayout.LayoutParams(0, dp(ctx, 44), 1f));
        row.addView(s, new LinearLayout.LayoutParams(0, dp(ctx, 44), 1f));
        row.addView(clr, new LinearLayout.LayoutParams(0, dp(ctx, 44), 1.3f));
        root.addView(row);

        final boolean[] committed = {false};
        Runnable commitOnce = () -> {
            if (committed[0]) return;
            committed[0] = true;
            host.commitHistory();
        };
        TextView done = chip(ctx, "Done", true);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 42));
        dlp.topMargin = dp(ctx, 12);
        done.setOnClickListener(v -> { commitOnce.run(); d.dismiss(); });
        d.setOnCancelListener(di -> commitOnce.run());
        root.addView(done, dlp);
        showBottomDialog(d, root);
    }

    public static void editTextAlignment(Host host, TextLayer tl) {
        Context ctx = host.context();
        Dialog d = simpleDialog(ctx);
        LinearLayout root = bottomSheetCard(ctx);
        root.addView(title(ctx, "Text Alignment"));

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(ctx, 12);
        row.setLayoutParams(rlp);

        TextView l = chip(ctx, "Left", tl.alignment == TextLayer.ALIGN_LEFT);
        TextView c = chip(ctx, "Center", tl.alignment == TextLayer.ALIGN_CENTER);
        TextView r = chip(ctx, "Right", tl.alignment == TextLayer.ALIGN_RIGHT);
        Runnable apply = () -> {
            styleChip(ctx, l, tl.alignment == TextLayer.ALIGN_LEFT);
            styleChip(ctx, c, tl.alignment == TextLayer.ALIGN_CENTER);
            styleChip(ctx, r, tl.alignment == TextLayer.ALIGN_RIGHT);
            host.redrawCanvasAndSync();
        };
        host.beginHistory();
        l.setOnClickListener(v -> { tl.alignment = TextLayer.ALIGN_LEFT; apply.run(); });
        c.setOnClickListener(v -> { tl.alignment = TextLayer.ALIGN_CENTER; apply.run(); });
        r.setOnClickListener(v -> { tl.alignment = TextLayer.ALIGN_RIGHT; apply.run(); });
        row.addView(l, new LinearLayout.LayoutParams(0, dp(ctx, 44), 1f));
        row.addView(c, new LinearLayout.LayoutParams(0, dp(ctx, 44), 1f));
        row.addView(r, new LinearLayout.LayoutParams(0, dp(ctx, 44), 1f));
        root.addView(row);

        final boolean[] committed = {false};
        Runnable commitOnce = () -> {
            if (committed[0]) return;
            committed[0] = true;
            host.commitHistory();
        };
        TextView done = chip(ctx, "Done", true);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 42));
        dlp.topMargin = dp(ctx, 12);
        done.setOnClickListener(v -> { commitOnce.run(); d.dismiss(); });
        d.setOnCancelListener(di -> commitOnce.run());
        root.addView(done, dlp);
        showBottomDialog(d, root);
    }

    public static void openOpacity(Host host, LayerModel l) {
        String before = host.project().toJsonString();
        StudioFeatureDialogs.showSlidersDialog(host.context(), "Opacity", false, true, null, null,
                Collections.singletonList(new SliderSpec("Opacity", 0, 100, Math.round(l.opacity * 100f), "%", v -> {
                    l.opacity = v / 100f;
                    host.redrawCanvasAndSync();
                })),
                null,
                () -> host.commitHistory(),
                () -> host.cancelHistoryAndRestore(before));
        host.beginHistory();
    }

    public static void openShadow(Host host, LayerModel l, boolean inner) {
        String before = host.project().toJsonString();
        com.design.nova.studio.models.ShadowConfig sc = inner ? l.innerShadow : l.shadow;
        host.beginHistory();
        StudioFeatureDialogs.showSlidersDialog(host.context(),
                inner ? "Inner Shadow" : "Shadow",
                true, sc.enabled,
                "Pick Shadow Color",
                () -> ColorPickerDialog.show(host.context(), "Shadow Color", ColorSpec.solid(sc.color), false, col -> {
                    sc.color = col.solidColor;
                    host.redrawCanvasAndSync();
                }),
                Arrays.asList(
                        new SliderSpec("Blur Radius", 0, 60, Math.round(sc.blur), " px", v -> {
                            sc.blur = v; host.redrawCanvasAndSync();
                        }),
                        new SliderSpec("Offset X", -40, 40, Math.round(sc.offsetX), " px", v -> {
                            sc.offsetX = v; host.redrawCanvasAndSync();
                        }),
                        new SliderSpec("Offset Y", -40, 40, Math.round(sc.offsetY), " px", v -> {
                            sc.offsetY = v; host.redrawCanvasAndSync();
                        })
                ),
                enabled -> { sc.enabled = enabled; host.redrawCanvasAndSync(); },
                host::commitHistory,
                () -> host.cancelHistoryAndRestore(before));
    }

    public static void openStroke(Host host, LayerModel l) {
        String before = host.project().toJsonString();
        host.beginHistory();
        StudioFeatureDialogs.showSlidersDialog(host.context(),
                "Stroke Outline",
                true, l.stroke.enabled,
                "Pick Stroke Color",
                () -> ColorPickerDialog.show(host.context(), "Stroke Color", ColorSpec.solid(l.stroke.color), false, col -> {
                    l.stroke.color = col.solidColor;
                    host.redrawCanvasAndSync();
                }),
                Arrays.asList(
                        new SliderSpec("Stroke Width", 0, Math.max(100, Math.round(l.stroke.width)),
                                Math.round(l.stroke.width), " px", v -> {
                            l.stroke.width = v; host.redrawCanvasAndSync();
                        }),
                        new SliderSpec("Style (0 Solid, 1 Dash, 2 Dot)", 0, 2, l.stroke.dashStyle, "", v -> {
                            l.stroke.dashStyle = v; host.redrawCanvasAndSync();
                        })
                ),
                enabled -> { l.stroke.enabled = enabled; host.redrawCanvasAndSync(); },
                host::commitHistory,
                () -> host.cancelHistoryAndRestore(before));
    }

    public static void openEmboss(Host host, LayerModel l) {
        String before = host.project().toJsonString();
        host.beginHistory();
        StudioFeatureDialogs.showSlidersDialog(host.context(), "3D Emboss & Bevel",
                true, l.emboss.enabled, null, null,
                Arrays.asList(
                        new SliderSpec("Light Angle", 0, 360, Math.round(l.emboss.lightAngleDeg), "°", v -> {
                            l.emboss.lightAngleDeg = v; host.redrawCanvasAndSync();
                        }),
                        new SliderSpec("Intensity", 10, 100, Math.round(l.emboss.intensity * 100), "%", v -> {
                            l.emboss.intensity = v / 100f; host.redrawCanvasAndSync();
                        }),
                        new SliderSpec("Bevel Size", 1, 20, Math.round(l.emboss.bevel), " px", v -> {
                            l.emboss.bevel = v; host.redrawCanvasAndSync();
                        }),
                        new SliderSpec("Specular Shine", 10, 100, Math.round(Math.min(100f, l.emboss.specular * 10f)), "%", v -> {
                            l.emboss.specular = v / 10f; host.redrawCanvasAndSync();
                        }),
                        new SliderSpec("Ambient Shadow", 10, 100, Math.round(l.emboss.ambient * 100), "%", v -> {
                            l.emboss.ambient = v / 100f; host.redrawCanvasAndSync();
                        })
                ),
                enabled -> { l.emboss.enabled = enabled; host.redrawCanvasAndSync(); },
                host::commitHistory,
                () -> host.cancelHistoryAndRestore(before));
    }

    public static void openPerspective(Host host, LayerModel l) {
        String before = host.project().toJsonString();
        host.beginHistory();
        StudioFeatureDialogs.showSlidersDialog(host.context(), "Perspective Skew",
                false, true, null, null,
                Arrays.asList(
                        new SliderSpec("Horizontal Tilt", -45, 45, Math.round(l.perspectiveX), "°", v -> {
                            l.perspectiveX = v; host.redrawCanvasAndSync();
                        }),
                        new SliderSpec("Vertical Tilt", -45, 45, Math.round(l.perspectiveY), "°", v -> {
                            l.perspectiveY = v; host.redrawCanvasAndSync();
                        })
                ),
                null, host::commitHistory, () -> host.cancelHistoryAndRestore(before));
    }

    public static void open3dRotate(Host host, LayerModel l) {
        String before = host.project().toJsonString();
        host.beginHistory();
        StudioFeatureDialogs.showSlidersDialog(host.context(), "3D Rotate",
                false, true, null, null,
                Arrays.asList(
                        new SliderSpec("X Axis", -60, 60, Math.round(l.rotate3dX), "°", v -> {
                            l.rotate3dX = v; host.redrawCanvasAndSync();
                        }),
                        new SliderSpec("Y Axis", -60, 60, Math.round(l.rotate3dY), "°", v -> {
                            l.rotate3dY = v; host.redrawCanvasAndSync();
                        })
                ),
                null, host::commitHistory, () -> host.cancelHistoryAndRestore(before));
    }

    public static void open3dDepth(Host host, LayerModel l) {
        String before = host.project().toJsonString();
        host.beginHistory();
        StudioFeatureDialogs.showSlidersDialog(host.context(), "3D Extrusion Depth",
                false, true, "Pick 3D Side Color",
                () -> ColorPickerDialog.show(host.context(), "3D Color", ColorSpec.solid(l.color3d), false, c -> {
                    l.color3d = c.solidColor; host.redrawCanvasAndSync();
                }),
                Collections.singletonList(new SliderSpec("Depth", 0, 28, Math.round(l.depth3d), " px", v -> {
                    l.depth3d = v; host.redrawCanvasAndSync();
                })),
                null, host::commitHistory, () -> host.cancelHistoryAndRestore(before));
    }

    public static void openReflection(Host host, LayerModel l) {
        String before = host.project().toJsonString();
        host.beginHistory();
        StudioFeatureDialogs.showSlidersDialog(host.context(), "Reflection",
                true, l.reflectionEnabled, null, null,
                Collections.singletonList(new SliderSpec("Vertical Offset", -60, 80, Math.round(l.reflectionOffset), " px", v -> {
                    l.reflectionOffset = v; host.redrawCanvasAndSync();
                })),
                enabled -> { l.reflectionEnabled = enabled; host.redrawCanvasAndSync(); },
                host::commitHistory,
                () -> host.cancelHistoryAndRestore(before));
    }

    public static void openTextBg(Host host, TextLayer tl) {
        String before = host.project().toJsonString();
        host.beginHistory();
        StudioFeatureDialogs.showSlidersDialog(host.context(), "Text Background Pill",
                true, tl.bgEnabled, "Pick Background Color",
                () -> ColorPickerDialog.show(host.context(), "Text Background", tl.bgColor, true, c -> {
                    tl.bgColor = c;
                    LayerRenderer.measureTextLayerBounds(host.context(), tl);
                    host.redrawCanvasAndSync();
                }),
                Arrays.asList(
                        new SliderSpec("Corner Radius", 0, 120, Math.round(tl.bgRadius), " px", v -> {
                            tl.bgRadius = v; host.redrawCanvasAndSync();
                        }),
                        new SliderSpec("Opacity", 10, 100, Math.round(tl.bgOpacity * 100), "%", v -> {
                            tl.bgOpacity = v / 100f; host.redrawCanvasAndSync();
                        })
                ),
                enabled -> {
                    tl.bgEnabled = enabled;
                    LayerRenderer.measureTextLayerBounds(host.context(), tl);
                    host.redrawCanvasAndSync();
                },
                host::commitHistory,
                () -> host.cancelHistoryAndRestore(before));
    }

    public static void openTextPadding(Host host, TextLayer tl) {
        String before = host.project().toJsonString();
        host.beginHistory();
        StudioFeatureDialogs.showSlidersDialog(host.context(), "Text Background Padding",
                true, tl.bgEnabled, null, null,
                Arrays.asList(
                        new SliderSpec("Left", 0, 120, Math.round(tl.bgPadLeft), " px", v -> {
                            tl.bgPadLeft = v; LayerRenderer.measureTextLayerBounds(host.context(), tl); host.redrawCanvasAndSync();
                        }),
                        new SliderSpec("Right", 0, 120, Math.round(tl.bgPadRight), " px", v -> {
                            tl.bgPadRight = v; LayerRenderer.measureTextLayerBounds(host.context(), tl); host.redrawCanvasAndSync();
                        }),
                        new SliderSpec("Top", 0, 100, Math.round(tl.bgPadTop), " px", v -> {
                            tl.bgPadTop = v; LayerRenderer.measureTextLayerBounds(host.context(), tl); host.redrawCanvasAndSync();
                        }),
                        new SliderSpec("Bottom", 0, 100, Math.round(tl.bgPadBottom), " px", v -> {
                            tl.bgPadBottom = v; LayerRenderer.measureTextLayerBounds(host.context(), tl); host.redrawCanvasAndSync();
                        })
                ),
                enabled -> { tl.bgEnabled = enabled; LayerRenderer.measureTextLayerBounds(host.context(), tl); host.redrawCanvasAndSync(); },
                host::commitHistory,
                () -> host.cancelHistoryAndRestore(before));
    }

    public static void openImageCrop(Host host, ImageLayer il) {
        CropDialog.show(host.context(), il, (l, t, r, b, flipH, flipV, rotDelta) -> {
            host.beginHistory();
            android.graphics.Bitmap bmp = com.design.nova.studio.utils.AssetUtils.loadBitmapCached(il.assetPath, 960);
            if (bmp != null) {
                float bmpW = Math.max(1f, bmp.getWidth());
                float bmpH = Math.max(1f, bmp.getHeight());
                float oldCropW = Math.max(1f, bmpW * Math.max(0.01f, il.adjustments.cropRight - il.adjustments.cropLeft));
                float oldCropH = Math.max(1f, bmpH * Math.max(0.01f, il.adjustments.cropBottom - il.adjustments.cropTop));
                float newCropW = Math.max(1f, bmpW * Math.max(0.01f, r - l));
                float newCropH = Math.max(1f, bmpH * Math.max(0.01f, b - t));

                // Preserve visual scale of the uncropped subject while strictly matching the new crop ratio
                float pxScale = Math.min(
                        (il.width * Math.abs(il.scaleX)) / oldCropW,
                        (il.height * Math.abs(il.scaleY)) / oldCropH
                );
                float newW = newCropW * pxScale;
                float newH = newCropH * pxScale;

                float minSide = 80f;
                float maxSide = Math.max(host.project().canvasWidth, host.project().canvasHeight) * 1.15f;
                float maxDim = Math.max(newW, newH);
                if (maxDim < minSide) {
                    float up = minSide / Math.max(1f, maxDim);
                    newW *= up;
                    newH *= up;
                } else if (maxDim > maxSide) {
                    float down = maxSide / maxDim;
                    newW *= down;
                    newH *= down;
                }
                il.width = newW;
                il.height = newH;
                il.scaleX = 1f;
                il.scaleY = 1f;
            }
            il.adjustments.cropLeft = l;
            il.adjustments.cropTop = t;
            il.adjustments.cropRight = r;
            il.adjustments.cropBottom = b;
            il.adjustments.flipH = flipH;
            il.adjustments.flipV = flipV;
            il.rotation = (il.rotation + rotDelta) % 360f;
            host.commitHistory();
            host.redrawCanvasAndSync();
        });
    }

    public static void openEraseColor(Host host, ImageLayer il) {
        String before = host.project().toJsonString();
        host.beginHistory();
        RemoveBgDialog.show(
                host.context(),
                il,
                host::redrawCanvasAndSync,
                host::commitHistory,
                () -> host.cancelHistoryAndRestore(before)
        );
    }

    public static void openGlobalEffectSlider(Host host, String title, String field) {
        String before = host.project().toJsonString();
        ImageAdjustments fx = host.project().globalEffects;
        int min = -100, max = 100, cur = 0;
        String suffix = "";
        switch (field) {
            case "rotate": min = -180; max = 180; cur = Math.round(fx.globalRotate); suffix = "°"; break;
            case "vignette": min = 0; max = 100; cur = Math.round(fx.vignette); suffix = "%"; break;
            case "noise": min = 0; max = 100; cur = Math.round(fx.noise); suffix = "%"; break;
            case "stripes": min = 0; max = 100; cur = Math.round(fx.stripes); suffix = "%"; break;
            case "brightness": cur = Math.round(fx.brightness); break;
            case "contrast": cur = Math.round(fx.contrast); break;
            case "hue": min = -180; max = 180; cur = Math.round(fx.hue); suffix = "°"; break;
            case "saturation": cur = Math.round(fx.saturation); break;
        }
        host.beginHistory();
        StudioFeatureDialogs.showSlidersDialog(host.context(), title, false, true, null, null,
                Collections.singletonList(new SliderSpec(title, min, max, cur, suffix, v -> {
                    switch (field) {
                        case "rotate": fx.globalRotate = v; break;
                        case "vignette": fx.vignette = v; break;
                        case "noise": fx.noise = v; break;
                        case "stripes": fx.stripes = v; break;
                        case "brightness": fx.brightness = v; break;
                        case "contrast": fx.contrast = v; break;
                        case "hue": fx.hue = v; break;
                        case "saturation": fx.saturation = v; break;
                    }
                    host.redrawCanvasAndSync();
                })),
                null, host::commitHistory, () -> host.cancelHistoryAndRestore(before));
    }

    public static void openFontPicker(Host host, TextLayer tl) {
        FontPickerDialog.show(host.context(), tl.content, tl.fontId, new FontPickerDialog.Callback() {
            @Override
            public void onFontSelected(@NonNull com.design.nova.studio.utils.FontManager.FontItem item) {
                host.beginHistory();
                tl.fontId = item.id;
                tl.fontPath = item.customPath;
                LayerRenderer.measureTextLayerBounds(host.context(), tl);
                host.commitHistory();
                host.redrawCanvasAndSync();
            }

            @Override
            public void onRequestImportFont() {
                host.requestPickFont();
            }

            @Override
            public void onRequestImportFontZip() {
                host.requestPickFontZip();
            }
        });
    }

    public static void openTexturePicker(Host host, LayerModel target) {
        StudioFeatureDialogs.showTextureDialog(host.context(), new StudioFeatureDialogs.TextureCallback() {
            @Override
            public void onBuiltinSelected(String textureId) {
                host.beginHistory();
                if (target instanceof TextLayer) {
                    ((TextLayer) target).textureId = textureId;
                    ((TextLayer) target).texturePath = "";
                } else if (target instanceof ShapeLayer) {
                    ((ShapeLayer) target).textureId = textureId;
                    ((ShapeLayer) target).texturePath = "";
                }
                host.commitHistory();
                host.redrawCanvasAndSync();
            }

            @Override
            public void onRequestGalleryTexture() {
                host.requestPickTexture(target);
            }

            @Override
            public void onClear() {
                host.beginHistory();
                if (target instanceof TextLayer) {
                    ((TextLayer) target).textureId = "";
                    ((TextLayer) target).texturePath = "";
                } else if (target instanceof ShapeLayer) {
                    ((ShapeLayer) target).textureId = "";
                    ((ShapeLayer) target).texturePath = "";
                }
                host.commitHistory();
                host.redrawCanvasAndSync();
            }
        });
    }

    private static Dialog simpleDialog(Context ctx) {
        Dialog d = new Dialog(ctx);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        return d;
    }

    private static LinearLayout whiteCard(Context ctx) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setBackgroundResource(R.drawable.bg_card_rounded);
        int p = dp(ctx, 18);
        ll.setPadding(p, p, p, p);
        return ll;
    }

    private static TextView title(Context ctx, String t) {
        TextView tv = new TextView(ctx);
        tv.setText(t);
        tv.setTextSize(17);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        return tv;
    }

    private static TextView chip(Context ctx, String t, boolean active) {
        TextView tv = new TextView(ctx);
        tv.setText(t);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(12.5f);
        tv.setTypeface(null, Typeface.BOLD);
        styleChip(ctx, tv, active);
        return tv;
    }

    private static void styleChip(Context ctx, TextView tv, boolean active) {
        tv.setBackgroundResource(active ? R.drawable.bg_pill_accent_soft : R.drawable.bg_pill_subtle);
        tv.setTextColor(ContextCompat.getColor(ctx, active ? R.color.accent_primary : R.color.text_primary));
    }

    private static LinearLayout bottomSheetCard(Context ctx) {
        com.design.nova.studio.utils.AppThemeManager.StudioTheme theme = com.design.nova.studio.utils.AppThemeManager.getCurrent(ctx);
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(theme.surfacePrimary);
        float r = dp(ctx, 20);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        bg.setStroke(dp(ctx, 1), theme.divider);
        ll.setBackground(bg);
        ll.setElevation(dp(ctx, 14));
        ll.setPadding(dp(ctx, 14), dp(ctx, 10), dp(ctx, 14), dp(ctx, 12));
        return ll;
    }

    private static TextView smallStepBtn(Context ctx, String symbol) {
        TextView tv = new TextView(ctx);
        tv.setText(symbol);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(15f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        tv.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                0xFFF3F5F8, 0xFFE2E6EE, dp(ctx, 8), dp(ctx, 1)));
        return tv;
    }

    private static void showBottomDialog(Dialog d, View root) {
        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0f);
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        d.show();
    }

    private static void showDialog(Dialog d, Context ctx, View root) {
        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int tw = Math.min(dp(ctx, 410), Math.round(ctx.getResources().getDisplayMetrics().widthPixels * 0.90f));
            w.setLayout(tw, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        d.show();
    }

    private static void toast(Context ctx, String msg) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show();
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
