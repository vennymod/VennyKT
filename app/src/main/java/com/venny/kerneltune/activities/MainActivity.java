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
package com.venny.kerneltune.activities;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;

import com.venny.kerneltune.R;
import com.venny.kerneltune.fragments.kernel.BusCamFragment;
import com.venny.kerneltune.fragments.kernel.BusDispFragment;
import com.venny.kerneltune.fragments.kernel.BusIntFragment;
import com.venny.kerneltune.fragments.kernel.BusMifFragment;
import com.venny.kerneltune.fragments.kernel.CPUVoltageCl0Fragment;
import com.venny.kerneltune.fragments.kernel.CPUVoltageCl1Fragment;
import com.venny.kerneltune.fragments.kernel.GPUFragment;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.Device;
import com.venny.kerneltune.utils.ExpressiveMotion;
import com.venny.kerneltune.utils.Log;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.ViewUtils;
import com.venny.kerneltune.utils.kernel.battery.Battery;
import com.venny.kerneltune.utils.kernel.boefflawakelock.BoefflaWakelock;
import com.venny.kerneltune.utils.kernel.bus.VoltageCam;
import com.venny.kerneltune.utils.kernel.bus.VoltageDisp;
import com.venny.kerneltune.utils.kernel.bus.VoltageInt;
import com.venny.kerneltune.utils.kernel.bus.VoltageMif;
import com.venny.kerneltune.utils.kernel.cpu.CPUFreq;
import com.venny.kerneltune.utils.kernel.cpuvoltage.VoltageCl0;
import com.venny.kerneltune.utils.kernel.cpuvoltage.VoltageCl1;
import com.venny.kerneltune.utils.kernel.gpu.GPUFreqExynos;
import com.venny.kerneltune.utils.kernel.spectrum.Spectrum;
import com.venny.kerneltune.utils.kernel.vm.ZSwap;
import com.venny.kerneltune.utils.root.RootUtils;

import java.lang.ref.WeakReference;

/**
 * Created by willi on 14.04.16.
 */
public class MainActivity extends BaseActivity {

    private static final long STARTUP_ROOT_COMMAND_TIMEOUT_MS = 10_000;

    private View mRootRow;
    private View mBusyboxRow;
    private View mInfoRow;
    private TextView mRootAccess;
    private TextView mBusybox;
    private TextView mCollectInfo;
    private ImageView mRootIcon;
    private ImageView mBusyboxIcon;
    private ImageView mInfoIcon;
    private ImageView mRootStatusIcon;
    private ImageView mBusyboxStatusIcon;
    private ImageView mInfoStatusIcon;

    private final ActivityResultLauncher<Intent> mSecurityLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == 1) {
                    new CheckingTask(this).execute();
                } else {
                    finish();
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);
        applyAllSystemBarInsets(findViewById(R.id.startup_root));

        View splashBackground = findViewById(R.id.splash_background);
        mRootRow = findViewById(R.id.root_access_row);
        mBusyboxRow = findViewById(R.id.busybox_row);
        mInfoRow = findViewById(R.id.info_collect_row);
        mRootAccess = findViewById(R.id.root_access_text);
        mBusybox = findViewById(R.id.busybox_text);
        mCollectInfo = findViewById(R.id.info_collect_text);
        mRootIcon = findViewById(R.id.root_access_icon);
        mBusyboxIcon = findViewById(R.id.busybox_icon);
        mInfoIcon = findViewById(R.id.info_collect_icon);
        mRootStatusIcon = findViewById(R.id.root_access_status_icon);
        mBusyboxStatusIcon = findViewById(R.id.busybox_status_icon);
        mInfoStatusIcon = findViewById(R.id.info_collect_status_icon);

        if (Utils.getOrientation(this) == Configuration.ORIENTATION_LANDSCAPE) {
            splashBackground.setVisibility(View.GONE);
        } else {
            ExpressiveMotion.fadeIn(splashBackground);
        }

        ExpressiveMotion.reveal(mRootRow, 0);
        ExpressiveMotion.reveal(mBusyboxRow, 60);
        ExpressiveMotion.reveal(mInfoRow, 120);

        if (savedInstanceState == null) {
            String password = AppSettings.getPassword(this);
            if (!password.isEmpty()) {
                Intent intent = new Intent(this, SecurityActivity.class);
                intent.putExtra(SecurityActivity.PASSWORD_INTENT, password);
                mSecurityLauncher.launch(intent);
            } else {
                new CheckingTask(this).execute();
            }
        }
    }

    private void updateStatusPill(View row, ImageView leadingIcon, TextView label,
                                  ImageView statusIcon, boolean success) {
        int bgColor = ViewUtils.getThemeColor(this, success
                ? com.google.android.material.R.attr.colorSecondaryContainer
                : com.google.android.material.R.attr.colorErrorContainer);
        int textColor = ViewUtils.getThemeColor(this, success
                ? com.google.android.material.R.attr.colorOnSecondaryContainer
                : com.google.android.material.R.attr.colorOnErrorContainer);
        int iconTint = ViewUtils.getThemeColor(this, success
                ? androidx.appcompat.R.attr.colorPrimary
                : androidx.appcompat.R.attr.colorError);

        row.setBackgroundTintList(ColorStateList.valueOf(bgColor));
        label.setTextColor(textColor);
        leadingIcon.setImageTintList(ColorStateList.valueOf(iconTint));
        statusIcon.setImageResource(success ? R.drawable.ic_done : R.drawable.ic_cancel);
        statusIcon.setImageTintList(ColorStateList.valueOf(iconTint));
        statusIcon.setVisibility(View.VISIBLE);
    }

    private void launch() {
        Intent intent = new Intent(this, NavigationActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (getIntent().getExtras() != null) {
            intent.putExtras(getIntent().getExtras());
        }
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    private static class CheckingTask {

        private static final int CHECK_ROOT = 0;
        private static final int CHECK_BUSYBOX = 1;
        private static final int CHECK_INFO = 2;

        private final WeakReference<MainActivity> mRefActivity;
        private final Handler mMainHandler = new Handler(Looper.getMainLooper());

        private CheckingTask(MainActivity activity) {
            mRefActivity = new WeakReference<>(activity);
        }

        private void execute() {
            new Thread(() -> {
                StartupResult result = doInBackground();
                mMainHandler.post(() -> onPostExecute(result));
            }).start();
        }

        private void publishProgress(CheckProgress progress) {
            mMainHandler.post(() -> onProgressUpdate(progress));
        }

        private enum StartupResult {
            NO_ROOT,
            NO_BUSYBOX,
            READY
        }

        private static class CheckProgress {

            private final int stage;
            private final boolean success;

            private CheckProgress(int stage, boolean success) {
                this.stage = stage;
                this.success = success;
            }
        }

        private void checkInitVariables() {
            MainActivity activity = mRefActivity.get();
            if (activity == null) return;

            // Initialize Boeffla Wakelock Blocker Files
            if (BoefflaWakelock.supported()) {
                BoefflaWakelock.CopyWakelockBlockerDefault();
            }

            // Check if system is rebooted
            boolean mIsBooted = AppSettings.getBoolean("is_booted", true, activity);
            if (mIsBooted) {
                // reset the Global voltages seekbar
                if (!AppSettings.getBoolean("cpucl1voltage_onboot", false, activity)) {
                    AppSettings.saveInt("CpuCl1_seekbarPref_value", CPUVoltageCl1Fragment.mDefZeroPosition, activity);
                }
                if (!AppSettings.getBoolean("cpucl0voltage_onboot", false, activity)) {
                    AppSettings.saveInt("CpuCl0_seekbarPref_value", CPUVoltageCl0Fragment.mDefZeroPosition, activity);
                }
                if (!AppSettings.getBoolean("busMif_onboot", false, activity)) {
                    AppSettings.saveInt("busMif_seekbarPref_value", BusMifFragment.mDefZeroPosition, activity);
                }
                if (!AppSettings.getBoolean("busInt_onboot", false, activity)) {
                    AppSettings.saveInt("busInt_seekbarPref_value", BusIntFragment.mDefZeroPosition, activity);
                }
                if (!AppSettings.getBoolean("busDisp_onboot", false, activity)) {
                    AppSettings.saveInt("busDisp_seekbarPref_value", BusDispFragment.mDefZeroPosition, activity);
                }
                if (!AppSettings.getBoolean("busCam_onboot", false, activity)) {
                    AppSettings.saveInt("busCam_seekbarPref_value", BusCamFragment.mDefZeroPosition, activity);
                }
                if (!AppSettings.getBoolean("gpu_onboot", false, activity)) {
                    AppSettings.saveInt("gpu_seekbarPref_value", GPUFragment.mDefZeroPosition, activity);
                }

                // update spectrum support and profile
                AppSettings.saveBoolean("spectrum_supported", Spectrum.suSupported(), activity);
                AppSettings.saveInt("spectrum_profile", Spectrum.getSuProfile(), activity);
            }
            AppSettings.saveBoolean("is_booted", false, activity);

            // Check if exist /data/.vennykt folder
            if (!Utils.existFile("/data/.vennykt")) {
                RootUtils.runCommand("mkdir /data/.vennykt");
            }

            // Check if kernel is changed
            String kernel_old = AppSettings.getString("kernel_version_old", "", activity);
            String kernel_new = Device.getKernelVersion(true);

            if (!kernel_old.equals(kernel_new)) {
                // Reset max limit of max_poll_percent
                AppSettings.saveBoolean("max_pool_percent_saved", false, activity);
                AppSettings.saveBoolean("memory_pool_percent_saved", false, activity);
                AppSettings.saveString("kernel_version_old", kernel_new, activity);

                // If voltages are saved on Service.java, mVoltageSaved = 1
                int mVoltageSaved = Utils.strToInt(RootUtils.getProp("vennykt.voltage_saved"));
                if (mVoltageSaved != 1) {
                    // Reset voltage_saved to recopy voltage stock files
                    AppSettings.saveBoolean("cl0_voltage_saved", false, activity);
                    AppSettings.saveBoolean("cl1_voltage_saved", false, activity);
                    AppSettings.saveBoolean("busMif_voltage_saved", false, activity);
                    AppSettings.saveBoolean("busInt_voltage_saved", false, activity);
                    AppSettings.saveBoolean("busDisp_voltage_saved", false, activity);
                    AppSettings.saveBoolean("busCam_voltage_saved", false, activity);
                    AppSettings.saveBoolean("gpu_voltage_saved", false, activity);
                }

                // Reset battery_saved to recopy battery stock values
                AppSettings.saveBoolean("battery_saved", false, activity);
            }

            // Check if VennyKT version is changed
            String appVersionOld = AppSettings.getString("app_version_old", "", activity);
            String appVersionNew = Utils.appVersion();
            if (!appVersionOld.equals(appVersionNew)) {
                AppSettings.saveBoolean("show_changelog", true, activity);
                AppSettings.saveString("app_version_old", appVersionNew, activity);
            }

            // save battery stock values
            if (!AppSettings.getBoolean("battery_saved", false, activity)) {
                Battery.getInstance(activity).saveStockValues(activity);
            }

            StringBuilder backupCommands = new StringBuilder();

            // Save backup of Cluster0 stock voltages
            if (!AppSettings.getBoolean("cl0_voltage_saved", false, activity)
                    || (mIsBooted && !Utils.existFile(VoltageCl0.BACKUP))) {
                if (VoltageCl0.supported()) {
                    backupCommands.append("cp ").append(VoltageCl0.getPath()).append(" ").append(VoltageCl0.BACKUP).append("; ");
                }
                AppSettings.saveBoolean("cl0_voltage_saved", true, activity);
            }

            // Save backup of Cluster1 stock voltages
            if (!AppSettings.getBoolean("cl1_voltage_saved", false, activity)
                    || (mIsBooted && !Utils.existFile(VoltageCl1.BACKUP))) {
                if (VoltageCl1.supported()) {
                    backupCommands.append("cp ").append(VoltageCl1.getPath()).append(" ").append(VoltageCl1.BACKUP).append("; ");
                }
                AppSettings.saveBoolean("cl1_voltage_saved", true, activity);
            }

            // Save backup of Bus Mif stock voltages
            if (!AppSettings.getBoolean("busMif_voltage_saved", false, activity)
                    || (mIsBooted && !Utils.existFile(VoltageMif.BACKUP))) {
                if (VoltageMif.supported()) {
                    backupCommands.append("cp ").append(VoltageMif.getPath()).append(" ").append(VoltageMif.BACKUP).append("; ");
                }
                AppSettings.saveBoolean("busMif_voltage_saved", true, activity);
            }

            // Save backup of Bus Int stock voltages
            if (!AppSettings.getBoolean("busInt_voltage_saved", false, activity)
                    || (mIsBooted && !Utils.existFile(VoltageInt.BACKUP))) {
                if (VoltageInt.supported()) {
                    backupCommands.append("cp ").append(VoltageInt.getPath()).append(" ").append(VoltageInt.BACKUP).append("; ");
                }
                AppSettings.saveBoolean("busInt_voltage_saved", true, activity);
            }

            // Save backup of Bus Disp stock voltages
            if (!AppSettings.getBoolean("busDisp_voltage_saved", false, activity)
                    || (mIsBooted && !Utils.existFile(VoltageDisp.BACKUP))) {
                if (VoltageDisp.supported()) {
                    backupCommands.append("cp ").append(VoltageDisp.getPath()).append(" ").append(VoltageDisp.BACKUP).append("; ");
                }
                AppSettings.saveBoolean("busDisp_voltage_saved", true, activity);
            }

            // Save backup of Bus Cam stock voltages
            if (!AppSettings.getBoolean("busCam_voltage_saved", false, activity)
                    || (mIsBooted && !Utils.existFile(VoltageCam.BACKUP))) {
                if (VoltageCam.supported()) {
                    backupCommands.append("cp ").append(VoltageCam.getPath()).append(" ").append(VoltageCam.BACKUP).append("; ");
                }
                AppSettings.saveBoolean("busCam_voltage_saved", true, activity);
            }

            // Save backup of GPU stock voltages
            if (!AppSettings.getBoolean("gpu_voltage_saved", false, activity)
                    || (mIsBooted && !Utils.existFile(GPUFreqExynos.BACKUP))) {
                if (GPUFreqExynos.getInstance().supported() && GPUFreqExynos.getInstance().hasVoltage()) {
                    backupCommands.append("cp ").append(GPUFreqExynos.getInstance().AVAILABLE_VOLTS).append(" ").append(GPUFreqExynos.BACKUP).append("; ");
                }
                AppSettings.saveBoolean("gpu_voltage_saved", true, activity);
            }

            if (backupCommands.length() > 0) {
                RootUtils.runCommand(backupCommands.toString());
            }

            // If has MaxPoolPercent save file
            if (!AppSettings.getBoolean("max_pool_percent_saved", false, activity)) {
                if (ZSwap.hasMaxPoolPercent()) {
                    RootUtils.runCommand("cp /sys/module/zswap/parameters/max_pool_percent /data/.vennykt/max_pool_percent");
                }
                AppSettings.saveBoolean("max_pool_percent_saved", true, activity);
            }

            // Check memory pool percent unit
            if (!AppSettings.getBoolean("memory_pool_percent_saved", false, activity)) {
                int pool = ZSwap.getMaxPoolPercent();
                if (pool >= 100) AppSettings.saveBoolean("memory_pool_percent", false, activity);
                if (pool < 100) AppSettings.saveBoolean("memory_pool_percent", true, activity);
                AppSettings.saveBoolean("memory_pool_percent_saved", true, activity);
            }

            // SurfaceFlinger data changes after a reboot, not while reopening the app.
            if (mIsBooted || AppSettings.getString("gpu_lib_version", "", activity).isEmpty()) {
                final android.content.Context appContext = activity.getApplicationContext();
                new Thread(() -> {
                    RootUtils.setCommandTimeoutForCurrentThread(STARTUP_ROOT_COMMAND_TIMEOUT_MS);
                    try {
                        AppSettings.saveString("gpu_lib_version",
                                RootUtils.runCommand("dumpsys SurfaceFlinger | grep GLES | head -n 1"
                                        + " | cut -f 3,4,5 -d ','"), appContext);
                    } finally {
                        RootUtils.clearCommandTimeoutForCurrentThread();
                    }
                }).start();
            }
        }

        private StartupResult doInBackground() {
            RootUtils.setCommandTimeoutForCurrentThread(STARTUP_ROOT_COMMAND_TIMEOUT_MS);
            try {
                boolean hasRoot = RootUtils.rootAccess();
                publishProgress(new CheckProgress(CHECK_ROOT, hasRoot));
                if (!hasRoot) {
                    return StartupResult.NO_ROOT;
                }

                boolean hasBusybox = RootUtils.busyboxInstalled();
                publishProgress(new CheckProgress(CHECK_BUSYBOX, hasBusybox));
                if (!hasBusybox) {
                    return StartupResult.NO_BUSYBOX;
                }

                try {
                    prepareStartupData();
                } catch (RuntimeException exception) {
                    Log.e("Startup data collection failed: " + exception);
                }

                try {
                    checkInitVariables();
                } catch (RuntimeException exception) {
                    Log.e("Startup initialization failed: " + exception);
                }
                publishProgress(new CheckProgress(CHECK_INFO, true));
                return StartupResult.READY;
            } finally {
                RootUtils.clearCommandTimeoutForCurrentThread();
            }
        }

        private void prepareStartupData() {
            MainActivity activity = mRefActivity.get();
            if (activity == null) return;

            // Preserve the stored core-ctl value before fragments call getInstance() without context.
            CPUFreq.getInstance(activity);
        }

        private void onProgressUpdate(CheckProgress... values) {
            MainActivity activity = mRefActivity.get();
            if (activity == null || values.length == 0) return;

            CheckProgress progress = values[0];
            switch (progress.stage) {
                case CHECK_ROOT:
                    activity.updateStatusPill(activity.mRootRow, activity.mRootIcon,
                            activity.mRootAccess, activity.mRootStatusIcon, progress.success);
                    break;
                case CHECK_BUSYBOX:
                    activity.updateStatusPill(activity.mBusyboxRow, activity.mBusyboxIcon,
                            activity.mBusybox, activity.mBusyboxStatusIcon, progress.success);
                    break;
                case CHECK_INFO:
                    activity.updateStatusPill(activity.mInfoRow, activity.mInfoIcon,
                            activity.mCollectInfo, activity.mInfoStatusIcon, true);
                    break;
            }
        }

        private void onPostExecute(StartupResult result) {
            MainActivity activity = mRefActivity.get();
            if (activity == null) return;

            if (result != StartupResult.READY) {
                boolean hasRoot = result != StartupResult.NO_ROOT;
                Intent intent = new Intent(activity, TextActivity.class);
                intent.putExtra(TextActivity.MESSAGE_INTENT, activity.getString(hasRoot ?
                        R.string.no_busybox : R.string.no_root));
                intent.putExtra(TextActivity.SUMMARY_INTENT,
                        hasRoot ? "https://github.com/Magisk-Modules-Repo/busybox-ndk" :
                                "https://www.google.com/search?site=&source=hp&q=root+"
                                        + Device.getVendor() + "+" + Device.getModel());
                activity.startActivity(intent);
                activity.overridePendingTransition(
                        android.R.anim.fade_in, android.R.anim.fade_out);
                activity.finish();
                return;
            }

            activity.launch();
        }
    }

}
