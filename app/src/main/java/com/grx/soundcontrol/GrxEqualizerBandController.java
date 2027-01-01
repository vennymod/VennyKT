package com.grx.soundcontrol;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatTextView;

import com.google.android.material.slider.Slider;
import com.venny.kerneltune.R;
import com.venny.kerneltune.utils.kernel.sound.MoroSound;

public class GrxEqualizerBandController extends LinearLayout {

    private static final int MIN_GAIN = -12;
    private static final int MAX_GAIN = 12;

    public int mBandId;
    public Slider mSlider;
    public AppCompatTextView mValueTextView;

    EqBandValueChange mCallBack = null;
    String mCurrentValue = "0";
    String mOldValue = "0";
    private boolean mUpdatingFromCode;

    public interface EqBandValueChange {
        void EqValueChanged(int id, String value);
    }

    public GrxEqualizerBandController(Context context) {
        this(context, null, 0);
    }

    public GrxEqualizerBandController(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public GrxEqualizerBandController(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        initView();
    }

    public void setCallBack(EqBandValueChange listener) {
        mCallBack = listener;
    }

    private void initView() {
        mBandId = Integer.parseInt((String) getTag());
        inflate(getContext(), R.layout.grx_equalizer_band, this);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mSlider = findViewById(R.id.eqseekbar);
        mValueTextView = findViewById(R.id.value);

        mSlider.setLabelFormatter(value -> Math.round(value) + " dB");
        mSlider.addOnChangeListener((slider, value, fromUser) -> {
            if (mUpdatingFromCode) {
                return;
            }
            int intValue = Math.round(value);
            String newValue = String.valueOf(intValue);
            mCurrentValue = newValue;
            mValueTextView.setText(newValue + " dB");
            MoroSound.setEqValues(newValue, mBandId, getContext());
        });
        mSlider.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(@NonNull Slider slider) {
                mOldValue = mCurrentValue;
            }

            @Override
            public void onStopTrackingTouch(@NonNull Slider slider) {
                mCurrentValue = String.valueOf(Math.round(slider.getValue()));
                if (mCurrentValue.equals(mOldValue)) {
                    return;
                }
                mOldValue = mCurrentValue;
                if (mCallBack != null) {
                    mCallBack.EqValueChanged(mBandId, mCurrentValue);
                }
            }
        });

        TextView bandView = findViewById(R.id.band);
        String[] bands = getResources().getStringArray(R.array.equalizerbands);
        bandView.setText(bands[mBandId]);
        mSlider.setContentDescription(bands[mBandId]);
        updateSeekBar();
    }

    public void updateSeekBar() {
        String kernelValue = MoroSound.getEqValue(mBandId);
        setGainValue(kernelValue);
        mOldValue = mCurrentValue;
    }

    public void setGainValue(String value) {
        int gain = 0;
        if (value != null && !value.isEmpty()) {
            try {
                gain = Integer.parseInt(value.trim());
            } catch (NumberFormatException ignored) {
                gain = 0;
            }
        }
        gain = Math.max(MIN_GAIN, Math.min(MAX_GAIN, gain));
        mCurrentValue = String.valueOf(gain);
        if (mValueTextView != null) {
            mValueTextView.setText(mCurrentValue + " dB");
        }
        if (mSlider != null) {
            mUpdatingFromCode = true;
            mSlider.setValue(gain);
            mUpdatingFromCode = false;
        }
    }
}
