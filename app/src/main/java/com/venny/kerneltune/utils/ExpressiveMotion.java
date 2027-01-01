package com.venny.kerneltune.utils;

import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;

import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.motion.MotionUtils;
import com.google.android.material.transition.MaterialFadeThrough;

public final class ExpressiveMotion {

    private static final int DEFAULT_SHORT_DURATION_MS = 200;
    private static final int DEFAULT_MEDIUM_DURATION_MS = 300;
    private static final float REVEAL_TRANSLATION_DP = 8f;

    private ExpressiveMotion() {
    }

    public static boolean areAnimationsEnabled() {
        return ValueAnimator.areAnimatorsEnabled();
    }

    public static TimeInterpolator getEmphasizedDecelerate(Context context) {
        return MotionUtils.resolveThemeInterpolator(
                context,
                com.google.android.material.R.attr.motionEasingEmphasizedDecelerateInterpolator,
                new DecelerateInterpolator());
    }

    public static TimeInterpolator getStandard(Context context) {
        return MotionUtils.resolveThemeInterpolator(
                context,
                com.google.android.material.R.attr.motionEasingStandardInterpolator,
                new LinearInterpolator());
    }

    public static int getShortDuration(Context context) {
        if (!areAnimationsEnabled()) {
            return 0;
        }
        return MotionUtils.resolveThemeDuration(
                context, com.google.android.material.R.attr.motionDurationShort4, DEFAULT_SHORT_DURATION_MS);
    }

    public static int getMediumDuration(Context context) {
        if (!areAnimationsEnabled()) {
            return 0;
        }
        return MotionUtils.resolveThemeDuration(
                context, com.google.android.material.R.attr.motionDurationMedium2, DEFAULT_MEDIUM_DURATION_MS);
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

    public static void fadeOut(View view) {
        view.animate().cancel();
        if (view.getVisibility() != View.VISIBLE) {
            return;
        }
        if (!areAnimationsEnabled()) {
            view.setVisibility(View.GONE);
            view.setAlpha(1f);
            return;
        }
        view.animate()
                .alpha(0f)
                .withLayer()
                .setDuration(getShortDuration(view.getContext()))
                .setInterpolator(getStandard(view.getContext()))
                .withEndAction(() -> {
                    view.setVisibility(View.GONE);
                    view.setAlpha(1f);
                })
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

    public static ViewPager2.PageTransformer createExpressivePageTransformer() {
        return (page, position) -> {
            if (!areAnimationsEnabled()) {
                page.setAlpha(1f);
                page.setScaleX(1f);
                page.setScaleY(1f);
                page.setTranslationX(0f);
                return;
            }
            float absPos = Math.abs(position);
            if (absPos >= 1f) {
                page.setAlpha(0f);
                page.setScaleX(1f);
                page.setScaleY(1f);
                page.setTranslationX(0f);
                return;
            }
            float eased = absPos * absPos * (3f - 2f * absPos);
            float scale = 1f - 0.045f * eased;
            page.setPivotX(page.getWidth() * 0.5f);
            page.setPivotY(page.getHeight() * 0.5f);
            page.setScaleX(scale);
            page.setScaleY(scale);
            page.setTranslationX(-position * page.getWidth() * 0.14f);
            page.setAlpha(1f - 0.55f * eased);
        };
    }

    public static void applyFragmentFadeThrough(Fragment fragment) {
        if (fragment == null) {
            return;
        }
        if (areAnimationsEnabled()) {
            fragment.setEnterTransition(new MaterialFadeThrough());
            fragment.setExitTransition(new MaterialFadeThrough());
        } else {
            fragment.setEnterTransition(null);
            fragment.setExitTransition(null);
        }
    }
}
