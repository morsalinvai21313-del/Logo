package com.design.nova.studio;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.design.nova.studio.canvas.EditorCanvasView;
import com.design.nova.studio.canvas.LayerRenderer;
import com.design.nova.studio.canvas.ShapePathBuilder;
import com.design.nova.studio.dialogs.ColorPickerDialog;
import com.design.nova.studio.dialogs.ExportDialog;
import com.design.nova.studio.dialogs.OnlineImportDialog;
import com.design.nova.studio.dialogs.RelativeSizeDialog;
import com.design.nova.studio.dialogs.StudioFeatureDialogs;
import com.design.nova.studio.dialogs.StudioFeatureDialogs.SliderSpec;
import com.design.nova.studio.export.ExportManager;
import com.design.nova.studio.history.HistoryManager;
import com.design.nova.studio.layers.LayersListAdapter;
import com.design.nova.studio.model.ShapeOption;
import com.design.nova.studio.models.ColorSpec;
import com.design.nova.studio.models.DrawStroke;
import com.design.nova.studio.models.DrawingLayer;
import com.design.nova.studio.models.GroupLayer;
import com.design.nova.studio.models.ImageAdjustments;
import com.design.nova.studio.models.ImageLayer;
import com.design.nova.studio.models.LayerModel;
import com.design.nova.studio.models.ProjectModel;
import com.design.nova.studio.models.ShapeLayer;
import com.design.nova.studio.models.StrokeConfig;
import com.design.nova.studio.models.TextLayer;
import com.design.nova.studio.project.ProjectManager;
import com.design.nova.studio.tools.BrushBarController;
import com.design.nova.studio.tools.EditorToolActions;
import com.design.nova.studio.ui.StudioDialogs;
import com.design.nova.studio.utils.AppThemeManager;
import com.design.nova.studio.utils.AssetUtils;
import com.design.nova.studio.utils.FontManager;
import com.design.nova.studio.utils.PrefsStore;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Designova Studio — Full Functionality Controller.
 * Preserves the pure-white minimalist XML UI shell while wiring real document modeling,
 * live canvas rendering, transforms, undo/redo, layers/merge, typography, shapes, images,
 * filters, drawing, eraser, interactive eyedropper Remove BG, .dsn persistence, autosave, and transparent PNG/JPEG export.
 */
public class MainActivity extends AppCompatActivity implements EditorToolActions.Host {

    private static final int TAB_DESIGN = 0;
    private static final int TAB_TEXT = 1;
    private static final int TAB_SHAPES = 2;
    private static final int TAB_IMAGE = 3;
    private static final int TAB_EFFECTS = 4;

    private static final int PICK_IMAGE_LAYER = 0;
    private static final int PICK_BG_IMAGE = 1;
    private static final int PICK_TEXTURE_IMAGE = 2;
    private static final int PICK_STICKER_IMAGE = 3;

    // Views
    private View topToolbarInclude;
    private View workspaceArea;
    private LinearLayout bottomChrome;
    private View canvasMetaBar;
    private FrameLayout canvasViewport;
    private MaterialCardView canvasCard;
    private EditorCanvasView canvasView;
    private View canvasEmptyHint;
    private View objectToolbarContainer;
    private View shapePropertiesInclude;
    private View btnExitFullscreen;
    private View layersOverlayInclude;

    private TextView txtCanvasDimensions;
    private TextView txtZoomBadge;
    private ImageButton btnTopUndo;
    private ImageButton btnTopRedo;
    private ImageButton btnTopZoom;
    private ImageButton btnTopGrid;
    private View pillTopLayers;
    private ImageView imgTopLayers;
    private TextView txtLayersBadge;
    private TextView txtLayersCount;
    private View layersEmptyState;
    private TextView btnLayersMultiSelect;
    private TextView btnLayersMerge;
    private TextView btnLayersGroup;
    private ImageView imgActiveShapePreview;
    private TextView txtRadiusValue;
    private SeekBar seekShapeRadius;
    private TextView txtFillOpacityValue;
    private SeekBar seekShapeFillOpacity;
    private TextView btnShapeNoFill;
    private TextView btnShapePickFillColor;
    private TextView txtStrokeWidthValue;
    private SeekBar seekShapeStrokeWidth;
    private TextView btnShapePickStrokeColor;
    private TextView btnStrokeSolid;
    private TextView btnStrokeDash;
    private TextView btnStrokeDot;
    private LinearLayout zoomBar;
    private TextView btnZoomMinus;
    private TextView txtZoomBarPct;
    private TextView btnZoomDone;
    private TextView btnZoomFit;
    private AppThemeManager.StudioTheme currentTheme;

    private View[] studioPanels;
    private FrameLayout[] navPills;
    private ImageView[] navIcons;
    private TextView[] navLabels;
    private MaterialCardView[] presetCards;

    // Real Document Engine State
    private ProjectModel project = new ProjectModel();
    private final HistoryManager history = new HistoryManager();
    private final List<LayerModel> displayLayers = new ArrayList<>(); // top-to-bottom mirror
    private LayersListAdapter layersAdapter;
    private ItemTouchHelper itemTouchHelper;
    private BrushBarController brushBar;

    private int activeTab = TAB_DESIGN;
    private boolean isFullscreen = false;
    private boolean isLayersOpen = false;
    private boolean isShapePropsOpen = false;
    private boolean isZoomMode = false;
    private boolean awaitingResumeChoice = false;
    private boolean hasUserEditedThisSession = false;
    private final android.os.Handler autosaveHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable autosaveRunnable = () -> {
        if (awaitingResumeChoice || !hasUserEditedThisSession) return;
        if (ProjectManager.hasMeaningfulContent(project)) {
            ProjectManager.autosaveAsync(this, project);
        } else {
            ProjectManager.clearAutosave(this);
        }
    };
    private int pendingImagePurpose = PICK_IMAGE_LAYER;
    private LayerModel pendingTextureTarget = null;
    private String shapePropsBeforeJson = null;

    // Activity Result Launchers (Zero broad storage permissions — Android Photo Picker & SAF)
    private ActivityResultLauncher<PickVisualMediaRequest> photoPickerLauncher;
    private ActivityResultLauncher<String[]> fontPickerLauncher;
    private ActivityResultLauncher<String[]> importProjectLauncher;
    private ActivityResultLauncher<String> exportProjectLauncher;
    private ActivityResultLauncher<String[]> stickerZipLauncher;
    private ActivityResultLauncher<String[]> fontZipLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        currentTheme = AppThemeManager.getCurrent(this);
        registerLaunchers();
        configureLightWhiteSystemBars();
        bindViews();
        applyEdgeToEdgeInsets();
        setupBrushBar();
        setupZoomBar();
        setupTopToolbar();
        setupCanvasViewport();
        setupBottomNavigation();
        setupStudioPanels();
        setupObjectToolbar();
        setupShapePropertiesPanel();
        setupLayersPanel();
        setupBackNavigation();

        // Restore grid & snap preferences
        canvasView.setGridDivisions(PrefsStore.getGridDivisions(this));
        canvasView.setSnapEnabled(PrefsStore.isSnapEnabled(this));

        history.setListener((canUndo, canRedo) -> {
            btnTopUndo.setEnabled(canUndo);
            btnTopUndo.setAlpha(canUndo ? 1.0f : 0.35f);
            btnTopRedo.setEnabled(canRedo);
            btnTopRedo.setAlpha(canRedo ? 1.0f : 0.35f);
        });
        history.reset(project);

        if (project.isThemeDefaultBg) {
            project.backgroundType = ProjectModel.BG_GRADIENT;
            project.bgColor = ColorSpec.radial(currentTheme.canvasBgCenter, currentTheme.canvasBgEdge);
        }
        canvasView.setProject(project);
        selectTab(TAB_DESIGN);
        applyAppTheme(currentTheme);
        syncUiState();

        // Prompt user to resume unsaved edit when re-opening after exit/close
        if (savedInstanceState == null && ProjectManager.hasAutosave(this)) {
            awaitingResumeChoice = true;
            canvasViewport.post(this::showResumeAutosaveDialog);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        autosaveHandler.removeCallbacks(autosaveRunnable);
        if (!awaitingResumeChoice && hasUserEditedThisSession) {
            if (ProjectManager.hasMeaningfulContent(project)) {
                ProjectManager.autosaveAsync(this, project);
            } else {
                ProjectManager.clearAutosave(this);
            }
        }
    }

    @Override
    protected void onDestroy() {
        autosaveHandler.removeCallbacks(autosaveRunnable);
        super.onDestroy();
    }

    private void scheduleAutosave() {
        if (awaitingResumeChoice) return;
        hasUserEditedThisSession = true;
        autosaveHandler.removeCallbacks(autosaveRunnable);
        autosaveHandler.postDelayed(autosaveRunnable, 450L);
    }

    private void showResumeAutosaveDialog() {
        if (isFinishing() || isDestroyed()) return;
        android.app.Dialog d = new android.app.Dialog(this);
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        d.setCancelable(false);
        d.setCanceledOnTouchOutside(false);

        int pad = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_card_rounded);
        root.setPadding(pad, pad, pad, pad);

        // Soft accent icon header
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        FrameLayout iconBadge = new FrameLayout(this);
        iconBadge.setBackground(AppThemeManager.createRoundedPill(
                currentTheme.accentSoft, currentTheme.accent, dp(14), 0));
        ImageView iv = new ImageView(this);
        iv.setImageResource(R.drawable.ic_save);
        iv.setColorFilter(currentTheme.accent);
        FrameLayout.LayoutParams ivLp = new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER);
        iconBadge.addView(iv, ivLp);
        topRow.addView(iconBadge, new LinearLayout.LayoutParams(dp(44), dp(44)));

        LinearLayout titleWrap = new LinearLayout(this);
        titleWrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams twLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        twLp.leftMargin = dp(12);

        TextView titleTv = new TextView(this);
        titleTv.setText(R.string.resume_dialog_title);
        titleTv.setTextSize(17f);
        titleTv.setTypeface(null, Typeface.BOLD);
        titleTv.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        titleWrap.addView(titleTv);

        long lastMod = ProjectManager.getAutosaveLastModified(this);
        if (lastMod > 0L) {
            TextView timeTv = new TextView(this);
            String formatted = new SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(new Date(lastMod));
            timeTv.setText("Last edited: " + formatted);
            timeTv.setTextSize(11.5f);
            timeTv.setTextColor(currentTheme.accent);
            timeTv.setTypeface(null, Typeface.BOLD);
            titleWrap.addView(timeTv);
        }
        topRow.addView(titleWrap, twLp);
        root.addView(topRow);

        TextView msgTv = new TextView(this);
        msgTv.setText(R.string.resume_dialog_message);
        msgTv.setTextSize(13.5f);
        msgTv.setLineSpacing(dp(3), 1f);
        msgTv.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        LinearLayout.LayoutParams msgLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        msgLp.topMargin = dp(14);
        msgLp.bottomMargin = dp(18);
        root.addView(msgTv, msgLp);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView btnCancel = new TextView(this);
        btnCancel.setText(R.string.resume_dialog_cancel);
        btnCancel.setGravity(Gravity.CENTER);
        btnCancel.setTextSize(13.5f);
        btnCancel.setTypeface(null, Typeface.BOLD);
        btnCancel.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        btnCancel.setBackground(AppThemeManager.createRoundedPill(0xFFF3F5F8, 0xFFE5E8EE, dp(12), dp(1)));
        btnCancel.setOnClickListener(v -> {
            d.dismiss();
            ProjectManager.clearAutosave(this);
            awaitingResumeChoice = false;
            hasUserEditedThisSession = false;
        });

        TextView btnOk = new TextView(this);
        btnOk.setText(R.string.resume_dialog_ok);
        btnOk.setGravity(Gravity.CENTER);
        btnOk.setTextSize(13.5f);
        btnOk.setTypeface(null, Typeface.BOLD);
        btnOk.setTextColor(Color.WHITE);
        btnOk.setBackground(AppThemeManager.createRoundedPill(currentTheme.accent, currentTheme.accent, dp(12), 0));
        btnOk.setOnClickListener(v -> {
            d.dismiss();
            ProjectManager.loadFromFile(this, ProjectManager.getAutosaveFile(this),
                    new ProjectManager.ProjectLoadCallback() {
                        @Override
                        public void onLoaded(ProjectModel loaded) {
                            awaitingResumeChoice = false;
                            hasUserEditedThisSession = true;
                            loadProjectModel(loaded);
                            toast(getString(R.string.resume_dialog_restored));
                        }

                        @Override
                        public void onError(String message) {
                            awaitingResumeChoice = false;
                            hasUserEditedThisSession = false;
                            ProjectManager.clearAutosave(MainActivity.this);
                            toast("Could not restore previous edit");
                        }
                    });
        });

        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        cLp.rightMargin = dp(6);
        LinearLayout.LayoutParams oLp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        oLp.leftMargin = dp(6);
        btnRow.addView(btnCancel, cLp);
        btnRow.addView(btnOk, oLp);
        root.addView(btnRow);

        d.setContentView(root);
        android.view.Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int tw = Math.min(dp(400), Math.round(getResources().getDisplayMetrics().widthPixels * 0.90f));
            w.setLayout(tw, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
        }
        d.show();
    }

    private void registerLaunchers() {
        photoPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri == null) return;
                    handlePickedImageUri(uri);
                });

        fontPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri == null) return;
                    FontManager.FontItem item = FontManager.importFont(this, uri);
                    if (item == null) {
                        toast("Could not load font file (.ttf/.otf)");
                        return;
                    }
                    PrefsStore.addRecentFont(this, item.id);
                    LayerModel sel = getSelectedLayer();
                    if (sel instanceof TextLayer) {
                        TextLayer tl = (TextLayer) sel;
                        beginHistory();
                        tl.fontId = item.id;
                        tl.fontPath = item.customPath;
                        LayerRenderer.measureTextLayerBounds(this, tl);
                        commitHistory();
                        redrawCanvasAndSync();
                    }
                    toast("Font added: " + item.name);
                });

        importProjectLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri == null) return;
                    ProjectManager.importFromUri(this, uri, new ProjectManager.ProjectLoadCallback() {
                        @Override
                        public void onLoaded(ProjectModel loaded) {
                            loadProjectModel(loaded);
                            toast("Project imported: " + loaded.name);
                        }

                        @Override
                        public void onError(String message) {
                            toast(message);
                        }
                    });
                });

        fontZipLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri == null) return;
                    toast("Importing font ZIP...");
                    new Thread(() -> {
                        int added = FontManager.importFontZip(this, uri);
                        runOnUiThread(() -> {
                            if (added > 0) {
                                toast(added + " fonts added to MY FONTS");
                                LayerModel sel = getSelectedLayer();
                                if (sel instanceof TextLayer) {
                                    com.design.nova.studio.tools.EditorToolActions
                                            .openFontPicker(this, (TextLayer) sel);
                                }
                            } else {
                                toast("No .ttf/.otf fonts found in this ZIP");
                            }
                        });
                    }).start();
                });

        stickerZipLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri == null) return;
                    toast("Importing sticker ZIP...");
                    new Thread(() -> {
                        int added = com.design.nova.studio.utils.StickerPackManager
                                .importStickerZip(this, uri);
                        runOnUiThread(() -> {
                            if (added > 0) {
                                toast(added + " stickers added");
                                openStickerPicker();
                            } else {
                                toast("No stickers found in this ZIP");
                            }
                        });
                    }).start();
                });

        exportProjectLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/zip"),
                uri -> {
                    if (uri == null) return;
                    ProjectManager.exportToUri(this, project, uri, new ProjectManager.SimpleCallback() {
                        @Override
                        public void onDone(String message) {
                            toast(message);
                        }

                        @Override
                        public void onError(String message) {
                            toast(message);
                        }
                    });
                });
    }

    private void configureLightWhiteSystemBars() {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(true);
        controller.setAppearanceLightNavigationBars(true);
    }

    private void bindViews() {
        topToolbarInclude = findViewById(R.id.topToolbarInclude);
        workspaceArea = findViewById(R.id.workspaceArea);
        bottomChrome = findViewById(R.id.bottomChrome);
        canvasMetaBar = findViewById(R.id.canvasMetaBar);
        canvasViewport = findViewById(R.id.canvasViewport);
        canvasCard = findViewById(R.id.canvasCard);
        canvasView = findViewById(R.id.canvasView);
        canvasEmptyHint = findViewById(R.id.canvasEmptyHint);
        if (canvasEmptyHint != null) canvasEmptyHint.setVisibility(View.GONE);
        View previewObjectBox = findViewById(R.id.previewObjectBox);
        if (previewObjectBox != null) previewObjectBox.setVisibility(View.GONE);
        objectToolbarContainer = findViewById(R.id.objectToolbarContainer);
        shapePropertiesInclude = findViewById(R.id.shapePropertiesInclude);
        btnExitFullscreen = findViewById(R.id.btnExitFullscreen);
        layersOverlayInclude = findViewById(R.id.layersOverlayInclude);

        txtCanvasDimensions = findViewById(R.id.txtCanvasDimensions);
        txtZoomBadge = findViewById(R.id.txtZoomBadge);
        btnTopUndo = findViewById(R.id.btnTopUndo);
        btnTopRedo = findViewById(R.id.btnTopRedo);
        btnTopZoom = findViewById(R.id.btnTopZoom);
        btnTopGrid = findViewById(R.id.btnTopGrid);
        pillTopLayers = findViewById(R.id.pillTopLayers);
        imgTopLayers = findViewById(R.id.imgTopLayers);
        txtLayersBadge = findViewById(R.id.txtLayersBadge);
        txtLayersCount = findViewById(R.id.txtLayersCount);
        layersEmptyState = findViewById(R.id.layersEmptyState);
        btnLayersMultiSelect = findViewById(R.id.btnLayersMultiSelect);
        btnLayersMerge = findViewById(R.id.btnLayersMerge);
        btnLayersGroup = findViewById(R.id.btnLayersGroup);
        imgActiveShapePreview = findViewById(R.id.imgActiveShapePreview);
        txtRadiusValue = findViewById(R.id.txtRadiusValue);
        seekShapeRadius = findViewById(R.id.seekShapeRadius);
        txtFillOpacityValue = findViewById(R.id.txtFillOpacityValue);
        seekShapeFillOpacity = findViewById(R.id.seekShapeFillOpacity);
        btnShapeNoFill = findViewById(R.id.btnShapeNoFill);
        btnShapePickFillColor = findViewById(R.id.btnShapePickFillColor);
        txtStrokeWidthValue = findViewById(R.id.txtStrokeWidthValue);
        seekShapeStrokeWidth = findViewById(R.id.seekShapeStrokeWidth);
        btnShapePickStrokeColor = findViewById(R.id.btnShapePickStrokeColor);
        btnStrokeSolid = findViewById(R.id.btnStrokeSolid);
        btnStrokeDash = findViewById(R.id.btnStrokeDash);
        btnStrokeDot = findViewById(R.id.btnStrokeDot);

        studioPanels = new View[]{
                findViewById(R.id.panelDesign),
                findViewById(R.id.panelText),
                findViewById(R.id.panelShapes),
                findViewById(R.id.panelImage),
                findViewById(R.id.panelEffects)
        };
        navPills = new FrameLayout[]{
                findViewById(R.id.navPillDesign),
                findViewById(R.id.navPillText),
                findViewById(R.id.navPillShapes),
                findViewById(R.id.navPillImage),
                findViewById(R.id.navPillEffects)
        };
        navIcons = new ImageView[]{
                findViewById(R.id.navIconDesign),
                findViewById(R.id.navIconText),
                findViewById(R.id.navIconShapes),
                findViewById(R.id.navIconImage),
                findViewById(R.id.navIconEffects)
        };
        navLabels = new TextView[]{
                findViewById(R.id.navLabelDesign),
                findViewById(R.id.navLabelText),
                findViewById(R.id.navLabelShapes),
                findViewById(R.id.navLabelImage),
                findViewById(R.id.navLabelEffects)
        };
        presetCards = new MaterialCardView[]{
                findViewById(R.id.presetBlank),
                findViewById(R.id.presetDefault),
                findViewById(R.id.presetMinimal),
                findViewById(R.id.presetEditorial),
                findViewById(R.id.presetMono),
                findViewById(R.id.presetPoster),
                findViewById(R.id.presetSocial)
        };
    }

    private void applyEdgeToEdgeInsets() {
        View root = findViewById(R.id.rootContainer);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            topToolbarInclude.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            bottomChrome.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            positionLayersDrawer(systemBars.top, systemBars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    private void positionLayersDrawer(int statusTop, int navBottom) {
        View sheet = findViewById(R.id.layersSheetCard);
        if (sheet == null) return;
        ViewGroup.LayoutParams rawLp = sheet.getLayoutParams();
        if (!(rawLp instanceof FrameLayout.LayoutParams)) return;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) rawLp;
        int toolbarH = topToolbarInclude != null && topToolbarInclude.getHeight() > 0
                ? topToolbarInclude.getHeight() : statusTop + dp(104);
        int bottomH = bottomChrome != null && bottomChrome.getHeight() > 0
                ? bottomChrome.getHeight() : navBottom + dp(148);
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int maxAvailable = Math.max(dp(220), screenH - toolbarH - bottomH - dp(20));
        lp.topMargin = toolbarH + dp(6);
        lp.bottomMargin = bottomH + dp(6);
        lp.rightMargin = dp(6);
        lp.height = Math.min(dp(360), maxAvailable);
        lp.gravity = Gravity.END | Gravity.TOP;
        sheet.setLayoutParams(lp);
    }

    private void setupBrushBar() {
        brushBar = new BrushBarController(this, new BrushBarController.Callback() {
            @Override
            public void onBrushChanged(String tool, int color, float size, float opacity) {
                canvasView.setBrushConfig(tool, color, size, opacity);
            }

            @Override
            public void onUndoStroke() {
                LayerModel sel = getSelectedLayer();
                if (canvasView.getMode() == EditorCanvasView.InteractionMode.DRAW && sel instanceof DrawingLayer) {
                    DrawingLayer dl = (DrawingLayer) sel;
                    if (!dl.strokes.isEmpty()) {
                        beginHistory();
                        dl.strokes.remove(dl.strokes.size() - 1);
                        commitHistory();
                        redrawCanvasAndSync();
                    }
                } else if (canvasView.getMode() == EditorCanvasView.InteractionMode.ERASER && sel instanceof ImageLayer) {
                    ImageLayer il = (ImageLayer) sel;
                    if (!il.eraserStrokes.isEmpty()) {
                        beginHistory();
                        il.eraserStrokes.remove(il.eraserStrokes.size() - 1);
                        commitHistory();
                        redrawCanvasAndSync();
                    }
                }
            }

            @Override
            public void onClearStrokes() {
                LayerModel sel = getSelectedLayer();
                if (canvasView.getMode() == EditorCanvasView.InteractionMode.DRAW && sel instanceof DrawingLayer) {
                    beginHistory();
                    ((DrawingLayer) sel).strokes.clear();
                    commitHistory();
                    redrawCanvasAndSync();
                } else if (canvasView.getMode() == EditorCanvasView.InteractionMode.ERASER && sel instanceof ImageLayer) {
                    beginHistory();
                    ((ImageLayer) sel).eraserStrokes.clear();
                    commitHistory();
                    redrawCanvasAndSync();
                }
            }

            @Override
            public void onDone() {
                canvasView.exitSpecialMode();
                brushBar.hide();
                syncUiState();
            }
        });
        bottomChrome.addView(brushBar.getView(), 1);
    }

    private void setupZoomBar() {
        zoomBar = new LinearLayout(this);
        zoomBar.setOrientation(LinearLayout.HORIZONTAL);
        zoomBar.setGravity(Gravity.CENTER_VERTICAL);
        zoomBar.setPadding(dp(12), dp(8), dp(12), dp(8));
        zoomBar.setVisibility(View.GONE);

        btnZoomMinus = makeZoomChip("−", false);
        btnZoomMinus.setOnClickListener(v -> canvasView.setZoom(canvasView.getZoom() * 0.8f));
        updateZoomMinusState(canvasView.getZoom());

        txtZoomBarPct = new TextView(this);
        txtZoomBarPct.setText("100%");
        txtZoomBarPct.setTextSize(12.5f);
        txtZoomBarPct.setTypeface(null, Typeface.BOLD);
        txtZoomBarPct.setGravity(Gravity.CENTER);
        txtZoomBarPct.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        txtZoomBarPct.setPadding(dp(10), 0, dp(10), 0);

        TextView btnPlus = makeZoomChip("+", false);
        btnPlus.setOnClickListener(v -> canvasView.setZoom(canvasView.getZoom() * 1.25f));

        btnZoomFit = makeZoomChip("100%", false);
        btnZoomFit.setOnClickListener(v -> canvasView.resetZoomAndPan());

        View spacer = new View(this);

        btnZoomDone = makeZoomChip("Done", true);
        btnZoomDone.setOnClickListener(v -> toggleZoomMode(false));

        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(dp(40), dp(36));
        btnLp.rightMargin = dp(6);
        zoomBar.addView(btnZoomMinus, btnLp);
        zoomBar.addView(txtZoomBarPct, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams plusLp = new LinearLayout.LayoutParams(dp(40), dp(36));
        plusLp.leftMargin = dp(6);
        plusLp.rightMargin = dp(8);
        zoomBar.addView(btnPlus, plusLp);
        LinearLayout.LayoutParams fitLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        fitLp.rightMargin = dp(6);
        zoomBar.addView(btnZoomFit, fitLp);
        zoomBar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
        zoomBar.addView(btnZoomDone, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));

        bottomChrome.addView(zoomBar, 1);
    }

    private TextView makeZoomChip(String label, boolean accentStyle) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(12.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(dp(12), 0, dp(12), 0);
        if (accentStyle) {
            tv.setBackground(AppThemeManager.createRoundedPill(
                    currentTheme.accentSoft, currentTheme.accent, dp(10), 0));
            tv.setTextColor(currentTheme.accent);
        } else {
            tv.setBackground(AppThemeManager.createRoundedPill(
                    0xFFF3F5F8, 0xFFE5E8EE, dp(10), dp(1)));
            tv.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        }
        return tv;
    }

    private void toggleZoomMode(boolean enable) {
        isZoomMode = enable;
        canvasView.setZoomMode(enable);
        if (enable) {
            brushBar.hide();
            setShapePropertiesOpen(false);
            txtZoomBarPct.setText(Math.round(canvasView.getZoom() * 100f) + "%");
            zoomBar.setVisibility(View.VISIBLE);
            toast("Zoom ON — pinch to zoom or drag to pan");
        } else {
            zoomBar.setVisibility(View.GONE);
        }
        styleZoomButton(enable);
        syncUiState();
    }

    private void updateZoomMinusState(float zoomFactor) {
        if (btnZoomMinus == null) return;
        boolean canZoomOut = zoomFactor > 1.001f;
        btnZoomMinus.setEnabled(canZoomOut);
        btnZoomMinus.setAlpha(canZoomOut ? 1.0f : 0.4f);
    }

    private void styleZoomButton(boolean active) {
        int pillBg = currentTheme.id.equals("classic") ? 0xFFF3F5F8 : currentTheme.surfaceWorkspace;
        if (active) {
            btnTopZoom.setColorFilter(currentTheme.accent);
            btnTopZoom.setBackground(AppThemeManager.createRoundedPill(
                    currentTheme.accentSoft, currentTheme.accent, dp(10), 0));
        } else {
            btnTopZoom.setColorFilter(ContextCompat.getColor(this, R.color.text_primary));
            btnTopZoom.setBackground(AppThemeManager.createRoundedPill(
                    pillBg, currentTheme.divider, dp(10), dp(1)));
        }
    }

    private void setupTopToolbar() {
        findViewById(R.id.btnTopAdd).setOnClickListener(this::showAddMenu);
        findViewById(R.id.btnTopSave).setOnClickListener(this::showSaveMenu);
        findViewById(R.id.btnTopShare).setOnClickListener(v -> openExportDialog(true));
        findViewById(R.id.btnTopMore).setOnClickListener(this::showMoreMenu);

        btnTopUndo.setOnClickListener(v -> performUndo());
        btnTopRedo.setOnClickListener(v -> performRedo());
        btnTopZoom.setOnClickListener(v -> toggleZoomMode(!isZoomMode));
        txtZoomBadge.setOnClickListener(v -> showZoomMenu());

        btnTopGrid.setOnClickListener(v -> {
            boolean next = !canvasView.isShowGrid();
            canvasView.setShowGrid(next);
            styleGridButton(next);
        });
        btnTopGrid.setOnLongClickListener(v -> {
            StudioFeatureDialogs.showGridDialog(this, canvasView.isShowGrid(),
                    canvasView.getGridDivisions(), canvasView.isSnapEnabled(),
                    (show, divs, snap) -> {
                        canvasView.setShowGrid(show);
                        canvasView.setGridDivisions(divs);
                        canvasView.setSnapEnabled(snap);
                        PrefsStore.setGridDivisions(this, divs);
                        PrefsStore.setSnapEnabled(this, snap);
                        styleGridButton(show);
                    });
            return true;
        });

        findViewById(R.id.btnTopLayersContainer).setOnClickListener(v -> toggleLayersPanel(true));
        findViewById(R.id.pillDimensions).setOnClickListener(v -> openCanvasSizeDialog());
        btnExitFullscreen.setOnClickListener(v -> setFullscreen(false));
    }

    private void styleGridButton(boolean active) {
        int pillBg = currentTheme.id.equals("classic") ? 0xFFF3F5F8 : currentTheme.surfaceWorkspace;
        if (active) {
            btnTopGrid.setColorFilter(currentTheme.accent);
            btnTopGrid.setBackground(AppThemeManager.createRoundedPill(
                    currentTheme.accentSoft, currentTheme.accent, dp(10), 0));
        } else {
            btnTopGrid.setColorFilter(ContextCompat.getColor(this, R.color.text_primary));
            btnTopGrid.setBackground(AppThemeManager.createRoundedPill(
                    pillBg, currentTheme.divider, dp(10), dp(1)));
        }
    }

    private void setupCanvasViewport() {
        canvasViewport.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> fitCanvasToViewport());
        canvasView.setListener(new EditorCanvasView.CanvasListener() {
            @Override
            public void onSelectionChanged(@Nullable LayerModel selected) {
                syncUiState();
                if (selected instanceof TextLayer && activeTab == TAB_DESIGN) {
                    selectTab(TAB_TEXT);
                } else if (selected instanceof ShapeLayer && activeTab == TAB_DESIGN) {
                    selectTab(TAB_SHAPES);
                } else if (selected instanceof ImageLayer && activeTab == TAB_DESIGN) {
                    selectTab(TAB_IMAGE);
                }
            }

            @Override
            public void onLayerDoubleTapped(@NonNull LayerModel layer) {
                if (layer instanceof TextLayer) {
                    editTextContent((TextLayer) layer);
                } else if (layer instanceof ImageLayer) {
                    EditorToolActions.openImageCrop(MainActivity.this, (ImageLayer) layer);
                }
            }

            @Override
            public void onTransformStarted() {
                beginHistory();
            }

            @Override
            public void onTransformFinished() {
                commitHistory();
                scheduleAutosave();
                syncUiState();
            }

            @Override
            public void onZoomChanged(float zoomFactor) {
                String pct = Math.round(zoomFactor * 100f) + "%";
                txtZoomBadge.setText(pct);
                if (txtZoomBarPct != null) txtZoomBarPct.setText(pct);
                updateZoomMinusState(zoomFactor);
            }

            @Override
            public void onStrokeFinished(@NonNull DrawStroke stroke) {
                canvasView.invalidate();
            }
        });
    }

    private void fitCanvasToViewport() {
        int availableW = canvasViewport.getWidth();
        int availableH = canvasViewport.getHeight();
        if (availableW <= 0 || availableH <= 0) return;
        float ratio = project.canvasWidth / (float) Math.max(1, project.canvasHeight);
        int targetW = availableW;
        int targetH = Math.round(targetW / ratio);
        if (targetH > availableH) {
            targetH = availableH;
            targetW = Math.round(targetH * ratio);
        }
        ViewGroup.LayoutParams params = canvasCard.getLayoutParams();
        if (params.width != targetW || params.height != targetH) {
            params.width = targetW;
            params.height = targetH;
            canvasCard.setLayoutParams(params);
        }
    }

    private void setupBottomNavigation() {
        findViewById(R.id.navTabDesign).setOnClickListener(v -> selectTab(TAB_DESIGN));
        findViewById(R.id.navTabText).setOnClickListener(v -> selectTab(TAB_TEXT));
        findViewById(R.id.navTabShapes).setOnClickListener(v -> selectTab(TAB_SHAPES));
        findViewById(R.id.navTabImage).setOnClickListener(v -> selectTab(TAB_IMAGE));
        findViewById(R.id.navTabEffects).setOnClickListener(v -> selectTab(TAB_EFFECTS));
    }

    private void selectTab(int tabIndex) {
        activeTab = tabIndex;
        for (int i = 0; i < studioPanels.length; i++) {
            boolean selected = (i == tabIndex);
            studioPanels[i].setVisibility(selected ? View.VISIBLE : View.GONE);
            if (selected) {
                navPills[i].setBackground(AppThemeManager.createRoundedPill(
                        currentTheme.accentSoft, currentTheme.accent, dp(16), 0));
            } else {
                navPills[i].setBackgroundColor(Color.TRANSPARENT);
            }
            int tint = selected ? currentTheme.accent
                    : ContextCompat.getColor(this, R.color.text_secondary);
            navIcons[i].setColorFilter(tint);
            navLabels[i].setTextColor(tint);
            navLabels[i].setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
        }
        if (tabIndex != TAB_SHAPES && isShapePropsOpen) {
            setShapePropertiesOpen(false);
        }
    }

    private void setupStudioPanels() {
        // ---- DESIGN / PRESETS ----
        findViewById(R.id.presetMyProjects).setOnClickListener(v -> openMyProjects());
        for (int i = 0; i < presetCards.length; i++) {
            final int idx = i;
            presetCards[i].setOnClickListener(v -> applyDesignPreset(idx));
        }

        // ---- TEXT STUDIO ----
        findViewById(R.id.toolTextEdit).setOnClickListener(v -> {
            TextLayer tl = ensureTextLayer();
            editTextContent(tl);
        });
        findViewById(R.id.toolTextFont).setOnClickListener(v ->
                EditorToolActions.openFontPicker(this, ensureTextLayer()));
        findViewById(R.id.toolTextSize).setOnClickListener(v -> {
            TextLayer tl = ensureTextLayer();
            String before = project.toJsonString();
            beginHistory();
            StudioFeatureDialogs.showSlidersDialog(this, "Text Size", false, true, null, null,
                    Collections.singletonList(new SliderSpec("Size", 16, 260, Math.round(tl.fontSize), " px", val -> {
                        tl.fontSize = val;
                        LayerRenderer.measureTextLayerBounds(this, tl);
                        redrawCanvasAndSync();
                    })),
                    null, this::commitHistory, () -> cancelHistoryAndRestore(before));
        });
        findViewById(R.id.toolTextColor).setOnClickListener(v -> {
            TextLayer tl = ensureTextLayer();
            ColorPickerDialog.show(this, "Text Color", tl.color, true, spec -> {
                beginHistory();
                tl.color = spec;
                tl.textureId = "";
                tl.texturePath = "";
                commitHistory();
                redrawCanvasAndSync();
            });
        });
        findViewById(R.id.toolTextBgColor).setOnClickListener(v ->
                EditorToolActions.openTextBg(this, ensureTextLayer()));
        findViewById(R.id.toolTextPadding).setOnClickListener(v ->
                EditorToolActions.openTextPadding(this, ensureTextLayer()));
        findViewById(R.id.toolTextTexture).setOnClickListener(v ->
                EditorToolActions.openTexturePicker(this, ensureTextLayer()));
        findViewById(R.id.toolTextOpacity).setOnClickListener(v ->
                EditorToolActions.openOpacity(this, ensureTextLayer()));
        findViewById(R.id.toolTextShadow).setOnClickListener(v ->
                EditorToolActions.openShadow(this, ensureTextLayer(), false));
        findViewById(R.id.toolTextInnerShadow).setOnClickListener(v ->
                EditorToolActions.openShadow(this, ensureTextLayer(), true));
        findViewById(R.id.toolTextStroke).setOnClickListener(v ->
                EditorToolActions.openStroke(this, ensureTextLayer()));
        findViewById(R.id.toolTextEmboss).setOnClickListener(v ->
                EditorToolActions.openEmboss(this, ensureTextLayer()));
        findViewById(R.id.toolTextAlign).setOnClickListener(v ->
                EditorToolActions.editTextAlignment(this, ensureTextLayer()));
        findViewById(R.id.toolTextRelPos).setOnClickListener(v ->
                EditorToolActions.openQuickPosition(this, getSelectedLayer(),
                        currentTheme.accent, currentTheme.accentSoft));
        findViewById(R.id.toolTextStyle).setOnClickListener(v ->
                EditorToolActions.editTextStyle(this, ensureTextLayer()));
        findViewById(R.id.toolTextCurve).setOnClickListener(v -> {
            TextLayer tl = ensureTextLayer();
            String before = project.toJsonString();
            beginHistory();
            StudioFeatureDialogs.showSlidersDialog(this, "Curved Text (Bending)", false, true, null, null,
                    Collections.singletonList(new SliderSpec("Bending", -100, 100, Math.round(tl.curveStrength), "°", val -> {
                        tl.curveStrength = val;
                        LayerRenderer.measureTextLayerBounds(this, tl);
                        redrawCanvasAndSync();
                    })),
                    null, this::commitHistory, () -> cancelHistoryAndRestore(before));
        });
        findViewById(R.id.toolTextSpacing).setOnClickListener(v -> {
            TextLayer tl = ensureTextLayer();
            String before = project.toJsonString();
            beginHistory();
            StudioFeatureDialogs.showSlidersDialog(this, "Letter Spacing", false, true, null, null,
                    Collections.singletonList(new SliderSpec("Spacing", -10, 60, Math.round(tl.letterSpacing * 100f), "%", val -> {
                        tl.letterSpacing = val / 100f;
                        LayerRenderer.measureTextLayerBounds(this, tl);
                        redrawCanvasAndSync();
                    })),
                    null, this::commitHistory, () -> cancelHistoryAndRestore(before));
        });
        findViewById(R.id.toolTextLineSpacing).setOnClickListener(v -> {
            TextLayer tl = ensureTextLayer();
            String before = project.toJsonString();
            beginHistory();
            StudioFeatureDialogs.showSlidersDialog(this, "Line Spacing", false, true, null, null,
                    Collections.singletonList(new SliderSpec("Line Height", 80, 240, Math.round(tl.lineSpacing * 100f), "%", val -> {
                        tl.lineSpacing = val / 100f;
                        LayerRenderer.measureTextLayerBounds(this, tl);
                        redrawCanvasAndSync();
                    })),
                    null, this::commitHistory, () -> cancelHistoryAndRestore(before));
        });
        findViewById(R.id.toolTextMask).setOnClickListener(v -> {
            TextLayer tl = ensureTextLayer();
            StudioFeatureDialogs.showMaskDialog(this, tl.maskType, false, (mask, inv) -> {
                beginHistory();
                tl.maskType = mask;
                commitHistory();
                redrawCanvasAndSync();
            });
        });
        findViewById(R.id.toolTextPerspective).setOnClickListener(v ->
                EditorToolActions.openPerspective(this, ensureTextLayer()));
        findViewById(R.id.toolText3dRotate).setOnClickListener(v ->
                EditorToolActions.open3dRotate(this, ensureTextLayer()));
        findViewById(R.id.toolText3d).setOnClickListener(v ->
                EditorToolActions.open3dDepth(this, ensureTextLayer()));
        findViewById(R.id.toolTextReflection).setOnClickListener(v ->
                EditorToolActions.openReflection(this, ensureTextLayer()));

        // ---- SHAPES STUDIO ----
        View toolShapeEdit = findViewById(R.id.toolShapeEdit);
        if (toolShapeEdit != null) {
            toolShapeEdit.setOnClickListener(v -> {
                ShapeLayer sl = ensureShapeLayer();
                if (sl.locked) {
                    toast("Layer is locked — unlock or Copy to edit");
                    return;
                }
                syncShapePropertiesUi(sl);
                setShapePropertiesOpen(true);
            });
        }
        findViewById(R.id.toolShapePicker).setOnClickListener(v -> openShapePickerDialog());
        findViewById(R.id.toolShapeRadius).setOnClickListener(v -> {
            ShapeLayer sl = ensureShapeLayer();
            if (sl.locked) {
                toast("Layer is locked — unlock or Copy to edit");
                return;
            }
            syncShapePropertiesUi(sl);
            setShapePropertiesOpen(true);
        });
        findViewById(R.id.toolShapeStickers).setOnClickListener(v -> openStickerPicker());
        findViewById(R.id.toolShapeDraw).setOnClickListener(v -> startDrawMode());
        findViewById(R.id.toolShapeBezier).setOnClickListener(v -> startDrawMode());
        findViewById(R.id.toolShapeArrow).setOnClickListener(v -> addShapeLayer("arrow_right", "Arrow", R.drawable.shape_arrow_right));
        findViewById(R.id.toolShapeColor).setOnClickListener(v -> {
            ShapeLayer sl = ensureShapeLayer();
            ColorPickerDialog.show(this, "Shape Fill", sl.fillColor, true, spec -> {
                beginHistory();
                sl.fillColor = spec;
                sl.textureId = "";
                sl.texturePath = "";
                commitHistory();
                redrawCanvasAndSync();
            });
        });
        findViewById(R.id.toolShapeOpacity).setOnClickListener(v ->
                EditorToolActions.openOpacity(this, ensureShapeLayer()));
        findViewById(R.id.toolShapeStroke).setOnClickListener(v ->
                EditorToolActions.openStroke(this, ensureShapeLayer()));
        findViewById(R.id.toolShapeShadow).setOnClickListener(v ->
                EditorToolActions.openShadow(this, ensureShapeLayer(), false));
        findViewById(R.id.toolShapeInnerShadow).setOnClickListener(v ->
                EditorToolActions.openShadow(this, ensureShapeLayer(), true));
        findViewById(R.id.toolShapeEmboss).setOnClickListener(v ->
                EditorToolActions.openEmboss(this, ensureShapeLayer()));
        findViewById(R.id.toolShapePerspective).setOnClickListener(v ->
                EditorToolActions.openPerspective(this, ensureShapeLayer()));
        findViewById(R.id.toolShape3d).setOnClickListener(v ->
                EditorToolActions.open3dDepth(this, ensureShapeLayer()));

        // ---- IMAGE STUDIO ----
        findViewById(R.id.toolImgImport).setOnClickListener(v -> launchPhotoPicker(PICK_IMAGE_LAYER));
        setupOnlineImportTile();
        findViewById(R.id.toolImgCrop).setOnClickListener(v -> {
            ImageLayer il = requireSelectedImage();
            if (il != null) EditorToolActions.openImageCrop(this, il);
        });
        findViewById(R.id.toolImgRotate).setOnClickListener(v -> {
            LayerModel sel = getSelectedLayer();
            if (sel == null) { toast("Select an image first"); return; }
            String before = project.toJsonString();
            beginHistory();
            StudioFeatureDialogs.showSlidersDialog(this, "Rotate Layer", false, true, null, null,
                    Collections.singletonList(new SliderSpec("Angle", -180, 180, Math.round(sel.rotation), "°", val -> {
                        sel.rotation = val;
                        redrawCanvasAndSync();
                    })),
                    null, this::commitHistory, () -> cancelHistoryAndRestore(before));
        });
        findViewById(R.id.toolImgResize).setOnClickListener(v -> {
            LayerModel sel = getSelectedLayer();
            if (sel == null) { toast("Select an object first"); return; }
            EditorToolActions.openQuickPosition(this, sel, currentTheme.accent, currentTheme.accentSoft);
        });
        findViewById(R.id.toolImgRelativeSize).setOnClickListener(v -> {
            LayerModel sel = getSelectedLayer();
            if (sel == null) { toast("Select an image or object first"); return; }
            String before = project.toJsonString();
            beginHistory();
            RelativeSizeDialog.show(
                    this, sel, project.canvasWidth, project.canvasHeight,
                    this::redrawCanvasAndSync,
                    this::commitHistory,
                    () -> cancelHistoryAndRestore(before)
            );
        });
        findViewById(R.id.toolImgOpacity).setOnClickListener(v -> {
            LayerModel sel = getSelectedLayer();
            if (sel != null) EditorToolActions.openOpacity(this, sel);
            else toast("Select an image first");
        });
        findViewById(R.id.toolImgFilters).setOnClickListener(v -> {
            ImageLayer il = requireSelectedImage();
            if (il == null) return;
            String before = project.toJsonString();
            beginHistory();
            StudioFeatureDialogs.showFilterStudio(
                    this, il.adjustments,
                    this::redrawCanvasAndSync,
                    this::commitHistory,
                    () -> cancelHistoryAndRestore(before)
            );
        });
        findViewById(R.id.toolImgStroke).setOnClickListener(v -> {
            ImageLayer il = requireSelectedImage();
            if (il != null) EditorToolActions.openStroke(this, il);
        });
        findViewById(R.id.toolImgShadow).setOnClickListener(v -> {
            ImageLayer il = requireSelectedImage();
            if (il != null) EditorToolActions.openShadow(this, il, false);
        });
        findViewById(R.id.toolImgEraser).setOnClickListener(v -> {
            ImageLayer il = requireSelectedImage();
            if (il != null) enterEraserMode(il);
        });
        findViewById(R.id.toolImgEraseColor).setOnClickListener(v -> {
            LayerModel sel = getSelectedLayer();
            if (sel instanceof ImageLayer) {
                EditorToolActions.openEraseColor(this, (ImageLayer) sel);
            } else if (sel instanceof GroupLayer) {
                StudioFeatureDialogs.showConfirmDialog(this, "Remove BG",
                        "Convert this group into one merged layer so you can pick and remove any color with the pen?",
                        "Continue",
                        () -> {
                            ImageLayer merged = mergeLayersListAndReturn(Collections.singletonList(sel));
                            if (merged != null) {
                                EditorToolActions.openEraseColor(this, merged);
                            }
                        });
            } else {
                toast("Select a photo or merged layer to use Remove BG");
            }
        });
        findViewById(R.id.toolImgMask).setOnClickListener(v -> {
            ImageLayer il = requireSelectedImage();
            if (il == null) return;
            StudioFeatureDialogs.showMaskDialog(this, il.adjustments.maskType, il.adjustments.maskInvert,
                    (mask, inv) -> {
                        beginHistory();
                        il.adjustments.maskType = mask;
                        il.adjustments.maskInvert = inv;
                        commitHistory();
                        redrawCanvasAndSync();
                    });
        });
        findViewById(R.id.toolImgPerspective).setOnClickListener(v -> {
            ImageLayer il = requireSelectedImage();
            if (il != null) EditorToolActions.openPerspective(this, il);
        });

        // ---- EFFECTS STUDIO (Global Canvas) ----
        findViewById(R.id.toolFxRotate).setOnClickListener(v ->
                EditorToolActions.openGlobalEffectSlider(this, "Canvas Rotate", "rotate"));
        findViewById(R.id.toolFxVignette).setOnClickListener(v ->
                EditorToolActions.openGlobalEffectSlider(this, "Vignette", "vignette"));
        findViewById(R.id.toolFxNoise).setOnClickListener(v ->
                EditorToolActions.openGlobalEffectSlider(this, "Film Noise", "noise"));
        findViewById(R.id.toolFxStripes).setOnClickListener(v ->
                EditorToolActions.openGlobalEffectSlider(this, "Stripes", "stripes"));
        findViewById(R.id.toolFxBrightness).setOnClickListener(v ->
                EditorToolActions.openGlobalEffectSlider(this, "Brightness", "brightness"));
        findViewById(R.id.toolFxContrast).setOnClickListener(v ->
                EditorToolActions.openGlobalEffectSlider(this, "Contrast", "contrast"));
        findViewById(R.id.toolFxHue).setOnClickListener(v ->
                EditorToolActions.openGlobalEffectSlider(this, "Hue Shift", "hue"));
        findViewById(R.id.toolFxSaturation).setOnClickListener(v ->
                EditorToolActions.openGlobalEffectSlider(this, "Saturation", "saturation"));
        findViewById(R.id.toolFxTransparent).setOnClickListener(v -> openBackgroundDialog());
        findViewById(R.id.toolFxImageSize).setOnClickListener(v -> openCanvasSizeDialog());
    }

    private void applyDesignPreset(int idx) {
        for (int i = 0; i < presetCards.length; i++) {
            presetCards[i].setStrokeColor(ContextCompat.getColor(
                    this, i == idx ? R.color.accent_primary : R.color.divider_hairline));
            presetCards[i].setStrokeWidth(dp(i == idx ? 2 : 1));
        }
        beginHistory();
        project.isThemeDefaultBg = false;
        int newW = 1080;
        int newH = 1080;
        switch (idx) {
            case 0: // Blank — keeps default 1080×1080 size
                newW = 1080;
                newH = 1080;
                project.backgroundType = ProjectModel.BG_GRADIENT;
                project.bgColor = ColorSpec.radial(currentTheme.canvasBgCenter, currentTheme.canvasBgEdge);
                project.isThemeDefaultBg = true;
                break;
            case 1: // Default Sage — Portrait 4:5
                newW = 1080;
                newH = 1350;
                project.backgroundType = ProjectModel.BG_GRADIENT;
                project.bgColor = ColorSpec.radial(0xFFA7B89A, 0xFF667C5B);
                break;
            case 2: // Minimal / Clean — Landscape 16:9
                newW = 1280;
                newH = 720;
                project.backgroundType = ProjectModel.BG_SOLID;
                project.bgColor = ColorSpec.solid(0xFFF1ECE3);
                break;
            case 3: // Editorial / THIN — Very Tall Story 9:16
                newW = 1080;
                newH = 1920;
                project.backgroundType = ProjectModel.BG_GRADIENT;
                project.bgColor = ColorSpec.linear(0xFF1E2430, 0xFF0F172A, 135f);
                break;
            case 4: // Monochrome / BOLD — Short Wide Banner 3:1
                newW = 1500;
                newH = 500;
                project.backgroundType = ProjectModel.BG_GRADIENT;
                project.bgColor = ColorSpec.linear(0xFF1A2854, 0xFF2F5AF6, 45f);
                break;
            case 5: // Poster Crimson — Tall Vertical A4
                newW = 1414;
                newH = 2000;
                project.backgroundType = ProjectModel.BG_GRADIENT;
                project.bgColor = ColorSpec.linear(0xFF8F1D2C, 0xFF3F0D15, 135f);
                break;
            case 6: // Social Rose Mist — Short Wide Cover
                newW = 1640;
                newH = 624;
                project.backgroundType = ProjectModel.BG_GRADIENT;
                project.bgColor = ColorSpec.linear(0xFFFCE7F3, 0xFFE0E7FF, 120f);
                break;
        }
        project.canvasWidth = newW;
        project.canvasHeight = newH;
        commitHistory();
        txtCanvasDimensions.setText(newW + " × " + newH + " px");
        fitCanvasToViewport();
        canvasView.resetZoomAndPan();
        redrawCanvasAndSync();
    }

    private void setupObjectToolbar() {
        findViewById(R.id.btnObjEdit).setOnClickListener(v -> {
            LayerModel l = getSelectedLayer();
            if (l instanceof TextLayer) editTextContent((TextLayer) l);
            else if (l instanceof ShapeLayer) {
                ShapeLayer sl = (ShapeLayer) l;
                if (sl.locked) {
                    toast("Layer is locked — unlock or Copy to edit");
                } else {
                    syncShapePropertiesUi(sl);
                    setShapePropertiesOpen(true);
                }
            }
            else if (l instanceof ImageLayer) EditorToolActions.openImageCrop(this, (ImageLayer) l);
            else if (l instanceof DrawingLayer) {
                canvasView.enterDrawMode((DrawingLayer) l);
                brushBar.show(false);
            }
        });
        findViewById(R.id.btnObjDelete).setOnClickListener(v -> deleteLayerWithGuard(getSelectedLayer()));
        findViewById(R.id.btnObjCopy).setOnClickListener(v -> duplicateSelectedLayer());
        findViewById(R.id.btnObjFront).setOnClickListener(v -> moveSelectedToEdge(true));
        findViewById(R.id.btnObjBack).setOnClickListener(v -> moveSelectedToEdge(false));
        findViewById(R.id.btnObjPosition).setOnClickListener(v -> {
            LayerModel l = getSelectedLayer();
            if (l == null) return;
            EditorToolActions.openQuickPosition(this, l, currentTheme.accent, currentTheme.accentSoft);
        });
    }

    private void setupShapePropertiesPanel() {
        findViewById(R.id.btnOpenShapePickerFromProps).setOnClickListener(v -> openShapePickerDialog());
        findViewById(R.id.btnShapePropsCancel).setOnClickListener(v -> {
            if (shapePropsBeforeJson != null) {
                cancelHistoryAndRestore(shapePropsBeforeJson);
                shapePropsBeforeJson = null;
            }
            setShapePropertiesOpen(false);
        });
        findViewById(R.id.btnShapePropsApply).setOnClickListener(v -> {
            shapePropsBeforeJson = null;
            commitHistory();
            setShapePropertiesOpen(false);
        });

        seekShapeRadius.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                txtRadiusValue.setText(getString(R.string.shape_props_radius, progress));
                LayerModel sel = getSelectedLayer();
                if (fromUser && sel instanceof ShapeLayer) {
                    ((ShapeLayer) sel).cornerRadiusPct = progress;
                    canvasView.invalidate();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        findViewById(R.id.btnRadiusMinus).setOnClickListener(v -> {
            int next = Math.max(0, seekShapeRadius.getProgress() - 5);
            seekShapeRadius.setProgress(next);
            LayerModel sel = getSelectedLayer();
            if (sel instanceof ShapeLayer) {
                ((ShapeLayer) sel).cornerRadiusPct = next;
                canvasView.invalidate();
            }
        });
        findViewById(R.id.btnRadiusPlus).setOnClickListener(v -> {
            int next = Math.min(100, seekShapeRadius.getProgress() + 5);
            seekShapeRadius.setProgress(next);
            LayerModel sel = getSelectedLayer();
            if (sel instanceof ShapeLayer) {
                ((ShapeLayer) sel).cornerRadiusPct = next;
                canvasView.invalidate();
            }
        });

        bindShapeFillSwatch(R.id.swatchShapeWhite, Color.WHITE);
        bindShapeFillSwatch(R.id.swatchShapeBlack, Color.BLACK);
        bindShapeFillSwatch(R.id.swatchShapeInk, 0xFF181C24);
        bindShapeFillSwatch(R.id.swatchShapeDeepNavy, 0xFF0F2C59);
        bindShapeFillSwatch(R.id.swatchShapeCobalt, 0xFF2563EB);
        bindShapeFillSwatch(R.id.swatchShapeDeepRed, 0xFF7F1D1D);
        bindShapeFillSwatch(R.id.swatchShapeRose, 0xFFE11D48);
        bindShapeFillSwatch(R.id.swatchShapeDeepGreen, 0xFF064E3B);
        bindShapeFillSwatch(R.id.swatchShapeTeal, 0xFF0D9488);
        bindShapeFillSwatch(R.id.swatchShapeDeepPurple, 0xFF4C1D95);
        bindShapeFillSwatch(R.id.swatchShapeAmber, 0xFFD97706);

        bindShapeStrokeSwatch(R.id.swatchStrokeBlack, Color.BLACK);
        bindShapeStrokeSwatch(R.id.swatchStrokeWhite, Color.WHITE);
        bindShapeStrokeSwatch(R.id.swatchStrokeNavy, 0xFF0F2C59);
        bindShapeStrokeSwatch(R.id.swatchStrokeRed, 0xFF991B1B);
        bindShapeStrokeSwatch(R.id.swatchStrokeGreen, 0xFF065F46);
        bindShapeStrokeSwatch(R.id.swatchStrokeGold, 0xFFB45309);

        View btnFillMinus = findViewById(R.id.btnFillOpacityMinus);
        if (btnFillMinus != null) btnFillMinus.setOnClickListener(v -> stepShapeFillOpacity(-5));
        View btnFillPlus = findViewById(R.id.btnFillOpacityPlus);
        if (btnFillPlus != null) btnFillPlus.setOnClickListener(v -> stepShapeFillOpacity(5));
        View btnStrokeMinus = findViewById(R.id.btnStrokeWidthMinus);
        if (btnStrokeMinus != null) btnStrokeMinus.setOnClickListener(v -> stepShapeStrokeWidth(-1));
        View btnStrokePlus = findViewById(R.id.btnStrokeWidthPlus);
        if (btnStrokePlus != null) btnStrokePlus.setOnClickListener(v -> stepShapeStrokeWidth(1));

        // Independent Fill Opacity (0% = completely hollow/outline-only shape)
        seekShapeFillOpacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                txtFillOpacityValue.setText("Fill: " + progress + "%");
                LayerModel sel = getSelectedLayer();
                if (fromUser && sel instanceof ShapeLayer) {
                    ShapeLayer sl = (ShapeLayer) sel;
                    sl.fillOpacity = progress / 100f;
                    sl.transparentFill = (progress == 0);
                    canvasView.invalidate();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        btnShapeNoFill.setOnClickListener(v -> {
            LayerModel sel = getSelectedLayer();
            if (sel instanceof ShapeLayer) {
                ShapeLayer sl = (ShapeLayer) sel;
                sl.fillOpacity = 0f;
                sl.transparentFill = true;
                if (sl.stroke.width < 1f) {
                    sl.stroke.width = 6f;
                    sl.stroke.enabled = true;
                }
                syncShapePropertiesUi(sl);
                canvasView.invalidate();
            }
        });

        btnShapePickFillColor.setOnClickListener(v -> {
            LayerModel sel = getSelectedLayer();
            if (sel instanceof ShapeLayer) {
                ShapeLayer sl = (ShapeLayer) sel;
                ColorPickerDialog.show(this, "Shape Fill Color", sl.fillColor, true, spec -> {
                    sl.fillColor = spec;
                    sl.textureId = "";
                    sl.texturePath = "";
                    syncShapePropertiesUi(sl);
                    canvasView.invalidate();
                });
            }
        });

        // Independent Stroke Width + Color + Style
        seekShapeStrokeWidth.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                txtStrokeWidthValue.setText("Stroke: " + progress + "px");
                LayerModel sel = getSelectedLayer();
                if (fromUser && sel instanceof ShapeLayer) {
                    ShapeLayer sl = (ShapeLayer) sel;
                    sl.stroke.width = progress;
                    sl.stroke.enabled = progress > 0;
                    canvasView.invalidate();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        btnShapePickStrokeColor.setOnClickListener(v -> {
            LayerModel sel = getSelectedLayer();
            if (sel instanceof ShapeLayer) {
                ShapeLayer sl = (ShapeLayer) sel;
                ColorPickerDialog.show(this, "Shape Stroke Color", ColorSpec.solid(sl.stroke.color), false, spec -> {
                    sl.stroke.color = spec.solidColor;
                    sl.stroke.enabled = true;
                    if (sl.stroke.width < 1f) {
                        sl.stroke.width = 4f;
                    }
                    syncShapePropertiesUi(sl);
                    canvasView.invalidate();
                });
            }
        });

        btnStrokeSolid.setOnClickListener(v -> applyShapeStrokeStyle(StrokeConfig.STYLE_SOLID));
        btnStrokeDash.setOnClickListener(v -> applyShapeStrokeStyle(StrokeConfig.STYLE_DASHED));
        btnStrokeDot.setOnClickListener(v -> applyShapeStrokeStyle(StrokeConfig.STYLE_DOTTED));
    }

    private void applyShapeStrokeStyle(int dashStyle) {
        LayerModel sel = getSelectedLayer();
        if (sel instanceof ShapeLayer) {
            ShapeLayer sl = (ShapeLayer) sel;
            sl.stroke.dashStyle = dashStyle;
            if (sl.stroke.width < 1f) {
                sl.stroke.width = 4f;
                seekShapeStrokeWidth.setProgress(4);
            }
            sl.stroke.enabled = true;
            styleStrokeStyleChips(dashStyle);
            canvasView.invalidate();
        }
    }

    private void styleStrokeStyleChips(int activeStyle) {
        TextView[] chips = {btnStrokeSolid, btnStrokeDash, btnStrokeDot};
        int[] styles = {StrokeConfig.STYLE_SOLID, StrokeConfig.STYLE_DASHED, StrokeConfig.STYLE_DOTTED};
        for (int i = 0; i < chips.length; i++) {
            boolean active = (styles[i] == activeStyle);
            chips[i].setBackground(AppThemeManager.createRoundedPill(
                    active ? currentTheme.accentSoft : 0xFFF3F5F8,
                    active ? currentTheme.accent : 0xFFE5E8EE,
                    dp(14), active ? 0 : dp(1)));
            chips[i].setTextColor(active ? currentTheme.accent
                    : ContextCompat.getColor(this, R.color.text_primary));
        }
    }

    private void syncShapePropertiesUi(ShapeLayer sl) {
        if (sl == null) return;
        int rad = Math.round(sl.cornerRadiusPct);
        seekShapeRadius.setProgress(rad);
        txtRadiusValue.setText(getString(R.string.shape_props_radius, rad));

        int fillPct = sl.transparentFill ? 0 : Math.round(Math.max(0f, Math.min(1f, sl.fillOpacity)) * 100f);
        seekShapeFillOpacity.setProgress(fillPct);
        txtFillOpacityValue.setText("Fill: " + fillPct + "%");

        int sw = sl.stroke.enabled ? Math.round(sl.stroke.width) : 0;
        int maxStroke = Math.max(100, sw);
        if (seekShapeStrokeWidth.getMax() != maxStroke) {
            seekShapeStrokeWidth.setMax(maxStroke);
        }
        seekShapeStrokeWidth.setProgress(Math.max(0, sw));
        txtStrokeWidthValue.setText("Stroke: " + sw + "px");
        styleStrokeStyleChips(sl.stroke.dashStyle);
    }

    private void stepShapeFillOpacity(int delta) {
        int next = Math.max(0, Math.min(100, seekShapeFillOpacity.getProgress() + delta));
        seekShapeFillOpacity.setProgress(next);
        txtFillOpacityValue.setText("Fill: " + next + "%");
        LayerModel sel = getSelectedLayer();
        if (sel instanceof ShapeLayer) {
            ShapeLayer sl = (ShapeLayer) sel;
            sl.fillOpacity = next / 100f;
            sl.transparentFill = (next == 0);
            canvasView.invalidate();
        }
    }

    private void stepShapeStrokeWidth(int delta) {
        int maxStroke = Math.max(100, seekShapeStrokeWidth.getMax());
        int next = Math.max(0, Math.min(maxStroke, seekShapeStrokeWidth.getProgress() + delta));
        seekShapeStrokeWidth.setProgress(next);
        txtStrokeWidthValue.setText("Stroke: " + next + "px");
        LayerModel sel = getSelectedLayer();
        if (sel instanceof ShapeLayer) {
            ShapeLayer sl = (ShapeLayer) sel;
            sl.stroke.width = next;
            sl.stroke.enabled = next > 0;
            canvasView.invalidate();
        }
    }

    private void bindShapeStrokeSwatch(int viewId, int color) {
        View v = findViewById(viewId);
        if (v != null) {
            v.setOnClickListener(btn -> {
                LayerModel sel = getSelectedLayer();
                if (sel instanceof ShapeLayer) {
                    ShapeLayer sl = (ShapeLayer) sel;
                    sl.stroke.color = color;
                    sl.stroke.enabled = true;
                    if (sl.stroke.width < 1f) {
                        sl.stroke.width = 4f;
                        seekShapeStrokeWidth.setProgress(4);
                    }
                    syncShapePropertiesUi(sl);
                    canvasView.invalidate();
                }
            });
        }
    }

    private void bindShapeFillSwatch(int viewId, int color) {
        View v = findViewById(viewId);
        if (v != null) {
            v.setOnClickListener(btn -> {
                LayerModel sel = getSelectedLayer();
                if (sel instanceof ShapeLayer) {
                    ShapeLayer sl = (ShapeLayer) sel;
                    sl.fillColor = ColorSpec.solid(color);
                    sl.textureId = "";
                    sl.texturePath = "";
                    syncShapePropertiesUi(sl);
                    canvasView.invalidate();
                }
            });
        }
    }

    private void setShapePropertiesOpen(boolean open) {
        if (open == isShapePropsOpen) return;
        isShapePropsOpen = open;
        View studioPanelContainer = findViewById(R.id.studioPanelContainer);
        if (open) {
            shapePropsBeforeJson = project.toJsonString();
            beginHistory();
            LayerModel sel = getSelectedLayer();
            if (sel instanceof ShapeLayer) syncShapePropertiesUi((ShapeLayer) sel);
            if (studioPanelContainer != null) studioPanelContainer.setVisibility(View.GONE);
            if (objectToolbarContainer != null) objectToolbarContainer.setVisibility(View.GONE);
        } else {
            // Auto-apply live shape edits when closing or switching tabs
            if (shapePropsBeforeJson != null) {
                shapePropsBeforeJson = null;
                commitHistory();
            }
            if (studioPanelContainer != null) studioPanelContainer.setVisibility(View.VISIBLE);
        }
        shapePropertiesInclude.setVisibility(open ? View.VISIBLE : View.GONE);
        if (!open) syncUiState();
        canvasViewport.post(this::fitCanvasToViewport);
    }

    private void setupLayersPanel() {
        RecyclerView rv = findViewById(R.id.recyclerLayers);
        rv.setLayoutManager(new LinearLayoutManager(this));
        layersAdapter = new LayersListAdapter(displayLayers, new LayersListAdapter.Listener() {
            @Override
            public void onSelectLayer(LayerModel layer) {
                canvasView.setSelectedLayerId(layer.id);
                syncUiState();
            }

            @Override
            public void onToggleMultiSelect(LayerModel layer, boolean checked) {
                syncMultiSelectButtons();
            }

            @Override
            public void onToggleLock(LayerModel layer) {
                beginHistory();
                layer.locked = !layer.locked;
                commitHistory();
                syncUiState();
            }

            @Override
            public void onToggleVisibility(LayerModel layer) {
                beginHistory();
                layer.visible = !layer.visible;
                commitHistory();
                redrawCanvasAndSync();
            }

            @Override
            public void onRenameOrEdit(LayerModel layer) {
                StudioFeatureDialogs.showTextEditor(MainActivity.this, layer.name, "Rename Layer", name -> {
                    if (!name.trim().isEmpty()) {
                        beginHistory();
                        layer.name = name.trim();
                        commitHistory();
                        syncUiState();
                    }
                });
            }

            @Override
            public void onDelete(LayerModel layer) {
                deleteLayerWithGuard(layer);
            }

            @Override
            public void onStartDrag(RecyclerView.ViewHolder holder) {
                if (itemTouchHelper != null) itemTouchHelper.startDrag(holder);
            }
        });
        rv.setAdapter(layersAdapter);

        // Drag-to-reorder layers directly (persists to project.layers on drop)
        itemTouchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
            @Override
            public boolean onMove(@NonNull RecyclerView r, @NonNull RecyclerView.ViewHolder src,
                                  @NonNull RecyclerView.ViewHolder target) {
                int from = src.getBindingAdapterPosition();
                int to = target.getBindingAdapterPosition();
                if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) return false;
                Collections.swap(displayLayers, from, to);
                layersAdapter.notifyItemMoved(from, to);
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int dir) {}

            @Override
            public void clearView(@NonNull RecyclerView r, @NonNull RecyclerView.ViewHolder vh) {
                super.clearView(r, vh);
                beginHistory();
                project.layers.clear();
                for (int i = displayLayers.size() - 1; i >= 0; i--) {
                    project.layers.add(displayLayers.get(i));
                }
                commitHistory();
                canvasView.invalidate();
            }
        });
        itemTouchHelper.attachToRecyclerView(rv);

        findViewById(R.id.layersScrim).setOnClickListener(v -> toggleLayersPanel(false));
        findViewById(R.id.btnCloseLayers).setOnClickListener(v -> toggleLayersPanel(false));
        findViewById(R.id.btnLayersAddPreview).setOnClickListener(v -> addNewTextLayer("New Text"));

        btnLayersMultiSelect.setOnClickListener(v -> {
            boolean next = !layersAdapter.isMultiSelectMode();
            for (LayerModel l : project.layers) l.multiSelected = false;
            layersAdapter.setMultiSelectMode(next);
            btnLayersMultiSelect.setText(next ? "Cancel" : "Select");
            syncMultiSelectButtons();
        });

        btnLayersMerge.setOnClickListener(v -> promptMergeSelected());
        btnLayersGroup.setOnClickListener(v -> groupOrUngroupSelected());
        findViewById(R.id.btnLayersMergeVisible).setOnClickListener(v -> promptMergeVisible());
    }

    private void syncMultiSelectButtons() {
        int count = 0;
        for (LayerModel l : project.layers) if (l.multiSelected) count++;
        boolean show = layersAdapter.isMultiSelectMode() && count >= 1;
        btnLayersMerge.setVisibility(show && count >= 2 ? View.VISIBLE : View.GONE);
        btnLayersGroup.setVisibility(show && count >= 2 ? View.VISIBLE : View.GONE);
    }

    private void promptMergeSelected() {
        List<LayerModel> selected = new ArrayList<>();
        for (LayerModel l : project.layers) {
            if (l.multiSelected) selected.add(l);
        }
        if (selected.size() < 2) {
            toast("Select at least 2 layers to merge");
            return;
        }
        StudioFeatureDialogs.showConfirmDialog(this,
                "Confirmation :",
                "Are you sure you want to merge the selected objects ?",
                "OK",
                () -> mergeLayersList(selected));
    }

    private void promptMergeVisible() {
        List<LayerModel> vis = new ArrayList<>();
        for (LayerModel l : project.layers) if (l.visible) vis.add(l);
        if (vis.size() < 2) {
            toast("Need at least 2 visible layers to merge");
            return;
        }
        StudioFeatureDialogs.showConfirmDialog(this,
                "Confirmation :",
                "Are you sure you want to merge all visible layers?",
                "OK",
                () -> mergeLayersList(vis));
    }

    private void mergeLayersList(List<LayerModel> targets) {
        mergeLayersListAndReturn(targets);
    }

    @Nullable
    private ImageLayer mergeLayersListAndReturn(List<LayerModel> targets) {
        if (targets.isEmpty()) return null;
        // Render selected layers inside safe capped document bounds to prevent OOM on large canvases
        int docW = Math.max(1, project.canvasWidth);
        int docH = Math.max(1, project.canvasHeight);
        float maxSide = 2048f;
        float scale = Math.min(1f, maxSide / Math.max(docW, docH));
        int bufW = Math.max(1, Math.round(docW * scale));
        int bufH = Math.max(1, Math.round(docH * scale));

        Bitmap fullBmp = null;
        Bitmap finalBmp = null;
        float cx = docW * 0.5f;
        float cy = docH * 0.5f;
        float layerW = docW;
        float layerH = docH;
        String savedPath;
        try {
            fullBmp = Bitmap.createBitmap(bufW, bufH, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(fullBmp);
            if (scale < 0.999f) {
                c.scale(bufW / (float) docW, bufH / (float) docH);
            }
            for (LayerModel l : targets) {
                LayerRenderer.drawLayer(this, l, c);
            }

            int[] pixels = new int[bufW * bufH];
            fullBmp.getPixels(pixels, 0, bufW, 0, 0, bufW, bufH);
            int minX = bufW, minY = bufH, maxX = -1, maxY = -1;
            for (int y = 0; y < bufH; y++) {
                int row = y * bufW;
                for (int x = 0; x < bufW; x++) {
                    if ((pixels[row + x] >>> 24) > 2) {
                        if (x < minX) minX = x;
                        if (x > maxX) maxX = x;
                        if (y < minY) minY = y;
                        if (y > maxY) maxY = y;
                    }
                }
            }

            finalBmp = fullBmp;
            if (maxX >= minX && maxY >= minY) {
                int pad = 4;
                minX = Math.max(0, minX - pad);
                minY = Math.max(0, minY - pad);
                maxX = Math.min(bufW - 1, maxX + pad);
                maxY = Math.min(bufH - 1, maxY + pad);
                int cropW = Math.max(1, maxX - minX + 1);
                int cropH = Math.max(1, maxY - minY + 1);
                finalBmp = Bitmap.createBitmap(fullBmp, minX, minY, cropW, cropH);
                float invX = docW / (float) bufW;
                float invY = docH / (float) bufH;
                cx = (minX + cropW * 0.5f) * invX;
                cy = (minY + cropH * 0.5f) * invY;
                layerW = cropW * invX;
                layerH = cropH * invY;
            }

            savedPath = AssetUtils.saveBitmapToInternal(this, finalBmp, "images", "merged");
        } catch (OutOfMemoryError oom) {
            toast("Not enough memory to merge these layers");
            return null;
        } finally {
            if (finalBmp != null && finalBmp != fullBmp && !finalBmp.isRecycled()) {
                finalBmp.recycle();
            }
            if (fullBmp != null && !fullBmp.isRecycled()) {
                fullBmp.recycle();
            }
        }
        if (savedPath == null) {
            toast("Could not merge layers");
            return null;
        }

        beginHistory();
        ImageLayer merged = new ImageLayer(savedPath, "Merged Layer", layerW, layerH);
        merged.x = cx;
        merged.y = cy;
        int insertAt = 0;
        for (LayerModel l : targets) {
            int idx = project.layers.indexOf(l);
            if (idx > insertAt) insertAt = idx;
        }
        project.layers.removeAll(targets);
        insertAt = Math.min(insertAt, project.layers.size());
        project.layers.add(insertAt, merged);
        layersAdapter.setMultiSelectMode(false);
        btnLayersMultiSelect.setText("Select");
        canvasView.setSelectedLayerId(merged.id);
        commitHistory();
        redrawCanvasAndSync();
        toast("Layers merged");
        return merged;
    }

    private void groupOrUngroupSelected() {
        List<LayerModel> chosen = new ArrayList<>();
        for (LayerModel l : project.layers) if (l.multiSelected) chosen.add(l);
        if (chosen.size() < 2) return;

        // Compute tight bounding box across all selected layers so handles wrap and scale content cleanly
        android.graphics.RectF union = null;
        for (LayerModel l : chosen) {
            android.graphics.RectF b = l.getBoundingBoxInDoc();
            if (union == null) union = new android.graphics.RectF(b);
            else union.union(b);
        }
        float cx = union != null ? union.centerX() : project.canvasWidth * 0.5f;
        float cy = union != null ? union.centerY() : project.canvasHeight * 0.5f;
        float gw = Math.max(40f, union != null ? union.width() : project.canvasWidth);
        float gh = Math.max(40f, union != null ? union.height() : project.canvasHeight);

        beginHistory();
        GroupLayer grp = new GroupLayer();
        grp.name = "Group (" + chosen.size() + ")";
        grp.x = cx;
        grp.y = cy;
        grp.width = gw;
        grp.height = gh;
        grp.baseWidth = gw;
        grp.baseHeight = gh;
        grp.scaleX = 1f;
        grp.scaleY = 1f;
        for (LayerModel l : chosen) {
            LayerModel copy = l.deepCopy();
            copy.x -= grp.x;
            copy.y -= grp.y;
            grp.children.add(copy);
        }
        project.layers.removeAll(chosen);
        project.layers.add(grp);
        layersAdapter.setMultiSelectMode(false);
        btnLayersMultiSelect.setText("Select");
        canvasView.setSelectedLayerId(grp.id);
        commitHistory();
        redrawCanvasAndSync();
        toast("Grouped " + chosen.size() + " layers");
    }

    private void toggleLayersPanel(boolean open) {
        isLayersOpen = open;
        if (open) {
            positionLayersDrawer(topToolbarInclude.getPaddingTop(), bottomChrome.getPaddingBottom());
        }
        layersOverlayInclude.setVisibility(open ? View.VISIBLE : View.GONE);
        if (open) {
            pillTopLayers.setBackground(AppThemeManager.createRoundedPill(
                    currentTheme.accentSoft, currentTheme.accent, dp(12), 0));
        } else {
            int pillBg = currentTheme.id.equals("classic") ? 0xFFF3F5F8 : currentTheme.surfaceWorkspace;
            pillTopLayers.setBackground(AppThemeManager.createRoundedPill(
                    pillBg, currentTheme.divider, dp(12), dp(1)));
        }
        int tint = open ? currentTheme.accent : ContextCompat.getColor(this, R.color.text_primary);
        imgTopLayers.setColorFilter(tint);
        txtLayersBadge.setTextColor(tint);
        syncUiState();
    }

    // ---- LAYER CREATION HELPERS ----

    private TextLayer ensureTextLayer() {
        LayerModel sel = getSelectedLayer();
        if (sel instanceof TextLayer) return (TextLayer) sel;
        return addNewTextLayer("New Text");
    }

    private TextLayer addNewTextLayer(String content) {
        beginHistory();
        TextLayer tl = new TextLayer(content);
        tl.x = project.canvasWidth * 0.5f;
        tl.y = project.canvasHeight * 0.5f;
        LayerRenderer.measureTextLayerBounds(this, tl);
        project.layers.add(tl);
        canvasView.setSelectedLayerId(tl.id);
        commitHistory();
        redrawCanvasAndSync();
        return tl;
    }

    private void editTextContent(TextLayer tl) {
        StudioFeatureDialogs.showTextEditor(this, tl.content, "Edit Text", newText -> {
            if (newText == null || newText.isEmpty()) return;
            beginHistory();
            tl.content = newText;
            tl.name = newText.length() > 22 ? newText.substring(0, 22) + "…" : newText;
            LayerRenderer.measureTextLayerBounds(this, tl);
            commitHistory();
            redrawCanvasAndSync();
        });
    }

    private ShapeLayer ensureShapeLayer() {
        LayerModel sel = getSelectedLayer();
        if (sel instanceof ShapeLayer) return (ShapeLayer) sel;
        return addShapeLayer("rect", "Rectangle", R.drawable.shape_rect);
    }

    private ShapeLayer addShapeLayer(String key, String name, int drawableRes) {
        beginHistory();
        ShapeLayer sl = new ShapeLayer(key, name);
        sl.x = project.canvasWidth * 0.5f;
        sl.y = project.canvasHeight * 0.5f;
        project.layers.add(sl);
        canvasView.setSelectedLayerId(sl.id);
        imgActiveShapePreview.setImageResource(drawableRes);
        syncShapePropertiesUi(sl);
        commitHistory();
        redrawCanvasAndSync();
        return sl;
    }

    @Nullable
    private ImageLayer requireSelectedImage() {
        LayerModel sel = getSelectedLayer();
        if (sel instanceof ImageLayer) return (ImageLayer) sel;
        toast("Select an image layer first (tap Import)");
        return null;
    }

    private void startDrawMode() {
        DrawingLayer dl;
        LayerModel sel = getSelectedLayer();
        if (sel instanceof DrawingLayer) {
            dl = (DrawingLayer) sel;
        } else {
            beginHistory();
            dl = new DrawingLayer(project.canvasWidth, project.canvasHeight);
            dl.name = "Drawing";
            project.layers.add(dl);
            canvasView.setSelectedLayerId(dl.id);
            commitHistory();
        }
        canvasView.enterDrawMode(dl);
        brushBar.show(false);
        syncUiState();
    }

    @Override
    public void enterEraserMode(ImageLayer layer) {
        canvasView.enterEraserMode(layer);
        brushBar.show(true);
        syncUiState();
    }

    private void deleteLayerWithGuard(@Nullable LayerModel target) {
        if (target == null) return;
        Runnable doDelete = () -> {
            beginHistory();
            project.layers.remove(target);
            if (target.id.equals(canvasView.getSelectedLayerId())) {
                canvasView.setSelectedLayerId(null);
            }
            commitHistory();
            redrawCanvasAndSync();
        };
        if (target.locked) {
            StudioFeatureDialogs.showConfirmDialog(this, "Locked Layer",
                    "This layer is locked. Delete it anyway?", "DELETE", doDelete::run);
        } else {
            doDelete.run();
        }
    }

    private void duplicateSelectedLayer() {
        LayerModel sel = getSelectedLayer();
        if (sel == null) return;
        boolean wasLocked = sel.locked;
        beginHistory();
        LayerModel copy = sel.deepCopy();
        copy.locked = false;
        if (copy instanceof GroupLayer) {
            unlockLayersRecursive(((GroupLayer) copy).children);
        }
        copy.name = sel.name + " Copy";
        copy.x += 28f;
        copy.y += 28f;
        project.layers.add(copy);
        canvasView.setSelectedLayerId(copy.id);
        commitHistory();
        redrawCanvasAndSync();
        if (wasLocked) {
            toast("Copied & unlocked");
        }
    }

    private void unlockLayersRecursive(List<LayerModel> layers) {
        for (LayerModel l : layers) {
            l.locked = false;
            if (l instanceof GroupLayer) {
                unlockLayersRecursive(((GroupLayer) l).children);
            }
        }
    }

    private void moveSelectedToEdge(boolean toFront) {
        LayerModel sel = getSelectedLayer();
        if (sel == null) return;
        beginHistory();
        project.layers.remove(sel);
        if (toFront) project.layers.add(sel);
        else project.layers.add(0, sel);
        commitHistory();
        redrawCanvasAndSync();
    }

    private void handlePickedImageUri(Uri uri) {
        AssetUtils.IO_EXECUTOR.execute(() -> {
            String path = (pendingImagePurpose == PICK_TEXTURE_IMAGE)
                    ? AssetUtils.importTextureFromUri(this, uri)
                    : AssetUtils.importImageFromUri(this, uri, 1600);
            runOnUiThread(() -> {
                if (path == null) {
                    toast("Failed to import image");
                    return;
                }
                if (pendingImagePurpose == PICK_BG_IMAGE) {
                    beginHistory();
                    project.backgroundType = ProjectModel.BG_IMAGE;
                    project.bgImagePath = path;
                    commitHistory();
                    redrawCanvasAndSync();
                } else if (pendingImagePurpose == PICK_TEXTURE_IMAGE && pendingTextureTarget != null) {
                    beginHistory();
                    if (pendingTextureTarget instanceof TextLayer) {
                        ((TextLayer) pendingTextureTarget).texturePath = path;
                        ((TextLayer) pendingTextureTarget).textureId = "";
                    } else if (pendingTextureTarget instanceof ShapeLayer) {
                        ((ShapeLayer) pendingTextureTarget).texturePath = path;
                        ((ShapeLayer) pendingTextureTarget).textureId = "";
                    }
                    commitHistory();
                    redrawCanvasAndSync();
                } else {
                    Bitmap bmp = AssetUtils.loadBitmapCached(path, 1600);
                    float maxDim = Math.min(project.canvasWidth, project.canvasHeight) * 0.65f;
                    float w = maxDim, h = maxDim;
                    if (bmp != null) {
                        float ratio = bmp.getWidth() / (float) Math.max(1, bmp.getHeight());
                        if (ratio >= 1f) { w = maxDim; h = maxDim / ratio; }
                        else { h = maxDim; w = maxDim * ratio; }
                    }
                    beginHistory();
                    ImageLayer il = new ImageLayer(path,
                            pendingImagePurpose == PICK_STICKER_IMAGE ? "Sticker" : "Image", w, h);
                    il.isSticker = (pendingImagePurpose == PICK_STICKER_IMAGE);
                    il.x = project.canvasWidth * 0.5f;
                    il.y = project.canvasHeight * 0.5f;
                    project.layers.add(il);
                    canvasView.setSelectedLayerId(il.id);
                    commitHistory();
                    redrawCanvasAndSync();
                }
            });
        });
    }

    /**
     * Wires the Online Import tile next to the Import tile. Uses the layout
     * tile when present; otherwise builds an identical tile in code.
     */
    private void setupOnlineImportTile() {
        View tile = findViewById(R.id.toolImgOnlineImport);
        if (tile == null) {
            View importTile = findViewById(R.id.toolImgImport);
            if (importTile == null || !(importTile.getParent() instanceof LinearLayout)) return;
            LinearLayout parent = (LinearLayout) importTile.getParent();
            LinearLayout online = new LinearLayout(this);
            online.setOrientation(LinearLayout.VERTICAL);
            online.setGravity(android.view.Gravity.CENTER);
            online.setLayoutParams(new LinearLayout.LayoutParams(importTile.getLayoutParams()));
            online.setPadding(importTile.getPaddingLeft(), importTile.getPaddingTop(),
                    importTile.getPaddingRight(), importTile.getPaddingBottom());
            online.setBackground(importTile.getBackground());
            online.setClickable(true);
            online.setFocusable(true);
            // Black-and-white globe + download arrow, same outline style as
            // the other tool icons (no colorful emoji).
            ImageView globe = new ImageView(this);
            globe.setImageDrawable(new OnlineGlobeDrawable());
            int iconSize = Math.round(24 * getResources().getDisplayMetrics().density);
            LinearLayout.LayoutParams iconLp =
                    new LinearLayout.LayoutParams(iconSize, iconSize);
            iconLp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
            online.addView(globe, iconLp);
            TextView label = new TextView(this);
            label.setText("Online");
            label.setTextSize(11);
            label.setTextColor(0xFF181C24);
            label.setGravity(android.view.Gravity.CENTER);
            online.addView(label);
            parent.addView(online, parent.indexOfChild(importTile) + 1);
            tile = online;
        }
        tile.setOnClickListener(v -> OnlineImportDialog.show(this, this::addOnlineImages));
    }


    /** Globe with a download arrow, drawn in black outline like other tool icons. */
    private static final class OnlineGlobeDrawable extends Drawable {
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);

        OnlineGlobeDrawable() {
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setColor(0xFF181C24);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(0xFF181C24);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            android.graphics.Rect b = getBounds();
            float size = Math.min(b.width(), b.height());
            float cx = b.exactCenterX();
            float cy = b.exactCenterY();
            float r = size * 0.40f;
            stroke.setStrokeWidth(Math.max(1.5f, size * 0.075f));
            // Globe circle
            canvas.drawCircle(cx, cy, r, stroke);
            // Horizontal line
            canvas.drawLine(cx - r, cy, cx + r, cy, stroke);
            // Vertical ellipse (meridian)
            RectF oval = new RectF(cx - r * 0.45f, cy - r, cx + r * 0.45f, cy + r);
            canvas.drawOval(oval, stroke);
            // Download arrow at bottom-right
            float ax = cx + r * 0.78f;
            float ay = cy + r * 0.55f;
            canvas.drawLine(ax, ay - r * 0.42f, ax, ay + r * 0.10f, stroke);
            android.graphics.Path head = new android.graphics.Path();
            head.moveTo(ax - r * 0.30f, ay + r * 0.02f);
            head.lineTo(ax + r * 0.30f, ay + r * 0.02f);
            head.lineTo(ax, ay + r * 0.52f);
            head.close();
            canvas.drawPath(head, fill);
        }

        @Override public void setAlpha(int alpha) {
            stroke.setAlpha(alpha);
            fill.setAlpha(alpha);
        }

        @Override public void setColorFilter(android.graphics.ColorFilter colorFilter) {
            stroke.setColorFilter(colorFilter);
            fill.setColorFilter(colorFilter);
        }

        @Override public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Adds images downloaded via Online Import as canvas layers (cascade offset). */
    private void addOnlineImages(List<String> paths) {
        if (paths == null || paths.isEmpty()) return;
        float maxDim = Math.min(project.canvasWidth, project.canvasHeight)
                * (paths.size() == 1 ? 0.65f : 0.5f);
        beginHistory();
        ImageLayer last = null;
        for (int i = 0; i < paths.size(); i++) {
            String path = paths.get(i);
            Bitmap bmp = AssetUtils.loadBitmapCached(path, 1600);
            float w = maxDim, h = maxDim;
            if (bmp != null) {
                float ratio = bmp.getWidth() / (float) Math.max(1, bmp.getHeight());
                if (ratio >= 1f) { w = maxDim; h = maxDim / ratio; }
                else { h = maxDim; w = maxDim * ratio; }
            }
            ImageLayer il = new ImageLayer(path, "Online Image", w, h);
            float offset = (i - (paths.size() - 1) / 2f) * 48f;
            il.x = project.canvasWidth * 0.5f + offset;
            il.y = project.canvasHeight * 0.5f + offset;
            project.layers.add(il);
            last = il;
        }
        if (last != null) canvasView.setSelectedLayerId(last.id);
        commitHistory();
        redrawCanvasAndSync();
        toast(paths.size() == 1
                ? "1 image imported to canvas"
                : paths.size() + " images imported to canvas");
    }

    private void launchPhotoPicker(int purpose) {
        pendingImagePurpose = purpose;
        photoPickerLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void openShapePickerDialog() {
        StudioDialogs.showShapePicker(this, shape -> {
            String key = ShapePathBuilder.shapeKeyForDrawable(shape.getDrawableRes());
            selectTab(TAB_SHAPES);
            addShapeLayer(key, getString(shape.getLabelRes()), shape.getDrawableRes());
            setShapePropertiesOpen(true);
        });
    }

    private void openStickerPicker() {
        StudioFeatureDialogs.showStickerDialog(this, new StudioFeatureDialogs.StickerCallback() {
            @Override
            public void onStickerFileSelected(String filePath, String label) {
                android.graphics.BitmapFactory.Options bounds = new android.graphics.BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                android.graphics.BitmapFactory.decodeFile(filePath, bounds);
                float maxSide = Math.max(280f, Math.min(project.canvasWidth, project.canvasHeight) * 0.36f);
                float bw = Math.max(1f, bounds.outWidth > 0 ? bounds.outWidth : maxSide);
                float bh = Math.max(1f, bounds.outHeight > 0 ? bounds.outHeight : maxSide);
                float scale = maxSide / Math.max(bw, bh);
                float lw = Math.max(48f, bw * scale);
                float lh = Math.max(48f, bh * scale);

                beginHistory();
                ImageLayer st = new ImageLayer(filePath, label, lw, lh);
                st.isSticker = true;
                st.x = project.canvasWidth * 0.5f;
                st.y = project.canvasHeight * 0.5f;
                project.layers.add(st);
                canvasView.setSelectedLayerId(st.id);
                commitHistory();
                redrawCanvasAndSync();
            }

            @Override
            public void onEmojiSelected(String emoji, String label) {
                beginHistory();
                float s = Math.max(280f, Math.min(project.canvasWidth, project.canvasHeight) * 0.36f);
                ImageLayer st = new ImageLayer("", label, s, s);
                st.isSticker = true;
                st.stickerEmoji = emoji;
                st.x = project.canvasWidth * 0.5f;
                st.y = project.canvasHeight * 0.5f;
                project.layers.add(st);
                canvasView.setSelectedLayerId(st.id);
                commitHistory();
                redrawCanvasAndSync();
            }

            @Override
            public void onRequestCustomSticker() {
                launchPhotoPicker(PICK_STICKER_IMAGE);
            }

            @Override
            public void onRequestImportStickerZip() {
                stickerZipLauncher.launch(new String[]{
                        "application/zip", "application/x-zip-compressed",
                        "application/octet-stream"});
            }
        });
    }

    private void openBackgroundDialog() {
        StudioFeatureDialogs.showBackgroundDialog(this, project, new StudioFeatureDialogs.BackgroundCallback() {
            @Override
            public void onTransparent() {
                beginHistory();
                project.isThemeDefaultBg = false;
                project.backgroundType = ProjectModel.BG_TRANSPARENT;
                commitHistory();
                redrawCanvasAndSync();
            }

            @Override
            public void onSolid() {
                ColorPickerDialog.show(MainActivity.this, "Background Color", project.bgColor, false, spec -> {
                    beginHistory();
                    project.isThemeDefaultBg = false;
                    project.backgroundType = ProjectModel.BG_SOLID;
                    project.bgColor = spec;
                    commitHistory();
                    redrawCanvasAndSync();
                });
            }

            @Override
            public void onGradient() {
                ColorSpec grad = project.bgColor.copy();
                if (grad.mode == ColorSpec.MODE_SOLID) {
                    grad.mode = ColorSpec.MODE_LINEAR;
                    grad.gradientColors = new int[]{0xFFEEF2FF, 0xFFC7D2FE};
                }
                ColorPickerDialog.show(MainActivity.this, "Background Gradient", grad, true, spec -> {
                    beginHistory();
                    project.isThemeDefaultBg = false;
                    project.backgroundType = ProjectModel.BG_GRADIENT;
                    project.bgColor = spec;
                    commitHistory();
                    redrawCanvasAndSync();
                });
            }

            @Override
            public void onImage() {
                launchPhotoPicker(PICK_BG_IMAGE);
            }
        });
    }

    private void openCanvasSizeDialog() {
        StudioDialogs.showCanvasSizeDialog(this, project.canvasWidth, project.canvasHeight, (w, h) -> {
            beginHistory();
            project.canvasWidth = w;
            project.canvasHeight = h;
            commitHistory();
            txtCanvasDimensions.setText(w + " × " + h + " px");
            fitCanvasToViewport();
            canvasView.resetZoomAndPan();
            redrawCanvasAndSync();
        });
    }

    private void openExportDialog(boolean defaultShare) {
        ExportDialog.show(this, project.canvasWidth, project.canvasHeight, defaultShare,
                (format, quality, w, h, share, transparentBg) -> {
                    if (share) {
                        ExportManager.shareImage(this, project, format, quality, w, h, transparentBg,
                                new ExportManager.ExportCallback() {
                                    @Override public void onSuccess(Uri uri, String msg) {}
                                    @Override public void onError(String err) { toast(err); }
                                });
                    } else {
                        ExportManager.saveToGallery(this, project, format, quality, w, h, transparentBg,
                                new ExportManager.ExportCallback() {
                                    @Override public void onSuccess(Uri uri, String msg) { toast(msg); }
                                    @Override public void onError(String err) { toast(err); }
                                });
                    }
                });
    }

    private void saveProjectInternal() {
        StudioFeatureDialogs.showTextEditor(this, project.name, "Save Project (.dsn)", name -> {
            String safeName = name.trim().isEmpty() ? "Untitled Design" : name.trim();
            ProjectManager.saveInternalProject(this, project, safeName, new ProjectManager.SimpleCallback() {
                @Override public void onDone(String message) { toast(message); }
                @Override public void onError(String message) { toast(message); }
            });
        });
    }

    private void openMyProjects() {
        StudioFeatureDialogs.showMyProjectsDialog(this, info ->
                ProjectManager.loadFromFile(this, info.file, new ProjectManager.ProjectLoadCallback() {
                    @Override public void onLoaded(ProjectModel loaded) {
                        loadProjectModel(loaded);
                        toast("Opened: " + loaded.name);
                    }
                    @Override public void onError(String msg) { toast(msg); }
                }));
    }

    private void loadProjectModel(ProjectModel loaded) {
        project = loaded;
        canvasView.setProject(project);
        canvasView.setSelectedLayerId(null);
        history.reset(project);
        txtCanvasDimensions.setText(project.canvasWidth + " × " + project.canvasHeight + " px");
        fitCanvasToViewport();
        canvasView.resetZoomAndPan();
        redrawCanvasAndSync();
    }

    private void showZoomMenu() {
        PopupWindow popup = new PopupWindow(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.bg_card_rounded);
        box.setElevation(dp(10));
        box.setPadding(dp(8), dp(8), dp(8), dp(8));

        String[] labels = {"Zoom In (+25%)", "Zoom Out (-25%)", "Fit (100%)", "150%", "200%"};
        float[] targets = {-1f, -2f, 1.0f, 1.5f, 2.0f};
        boolean canZoomOut = canvasView.getZoom() > 1.001f;
        for (int i = 0; i < labels.length; i++) {
            float t = targets[i];
            TextView tv = new TextView(this);
            tv.setText(labels[i]);
            tv.setPadding(dp(14), dp(10), dp(14), dp(10));
            tv.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tv.setBackgroundResource(R.drawable.bg_menu_row_ripple);
            if (t == -2f && !canZoomOut) {
                tv.setEnabled(false);
                tv.setAlpha(0.4f);
            } else {
                tv.setOnClickListener(v -> {
                    popup.dismiss();
                    if (t == -1f) canvasView.setZoom(canvasView.getZoom() + 0.25f);
                    else if (t == -2f) canvasView.setZoom(canvasView.getZoom() - 0.25f);
                    else if (t == 1.0f) canvasView.resetZoomAndPan();
                    else canvasView.setZoom(t);
                });
            }
            box.addView(tv);
        }
        popup.setContentView(box);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setOutsideTouchable(true);
        popup.setFocusable(true);
        popup.showAsDropDown(txtZoomBadge, 0, dp(4));
    }

    private void showAddMenu(View anchor) {
        PopupWindow popup = createPopup(R.layout.popup_add_menu, 156);
        View c = popup.getContentView();
        c.findViewById(R.id.menuAddText).setOnClickListener(v -> {
            popup.dismiss();
            selectTab(TAB_TEXT);
            TextLayer tl = addNewTextLayer("New Text");
            editTextContent(tl);
        });
        c.findViewById(R.id.menuAddDate).setOnClickListener(v -> {
            popup.dismiss();
            selectTab(TAB_TEXT);
            String dateStr = new SimpleDateFormat("dd MMM yyyy", Locale.US).format(new Date());
            addNewTextLayer(dateStr);
        });
        c.findViewById(R.id.menuAddSticker).setOnClickListener(v -> {
            popup.dismiss();
            openStickerPicker();
        });
        c.findViewById(R.id.menuAddShape).setOnClickListener(v -> {
            popup.dismiss();
            openShapePickerDialog();
        });
        c.findViewById(R.id.menuAddGallery).setOnClickListener(v -> {
            popup.dismiss();
            selectTab(TAB_IMAGE);
            launchPhotoPicker(PICK_IMAGE_LAYER);
        });
        c.findViewById(R.id.menuAddDraw).setOnClickListener(v -> {
            popup.dismiss();
            selectTab(TAB_SHAPES);
            startDrawMode();
        });
        popup.showAsDropDown(anchor, 0, dp(4));
    }

    private void showSaveMenu(View anchor) {
        PopupWindow popup = createPopup(R.layout.popup_save_menu, 158);
        View c = popup.getContentView();
        c.findViewById(R.id.menuSaveProject).setOnClickListener(v -> {
            popup.dismiss();
            saveProjectInternal();
        });
        c.findViewById(R.id.menuSaveImage).setOnClickListener(v -> {
            popup.dismiss();
            openExportDialog(false);
        });
        popup.showAsDropDown(anchor, 0, dp(4));
    }

    private void showMoreMenu(View anchor) {
        PopupWindow popup = createPopup(R.layout.popup_more_menu, 168);
        View c = popup.getContentView();
        c.findViewById(R.id.menuMoreFullscreen).setOnClickListener(v -> {
            popup.dismiss();
            setFullscreen(true);
        });
        c.findViewById(R.id.menuMoreImageSize).setOnClickListener(v -> {
            popup.dismiss();
            openCanvasSizeDialog();
        });
        c.findViewById(R.id.menuMoreSaveImage).setOnClickListener(v -> {
            popup.dismiss();
            openExportDialog(false);
        });
        c.findViewById(R.id.menuMoreSaveProject).setOnClickListener(v -> {
            popup.dismiss();
            exportProjectLauncher.launch(project.name.replaceAll("[^a-zA-Z0-9._-]", "_") + ".dsn");
        });
        c.findViewById(R.id.menuMoreImportProject).setOnClickListener(v -> {
            popup.dismiss();
            importProjectLauncher.launch(new String[]{"*/*"});
        });
        c.findViewById(R.id.menuMoreRecoverAutosave).setOnClickListener(v -> {
            popup.dismiss();
            if (!ProjectManager.hasAutosave(this)) {
                toast("No autosave found yet");
                return;
            }
            ProjectManager.loadFromFile(this, ProjectManager.getAutosaveFile(this),
                    new ProjectManager.ProjectLoadCallback() {
                        @Override public void onLoaded(ProjectModel loaded) {
                            loadProjectModel(loaded);
                            toast("Autosave recovered");
                        }
                        @Override public void onError(String msg) { toast(msg); }
                    });
        });
        View themeRow = c.findViewById(R.id.menuMoreTheme);
        if (themeRow != null) {
            themeRow.setOnClickListener(v -> {
                popup.dismiss();
                AppThemeManager.showThemeDialog(this, theme -> {
                    currentTheme = theme;
                    applyAppTheme(theme);
                    toast("Theme: " + theme.label);
                });
            });
        }
        c.findViewById(R.id.menuMoreAbout).setOnClickListener(v -> {
            popup.dismiss();
            StudioDialogs.showAboutDialog(this);
        });
        int xOff = anchor.getWidth() > 0 ? anchor.getWidth() - dp(168) : -dp(126);
        popup.showAsDropDown(anchor, xOff, dp(4));
    }

    private void applyAppTheme(@NonNull AppThemeManager.StudioTheme t) {
        currentTheme = t;
        View topRoot = findViewById(R.id.topToolbarRoot);
        if (topRoot != null) topRoot.setBackgroundColor(t.surfacePrimary);
        if (topToolbarInclude != null) topToolbarInclude.setBackgroundColor(t.surfacePrimary);
        if (bottomChrome != null) bottomChrome.setBackgroundColor(t.surfacePrimary);
        View panelContainer = findViewById(R.id.studioPanelContainer);
        if (panelContainer != null) panelContainer.setBackgroundColor(t.surfacePrimary);
        View navRoot = findViewById(R.id.bottomNavRoot);
        if (navRoot != null) navRoot.setBackgroundColor(t.surfacePrimary);
        View rootContainer = findViewById(R.id.rootContainer);
        if (rootContainer != null) rootContainer.setBackgroundColor(t.surfacePrimary);
        View editorShell = findViewById(R.id.editorShell);
        if (editorShell != null) editorShell.setBackgroundColor(t.surfacePrimary);
        if (workspaceArea != null) workspaceArea.setBackgroundColor(t.surfaceWorkspace);
        if (project != null && project.isThemeDefaultBg) {
            project.backgroundType = ProjectModel.BG_GRADIENT;
            project.bgColor = ColorSpec.radial(t.canvasBgCenter, t.canvasBgEdge);
        }
        if (canvasView != null) {
            canvasView.setWorkspaceBgColor(t.surfaceWorkspace);
            canvasView.setTransparentBackdropColor(transparentBackdropForTheme(t.id));
            canvasView.setAccentColor(t.accent);
            canvasView.invalidate();
        }
        View brandDot = findViewById(R.id.topBrandDot);
        if (brandDot != null) {
            brandDot.setBackground(AppThemeManager.createRoundedPill(t.accent, t.accent, dp(6), 0));
        }
        int pillBg = t.id.equals("classic") ? 0xFFF3F5F8 : t.surfaceWorkspace;
        int[] topTileButtons = {
                R.id.btnTopAdd,
                R.id.btnTopSave,
                R.id.btnTopUndo,
                R.id.btnTopRedo,
                R.id.btnTopShare,
                R.id.btnTopMore
        };
        for (int bid : topTileButtons) {
            View btn = findViewById(bid);
            if (btn != null) {
                btn.setBackground(AppThemeManager.createRoundedPill(pillBg, t.divider, dp(10), dp(1)));
            }
        }
        if (pillTopLayers != null && !isLayersOpen) {
            pillTopLayers.setBackground(AppThemeManager.createRoundedPill(pillBg, t.divider, dp(12), dp(1)));
        }
        View layersCard = findViewById(R.id.layersSheetCard);
        if (layersCard != null) {
            layersCard.setBackground(AppThemeManager.createRoundedPill(
                    t.surfacePrimary, t.divider, dp(16), dp(1)));
        }
        View layersBottom = findViewById(R.id.layersBottomBar);
        if (layersBottom != null) {
            layersBottom.setBackground(AppThemeManager.createRoundedPill(
                    t.surfacePrimary, Color.TRANSPARENT, dp(16), 0));
        }
        View layersHdrDiv = findViewById(R.id.layersHeaderDivider);
        if (layersHdrDiv != null) layersHdrDiv.setBackgroundColor(t.divider);
        View layersFtrDiv = findViewById(R.id.layersFooterDivider);
        if (layersFtrDiv != null) layersFtrDiv.setBackgroundColor(t.divider);
        if (layersAdapter != null) {
            layersAdapter.setAccentColors(t.accent, t.accentSoft);
        }
        if (btnLayersMerge != null) {
            btnLayersMerge.setBackground(AppThemeManager.createRoundedPill(t.accentSoft, t.accent, dp(16), 0));
            btnLayersMerge.setTextColor(t.accent);
        }
        if (shapePropertiesInclude != null) shapePropertiesInclude.setBackgroundColor(t.surfacePrimary);
        if (zoomBar != null) {
            zoomBar.setBackgroundColor(t.surfacePrimary);
            if (btnZoomDone != null) {
                btnZoomDone.setBackground(AppThemeManager.createRoundedPill(t.accentSoft, t.accent, dp(10), 0));
                btnZoomDone.setTextColor(t.accent);
            }
        }
        ColorStateList accentList = ColorStateList.valueOf(t.accent);
        if (seekShapeRadius != null) {
            seekShapeRadius.setProgressTintList(accentList);
            seekShapeRadius.setThumbTintList(accentList);
        }
        if (seekShapeFillOpacity != null) {
            seekShapeFillOpacity.setProgressTintList(accentList);
            seekShapeFillOpacity.setThumbTintList(accentList);
        }
        if (seekShapeStrokeWidth != null) {
            seekShapeStrokeWidth.setProgressTintList(accentList);
            seekShapeStrokeWidth.setThumbTintList(accentList);
        }
        if (btnShapePickFillColor != null) {
            btnShapePickFillColor.setBackground(AppThemeManager.createRoundedPill(t.accentSoft, t.accent, dp(14), 0));
            btnShapePickFillColor.setTextColor(t.accent);
        }
        View applyShapeBtn = findViewById(R.id.btnShapePropsApply);
        if (applyShapeBtn != null) {
            applyShapeBtn.setBackground(AppThemeManager.createRoundedPill(t.accentSoft, t.accent, dp(14), 0));
            if (applyShapeBtn instanceof ImageButton) {
                ((ImageButton) applyShapeBtn).setColorFilter(t.accent);
            }
        }
        styleGridButton(canvasView.isShowGrid());
        styleZoomButton(isZoomMode);
        selectTab(activeTab);
        if (isLayersOpen) {
            pillTopLayers.setBackground(AppThemeManager.createRoundedPill(t.accentSoft, t.accent, dp(12), 0));
            imgTopLayers.setColorFilter(t.accent);
            txtLayersBadge.setTextColor(t.accent);
        }
        LayerModel sel = getSelectedLayer();
        if (sel instanceof ShapeLayer) {
            styleStrokeStyleChips(((ShapeLayer) sel).stroke.dashStyle);
        }
    }

    private int transparentBackdropForTheme(String themeId) {
        if ("cyan".equals(themeId)) return 0xFFD9EEF3;
        if ("pink".equals(themeId)) return 0xFFF1E2EC;
        if ("rose".equals(themeId)) return 0xFFF2E2E6;
        if ("mint".equals(themeId)) return 0xFFD9ECE5;
        return 0xFFE5EBF2;
    }

    private void setFullscreen(boolean fullscreen) {
        isFullscreen = fullscreen;
        topToolbarInclude.setVisibility(fullscreen ? View.GONE : View.VISIBLE);
        bottomChrome.setVisibility(fullscreen ? View.GONE : View.VISIBLE);
        canvasMetaBar.setVisibility(fullscreen ? View.GONE : View.VISIBLE);
        btnExitFullscreen.setVisibility(fullscreen ? View.VISIBLE : View.GONE);
        syncUiState();
    }

    private PopupWindow createPopup(int layoutRes, int widthDp) {
        View view = LayoutInflater.from(this).inflate(layoutRes, null, false);
        PopupWindow popup = new PopupWindow(view, dp(widthDp),
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setElevation(dp(12));
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setOutsideTouchable(true);
        return popup;
    }

    private void performUndo() {
        ProjectModel restored = history.undo();
        if (restored != null) {
            project = restored;
            canvasView.setProject(project);
            txtCanvasDimensions.setText(project.canvasWidth + " × " + project.canvasHeight + " px");
            fitCanvasToViewport();
            redrawCanvasAndSync();
            scheduleAutosave();
        }
    }

    private void performRedo() {
        ProjectModel restored = history.redo();
        if (restored != null) {
            project = restored;
            canvasView.setProject(project);
            txtCanvasDimensions.setText(project.canvasWidth + " × " + project.canvasHeight + " px");
            fitCanvasToViewport();
            redrawCanvasAndSync();
            scheduleAutosave();
        }
    }

    private void syncUiState() {
        displayLayers.clear();
        for (int i = project.layers.size() - 1; i >= 0; i--) {
            displayLayers.add(project.layers.get(i));
        }
        int count = displayLayers.size();
        txtLayersCount.setText(getString(R.string.layers_count_format, count));
        txtLayersBadge.setText(count == 0
                ? getString(R.string.action_layers)
                : getString(R.string.action_layers) + " (" + count + ")");
        layersEmptyState.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
        if (canvasEmptyHint != null) canvasEmptyHint.setVisibility(View.GONE);
        txtCanvasDimensions.setText(project.canvasWidth + " × " + project.canvasHeight + " px");

        LayerModel selected = getSelectedLayer();
        boolean showObjBar = selected != null && selected.visible && !isFullscreen && !isShapePropsOpen
                && canvasView.getMode() == EditorCanvasView.InteractionMode.SELECT;
        objectToolbarContainer.setVisibility(showObjBar ? View.VISIBLE : View.GONE);

        if (layersAdapter != null) {
            layersAdapter.setSelectedLayerId(canvasView.getSelectedLayerId());
            layersAdapter.notifyDataSetChanged();
            syncMultiSelectButtons();
        }
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (isZoomMode) {
                    toggleZoomMode(false);
                } else if (canvasView.getMode() != EditorCanvasView.InteractionMode.SELECT) {
                    canvasView.exitSpecialMode();
                    brushBar.hide();
                    syncUiState();
                } else if (isLayersOpen) {
                    toggleLayersPanel(false);
                } else if (isShapePropsOpen) {
                    setShapePropertiesOpen(false);
                } else if (isFullscreen) {
                    setFullscreen(false);
                } else if (getSelectedLayer() != null) {
                    canvasView.setSelectedLayerId(null);
                    syncUiState();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    // ---- EditorToolActions.Host ----
    @Override public MainActivity context() { return this; }
    @Override public ProjectModel project() { return project; }
    @Override public LayerModel selectedLayer() { return getSelectedLayer(); }
    @Override public void beginHistory() { history.beginTransaction(project); }
    @Override public void commitHistory() {
        history.commitTransaction(project);
        scheduleAutosave();
    }
    @Override public void cancelHistoryAndRestore(String beforeJson) {
        history.cancelTransaction();
        if (beforeJson != null) {
            project = ProjectModel.fromJsonString(beforeJson);
            canvasView.setProject(project);
            redrawCanvasAndSync();
        }
    }
    @Override public void redrawCanvasAndSync() {
        canvasView.invalidate();
        syncUiState();
    }
    @Override public void requestPickFont() {
        fontPickerLauncher.launch(new String[]{"font/*", "application/octet-stream", "*/*"});
    }
    @Override public void requestPickFontZip() {
        fontZipLauncher.launch(new String[]{
                "application/zip", "application/x-zip-compressed",
                "application/octet-stream"});
    }
    @Override public void requestPickTexture(LayerModel target) {
        pendingTextureTarget = target;
        launchPhotoPicker(PICK_TEXTURE_IMAGE);
    }

    private LayerModel getSelectedLayer() {
        return canvasView.getSelectedLayer();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
