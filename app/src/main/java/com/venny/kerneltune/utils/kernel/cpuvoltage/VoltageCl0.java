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
package com.venny.kerneltune.utils.kernel.cpuvoltage;

import android.content.Context;

import com.venny.kerneltune.fragments.ApplyOnBootFragment;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.kernel.VoltageTables;
import com.venny.kerneltune.utils.root.Control;

import java.util.Arrays;
import java.util.List;

/**
 * Created by willi on 07.05.16.
 */
public class VoltageCl0 {

    public static final String BACKUP = "/data/.vennykt/cpuCl0_stock_voltage";

    public static final String CL0_VOLTAGE = "/sys/devices/system/cpu/cpufreq/mp-cpufreq/cluster0_volt_table";

    private static final int OFFSET = 1000;
    private static final int OFFSET_FREQ = 1000;

    private static String PATH;
    private static boolean sChecked;
    private static String[] sFreqs;

    public static void setVoltage(String freq, String voltage, Context context) {
        if (!supported() || getFreqs() == null) return;

        freq = String.valueOf(Utils.strToInt(freq) * OFFSET_FREQ);
        String volt = String.valueOf((int) (Utils.strToFloat(voltage) * OFFSET));
        run(Control.write(freq + " " + volt, PATH), PATH + freq, context);
    }

    public static int getOffset() {
        return PATH != null ? OFFSET : 1;
    }

    public static List<String> getStockVoltages() {
        if (!supported()) return null;

        String value = VoltageTables.readFile(BACKUP);
        if (value == null || value.isEmpty()) {
            value = VoltageTables.readFile(PATH);
        }
        return VoltageTables.parseTableColumn(value, 1, getOffset());
    }

    public static List<String> getVoltages() {
        if (!supported()) return null;

        return VoltageTables.parseTableColumn(VoltageTables.readFile(PATH), 1, getOffset());
    }

    public static List<String> getFreqs() {
        if (!supported()) return null;

        if (sFreqs == null) {
            List<String> freqs = VoltageTables.parseFrequencyColumn(
                    VoltageTables.readFile(PATH), OFFSET_FREQ);
            if (freqs != null) {
                sFreqs = freqs.toArray(new String[0]);
            }
        }
        if (sFreqs == null) return null;
        return Arrays.asList(sFreqs);
    }

    public static boolean supported() {
        if (!sChecked) {
            sChecked = true;
            PATH = VoltageTables.findCpuVoltageTable(CL0_VOLTAGE, "cluster0", "cl0");
        }
        return PATH != null;
    }

    public static String getPath() {
        supported();
        return PATH;
    }

    public static boolean isSingleCluster() {
        return VoltageTables.isSingleClusterCpuVoltageTable(getPath());
    }

    private static void run(String command, String id, Context context) {
        Control.runSetting(command, ApplyOnBootFragment.CPU_CL0_VOLTAGE, id, context);
    }

}
