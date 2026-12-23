package com.design.nova.studio;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.design.nova.studio.utils.AppThemeManager;

/**
 * Polished animated Splash Screen for Designova Studio.
 * Echoes the user's active soft white pastel theme before fading into MainActivity.
 */
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DURATION_MS = 1250L;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean navigated = false;
    private final Runnable goMainRunnable = this::navigateToEditor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        WindowInsetsControllerCompat ctrl =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        ctrl.setAppearanceLightStatusBars(true);
        ctrl.setAppearanceLightNavigationBars(true);

        AppThemeManager.StudioTheme theme = AppThemeManager.getCurrent(this);
        View root = findViewById(R.id.splashRoot);
        View glow = findViewById(R.id.splashGlow);
        View iconCard = findViewById(R.id.splashIconCard);
        TextView title = findViewById(R.id.splashTitle);
        TextView subtitle = findViewById(R.id.splashSubtitle);
        View footer = findViewById(R.id.splashFooter);
        ProgressBar progress = findViewById(R.id.splashProgress);

        // Soft white/pastel theme styling
        root.setBackgroundColor(theme.surfacePrimary);
        GradientDrawable glowBg = new GradientDrawable();
        glowBg.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        glowBg.setGradientRadius(dp(120));
        glowBg.setColors(new int[]{
                ColorUtils.setAlphaComponent(theme.accent, 34),
                ColorUtils.setAlphaComponent(theme.accent, 0)
        });
        glow.setBackground(glowBg);

        subtitle.setBackground(AppThemeManager.createRoundedPill(
                theme.accentSoft, theme.accent, dp(16), 0));
        subtitle.setTextColor(theme.accent);
        progress.setIndeterminateTintList(ColorStateList.valueOf(theme.accent));
        progress.setProgressBackgroundTintList(ColorStateList.valueOf(Color.argb(30, 0, 0, 0)));

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            footer.setPadding(0, 0, 0, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        // Smooth entrance animation
        iconCard.setScaleX(0.76f);
        iconCard.setScaleY(0.76f);
        iconCard.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(560L)
                .setInterpolator(new OvershootInterpolator(1.08f))
                .start();

        title.setTranslationY(dp(16));
        title.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(140L)
                .setDuration(440L)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        subtitle.setTranslationY(dp(12));
        subtitle.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(240L)
                .setDuration(420L)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        footer.animate()
                .alpha(1f)
                .setStartDelay(320L)
                .setDuration(380L)
                .start();

        handler.postDelayed(goMainRunnable, SPLASH_DURATION_MS);
    }

    private void navigateToEditor() {
        if (navigated || isFinishing()) return;
        navigated = true;
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(goMainRunnable);
        super.onDestroy();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
