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
package com.venny.kerneltune.utils.root;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;

import com.venny.kerneltune.database.Settings;
import com.venny.kerneltune.services.monitor.Monitor;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.Log;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Created by willi on 02.05.16.
 */
public class Control {

    private static Control sControl;

    private volatile boolean mProfileMode;
    private final LinkedHashMap<String, String> mProfileCommands = new LinkedHashMap<>();

    private final Executor mExecutor = Executors.newSingleThreadExecutor();
    private final AtomicInteger mPending = new AtomicInteger();
    private Settings mSettings;
    private long mSettingsLastModified = -1;

    public static String setProp(String prop, String value) {
        return "setprop " + RootUtils.shellQuote(prop) + " " + RootUtils.shellQuote(value);
    }

    public static String startService(String prop) {
        return setProp("ctl.start", prop) + ";start " + RootUtils.shellQuote(prop);
    }

    public static String stopService(String prop) {
        return setProp("ctl.stop", prop) + ";stop " + RootUtils.shellQuote(prop);
    }

    public static String write(String text, String path) {
        return "echo " + RootUtils.shellQuote(text) + " > " + RootUtils.shellQuote(path);
    }

    public static String chmod(String permission, String file) {
        return "chmod " + RootUtils.shellQuote(permission) + " " + RootUtils.shellQuote(file);
    }

    public static String chown(String group, String file) {
        return "chown " + RootUtils.shellQuote(group) + " " + RootUtils.shellQuote(file);
    }

    private void apply(String command, String category, String id, final Context context) {
        if (context != null) {
            if (mProfileMode) {
                Log.i("Added to profile: " + id);
                mProfileCommands.put(id, command);
            } else {
                File settingsFile = new File(context.getFilesDir(), "settings.json");
                long lastModified = settingsFile.lastModified();
                if (mSettings == null || lastModified != mSettingsLastModified) {
                    mSettings = new Settings(context);
                    mSettingsLastModified = lastModified;
                }
                mSettings.deleteSetting(category, id);
                mSettings.putSetting(category, command, id);
                if (mPending.get() == 1) {
                    mSettings.commit();
                    mSettingsLastModified = settingsFile.lastModified();
                }
                Log.i("saved " + id);
            }
        }

        if (!command.startsWith("#")) {
            RootUtils.runCommand(command);
            Log.i(command);
            if (context != null && AppSettings.isDataSharing(context)) {
                context.bindService(new Intent(context, Monitor.class), new ServiceConnection() {
                            @Override
                            public void onServiceConnected(ComponentName componentName,
                                                           IBinder iBinder) {
                                Monitor.MonitorBinder monitorBinder =
                                        (Monitor.MonitorBinder) iBinder;
                                monitorBinder.onSettingsChange();
                                context.unbindService(this);
                            }

                            @Override
                            public void onServiceDisconnected(ComponentName componentName) {
                            }
                        },
                        0);
            }
        }
    }

    private synchronized void run(final String command, final String category, final String id,
                                  final Context context) {
        mPending.incrementAndGet();
        mExecutor.execute(() -> {
            try {
                apply(command, category, id, context);
            } finally {
                mPending.decrementAndGet();
            }
        });
    }

    private static Control getInstance() {
        if (sControl == null) {
            sControl = new Control();
        }
        return sControl;
    }

    public static void setProfileMode(boolean mode) {
        getInstance().mProfileMode = mode;
    }

    public static LinkedHashMap<String, String> getProfileCommands() {
        return getInstance().mProfileCommands;
    }

    public static void clearProfileCommands() {
        getInstance().mProfileCommands.clear();
    }

    public static void runSetting(String command, String category, String id, Context context) {
        getInstance().run(command, category, id, context);
    }

}
