

package com.maohub.ui.fragment;

import com.maohub.ui.Screens;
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
import androidx.annotation.ColorInt;
import androidx.core.content.ContextCompat;
import androidx.appcompat.app.AlertDialog;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckedTextView;

import com.maohub.R;
import com.maohub.ui.widget.colorChooser.ColorChooserPreference;
import com.maohub.util.PrefUtils;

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
        void onAccounts();
    }

    private SettingsCallBack callBack;

    private List<String> idList ;
    private List<String> nameList ;

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        Object host = getParentFragment() instanceof SettingsCallBack
                ? getParentFragment() : context;
        callBack = (SettingsCallBack) host;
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
        addItem(R.string.accounts, () -> callBack.onAccounts());
        addItem(R.string.logout, this::logout);
        addItem(R.string.about, () -> Screens.about(requireActivity()));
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
        showChooser(R.string.choose_theme, PrefUtils.THEME, PrefUtils.getThemeSetting(),
                R.string.theme_system, R.array.theme_array, R.array.theme_array);
    }
    
    private void showLanguageList() {
        showChooser(R.string.language, PrefUtils.LANGUAGE, PrefUtils.getLanguageSetting(),
                R.string.language_default, R.array.language_array, R.array.language_id_array);
    }
    
    private void showChooser(int title, String key, String current,
                            int systemLabel, int labelsRes, int valuesRes) {
        List<String> labels = new ArrayList<>(Arrays.asList(getResources().getStringArray(labelsRes)));
        List<String> values = new ArrayList<>(Arrays.asList(getResources().getStringArray(valuesRes)));
        labels.add(0, getString(systemLabel));
        values.add(0, PrefUtils.FOLLOW_SYSTEM);
        new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setTitle(title)
                .setSingleChoiceItems(labels.toArray(new String[0]), values.indexOf(current), (dialog, which) -> {
                    dialog.dismiss();
                    PrefUtils.set(key, values.get(which));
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
                androidx.appcompat.R.layout.select_dialog_singlechoice_material, items) {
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
    
    private void addItem(int title, Runnable action) {
        Preference p = new Preference(requireContext());
        p.setTitle(title);
        p.setPersistent(false);
        p.setOnPreferenceClickListener(x -> {
            action.run();
            return true;
        });
        getPreferenceScreen().addPreference(p);
    }
}
