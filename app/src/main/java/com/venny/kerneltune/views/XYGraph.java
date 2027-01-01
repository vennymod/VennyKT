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
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import com.venny.kerneltune.R;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.ViewUtils;

/**
 * Created by willi on 09.01.16.
 */
public class XYGraph extends View {

    private static final int MAX_POINTS = 25;

    private final Paint mPaintLine;
    private final Paint mPaintEdge;
    private final Paint mPaintGraph;
    private final Paint mPaintGraphStroke;
    private final Path mPathGraph;
    private final boolean mEdgeVisible;
    private final int[] mPercentages = new int[MAX_POINTS];
    private int mStart;
    private int mCount;
    private int state = 1;
    private boolean mIsRTL;

    public XYGraph(Context context) {
        this(context, null);
    }

    public XYGraph(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public XYGraph(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        mPaintLine = new Paint(Paint.ANTI_ALIAS_FLAG);
        mPaintEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
        mPaintGraph = new Paint(Paint.ANTI_ALIAS_FLAG);
        mPaintGraphStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        mPathGraph = new Path();

        mPaintEdge.setStyle(Paint.Style.STROKE);

        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.XYGraph, defStyleAttr, 0);

        int primaryColor = ViewUtils.getColorPrimaryColor(getContext());
        int outlineColor = ViewUtils.getThemeColor(
                getContext(), com.google.android.material.R.attr.colorOutlineVariant);
        mPaintLine.setColor(a.getColor(R.styleable.XYGraph_linecolor, outlineColor));
        mPaintEdge.setColor(a.getColor(R.styleable.XYGraph_edgecolor, outlineColor));
        mPaintEdge.setStrokeWidth(a.getDimension(R.styleable.XYGraph_edgestrokewidth,
                getResources().getDimension(R.dimen.xygraph_edge_stroke_width)));

        int graphColor = a.getColor(R.styleable.XYGraph_graphcolor, primaryColor);

        mPaintGraphStroke.setColor(graphColor);
        mPaintGraphStroke.setStyle(Paint.Style.STROKE);
        mPaintGraphStroke.setStrokeWidth(a.getDimension(R.styleable.XYGraph_graphstrokewidth,
                getResources().getDimension(R.dimen.xygraph_graph_stroke_width)));

        graphColor = Color.argb(120, Color.red(graphColor), Color.green(graphColor), Color.blue(graphColor));

        mPaintGraph.setColor(graphColor);
        mPaintGraph.setStyle(Paint.Style.FILL);
        mPathGraph.setFillType(Path.FillType.EVEN_ODD);

        mEdgeVisible = a.getBoolean(R.styleable.XYGraph_edgevisibile, true);
        mIsRTL = Utils.isRTL(this);

        a.recycle();
    }

    @Override
    public void onRtlPropertiesChanged(int layoutDirection) {
        super.onRtlPropertiesChanged(layoutDirection);
        mIsRTL = layoutDirection == LAYOUT_DIRECTION_RTL;
    }

    public void addPercentage(int percentage) {
        if (percentage < 0 || percentage > 100) {
            throw new IllegalStateException("Percentage can only be between 0 and 100");
        }
        if (mCount < MAX_POINTS) {
            mPercentages[(mStart + mCount) % MAX_POINTS] = percentage;
            mCount++;
        } else {
            mPercentages[mStart] = percentage;
            mStart = (mStart + 1) % MAX_POINTS;
        }
        state++;
        if (state > 4) state = 1;
        invalidate();
    }

    public void clear() {
        mStart = 0;
        mCount = 0;
        state = 1;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getMeasuredWidth();
        int height = getMeasuredHeight();

        for (int i = 1; i < 10; i++) {
            float y = ((float) height / 10) * i;
            canvas.drawLine(0, y, width, y, mPaintLine);
        }

        float offset = (float) width / 6 / 4 * state;
        for (int i = 0; i < 7; i++) {
            float x = ((float) width / 6) * i;
            if (mIsRTL) {
                x += offset;
            } else {
                x -= offset;
            }
            canvas.drawLine(x, 0, x, height, mPaintLine);
        }

        if (mCount > 0) {
            mPathGraph.reset();
            float stepX = (float) width / 24;
            float graphX = mIsRTL
                    ? stepX * (mCount - 1)
                    : width - stepX * (mCount - 1);
            mPathGraph.moveTo(graphX, height);
            float x = graphX;
            for (int i = 0; i < mCount; i++) {
                x = mIsRTL ? graphX - stepX * i : graphX + stepX * i;
                int value = mPercentages[(mStart + i) % MAX_POINTS];
                float y = ((float) (100 - value) / 100) * height;
                mPathGraph.lineTo(x, y);
            }
            mPathGraph.lineTo(x, height);
            mPathGraph.close();

            canvas.drawPath(mPathGraph, mPaintGraph);
            canvas.drawPath(mPathGraph, mPaintGraphStroke);
        }

        if (mEdgeVisible) {
            canvas.drawRect(0, 0, width, height, mPaintEdge);
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredWidth = getResources().getDimensionPixelSize(R.dimen.xygraph_width);
        int desiredHeight = getResources().getDimensionPixelSize(R.dimen.xygraph_height);
        setMeasuredDimension(
                resolveSize(desiredWidth, widthMeasureSpec),
                resolveSize(desiredHeight, heightMeasureSpec));
    }

}
