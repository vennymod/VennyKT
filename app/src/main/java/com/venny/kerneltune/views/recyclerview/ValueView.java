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

import androidx.annotation.StringRes;
import android.view.View;
import android.widget.TextView;

import com.venny.kerneltune.R;

import java.util.Objects;

/**
 * Created by willi on 22.06.16.
 */
public abstract class ValueView extends RecyclerViewItem {

    private TextView mTitleView;
    private TextView mSummaryView;
    private View mValueParent;
    private TextView mValueView;
    private View mProgress;

    private CharSequence mTitle;
    private CharSequence mSummary;
    private String mValue;
    private int mValuesRes;

    @Override
    public int getLayoutRes() {
        return R.layout.rv_value_view;
    }

    @Override
    public void onCreateView(View view) {
        mTitleView = view.findViewById(R.id.title);
        mSummaryView = view.findViewById(R.id.summary);
        mValueParent = view.findViewById(R.id.value_parent);
        mValueView = view.findViewById(R.id.value);
        mProgress = view.findViewById(R.id.progress);

        super.onCreateView(view);
    }

    public void setTitle(CharSequence title) {
        if (Objects.equals(mTitle, title)) {
            return;
        }
        mTitle = title;
        refresh();
    }

    public void setSummary(CharSequence summary) {
        if (Objects.equals(mSummary, summary)) {
            return;
        }
        mSummary = summary;
        refresh();
    }

    public void setValue(String value) {
        if (Objects.equals(mValue, value)) {
            return;
        }
        mValue = value;
        refresh();
    }

    public void setValue(@StringRes int value) {
        if (mValuesRes == value) {
            return;
        }
        mValuesRes = value;
        refresh();
    }

    public CharSequence getTitle() {
        return mTitle;
    }

    public String getValue() {
        return mValue;
    }

    @Override
    protected void refresh() {
        super.refresh();

        if (mTitleView != null) {
            if (mTitle != null) {
                if (!Objects.equals(mTitleView.getText(), mTitle)) {
                    mTitleView.setText(mTitle);
                }
                if (mTitleView.getVisibility() != View.VISIBLE) {
                    mTitleView.setVisibility(View.VISIBLE);
                }
            } else if (mTitleView.getVisibility() != View.GONE) {
                mTitleView.setVisibility(View.GONE);
            }
        }

        if (mSummaryView != null && mSummary != null
                && !Objects.equals(mSummaryView.getText(), mSummary)) {
            mSummaryView.setText(mSummary);
        }

        if (mValueView != null && (mValue != null || mValuesRes != 0)) {
            if (mValue == null) {
                mValue = mValueView.getContext().getString(mValuesRes);
            }
            if (!Objects.equals(mValueView.getText(), mValue)) {
                mValueView.setText(mValue);
            }
            if (mValueView.getVisibility() != View.VISIBLE) {
                mValueView.setVisibility(View.VISIBLE);
            }
            if (mProgress.getVisibility() != View.GONE) {
                mProgress.setVisibility(View.GONE);
            }
            int parentVisibility = mValue.isEmpty() ? View.GONE : View.VISIBLE;
            if (mValueParent.getVisibility() != parentVisibility) {
                mValueParent.setVisibility(parentVisibility);
            }
        }
    }

}
