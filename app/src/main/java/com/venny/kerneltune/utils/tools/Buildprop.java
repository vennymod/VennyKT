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
package com.venny.kerneltune.utils.tools;

import android.os.Environment;

import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.root.RootFile;
import com.venny.kerneltune.utils.root.RootUtils;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Systemless Android 10+ property editor backed by resetprop and a
 * Magisk/KernelSU/APatch system.prop module.
 */
public class Buildprop {

    public static final String MODULE_DIR = "/data/adb/modules/vennykt";
    public static final String SYSTEM_PROP = MODULE_DIR + "/system.prop";
    public static final String BUILD_PROP = SYSTEM_PROP;

    private static final String MODULE_PROP = MODULE_DIR + "/module.prop";
    private static final String MODULE_PROP_CONTENT =
            "id=vennykt\n"
                    + "name=VennyKT Properties\n"
                    + "version=v1.0\n"
                    + "versionCode=1\n"
                    + "author=VennyKT\n"
                    + "description=Systemless build.prop overrides managed by VennyKT";

    private static volatile String sResetpropCmd;

    private static String getResetpropCmd() {
        String cached = sResetpropCmd;
        if (cached != null) {
            return cached.isEmpty() ? null : cached;
        }
        String found = RootUtils.runCommand(
                "if command -v resetprop >/dev/null 2>&1; then command -v resetprop; "
                        + "elif [ -x /data/adb/ksu/bin/resetprop ]; then echo /data/adb/ksu/bin/resetprop; "
                        + "elif [ -x /data/adb/ap/bin/resetprop ]; then echo /data/adb/ap/bin/resetprop; "
                        + "elif [ -x /sbin/resetprop ]; then echo /sbin/resetprop; "
                        + "elif [ -x /data/adb/magisk/magisk ]; then echo '/data/adb/magisk/magisk resetprop'; "
                        + "fi");
        sResetpropCmd = found != null ? found.trim() : "";
        return sResetpropCmd.isEmpty() ? null : sResetpropCmd;
    }

    public static void backup() {
        File data = new File(Utils.getInternalDataStorage());
        if (!data.exists()) {
            data.mkdirs();
        }
        String dest = data.toString().replace(
                Environment.getExternalStorageDirectory().toString(), "/sdcard") + "/build.prop";
        if (new RootFile(SYSTEM_PROP).exists()) {
            new RootFile(SYSTEM_PROP).cp(dest);
        } else {
            StringBuilder out = new StringBuilder();
            for (Map.Entry<String, String> entry : getProps().entrySet()) {
                out.append(entry.getKey()).append('=').append(entry.getValue()).append('\n');
            }
            new RootFile(dest).write(out.toString(), false);
        }
    }

    public static void overwrite(String oldKey, String oldValue, String newKey, String newValue) {
        if (oldKey != null && !oldKey.equals(newKey)) {
            deleteKey(oldKey);
        }
        addKey(newKey, newValue);
    }

    public static void addKey(String key, String value) {
        if (key == null || key.isEmpty()) {
            return;
        }
        String resetprop = getResetpropCmd();
        if (resetprop != null) {
            RootUtils.runCommand(resetprop + " "
                    + RootUtils.shellQuote(key) + " " + RootUtils.shellQuote(value));
        } else {
            RootUtils.runCommand("setprop "
                    + RootUtils.shellQuote(key) + " " + RootUtils.shellQuote(value));
        }
        persistOverride(key, value);
    }

    public static void deleteKey(String key) {
        if (key == null || key.isEmpty()) {
            return;
        }
        String resetprop = getResetpropCmd();
        if (resetprop != null) {
            RootUtils.runCommand(resetprop + " --delete " + RootUtils.shellQuote(key));
        }
        persistOverride(key, null);
    }

    public static LinkedHashMap<String, String> getProps() {
        return parseGetpropOutput(RootUtils.runCommand("getprop"));
    }

    public static LinkedHashMap<String, String> parseGetpropOutput(String output) {
        TreeMap<String, String> sorted = new TreeMap<>();
        if (output == null || output.isEmpty()) {
            return new LinkedHashMap<>();
        }
        for (String line : output.split("\\r?\\n")) {
            if (!line.startsWith("[")) {
                continue;
            }
            int keyEnd = line.indexOf("]: [");
            if (keyEnd <= 1 || !line.endsWith("]")) {
                continue;
            }
            String key = line.substring(1, keyEnd).trim();
            String value = line.substring(keyEnd + 4, line.length() - 1);
            if (!key.isEmpty()) {
                sorted.put(key, value);
            }
        }
        return new LinkedHashMap<>(sorted);
    }

    private static void persistOverride(String key, String value) {
        if (!new RootFile("/data/adb").exists()) {
            return;
        }
        RootFile moduleDir = new RootFile(MODULE_DIR);
        if (!moduleDir.exists()) {
            moduleDir.mkdir();
        }
        RootFile moduleProp = new RootFile(MODULE_PROP);
        if (!moduleProp.exists()) {
            writePropFile(MODULE_PROP, MODULE_PROP_CONTENT);
        }
        RootFile sysProp = new RootFile(SYSTEM_PROP);
        String existing = sysProp.exists() ? sysProp.readFile() : "";
        String updated = updatePropContent(existing, key, value);
        writePropFile(SYSTEM_PROP, updated);
    }

    private static void writePropFile(String path, String content) {
        String quoted = RootUtils.shellQuote(path);
        String delimiter = "VENNYKT_PROP_EOF";
        while (content.contains(delimiter)) {
            delimiter += "_";
        }
        RootUtils.runCommand("cat << '" + delimiter + "' > " + quoted + "\n"
                + content + "\n" + delimiter + "\nchmod 644 " + quoted);
    }

    public static String updatePropContent(String existing, String key, String value) {
        LinkedHashMap<String, String> entries = new LinkedHashMap<>();
        if (existing != null && !existing.isEmpty()) {
            for (String line : existing.split("\\r?\\n")) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                int eq = trimmed.indexOf('=');
                if (eq > 0) {
                    entries.put(trimmed.substring(0, eq).trim(), trimmed.substring(eq + 1));
                }
            }
        }
        if (value == null) {
            entries.remove(key);
        } else {
            entries.put(key, value);
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : entries.entrySet()) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(entry.getKey()).append('=').append(entry.getValue());
        }
        return sb.toString();
    }
}
