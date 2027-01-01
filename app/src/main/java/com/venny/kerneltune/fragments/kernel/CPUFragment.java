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

import android.text.InputType;
import android.util.SparseArray;
import android.util.SparseIntArray;

import com.venny.kerneltune.R;
import com.venny.kerneltune.fragments.ApplyOnBootFragment;
import com.venny.kerneltune.fragments.BaseFragment;
import com.venny.kerneltune.fragments.recyclerview.RecyclerViewFragment;
import com.venny.kerneltune.utils.Device;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.ViewUtils;
import com.venny.kerneltune.utils.kernel.cpu.CPUBoost;
import com.venny.kerneltune.utils.kernel.cpu.CPUFreq;
import com.venny.kerneltune.utils.kernel.cpu.Misc;
import com.venny.kerneltune.views.dialog.Dialog;
import com.venny.kerneltune.views.recyclerview.CardView;
import com.venny.kerneltune.views.recyclerview.DescriptionView;
import com.venny.kerneltune.views.recyclerview.GenericSelectView2;
import com.venny.kerneltune.views.recyclerview.RecyclerViewItem;
import com.venny.kerneltune.views.recyclerview.SeekBarView;
import com.venny.kerneltune.views.recyclerview.SelectView;
import com.venny.kerneltune.views.recyclerview.SwitchView;
import com.venny.kerneltune.views.recyclerview.XYGraphView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Created by willi on 01.05.16.
 */
public class CPUFragment extends RecyclerViewFragment {

    private CPUFreq mCPUFreq;
    private CPUBoost mCPUBoost;

    private XYGraphView mCPUUsageBig;
    private SelectView mCPUMaxBig;
    private SelectView mCPUMinBig;
    private SelectView mCPUMaxScreenOffBig;
    private SelectView mCPUGovernorBig;

    private XYGraphView mCPUUsageMid;
    private SelectView mCPUMaxMid;
    private SelectView mCPUMinMid;
    private SelectView mCPUMaxScreenOffMid;
    private SelectView mCPUGovernorMid;

    private XYGraphView mCPUUsageLITTLE;
    private SelectView mCPUMaxLITTLE;
    private SelectView mCPUMinLITTLE;
    private SelectView mCPUMaxScreenOffLITTLE;
    private SelectView mCPUGovernorLITTLE;

    private final SparseArray<SwitchView> mCoresBig = new SparseArray<>();
    private final SparseArray<SwitchView> mCoresMid = new SparseArray<>();
    private final SparseArray<SwitchView> mCoresLITTLE = new SparseArray<>();
    private final SparseIntArray mLastCoreFreqs = new SparseIntArray();
    private String mMhzUnit;
    private String mOfflineText;

    private PathReaderFragment mGovernorTunableFragment;
    private Dialog mGovernorTunableErrorDialog;

    private final List<GenericSelectView2> mInput = new ArrayList<>();

    @Override
    protected BaseFragment getForegroundFragment() {
        return mGovernorTunableFragment = new PathReaderFragment();
    }

    @Override
    protected void init() {
        super.init();

        mCPUFreq = CPUFreq.getInstance(getActivity());
        mMhzUnit = getString(R.string.mhz);
        mOfflineText = getString(R.string.offline);
        addViewPagerFragment(ApplyOnBootFragment.newInstance(this));

        if (mGovernorTunableErrorDialog != null) {
            mGovernorTunableErrorDialog.show();
        }
    }

    @Override
    protected void addItems(List<RecyclerViewItem> items) {
        mCPUBoost = CPUBoost.getInstance();
        mInput.clear();
        mLastCoreFreqs.clear();
        mLastGraphPctBig = -1;
        mLastGraphPctMid = -1;
        mLastGraphPctLITTLE = -1;
        mLastCPUMaxFreqBig = 0;
        mLastCPUMinFreqBig = 0;
        mLastCPUMaxScreenOffFreqBig = 0;
        mLastCPUGovernorStrBig = null;
        mLastCPUMaxFreqMid = 0;
        mLastCPUMinFreqMid = 0;
        mLastCPUMaxScreenOffFreqMid = 0;
        mLastCPUGovernorStrMid = null;
        mLastCPUMaxFreqLITTLE = 0;
        mLastCPUMinFreqLITTLE = 0;
        mLastCPUMaxScreenOffFreqLITTLE = 0;
        mLastCPUGovernorStrLITTLE = null;

        CardView infoCard = new CardView(getActivity());
        infoCard.setExpandable(false);
        infoCard.setFullSpan(true);
        DescriptionView info = new DescriptionView();
        info.setTitle(getString(mCPUFreq.getCpuCount() > 1 ?
                R.string.cores : R.string.cores_singular, mCPUFreq.getCpuCount()));
        info.setSummary(Device.getBoard().toUpperCase());
        infoCard.addItem(info);
        items.add(infoCard);

        freqInit(items);
        if (mCPUBoost.supported()) {
            cpuBoostInit(items);
        }
        if (Misc.hasCpuFingerprintBoost()) {
            cpuFingerprintBoostInit(items);
        }
        if (Misc.hasMcPowerSaving()) {
            mcPowerSavingInit(items);
        }
        if (Misc.hasPowerSavingWq()) {
            powerSavingWqInit(items);
        }
        if (Misc.hasCFSScheduler()) {
            cfsSchedulerInit(items);
        }
        if (Misc.hasCpuQuiet()) {
            cpuQuietInit(items);
        }
        if (Misc.hasCpuTouchBoost()) {
            cpuTouchBoostInit(items);
        }
    }

    private void freqInit(List<RecyclerViewItem> items) {
        mCPUUsageBig = new XYGraphView();
        if (mCPUFreq.isBigLITTLE()) {
            mCPUUsageBig.setTitle(getString(R.string.cpu_usage_string, getString(R.string.cluster_big)));
        } else {
            mCPUUsageBig.setTitle(getString(R.string.cpu_usage));
        }

        items.add(mCPUUsageBig);

        CardView bigCoresCard = new CardView(getActivity());
        if (mCPUFreq.isBigLITTLE()) {
            bigCoresCard.setTitle(getString(R.string.cores_string, getString(R.string.cluster_big)));
        }

        final List<Integer> bigCores = mCPUFreq.getBigCpuRange();

        mCoresBig.clear();
        for (final int core : bigCores) {
            SwitchView coreSwitch = new SwitchView();
            coreSwitch.setSummary(getString(R.string.core, core + 1));

            mCoresBig.put(core, coreSwitch);
            bigCoresCard.addItem(coreSwitch);
        }

        CardView bigFrequenciesCard = new CardView(getActivity());
        if (mCPUFreq.isBigLITTLE()) {
            bigFrequenciesCard.setTitle(getString(R.string.frequencies_string, getString(R.string.cluster_big)));
        }

        final List<String> bigAdjustedFreqs = mCPUFreq.getAdjustedFreq(getActivity());
        final List<Integer> bigFreqs = mCPUFreq.getFreqs();

        mCPUMaxBig = new SelectView();
        mCPUMaxBig.setTitle(getString(R.string.cpu_max_freq));
        mCPUMaxBig.setSummary(getString(R.string.cpu_max_freq_summary));
        mCPUMaxBig.setItems(bigAdjustedFreqs);
        mCPUMaxBig.setOnItemSelected((selectView, position, item)
                -> mCPUFreq.setMaxFreq(bigFreqs.get(position), bigCores.get(0),
                bigCores.get(bigCores.size() - 1), getActivity()));
        bigFrequenciesCard.addItem(mCPUMaxBig);

        mCPUMinBig = new SelectView();
        mCPUMinBig.setTitle(getString(R.string.cpu_min_freq));
        mCPUMinBig.setSummary(getString(R.string.cpu_min_freq_summary));
        mCPUMinBig.setItems(bigAdjustedFreqs);
        mCPUMinBig.setOnItemSelected((selectView, position, item)
                -> mCPUFreq.setMinFreq(bigFreqs.get(position), bigCores.get(0),
                bigCores.get(bigCores.size() - 1), getActivity()));
        bigFrequenciesCard.addItem(mCPUMinBig);

        if(mCPUFreq.hasBigAllCoresMaxFreq()) {
            SwitchView bigAll = new SwitchView();
            bigAll.setTitle(getString(R.string.big_cores_max_title));
            bigAll.setSummary(getString(R.string.big_cores_max_summary));
            bigAll.setChecked(mCPUFreq.isBigAllCoresMaxFreq());
            bigAll.addOnSwitchListener((switchView, isChecked) -> {
                if (!isChecked) {
                    mCPUFreq.setMaxFreq(2288000, bigCores.get(0),
                            bigCores.get(bigCores.size() - 1), getActivity());
                }
                mCPUFreq.enableBigAllCoresMaxFreq(isChecked, getActivity());
            });
            bigFrequenciesCard.addItem(bigAll);
        }


        if (mCPUFreq.hasMaxScreenOffFreq()) {
            mCPUMaxScreenOffBig = new SelectView();
            mCPUMaxScreenOffBig.setTitle(getString(R.string.cpu_max_screen_off_freq));
            mCPUMaxScreenOffBig.setSummary(getString(R.string.cpu_max_screen_off_freq_summary));
            mCPUMaxScreenOffBig.setItems(bigAdjustedFreqs);
            mCPUMaxScreenOffBig.setOnItemSelected((selectView, position, item)
                    -> mCPUFreq.setMaxScreenOffFreq(bigFreqs.get(position), bigCores.get(0),
                    bigCores.get(bigCores.size() - 1), getActivity()));
            bigFrequenciesCard.addItem(mCPUMaxScreenOffBig);
        }

        CardView bigGovernorsCard = new CardView(getActivity());
        if (mCPUFreq.isBigLITTLE()) {
            bigGovernorsCard.setTitle(getString(R.string.governors_string, getString(R.string.cluster_big)));
        }

        mCPUGovernorBig = new SelectView();
        mCPUGovernorBig.setTitle(getString(R.string.cpu_governor));
        mCPUGovernorBig.setSummary(getString(R.string.cpu_governor_summary));
        mCPUGovernorBig.setItems(mCPUFreq.getGovernors());
        mCPUGovernorBig.setOnItemSelected((selectView, position, item)
                -> mCPUFreq.setGovernor(item, bigCores.get(0), bigCores.get(bigCores.size() - 1),
                getActivity()));
        bigGovernorsCard.addItem(mCPUGovernorBig);

        DescriptionView governorTunablesBig = new DescriptionView();
        governorTunablesBig.setTitle(getString(R.string.cpu_governor_tunables));
        governorTunablesBig.setSummary(getString(R.string.governor_tunables_summary));
        governorTunablesBig.setOnItemClickListener(item
                -> showGovernorTunables(bigCores.get(0), bigCores.get(bigCores.size() - 1)));
        bigGovernorsCard.addItem(governorTunablesBig);

        items.add(bigCoresCard);
        items.add(bigFrequenciesCard);
        items.add(bigGovernorsCard);

        if (mCPUFreq.isBigLITTLE()) {
            if (mCPUFreq.hasMidCpu()) {
                mCPUUsageMid = new XYGraphView();
                mCPUUsageMid.setTitle(getString(R.string.cpu_usage_string, getString(R.string.cluster_middle)));

                items.add(mCPUUsageMid);

                CardView MidCoresCard = new CardView(getActivity());
                MidCoresCard.setTitle(getString(R.string.cores_string, getString(R.string.cluster_middle)));

                final List<Integer> MidCores = mCPUFreq.getMidCpuRange();

                mCoresMid.clear();
                for (final int core : MidCores) {
                    SwitchView coreSwitch = new SwitchView();
                    coreSwitch.setSummary(getString(R.string.core, core + 1));

                    mCoresMid.put(core, coreSwitch);
                    MidCoresCard.addItem(coreSwitch);
                }

                CardView MidFrequenciesCard = new CardView(getActivity());
                MidFrequenciesCard.setTitle(getString(R.string.frequencies_string, getString(R.string.cluster_middle)));

                final int midCpu = mCPUFreq.getMidCpu();
                final List<String> midAdjustedFreqs = mCPUFreq.getAdjustedFreq(midCpu, getActivity());
                final List<Integer> midFreqs = mCPUFreq.getFreqs(midCpu);

                mCPUMaxMid = new SelectView();
                mCPUMaxMid.setTitle(getString(R.string.cpu_max_freq));
                mCPUMaxMid.setSummary(getString(R.string.cpu_max_freq_summary));
                mCPUMaxMid.setItems(midAdjustedFreqs);
                mCPUMaxMid.setOnItemSelected((selectView, position, item)
                        -> mCPUFreq.setMaxFreq(midFreqs.get(position),
                        MidCores.get(0), MidCores.get(MidCores.size() - 1), getActivity()));
                MidFrequenciesCard.addItem(mCPUMaxMid);

                mCPUMinMid = new SelectView();
                mCPUMinMid.setTitle(getString(R.string.cpu_min_freq));
                mCPUMinMid.setSummary(getString(R.string.cpu_min_freq_summary));
                mCPUMinMid.setItems(midAdjustedFreqs);
                mCPUMinMid.setOnItemSelected((selectView, position, item)
                        -> mCPUFreq.setMinFreq(midFreqs.get(position),
                        MidCores.get(0), MidCores.get(MidCores.size() - 1), getActivity()));
                MidFrequenciesCard.addItem(mCPUMinMid);

                if (mCPUFreq.hasMaxScreenOffFreq(midCpu)) {
                    mCPUMaxScreenOffMid = new SelectView();
                    mCPUMaxScreenOffMid.setTitle(getString(R.string.cpu_max_screen_off_freq));
                    mCPUMaxScreenOffMid.setSummary(getString(R.string.cpu_max_screen_off_freq_summary));
                    mCPUMaxScreenOffMid.setItems(midAdjustedFreqs);
                    mCPUMaxScreenOffMid.setOnItemSelected((selectView, position, item)
                            -> mCPUFreq.setMaxScreenOffFreq(midFreqs.get(position),
                            MidCores.get(0), MidCores.get(MidCores.size() - 1), getActivity()));
                    MidFrequenciesCard.addItem(mCPUMaxScreenOffMid);
                }

                CardView MidGovernorsCard = new CardView(getActivity());
                MidGovernorsCard.setTitle(getString(R.string.governors_string, getString(R.string.cluster_middle)));

                mCPUGovernorMid = new SelectView();
                mCPUGovernorMid.setTitle(getString(R.string.cpu_governor));
                mCPUGovernorMid.setSummary(getString(R.string.cpu_governor_summary));
                mCPUGovernorMid.setItems(mCPUFreq.getGovernors());
                mCPUGovernorMid.setOnItemSelected((selectView, position, item)
                        -> mCPUFreq.setGovernor(item, MidCores.get(0), MidCores.get(MidCores.size() - 1),
                        getActivity()));
                MidGovernorsCard.addItem(mCPUGovernorMid);

                DescriptionView governorTunablesMid = new DescriptionView();
                governorTunablesMid.setTitle(getString(R.string.cpu_governor_tunables));
                governorTunablesMid.setSummary(getString(R.string.governor_tunables_summary));
                governorTunablesMid.setOnItemClickListener(item
                        -> showGovernorTunables(MidCores.get(0), MidCores.get(MidCores.size() - 1)));
                MidGovernorsCard.addItem(governorTunablesMid);

                items.add(MidCoresCard);
                items.add(MidFrequenciesCard);
                items.add(MidGovernorsCard);
            }

            mCPUUsageLITTLE = new XYGraphView();
            mCPUUsageLITTLE.setTitle(getString(R.string.cpu_usage_string, getString(R.string.cluster_little)));

            items.add(mCPUUsageLITTLE);

            CardView LITTLECoresCard = new CardView(getActivity());
            LITTLECoresCard.setTitle(getString(R.string.cores_string, getString(R.string.cluster_little)));

            final List<Integer> LITTLECores = mCPUFreq.getLITTLECpuRange();

            mCoresLITTLE.clear();
            for (final int core : LITTLECores) {
                SwitchView coreSwitch = new SwitchView();
                coreSwitch.setSummary(getString(R.string.core, core + 1));

                mCoresLITTLE.put(core, coreSwitch);
                LITTLECoresCard.addItem(coreSwitch);
            }

            CardView LITTLEFrequenciesCard = new CardView(getActivity());
            LITTLEFrequenciesCard.setTitle(getString(R.string.frequencies_string, getString(R.string.cluster_little)));

            final int littleCpu = mCPUFreq.getLITTLECpu();
            final List<String> littleAdjustedFreqs = mCPUFreq.getAdjustedFreq(littleCpu, getActivity());
            final List<Integer> littleFreqs = mCPUFreq.getFreqs(littleCpu);

            mCPUMaxLITTLE = new SelectView();
            mCPUMaxLITTLE.setTitle(getString(R.string.cpu_max_freq));
            mCPUMaxLITTLE.setSummary(getString(R.string.cpu_max_freq_summary));
            mCPUMaxLITTLE.setItems(littleAdjustedFreqs);
            mCPUMaxLITTLE.setOnItemSelected((selectView, position, item)
                    -> mCPUFreq.setMaxFreq(littleFreqs.get(position),
                    LITTLECores.get(0), LITTLECores.get(LITTLECores.size() - 1), getActivity()));
            LITTLEFrequenciesCard.addItem(mCPUMaxLITTLE);

            mCPUMinLITTLE = new SelectView();
            mCPUMinLITTLE.setTitle(getString(R.string.cpu_min_freq));
            mCPUMinLITTLE.setSummary(getString(R.string.cpu_min_freq_summary));
            mCPUMinLITTLE.setItems(littleAdjustedFreqs);
            mCPUMinLITTLE.setOnItemSelected((selectView, position, item)
                    -> mCPUFreq.setMinFreq(littleFreqs.get(position),
                    LITTLECores.get(0), LITTLECores.get(LITTLECores.size() - 1), getActivity()));
            LITTLEFrequenciesCard.addItem(mCPUMinLITTLE);

            if (mCPUFreq.hasMaxScreenOffFreq(littleCpu)) {
                mCPUMaxScreenOffLITTLE = new SelectView();
                mCPUMaxScreenOffLITTLE.setTitle(getString(R.string.cpu_max_screen_off_freq));
                mCPUMaxScreenOffLITTLE.setSummary(getString(R.string.cpu_max_screen_off_freq_summary));
                mCPUMaxScreenOffLITTLE.setItems(littleAdjustedFreqs);
                mCPUMaxScreenOffLITTLE.setOnItemSelected((selectView, position, item)
                        -> mCPUFreq.setMaxScreenOffFreq(littleFreqs.get(position),
                        LITTLECores.get(0), LITTLECores.get(LITTLECores.size() - 1), getActivity()));
                LITTLEFrequenciesCard.addItem(mCPUMaxScreenOffLITTLE);
            }

            CardView LITTLEGovernorsCard = new CardView(getActivity());
            LITTLEGovernorsCard.setTitle(getString(R.string.governors_string, getString(R.string.cluster_little)));

            mCPUGovernorLITTLE = new SelectView();
            mCPUGovernorLITTLE.setTitle(getString(R.string.cpu_governor));
            mCPUGovernorLITTLE.setSummary(getString(R.string.cpu_governor_summary));
            mCPUGovernorLITTLE.setItems(mCPUFreq.getGovernors());
            mCPUGovernorLITTLE.setOnItemSelected((selectView, position, item)
                    -> mCPUFreq.setGovernor(item, LITTLECores.get(0), LITTLECores.get(LITTLECores.size() - 1),
                    getActivity()));
            LITTLEGovernorsCard.addItem(mCPUGovernorLITTLE);

            DescriptionView governorTunablesLITTLE = new DescriptionView();
            governorTunablesLITTLE.setTitle(getString(R.string.cpu_governor_tunables));
            governorTunablesLITTLE.setSummary(getString(R.string.governor_tunables_summary));
            governorTunablesLITTLE.setOnItemClickListener(item
                    -> showGovernorTunables(LITTLECores.get(0), LITTLECores.get(LITTLECores.size() - 1)));
            LITTLEGovernorsCard.addItem(governorTunablesLITTLE);

            items.add(LITTLECoresCard);
            items.add(LITTLEFrequenciesCard);
            items.add(LITTLEGovernorsCard);
        }
    }

    private void showGovernorTunables(int min, int max) {
        boolean offline = mCPUFreq.isOffline(min);
        if (offline) {
            mCPUFreq.onlineCpu(min, true, false, null);
        }
        String governor = mCPUFreq.getGovernor(min, false);
        if (governor.isEmpty()) {
            mGovernorTunableErrorDialog = ViewUtils.dialogBuilder(getString(R.string.cpu_governor_tunables_read_error),
                    null,
                    (dialog, which) -> {
                    },
                    dialog -> mGovernorTunableErrorDialog = null, getActivity());
            mGovernorTunableErrorDialog.show();
        } else {
            setForegroundText(governor);
            mGovernorTunableFragment.setError(getString(R.string.tunables_error, governor));
            mGovernorTunableFragment.setPath(mCPUFreq.getGovernorTunablesPath(min, governor), min, max,
                    ApplyOnBootFragment.CPU);
            showForeground();
        }
        if (offline) {
            mCPUFreq.onlineCpu(min, false, false, null);
        }
    }

    private void mcPowerSavingInit(List<RecyclerViewItem> items) {
        SelectView mcPowerSaving = new SelectView();
        mcPowerSaving.setTitle(getString(R.string.mc_power_saving));
        mcPowerSaving.setSummary(getString(R.string.mc_power_saving_summary));
        mcPowerSaving.setItems(Arrays.asList(getResources().getStringArray(R.array.mc_power_saving_items)));
        mcPowerSaving.setItem(Misc.getCurMcPowerSaving());
        mcPowerSaving.setOnItemSelected((selectView, position, item)
                -> Misc.setMcPowerSaving(position, getActivity()));

        items.add(mcPowerSaving);
    }

    private void powerSavingWqInit(List<RecyclerViewItem> items) {
        SwitchView powerSavingWq = new SwitchView();
        powerSavingWq.setSummary(getString(R.string.power_saving_wq));
        powerSavingWq.setChecked(Misc.isPowerSavingWqEnabled());
        powerSavingWq.addOnSwitchListener((switchView, isChecked)
                -> Misc.enablePowerSavingWq(isChecked, getActivity()));

        items.add(powerSavingWq);
    }

    private void cpuFingerprintBoostInit(List<RecyclerViewItem> items) {
        CardView fpbCard= new CardView(getActivity());
        fpbCard.setTitle(getString(R.string.fingerprint_boost));

        DescriptionView fpbDesc = new DescriptionView();
        fpbDesc.setSummary(getString(R.string.fingerprint_boost_summary));
        fpbCard.addItem(fpbDesc);

        SwitchView fp = new SwitchView();
        fp.setTitle(getString(R.string.fingerprint_boost));
        fp.setSummaryOn(getString(R.string.enabled));
        fp.setSummaryOff(getString(R.string.disabled));
        fp.setChecked(Misc.isCpuFingerprintBoostEnabled());
        fp.addOnSwitchListener((switchView, isChecked)
                -> Misc.enableCpuFingerprintBoost(isChecked, getActivity()));

        fpbCard.addItem(fp);
        items.add(fpbCard);
    }

    private void cfsSchedulerInit(List<RecyclerViewItem> items) {
        SelectView cfsScheduler = new SelectView();
        cfsScheduler.setTitle(getString(R.string.cfs_scheduler_policy));
        cfsScheduler.setSummary(getString(R.string.cfs_scheduler_policy_summary));
        cfsScheduler.setItems(Misc.getAvailableCFSSchedulers());
        cfsScheduler.setItem(Misc.getCurrentCFSScheduler());
        cfsScheduler.setOnItemSelected((selectView, position, item)
                -> Misc.setCFSScheduler(item, getActivity()));

        items.add(cfsScheduler);
    }

    private void cpuQuietInit(List<RecyclerViewItem> items) {
        List<RecyclerViewItem> views = new ArrayList<>();
        CardView cpuQuietCard = new CardView(getActivity());
        cpuQuietCard.setTitle(getString(R.string.cpu_quiet));

        if (Misc.hasCpuQuietEnable()) {
            SwitchView cpuQuietEnable = new SwitchView();
            cpuQuietEnable.setSummary(getString(R.string.cpu_quiet));
            cpuQuietEnable.setChecked(Misc.isCpuQuietEnabled());
            cpuQuietEnable.addOnSwitchListener((switchView, isChecked)
                    -> Misc.enableCpuQuiet(isChecked, getActivity()));

            views.add(cpuQuietEnable);
        }

        if (Misc.hasCpuQuietGovernors()) {
            SelectView cpuQuietGovernors = new SelectView();
            cpuQuietGovernors.setSummary(getString(R.string.cpu_quiet_governor));
            cpuQuietGovernors.setItems(Misc.getCpuQuietAvailableGovernors());
            cpuQuietGovernors.setItem(Misc.getCpuQuietCurGovernor());
            cpuQuietGovernors.setOnItemSelected((selectView, position, item)
                    -> Misc.setCpuQuietGovernor(item, getActivity()));

            views.add(cpuQuietGovernors);
        }

        if (views.size() > 0) {
            DescriptionView descriptionView = new DescriptionView();
            descriptionView.setSummary(getString(R.string.cpu_quiet_summary));
            cpuQuietCard.addItem(descriptionView);

            for (RecyclerViewItem item : views) {
                cpuQuietCard.addItem(item);
            }
            items.add(cpuQuietCard);
        }
    }

    private void cpuBoostInit(List<RecyclerViewItem> items) {
        CardView cpuBoostCard = new CardView(getActivity());
        cpuBoostCard.setTitle(getString(R.string.ib_enabled));

        DescriptionView cpuBoostDesc = new DescriptionView();
        cpuBoostDesc.setSummary(getString(R.string.ib_summary));
        cpuBoostCard.addItem(cpuBoostDesc);

        if (mCPUBoost.hasEnable()) {
            SwitchView enable = new SwitchView();
            enable.setTitle(getString(R.string.ib_enabled));
            enable.setSummaryOn(getString(R.string.cpu_boost_summary_on));
            enable.setSummaryOff(getString(R.string.cpu_boost_summary_off));
            enable.setChecked(mCPUBoost.isEnabled());
            enable.addOnSwitchListener((switchView, isChecked)
                    -> mCPUBoost.enableCpuBoost(isChecked, getActivity()));

            cpuBoostCard.addItem(enable);
        }

        if (mCPUBoost.hasCpuBoostExynosInputMs()) {
            GenericSelectView2 ms = new GenericSelectView2();
            ms.setTitle(getString(R.string.ib_duration_ms));
            ms.setValue(mCPUBoost.getCpuBootExynosInputMs() + " ms");
            ms.setValueRaw(ms.getValue().replace(" ms", ""));
            ms.setInputType(InputType.TYPE_CLASS_NUMBER);
            ms.setOnGenericValueListener((genericSelectView, value) -> {
                mCPUBoost.setCpuBoostExynosInputMs(Utils.strToInt(value), getActivity());
                genericSelectView.setValue(value + " ms");
            });

            cpuBoostCard.addItem(ms);
        }

        if (mCPUBoost.hasCpuBoostExynosInputFreq()) {
            List<String> freqs = mCPUBoost.getCpuBootExynosInputFreq();
            final String[] littleFreq = {freqs.get(0)};
            final String[] bigFreq = {freqs.get(1)};

            GenericSelectView2 little = new GenericSelectView2();
            little.setTitle(getString(R.string.ib_freq_little));
            little.setValue(littleFreq[0] + " Hz");
            little.setValueRaw(little.getValue().replace(" Hz", ""));
            little.setInputType(InputType.TYPE_CLASS_NUMBER);
            little.setOnGenericValueListener((genericSelectView, value) -> {
                mCPUBoost.setCpuBoostExynosInputFreq(value, bigFreq[0], getActivity());
                genericSelectView.setValue(value + " Hz");
                littleFreq[0] = value;
            });

            cpuBoostCard.addItem(little);

            GenericSelectView2 big = new GenericSelectView2();
            big.setTitle(getString(R.string.ib_freq_big));
            big.setValue(bigFreq[0] + " Hz");
            big.setValueRaw(big.getValue().replace(" Hz", ""));
            big.setInputType(InputType.TYPE_CLASS_NUMBER);
            big.setOnGenericValueListener((genericSelectView, value) -> {
                mCPUBoost.setCpuBoostExynosInputFreq(littleFreq[0], value, getActivity());
                genericSelectView.setValue(value + " Hz");
                bigFreq[0] = value;
            });

            cpuBoostCard.addItem(big);
        }

        if (mCPUBoost.hasCpuBoostDebugMask()) {
            SwitchView debugMask = new SwitchView();
            debugMask.setTitle(getString(R.string.debug_mask));
            debugMask.setSummary(getString(R.string.debug_mask_summary));
            debugMask.setChecked(mCPUBoost.isCpuBoostDebugMaskEnabled());
            debugMask.addOnSwitchListener((switchView, isChecked)
                    -> mCPUBoost.enableCpuBoostDebugMask(isChecked, getActivity()));

            cpuBoostCard.addItem(debugMask);
        }

        if (mCPUBoost.hasCpuBoostMs()) {
            SeekBarView ms = new SeekBarView();
            ms.setTitle(getString(R.string.interval));
            ms.setSummary(getString(R.string.interval_summary));
            ms.setUnit(getString(R.string.ms));
            ms.setMax(5000);
            ms.setOffset(10);
            ms.setProgress(mCPUBoost.getCpuBootMs() / 10);
            ms.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                @Override
                public void onMove(SeekBarView seekBarView, int position, String value) {
                }

                @Override
                public void onStop(SeekBarView seekBarView, int position, String value) {
                    mCPUBoost.setCpuBoostMs(position * 10, getActivity());
                }
            });

            cpuBoostCard.addItem(ms);
        }

        if (mCPUBoost.hasCpuBoostSyncThreshold() && mCPUFreq.getFreqs() != null) {
            List<String> list = new ArrayList<>();
            list.add(getString(R.string.disabled));
            list.addAll(mCPUFreq.getAdjustedFreq(getActivity()));

            SelectView syncThreshold = new SelectView();
            syncThreshold.setTitle(getString(R.string.sync_threshold));
            syncThreshold.setSummary(getString(R.string.sync_threshold_summary));
            syncThreshold.setItems(list);
            syncThreshold.setItem(mCPUBoost.getCpuBootSyncThreshold());
            syncThreshold.setOnItemSelected((selectView, position, item)
                    -> mCPUBoost.setCpuBoostSyncThreshold(position == 0 ?
                            0 : mCPUFreq.getFreqs().get(position - 1),
                    getActivity()));

            cpuBoostCard.addItem(syncThreshold);
        }

        if (mCPUBoost.hasCpuBoostInputMs()) {
            SeekBarView inputMs = new SeekBarView();
            inputMs.setTitle(getString(R.string.input_interval));
            inputMs.setSummary(getString(R.string.input_interval_summary));
            inputMs.setUnit(getString(R.string.ms));
            inputMs.setMax(5000);
            inputMs.setOffset(10);
            inputMs.setProgress(mCPUBoost.getCpuBootInputMs() / 10);
            inputMs.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
                @Override
                public void onMove(SeekBarView seekBarView, int position, String value) {
                }

                @Override
                public void onStop(SeekBarView seekBarView, int position, String value) {
                    mCPUBoost.setCpuBoostInputMs(position * 10, getActivity());
                }
            });

            cpuBoostCard.addItem(inputMs);
        }

        if (mCPUBoost.hasCpuBoostInputFreq()) {
            List<Integer> freqs = mCPUBoost.getCpuBootInputFreq();
            for (int i = 0; i < freqs.size(); i++) {
                List<String> list = new ArrayList<>();
                list.add(getString(R.string.disabled));
                list.addAll(mCPUFreq.getAdjustedFreq(i, getActivity()));

                SelectView inputCard = new SelectView();
                if (freqs.size() > 1) {
                    inputCard.setTitle(getString(R.string.input_boost_freq_core, i + 1));
                } else {
                    inputCard.setTitle(getString(R.string.input_boost_freq));
                }
                inputCard.setSummary(getString(R.string.input_boost_freq_summary));
                inputCard.setItems(list);
                inputCard.setItem(freqs.get(i));

                final int core = i;
                inputCard.setOnItemSelected((selectView, position, item)
                        -> mCPUBoost.setCpuBoostInputFreq(position == 0 ?
                                0 : mCPUFreq.getFreqs(core).get(position - 1),
                        core, getActivity()));

                cpuBoostCard.addItem(inputCard);
            }
        }

        if (mCPUBoost.hasCpuBoostWakeup()) {
            SwitchView wakeup = new SwitchView();
            wakeup.setTitle(getString(R.string.wakeup_boost));
            wakeup.setSummary(getString(R.string.wakeup_boost_summary));
            wakeup.setChecked(mCPUBoost.isCpuBoostWakeupEnabled());
            wakeup.addOnSwitchListener((switchView, isChecked)
                    -> mCPUBoost.enableCpuBoostWakeup(isChecked, getActivity()));

            cpuBoostCard.addItem(wakeup);
        }

        if (mCPUBoost.hasCpuBoostHotplug()) {
            SwitchView hotplug = new SwitchView();
            hotplug.setTitle(getString(R.string.hotplug_boost));
            hotplug.setSummary(getString(R.string.hotplug_boost_summary));
            hotplug.setChecked(mCPUBoost.isCpuBoostHotplugEnabled());
            hotplug.addOnSwitchListener((switchView, isChecked)
                    -> mCPUBoost.enableCpuBoostHotplug(isChecked, getActivity()));

            cpuBoostCard.addItem(hotplug);
        }

        if (cpuBoostCard.size() > 0) {
            items.add(cpuBoostCard);
        }
    }

    private void cpuTouchBoostInit(List<RecyclerViewItem> items) {
        SwitchView touchBoost = new SwitchView();
        touchBoost.setTitle(getString(R.string.touch_boost));
        touchBoost.setSummary(getString(R.string.touch_boost_summary));
        touchBoost.setChecked(Misc.isCpuTouchBoostEnabled());
        touchBoost.addOnSwitchListener((switchView, isChecked)
                -> Misc.enableCpuTouchBoost(isChecked, getActivity()));

        items.add(touchBoost);
    }

    private volatile float[] mCPUUsages;
    private volatile boolean[] mCPUStates;
    private volatile int[] mCPUFreqs;
    private volatile int mCPUMaxFreqBig;
    private volatile int mCPUMinFreqBig;
    private volatile int mCPUMaxScreenOffFreqBig;
    private volatile String mCPUGovernorStrBig;
    private volatile int mCPUMaxFreqMid;
    private volatile int mCPUMinFreqMid;
    private volatile int mCPUMaxScreenOffFreqMid;
    private volatile String mCPUGovernorStrMid;
    private volatile int mCPUMaxFreqLITTLE;
    private volatile int mCPUMinFreqLITTLE;
    private volatile int mCPUMaxScreenOffFreqLITTLE;
    private volatile String mCPUGovernorStrLITTLE;

    private int mLastGraphPctBig = -1;
    private int mLastGraphPctMid = -1;
    private int mLastGraphPctLITTLE = -1;
    private int mLastCPUMaxFreqBig;
    private int mLastCPUMinFreqBig;
    private int mLastCPUMaxScreenOffFreqBig;
    private String mLastCPUGovernorStrBig;
    private int mLastCPUMaxFreqMid;
    private int mLastCPUMinFreqMid;
    private int mLastCPUMaxScreenOffFreqMid;
    private String mLastCPUGovernorStrMid;
    private int mLastCPUMaxFreqLITTLE;
    private int mLastCPUMinFreqLITTLE;
    private int mLastCPUMaxScreenOffFreqLITTLE;
    private String mLastCPUGovernorStrLITTLE;

    @Override
    protected void refreshThread() {
        super.refreshThread();
        if (mCoresBig.size() == 0) return;

        try {
            mCPUUsages = mCPUFreq.getCpuUsage();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }

        int cpuCount = mCPUFreq.getCpuCount();
        boolean[] states = mCPUStates;
        int[] freqs = mCPUFreqs;
        if (states == null || states.length != cpuCount || freqs == null || freqs.length != cpuCount) {
            states = new boolean[cpuCount];
            freqs = new int[cpuCount];
        }
        for (int i = 0; i < cpuCount; i++) {
            freqs[i] = mCPUFreq.getCurFreq(i);
            states[i] = freqs[i] != 0;
        }
        mCPUStates = states;
        mCPUFreqs = freqs;

        if (mCPUMaxBig != null) {
            mCPUMaxFreqBig = mCPUFreq.getMaxFreq(mCPUMaxFreqBig == 0);
        }
        if (mCPUMinBig != null) {
            mCPUMinFreqBig = mCPUFreq.getMinFreq(mCPUMinFreqBig == 0);
        }
        if (mCPUMaxScreenOffBig != null) {
            mCPUMaxScreenOffFreqBig = mCPUFreq.getMaxScreenOffFreq(mCPUMaxScreenOffFreqBig == 0);
        }
        if (mCPUGovernorBig != null) {
            mCPUGovernorStrBig = mCPUFreq.getGovernor(mCPUGovernorStrBig == null);
        }
        if (mCPUMaxMid != null) {
            mCPUMaxFreqMid = mCPUFreq.getMaxFreq(mCPUFreq.getMidCpu(), mCPUMaxFreqMid == 0);
        }
        if (mCPUMinMid != null) {
            mCPUMinFreqMid = mCPUFreq.getMinFreq(mCPUFreq.getMidCpu(), mCPUMinFreqMid == 0);
        }
        if (mCPUMaxScreenOffMid != null) {
            mCPUMaxScreenOffFreqMid = mCPUFreq.getMaxScreenOffFreq(mCPUFreq.getMidCpu(),
                    mCPUMaxScreenOffFreqMid == 0);
        }
        if (mCPUGovernorMid != null) {
            mCPUGovernorStrMid = mCPUFreq.getGovernor(mCPUFreq.getMidCpu(),
                    mCPUGovernorStrMid == null);
        }
        if (mCPUMaxLITTLE != null) {
            mCPUMaxFreqLITTLE = mCPUFreq.getMaxFreq(mCPUFreq.getLITTLECpu(), mCPUMaxFreqLITTLE == 0);
        }
        if (mCPUMinLITTLE != null) {
            mCPUMinFreqLITTLE = mCPUFreq.getMinFreq(mCPUFreq.getLITTLECpu(), mCPUMinFreqLITTLE == 0);
        }
        if (mCPUMaxScreenOffLITTLE != null) {
            mCPUMaxScreenOffFreqLITTLE = mCPUFreq.getMaxScreenOffFreq(mCPUFreq.getLITTLECpu(),
                    mCPUMaxScreenOffFreqLITTLE == 0);
        }
        if (mCPUGovernorLITTLE != null) {
            mCPUGovernorStrLITTLE = mCPUFreq.getGovernor(mCPUFreq.getLITTLECpu(),
                    mCPUGovernorStrLITTLE == null);
        }
    }

    @Override
    protected void refresh() {
        super.refresh();

        String mhz = mMhzUnit != null ? mMhzUnit : getString(R.string.mhz);

        if (mCPUUsages != null && mCPUStates != null) {
            mLastGraphPctBig = refreshUsages(mCPUUsages, mCPUUsageBig, mCPUFreq.getBigCpuRange(),
                    mCPUStates, mLastGraphPctBig);
            if (mCPUFreq.isBigLITTLE()) {
                mLastGraphPctLITTLE = refreshUsages(mCPUUsages, mCPUUsageLITTLE,
                        mCPUFreq.getLITTLECpuRange(), mCPUStates, mLastGraphPctLITTLE);
                if (mCPUFreq.hasMidCpu()) {
                    mLastGraphPctMid = refreshUsages(mCPUUsages, mCPUUsageMid,
                            mCPUFreq.getMidCpuRange(), mCPUStates, mLastGraphPctMid);
                }
            }
        }

        if (mCPUMaxBig != null && mCPUMaxFreqBig != 0 && mCPUMaxFreqBig != mLastCPUMaxFreqBig) {
            mLastCPUMaxFreqBig = mCPUMaxFreqBig;
            mCPUMaxBig.setItem((mCPUMaxFreqBig / 1000) + mhz);
        }
        if (mCPUMinBig != null && mCPUMinFreqBig != 0 && mCPUMinFreqBig != mLastCPUMinFreqBig) {
            mLastCPUMinFreqBig = mCPUMinFreqBig;
            mCPUMinBig.setItem((mCPUMinFreqBig / 1000) + mhz);
        }
        if (mCPUMaxScreenOffBig != null && mCPUMaxScreenOffFreqBig != 0
                && mCPUMaxScreenOffFreqBig != mLastCPUMaxScreenOffFreqBig) {
            mLastCPUMaxScreenOffFreqBig = mCPUMaxScreenOffFreqBig;
            mCPUMaxScreenOffBig.setItem((mCPUMaxScreenOffFreqBig / 1000) + mhz);
        }
        if (mCPUGovernorBig != null && mCPUGovernorStrBig != null && !mCPUGovernorStrBig.isEmpty()
                && !Objects.equals(mLastCPUGovernorStrBig, mCPUGovernorStrBig)) {
            mLastCPUGovernorStrBig = mCPUGovernorStrBig;
            mCPUGovernorBig.setItem(mCPUGovernorStrBig);
        }
        if (mCPUMaxMid != null && mCPUMaxFreqMid != 0 && mCPUMaxFreqMid != mLastCPUMaxFreqMid) {
            mLastCPUMaxFreqMid = mCPUMaxFreqMid;
            mCPUMaxMid.setItem((mCPUMaxFreqMid / 1000) + mhz);
        }
        if (mCPUMinMid != null && mCPUMinFreqMid != 0 && mCPUMinFreqMid != mLastCPUMinFreqMid) {
            mLastCPUMinFreqMid = mCPUMinFreqMid;
            mCPUMinMid.setItem((mCPUMinFreqMid / 1000) + mhz);
        }
        if (mCPUMaxScreenOffMid != null && mCPUMaxScreenOffFreqMid != 0
                && mCPUMaxScreenOffFreqMid != mLastCPUMaxScreenOffFreqMid) {
            mLastCPUMaxScreenOffFreqMid = mCPUMaxScreenOffFreqMid;
            mCPUMaxScreenOffMid.setItem((mCPUMaxScreenOffFreqMid / 1000) + mhz);
        }
        if (mCPUGovernorMid != null && mCPUGovernorStrMid != null && !mCPUGovernorStrMid.isEmpty()
                && !Objects.equals(mLastCPUGovernorStrMid, mCPUGovernorStrMid)) {
            mLastCPUGovernorStrMid = mCPUGovernorStrMid;
            mCPUGovernorMid.setItem(mCPUGovernorStrMid);
        }
        if (mCPUMaxLITTLE != null && mCPUMaxFreqLITTLE != 0
                && mCPUMaxFreqLITTLE != mLastCPUMaxFreqLITTLE) {
            mLastCPUMaxFreqLITTLE = mCPUMaxFreqLITTLE;
            mCPUMaxLITTLE.setItem((mCPUMaxFreqLITTLE / 1000) + mhz);
        }
        if (mCPUMinLITTLE != null && mCPUMinFreqLITTLE != 0
                && mCPUMinFreqLITTLE != mLastCPUMinFreqLITTLE) {
            mLastCPUMinFreqLITTLE = mCPUMinFreqLITTLE;
            mCPUMinLITTLE.setItem((mCPUMinFreqLITTLE / 1000) + mhz);
        }
        if (mCPUMaxScreenOffLITTLE != null && mCPUMaxScreenOffFreqLITTLE != 0
                && mCPUMaxScreenOffFreqLITTLE != mLastCPUMaxScreenOffFreqLITTLE) {
            mLastCPUMaxScreenOffFreqLITTLE = mCPUMaxScreenOffFreqLITTLE;
            mCPUMaxScreenOffLITTLE.setItem((mCPUMaxScreenOffFreqLITTLE / 1000) + mhz);
        }
        if (mCPUGovernorLITTLE != null && mCPUGovernorStrLITTLE != null
                && !mCPUGovernorStrLITTLE.isEmpty()
                && !Objects.equals(mLastCPUGovernorStrLITTLE, mCPUGovernorStrLITTLE)) {
            mLastCPUGovernorStrLITTLE = mCPUGovernorStrLITTLE;
            mCPUGovernorLITTLE.setItem(mCPUGovernorStrLITTLE);
        }

        if (mCPUFreqs != null) {
            refreshCores(mCoresBig, mCPUFreqs, mhz);
            if (mCPUFreq.isBigLITTLE()) {
                refreshCores(mCoresLITTLE, mCPUFreqs, mhz);
                if (mCPUFreq.hasMidCpu()) {
                    refreshCores(mCoresMid, mCPUFreqs, mhz);
                }
            }
        }
    }

    @Override
    protected boolean hasPeriodicRefresh() {
        return true;
    }

    private int refreshUsages(float[] usages, XYGraphView graph, List<Integer> cores,
                              boolean[] coreStates, int lastRounded) {
        if (graph != null) {
            float average = 0;
            int size = 0;
            for (int core : cores) {
                if (core + 1 < usages.length) {
                    if (coreStates[core]) {
                        average += usages[core + 1];
                    }
                    size++;
                }
            }
            if (size == 0) return lastRounded;
            int rounded = Math.round(average / size);
            if (rounded != lastRounded) {
                graph.setText(rounded + "%");
            }
            graph.addPercentage(rounded);
            return rounded;
        }
        return lastRounded;
    }

    private void refreshCores(SparseArray<SwitchView> array, int[] freqs, String mhz) {
        String offline = mOfflineText != null ? mOfflineText : getString(R.string.offline);
        for (int i = 0; i < array.size(); i++) {
            SwitchView switchView = array.valueAt(i);
            if (switchView != null) {
                final int core = array.keyAt(i);
                int freq = freqs[core];
                if (mLastCoreFreqs.get(core, -1) == freq
                        && switchView.isChecked() == (freq != 0)) {
                    continue;
                }
                mLastCoreFreqs.put(core, freq);

                String freqText = freq == 0 ? offline : (freq / 1000) + mhz;
                switchView.clearOnSwitchListener();
                switchView.setChecked(freq != 0);
                switchView.setSummary(getString(R.string.core, core + 1) + " - " + freqText);
                switchView.addOnSwitchListener((switchView1, isChecked) -> {
                    if (core == 0) {
                        Utils.toast(R.string.no_offline_core, getActivity());
                    } else {
                        mCPUFreq.onlineCpu(core, isChecked, true, getActivity());
                    }
                });
            }
        }
    }
}
