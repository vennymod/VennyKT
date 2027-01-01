package com.venny.kerneltune.utils;

import androidx.appcompat.app.AppCompatDelegate;

import com.venny.kerneltune.R;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ThemesTest {

    @Test
    public void resolveThemeModeDefaultsToSystem() {
        assertEquals(Themes.MODE_SYSTEM, Themes.resolveThemeMode(null));
        assertEquals(Themes.MODE_SYSTEM, Themes.resolveThemeMode("unknown"));
        assertEquals(Themes.MODE_LIGHT, Themes.resolveThemeMode(Themes.MODE_LIGHT));
        assertEquals(Themes.MODE_DARK, Themes.resolveThemeMode(Themes.MODE_DARK));
        assertEquals(Themes.MODE_AMOLED, Themes.resolveThemeMode(Themes.MODE_AMOLED));
    }

    @Test
    public void resolvePaletteDefaultsToIndigo() {
        assertEquals(Themes.PALETTE_INDIGO, Themes.resolvePalette(null));
        assertEquals(Themes.PALETTE_INDIGO, Themes.resolvePalette("invalid"));
        assertEquals(Themes.PALETTE_DYNAMIC, Themes.resolvePalette(Themes.PALETTE_DYNAMIC));
        assertEquals(Themes.PALETTE_TEAL, Themes.resolvePalette(Themes.PALETTE_TEAL));
        assertEquals(Themes.PALETTE_VIOLET, Themes.resolvePalette(Themes.PALETTE_VIOLET));
        assertEquals(Themes.PALETTE_ROSE, Themes.resolvePalette(Themes.PALETTE_ROSE));
        assertEquals(Themes.PALETTE_EMERALD, Themes.resolvePalette(Themes.PALETTE_EMERALD));
    }

    @Test
    public void resolveNightModeMapsAllModes() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
                Themes.resolveNightMode(Themes.MODE_SYSTEM));
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO,
                Themes.resolveNightMode(Themes.MODE_LIGHT));
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES,
                Themes.resolveNightMode(Themes.MODE_DARK));
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES,
                Themes.resolveNightMode(Themes.MODE_AMOLED));
    }

    @Test
    public void resolveThemeResReturnsExpectedPaletteAndModeStyles() {
        assertEquals(R.style.Theme_VennyKT_Default_Light,
                Themes.resolveThemeRes(Themes.PALETTE_INDIGO, Themes.MODE_LIGHT));
        assertEquals(R.style.Theme_VennyKT_Default_Dark,
                Themes.resolveThemeRes(Themes.PALETTE_INDIGO, Themes.MODE_DARK));
        assertEquals(R.style.Theme_VennyKT_Default_Amoled,
                Themes.resolveThemeRes(Themes.PALETTE_INDIGO, Themes.MODE_AMOLED));
        assertEquals(R.style.Theme_VennyKT_Dynamic,
                Themes.resolveThemeRes(Themes.PALETTE_DYNAMIC, Themes.MODE_SYSTEM));
        assertEquals(R.style.Theme_VennyKT_Teal_Dark,
                Themes.resolveThemeRes(Themes.PALETTE_TEAL, Themes.MODE_DARK));
        assertEquals(R.style.Theme_VennyKT_Violet_Amoled,
                Themes.resolveThemeRes(Themes.PALETTE_VIOLET, Themes.MODE_AMOLED));
        assertEquals(R.style.Theme_VennyKT_Rose_Light,
                Themes.resolveThemeRes(Themes.PALETTE_ROSE, Themes.MODE_LIGHT));
        assertEquals(R.style.Theme_VennyKT_Emerald_Dark,
                Themes.resolveThemeRes(Themes.PALETTE_EMERALD, Themes.MODE_DARK));
    }
}
