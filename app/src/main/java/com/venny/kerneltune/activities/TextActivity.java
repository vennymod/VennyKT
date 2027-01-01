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
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;
import com.venny.kerneltune.R;
import com.venny.kerneltune.utils.ExpressiveMotion;
import com.venny.kerneltune.utils.Utils;

/**
 * Created by willi on 14.04.16.
 */
public class TextActivity extends BaseActivity {

    public static final String MESSAGE_INTENT = "message_intent";
    public static final String SUMMARY_INTENT = "summary_intent";

    private static final String BUSYBOX_GITHUB_URL =
            "https://github.com/Magisk-Modules-Repo/busybox-ndk";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_text);
        applyAllSystemBarInsets(findViewById(R.id.text_root));

        String message = getIntent().getStringExtra(MESSAGE_INTENT);
        String url = getIntent().getStringExtra(SUMMARY_INTENT);

        TextView messageView = findViewById(R.id.message_text);
        TextView summaryView = findViewById(R.id.recovery_summary);
        MaterialButton helpButton = findViewById(R.id.help_fab);
        MaterialButton retryButton = findViewById(R.id.retry_button);

        if (message != null) {
            messageView.setText(message);
        }

        boolean isNoBusybox = getString(R.string.no_busybox).equals(message);
        if (isNoBusybox) {
            summaryView.setText("Install BusyBox NDK from GitHub, then retry.");
            helpButton.setText("BusyBox on GitHub");
            if (url == null || url.isEmpty()) {
                url = BUSYBOX_GITHUB_URL;
            }
        } else {
            summaryView.setText("Grant root access to VennyKT and retry.");
            helpButton.setText(R.string.help);
        }

        final String targetUrl = url;
        if (targetUrl != null && !targetUrl.isEmpty()) {
            helpButton.setOnClickListener(v -> Utils.launchUrl(targetUrl, TextActivity.this));
        } else {
            helpButton.setVisibility(View.GONE);
        }

        retryButton.setOnClickListener(v -> {
            Intent intent = new Intent(TextActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        ExpressiveMotion.reveal(findViewById(R.id.recovery_icon), 0);
    }

}
