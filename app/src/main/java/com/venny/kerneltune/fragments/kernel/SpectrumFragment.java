package com.venny.kerneltune.fragments.kernel;

import android.content.res.ColorStateList;
import androidx.core.content.ContextCompat;

import com.venny.kerneltune.R;
import com.venny.kerneltune.fragments.recyclerview.RecyclerViewFragment;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.ViewUtils;
import com.venny.kerneltune.utils.kernel.spectrum.Spectrum;
import com.venny.kerneltune.views.recyclerview.CardView;
import com.venny.kerneltune.views.recyclerview.DescriptionView;
import com.venny.kerneltune.views.recyclerview.RecyclerViewItem;

import java.util.List;

/**
 * Created by Morogoku on 28/07/2017.
 */

public class SpectrumFragment extends RecyclerViewFragment {

    @Override
    protected void init() {
        super.init();
    }

    private CardView oldCard;
    private DescriptionView oldDesc;


    @Override
    protected void addItems(List<RecyclerViewItem> items) {
        CardView infoCard = new CardView(getActivity());
        infoCard.setExpandable(false);
        infoCard.setFullSpan(true);
        DescriptionView info = new DescriptionView();
        info.setTitle(getString(R.string.spec_title));
        info.setSummary(getString(R.string.spec_info));
        infoCard.addItem(info);
        items.add(infoCard);

        final int selectedBg = ViewUtils.getThemeColor(
                requireContext(), com.google.android.material.R.attr.colorPrimaryContainer);
        final int selectedFg = ViewUtils.getThemeColor(
                requireContext(), com.google.android.material.R.attr.colorOnPrimaryContainer);


        //CardView Balanced
        final CardView card0 = new CardView(getActivity());
        card0.setTitle(getString(R.string.spec_balanced));
        card0.setExpandable(false);

        final DescriptionView desc0 = new DescriptionView();
        desc0.setSummary(getString(R.string.spec_balanced_summary));
        desc0.setDrawable(ContextCompat.getDrawable(getContext(), R.drawable.ic_spectrum_balanced));

        card0.setOnItemClickListener(new CardView.OnItemClickListener() {
            @Override
            public void onClick(RecyclerViewItem item) {
                cardClick(card0, desc0, 0, selectedBg, selectedFg);
            }
        });

        card0.addItem(desc0);
        items.add(card0);


        //CardView Performance
        final CardView card1 = new CardView(getActivity());
        card1.setTitle(getString(R.string.spec_performance));
        card1.setExpandable(false);

        final DescriptionView desc1 = new DescriptionView();
        desc1.setSummary(getString(R.string.spec_performance_summary));
        desc1.setDrawable(ContextCompat.getDrawable(getContext(), R.drawable.ic_spectrum_performance));

        card1.setOnItemClickListener(new CardView.OnItemClickListener() {
            @Override
            public void onClick(RecyclerViewItem item) {
                cardClick(card1, desc1, 1, selectedBg, selectedFg);
            }

        });

        card1.addItem(desc1);
        items.add(card1);


        //CardView Battery
        final CardView card2 = new CardView(getActivity());
        card2.setTitle(getString(R.string.spec_battery));
        card2.setExpandable(false);

        final DescriptionView desc2 = new DescriptionView();
        desc2.setSummary(getString(R.string.spec_battery_summary));
        desc2.setDrawable(ContextCompat.getDrawable(getContext(), R.drawable.ic_spectrum_battery));

        card2.setOnItemClickListener(new CardView.OnItemClickListener() {
            @Override
            public void onClick(RecyclerViewItem item) {
                cardClick(card2, desc2, 2, selectedBg, selectedFg);
            }

        });

        card2.addItem(desc2);
        items.add(card2);


        //CardView Gaming
        final CardView card3 = new CardView(getActivity());
        card3.setTitle(getString(R.string.spec_gaming));
        card3.setExpandable(false);

        final DescriptionView desc3 = new DescriptionView();
        desc3.setSummary(getString(R.string.spec_gaming_summary));
        desc3.setDrawable(ContextCompat.getDrawable(getContext(), R.drawable.ic_spectrum_game));

        card3.setOnItemClickListener(new CardView.OnItemClickListener() {
            @Override
            public void onClick(RecyclerViewItem item) {
                cardClick(card3, desc3, 3, selectedBg, selectedFg);
            }

        });

        card3.addItem(desc3);
        items.add(card3);


        //Detects the selected profile on launch
        int mProfile = AppSettings.getInt("spectrum_profile", 0, getActivity());

        if(mProfile == 0){
            card0.GrxSetInitSelection(true, selectedBg);
            desc0.GrxSetInitSelection(true, selectedFg);
            oldCard = card0;
            oldDesc = desc0;
        } else if(mProfile == 1){
            card1.GrxSetInitSelection(true, selectedBg);
            desc1.GrxSetInitSelection(true, selectedFg);
            oldCard = card1;
            oldDesc = desc1;
        } else if(mProfile == 2){
            card2.GrxSetInitSelection(true, selectedBg);
            desc2.GrxSetInitSelection(true, selectedFg);
            oldCard = card2;
            oldDesc = desc2;
        } else if(mProfile == 3){
            card3.GrxSetInitSelection(true, selectedBg);
            desc3.GrxSetInitSelection(true, selectedFg);
            oldCard = card3;
            oldDesc = desc3;
        }

    }

    // Method that completes card onClick tasks
    private void cardClick(CardView card, DescriptionView desc, int prof, int bgColor, int fgColor) {
        if (oldCard != card && oldDesc != desc) {
            ColorStateList ogColor = card.getCardBackgroundColor();
            ColorStateList odColor = desc.getTextColors();
            card.setCardBackgroundColor(bgColor);
            desc.setTextColor(fgColor);
            if(oldCard != null) oldCard.setCardBackgroundColor(ogColor);
            if(oldDesc != null) oldDesc.setTextColor(odColor);
            Spectrum.setProfile(prof, getActivity());
            oldCard = card;
            oldDesc = desc;
        }
    }
}
