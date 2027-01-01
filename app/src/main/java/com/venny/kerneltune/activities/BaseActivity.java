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

import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Bundle;
import android.os.LocaleList;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.AppBarLayout;
import com.venny.kerneltune.R;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.Themes;
import com.venny.kerneltune.utils.ViewUtils;

import java.util.Locale;

/**
 * Created by willi on 14.04.16.
 */
public abstract class BaseActivity extends AppCompatActivity {

    private int mAppliedThemeRes;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        mAppliedThemeRes = Themes.applyTheme(this);
        boolean isDark = Themes.isDarkTheme(this);
        SystemBarStyle barStyle = isDark
                ? SystemBarStyle.dark(Color.TRANSPARENT)
                : SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT);
        EdgeToEdge.enable(this, barStyle, barStyle);
        super.onCreate(savedInstanceState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Themes.getThemeRes(this) != mAppliedThemeRes) {
            recreate();
        }
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        if (AppSettings.isForceEnglish(newBase)) {
            super.attachBaseContext(wrap(newBase, Locale.US));
        } else {
            super.attachBaseContext(newBase);
        }
    }

    public static ContextWrapper wrap(Context context, Locale newLocale) {
        Resources res = context.getResources();
        Configuration configuration = new Configuration(res.getConfiguration());
        LocaleList localeList = new LocaleList(newLocale);
        LocaleList.setDefault(localeList);
        configuration.setLocales(localeList);
        return new ContextWrapper(context.createConfigurationContext(configuration));
    }

    public AppBarLayout getAppBarLayout() {
        return findViewById(R.id.appbarlayout);
    }

    public Toolbar getToolBar() {
        return findViewById(R.id.toolbar);
    }

    public void initToolBar() {
        Toolbar toolbar = getToolBar();
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            toolbar.setNavigationOnClickListener(v -> finish());
            ActionBar actionBar = getSupportActionBar();
            if (actionBar != null) {
                actionBar.setDisplayHomeAsUpEnabled(true);
            }
        }
    }

    protected void applySystemBarInsets(@Nullable View topView, @Nullable View bottomView) {
        if (topView != null) {
            final int start = topView.getPaddingStart();
            final int top = topView.getPaddingTop();
            final int end = topView.getPaddingEnd();
            final int bottom = topView.getPaddingBottom();
            ViewCompat.setOnApplyWindowInsetsListener(topView, (v, windowInsets) -> {
                Insets insets = windowInsets.getInsets(
                        WindowInsetsCompat.Type.systemBars()
                                | WindowInsetsCompat.Type.displayCutout());
                v.setPaddingRelative(start + insets.left, top + insets.top,
                        end + insets.right, bottom);
                return windowInsets;
            });
            ViewCompat.requestApplyInsets(topView);
        }
        if (bottomView != null) {
            final int start = bottomView.getPaddingStart();
            final int top = bottomView.getPaddingTop();
            final int end = bottomView.getPaddingEnd();
            final int bottom = bottomView.getPaddingBottom();
            ViewCompat.setOnApplyWindowInsetsListener(bottomView, (v, windowInsets) -> {
                Insets insets = windowInsets.getInsets(
                        WindowInsetsCompat.Type.systemBars()
                                | WindowInsetsCompat.Type.displayCutout()
                                | WindowInsetsCompat.Type.ime());
                v.setPaddingRelative(start + insets.left, top,
                        end + insets.right, bottom + insets.bottom);
                return windowInsets;
            });
            ViewCompat.requestApplyInsets(bottomView);
        }
    }

    protected void applyAllSystemBarInsets(@Nullable View target) {
        if (target == null) return;
        final int start = target.getPaddingStart();
        final int top = target.getPaddingTop();
        final int end = target.getPaddingEnd();
        final int bottom = target.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(target, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout()
                            | WindowInsetsCompat.Type.ime());
            v.setPaddingRelative(start + insets.left, top + insets.top,
                    end + insets.right, bottom + insets.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(target);
    }

    protected boolean setStatusBarColor() {
        return false;
    }

    protected int statusBarColor() {
        return ViewUtils.getColorPrimaryDarkColor(this);
    }

}
