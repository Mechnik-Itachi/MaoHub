

package com.thirtydegreesray.openhub.ui.fragment;

import android.content.Context;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.net.Uri;
import android.os.Bundle;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.support.annotation.ColorInt;
import android.support.v4.content.ContextCompat;
import android.support.v7.app.AlertDialog;
import android.support.v7.preference.Preference;
import android.support.v7.preference.PreferenceFragmentCompat;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckedTextView;

import com.thirtydegreesray.openhub.R;
import com.thirtydegreesray.openhub.ui.widget.colorChooser.ColorChooserPreference;
import com.thirtydegreesray.openhub.util.PrefUtils;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Created on 2017/8/3.
 *
 * @author ThirtyDegreesRay
 */

public class SettingsFragment extends PreferenceFragmentCompat
        implements Preference.OnPreferenceChangeListener,
        Preference.OnPreferenceClickListener,
        ColorChooserPreference.ColorChooserCallback {

    @Override
    public void onColorChanged(@ColorInt int oriColor, @ColorInt int selectedColor) {
        recreateMain();
    }

    public interface SettingsCallBack {
        void onLogout();

        void onRecreate();
    }

    private SettingsCallBack callBack;

    private List<String> idList ;
    private List<String> nameList ;

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        callBack = (SettingsCallBack) context;
        idList = Arrays.asList(getResources().getStringArray(R.array.start_pages_id));
        nameList = Arrays.asList(getResources().getStringArray(R.array.start_pages_name));
    }

    @Override
    public void onDetach() {
        super.onDetach();
        callBack = null;
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        addPreferencesFromResource(R.xml.settings);
        findPreference(PrefUtils.THEME).setOnPreferenceClickListener(this);
        findPreference(PrefUtils.LANGUAGE).setOnPreferenceClickListener(this);
//        findPreference(PrefUtils.LOGOUT).setOnPreferenceClickListener(this);
        findPreference(PrefUtils.START_PAGE).setOnPreferenceClickListener(this);
        findPreference(PrefUtils.START_PAGE).setSummary(nameList.get(getStartPageIndex()));
        findPreference(PrefUtils.DOWNLOADER).setOnPreferenceClickListener(this);
        updateDownloaderSummary();
        ((ColorChooserPreference) findPreference(PrefUtils.ACCENT_COLOR))
                .setColorChooserCallback(this);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        return true;
    }

    @Override
    public boolean onPreferenceClick(Preference preference) {
        switch (preference.getKey()) {
            case PrefUtils.THEME:
                showThemeChooser();
                return true;
            case PrefUtils.LANGUAGE:
                showLanguageList();
                return true;
            case PrefUtils.LOGOUT:
                logout();
                return true;
            case PrefUtils.START_PAGE:
                showChooseStartPageDialog();
                return true;
            case PrefUtils.DOWNLOADER:
                showChooseDownloaderDialog();
                return true;
        }
        return false;
    }

    private void showThemeChooser() {
        final List<String> valueList
                = Arrays.asList(getResources().getStringArray(R.array.theme_array));
        String theme = PrefUtils.getTheme();
        int selectIndex = valueList.indexOf(theme);
        new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setTitle(R.string.choose_theme)
                .setSingleChoiceItems(R.array.theme_array, selectIndex, (dialog1, which) -> {
                    dialog1.dismiss();
                    PrefUtils.set(PrefUtils.THEME, valueList.get(which));
                    recreateMain();
                })
                .show();
    }

    private void showLanguageList() {
        final List<String> valueList
                = Arrays.asList(getResources().getStringArray(R.array.language_id_array));
        String language = PrefUtils.getLanguage();
        int index = valueList.indexOf(language);

        new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setTitle(R.string.language)
                .setSingleChoiceItems(R.array.language_array, index, (dialog, which) -> {
                    dialog.dismiss();
                    PrefUtils.set(PrefUtils.LANGUAGE, valueList.get(which));
                    recreateMain();
                })
                .show();
    }

    private void recreateMain() {
        callBack.onRecreate();
    }

    private void logout() {
        new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setTitle(R.string.warning_dialog_tile)
                .setMessage(R.string.logout_warning)
                .setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss())
                .setPositiveButton(R.string.logout, (dialog, which) -> {
                    callBack.onLogout();
                    dialog.dismiss();
                })
                .show();
    }

    private void showChooseStartPageDialog(){
        new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setTitle(R.string.start_page)
                .setSingleChoiceItems(R.array.start_pages_name, getStartPageIndex(), (dialog, which) -> {
                    dialog.dismiss();
                    PrefUtils.set(PrefUtils.START_PAGE, idList.get(which));
                    findPreference(PrefUtils.START_PAGE).setSummary(nameList.get(which));
                })
                .setNegativeButton(R.string.cancel, (dialog, which) -> {

                })
                .show();
    }

    private int getStartPageIndex(){
        String startPage = PrefUtils.getStartPage();
        return idList.indexOf(startPage);
    }

        private static class DownloaderItem {
        String id;
        String name;
        Drawable icon;

        @Override
        public String toString() {
            return name;
        }
    }

    private void showChooseDownloaderDialog() {
        final Context context = getContext();
        PackageManager pm = context.getPackageManager();
        Intent probe = new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://github.com/a/b/archive/master.zip"));
        final List<DownloaderItem> items = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (ResolveInfo ri : pm.queryIntentActivities(probe, 0)) {
            ActivityInfo ai = ri.activityInfo;
            if (ai.packageName.equals(context.getPackageName())) continue;
            String id = new ComponentName(ai.packageName, ai.name).flattenToString();
            if (seen.contains(id)) continue;
            seen.add(id);
            DownloaderItem item = new DownloaderItem();
            item.id = id;
            item.name = ri.loadLabel(pm).toString();
            item.icon = ri.loadIcon(pm);
            items.add(item);
        }
        Collections.sort(items, (a, b) -> a.name.compareToIgnoreCase(b.name));

        DownloaderItem system = new DownloaderItem();
        system.id = PrefUtils.DOWNLOADER_SYSTEM;
        system.name = getString(R.string.system_downloader);
        system.icon = ContextCompat.getDrawable(context, R.drawable.ic_download).mutate();
        items.add(0, system);

        int index = 0;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id.equals(PrefUtils.getDownloader())) index = i;
        }

        final AlertDialog.Builder builder = new AlertDialog.Builder(context);
        final float density = context.getResources().getDisplayMetrics().density;
        ArrayAdapter<DownloaderItem> adapter = new ArrayAdapter<DownloaderItem>(builder.getContext(),
                android.support.v7.appcompat.R.layout.select_dialog_singlechoice_material, items) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                CheckedTextView tv = (CheckedTextView) super.getView(position, convertView, parent);
                DownloaderItem item = getItem(position);
                int size = (int) (40 * density);
                item.icon.setBounds(0, 0, size, size);
                if (PrefUtils.DOWNLOADER_SYSTEM.equals(item.id)) {
                    item.icon.setColorFilter(tv.getCurrentTextColor(), PorterDuff.Mode.SRC_IN);
                }
                tv.setCompoundDrawablesRelative(item.icon, null, null, null);
                tv.setCompoundDrawablePadding((int) (12 * density));
                return tv;
            }
        };

        builder.setCancelable(true)
                .setTitle(R.string.default_downloader)
                .setSingleChoiceItems(adapter, index, (dialog, which) -> {
                    dialog.dismiss();
                    PrefUtils.set(PrefUtils.DOWNLOADER, items.get(which).id);
                    updateDownloaderSummary();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
        }

        new AlertDialog.Builder(context)
                .setCancelable(true)
                .setTitle(R.string.default_downloader)
                .setSingleChoiceItems(adapter, index, (dialog, which) -> {
                    dialog.dismiss();
                    PrefUtils.set(PrefUtils.DOWNLOADER, items.get(which).id);
                    updateDownloaderSummary();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void updateDownloaderSummary() {
        String d = PrefUtils.getDownloader();
        String summary = getString(R.string.system_downloader);
        if (!PrefUtils.DOWNLOADER_SYSTEM.equals(d)) {
            try {
                PackageManager pm = getContext().getPackageManager();
                ComponentName cn = ComponentName.unflattenFromString(d);
                summary = cn != null
                        ? pm.getActivityInfo(cn, 0).loadLabel(pm).toString()
                        : pm.getApplicationLabel(pm.getApplicationInfo(d, 0)).toString();
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }
        findPreference(PrefUtils.DOWNLOADER).setSummary(summary);
    }
                
}
