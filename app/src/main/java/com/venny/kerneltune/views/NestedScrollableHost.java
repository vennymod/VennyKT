package com.venny.kerneltune.views;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewpager2.widget.ViewPager2;

/**
 * Layout wrapper that allows a scrollable child to receive touch events before an enclosing
 * {@link ViewPager2} intercepts them, caching the parent pager on attach.
 */
public class NestedScrollableHost extends FrameLayout {

    private final int mTouchSlop;
    private float mInitialX;
    private float mInitialY;
    private ViewPager2 mParentViewPager;

    public NestedScrollableHost(@NonNull Context context) {
        this(context, null);
    }

    public NestedScrollableHost(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        mTouchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        mParentViewPager = findParentViewPager();
    }

    @Override
    protected void onDetachedFromWindow() {
        mParentViewPager = null;
        super.onDetachedFromWindow();
    }

    private ViewPager2 findParentViewPager() {
        ViewParent parent = getParent();
        while (parent instanceof View && !(parent instanceof ViewPager2)) {
            parent = parent.getParent();
        }
        return parent instanceof ViewPager2 ? (ViewPager2) parent : null;
    }

    private View getChild() {
        return getChildCount() > 0 ? getChildAt(0) : null;
    }

    private boolean canChildScroll(int orientation, float delta) {
        View child = getChild();
        if (child == null) {
            return false;
        }
        int direction = -((int) Math.signum(delta));
        if (orientation == ViewPager2.ORIENTATION_HORIZONTAL) {
            return child.canScrollHorizontally(direction);
        }
        if (orientation == ViewPager2.ORIENTATION_VERTICAL) {
            return child.canScrollVertically(direction);
        }
        return false;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        handleInterceptTouchEvent(e);
        return super.onInterceptTouchEvent(e);
    }

    private void handleInterceptTouchEvent(MotionEvent e) {
        if (mParentViewPager == null) {
            return;
        }
        int orientation = mParentViewPager.getOrientation();

        if (!canChildScroll(orientation, -1f) && !canChildScroll(orientation, 1f)) {
            return;
        }

        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            mInitialX = e.getX();
            mInitialY = e.getY();
            getParent().requestDisallowInterceptTouchEvent(true);
        } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
            float dx = e.getX() - mInitialX;
            float dy = e.getY() - mInitialY;
            boolean isVpHorizontal = orientation == ViewPager2.ORIENTATION_HORIZONTAL;

            float scaledDx = Math.abs(dx) * (isVpHorizontal ? 0.5f : 1f);
            float scaledDy = Math.abs(dy) * (isVpHorizontal ? 1f : 0.5f);

            if (scaledDx > mTouchSlop || scaledDy > mTouchSlop) {
                if (isVpHorizontal == (scaledDy > scaledDx)) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                } else {
                    getParent().requestDisallowInterceptTouchEvent(
                            canChildScroll(orientation, isVpHorizontal ? dx : dy));
                }
            }
        }
    }
}
