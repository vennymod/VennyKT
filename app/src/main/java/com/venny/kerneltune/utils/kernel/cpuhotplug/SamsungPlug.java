package com.venny.kerneltune.utils.kernel.cpuhotplug;

import android.content.Context;
import android.os.Build;

import com.venny.kerneltune.fragments.ApplyOnBootFragment;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.root.Control;

/**
 * Created by Morogoku on 25/04/2017.
 */

public class SamsungPlug {

    private static final String[] HOTPLUG_PATHS = {
            "/sys/power/cpuhotplug",
            "/sys/kernel/dyn_hotplug",
            "/sys/kernel/dynamic_hotplug",
            "/sys/module/dyn_hotplug/parameters",
            "/sys/module/dynamic_hotplug/parameters",
            "/sys/devices/system/cpu/cpuhotplug",
            "/sys/power"
    };

    private static final String[] ENABLE_NAMES = {
            "enabled",
            "enable",
            "enable_dm_hotplug",
            "hotplug_enabled",
            "hotplug_enable"
    };

    private static final String[] MAX_ONLINE_CPU_NAMES = {
            "max_online_cpu",
            "max_online_cpus",
            "max_cpus_online",
            "max_cpus",
            "max_cpu_online",
            "max_core_online"
    };

    private static final String[] MIN_ONLINE_CPU_NAMES = {
            "min_online_cpu",
            "min_online_cpus",
            "min_cpus_online",
            "min_cpus",
            "min_cpu_online",
            "min_core_online"
    };

    private static boolean sInitialized;
    private static String sBasePath;
    private static String sEnablePath;
    private static String sMaxCpuPath;
    private static String sMinCpuPath;
    private static String sEnableOnValue;
    private static String sEnableOffValue;

    public static void enableSamsungPlug(boolean enable, Context context) {
        String path = getEnablePath();
        if (path != null) {
            if (sEnableOnValue == null) {
                detectEnableWriteValues(path);
            }
            run(Control.write(enable ? sEnableOnValue : sEnableOffValue, path), path, context);
        }
    }

    public static boolean isSamsungPlugEnabled() {
        String path = getEnablePath();
        return path != null && isEnabledValue(Utils.readFile(path));
    }

    public static String getMaxOnlineCpu() {
        return getCpuValue(getMaxOnlineCpuPath(), "max online cpu : ");
    }

    public static void setMaxOnlineCpu(int value, Context context) {
        String path = getMaxOnlineCpuPath();
        if (path != null) {
            run(Control.write(String.valueOf(value), path), path, context);
        }
    }

    public static String getMinOnlineCpu() {
        return getCpuValue(getMinOnlineCpuPath(), "min online cpu : ");
    }

    public static void setMinOnlineCpu(int value, Context context) {
        String path = getMinOnlineCpuPath();
        if (path != null) {
            run(Control.write(String.valueOf(value), path), path, context);
        }
    }

    public static boolean hasEnable() {
        return getEnablePath() != null;
    }

    public static boolean hasMaxOnlineCpu() {
        return getMaxOnlineCpuPath() != null;
    }

    public static boolean hasMinOnlineCpu() {
        return getMinOnlineCpuPath() != null;
    }

    public static boolean supported() {
        return getBasePath() != null;
    }

    public static boolean isDynamicHotplug() {
        String basePath = getBasePath();
        return basePath != null && !"/sys/power/cpuhotplug".equals(basePath);
    }

    private static boolean isSamsungDevice() {
        return "samsung".equalsIgnoreCase(Build.MANUFACTURER)
                || "samsung".equalsIgnoreCase(Build.BRAND);
    }

    private static synchronized void ensureInitialized() {
        if (sInitialized) {
            return;
        }
        sInitialized = true;
        for (String path : HOTPLUG_PATHS) {
            if ("/sys/power".equals(path) && !isSamsungDevice()) {
                continue;
            }
            if (!Utils.existFile(path)) {
                continue;
            }
            String enablePath = findNodePath(path, ENABLE_NAMES);
            String maxCpuPath = findNodePath(path, MAX_ONLINE_CPU_NAMES);
            String minCpuPath = findNodePath(path, MIN_ONLINE_CPU_NAMES);
            if (enablePath != null || maxCpuPath != null || minCpuPath != null) {
                sBasePath = path;
                sEnablePath = enablePath;
                sMaxCpuPath = maxCpuPath;
                sMinCpuPath = minCpuPath;
                return;
            }
        }
    }

    private static String getBasePath() {
        ensureInitialized();
        return sBasePath;
    }

    private static String getEnablePath() {
        ensureInitialized();
        return sEnablePath;
    }

    private static String getMaxOnlineCpuPath() {
        ensureInitialized();
        return sMaxCpuPath;
    }

    private static String getMinOnlineCpuPath() {
        ensureInitialized();
        return sMinCpuPath;
    }

    private static String findNodePath(String basePath, String... names) {
        for (String name : names) {
            String path = basePath + "/" + name;
            if (Utils.existFile(path)) {
                return path;
            }
        }
        return null;
    }

    private static String getCpuValue(String path, String label) {
        if (path == null) {
            return null;
        }
        String value = Utils.readFile(path);
        if (!value.isEmpty()) {
            return value.replace(label, "").trim();
        }
        return null;
    }

    private static boolean isEnabledValue(String value) {
        return "1".equals(value) || "Y".equalsIgnoreCase(value)
                || "on".equalsIgnoreCase(value) || "enabled".equalsIgnoreCase(value);
    }

    private static void detectEnableWriteValues(String path) {
        String value = Utils.readFile(path);
        if ("enabled".equalsIgnoreCase(value) || "disabled".equalsIgnoreCase(value)) {
            sEnableOnValue = "enabled";
            sEnableOffValue = "disabled";
        } else if ("Y".equalsIgnoreCase(value) || "N".equalsIgnoreCase(value)) {
            sEnableOnValue = "Y";
            sEnableOffValue = "N";
        } else if ("on".equalsIgnoreCase(value) || "off".equalsIgnoreCase(value)) {
            sEnableOnValue = "on";
            sEnableOffValue = "off";
        } else if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
            sEnableOnValue = "true";
            sEnableOffValue = "false";
        } else {
            sEnableOnValue = "1";
            sEnableOffValue = "0";
        }
    }

    private static void run(String command, String id, Context context) {
        Control.runSetting(command, ApplyOnBootFragment.CPU_HOTPLUG, id, context);
    }
}
