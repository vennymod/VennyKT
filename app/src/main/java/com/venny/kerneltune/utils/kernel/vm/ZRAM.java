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

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Created by willi on 03.08.16.
 */
public class ZRAM {

    private static final String ZRAM = "/sys/block/zram0";
    private static final String BLOCK = "/dev/block/zram0";
    private static final String DISKSIZE = "/sys/block/zram0/disksize";
    private static final String RESET = "/sys/block/zram0/reset";
    private static final String COMPRESSION = "/sys/block/zram0/comp_algorithm";
    private static final Pattern WHITESPACE_SPLIT = Pattern.compile("\\s+");

    public static void setDisksize(final long value, final Context context) {
        long size = value * 1024 * 1024;

        run(Control.write("1", RESET), RESET, context);
        run(Control.write(String.valueOf(size), DISKSIZE), DISKSIZE, context);
    }

    public static int getDisksize() {
        long value = Utils.strToLong(Utils.readFile(DISKSIZE)) / 1024 / 1024;

        return (int) value;
    }

    public static void setCompAlgorithm(String value, Context context) {
        run(Control.write(value, COMPRESSION), COMPRESSION, context);
    }

    public static String getCompAlgorithm() {
        String value = Utils.readFile(COMPRESSION);
        if (value == null) return "";

        String trimmed = value.trim();
        if (trimmed.isEmpty()) return "";

        for (String algorithm : WHITESPACE_SPLIT.split(trimmed)) {
            if (algorithm.startsWith("[") && algorithm.endsWith("]")) {
                return algorithm.substring(1, algorithm.length() - 1);
            }
        }
        return "";
    }

    public static List<String> getCompAlgorithms() {
        List<String> list = new ArrayList<>();
        String value = Utils.readFile(COMPRESSION);
        if (value == null) return list;

        String trimmed = value.trim();
        if (trimmed.isEmpty()) return list;

        for (String algorithm : WHITESPACE_SPLIT.split(trimmed)) {
            String normalized = algorithm.replace("[", "").replace("]", "");
            if (!normalized.isEmpty()) {
                list.add(normalized);
            }
        }
        return list;
    }

    public static void enable(boolean enable, Context context) {
        if(enable){
            run("mkswap " + BLOCK + " > /dev/null 2>&1", BLOCK + "mkswap", context);
            run("swapon " + BLOCK + " > /dev/null 2>&1", BLOCK + "swapon", context);
        } else{
            run("swapoff " + BLOCK + " > /dev/null 2>&1", BLOCK + "swapoff", context);
        }
    }

    public static boolean isEnabled(){
        return Utils.strToLong(Utils.readFile(DISKSIZE)) != 0;
    }

    public static boolean supported() {
        return Utils.existFile(ZRAM);
    }

    private static void run(String command, String id, Context context) {
        Control.runSetting(command, ApplyOnBootFragment.VM, id, context);
    }

}
