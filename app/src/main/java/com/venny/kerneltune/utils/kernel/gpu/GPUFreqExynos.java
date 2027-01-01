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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
    private String mMaliDir;
    private final Set<String> mMaliFiles = new HashSet<>();
    private boolean mHasDriverVersion;
    private static String sDriverVersion;
    private List<String> mStockVoltages;
    private Boolean mHasVoltage;
    private int mCachedMaxFreq = -1;

    private GPUFreqExynos() {
        StringBuilder script = new StringBuilder();
        script.append("for d in");
        for (String dir : MALI_DIRS) {
            script.append(" '").append(dir).append('\'');
        }
        script.append("; do if [ -d \"$d\" ]; then echo \"DIR:$d\"; ls -1 \"$d\" 2>/dev/null; break; fi; done;");
        for (String file : MAX_FREQ_STOCK_PATHS) {
            script.append(" [ -e '").append(file).append("' ] && echo \"EXIST:").append(file).append("\";");
        }
        for (String file : MIN_FREQ_STOCK_PATHS) {
            script.append(" [ -e '").append(file).append("' ] && echo \"EXIST:").append(file).append("\";");
        }
        for (String file : AVAILABLE_FREQS_STOCK_PATHS) {
            script.append(" [ -e '").append(file).append("' ] && echo \"EXIST:").append(file).append("\";");
        }
        script.append(" [ -e '").append(DRIVER_VERSION).append("' ] && echo \"EXIST:").append(DRIVER_VERSION).append("\";");

        Set<String> existingExtras = new HashSet<>();
        String output = RootUtils.runCommand(script.toString());
        if (output != null && !output.isEmpty()) {
            for (String rawLine : output.split("\\r?\\n")) {
                String line = rawLine.trim();
                if (line.isEmpty()) continue;
                if (line.startsWith("DIR:")) {
                    mMaliDir = line.substring(4);
                } else if (line.startsWith("EXIST:")) {
                    existingExtras.add(line.substring(6));
                } else if (mMaliDir != null) {
                    mMaliFiles.add(line);
                }
            }
        }

        if (mMaliDir != null) {
            if (mMaliFiles.contains("volt_table")) {
                AVAILABLE_VOLTS = mMaliDir + "/volt_table";
                AVAILABLE_VOLTS_OFFSET = 1000;
            }
            if (mMaliFiles.contains("clock")) {
                CUR_FREQ = mMaliDir + "/clock";
                CUR_FREQ_OFFSET = 1;
            }
            if (mMaliFiles.contains("max_clock")) {
                MAX_FREQ = mMaliDir + "/max_clock";
            }
            if (mMaliFiles.contains("min_clock")) {
                MIN_FREQ = mMaliDir + "/min_clock";
            }
            if (mMaliFiles.contains("dvfs_governor")) {
                GOVERNOR = mMaliDir + "/dvfs_governor";
            }
            if (mMaliFiles.contains("highspeed_clock")) {
                TUNABLE_HIGHSPEED_CLOCK = mMaliDir + "/highspeed_clock";
            }
            if (mMaliFiles.contains("highspeed_load")) {
                TUNABLE_HIGHSPEED_LOAD = mMaliDir + "/highspeed_load";
            }
            if (mMaliFiles.contains("highspeed_delay")) {
                TUNABLE_HIGHSPEED_DELAY = mMaliDir + "/highspeed_delay";
            }
            if (mMaliFiles.contains("power_policy")) {
                POWER_POLICY = mMaliDir + "/power_policy";
            }
            if (mMaliFiles.contains("utilization")) {
                USAGE = mMaliDir + "/utilization";
            }
        }

        mHasDriverVersion = existingExtras.contains(DRIVER_VERSION);

        if (AVAILABLE_VOLTS == null) {
            String file = VoltageTables.findMaliVoltageTable(null);
            if (file != null) {
                AVAILABLE_VOLTS = file;
                AVAILABLE_VOLTS_OFFSET = 1000;
            }
        }

        if (MAX_FREQ == null) {
            for (String file : MAX_FREQ_STOCK_PATHS) {
                if (existingExtras.contains(file)) {
                    MAX_FREQ = file;
                    break;
                }
            }
        }

        if (MIN_FREQ == null) {
            for (String file : MIN_FREQ_STOCK_PATHS) {
                if (existingExtras.contains(file)) {
                    MIN_FREQ = file;
                    break;
                }
            }
        }

        if (AVAILABLE_VOLTS != null) {
            String voltContent = VoltageTables.readFile(AVAILABLE_VOLTS);
            mHasVoltage = hasVoltageEntries(voltContent);
            if (voltContent != null && !voltContent.isEmpty()) {
                parseAvailableFreqs(AVAILABLE_VOLTS, voltContent);
            }
        } else {
            mHasVoltage = false;
        }

        if (AVAILABLE_FREQS == null) {
            for (String file : AVAILABLE_FREQS_STOCK_PATHS) {
                if (existingExtras.contains(file)) {
                    loadAvailableFreqs(file);
                    break;
                }
            }
        }
    }

    String getMaliDir() {
        return mMaliDir;
    }

    boolean hasMaliFile(String name) {
        return mMaliFiles.contains(name);
    }

    private static boolean hasVoltageEntries(String value) {
        if (value == null || value.isEmpty()) return false;
        int freqCount = 0;
        int voltCount = 0;
        for (String line : value.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
            String[] parts = trimmed.split("\\s+");
            if (parts.length > 0 && !NON_NUMERIC_PATTERN.matcher(parts[0]).replaceAll("").isEmpty()) {
                freqCount++;
            }
            if (parts.length > 1 && !NON_NUMERIC_PATTERN.matcher(parts[1]).replaceAll("").isEmpty()) {
                voltCount++;
            }
        }
        return freqCount > 0 && freqCount == voltCount;
    }

    private void loadAvailableFreqs(String file) {
        String value = VoltageTables.readFile(file);
        if (value == null || value.isEmpty()) return;
        parseAvailableFreqs(file, value);
    }

    private void parseAvailableFreqs(String file, String value) {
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

    public String readGovernorRaw() {
        return GOVERNOR == null ? "" : Utils.readFile(GOVERNOR);
    }

    public List<String> parseAvailableGovernors(String value) {
        if (value != null && !value.isEmpty()) {
            String[] lines = value.split("\\r?\\n");
            List<String> governors = new ArrayList<>();
            for (String line : lines) {
                if (line.startsWith("[Current Governor]")) {
                    break;
                }
                governors.add(line);
            }
            return governors;
        }
        return null;
    }

    public String parseCurrentGovernor(String value) {
        if (value != null && !value.isEmpty()) {
            String[] lines = value.split("\\r?\\n");
            String governor = "";
            for (String line : lines) {
                if (line.startsWith("[Current Governor]")) {
                    governor = line.replace("[Current Governor] ", "");
                }
            }
            return governor;
        }
        return null;
    }

    public List<String> getAvailableGovernors() {
        return parseAvailableGovernors(readGovernorRaw());
    }

    public String getGovernor() {
        return parseCurrentGovernor(readGovernorRaw());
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
        mCachedMaxFreq = Utils.strToInt(refactor(String.valueOf(value)));
        run(Control.write(String.valueOf(value), MAX_FREQ), MAX_FREQ, context);
    }

    public int getMaxFreq() {
        int val = Utils.strToInt(refactor(Utils.readFile(MAX_FREQ)));
        mCachedMaxFreq = val;
        return val;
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
        if (mStockVoltages == null) {
            String value = VoltageTables.readFile(BACKUP);
            if (value == null || value.isEmpty()) {
                value = VoltageTables.readFile(AVAILABLE_VOLTS);
            }
            mStockVoltages = VoltageTables.parseTableColumn(value, 1, getVoltageOffset());
        }
        return mStockVoltages;
    }

    public List<String> getVoltages() {
        if (!hasVoltage()) return null;

        return VoltageTables.parseTableColumn(VoltageTables.readFile(AVAILABLE_VOLTS),
                1, getVoltageOffset());
    }

    public boolean hasVoltage() {
        if (mHasVoltage == null) {
            mHasVoltage = AVAILABLE_VOLTS != null && VoltageTables.hasVoltageTable(AVAILABLE_VOLTS);
        }
        return mHasVoltage;
    }

    public void setPowerPolicy(String value, Context context) {
        run(Control.write(value, POWER_POLICY), POWER_POLICY, context);
    }

    public String readPowerPolicyRaw() {
        return POWER_POLICY == null ? "" : Utils.readFile(POWER_POLICY);
    }

    public String parseCurrentPowerPolicy(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        String[] policies = raw.split(" ");
        for (String policy : policies) {
            if (policy.startsWith("[") && policy.endsWith("]")) {
                return policy.replace("[", "").replace("]", "");
            }
        }
        return "";
    }

    public List<String> parsePowerPolicies(String raw) {
        List<String> list = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return list;
        String[] policies = raw.split(" ");
        for (String policy : policies) {
            if (!policy.isEmpty()) {
                list.add(policy.replace("[", "").replace("]", ""));
            }
        }
        return list;
    }

    public String getPowerPolicy() {
        return parseCurrentPowerPolicy(readPowerPolicyRaw());
    }

    public List<String> getPowerPolicies() {
        return parsePowerPolicies(readPowerPolicyRaw());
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

    /**
     * Reads current frequency, max frequency, and usage in a single root command.
     * Returns {curFreq, maxFreq, usage}.
     */
    public int[] readLiveStats() {
        int[] stats = new int[]{0, Math.max(mCachedMaxFreq, 0), 0};
        boolean needMax = mCachedMaxFreq <= 0 && MAX_FREQ != null;
        if (CUR_FREQ == null && !needMax && USAGE == null) {
            return stats;
        }
        StringBuilder cmd = new StringBuilder();
        if (CUR_FREQ != null) {
            cmd.append("echo \"C:$(cat '").append(CUR_FREQ).append("' 2>/dev/null)\";");
        }
        if (needMax) {
            cmd.append("echo \"M:$(cat '").append(MAX_FREQ).append("' 2>/dev/null)\";");
        }
        if (USAGE != null) {
            cmd.append("echo \"U:$(cat '").append(USAGE).append("' 2>/dev/null)\";");
        }
        String output = RootUtils.runCommand(cmd.toString());
        if (output != null && !output.isEmpty()) {
            for (String line : output.split("\\r?\\n")) {
                if (line.startsWith("C:")) {
                    stats[0] = Utils.strToInt(refactor(line.substring(2).trim()));
                } else if (line.startsWith("M:")) {
                    stats[1] = Utils.strToInt(refactor(line.substring(2).trim()));
                    mCachedMaxFreq = stats[1];
                } else if (line.startsWith("U:")) {
                    stats[2] = Utils.strToInt(line.substring(2).trim());
                }
            }
        }
        return stats;
    }

    public int getVoltageOffset () {
        return AVAILABLE_VOLTS_OFFSET != 0 ? AVAILABLE_VOLTS_OFFSET : 1;
    }

    public boolean hasDriverVersion() {
        return mHasDriverVersion;
    }

    public static String getDriverVersion() {
        if (sDriverVersion == null) {
            sDriverVersion = Utils.readFile(DRIVER_VERSION);
        }
        return sDriverVersion;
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
