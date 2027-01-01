package com.venny.kerneltune.views.preference;

import android.content.Context;
import android.graphics.Rect;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroupAdapter;
import androidx.recyclerview.widget.RecyclerView;

public class PreferenceCardDecoration extends RecyclerView.ItemDecoration {

    private final int mHorizontalMargin;
    private final int mItemGap;
    private final int mGroupGap;
    private final int mBottomPadding;

    public PreferenceCardDecoration(@NonNull Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        mHorizontalMargin = Math.round(16 * density);
        mItemGap = Math.round(2 * density);
        mGroupGap = Math.round(4 * density);
        mBottomPadding = Math.round(16 * density);
    }

    @Override
    public void getItemOffsets(@NonNull Rect outRect, @NonNull View view,
                               @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        RecyclerView.Adapter<?> adapter = parent.getAdapter();
        if (!(adapter instanceof PreferenceGroupAdapter)) {
            return;
        }
        PreferenceGroupAdapter groupAdapter = (PreferenceGroupAdapter) adapter;
        int position = parent.getChildAdapterPosition(view);
        if (position == RecyclerView.NO_POSITION || position >= groupAdapter.getItemCount()) {
            return;
        }
        if (groupAdapter.getItem(position) instanceof PreferenceCategory) {
            return;
        }

        outRect.left = mHorizontalMargin;
        outRect.right = mHorizontalMargin;

        int nextPosition = position + 1;
        if (nextPosition >= groupAdapter.getItemCount()) {
            outRect.bottom = mBottomPadding;
        } else if (groupAdapter.getItem(nextPosition) instanceof PreferenceCategory) {
            outRect.bottom = mGroupGap;
        } else {
            outRect.bottom = mItemGap;
        }
    }
}
