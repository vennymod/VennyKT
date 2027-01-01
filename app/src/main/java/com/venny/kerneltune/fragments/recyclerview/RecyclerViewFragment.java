/*
 * Copyright (C) 2015-2018 Willi Ye <williye97@gmail.com>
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
package com.venny.kerneltune.fragments.recyclerview;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewStub;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;
import androidx.fragment.app.FragmentTransaction;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.venny.kerneltune.R;
import com.venny.kerneltune.activities.BaseActivity;
import com.venny.kerneltune.activities.NavigationActivity;
import com.venny.kerneltune.fragments.ApplyOnBootFragment;
import com.venny.kerneltune.fragments.BaseFragment;
import com.venny.kerneltune.fragments.LoadingFragment;
import com.venny.kerneltune.services.boot.ApplyOnBoot;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.ExpressiveMotion;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.ViewUtils;
import com.venny.kerneltune.utils.root.RootUtils;
import com.venny.kerneltune.views.dialog.ViewPagerDialog;
import com.venny.kerneltune.views.recyclerview.RecyclerViewAdapter;
import com.venny.kerneltune.views.recyclerview.RecyclerViewItem;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Created by willi on 16.04.16.
 */
public abstract class RecyclerViewFragment extends BaseFragment {

    private static final long PAGE_ROOT_COMMAND_TIMEOUT_MS = 10_000;
    private static final long OFFSCREEN_PRELOAD_DELAY_MS = 180;

    static final ExecutorService sExecutor = Executors.newFixedThreadPool(
            Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors())));
    static final Handler sMainHandler = new Handler(Looper.getMainLooper());

    private Handler mHandler;
    private ScheduledThreadPoolExecutor mPoolExecutor;

    private View mRootView;

    private final List<RecyclerViewItem> mItems = new ArrayList<>();
    private RecyclerView mRecyclerView;
    private RecyclerView.LayoutManager mLayoutManager;
    private RecyclerViewAdapter mRecyclerViewAdapter;
    private Scroller mScroller;

    private View mProgress;

    private List<Fragment> mViewPagerFragments;
    private ApplyOnBootFragment mApplyOnBootFragment;
    private FrameLayout mApplyOnBootContainer;
    private ViewStub mBannerStub;
    private View mBannerContainer;
    private MaterialCardView mBannerCard;
    private BannerPagerAdapter mBannerAdapter;
    private View mViewPagerParent;
    private ViewPager2 mViewPager;
    private View mViewPagerShadow;
    private TabLayout mTabLayout;
    private TabLayoutMediator mTabLayoutMediator;
    private Integer mPendingBannerBgColor;

    private FloatingActionButton mTopFab;
    private FloatingActionButton mBottomFab;

    private AppBarLayout mAppBarLayout;
    private Toolbar mToolBar;

    private LoaderTask mLoader;
    LoadAsyncTask<?, List<RecyclerViewItem>> mReloader;
    LoadAsyncTask<?, Void> mDialogLoader;

    private Fragment mForegroundFragment;
    private ViewStub mForegroundStub;
    private View mForegroundParent;
    private TextView mForegroundText;
    private CharSequence mForegroundStrText;

    private Fragment mDialogFragment;
    private ViewStub mDialogStub;
    private View mDialogParent;

    private int mLastHeaderHeight;
    private int mBaseRecyclerBottomPadding;
    private int mBaseBottomFabMargin;
    private int mTopBarOverlap;

    private boolean mInitialLoadStarted;
    private boolean mViewLayoutFinished;
    private Bundle mPendingSavedInstanceState;
    private Runnable mPendingIdleAction;
    private Runnable mOffscreenPreloadRunnable;
    private int mLoadedApplyOnBootGeneration = ApplyOnBoot.getAppliedGeneration();
    private final Runnable mApplyOnBootCompleteListener = this::onApplyOnBootComplete;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(hideBanner());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        mRootView = inflater.inflate(R.layout.fragment_recyclerview, container, false);
        mHandler = new Handler(Looper.getMainLooper());

        mRecyclerView = mRootView.findViewById(R.id.recyclerview);
        mBaseRecyclerBottomPadding = mRecyclerView.getPaddingBottom();

        clearChildBannerFragments();
        mApplyOnBootFragment = null;

        mViewPagerParent = mRootView.findViewById(R.id.viewpagerparent);
        mApplyOnBootContainer = mRootView.findViewById(R.id.apply_on_boot_container);
        mBannerStub = mRootView.findViewById(R.id.banner_stub);
        mBannerContainer = null;
        mBannerCard = null;
        mViewPager = null;
        mTabLayout = null;
        mBannerAdapter = null;
        mViewPagerShadow = mRootView.findViewById(R.id.viewpager_shadow);
        mForegroundStub = mRootView.findViewById(R.id.foreground_stub);
        mForegroundParent = null;
        mForegroundText = null;
        mDialogStub = mRootView.findViewById(R.id.dialog_stub);
        mDialogParent = null;

        mLastHeaderHeight = -1;
        mTopBarOverlap = 0;
        mViewPagerParent.setVisibility(View.INVISIBLE);
        mViewPagerParent.addOnLayoutChangeListener((v, left, top, right, bottom,
                                                    oldLeft, oldTop, oldRight, oldBottom) -> {
            int newHeight = v.getVisibility() == View.GONE
                    ? mTopBarOverlap
                    : Math.max(bottom - top, mTopBarOverlap);
            if (newHeight != mLastHeaderHeight) {
                mLastHeaderHeight = newHeight;
                applyRecyclerTopPadding(newHeight);
                adjustScrollPosition();
            }
        });

        mProgress = mRootView.findViewById(R.id.progress);

        Activity activity = getActivity();
        if (activity instanceof BaseActivity) {
            mAppBarLayout = ((BaseActivity) activity).getAppBarLayout();
            mToolBar = ((BaseActivity) activity).getToolBar();
        }

        if (mAppBarLayout != null && !isForeground()) {
            mAppBarLayout.post(() -> {
                if (mAppBarLayout != null && isAdded() && mRootView != null) {
                    ViewCompat.setElevation(mAppBarLayout,
                            getResources().getDimension(R.dimen.app_bar_elevation));
                    updateHeaderLayout();
                }
            });
        }

        mTopFab = mRootView.findViewById(R.id.top_fab);
        mBottomFab = mRootView.findViewById(R.id.bottom_fab);
        ViewGroup.MarginLayoutParams fabLp = (ViewGroup.MarginLayoutParams) mBottomFab.getLayoutParams();
        mBaseBottomFabMargin = fabLp.bottomMargin;

        ViewCompat.setOnApplyWindowInsetsListener(mRootView, (v, insets) -> {
            Insets systemBars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            mRecyclerView.setPadding(
                    mRecyclerView.getPaddingLeft(),
                    mRecyclerView.getPaddingTop(),
                    mRecyclerView.getPaddingRight(),
                    mBaseRecyclerBottomPadding + systemBars.bottom);
            ViewGroup.MarginLayoutParams params =
                    (ViewGroup.MarginLayoutParams) mBottomFab.getLayoutParams();
            params.bottomMargin = mBaseBottomFabMargin + systemBars.bottom;
            mBottomFab.setLayoutParams(params);
            return insets;
        });

        mRecyclerView.clearOnScrollListeners();
        mScroller = new Scroller();
        mRecyclerView.addOnScrollListener(mScroller);
        mRecyclerView.setAdapter(mRecyclerViewAdapter == null ? mRecyclerViewAdapter
                = new RecyclerViewAdapter(mItems, () -> {
            if (mHandler != null) {
                mHandler.removeCallbacks(mAdjustScrollRunnable);
                mHandler.postDelayed(mAdjustScrollRunnable, 250);
            }
        }) : mRecyclerViewAdapter);
        mRecyclerView.setLayoutManager(mLayoutManager = getLayoutManager());
        mRecyclerView.setHasFixedSize(true);

        mTopFab.setOnClickListener(v -> onTopFabClick());
        Drawable topDrawable = getTopFabDrawable();
        if (topDrawable != null) {
            mTopFab.setImageDrawable(topDrawable);
        }

        mBottomFab.setOnClickListener(v -> onBottomFabClick());
        Drawable bottomDrawable = getBottomFabDrawable();
        if (bottomDrawable != null) {
            mBottomFab.setImageDrawable(bottomDrawable);
        }

        if (mForegroundFragment == null) {
            mForegroundFragment = getForegroundFragment();
        }
        if (mForegroundFragment != null) {
            ensureForegroundInflated();
        }

        if (mDialogLoader != null) {
            ensureDialogInflated();
            if (mDialogParent != null) {
                mDialogParent.setVisibility(View.VISIBLE);
            }
        }

        resizeBanner();

        mInitialLoadStarted = false;
        mViewLayoutFinished = false;
        mPendingSavedInstanceState = savedInstanceState;
        scheduleInitialLoad(savedInstanceState);

        return mRootView;
    }

    private boolean isPagerScrolling() {
        Activity activity = getActivity();
        return activity instanceof NavigationActivity
                && ((NavigationActivity) activity).isPagerScrolling();
    }

    private boolean isCurrentPage() {
        Activity activity = getActivity();
        return !(activity instanceof NavigationActivity)
                || ((NavigationActivity) activity).isCurrentFragmentClass(getClass());
    }

    private void cancelPendingIdleAction() {
        if (mPendingIdleAction != null) {
            Activity activity = getActivity();
            if (activity instanceof NavigationActivity) {
                ((NavigationActivity) activity).cancelPagerIdleAction(mPendingIdleAction);
            }
            mPendingIdleAction = null;
        }
    }

    private void runWhenPagerIdle(Runnable action) {
        cancelPendingIdleAction();
        Activity activity = getActivity();
        if (activity instanceof NavigationActivity && ((NavigationActivity) activity).isPagerScrolling()) {
            NavigationActivity nav = (NavigationActivity) activity;
            Runnable guarded = () -> {
                mPendingIdleAction = null;
                if (isAdded() && getView() == mRootView) {
                    action.run();
                }
            };
            mPendingIdleAction = guarded;
            nav.runWhenPagerIdle(guarded);
        } else {
            action.run();
        }
    }

    private void scheduleInitialLoad(@Nullable Bundle savedInstanceState) {
        if (isCurrentPage()) {
            runWhenPagerIdle(() -> startInitialLoad(savedInstanceState));
        } else if (mHandler != null) {
            mOffscreenPreloadRunnable = () -> {
                mOffscreenPreloadRunnable = null;
                runWhenPagerIdle(() -> startInitialLoad(savedInstanceState));
            };
            mHandler.postDelayed(mOffscreenPreloadRunnable, OFFSCREEN_PRELOAD_DELAY_MS);
        } else {
            startInitialLoad(savedInstanceState);
        }
    }

    private void startInitialLoad(@Nullable Bundle savedInstanceState) {
        if (mInitialLoadStarted || !isAdded() || getView() != mRootView) {
            return;
        }
        mInitialLoadStarted = true;
        mOffscreenPreloadRunnable = null;
        mPendingSavedInstanceState = null;

        if (itemsSize() == 0) {
            mLoadedApplyOnBootGeneration = ApplyOnBoot.getAppliedGeneration();
            mLoader = new LoaderTask(this, savedInstanceState, true, false);
            mLoader.execute();
        } else {
            mLoadedApplyOnBootGeneration = ApplyOnBoot.getAppliedGeneration();
            showProgress();
            init();
            if (mViewLayoutFinished) {
                syncHeaderChrome();
            }
            hideProgress();
            postInit();
            adjustScrollPosition();
        }
    }

    private void onApplyOnBootComplete() {
        int latestGeneration = ApplyOnBoot.getAppliedGeneration();
        if (!isAdded() || getView() != mRootView || !mInitialLoadStarted
                || isForeground() || mApplyOnBootFragment == null
                || mLoader != null || mReloader != null
                || mLoadedApplyOnBootGeneration == latestGeneration) {
            return;
        }
        mLoadedApplyOnBootGeneration = latestGeneration;
        runWhenPagerIdle(() -> {
            if (isAdded() && getView() == mRootView && mLoader == null && mReloader == null) {
                mLoader = new LoaderTask(this, null, false, true);
                mLoader.execute();
            }
        });
    }

    private void deliverLoadedItems(List<RecyclerViewItem> items, @Nullable Bundle savedInstanceState,
                                    boolean replaceExisting) {
        if (!isAdded() || getView() != mRootView) {
            return;
        }
        if (replaceExisting) {
            clearItems();
            appendItems(items);
            postInit();
            adjustScrollPosition();
        } else {
            appendItems(items);
            hideProgress(savedInstanceState == null && isResumed());
            postInit();
        }
        mLoader = null;
    }

    private void clearChildBannerFragments() {
        FragmentManager fragmentManager = getChildFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        boolean changed = false;
        if (mViewPagerFragments != null) {
            for (Fragment fragment : mViewPagerFragments) {
                if (fragment.isAdded() && fragment.getParentFragmentManager() == fragmentManager) {
                    transaction.remove(fragment);
                    changed = true;
                }
            }
            mViewPagerFragments.clear();
        } else {
            mViewPagerFragments = new ArrayList<>();
        }
        if (mApplyOnBootFragment != null && mApplyOnBootFragment.isAdded()
                && mApplyOnBootFragment.getParentFragmentManager() == fragmentManager) {
            transaction.remove(mApplyOnBootFragment);
            changed = true;
        }
        if (changed) {
            transaction.commitAllowingStateLoss();
        }
    }

    private boolean hasHeaderContent() {
        return (mApplyOnBootContainer != null && mApplyOnBootContainer.getVisibility() == View.VISIBLE)
                || (mBannerContainer != null && mBannerContainer.getVisibility() == View.VISIBLE);
    }

    private int getToolbarOverlap() {
        if (isForeground() || mAppBarLayout == null || mToolBar == null || mRootView == null) {
            return 0;
        }
        Activity activity = getActivity();
        if (activity instanceof NavigationActivity
                && ((NavigationActivity) activity).usesFixedNavigationAppBar()) {
            return 0;
        }
        android.view.ViewParent parent = mRootView.getParent();
        while (parent != null) {
            if (parent instanceof ViewPager2) {
                return 0;
            }
            parent = parent.getParent();
        }
        if (!ViewCompat.isLaidOut(mRootView) || !ViewCompat.isLaidOut(mAppBarLayout)) {
            return 0;
        }
        int[] appBarLoc = new int[2];
        int[] rootLoc = new int[2];
        mAppBarLayout.getLocationInWindow(appBarLoc);
        mRootView.getLocationInWindow(rootLoc);
        return Math.max(0, (appBarLoc[1] + mAppBarLayout.getHeight()) - rootLoc[1]);
    }

    private void applyRecyclerTopPadding(int headerHeight) {
        if (mRecyclerView == null || mRecyclerView.getPaddingTop() == headerHeight) {
            return;
        }
        boolean wasAtTop = !mRecyclerView.canScrollVertically(-1);
        mRecyclerView.setPadding(
                mRecyclerView.getPaddingLeft(),
                headerHeight,
                mRecyclerView.getPaddingRight(),
                mRecyclerView.getPaddingBottom());
        if (wasAtTop) {
            mRecyclerView.scrollToPosition(0);
        }
    }

    private static class LoaderTask {

        private final WeakReference<RecyclerViewFragment> mRefFragment;
        private final Bundle mSavedInstanceState;
        private final boolean mRunInit;
        private final boolean mReplaceExisting;
        private volatile boolean mCancelled;
        private Future<?> mFuture;

        private LoaderTask(RecyclerViewFragment fragment, Bundle savedInstanceState,
                           boolean runInit, boolean replaceExisting) {
            mRefFragment = new WeakReference<>(fragment);
            mSavedInstanceState = savedInstanceState;
            mRunInit = runInit;
            mReplaceExisting = replaceExisting;
        }

        private void execute() {
            if (mRunInit) {
                onPreExecute();
            }
            mFuture = sExecutor.submit(() -> {
                List<RecyclerViewItem> items = doInBackground();
                if (!mCancelled) {
                    sMainHandler.post(() -> onPostExecute(items));
                }
            });
        }

        private void cancel(boolean mayInterruptIfRunning) {
            mCancelled = true;
            if (mFuture != null) {
                mFuture.cancel(mayInterruptIfRunning);
            }
        }

        private boolean isCancelled() {
            return mCancelled;
        }

        private void onPreExecute() {
            RecyclerViewFragment fragment = mRefFragment.get();
            if (fragment != null) {
                fragment.showProgress();
                fragment.init();
                if (fragment.mViewLayoutFinished) {
                    fragment.syncHeaderChrome();
                }
            }
        }

        private List<RecyclerViewItem> doInBackground() {
            RootUtils.setCommandTimeoutForCurrentThread(PAGE_ROOT_COMMAND_TIMEOUT_MS);
            try {
                RecyclerViewFragment fragment = mRefFragment.get();
                if (fragment != null && fragment.isAdded() && fragment.getActivity() != null) {
                    List<RecyclerViewItem> items = new ArrayList<>();
                    fragment.addItems(items);
                    return items;
                }
                return null;
            } finally {
                RootUtils.clearCommandTimeoutForCurrentThread();
            }
        }

        private void onPostExecute(List<RecyclerViewItem> recyclerViewItems) {
            RecyclerViewFragment fragment = mRefFragment.get();
            if (isCancelled() || recyclerViewItems == null || fragment == null
                    || fragment.getView() != fragment.mRootView) {
                return;
            }

            fragment.runWhenPagerIdle(() ->
                    fragment.deliverLoadedItems(recyclerViewItems, mSavedInstanceState, mReplaceExisting));
        }
    }

    protected <T extends RecyclerViewFragment> void reload(ReloadHandler<T> listener) {
        if (mReloader == null) {
            mReloader = new LoadAsyncTask<>((T) this, listener);
            mReloader.execute();
        }
    }

    public static class ReloadHandler<T extends RecyclerViewFragment>
            extends LoadAsyncTask.LoadHandler<T, List<RecyclerViewItem>> {

        @Override
        public void onPreExecute(T fragment) {
            super.onPreExecute(fragment);
            fragment.showProgress();
        }

        @Override
        public List<RecyclerViewItem> doInBackground(T fragment) {
            RootUtils.setCommandTimeoutForCurrentThread(PAGE_ROOT_COMMAND_TIMEOUT_MS);
            try {
                List<RecyclerViewItem> items = new ArrayList<>();
                fragment.load(items);
                return items;
            } finally {
                RootUtils.clearCommandTimeoutForCurrentThread();
            }
        }

        @Override
        public void onPostExecute(T fragment, List<RecyclerViewItem> items) {
            super.onPostExecute(fragment, items);
            fragment.appendItems(items);
            fragment.hideProgress();
            fragment.mReloader = null;
        }
    }

    protected void load(List<RecyclerViewItem> items) {
    }

    @Override
    public void onViewFinished() {
        super.onViewFinished();
        if (!isAdded() || mRootView == null) {
            return;
        }
        mViewLayoutFinished = true;

        if (mInitialLoadStarted) {
            syncApplyOnBootCard();
            setupBannerViewPager();
        }

        if (hideBanner()) {
            if (showTopFab() && mTopFab != null) {
                mTopFab.hide();
                mTopFab = null;
            } else if (showBottomFab() && mBottomFab != null) {
                mBottomFab.hide();
                mBottomFab = null;
            }
        }

        updateHeaderLayout();
    }

    private void syncHeaderChrome() {
        if (!isAdded() || mRootView == null) {
            return;
        }
        syncApplyOnBootCard();
        setupBannerViewPager();
        updateHeaderLayout();
    }

    private void updateHeaderLayout() {
        if (!isAdded() || mRootView == null || mViewPagerParent == null) {
            return;
        }
        mTopBarOverlap = getToolbarOverlap();
        if (hasHeaderContent()) {
            mViewPagerParent.setPadding(
                    mViewPagerParent.getPaddingLeft(),
                    mTopBarOverlap,
                    mViewPagerParent.getPaddingRight(),
                    mViewPagerParent.getPaddingBottom());
            if (mProgress == null || mProgress.getVisibility() != View.VISIBLE) {
                mViewPagerParent.setVisibility(View.VISIBLE);
            }
            int headerHeight = Math.max(mViewPagerParent.getHeight(), mTopBarOverlap);
            mLastHeaderHeight = headerHeight;
            applyRecyclerTopPadding(headerHeight);
        } else {
            mViewPagerParent.setVisibility(View.GONE);
            mLastHeaderHeight = mTopBarOverlap;
            applyRecyclerTopPadding(mTopBarOverlap);
        }
        adjustScrollPosition();
    }

    private void syncApplyOnBootCard() {
        if (mApplyOnBootContainer == null) {
            return;
        }
        if (mApplyOnBootFragment != null) {
            mApplyOnBootContainer.setVisibility(View.VISIBLE);
            FragmentManager fm = getChildFragmentManager();
            if (!mApplyOnBootFragment.isAdded()) {
                fm.beginTransaction()
                        .replace(R.id.apply_on_boot_container, mApplyOnBootFragment)
                        .commitAllowingStateLoss();
            }
        } else {
            mApplyOnBootContainer.setVisibility(View.GONE);
        }
    }

    private void ensureBannerInflated() {
        if (mBannerContainer != null || mBannerStub == null) {
            return;
        }
        mBannerContainer = mBannerStub.inflate();
        mBannerStub = null;
        mBannerCard = mBannerContainer.findViewById(R.id.banner_card);
        mViewPager = mBannerContainer.findViewById(R.id.viewpager);
        mTabLayout = mBannerContainer.findViewById(R.id.indicator);
        if (mPendingBannerBgColor != null) {
            if (mBannerCard != null) {
                mBannerCard.setCardBackgroundColor(mPendingBannerBgColor);
            }
            if (mViewPager != null) {
                mViewPager.setBackgroundColor(mPendingBannerBgColor);
            }
        }
    }

    private void ensureForegroundInflated() {
        if (mForegroundFragment == null) {
            mForegroundFragment = getForegroundFragment();
        }
        if (mForegroundFragment == null) {
            return;
        }
        if (mForegroundParent == null && mForegroundStub != null) {
            mForegroundParent = mForegroundStub.inflate();
            mForegroundStub = null;
            mForegroundText = mForegroundParent.findViewById(R.id.foreground_text);
            mForegroundParent.setOnClickListener(v -> dismissForeground());
        }
        if (mForegroundParent != null && !mForegroundFragment.isAdded()) {
            getChildFragmentManager().beginTransaction().replace(R.id.foreground_content,
                    mForegroundFragment).commitAllowingStateLoss();
        }
    }

    private void ensureDialogInflated() {
        if (mDialogFragment == null) {
            mDialogFragment = getDialogFragment();
        }
        if (mDialogFragment == null) {
            return;
        }
        if (mDialogParent == null && mDialogStub != null) {
            mDialogParent = mDialogStub.inflate();
            mDialogStub = null;
        }
        if (mDialogParent != null && !mDialogFragment.isAdded()) {
            getChildFragmentManager().beginTransaction().replace(R.id.dialog_content,
                    mDialogFragment).commitAllowingStateLoss();
        }
    }

    private void setupBannerViewPager() {
        boolean showBanner = showViewPager() && !hideBanner()
                && mViewPagerFragments != null && !mViewPagerFragments.isEmpty();

        if (!showBanner) {
            detachTabIndicator();
            if (mBannerContainer != null) {
                mBannerContainer.setVisibility(View.GONE);
            }
            if (mTabLayout != null) {
                mTabLayout.setVisibility(View.GONE);
            }
            return;
        }

        ensureBannerInflated();
        if (mBannerContainer == null || mViewPager == null) {
            return;
        }
        mBannerContainer.setVisibility(View.VISIBLE);
        resizeBanner();
        mBannerAdapter = new BannerPagerAdapter(this, mViewPagerFragments);
        mViewPager.setAdapter(mBannerAdapter);
        mViewPager.setUserInputEnabled(mViewPagerFragments.size() > 1);
        attachTabIndicator();
    }

    private void attachTabIndicator() {
        detachTabIndicator();
        if (mTabLayout == null) {
            return;
        }
        if (mViewPagerFragments == null || mViewPagerFragments.size() <= 1) {
            mTabLayout.setVisibility(View.GONE);
            return;
        }
        mTabLayout.setVisibility(View.VISIBLE);
        mTabLayoutMediator = new TabLayoutMediator(mTabLayout, mViewPager, (tab, position) -> {
            View dot = new View(requireContext());
            dot.setBackground(createDotDrawable(requireContext()));
            tab.setCustomView(dot);
            tab.setContentDescription(String.valueOf(position + 1));
        });
        mTabLayoutMediator.attach();
        mTabLayout.post(this::updateTabDotSizes);
        mTabLayout.addOnTabSelectedListener(mTabDotListener);
    }

    private void detachTabIndicator() {
        if (mTabLayout != null) {
            mTabLayout.removeOnTabSelectedListener(mTabDotListener);
        }
        if (mTabLayoutMediator != null) {
            mTabLayoutMediator.detach();
            mTabLayoutMediator = null;
        }
    }

    private final TabLayout.OnTabSelectedListener mTabDotListener = new TabLayout.OnTabSelectedListener() {
        @Override
        public void onTabSelected(TabLayout.Tab tab) {
            updateTabDotSizes();
        }

        @Override
        public void onTabUnselected(TabLayout.Tab tab) {
            updateTabDotSizes();
        }

        @Override
        public void onTabReselected(TabLayout.Tab tab) {
        }
    };

    private void updateTabDotSizes() {
        if (mTabLayout == null || !isAdded()) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        int heightPx = Math.round(6f * density);
        int selectedWidthPx = Math.round(16f * density);
        int unselectedWidthPx = Math.round(6f * density);
        for (int i = 0; i < mTabLayout.getTabCount(); i++) {
            TabLayout.Tab tab = mTabLayout.getTabAt(i);
            View custom = tab != null ? tab.getCustomView() : null;
            if (custom != null) {
                ViewGroup.LayoutParams lp = custom.getLayoutParams();
                if (lp == null) {
                    lp = new ViewGroup.LayoutParams(
                            tab.isSelected() ? selectedWidthPx : unselectedWidthPx, heightPx);
                } else {
                    lp.width = tab.isSelected() ? selectedWidthPx : unselectedWidthPx;
                    lp.height = heightPx;
                }
                custom.setLayoutParams(lp);
            }
        }
    }

    private Drawable createDotDrawable(Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        float radius = 3f * density;

        GradientDrawable selected = new GradientDrawable();
        selected.setShape(GradientDrawable.RECTANGLE);
        selected.setCornerRadius(radius);
        selected.setColor(ViewUtils.getThemeColor(context, androidx.appcompat.R.attr.colorPrimary));

        GradientDrawable unselected = new GradientDrawable();
        unselected.setShape(GradientDrawable.OVAL);
        unselected.setColor(ViewUtils.getThemeColor(context, com.google.android.material.R.attr.colorOutline));

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_selected}, selected);
        states.addState(new int[]{}, unselected);
        return states;
    }

    protected void init() {
    }

    protected void postInit() {
        if (getActivity() != null && isAdded()) {
            for (RecyclerViewItem item : mItems) {
                item.onRecyclerViewCreate(getActivity());
            }
        }
    }

    private final Runnable mAdjustScrollRunnable = () -> {
        if (isAdded() && getActivity() != null && mScroller != null && mRecyclerView != null) {
            mScroller.onScrolled(mRecyclerView, 0, 0);
        }
    };

    protected void adjustScrollPosition() {
        if (mHandler != null) {
            mHandler.removeCallbacks(mAdjustScrollRunnable);
            mHandler.post(mAdjustScrollRunnable);
        } else if (mScroller != null && mRecyclerView != null) {
            mScroller.onScrolled(mRecyclerView, 0, 0);
        }
    }

    protected abstract void addItems(List<RecyclerViewItem> items);

    protected void addItem(RecyclerViewItem recyclerViewItem) {
        mItems.add(recyclerViewItem);
        if (mRecyclerViewAdapter != null) {
            mRecyclerViewAdapter.notifyItemInserted(mItems.size() - 1);
        }
        if (mLayoutManager instanceof StaggeredGridLayoutManager) {
            StaggeredGridLayoutManager staggered = (StaggeredGridLayoutManager) mLayoutManager;
            int spanCount = getSpanCount();
            if (spanCount > 0 && staggered.getSpanCount() != spanCount) {
                staggered.setSpanCount(spanCount);
            }
        }
    }

    void appendItems(List<RecyclerViewItem> items) {
        if (items == null || items.isEmpty()) return;

        int start = mItems.size();
        mItems.addAll(items);
        if (mRecyclerViewAdapter != null) {
            mRecyclerViewAdapter.notifyItemRangeInserted(start, items.size());
        }
        if (mLayoutManager instanceof StaggeredGridLayoutManager) {
            StaggeredGridLayoutManager staggered = (StaggeredGridLayoutManager) mLayoutManager;
            int spanCount = getSpanCount();
            if (spanCount > 0 && staggered.getSpanCount() != spanCount) {
                staggered.setSpanCount(spanCount);
            }
        }
    }

    protected RecyclerView.LayoutManager getLayoutManager() {
        int spanCount = getSpanCount();
        if (spanCount <= 1) {
            return new LinearLayoutManager(getActivity());
        }
        StaggeredGridLayoutManager staggered =
                new StaggeredGridLayoutManager(spanCount, StaggeredGridLayoutManager.VERTICAL);
        staggered.setGapStrategy(StaggeredGridLayoutManager.GAP_HANDLING_NONE);
        return staggered;
    }

    public void resizeBanner() {
        if (mBannerContainer != null && getActivity() != null && showViewPager() && !hideBanner()) {
            ViewGroup.LayoutParams layoutParams = mBannerContainer.getLayoutParams();
            layoutParams.height = AppSettings.getBannerSize(getActivity());
            mBannerContainer.setLayoutParams(layoutParams);
        }
    }

    protected void removeItem(RecyclerViewItem recyclerViewItem) {
        int position = mItems.indexOf(recyclerViewItem);
        if (position >= 0) {
            mItems.remove(position);
            if (mRecyclerViewAdapter != null) {
                mRecyclerViewAdapter.notifyItemRemoved(position);
                mRecyclerViewAdapter.notifyItemRangeChanged(position, mItems.size() - position);
            }
        }
    }

    protected void clearItems() {
        if (mRecyclerView != null) {
            mRecyclerView.stopScroll();
        }
        mItems.clear();
        if (mRecyclerViewAdapter != null) {
            mRecyclerViewAdapter.notifyDataSetChanged();
            adjustScrollPosition();
        }
    }

    public int getSpanCount() {
        Activity activity = getActivity();
        if (activity != null) {
            int span = Utils.isTablet(activity) ? Utils.getOrientation(activity) ==
                    Configuration.ORIENTATION_LANDSCAPE ? 3 : 2 : Utils.getOrientation(activity) ==
                    Configuration.ORIENTATION_LANDSCAPE ? 2 : 1;
            if (itemsSize() != 0 && span > itemsSize()) {
                span = itemsSize();
            }
            return span;
        }
        return 1;
    }

    public int itemsSize() {
        return mItems.size();
    }

    protected void addViewPagerFragment(BaseFragment fragment) {
        if (fragment instanceof ApplyOnBootFragment) {
            mApplyOnBootFragment = (ApplyOnBootFragment) fragment;
            if (isAdded() && mApplyOnBootContainer != null) {
                syncApplyOnBootCard();
            }
            return;
        }
        mViewPagerFragments.add(fragment);
        if (mBannerAdapter != null) {
            mBannerAdapter.notifyItemInserted(mViewPagerFragments.size() - 1);
            attachTabIndicator();
        }
    }

    private static class BannerPagerAdapter extends FragmentStateAdapter {

        private final List<Fragment> mFragments;

        BannerPagerAdapter(@NonNull Fragment parent, List<Fragment> fragments) {
            super(parent);
            mFragments = fragments;
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            return mFragments.get(position);
        }

        @Override
        public int getItemCount() {
            return mFragments == null ? 0 : mFragments.size();
        }
    }

    /**
     * Kept for compatibility with ViewPagerDialog.
     */
    public static class ViewPagerAdapter extends FragmentPagerAdapter {

        private final List<Fragment> mFragments;

        public ViewPagerAdapter(FragmentManager fragmentManager, List<Fragment> fragments) {
            super(fragmentManager, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT);
            mFragments = fragments;
        }

        @NonNull
        @Override
        public Fragment getItem(int position) {
            return mFragments.get(position);
        }

        @Override
        public int getCount() {
            return mFragments == null ? 0 : mFragments.size();
        }
    }

    private class Scroller extends RecyclerView.OnScrollListener {

        private int mScrollDistance;

        @Override
        public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
            super.onScrolled(recyclerView, dx, dy);
            View firstItem = mRecyclerView.getChildAt(0);
            if (firstItem == null && mRecyclerViewAdapter != null) {
                firstItem = mRecyclerViewAdapter.getFirstItem();
            }
            if (firstItem == null) {
                mScrollDistance = 0;
                mViewPagerParent.setTranslationY(0);
                return;
            }

            mScrollDistance = Math.max(0, -firstItem.getTop() + mRecyclerView.getPaddingTop());
            mViewPagerParent.setTranslationY(-mScrollDistance);

            int headerHeight = mViewPagerParent.getHeight();
            if (mTopFab != null && showTopFab()) {
                if (mScrollDistance > Math.max(0, headerHeight - mTopBarOverlap)) {
                    mTopFab.hide();
                } else {
                    mTopFab.show();
                    mTopFab.setTranslationY(Math.max(mTopBarOverlap, headerHeight - mScrollDistance));
                }
            }

            if (mBottomFab != null && showBottomFab() && autoHideBottomFab()) {
                if (dy <= 0) {
                    if (mBottomFab.getVisibility() != View.VISIBLE) {
                        mBottomFab.show();
                    }
                } else if (mBottomFab.getVisibility() == View.VISIBLE) {
                    mBottomFab.hide();
                }
            }
        }
    }

    protected void showProgress() {
        Activity activity = getActivity();
        if (activity != null) {
            activity.runOnUiThread(() -> {
                if (isAdded() && mProgress != null) {
                    mProgress.setVisibility(View.VISIBLE);
                    mRecyclerView.setVisibility(View.INVISIBLE);
                    if (mTopFab != null && showTopFab()) {
                        mTopFab.hide();
                    }
                    if (mBottomFab != null && showBottomFab()) {
                        mBottomFab.hide();
                    }
                }
            });
        }
    }

    protected void hideProgress() {
        hideProgress(false);
    }

    private void hideProgress(boolean animate) {
        if (mProgress == null) {
            return;
        }
        boolean showHeader = hasHeaderContent();
        if (animate && ExpressiveMotion.areAnimationsEnabled()) {
            ExpressiveMotion.fadeOut(mProgress);
            mRecyclerView.setAlpha(0f);
            mRecyclerView.setVisibility(View.VISIBLE);
            ExpressiveMotion.reveal(mRecyclerView, 0);
            if (showHeader) {
                mViewPagerParent.setAlpha(0f);
                mViewPagerParent.setVisibility(View.VISIBLE);
                ExpressiveMotion.fadeIn(mViewPagerParent);
            } else {
                mViewPagerParent.setVisibility(View.GONE);
            }
        } else {
            mProgress.animate().cancel();
            mProgress.setAlpha(1f);
            mProgress.setVisibility(View.GONE);
            mRecyclerView.animate().cancel();
            mRecyclerView.setAlpha(1f);
            mRecyclerView.setTranslationY(0f);
            mRecyclerView.setVisibility(View.VISIBLE);
            mViewPagerParent.animate().cancel();
            mViewPagerParent.setAlpha(1f);
            mViewPagerParent.setVisibility(showHeader ? View.VISIBLE : View.GONE);
        }
        if (mTopFab != null && showTopFab()) {
            mTopFab.show();
        }
        if (mBottomFab != null && showBottomFab()) {
            mBottomFab.show();
        }
        adjustScrollPosition();
    }

    protected boolean isForeground() {
        return false;
    }

    protected BaseFragment getForegroundFragment() {
        return null;
    }

    public void setForegroundText(CharSequence text) {
        mForegroundStrText = text;
    }

    private void showViewAnimation(View view) {
        view.animate().cancel();
        view.setVisibility(View.VISIBLE);
        ExpressiveMotion.fadeIn(view);
    }

    public void hideViewAnimation(View view) {
        ExpressiveMotion.fadeOut(view);
    }

    public void showForeground() {
        ensureForegroundInflated();
        if (mForegroundParent == null) {
            return;
        }
        if (mForegroundStrText != null && mForegroundText != null) {
            mForegroundText.setText(mForegroundStrText);
        }
        showViewAnimation(mForegroundParent);
    }

    public void dismissForeground() {
        if (mForegroundParent != null) {
            hideViewAnimation(mForegroundParent);
        }
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);

        if (!hideBanner()) return;

        if (showViewPager() && mViewPagerFragments != null && !mViewPagerFragments.isEmpty()) {
            menu.add(0, 0, Menu.NONE, R.string.options)
                    .setIcon(ContextCompat.getDrawable(requireContext(), R.drawable.ic_launcher_preview))
                    .setShowAsActionFlags(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        }
        if (showTopFab()) {
            menu.add(0, 1, Menu.NONE, R.string.more)
                    .setIcon(getTopFabDrawable())
                    .setShowAsActionFlags(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        } else if (showBottomFab()) {
            menu.add(0, 1, Menu.NONE, R.string.more)
                    .setIcon(getBottomFabDrawable())
                    .setShowAsActionFlags(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        switch (item.getItemId()) {
            case 0:
                ViewUtils.showDialog(getChildFragmentManager(),
                        ViewPagerDialog.newInstance(AppSettings.getBannerSize(requireContext()),
                                mViewPagerFragments));
                return true;
            case 1:
                if (showTopFab()) {
                    onTopFabClick();
                } else if (showBottomFab()) {
                    onBottomFabClick();
                }
                return true;
        }
        return false;
    }

    private boolean hideBanner() {
        return AppSettings.isHideBanner(getActivity())
                && getActivity() instanceof NavigationActivity;
    }

    protected boolean showViewPager() {
        return true;
    }

    protected boolean showTopFab() {
        return false;
    }

    protected Drawable getTopFabDrawable() {
        return null;
    }

    protected void onTopFabClick() {
    }

    protected boolean showBottomFab() {
        return false;
    }

    protected Drawable getBottomFabDrawable() {
        return null;
    }

    protected void onBottomFabClick() {
    }

    protected boolean autoHideBottomFab() {
        return true;
    }

    protected FloatingActionButton getBottomFab() {
        return mBottomFab;
    }

    protected View getRootView() {
        return mRootView;
    }

    protected Fragment getChildFragment(int position) {
        return mViewPagerFragments.get(position);
    }

    protected int childFragmentCount() {
        return mViewPagerFragments == null ? 0 : mViewPagerFragments.size();
    }

    protected Fragment getDialogFragment() {
        return new LoadingFragment();
    }

    void showDialog(String title, String summary) {
        ensureDialogInflated();
        if (mDialogParent == null) {
            return;
        }
        if (mDialogFragment instanceof LoadingFragment) {
            LoadingFragment loadingFragment = (LoadingFragment) mDialogFragment;
            loadingFragment.setTitle(title);
            loadingFragment.setSummary(summary);
        }
        showViewAnimation(mDialogParent);
    }

    void dismissDialog() {
        if (mDialogParent != null) {
            hideViewAnimation(mDialogParent);
        }
    }

    protected <T extends RecyclerViewFragment> void showDialog(
            DialogLoadHandler<T> dialogLoadHandler) {
        if (mDialogLoader == null) {
            mDialogLoader = new LoadAsyncTask<>((T) this, dialogLoadHandler);
            mDialogLoader.execute();
        }
    }

    public abstract static class DialogLoadHandler<T extends RecyclerViewFragment>
            extends LoadAsyncTask.LoadHandler<T, Void> {
        private final String mTitle;
        private final String mSummary;

        public DialogLoadHandler(String title, String summary) {
            mTitle = title;
            mSummary = summary;
        }

        @Override
        public void onPreExecute(T fragment) {
            super.onPreExecute(fragment);
            fragment.showDialog(mTitle, mSummary);
        }

        @Override
        public void onPostExecute(T fragment, Void aVoid) {
            super.onPostExecute(fragment, aVoid);
            fragment.dismissDialog();
            fragment.mDialogLoader = null;
        }
    }

    public void setViewPagerBackgroundColor(int color) {
        mPendingBannerBgColor = color;
        if (mBannerCard != null) {
            mBannerCard.setCardBackgroundColor(color);
        }
        if (mViewPager != null) {
            mViewPager.setBackgroundColor(color);
        }
    }

    @Override
    public boolean onBackPressed() {
        if (mForegroundParent != null
                && mForegroundParent.getVisibility() == View.VISIBLE) {
            dismissForeground();
            return true;
        } else return mDialogParent != null
                && mDialogParent.getVisibility() == View.VISIBLE;
    }

    @Override
    public void onDestroyView() {
        cancelPendingIdleAction();
        detachTabIndicator();
        cancelPageLoaders();
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
        }
        mOffscreenPreloadRunnable = null;
        mInitialLoadStarted = false;
        mViewLayoutFinished = false;
        mPendingSavedInstanceState = null;
        mLastHeaderHeight = -1;
        mTopBarOverlap = 0;
        mBannerStub = null;
        mBannerContainer = null;
        mBannerCard = null;
        mViewPager = null;
        mTabLayout = null;
        mBannerAdapter = null;
        mForegroundStub = null;
        mForegroundParent = null;
        mForegroundText = null;
        mDialogStub = null;
        mDialogParent = null;
        super.onDestroyView();
    }

    @Override
    public void onStart() {
        super.onStart();
        ApplyOnBoot.addOnCompleteListener(mApplyOnBootCompleteListener);
    }

    @Override
    public void onStop() {
        ApplyOnBoot.removeOnCompleteListener(mApplyOnBootCompleteListener);
        super.onStop();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!mInitialLoadStarted && mRootView != null) {
            if (mHandler != null && mOffscreenPreloadRunnable != null) {
                mHandler.removeCallbacks(mOffscreenPreloadRunnable);
                mOffscreenPreloadRunnable = null;
            }
            runWhenPagerIdle(() -> startInitialLoad(mPendingSavedInstanceState));
        } else {
            onApplyOnBootComplete();
        }
        if (hasPeriodicRefresh() && mPoolExecutor == null) {
            mPoolExecutor = new ScheduledThreadPoolExecutor(1);
            mPoolExecutor.scheduleWithFixedDelay(mScheduler, 1, 2, TimeUnit.SECONDS);
        }
        for (RecyclerViewItem item : mItems) {
            item.onResume();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mPoolExecutor != null) {
            mPoolExecutor.shutdownNow();
            mPoolExecutor = null;
        }
        for (RecyclerViewItem item : mItems) {
            item.onPause();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        ViewUtils.dismissDialog(getChildFragmentManager());
        super.onSaveInstanceState(outState);
    }

    private final Runnable mScheduler = () -> {
        refreshThread();

        Activity activity = getActivity();
        if (activity == null) return;
        activity.runOnUiThread(() -> {
            if (isAdded() && !isPagerScrolling()) {
                refresh();
            }
        });
    };

    protected void refreshThread() {
    }

    protected void refresh() {
    }

    protected boolean hasPeriodicRefresh() {
        return false;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        cancelPageLoaders();
        if (mDialogLoader != null) {
            mDialogLoader.cancel(true);
            mDialogLoader = null;
        }
        for (RecyclerViewItem item : mItems) {
            item.onDestroy();
        }
        mItems.clear();
        mRecyclerViewAdapter = null;
        if (mAppBarLayout != null && !isForeground()) {
            mAppBarLayout.setTranslationY(0);
            ViewCompat.setElevation(mAppBarLayout, 0);
        }
    }

    private void cancelPageLoaders() {
        if (mLoader != null) {
            mLoader.cancel(true);
            mLoader = null;
        }
        if (mReloader != null) {
            mReloader.cancel(true);
            mReloader = null;
        }
    }

    protected Handler getHandler() {
        return mHandler;
    }
}
