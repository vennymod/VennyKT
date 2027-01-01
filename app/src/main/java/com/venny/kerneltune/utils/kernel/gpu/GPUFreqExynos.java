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
import com.venny.kerneltune.utils.kernel.VoltageTables;
import com.venny.kerneltune.utils.root.Control;
import com.venny.kerneltune.utils.root.RootUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Created by willi on 12.05.16.
 */
public class GPUFreqExynos {

    private static GPUFreqExynos sIOInstance;

    public static GPUFreqExynos getInstance() {
        if (sIOInstance == null) {
            sIOInstance = new GPUFreqExynos();
        }
        return sIOInstance;
    }

    public static final String BACKUP = "/data/.vennykt/gpu_stock_voltage";

    private static final String MAX_FREQ_STOCK = "/sys/kernel/gpu/gpu_max_clock";
    private static final String MIN_FREQ_STOCK = "/sys/kernel/gpu/gpu_min_clock";
    private static final String AVAILABLE_FREQS_STOCK = "/sys/kernel/gpu/gpu_freq_table";
    private static final String DRIVER_VERSION = "/sys/module/mali_kbase/version";

    private static final String MAX_S7_FREQ_STOCK = "/sys/devices/platform/gpusysfs/gpu_max_clock";
    private static final String MIN_S7_FREQ_STOCK = "/sys/devices/platform/gpusysfs/gpu_min_clock";
    private static final String AVAILABLE_S7_FREQS_STOCK = "/sys/devices/platform/gpusysfs/gpu_freq_table";

    private static final Pattern NON_NUMERIC_PATTERN = Pattern.compile("[^0-9.\\-]");

    private static final String[] MALI_DIRS = {
            "/sys/devices/platform/11500000.mali",
            "/sys/devices/11400000.mali",
            "/sys/devices/14ac0000.mali",
            "/sys/devices/platform/13900000.mali",
            "/sys/devices/platform/17500000.mali",
            "/sys/devices/platform/18500000.mali"
    };

    private static final String[] MAX_FREQ_STOCK_PATHS = {MAX_S7_FREQ_STOCK, MAX_FREQ_STOCK};
    private static final String[] MIN_FREQ_STOCK_PATHS = {MIN_S7_FREQ_STOCK, MIN_FREQ_STOCK};
    private static final String[] AVAILABLE_FREQS_STOCK_PATHS = {AVAILABLE_S7_FREQS_STOCK, AVAILABLE_FREQS_STOCK};

    public String AVAILABLE_VOLTS;
    private int AVAILABLE_VOLTS_OFFSET;
    private String CUR_FREQ;
    private Integer CUR_FREQ_OFFSET;
    private List<Integer> AVAILABLE_FREQS;
    private List<Integer> AVAILABLE_FREQS_SORT;
    private String MAX_FREQ;
    private String MIN_FREQ;
    private String GOVERNOR;
    private String TUNABLE_HIGHSPEED_CLOCK;
    private String TUNABLE_HIGHSPEED_LOAD;
    private String TUNABLE_HIGHSPEED_DELAY;
    private String POWER_POLICY;
    private String USAGE;

    private GPUFreqExynos() {
        for (String dir : MALI_DIRS) {
            if (!Utils.existFile(dir)) continue;

            if (AVAILABLE_VOLTS == null) {
                String voltTable = dir + "/volt_table";
                if (Utils.existFile(voltTable)) {
                    AVAILABLE_VOLTS = voltTable;
                    AVAILABLE_VOLTS_OFFSET = 1000;
                    if (AVAILABLE_FREQS == null) {
                        loadAvailableFreqs(voltTable);
                    }
                }
            }
            if (CUR_FREQ == null && Utils.existFile(dir + "/clock")) {
                CUR_FREQ = dir + "/clock";
                CUR_FREQ_OFFSET = 1;
            }
            if (MAX_FREQ == null && Utils.existFile(dir + "/max_clock")) {
                MAX_FREQ = dir + "/max_clock";
            }
            if (MIN_FREQ == null && Utils.existFile(dir + "/min_clock")) {
                MIN_FREQ = dir + "/min_clock";
            }
            if (GOVERNOR == null && Utils.existFile(dir + "/dvfs_governor")) {
                GOVERNOR = dir + "/dvfs_governor";
            }
            if (TUNABLE_HIGHSPEED_CLOCK == null && Utils.existFile(dir + "/highspeed_clock")) {
                TUNABLE_HIGHSPEED_CLOCK = dir + "/highspeed_clock";
            }
            if (TUNABLE_HIGHSPEED_LOAD == null && Utils.existFile(dir + "/highspeed_load")) {
                TUNABLE_HIGHSPEED_LOAD = dir + "/highspeed_load";
            }
            if (TUNABLE_HIGHSPEED_DELAY == null && Utils.existFile(dir + "/highspeed_delay")) {
                TUNABLE_HIGHSPEED_DELAY = dir + "/highspeed_delay";
            }
            if (POWER_POLICY == null && Utils.existFile(dir + "/power_policy")) {
                POWER_POLICY = dir + "/power_policy";
            }
            if (USAGE == null && Utils.existFile(dir + "/utilization")) {
                USAGE = dir + "/utilization";
            }
        }

        if (AVAILABLE_VOLTS == null) {
            String file = VoltageTables.findMaliVoltageTable(null);
            if (file != null) {
                AVAILABLE_VOLTS = file;
                AVAILABLE_VOLTS_OFFSET = 1000;
            }
        }

        if (MAX_FREQ == null) {
            for (String file : MAX_FREQ_STOCK_PATHS) {
                if (Utils.existFile(file)) {
                    MAX_FREQ = file;
                    break;
                }
            }
        }

        if (MIN_FREQ == null) {
            for (String file : MIN_FREQ_STOCK_PATHS) {
                if (Utils.existFile(file)) {
                    MIN_FREQ = file;
                    break;
                }
            }
        }

        if (AVAILABLE_FREQS == null) {
            for (String file : AVAILABLE_FREQS_STOCK_PATHS) {
                if (Utils.existFile(file)) {
                    loadAvailableFreqs(file);
                    break;
                }
            }
        }
        if (AVAILABLE_FREQS == null && AVAILABLE_VOLTS != null) {
            loadAvailableFreqs(AVAILABLE_VOLTS);
        }
    }

    private void loadAvailableFreqs(String file) {
        String value = VoltageTables.readFile(file);
        if (value == null || value.isEmpty()) return;

        List<Integer> freqs = new ArrayList<>();
        if ((file.equals(AVAILABLE_S7_FREQS_STOCK)) || (file.equals(AVAILABLE_FREQS_STOCK))) {
            String[] items = value.split("\\s+");
            for (String freq : items) {
                String number = freq == null ? "" : NON_NUMERIC_PATTERN.matcher(freq).replaceAll("");
                if (!number.isEmpty()) {
                    freqs.add(Utils.strToInt(number));
                }
            }
        } else {
            List<String> parsedFreqs = VoltageTables.parseFrequencyColumn(value, 1);
            if (parsedFreqs != null) {
                for (String freq : parsedFreqs) {
                    freqs.add(Utils.strToInt(freq));
                }
            }
        }

        if (freqs.isEmpty()) return;

        AVAILABLE_FREQS = new ArrayList<>(freqs);
        AVAILABLE_FREQS_SORT = new ArrayList<>(freqs);
        Collections.sort(AVAILABLE_FREQS_SORT);
    }

    public boolean needRefactor;
    public String refactor(String hz){
        if (hz.length() > 4){
            hz = String.valueOf(Utils.strToInt(hz) / 1000);
            needRefactor= true;
        }
        return hz;
    }

    public void setGovernor(String value, Context context) {
        switch (value){
            case "Default" :
                run(Control.write("0", GOVERNOR), GOVERNOR, context);
                break;
            case "Interactive" :
                run(Control.write("1", GOVERNOR), GOVERNOR, context);
                break;
            case "Static" :
                run(Control.write("2", GOVERNOR), GOVERNOR, context);
                break;
            case "Booster" :
                run(Control.write("3", GOVERNOR), GOVERNOR, context);
                break;
        }
    }

    public List<String> getAvailableGovernors() {
        String value = Utils.readFile(GOVERNOR);
        if (!value.isEmpty()) {
            String[] lines = value.split("\\r?\\n");
            List<String> governors = new ArrayList<>();
            for (String line : lines) {
                if (line.startsWith("[Current Governor]")){
                    break;
                }
                governors.add(line);
        }
            return governors;
        }
        return null;
    }

    public String getGovernor() {
        String value = Utils.readFile(GOVERNOR);
        if (!value.isEmpty()) {
            String[] lines = value.split("\\r?\\n");
            String governor = "";
            for (String line : lines) {
                if (line.startsWith("[Current Governor]")){
                    governor = line.replace("[Current Governor] ", "");
                }
            }
            return governor;
        }
        return null;
    }

    public boolean hasGovernor() {
        return GOVERNOR != null;
    }

    public void setMinFreq(int value, Context context) {
        run(Control.write(String.valueOf(value), MIN_FREQ), MIN_FREQ, context);
    }

    public int getMinFreq() {
        return Utils.strToInt(refactor(Utils.readFile(MIN_FREQ)));
    }

    public boolean hasMinFreq() {
        return MIN_FREQ != null;
    }

    public void setMaxFreq(int value, Context context) {
        run(Control.write(String.valueOf(value), MAX_FREQ), MAX_FREQ, context);
    }

    public int getMaxFreq() {
        return Utils.strToInt(refactor(Utils.readFile(MAX_FREQ)));
    }

    public boolean hasMaxFreq() {
        return MAX_FREQ != null;
    }

    public List<String> getAdjustedFreqs(Context context) {
        List<String> list = new ArrayList<>();
        if (getAvailableFreqs() != null) {
            for (int freq : getAvailableFreqs()) {
                list.add(Utils.strToInt(refactor(String.valueOf(freq))) + context.getString(R.string.mhz));
            }
        }
        return list;
    }

    public List<String> getFreqs() {
        List<String> list = new ArrayList<>();
        if (getAvailableFreqs() != null) {
            for (int freq : getAvailableFreqs()) {
                list.add(String.valueOf((freq)));
            }
        }
        Collections.sort(list);
        return list;
    }

    public List<Integer> getAvailableFreqs() {
        if (AVAILABLE_FREQS == null) return null;
        return AVAILABLE_FREQS;
    }

    public List<Integer> getAvailableFreqsSort() {
        if (AVAILABLE_FREQS_SORT == null) return null;
        return AVAILABLE_FREQS_SORT;
    }

    public int getCurFreqOffset() {
        return CUR_FREQ_OFFSET;
    }

    public int getCurFreq() {
        return Utils.strToInt(refactor(Utils.readFile(CUR_FREQ)));
    }

    public boolean hasCurFreq() {
        return CUR_FREQ != null;
    }

    public int getHighspeedClock() {
        return Utils.strToInt(Utils.readFile(TUNABLE_HIGHSPEED_CLOCK));
    }

    public void setHighspeedClock(String value, Context context) {
        run(Control.write(value, TUNABLE_HIGHSPEED_CLOCK), TUNABLE_HIGHSPEED_CLOCK, context);
    }

    public boolean hasHighspeedClock() {
        return TUNABLE_HIGHSPEED_CLOCK != null;
    }

    public int getHighspeedLoad() {
        return Utils.strToInt(Utils.readFile(TUNABLE_HIGHSPEED_LOAD));
    }

    public void setHighspeedLoad(int value, Context context) {
        run(Control.write(String.valueOf(value), TUNABLE_HIGHSPEED_LOAD), TUNABLE_HIGHSPEED_LOAD, context);
    }

    public boolean hasHighspeedLoad() {
        return TUNABLE_HIGHSPEED_LOAD != null;
    }

    public int getHighspeedDelay() {
        return Utils.strToInt(Utils.readFile(TUNABLE_HIGHSPEED_DELAY));
    }

    public void setHighspeedDelay(int value, Context context) {
        run(Control.write(String.valueOf(value), TUNABLE_HIGHSPEED_DELAY), TUNABLE_HIGHSPEED_DELAY, context);
    }

    public boolean hasHighspeedDelay() {
        return TUNABLE_HIGHSPEED_DELAY != null;
    }

    public void setVoltage(Integer freq, String voltage, Context context) {
        if (!hasVoltage()) return;

        String volt = String.valueOf((int)(Utils.strToFloat(voltage) * AVAILABLE_VOLTS_OFFSET));
        run(Control.write(freq + " " + volt, AVAILABLE_VOLTS), AVAILABLE_VOLTS + freq, context);
    }

    public List<String> getStockVoltages() {
        if (!hasVoltage()) return null;

        String value = VoltageTables.readFile(BACKUP);
        if (value == null || value.isEmpty()) {
            value = VoltageTables.readFile(AVAILABLE_VOLTS);
        }
        return VoltageTables.parseTableColumn(value, 1, getVoltageOffset());
    }

    public List<String> getVoltages() {
        if (!hasVoltage()) return null;

        return VoltageTables.parseTableColumn(VoltageTables.readFile(AVAILABLE_VOLTS),
                1, getVoltageOffset());
    }

    private Boolean mHasVoltage;

    public boolean hasVoltage() {
        if (mHasVoltage == null) {
            mHasVoltage = AVAILABLE_VOLTS != null && VoltageTables.hasVoltageTable(AVAILABLE_VOLTS);
        }
        return mHasVoltage;
    }

    public void setPowerPolicy(String value, Context context) {
        run(Control.write(value, POWER_POLICY), POWER_POLICY, context);
    }

    public String getPowerPolicy() {
        String[] policies = Utils.readFile(POWER_POLICY).split(" ");
        for (String policy : policies) {
            if (policy.startsWith("[") && policy.endsWith("]")) {
                return policy.replace("[", "").replace("]", "");
            }
        }
        return "";
    }

    public List<String> getPowerPolicies() {
        String[] policies = Utils.readFile(POWER_POLICY).split(" ");
        List<String> list = new ArrayList<>();
        for (String policy : policies) {
            list.add(policy.replace("[", "").replace("]", ""));
        }
        return list;
    }

    public boolean hasPowerPolicy() {
        return POWER_POLICY != null;
    }

    public int getUsage() {
        return Utils.strToInt(Utils.readFile(USAGE));
    }

    public boolean hasUsage() {
        return USAGE != null;
    }

    public int getVoltageOffset () {
        return AVAILABLE_VOLTS_OFFSET != 0 ? AVAILABLE_VOLTS_OFFSET : 1;
    }

    public boolean hasDriverVersion() {
        return Utils.existFile(DRIVER_VERSION);
    }

    public static String getDriverVersion() {
        return Utils.readFile(DRIVER_VERSION);
    }

    public boolean supported() {
        return hasCurFreq() || hasVoltage()
                || (hasMaxFreq() && getAvailableFreqs() != null)
                || (hasMinFreq() && getAvailableFreqs() != null)
                || hasGovernor()
                || hasHighspeedClock() || hasHighspeedLoad() || hasHighspeedDelay()
                || hasPowerPolicy() || hasUsage() ;
    }

    private void run(String command, String id, Context context) {
        Control.runSetting(command, ApplyOnBootFragment.GPU, id, context);
    }

}
