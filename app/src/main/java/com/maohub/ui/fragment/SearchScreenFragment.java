package com.maohub.ui.fragment;

import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;

import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.viewpager.widget.ViewPager;

import com.google.android.material.tabs.TabLayout;
import com.maohub.R;
import com.maohub.common.AppEventBus;
import com.maohub.common.Event;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.contract.ISearchContract;
import com.maohub.mvp.model.SearchModel;
import com.maohub.mvp.presenter.SearchPresenter;
import com.maohub.ui.adapter.base.FragmentPagerModel;
import com.maohub.ui.adapter.base.FragmentViewPagerAdapter;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.StringUtils;
import com.maohub.util.ViewUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SearchScreenFragment extends BaseFragment<SearchPresenter>
        implements ISearchContract.View {

    private Toolbar toolbar;
    private TabLayout tabs;
    private ViewPager pager;
    private SearchView searchView;
    private FragmentViewPagerAdapter adapter;
    private List<FragmentPagerModel> pages;
    private String[] sortInfos;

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
        sortInfos = new String[]{getString(R.string.best_match), getString(R.string.best_match)};
        pages = null;
        adapter = new FragmentViewPagerAdapter(getChildFragmentManager());

        toolbar.setTitle(R.string.search);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> getParentFragmentManager().popBackStack());
        toolbar.inflateMenu(R.menu.menu_search);
        toolbar.getMenu().findItem(R.id.action_info).setVisible(false);
        toolbar.getMenu().findItem(R.id.action_sort).setVisible(false);

        MenuItem searchItem = toolbar.getMenu().findItem(R.id.action_search);
        searchView = (SearchView) searchItem.getActionView();
        searchView.setInputType(InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                submit(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String text) {
                return false;
            }
        });
        AutoCompleteTextView input = searchView.findViewById(androidx.appcompat.R.id.search_src_text);
        input.setThreshold(0);
        input.setAdapter(new ArrayAdapter<>(requireContext(),
                R.layout.layout_item_simple_list, mPresenter.getSearchRecordList()));
        input.setDropDownBackgroundDrawable(
                new ColorDrawable(ViewUtils.getWindowBackground(requireContext())));
        input.setOnItemClickListener((parent, view, position, id) ->
                submit(parent.getAdapter().getItem(position).toString()));

        searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
            @Override
            public boolean onMenuItemActionExpand(MenuItem item) {
                toolbar.getMenu().findItem(R.id.action_sort).setVisible(false);
                return true;
            }

            @Override
            public boolean onMenuItemActionCollapse(MenuItem item) {
                toolbar.getMenu().findItem(R.id.action_sort).setVisible(pages != null);
                return true;
            }
        });
        toolbar.setOnMenuItemClickListener(item -> {
            if (!SearchModel.SORT_ID_LIST.contains(item.getItemId())) return false;
            int page = pager.getCurrentItem();
            post(mPresenter.getSortModel(page, item.getItemId()));
            sortInfos[page] = item.getTitle().toString();
            setSubtitle(page);
            return true;
        });
        pager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                updateSortMenu(position);
                setSubtitle(position);
                pages.get(position).getFragment().onFragmentShowed();
            }
        });
        if (savedInstanceState == null) searchItem.expandActionView();
    }

    @Override
    public void showSearches(ArrayList<SearchModel> searchModels) {
        if (StringUtils.isBlank(searchModels.get(0).getQuery())) return;
        search(searchModels.get(0).getQuery());
        setSubtitle(0);
    }

    private void submit(String query) {
        if (StringUtils.isBlank(query)) {
            showWarningToast(getString(R.string.invalid_query));
            return;
        }
        toolbar.getMenu().findItem(R.id.action_search).collapseActionView();
        search(query);
        setSubtitle(pager.getCurrentItem());
        mPresenter.addSearchRecord(query);
    }

    private void search(String query) {
        if (pages != null) {
            for (SearchModel model : mPresenter.getQueryModels(query)) post(model);
            return;
        }
        ArrayList<Fragment> fragments = new ArrayList<>(Arrays.asList(null, null));
        for (Fragment f : getChildFragmentManager().getFragments()) {
            if (f instanceof RepositoriesFragment) fragments.set(0, f);
            if (f instanceof UserListFragment) fragments.set(1, f);
        }
        pages = FragmentPagerModel.createSearchPagerList(
                requireContext(), mPresenter.getQueryModels(query), fragments);
        adapter.setPagerList(pages);
        pager.setAdapter(adapter);
        tabs.setVisibility(View.VISIBLE);
        tabs.setupWithViewPager(pager);
        toolbar.getMenu().findItem(R.id.action_sort).setVisible(true);
        updateSortMenu(0);
        pager.postDelayed(() -> pages.get(pager.getCurrentItem()).getFragment().onFragmentShowed(), 100);
    }

    private void updateSortMenu(int page) {
        List<Integer> ids = page == 0 ? SearchModel.REPO_SORT_ID_LIST : SearchModel.USER_SORT_ID_LIST;
        for (Integer id : SearchModel.SORT_ID_LIST) {
            toolbar.getMenu().findItem(R.id.action_sort).getSubMenu().findItem(id)
                    .setVisible(ids.contains(id));
        }
    }

    private void post(SearchModel model) {
        AppEventBus.INSTANCE.getEventBus().post(new Event.SearchEvent(model));
    }

    private void setSubtitle(int page) {
        toolbar.setSubtitle(mPresenter.getSearchModels().get(0).getQuery() + "/" + sortInfos[page]);
    }

    @Override
    public void onDestroyView() {
        searchView.clearFocus();
        super.onDestroyView();
    }
}