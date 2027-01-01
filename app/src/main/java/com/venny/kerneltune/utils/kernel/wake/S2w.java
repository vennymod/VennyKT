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
package com.venny.kerneltune.utils.kernel.wake;

import android.content.Context;

import com.venny.kerneltune.R;
import com.venny.kerneltune.fragments.ApplyOnBootFragment;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.root.Control;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Created by willi on 24.06.16.
 */
public class S2w {

    private static S2w sInstance;

    public static S2w getInstance() {
        if (sInstance == null) {
            sInstance = new S2w();
        }
        return sInstance;
    }

    private static final String S2W_ONLY = "/sys/android_touch/s2w_s2sonly";
    private static final String SW2 = "/sys/android_touch/sweep2wake";
    private static final String SW2_2 = "/sys/android_touch2/sweep2wake";

    private static final int[] DIRECTION_FLAGS = {1, 2, 4, 8};
    private static final int[] DIRECTION_RES = {
            R.string.right, R.string.left, R.string.up, R.string.down
    };

    private final String LENIENT = "/sys/android_touch/sweep2wake_sensitive";

    private final LinkedHashMap<String, List<Integer>> mFiles = new LinkedHashMap<>();
    private final List<Integer> mS2w2Menu = new ArrayList<>();
    private final List<Integer> mS2w3Menu = new ArrayList<>();
    private final List<Integer> mGenericMenu = new ArrayList<>();

    {
        mS2w2Menu.add(R.string.disabled);
        mS2w2Menu.add(R.string.s2w_right);
        mS2w2Menu.add(R.string.s2w_left);
        mS2w2Menu.add(R.string.s2w_up);
        mS2w2Menu.add(R.string.s2w_down);
        mS2w2Menu.add(R.string.s2w_any);

        mS2w3Menu.add(R.string.slide_right);
        mS2w3Menu.add(R.string.slide_left);
        mS2w3Menu.add(R.string.slide_up);
        mS2w3Menu.add(R.string.slide_down);

        mGenericMenu.add(R.string.disabled);
        mGenericMenu.add(R.string.enabled);

        mFiles.put(S2W_ONLY, mGenericMenu);
        mFiles.put(SW2, mS2w3Menu);
        mFiles.put(SW2_2, mS2w2Menu);
    }

    private String FILE;

    private S2w() {
        for (String file : mFiles.keySet()) {
            if (Utils.existFile(file)) {
                FILE = file;
                break;
            }
        }
    }

    public void enableLenient(boolean enable, Context context) {
        run(Control.write(enable ? "1" : "0", LENIENT), LENIENT, context);
    }

    public boolean isLenientEnabled() {
        return Utils.readFile(LENIENT).equals("1");
    }

    public boolean hasLenient() {
        return Utils.existFile(LENIENT);
    }

    public void set(int value, Context context) {
        run(Control.write(String.valueOf(value), FILE), FILE, context);
    }

    public int get() {
        return Utils.strToInt(Utils.readFile(FILE));
    }

    public String getStringValue(Context context, int value) {
        if (value == 0) {
            return context.getString(R.string.disabled);
        }
        if (value < 0 || value > 15) {
            return context.getString(R.string.not_in_range);
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < DIRECTION_FLAGS.length; i++) {
            if ((value & DIRECTION_FLAGS[i]) != 0) {
                if (result.length() > 0) {
                    result.append(", ");
                }
                result.append(context.getString(DIRECTION_RES[i]));
            }
        }
        return result.toString();
    }

    public List<String> getMenu(Context context) {
        List<String> list = new ArrayList<>();
        for (int id : mFiles.get(FILE)) {
            list.add(context.getString(id));
        }
        return list;
    }

    public boolean supported() {
        return FILE != null;
    }

    private void run(String command, String id, Context context) {
        Control.runSetting(command, ApplyOnBootFragment.WAKE, id, context);
    }

}
