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
package com.venny.kerneltune.utils;

import android.content.res.Resources;
import android.os.Build;
import android.os.SystemClock;

import com.venny.kerneltune.R;
import com.venny.kerneltune.utils.root.RootUtils;
import org.json.JSONObject;

import java.lang.reflect.Field;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Created by willi on 31.12.15.
 */
public class Device {

    private static int CPUcount;
    private static final String CPU_PRESENT = "/sys/devices/system/cpu/present";
    private static final Pattern KERNEL_VERSION_PATTERN = Pattern.compile("Linux version (\\S+).+");
    private static final Pattern NON_DIGIT_PATTERN = Pattern.compile("[^\\d]");
    private static final Pattern LINE_SPLIT_PATTERN = Pattern.compile("\\r?\\n");
    private static final Pattern OMAP_PATTERN = Pattern.compile("omap+\\d");

    public static class Input {

        private static Input sInstance;

        public static Input getInstance() {
            if (sInstance == null) {
                sInstance = new Input();
            }
            return sInstance;
        }

        private static final String BUS_INPUT = "/proc/bus/input/devices";

        private final List<Item> mItems = new ArrayList<>();

        private Input() {
            String value = Utils.readFile(BUS_INPUT);
            if (value == null) return;
            List<String> input = new ArrayList<>();
            for (String line : LINE_SPLIT_PATTERN.split(value)) {
                if (line.isEmpty()) {
                    if (!input.isEmpty()) {
                        mItems.add(new Item(input));
                        input = new ArrayList<>();
                    }
                } else {
                    input.add(line);
                }
            }
            if (!input.isEmpty()) {
                mItems.add(new Item(input));
            }
        }

        public List<Item> getItems() {
            return mItems;
        }

        public boolean supported() {
            return mItems.size() > 0;
        }

        public static class Item {

            private String mBus;
            private String mVendor;
            private String mProduct;
            private String mVersion;
            private String mName;
            private String mSysfs;
            private String mHandlers;

            private Item(List<String> input) {
                for (String line : input) {
                    if (line.startsWith("I:")) {
                        line = line.replace("I:", "").trim();
                        try {
                            mBus = line.split("Bus=")[1].split(" ")[0];
                        } catch (Exception ignored) {
                        }
                        try {
                            mVendor = line.split("Vendor=")[1].split(" ")[0];
                        } catch (Exception ignored) {
                        }
                        try {
                            mProduct = line.split("Product=")[1].split(" ")[0];
                        } catch (Exception ignored) {
                        }
                        try {
                            mVersion = line.split("Version=")[1].split(" ")[0];
                        } catch (Exception ignored) {
                        }
                    } else if (line.startsWith("N:")) {
                        mName = line.replace("N:", "").trim().replace("Name=", "").replace("\"", "");
                    } else if (line.startsWith("S:")) {
                        mSysfs = line.replace("S:", "").trim().replace("Sysfs=", "").replace("\"", "");
                    } else if (line.startsWith("H:")) {
                        mHandlers = line.replace("H:", "").trim().replace("Handlers=", "").replace("\"", "");
                    }
                }
            }

            public String getBus() {
                return mBus;
            }

            public String getVendor() {
                return mVendor;
            }

            public String getProduct() {
                return mProduct;
            }

            public String getVersion() {
                return mVersion;
            }

            public String getName() {
                return mName;
            }

            public String getSysfs() {
                return mSysfs;
            }

            public String getHandlers() {
                return mHandlers;
            }

        }

    }

    public static class ROMInfo {

        private static ROMInfo sInstance;

        public static ROMInfo getInstance() {
            if (sInstance == null) {
                sInstance = new ROMInfo();
            }
            return sInstance;
        }

        private static final String[] sProps = {
                "ro.cm.version",
                "ro.pa.version",
                "ro.pac.version",
                "ro.carbon.version",
                "ro.slim.version",
                "ro.mod.version",
                "ro.lineage.version",
                "ro.rr.version"
        };

        private String mROMVersion;

        private ROMInfo() {
            StringBuilder cmd = new StringBuilder("for p in");
            for (String prop : sProps) {
                cmd.append(' ').append(prop);
            }
            cmd.append("; do v=$(getprop \"$p\"); [ -n \"$v\" ] && echo \"$v\" && break; done");
            mROMVersion = RootUtils.runCommand(cmd.toString());
        }

        public String getVersion() {
            return mROMVersion;
        }

    }

    public static class MemInfo {

        private static MemInfo sInstance;

        public static MemInfo getInstance() {
            if (sInstance == null) {
                sInstance = new MemInfo();
            }
            return sInstance;
        }

        private static final String MEMINFO_PROC = "/proc/meminfo";
        private final Map<String, String> mItems = new LinkedHashMap<>();
        private long mTotalMem;

        private MemInfo() {
            load();
        }

        public long getTotalMem() {
            if (mTotalMem == 0) {
                mTotalMem = getItemMb("MemTotal");
            }
            return mTotalMem;
        }

        public long getItemMb(String prefix) {
            try {
                return Long.parseLong(NON_DIGIT_PATTERN.matcher(getItem(prefix)).replaceAll("")) / 1024L;
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }

        public List<String> getItems() {
            if (mItems.isEmpty()) {
                load();
            }
            return new ArrayList<>(mItems.keySet());
        }

        public String getItem(String prefix) {
            if (mItems.isEmpty()) {
                load();
            }
            String value = mItems.get(prefix);
            if (value != null) {
                return value;
            }
            for (Map.Entry<String, String> entry : mItems.entrySet()) {
                if (entry.getKey().startsWith(prefix)) {
                    return entry.getValue();
                }
            }
            return "";
        }

        public synchronized void load() {
            String meminfo = Utils.readFile(MEMINFO_PROC);
            mItems.clear();
            if (meminfo == null || meminfo.isEmpty()) {
                return;
            }
            for (String line : LINE_SPLIT_PATTERN.split(meminfo)) {
                int colon = line.indexOf(':');
                if (colon > 0) {
                    mItems.put(line.substring(0, colon), line.substring(colon + 1).trim());
                }
            }
        }

    }

    public static class CPUInfo {

        private static CPUInfo sInstance;

        public static CPUInfo getInstance() {
            if (sInstance == null) {
                sInstance = new CPUInfo();
            }
            return sInstance;
        }

        private static final String CPUINFO_PROC = "/proc/cpuinfo";

        private final String mCPUInfo;

        private CPUInfo() {
            mCPUInfo = Utils.readFile(CPUINFO_PROC, false);
        }

        public String getFeatures() {
            String features = getString("Features");
            if (!features.isEmpty()) return features;
            return getString("flags");
        }

        public String getProcessor() {
            String pro = getString("Processor");
            if (!pro.isEmpty()) return pro;
            return getString("model name");
        }

        public String getVendor() {
            String vendor = getString("Hardware");
            if (!vendor.isEmpty()) return vendor;
            return getString("vendor_id");
        }

        public String getCpuInfo() {
            return mCPUInfo;
        }

        private String getString(String prefix) {
            try {
                for (String line : LINE_SPLIT_PATTERN.split(mCPUInfo)) {
                    if (line.startsWith(prefix)) {
                        return line.split(":")[1].trim();
                    }
                }
            } catch (Exception ignored) {
            }
            return "";
        }

    }

    public static class TrustZone {

        private static TrustZone sInstance;

        public static TrustZone getInstance() {
            if (sInstance == null) {
                sInstance = new TrustZone();
            }
            return sInstance;
        }

        private static final HashMap<String, String> PARTITIONS = new HashMap<>();

        static {
            PARTITIONS.put("/dev/block/platform/msm_sdcc.1/by-name/tz", "QC_IMAGE_VERSION_STRING=");
            PARTITIONS.put("/dev/block/bootdevice/by-name/tz", "QC_IMAGE_VERSION_STRING=");
        }

        private String mVersion = "";

        private TrustZone() {
            String partition = null;

            for (String p : PARTITIONS.keySet()) {
                if (Utils.existFile(p)) {
                    partition = p;
                    break;
                }
            }

            if (partition == null) return;
            String prefix = PARTITIONS.get(partition);
            String raw = RootUtils.runCommand("strings " + partition + " | grep " + prefix);
            for (String line : LINE_SPLIT_PATTERN.split(raw)) {
                if (line.startsWith(prefix)) {
                    mVersion = line.replace(prefix, "");
                    break;
                }
            }
        }

        public String getVersion() {
            return mVersion;
        }
    }

    private static String parseKernelVersion(String version, boolean extended, String fallback) {
        if (extended) {
            return version;
        }
        Matcher matcher = KERNEL_VERSION_PATTERN.matcher(version);
        if (matcher.matches() && matcher.groupCount() == 1) {
            return matcher.group(1);
        }
        return fallback;
    }

    public static String getKernelVersion(boolean extended) {
        String version = Utils.readFile("/proc/version");
        return parseKernelVersion(version, extended, version);
    }

    public static String getKernelVersion(boolean extended, boolean root) {
        return parseKernelVersion(Utils.readFile("/proc/version", root), extended, "unknown");
    }

    public static String getArchitecture() {
        return RootUtils.runCommand("uname -m");
    }

    public static String getHardware() {
        return Build.HARDWARE;
    }

    public static String getBootloader() {
        return Build.BOOTLOADER;
    }

    public static String getBaseBand() {
        return Build.getRadioVersion();
    }

    public static String getAsv() {
        String asv = Utils.readFile("/sys/kernel/debug/asv_summary");
        if (asv.length() == 0) { // asv returns empty rather than null
            String[] values = {"HW_REV", "ASV_MIF", "ASV_BIG", "ASV_MID", "ASV_LIT", "ASV_G3D", "IDS_BIG", "IDS_MID", "IDS_LIT", "IDS_G3D", "SoC_ID", "SoC_REV", "GC_PRM", "GC_OPV_3", "DOUR", "DOUB"};
            StringBuilder asvbuilder = new StringBuilder();
            try {
                asv = Utils.readFile("/sys/devices/virtual/sec/sec_hw_param/ap_info");
                if (asv.endsWith(",")) {
                    asv = asv.substring(0, asv.length() - 1);
                }
                asv = "{" + asv + "}";
                JSONObject obj = new JSONObject(asv);
                for (String value : values) {
                    if (obj.has(value) && !obj.getString(value).equals("undefined") && !obj.getString(value).equals("")) {
                        asvbuilder.append(value).append(": ").append(obj.getString(value)).append("\n");
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                asvbuilder = new StringBuilder();
            }
            asv = asvbuilder.toString();
        }
        return asv;
    }

    public static String getCodename() {
        String codeName = "";
        Field[] fields = Build.VERSION_CODES.class.getFields();
        for (Field field : fields) {
            String fieldName = field.getName();
            int fieldValue = -1;

            try {
                fieldValue = field.getInt(null);
            } catch (IllegalArgumentException | IllegalAccessException | NullPointerException ignored) {
            }

            if (fieldValue == Build.VERSION.SDK_INT) {
                codeName = fieldName;
                break;
            }
        }
        return codeName;
    }

    public static int getDPI() {
        return Resources.getSystem().getDisplayMetrics().densityDpi;
    }

    public static int getCoreCount() {
        if (CPUcount == 0 && Utils.existFile(CPU_PRESENT)) {
            try {
                String output = Utils.readFile(CPU_PRESENT);
                CPUcount = output.equals("0") ? 1 : Integer.parseInt(output.split("-")[1]) + 1;
            } catch (Exception ignored) {
            }
        }
        if (CPUcount == 0) {
            CPUcount = Runtime.getRuntime().availableProcessors();
        }
        return CPUcount;
    }

    public static int getSDK() {
        return Build.VERSION.SDK_INT;
    }

    private interface BoardFormatter {
        String format(String board);
    }

    private static final LinkedHashMap<String, BoardFormatter> sBoardFormatters = new LinkedHashMap<>();
    private static final LinkedHashMap<String, String> sBoardAliases = new LinkedHashMap<>();

    static {
        sBoardFormatters.put(".*msm.+.\\d+.*", board
                -> "msm" + board.split("msm")[1].trim().split(" ")[0]);

        sBoardFormatters.put("mt\\d*.", board
                -> "mt" + board.split("mt")[1].trim().split(" ")[0]);

        sBoardFormatters.put(".*apq.+.\\d+.*", board
                -> "apq" + board.split("apq")[1].trim().split(" ")[0]);

        sBoardFormatters.put(".*omap+\\d.*", board -> {
            Matcher matcher = OMAP_PATTERN.matcher(board);
            if (matcher.find()) {
                return matcher.group();
            }
            return null;
        });

        sBoardFormatters.put("sun+\\d.", board -> board);

        sBoardFormatters.put("spyder", board -> "omap4");
        sBoardFormatters.put("tuna", board -> "omap4");

        sBoardAliases.put("msm8994v2.1", "msm8994");
        sBoardAliases.put("msm8974pro.*", "msm8974pro");
    }

    private static String BOARD;

    public static String getBoard() {
        if (BOARD != null) {
            return BOARD;
        }
        String hardware = CPUInfo.getInstance().getVendor().toLowerCase();
        String ret = null;
        for (Map.Entry<String, BoardFormatter> entry : sBoardFormatters.entrySet()) {
            if (hardware.matches(entry.getKey())) {
                ret = entry.getValue().format(hardware);
                break;
            }
        }
        if (ret != null) {
            for (Map.Entry<String, String> entry : sBoardAliases.entrySet()) {
                if (ret.matches(entry.getKey())) {
                    ret = entry.getValue();
                    break;
                }
            }
        }
        return BOARD = ret != null ? ret : Build.BOARD.toLowerCase();
    }

    public static String getBuildDisplayId() {
        return Build.DISPLAY;
    }

    public static String getFingerprint() {
        return Build.FINGERPRINT;
    }

    public static String getUptime() {
        long totalSeconds = TimeUnit.MILLISECONDS.toSeconds(SystemClock.elapsedRealtime());
        long h = totalSeconds / 3600;
        long m = (totalSeconds % 3600) / 60;
        long s = totalSeconds % 60;
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s);
    }

    public static String getManufacturedDate() {
        String date = RootUtils.getProp("ril.rfcal_date");
        String pattern = (date.length() == 8) ? "yyyyMMdd" : "yyyy.MM.dd";
        if (date.isEmpty()) {
            date = String.valueOf(R.string.not_supported);
            return date;
        } else {
            try {
                Date tmpdate = new SimpleDateFormat(pattern, Locale.US).parse(date);
                date = DateFormat.getDateInstance(DateFormat.SHORT, Locale.getDefault()).format(tmpdate);
            } catch (Exception e) {
                date = String.valueOf(R.string.not_supported);
            }
            return date;
        }
    }

    public static String getVersion() {
        return Build.VERSION.RELEASE;
    }

    public static String getVendor() {
        return Build.MANUFACTURER;
    }

    public static String getDeviceName() {
        return Build.DEVICE;
    }

    public static String getModel() {
        return Build.MODEL;
    }

}
