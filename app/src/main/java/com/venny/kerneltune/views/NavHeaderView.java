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
package com.venny.kerneltune.views;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewAnimationUtils;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;

import com.google.android.material.imageview.ShapeableImageView;
import com.venny.kerneltune.R;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.ExpressiveMotion;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.ViewUtils;
import com.venny.kerneltune.views.dialog.Dialog;

import java.io.IOException;
import java.io.InputStream;

/**
 * Created by willi on 28.12.15.
 */
public class NavHeaderView extends LinearLayout {

    private interface Callback {
        void setImage(Uri uri) throws IOException;

        void animate();
    }

    private static Callback sCallback;
    private final ShapeableImageView mImage;

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        sCallback = null;
    }

    public NavHeaderView(Context context) {
        this(context, null);
    }

    public NavHeaderView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public NavHeaderView(final Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        sCallback = new Callback() {
            @Override
            public void setImage(Uri uri) throws IOException {
                NavHeaderView.this.setImage(uri);
            }

            @Override
            public void animate() {
                animateBg();
            }
        };

        LayoutInflater.from(context).inflate(R.layout.nav_header_view, this);
        mImage = findViewById(R.id.nav_header_pic);

        View scrim = findViewById(R.id.nav_header_scrim);
        if (scrim != null) {
            GradientDrawable gradient = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{Color.TRANSPARENT, Color.parseColor("#B3000000")});
            scrim.setBackground(gradient);
        }

        loadHeaderImage(context);

        findViewById(R.id.nav_header_fab).setOnClickListener(v
                -> new Dialog(context).setItems(v.getResources()
                        .getStringArray(R.array.main_header_picture_items),
                (dialog, which) -> {
                    switch (which) {
                        case 0:
                            v.getContext().startActivity(new Intent(v.getContext(),
                                    MainHeaderActivity.class));
                            break;
                        case 1:
                            AppSettings.resetPreviewPicture(getContext());
                            AppSettings.setPreviewPictureEmpty(true, context);
                            mImage.setImageResource(R.drawable.venny_banner);
                            animateBg();
                            break;
                    }
                }).show());
    }

    private void loadHeaderImage(Context context) {
        String uri = AppSettings.getPreviewPicture(context);
        if (uri != null && !uri.isEmpty() && !AppSettings.isPreviewPictureEmpty(context)) {
            try {
                setImage(Uri.parse(uri));
                return;
            } catch (IOException | SecurityException e) {
                e.printStackTrace();
            }
        }
        mImage.setImageResource(R.drawable.venny_banner);
    }

    public static class MainHeaderActivity extends Activity {
        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);

            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(intent, getString(R.string.select_picture)), 0);
        }

        @Override
        protected void onActivityResult(final int requestCode, final int resultCode, final Intent data) {
            super.onActivityResult(requestCode, resultCode, data);
            if (resultCode == RESULT_OK && requestCode == 0 && data != null) {
                Uri selectedImageUri = data.getData();
                if (selectedImageUri != null && sCallback != null) {
                    try {
                        sCallback.setImage(selectedImageUri);
                        AppSettings.savePreviewPicture(selectedImageUri.toString(), this);
                        AppSettings.setPreviewPictureEmpty(false, this);
                        sCallback.animate();
                    } catch (IOException | SecurityException e) {
                        e.printStackTrace();
                        Utils.toast(R.string.went_wrong, MainHeaderActivity.this);
                    }
                }
            }
            finish();
        }
    }

    public void animateBg() {
        if (!ExpressiveMotion.areAnimationsEnabled() || !mImage.isAttachedToWindow()) {
            mImage.setVisibility(VISIBLE);
            return;
        }
        int cx = mImage.getWidth();
        int cy = mImage.getHeight();
        float finalRadius = (float) Math.hypot(cx, cy);

        Animator animator = ViewAnimationUtils.createCircularReveal(mImage, cx, cy, 0f, finalRadius);
        animator.setDuration(ExpressiveMotion.getMediumDuration(mImage.getContext()));
        animator.setInterpolator(ExpressiveMotion.getEmphasizedDecelerate(mImage.getContext()));
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationStart(Animator animation) {
                mImage.setVisibility(VISIBLE);
            }
        });
        mImage.setVisibility(INVISIBLE);
        animator.start();
    }

    public void setImage(Uri uri) throws IOException, NullPointerException {
        String selectedImagePath = null;
        try {
            selectedImagePath = Utils.getPath(uri, mImage.getContext());
        } catch (Exception ignored) {
        }
        Bitmap bitmap;
        if ((bitmap = selectedImagePath != null ? BitmapFactory.decodeFile(selectedImagePath) :
                uriToBitmap(uri, mImage.getContext())) != null) {
            mImage.setImageBitmap(ViewUtils.scaleDownBitmap(bitmap, 1024, 1024));
        } else {
            throw new NullPointerException("Getting Bitmap failed");
        }
    }

    private static Bitmap uriToBitmap(Uri uri, Context context) throws IOException {
        context.getContentResolver()
                .takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStream != null) {
                return BitmapFactory.decodeStream(inputStream);
            }
        }
        throw new IOException();
    }

}
