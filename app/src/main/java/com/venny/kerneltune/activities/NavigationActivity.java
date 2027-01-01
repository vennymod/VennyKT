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
import android.view.Menu;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.recyclerview.widget.DiffUtil;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.loadingindicator.LoadingIndicator;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.venny.kerneltune.R;
import com.venny.kerneltune.fragments.BaseFragment;
import com.venny.kerneltune.fragments.kernel.BatteryFragment;
import com.venny.kerneltune.fragments.kernel.BoefflaWakelockFragment;
import com.venny.kerneltune.fragments.kernel.BusCamFragment;
import com.venny.kerneltune.fragments.kernel.BusDispFragment;
import com.venny.kerneltune.fragments.kernel.BusIntFragment;
import com.venny.kerneltune.fragments.kernel.BusMifFragment;
import com.venny.kerneltune.fragments.kernel.CPUFragment;
import com.venny.kerneltune.fragments.kernel.CPUHotplugFragment;
import com.venny.kerneltune.fragments.kernel.CPUVoltageCl0Fragment;
import com.venny.kerneltune.fragments.kernel.CPUVoltageCl1Fragment;
import com.venny.kerneltune.fragments.kernel.DvfsFragment;
import com.venny.kerneltune.fragments.kernel.EntropyFragment;
import com.venny.kerneltune.fragments.kernel.GPUFragment;
import com.venny.kerneltune.fragments.kernel.HmpFragment;
import com.venny.kerneltune.fragments.kernel.IOFragment;
import com.venny.kerneltune.fragments.kernel.KSMFragment;
import com.venny.kerneltune.fragments.kernel.LEDFragment;
import com.venny.kerneltune.fragments.kernel.LMKFragment;
import com.venny.kerneltune.fragments.kernel.MiscFragment;
import com.venny.kerneltune.fragments.kernel.ScreenFragment;
import com.venny.kerneltune.fragments.kernel.SoundFragment;
import com.venny.kerneltune.fragments.kernel.SpectrumFragment;
import com.venny.kerneltune.fragments.kernel.ThermalFragment;
import com.venny.kerneltune.fragments.kernel.VMFragment;
import com.venny.kerneltune.fragments.kernel.WakeFragment;
import com.venny.kerneltune.fragments.kernel.WakelockFragment;
import com.venny.kerneltune.fragments.other.AboutFragment;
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
import com.venny.kerneltune.utils.Themes;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.ExpressiveMotion;
import com.venny.kerneltune.utils.ViewUtils;
import com.venny.kerneltune.utils.kernel.battery.Battery;
import com.venny.kerneltune.utils.kernel.boefflawakelock.BoefflaWakelock;
import com.venny.kerneltune.utils.kernel.bus.VoltageCam;
import com.venny.kerneltune.utils.kernel.bus.VoltageDisp;
import com.venny.kerneltune.utils.kernel.bus.VoltageInt;
import com.venny.kerneltune.utils.kernel.bus.VoltageMif;
import com.venny.kerneltune.utils.kernel.cpuhotplug.Hotplug;
import com.venny.kerneltune.utils.kernel.cpuvoltage.VoltageCl0;
import com.venny.kerneltune.utils.kernel.cpuvoltage.VoltageCl1;
import com.venny.kerneltune.utils.kernel.dvfs.Dvfs;
import com.venny.kerneltune.utils.kernel.entropy.Entropy;
import com.venny.kerneltune.utils.kernel.gpu.GPU;
import com.venny.kerneltune.utils.kernel.hmp.Hmp;
import com.venny.kerneltune.utils.kernel.io.IO;
import com.venny.kerneltune.utils.kernel.ksm.KSM;
import com.venny.kerneltune.utils.kernel.led.LED;
import com.venny.kerneltune.utils.kernel.lmk.LMK;
import com.venny.kerneltune.utils.kernel.screen.Screen;
import com.venny.kerneltune.utils.kernel.sound.Sound;
import com.venny.kerneltune.utils.kernel.spectrum.Spectrum;
import com.venny.kerneltune.utils.kernel.thermal.Thermal;
import com.venny.kerneltune.utils.kernel.wake.Wake;
import com.venny.kerneltune.utils.kernel.wakelock.Wakelock;
import com.venny.kerneltune.utils.root.RootUtils;
import com.venny.kerneltune.utils.tools.Backup;
import com.venny.kerneltune.utils.tools.SupportedDownloads;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NavigationActivity extends BaseActivity
        implements NavigationView.OnNavigationItemSelectedListener {

    private static final String PACKAGE = NavigationActivity.class.getCanonicalName();
    private static final long STARTUP_ROOT_COMMAND_TIMEOUT_MS = 10_000;
    private static final long OPTIONAL_FRAGMENT_SCAN_DELAY_MS = 500;
    private static final int MENU_THEME_LAYOUT = 1001;
    private static final String STATE_FRAGMENTS_COMPLETE = "fragments_complete";
    private static final String FRAGMENT_CACHE = "navigation_fragment_cache";
    private static final String FRAGMENT_CACHE_FORMAT = "navigation_fragment_cache_format";
    private static final String FRAGMENT_CACHE_FORMAT_CURRENT = "7";
    private static final String FRAGMENT_CACHE_APP_VERSION = "navigation_fragment_cache_app_version";
    private static final String FRAGMENT_CACHE_INSTALL_TIME = "navigation_fragment_cache_install_time";
    private static final String FRAGMENT_CACHE_KERNEL_VERSION = "navigation_fragment_cache_kernel_version";
    public static final String INTENT_SECTION = PACKAGE + ".INTENT.SECTION";

    private static ArrayList<NavigationFragment> sDetectedFragments;

    private ArrayList<NavigationFragment> mFragments = new ArrayList<>();
    private final Map<Integer, Class<? extends Fragment>> mActualFragments = new LinkedHashMap<>();
    private final List<NavigationFragment> mPagerItems = new ArrayList<>();

    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService mShortcutExecutor = Executors.newSingleThreadExecutor();
    private volatile int mShortcutGeneration;

    private boolean mUseTopTabs;
    private DrawerLayout mDrawer;
    private NavigationView mNavigationView;
    private TabLayout mTabLayout;
    private ViewPager2 mViewPager;
    private NavigationPagerAdapter mPagerAdapter;
    private TabLayoutMediator mTabLayoutMediator;
    private LoadingIndicator mLoadingIndicator;
    private boolean mIgnorePageCallback;
    private Runnable mPendingDrawerNavRunnable;
    private boolean mShortcutsDirty;
    private int mPagerScrollState = ViewPager2.SCROLL_STATE_IDLE;
    private final List<Runnable> mPagerIdleActions = new ArrayList<>();
    private boolean mPendingSaveOpened;

    private long mLastTimeBackbuttonPressed;
    private boolean mFragmentsComplete;
    private ArrayList<NavigationFragment> mPendingFragments;
    private int mSelection;

    private OnBackPressedCallback mBackPressedCallback;

    private final ActivityResultLauncher<Intent> mThemeLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    applyAppearanceChange();
                }
            });

    public void applyAppearanceChange() {
        if (mUseTopTabs != AppSettings.isTopTabsNavigation(this)) {
            Intent intent = new Intent(this, NavigationActivity.class);
            Class<? extends Fragment> current = mActualFragments.get(mSelection);
            if (current != null) {
                intent.putExtra(INTENT_SECTION, current.getCanonicalName());
            }
            startActivity(intent);
            finish();
        } else {
            recreate();
        }
    }

    public boolean usesFixedNavigationAppBar() {
        return mUseTopTabs;
    }

    public boolean isPagerScrolling() {
        return mUseTopTabs && mPagerScrollState != ViewPager2.SCROLL_STATE_IDLE;
    }

    public boolean isCurrentFragmentClass(Class<? extends Fragment> cls) {
        return !mUseTopTabs || cls == null || cls.equals(mActualFragments.get(mSelection));
    }

    public void runWhenPagerIdle(Runnable action) {
        if (!isPagerScrolling()) {
            action.run();
        } else {
            mPagerIdleActions.add(action);
        }
    }

    public void cancelPagerIdleAction(Runnable action) {
        mPagerIdleActions.remove(action);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mUseTopTabs = AppSettings.isTopTabsNavigation(this);

        mBackPressedCallback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                onHandleBackPressed();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, mBackPressedCallback);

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
        }

        if (!mFragmentsComplete) {
            scheduleOptionalFragmentScan();
        } else {
            setShortcuts();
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
        updateLoadingIndicator();
        mMainHandler.postDelayed(() -> {
            if (!isFinishing() && !isDestroyed() && !mFragmentsComplete) {
                new FragmentLoader(this).execute();
            }
        }, OPTIONAL_FRAGMENT_SCAN_DELAY_MS);
    }

    private void updateLoadingIndicator() {
        if (mLoadingIndicator == null) return;
        if (mFragmentsComplete) {
            mLoadingIndicator.hide();
            mLoadingIndicator.setVisibility(View.GONE);
        } else {
            mLoadingIndicator.setVisibility(View.VISIBLE);
            mLoadingIndicator.show();
        }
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
            fragments.add(new NavigationFragment(R.string.hmp, HmpFragment.class, R.drawable.ic_hmp));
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
            fragments.add(new NavigationFragment(R.string.boeffla_wakelock, BoefflaWakelockFragment.class, R.drawable.ic_wakelock_boeffla));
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
            fragments.add(new NavigationFragment(R.string.cpucl1_voltage, CPUVoltageCl1Fragment.class, R.drawable.ic_voltage_cpu_big));
        }
        if (hasCpuCl0Voltage) {
            fragments.add(new NavigationFragment(hasCpuCl1Voltage
                    ? R.string.cpucl0_voltage
                    : R.string.cpu_voltage, CPUVoltageCl0Fragment.class, R.drawable.ic_voltage_cpu));
        }
        if (hasBusMifVoltage) {
            fragments.add(new NavigationFragment(R.string.busMif_voltage, BusMifFragment.class, R.drawable.ic_voltage_memory));
        }
        if (hasBusIntVoltage) {
            fragments.add(new NavigationFragment(R.string.busInt_voltage, BusIntFragment.class, R.drawable.ic_voltage_bus));
        }
        if (hasBusDispVoltage) {
            fragments.add(new NavigationFragment(R.string.busDisp_voltage, BusDispFragment.class, R.drawable.ic_voltage_display));
        }
        if (hasBusCamVoltage) {
            fragments.add(new NavigationFragment(R.string.busCam_voltage, BusCamFragment.class, R.drawable.ic_voltage_camera));
        }
        fragments.add(new NavigationFragment(R.string.tools));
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
        fragments.add(new NavigationFragment(R.string.about, AboutFragment.class, R.drawable.ic_about));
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
        Class<? extends Fragment> selectedClass = mActualFragments.get(mSelection);
        mFragments = fragments;
        mFragmentsComplete = true;
        updateLoadingIndicator();
        appendFragments(false);
        if (selectedClass != null) {
            for (Map.Entry<Integer, Class<? extends Fragment>> entry : mActualFragments.entrySet()) {
                if (selectedClass.equals(entry.getValue())) {
                    mSelection = entry.getKey();
                    break;
                }
            }
        }
        if (mActualFragments.get(mSelection) != null) {
            if (mUseTopTabs) {
                selectTab(mSelection, false);
            } else if (mNavigationView != null) {
                mNavigationView.setCheckedItem(mSelection);
            }
        }
        if (selectRequestedSection()) {
            onItemSelected(mSelection, false);
        }
        setShortcuts();
        mShortcutsDirty = false;
    }

    private void init(Bundle savedInstanceState) {
        setContentView(mUseTopTabs
                ? R.layout.activity_navigation
                : R.layout.activity_navigation_drawer);

        Toolbar toolbar = getToolBar();
        setSupportActionBar(toolbar);
        mLoadingIndicator = findViewById(R.id.navigation_loading_indicator);

        if (savedInstanceState != null) {
            mSelection = savedInstanceState.getInt(INTENT_SECTION);
        }

        if (mUseTopTabs) {
            initTopTabs(toolbar);
        } else {
            initDrawer(toolbar);
        }

        appendFragments(false);
        selectRequestedSection();

        if (mSelection == 0 || mActualFragments.get(mSelection) == null) {
            mSelection = firstTab();
        }
        onItemSelected(mSelection, false);
        updateLoadingIndicator();

        if (AppSettings.isDataSharing(this)) {
            startService(new Intent(this, Monitor.class));
        }
    }

    private void initTopTabs(Toolbar toolbar) {
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayShowTitleEnabled(false);
        }
        mTabLayout = findViewById(R.id.navigation_tabs);
        mViewPager = findViewById(R.id.navigation_viewpager);
        applySystemBarInsets(findViewById(R.id.appbarlayout), mViewPager);

        mPagerAdapter = new NavigationPagerAdapter(this);
        mViewPager.setAdapter(mPagerAdapter);
        mViewPager.setOffscreenPageLimit(1);
        mViewPager.setPageTransformer(ExpressiveMotion.createExpressivePageTransformer());
        View pagerChild = mViewPager.getChildAt(0);
        if (pagerChild instanceof androidx.recyclerview.widget.RecyclerView) {
            androidx.recyclerview.widget.RecyclerView pagerRecycler =
                    (androidx.recyclerview.widget.RecyclerView) pagerChild;
            pagerRecycler.setOverScrollMode(View.OVER_SCROLL_NEVER);
            pagerRecycler.setItemViewCacheSize(2);
        }
        mViewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                if (mIgnorePageCallback || position < 0 || position >= mPagerItems.size()) {
                    return;
                }
                NavigationFragment item = mPagerItems.get(position);
                mSelection = item.mId;
                mPendingSaveOpened = true;
                mShortcutsDirty = true;
            }

            @Override
            public void onPageScrollStateChanged(int state) {
                mPagerScrollState = state;
                if (state == ViewPager2.SCROLL_STATE_IDLE) {
                    setPagerPageLayers(View.LAYER_TYPE_NONE);
                    if (mPendingSaveOpened) {
                        mPendingSaveOpened = false;
                        Class<? extends Fragment> cls = mActualFragments.get(mSelection);
                        if (cls != null) {
                            AppSettings.saveFragmentOpened(cls,
                                    AppSettings.getFragmentOpened(cls, NavigationActivity.this) + 1,
                                    NavigationActivity.this);
                        }
                    }
                    if (!mPagerIdleActions.isEmpty()) {
                        List<Runnable> pending = new ArrayList<>(mPagerIdleActions);
                        mPagerIdleActions.clear();
                        for (Runnable action : pending) {
                            if (isFinishing() || isDestroyed()) break;
                            action.run();
                        }
                    }
                } else {
                    setPagerPageLayers(View.LAYER_TYPE_HARDWARE);
                }
            }
        });

        mTabLayoutMediator = new TabLayoutMediator(mTabLayout, mViewPager, true, true,
                (tab, position) -> {
                    if (position < 0 || position >= mPagerItems.size()) return;
                    NavigationFragment item = mPagerItems.get(position);
                    tab.setText(item.mId);
                    if (AppSettings.isSectionIcons(this) && item.mDrawable != 0) {
                        Drawable icon = ContextCompat.getDrawable(this, item.mDrawable);
                        tab.setIcon(icon);
                    }
                });
        mTabLayoutMediator.attach();
    }

    private void setPagerPageLayers(int layerType) {
        if (mViewPager == null) return;
        View child = mViewPager.getChildAt(0);
        if (!(child instanceof androidx.recyclerview.widget.RecyclerView)) return;
        androidx.recyclerview.widget.RecyclerView pagerRecycler =
                (androidx.recyclerview.widget.RecyclerView) child;
        for (int i = 0; i < pagerRecycler.getChildCount(); i++) {
            View page = pagerRecycler.getChildAt(i);
            if (page.getLayerType() != layerType) {
                page.setLayerType(layerType, null);
            }
        }
    }

    private void initDrawer(Toolbar toolbar) {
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

        applySystemBarInsets(findViewById(R.id.appbarlayout), findViewById(R.id.content_frame));
        if (mLoadingIndicator != null) {
            ViewGroup.MarginLayoutParams baseLp =
                    (ViewGroup.MarginLayoutParams) mLoadingIndicator.getLayoutParams();
            final int baseBottom = baseLp.bottomMargin;
            final int baseEnd = baseLp.getMarginEnd();
            ViewCompat.setOnApplyWindowInsetsListener(mLoadingIndicator, (v, windowInsets) -> {
                Insets insets = windowInsets.getInsets(
                        WindowInsetsCompat.Type.systemBars()
                                | WindowInsetsCompat.Type.displayCutout());
                ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
                lp.bottomMargin = baseBottom + insets.bottom;
                lp.setMarginEnd(baseEnd + insets.right);
                v.setLayoutParams(lp);
                return windowInsets;
            });
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        Drawable icon = ContextCompat.getDrawable(this, getThemeModeIconRes());
        if (icon != null) {
            icon = DrawableCompat.wrap(icon.mutate());
            DrawableCompat.setTint(icon, ViewUtils.getThemeColor(this,
                    com.google.android.material.R.attr.colorOnSurfaceVariant));
        }
        MenuItem item = menu.add(0, MENU_THEME_LAYOUT, Menu.NONE, R.string.theme_layout_title);
        if (icon != null) {
            item.setIcon(icon);
        }
        item.setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == MENU_THEME_LAYOUT) {
            mThemeLauncher.launch(new Intent(this, ThemeActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @DrawableRes
    private int getThemeModeIconRes() {
        switch (Themes.getThemeMode(this)) {
            case Themes.MODE_LIGHT:
                return R.drawable.ic_theme_light;
            case Themes.MODE_DARK:
                return R.drawable.ic_theme_dark;
            case Themes.MODE_AMOLED:
                return R.drawable.ic_theme_amoled;
            case Themes.MODE_SYSTEM:
            default:
                return R.drawable.ic_theme_system;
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
        mPagerItems.clear();

        if (mUseTopTabs) {
            for (NavigationFragment navigationFragment : mFragments) {
                Class<? extends Fragment> fragmentClass = navigationFragment.mFragmentClass;
                int id = navigationFragment.mId;
                if (fragmentClass == null) {
                    mActualFragments.put(id, null);
                } else if (AppSettings.isFragmentEnabled(fragmentClass, this)) {
                    mActualFragments.put(id, fragmentClass);
                    mPagerItems.add(navigationFragment);
                }
            }
            if (mPagerAdapter != null) {
                mIgnorePageCallback = true;
                mPagerAdapter.setItems(mPagerItems);
                selectTab(mSelection, false);
                mIgnorePageCallback = false;
            }
        } else if (mNavigationView != null) {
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
        }

        if (setShortcuts && mFragmentsComplete) {
            mShortcutsDirty = false;
            setShortcuts();
        }
    }

    private void selectTab(int resId, boolean smoothScroll) {
        if (mViewPager == null) return;
        for (int i = 0; i < mPagerItems.size(); i++) {
            if (mPagerItems.get(i).mId == resId) {
                mIgnorePageCallback = true;
                mViewPager.setCurrentItem(i, smoothScroll);
                if (mTabLayout != null) {
                    TabLayout.Tab tab = mTabLayout.getTabAt(i);
                    if (tab != null && !tab.isSelected()) {
                        tab.select();
                    }
                }
                mIgnorePageCallback = false;
                break;
            }
        }
    }

    @DrawableRes
    private Icon createShortcutIcon(NavigationFragment fragment, int bgColor, int fgColor) {
        int sizePx = Math.round(48 * getResources().getDisplayMetrics().density);

        android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(
                sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
        android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        paint.setColor(bgColor);
        float radius = sizePx / 2f;
        canvas.drawCircle(radius, radius, radius, paint);

        int iconRes = fragment.mDrawable == 0 ? R.drawable.ic_blank : fragment.mDrawable;
        Drawable drawable = ContextCompat.getDrawable(this, iconRes);
        if (drawable != null) {
            drawable = DrawableCompat.wrap(drawable.mutate());
            DrawableCompat.setTint(drawable, fgColor);
            int inset = sizePx / 4;
            drawable.setBounds(inset, inset, sizePx - inset, sizePx - inset);
            drawable.draw(canvas);
        }
        return Icon.createWithBitmap(bitmap);
    }

    private void setShortcuts() {
        Map<Class<? extends Fragment>, NavigationFragment> fragmentsByClass =
                new HashMap<>(mFragments.size());
        for (NavigationFragment fragment : mFragments) {
            if (fragment.mFragmentClass != null) {
                fragmentsByClass.put(fragment.mFragmentClass, fragment);
            }
        }
        NavigationFragment settingsFragment = fragmentsByClass.get(SettingsFragment.class);
        List<NavigationFragment> candidates = new ArrayList<>();
        for (Class<? extends Fragment> fragmentClass : mActualFragments.values()) {
            if (fragmentClass == null || fragmentClass == SettingsFragment.class) continue;
            NavigationFragment fragment = fragmentsByClass.get(fragmentClass);
            if (fragment != null) {
                candidates.add(fragment);
            }
        }
        int bgColor = ViewUtils.getThemeColor(this,
                com.google.android.material.R.attr.colorPrimaryContainer);
        int fgColor = ViewUtils.getThemeColor(this,
                com.google.android.material.R.attr.colorOnPrimaryContainer);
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

            int dynamicLimit = settingsFragment != null ? 3 : 4;
            int count = Math.min(dynamicLimit, candidates.size());
            List<NavigationFragment> selected = new ArrayList<>(count + 1);
            for (int i = 0; i < count; i++) {
                selected.add(candidates.get(i));
            }
            if (settingsFragment != null) {
                selected.add(settingsFragment);
            }

            List<ShortcutInfo> shortcutInfos = new ArrayList<>(selected.size());
            for (int i = 0; i < selected.size(); i++) {
                NavigationFragment fragment = selected.get(i);
                Intent intent = new Intent(this, MainActivity.class);
                intent.setAction(Intent.ACTION_VIEW);
                intent.putExtra(INTENT_SECTION, fragment.mFragmentClass.getCanonicalName());
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

                ShortcutInfo shortcut = new ShortcutInfo.Builder(this,
                        fragment.mFragmentClass.getSimpleName())
                        .setShortLabel(getString(fragment.mId))
                        .setLongLabel(Utils.strFormat(getString(R.string.open), getString(fragment.mId)))
                        .setIcon(createShortcutIcon(fragment, bgColor, fgColor))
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

    private void onHandleBackPressed() {
        if (mDrawer != null && mDrawer.isDrawerOpen(GravityCompat.START)) {
            mDrawer.closeDrawer(GravityCompat.START);
            return;
        }
        Fragment currentFragment = getCurrentFragment();
        if (currentFragment instanceof BaseFragment
                && ((BaseFragment) currentFragment).onBackPressed()) {
            return;
        }
        long currentTime = SystemClock.elapsedRealtime();
        if (currentTime - mLastTimeBackbuttonPressed > 2000) {
            mLastTimeBackbuttonPressed = currentTime;
            Utils.toast(R.string.press_back_again_exit, this);
        } else {
            mBackPressedCallback.setEnabled(false);
            getOnBackPressedDispatcher().onBackPressed();
        }
    }

    @Override
    public void finish() {
        super.finish();
        if (!mUseTopTabs) {
            FragmentManager fragmentManager = getSupportFragmentManager();
            FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();
            for (int id : mActualFragments.keySet()) {
                Fragment fragment = fragmentManager.findFragmentByTag(id + "_key");
                if (fragment != null) {
                    fragmentTransaction.remove(fragment);
                }
            }
            fragmentTransaction.commitAllowingStateLoss();
        }
        new Thread(RootUtils::closeSU).start();
    }

    @Override
    protected void onStop() {
        if (mShortcutsDirty && mFragmentsComplete) {
            mShortcutsDirty = false;
            setShortcuts();
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (mPendingDrawerNavRunnable != null) {
            mMainHandler.removeCallbacks(mPendingDrawerNavRunnable);
            mPendingDrawerNavRunnable = null;
        }
        mMainHandler.removeCallbacksAndMessages(null);
        mPagerIdleActions.clear();
        setPagerPageLayers(View.LAYER_TYPE_NONE);
        if (mTabLayoutMediator != null) {
            mTabLayoutMediator.detach();
            mTabLayoutMediator = null;
        }
        mShortcutExecutor.shutdownNow();
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (AppSettings.isTopTabsNavigation(this) != mUseTopTabs) {
            recreate();
        }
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

        mSelection = res;
        if (mUseTopTabs) {
            selectTab(res, false);
            if (saveOpened) {
                Class<? extends Fragment> fragmentClass = mActualFragments.get(res);
                if (fragmentClass != null) {
                    AppSettings.saveFragmentOpened(fragmentClass,
                            AppSettings.getFragmentOpened(fragmentClass, this) + 1,
                            this);
                    mShortcutsDirty = true;
                }
            }
            return;
        }

        if (mDrawer != null) {
            mDrawer.closeDrawer(GravityCompat.START);
        }
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(getString(res));
        }
        if (mNavigationView != null) {
            mNavigationView.setCheckedItem(res);
        }
        final Fragment fragment = getFragment(res);
        if (fragment == null) return;

        if (saveOpened) {
            AppSettings.saveFragmentOpened(fragment.getClass(),
                    AppSettings.getFragmentOpened(fragment.getClass(), this) + 1,
                    this);
            mShortcutsDirty = true;
        }

        if (mPendingDrawerNavRunnable != null) {
            mMainHandler.removeCallbacks(mPendingDrawerNavRunnable);
            mPendingDrawerNavRunnable = null;
        }
        if (!saveOpened) {
            if (!isFinishing() && !isDestroyed()) {
                getSupportFragmentManager().beginTransaction().replace(
                        R.id.content_frame, fragment, res + "_key").commitAllowingStateLoss();
            }
            return;
        }
        mPendingDrawerNavRunnable = () -> {
            mPendingDrawerNavRunnable = null;
            if (!isFinishing() && !isDestroyed()) {
                FragmentManager fm = getSupportFragmentManager();
                Fragment current = fm.findFragmentById(R.id.content_frame);
                if (current != null && current != fragment) {
                    ExpressiveMotion.applyFragmentFadeThrough(current);
                }
                ExpressiveMotion.applyFragmentFadeThrough(fragment);
                fm.beginTransaction().replace(
                        R.id.content_frame, fragment, res + "_key").commitAllowingStateLoss();
            }
        };
        mMainHandler.postDelayed(mPendingDrawerNavRunnable, 150);
    }

    @Nullable
    private Fragment getCurrentFragment() {
        FragmentManager fm = getSupportFragmentManager();
        if (mUseTopTabs && mViewPager != null && mPagerAdapter != null) {
            int pos = mViewPager.getCurrentItem();
            if (pos >= 0 && pos < mPagerAdapter.getItemCount()) {
                return fm.findFragmentByTag("f" + mPagerAdapter.getItemId(pos));
            }
            return null;
        }
        return getFragment(mSelection);
    }

    @Nullable
    private Fragment getFragment(int res) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        Fragment fragment = fragmentManager.findFragmentByTag(res + "_key");
        Class<? extends Fragment> fragmentClass = mActualFragments.get(res);
        if (fragment == null && fragmentClass != null) {
            fragment = fragmentManager.getFragmentFactory().instantiate(
                    getClassLoader(), fragmentClass.getCanonicalName());
        }
        return fragment;
    }

    private static class NavigationPagerAdapter extends FragmentStateAdapter {

        private final List<NavigationFragment> mItems = new ArrayList<>();
        private final Set<Long> mItemIds = new HashSet<>();

        NavigationPagerAdapter(@NonNull NavigationActivity activity) {
            super(activity);
        }

        private static long itemIdFor(Class<? extends Fragment> cls) {
            return Integer.toUnsignedLong(cls.getName().hashCode());
        }

        void setItems(List<NavigationFragment> items) {
            final List<NavigationFragment> oldItems = new ArrayList<>(mItems);
            final List<NavigationFragment> newItems = new ArrayList<>(items);
            DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
                @Override
                public int getOldListSize() {
                    return oldItems.size();
                }

                @Override
                public int getNewListSize() {
                    return newItems.size();
                }

                @Override
                public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                    return oldItems.get(oldItemPosition).mFragmentClass
                            .equals(newItems.get(newItemPosition).mFragmentClass);
                }

                @Override
                public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                    NavigationFragment oldItem = oldItems.get(oldItemPosition);
                    NavigationFragment newItem = newItems.get(newItemPosition);
                    return oldItem.mId == newItem.mId
                            && oldItem.mDrawable == newItem.mDrawable;
                }
            });
            mItems.clear();
            mItemIds.clear();
            mItems.addAll(newItems);
            for (NavigationFragment item : newItems) {
                mItemIds.add(itemIdFor(item.mFragmentClass));
            }
            diff.dispatchUpdatesTo(this);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            NavigationFragment item = mItems.get(position);
            try {
                return item.mFragmentClass.getDeclaredConstructor().newInstance();
            } catch (Exception e) {
                throw new IllegalStateException(
                        "Failed to instantiate fragment " + item.mFragmentClass.getName(), e);
            }
        }

        @Override
        public int getItemCount() {
            return mItems.size();
        }

        @Override
        public long getItemId(int position) {
            return itemIdFor(mItems.get(position).mFragmentClass);
        }

        @Override
        public boolean containsItem(long itemId) {
            return mItemIds.contains(itemId);
        }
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

        @SuppressWarnings("unchecked")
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
