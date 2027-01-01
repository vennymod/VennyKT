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
import com.venny.kerneltune.fragments.recyclerview.RecyclerViewFragment;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.kernel.entropy.Entropy;
import com.venny.kerneltune.views.recyclerview.DescriptionView;
import com.venny.kerneltune.views.recyclerview.RecyclerViewItem;
import com.venny.kerneltune.views.recyclerview.SeekBarView;

import java.util.List;

/**
 * Created by willi on 29.06.16.
 */
public class EntropyFragment extends RecyclerViewFragment {

    private DescriptionView mAvailableView;
    private DescriptionView mPoolSizeView;

    @Override
    protected void init() {
        super.init();

        addViewPagerFragment(ApplyOnBootFragment.newInstance(this));
    }

    @Override
    protected void addItems(List<RecyclerViewItem> items) {
        mPoolSize = Entropy.getPoolsize();

        mAvailableView = new DescriptionView();
        mAvailableView.setTitle(getString(R.string.available));
        mAvailableView.setSummary(getAvailableDescription(Entropy.getAvailable(), mPoolSize));

        items.add(mAvailableView);

        mPoolSizeView = new DescriptionView();
        mPoolSizeView.setTitle(getString(R.string.poolsize));
        mPoolSizeView.setSummary(String.valueOf(mPoolSize));

        items.add(mPoolSizeView);

        SeekBarView read = new SeekBarView();
        read.setTitle(getString(R.string.read));
        read.setMax(4096);
        read.setMin(64);
        read.setOffset(64);
        read.setProgress(Entropy.getRead() / 64 - 1);
        read.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
            @Override
            public void onStop(SeekBarView seekBarView, int position, String value) {
                Entropy.setRead((position + 1) * 64, getActivity());
            }

            @Override
            public void onMove(SeekBarView seekBarView, int position, String value) {
            }
        });

        items.add(read);

        SeekBarView write = new SeekBarView();
        write.setTitle(getString(R.string.write));
        write.setMax(4096);
        write.setMin(64);
        write.setOffset(64);
        write.setProgress(Entropy.getWrite() / 64 - 1);
        write.setOnSeekBarListener(new SeekBarView.OnSeekBarListener() {
            @Override
            public void onStop(SeekBarView seekBarView, int position, String value) {
                Entropy.setWrite((position + 1) * 64, getActivity());
            }

            @Override
            public void onMove(SeekBarView seekBarView, int position, String value) {
            }
        });

        items.add(write);
    }

    private String getAvailableDescription(int available, int poolsize) {
        if (poolsize == 0) return "0% (0)";
        return Utils.roundTo2Decimals((double) available * 100 / (double) poolsize) + "% (" + available + ")";
    }

    private volatile int mPoolSize;
    private volatile Integer mAvailable;
    private int mLastAvailable = Integer.MIN_VALUE;
    private int mLastPoolSize = Integer.MIN_VALUE;

    @Override
    protected void refreshThread() {
        super.refreshThread();

        mAvailable = Entropy.getAvailable();
    }

    @Override
    protected void refresh() {
        super.refresh();

        Integer available = mAvailable;
        if (available != null && mAvailableView != null
                && (available != mLastAvailable || mPoolSize != mLastPoolSize)) {
            mLastAvailable = available;
            mLastPoolSize = mPoolSize;
            mAvailableView.setSummary(getAvailableDescription(available, mPoolSize));
        }
    }

    @Override
    protected boolean hasPeriodicRefresh() {
        return true;
    }
}
