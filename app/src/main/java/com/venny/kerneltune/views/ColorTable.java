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

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import com.venny.kerneltune.R;

/**
 * Created by willi on 31.05.16.
 */
public class ColorTable extends View {

    private static final int[][] sColors = {
            {
                    Color.parseColor("#000000"), Color.parseColor("#404040"),
                    Color.parseColor("#ed0021"), Color.parseColor("#ef6222"),
                    Color.parseColor("#f5dc2b"), Color.parseColor("#b8ff28"),
                    Color.parseColor("#67ff21")
            },
            {
                    Color.parseColor("#158dd7"), Color.parseColor("#22cdbf"),
                    Color.parseColor("#6da387"), Color.parseColor("#08d04d"),
                    Color.parseColor("#458491"), Color.parseColor("#392069"),
                    Color.parseColor("#8c1e91")
            },
            {
                    Color.parseColor("#ffffff"), Color.parseColor("#808080"),
                    Color.parseColor("#55ff92"), Color.parseColor("#67fffa"),
                    Color.parseColor("#528dfb"), Color.parseColor("#b100fb"),
                    Color.parseColor("#f00071")
            }
    };

    private final Paint mColorPaint;

    public ColorTable(Context context) {
        this(context, null);
    }

    public ColorTable(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ColorTable(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        mColorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float width = getMeasuredWidth();
        float height = getMeasuredHeight();
        float rowHeight = height / sColors.length;

        for (int i = 0; i < sColors.length; i++) {
            float top = rowHeight * i;
            float bottom = rowHeight * (i + 1);
            float colWidth = width / sColors[i].length;
            for (int x = 0; x < sColors[i].length; x++) {
                float left = colWidth * x;
                float right = colWidth * (x + 1);
                mColorPaint.setColor(sColors[i][x]);
                canvas.drawRect(left, top, right, bottom, mColorPaint);
            }
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredWidth = getResources().getDimensionPixelSize(R.dimen.colortable_width);
        int desiredHeight = getResources().getDimensionPixelSize(R.dimen.colortable_height);
        setMeasuredDimension(
                resolveSize(desiredWidth, widthMeasureSpec),
                resolveSize(desiredHeight, heightMeasureSpec));
    }

}
