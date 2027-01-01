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
package com.venny.kerneltune.fragments.other;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.venny.kerneltune.BuildConfig;
import com.venny.kerneltune.R;
import com.venny.kerneltune.fragments.BaseFragment;
import com.venny.kerneltune.fragments.recyclerview.RecyclerViewFragment;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.views.recyclerview.CardView;
import com.venny.kerneltune.views.recyclerview.DescriptionView;
import com.venny.kerneltune.views.recyclerview.RecyclerViewItem;

import java.util.LinkedHashMap;
import java.util.List;

/**
 * Created by willi on 22.07.16.
 */
public class AboutFragment extends RecyclerViewFragment {

    private static final String REPO_URL = "https://github.com/vennymod/VennyKT";
    private static final String MAINTAINER_URL = "https://github.com/lavenly";
    private static final String DONATE_URL = "https://ko-fi.com/lavenly";

    private static final LinkedHashMap<String, String> sCredits = new LinkedHashMap<>();

    static {
        sCredits.put("lavenly,VennyKT maintainer", MAINTAINER_URL);
        sCredits.put("ExtremeXT,hKtweaks (upstream fork)", "https://github.com/ExtremeXT/hKtweaks");
        sCredits.put("corsicanu,hKtweaks (original)", "https://github.com/corsicanu/hKtweaks");
        sCredits.put("MoroGoku,MTweaks", "https://github.com/morogoku/MTweaks-KernelAdiutorMOD");
        sCredits.put("Willi Ye,Kernel Adiutor", "https://github.com/Grarak/KernelAdiutor");
    }

    private static final LinkedHashMap<String, String> sLibraries = new LinkedHashMap<>();

    static {
        sLibraries.put("Google,AndroidX (Core, AppCompat, Preference, ViewPager2)", "https://developer.android.com/jetpack/androidx");
        sLibraries.put("Google,Material Components for Android (Material 3 Expressive)", "https://github.com/material-components/material-components-android");
        sLibraries.put("topjohnwu,libsu (Shell, RootService, NIO)", "https://github.com/topjohnwu/libsu");
    }

    @Override
    protected void init() {
        super.init();

        addViewPagerFragment(new InfoFragment());
    }

    @Override
    protected void addItems(List<RecyclerViewItem> items) {
        CardView about = new CardView(getActivity());
        about.setTitle(getString(R.string.app_name));

        DescriptionView version = new DescriptionView();
        version.setTitle(getString(R.string.app_version));
        version.setSummary("v" + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")");
        about.addItem(version);

        DescriptionView github = new DescriptionView();
        github.setTitle("GitHub");
        github.setSummary(REPO_URL);
        github.setOnItemClickListener(item
                -> Utils.launchUrl(REPO_URL, getActivity()));
        about.addItem(github);

        DescriptionView donate = new DescriptionView();
        donate.setTitle(getString(R.string.donate));
        donate.setSummary(DONATE_URL);
        donate.setOnItemClickListener(item
                -> Utils.launchUrl(DONATE_URL, getActivity()));
        about.addItem(donate);

        about.setFullSpan(true);
        items.add(about);

        CardView creditsCard = new CardView(getActivity());
        creditsCard.setTitle(getString(R.string.credits));

        for (final String credit : sCredits.keySet()) {
            int sep = credit.indexOf(',');
            DescriptionView descriptionView = new DescriptionView();
            descriptionView.setTitle(credit.substring(0, sep));
            descriptionView.setSummary(credit.substring(sep + 1));
            descriptionView.setOnItemClickListener(item
                    -> Utils.launchUrl(sCredits.get(credit), getActivity()));
            creditsCard.addItem(descriptionView);
        }
        creditsCard.setFullSpan(true);
        items.add(creditsCard);

        CardView librariesCard = new CardView(getActivity());
        librariesCard.setTitle(getString(R.string.libraries_used));

        for (final String lib : sLibraries.keySet()) {
            int sep = lib.indexOf(',');
            DescriptionView descriptionView = new DescriptionView();
            descriptionView.setTitle(lib.substring(0, sep));
            descriptionView.setSummary(lib.substring(sep + 1));
            descriptionView.setOnItemClickListener(item
                    -> Utils.launchUrl(sLibraries.get(lib), getActivity()));
            librariesCard.addItem(descriptionView);
        }
        librariesCard.setFullSpan(true);
        items.add(librariesCard);
    }

    public static class InfoFragment extends BaseFragment {
        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater,
                                 @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
            View rootView = inflater.inflate(R.layout.fragment_info, container, false);
            TextView version = rootView.findViewById(R.id.about_version);
            version.setText("v" + BuildConfig.VERSION_NAME);
            View.OnClickListener openRepo = view
                    -> Utils.launchUrl(REPO_URL, getActivity());
            rootView.findViewById(R.id.about_hero_card).setOnClickListener(openRepo);
            return rootView;
        }
    }
}
