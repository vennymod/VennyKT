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
package com.venny.kerneltune.views.recyclerview;

import androidx.appcompat.widget.AppCompatTextView;
import android.view.View;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.venny.kerneltune.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by willi on 05.05.16.
 */
public class SwitchView extends RecyclerViewItem {

    public interface OnSwitchListener {
        void onChanged(SwitchView switchView, boolean isChecked);
    }

    private AppCompatTextView mTitle;
    private AppCompatTextView mSummary;
    private MaterialSwitch mSwitcher;

    private CharSequence mTitleText;
    private CharSequence mSummaryText;
    private CharSequence mSummaryOnText;
    private CharSequence mSummaryOffText;
    private boolean mChecked;
    private boolean mEnabled = true;
    private boolean mUpdatingFromCode;
    private float mAlpha = 1f;
    private View mView;

    private final List<OnSwitchListener> mOnSwitchListeners = new ArrayList<>();

    @Override
    public int getLayoutRes() {
        return R.layout.rv_switch_view;
    }

    @Override
    public void onCreateView(View view) {
        mView = view;
        mTitle = mView.findViewById(R.id.title);
        mSummary = mView.findViewById(R.id.summary);
        mSwitcher = mView.findViewById(R.id.switcher);

        mSwitcher.setOnCheckedChangeListener(null);
        mView.setOnClickListener(null);

        super.onCreateView(mView);

        mView.setOnClickListener(v -> mSwitcher.setChecked(!mChecked));
        mSwitcher.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (mUpdatingFromCode) {
                return;
            }
            mChecked = isChecked;
            updateSummary();
            for (OnSwitchListener onSwitchListener : mOnSwitchListeners) {
                onSwitchListener.onChanged(SwitchView.this, isChecked);
            }
        });
    }

    public void setTitle(CharSequence title) {
        mTitleText = title;
        refresh();
    }

    public void setSummary(CharSequence summary) {
        mSummaryText = summary;
        refresh();
    }

    public void setSummaryOn(CharSequence summary) {
        mSummaryOnText = summary;
        refresh();
    }

    public void setSummaryOff(CharSequence summary) {
        mSummaryOffText = summary;
        refresh();
    }

    public void setChecked(boolean checked) {
        mChecked = checked;
        refresh();
    }

    public void setEnabled(boolean enable) {
        mEnabled = enable;
        refresh();
    }

    public void setAlpha(float alpha) {
        mAlpha = alpha;
        refresh();
    }

    public CharSequence getTitle() {
        return mTitleText;
    }

    public boolean isChecked() {
        return mChecked;
    }

    public void addOnSwitchListener(OnSwitchListener onSwitchListener) {
        if (!mOnSwitchListeners.contains(onSwitchListener)) {
            mOnSwitchListeners.add(onSwitchListener);
        }
    }

    public void clearOnSwitchListener() {
        mOnSwitchListeners.clear();
    }

    private void updateSummary() {
        if (mSummary == null) {
            return;
        }
        if (mSummaryOnText != null && mSummaryOffText != null) {
            mSummary.setText(mChecked ? mSummaryOnText : mSummaryOffText);
        } else {
            mSummary.setText(mSummaryText);
        }
    }

    @Override
    protected void refresh() {
        super.refresh();
        if (mTitle != null) {
            if (mTitleText != null) {
                mTitle.setText(mTitleText);
                mTitle.setVisibility(View.VISIBLE);
            } else {
                mTitle.setVisibility(View.GONE);
            }
        }
        updateSummary();
        if (mView != null) mView.setEnabled(mEnabled);
        if (mSwitcher != null) {
            if (mSwitcher.isChecked() != mChecked) {
                mUpdatingFromCode = true;
                mSwitcher.setChecked(mChecked);
                mUpdatingFromCode = false;
            }
            mSwitcher.setEnabled(mEnabled);
            mSwitcher.setAlpha(mAlpha);
        }
    }

    @Override
    boolean recyclable() {
        return true;
    }

    @Override
    void onRecycle() {
        if (mSwitcher != null) {
            mSwitcher.setOnCheckedChangeListener(null);
        }
        if (mView != null) {
            mView.setOnClickListener(null);
        }
        mTitle = null;
        mSummary = null;
        mSwitcher = null;
        mView = null;
        super.onRecycle();
    }
}
