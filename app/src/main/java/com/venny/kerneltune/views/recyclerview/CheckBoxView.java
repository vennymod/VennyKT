package com.venny.kerneltune.views.recyclerview;

import androidx.appcompat.widget.AppCompatTextView;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;

import com.venny.kerneltune.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by Morogoku on 05/11/2017.
 */

public class CheckBoxView extends RecyclerViewItem {

    public interface OnCheckboxListener {
        void onChanged(CheckBoxView checkboxView, boolean isChecked);
    }

    private AppCompatTextView mTitle;
    private AppCompatTextView mSummary;
    private CheckBox mCheckbox;

    private CharSequence mTitleText;
    private CharSequence mSummaryText;
    private CharSequence mSummaryOnText;
    private CharSequence mSummaryOffText;
    private boolean mChecked;
    private boolean mEnabled = true;
    private float mAlpha = 1f;
    private View mView;

    private final List<OnCheckboxListener> mOnCheckboxListeners = new ArrayList<>();

    @Override
    public int getLayoutRes() {
        return R.layout.rv_checkbox_view;
    }

    @Override
    public void onCreateView(View view) {
        mView = view;
        mTitle = mView.findViewById(R.id.title);
        mSummary = mView.findViewById(R.id.summary);
        mCheckbox = mView.findViewById(R.id.chbox);

        mCheckbox.setOnCheckedChangeListener(null);
        mView.setOnClickListener(null);

        super.onCreateView(mView);

        mView.setOnClickListener(v -> mCheckbox.setChecked(!mChecked));

        mCheckbox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            mChecked = isChecked;
            updateSummary();
            for (OnCheckboxListener onCheckboxListener : mOnCheckboxListeners) {
                onCheckboxListener.onChanged(CheckBoxView.this, isChecked);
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

    public void addOnCheckboxListener(OnCheckboxListener onCheckboxListener) {
        if (!mOnCheckboxListeners.contains(onCheckboxListener)) {
            mOnCheckboxListeners.add(onCheckboxListener);
        }
    }

    public void clearOnCheckboxListener() {
        mOnCheckboxListeners.clear();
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
        if (mCheckbox != null) {
            mCheckbox.setChecked(mChecked);
            mCheckbox.setEnabled(mEnabled);
            mCheckbox.setAlpha(mAlpha);
        }
    }

    @Override
    boolean recyclable() {
        return true;
    }

    @Override
    void onRecycle() {
        if (mCheckbox != null) {
            mCheckbox.setOnCheckedChangeListener(null);
        }
        if (mView != null) {
            mView.setOnClickListener(null);
        }
        mTitle = null;
        mSummary = null;
        mCheckbox = null;
        mView = null;
        super.onRecycle();
    }




}
