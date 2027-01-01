package com.venny.kerneltune.utils;

import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;

import com.google.android.material.motion.MotionUtils;
import com.venny.kerneltune.R;

public final class ExpressiveMotion {

    private static final int DEFAULT_SHORT_DURATION_MS = 200;
    private static final int DEFAULT_MEDIUM_DURATION_MS = 300;
    private static final float REVEAL_TRANSLATION_DP = 12f;

    private ExpressiveMotion() {
    }

    public static boolean areAnimationsEnabled() {
        return ValueAnimator.areAnimatorsEnabled();
    }

    public static TimeInterpolator getEmphasizedDecelerate(Context context) {
        return MotionUtils.resolveThemeInterpolator(
                context,
                R.attr.motionEasingEmphasizedDecelerateInterpolator,
                new DecelerateInterpolator());
    }

    public static TimeInterpolator getStandard(Context context) {
        return MotionUtils.resolveThemeInterpolator(
                context,
                R.attr.motionEasingStandardInterpolator,
                new LinearInterpolator());
    }

    public static int getShortDuration(Context context) {
        if (!areAnimationsEnabled()) {
            return 0;
        }
        return MotionUtils.resolveThemeDuration(
                context, R.attr.motionDurationShort4, DEFAULT_SHORT_DURATION_MS);
    }

    public static int getMediumDuration(Context context) {
        if (!areAnimationsEnabled()) {
            return 0;
        }
        return MotionUtils.resolveThemeDuration(
                context, R.attr.motionDurationMedium2, DEFAULT_MEDIUM_DURATION_MS);
    }

    public static void fadeIn(View view) {
        view.animate().cancel();
        if (!areAnimationsEnabled()) {
            view.setAlpha(1f);
            return;
        }
        view.setAlpha(0f);
        view.animate()
                .alpha(1f)
                .withLayer()
                .setDuration(getMediumDuration(view.getContext()))
                .setInterpolator(getEmphasizedDecelerate(view.getContext()))
                .start();
    }

    public static void reveal(View view, long startDelayMs) {
        view.animate().cancel();
        if (!areAnimationsEnabled()) {
            view.setAlpha(1f);
            view.setTranslationY(0f);
            return;
        }
        float offsetPx = REVEAL_TRANSLATION_DP * view.getResources().getDisplayMetrics().density;
        view.setAlpha(0f);
        view.setTranslationY(offsetPx);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .withLayer()
                .setStartDelay(startDelayMs)
                .setDuration(getMediumDuration(view.getContext()))
                .setInterpolator(getEmphasizedDecelerate(view.getContext()))
                .start();
    }
}
