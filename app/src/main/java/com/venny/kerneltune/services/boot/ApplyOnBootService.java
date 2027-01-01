/*
 * Copyright (C) 2015-2017 Willi Ye <williye97@gmail.com>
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
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import androidx.annotation.Nullable;
import androidx.core.app.ServiceCompat;

import com.venny.kerneltune.R;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.AppUpdaterTask;
import com.venny.kerneltune.utils.Device;
import com.venny.kerneltune.utils.NotificationId;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.kernel.bus.VoltageCam;
import com.venny.kerneltune.utils.kernel.bus.VoltageDisp;
import com.venny.kerneltune.utils.kernel.bus.VoltageInt;
import com.venny.kerneltune.utils.kernel.bus.VoltageMif;
import com.venny.kerneltune.utils.kernel.cpuvoltage.VoltageCl0;
import com.venny.kerneltune.utils.kernel.cpuvoltage.VoltageCl1;
import com.venny.kerneltune.utils.kernel.gpu.GPUFreqExynos;
import com.venny.kerneltune.utils.kernel.boefflawakelock.BoefflaWakelock;
import com.venny.kerneltune.utils.kernel.spectrum.Spectrum;
import com.venny.kerneltune.utils.root.RootUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by willi on 03.05.16.
 */
public class ApplyOnBootService extends Service {

    static final String CHANNEL_ID = "onboot_notification_channel";

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel notificationChannel = new NotificationChannel(CHANNEL_ID,
                getString(R.string.apply_on_boot), NotificationManager.IMPORTANCE_DEFAULT);
        notificationChannel.setSound(null, null);
        notificationManager.createNotificationChannel(notificationChannel);

        Notification.Builder builder = new Notification.Builder(
                this, CHANNEL_ID);
        builder.setContentTitle(getString(R.string.apply_on_boot))
                .setSmallIcon(R.drawable.ic_stat_vennykt);
        ServiceCompat.startForeground(this, NotificationId.APPLY_ON_BOOT, builder.build(),
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                        ? ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE : 0);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Initialize AppUpdate check
        AppUpdaterTask.appCheckNotification(this);

        final Messenger messenger = intent != null && intent.getExtras() != null
                ? (Messenger) intent.getExtras().get("messenger")
                : null;

        new Thread(() -> {
            // Initialize Boeffla Wakelock Blocker Files
            if (BoefflaWakelock.supported()) {
                BoefflaWakelock.CopyWakelockBlockerDefault();
            }

            // update spectrum support and profile
            AppSettings.saveBoolean("spectrum_supported", Spectrum.suSupported(), this);
            AppSettings.saveInt("spectrum_profile", Spectrum.getSuProfile(), this);

            // Check if kernel is changed
            String kernel_old = AppSettings.getString("kernel_version_old", "", this);
            String kernel_new = Device.getKernelVersion(true);
            // If is changed save voltage files
            if (!kernel_old.equals(kernel_new)) {
                List<String> backupCommands = new ArrayList<>();
                // Save backup of Cluster0 stock voltages
                if (VoltageCl0.supported()) {
                    backupCommands.add("cp " + VoltageCl0.getPath() + " " + VoltageCl0.BACKUP);
                    AppSettings.saveBoolean("cl0_voltage_saved", true, this);
                }
                // Save backup of Cluster1 stock voltages
                if (VoltageCl1.supported()) {
                    backupCommands.add("cp " + VoltageCl1.getPath() + " " + VoltageCl1.BACKUP);
                    AppSettings.saveBoolean("cl1_voltage_saved", true, this);
                }
                // Save backup of Bus MIF stock voltages
                if (VoltageMif.supported()) {
                    backupCommands.add("cp " + VoltageMif.getPath() + " " + VoltageMif.BACKUP);
                    AppSettings.saveBoolean("busMif_voltage_saved", true, this);
                }
                // Save backup of Bus INT stock voltages
                if (VoltageInt.supported()) {
                    backupCommands.add("cp " + VoltageInt.getPath() + " " + VoltageInt.BACKUP);
                    AppSettings.saveBoolean("busInt_voltage_saved", true, this);
                }
                // Save backup of Bus DISP stock voltages
                if (VoltageDisp.supported()) {
                    backupCommands.add("cp " + VoltageDisp.getPath() + " " + VoltageDisp.BACKUP);
                    AppSettings.saveBoolean("busDisp_voltage_saved", true, this);
                }
                // Save backup of Bus CAM stock voltages
                if (VoltageCam.supported()) {
                    backupCommands.add("cp " + VoltageCam.getPath() + " " + VoltageCam.BACKUP);
                    AppSettings.saveBoolean("busCam_voltage_saved", true, this);
                }
                // Save backup of GPU stock voltages
                if (GPUFreqExynos.getInstance().supported() && GPUFreqExynos.getInstance().hasVoltage()) {
                    backupCommands.add("cp " + GPUFreqExynos.getInstance().AVAILABLE_VOLTS + " " + GPUFreqExynos.BACKUP);
                    AppSettings.saveBoolean("gpu_voltage_saved", true, this);
                }
                backupCommands.add("setprop vennykt.voltage_saved 1");
                RootUtils.runCommand(String.join("\n", backupCommands));
            }

            if (messenger == null) {
                Utils.setupStartActivity(this);
            }

            boolean applyOnBoot = ApplyOnBoot.apply(this, this::stopSelf);

            if (!applyOnBoot) {
                if (messenger != null) {
                    try {
                        Message message = Message.obtain();
                        message.arg1 = 1;
                        messenger.send(message);
                    } catch (RemoteException ignored) {
                    }
                }
                stopSelf();
            }
        }).start();
        return START_NOT_STICKY;
    }

}
