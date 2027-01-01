package com.venny.kerneltune.views.preference;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.ListPreference;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.venny.kerneltune.R;

public class MaterialListPreference extends ListPreference {

    public MaterialListPreference(@NonNull Context context, @Nullable AttributeSet attrs,
                                  int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    public MaterialListPreference(@NonNull Context context, @Nullable AttributeSet attrs,
                                  int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    public MaterialListPreference(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public MaterialListPreference(@NonNull Context context) {
        super(context);
        init();
    }

    private void init() {
        setLayoutResource(R.layout.preference_material3);
        setWidgetLayoutResource(R.layout.preference_widget_chevron);
    }

    @Override
    protected void onClick() {
        CharSequence[] entries = getEntries();
        CharSequence[] entryValues = getEntryValues();
        if (entries == null || entryValues == null) {
            return;
        }
        int selectedIndex = findIndexOfValue(getValue());
        CharSequence title = getDialogTitle() != null ? getDialogTitle() : getTitle();
        CharSequence negativeText = getNegativeButtonText() != null
                ? getNegativeButtonText()
                : getContext().getString(R.string.cancel);

        new MaterialAlertDialogBuilder(getContext())
                .setTitle(title)
                .setSingleChoiceItems(entries, selectedIndex, (dialog, which) -> {
                    String value = entryValues[which].toString();
                    if (callChangeListener(value)) {
                        setValue(value);
                    }
                    dialog.dismiss();
                })
                .setNegativeButton(negativeText, null)
                .show();
    }
}
