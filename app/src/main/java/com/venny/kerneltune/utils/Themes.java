package com.venny.kerneltune.utils;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;

import androidx.annotation.ColorRes;
import androidx.annotation.StyleRes;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.color.DynamicColors;
import com.venny.kerneltune.R;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class Themes {

    public static final String MODE_SYSTEM = "system";
    public static final String MODE_LIGHT = "light";
    public static final String MODE_DARK = "dark";
    public static final String MODE_AMOLED = "amoled";

    public static final String PALETTE_DYNAMIC = "dynamic";
    public static final String PALETTE_INDIGO = "indigo";
    public static final String PALETTE_TEAL = "teal";
    public static final String PALETTE_VIOLET = "violet";
    public static final String PALETTE_ROSE = "rose";
    public static final String PALETTE_EMERALD = "emerald";

    static final String THEME_MODE_PREF_KEY = "theme_mode";
    static final String COLOR_PALETTE_PREF_KEY = "color_palette";

    // Legacy preference keys kept only for migrating / reading baseline Stage 3A preferences.
    private static final String LEGACY_THEME_PREF_KEY = "application_theme";
    private static final String LEGACY_DARK_THEME_PREF_KEY = "darktheme";
    private static final String LEGACY_DARK_THEME_MODE_PREF_KEY = "darkthememode";

    public static final List<String> sPrimaryColors = Collections.unmodifiableList(Arrays.asList(
            "defaultPrimary",
            "tealPrimary",
            "purplePrimary",
            "pinkPrimary",
            "greenPrimary"
    ));

    public static final List<String> sAccentColors = Collections.unmodifiableList(Arrays.asList(
            "blueAccent",
            "defaultAccent",
            "orangeAccent",
            "blue_greyAccent"
    ));

    public static class Theme {
        private final String mPrimary;
        private final String mAccent;
        @StyleRes
        private final int mStyle;

        public Theme(String primary, String accent, @StyleRes int style) {
            mPrimary = primary;
            mAccent = accent;
            mStyle = style;
        }

        @StyleRes
        public int getStyle() {
            return mStyle;
        }

        @Override
        public String toString() {
            return mPrimary + ";" + mAccent;
        }
    }

    public static String resolveThemeMode(String rawMode) {
        if (MODE_LIGHT.equals(rawMode) || MODE_DARK.equals(rawMode) || MODE_AMOLED.equals(rawMode)) {
            return rawMode;
        }
        return MODE_SYSTEM;
    }

    public static String resolvePalette(String rawPalette) {
        if (PALETTE_DYNAMIC.equals(rawPalette)
                || PALETTE_TEAL.equals(rawPalette)
                || PALETTE_VIOLET.equals(rawPalette)
                || PALETTE_ROSE.equals(rawPalette)
                || PALETTE_EMERALD.equals(rawPalette)) {
            return rawPalette;
        }
        return PALETTE_INDIGO;
    }

    public static int resolveNightMode(String themeMode) {
        switch (resolveThemeMode(themeMode)) {
            case MODE_LIGHT:
                return AppCompatDelegate.MODE_NIGHT_NO;
            case MODE_DARK:
            case MODE_AMOLED:
                return AppCompatDelegate.MODE_NIGHT_YES;
            case MODE_SYSTEM:
            default:
                return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
    }

    @StyleRes
    public static int resolveThemeRes(String palette, String themeMode) {
        String resolvedPalette = resolvePalette(palette);
        String resolvedMode = resolveThemeMode(themeMode);

        switch (resolvedPalette) {
            case PALETTE_DYNAMIC:
                return pickModeStyle(resolvedMode,
                        R.style.Theme_VennyKT_Dynamic,
                        R.style.Theme_VennyKT_Dynamic_Light,
                        R.style.Theme_VennyKT_Dynamic_Dark,
                        R.style.Theme_VennyKT_Dynamic_Amoled);
            case PALETTE_TEAL:
                return pickModeStyle(resolvedMode,
                        R.style.Theme_VennyKT_Teal,
                        R.style.Theme_VennyKT_Teal_Light,
                        R.style.Theme_VennyKT_Teal_Dark,
                        R.style.Theme_VennyKT_Teal_Amoled);
            case PALETTE_VIOLET:
                return pickModeStyle(resolvedMode,
                        R.style.Theme_VennyKT_Violet,
                        R.style.Theme_VennyKT_Violet_Light,
                        R.style.Theme_VennyKT_Violet_Dark,
                        R.style.Theme_VennyKT_Violet_Amoled);
            case PALETTE_ROSE:
                return pickModeStyle(resolvedMode,
                        R.style.Theme_VennyKT_Rose,
                        R.style.Theme_VennyKT_Rose_Light,
                        R.style.Theme_VennyKT_Rose_Dark,
                        R.style.Theme_VennyKT_Rose_Amoled);
            case PALETTE_EMERALD:
                return pickModeStyle(resolvedMode,
                        R.style.Theme_VennyKT_Emerald,
                        R.style.Theme_VennyKT_Emerald_Light,
                        R.style.Theme_VennyKT_Emerald_Dark,
                        R.style.Theme_VennyKT_Emerald_Amoled);
            case PALETTE_INDIGO:
            default:
                return pickModeStyle(resolvedMode,
                        R.style.Theme_VennyKT_Default,
                        R.style.Theme_VennyKT_Default_Light,
                        R.style.Theme_VennyKT_Default_Dark,
                        R.style.Theme_VennyKT_Default_Amoled);
        }
    }

    @StyleRes
    private static int pickModeStyle(String mode,
                                     @StyleRes int systemRes,
                                     @StyleRes int lightRes,
                                     @StyleRes int darkRes,
                                     @StyleRes int amoledRes) {
        switch (mode) {
            case MODE_LIGHT:
                return lightRes;
            case MODE_DARK:
                return darkRes;
            case MODE_AMOLED:
                return amoledRes;
            case MODE_SYSTEM:
            default:
                return systemRes;
        }
    }

    public static String getThemeMode(Context context) {
        if (Prefs.contains(THEME_MODE_PREF_KEY, context)) {
            return resolveThemeMode(Prefs.getString(THEME_MODE_PREF_KEY, MODE_SYSTEM, context));
        }
        if (Prefs.contains(LEGACY_DARK_THEME_PREF_KEY, context)) {
            boolean legacyDark = Prefs.getBoolean(LEGACY_DARK_THEME_PREF_KEY, false, context);
            if (!legacyDark) {
                return MODE_LIGHT;
            }
            return "black".equals(Prefs.getString(LEGACY_DARK_THEME_MODE_PREF_KEY, "dark", context))
                    ? MODE_AMOLED : MODE_DARK;
        }
        return MODE_SYSTEM;
    }

    public static void saveThemeMode(String mode, Context context) {
        String resolved = resolveThemeMode(mode);
        Prefs.saveString(THEME_MODE_PREF_KEY, resolved, context);
        Prefs.saveBoolean(LEGACY_DARK_THEME_PREF_KEY,
                MODE_DARK.equals(resolved) || MODE_AMOLED.equals(resolved), context);
        Prefs.saveString(LEGACY_DARK_THEME_MODE_PREF_KEY,
                MODE_AMOLED.equals(resolved) ? "black" : "dark", context);
    }

    public static String getPalette(Context context) {
        return resolvePalette(Prefs.getString(COLOR_PALETTE_PREF_KEY, PALETTE_INDIGO, context));
    }

    public static void savePalette(String palette, Context context) {
        Prefs.saveString(COLOR_PALETTE_PREF_KEY, resolvePalette(palette), context);
    }

    public static int getNightMode(Context context) {
        return resolveNightMode(getThemeMode(context));
    }

    public static boolean isAmoledBlack(Context context) {
        return MODE_AMOLED.equals(getThemeMode(context));
    }

    public static boolean isDarkTheme(Context context) {
        String mode = getThemeMode(context);
        if (MODE_DARK.equals(mode) || MODE_AMOLED.equals(mode)) {
            return true;
        }
        if (MODE_LIGHT.equals(mode)) {
            return false;
        }
        Context appContext = context.getApplicationContext();
        Configuration config = (appContext != null ? appContext : context).getResources().getConfiguration();
        int uiMode = config.uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return uiMode == Configuration.UI_MODE_NIGHT_YES;
    }

    public static boolean isDynamicEnabled(Context context) {
        return PALETTE_DYNAMIC.equals(getPalette(context))
                && DynamicColors.isDynamicColorAvailable();
    }

    @StyleRes
    public static int getThemeRes(Context context) {
        String mode = getThemeMode(context);
        String effectiveMode = MODE_SYSTEM.equals(mode)
                ? (isDarkTheme(context) ? MODE_DARK : MODE_LIGHT)
                : mode;
        return resolveThemeRes(getPalette(context), effectiveMode);
    }

    @StyleRes
    public static int applyTheme(Activity activity) {
        AppCompatDelegate.setDefaultNightMode(getNightMode(activity));
        Utils.DARK_THEME = isDarkTheme(activity);
        Utils.AMOLED_DARK_THEME = isAmoledBlack(activity);
        int themeRes = getThemeRes(activity);
        activity.setTheme(themeRes);
        return themeRes;
    }

    // ========================================================================
    // Stage 3A baseline compatibility methods for BaseActivity & SettingsFragment
    // ========================================================================

    public static Theme getTheme(Context context, boolean darktheme, boolean amoledDarkTheme) {
        String palette = getPalette(context);
        String mode = amoledDarkTheme ? MODE_AMOLED : (darktheme ? MODE_DARK : MODE_LIGHT);
        return new Theme(getPrimaryColor(context), getAccentColor(context),
                resolveThemeRes(palette, mode));
    }

    public static void savePrimaryColor(String color, Context context) {
        savePalette(paletteForPrimaryColor(color), context);
        Prefs.saveString(LEGACY_THEME_PREF_KEY, color + ";" + getAccentColor(context), context);
    }

    public static void saveAccentColor(String color, Context context) {
        Prefs.saveString(LEGACY_THEME_PREF_KEY, getPrimaryColor(context) + ";" + color, context);
    }

    public static String getPrimaryColor(Context context) {
        switch (getPalette(context)) {
            case PALETTE_TEAL:
                return "tealPrimary";
            case PALETTE_VIOLET:
                return "purplePrimary";
            case PALETTE_ROSE:
                return "pinkPrimary";
            case PALETTE_EMERALD:
                return "greenPrimary";
            case PALETTE_DYNAMIC:
            case PALETTE_INDIGO:
            default:
                return "defaultPrimary";
        }
    }

    public static String getAccentColor(Context context) {
        String saved = Prefs.getString(LEGACY_THEME_PREF_KEY, "defaultPrimary;blueAccent", context);
        int sep = saved.indexOf(';');
        return sep >= 0 && sep + 1 < saved.length() ? saved.substring(sep + 1) : "blueAccent";
    }

    @ColorRes
    public static int getColor(String color, Context context) {
        return context.getResources().getIdentifier(color, "color", context.getPackageName());
    }

    private static String paletteForPrimaryColor(String color) {
        if ("tealPrimary".equals(color)) {
            return PALETTE_TEAL;
        }
        if ("purplePrimary".equals(color)) {
            return PALETTE_VIOLET;
        }
        if ("pinkPrimary".equals(color)) {
            return PALETTE_ROSE;
        }
        if ("greenPrimary".equals(color)) {
            return PALETTE_EMERALD;
        }
        return PALETTE_INDIGO;
    }
}
