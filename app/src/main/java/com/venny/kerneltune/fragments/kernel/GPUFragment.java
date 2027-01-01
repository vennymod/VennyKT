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
package com.venny.kerneltune.fragments.kernel;

import com.venny.kerneltune.R;
import com.venny.kerneltune.fragments.ApplyOnBootFragment;
import com.venny.kerneltune.fragments.BaseFragment;
import com.venny.kerneltune.fragments.recyclerview.RecyclerViewFragment;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.kernel.gpu.AdrenoIdler;
import com.venny.kerneltune.utils.kernel.gpu.AdrenoBoost;
import com.venny.kerneltune.utils.kernel.gpu.GPUFreq;
import com.venny.kerneltune.utils.kernel.gpu.GPUFreqExynos;
import com.venny.kerneltune.utils.kernel.gpu.GPUFreqTmu;
import com.venny.kerneltune.utils.kernel.gpu.SimpleGPU;
import com.venny.kerneltune.views.recyclerview.CardView;
import com.venny.kerneltune.views.recyclerview.DescriptionView;
import com.venny.kerneltune.views.recyclerview.RecyclerViewItem;
import com.venny.kerneltune.views.recyclerview.SeekBarView;
import com.venny.kerneltune.views.recyclerview.SelectView;
import com.venny.kerneltune.views.recyclerview.SwitchView;
import com.venny.kerneltune.views.recyclerview.TitleView;
import com.venny.kerneltune.views.recyclerview.XYGraphView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Created by willi on 12.05.16.
 */
public class GPUFragment extends RecyclerViewFragment {

    private GPUFreq mGPUFreq;
    private GPUFreqExynos mGPUFreqExynos;
    private GPUFreqTmu mGPUFreqTmu;

    private XYGraphView m2dCurFreq;
    private XYGraphView mCurFreq;
    private XYGraphView mUsage;
    private final List<SeekBarView> mVoltages = new ArrayList<>();
    private final SeekBarView mSeekbarProf = new SeekBarView();

    private PathReaderFragment mGPUGovernorTunableFragment;

    private static final float mVoltMinValue = -100000f;
    private static final float mVoltMaxValue = 25000f;
    private static final int mVoltStep = 6250;
    public static int mDefZeroPosition = (Math.round(mVoltMaxValue - mVoltMinValue) / mVoltStep) - (Math.round(mVoltMaxValue) / mVoltStep);

    private volatile int m2dFreqVal;
    private volatile float m2dMaxFreqVal;
    private volatile int mGpuBusyVal = -1;
    private volatile int mGpuFreqVal;
    private volatile float mGpuMaxFreqVal;
    private volatile int mGpuUsageVal;
    private int mLast2dFreqVal = Integer.MIN_VALUE;
    private int mLastGpuFreqVal = Integer.MIN_VALUE;
    private int mLastGpuUsageVal = Integer.MIN_VALUE;
    private String mMhzUnit;
    private String mPercentUnit;

    @Override
    protected BaseFragment getForegroundFragment() {
        return mGPUGovernorTunableFragment = new PathReaderFragment();
    }

    @Override
    protected void init() {
        super.init();

        mMhzUnit = getString(R.string.mhz);
        mPercentUnit = getString(R.string.percent);
        addViewPagerFragment(ApplyOnBootFragment.newInstance(this));
    }

    @Override
    protected void addItems(List<RecyclerViewItem> items) {
        mGPUFreqExynos = GPUFreqExynos.getInstance();
        mGPUFreqTmu = GPUFreqTmu.getInstance();
        boolean isExynos = mGPUFreqExynos.supported();
        mGPUFreq = isExynos ? null : GPUFreq.getInstance();
        mVoltages.clear();

        freqInit(items);
        if (mGPUFreqExynos.hasPowerPolicy()){
            powerPolicyInit(items);
        }
        if (mGPUFreqExynos.hasGovernor()){
            governorInit(items);
        }
        if (mGPUFreqTmu.supported()){
            throttlingInit(items);
        }
        if (mGPUFreqExynos.hasVoltage()){
            voltageInit(items);
        }
        if (!isExynos) {
            if (SimpleGPU.supported()) {
                simpleGpuInit(items);
            }
            if (AdrenoIdler.supported()) {
                adrenoIdlerInit(items);
            }
            if (AdrenoBoost.hasAdrenoBoost()) {
                adrenoboostInit(items);
            }
        }
    }

    private void throttlingInit(List<RecyclerViewItem> items) {
        CardView thrott = new CardView(getActivity());
        thrott.setTitle(getString(R.string.gpu_throttling));

        DescriptionView desc = new DescriptionView();
        desc.setSummary(getString(R.string.gpu_throttling_summary));
        thrott.addItem(desc);

        if(mGPUFreqTmu.hasTmu()) {
            SwitchView tmu = new SwitchView();
            tmu.setTitle(getString(R.string.gpu_tmu));
            tmu.setSummary(getString(R.string.gpu_tmu_summary));
            tmu.setChecked(mGPUFreqTmu.isTmuEnabled());
            tmu.addOnSwitchListener((switchView, isChecked)
                    -> mGPUFreqTmu.enableTmu(isChecked, getActivity()));

            thrott.addItem(tmu);
        }


        boolean hasTh1 = mGPUFreqTmu.hasThrottling1();
        boolean hasTh2 = mGPUFreqTmu.hasThrottling2();
        boolean hasTh3 = mGPUFreqTmu.hasThrottling3();
        boolean hasTh4 = mGPUFreqTmu.hasThrottling4();
        boolean hasTrip = mGPUFreqTmu.hasTripping();

        int value1 = 0;
        int value2 = 0;
        int value3 = 0;
        int value4 = 0;
        int value5 = 0;
        List<String> freqs = null;
        if (hasTh1 || hasTh2 || hasTh3 || hasTh4 || hasTrip) {
            freqs = mGPUFreqExynos.getFreqs();
            List<Integer> list = mGPUFreqExynos.getAvailableFreqsSort();
            int th1Val = hasTh1 ? mGPUFreqTmu.getThrottling1() : 0;
            int th2Val = hasTh2 ? mGPUFreqTmu.getThrottling2() : 0;
            int th3Val = hasTh3 ? mGPUFreqTmu.getThrottling3() : 0;
            int th4Val = hasTh4 ? mGPUFreqTmu.getThrottling4() : 0;
            int tripVal = hasTrip ? mGPUFreqTmu.getTripping() : 0;

            if (list != null) {
                for (int i = 0; i < list.size(); i++) {
                    int freq = list.get(i);
                    if (hasTh1 && freq == th1Val) {
                        value1 = i;
                    }
                    if (hasTh2 && freq == th2Val) {
                        value2 = i;
                    }
                    if (hasTh3 && freq == th3Val) {
                        value3 = i;
                    }
                    if (hasTh4 && freq == th4Val) {
                        value4 = i;
                    }
                    if (hasTrip && freq == tripVal) {
                        value5 = i;
                    }
                }
            }
        }

        if (hasTh1) {
            SeekBarView th1 = new SeekBarView();
            th1.setTitle(getString(R.string.gpu_throttling1));
            th1.setSummary(getString(R.string.gpu_throttling1_summary));
            th1.setUnit(getString(R.string.mhz));
            th1.setItems(freqs);
            th1.setProgress(value1);
            th1.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                @Override
                public void onStop(SeekBarView seekBarView, int position, String value) {
                    mGPUFreqTmu.setThrottling1(value, getActivity());
                }

                @Override
                public void onMove(SeekBarView seekBarView, int position, String value) {
                }
            });

            thrott.addItem(th1);
        }

        if (hasTh2) {
            SeekBarView th2 = new SeekBarView();
            th2.setTitle(getString(R.string.gpu_throttling2));
            th2.setSummary(getString(R.string.gpu_throttling2_summary));
            th2.setUnit(getString(R.string.mhz));
            th2.setItems(freqs);
            th2.setProgress(value2);
            th2.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                @Override
                public void onStop(SeekBarView seekBarView, int position, String value) {
                    mGPUFreqTmu.setThrottling2(value, getActivity());
                }

                @Override
                public void onMove(SeekBarView seekBarView, int position, String value) {
                }
            });

            thrott.addItem(th2);
        }

        if (hasTh3) {
            SeekBarView th3 = new SeekBarView();
            th3.setTitle(getString(R.string.gpu_throttling3));
            th3.setSummary(getString(R.string.gpu_throttling3_summary));
            th3.setUnit(getString(R.string.mhz));
            th3.setItems(freqs);
            th3.setProgress(value3);
            th3.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                @Override
                public void onStop(SeekBarView seekBarView, int position, String value) {
                    mGPUFreqTmu.setThrottling3(value, getActivity());
                }

                @Override
                public void onMove(SeekBarView seekBarView, int position, String value) {
                }
            });

            thrott.addItem(th3);
        }

        if (hasTh4) {
            SeekBarView th4 = new SeekBarView();
            th4.setTitle(getString(R.string.gpu_throttling4));
            th4.setSummary(getString(R.string.gpu_throttling4_summary));
            th4.setUnit(getString(R.string.mhz));
            th4.setItems(freqs);
            th4.setProgress(value4);
            th4.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                @Override
                public void onStop(SeekBarView seekBarView, int position, String value) {
                    mGPUFreqTmu.setThrottling4(value, getActivity());
                }

                @Override
                public void onMove(SeekBarView seekBarView, int position, String value) {
                }
            });

            thrott.addItem(th4);
        }

        if (hasTrip) {
            SeekBarView trip = new SeekBarView();
            trip.setTitle(getString(R.string.gpu_tripping));
            trip.setSummary(getString(R.string.gpu_tripping_summary));
            trip.setUnit(getString(R.string.mhz));
            trip.setItems(freqs);
            trip.setProgress(value5);
            trip.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                @Override
                public void onStop(SeekBarView seekBarView, int position, String value) {
                    mGPUFreqTmu.setTripping(value, getActivity());
                }

                @Override
                public void onMove(SeekBarView seekBarView, int position, String value) {
                }
            });

            thrott.addItem(trip);
        }

        if (thrott.size() > 0) {
            items.add(thrott);
        }
    }

    private void adrenoboostInit(List<RecyclerViewItem> items) {
        CardView abCard = new CardView(getActivity());
        abCard.setTitle(getString(R.string.gpu_adreno_boost_title));

        SelectView aB = new SelectView();
        aB.setTitle(getString(R.string.gpu_adreno_boost_title));
        aB.setSummary(getString(R.string.gpu_adreno_boost_summary));
        aB.setItems(Arrays.asList(getResources().getStringArray(R.array.gpu_adreno_boost)));
        aB.setItem(AdrenoBoost.getAdrenoBoost(getActivity()));
        aB.setOnItemSelected((selectView, position, item)
                -> AdrenoBoost.setAdrenoBoost(position, getActivity()));

        abCard.addItem(aB);

        if (abCard.size() > 0) {
            items.add(abCard);
        }
    }

    private void freqInit(List<RecyclerViewItem> items) {

        CardView driverCard = new CardView(getActivity());
        driverCard.setTitle(getString(R.string.gpu_driver_title));

        if (mGPUFreqExynos.hasDriverVersion()) {
            DescriptionView driver = new DescriptionView();
            driver.setTitle(getString(R.string.gpu_driver_version));
            driver.setSummary(mGPUFreqExynos.getDriverVersion());
            driverCard.addItem(driver);
        }

        DescriptionView lib = new DescriptionView();
        lib.setTitle(getString(R.string.gpu_lib_version));
        lib.setSummary(AppSettings.getString("gpu_lib_version", "", getActivity()));
        driverCard.addItem(lib);

        if (driverCard.size() > 0) {
            items.add(driverCard);
        }

        CardView freqCard = new CardView(getActivity());
        freqCard.setTitle(getString(R.string.frequencies));

        List<Integer> available2dFreqs = mGPUFreq != null ? mGPUFreq.get2dAvailableFreqs() : null;
        if (mGPUFreq != null && mGPUFreq.has2dCurFreq() && available2dFreqs != null && !available2dFreqs.isEmpty()) {
            m2dMaxFreqVal = available2dFreqs.get(available2dFreqs.size() - 1);
            m2dCurFreq = new XYGraphView();
            m2dCurFreq.setTitle(getString(R.string.gpu_2d_freq));
            freqCard.addItem(m2dCurFreq);
        }

        if (mGPUFreqExynos.hasCurFreq() && mGPUFreqExynos.getAvailableFreqs() != null) {
            mCurFreq = new XYGraphView();
            mCurFreq.setTitle(getString(R.string.gpu_freq));
            freqCard.addItem(mCurFreq);
        }

        if (mGPUFreqExynos.hasUsage()) {
            mUsage = new XYGraphView();
            mUsage.setTitle(getString(R.string.gpu_usage));
            freqCard.addItem(mUsage);
        }

        if (mGPUFreq != null && mGPUFreq.has2dMaxFreq() && available2dFreqs != null) {
            SelectView max2dFreq = new SelectView();
            max2dFreq.setTitle(getString(R.string.gpu_2d_max_freq));
            max2dFreq.setSummary(getString(R.string.gpu_2d_max_freq_summary));
            max2dFreq.setItems(mGPUFreq.get2dAdjustedFreqs(getActivity()));
            max2dFreq.setItem((mGPUFreq.get2dMaxFreq() / 1000000) + getString(R.string.mhz));
            max2dFreq.setOnItemSelected((selectView, position, item)
                    -> mGPUFreq.set2dMaxFreq(mGPUFreq.get2dAvailableFreqs().get(position), getActivity()));

            freqCard.addItem(max2dFreq);
        }

        if (mGPUFreqExynos.hasMaxFreq() && mGPUFreqExynos.getAvailableFreqs() != null) {
            SelectView maxFreq = new SelectView();
            maxFreq.setTitle(getString(R.string.gpu_max_freq));
            maxFreq.setSummary(getString(R.string.gpu_max_freq_summary));
            maxFreq.setItems(mGPUFreqExynos.getAdjustedFreqs(getActivity()));
            maxFreq.setItem(mGPUFreqExynos.getMaxFreq() + getString(R.string.mhz));
            maxFreq.setOnItemSelected((selectView, position, item)
                    -> mGPUFreqExynos.setMaxFreq(Objects.requireNonNull(mGPUFreqExynos.getAvailableFreqs()).get(position), getActivity()));

            freqCard.addItem(maxFreq);
        }

        if (mGPUFreqExynos.hasMinFreq() && mGPUFreqExynos.getAvailableFreqs() != null) {
            SelectView minFreq = new SelectView();
            minFreq.setTitle(getString(R.string.gpu_min_freq));
            minFreq.setSummary(getString(R.string.gpu_min_freq_summary));
            minFreq.setItems(mGPUFreqExynos.getAdjustedFreqs(getActivity()));
            minFreq.setItem(mGPUFreqExynos.getMinFreq() + getString(R.string.mhz));
            minFreq.setOnItemSelected((selectView, position, item)
                    -> mGPUFreqExynos.setMinFreq(Objects.requireNonNull(mGPUFreqExynos.getAvailableFreqs()).get(position), getActivity()));

            freqCard.addItem(minFreq);
        }

        if (freqCard.size() > 0) {
            items.add(freqCard);
        }
    }

    private void powerPolicyInit (List<RecyclerViewItem> items){
        CardView powCard = new CardView(getActivity());
        powCard.setTitle(getString(R.string.gpu_power_policy_card));

        String powerPolicyRaw = mGPUFreqExynos.readPowerPolicyRaw();
        SelectView powPol = new SelectView();
        powPol.setTitle(getString(R.string.gpu_power_policy));
        powPol.setSummary(getString(R.string.gpu_power_policy_summary));
        powPol.setItems(mGPUFreqExynos.parsePowerPolicies(powerPolicyRaw));
        powPol.setItem(mGPUFreqExynos.parseCurrentPowerPolicy(powerPolicyRaw));
        powPol.setOnItemSelected((selectView, position, item)
                -> mGPUFreqExynos.setPowerPolicy(item, getActivity()));

        powCard.addItem(powPol);

        if (powCard.size() > 0) {
            items.add(powCard);
        }
    }

    private void governorInit(List<RecyclerViewItem> items) {
        CardView govCard = new CardView(getActivity());
        govCard.setTitle(getString(R.string.gpu_governor));

        if (mGPUFreq != null && mGPUFreq.has2dGovernor()) {
            SelectView governor2d = new SelectView();
            governor2d.setTitle(getString(R.string.gpu_2d_governor));
            governor2d.setSummary(getString(R.string.gpu_2d_governor_summary));
            governor2d.setItems(mGPUFreq.get2dAvailableGovernors());
            governor2d.setItem(mGPUFreq.get2dGovernor());
            governor2d.setOnItemSelected((selectView, position, item)
                    -> mGPUFreq.set2dGovernor(item, getActivity()));

            govCard.addItem(governor2d);
        }

        if (mGPUFreqExynos.hasGovernor()) {
            String governorRaw = mGPUFreqExynos.readGovernorRaw();
            SelectView governor = new SelectView();
            governor.setTitle(getString(R.string.gpu_governor));
            governor.setSummary(getString(R.string.gpu_governor_summary));
            governor.setItems(mGPUFreqExynos.parseAvailableGovernors(governorRaw));
            governor.setItem(mGPUFreqExynos.parseCurrentGovernor(governorRaw));
            governor.setOnItemSelected((selectView, position, item)
                    -> mGPUFreqExynos.setGovernor(item, getActivity()));

            govCard.addItem(governor);

            TitleView tun = new TitleView();
            tun.setText(getString(R.string.gov_tunables));
            govCard.addItem(tun);

            if (mGPUFreqExynos.hasHighspeedClock()) {
                List<String> freqs = new ArrayList<>();
                List<Integer> list = mGPUFreqExynos.getAvailableFreqsSort();
                if(list != null) {
                    int value = 0;
                    int highspeedClock = mGPUFreqExynos.getHighspeedClock();
                    for (int i = 0; i < list.size(); i++) {
                        freqs.add(mGPUFreqExynos.refactor(String.valueOf(list.get(i))));
                        if (list.get(i) == highspeedClock) {
                            value = i;
                        }
                    }

                    SeekBarView seekbar = new SeekBarView();
                    seekbar.setTitle(getString(R.string.tun_highspeed_clock));
                    seekbar.setSummary(getString(R.string.tun_highspeed_clock_summary));
                    seekbar.setUnit(getString(R.string.mhz));
                    seekbar.setItems(freqs);
                    seekbar.setProgress(value);
                    seekbar.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                        @Override
                        public void onStop(SeekBarView seekBarView, int position, String value) {
                            if (mGPUFreqExynos.needRefactor){
                                value = String.valueOf((Integer.parseInt(value) * 1000));
                            }
                            mGPUFreqExynos.setHighspeedClock(value, getActivity());
                        }

                        @Override
                        public void onMove(SeekBarView seekBarView, int position, String value) {
                        }
                    });

                    govCard.addItem(seekbar);
                }
            }

            if (mGPUFreqExynos.hasHighspeedLoad()) {

                SeekBarView seekbar = new SeekBarView();
                seekbar.setTitle(getString(R.string.tun_highspeed_load));
                seekbar.setSummary(getString(R.string.tun_highspeed_load_summary));
                seekbar.setUnit(getString(R.string.percent));
                seekbar.setMax(100);
                seekbar.setMin(1);
                seekbar.setProgress(mGPUFreqExynos.getHighspeedLoad() - 1);
                seekbar.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                    @Override
                    public void onStop(SeekBarView seekBarView, int position, String value) {
                        mGPUFreqExynos.setHighspeedLoad((position + 1), getActivity());
                    }

                    @Override
                    public void onMove(SeekBarView seekBarView, int position, String value) {
                    }
                });

                govCard.addItem(seekbar);
            }

            if (mGPUFreqExynos.hasHighspeedDelay()) {

                SeekBarView seekbar = new SeekBarView();
                seekbar.setTitle(getString(R.string.tun_highspeed_delay));
                seekbar.setSummary(getString(R.string.tun_highspeed_delay_summary));
                seekbar.setUnit(getString(R.string.ms));
                seekbar.setMax(5);
                seekbar.setMin(0);
                seekbar.setProgress(mGPUFreqExynos.getHighspeedDelay());
                seekbar.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                    @Override
                    public void onStop(SeekBarView seekBarView, int position, String value) {
                        mGPUFreqExynos.setHighspeedDelay(position, getActivity());
                    }

                    @Override
                    public void onMove(SeekBarView seekBarView, int position, String value) {
                    }
                });

                govCard.addItem(seekbar);
            }

            if (mGPUFreq != null && mGPUFreq.hasTunables(governor.getValue())) {
                DescriptionView tunables = new DescriptionView();
                tunables.setTitle(getString(R.string.gpu_governor_tunables));
                tunables.setSummary(getString(R.string.governor_tunables_summary));
                tunables.setOnItemClickListener(( item) -> {
                        String gov = mGPUFreq.getGovernor();
                        setForegroundText(gov);
                        mGPUGovernorTunableFragment.setError(getString(R.string.tunables_error, gov));
                        mGPUGovernorTunableFragment.setPath(mGPUFreq.getTunables(gov),
                                ApplyOnBootFragment.GPU);
                        showForeground();
                });

                govCard.addItem(tunables);
            }
        }

        if (govCard.size() > 0) {
            items.add(govCard);
        }
    }

    private void voltageInit(List<RecyclerViewItem> items) {

        List<Integer> freqs = mGPUFreqExynos.getAvailableFreqs();
        List<String> voltages = mGPUFreqExynos.getVoltages();
        List<String> voltagesStock = mGPUFreqExynos.getStockVoltages();

        if (freqs != null && voltages != null && voltagesStock != null
                && freqs.size() == voltages.size()
                && freqs.size() == voltagesStock.size()) {

            CardView voltCard = new CardView(getActivity());
            voltCard.setTitle(getString(R.string.gpu_voltage));

            List<String> progress = new ArrayList<>();
            for (float i = mVoltMinValue; i < (mVoltMaxValue + mVoltStep); i += mVoltStep) {
                String global = String.valueOf(i / mGPUFreqExynos.getVoltageOffset());
                progress.add(global);
            }

            seekbarProfInit(mSeekbarProf, freqs, voltages, voltagesStock, progress);

            voltCard.addItem(mSeekbarProf);

            boolean enableGlobal = AppSettings.getBoolean("gpu_global_volts", true, getActivity());

            SwitchView voltControl = new SwitchView();
            voltControl.setTitle(getString(R.string.cpu_manual_volt));
            voltControl.setSummaryOn(getString(R.string.cpu_manual_volt_summaryOn));
            voltControl.setSummaryOff(getString(R.string.cpu_manual_volt_summaryOff));
            voltControl.setChecked(enableGlobal);
            voltControl.addOnSwitchListener((switchView, isChecked) -> {
                    if (isChecked) {
                        AppSettings.saveBoolean("gpu_global_volts", true, getActivity());
                        AppSettings.saveBoolean("gpu_individual_volts", false, getActivity());
                        reload();
                    } else {
                        AppSettings.saveBoolean("gpu_global_volts", false, getActivity());
                        AppSettings.saveBoolean("gpu_individual_volts", true, getActivity());
                        AppSettings.saveInt("gpu_seekbarPref_value", mDefZeroPosition, getActivity());
                        reload();
                    }
            });

            voltCard.addItem(voltControl);

            if (voltCard.size() > 0) {
                items.add(voltCard);
            }


            TitleView tunables = new TitleView();
            tunables.setText(getString(R.string.gpu_volts));
            items.add(tunables);

            for (int i = 0; i < freqs.size(); i++) {
                SeekBarView seekbar = new SeekBarView();
                seekbarInit(seekbar, freqs.get(i), voltages.get(i), voltagesStock.get(i));
                mVoltages.add(seekbar);
            }
            items.addAll(mVoltages);
        }
    }

    private void seekbarProfInit(SeekBarView seekbar, final List<Integer> freqs, final List<String> voltages,
                                 final List<String> voltagesStock, List<String> progress) {

        boolean enableSeekbar = AppSettings.getBoolean("gpu_global_volts", true, getActivity());
        int global = AppSettings.getInt("gpu_seekbarPref_value", mDefZeroPosition, getActivity());

        int value = progress.isEmpty() ? 0 : Math.max(0, Math.min(global, progress.size() - 1));

        seekbar.setTitle(getString(R.string.cpu_volt_profile));
        seekbar.setSummary(getString(R.string.cpu_volt_profile_summary));
        seekbar.setUnit(getString(R.string.mv));
        seekbar.setItems(progress);
        seekbar.setProgress(value);
        seekbar.setEnabled(enableSeekbar);
        if(!enableSeekbar) seekbar.setAlpha(0.4f);
        else seekbar.setAlpha(1f);
        seekbar.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
            @Override
            public void onStop(SeekBarView seekBarView, int position, String value) {
                for (int i = 0; i < voltages.size(); i++) {
                    String volt = String.valueOf(Utils.strToFloat(voltagesStock.get(i)) + Utils.strToFloat(value));
                    int freq = freqs.get(i);
                    mGPUFreqExynos.setVoltage(freq, volt, getActivity());
                }
                AppSettings.saveInt("gpu_seekbarPref_value", position, getActivity());
                getHandler().postDelayed(() -> reload(), 200);
            }
            @Override
            public void onMove(SeekBarView seekBarView, int position, String value) {
            }
        });
    }

    private void seekbarInit(SeekBarView seekbar, final Integer freq, String voltage,
            String voltageStock) {

        int mOffset = mGPUFreqExynos.getVoltageOffset();
        float mMin = (Utils.strToFloat(voltageStock) - (- mVoltMinValue / 1000)) * mOffset;
        float mMax = ((Utils.strToFloat(voltageStock) + (mVoltMaxValue / 1000)) * mOffset) + mVoltStep;

        List<String> progress = new ArrayList<>();
        for(float i = mMin ; i < mMax; i += mVoltStep){
            String string = String.valueOf(i / mOffset);
            progress.add(string);
        }

        int value = 0;
        for (int i = 0; i < progress.size(); i++) {
            if (Objects.equals(progress.get(i), voltage)){
                value = i;
                break;
            }
        }

        boolean enableSeekbar = AppSettings.getBoolean("gpu_individual_volts", false, getActivity());

        seekbar.setTitle(freq + " " + getString(R.string.mhz));
        seekbar.setSummary(getString(R.string.def) + ": " + voltageStock + " " + getString(R.string.mv));
        seekbar.setUnit(getString(R.string.mv));
        seekbar.setItems(progress);
        seekbar.setProgress(value);
        seekbar.setEnabled(enableSeekbar);
        if(!enableSeekbar) seekbar.setAlpha(0.4f);
        else seekbar.setAlpha(1f);
        seekbar.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {

            @Override
            public void onStop(SeekBarView seekBarView, int position, String value) {
                mGPUFreqExynos.setVoltage(freq, value, getActivity());
            getHandler().postDelayed(() -> reload(), 200);
            }

            @Override
            public void onMove(SeekBarView seekBarView, int position, String value) {
            }
        });
    }

    private void simpleGpuInit(List<RecyclerViewItem> items) {
        List<RecyclerViewItem> simpleGpu = new ArrayList<>();
        TitleView title = new TitleView();
        title.setText(getString(R.string.simple_gpu_algorithm));

        if (SimpleGPU.hasSimpleGpuEnable()) {
            SwitchView enable = new SwitchView();
            enable.setTitle(getString(R.string.simple_gpu_algorithm));
            enable.setSummary(getString(R.string.simple_gpu_algorithm_summary));
            enable.setChecked(SimpleGPU.isSimpleGpuEnabled());
            enable.addOnSwitchListener((switchView, isChecked)
                    -> SimpleGPU.enableSimpleGpu(isChecked, getActivity()));

            simpleGpu.add(enable);
        }

        if (SimpleGPU.hasSimpleGpuLaziness()) {
            SeekBarView laziness = new SeekBarView();
            laziness.setTitle(getString(R.string.laziness));
            laziness.setSummary(getString(R.string.laziness_summary));
            laziness.setMax(10);
            laziness.setProgress(SimpleGPU.getSimpleGpuLaziness());
            laziness.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                @Override
                public void onMove(SeekBarView seekBarView, int position, String value) {
                }

                @Override
                public void onStop(SeekBarView seekBarView, int position, String value) {
                    SimpleGPU.setSimpleGpuLaziness(position, getActivity());
                }
            });

            simpleGpu.add(laziness);
        }

        if (SimpleGPU.hasSimpleGpuRampThreshold()) {
            SeekBarView rampThreshold = new SeekBarView();
            rampThreshold.setTitle(getString(R.string.ramp_thresold));
            rampThreshold.setSummary(getString(R.string.ramp_thresold_summary));
            rampThreshold.setMax(10);
            rampThreshold.setProgress(SimpleGPU.getSimpleGpuRampThreshold());
            rampThreshold.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                @Override
                public void onMove(SeekBarView seekBarView, int position, String value) {
                }

                @Override
                public void onStop(SeekBarView seekBarView, int position, String value) {
                    SimpleGPU.setSimpleGpuRampThreshold(position, getActivity());
                }
            });

            simpleGpu.add(rampThreshold);
        }

        if (simpleGpu.size() > 0) {
            items.add(title);
            items.addAll(simpleGpu);
        }
    }

    private void adrenoIdlerInit(List<RecyclerViewItem> items) {
        List<RecyclerViewItem> adrenoIdler = new ArrayList<>();
        TitleView title = new TitleView();
        title.setText(getString(R.string.adreno_idler));

        if (AdrenoIdler.hasAdrenoIdlerEnable()) {
            SwitchView enable = new SwitchView();
            enable.setTitle(getString(R.string.adreno_idler));
            enable.setSummary(getString(R.string.adreno_idler_summary));
            enable.setChecked(AdrenoIdler.isAdrenoIdlerEnabled());
            enable.addOnSwitchListener((switchView, isChecked)
                    -> AdrenoIdler.enableAdrenoIdler(isChecked, getActivity()));

            adrenoIdler.add(enable);
        }

        if (AdrenoIdler.hasAdrenoIdlerDownDiff()) {
            SeekBarView downDiff = new SeekBarView();
            downDiff.setTitle(getString(R.string.down_differential));
            downDiff.setSummary(getString(R.string.down_differential_summary));
            downDiff.setMax(99);
            downDiff.setProgress(AdrenoIdler.getAdrenoIdlerDownDiff());
            downDiff.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                @Override
                public void onMove(SeekBarView seekBarView, int position, String value) {
                }

                @Override
                public void onStop(SeekBarView seekBarView, int position, String value) {
                    AdrenoIdler.setAdrenoIdlerDownDiff(position, getActivity());
                }
            });

            adrenoIdler.add(downDiff);
        }

        if (AdrenoIdler.hasAdrenoIdlerIdleWait()) {
            SeekBarView idleWait = new SeekBarView();
            idleWait.setTitle(getString(R.string.idle_wait));
            idleWait.setSummary(getString(R.string.idle_wait_summary));
            idleWait.setMax(99);
            idleWait.setProgress(AdrenoIdler.getAdrenoIdlerIdleWait());
            idleWait.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                @Override
                public void onMove(SeekBarView seekBarView, int position, String value) {
                }

                @Override
                public void onStop(SeekBarView seekBarView, int position, String value) {
                    AdrenoIdler.setAdrenoIdlerIdleWait(position, getActivity());
                }
            });

            adrenoIdler.add(idleWait);
        }

        if (AdrenoIdler.hasAdrenoIdlerIdleWorkload()) {
            SeekBarView idleWorkload = new SeekBarView();
            idleWorkload.setTitle(getString(R.string.workload));
            idleWorkload.setSummary(getString(R.string.workload_summary));
            idleWorkload.setMax(10);
            idleWorkload.setMin(1);
            idleWorkload.setProgress(AdrenoIdler.getAdrenoIdlerIdleWorkload() - 1);
            idleWorkload.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                @Override
                public void onMove(SeekBarView seekBarView, int position, String value) {
                }

                @Override
                public void onStop(SeekBarView seekBarView, int position, String value) {
                    AdrenoIdler.setAdrenoIdlerIdleWorkload(position + 1, getActivity());
                }
            });

            adrenoIdler.add(idleWorkload);
        }

        if (adrenoIdler.size() > 0) {
            items.add(title);
            items.addAll(adrenoIdler);
        }
    }

    private void reload() {
        List<Integer> freqs = mGPUFreqExynos.getAvailableFreqs();
        List<String> voltages = mGPUFreqExynos.getVoltages();
        List<String> voltagesStock = mGPUFreqExynos.getStockVoltages();

        if (freqs != null && voltages != null && voltagesStock != null) {
            int count = Math.min(mVoltages.size(),
                    Math.min(freqs.size(), Math.min(voltages.size(), voltagesStock.size())));
            for (int i = 0; i < count; i++) {
                seekbarInit(mVoltages.get(i), freqs.get(i), voltages.get(i), voltagesStock.get(i));
            }

            List<String> progress = new ArrayList<>();
            for (float i = mVoltMinValue; i < (mVoltMaxValue + mVoltStep); i += mVoltStep) {
                String global = String.valueOf(i / mGPUFreqExynos.getVoltageOffset());
                progress.add(global);
            }
            seekbarProfInit(mSeekbarProf, freqs, voltages, voltagesStock, progress);
        }
    }

    @Override
    protected void refreshThread() {
        super.refreshThread();
        if (mGPUFreqExynos == null) return;

        if (mGPUFreq != null && m2dCurFreq != null) {
            m2dFreqVal = mGPUFreq.get2dCurFreq();
        }
        if (mCurFreq != null) {
            mGpuBusyVal = (mGPUFreq != null && mGPUFreq.hasBusy()) ? mGPUFreq.getBusy() : -1;
            int[] stats = mGPUFreqExynos.readLiveStats();
            mGpuFreqVal = stats[0];
            mGpuMaxFreqVal = stats[1];
            mGpuUsageVal = stats[2];
        }
    }

    @Override
    protected void refresh() {
        super.refresh();
        if (mGPUFreqExynos == null) return;

        if (m2dCurFreq != null) {
            if (m2dFreqVal != mLast2dFreqVal) {
                mLast2dFreqVal = m2dFreqVal;
                m2dCurFreq.setText((m2dFreqVal / 1000000) + mMhzUnit);
            }
            float per = m2dMaxFreqVal > 0 ? (float) m2dFreqVal / m2dMaxFreqVal * 100f : 0f;
            m2dCurFreq.addPercentage(Math.round(per > 100 ? 100 : per < 0 ? 0 : per));
        }

        if (mCurFreq != null) {
            int load = mGpuBusyVal;
            if (load >= 0) {
                load = load > 100 ? 100 : load;
            }

            if (mGpuFreqVal != mLastGpuFreqVal) {
                mLastGpuFreqVal = mGpuFreqVal;
                mCurFreq.setText(mGpuFreqVal / mGPUFreqExynos.getCurFreqOffset() + mMhzUnit);
            }
            float per = mGpuMaxFreqVal > 0 ? (float) mGpuFreqVal / mGpuMaxFreqVal * 100f : 0f;
            mCurFreq.addPercentage(load >= 0 ? load : Math.round(per > 100 ? 100 : per < 0 ? 0 : per));
        }

        if (mCurFreq != null && mUsage != null) {
            if (mGpuUsageVal != mLastGpuUsageVal) {
                mLastGpuUsageVal = mGpuUsageVal;
                mUsage.setText(mGpuUsageVal + mPercentUnit);
            }
            int per = Math.max(0, Math.min(100, mGpuUsageVal));
            mUsage.addPercentage(per);
        }
    }

    @Override
    protected boolean hasPeriodicRefresh() {
        return true;
    }
}
