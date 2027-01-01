package com.venny.kerneltune.activities;

import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.DynamicColors;
import com.venny.kerneltune.R;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.Themes;
import com.venny.kerneltune.utils.ViewUtils;

import java.util.ArrayList;
import java.util.List;

public class ThemeActivity extends BaseActivity {

    private static final String EXTRA_CHANGED = "theme_changed";

    private boolean mChanged;

    private static final class PaletteOption {
        final String key;
        @StringRes
        final int labelRes;
        @ColorRes
        final int lightPrimaryRes;
        @ColorRes
        final int darkPrimaryRes;

        PaletteOption(String key, @StringRes int labelRes,
                      @ColorRes int lightPrimaryRes, @ColorRes int darkPrimaryRes) {
            this.key = key;
            this.labelRes = labelRes;
            this.lightPrimaryRes = lightPrimaryRes;
            this.darkPrimaryRes = darkPrimaryRes;
        }
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_theme);
        initToolBar();
        applySystemBarInsets(findViewById(R.id.appbarlayout), findViewById(R.id.theme_scroll));

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(R.string.theme_layout_title);
        }

        mChanged = savedInstanceState != null && savedInstanceState.getBoolean(EXTRA_CHANGED, false);
        if (mChanged) {
            setResult(RESULT_OK);
        }

        String currentMode = Themes.getThemeMode(this);
        String currentPalette = Themes.getPalette(this);
        boolean isDark = Themes.isDarkTheme(this);

        bindPreview(currentMode, currentPalette);
        bindModeSelectors(currentMode);
        bindPaletteGrid(currentPalette, isDark);
        bindNavigationToggle();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(EXTRA_CHANGED, mChanged);
    }

    private void bindPreview(String mode, String palette) {
        TextView modeBadge = findViewById(R.id.preview_mode_badge);
        TextView paletteLabel = findViewById(R.id.preview_palette_label);
        modeBadge.setText(getModeLabelRes(mode));
        paletteLabel.setText(getPaletteLabelRes(palette));
    }

    private void bindModeSelectors(String currentMode) {
        bindModeCard(R.id.mode_system_card, R.id.mode_system_icon, R.id.mode_system_check,
                Themes.MODE_SYSTEM, currentMode);
        bindModeCard(R.id.mode_light_card, R.id.mode_light_icon, R.id.mode_light_check,
                Themes.MODE_LIGHT, currentMode);
        bindModeCard(R.id.mode_dark_card, R.id.mode_dark_icon, R.id.mode_dark_check,
                Themes.MODE_DARK, currentMode);
        bindModeCard(R.id.mode_amoled_card, R.id.mode_amoled_icon, R.id.mode_amoled_check,
                Themes.MODE_AMOLED, currentMode);
    }

    private void bindModeCard(int cardId, int iconId, int checkId, String mode, String currentMode) {
        MaterialCardView card = findViewById(cardId);
        ImageView icon = findViewById(iconId);
        ImageView check = findViewById(checkId);
        boolean selected = mode.equals(currentMode);

        applySelectionStyle(card, check, selected);
        int iconTint = ViewUtils.getThemeColor(this, selected
                ? androidx.appcompat.R.attr.colorPrimary
                : com.google.android.material.R.attr.colorOnSurfaceVariant);
        icon.setImageTintList(ColorStateList.valueOf(iconTint));

        card.setSelected(selected);
        card.setOnClickListener(v -> {
            if (!mode.equals(Themes.getThemeMode(this))) {
                Themes.saveThemeMode(mode, this);
                AppCompatDelegate.setDefaultNightMode(Themes.getNightMode(this));
                markChangedAndRecreate();
            }
        });
    }

    private void bindPaletteGrid(String currentPalette, boolean isDark) {
        LinearLayout container = findViewById(R.id.palette_grid_container);
        container.removeAllViews();

        List<PaletteOption> options = new ArrayList<>();
        if (DynamicColors.isDynamicColorAvailable()) {
            options.add(new PaletteOption(
                    Themes.PALETTE_DYNAMIC,
                    R.string.theme_palette_dynamic,
                    R.color.venny_indigo_light_primary,
                    R.color.venny_indigo_dark_primary));
        }
        options.add(new PaletteOption(
                Themes.PALETTE_INDIGO,
                R.string.theme_palette_indigo,
                R.color.venny_indigo_light_primary,
                R.color.venny_indigo_dark_primary));
        options.add(new PaletteOption(
                Themes.PALETTE_TEAL,
                R.string.theme_palette_teal,
                R.color.venny_teal_light_primary,
                R.color.venny_teal_dark_primary));
        options.add(new PaletteOption(
                Themes.PALETTE_VIOLET,
                R.string.theme_palette_violet,
                R.color.venny_violet_light_primary,
                R.color.venny_violet_dark_primary));
        options.add(new PaletteOption(
                Themes.PALETTE_ROSE,
                R.string.theme_palette_rose,
                R.color.venny_rose_light_primary,
                R.color.venny_rose_dark_primary));
        options.add(new PaletteOption(
                Themes.PALETTE_EMERALD,
                R.string.theme_palette_emerald,
                R.color.venny_emerald_light_primary,
                R.color.venny_emerald_dark_primary));

        int gapPx = dp(6);
        int bottomGapPx = dp(10);

        for (int i = 0; i < options.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i + 2 < options.size()) {
                rowParams.bottomMargin = bottomGapPx;
            }
            row.setLayoutParams(rowParams);

            row.addView(createPaletteCard(options.get(i), currentPalette, isDark, 0, gapPx));
            if (i + 1 < options.size()) {
                row.addView(createPaletteCard(options.get(i + 1), currentPalette, isDark, gapPx, 0));
            } else {
                View spacer = new View(this);
                LinearLayout.LayoutParams spacerParams = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                spacerParams.setMarginStart(gapPx);
                spacer.setLayoutParams(spacerParams);
                row.addView(spacer);
            }

            container.addView(row);
        }
    }

    private View createPaletteCard(PaletteOption option, String currentPalette, boolean isDark,
                                   int marginStart, int marginEnd) {
        boolean selected = option.key.equals(currentPalette);

        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cardParams.setMarginStart(marginStart);
        cardParams.setMarginEnd(marginEnd);
        card.setLayoutParams(cardParams);
        card.setRadius(dp(20));
        card.setCardElevation(0f);
        card.setClickable(true);
        card.setFocusable(true);
        card.setSelected(selected);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.HORIZONTAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        content.setMinimumHeight(dp(64));
        content.setPaddingRelative(dp(14), dp(12), dp(14), dp(12));

        // Swatch circle built with standard MaterialCardView + checkmark ImageView
        MaterialCardView swatch = new MaterialCardView(this);
        int swatchSize = dp(36);
        LinearLayout.LayoutParams swatchParams = new LinearLayout.LayoutParams(swatchSize, swatchSize);
        swatch.setLayoutParams(swatchParams);
        swatch.setRadius(swatchSize / 2f);
        swatch.setCardElevation(0f);
        swatch.setStrokeWidth(0);

        int swatchColor;
        if (Themes.PALETTE_DYNAMIC.equals(option.key)) {
            if (selected) {
                swatchColor = ViewUtils.getThemeColor(this, androidx.appcompat.R.attr.colorPrimary);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                swatchColor = ContextCompat.getColor(this, isDark
                        ? android.R.color.system_accent1_200
                        : android.R.color.system_accent1_600);
            } else {
                swatchColor = ContextCompat.getColor(this,
                        isDark ? option.darkPrimaryRes : option.lightPrimaryRes);
            }
        } else {
            swatchColor = ContextCompat.getColor(this,
                    isDark ? option.darkPrimaryRes : option.lightPrimaryRes);
        }
        swatch.setCardBackgroundColor(swatchColor);

        ImageView check = new ImageView(this);
        int checkSize = dp(20);
        MaterialCardView.LayoutParams checkParams = new MaterialCardView.LayoutParams(
                checkSize, checkSize, Gravity.CENTER);
        check.setLayoutParams(checkParams);
        check.setImageResource(R.drawable.ic_done);
        int onSwatchTint = Themes.PALETTE_DYNAMIC.equals(option.key) && selected
                ? ViewUtils.getThemeColor(this, com.google.android.material.R.attr.colorOnPrimary)
                : ContextCompat.getColor(this, isDark ? R.color.black : R.color.white);
        check.setImageTintList(ColorStateList.valueOf(onSwatchTint));
        check.setVisibility(selected ? View.VISIBLE : View.GONE);
        swatch.addView(check);

        TextView label = new TextView(this);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        labelParams.setMarginStart(dp(12));
        label.setLayoutParams(labelParams);
        label.setText(option.labelRes);
        label.setMaxLines(2);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_LabelLarge);
        label.setTextColor(ViewUtils.getThemeColor(this, selected
                ? com.google.android.material.R.attr.colorOnPrimaryContainer
                : com.google.android.material.R.attr.colorOnSurface));

        content.addView(swatch);
        content.addView(label);
        card.addView(content);

        applyCardContainerStyle(card, selected);
        card.setOnClickListener(v -> {
            if (!option.key.equals(Themes.getPalette(this))) {
                Themes.savePalette(option.key, this);
                markChangedAndRecreate();
            }
        });

        return card;
    }

    private void bindNavigationToggle() {
        MaterialButtonToggleGroup toggleGroup = findViewById(R.id.navigation_mode_toggle);
        int selectedId = AppSettings.isTopTabsNavigation(this)
                ? R.id.navigation_mode_top_tabs_btn
                : R.id.navigation_mode_drawer_btn;
        toggleGroup.check(selectedId);

        toggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            String newMode = checkedId == R.id.navigation_mode_drawer_btn
                    ? AppSettings.NAVIGATION_MODE_DRAWER
                    : AppSettings.NAVIGATION_MODE_TOP_TABS;
            if (!newMode.equals(AppSettings.getNavigationMode(this))) {
                AppSettings.saveNavigationMode(newMode, this);
                mChanged = true;
                setResult(RESULT_OK);
            }
        });
    }

    private void applySelectionStyle(MaterialCardView card, ImageView check, boolean selected) {
        applyCardContainerStyle(card, selected);
        check.setVisibility(selected ? View.VISIBLE : View.GONE);
    }

    private void applyCardContainerStyle(MaterialCardView card, boolean selected) {
        int bgColor = ViewUtils.getThemeColor(this, selected
                ? com.google.android.material.R.attr.colorPrimaryContainer
                : com.google.android.material.R.attr.colorSurfaceContainerLow);
        int strokeColor = ViewUtils.getThemeColor(this, selected
                ? androidx.appcompat.R.attr.colorPrimary
                : com.google.android.material.R.attr.colorOutlineVariant);
        card.setCardBackgroundColor(bgColor);
        card.setStrokeColor(strokeColor);
        card.setStrokeWidth(selected ? dp(2) : dp(1));
    }

    private void markChangedAndRecreate() {
        mChanged = true;
        setResult(RESULT_OK);
        recreate();
    }

    @StringRes
    private int getModeLabelRes(String mode) {
        switch (mode) {
            case Themes.MODE_LIGHT:
                return R.string.theme_mode_light;
            case Themes.MODE_DARK:
                return R.string.theme_mode_dark;
            case Themes.MODE_AMOLED:
                return R.string.theme_mode_amoled;
            case Themes.MODE_SYSTEM:
            default:
                return R.string.theme_mode_system;
        }
    }

    @StringRes
    private int getPaletteLabelRes(String palette) {
        switch (palette) {
            case Themes.PALETTE_DYNAMIC:
                return R.string.theme_palette_dynamic;
            case Themes.PALETTE_TEAL:
                return R.string.theme_palette_teal;
            case Themes.PALETTE_VIOLET:
                return R.string.theme_palette_violet;
            case Themes.PALETTE_ROSE:
                return R.string.theme_palette_rose;
            case Themes.PALETTE_EMERALD:
                return R.string.theme_palette_emerald;
            case Themes.PALETTE_INDIGO:
            default:
                return R.string.theme_palette_indigo;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
