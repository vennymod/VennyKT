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
package com.venny.kerneltune.activities.tools;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.venny.kerneltune.R;
import com.venny.kerneltune.activities.BaseActivity;
import com.venny.kerneltune.fragments.tools.downloads.AboutFragment;
import com.venny.kerneltune.fragments.tools.downloads.DownloadKernelFragment;
import com.venny.kerneltune.fragments.tools.downloads.FeaturesFragment;
import com.venny.kerneltune.utils.ExpressiveMotion;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.tools.SupportedDownloads;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Created by willi on 06.07.16.
 */
public class DownloadsActivity extends BaseActivity {

    public static final String JSON_INTENT = "json";

    private TabLayoutMediator mTabLayoutMediator;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_downloads);

        initToolBar();

        ViewPager2 viewPager = findViewById(R.id.viewpager);
        TabLayout tabLayout = findViewById(R.id.tablayout);
        applySystemBarInsets(findViewById(R.id.appbarlayout), viewPager);

        SupportedDownloads.KernelContent content =
                new SupportedDownloads.KernelContent(getIntent().getStringExtra(JSON_INTENT));
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(Utils.htmlFrom(content.getName()).toString());
        }

        LinkedHashMap<String, Fragment> items = new LinkedHashMap<>();

        List<SupportedDownloads.KernelContent.Feature> features = content.getFeatures();
        List<SupportedDownloads.KernelContent.Download> downloads = content.getDownloads();

        if (content.getShortDescription() != null && content.getLongDescription() != null) {
            items.put(getString(R.string.about), AboutFragment.newInstance(content));
        }

        if (features.size() > 0) {
            items.put(getString(R.string.features), FeaturesFragment.newInstance(features));
        }

        if (downloads.size() > 0) {
            items.put(getString(R.string.downloads), DownloadKernelFragment.newInstance(downloads));
        }

        List<String> titles = new ArrayList<>(items.keySet());
        List<Fragment> fragments = new ArrayList<>(items.values());

        if (!fragments.isEmpty()) {
            viewPager.setOffscreenPageLimit(fragments.size());
        }
        viewPager.setPageTransformer(ExpressiveMotion.createExpressivePageTransformer());
        viewPager.setAdapter(new PagerAdapter(this, fragments));

        mTabLayoutMediator = new TabLayoutMediator(tabLayout, viewPager,
                (tab, position) -> tab.setText(titles.get(position)));
        mTabLayoutMediator.attach();
    }

    @Override
    protected void onDestroy() {
        if (mTabLayoutMediator != null) {
            mTabLayoutMediator.detach();
            mTabLayoutMediator = null;
        }
        super.onDestroy();
    }

    private static class PagerAdapter extends FragmentStateAdapter {

        private final List<Fragment> mFragments;

        private PagerAdapter(@NonNull FragmentActivity activity, List<Fragment> fragments) {
            super(activity);
            mFragments = fragments;
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            return mFragments.get(position);
        }

        @Override
        public int getItemCount() {
            return mFragments.size();
        }
    }

}
