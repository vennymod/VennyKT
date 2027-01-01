/*
 * Copyright (C) 2015-2018 Willi Ye <williye97@gmail.com>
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
package com.venny.kerneltune.views.recyclerview;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.venny.kerneltune.R;
import com.venny.kerneltune.utils.AppSettings;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by willi on 17.04.16.
 */
public class RecyclerViewAdapter extends RecyclerView.Adapter<RecyclerViewAdapter.ItemViewHolder> {

    public interface OnViewChangedListener {
        void viewChanged();
    }

    static class ItemViewHolder extends RecyclerView.ViewHolder {
        RecyclerViewItem boundItem;

        ItemViewHolder(View view) {
            super(view);
        }
    }

    private static class RecyclableType {
        final int layoutRes;
        final boolean cardCompatible;

        RecyclableType(int layoutRes, boolean cardCompatible) {
            this.layoutRes = layoutRes;
            this.cardCompatible = cardCompatible;
        }
    }

    private final List<RecyclerViewItem> mItems;
    private final List<RecyclableType> mRecyclableTypes = new ArrayList<>();
    private final OnViewChangedListener mOnViewChangedListener;
    private Boolean mForceCards;
    private View mFirstItem;

    public RecyclerViewAdapter(List<RecyclerViewItem> items, OnViewChangedListener onViewChangedListener) {
        mItems = items;
        mOnViewChangedListener = onViewChangedListener;
    }

    private boolean isForceCards(ViewGroup parent) {
        if (mForceCards == null) {
            mForceCards = AppSettings.isForceCards(parent.getContext());
        }
        return mForceCards;
    }

    private View wrapInCardIfNeeded(View view, boolean cardCompatible, ViewGroup parent) {
        if (cardCompatible && isForceCards(parent)) {
            MaterialCardView cardView = new MaterialCardView(view.getContext());
            cardView.setShapeAppearanceModel(ShapeAppearanceModel.builder(
                    view.getContext(), R.style.ShapeAppearance_VennyKT_Card, 0).build());
            cardView.setCardElevation(0f);
            cardView.setStrokeWidth(0);
            cardView.setCardBackgroundColor(MaterialColors.getColor(
                    view.getContext(),
                    com.google.android.material.R.attr.colorSurfaceContainerLow,
                    0));
            cardView.setFocusable(false);
            cardView.addView(view);
            return cardView;
        }
        return view;
    }

    @Override
    public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
        RecyclerViewItem item = mItems.get(position);
        if (holder.boundItem != null && holder.boundItem != item) {
            holder.boundItem.onRecycle();
        }
        holder.boundItem = item;
        item.setOnViewChangeListener(mOnViewChangedListener);
        item.onCreateView(holder.itemView);
    }

    @Override
    public void onViewRecycled(@NonNull ItemViewHolder holder) {
        if (holder.boundItem != null) {
            holder.boundItem.onRecycle();
            holder.boundItem = null;
        }
        super.onViewRecycled(holder);
    }

    @Override
    public int getItemCount() {
        return mItems.size();
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType < 0) {
            RecyclableType type = mRecyclableTypes.get(-viewType - 1);
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(type.layoutRes, parent, false);
            view = wrapInCardIfNeeded(view, type.cardCompatible, parent);
            return new ItemViewHolder(view);
        }

        RecyclerViewItem item = mItems.get(viewType);
        View view;
        try {
            view = LayoutInflater.from(parent.getContext())
                    .inflate(item.getLayoutRes(), parent, false);
        } catch (Exception e) {
            throw new IllegalArgumentException("Couldn't inflate " + item.getClass().getSimpleName(), e);
        }
        ViewGroup viewGroup = (ViewGroup) view.getParent();
        if (viewGroup != null) {
            viewGroup.removeView(view);
        }
        view = wrapInCardIfNeeded(view, item.cardCompatible(), parent);
        if (viewType == 0) {
            mFirstItem = view;
        }
        item.setOnViewChangeListener(mOnViewChangedListener);
        item.onCreateHolder(parent, view);

        return new ItemViewHolder(view);
    }

    @Override
    public int getItemViewType(int position) {
        RecyclerViewItem item = mItems.get(position);
        if (item.recyclable() && (!item.cardCompatible() || position != 0)) {
            int layoutRes = item.getLayoutRes();
            boolean cardCompatible = item.cardCompatible();
            for (int i = 0; i < mRecyclableTypes.size(); i++) {
                RecyclableType type = mRecyclableTypes.get(i);
                if (type.layoutRes == layoutRes && type.cardCompatible == cardCompatible) {
                    return -(i + 1);
                }
            }
            mRecyclableTypes.add(new RecyclableType(layoutRes, cardCompatible));
            return -mRecyclableTypes.size();
        }
        return position;
    }

    public View getFirstItem() {
        return mFirstItem;
    }

}
