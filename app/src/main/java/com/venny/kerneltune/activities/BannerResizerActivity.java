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
package com.venny.kerneltune.activities;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.venny.kerneltune.R;
import com.venny.kerneltune.fragments.BaseFragment;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.ViewUtils;

import com.google.android.material.slider.Slider;

/**
 * Created by willi on 09.08.16.
 */
public class BannerResizerActivity extends BaseActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_fragments);

        initToolBar();

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(getString(R.string.banner_resizer));
        }

        getSupportFragmentManager().beginTransaction().replace(R.id.content_frame, getFragment(),
                BannerResizerFragment.class.getSimpleName()).commit();

        View appBar = findViewById(R.id.appbarlayout);
        View contentFrame = findViewById(R.id.content_frame);
        int actionBarSize = Math.round(ViewUtils.getActionBarSize(this));
        contentFrame.setPaddingRelative(0, actionBarSize, 0, 0);
        applySystemBarInsets(appBar, null);
        ViewCompat.setOnApplyWindowInsetsListener(contentFrame, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout());
            v.setPaddingRelative(insets.left, actionBarSize + insets.top,
                    insets.right, insets.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(contentFrame);
    }

    private Fragment getFragment() {
        Fragment fragment = getSupportFragmentManager()
                .findFragmentByTag(BannerResizerFragment.class.getSimpleName());
        if (fragment == null) {
            fragment = new BannerResizerFragment();
        }
        return fragment;
    }

    public static class BannerResizerFragment extends BaseFragment {

        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater,
                                 @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
            View rootView = inflater.inflate(R.layout.fragment_banner_resizer, container, false);

            final int minHeight = Math.round(getResources().getDimension(R.dimen.banner_min_height));
            int defaultHeight = Math.round(getResources().getDimension(R.dimen.banner_default_height));
            int maxHeight = Math.round(getResources().getDimension(R.dimen.banner_max_height));

            final View banner = rootView.findViewById(R.id.banner_view);
            final int px = AppSettings.getBannerSize(getActivity());
            setHeight(banner, px);

            final TextView text = rootView.findViewById(R.id.seekbar_text);
            text.setText(Utils.strFormat("%d" + getString(R.string.px), px));

            final Slider seekBar = rootView.findViewById(R.id.seekbar);
            seekBar.setValueFrom(0f);
            seekBar.setValueTo(Math.max(1f, maxHeight - minHeight));
            seekBar.setStepSize(1f);
            seekBar.setValue(Math.max(0f, Math.min(maxHeight - minHeight, px - minHeight)));
            seekBar.addOnChangeListener((slider, value, fromUser) -> {
                int newHeight = Math.round(value) + minHeight;
                text.setText(Utils.strFormat("%d" + getString(R.string.px), newHeight));
                setHeight(banner, newHeight);
            });

            rootView.findViewById(R.id.cancel).setOnClickListener(v
                    -> seekBar.setValue(Math.max(0f, Math.min(maxHeight - minHeight, px - minHeight))));

            rootView.findViewById(R.id.restore).setOnClickListener(v
                    -> seekBar.setValue(Math.max(0f, Math.min(maxHeight - minHeight, defaultHeight - minHeight))));

            rootView.findViewById(R.id.done).setOnClickListener(v -> {
                AppSettings.saveBannerSize(Math.round(seekBar.getValue()) + minHeight, getActivity());
                getActivity().finish();
            });

            return rootView;
        }

        private int getAdjustedSize(int px) {
            return Math.round(px / 2.8f);
        }

        private void setHeight(View banner, int px) {
            ViewGroup.LayoutParams layoutParams = banner.getLayoutParams();
            layoutParams.height = getAdjustedSize(px);
            banner.requestLayout();
        }

    }

}
