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
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import android.view.View;
import android.widget.TextView;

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
import com.venny.kerneltune.utils.Log;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.kernel.battery.Battery;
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
import com.venny.kerneltune.utils.kernel.boefflawakelock.BoefflaWakelock;
import com.venny.kerneltune.utils.root.RootUtils;

import java.lang.ref.WeakReference;

/**
 * Created by willi on 14.04.16.
 */
public class MainActivity extends BaseActivity {

    private static final long STARTUP_ROOT_COMMAND_TIMEOUT_MS = 10_000;

    private TextView mRootAccess;
    private TextView mBusybox;
    private TextView mCollectInfo;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);

        View splashBackground = findViewById(R.id.splash_background);
        mRootAccess = findViewById(R.id.root_access_text);
        mBusybox = findViewById(R.id.busybox_text);
        mCollectInfo = findViewById(R.id.info_collect_text);

        // Hide huge banner in landscape mode
        if (Utils.getOrientation(this) == Configuration.ORIENTATION_LANDSCAPE) {
            splashBackground.setVisibility(View.GONE);
        }

        if (savedInstanceState == null) {
            /*
             * Launch password activity when one is set,
             * otherwise run {@link #CheckingTask}
             */
            String password;
            if (!(password = AppSettings.getPassword(this)).isEmpty()) {
                Intent intent = new Intent(this, SecurityActivity.class);
                intent.putExtra(SecurityActivity.PASSWORD_INTENT, password);
                startActivityForResult(intent, 1);
            } else {
                new CheckingTask(this).execute();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        /*
         * 1: Password check result
         */
        if (requestCode == 1) {
            /*
             * 0: Password is wrong
             * 1: Password is correct
             */
            if (resultCode == 1) {
                new CheckingTask(this).execute();
            } else {
                finish();
            }
        }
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

        private void checkInitVariables(){

            //Initialize Boeffla Wakelock Blocker Files
            if(BoefflaWakelock.supported()) {
                BoefflaWakelock.CopyWakelockBlockerDefault();
            }

            // Check if system is rebooted
            boolean mIsBooted = AppSettings.getBoolean("is_booted", true, mRefActivity.get());
            if (mIsBooted) {
                // reset the Global voltages seekbar
                if (!AppSettings.getBoolean("cpucl1voltage_onboot", false, mRefActivity.get())) {
                    AppSettings.saveInt("CpuCl1_seekbarPref_value", CPUVoltageCl1Fragment.mDefZeroPosition, mRefActivity.get());
                }
                if (!AppSettings.getBoolean("cpucl0voltage_onboot", false, mRefActivity.get())) {
                    AppSettings.saveInt("CpuCl0_seekbarPref_value", CPUVoltageCl0Fragment.mDefZeroPosition, mRefActivity.get());
                }
                if (!AppSettings.getBoolean("busMif_onboot", false, mRefActivity.get())) {
                    AppSettings.saveInt("busMif_seekbarPref_value", BusMifFragment.mDefZeroPosition, mRefActivity.get());
                }
                if (!AppSettings.getBoolean("busInt_onboot", false, mRefActivity.get())) {
                    AppSettings.saveInt("busInt_seekbarPref_value", BusIntFragment.mDefZeroPosition, mRefActivity.get());
                }
                if (!AppSettings.getBoolean("busDisp_onboot", false, mRefActivity.get())) {
                    AppSettings.saveInt("busDisp_seekbarPref_value", BusDispFragment.mDefZeroPosition, mRefActivity.get());
                }
                if (!AppSettings.getBoolean("busCam_onboot", false, mRefActivity.get())) {
                    AppSettings.saveInt("busCam_seekbarPref_value", BusCamFragment.mDefZeroPosition, mRefActivity.get());
                }
                if (!AppSettings.getBoolean("gpu_onboot", false, mRefActivity.get())) {
                    AppSettings.saveInt("gpu_seekbarPref_value", GPUFragment.mDefZeroPosition, mRefActivity.get());
                }

                // update spectrum support and profile
                AppSettings.saveBoolean("spectrum_supported", Spectrum.suSupported(), mRefActivity.get());
                AppSettings.saveInt("spectrum_profile", Spectrum.getSuProfile(), mRefActivity.get());
            }
            AppSettings.saveBoolean("is_booted", false, mRefActivity.get());

            // Check if exist /data/.vennykt folder
            if (!Utils.existFile("/data/.vennykt")) {
                RootUtils.runCommand("mkdir /data/.vennykt");
            }

            // Check if kernel is changed
            String kernel_old = AppSettings.getString("kernel_version_old", "", mRefActivity.get());
            String kernel_new = Device.getKernelVersion(true);

            if (!kernel_old.equals(kernel_new)){
                // Reset max limit of max_poll_percent
                AppSettings.saveBoolean("max_pool_percent_saved", false, mRefActivity.get());
                AppSettings.saveBoolean("memory_pool_percent_saved", false, mRefActivity.get());
                AppSettings.saveString("kernel_version_old", kernel_new, mRefActivity.get());

                // If voltages are saved on Service.java, mVoltageSaved = 1
                int mVoltageSaved = Utils.strToInt(RootUtils.getProp("vennykt.voltage_saved"));
                if (mVoltageSaved != 1) {
                    // Reset voltage_saved to recopy voltage stock files
                    AppSettings.saveBoolean("cl0_voltage_saved", false, mRefActivity.get());
                    AppSettings.saveBoolean("cl1_voltage_saved", false, mRefActivity.get());
                    AppSettings.saveBoolean("busMif_voltage_saved", false, mRefActivity.get());
                    AppSettings.saveBoolean("busInt_voltage_saved", false, mRefActivity.get());
                    AppSettings.saveBoolean("busDisp_voltage_saved", false, mRefActivity.get());
                    AppSettings.saveBoolean("busCam_voltage_saved", false, mRefActivity.get());
                    AppSettings.saveBoolean("gpu_voltage_saved", false, mRefActivity.get());
                }

                // Reset battery_saved to recopy battery stock values
                AppSettings.saveBoolean("battery_saved", false, mRefActivity.get());
            }

            // Check if hKtweaks version is changed
            String appVersionOld = AppSettings.getString("app_version_old", "", mRefActivity.get());
            String appVersionNew = Utils.appVersion();
            if (!appVersionOld.equals(appVersionNew)) {
                AppSettings.saveBoolean("show_changelog", true, mRefActivity.get());
                AppSettings.saveString("app_version_old", appVersionNew, mRefActivity.get());
            }

            // save battery stock values
            if (!AppSettings.getBoolean("battery_saved", false, mRefActivity.get())){
                Battery.getInstance(mRefActivity.get()).saveStockValues(mRefActivity.get());
            }

            StringBuilder backupCommands = new StringBuilder();

            // Save backup of Cluster0 stock voltages
            if (!AppSettings.getBoolean("cl0_voltage_saved", false, mRefActivity.get())
                    || (mIsBooted && !Utils.existFile(VoltageCl0.BACKUP))) {
                if (VoltageCl0.supported()){
                    backupCommands.append("cp ").append(VoltageCl0.getPath()).append(" ").append(VoltageCl0.BACKUP).append("; ");
                }
                AppSettings.saveBoolean("cl0_voltage_saved", true, mRefActivity.get());
            }

            // Save backup of Cluster1 stock voltages
            if (!AppSettings.getBoolean("cl1_voltage_saved", false, mRefActivity.get())
                    || (mIsBooted && !Utils.existFile(VoltageCl1.BACKUP))) {
                if (VoltageCl1.supported()){
                    backupCommands.append("cp ").append(VoltageCl1.getPath()).append(" ").append(VoltageCl1.BACKUP).append("; ");
                }
                AppSettings.saveBoolean("cl1_voltage_saved", true, mRefActivity.get());
            }

            // Save backup of Bus Mif stock voltages
            if (!AppSettings.getBoolean("busMif_voltage_saved", false, mRefActivity.get())
                    || (mIsBooted && !Utils.existFile(VoltageMif.BACKUP))) {
                if (VoltageMif.supported()){
                    backupCommands.append("cp ").append(VoltageMif.getPath()).append(" ").append(VoltageMif.BACKUP).append("; ");
                }
                AppSettings.saveBoolean("busMif_voltage_saved", true, mRefActivity.get());
            }

            // Save backup of Bus Int stock voltages
            if (!AppSettings.getBoolean("busInt_voltage_saved", false, mRefActivity.get())
                    || (mIsBooted && !Utils.existFile(VoltageInt.BACKUP))) {
                if (VoltageInt.supported()){
                    backupCommands.append("cp ").append(VoltageInt.getPath()).append(" ").append(VoltageInt.BACKUP).append("; ");
                }
                AppSettings.saveBoolean("busInt_voltage_saved", true, mRefActivity.get());
            }

            // Save backup of Bus Disp stock voltages
            if (!AppSettings.getBoolean("busDisp_voltage_saved", false, mRefActivity.get())
                    || (mIsBooted && !Utils.existFile(VoltageDisp.BACKUP))) {
                if (VoltageDisp.supported()){
                    backupCommands.append("cp ").append(VoltageDisp.getPath()).append(" ").append(VoltageDisp.BACKUP).append("; ");
                }
                AppSettings.saveBoolean("busDisp_voltage_saved", true, mRefActivity.get());
            }

            // Save backup of Bus Cam stock voltages
            if (!AppSettings.getBoolean("busCam_voltage_saved", false, mRefActivity.get())
                    || (mIsBooted && !Utils.existFile(VoltageCam.BACKUP))) {
                if (VoltageCam.supported()){
                    backupCommands.append("cp ").append(VoltageCam.getPath()).append(" ").append(VoltageCam.BACKUP).append("; ");
                }
                AppSettings.saveBoolean("busCam_voltage_saved", true, mRefActivity.get());
            }

            // Save backup of GPU stock voltages
            if (!AppSettings.getBoolean("gpu_voltage_saved", false, mRefActivity.get())
                    || (mIsBooted && !Utils.existFile(GPUFreqExynos.BACKUP))) {
                if (GPUFreqExynos.getInstance().supported() && GPUFreqExynos.getInstance().hasVoltage()){
                    backupCommands.append("cp ").append(GPUFreqExynos.getInstance().AVAILABLE_VOLTS).append(" ").append(GPUFreqExynos.BACKUP).append("; ");
                }
                AppSettings.saveBoolean("gpu_voltage_saved", true, mRefActivity.get());
            }

            if (backupCommands.length() > 0) {
                RootUtils.runCommand(backupCommands.toString());
            }

            // If has MaxPoolPercent save file
            if (!AppSettings.getBoolean("max_pool_percent_saved", false, mRefActivity.get())) {
                if (ZSwap.hasMaxPoolPercent()) {
                    RootUtils.runCommand("cp /sys/module/zswap/parameters/max_pool_percent /data/.vennykt/max_pool_percent");
                }
                AppSettings.saveBoolean("max_pool_percent_saved", true, mRefActivity.get());
            }

            //Check memory pool percent unit
            if (!AppSettings.getBoolean("memory_pool_percent_saved", false, mRefActivity.get())){
                int pool = ZSwap.getMaxPoolPercent();
                if (pool >= 100) AppSettings.saveBoolean("memory_pool_percent", false, mRefActivity.get());
                if (pool < 100) AppSettings.saveBoolean("memory_pool_percent", true, mRefActivity.get());
                AppSettings.saveBoolean("memory_pool_percent_saved", true, mRefActivity.get());
            }

            // SurfaceFlinger data changes after a reboot, not while reopening the app.
            MainActivity activity = mRefActivity.get();
            if (activity != null && (mIsBooted || AppSettings.getString(
                    "gpu_lib_version", "", activity).isEmpty())) {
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

        /**
         * Let the user know what we are doing right now
         *
         * @param values progress updates
         */
        private void onProgressUpdate(CheckProgress... values) {
            MainActivity activity = mRefActivity.get();
            if (activity == null || values.length == 0) return;

            int red = ContextCompat.getColor(activity, R.color.red);
            int green = ContextCompat.getColor(activity, R.color.green);
            CheckProgress progress = values[0];
            switch (progress.stage) {
                case CHECK_ROOT:
                    activity.mRootAccess.setTextColor(progress.success ? green : red);
                    break;
                case CHECK_BUSYBOX:
                    activity.mBusybox.setTextColor(progress.success ? green : red);
                    break;
                case CHECK_INFO:
                    activity.mCollectInfo.setTextColor(green);
                    break;
            }
        }

        private void onPostExecute(StartupResult result) {
            MainActivity activity = mRefActivity.get();
            if (activity == null) return;

            /*
             * If root or busybox/toybox are not available,
             * launch text activity which let the user know
             * what the problem is.
             */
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
