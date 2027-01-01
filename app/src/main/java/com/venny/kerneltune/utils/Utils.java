/*
 * Copyright (C) 2015-2017 Willi Ye <williye97@gmail.com>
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

import android.app.Activity;
import android.app.ActivityManager;
import android.app.UiModeManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.database.Cursor;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.Settings;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import androidx.annotation.StringRes;
import androidx.core.view.ViewCompat;
import android.text.Html;
import android.util.Base64;
import android.view.Display;
import android.view.View;
import android.widget.Toast;

import com.venny.kerneltune.BuildConfig;
import com.venny.kerneltune.R;
import com.venny.kerneltune.activities.StartActivity;
import com.venny.kerneltune.activities.StartActivityMaterial;
import com.venny.kerneltune.utils.root.RootFile;
import com.venny.kerneltune.utils.root.RootUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Created by willi on 14.04.16.
 */
public class Utils {

    public static boolean DARK_THEME;
    public static boolean AMOLED_DARK_THEME;

    public static String appVersion(){
        return BuildConfig.VERSION_NAME;
    }

    public static void changelogDialog(Context context) {
        String versionName = appVersion();
        StringBuilder changelog = new StringBuilder();
        try {
            JSONObject jsonObject = new JSONObject(readAssetFile(context, "update.json"));
            JSONArray rel = (JSONArray) jsonObject.get("releaseNotes");
            for (int i = 0; i < rel.length(); ++i) {
                changelog.append(rel.getString(i).trim());
                if (i != rel.length() - 1)
                    changelog.append(System.getProperty("line.separator"));
            }
        } catch (JSONException ignored) {
            Log.e("Can't read changelog, no release information provided");
        }
        MaterialAlertDialogBuilder alert = new MaterialAlertDialogBuilder(context);
        alert.setTitle(String.format(context.getString(R.string.changelog), versionName ));
        alert.setMessage(changelog.toString());
        alert.setPositiveButton(context.getString(R.string.close), (dialog, id) -> {
            AppSettings.saveBoolean("show_changelog", false, context);
        });

        alert.show();
    }

    public static void startService(Context context, Intent intent) {
        context.startForegroundService(intent);
    }

    public static String upperCaseEachWord(String text) {
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            if (i == 0) {
                chars[i] = Character.toUpperCase(chars[0]);
            } else if (Character.isWhitespace(chars[i]) && i != chars.length - 1) {
                chars[i + 1] = Character.toUpperCase(chars[i + 1]);
            }
        }

        return new String(chars);
    }

    public static boolean isScreenOn(Context context) {
        DisplayManager dm = (DisplayManager) context.getSystemService(Context.DISPLAY_SERVICE);
        for (Display display : dm.getDisplays()) {
            if (display.getState() != Display.STATE_OFF) {
                return true;
            }
        }
        return false;
    }

    public static String getRandomString(int length) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        StringBuilder text = new StringBuilder();
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        for (int i = 0; i < length; i++) {
            text.append(chars.charAt(random.nextInt(chars.length())));
        }
        return text.toString();
    }

    public static long computeSHAHash(String password) throws Exception {
        long begin = System.nanoTime();
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-1");
        messageDigest.update(password.getBytes(StandardCharsets.US_ASCII));
        byte[] data = messageDigest.digest();
        Base64.encodeToString(data, 0, data.length, 0);
        return System.nanoTime() - begin;
    }

    public static String getAndroidId(Context context) {
        String id;
        if ((id = Prefs.getString("android_id", "", context)).isEmpty()) {
            Prefs.saveString("android_id", id = Settings.Secure.getString(context.getContentResolver(),
                    Settings.Secure.ANDROID_ID), context);
        }
        return id;
    }

    public static boolean isTv(Context context) {
        return ((UiModeManager) context.getSystemService(Context.UI_MODE_SERVICE))
                .getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION;
    }

    public static void setupStartActivity(Context context) {
        PackageManager pm = context.getPackageManager();
        if (Utils.hideStartActivity()) {
            setComponentEnabled(pm, new ComponentName(context, StartActivity.class),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED);
            setComponentEnabled(pm, new ComponentName(context, StartActivityMaterial.class),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED);
        } else {
            setStartActivity(Prefs.getBoolean("materialicon", false, context), context);
        }
    }

    public static void setStartActivity(boolean material, Context context) {
        PackageManager pm = context.getPackageManager();
        setComponentEnabled(pm, new ComponentName(context, StartActivity.class),
                material ? PackageManager.COMPONENT_ENABLED_STATE_DISABLED :
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED);
        setComponentEnabled(pm, new ComponentName(context, StartActivityMaterial.class),
                material ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED :
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED);
    }

    private static void setComponentEnabled(PackageManager pm, ComponentName component, int state) {
        if (pm.getComponentEnabledSetting(component) != state) {
            pm.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP);
        }
    }

    public static boolean hideStartActivity() {
        return "true".equals(RootUtils.getProp("ro.kerneladiutor.hide"));
    }

    public static boolean isServiceRunning(Class<?> serviceClass, Context context) {
        ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        for (ActivityManager.RunningServiceInfo service : manager.getRunningServices(Integer.MAX_VALUE)) {
            if (serviceClass.getName().equals(service.service.getClassName())) {
                return true;
            }
        }
        return false;
    }

    public static String decodeString(String text) {
        return new String(Base64.decode(text, Base64.DEFAULT), StandardCharsets.UTF_8);
    }

    public static String encodeString(String text) {
        return Base64.encodeToString(text.getBytes(StandardCharsets.UTF_8), Base64.DEFAULT);
    }

    public static boolean hasCMSDK() {
        return cyanogenmod.os.Build.CM_VERSION.SDK_INT >= cyanogenmod.os.Build.CM_VERSION_CODES.APRICOT;
    }

    public static CharSequence htmlFrom(String text) {
        return Html.fromHtml(text, Html.FROM_HTML_MODE_LEGACY);
    }

    public static String getPath(Uri uri, Context context) {
        String path = null;
        String[] filePathColumn = {MediaStore.Images.Media.DATA};
        Cursor cursor = context.getContentResolver().query(uri, filePathColumn, null, null, null);
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                int columnIndex = cursor.getColumnIndex(filePathColumn[0]);
                path = cursor.getString(columnIndex);
            }
            cursor.close();
        }
        return path;
    }

    public static String getExternalStorage() {
        String path = RootUtils.runCommand("echo ${SECONDARY_STORAGE%%:*}");
        return path.contains("/") ? path : null;
    }

    public static String getInternalDataStorage() {
        return Environment.getExternalStorageDirectory().toString() + "/VennyKT";
    }

    // MD5 code from
    // https://github.com/CyanogenMod/android_packages_apps_CMUpdater/blob/cm-12.1/src/com/cyanogenmod/updater/utils/MD5.java
    public static boolean checkMD5(String md5, File updateFile) {
        if (md5 == null || updateFile == null || md5.isEmpty()) {
            Log.e("MD5 string empty or updateFile null");
            return false;
        }

        String calculatedDigest = calculateMD5(updateFile);
        if (calculatedDigest == null) {
            Log.e("calculatedDigest null");
            return false;
        }

        return calculatedDigest.equalsIgnoreCase(md5);
    }

    private static String calculateMD5(File updateFile) {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("MD5");
        } catch (NoSuchAlgorithmException e) {
            Log.e("Exception while getting digest " + e.getMessage());
            return null;
        }

        byte[] buffer = new byte[8192];
        int read;
        try (InputStream is = new FileInputStream(updateFile)) {
            while ((read = is.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
            byte[] md5sum = digest.digest();
            BigInteger bigInt = new BigInteger(1, md5sum);
            String output = bigInt.toString(16);
            // Fill to 32 chars
            output = String.format("%32s", output).replace(' ', '0');
            return output;
        } catch (FileNotFoundException e) {
            Log.e("Exception while getting FileInputStream " + e.getMessage());
            return null;
        } catch (IOException e) {
            throw new RuntimeException("Unable to process file for MD5", e);
        }
    }

    public static boolean isTablet(Context context) {
        return (context.getResources().getConfiguration().screenLayout & Configuration.SCREENLAYOUT_SIZE_MASK)
                >= Configuration.SCREENLAYOUT_SIZE_LARGE;
    }

    public static String readAssetFile(Context context, String file) {
        try (InputStream input = context.getAssets().open(file);
             BufferedReader buf = new BufferedReader(new InputStreamReader(input))) {
            StringBuilder s = new StringBuilder();
            String str;
            while ((str = buf.readLine()) != null) {
                s.append(str).append("\n");
            }
            return s.toString().trim();
        } catch (IOException e) {
            Log.e("Unable to read " + file);
        }
        return null;
    }

    public static boolean useFahrenheit(Context context) {
        return Prefs.getBoolean("useretardedmeasurement", false, context);
    }

    public static double celsiusToFahrenheit(double celsius) {
        return (9d / 5d) * celsius + 32;
    }

    public static double roundTo2Decimals(double val) {
        BigDecimal bd = new BigDecimal(val);
        bd = bd.setScale(2, RoundingMode.HALF_UP);
        return bd.doubleValue();
    }

    public static String strFormat(String text, Object... format) {
        return String.format(Locale.getDefault(), text, format);
    }

    public static Float strToFloat(String text) {
        try {
            return Float.parseFloat(text);
        } catch (NumberFormatException ignored) {
            return 0f;
        }
    }

    public static Long strToLong(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    public static int strToInt(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    public static String sToString(long tSec) {
        int h = (int) (tSec / (60 * 60));
        int m = ((int) tSec % (60 * 60)) / 60;
        int s = ((int) tSec % (60 * 60)) % 60;
        String sDur = "";
        if(h != 0) sDur = h + "h ";
        if(m != 0) sDur += m + "m ";
        sDur += s + "s";

        return sDur;
    }

    public static boolean isRTL(View view) {
        return ViewCompat.getLayoutDirection(view) == ViewCompat.LAYOUT_DIRECTION_RTL;
    }

    public static void toast(String message, Context context) {
        toast(message, context, Toast.LENGTH_SHORT);
    }

    public static void toast(@StringRes int id, Context context) {
        toast(context.getString(id), context);
    }

    public static void toast(@StringRes int id, Context context, int duration) {
        toast(context.getString(id), context, duration);
    }

    public static void toast(String message, Context context, int duration) {
        Toast.makeText(context, message, duration).show();
    }

    public static void launchUrl(String url, Context context) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setData(Uri.parse(url));
            context.startActivity(i);
        } catch (ActivityNotFoundException e) {
            e.printStackTrace();
        }
    }

    public static int getOrientation(Activity activity) {
        return activity.isInMultiWindowMode() ?
                Configuration.ORIENTATION_PORTRAIT : activity.getResources().getConfiguration().orientation;
    }

    public static boolean isPropRunning(String key) {
        return isPropRunning(key, RootUtils.getSU());
    }

    public static boolean isPropRunning(String key, RootUtils.SU su) {
        return "running".equals(su.runCommand("getprop init.svc." + key));
    }

    public static boolean hasProp(String key) {
        return hasProp(key, RootUtils.getSU());
    }

    public static boolean hasProp(String key, RootUtils.SU su) {
        return !su.runCommand("getprop init.svc." + key).isEmpty();
    }

    public static void writeFile(String path, String text, boolean append, boolean asRoot) {
        if (asRoot) {
            new RootFile(path).write(text, append);
            return;
        }

        try (FileWriter writer = new FileWriter(path, append)) {
            writer.write(text);
            writer.flush();
        } catch (IOException e) {
            Log.e("Failed to write " + path);
        }
    }

    public static String readFile(String file) {
        String value = readFile(file, false);
        if (value != null) {
            return value;
        }
        try {
            Os.stat(file);
        } catch (ErrnoException e) {
            if (e.errno == OsConstants.ENOENT || e.errno == OsConstants.ENOTDIR) {
                return "";
            }
        }
        return readFile(file, true);
    }

    public static String readFile(String file, boolean root) {
        return readFile(file, root ? RootUtils.getSU() : null);
    }

    public static String readFile(String file, RootUtils.SU su) {
        if (su != null) {
            return new RootFile(file, su).readFile();
        }

        try (BufferedReader buf = new BufferedReader(new FileReader(file))) {
            StringBuilder stringBuilder = new StringBuilder();
            String line;
            while ((line = buf.readLine()) != null) {
                stringBuilder.append(line).append("\n");
            }

            return stringBuilder.toString().trim();
        } catch (IOException ignored) {
        }
        return null;
    }

    public static boolean existFile(String file) {
        try {
            Os.stat(file);
            return true;
        } catch (ErrnoException e) {
            if (e.errno == OsConstants.ENOENT || e.errno == OsConstants.ENOTDIR) {
                return false;
            }
        }
        return existFile(file, true);
    }

    public static boolean existFile(String file, boolean root) {
        return existFile(file, root ? RootUtils.getSU() : null);
    }

    public static boolean existFile(String file, RootUtils.SU su) {
        return su == null ? new File(file).exists() : new RootFile(file, su).exists();
    }

    private static Boolean sMiuiOrHyperOs;

    public static boolean isMiuiOrHyperOs() {
        if (sMiuiOrHyperOs == null) {
            boolean detected = false;
            try {
                Class<?> systemProperties = Class.forName("android.os.SystemProperties");
                String miui = (String) systemProperties.getMethod("get", String.class)
                        .invoke(null, "ro.miui.ui.version.name");
                String hyperOs = (String) systemProperties.getMethod("get", String.class)
                        .invoke(null, "ro.mi.os.version.name");
                detected = (miui != null && !miui.isEmpty())
                        || (hyperOs != null && !hyperOs.isEmpty());
            } catch (Exception ignored) {
            }
            sMiuiOrHyperOs = detected;
        }
        return sMiuiOrHyperOs;
    }

    public static void openMiuiAutostartSettings(Context context) {
        Intent intent = new Intent();
        intent.setComponent(new ComponentName("com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"));
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException ignored) {
            Intent appSettings = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            appSettings.setData(Uri.parse("package:" + context.getPackageName()));
            context.startActivity(appSettings);
        }
    }

    public static void showMiuiAutostartWarningIfNeeded(Context context) {
        if (context == null || !isMiuiOrHyperOs()
                || AppSettings.getBoolean("miui_autostart_warned", false, context)) {
            return;
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.miui_autostart_warning_title)
                .setMessage(R.string.miui_autostart_warning_message)
                .setPositiveButton(R.string.miui_autostart_open, (dialog, which) -> {
                    AppSettings.saveBoolean("miui_autostart_warned", true, context);
                    openMiuiAutostartSettings(context);
                })
                .setNegativeButton(R.string.close, (dialog, which) ->
                        AppSettings.saveBoolean("miui_autostart_warned", true, context))
                .show();
    }

}
