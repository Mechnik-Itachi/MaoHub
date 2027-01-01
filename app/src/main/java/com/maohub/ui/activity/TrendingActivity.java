package com.maohub.ui.activity;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerActivityComponent;
import com.maohub.inject.module.ActivityModule;
import com.maohub.mvp.contract.ITrendingContract;
import com.maohub.mvp.model.filter.TrendingSince;
import com.maohub.mvp.model.TrendingLanguage;
import com.maohub.mvp.presenter.TrendingPresenter;
import com.maohub.ui.activity.base.PagerActivity;
import com.maohub.ui.adapter.base.FragmentPagerModel;
import com.maohub.ui.fragment.RepositoriesFragment;
import com.maohub.ui.fragment.UserListFragment;

import java.util.ArrayList;

/**
 * Created by ThirtyDegreesRay on 2017/8/26 16:56:35
 */

public class TrendingActivity extends PagerActivity<TrendingPresenter>
        implements ITrendingContract.View {

    public static void show(@NonNull Context context){
        if (context instanceof MainActivity) {
            ((MainActivity) context).openScreen(
                    new com.maohub.ui.fragment.TrendingScreenFragment(), "trending");
            return;
        }
        context.startActivity(new Intent(context, TrendingActivity.class));
    }

    private final int SORT_LANGUAGE_REQUEST_CODE = 100;
    private TrendingLanguage selectedLanguage ;
    private TrendingSince since = TrendingSince.Daily;

	@Override
	protected void initActivity() {
    	super.initActivity();
    	setEndDrawerEnable(true);
	}

    @Override
    protected void setupActivityComponent(AppComponent appComponent) {
        DaggerActivityComponent.builder()
                .appComponent(appComponent)
                .activityModule(new ActivityModule(this))
                .build()
                .inject(this);
    }

    @Nullable
    @Override
    protected int getContentView() {
        return R.layout.activity_view_pager_with_drawer;
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarScrollAble(true);
        setToolbarBackEnable();
        if(savedInstanceState != null) since = (TrendingSince) savedInstanceState.getSerializable("since");
        pagerAdapter.setPagerList(FragmentPagerModel.createTrendingPagerList(getActivity(), getFragments()));
        tabLayout.setVisibility(View.VISIBLE);
        tabLayout.setupWithViewPager(viewPager);
        viewPager.setAdapter(pagerAdapter);
        showFirstPager();
        initLanguagesDrawer();
        updateTitle();
    }

    private void updateTitle(){
        int period = since == TrendingSince.Daily ? R.string.daily
                : since == TrendingSince.Weekly ? R.string.weekly : R.string.monthly;
        setToolbarTitle(getString(R.string.trending),
                getString(period) + " · " + selectedLanguage.getName());
    }

    @Override
    public int getPagerSize() {
        return 2;
    }

    @Override
    protected int getFragmentPosition(Fragment fragment) {
        if(fragment instanceof RepositoriesFragment) return 0;
        if(fragment instanceof UserListFragment) return 1;
        return -1;
    }

    @Override
    protected void onNavItemSelected(@NonNull MenuItem item, boolean isStartDrawer) {
        super.onNavItemSelected(item, isStartDrawer);
        TrendingLanguage curSelectedLanguage = mPresenter.getLanguages().get(item.getOrder() - 1);
        if(!curSelectedLanguage.equals(selectedLanguage)){
            selectedLanguage = curSelectedLanguage;
            notifyLanguageUpdate();
            updateTitle();
        }
    }

    @Override
    protected int getEndDrawerToggleMenuItemId() {
        return R.id.nav_languages;
    }

	@Override
	public boolean onCreateOptionsMenu(Menu menu) {
    	getMenuInflater().inflate(R.menu.menu_trending, menu);
    	menu.findItem(since == TrendingSince.Daily ? R.id.action_daily
            	: since == TrendingSince.Weekly ? R.id.action_weekly : R.id.action_monthly)
            	.setChecked(true);
    	return true;
	}

    private void initLanguagesDrawer(){
        if(navViewEnd == null) return;
        updateLanguagesDrawer();
        View view = getLayoutInflater().inflate(R.layout.layout_trending_drawer_bottom, null);
        navViewEnd.addHeaderView(view);
        View editView = view.findViewById(R.id.language_edit_bn);
        editView.setOnClickListener(v -> {
            LanguagesEditorActivity.show(getActivity(),
                    LanguagesEditorActivity.LanguageEditorMode.Sort, SORT_LANGUAGE_REQUEST_CODE);
        });
    }

    private void updateLanguagesDrawer(){
        if(navViewEnd == null) return;
        updateEndDrawerContent(R.menu.drawer_menu_trending);
        ArrayList<TrendingLanguage> languages = mPresenter.getLanguagesFromLocal();
        Menu menu = navViewEnd.getMenu();
        for(TrendingLanguage language : languages){
            menu.add(R.id.group_languages, language.getOrder(), language.getOrder(), language.getName());
        }
        menu.setGroupCheckable(R.id.group_languages, true, true);
        if(languages.contains(selectedLanguage)){
            //maybe list size changed, and order changed too
            selectedLanguage = languages.get(languages.indexOf(selectedLanguage));
        } else {
            selectedLanguage = languages.get(0);
            notifyLanguageUpdate();
            updateTitle();
        }
        menu.findItem(selectedLanguage.getOrder()).setChecked(true);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if(resultCode == RESULT_OK && requestCode == SORT_LANGUAGE_REQUEST_CODE){
            updateLanguagesDrawer();
        }
    }

	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
    	int id = item.getItemId();
    	TrendingSince selected = id == R.id.action_daily ? TrendingSince.Daily
            	: id == R.id.action_weekly ? TrendingSince.Weekly
            	: id == R.id.action_monthly ? TrendingSince.Monthly : null;
    	if(selected == null) return super.onOptionsItemSelected(item);
    	item.setChecked(true);
   	 if(selected != since){
        	since = selected;
        	for(FragmentPagerModel model : pagerAdapter.getPagerList()){
            	if(model.getFragment() instanceof LanguageUpdateListener){
                	((LanguageUpdateListener)model.getFragment()).onSinceUpdate(since);
            	}
        	}
        	updateTitle();
    	}
    	return true;
	}

	@Override
	protected void onSaveInstanceState(Bundle outState) {
    	super.onSaveInstanceState(outState);
    	outState.putSerializable("since", since);
	}

    private void notifyLanguageUpdate(){
        for(FragmentPagerModel fragmentPagerModel : pagerAdapter.getPagerList()){
            if(fragmentPagerModel.getFragment() instanceof LanguageUpdateListener){
                ((LanguageUpdateListener)fragmentPagerModel.getFragment())
                        .onLanguageUpdate(selectedLanguage);
            }
        }
    }

    public interface LanguageUpdateListener{
        void onLanguageUpdate(TrendingLanguage language);
        void onSinceUpdate(TrendingSince since);
    }

}
