package com.venny.kerneltune.views.recyclerview;

import androidx.appcompat.widget.AppCompatTextView;
import android.view.View;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.venny.kerneltune.R;

import java.util.Objects;

/**
 * Created by MoroGoku on 27/09/2017.
 */

public class ProgressBarView extends RecyclerViewItem {

    private LinearProgressIndicator mProgressBar;
    private AppCompatTextView mTitle;
    private AppCompatTextView mTotal;
    private AppCompatTextView mUsed;
    private AppCompatTextView mUsedLabel;
    private AppCompatTextView mFree;
    private AppCompatTextView mFreeLabel;
    private AppCompatTextView mPercent;

    private String mTitleText;
    private String mTotalText;
    private String mUsedText;
    private String mFreeText;
    private String mPercentText;

    private long mProgress;
    private long mLastTotal = -1;
    private long mLastRawProgress = -1;
    private int mMax = 100;
    private int mPadding = 0;
    private int mRadius = 0;
    private int mColorBackground;
    private int mColorProgress;
    private String mUnit;
    private boolean mShowUsed = true;
    private boolean mShowFree = true;
    private boolean mShowPercent = true;

    @Override
    public int getLayoutRes() {
        return R.layout.rv_progressbar_view;
    }

    @Override
    public void onCreateView(final View view) {
        mProgressBar = view.findViewById(R.id.progressbar);
        mTitle = view.findViewById(R.id.title);
        mTotal = view.findViewById(R.id.total);
        mUsed = view.findViewById(R.id.used);
        mUsedLabel = view.findViewById(R.id.used_label);
        mFree = view.findViewById(R.id.free);
        mFreeLabel = view.findViewById(R.id.free_label);
        mPercent = view.findViewById(R.id.percent);

        super.onCreateView(view);
    }

    public void setTitle(String text) {
        if (Objects.equals(mTitleText, text)) {
            return;
        }
        mTitleText = text;
        refresh();
    }

    public void setTotal(String text) {
        if (Objects.equals(mTotalText, text)) {
            return;
        }
        mLastTotal = -1;
        mTotalText = text;
        refresh();
    }

    public void setUsed(String text) {
        if (Objects.equals(mUsedText, text)) {
            return;
        }
        mLastTotal = -1;
        mUsedText = text;
        refresh();
    }

    public void setFree(String text) {
        if (Objects.equals(mFreeText, text)) {
            return;
        }
        mLastTotal = -1;
        mFreeText = text;
        refresh();
    }

    public void setProgress(long progress) {
        if (mProgress == progress && mPercentText != null) {
            return;
        }
        mLastRawProgress = -1;
        mProgress = progress;
        mPercentText = mProgress + " %";
        refresh();
    }

    public void setMax(int max) {
        if (mMax == max) {
            return;
        }
        mMax = max;
        refresh();
    }

    public void setUnit(String text) {
        if (Objects.equals(mUnit, text)) {
            return;
        }
        mUnit = text;
        refresh();
    }

    public void setItems(long total, long progress) {
        if (total == 0) {
            return;
        }
        if (total == mLastTotal && progress == mLastRawProgress) {
            return;
        }
        mLastTotal = total;
        mLastRawProgress = progress;
        mProgress = (progress * 100) / total;
        mTotalText = String.valueOf(total);
        mUsedText = String.valueOf(progress);
        mFreeText = String.valueOf(total - progress);
        mPercentText = mProgress + " %";
        refresh();
    }

    public void showUsedLabel(boolean bool) {
        if (mShowUsed == bool) {
            return;
        }
        mShowUsed = bool;
        refresh();
    }

    public void showFreeLabel(boolean bool) {
        if (mShowFree == bool) {
            return;
        }
        mShowFree = bool;
        refresh();
    }

    public void showPercent(boolean bool) {
        if (mShowPercent == bool) {
            return;
        }
        mShowPercent = bool;
        refresh();
    }

    public void setPadding(int padding) {
        if (mPadding == padding) {
            return;
        }
        mPadding = padding;
        refresh();
    }

    public void setRadius(int radius) {
        if (mRadius == radius) {
            return;
        }
        mRadius = radius;
        refresh();
    }

    public void setProgressBackgroundColor(int colorBackground) {
        if (mColorBackground == colorBackground) {
            return;
        }
        mColorBackground = colorBackground;
        refresh();
    }

    public void setProgressColor(int colorProgress) {
        if (mColorProgress == colorProgress) {
            return;
        }
        mColorProgress = colorProgress;
        refresh();
    }

    @Override
    protected void refresh() {
        super.refresh();
        if (mTitle != null && mTitleText != null && !Objects.equals(mTitle.getText(), mTitleText)) {
            mTitle.setText(mTitleText);
        }
        if (mTotal != null && mTotalText != null) {
            String text = mUnit != null ? mTotalText + " " + mUnit : mTotalText;
            if (!Objects.equals(mTotal.getText(), text)) {
                mTotal.setText(text);
            }
        }
        if (mUsed != null && mUsedText != null) {
            String text = mUnit != null ? mUsedText + " " + mUnit : mUsedText;
            int labelVisibility;
            if (mShowUsed) {
                text += " ";
                labelVisibility = View.VISIBLE;
            } else {
                labelVisibility = View.GONE;
            }
            if (mUsedLabel.getVisibility() != labelVisibility) {
                mUsedLabel.setVisibility(labelVisibility);
            }
            if (!Objects.equals(mUsed.getText(), text)) {
                mUsed.setText(text);
            }
        }
        if (mFree != null && mFreeText != null) {
            String text = mUnit != null ? mFreeText + " " + mUnit : mFreeText;
            int labelVisibility;
            if (mShowFree) {
                text += " ";
                labelVisibility = View.VISIBLE;
            } else {
                labelVisibility = View.GONE;
            }
            if (mFreeLabel.getVisibility() != labelVisibility) {
                mFreeLabel.setVisibility(labelVisibility);
            }
            if (!Objects.equals(mFree.getText(), text)) {
                mFree.setText(text);
            }
        }
        if (mProgressBar != null) {
            int targetMax = Math.max(1, mMax);
            if (mProgressBar.getMax() != targetMax) {
                mProgressBar.setMax(targetMax);
            }
            int clamped = (int) Math.max(0, Math.min(mMax, mProgress));
            if (mProgressBar.getProgress() != clamped) {
                mProgressBar.setProgressCompat(clamped, true);
            }
            if (mPadding > 0 && (mProgressBar.getPaddingLeft() != mPadding
                    || mProgressBar.getPaddingRight() != mPadding)) {
                mProgressBar.setPadding(mPadding, 0, mPadding, 0);
            }
            if (mRadius > 0 && mProgressBar.getTrackCornerRadius() != mRadius) {
                mProgressBar.setTrackCornerRadius(mRadius);
            }
            if (mColorProgress != 0) {
                int[] colors = mProgressBar.getIndicatorColor();
                if (colors.length == 0 || colors[0] != mColorProgress) {
                    mProgressBar.setIndicatorColor(mColorProgress);
                }
            }
            if (mColorBackground != 0 && mProgressBar.getTrackColor() != mColorBackground) {
                mProgressBar.setTrackColor(mColorBackground);
            }
            if (mPercent != null && mPercentText != null) {
                if (!Objects.equals(mPercent.getText(), mPercentText)) {
                    mPercent.setText(mPercentText);
                }
                int percentVisibility = mShowPercent ? View.VISIBLE : View.GONE;
                if (mPercent.getVisibility() != percentVisibility) {
                    mPercent.setVisibility(percentVisibility);
                }
            }
        }
    }
}
