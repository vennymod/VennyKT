/*
 * Copyright (C) 2017 Willi Ye <williye97@gmail.com>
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
package com.venny.kerneltune.services.boot;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import androidx.core.app.NotificationCompat;

import com.venny.kerneltune.R;
import com.venny.kerneltune.activities.MainActivity;
import com.venny.kerneltune.database.Settings;
import com.venny.kerneltune.database.tools.customcontrols.Controls;
import com.venny.kerneltune.database.tools.profiles.Profiles;
import com.venny.kerneltune.fragments.ApplyOnBootFragment;
import com.venny.kerneltune.fragments.kernel.CPUHotplugFragment;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.NotificationId;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.kernel.cpu.CPUFreq;
import com.venny.kerneltune.utils.kernel.cpu.MSMPerformance;
import com.venny.kerneltune.utils.kernel.cpuhotplug.CoreCtl;
import com.venny.kerneltune.utils.kernel.cpuhotplug.MPDecision;
import com.venny.kerneltune.utils.root.Control;
import com.venny.kerneltune.utils.root.RootFile;
import com.venny.kerneltune.utils.root.RootUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Created by willi on 24.11.17.
 */

public class ApplyOnBoot {

    private static volatile boolean sCancel;
    private static final AtomicInteger sAppliedGeneration = new AtomicInteger();
    private static final CopyOnWriteArrayList<Runnable> sCompleteListeners = new CopyOnWriteArrayList<>();

    public static int getAppliedGeneration() {
        return sAppliedGeneration.get();
    }

    public static void addOnCompleteListener(Runnable listener) {
        if (listener != null && !sCompleteListeners.contains(listener)) {
            sCompleteListeners.add(listener);
        }
    }

    public static void removeOnCompleteListener(Runnable listener) {
        sCompleteListeners.remove(listener);
    }

    public interface ApplyOnBootListener {
        void onFinish();
    }

    public static boolean apply(ApplyOnBootService service, final ApplyOnBootListener listener) {
        if (!AppSettings.getBoolean(ApplyOnBootFragment
                .getAssignment(CPUHotplugFragment.class), false, service)) {
            AppSettings.resetCoreCtlMinCpusBig(service);
        }

        boolean enabled = false;
        final Settings settings = new Settings(service);
        Controls controls = new Controls(service);

        final HashMap<String, Boolean> mCategoryEnabled = new HashMap<>();
        final HashMap<String, String> mCustomControls = new HashMap<>();
        final List<String> mProfiles = new ArrayList<>();

        List<Profiles.ProfileItem> profiles = new Profiles(service).getAllProfiles();

        final List<Settings.SettingsItem> allSettings = settings.getAllSettings();
        for (Settings.SettingsItem item : allSettings) {
            if (!mCategoryEnabled.containsKey(item.getCategory())) {
                boolean categoryEnabled = AppSettings.getBoolean(
                        item.getCategory(), false, service);
                mCategoryEnabled.put(item.getCategory(), categoryEnabled);
                if (!enabled && categoryEnabled) {
                    enabled = true;
                }
            }
        }
        for (Controls.ControlItem item : controls.getAllControls()) {
            if (item.isOnBootEnabled() && item.getArguments() != null) {
                mCustomControls.put(item.getApply(), item.getArguments());
            }
        }
        for (Profiles.ProfileItem profileItem : profiles) {
            if (profileItem.isOnBootEnabled()) {
                for (Profiles.ProfileItem.CommandItem commandItem : profileItem.getCommands()) {
                    mProfiles.add(commandItem.getCommand());
                }
            }
        }

        final boolean initdEnabled = AppSettings.isInitdOnBoot(service);
        enabled = enabled || mCustomControls.size() > 0 || mProfiles.size() > 0 || initdEnabled;
        if (!enabled) {
            return false;
        }

        final int seconds = AppSettings.getApplyOnBootDelay(service);
        final boolean hideNotification = AppSettings.isApplyOnBootHide(service);
        final boolean confirmationNotification = AppSettings
                .isApplyOnBootConfirmationNotification(service);
        final boolean toast = AppSettings.isApplyOnBootToast(service);
        final boolean script = AppSettings.isApplyOnBootScript(service);

        PendingIntent cancelIntent = PendingIntent.getBroadcast(service, 1,
                new Intent(service, CancelReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent launchIntent = new Intent(service, MainActivity.class);
        PendingIntent contentIntent = PendingIntent.getActivity(service, 0, launchIntent,
                PendingIntent.FLAG_IMMUTABLE);

        final NotificationCompat.Builder builder =
                new NotificationCompat.Builder(service, ApplyOnBootService.CHANNEL_ID);

        if (!hideNotification) {
            builder.setContentTitle(service.getString(R.string.app_name))
                    .setContentText(service.getString(R.string.apply_on_boot_text, seconds))
                    .setSmallIcon(R.drawable.ic_stat_vennykt)
                    .addAction(0, service.getString(R.string.cancel), cancelIntent)
                    .setOngoing(true)
                    .setWhen(0)
                    .setPriority(Notification.PRIORITY_MAX);
        }

        final NotificationCompat.Builder builderComplete =
                new NotificationCompat.Builder(service, ApplyOnBootService.CHANNEL_ID);
        if (!hideNotification) {
            builderComplete.setContentTitle(service.getString(R.string.app_name))
                    .setSmallIcon(R.drawable.ic_stat_vennykt)
                    .setContentIntent(contentIntent)
                    .setAutoCancel(true);
        }

        final Handler handler = new Handler(Looper.getMainLooper());
        final NotificationManager manager = (NotificationManager)
                service.getSystemService(Context.NOTIFICATION_SERVICE);

        new Thread(() -> {
            sCancel = false;
            for (int i = 0; i < seconds; i++) {
                if (!hideNotification) {
                    if (sCancel) {
                        break;
                    }
                    builder.setContentText(service.getString(R.string.apply_on_boot_text, seconds - i));
                    builder.setProgress(seconds, i, false);
                    manager.notify(NotificationId.APPLY_ON_BOOT, builder.build());
                }
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
            if (!hideNotification) {
                if (confirmationNotification) {
                    builderComplete.setContentText(service.getString(sCancel ? R.string.apply_on_boot_canceled :
                            R.string.apply_on_boot_complete));

                    manager.notify(NotificationId.APPLY_ON_BOOT_CONFIRMATION, builderComplete.build());
                }

                if (sCancel) {
                    sCancel = false;
                    listener.onFinish();
                    return;
                }
            }
            RootUtils.SU su = new RootUtils.SU(true, true);

            if (initdEnabled) {
                RootUtils.mount(true, "/system", su);
                su.runCommand("for i in `ls /system/etc/init.d`;do chmod 755 \"/system/etc/init.d/$i\";done");
                su.runCommand("[ -d /system/etc/init.d ] && run-parts /system/etc/init.d");
                RootUtils.mount(false, "/system", su);
            }

            List<String> commands = new ArrayList<>();
            for (Settings.SettingsItem item : allSettings) {
                String category = item.getCategory();
                String setting = item.getSetting();
                String id = item.getId();
                CPUFreq.ApplyCpu applyCpu;
                if (mCategoryEnabled.get(category)) {
                    if (category.equals(ApplyOnBootFragment.CPU)
                            && id.contains("%d")
                            && setting.startsWith("#")
                            && ((applyCpu =
                            new CPUFreq.ApplyCpu(setting.substring(1))).toString() != null)) {
                        commands.addAll(getApplyCpu(applyCpu, su, service));
                    } else {
                        commands.add(setting);
                    }
                }
            }

            runCommands(commands, script, su);

            for (String customScript : mCustomControls.keySet()) {
                RootFile file = new RootFile("/data/local/tmp/vennykt_tmp.sh", su);
                file.write(customScript, false);
                file.execute(mCustomControls.get(customScript));
            }

            List<String> profileCommands = new ArrayList<>();
            for (String command : mProfiles) {
                CPUFreq.ApplyCpu applyCpu;
                if (command.startsWith("#")
                        && ((applyCpu =
                        new CPUFreq.ApplyCpu(command.substring(1))).toString() != null)) {
                    profileCommands.addAll(getApplyCpu(applyCpu, su, service));
                }
                profileCommands.add(command);
            }

            runCommands(profileCommands, script, su);

            su.runCommand("setprop vennykt.applied_onboot 1");
            su.close();

            sAppliedGeneration.incrementAndGet();
            handler.post(() -> {
                for (Runnable completeListener : sCompleteListeners) {
                    completeListener.run();
                }
            });

            if (toast) {
                handler.post(() -> Utils.toast(R.string.apply_on_boot_complete, service));
            }

            listener.onFinish();
        }).start();
        return true;
    }

    private static void runCommands(List<String> commands, boolean script, RootUtils.SU su) {
        if (commands.isEmpty()) {
            return;
        }
        if (script) {
            StringBuilder s = new StringBuilder("#!/system/bin/sh\n\n");
            for (String command : commands) {
                s.append(command).append("\n");
            }
            RootFile file = new RootFile("/data/local/tmp/vennykt_tmp.sh", su);
            file.write(s.toString(), false);
            file.execute();
        } else {
            su.runCommand(String.join("\n", commands));
        }
    }

    public static List<String> getApplyCpu(CPUFreq.ApplyCpu applyCpu, RootUtils.SU su) {
        return getApplyCpu(applyCpu, su, null);
    }

    private static List<String> getApplyCpu(CPUFreq.ApplyCpu applyCpu, RootUtils.SU su, Context context) {
        List<String> commands = new ArrayList<>();
        boolean cpulock = Utils.existFile(CPUFreq.CPU_LOCK_FREQ, su);
        if (cpulock) {
            commands.add(Control.write("0", CPUFreq.CPU_LOCK_FREQ));
        }
        boolean mpdecision = Utils.isPropRunning(MPDecision.HOTPLUG_MPDEC, su);
        if (mpdecision) {
            commands.add(Control.stopService(MPDecision.HOTPLUG_MPDEC));
        }
        for (int i = applyCpu.getMin(); i <= applyCpu.getMax(); i++) {
            boolean offline = !Utils.existFile(Utils.strFormat(applyCpu.getPath(), i), su);

            List<Integer> bigCpuRange = applyCpu.getBigCpuRange();
            List<Integer> LITTLECpuRange = applyCpu.getLITTLECpuRange();
            String coreCtlMinPath = null;
            String msmPerformanceMinPath = null;
            if (offline) {

                if (applyCpu.isBigLITTLE()) {
                    if (Utils.existFile(Utils.strFormat(CoreCtl.CORE_CTL, i), su)) {
                        coreCtlMinPath = Utils.strFormat(CoreCtl.CORE_CTL + CoreCtl.MIN_CPUS, i);
                        commands.add(Control.write(String.valueOf(bigCpuRange.size()), coreCtlMinPath));
                    }

                    if (Utils.existFile(MSMPerformance.MAX_CPUS, su)) {
                        msmPerformanceMinPath = MSMPerformance.MAX_CPUS;
                        commands.add(Control.write(LITTLECpuRange.size() + ":" + bigCpuRange.size(),
                                msmPerformanceMinPath));
                    }
                }

                commands.add(Control.write("1", Utils.strFormat(CPUFreq.CPU_ONLINE, i)));
            }
            commands.add(Control.chmod("644", Utils.strFormat(applyCpu.getPath(), i)));
            commands.add(Control.write(applyCpu.getValue(), Utils.strFormat(applyCpu.getPath(), i)));
            commands.add(Control.chmod("444", Utils.strFormat(applyCpu.getPath(), i)));
            if (offline) {

                if (coreCtlMinPath != null) {
                    commands.add(Control.write(String.valueOf(context == null ?
                                    CPUFreq.getInstance().mCoreCtlMinCpu :
                                    AppSettings.getCoreCtlMinCpusBig(context)),
                            coreCtlMinPath));
                }
                if (msmPerformanceMinPath != null) {
                    commands.add(Control.write("-1:-1", msmPerformanceMinPath));
                }

                commands.add(Control.write("0", Utils.strFormat(CPUFreq.CPU_ONLINE, i)));
            }
        }
        if (mpdecision) {
            commands.add(Control.startService(MPDecision.HOTPLUG_MPDEC));
        }
        if (cpulock) {
            commands.add(Control.write("1", CPUFreq.CPU_LOCK_FREQ));
        }
        return commands;
    }

    public static class CancelReceiver extends BroadcastReceiver {

        @Override
        public void onReceive(Context context, Intent intent) {
            sCancel = true;
        }

    }

}
