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
package com.venny.kerneltune.activities;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.SystemClock;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.navigation.NavigationView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.widget.Toolbar;
import android.view.Menu;
import android.view.MenuItem;
import android.view.SubMenu;

import com.venny.kerneltune.R;
import com.venny.kerneltune.fragments.BaseFragment;
import com.venny.kerneltune.fragments.kernel.BatteryFragment;
import com.venny.kerneltune.fragments.kernel.BoefflaWakelockFragment;
import com.venny.kerneltune.fragments.kernel.BusCamFragment;
import com.venny.kerneltune.fragments.kernel.BusDispFragment;
import com.venny.kerneltune.fragments.kernel.BusIntFragment;
import com.venny.kerneltune.fragments.kernel.BusMifFragment;
import com.venny.kerneltune.fragments.kernel.CPUVoltageCl1Fragment;
import com.venny.kerneltune.fragments.kernel.CPUFragment;
import com.venny.kerneltune.fragments.kernel.CPUHotplugFragment;
import com.venny.kerneltune.fragments.kernel.CPUVoltageCl0Fragment;
import com.venny.kerneltune.fragments.kernel.EntropyFragment;
import com.venny.kerneltune.fragments.kernel.GPUFragment;
import com.venny.kerneltune.fragments.kernel.DvfsFragment;
import com.venny.kerneltune.fragments.kernel.HmpFragment;
import com.venny.kerneltune.fragments.kernel.IOFragment;
import com.venny.kerneltune.fragments.kernel.KSMFragment;
import com.venny.kerneltune.fragments.kernel.LEDFragment;
import com.venny.kerneltune.fragments.kernel.LMKFragment;
import com.venny.kerneltune.fragments.kernel.WakelockFragment;
import com.venny.kerneltune.fragments.kernel.MiscFragment;
import com.venny.kerneltune.fragments.kernel.ScreenFragment;
import com.venny.kerneltune.fragments.kernel.SoundFragment;
import com.venny.kerneltune.fragments.kernel.SpectrumFragment;
import com.venny.kerneltune.fragments.kernel.ThermalFragment;
import com.venny.kerneltune.fragments.kernel.VMFragment;
import com.venny.kerneltune.fragments.kernel.WakeFragment;
import com.venny.kerneltune.fragments.other.AboutFragment;
import com.venny.kerneltune.fragments.other.DonationFragment;
import com.venny.kerneltune.fragments.other.SettingsFragment;
import com.venny.kerneltune.fragments.statistics.DeviceFragment;
import com.venny.kerneltune.fragments.statistics.InputsFragment;
import com.venny.kerneltune.fragments.statistics.MemoryFragment;
import com.venny.kerneltune.fragments.statistics.OverallFragment;
import com.venny.kerneltune.fragments.tools.BackupFragment;
import com.venny.kerneltune.fragments.tools.BuildpropFragment;
import com.venny.kerneltune.fragments.tools.InitdFragment;
import com.venny.kerneltune.fragments.tools.OnBootFragment;
import com.venny.kerneltune.fragments.tools.ProfileFragment;
import com.venny.kerneltune.fragments.tools.RecoveryFragment;
import com.venny.kerneltune.fragments.tools.customcontrols.CustomControlsFragment;
import com.venny.kerneltune.fragments.tools.downloads.DownloadsFragment;
import com.venny.kerneltune.services.monitor.Monitor;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.Device;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.kernel.battery.Battery;
import com.venny.kerneltune.utils.kernel.bus.VoltageCam;
import com.venny.kerneltune.utils.kernel.bus.VoltageDisp;
import com.venny.kerneltune.utils.kernel.bus.VoltageInt;
import com.venny.kerneltune.utils.kernel.bus.VoltageMif;
import com.venny.kerneltune.utils.kernel.cpuhotplug.Hotplug;
import com.venny.kerneltune.utils.kernel.cpuvoltage.VoltageCl0;
import com.venny.kerneltune.utils.kernel.cpuvoltage.VoltageCl1;
import com.venny.kerneltune.utils.kernel.entropy.Entropy;
import com.venny.kerneltune.utils.kernel.gpu.GPU;
import com.venny.kerneltune.utils.kernel.hmp.Hmp;
import com.venny.kerneltune.utils.kernel.dvfs.Dvfs;
import com.venny.kerneltune.utils.kernel.io.IO;
import com.venny.kerneltune.utils.kernel.ksm.KSM;
import com.venny.kerneltune.utils.kernel.led.LED;
import com.venny.kerneltune.utils.kernel.lmk.LMK;
import com.venny.kerneltune.utils.kernel.screen.Screen;
import com.venny.kerneltune.utils.kernel.sound.Sound;
import com.venny.kerneltune.utils.kernel.spectrum.Spectrum;
import com.venny.kerneltune.utils.kernel.thermal.Thermal;
import com.venny.kerneltune.utils.kernel.wake.Wake;
import com.venny.kerneltune.utils.kernel.boefflawakelock.BoefflaWakelock;
import com.venny.kerneltune.utils.kernel.wakelock.Wakelock;
import com.venny.kerneltune.utils.root.RootUtils;
import com.venny.kerneltune.utils.tools.Backup;
import com.venny.kerneltune.utils.tools.SupportedDownloads;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NavigationActivity extends BaseActivity
        implements NavigationView.OnNavigationItemSelectedListener {

    private static final String PACKAGE = NavigationActivity.class.getCanonicalName();
    private static final long STARTUP_ROOT_COMMAND_TIMEOUT_MS = 10_000;
    private static final long OPTIONAL_FRAGMENT_SCAN_DELAY_MS = 500;
    private static final String STATE_FRAGMENTS_COMPLETE = "fragments_complete";
    private static final String FRAGMENT_CACHE = "navigation_fragment_cache";
    private static final String FRAGMENT_CACHE_FORMAT = "navigation_fragment_cache_format";
    private static final String FRAGMENT_CACHE_FORMAT_CURRENT = "5";
    private static final String FRAGMENT_CACHE_APP_VERSION = "navigation_fragment_cache_app_version";
    private static final String FRAGMENT_CACHE_INSTALL_TIME = "navigation_fragment_cache_install_time";
    private static final String FRAGMENT_CACHE_KERNEL_VERSION = "navigation_fragment_cache_kernel_version";
    public static final String INTENT_SECTION = PACKAGE + ".INTENT.SECTION";

    private static ArrayList<NavigationFragment> sDetectedFragments;

    private ArrayList<NavigationFragment> mFragments = new ArrayList<>();
    private final Map<Integer, Class<? extends Fragment>> mActualFragments = new LinkedHashMap<>();

    private DrawerLayout mDrawer;
    private NavigationView mNavigationView;
    private long mLastTimeBackbuttonPressed;
    private boolean mFragmentsComplete;
    private boolean mMiuiWarningChecked;
    private ArrayList<NavigationFragment> mPendingFragments;
    private final ExecutorService mShortcutExecutor = Executors.newSingleThreadExecutor();
    private volatile int mShortcutGeneration;

    private int mSelection;

    @Override
    protected boolean setStatusBarColor() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (savedInstanceState == null) {
            if (sDetectedFragments == null) {
                ArrayList<NavigationFragment> cachedFragments = readFragmentCache();
                if (cachedFragments == null) {
                    mFragments = createInitialFragments();
                } else {
                    mFragments = cachedFragments;
                    mFragmentsComplete = true;
                }
            } else {
                mFragments = new ArrayList<>(sDetectedFragments);
                mFragmentsComplete = true;
            }
            init(null);
            if (!mFragmentsComplete) {
                scheduleOptionalFragmentScan();
            }
        } else {
            mFragments = savedInstanceState.getParcelableArrayList("fragments");
            mFragmentsComplete = savedInstanceState.getBoolean(STATE_FRAGMENTS_COMPLETE, true);
            if (mFragments == null || mFragments.isEmpty()) {
                ArrayList<NavigationFragment> restored = mFragmentsComplete
                        ? (sDetectedFragments == null
                                ? readFragmentCache()
                                : new ArrayList<>(sDetectedFragments))
                        : null;
                mFragments = restored != null ? restored : createInitialFragments();
            }
            init(savedInstanceState);
            if (!mFragmentsComplete) {
                scheduleOptionalFragmentScan();
            }
        }
    }

    @Nullable
    private ArrayList<NavigationFragment> readFragmentCache() {
        String cacheFormat = AppSettings.getString(FRAGMENT_CACHE_FORMAT, "", this);
        String appVersion = AppSettings.getString(FRAGMENT_CACHE_APP_VERSION, "", this);
        String installTime = AppSettings.getString(FRAGMENT_CACHE_INSTALL_TIME, "", this);
        String kernelVersion = AppSettings.getString(FRAGMENT_CACHE_KERNEL_VERSION, "", this);
        if (!FRAGMENT_CACHE_FORMAT_CURRENT.equals(cacheFormat)
                || !Utils.appVersion().equals(appVersion)
                || !getPackageInstallTime().equals(installTime)
                || !getCachedKernelVersion().equals(kernelVersion)) {
            return null;
        }

        String cache = AppSettings.getString(FRAGMENT_CACHE, "", this);
        if (cache.isEmpty()) return null;

        ArrayList<NavigationFragment> fragments = new ArrayList<>();
        try {
            for (String line : cache.split("\n")) {
                String[] values = line.split(",", 3);
                if (values.length != 3) return null;

                int id = Integer.parseInt(values[0]);
                int drawable = Integer.parseInt(values[1]);
                Class<? extends Fragment> fragmentClass = null;
                if (!values[2].isEmpty()) {
                    Class<?> cachedClass = Class.forName(values[2]);
                    if (!Fragment.class.isAssignableFrom(cachedClass)) {
                        return null;
                    }
                    fragmentClass = cachedClass.asSubclass(Fragment.class);
                }
                fragments.add(new NavigationFragment(id, fragmentClass, drawable));
            }
        } catch (ClassNotFoundException | NumberFormatException exception) {
            return null;
        }
        return fragments.isEmpty() ? null : fragments;
    }

    private void saveFragmentCache(ArrayList<NavigationFragment> fragments) {
        StringBuilder cache = new StringBuilder();
        for (NavigationFragment fragment : fragments) {
            if (cache.length() > 0) {
                cache.append('\n');
            }
            cache.append(fragment.mId)
                    .append(',')
                    .append(fragment.mDrawable)
                    .append(',');
            if (fragment.mFragmentClass != null) {
                cache.append(fragment.mFragmentClass.getCanonicalName());
            }
        }
        AppSettings.saveString(FRAGMENT_CACHE, cache.toString(), this);
        AppSettings.saveString(FRAGMENT_CACHE_FORMAT, FRAGMENT_CACHE_FORMAT_CURRENT, this);
        AppSettings.saveString(FRAGMENT_CACHE_APP_VERSION, Utils.appVersion(), this);
        AppSettings.saveString(FRAGMENT_CACHE_INSTALL_TIME, getPackageInstallTime(), this);
        AppSettings.saveString(FRAGMENT_CACHE_KERNEL_VERSION, getCachedKernelVersion(), this);
    }

    private String getPackageInstallTime() {
        try {
            return Long.toString(getPackageManager()
                    .getPackageInfo(getPackageName(), 0).lastUpdateTime);
        } catch (PackageManager.NameNotFoundException exception) {
            return "";
        }
    }

    private String getCachedKernelVersion() {
        return AppSettings.getString("kernel_version_old", "", this);
    }

    private void scheduleOptionalFragmentScan() {
        mDrawer.postDelayed(() -> {
            if (!isFinishing() && !isDestroyed() && !mFragmentsComplete) {
                new FragmentLoader(this).execute();
            }
        }, OPTIONAL_FRAGMENT_SCAN_DELAY_MS);
    }

    private static class FragmentLoader {

        private final WeakReference<NavigationActivity> mRefActivity;
        private final Handler mMainHandler = new Handler(Looper.getMainLooper());

        private FragmentLoader(NavigationActivity activity) {
            mRefActivity = new WeakReference<>(activity);
        }

        private void execute() {
            new Thread(() -> {
                ArrayList<NavigationFragment> fragments = doInBackground();
                mMainHandler.post(() -> onPostExecute(fragments));
            }).start();
        }

        private ArrayList<NavigationFragment> doInBackground() {
            NavigationActivity activity = mRefActivity.get();
            if (activity == null) return null;
            RootUtils.setCommandTimeoutForCurrentThread(STARTUP_ROOT_COMMAND_TIMEOUT_MS);
            try {
                return activity.createDetectedFragments();
            } finally {
                RootUtils.clearCommandTimeoutForCurrentThread();
            }
        }

        private void onPostExecute(ArrayList<NavigationFragment> fragments) {
            NavigationActivity activity = mRefActivity.get();
            if (activity == null || fragments == null
                    || activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            activity.onDetectedFragmentsLoaded(fragments);
        }
    }

    private ArrayList<NavigationFragment> createInitialFragments() {
        ArrayList<NavigationFragment> fragments = new ArrayList<>();
        fragments.add(new NavigationFragment(R.string.statistics));
        fragments.add(new NavigationFragment(R.string.overall, OverallFragment.class, R.drawable.ic_chart));
        fragments.add(new NavigationFragment(R.string.device, DeviceFragment.class, R.drawable.ic_device));
        fragments.add(new NavigationFragment(R.string.kernel));
        fragments.add(new NavigationFragment(R.string.cpu, CPUFragment.class, R.drawable.ic_cpu));
        fragments.add(new NavigationFragment(R.string.virtual_memory, VMFragment.class, R.drawable.ic_server));
        fragments.add(new NavigationFragment(R.string.misc, MiscFragment.class, R.drawable.ic_clear));
        fragments.add(new NavigationFragment(R.string.tools));
        fragments.add(new NavigationFragment(R.string.custom_controls, CustomControlsFragment.class, R.drawable.ic_console));
        fragments.add(new NavigationFragment(R.string.build_prop_editor, BuildpropFragment.class, R.drawable.ic_edit));
        fragments.add(new NavigationFragment(R.string.profile, ProfileFragment.class, R.drawable.ic_layers));
        fragments.add(new NavigationFragment(R.string.recovery, RecoveryFragment.class, R.drawable.ic_security));
        fragments.add(new NavigationFragment(R.string.initd, InitdFragment.class, R.drawable.ic_shell));
        fragments.add(new NavigationFragment(R.string.on_boot, OnBootFragment.class, R.drawable.ic_start));
        fragments.add(new NavigationFragment(R.string.other));
        fragments.add(new NavigationFragment(R.string.settings, SettingsFragment.class, R.drawable.ic_settings));
        fragments.add(new NavigationFragment(R.string.donation_title, DonationFragment.class, R.drawable.ic_donation));
        fragments.add(new NavigationFragment(R.string.about, AboutFragment.class, R.drawable.ic_about));
        return fragments;
    }

    private ArrayList<NavigationFragment> createDetectedFragments() {
        ArrayList<NavigationFragment> fragments = new ArrayList<>();
        fragments.add(new NavigationFragment(R.string.statistics));
        fragments.add(new NavigationFragment(R.string.overall, OverallFragment.class, R.drawable.ic_chart));
        fragments.add(new NavigationFragment(R.string.device, DeviceFragment.class, R.drawable.ic_device));
        if (Device.MemInfo.getInstance().getItems().size() > 0) {
            fragments.add(new NavigationFragment(R.string.memory, MemoryFragment.class, R.drawable.ic_save));
        }
        if (Device.Input.getInstance().supported()) {
            fragments.add(new NavigationFragment(R.string.inputs, InputsFragment.class, R.drawable.ic_keyboard));
        }
        fragments.add(new NavigationFragment(R.string.kernel));
        fragments.add(new NavigationFragment(R.string.cpu, CPUFragment.class, R.drawable.ic_cpu));
        if (Hotplug.supported()) {
            fragments.add(new NavigationFragment(R.string.cpu_hotplug, CPUHotplugFragment.class, R.drawable.ic_switch));
        }
        if (Hmp.getInstance().supported()) {
            fragments.add(new NavigationFragment(R.string.hmp, HmpFragment.class, R.drawable.ic_cpu));
        }
        if (Thermal.supported()) {
            fragments.add(new NavigationFragment(R.string.thermal, ThermalFragment.class, R.drawable.ic_temperature));
        }
        if (GPU.supported()) {
            fragments.add(new NavigationFragment(R.string.gpu, GPUFragment.class, R.drawable.ic_gpu));
        }
        if (Dvfs.supported()) {
            fragments.add(new NavigationFragment(R.string.dvfs_nav, DvfsFragment.class, R.drawable.ic_dvfs));
        }
        if (Screen.supported()) {
            fragments.add(new NavigationFragment(R.string.screen, ScreenFragment.class, R.drawable.ic_display));
        }
        if (Wake.supported()) {
            fragments.add(new NavigationFragment(R.string.gestures, WakeFragment.class, R.drawable.ic_touch));
        }
        if (Sound.getInstance().supported()) {
            fragments.add(new NavigationFragment(R.string.sound, SoundFragment.class, R.drawable.ic_music));
        }
        if (Spectrum.supported(this)) {
            fragments.add(new NavigationFragment(R.string.spectrum, SpectrumFragment.class, R.drawable.ic_spectrum_logo));
        }
        if (Battery.getInstance(this).supported()) {
            fragments.add(new NavigationFragment(R.string.battery, BatteryFragment.class, R.drawable.ic_battery));
        }
        if (LED.getInstance().supported()) {
            fragments.add(new NavigationFragment(R.string.led, LEDFragment.class, R.drawable.ic_led));
        }
        if (IO.getInstance().supported()) {
            fragments.add(new NavigationFragment(R.string.io_scheduler, IOFragment.class, R.drawable.ic_sdcard));
        }
        if (KSM.getInstance().supported()) {
            if (KSM.getInstance().isUKSM()) {
                fragments.add(new NavigationFragment(R.string.uksm_name, KSMFragment.class, R.drawable.ic_merge));
            } else {
                fragments.add(new NavigationFragment(R.string.ksm_name, KSMFragment.class, R.drawable.ic_merge));
            }
        }
        if (LMK.supported()) {
            fragments.add(new NavigationFragment(R.string.lmk, LMKFragment.class, R.drawable.ic_stackoverflow));
        }
        if (Wakelock.supported()) {
            fragments.add(new NavigationFragment(R.string.wakelock_nav, WakelockFragment.class, R.drawable.ic_unlock));
        }
        if (BoefflaWakelock.supported()) {
            fragments.add(new NavigationFragment(R.string.boeffla_wakelock, BoefflaWakelockFragment.class, R.drawable.ic_unlock));
        }
        fragments.add(new NavigationFragment(R.string.virtual_memory, VMFragment.class, R.drawable.ic_server));
        if (Entropy.supported()) {
            fragments.add(new NavigationFragment(R.string.entropy, EntropyFragment.class, R.drawable.ic_numbers));
        }
        fragments.add(new NavigationFragment(R.string.misc, MiscFragment.class, R.drawable.ic_clear));
        boolean hasCpuCl1Voltage = VoltageCl1.supported();
        boolean hasCpuCl0Voltage = VoltageCl0.supported();
        boolean hasBusMifVoltage = VoltageMif.supported();
        boolean hasBusIntVoltage = VoltageInt.supported();
        boolean hasBusDispVoltage = VoltageDisp.supported();
        boolean hasBusCamVoltage = VoltageCam.supported();
        if (hasCpuCl1Voltage || hasCpuCl0Voltage || hasBusMifVoltage
                || hasBusIntVoltage || hasBusDispVoltage || hasBusCamVoltage) {
            fragments.add(new NavigationFragment(R.string.voltage_control));
        }
        if (hasCpuCl1Voltage) {
            fragments.add(new NavigationFragment(R.string.cpucl1_voltage, CPUVoltageCl1Fragment.class, R.drawable.ic_bolt));
        }
        if (hasCpuCl0Voltage) {
            fragments.add(new NavigationFragment(hasCpuCl1Voltage
                    ? R.string.cpucl0_voltage
                    : R.string.cpu_voltage, CPUVoltageCl0Fragment.class, R.drawable.ic_bolt));
        }
        if (hasBusMifVoltage) {
            fragments.add(new NavigationFragment(R.string.busMif_voltage, BusMifFragment.class, R.drawable.ic_bolt));
        }
        if (hasBusIntVoltage) {
            fragments.add(new NavigationFragment(R.string.busInt_voltage, BusIntFragment.class, R.drawable.ic_bolt));
        }
        if (hasBusDispVoltage) {
            fragments.add(new NavigationFragment(R.string.busDisp_voltage, BusDispFragment.class, R.drawable.ic_bolt));
        }
        if (hasBusCamVoltage) {
            fragments.add(new NavigationFragment(R.string.busCam_voltage, BusCamFragment.class, R.drawable.ic_bolt));
        }
        fragments.add(new NavigationFragment(R.string.tools));
        //fragments.add(new NavigationFragment(R.string.data_sharing, DataSharingFragment.class, R.drawable.ic_database));
        fragments.add(new NavigationFragment(R.string.custom_controls, CustomControlsFragment.class, R.drawable.ic_console));

        SupportedDownloads supportedDownloads = new SupportedDownloads(this);
        if (supportedDownloads.getLink() != null) {
            fragments.add(new NavigationFragment(R.string.downloads, DownloadsFragment.class, R.drawable.ic_download));
        }
        if (Backup.hasBackup()) {
            fragments.add(new NavigationFragment(R.string.backup, BackupFragment.class, R.drawable.ic_restore));
        }
        fragments.add(new NavigationFragment(R.string.build_prop_editor, BuildpropFragment.class, R.drawable.ic_edit));
        fragments.add(new NavigationFragment(R.string.profile, ProfileFragment.class, R.drawable.ic_layers));
        fragments.add(new NavigationFragment(R.string.recovery, RecoveryFragment.class, R.drawable.ic_security));
        fragments.add(new NavigationFragment(R.string.initd, InitdFragment.class, R.drawable.ic_shell));
        fragments.add(new NavigationFragment(R.string.on_boot, OnBootFragment.class, R.drawable.ic_start));
        fragments.add(new NavigationFragment(R.string.other));
        fragments.add(new NavigationFragment(R.string.settings, SettingsFragment.class, R.drawable.ic_settings));
        fragments.add(new NavigationFragment(R.string.donation_title, DonationFragment.class, R.drawable.ic_donation));
        fragments.add(new NavigationFragment(R.string.about, AboutFragment.class, R.drawable.ic_about));
        //fragments.add(new NavigationFragment(R.string.contributors, ContributorsFragment.class, R.drawable.ic_people));
        //fragments.add(new NavigationFragment(R.string.help, HelpFragment.class, R.drawable.ic_help));
        return fragments;
    }

    private void onDetectedFragmentsLoaded(ArrayList<NavigationFragment> fragments) {
        if (getSupportFragmentManager().isStateSaved()) {
            mPendingFragments = fragments;
            return;
        }
        applyDetectedFragments(fragments);
    }

    private void applyDetectedFragments(ArrayList<NavigationFragment> fragments) {
        saveFragmentCache(fragments);
        sDetectedFragments = new ArrayList<>(fragments);
        int selectedSection = mSelection;
        mFragments = fragments;
        mFragmentsComplete = true;
        appendFragments(true);
        if (mActualFragments.get(selectedSection) != null) {
            mSelection = selectedSection;
            mNavigationView.setCheckedItem(selectedSection);
        }
        if (selectRequestedSection()) {
            onItemSelected(mSelection, false);
        }
    }

    private void init(Bundle savedInstanceState) {
        setContentView(R.layout.activity_navigation);
        Toolbar toolbar = getToolBar();
        setSupportActionBar(toolbar);

        mDrawer = findViewById(R.id.drawer_layout);
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(this, mDrawer, toolbar, 0, 0);
        mDrawer.addDrawerListener(toggle);
        toggle.syncState();

        mNavigationView = findViewById(R.id.nav_view);
        mNavigationView.setNavigationItemSelectedListener(this);
        mNavigationView.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                v.clearFocus();
            }
        });

        if (savedInstanceState != null) {
            mSelection = savedInstanceState.getInt(INTENT_SECTION);
        }

        appendFragments(false);
        selectRequestedSection();

        if (mSelection == 0 || mActualFragments.get(mSelection) == null) {
            mSelection = firstTab();
        }
        onItemSelected(mSelection, false);

        if (AppSettings.isDataSharing(this)) {
            startService(new Intent(this, Monitor.class));
        }

        if (!mMiuiWarningChecked) {
            mMiuiWarningChecked = true;
            Utils.showMiuiAutostartWarningIfNeeded(this);
        }
    }

    private boolean selectRequestedSection() {
        String section = getIntent().getStringExtra(INTENT_SECTION);
        if (section == null) return false;

        for (Map.Entry<Integer, Class<? extends Fragment>> entry : mActualFragments.entrySet()) {
            Class<? extends Fragment> fragmentClass = entry.getValue();
            if (fragmentClass != null && fragmentClass.getCanonicalName().equals(section)) {
                mSelection = entry.getKey();
                getIntent().removeExtra(INTENT_SECTION);
                return true;
            }
        }
        if (mFragmentsComplete) {
            getIntent().removeExtra(INTENT_SECTION);
        }
        return false;
    }

    private int firstTab() {
        for (Map.Entry<Integer, Class<? extends Fragment>> entry : mActualFragments.entrySet()) {
            if (entry.getValue() != null) {
                return entry.getKey();
            }
        }
        return 0;
    }

    public void appendFragments() {
        appendFragments(true);
    }

    private void appendFragments(boolean setShortcuts) {
        mActualFragments.clear();
        Menu menu = mNavigationView.getMenu();
        menu.clear();

        SubMenu lastSubMenu = null;
        for (NavigationFragment navigationFragment : mFragments) {
            Class<? extends Fragment> fragmentClass = navigationFragment.mFragmentClass;
            int id = navigationFragment.mId;

            Drawable drawable = ContextCompat.getDrawable(this,
                    AppSettings.isSectionIcons(this)
                            && navigationFragment.mDrawable != 0 ? navigationFragment.mDrawable :
                            R.drawable.ic_blank);

            if (fragmentClass == null) {
                lastSubMenu = menu.addSubMenu(id);
                mActualFragments.put(id, null);
            } else if (AppSettings.isFragmentEnabled(fragmentClass, this)) {
                MenuItem menuItem = lastSubMenu == null ? menu.add(0, id, 0, id) :
                        lastSubMenu.add(0, id, 0, id);
                menuItem.setIcon(drawable);
                menuItem.setCheckable(true);
                mActualFragments.put(id, fragmentClass);
            }
        }
        if (mSelection != 0 && mActualFragments.get(mSelection) != null) {
            mNavigationView.setCheckedItem(mSelection);
        }
        if (setShortcuts && mFragmentsComplete) {
            setShortcuts();
        }
    }

    private void setShortcuts() {
        Map<Class<? extends Fragment>, NavigationFragment> fragmentsByClass =
                new HashMap<>(mFragments.size());
        for (NavigationFragment fragment : mFragments) {
            if (fragment.mFragmentClass != null) {
                fragmentsByClass.put(fragment.mFragmentClass, fragment);
            }
        }
        List<NavigationFragment> candidates = new ArrayList<>();
        for (Class<? extends Fragment> fragmentClass : mActualFragments.values()) {
            if (fragmentClass == null || fragmentClass == SettingsFragment.class) continue;
            NavigationFragment fragment = fragmentsByClass.get(fragmentClass);
            if (fragment != null) {
                candidates.add(fragment);
            }
        }
        int generation = ++mShortcutGeneration;
        ShortcutManager shortcutManager = getSystemService(ShortcutManager.class);
        mShortcutExecutor.execute(() -> {
            if (generation != mShortcutGeneration || shortcutManager == null) return;

            Map<NavigationFragment, Integer> openedCounts = new HashMap<>(candidates.size());
            for (NavigationFragment fragment : candidates) {
                openedCounts.put(fragment,
                        AppSettings.getFragmentOpened(fragment.mFragmentClass, this));
            }
            candidates.sort((o1, o2) ->
                    Integer.compare(openedCounts.get(o2), openedCounts.get(o1)));

            int count = Math.min(4, candidates.size());
            List<ShortcutInfo> shortcutInfos = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                NavigationFragment fragment = candidates.get(i);
                Intent intent = new Intent(this, MainActivity.class);
                intent.setAction(Intent.ACTION_VIEW);
                intent.putExtra(INTENT_SECTION, fragment.mFragmentClass.getCanonicalName());
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

                ShortcutInfo shortcut = new ShortcutInfo.Builder(this,
                        fragment.mFragmentClass.getSimpleName())
                        .setShortLabel(getString(fragment.mId))
                        .setLongLabel(Utils.strFormat(getString(R.string.open), getString(fragment.mId)))
                        .setIcon(Icon.createWithResource(this, fragment.mDrawable == 0 ?
                                R.drawable.ic_blank : fragment.mDrawable))
                        .setIntent(intent)
                        .setRank(i)
                        .build();
                shortcutInfos.add(shortcut);
            }
            if (generation == mShortcutGeneration) {
                shortcutManager.setDynamicShortcuts(shortcutInfos);
            }
        });
    }

    public ArrayList<NavigationFragment> getFragments() {
        return mFragments;
    }

    public Map<Integer, Class<? extends Fragment>> getActualFragments() {
        return mActualFragments;
    }

    @Override
    public void onBackPressed() {
        if (mDrawer != null && mDrawer.isDrawerOpen(GravityCompat.START)) {
            mDrawer.closeDrawer(GravityCompat.START);
        } else {
            Fragment currentFragment = getFragment(mSelection);
            if (!(currentFragment instanceof BaseFragment)
                    || !((BaseFragment) currentFragment).onBackPressed()) {
                long currentTime = SystemClock.elapsedRealtime();
                if (currentTime - mLastTimeBackbuttonPressed > 2000) {
                    mLastTimeBackbuttonPressed = currentTime;
                    Utils.toast(R.string.press_back_again_exit, this);
                } else {
                    super.onBackPressed();
                }
            }
        }
    }

    @Override
    public void finish() {
        super.finish();
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();
        for (int id : mActualFragments.keySet()) {
            Fragment fragment = fragmentManager.findFragmentByTag(id + "_key");
            if (fragment != null) {
                fragmentTransaction.remove(fragment);
            }
        }
        fragmentTransaction.commitAllowingStateLoss();
        new Thread(RootUtils::closeSU).start();
    }

    @Override
    protected void onDestroy() {
        mShortcutExecutor.shutdownNow();
        super.onDestroy();
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        if (mPendingFragments != null) {
            ArrayList<NavigationFragment> fragments = mPendingFragments;
            mPendingFragments = null;
            applyDetectedFragments(fragments);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putParcelableArrayList("fragments", mFragments);
        outState.putInt(INTENT_SECTION, mSelection);
        outState.putBoolean(STATE_FRAGMENTS_COMPLETE, mFragmentsComplete);
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        onItemSelected(item.getItemId(), true);
        return true;
    }

    private void onItemSelected(final int res, boolean saveOpened) {
        if (mActualFragments.get(res) == null) return;

        mDrawer.closeDrawer(GravityCompat.START);
        getSupportActionBar().setTitle(getString(res));
        mNavigationView.setCheckedItem(res);
        mSelection = res;
        final Fragment fragment = getFragment(res);
        if (fragment == null) return;

        if (saveOpened) {
            AppSettings.saveFragmentOpened(fragment.getClass(),
                    AppSettings.getFragmentOpened(fragment.getClass(), this) + 1,
                    this);
        }
        if (mFragmentsComplete) {
            setShortcuts();
        }

        mDrawer.postDelayed(()
                        -> {
                    getSupportFragmentManager().beginTransaction().replace(
                            R.id.content_frame, fragment, res + "_key").commitAllowingStateLoss();
                },
                250);
    }

    private Fragment getFragment(int res) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        Fragment fragment = fragmentManager.findFragmentByTag(res + "_key");
        if (fragment == null && mActualFragments.containsKey(res)) {
            fragment = Fragment.instantiate(this,
                    mActualFragments.get(res).getCanonicalName());
        }
        return fragment;
    }

    public static class NavigationFragment implements Parcelable {

        public int mId;
        public Class<? extends Fragment> mFragmentClass;
        private final int mDrawable;

        NavigationFragment(int id) {
            this(id, null, 0);
        }

        NavigationFragment(int id, Class<? extends Fragment> fragment, int drawable) {
            mId = id;
            mFragmentClass = fragment;
            mDrawable = drawable;
        }

        NavigationFragment(Parcel parcel) {
            mId = parcel.readInt();
            mFragmentClass = (Class<? extends Fragment>) parcel.readSerializable();
            mDrawable = parcel.readInt();
        }

        @Override
        public String toString() {
            return String.valueOf(mId);
        }

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(mId);
            dest.writeSerializable(mFragmentClass);
            dest.writeInt(mDrawable);
        }

        public static final Creator<NavigationFragment> CREATOR = new Creator<NavigationFragment>() {
            @Override
            public NavigationFragment createFromParcel(Parcel source) {
                return new NavigationFragment(source);
            }

            @Override
            public NavigationFragment[] newArray(int size) {
                return new NavigationFragment[size];
            }
        };
    }

}
