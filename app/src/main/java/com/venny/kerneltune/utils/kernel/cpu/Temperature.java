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
package com.venny.kerneltune.utils.kernel.cpu;

import android.content.Context;
import android.os.Build;
import com.venny.kerneltune.utils.Log;

import com.venny.kerneltune.R;
import com.venny.kerneltune.utils.Utils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.HashMap;

/**
 * Created by willi on 21.04.16.
 */
public class Temperature {

    private static Temperature sInstance;

    public static Temperature getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new Temperature(context);
        }
        return sInstance;
    }

    private static final HashMap<String, Integer> sCPUTemps = new HashMap<>();

    private static final String THERMAL_DIR = "/sys/class/thermal";
    private static final String THERMAL_ZONE0 = THERMAL_DIR + "/thermal_zone0/temp";

    static {
        sCPUTemps.put("/sys/devices/platform/omap/omap_temp_sensor.0/temperature", 1000);
        sCPUTemps.put("/proc/mtktscpu/mtktscpu_temperature", 1000);
    }

    private TempJson TEMP_JSON;

    private String CPU_NODE;
    private int CPU_OFFSET;

    private String GPU_NODE;
    private int GPU_OFFSET;

    private static String EXYNOS_CPU_NODE;
    private static String SD_CPU_NODE;
    private static String EXYNOS_GPU_NODE;
    private static String SD_GPU_NODE;
    private static int EXYNOS_CPU_OFFSET;
    private static int SD_CPU_OFFSET;
    private static int EXYNOS_GPU_OFFSET;
    private static int SD_GPU_OFFSET;
    private static boolean isExynos = false;
    private static boolean isSnappy = false;
    private static void getSnappyNodes() {
        File[] zones = new File(THERMAL_DIR).listFiles();
        if (zones == null) return;
        for (File zone : zones) {
            if (!zone.getName().startsWith("thermal_zone")) continue;
            String base = zone.getAbsolutePath();
            String type = Utils.readFile(base + "/type");
            if (type.contains("gpuss-0-usr")) {
                SD_GPU_NODE = base + "/temp";
                SD_GPU_OFFSET = 1000;
            } else if (type.contains("cpu-0-0-usr")) {
                SD_CPU_NODE = base + "/temp";
                SD_CPU_OFFSET = 1000;
            }
            if (SD_GPU_NODE != null && SD_CPU_NODE != null) {
                break;
            }
        }
    }

    private static void getExyNodes() {
        File[] zones = new File(THERMAL_DIR).listFiles();
        if (zones == null) return;
        for (File zone : zones) {
            if (!zone.getName().startsWith("thermal_zone")) continue;
            String base = zone.getAbsolutePath();
            String type = Utils.readFile(base + "/cdev0/type");
            if (type.contains("gpu")) {
                EXYNOS_GPU_NODE = base + "/temp";
                EXYNOS_GPU_OFFSET = 1000;
            } else if (type.contains("cpufreq-0")) {
                EXYNOS_CPU_NODE = base + "/temp";
                EXYNOS_CPU_OFFSET = 1000;
            }
            if (EXYNOS_GPU_NODE != null && EXYNOS_CPU_NODE != null) {
                break;
            }
        }
    }

    private Temperature(Context context) {
        TEMP_JSON = new TempJson(context);
        if (!TEMP_JSON.supported()) {
            TEMP_JSON = null;
        }
    }

    public String getGPU(Context context) {
        double temp = getGPUTemp();
        boolean useFahrenheit = Utils.useFahrenheit(context);
        if (useFahrenheit) temp = Utils.celsiusToFahrenheit(temp);
        return Utils.roundTo2Decimals(temp) + context.getString(useFahrenheit ? R.string.fahrenheit
                : R.string.celsius);
    }

    private double getGPUTemp() {
        return (double) Utils.strToInt(Utils.readFile(GPU_NODE)) / GPU_OFFSET;
    }

    private boolean mGpuChecked;
    private boolean mCpuChecked;

    public boolean hasGPU() {
        if (mGpuChecked) {
            return GPU_NODE != null;
        }
        mGpuChecked = true;
        if ((isExynos) && EXYNOS_GPU_NODE != null) {
            GPU_NODE = EXYNOS_GPU_NODE;
            GPU_OFFSET = EXYNOS_GPU_OFFSET;
            return true;
        } else if ((isSnappy) && SD_GPU_NODE != null) {
            GPU_NODE = SD_GPU_NODE;
            GPU_OFFSET = SD_GPU_OFFSET;
            return true;
        } else if (TEMP_JSON != null && TEMP_JSON.getGPU() != null) {
            GPU_NODE = TEMP_JSON.getGPU();
            if (Utils.existFile(GPU_NODE)) {
                GPU_OFFSET = TEMP_JSON.getGPUOffset();
                if (GPU_OFFSET != 1 && Utils.readFile(GPU_NODE).length() == 2) {
                    GPU_OFFSET = 1;
                }
                return true;
            }
            GPU_NODE = null;
        }
        return false;
    }

    public String getCPU(Context context) {
        double temp = getCPUTemp();
        boolean useFahrenheit = Utils.useFahrenheit(context);
        if (useFahrenheit) temp = Utils.celsiusToFahrenheit(temp);
        return Utils.roundTo2Decimals(temp) + context.getString(useFahrenheit ? R.string.fahrenheit
                : R.string.celsius);
    }

    private double getCPUTemp() {
        return (double) Utils.strToInt(Utils.readFile(CPU_NODE)) / CPU_OFFSET;
    }

    public boolean hasCPU() {
        if (mCpuChecked) {
            return CPU_NODE != null;
        }
        mCpuChecked = true;
        if ((isExynos) && EXYNOS_CPU_NODE != null) {
            CPU_NODE = EXYNOS_CPU_NODE;
            CPU_OFFSET = EXYNOS_CPU_OFFSET;
            return true;
        } else if ((isSnappy) && SD_CPU_NODE != null) {
            CPU_NODE = SD_CPU_NODE;
            CPU_OFFSET = SD_CPU_OFFSET;
            return true;
        } else if (TEMP_JSON != null && TEMP_JSON.getCPU() != null) {
            CPU_NODE = TEMP_JSON.getCPU();
            if (Utils.existFile(CPU_NODE)) {
                CPU_OFFSET = TEMP_JSON.getCPUOffset();
                if (CPU_OFFSET != 1 && Utils.readFile(CPU_NODE).length() == 2) {
                    CPU_OFFSET = 1;
                }
                return true;
            }
            CPU_NODE = null;
        }
        for (String node : sCPUTemps.keySet()) {
            if (Utils.existFile(node)) {
                CPU_NODE = node;
                CPU_OFFSET = sCPUTemps.get(CPU_NODE);
                return true;
            }
        }
        if (CPU_NODE == null && Utils.existFile(THERMAL_ZONE0)) {
            CPU_NODE = THERMAL_ZONE0;
            CPU_OFFSET = 1000;
        }
        if (CPU_NODE != null && Utils.readFile(CPU_NODE).length() == 2) {
            CPU_OFFSET = 1;
        }
        return CPU_NODE != null;
    }

    public boolean supported() {
        return hasCPU() || hasGPU();
    }

    private static class TempJson {

        private JSONObject mDeviceJson;

        private TempJson(Context context) {
            try {
                JSONArray tempArray = new JSONArray(Utils.readAssetFile(context, "temp.json"));
                String board = Build.BOARD.toLowerCase();
                if (Build.BOARD.toLowerCase().contains("exynos") || Build.BOARD.toLowerCase().contains("universal")){
                    isExynos = true;
                    isSnappy = false;
                    getExyNodes();
                }
                if (Build.HARDWARE.toLowerCase().contains("qcom")){
                    isExynos = false;
                    isSnappy = true;
                    getSnappyNodes();
                }
                for (int i = 0; i < tempArray.length(); i++) {
                    JSONObject device = tempArray.getJSONObject(i);
                    if (board.equalsIgnoreCase(device.getString("board"))) {
                        mDeviceJson = device;
                        break;
                    }
                }
            } catch (JSONException ignored) {
                Log.e("Can't read temp.json");
            }
        }

        private int getGPUOffset() {
            try {
                return mDeviceJson.getInt("gpu-offset");
            } catch (JSONException ignored) {
                return 1;
            }
        }

        private int getCPUOffset() {
            try {
                return mDeviceJson.getInt("cpu-offset");
            } catch (JSONException ignored) {
                return 1;
            }
        }

        public String getGPU() {
            try {
                return mDeviceJson.getString("gpu");
            } catch (JSONException ignored) {
                return null;
            }
        }

        public String getCPU() {
            try {
                return mDeviceJson.getString("cpu");
            } catch (JSONException ignored) {
                return null;
            }
        }

        public boolean supported() {
            return mDeviceJson != null;
        }

    }

}
