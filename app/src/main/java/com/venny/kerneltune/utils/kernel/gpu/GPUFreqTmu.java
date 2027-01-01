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

import com.venny.kerneltune.fragments.ApplyOnBootFragment;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.root.Control;
import com.venny.kerneltune.utils.root.RootUtils;

import java.util.HashSet;
import java.util.Set;

/**
 * Created by Morogoku on 26.06.18.
 */
public class GPUFreqTmu {

    private static GPUFreqTmu sIOInstance;

    public static GPUFreqTmu getInstance() {
        if (sIOInstance == null) {
            sIOInstance = new GPUFreqTmu();
        }
        return sIOInstance;
    }

    private static final String[] MALI_DIRS = {
            "/sys/devices/platform/11500000.mali",
            "/sys/devices/11400000.mali",
            "/sys/devices/14ac0000.mali",
            "/sys/devices/platform/13900000.mali",
            "/sys/devices/platform/17500000.mali"
    };

    private String TMU;
    private String THROTTLING1;
    private String THROTTLING2;
    private String THROTTLING3;
    private String THROTTLING4;
    private String TRIPPING;

    private GPUFreqTmu() {
        GPUFreqExynos exynos = GPUFreqExynos.getInstance();
        String maliDir = exynos.getMaliDir();
        if (maliDir != null) {
            if (exynos.hasMaliFile("tmu")) TMU = maliDir + "/tmu";
            if (exynos.hasMaliFile("throttling1")) THROTTLING1 = maliDir + "/throttling1";
            if (exynos.hasMaliFile("throttling2")) THROTTLING2 = maliDir + "/throttling2";
            if (exynos.hasMaliFile("throttling3")) THROTTLING3 = maliDir + "/throttling3";
            if (exynos.hasMaliFile("throttling4")) THROTTLING4 = maliDir + "/throttling4";
            if (exynos.hasMaliFile("tripping")) TRIPPING = maliDir + "/tripping";
            return;
        }

        StringBuilder script = new StringBuilder("for d in");
        for (String dir : MALI_DIRS) {
            script.append(" '").append(dir).append('\'');
        }
        script.append("; do if [ -d \"$d\" ]; then echo \"DIR:$d\"; ls -1 \"$d\" 2>/dev/null; break; fi; done");

        String foundDir = null;
        Set<String> files = new HashSet<>();
        String output = RootUtils.runCommand(script.toString());
        if (output != null && !output.isEmpty()) {
            for (String rawLine : output.split("\\r?\\n")) {
                String line = rawLine.trim();
                if (line.isEmpty()) continue;
                if (line.startsWith("DIR:")) {
                    foundDir = line.substring(4);
                } else if (foundDir != null) {
                    files.add(line);
                }
            }
        }
        if (foundDir != null) {
            if (files.contains("tmu")) TMU = foundDir + "/tmu";
            if (files.contains("throttling1")) THROTTLING1 = foundDir + "/throttling1";
            if (files.contains("throttling2")) THROTTLING2 = foundDir + "/throttling2";
            if (files.contains("throttling3")) THROTTLING3 = foundDir + "/throttling3";
            if (files.contains("throttling4")) THROTTLING4 = foundDir + "/throttling4";
            if (files.contains("tripping")) TRIPPING = foundDir + "/tripping";
        }
    }

    public void enableTmu(boolean enable, Context context) {
        run(Control.write(enable ? "1" : "0", TMU), TMU, context);
    }

    public boolean isTmuEnabled() {
        return Utils.readFile(TMU).equals("1");
    }

    public boolean hasTmu() {
        return TMU != null;
    }

    public void setThrottling1(String value, Context context) {
        run(Control.write(value, THROTTLING1), THROTTLING1, context);
    }

    public int getThrottling1() {
        return Utils.strToInt(Utils.readFile(THROTTLING1));
    }

    public boolean hasThrottling1() {
        return THROTTLING1 != null;
    }

    public void setThrottling2(String value, Context context) {
        run(Control.write(value, THROTTLING2), THROTTLING2, context);
    }

    public int getThrottling2() {
        return Utils.strToInt(Utils.readFile(THROTTLING2));
    }

    public boolean hasThrottling2() {
        return THROTTLING2 != null;
    }

    public void setThrottling3(String value, Context context) {
        run(Control.write(value, THROTTLING3), THROTTLING3, context);
    }

    public int getThrottling3() {
        return Utils.strToInt(Utils.readFile(THROTTLING3));
    }

    public boolean hasThrottling3() {
        return THROTTLING3 != null;
    }

    public void setThrottling4(String value, Context context) {
        run(Control.write(value, THROTTLING4), THROTTLING4, context);
    }

    public int getThrottling4() {
        return Utils.strToInt(Utils.readFile(THROTTLING4));
    }

    public boolean hasThrottling4() {
        return THROTTLING4 != null;
    }

    public void setTripping(String value, Context context) {
        run(Control.write(value, TRIPPING), TRIPPING, context);
    }

    public int getTripping() {
        return Utils.strToInt(Utils.readFile(TRIPPING));
    }

    public boolean hasTripping() {
        return TRIPPING != null;
    }

    public boolean supported() {
        return hasTmu() || hasThrottling1() || hasThrottling2() || hasThrottling3()
                || hasThrottling4() || hasTripping();
    }

    private void run(String command, String id, Context context) {
        Control.runSetting(command, ApplyOnBootFragment.GPU, id, context);
    }
}
