package com.venny.kerneltune.fragments.other;

import androidx.core.content.ContextCompat;

import com.venny.kerneltune.R;
import com.venny.kerneltune.fragments.recyclerview.RecyclerViewFragment;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.views.recyclerview.DescriptionView;
import com.venny.kerneltune.views.recyclerview.ImageView;
import com.venny.kerneltune.views.recyclerview.RecyclerViewItem;
import com.venny.kerneltune.views.recyclerview.CardView;

import java.util.List;
import java.util.Objects;

/**
 * Created by Morogoku on 05/12/2017.
 */

public class DonationFragment extends RecyclerViewFragment {

    private static final String KOFI_URL = "https://ko-fi.com/lavenly";

    @Override
    protected boolean showViewPager() {
        return false;
    }

    @Override
    protected void addItems(List<RecyclerViewItem> items) {

        CardView donate = new CardView(getActivity());
        donate.setTitle(getString(R.string.donation_title));
        donate.setFullSpan(true);

        DescriptionView desc1 = new DescriptionView();
        desc1.setSummary(getString(R.string.donation_summary));
        desc1.setOnItemClickListener(item
                -> Utils.launchUrl(KOFI_URL, Objects.requireNonNull(getActivity())));
        donate.addItem(desc1);

        ImageView img1 = new ImageView();
        img1.setDrawable(ContextCompat.getDrawable(requireContext(), R.drawable.ic_kofi));
        img1.setOnItemClickListener(item
                -> Utils.launchUrl(KOFI_URL, Objects.requireNonNull(getActivity())));
        donate.addItem(img1);
        items.add(donate);

    }
}
