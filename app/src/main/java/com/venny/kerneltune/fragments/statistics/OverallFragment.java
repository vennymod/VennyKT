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
package com.venny.kerneltune.fragments.statistics;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.bvalosek.cpuspy.CpuSpyApp;
import com.bvalosek.cpuspy.CpuStateMonitor;
import com.venny.kerneltune.R;
import com.venny.kerneltune.fragments.BaseFragment;
import com.venny.kerneltune.fragments.recyclerview.RecyclerViewFragment;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.AppUpdaterTask;
import com.venny.kerneltune.utils.Log;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.kernel.cpu.CPUFreq;
import com.venny.kerneltune.utils.kernel.cpu.Temperature;
import com.venny.kerneltune.views.XYGraph;
import com.venny.kerneltune.views.recyclerview.CardView;
import com.venny.kerneltune.views.recyclerview.DescriptionView;
import com.venny.kerneltune.views.recyclerview.RecyclerViewItem;
import com.venny.kerneltune.views.recyclerview.overallstatistics.FrequencyButtonView;
import com.venny.kerneltune.views.recyclerview.overallstatistics.FrequencyTableView;
import com.venny.kerneltune.views.recyclerview.overallstatistics.TemperatureView;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Created by willi on 19.04.16.
 */
public class OverallFragment extends RecyclerViewFragment {
    
    private CPUFreq mCPUFreq;
    private TemperatureView mTemperature;
    private Boolean mHasCPU;
    private Boolean mHasGPU;
    private volatile String mCPUTemp;
    private volatile String mGPUTemp;
    private String mLastCPUTemp;
    private String mLastGPUTemp;
    private double mLastBatteryRaw = Double.NaN;

    private CardView mFreqBig;
    private CardView mFreqMid;
    private CardView mFreqLITTLE;
    private CpuSpyApp mCpuSpyBig;
    private CpuSpyApp mCpuSpyMid;
    private CpuSpyApp mCpuSpyLITTLE;

    private double mBatteryRaw;

    private FrequencyTask mFrequencyTask;

    @Override
    protected void init() {
        super.init();

        mCPUFreq = CPUFreq.getInstance();

        addViewPagerFragment(new CPUUsageFragment());
        //setViewPagerBackgroundColor(0);
    }

    @Override
    protected void addItems(List<RecyclerViewItem> items) {
        Activity activity = getActivity();
        if (activity != null) {
            activity.runOnUiThread(() -> {
                if (!isAdded()) return;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (ContextCompat.checkSelfPermission(requireContext(),
                            android.Manifest.permission.POST_NOTIFICATIONS)
                            != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 1);
                    }
                } else {
                    requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
                }

                // Initialize AppUpdate check
                AppUpdaterTask.appCheckDialog(getActivity());
            });
        }

        statsInit(items);
        frequenciesInit(items);
    }

    private void statsInit(List<RecyclerViewItem> items) {

        mTemperature = new TemperatureView();
        mTemperature.setFullSpan(true);
        refreshThread();
        mTemperature.setTemps(mCPUTemp, mGPUTemp, mBatteryRaw);

        items.add(mTemperature);
    }

    private void frequenciesInit(List<RecyclerViewItem> items) {
        FrequencyButtonView frequencyButtonView = new FrequencyButtonView();
        frequencyButtonView.setRefreshListener(v -> updateFrequency());
        frequencyButtonView.setResetListener(v -> {
            CpuStateMonitor cpuStateMonitor = mCpuSpyBig.getCpuStateMonitor();
            CpuStateMonitor cpuStateMonitorLITTLE = null;
            CpuStateMonitor cpuStateMonitorMid = null;
            if (mCpuSpyLITTLE != null) {
                cpuStateMonitorLITTLE = mCpuSpyLITTLE.getCpuStateMonitor();
                if (mCpuSpyMid != null){
                    cpuStateMonitorMid = mCpuSpyMid.getCpuStateMonitor();
                }
            }
            try {
                cpuStateMonitor.setOffsets();
                if (cpuStateMonitorLITTLE != null) {
                    cpuStateMonitorLITTLE.setOffsets();
                    if (cpuStateMonitorMid != null){
                        cpuStateMonitorMid.setOffsets();
                    }
                }
            } catch (CpuStateMonitor.CpuStateMonitorException ignored) {
            }
            mCpuSpyBig.saveOffsets();
            if (mCpuSpyLITTLE != null) {
                mCpuSpyLITTLE.saveOffsets();
                if (mCpuSpyMid != null) {
                    mCpuSpyMid.saveOffsets();
                }
            }
            updateView(cpuStateMonitor, mFreqBig);
            if (cpuStateMonitorLITTLE != null) {
                updateView(cpuStateMonitorLITTLE, mFreqLITTLE);
                if (cpuStateMonitorMid != null) {
                    updateView(cpuStateMonitorMid, mFreqMid);
                }
            }
            adjustScrollPosition();
        });
        frequencyButtonView.setRestoreListener(v -> {
            CpuStateMonitor cpuStateMonitor = mCpuSpyBig.getCpuStateMonitor();
            CpuStateMonitor cpuStateMonitorLITTLE = null;
            CpuStateMonitor cpuStateMonitorMid = null;
            if (mCpuSpyLITTLE != null) {
                cpuStateMonitorLITTLE = mCpuSpyLITTLE.getCpuStateMonitor();
                if (mCpuSpyMid != null) {
                    cpuStateMonitorMid = mCpuSpyMid.getCpuStateMonitor();
                }
            }
            cpuStateMonitor.removeOffsets();
            if (cpuStateMonitorLITTLE != null) {
                cpuStateMonitorLITTLE.removeOffsets();
                if (cpuStateMonitorMid != null) {
                    cpuStateMonitorMid.removeOffsets();
                }
            }
            mCpuSpyBig.saveOffsets();
            if (mCpuSpyLITTLE != null) {
                mCpuSpyLITTLE.saveOffsets();
                if (mCpuSpyMid != null) {
                    mCpuSpyMid.saveOffsets();
                }
            }
            updateView(cpuStateMonitor, mFreqBig);
            if (mCpuSpyLITTLE != null) {
                updateView(cpuStateMonitorLITTLE, mFreqLITTLE);
                if (mCpuSpyMid != null) {
                    updateView(cpuStateMonitorMid, mFreqMid);
                }
            }
            adjustScrollPosition();
        });
        items.add(frequencyButtonView);

        mFreqBig = new CardView(getActivity());
        if (mCPUFreq.isBigLITTLE()) {
            mFreqBig.setTitle(getString(R.string.cluster_big));
        } else {
            mFreqBig.setFullSpan(true);
        }
        items.add(mFreqBig);

        if (mCPUFreq.isBigLITTLE() && mCPUFreq.hasMidCpu()) {
            mFreqMid = new CardView(getActivity());
            mFreqMid.setTitle(getString(R.string.cluster_middle));
            items.add(mFreqMid);
        }

        if (mCPUFreq.isBigLITTLE()) {
            mFreqLITTLE = new CardView(getActivity());
            mFreqLITTLE.setTitle(getString(R.string.cluster_little));
            items.add(mFreqLITTLE);
        }

        mCpuSpyBig = new CpuSpyApp(mCPUFreq.getBigCpu(), getActivity());
        if (mCPUFreq.isBigLITTLE()) {
            mCpuSpyLITTLE = new CpuSpyApp(mCPUFreq.getLITTLECpu(), getActivity());
            if (mCPUFreq.hasMidCpu()) {
                mCpuSpyMid = new CpuSpyApp(mCPUFreq.getMidCpu(), getActivity());
            }
        }

        updateFrequency();
    }

    private void updateFrequency() {
        if (mFrequencyTask == null) {
            mFrequencyTask = new FrequencyTask();
            mFrequencyTask.execute(this);
        }
    }

    private static class FrequencyTask {

        private final Handler mMainHandler = new Handler(Looper.getMainLooper());
        private CpuStateMonitor mBigMonitor;
        private CpuStateMonitor mMidMonitor;
        private CpuStateMonitor mLITTLEMonitor;

        private void execute(OverallFragment fragment) {
            new Thread(() -> {
                doInBackground(fragment);
                mMainHandler.post(() -> onPostExecute(fragment));
            }).start();
        }

        private void doInBackground(OverallFragment fragment) {
            mBigMonitor = fragment.mCpuSpyBig.getCpuStateMonitor();
            if (fragment.mCPUFreq.isBigLITTLE()) {
                mLITTLEMonitor = fragment.mCpuSpyLITTLE.getCpuStateMonitor();
                if (fragment.mCPUFreq.hasMidCpu()) {
                    mMidMonitor = fragment.mCpuSpyMid.getCpuStateMonitor();
                }
            }
            try {
                mBigMonitor.updateStates();
            } catch (CpuStateMonitor.CpuStateMonitorException ignored) {
                Log.e("Problem getting CPU states");
            }
            if (fragment.mCPUFreq.isBigLITTLE()) {
                try {
                    mLITTLEMonitor.updateStates();
                    if (fragment.mCPUFreq.hasMidCpu()) {
                        mMidMonitor.updateStates();
                    }
                } catch (CpuStateMonitor.CpuStateMonitorException ignored) {
                    Log.e("Problem getting CPU states");
                }
            }
        }

        private void onPostExecute(OverallFragment fragment) {
            fragment.updateView(mBigMonitor, fragment.mFreqBig);
            if (fragment.mCPUFreq.isBigLITTLE()) {
                fragment.updateView(mLITTLEMonitor, fragment.mFreqLITTLE);
                if (fragment.mCPUFreq.hasMidCpu()) {
                    fragment.updateView(mMidMonitor, fragment.mFreqMid);
                }
            }
            fragment.adjustScrollPosition();
            fragment.mFrequencyTask = null;
        }
    }

    private void updateView(CpuStateMonitor monitor, CardView card) {
        if (!isAdded() || card == null) return;
        card.clearItems();

        // update the total state time
        DescriptionView totalTime = new DescriptionView();
        totalTime.setTitle(getString(R.string.uptime));
        totalTime.setSummary(sToString(monitor.getTotalStateTime() / 100L));
        card.addItem(totalTime);

        /* Get the CpuStateMonitor from the app, and iterate over all states,
         * creating a row if the duration is > 0 or otherwise marking it in
         * extraStates (missing) */
        List<String> extraStates = new ArrayList<>();
        for (CpuStateMonitor.CpuState state : monitor.getStates()) {
            if (state.getDuration() > 0) {
                generateStateRow(monitor, state, card);
            } else {
                if (state.getFreq() == 0) {
                    extraStates.add(getString(R.string.deep_sleep));
                } else {
                    extraStates.add(state.getFreq() / 1000 + getString(R.string.mhz));
                }
            }
        }

        if (monitor.getStates().size() == 0) {
            card.clearItems();
            DescriptionView errorView = new DescriptionView();
            errorView.setTitle(getString(R.string.error_frequencies));
            card.addItem(errorView);
            return;
        }

        // for all the 0 duration states, add the the Unused State area
        if (extraStates.size() > 0) {
            int n = 0;
            StringBuilder str = new StringBuilder();

            for (String s : extraStates) {
                if (n++ > 0)
                    str.append(", ");
                str.append(s);
            }

            DescriptionView unusedText = new DescriptionView();
            unusedText.setTitle(getString(R.string.unused_frequencies));
            unusedText.setSummary(str.toString());
            card.addItem(unusedText);
        }
    }

    /**
     * @return A nicely formatted String representing tSec seconds
     */
    private String sToString(long tSec) {
        int h = (int) tSec / 60 / 60;
        int m = (int) tSec / 60 % 60;
        int s = (int) tSec % 60;
        String sDur;
        sDur = h + ":";
        if (m < 10) sDur += "0";
        sDur += m + ":";
        if (s < 10) sDur += "0";
        sDur += s;

        return sDur;
    }

    /**
     * Creates a View that correpsonds to a CPU freq state row as specified
     * by the state parameter
     */
    private void generateStateRow(CpuStateMonitor monitor, CpuStateMonitor.CpuState state,
                                  CardView frequencyCard) {
        // what percentage we've got
        float per = (float) state.getDuration() * 100 / monitor.getTotalStateTime();

        String sFreq;
        if (state.getFreq() == 0) {
            sFreq = getString(R.string.deep_sleep);
        } else {
            sFreq = state.getFreq() / 1000 + getString(R.string.mhz);
        }

        // duration
        long tSec = state.getDuration() / 100;
        String sDur = sToString(tSec);

        FrequencyTableView frequencyState = new FrequencyTableView();
        frequencyState.setFrequency(sFreq);
        frequencyState.setPercentage((int) per);
        frequencyState.setDuration(sDur);

        frequencyCard.addItem(frequencyState);
    }

    @Override
    protected void refreshThread() {
        super.refreshThread();
        Context context = getActivity();
        if (context == null) return;
        Temperature temperature = Temperature.getInstance(context);
        if (mHasCPU == null) {
            mHasCPU = temperature.hasCPU();
        }
        if (mHasGPU == null) {
            mHasGPU = temperature.hasGPU();
        }
        mCPUTemp = mHasCPU ? temperature.getCPU(context) : null;
        mGPUTemp = mHasGPU ? temperature.getGPU(context) : null;
    }

    @Override
    protected void refresh() {
        super.refresh();

        if (mTemperature != null
                && (!Objects.equals(mLastCPUTemp, mCPUTemp)
                || !Objects.equals(mLastGPUTemp, mGPUTemp)
                || Double.compare(mLastBatteryRaw, mBatteryRaw) != 0)) {
            mLastCPUTemp = mCPUTemp;
            mLastGPUTemp = mGPUTemp;
            mLastBatteryRaw = mBatteryRaw;
            mTemperature.setTemps(mCPUTemp, mGPUTemp, mBatteryRaw);
        }
    }

    @Override
    protected boolean hasPeriodicRefresh() {
        return true;
    }

    private final BroadcastReceiver mBatteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            mBatteryRaw = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10D;
        }
    };

    @Override
    public void onResume() {
        super.onResume();
        ContextCompat.registerReceiver(Objects.requireNonNull(getActivity()), mBatteryReceiver,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    public void onPause() {
        super.onPause();
        try {
            Objects.requireNonNull(getActivity()).unregisterReceiver(mBatteryReceiver);
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Override
    public void onStart(){
        super.onStart();

        if (AppSettings.getBoolean("show_changelog", true, getActivity())) {
            Utils.changelogDialog(getActivity());
        }
    }

    public static class CPUUsageFragment extends BaseFragment {

        private static class CoreViews {
            final TextView offlineText;
            final TextView loadText;
            final TextView freqText;
            final XYGraph graph;
            final com.google.android.material.progressindicator.LinearProgressIndicator progress;
            int lastFreq = -1;
            int lastLoad = -1;
            Boolean lastOffline;

            CoreViews(View view) {
                offlineText = view.findViewById(R.id.usage_offline_text);
                loadText = view.findViewById(R.id.usage_load_text);
                freqText = view.findViewById(R.id.usage_freq_text);
                graph = view.findViewById(R.id.usage_graph);
                progress = view.findViewById(R.id.usage_progress);
            }
        }

        private static class CpuSnapshot {
            final float[] usages;
            final int[] freqs;

            CpuSnapshot(float[] usages, int[] freqs) {
                this.usages = usages;
                this.freqs = freqs;
            }
        }

        private Handler mHandler;
        private List<CoreViews> mUsages;
        private ScheduledThreadPoolExecutor mPollExecutor;
        private int[] mFreqBuffer;
        private String mMhzUnit;

        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                                 @Nullable Bundle savedInstanceState) {
            mHandler = new Handler(Looper.getMainLooper());
            mUsages = new ArrayList<>();
            mMhzUnit = getString(R.string.mhz);
            LinearLayout rootView = new LinearLayout(getActivity());
            rootView.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            rootView.setGravity(Gravity.CENTER);
            rootView.setOrientation(LinearLayout.VERTICAL);

            LinearLayout subView = null;
            for (int i = 0; i < CPUFreq.getInstance(getActivity()).getCpuCount(); i++) {
                if (subView == null || i % 2 == 0) {
                    subView = new LinearLayout(getActivity());
                    subView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT, 1));
                    rootView.addView(subView);
                }

                View view = inflater.inflate(R.layout.fragment_usage_view, subView, false);
                view.setLayoutParams(new LinearLayout
                        .LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT, 1));
                ((TextView) view.findViewById(R.id.usage_core_text)).setText(getString(R.string.core, i + 1));
                mUsages.add(new CoreViews(view));
                subView.addView(view);
            }
            return rootView;
        }

        @Override
        public void onResume() {
            super.onResume();
            if (mPollExecutor == null) {
                mPollExecutor = new ScheduledThreadPoolExecutor(1);
                mPollExecutor.scheduleAtFixedRate(this::pollCpuUsage, 400, 1500, TimeUnit.MILLISECONDS);
            }
        }

        @Override
        public void onPause() {
            super.onPause();
            if (mPollExecutor != null) {
                mPollExecutor.shutdownNow();
                mPollExecutor = null;
            }
            if (mHandler != null) {
                mHandler.removeCallbacksAndMessages(null);
            }
        }

        private void pollCpuUsage() {
            try {
                Activity activity = getActivity();
                if (activity == null) return;
                CPUFreq cpuFreq = CPUFreq.getInstance(activity);
                float[] usages = cpuFreq.getCpuUsage();
                int count = cpuFreq.getCpuCount();
                int[] freqs = mFreqBuffer;
                if (freqs == null || freqs.length != count) {
                    freqs = new int[count];
                    mFreqBuffer = freqs;
                }
                for (int i = 0; i < count; i++) {
                    if (Thread.currentThread().isInterrupted()) return;
                    freqs[i] = cpuFreq.getCurFreq(i);
                }
                CpuSnapshot snapshot = new CpuSnapshot(usages, freqs);
                mHandler.post(() -> applySnapshot(snapshot));
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }

        private void applySnapshot(CpuSnapshot snapshot) {
            if (!isAdded() || mUsages == null || snapshot.usages == null) return;
            Activity activity = getActivity();
            if (activity instanceof com.venny.kerneltune.activities.NavigationActivity
                    && ((com.venny.kerneltune.activities.NavigationActivity) activity).isPagerScrolling()) {
                return;
            }
            String mhz = mMhzUnit != null ? mMhzUnit : getString(R.string.mhz);
            for (int i = 0; i < mUsages.size() && i < snapshot.freqs.length; i++) {
                CoreViews core = mUsages.get(i);
                int freq = snapshot.freqs[i];
                boolean offline = freq == 0;
                if (offline) {
                    if (!Boolean.TRUE.equals(core.lastOffline)) {
                        core.lastOffline = Boolean.TRUE;
                        core.lastFreq = 0;
                        core.lastLoad = 0;
                        core.offlineText.setVisibility(View.VISIBLE);
                        core.loadText.setVisibility(View.GONE);
                        core.freqText.setVisibility(View.GONE);
                        core.progress.setProgressCompat(0, true);
                    }
                    core.graph.addPercentage(0);
                } else {
                    int load = i + 1 < snapshot.usages.length
                            ? Math.round(snapshot.usages[i + 1])
                            : 0;
                    if (!Boolean.FALSE.equals(core.lastOffline)) {
                        core.lastOffline = Boolean.FALSE;
                        core.offlineText.setVisibility(View.GONE);
                        core.loadText.setVisibility(View.VISIBLE);
                        core.freqText.setVisibility(View.VISIBLE);
                    }
                    if (core.lastFreq != freq) {
                        core.lastFreq = freq;
                        core.freqText.setText((freq / 1000) + mhz);
                    }
                    if (core.lastLoad != load) {
                        core.lastLoad = load;
                        core.loadText.setText(load + "%");
                        core.progress.setProgressCompat(Math.max(0, Math.min(100, load)), true);
                    }
                    core.graph.addPercentage(load);
                }
            }
        }

    }
}
