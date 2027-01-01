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

import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatTextView;
import android.view.View;

import com.google.android.material.slider.Slider;
import com.venny.kerneltune.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by willi on 06.05.16.
 */
public class SeekBarView extends RecyclerViewItem {

    public interface OnSeekBarListener {
        void onStop(SeekBarView seekBarView, int position, String value);

        void onMove(SeekBarView seekBarView, int position, String value);
    }

    private AppCompatTextView mTitle;
    private AppCompatTextView mSummary;
    private AppCompatTextView mValue;
    private Slider mSeekBar;
    private View mButtonMinus;
    private View mButtonPlus;

    private CharSequence mTitleText;
    private CharSequence mSummaryText;

    private int mMin;
    private int mMax = 100;
    private int mProgress;
    private String mUnit;
    private final List<String> mItems = new ArrayList<>();
    private int mOffset = 1;
    private boolean mEnabled = true;
    private float mAlpha = 1f;
    private boolean mUpdatingFromCode;

    private OnSeekBarListener mOnSeekBarListener;

    @Override
    public int getLayoutRes() {
        return R.layout.rv_seekbar_view;
    }

    @Override
    public void onCreateView(final View view) {
        mTitle = view.findViewById(R.id.title);
        mSummary = view.findViewById(R.id.summary);
        mValue = view.findViewById(R.id.value);
        mSeekBar = view.findViewById(R.id.seekbar);
        mButtonMinus = view.findViewById(R.id.button_minus);
        mButtonPlus = view.findViewById(R.id.button_plus);

        mSeekBar.clearOnChangeListeners();
        mSeekBar.clearOnSliderTouchListeners();

        mButtonMinus.setOnClickListener(v -> stepProgress(-1));
        mButtonPlus.setOnClickListener(v -> stepProgress(1));

        mSeekBar.setLabelFormatter(value -> {
            int index = Math.round(value);
            if (index >= 0 && index < mItems.size()) {
                String text = mItems.get(index);
                return mUnit != null ? text + mUnit : text;
            }
            return String.valueOf(index);
        });

        mSeekBar.addOnChangeListener((slider, value, fromUser) -> {
            if (mUpdatingFromCode) {
                return;
            }
            int index = Math.round(value);
            if (index >= 0 && index < mItems.size()) {
                mProgress = index;
                updateValueText(index);
                if (mOnSeekBarListener != null) {
                    mOnSeekBarListener.onMove(
                            SeekBarView.this, mProgress, mItems.get(mProgress));
                }
            }
        });

        mSeekBar.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(@NonNull Slider slider) {
            }

            @Override
            public void onStopTrackingTouch(@NonNull Slider slider) {
                int index = Math.round(slider.getValue());
                if (mOnSeekBarListener != null && index >= 0 && index < mItems.size()) {
                    mProgress = index;
                    mOnSeekBarListener.onStop(
                            SeekBarView.this, mProgress, mItems.get(mProgress));
                }
            }
        });

        super.onCreateView(view);
    }

    private void stepProgress(int delta) {
        if (!mEnabled || mSeekBar == null || mItems.isEmpty()) {
            return;
        }
        int target = Math.max(0, Math.min(mItems.size() - 1, mProgress + delta));
        if (target == mProgress) {
            return;
        }
        mProgress = target;
        setSliderValue(target);
        updateValueText(target);
        if (mOnSeekBarListener != null) {
            mOnSeekBarListener.onMove(SeekBarView.this, mProgress, mItems.get(mProgress));
            mOnSeekBarListener.onStop(SeekBarView.this, mProgress, mItems.get(mProgress));
        }
    }

    private void setSliderValue(int index) {
        if (mSeekBar == null) {
            return;
        }
        float clamped = Math.max(mSeekBar.getValueFrom(), Math.min(mSeekBar.getValueTo(), index));
        mUpdatingFromCode = true;
        mSeekBar.setValue(clamped);
        mUpdatingFromCode = false;
    }

    private void updateValueText(int index) {
        if (mValue == null) {
            return;
        }
        if (index >= 0 && index < mItems.size()) {
            String text = mItems.get(index);
            if (mUnit != null) {
                text += mUnit;
            }
            mValue.setText(text);
        } else {
            mValue.setText(mValue.getResources().getString(R.string.not_in_range));
        }
    }

    public void setTitle(CharSequence title) {
        mTitleText = title;
        refresh();
    }

    public void setSummary(CharSequence summary) {
        mSummaryText = summary;
        refresh();
    }

    public void setProgress(int progress) {
        mProgress = progress;
        refresh();
    }

    public void setMin(int min) {
        mMin = min;
        mItems.clear();
        refresh();
    }

    public void setUnit(String unit) {
        mUnit = unit;
        mItems.clear();
        refresh();
    }

    public void setMax(int max) {
        mMax = max;
        mItems.clear();
        refresh();
    }

    public void setItems(List<String> items) {
        mItems.clear();
        mItems.addAll(items);
        refresh();
    }

    public void setOffset(int offset) {
        mOffset = offset;
        mItems.clear();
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

    public int getProgress() {
        return mProgress;
    }

    public void setOnSeekBarListener(OnSeekBarListener onSeekBarListener) {
        mOnSeekBarListener = onSeekBarListener;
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
        if (mSummary != null) {
            if (mSummaryText != null) {
                mSummary.setText(mSummaryText);
                mSummary.setVisibility(View.VISIBLE);
            } else {
                mSummary.setVisibility(View.GONE);
            }
        }
        if (mItems.isEmpty() && mOffset > 0) {
            for (int i = mMin; i <= mMax; i += mOffset) {
                mItems.add(String.valueOf(i));
            }
        }
        if (mSeekBar != null) {
            boolean hasRange = mItems.size() > 1;
            mUpdatingFromCode = true;
            mSeekBar.setValueFrom(0f);
            mSeekBar.setValueTo(hasRange ? mItems.size() - 1 : 1f);
            mSeekBar.setStepSize(1f);
            mUpdatingFromCode = false;

            boolean interactive = mEnabled && hasRange;
            mSeekBar.setEnabled(interactive);
            mSeekBar.setAlpha(interactive ? mAlpha : 0.4f);
            if (mButtonMinus != null) {
                mButtonMinus.setEnabled(interactive);
                mButtonMinus.setAlpha(interactive ? mAlpha : 0.4f);
            }
            if (mButtonPlus != null) {
                mButtonPlus.setEnabled(interactive);
                mButtonPlus.setAlpha(interactive ? mAlpha : 0.4f);
            }

            if (mProgress >= 0 && mProgress < mItems.size()) {
                setSliderValue(mProgress);
            }
            updateValueText(mProgress);
        }
    }
}
