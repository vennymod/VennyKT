/*
 * Copyright (C) 2018 Willi Ye <williye97@gmail.com>
 *
 * This file is part of Kernel Adiutor.
 *
 * Kernel Adiutor is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Kernel Adiutor is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Kernel Adiutor.  If not, see <http://www.gnu.org/licenses/>.
 *
 */
package com.venny.kerneltune.utils;

import android.content.Context;
import androidx.fragment.app.Fragment;

import com.venny.kerneltune.R;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Created by willi on 11.03.18.
 */

public class AppSettings {

    public static final String NAVIGATION_MODE_TOP_TABS = "top_tabs";
    public static final String NAVIGATION_MODE_DRAWER = "drawer";

    private static final String NAVIGATION_MODE = "navigation_mode";
    private static final String FORCE_ENGLISH = "forceenglish";
    private static final String PASSWORD = "password";
    private static final String PASSWORD_HASH_PREFIX = "pbkdf2$";
    private static final int PASSWORD_SALT_BYTES = 16;
    private static final int PASSWORD_HASH_ITERATIONS = 100_000;
    private static final int PASSWORD_HASH_KEY_BITS = 256;
    private static final String FRAGMENT_ENABLED_POSTFIX = "%s_enabled";
    private static final String CPUSPY_OFFSETS_PREFIX = "offsets%d";
    private static final String BANNER_SIZE = "banner_size";
    private static final String HIDE_BANNER = "hide_banner";
    private static final String FORCE_CARDS = "forcecards";
    private static final String CORE_CTL_MIN_CPUS_BIG = "core_ctl_min_cpus_big";
    private static final String INITD_ONBOOT = "initd_onboot";
    private static final String SHOW_TASKER_TOAST = "showtaskertoast";
    private static final String RECOVERY_OPTION = "recovery_option";
    private static final String KGAMMA_PROFILE = "kgamma_profile";
    private static final String GAMMA_CONTROL_PROFILE = "gamma_control_profile";
    private static final String DSI_PANEL_PROFILE = "dsi_panel_profile";
    private static final String DATA_SHARING = "data_sharing";
    private static final String SECTION_ICONS = "section_icons";
    private static final String FRAGMENT_OPENED_POSTFIX = "%s_opened";
    private static final String FINGERPRINT = "fingerprint";
    private static final String APPLY_ON_BOOT_DELAY = "applyonbootdelay";
    private static final String APPLY_ON_BOOT_HIDE = "applyonboothide";
    private static final String APPLY_ON_BOOT_CONFIRMATION_NOTIFICATION = "applyonbootconfirmationnotification";
    private static final String APPLY_ON_BOOT_TOAST = "applyonboottoast";
    private static final String APPLY_ON_BOOT_SCRIPT = "applyonbootscript";
    private static final String PREVIEW_PICTURE = "previewpicture";
    private static final String PREVIEW_PICTURE_EMPTY = "previewpictureempty";

    public static boolean getBoolean(String key, boolean defaults, Context context) {
        return Prefs.getBoolean(key, defaults, context);
    }

    public static void saveBoolean(String key, boolean value, Context context) {
        Prefs.saveBoolean(key, value, context);
    }

    public static int getInt(String key, int defaults, Context context) {
        return Prefs.getInt(key, defaults, context);
    }

    public static void saveInt(String key, int value, Context context) {
        Prefs.saveInt(key, value, context);
    }

    public static String getString(String key, String defaults, Context context) {
        return Prefs.getString(key, defaults, context);
    }

    public static void saveString(String key, String value, Context context) {
        Prefs.saveString(key, value, context);
    }

    public static void remove (String name, Context context){
        Prefs.remove(name, context);
    }

    public static boolean isForceEnglish(Context context) {
        return Prefs.getBoolean(FORCE_ENGLISH, false, context);
    }

    public static String getPassword(Context context) {
        return Prefs.getString(PASSWORD, "", context);
    }

    public static void savePassword(String plainPassword, Context context) {
        Prefs.saveString(PASSWORD, hashPassword(plainPassword), context);
    }

    public static String hashPassword(String plainPassword) {
        byte[] salt = new byte[PASSWORD_SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        byte[] hash = derivePasswordKey(plainPassword, salt);
        Base64.Encoder encoder = Base64.getEncoder();
        return PASSWORD_HASH_PREFIX + encoder.encodeToString(salt) + "$" + encoder.encodeToString(hash);
    }

    public static boolean verifyPassword(String plainPassword, String storedHash) {
        if (plainPassword == null || storedHash == null || !storedHash.startsWith(PASSWORD_HASH_PREFIX)) {
            return false;
        }
        String[] parts = storedHash.split("\\$", 3);
        if (parts.length != 3) {
            return false;
        }
        try {
            Base64.Decoder decoder = Base64.getDecoder();
            byte[] salt = decoder.decode(parts[1]);
            byte[] expected = decoder.decode(parts[2]);
            byte[] actual = derivePasswordKey(plainPassword, salt);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derivePasswordKey(String plainPassword, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(
                plainPassword.toCharArray(), salt, PASSWORD_HASH_ITERATIONS, PASSWORD_HASH_KEY_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2WithHmacSHA256 unavailable", e);
        } finally {
            spec.clearPassword();
        }
    }

    public static void resetPassword(Context context) {
        Prefs.remove(PASSWORD, context);
    }

    public static boolean isFragmentEnabled(Class<? extends Fragment> fragmentClass,
                                            Context context) {
        return Prefs.getBoolean(String.format(FRAGMENT_ENABLED_POSTFIX,
                fragmentClass.getSimpleName()), true, context);
    }

    public static String getCpuSpyOffsets(int core, Context context) {
        return Prefs.getString(String.format(CPUSPY_OFFSETS_PREFIX, core),
                "", context);
    }

    public static void saveCpuSpyOffsets(String offsets, int core, Context context) {
        Prefs.saveString(String.format(CPUSPY_OFFSETS_PREFIX, core), offsets, context);
    }

    public static int getBannerSize(Context context) {
        int min = Math.round(context.getResources().getDimension(R.dimen.banner_min_height));
        int max = Math.round(context.getResources().getDimension(R.dimen.banner_max_height));

        int height = Prefs.getInt(BANNER_SIZE, Math.round(context.getResources().getDimension(
                R.dimen.banner_default_height)), context);
        if (height > max) {
            height = max;
            Prefs.saveInt(BANNER_SIZE, max, context);
        } else if (height < min) {
            height = min;
            Prefs.saveInt(BANNER_SIZE, min, context);
        }

        return height;
    }

    public static void saveBannerSize(int height, Context context) {
        Prefs.saveInt(BANNER_SIZE, height, context);
    }

    public static boolean isHideBanner(Context context) {
        return Prefs.getBoolean(HIDE_BANNER, false, context);
    }

    public static boolean isForceCards(Context context) {
        return Prefs.getBoolean(FORCE_CARDS, false, context);
    }

    public static int getCoreCtlMinCpusBig(Context context) {
        return Prefs.getInt(CORE_CTL_MIN_CPUS_BIG, 2, context);
    }

    public static void saveCoreCtlMinCpusBig(int cores, Context context) {
        Prefs.saveInt(CORE_CTL_MIN_CPUS_BIG, cores, context);
    }

    public static void resetCoreCtlMinCpusBig(Context context) {
        Prefs.remove(CORE_CTL_MIN_CPUS_BIG, context);
    }

    public static boolean isInitdOnBoot(Context context) {
        return Prefs.getBoolean(INITD_ONBOOT, false, context);
    }

    public static void saveInitdOnBoot(boolean enabled, Context context) {
        Prefs.saveBoolean(INITD_ONBOOT, enabled, context);
    }

    public static boolean isShowTaskerToast(Context context) {
        return Prefs.getBoolean(SHOW_TASKER_TOAST, true, context);
    }

    public static void saveShowTaskerToast(boolean enabled, Context context) {
        Prefs.saveBoolean(SHOW_TASKER_TOAST, enabled, context);
    }

    public static int getRecoveryOption(Context context) {
        return Prefs.getInt(RECOVERY_OPTION, 1, context);
    }

    public static void saveRecoveryOption(int value, Context context) {
        Prefs.saveInt(RECOVERY_OPTION, value, context);
    }

    public static int getKGammaProfile(Context context) {
        return Prefs.getInt(KGAMMA_PROFILE, -1, context);
    }

    public static void saveKGammaProfile(int value, Context context) {
        Prefs.saveInt(KGAMMA_PROFILE, value, context);
    }

    public static int getGammaControlProfile(Context context) {
        return Prefs.getInt(GAMMA_CONTROL_PROFILE, -1, context);
    }

    public static void saveGammaControlProfile(int value, Context context) {
        Prefs.saveInt(GAMMA_CONTROL_PROFILE, value, context);
    }

    public static int getDsiPanelProfile(Context context) {
        return Prefs.getInt(DSI_PANEL_PROFILE, -1, context);
    }

    public static void saveDsiPanelProfile(int value, Context context) {
        Prefs.saveInt(DSI_PANEL_PROFILE, value, context);
    }

    public static boolean isDataSharing(Context context) {
        return Prefs.getBoolean(DATA_SHARING, false, context);
    }

    public static void saveDataSharing(boolean enabled, Context context) {
        Prefs.saveBoolean(DATA_SHARING, enabled, context);
    }

    public static boolean isSectionIcons(Context context) {
        return (Prefs.getBoolean(SECTION_ICONS, true, context));
    }

    public static void saveSectionIcons(boolean enabled, Context context) {
        Prefs.saveBoolean(SECTION_ICONS, enabled, context);
    }

    public static String getNavigationMode(Context context) {
        String mode = Prefs.getString(NAVIGATION_MODE, NAVIGATION_MODE_TOP_TABS, context);
        return NAVIGATION_MODE_DRAWER.equals(mode) ? NAVIGATION_MODE_DRAWER : NAVIGATION_MODE_TOP_TABS;
    }

    public static void saveNavigationMode(String mode, Context context) {
        String resolved = NAVIGATION_MODE_DRAWER.equals(mode)
                ? NAVIGATION_MODE_DRAWER : NAVIGATION_MODE_TOP_TABS;
        Prefs.saveString(NAVIGATION_MODE, resolved, context);
    }

    public static boolean isTopTabsNavigation(Context context) {
        return NAVIGATION_MODE_TOP_TABS.equals(getNavigationMode(context));
    }

    public static String getThemeMode(Context context) {
        return Themes.getThemeMode(context);
    }

    public static void saveThemeMode(String mode, Context context) {
        Themes.saveThemeMode(mode, context);
    }

    public static String getColorPalette(Context context) {
        return Themes.getPalette(context);
    }

    public static void saveColorPalette(String palette, Context context) {
        Themes.savePalette(palette, context);
    }

    public static int getFragmentOpened(Class<? extends Fragment> fragmentClass,
                                        Context context) {
        return Prefs.getInt(String.format(FRAGMENT_OPENED_POSTFIX,
                fragmentClass.getSimpleName()), 0, context);
    }

    public static void saveFragmentOpened(Class<? extends Fragment> fragmentClass, int value,
                                          Context context) {
        Prefs.saveInt(String.format(FRAGMENT_OPENED_POSTFIX,
                fragmentClass.getSimpleName()), value, context);
    }

    public static boolean isFingerprint(Context context) {
        return Prefs.getBoolean(FINGERPRINT, false, context);
    }

    public static int getApplyOnBootDelay(Context context) {
        return Utils.strToInt(Prefs.getString(
                APPLY_ON_BOOT_DELAY, "10", context));
    }

    public static boolean isApplyOnBootHide(Context context) {
        return Prefs.getBoolean(APPLY_ON_BOOT_HIDE, false, context);
    }

    public static boolean isApplyOnBootConfirmationNotification(Context context) {
        return Prefs.getBoolean(APPLY_ON_BOOT_CONFIRMATION_NOTIFICATION, true, context);
    }

    public static boolean isApplyOnBootToast(Context context) {
        return Prefs.getBoolean(APPLY_ON_BOOT_TOAST, false, context);
    }

    public static boolean isApplyOnBootScript(Context context) {
        return Prefs.getBoolean(APPLY_ON_BOOT_SCRIPT, false, context);
    }

    public static String getPreviewPicture(Context context) {
        return Prefs.getString(PREVIEW_PICTURE, null, context);
    }

    public static boolean isPreviewPictureEmpty(Context context){
        return Prefs.getBoolean(PREVIEW_PICTURE_EMPTY, false, context);
    }

    public static void setPreviewPictureEmpty(boolean isEmpty, Context context){
        Prefs.saveBoolean(PREVIEW_PICTURE_EMPTY, isEmpty, context);
    }

    public static void savePreviewPicture(String uri, Context context) {
        Prefs.saveString(PREVIEW_PICTURE, uri, context);
    }

    public static void resetPreviewPicture(Context context) {
        Prefs.remove(PREVIEW_PICTURE, context);
    }
}
