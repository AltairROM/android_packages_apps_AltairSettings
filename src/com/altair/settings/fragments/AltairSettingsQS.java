/*
 * SPDX-FileCopyrightText: Altair ROM Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.altair.settings.fragments;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.SearchIndexableResource;
import android.provider.Settings;
import android.view.View;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.SwitchPreferenceCompat;

import com.altair.settings.fragments.quicksettings.ShadeLayoutSettings;
import com.altair.settings.utils.DeviceUtils;
import com.android.internal.logging.nano.MetricsProto;
import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

import java.util.Arrays;
import java.util.List;

import lineageos.preference.LineageSecureSettingListPreference;
import lineageos.preference.LineageSecureSettingSwitchPreference;
import lineageos.preference.LineageSystemSettingListPreference;
import lineageos.providers.LineageSettings;

@SearchIndexable(forTarget = SearchIndexable.ALL & ~SearchIndexable.ARC)
public class AltairSettingsQS extends DashboardFragment implements
        Preference.OnPreferenceChangeListener {
    private static final String TAG = "AltairSettingsQS";

    private static final String QS_HEADER_CATEGORY = "qs_header_category";
    private static final String QS_TILE_ACTIONS_CATEGORY = "qs_tile_actions_category";

    private static final String KEY_QUICK_PULLDOWN = "qs_quick_pulldown";
    private static final String KEY_SHOW_BRIGHTNESS_SLIDER = "qs_show_brightness_slider";
    private static final String KEY_BRIGHTNESS_SLIDER_POSITION = "qs_brightness_slider_position";
    private static final String KEY_BRIGHTNESS_SLIDER_HAPTIC = "qs_brightness_slider_haptic";
    private static final String KEY_SHOW_AUTO_BRIGHTNESS = "qs_show_auto_brightness";
    private static final String KEY_QS_TILE_HAPTIC = "qs_tile_haptic";
    private static final String KEY_QS_PANEL_STYLE = "qs_panel_style";
    private static final String KEY_QS_TILE_SHAPE = "qs_tile_shape";
    private static final String KEY_QS_TILE_ICON_SHAPE = "qs_tile_icon_shape";
    private static final String KEY_QS_TILE_LABEL_HIDE = "qs_tile_label_hide";
    private static final String KEY_SHADE_LAYOUT = "shade_layout";

    private static final int PULLDOWN_DIR_NONE = 0;
    private static final int PULLDOWN_DIR_RIGHT = 1;
    private static final int PULLDOWN_DIR_LEFT = 2;
    private static final int PULLDOWN_DIR_ALWAYS = 3;

    private LineageSystemSettingListPreference mQuickPulldown;
    private LineageSecureSettingSwitchPreference mShowBrightnessSlider;
    private LineageSecureSettingListPreference mBrightnessSliderPosition;
    private LineageSecureSettingSwitchPreference mShowAutoBrightness;
    private Preference mBrightnessSliderHaptic;
    private Preference mQsTileHaptic;
    private ListPreference mQsPanelStyle;
    private Preference mQsTileShape;
    private Preference mQsTileIconShape;
    private SwitchPreferenceCompat mQsTileLabelHide;
    private Preference mShadeLayout;

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.altair_settings_qs;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final Context mContext = getActivity().getApplicationContext();
        final ContentResolver resolver = mContext.getContentResolver();

        PreferenceCategory headerCategory = findPreference(QS_HEADER_CATEGORY);
        PreferenceCategory tileActionsCategory = findPreference(QS_TILE_ACTIONS_CATEGORY);

        mBrightnessSliderHaptic = findPreference(KEY_BRIGHTNESS_SLIDER_HAPTIC);
        mQsTileHaptic = findPreference(KEY_QS_TILE_HAPTIC);

        mQuickPulldown = findPreference(KEY_QUICK_PULLDOWN);
        mQuickPulldown.setOnPreferenceChangeListener(this);
        updateQuickPulldownSummary(mQuickPulldown.getIntValue(0));
        if (Settings.System.getIntForUser(mContext.getContentResolver(),
                Settings.System.QS_DUAL_SHADE, 0, UserHandle.USER_CURRENT) != 0) {
            mQuickPulldown.setEnabled(false);
            mQuickPulldown.setSummary(R.string.shade_layout_quick_pulldown_unavailable);
        }

        mShowBrightnessSlider = findPreference(KEY_SHOW_BRIGHTNESS_SLIDER);
        mShowBrightnessSlider.setOnPreferenceChangeListener(this);
        boolean showSlider = LineageSettings.Secure.getIntForUser(resolver,
                LineageSettings.Secure.QS_SHOW_BRIGHTNESS_SLIDER, 1, UserHandle.USER_CURRENT) != 0;

        mBrightnessSliderPosition = findPreference(KEY_BRIGHTNESS_SLIDER_POSITION);
        mBrightnessSliderPosition.setEnabled(showSlider);

        boolean hapticAvailable = DeviceUtils.hasVibrator(mContext);
        if (hapticAvailable) {
            mBrightnessSliderHaptic.setEnabled(showSlider);
        } else {
            headerCategory.removePreference(mBrightnessSliderHaptic);
            tileActionsCategory.removePreference(mQsTileHaptic);
        }

        mShowAutoBrightness = findPreference(KEY_SHOW_AUTO_BRIGHTNESS);
        boolean automaticAvailable = mContext.getResources().getBoolean(
                com.android.internal.R.bool.config_automatic_brightness_available);
        if (automaticAvailable) {
            mShowAutoBrightness.setEnabled(showSlider);
        } else {
            headerCategory.removePreference(mShowAutoBrightness);
        }

        mQsPanelStyle = findPreference(KEY_QS_PANEL_STYLE);
        mQsPanelStyle.setOnPreferenceChangeListener(this);
        mQsTileShape = findPreference(KEY_QS_TILE_SHAPE);
        mQsTileIconShape = findPreference(KEY_QS_TILE_ICON_SHAPE);
        mQsTileLabelHide = findPreference(KEY_QS_TILE_LABEL_HIDE);

        int panelStyle = Settings.System.getIntForUser(resolver,
                Settings.System.QS_PANEL_STYLE, 0, UserHandle.USER_CURRENT);
        updatePanelStylePrefs(panelStyle);

        mShadeLayout = findPreference(KEY_SHADE_LAYOUT);
    }

    private void updatePanelStylePrefs(int panelStyle) {
        boolean isClassic = panelStyle == 1;

        if (mQsTileShape != null) {
            mQsTileShape.setVisible(!isClassic);
        }
        if (mQsTileIconShape != null) {
            mQsTileIconShape.setVisible(isClassic);
        }
        if (mQsTileLabelHide != null) {
            mQsTileLabelHide.setVisible(isClassic);
        }
    }

    @Override
    public int getMetricsCategory() {
        return MetricsProto.MetricsEvent.ALTAIR_SETTINGS;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public void onResume() {
        super.onResume();

        // Adjust QS panel preferences for RTL
        if (getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL) {
            mQuickPulldown.setEntries(R.array.qs_quick_pulldown_entries_rtl);
        }
        boolean split = Settings.System.getIntForUser(getContext().getContentResolver(),
                Settings.System.QS_DUAL_SHADE, 0, UserHandle.USER_CURRENT) != 0;
        mShadeLayout.setSummary(split ? R.string.shade_layout_split
                : R.string.shade_layout_combined);
    }

    @Override
    public void onPause() {
        super.onPause();
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        ContentResolver resolver = getActivity().getContentResolver();

        String key = preference.getKey();
        switch (key) {
            case KEY_QUICK_PULLDOWN:
                updateQuickPulldownSummary(Integer.parseInt((String) newValue));
                break;
            case KEY_SHOW_BRIGHTNESS_SLIDER:
                final boolean value = (Boolean) newValue;
                mBrightnessSliderPosition.setEnabled(value);
                if (mBrightnessSliderHaptic != null)
                    mBrightnessSliderHaptic.setEnabled(value);
                if (mShowAutoBrightness != null)
                    mShowAutoBrightness.setEnabled(value);
                return true;
            case KEY_QS_PANEL_STYLE:
                updatePanelStylePrefs(Integer.parseInt((String) newValue));
                return true;
        }
        return true;
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        return super.onPreferenceTreeClick(preference);
    }

    private void updateQuickPulldownSummary(int value) {
        String summary="";
        switch (value) {
            case PULLDOWN_DIR_NONE:
                summary = getResources().getString(
                    R.string.qs_quick_pulldown_off);
                break;

            case PULLDOWN_DIR_LEFT:
            case PULLDOWN_DIR_RIGHT:
                summary = getResources().getString(
                    R.string.qs_quick_pulldown_summary,
                    getResources().getString(value == PULLDOWN_DIR_LEFT
                        ? R.string.qs_quick_pulldown_summary_left
                        : R.string.qs_quick_pulldown_summary_right));
                break;

            case PULLDOWN_DIR_ALWAYS:
                summary = getResources().getString(
                    R.string.qs_quick_pulldown_always);
                break;
        }
        mQuickPulldown.setSummary(summary);
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider() {
                @Override
                public List<SearchIndexableResource> getXmlResourcesToIndex(
                        Context context, boolean enabled) {
                    final SearchIndexableResource sir = new SearchIndexableResource(context);
                    sir.xmlResId = R.xml.altair_settings_qs;
                    return Arrays.asList(sir);
                }

                @Override
                public List<String> getNonIndexableKeys(Context context) {
                    List<String> keys = super.getNonIndexableKeys(context);
                    final Resources res = context.getResources();

                    boolean automaticAvailable = res.getBoolean(
                            com.android.internal.R.bool.config_automatic_brightness_available);
                    if (!automaticAvailable) {
                        keys.add(KEY_SHOW_AUTO_BRIGHTNESS);
                    }

                    boolean hapticAvailable = DeviceUtils.hasVibrator(context);
                    if (!hapticAvailable) {
                        keys.add(KEY_BRIGHTNESS_SLIDER_HAPTIC);
                        keys.add(KEY_QS_TILE_HAPTIC);
                    }

                    return keys;
                }
            };
}
