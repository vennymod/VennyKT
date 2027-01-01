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

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.res.ColorStateList;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.PopupMenu;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.venny.kerneltune.R;
import com.venny.kerneltune.utils.ExpressiveMotion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

/**
 * Created by willi on 18.04.16.
 */
public class CardView extends RecyclerViewItem {

    public interface OnMenuListener {
        void onMenuReady(CardView cardView, PopupMenu popupMenu);
    }

    private final Activity mActivity;

    private androidx.cardview.widget.CardView mRootView;
    private View mTitleParent;
    private TextView mTitle;
    private AppCompatImageView mArrow;
    private View mLayoutParent;
    private LinearLayout mLayout;
    private View mMenuButton;

    private CharSequence mTitleText;
    private OnMenuListener mOnMenuListener;

    private final List<RecyclerViewItem> mItems = new ArrayList<>();
    private final HashMap<RecyclerViewItem, View> mViews = new HashMap<>();

    private int mLayoutHeight;
    private ValueAnimator mLayoutAnimator;
    private boolean mShowLayout = true;
    private boolean mExpandable = true;

    private boolean mGrxIsInitSelected = false;
    private int mGrxColor = 0;

    public CardView(Activity activity) {
        if (activity == null) {
            throw new IllegalStateException("Activity can't be null");
        }
        mActivity = activity;
    }

    @Override
    public int getLayoutRes() {
        return R.layout.rv_card_view;
    }

    @Override
    public void onRecyclerViewCreate(Activity activity) {
        super.onRecyclerViewCreate(activity);

        for (RecyclerViewItem item : mItems) {
            item.onRecyclerViewCreate(activity);
        }
    }

    private void initLayouts(View view) {
        mRootView = (androidx.cardview.widget.CardView) view;
        mTitleParent = view.findViewById(R.id.title_parent);
        mTitle = view.findViewById(R.id.card_title);
        mArrow = view.findViewById(R.id.arrow_image);
        mLayoutParent = view.findViewById(R.id.layout_parent);
        mLayout = view.findViewById(R.id.card_layout);
        if(mGrxIsInitSelected) this.setCardBackgroundColor(mGrxColor);
    }

    @Override
    void onCreateHolder(ViewGroup parent, View view) {
        super.onCreateHolder(parent, view);
        initLayouts(view);
        setupLayout();
    }

    @Override
    public void onCreateView(View view) {
        initLayouts(view);

        mMenuButton = view.findViewById(R.id.menu_button);
        mMenuButton.setOnClickListener(v -> {
            if (mOnMenuListener != null) {
                PopupMenu popupMenu = new PopupMenu(v.getContext(), v);
                mOnMenuListener.onMenuReady(this, popupMenu);
                popupMenu.show();
            }
        });

        mLayoutParent.setVisibility(mShowLayout ? View.VISIBLE : View.GONE);
        mArrow.setRotationX(mShowLayout ? 0 : 180);

        if(mExpandable) {
            mTitleParent.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mLayoutParent.getVisibility() == View.VISIBLE) {
                        mLayoutHeight = mLayoutParent.getHeight();
                    }
                    if (mLayoutAnimator == null) {
                        mShowLayout = !mShowLayout;
                        animateLayout(!mShowLayout);
                        viewChanged();
                    }
                }
            });
        }
        super.onCreateView(view);
    }

    private void animateLayout(final boolean collapse) {
        int duration = ExpressiveMotion.getMediumDuration(mArrow.getContext());
        mArrow.animate()
                .rotationX(collapse ? 180 : 0)
                .setDuration(duration)
                .setInterpolator(ExpressiveMotion.getEmphasizedDecelerate(mArrow.getContext()))
                .start();
        mLayoutAnimator = ValueAnimator.ofInt(collapse ? mLayoutHeight : 0, collapse ? 0 : mLayoutHeight);
        mLayoutAnimator.addUpdateListener(animation
                -> setLayoutParentHeight((int) animation.getAnimatedValue()));
        mLayoutAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationStart(Animator animation) {
                super.onAnimationStart(animation);
                mLayoutParent.setVisibility(View.VISIBLE);
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                super.onAnimationEnd(animation);
                mLayoutParent.setVisibility(collapse ? View.GONE : View.VISIBLE);
                setLayoutParentHeight(collapse ? 0 : ViewGroup.LayoutParams.MATCH_PARENT);
                mLayoutAnimator = null;
            }
        });
        mLayoutAnimator.setDuration(duration);
        mLayoutAnimator.setInterpolator(ExpressiveMotion.getEmphasizedDecelerate(mArrow.getContext()));
        mLayoutAnimator.start();
    }

    private void setLayoutParentHeight(int height) {
        ViewGroup.LayoutParams layoutParams = mLayout.getLayoutParams();
        layoutParams.height = height;
        mLayout.requestLayout();
        viewChanged();
    }

    public void setTitle(CharSequence title) {
        mTitleText = title;
        refresh();
    }

    public void setExpand(boolean expand) {
        mShowLayout = expand;
        refresh();
    }

    public void setExpandable(boolean expandable) {
        mExpandable = expandable;
        refresh();
    }

    public void GrxSetInitSelection(boolean isInitSelected, int color ){
        mGrxIsInitSelected = isInitSelected;
        mGrxColor = color;
    }

    public void setCardBackgroundColor(int color){
        mRootView.setCardBackgroundColor(color);
    }

    public void setCardBackgroundColor (ColorStateList color){
        mRootView.setCardBackgroundColor(color);
    }

    public ColorStateList getCardBackgroundColor(){
        return mRootView.getCardBackgroundColor();
    }

    public void addItem(final RecyclerViewItem item) {
        if (item instanceof CardView) {
            throw new IllegalStateException("Cardinception!");
        }
        mItems.add(item);
        if (mLayout != null) {
            addView(LayoutInflater.from(mLayout.getContext()), item);
        }
    }

    public void setOnMenuListener(OnMenuListener onMenuListener) {
        mOnMenuListener = onMenuListener;
        refresh();
    }

    public int size() {
        return mItems.size();
    }

    public void removeItem(RecyclerViewItem item) {
        mItems.remove(item);
        View view = mViews.remove(item);
        if (mLayout != null && view != null) {
            mLayout.removeView(view);
        }
    }

    public void clearItems() {
        mItems.clear();
        mViews.clear();
        if (mLayout != null) {
            mLayout.removeAllViews();
        }
    }

    private void setupLayout() {
        if (mLayout == null) {
            return;
        }
        mLayout.removeAllViews();
        mViews.clear();
        LayoutInflater inflater = LayoutInflater.from(mLayout.getContext());
        for (RecyclerViewItem item : mItems) {
            addView(inflater, item);
        }
    }

    private void addView(LayoutInflater inflater, RecyclerViewItem item) {
        View view;
        try {
            view = inflater.inflate(item.getLayoutRes(), mLayout, false);
        } catch (Exception ignored) {
            throw new IllegalArgumentException("Couldn't inflate " + item.getClass().getSimpleName());
        }
        mViews.put(item, view);
        item.setOnViewChangeListener(getOnViewChangedListener());
        item.onCreateView(view);
        mLayout.addView(view);
    }

    @Override
    public void setOnItemClickListener(OnItemClickListener onItemClickListener) {
        super.setOnItemClickListener(onItemClickListener);
        refresh();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        for (RecyclerViewItem item : mItems) {
            item.onDestroy();
        }
    }

    @Override
    protected void refresh() {
        super.refresh();
        if (mTitle != null) {
            if (mTitleText != null) {
                if (!Objects.equals(mTitle.getText(), mTitleText)) {
                    mTitle.setText(mTitleText);
                }
                if (mTitleParent.getVisibility() != View.VISIBLE) {
                    mTitleParent.setVisibility(View.VISIBLE);
                }
                if (mLayoutParent != null) {
                    LinearLayout.LayoutParams layoutParams =
                            (LinearLayout.LayoutParams) mLayout.getLayoutParams();
                    int targetTopMargin = -mLayout.getPaddingLeft();
                    if (layoutParams.topMargin != targetTopMargin || mLayout.getPaddingTop() != 0) {
                        layoutParams.topMargin = targetTopMargin;
                        mLayout.setPadding(mLayout.getPaddingLeft(), 0,
                                mLayout.getPaddingRight(), mLayout.getPaddingBottom());
                        mLayout.requestLayout();
                    }
                }
            } else if (mTitleParent.getVisibility() != View.GONE) {
                mTitleParent.setVisibility(View.GONE);
            }
        }
        if (mMenuButton != null) {
            mMenuButton.setVisibility(mOnMenuListener != null ? View.VISIBLE : View.GONE);
        }
        if (mRootView != null && getOnItemClickListener() != null) {
            mRootView.setOnClickListener(view
                    -> getOnItemClickListener().onClick(CardView.this));
        }
    }

    @Override
    protected boolean cardCompatible() {
        return false;
    }

}
