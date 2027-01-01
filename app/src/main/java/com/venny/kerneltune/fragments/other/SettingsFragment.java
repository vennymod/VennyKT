/*
 * Copyright (C) 2015-2017 Willi Ye <williye97@gmail.com>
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
package com.venny.kerneltune.fragments.other;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.hardware.fingerprint.FingerprintManagerCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroupAdapter;
import androidx.preference.PreferenceScreen;
import androidx.preference.PreferenceViewHolder;
import androidx.preference.SwitchPreferenceCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.loadingindicator.LoadingIndicator;
import com.google.android.material.shape.CornerFamily;
import com.google.android.material.shape.MaterialShapeDrawable;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.venny.kerneltune.R;
import com.venny.kerneltune.activities.BannerResizerActivity;
import com.venny.kerneltune.activities.MainActivity;
import com.venny.kerneltune.activities.NavigationActivity;
import com.venny.kerneltune.activities.ThemeActivity;
import com.venny.kerneltune.services.boot.ApplyOnBootService;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.AppUpdaterTask;
import com.venny.kerneltune.utils.Themes;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.root.RootUtils;
import com.venny.kerneltune.views.preference.MaterialSwitchPreference;
import com.venny.kerneltune.views.preference.PreferenceCardDecoration;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Created by willi on 13.08.16.
 */
public class SettingsFragment extends PreferenceFragmentCompat implements
        Preference.OnPreferenceChangeListener, Preference.OnPreferenceClickListener {

    private static final String KEY_THEME_LAYOUT = "theme_layout";
    private static final String KEY_SECTIONS_ICON = "section_icons";
    private static final String KEY_BANNER_RESIZER = "banner_resizer";
    private static final String KEY_HIDE_BANNER = "hide_banner";
    private static final String KEY_FORCE_ENGLISH = "forceenglish";
    private static final String KEY_RESET_DATA = "reset_data";
    private static final String KEY_UPDATE_NOTIFICATION = "app_update_notif";
    private static final String KEY_CHECK_UPDATE = "check_update";
    private static final String KEY_APPLY_ON_BOOT_CATEGORY = "apply_on_boot_category";
    private static final String KEY_MIUI_AUTOSTART = "miui_autostart";
    private static final String KEY_APPLY_ON_BOOT_TEST = "applyonboottest";
    private static final String KEY_LOGCAT = "logcat";
    private static final String KEY_LAST_KMSG = "lastkmsg";
    private static final String KEY_DMESG = "dmesg";
    private static final String KEY_SECURITY_CATEGORY = "security_category";
    private static final String KEY_SET_PASSWORD = "set_password";
    private static final String KEY_DELETE_PASSWORD = "delete_password";
    private static final String KEY_FINGERPRINT = "fingerprint";
    private static final String KEY_SECTIONS = "sections";

    private static final ExecutorService sExecutor = Executors.newSingleThreadExecutor();

    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private final ActivityResultLauncher<Intent> mThemeLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    Activity activity = getActivity();
                    if (activity instanceof NavigationActivity) {
                        ((NavigationActivity) activity).applyAppearanceChange();
                    } else if (activity != null) {
                        activity.recreate();
                    }
                }
            });

    private Preference mThemeLayout;
    private Preference mFingerprint;
    private M3PreferenceGroupAdapter mAdapter;
    private AppBarLayout mObservedAppBar;
    private View.OnLayoutChangeListener mAppBarLayoutListener;

    private String mLastKmsgPath;
    private String mOldPassword;
    private String mDeletePassword;

    @NonNull
    @Override
    protected RecyclerView.Adapter<?> onCreateAdapter(@NonNull PreferenceScreen preferenceScreen) {
        mAdapter = new M3PreferenceGroupAdapter(preferenceScreen, requireContext());
        return mAdapter;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setDivider(null);
        setDividerHeight(0);
        view.setBackgroundColor(MaterialColors.getColor(
                requireContext(), com.google.android.material.R.attr.colorSurface, 0));

        RecyclerView listView = getListView();
        listView.setClipToPadding(false);
        listView.addItemDecoration(new PreferenceCardDecoration(requireContext()));

        final int baseBottomPadding = listView.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(listView, (v, insets) -> {
            Insets systemBars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(),
                    baseBottomPadding + systemBars.bottom);
            return insets;
        });

        Activity activity = getActivity();
        if (activity instanceof NavigationActivity) {
            NavigationActivity navActivity = (NavigationActivity) activity;
            if (navActivity.usesFixedNavigationAppBar()) {
                listView.setPadding(listView.getPaddingLeft(), dp(12),
                        listView.getPaddingRight(), listView.getPaddingBottom());
            } else {
                AppBarLayout appBarLayout = navActivity.getAppBarLayout();
                if (appBarLayout != null) {
                    mObservedAppBar = appBarLayout;
                    int extraTop = dp(8);
                    mAppBarLayoutListener = (v, left, top, right, bottom,
                                             oldLeft, oldTop, oldRight, oldBottom) -> {
                        if (!isAdded()) {
                            return;
                        }
                        int targetTop = v.getHeight() + extraTop;
                        if (listView.getPaddingTop() != targetTop) {
                            listView.setPadding(listView.getPaddingLeft(), targetTop,
                                    listView.getPaddingRight(), listView.getPaddingBottom());
                        }
                    };
                    appBarLayout.addOnLayoutChangeListener(mAppBarLayoutListener);
                    appBarLayout.post(() -> {
                        if (!isAdded()) {
                            return;
                        }
                        int targetTop = appBarLayout.getHeight() + extraTop;
                        if (listView.getPaddingTop() != targetTop) {
                            listView.setPadding(listView.getPaddingLeft(), targetTop,
                                    listView.getPaddingRight(), listView.getPaddingBottom());
                        }
                    });
                }
            }
        }
    }

    @Override
    public void onDestroyView() {
        if (mObservedAppBar != null && mAppBarLayoutListener != null) {
            mObservedAppBar.removeOnLayoutChangeListener(mAppBarLayoutListener);
        }
        mObservedAppBar = null;
        mAppBarLayoutListener = null;
        mAdapter = null;
        super.onDestroyView();
    }

    @Override
    public void onResume() {
        super.onResume();
        updateThemeLayoutSummary();
        syncSectionPreferences();
        if (mOldPassword != null) {
            editPasswordDialog(mOldPassword);
        }
        if (mDeletePassword != null) {
            deletePasswordDialog(mDeletePassword);
        }
    }

    @Override
    public void onCreatePreferences(Bundle bundle, String s) {
        setPreferencesFromResource(R.xml.settings, s);

        mThemeLayout = findPreference(KEY_THEME_LAYOUT);
        if (mThemeLayout != null) {
            mThemeLayout.setOnPreferenceClickListener(this);
            updateThemeLayoutSummary();
        }

        SwitchPreferenceCompat forceEnglish = findPreference(KEY_FORCE_ENGLISH);
        if (forceEnglish != null) {
            if (Resources.getSystem().getConfiguration().getLocales().get(0).getLanguage().startsWith("en")) {
                PreferenceCategory appearance = findPreference("appearance");
                if (appearance != null) {
                    appearance.removePreference(forceEnglish);
                }
            } else {
                forceEnglish.setOnPreferenceChangeListener(this);
            }
        }

        bindClick(KEY_RESET_DATA);
        bindChange(KEY_UPDATE_NOTIFICATION);
        bindClick(KEY_CHECK_UPDATE);
        bindClick(KEY_BANNER_RESIZER);
        bindChange(KEY_HIDE_BANNER);
        bindChange(KEY_SECTIONS_ICON);
        bindClick(KEY_APPLY_ON_BOOT_TEST);
        bindClick(KEY_LOGCAT);
        bindClick(KEY_DMESG);
        bindClick(KEY_SET_PASSWORD);
        bindClick(KEY_DELETE_PASSWORD);

        Preference miuiAutostart = findPreference(KEY_MIUI_AUTOSTART);
        if (miuiAutostart != null) {
            if (Utils.isMiuiOrHyperOs()) {
                miuiAutostart.setOnPreferenceClickListener(this);
            } else {
                PreferenceCategory applyCategory = findPreference(KEY_APPLY_ON_BOOT_CATEGORY);
                if (applyCategory != null) {
                    applyCategory.removePreference(miuiAutostart);
                }
            }
        }

        Preference lastKmsg = findPreference(KEY_LAST_KMSG);
        if (lastKmsg != null) {
            lastKmsg.setVisible(false);
            lastKmsg.setOnPreferenceClickListener(this);
            sExecutor.execute(() -> {
                String path = null;
                if (Utils.existFile("/proc/last_kmsg")) {
                    path = "/proc/last_kmsg";
                } else if (Utils.existFile("/sys/fs/pstore/console-ramoops")) {
                    path = "/sys/fs/pstore/console-ramoops";
                }
                if (path != null) {
                    final String detectedPath = path;
                    mMainHandler.post(() -> {
                        if (!isAdded()) {
                            return;
                        }
                        mLastKmsgPath = detectedPath;
                        lastKmsg.setVisible(true);
                        refreshAdapterCards();
                    });
                }
            });
        }

        mFingerprint = findPreference(KEY_FINGERPRINT);
        if (mFingerprint != null) {
            if (!FingerprintManagerCompat.from(requireContext()).isHardwareDetected()) {
                PreferenceCategory security = findPreference(KEY_SECURITY_CATEGORY);
                if (security != null) {
                    security.removePreference(mFingerprint);
                }
                mFingerprint = null;
            } else {
                mFingerprint.setEnabled(!AppSettings.getPassword(requireContext()).isEmpty());
            }
        }

        syncSectionPreferences();
    }

    private void syncSectionPreferences() {
        Activity host = getActivity();
        PreferenceCategory sectionsCategory = findPreference(KEY_SECTIONS);
        if (!(host instanceof NavigationActivity) || sectionsCategory == null) {
            return;
        }
        NavigationActivity activity = (NavigationActivity) host;
        List<NavigationActivity.NavigationFragment> expected = new ArrayList<>();
        for (NavigationActivity.NavigationFragment navigationFragment : activity.getFragments()) {
            Class<? extends Fragment> fragmentClass = navigationFragment.mFragmentClass;
            if (fragmentClass != null && fragmentClass != SettingsFragment.class) {
                expected.add(navigationFragment);
            }
        }

        boolean matches = sectionsCategory.getPreferenceCount() == expected.size();
        if (matches) {
            for (int i = 0; i < expected.size(); i++) {
                String expectedKey = expected.get(i).mFragmentClass.getSimpleName() + "_enabled";
                if (!expectedKey.equals(sectionsCategory.getPreference(i).getKey())) {
                    matches = false;
                    break;
                }
            }
        }
        if (matches) {
            return;
        }

        sectionsCategory.removeAll();
        Context context = requireContext();
        for (NavigationActivity.NavigationFragment navigationFragment : expected) {
            Class<? extends Fragment> fragmentClass = navigationFragment.mFragmentClass;
            MaterialSwitchPreference switchPreference = new MaterialSwitchPreference(context);
            switchPreference.setTitle(getString(navigationFragment.mId));
            switchPreference.setKey(fragmentClass.getSimpleName() + "_enabled");
            switchPreference.setChecked(AppSettings.isFragmentEnabled(fragmentClass, context));
            switchPreference.setIconSpaceReserved(false);
            switchPreference.setOnPreferenceChangeListener(this);
            switchPreference.setPersistent(true);
            sectionsCategory.addPreference(switchPreference);
        }
        refreshAdapterCards();
    }

    private void refreshAdapterCards() {
        if (mAdapter == null || getView() == null) {
            return;
        }
        getListView().post(() -> {
            if (mAdapter != null && isAdded()) {
                mAdapter.notifyItemRangeChanged(0, mAdapter.getItemCount());
            }
        });
    }

    private void bindClick(String key) {
        Preference pref = findPreference(key);
        if (pref != null) {
            pref.setOnPreferenceClickListener(this);
        }
    }

    private void bindChange(String key) {
        Preference pref = findPreference(key);
        if (pref != null) {
            pref.setOnPreferenceChangeListener(this);
        }
    }

    private void updateThemeLayoutSummary() {
        if (mThemeLayout == null || !isAdded()) {
            return;
        }
        Context context = requireContext();
        String mode = getModeLabel(Themes.getThemeMode(context));
        String palette = getPaletteLabel(Themes.getPalette(context));
        mThemeLayout.setSummary(mode + " · " + palette);
    }

    private String getModeLabel(String mode) {
        switch (Themes.resolveThemeMode(mode)) {
            case Themes.MODE_LIGHT:
                return getString(R.string.theme_mode_light);
            case Themes.MODE_DARK:
                return getString(R.string.theme_mode_dark);
            case Themes.MODE_AMOLED:
                return getString(R.string.theme_mode_amoled);
            case Themes.MODE_SYSTEM:
            default:
                return getString(R.string.theme_mode_system);
        }
    }

    private String getPaletteLabel(String palette) {
        switch (Themes.resolvePalette(palette)) {
            case Themes.PALETTE_DYNAMIC:
                return getString(R.string.theme_palette_dynamic);
            case Themes.PALETTE_TEAL:
                return getString(R.string.theme_palette_teal);
            case Themes.PALETTE_VIOLET:
                return getString(R.string.theme_palette_violet);
            case Themes.PALETTE_ROSE:
                return getString(R.string.theme_palette_rose);
            case Themes.PALETTE_EMERALD:
                return getString(R.string.theme_palette_emerald);
            case Themes.PALETTE_INDIGO:
            default:
                return getString(R.string.theme_palette_indigo);
        }
    }

    private void restartMainAtSettings() {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }
        activity.finish();
        Intent intent = new Intent(activity, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra(NavigationActivity.INTENT_SECTION,
                SettingsFragment.class.getCanonicalName());
        startActivity(intent);
    }

    @Override
    public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {
        String key = preference.getKey();
        switch (key) {
            case KEY_UPDATE_NOTIFICATION:
                if (newValue instanceof Boolean) {
                    AppSettings.saveBoolean("show_update_notif", (boolean) newValue, requireContext());
                }
                return true;
            case KEY_FORCE_ENGLISH:
                restartMainAtSettings();
                return true;
            case KEY_HIDE_BANNER:
                return true;
            case KEY_SECTIONS_ICON:
                if (getActivity() instanceof NavigationActivity) {
                    ((NavigationActivity) getActivity()).appendFragments();
                }
                return true;
            default:
                if (key.endsWith("_enabled")) {
                    if (getActivity() instanceof NavigationActivity) {
                        ((NavigationActivity) getActivity()).appendFragments();
                    }
                    return true;
                }
                break;
        }
        return false;
    }

    private static class MessengerHandler extends Handler {
        private final Context mContext;

        private MessengerHandler(Context context) {
            super(Looper.getMainLooper());
            mContext = context.getApplicationContext();
        }

        @Override
        public void handleMessage(@NonNull Message msg) {
            super.handleMessage(msg);
            if (msg.arg1 == 1) {
                Utils.toast(R.string.nothing_apply, mContext);
            }
        }
    }

    @Override
    public boolean onPreferenceClick(@NonNull Preference preference) {
        Context context = requireContext();
        String key = preference.getKey();
        switch (key) {
            case KEY_THEME_LAYOUT:
                mThemeLauncher.launch(new Intent(context, ThemeActivity.class));
                return true;
            case KEY_MIUI_AUTOSTART:
                Utils.openMiuiAutostartSettings(context);
                return true;
            case KEY_RESET_DATA:
                resetDataDialog();
                return true;
            case KEY_CHECK_UPDATE:
                AppUpdaterTask.appCheckDialogAllways(getActivity());
                return true;
            case KEY_BANNER_RESIZER:
                Intent intent = new Intent(context, BannerResizerActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                return true;
            case KEY_APPLY_ON_BOOT_TEST:
                if (Utils.isServiceRunning(ApplyOnBootService.class, context)) {
                    Utils.toast(R.string.apply_on_boot_running, context);
                } else {
                    Intent serviceIntent = new Intent(context, ApplyOnBootService.class);
                    serviceIntent.putExtra("messenger", new Messenger(new MessengerHandler(context)));
                    Utils.startService(context, serviceIntent);
                }
                return true;
            case KEY_LOGCAT:
                new Execute(context).execute("logcat -d > /sdcard/logcat.txt");
                return true;
            case KEY_LAST_KMSG:
                if (mLastKmsgPath != null) {
                    new Execute(context).execute("cat " + mLastKmsgPath + " > /sdcard/last_kmsg.txt");
                }
                return true;
            case KEY_DMESG:
                new Execute(context).execute("dmesg > /sdcard/dmesg.txt");
                return true;
            case KEY_SET_PASSWORD:
                editPasswordDialog(AppSettings.getPassword(context));
                return true;
            case KEY_DELETE_PASSWORD:
                deletePasswordDialog(AppSettings.getPassword(context));
                return true;
        }
        return false;
    }

    private static class Execute {
        private final AlertDialog mDialog;
        private final Handler mMainHandler = new Handler(Looper.getMainLooper());

        private Execute(Context context) {
            int padding = Math.round(context.getResources().getDimension(R.dimen.dialog_padding));
            LinearLayout content = new LinearLayout(context);
            content.setOrientation(LinearLayout.HORIZONTAL);
            content.setGravity(Gravity.CENTER_VERTICAL);
            content.setPadding(padding, padding, padding, padding);

            LoadingIndicator indicator = new LoadingIndicator(context);
            content.addView(indicator);

            TextView label = new TextView(context);
            label.setText(R.string.executing);
            label.setPadding(padding, 0, 0, 0);
            content.addView(label);

            mDialog = new MaterialAlertDialogBuilder(context)
                    .setView(content)
                    .setCancelable(false)
                    .create();
        }

        private void execute(String command) {
            mDialog.show();
            sExecutor.execute(() -> {
                RootUtils.runCommand(command);
                mMainHandler.post(() -> {
                    if (mDialog.isShowing()) {
                        mDialog.dismiss();
                    }
                });
            });
        }
    }

    private void resetDataDialog() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.reset_data_title)
                .setMessage(R.string.reset_data_dialog1)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.ok, (dialog, id) -> sExecutor.execute(() -> {
                    RootUtils.runCommand("rm -rf /data/.vennykt");
                    RootUtils.runCommand("pm clear com.venny.kerneltune");
                }))
                .show();
    }

    private TextInputLayout createPasswordInputLayout(Context context, @StringRes int hintRes,
                                                      int bottomMargin) {
        TextInputLayout inputLayout = new TextInputLayout(
                context, null, com.google.android.material.R.attr.textInputOutlinedStyle);
        inputLayout.setHint(getString(hintRes));
        inputLayout.setEndIconMode(TextInputLayout.END_ICON_PASSWORD_TOGGLE);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = bottomMargin;
        inputLayout.setLayoutParams(params);

        TextInputEditText editText = new TextInputEditText(inputLayout.getContext());
        editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        inputLayout.addView(editText);
        return inputLayout;
    }

    private static String textOf(@Nullable TextInputEditText editText) {
        if (editText == null || editText.getText() == null) {
            return "";
        }
        return editText.getText().toString();
    }

    private void editPasswordDialog(final String oldPass) {
        mOldPassword = oldPass;
        Context context = requireContext();

        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(getResources().getDimension(R.dimen.dialog_padding));
        linearLayout.setPadding(padding, padding, padding, 0);
        int fieldGap = dp(12);

        TextInputEditText oldPassword = null;
        if (!oldPass.isEmpty()) {
            TextInputLayout oldLayout = createPasswordInputLayout(
                    context, R.string.old_password, fieldGap);
            oldPassword = (TextInputEditText) oldLayout.getEditText();
            linearLayout.addView(oldLayout);
        }

        TextInputLayout newLayout = createPasswordInputLayout(
                context, R.string.new_password, fieldGap);
        final TextInputEditText newPassword = (TextInputEditText) newLayout.getEditText();
        linearLayout.addView(newLayout);

        TextInputLayout confirmLayout = createPasswordInputLayout(
                context, R.string.confirm_new_password, 0);
        final TextInputEditText confirmNewPassword = (TextInputEditText) confirmLayout.getEditText();
        linearLayout.addView(confirmLayout);

        final TextInputEditText oldPasswordField = oldPassword;
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.set_password)
                .setView(linearLayout)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.ok, (dialogInterface, i) -> {
                    String newValue = textOf(newPassword);
                    if (!oldPass.isEmpty()
                            && !textOf(oldPasswordField).equals(Utils.decodeString(oldPass))) {
                        Utils.toast(getString(R.string.old_password_wrong), context);
                        return;
                    }
                    if (newValue.isEmpty()) {
                        Utils.toast(getString(R.string.password_empty), context);
                        return;
                    }
                    if (!newValue.equals(textOf(confirmNewPassword))) {
                        Utils.toast(getString(R.string.password_not_match), context);
                        return;
                    }
                    if (newValue.length() > 32) {
                        Utils.toast(getString(R.string.password_too_long), context);
                        return;
                    }
                    AppSettings.savePassword(Utils.encodeString(newValue), context);
                    if (mFingerprint != null) {
                        mFingerprint.setEnabled(true);
                    }
                })
                .setOnDismissListener(dialogInterface -> mOldPassword = null)
                .show();
    }

    private void deletePasswordDialog(final String password) {
        Context context = requireContext();
        if (password.isEmpty()) {
            Utils.toast(getString(R.string.set_password_first), context);
            return;
        }

        mDeletePassword = password;

        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(getResources().getDimension(R.dimen.dialog_padding));
        linearLayout.setPadding(padding, padding, padding, 0);

        TextInputLayout passwordLayout = createPasswordInputLayout(context, R.string.password, 0);
        final TextInputEditText passwordInput = (TextInputEditText) passwordLayout.getEditText();
        linearLayout.addView(passwordLayout);

        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.delete_password)
                .setView(linearLayout)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.ok, (dialogInterface, i) -> {
                    if (!textOf(passwordInput).equals(Utils.decodeString(password))) {
                        Utils.toast(getString(R.string.password_wrong), context);
                        return;
                    }
                    AppSettings.resetPassword(context);
                    if (mFingerprint != null) {
                        mFingerprint.setEnabled(false);
                    }
                })
                .setOnDismissListener(dialogInterface -> mDeletePassword = null)
                .show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class M3PreferenceGroupAdapter extends PreferenceGroupAdapter {

        private final int mSurfaceColor;
        private final int mRippleColor;
        private final float mOuterRadius;
        private final float mInnerRadius;

        M3PreferenceGroupAdapter(@NonNull PreferenceScreen preferenceScreen,
                                 @NonNull Context context) {
            super(preferenceScreen);
            float density = context.getResources().getDisplayMetrics().density;
            mSurfaceColor = MaterialColors.getColor(
                    context, com.google.android.material.R.attr.colorSurfaceContainerLow, 0);
            mRippleColor = MaterialColors.getColor(
                    context, androidx.appcompat.R.attr.colorControlHighlight, 0);
            mOuterRadius = 20f * density;
            mInnerRadius = 4f * density;
        }

        @Override
        public void onBindViewHolder(@NonNull PreferenceViewHolder holder, int position) {
            super.onBindViewHolder(holder, position);
            Preference current = getItem(position);
            if (current instanceof PreferenceCategory) {
                holder.itemView.setBackground(null);
                return;
            }
            boolean isFirst = position == 0 || getItem(position - 1) instanceof PreferenceCategory;
            boolean isLast = position == getItemCount() - 1
                    || getItem(position + 1) instanceof PreferenceCategory;
            applyCardBackground(holder.itemView, isFirst, isLast);
        }

        private void applyCardBackground(@NonNull View view, boolean isFirst, boolean isLast) {
            float topRadius = isFirst ? mOuterRadius : mInnerRadius;
            float bottomRadius = isLast ? mOuterRadius : mInnerRadius;
            ShapeAppearanceModel shapeModel = ShapeAppearanceModel.builder()
                    .setTopLeftCorner(CornerFamily.ROUNDED, topRadius)
                    .setTopRightCorner(CornerFamily.ROUNDED, topRadius)
                    .setBottomRightCorner(CornerFamily.ROUNDED, bottomRadius)
                    .setBottomLeftCorner(CornerFamily.ROUNDED, bottomRadius)
                    .build();

            MaterialShapeDrawable background = new MaterialShapeDrawable(shapeModel);
            background.setFillColor(ColorStateList.valueOf(mSurfaceColor));

            MaterialShapeDrawable mask = new MaterialShapeDrawable(shapeModel);
            mask.setFillColor(ColorStateList.valueOf(Color.WHITE));

            view.setBackground(new RippleDrawable(
                    ColorStateList.valueOf(mRippleColor), background, mask));
        }
    }
}
