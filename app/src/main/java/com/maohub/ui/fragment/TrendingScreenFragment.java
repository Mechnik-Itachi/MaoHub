package com.maohub.ui.fragment;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.viewpager.widget.ViewPager;

import com.google.android.material.tabs.TabLayout;
import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.contract.ITrendingContract;
import com.maohub.mvp.model.TrendingLanguage;
import com.maohub.mvp.model.filter.TrendingSince;
import com.maohub.mvp.presenter.TrendingPresenter;
import com.maohub.ui.activity.LanguagesEditorActivity;
import com.maohub.ui.adapter.base.FragmentPagerModel;
import com.maohub.ui.adapter.base.FragmentViewPagerAdapter;
import com.maohub.ui.fragment.base.BaseFragment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TrendingScreenFragment extends BaseFragment<TrendingPresenter>
        implements ITrendingContract.View {

    private Toolbar toolbar;
    private TabLayout tabs;
    private ViewPager pager;
    private List<FragmentPagerModel> pages;
    private TrendingLanguage language;
    private TrendingSince since = TrendingSince.Daily;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_view_pager;
    }

    @Override
    protected void setupFragmentComponent(AppComponent appComponent) {
        DaggerFragmentComponent.builder()
                .appComponent(appComponent)
                .fragmentModule(new FragmentModule(this))
                .build()
                .inject(this);
    }

    @Override
    protected void onBindViews(View root) {
        super.onBindViews(root);
        toolbar = root.findViewById(R.id.toolbar);
        tabs = root.findViewById(R.id.tab_layout);
        pager = root.findViewById(R.id.view_pager);
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            since = (TrendingSince) savedInstanceState.getSerializable("since");
        }
        ArrayList<Fragment> fragments = new ArrayList<>(Arrays.asList(null, null));
        for (Fragment f : getChildFragmentManager().getFragments()) {
            if (f instanceof RepositoriesFragment) fragments.set(0, f);
            if (f instanceof UserListFragment) fragments.set(1, f);
        }
        pages = FragmentPagerModel.createTrendingPagerList(requireContext(), fragments);

        ArrayList<TrendingLanguage> languages = mPresenter.getLanguagesFromLocal();
        if (language == null) {
            language = languages.get(0);
            notifyLanguage();
        }

        FragmentViewPagerAdapter adapter = new FragmentViewPagerAdapter(getChildFragmentManager());
        adapter.setPagerList(pages);
        pager.setAdapter(adapter);
        tabs.setVisibility(View.VISIBLE);
        tabs.setupWithViewPager(pager);
        pager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                pages.get(position).getFragment().onFragmentShowed();
            }
        });
        pager.postDelayed(() -> pages.get(pager.getCurrentItem()).getFragment().onFragmentShowed(), 100);

        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> getParentFragmentManager().popBackStack());
        toolbar.inflateMenu(R.menu.menu_trending);
        toolbar.getMenu().findItem(since == TrendingSince.Daily ? R.id.action_daily
                : since == TrendingSince.Weekly ? R.id.action_weekly : R.id.action_monthly)
                .setChecked(true);
        toolbar.setOnMenuItemClickListener(this::onMenuClick);
        updateTitle();
    }

    private boolean onMenuClick(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.nav_languages) {
            showLanguages();
            return true;
        }
        TrendingSince selected = id == R.id.action_daily ? TrendingSince.Daily
                : id == R.id.action_weekly ? TrendingSince.Weekly
                : id == R.id.action_monthly ? TrendingSince.Monthly : null;
        if (selected == null) return false;
        item.setChecked(true);
        if (selected != since) {
            since = selected;
            for (FragmentPagerModel model : pages) {
                ((TrendingScreenFragment.LanguageUpdateListener) model.getFragment()).onSinceUpdate(since);
            }
            updateTitle();
        }
        return true;
    }

    private void showLanguages() {
        ArrayList<TrendingLanguage> languages = mPresenter.getLanguagesFromLocal();
        String[] names = new String[languages.size()];
        for (int i = 0; i < names.length; i++) names[i] = languages.get(i).getName();
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setSingleChoiceItems(names, languages.indexOf(language), (dialog, which) -> {
                    language = languages.get(which);
                    notifyLanguage();
                    updateTitle();
                    dialog.dismiss();
                })
                .setNeutralButton(R.string.edit, (dialog, which) -> LanguagesEditorActivity.show(
                        requireActivity(), LanguagesEditorActivity.LanguageEditorMode.Sort, 100))
                .show();
    }

    private void notifyLanguage() {
        for (FragmentPagerModel model : pages) {
            ((TrendingScreenFragment.LanguageUpdateListener) model.getFragment()).onLanguageUpdate(language);
        }
    }

    private void updateTitle() {
        int period = since == TrendingSince.Daily ? R.string.daily
                : since == TrendingSince.Weekly ? R.string.weekly : R.string.monthly;
        toolbar.setTitle(R.string.trending);
        toolbar.setSubtitle(getString(period) + " · " + language.getName());
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putSerializable("since", since);
    }

    public interface LanguageUpdateListener {
        void onLanguageUpdate(TrendingLanguage language);
        void onSinceUpdate(TrendingSince since);
    }
}
