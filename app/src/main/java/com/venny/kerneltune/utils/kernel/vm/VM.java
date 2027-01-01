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
package com.venny.kerneltune.utils.kernel.vm;

import android.content.Context;

import com.venny.kerneltune.fragments.ApplyOnBootFragment;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.root.Control;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Created by willi on 29.06.16.
 */
public class VM {

    private static final String PATH = "/proc/sys/vm";
    private static final List<String> COMMON_VM = Arrays.asList("swappiness", "dirty_ratio", "dirty_background_ratio",
            "dirty_expire_centisecs", "dirty_writeback_centisecs", "min_free_kbytes", "oom_kill_allocating_task",
            "overcommit_ratio", "vfs_cache_pressure", "laptop_mode", "extra_free_kbytes");
    private static final List<String> REMOVED_VM = Collections.singletonList("swappiness");
    private static List<String> sAllVm;

    private static synchronized List<String> getAllSupportedVm() {
        if (sAllVm == null) {
            List<String> listVm = new ArrayList<>();
            listVm.add("swappiness");

            File[] files = new File(PATH).listFiles();
            if (files != null) {
                for (File file : files) {
                    if (!REMOVED_VM.contains(file.getName())) {
                        listVm.add(file.getName());
                    }
                }
            }
            sAllVm = listVm;
        }
        return sAllVm;
    }

    private static List<String> getList(boolean completeList) {
        return completeList ? getAllSupportedVm() : COMMON_VM;
    }

    public static void setValue(String value, int position, Context context, boolean completeList) {
        String name = getList(completeList).get(position);
        run(Control.write(value, PATH + "/" + name), PATH + "/" + name, context);
    }

    public static String getValue(int position, boolean completeList) {
        return Utils.readFile(PATH + "/" + getList(completeList).get(position));
    }

    public static String getName(int position, boolean completeList) {
        return getList(completeList).get(position);
    }

    public static int size(boolean completeList) {
        return getList(completeList).size();
    }

    private static void run(String command, String id, Context context) {
        Control.runSetting(command, ApplyOnBootFragment.VM, id, context);
    }

}
