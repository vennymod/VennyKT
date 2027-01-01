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
package com.venny.kerneltune.utils.kernel.gpu;

import android.content.Context;

import com.venny.kerneltune.R;
import com.venny.kerneltune.fragments.ApplyOnBootFragment;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.root.Control;
import com.venny.kerneltune.utils.root.RootUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Created by willi on 12.05.16.
 */
public class GPUFreq {

    private static GPUFreq sIOInstance;

    public static GPUFreq getInstance() {
        if (sIOInstance == null) {
            sIOInstance = new GPUFreq();
        }
        return sIOInstance;
    }

    private static final String GENERIC_GOVERNORS = "performance powersave ondemand simple conservative";

    private static final String CUR_KGSL2D0_QCOM_FREQ = "/sys/devices/platform/kgsl-2d0.0/kgsl/kgsl-2d0/gpuclk";
    private static final String MAX_KGSL2D0_QCOM_FREQ = "/sys/devices/platform/kgsl-2d0.0/kgsl/kgsl-2d0/max_gpuclk";
    private static final String AVAILABLE_KGSL2D0_QCOM_FREQS = "/sys/devices/platform/kgsl-2d0.0/kgsl/kgsl-2d0/gpu_available_frequencies";
    private static final String SCALING_KGSL2D0_QCOM_GOVERNOR = "/sys/devices/platform/kgsl-2d0.0/kgsl/kgsl-2d0/pwrscale/trustzone/governor";

    private static final String KGSL3D0_GPUBUSY = "/sys/devices/platform/kgsl-3d0.0/kgsl/kgsl-3d0/gpubusy";
    private static final String CUR_KGSL3D0_FREQ = "/sys/devices/platform/kgsl-3d0.0/kgsl/kgsl-3d0/gpuclk";
    private static final String MAX_KGSL3D0_FREQ = "/sys/devices/platform/kgsl-3d0.0/kgsl/kgsl-3d0/max_gpuclk";
    private static final String AVAILABLE_KGSL3D0_FREQS = "/sys/devices/platform/kgsl-3d0.0/kgsl/kgsl-3d0/gpu_available_frequencies";
    private static final String SCALING_KGSL3D0_GOVERNOR = "/sys/class/kgsl/kgsl-3d0/pwrscale/trustzone/governor";

    private static final String KGSL3D0_DEVFREQ_GPUBUSY = "/sys/class/kgsl/kgsl-3d0/gpubusy";
    private static final String CUR_KGSL3D0_DEVFREQ_FREQ = "/sys/class/kgsl/kgsl-3d0/gpuclk";
    private static final String MAX_KGSL3D0_DEVFREQ_FREQ = "/sys/class/kgsl/kgsl-3d0/max_gpuclk";
    private static final String MIN_KGSL3D0_DEVFREQ_FREQ = "/sys/class/kgsl/kgsl-3d0/devfreq/min_freq";
    private static final String AVAILABLE_KGSL3D0_DEVFREQ_FREQS = "/sys/class/kgsl/kgsl-3d0/gpu_available_frequencies";
    private static final String SCALING_KGSL3D0_DEVFREQ_GOVERNOR = "/sys/class/kgsl/kgsl-3d0/devfreq/governor";
    private static final String AVAILABLE_KGSL3D0_DEVFREQ_GOVERNORS = "/sys/class/kgsl/kgsl-3d0/devfreq/available_governors";

    private static final String CUR_OMAP_FREQ = "/sys/devices/platform/omap/pvrsrvkm.0/sgxfreq/frequency";
    private static final String MAX_OMAP_FREQ = "/sys/devices/platform/omap/pvrsrvkm.0/sgxfreq/frequency_limit";
    private static final String AVAILABLE_OMAP_FREQS = "/sys/devices/platform/omap/pvrsrvkm.0/sgxfreq/frequency_list";
    private static final String SCALING_OMAP_GOVERNOR = "/sys/devices/platform/omap/pvrsrvkm.0/sgxfreq/governor";
    private static final String AVAILABLE_OMAP_GOVERNORS = "/sys/devices/platform/omap/pvrsrvkm.0/sgxfreq/governor_list";
    private static final String TUNABLES_OMAP = "/sys/devices/platform/omap/pvrsrvkm.0/sgxfreq/%s";

    private static final String CUR_TEGRA_FREQ = "/sys/kernel/tegra_gpu/gpu_rate";
    private static final String MAX_TEGRA_FREQ = "/sys/kernel/tegra_gpu/gpu_cap_rate";
    private static final String MIN_TEGRA_FREQ = "/sys/kernel/tegra_gpu/gpu_floor_rate";
    private static final String AVAILABLE_TEGRA_FREQS = "/sys/kernel/tegra_gpu/gpu_available_rates";

    private static final String CUR_POWERVR_FREQ = "/sys/devices/platform/dfrgx/devfreq/dfrgx/cur_freq";
    private static final String MAX_POWERVR_FREQ = "/sys/devices/platform/dfrgx/devfreq/dfrgx/max_freq";
    private static final String MIN_POWERVR_FREQ = "/sys/devices/platform/dfrgx/devfreq/dfrgx/min_freq";
    private static final String AVAILABLE_POWERVR_FREQS = "/sys/devices/platform/dfrgx/devfreq/dfrgx/available_frequencies";
    private static final String SCALING_POWERVR_GOVERNOR = "/sys/devices/platform/dfrgx/devfreq/dfrgx/governor";
    private static final String AVAILABLE_POWERVR_GOVERNORS = "/sys/devices/platform/dfrgx/devfreq/dfrgx/available_governors";

    private final List<String> mGpuBusys = new ArrayList<>();
    private final List<String> mCurrentFreqs = new ArrayList<>();
    private final List<String> mMaxFreqs = new ArrayList<>();
    private final List<String> mMinFreqs = new ArrayList<>();
    private final HashMap<String, Integer> mAvailableFreqs = new HashMap<>();
    private final List<String> mScalingGovernors = new ArrayList<>();
    private final List<String> mAvailableGovernors = new ArrayList<>();
    private final List<String> mTunables = new ArrayList<>();

    {
        mGpuBusys.add(KGSL3D0_GPUBUSY);
        mGpuBusys.add(KGSL3D0_DEVFREQ_GPUBUSY);

        mCurrentFreqs.add(CUR_KGSL3D0_FREQ);
        mCurrentFreqs.add(CUR_KGSL3D0_DEVFREQ_FREQ);
        mCurrentFreqs.add(CUR_OMAP_FREQ);
        mCurrentFreqs.add(CUR_TEGRA_FREQ);
        mCurrentFreqs.add(CUR_POWERVR_FREQ);

        mMaxFreqs.add(MAX_KGSL3D0_FREQ);
        mMaxFreqs.add(MAX_KGSL3D0_DEVFREQ_FREQ);
        mMaxFreqs.add(MAX_OMAP_FREQ);
        mMaxFreqs.add(MAX_TEGRA_FREQ);
        mMaxFreqs.add(MAX_POWERVR_FREQ);

        mMinFreqs.add(MIN_KGSL3D0_DEVFREQ_FREQ);
        mMinFreqs.add(MIN_TEGRA_FREQ);
        mMinFreqs.add(MIN_POWERVR_FREQ);

        mAvailableFreqs.put(AVAILABLE_KGSL3D0_FREQS, 1000000);
        mAvailableFreqs.put(AVAILABLE_KGSL3D0_DEVFREQ_FREQS, 1000000);
        mAvailableFreqs.put(AVAILABLE_OMAP_FREQS, 1000000);
        mAvailableFreqs.put(AVAILABLE_TEGRA_FREQS, 1000000);
        mAvailableFreqs.put(AVAILABLE_POWERVR_FREQS, 1000);

        mScalingGovernors.add(SCALING_KGSL3D0_GOVERNOR);
        mScalingGovernors.add(SCALING_KGSL3D0_DEVFREQ_GOVERNOR);
        mScalingGovernors.add(SCALING_OMAP_GOVERNOR);
        mScalingGovernors.add(SCALING_POWERVR_GOVERNOR);

        mAvailableGovernors.add(AVAILABLE_KGSL3D0_DEVFREQ_GOVERNORS);
        mAvailableGovernors.add(AVAILABLE_OMAP_GOVERNORS);
        mAvailableGovernors.add(AVAILABLE_POWERVR_GOVERNORS);

        mTunables.add(TUNABLES_OMAP);
    }

    private String BUSY;
    private String CUR_FREQ;
    private List<Integer> AVAILABLE_FREQS;
    private String MAX_FREQ;
    private String MIN_FREQ;
    private String GOVERNOR;
    private String[] AVAILABLE_GOVERNORS;
    private int AVAILABLE_GOVERNORS_OFFSET;
    private String TUNABLES;

    private Integer[] AVAILABLE_2D_FREQS;
    private boolean mHas2dGovernor;
    private boolean mHas2dMaxFreq;
    private boolean mHas2dCurFreq;
    private boolean mHas2dAvailableFreqs;

    private GPUFreq() {
        StringBuilder script = new StringBuilder();
        Set<String> candidates = new LinkedHashSet<>();
        candidates.addAll(mGpuBusys);
        candidates.addAll(mCurrentFreqs);
        candidates.addAll(mAvailableFreqs.keySet());
        candidates.addAll(mMaxFreqs);
        candidates.addAll(mMinFreqs);
        candidates.addAll(mScalingGovernors);
        candidates.addAll(mAvailableGovernors);
        candidates.add(SCALING_KGSL2D0_QCOM_GOVERNOR);
        candidates.add(MAX_KGSL2D0_QCOM_FREQ);
        candidates.add(AVAILABLE_KGSL2D0_QCOM_FREQS);
        candidates.add(CUR_KGSL2D0_QCOM_FREQ);
        for (String tunables : mTunables) {
            candidates.add(Utils.strFormat(tunables, ""));
        }
        for (String path : candidates) {
            script.append("[ -e '").append(path).append("' ] && echo '").append(path).append("'; ");
        }

        Set<String> existing = new HashSet<>();
        String output = RootUtils.runCommand(script.toString());
        if (output != null && !output.isEmpty()) {
            for (String line : output.split("\\r?\\n")) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    existing.add(trimmed);
                }
            }
        }

        mHas2dGovernor = existing.contains(SCALING_KGSL2D0_QCOM_GOVERNOR);
        mHas2dMaxFreq = existing.contains(MAX_KGSL2D0_QCOM_FREQ);
        mHas2dCurFreq = existing.contains(CUR_KGSL2D0_QCOM_FREQ);
        mHas2dAvailableFreqs = existing.contains(AVAILABLE_KGSL2D0_QCOM_FREQS);

        for (String file : mGpuBusys) {
            if (existing.contains(file)) {
                BUSY = file;
                break;
            }
        }

        for (String file : mCurrentFreqs) {
            if (existing.contains(file)) {
                CUR_FREQ = file;
                break;
            }
        }

        for (String file : mAvailableFreqs.keySet()) {
            if (existing.contains(file)) {
                String[] freqs = Utils.readFile(file).split(" ");
                Set<Integer> unique = new LinkedHashSet<>();
                for (String freq : freqs) {
                    unique.add(Utils.strToInt(freq));
                }
                AVAILABLE_FREQS = new ArrayList<>(unique);
                AVAILABLE_GOVERNORS_OFFSET = mAvailableFreqs.get(file);
                Collections.sort(AVAILABLE_FREQS);
                break;
            }
        }

        for (String file : mMaxFreqs) {
            if (existing.contains(file)) {
                MAX_FREQ = file;
                break;
            }
        }

        for (String file : mMinFreqs) {
            if (existing.contains(file)) {
                MIN_FREQ = file;
                break;
            }
        }

        for (String file : mScalingGovernors) {
            if (existing.contains(file)) {
                GOVERNOR = file;
                break;
            }
        }

        for (String file : mAvailableGovernors) {
            if (existing.contains(file)) {
                AVAILABLE_GOVERNORS = Utils.readFile(file).split(" ");
                break;
            }
        }
        if (AVAILABLE_GOVERNORS == null) {
            AVAILABLE_GOVERNORS = GENERIC_GOVERNORS.split(" ");
        }

        for (String tunables : mTunables) {
            if (existing.contains(Utils.strFormat(tunables, ""))) {
                TUNABLES = tunables;
                break;
            }
        }
    }

    public String getTunables(String governor) {
        return Utils.strFormat(TUNABLES, governor);
    }

    public boolean hasTunables(String governor) {
        return TUNABLES != null;
    }

    public void set2dGovernor(String value, Context context) {
        run(Control.write(value, SCALING_KGSL2D0_QCOM_GOVERNOR), SCALING_KGSL2D0_QCOM_GOVERNOR, context);
    }

    public String get2dGovernor() {
        return Utils.readFile(SCALING_KGSL2D0_QCOM_GOVERNOR);
    }

    public List<String> get2dAvailableGovernors() {
        return Arrays.asList(GENERIC_GOVERNORS.split(" "));
    }

    public boolean has2dGovernor() {
        return mHas2dGovernor;
    }

    public void set2dMaxFreq(int value, Context context) {
        run(Control.write(String.valueOf(value), MAX_KGSL2D0_QCOM_FREQ), MAX_KGSL2D0_QCOM_FREQ, context);
    }

    public int get2dMaxFreq() {
        return Utils.strToInt(Utils.readFile(MAX_KGSL2D0_QCOM_FREQ));
    }

    public boolean has2dMaxFreq() {
        return mHas2dMaxFreq;
    }

    public List<String> get2dAdjustedFreqs(Context context) {
        List<String> list = new ArrayList<>();
        for (int freq : get2dAvailableFreqs()) {
            list.add((freq / 1000000) + context.getString(R.string.mhz));
        }
        return list;
    }

    public List<Integer> get2dAvailableFreqs() {
        if (AVAILABLE_2D_FREQS == null && mHas2dAvailableFreqs) {
            String[] freqs = Utils.readFile(AVAILABLE_KGSL2D0_QCOM_FREQS).split(" ");
            AVAILABLE_2D_FREQS = new Integer[freqs.length];
            for (int i = 0; i < freqs.length; i++) {
                AVAILABLE_2D_FREQS[i] = Utils.strToInt(freqs[i]);
            }
            Arrays.sort(AVAILABLE_2D_FREQS);
        }
        if (AVAILABLE_2D_FREQS == null) return null;
        return Arrays.asList(AVAILABLE_2D_FREQS);
    }

    public int get2dCurFreq() {
        return Utils.strToInt(Utils.readFile(CUR_KGSL2D0_QCOM_FREQ));
    }

    public boolean has2dCurFreq() {
        return mHas2dCurFreq;
    }

    public void setGovernor(String value, Context context) {
        run(Control.write(value, GOVERNOR), GOVERNOR, context);
    }

    public List<String> getAvailableGovernors() {
        return Arrays.asList(AVAILABLE_GOVERNORS);
    }

    public String getGovernor() {
        return Utils.readFile(GOVERNOR);
    }

    public boolean hasGovernor() {
        return GOVERNOR != null;
    }

    public void setMinFreq(int value, Context context) {
        run(Control.write(String.valueOf(value), MIN_FREQ), MIN_FREQ, context);
    }

    public int getMinFreq() {
        return Utils.strToInt(Utils.readFile(MIN_FREQ));
    }

    public boolean hasMinFreq() {
        return MIN_FREQ != null;
    }

    public void setMaxFreq(int value, Context context) {
        run(Control.write(String.valueOf(value), MAX_FREQ), MAX_FREQ, context);
    }

    public int getMaxFreq() {
        return Utils.strToInt(Utils.readFile(MAX_FREQ));
    }

    public boolean hasMaxFreq() {
        return MAX_FREQ != null;
    }

    public List<String> getAdjustedFreqs(Context context) {
        List<String> list = new ArrayList<>();
        for (int freq : getAvailableFreqs()) {
            list.add((freq / AVAILABLE_GOVERNORS_OFFSET) + context.getString(R.string.mhz));
        }
        return list;
    }

    public List<Integer> getAvailableFreqs() {
        return AVAILABLE_FREQS;
    }

    public int getCurFreq() {
        return Utils.strToInt(Utils.readFile(CUR_FREQ));
    }

    public boolean hasCurFreq() {
        return CUR_FREQ != null;
    }

    public int getBusy() {
        String[] parts = Utils.readFile(BUSY).split(" ");
        if (parts.length < 2) return 0;
        float arg1 = Utils.strToFloat(parts[0]);
        float arg2 = Utils.strToFloat(parts[1]);
        return arg2 == 0 ? 0 : Math.round(arg1 / arg2 * 100f);
    }

    public boolean hasBusy() {
        return BUSY != null;
    }

    public boolean supported() {
        return hasCurFreq()
                || (hasMaxFreq() && getAvailableFreqs() != null)
                || (hasMinFreq() && getAvailableFreqs() != null)
                || hasGovernor()
                || has2dCurFreq()
                || (has2dMaxFreq() && get2dAvailableFreqs() != null)
                || has2dGovernor();
    }

    private void run(String command, String id, Context context) {
        Control.runSetting(command, ApplyOnBootFragment.GPU, id, context);
    }

}
