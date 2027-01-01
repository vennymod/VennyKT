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

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.fragment.app.Fragment;

import com.venny.kerneltune.R;
import com.venny.kerneltune.fragments.recyclerview.RecyclerViewFragment;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.ViewUtils;
import com.venny.kerneltune.utils.root.RootFile;
import com.venny.kerneltune.views.dialog.Dialog;
import com.venny.kerneltune.views.recyclerview.DescriptionView;
import com.venny.kerneltune.views.recyclerview.RecyclerViewItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by willi on 04.07.16.
 */
public class FilePickerActivity extends BaseActivity {

    public static final String PATH_INTENT = "path";
    public static final String EXTENSION_INTENT = "extension";
    public static final String RESULT_INTENT = "result";

    private String mPath;
    private String mExtension;
    private FilePickerFragment mFragment;
    private OnBackPressedCallback mBackPressedCallback;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fragments);

        initToolBar();
        applySystemBarInsets(findViewById(R.id.appbarlayout), findViewById(R.id.content_frame));

        mPath = getIntent().getStringExtra(PATH_INTENT);
        mExtension = getIntent().getStringExtra(EXTENSION_INTENT);

        mFragment = (FilePickerFragment) getFragment();
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.content_frame, mFragment, "fragment").commit();

        mBackPressedCallback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (mFragment != null && mFragment.mPath != null && !"/".equals(mFragment.mPath)) {
                    mFragment.mPath = new RootFile(mFragment.mPath).getParentFile().toString();
                    mFragment.reload();
                } else {
                    mBackPressedCallback.setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        };
        getOnBackPressedDispatcher().addCallback(this, mBackPressedCallback);
    }

    private Fragment getFragment() {
        Fragment filePickerFragment = getSupportFragmentManager().findFragmentByTag("fragment");
        if (filePickerFragment == null) {
            filePickerFragment = FilePickerFragment.newInstance(mPath, mExtension);
        }
        return filePickerFragment;
    }

    public static class FilePickerFragment extends RecyclerViewFragment {

        private String mPath;
        private String mExtension;
        private Drawable mDirImage;
        private Drawable mFileImage;
        private Dialog mPickDialog;

        @Override
        protected boolean showViewPager() {
            return false;
        }

        public static FilePickerFragment newInstance(String path, String extension) {
            Bundle args = new Bundle();
            args.putString(PATH_INTENT, path);
            args.putString(EXTENSION_INTENT, extension);
            FilePickerFragment fragment = new FilePickerFragment();
            fragment.setArguments(args);
            return fragment;
        }

        @Override
        protected void init() {
            super.init();
            if (mPath == null) {
                mPath = getArguments().getString(PATH_INTENT);
            }
            if (mExtension == null) {
                mExtension = getArguments().getString(EXTENSION_INTENT);
            }
            int accentColor = ViewUtils.getThemeAccentColor(getContext());
            if (mDirImage == null) {
                mDirImage = DrawableCompat.wrap(
                        ContextCompat.getDrawable(getActivity(), R.drawable.ic_dir).mutate());
                DrawableCompat.setTint(mDirImage, accentColor);
            }
            if (mFileImage == null) {
                mFileImage = DrawableCompat.wrap(
                        ContextCompat.getDrawable(getActivity(), R.drawable.ic_file).mutate());
                DrawableCompat.setTint(mFileImage, ViewUtils.getTextSecondaryColor(getContext()));
            }
            if (mPickDialog != null) {
                mPickDialog.show();
            }

            ActionBar actionBar;
            if ((actionBar = ((FilePickerActivity) getActivity()).getSupportActionBar()) != null) {
                actionBar.setTitle(mPath);
            }
        }

        @Override
        protected void addItems(List<RecyclerViewItem> items) {
            load(items);
        }

        @Override
        protected void postInit() {
            super.postInit();
            ActionBar actionBar;
            if ((actionBar = ((BaseActivity) getActivity()).getSupportActionBar()) != null) {
                actionBar.setTitle(mPath);
            }
        }

        private void reload() {
            clearItems();
            reload(new ReloadHandler());
        }

        private static class ReloadHandler
                extends RecyclerViewFragment.ReloadHandler<FilePickerFragment> {
            @Override
            public void onPostExecute(FilePickerFragment fragment, List<RecyclerViewItem> items) {
                super.onPostExecute(fragment, items);

                BaseActivity activity = (BaseActivity) fragment.getActivity();
                ActionBar actionBar;
                if (activity != null
                        && (actionBar = activity.getSupportActionBar()) != null) {
                    actionBar.setTitle(fragment.mPath);
                }
            }
        }

        @Override
        protected void load(List<RecyclerViewItem> items) {
            super.load(items);

            RootFile path = mPath == null ? new RootFile("/") : new RootFile(mPath);
            if (!path.exists() || !path.isDirectory()) {
                path = new RootFile("/");
            }
            path = path.getRealPath();
            mPath = path.toString();

            if (!path.isDirectory()) {
                mPath = path.getParentFile().toString();
                reload();
                return;
            }
            List<RootFile> dirs = new ArrayList<>();
            List<RootFile> files = new ArrayList<>();
            for (RootFile file : path.listFiles()) {
                if (file.isDirectory()) {
                    dirs.add(file);
                } else {
                    files.add(file);
                }
            }

            final RootFile returnDir = path.getParentFile();
            if (returnDir.isDirectory()) {
                DescriptionView descriptionViewParent = new DescriptionView();
                descriptionViewParent.setSummary("..");
                descriptionViewParent.setDrawable(mDirImage);
                descriptionViewParent.setOnItemClickListener(item -> {
                    mPath = returnDir.toString();
                    reload();
                });

                items.add(descriptionViewParent);
            }

            for (final RootFile dir : dirs) {
                DescriptionView descriptionView = new DescriptionView();
                descriptionView.setSummary(dir.getName());
                descriptionView.setDrawable(mDirImage);
                descriptionView.setOnItemClickListener(item -> {
                    mPath = dir.toString();
                    reload();
                });

                items.add(descriptionView);
            }
            for (final RootFile file : files) {
                DescriptionView descriptionView = new DescriptionView();
                descriptionView.setSummary(file.getName());
                descriptionView.setDrawable(mFileImage);
                descriptionView.setOnItemClickListener(item -> {
                    if (mExtension != null && !mExtension.isEmpty() && file.getName() != null
                            && !file.getName().endsWith(mExtension)) {
                        Utils.toast(getString(R.string.wrong_extension, mExtension), getActivity());
                    } else {
                        mPickDialog =
                                ViewUtils.dialogBuilder(getString(R.string.select_question,
                                        file.getName()),
                                        (dialog, which) -> {
                                        },
                                        (dialog, which) -> {
                                            Intent intent = new Intent();
                                            intent.putExtra(RESULT_INTENT, file.toString());
                                            getActivity().setResult(0, intent);
                                            getActivity().finish();
                                        },
                                        dialog -> mPickDialog = null, getActivity());
                        mPickDialog.show();
                    }
                });

                items.add(descriptionView);
            }
        }
    }

}
