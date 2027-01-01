/*
 * Copyright (C) 2015-2016 Willi Ye <williye97@gmail.com>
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
package com.venny.kerneltune.utils.kernel;

import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.root.RootUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public final class VoltageTables {

    private static final Pattern LINE_SPLIT = Pattern.compile("\\r?\\n");
    private static final Pattern WHITESPACE_SPLIT = Pattern.compile("\\s+");
    private static final Pattern NON_NUMERIC = Pattern.compile("[^0-9.\\-]");
    private static final Pattern CPU_INDEX_PATH = Pattern.compile(".*/cpu[0-9]+(/.*)?");

    private static final File[] NO_CHILDREN = new File[0];
    private static final String[] NO_PATHS = new String[0];

    private static final Map<String, File[]> sDirCache = new HashMap<>();
    private static final Map<String, String[]> sRootFindCache = new HashMap<>();
    private static final List<String> sSingleClusterCpuVoltageTables = new ArrayList<>();

    private VoltageTables() {
    }

    public static String findDevfreqVoltageTable(String defaultPath, String token) {
        if (isValidVoltageTable(defaultPath)) return defaultPath;
        String path = findChildFile("/sys/class/devfreq", "volt_table", token);
        if (path != null) return path;
        return findChildFile("/sys/class/devfreq", "voltage_table", token);
    }

    public static String findCpuVoltageTable(String defaultPath, String clusterToken,
                                             String shortClusterToken) {
        if (isValidVoltageTable(defaultPath)) return defaultPath;
        String path = findChildFile("/sys/devices/system/cpu/cpufreq/mp-cpufreq",
                "volt_table", clusterToken);
        if (path == null) {
            path = findChildFile("/sys/devices/system/cpu/cpufreq/mp-cpufreq",
                    "volt_table", shortClusterToken);
        }
        if (path == null) {
            path = findMatchingFile("/sys/devices/system/cpu/cpufreq/mp-cpufreq",
                    clusterToken, "volt");
        }
        if (path == null) {
            path = findMatchingFile("/sys/devices/system/cpu/cpufreq/mp-cpufreq",
                    shortClusterToken, "volt");
        }
        if (path == null) {
            path = findMatchingFile("/sys/devices/system/cpu/cpufreq",
                    clusterToken, "volt");
        }
        if (path == null) {
            path = findMatchingFile("/sys/devices/system/cpu/cpufreq",
                    shortClusterToken, "volt");
        }
        return path != null ? path : findLegacyCpuVoltageTable(clusterToken, shortClusterToken);
    }

    private static String findLegacyCpuVoltageTable(String clusterToken, String shortClusterToken) {
        String cluster = clusterToken == null ? "" : clusterToken.toLowerCase(Locale.US);
        String shortCluster = shortClusterToken == null ? ""
                : shortClusterToken.toLowerCase(Locale.US);
        boolean littleCluster = cluster.contains("cluster0")
                || shortCluster.equals("cl0")
                || cluster.contains("little")
                || shortCluster.contains("little");
        boolean bigCluster = cluster.contains("cluster1")
                || shortCluster.equals("cl1")
                || cluster.contains("big")
                || shortCluster.contains("big")
                || shortCluster.contains("kfc");

        if (littleCluster) {
            String path = findSingleClusterCpuVoltageTable();
            if (path != null) return path;
            String legacy = "/sys/devices/system/cpu/cpufreq/mp-cpufreq/cpu_volt_table";
            if (isValidVoltageTable(legacy)) return legacy;
            path = findMatchingFile("/sys/devices/system/cpu/cpufreq/mp-cpufreq",
                    "cpu", "volt", "table");
            if (path != null) return path;
            path = findMatchingFile("/sys/devices/system/cpu/cpufreq",
                    "cpu", "volt", "table");
            if (path != null) return path;
            path = findMatchingFile("/sys/devices/system/cpu/cpufreq/mp-cpufreq",
                    "little", "volt");
            if (path != null) return path;
            return findMatchingFile("/sys/devices/system/cpu/cpufreq",
                    "little", "volt");
        }

        if (bigCluster) {
            String legacy = "/sys/devices/system/cpu/cpufreq/mp-cpufreq/kfc_volt_table";
            if (isValidVoltageTable(legacy)) return legacy;
            String path = findMatchingFile("/sys/devices/system/cpu/cpufreq/mp-cpufreq",
                    "kfc", "volt", "table");
            if (path != null) return path;
            path = findMatchingFile("/sys/devices/system/cpu/cpufreq",
                    "kfc", "volt", "table");
            if (path != null) return path;
            path = findMatchingFile("/sys/devices/system/cpu/cpufreq/mp-cpufreq",
                    "big", "volt");
            if (path != null) return path;
            return findMatchingFile("/sys/devices/system/cpu/cpufreq",
                    "big", "volt");
        }

        return null;
    }

    private static String findSingleClusterCpuVoltageTable() {
        String path = findChildFile("/sys/devices/system/cpu/cpufreq", "volt_table", "exynos");
        if (path == null) {
            path = findChildFile("/sys/devices/system/cpu/cpufreq", "voltage_table", "exynos");
        }
        if (path == null) {
            path = findNonClusterChildVoltageTable(
                    "/sys/devices/system/cpu/cpufreq", "volt_table");
        }
        if (path == null) {
            path = findNonClusterChildVoltageTable(
                    "/sys/devices/system/cpu/cpufreq", "voltage_table");
        }
        rememberSingleClusterCpuVoltageTable(path);
        return path;
    }

    private static String findNonClusterChildVoltageTable(String rootPath, String childFileName) {
        File[] children = listChildren(rootPath);
        if (children == null) {
            return findNonClusterChildVoltageTableWithRoot(rootPath, childFileName);
        }

        for (File child : children) {
            if (!child.isDirectory() || isClusterSpecificCpuVoltagePath(child.getAbsolutePath())) {
                continue;
            }

            String path = child.getAbsolutePath() + "/" + childFileName;
            if (hasVoltageTable(path)) {
                return path;
            }
        }
        return null;
    }

    private static String findNonClusterChildVoltageTableWithRoot(String rootPath,
                                                                 String childFileName) {
        String command = "find -L '" + rootPath
                + "' -maxdepth 2 -type f -name '" + childFileName + "' 2>/dev/null";
        for (String path : findWithRoot(command)) {
            if (!path.isEmpty() && !isClusterSpecificCpuVoltagePath(path)
                    && hasVoltageTable(path)) {
                return path;
            }
        }
        return null;
    }

    private static boolean isClusterSpecificCpuVoltagePath(String path) {
        String lowerPath = path.toLowerCase(Locale.US);
        return lowerPath.contains("/mp-cpufreq/")
                || lowerPath.contains("cluster")
                || lowerPath.contains("/policy")
                || CPU_INDEX_PATH.matcher(lowerPath).matches();
    }

    private static void rememberSingleClusterCpuVoltageTable(String path) {
        if (path != null && !sSingleClusterCpuVoltageTables.contains(path)) {
            sSingleClusterCpuVoltageTables.add(path);
        }
    }

    public static boolean isSingleClusterCpuVoltageTable(String path) {
        return path != null && sSingleClusterCpuVoltageTables.contains(path);
    }

    public static String findMaliVoltageTable(String defaultPath) {
        if (isValidVoltageTable(defaultPath)) return defaultPath;
        String path = findChildFile("/sys/devices/platform", "volt_table", "mali");
        if (path != null) return path;
        path = findChildFile("/sys/devices/platform", "voltage_table", "mali");
        if (path != null) return path;
        path = findChildFile("/sys/devices", "volt_table", "mali");
        if (path != null) return path;
        path = findChildFile("/sys/devices", "voltage_table", "mali");
        if (path != null) return path;
        path = findChildFile("/sys/class/devfreq", "volt_table", "mali");
        if (path != null) return path;
        return findChildFile("/sys/class/devfreq", "voltage_table", "mali");
    }

    private static boolean isValidVoltageTable(String path) {
        return path != null && hasVoltageTable(path);
    }

    private static synchronized File[] listChildren(String rootPath) {
        if (sDirCache.containsKey(rootPath)) {
            return sDirCache.get(rootPath);
        }
        if (!Utils.existFile(rootPath)) {
            sDirCache.put(rootPath, NO_CHILDREN);
            return NO_CHILDREN;
        }
        File[] children = new File(rootPath).listFiles();
        sDirCache.put(rootPath, children);
        return children;
    }

    private static synchronized String[] findWithRoot(String command) {
        String[] cached = sRootFindCache.get(command);
        if (cached != null) {
            return cached;
        }
        String output = RootUtils.runCommand(command);
        String[] paths = (output == null || output.isEmpty())
                ? NO_PATHS : LINE_SPLIT.split(output);
        sRootFindCache.put(command, paths);
        return paths;
    }

    public static String findChildFile(String rootPath, String childFileName, String... tokens) {
        File[] children = listChildren(rootPath);
        if (children == null) return findChildFileWithRoot(rootPath, childFileName, tokens);

        for (File child : children) {
            if (child.isDirectory() && matches(child.getName(), tokens)) {
                String path = child.getAbsolutePath() + "/" + childFileName;
                if (hasVoltageTable(path)) {
                    return path;
                }
            }
        }
        return null;
    }

    public static String findMatchingFile(String rootPath, String... tokens) {
        File[] children = listChildren(rootPath);
        if (children == null) return findMatchingFileWithRoot(rootPath, tokens);

        for (File child : children) {
            if (!child.isDirectory()
                    && matches(child.getName(), tokens)
                    && hasVoltageTable(child.getAbsolutePath())) {
                return child.getAbsolutePath();
            }
        }
        return null;
    }

    public static boolean hasVoltageTable(String path) {
        String value = readFile(path);
        if (value == null || value.isEmpty()) return false;

        int freqCount = 0;
        int voltCount = 0;
        for (String line : LINE_SPLIT.split(value)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;

            String[] parts = WHITESPACE_SPLIT.split(trimmed);
            if (parts.length > 0 && !cleanNumber(parts[0]).isEmpty()) {
                freqCount++;
            }
            if (parts.length > 1 && !cleanNumber(parts[1]).isEmpty()) {
                voltCount++;
            }
        }
        return freqCount > 0 && freqCount == voltCount;
    }

    public static List<String> parseTableColumn(String value, int column, int offset) {
        if (value == null || value.isEmpty()) return null;

        int safeOffset = offset == 0 ? 1 : offset;
        List<String> values = new ArrayList<>();
        for (String line : LINE_SPLIT.split(value)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;

            String[] parts = WHITESPACE_SPLIT.split(trimmed);
            if (parts.length <= column) continue;

            String number = cleanNumber(parts[column]);
            if (number.isEmpty()) continue;

            values.add(String.valueOf(Utils.strToFloat(number) / safeOffset));
        }
        return values.isEmpty() ? null : values;
    }

    public static List<String> parseFrequencyColumn(String value, int offset) {
        if (value == null || value.isEmpty()) return null;

        int safeOffset = offset == 0 ? 1 : offset;
        List<String> values = new ArrayList<>();
        for (String line : LINE_SPLIT.split(value)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;

            String[] parts = WHITESPACE_SPLIT.split(trimmed);
            if (parts.length == 0) continue;

            String number = cleanNumber(parts[0]);
            if (number.isEmpty()) continue;

            values.add(String.valueOf(Utils.strToInt(number) / safeOffset));
        }
        return values.isEmpty() ? null : values;
    }

    public static String readFile(String path) {
        return path == null ? null : Utils.readFile(path);
    }

    private static String findChildFileWithRoot(String rootPath, String childFileName,
                                                String... tokens) {
        return firstMatchingPath("find -L '" + rootPath + "' -maxdepth 2 -type f -name '"
                + childFileName + "' 2>/dev/null", tokens);
    }

    private static String findMatchingFileWithRoot(String rootPath, String... tokens) {
        return firstMatchingPath("find -L '" + rootPath + "' -maxdepth 1 -type f 2>/dev/null",
                tokens);
    }

    private static String firstMatchingPath(String command, String... tokens) {
        for (String path : findWithRoot(command)) {
            if (!path.isEmpty() && matches(path, tokens) && hasVoltageTable(path)) {
                return path;
            }
        }
        return null;
    }

    private static String cleanNumber(String value) {
        return value == null ? "" : NON_NUMERIC.matcher(value).replaceAll("");
    }

    private static boolean matches(String name, String... tokens) {
        if (name == null) return false;

        String lowerName = name.toLowerCase(Locale.US);
        for (String token : tokens) {
            if (token == null || !lowerName.contains(token.toLowerCase(Locale.US))) {
                return false;
            }
        }
        return true;
    }
}
