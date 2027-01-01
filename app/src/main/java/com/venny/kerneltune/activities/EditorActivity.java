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
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.google.android.material.textfield.TextInputEditText;
import com.venny.kerneltune.R;
import com.venny.kerneltune.utils.ViewUtils;

/**
 * Created by willi on 01.07.16.
 */
public class EditorActivity extends BaseActivity {

    public static final String TITLE_INTENT = "title";
    public static final String TEXT_INTENT = "text";

    private TextInputEditText mEditText;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editor);

        initToolBar();
        applySystemBarInsets(findViewById(R.id.appbarlayout), findViewById(R.id.editor_scroll));

        String title = getIntent().getStringExtra(TITLE_INTENT);
        ActionBar actionBar = getSupportActionBar();
        if (title != null && actionBar != null) {
            actionBar.setTitle(title);
        }

        mEditText = findViewById(R.id.edittext);
        if (savedInstanceState == null) {
            CharSequence text = getIntent().getCharSequenceExtra(TEXT_INTENT);
            if (text != null) {
                mEditText.append(text);
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        Drawable drawable = ContextCompat.getDrawable(this, R.drawable.ic_save);
        if (drawable != null) {
            drawable = DrawableCompat.wrap(drawable.mutate());
            DrawableCompat.setTint(drawable, ViewUtils.getThemeColor(this,
                    com.google.android.material.R.attr.colorOnSurface));
        }
        MenuItem item = menu.add(0, Menu.FIRST, Menu.FIRST, getString(R.string.save));
        if (drawable != null) {
            item.setIcon(drawable);
        }
        item.setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == Menu.FIRST) {
            Intent intent = new Intent();
            intent.putExtra(TEXT_INTENT, mEditText.getText());
            setResult(0, intent);
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

}
