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
        for (String dir : MALI_DIRS) {
            if (!Utils.existFile(dir)) continue;

            if (TMU == null && Utils.existFile(dir + "/tmu")) {
                TMU = dir + "/tmu";
            }
            if (THROTTLING1 == null && Utils.existFile(dir + "/throttling1")) {
                THROTTLING1 = dir + "/throttling1";
            }
            if (THROTTLING2 == null && Utils.existFile(dir + "/throttling2")) {
                THROTTLING2 = dir + "/throttling2";
            }
            if (THROTTLING3 == null && Utils.existFile(dir + "/throttling3")) {
                THROTTLING3 = dir + "/throttling3";
            }
            if (THROTTLING4 == null && Utils.existFile(dir + "/throttling4")) {
                THROTTLING4 = dir + "/throttling4";
            }
            if (TRIPPING == null && Utils.existFile(dir + "/tripping")) {
                TRIPPING = dir + "/tripping";
            }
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
