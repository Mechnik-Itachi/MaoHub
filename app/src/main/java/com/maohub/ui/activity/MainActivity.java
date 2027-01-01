package com.maohub.ui.activity;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.tabs.TabLayout;

import com.maohub.util.AutoAccess;
import com.maohub.AppData;
import com.maohub.R;
import com.maohub.common.GlideApp;
import com.maohub.dao.AuthUser;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerActivityComponent;
import com.maohub.inject.module.ActivityModule;
import com.maohub.mvp.contract.IMainContract;
import com.maohub.mvp.model.User;
import com.maohub.mvp.model.filter.RepositoriesFilter;
import com.maohub.mvp.presenter.MainPresenter;
import com.maohub.ui.activity.base.BaseDrawerActivity;
import com.maohub.ui.fragment.ActivityFragment;
import com.maohub.ui.fragment.BookmarksFragment;
import com.maohub.ui.fragment.CollectionsFragment;
import com.maohub.ui.fragment.HomeFragment;
import com.maohub.ui.fragment.RepositoriesFragment;
import com.maohub.ui.fragment.TopicsFragment;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class MainActivity extends BaseDrawerActivity<MainPresenter>
        implements IMainContract.View {

    Toolbar toolbar;
    TabLayout tabLayout;
    FrameLayout frameLayoutContent;

    private AppCompatImageView toggleAccountBn;

    private final Map<Integer, String> TAG_MAP = new HashMap<>();

    private final int SETTINGS_REQUEST_CODE = 100;

    @AutoAccess int selectedPage ;
    private boolean isAccountsAdded = false;

	private final List<Integer> FRAGMENT_NAV_ID_LIST = Arrays.asList(
        	R.id.nav_news, R.id.nav_owned, R.id.nav_starred, R.id.nav_bookmarks,
        	R.id.nav_public_news, R.id.nav_collections, R.id.nav_topics,
        	R.id.nav_home
	);

	private final List<String> FRAGMENT_TAG_LIST = Arrays.asList(
        	ActivityFragment.ActivityType.News.name(),
        	RepositoriesFragment.RepositoriesType.OWNED.name(),
        	RepositoriesFragment.RepositoriesType.STARRED.name(),
        	BookmarksFragment.class.getSimpleName(),
        	ActivityFragment.ActivityType.PublicNews.name(),
        	CollectionsFragment.class.getSimpleName(),
        	TopicsFragment.class.getSimpleName(),
        	HomeFragment.class.getSimpleName()
	);

	private final List<Integer> FRAGMENT_TITLE_LIST = Arrays.asList(
        	R.string.news, R.string.my_repos, R.string.starred_repos, R.string.bookmarks,
        	R.string.public_news, R.string.repo_collections, R.string.topics,
        	R.string.home
	);

    {
        for(int i = 0; i < FRAGMENT_NAV_ID_LIST.size(); i++){
            TAG_MAP.put(FRAGMENT_NAV_ID_LIST.get(i), FRAGMENT_TAG_LIST.get(i));
        }
    }


    /**
     * 依赖注入的入口
     *
     * @param appComponent appComponent
     */
    @Override
    protected void setupActivityComponent(AppComponent appComponent) {
        DaggerActivityComponent.builder()
                .appComponent(appComponent)
                .activityModule(new ActivityModule(getActivity()))
                .build()
                .inject(this);
    }

    @Override
    protected void initActivity() {
        super.initActivity();
        if (AppData.INSTANCE.getLoggedUser() != null)

        setStartDrawerEnable(true);
        setEndDrawerEnable(true);
    }

    /**
     * 获取ContentView id
     *
     * @return
     */
    @Override
    protected int getContentView() {
        return R.layout.activity_main;
    }

    /**
     * 初始化view
     *
     * @param savedInstanceState
     */
    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        com.maohub.util.CrashReport.show(this);
        getSupportFragmentManager().registerFragmentLifecycleCallbacks(
        new androidx.fragment.app.FragmentManager.FragmentLifecycleCallbacks() {
            @Override
            public void onFragmentViewCreated(
                    @androidx.annotation.NonNull androidx.fragment.app.FragmentManager fm,
                    @androidx.annotation.NonNull androidx.fragment.app.Fragment f,
                    @androidx.annotation.NonNull android.view.View v,
                    android.os.Bundle state) {
                android.view.View scroll = v.findViewById(R.id.scroll_view);
                if (scroll instanceof androidx.core.widget.NestedScrollView) {
                    ((android.view.ViewGroup) scroll).setClipToPadding(false);
                    scroll.setPadding(scroll.getPaddingLeft(), scroll.getPaddingTop(), scroll.getPaddingRight(),
                            (int) (76 * getResources().getDisplayMetrics().density));
                }
                androidx.recyclerview.widget.RecyclerView list = v.findViewById(R.id.recycler_view);
                if (list == null) return;
                list.setClipToPadding(false);
                list.setPadding(list.getPaddingLeft(), list.getPaddingTop(), list.getPaddingRight(),
                        (int) (76 * getResources().getDisplayMetrics().density));
            }
        }, true);
        setToolbarScrollAble(true);
        updateStartDrawerContent(R.menu.activity_main_drawer);
        removeEndDrawer();
        if (mPresenter.isFirstUseAndNoNewsUser()) {
            selectedPage = R.id.nav_public_news;
            updateFragmentByNavId(selectedPage);
        } else if(selectedPage != 0){
            updateFragmentByNavId(selectedPage);
        } else {
            String startPageId = PrefUtils.getStartPage();
            int startPageIndex = Arrays.asList(getResources().getStringArray(R.array.start_pages_id))
                    .indexOf(startPageId);
            TypedArray typedArray = getResources().obtainTypedArray(R.array.start_pages_nav_id);
            int startPageNavId = typedArray.getResourceId(startPageIndex, 0);
            typedArray.recycle();
            if(FRAGMENT_NAV_ID_LIST.contains(startPageNavId)){
                selectedPage = startPageNavId;
                updateFragmentByNavId(selectedPage);
            } else {
                selectedPage = R.id.nav_news;
                updateFragmentByNavId(selectedPage);
                updateFragmentByNavId(startPageNavId);
            }
        }
        navViewStart.setCheckedItem(selectedPage);

        ImageView avatar = navViewStart.getHeaderView(0).findViewById(R.id.avatar);
        ImageView avatarBg = navViewStart.getHeaderView(0).findViewById(R.id.avatar_bg);
        TextView name = navViewStart.getHeaderView(0).findViewById(R.id.name);
        TextView mail = navViewStart.getHeaderView(0).findViewById(R.id.mail);

        toggleAccountBn = navViewStart.getHeaderView(0).findViewById(R.id.toggle_account_bn);
        toggleAccountBn.setOnClickListener(v -> {
            toggleAccountLay();
        });

        User loginUser = AppData.INSTANCE.getLoggedUser();
        avatar.setOnClickListener(v -> {
            closeDrawer();
            updateFragmentByNavId(R.id.nav_profile);
        });
            ImageView notificationsBn = navViewStart.getHeaderView(0).findViewById(R.id.notifications_bn);
            notificationsBn.setOnClickListener(v -> {
                closeDrawer();
                NotificationsActivity.show(getActivity());
        });
        GlideApp.with(getActivity())
                .load(loginUser.getAvatarUrl())
                .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                .into(avatar);
        GlideApp.with(getActivity())
                .load(loginUser.getAvatarUrl())
                .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                .into(avatarBg);
        name.setText(StringUtils.isBlank(loginUser.getName()) ? loginUser.getLogin() : loginUser.getName());
        String joinTime = getString(R.string.joined_at).concat(" ")
                .concat(StringUtils.getDateStr(loginUser.getCreatedAt()));
        mail.setText(StringUtils.isBlank(loginUser.getBio()) ? joinTime : loginUser.getBio());

        tabLayout.setVisibility(View.GONE);
    
        getSupportFragmentManager().addOnBackStackChangedListener(this::syncScreens);
        findViewById(R.id.bottom_bar).setElevation(8 * getResources().getDisplayMetrics().density);
        syncScreens();
        drawerLayout.setDrawerLockMode(androidx.drawerlayout.widget.DrawerLayout.LOCK_MODE_LOCKED_CLOSED,
                androidx.core.view.GravityCompat.START);
        toolbar.setNavigationIcon(null);
        if (savedInstanceState == null) handleDeepLink(getIntent());
        else syncScreens();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_sort, menu);
        MenuItem menuItem = menu.findItem(R.id.nav_sort);
        menuItem.setVisible(selectedPage == R.id.nav_owned || selectedPage == R.id.nav_starred);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        invalidateMainMenu();
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    protected boolean isEndDrawerMultiSelect() {
        return true;
    }

    @Override
    protected int getEndDrawerToggleMenuItemId() {
        return R.id.nav_sort;
    }

    @Override
    protected boolean isEndDrawerPopup() {
        return true;
    }

    @Override
    protected String getEndDrawerPrefKey() {
        return selectedPage == R.id.nav_starred ? "MAIN_STARRED" : "MAIN_OWNED";
    }
                
    protected void onNavItemSelected(@NonNull MenuItem item, boolean isStartDrawer) {
        super.onNavItemSelected(item, isStartDrawer);
        if (!isStartDrawer) {
            handlerEndDrawerClick(item);
            return;
        }
        int id = item.getItemId();
        closeScreens();
        updateFragmentByNavId(id);
    }

    private void updateFragmentByNavId(int id){
        if(FRAGMENT_NAV_ID_LIST.contains(id)){
            updateTitle(id);
            loadFragment(id);
            updateFilter(id);
            updateBottomBar();
            return;
        }
        if (id == R.id.nav_profile) {
            ProfileActivity.show(getActivity(), AppData.INSTANCE.getLoggedUser().getLogin(),
                    AppData.INSTANCE.getLoggedUser().getAvatarUrl());
        } else if (id == R.id.nav_issues) {
            IssuesActivity.showForUser(getActivity());
        } else if (id == R.id.nav_notifications) {
            NotificationsActivity.show(getActivity());
        } else if (id == R.id.nav_trending) {
            TrendingActivity.show(getActivity());
        } else if (id == R.id.nav_search) {
            SearchActivity.show(getActivity());
        } else if (id == R.id.nav_settings) {
            SettingsActivity.show(getActivity(), SETTINGS_REQUEST_CODE);
        } else if (id == R.id.nav_drafts) {
            DraftsActivity.show(getActivity());
        } else if (id == R.id.nav_about) {
            AboutActivity.show(getActivity());
        } else if (id == R.id.nav_logout) {
            logout();
        } else if (id == R.id.nav_add_account) {
            showLoginPage();
        }
    }

    private void updateFilter(int itemId) {
        if (itemId == R.id.nav_owned) {
            updateEndDrawerContent(R.menu.menu_repositories_filter);
            RepositoriesFilter.initDrawer(navViewEnd, RepositoriesFragment.RepositoriesType.OWNED);
                restoreEndDrawerSelection();
        } else if (itemId == R.id.nav_starred) {
            updateEndDrawerContent(R.menu.menu_repositories_filter);
            RepositoriesFilter.initDrawer(navViewEnd, RepositoriesFragment.RepositoriesType.STARRED);
                restoreEndDrawerSelection();
        } else {
            removeEndDrawer();
        }
        invalidateOptionsMenu();
    }

    private void updateTitle(int itemId) {
        int titleId = FRAGMENT_TITLE_LIST.get(FRAGMENT_NAV_ID_LIST.indexOf(itemId));
        setToolbarTitle(getString(titleId));
    }

    private void loadFragment(int itemId) {
        selectedPage = itemId;
        String fragmentTag = TAG_MAP.get(itemId);
        Fragment showFragment = getSupportFragmentManager().findFragmentByTag(fragmentTag);
        boolean isExist = true;
        if (showFragment == null) {
            isExist = false;
            showFragment = getFragment(itemId);
        }
        if (showFragment.isVisible()) {
            return;
        }

        Fragment visibleFragment = getVisibleFragment();
        if (isExist) {
            showAndHideFragment(showFragment, visibleFragment);
        } else {
            addAndHideFragment(showFragment, visibleFragment, fragmentTag);
        }
    }

    @NonNull
    private Fragment getFragment(int itemId) {
        if (itemId == R.id.nav_news) {
            return ActivityFragment.create(ActivityFragment.ActivityType.News,
                    AppData.INSTANCE.getLoggedUser().getLogin());
        } else if (itemId == R.id.nav_public_news) {
            return ActivityFragment.create(ActivityFragment.ActivityType.PublicNews,
                    AppData.INSTANCE.getLoggedUser().getLogin());
        } else if (itemId == R.id.nav_owned) {
            RepositoriesFragment ownedFragment = RepositoriesFragment.create(
                    RepositoriesFragment.RepositoriesType.OWNED,
                    AppData.INSTANCE.getLoggedUser().getLogin());
            RepositoriesFilter.applySaved(ownedFragment, "MAIN_OWNED");
            return ownedFragment;
        } else if (itemId == R.id.nav_starred) {
            RepositoriesFragment starredFragment = RepositoriesFragment.create(
                    RepositoriesFragment.RepositoriesType.STARRED,
                    AppData.INSTANCE.getLoggedUser().getLogin());
            RepositoriesFilter.applySaved(starredFragment, "MAIN_STARRED");
            return starredFragment;
        } else if (itemId == R.id.nav_bookmarks) {
            return BookmarksFragment.create();
        } else if (itemId == R.id.nav_collections) {
            return CollectionsFragment.create();
        } else if (itemId == R.id.nav_topics) {
            return TopicsFragment.create();
        } else if (itemId == R.id.nav_home) {
            return HomeFragment.create();
        }
        return null;
    }

    private void showAndHideFragment(@NonNull Fragment showFragment, @Nullable Fragment hideFragment) {
        if (hideFragment == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .show(showFragment)
                    .commit();
        } else {
            getSupportFragmentManager()
                    .beginTransaction()
                    .show(showFragment)
                    .hide(hideFragment)
                    .commit();
        }

    }

    private void addAndHideFragment(@NonNull Fragment showFragment,
                                    @Nullable Fragment hideFragment, @NonNull String addTag) {
        if (hideFragment == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .add(R.id.frame_layout_content, showFragment, addTag)
                    .commit();
        } else {
            getSupportFragmentManager()
                    .beginTransaction()
                    .add(R.id.frame_layout_content, showFragment, addTag)
                    .hide(hideFragment)
                    .commit();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        androidx.fragment.app.Fragment top = getSupportFragmentManager()
                .findFragmentById(R.id.screen_container);
        if (top instanceof com.maohub.ui.fragment.IssueScreenFragment) {
            top.onActivityResult(requestCode, resultCode, data);
        }
        if (requestCode == SETTINGS_REQUEST_CODE && resultCode == RESULT_OK) {
            recreate();
        }
    }

    @Override
    protected void onToolbarDoubleClick() {
        super.onToolbarDoubleClick();
        Fragment fragment = getVisibleFragment();
        if (fragment != null && fragment instanceof BaseFragment) {
            ((BaseFragment) fragment).scrollToTop();
        }
    }

    private void handlerEndDrawerClick(MenuItem item) {
        Fragment fragment = getVisibleFragment();
        if (fragment != null && fragment instanceof RepositoriesFragment
                && (selectedPage == R.id.nav_owned || selectedPage == R.id.nav_starred)) {
            ((RepositoriesFragment) fragment).onDrawerSelected(navViewEnd, item);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    private boolean isManageAccount = false;
    private void toggleAccountLay(){
        isManageAccount = !isManageAccount;
        toggleAccountBn.setImageResource(isManageAccount ? R.drawable.ic_arrow_drop_up : R.drawable.ic_arrow_drop_down);
        invalidateMainMenu();
    }

    private void invalidateMainMenu(){
        if(navViewStart == null){
            return ;
        }
        Menu menu = navViewStart.getMenu();

        if(!isAccountsAdded){
            isAccountsAdded = true;
            List<AuthUser> users = mPresenter.getLoggedUserList();
            for(AuthUser user : users){
                MenuItem menuItem = menu.add(R.id.manage_accounts, Menu.NONE, 1, user.getLoginId())
                        .setIcon(R.drawable.ic_menu_person)
                        .setOnMenuItemClickListener(item -> {
                            mPresenter.toggleAccount(item.getTitle().toString());
                            return true;
                        });
            }
        }

        menu.setGroupVisible(R.id.my_account, isManageAccount);
        menu.setGroupVisible(R.id.manage_accounts, isManageAccount);

        menu.setGroupVisible(R.id.my, !isManageAccount);
        menu.setGroupVisible(R.id.repositories, !isManageAccount);
        menu.setGroupVisible(R.id.search, !isManageAccount);
        menu.setGroupVisible(R.id.setting, !isManageAccount);

    }

    @Override
    public void restartApp() {
        getActivity().finishAffinity();
        Intent intent = new Intent(getActivity(), SplashActivity.class);
        startActivity(intent);
    }

    private void logout() {
        new AlertDialog.Builder(getActivity())
                .setCancelable(true)
                .setTitle(R.string.warning_dialog_tile)
                .setMessage(R.string.logout_warning)
                .setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss())
                .setPositiveButton(R.string.logout, (dialog, which) -> {
                    mPresenter.logout();
                })
                .show();
    }


    @Override
    protected void onBindViews() {
        super.onBindViews();
        android.view.View root = getWindow().getDecorView();
        toolbar = root.findViewById(R.id.toolbar);
        tabLayout = root.findViewById(R.id.tab_layout);
        frameLayoutContent = root.findViewById(R.id.frame_layout_content);
    }
    
    private void updateBottomBar() {
        android.widget.LinearLayout bar = findViewById(R.id.bottom_bar);
        List<String> ids = com.maohub.util.HomeTiles.getBar();
        int active = -1;
        for (int i = 0; i < ids.size(); i++) {
            if (navId(ids.get(i)) == selectedPage) active = i;
        }
        int count = getSupportFragmentManager().getBackStackEntryCount();
        if (count > 0) active = ids.indexOf(getSupportFragmentManager().getBackStackEntryAt(count - 1).getName());
        com.maohub.util.BottomBar.fill(bar, ids, com.maohub.util.HomeTiles.isAvatar(), active);
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            bar.getChildAt(i).setOnClickListener(v -> openTab(id));
        }
    }
    
    @Override
    public void onBackPressed() {
        if (drawerLayout != null && (drawerLayout.isDrawerOpen(androidx.core.view.GravityCompat.START)
                || drawerLayout.isDrawerOpen(androidx.core.view.GravityCompat.END))) {
            super.onBackPressed();
            return;
        }
        androidx.fragment.app.Fragment topScreen = getSupportFragmentManager()
                .findFragmentById(R.id.screen_container);
        if (topScreen instanceof com.maohub.ui.fragment.RepositoryScreenFragment
                && ((com.maohub.ui.fragment.RepositoryScreenFragment) topScreen).handleBack()) {
            return;
        }
        int start = startNavId();
        int count = getSupportFragmentManager().getBackStackEntryCount();
        if (count > 1 || (count > 0 && (screenNested || java.util.Arrays.asList("repository", "issue", "commit", "sub", "user")
                .contains(getSupportFragmentManager().getBackStackEntryAt(count - 1).getName())))) {
            super.onBackPressed();
            return;
        }
        int current = count > 0
                ? navId(getSupportFragmentManager().getBackStackEntryAt(count - 1).getName())
                : selectedPage;
        if (current == start) {
            finish();
            return;
        }
        closeScreens();
        updateFragmentByNavId(start);
        if (FRAGMENT_NAV_ID_LIST.contains(start)) navViewStart.setCheckedItem(start);
    }
    
    public void openTab(String id) {
        nextNested = false;
        closeScreens();
        int navId = navId(id);
        updateFragmentByNavId(navId);
        if (FRAGMENT_NAV_ID_LIST.contains(navId)) navViewStart.setCheckedItem(navId);
    }
    
    private int navId(String id) {
        switch (id) {
            case "home": return R.id.nav_home;
            case "news": return R.id.nav_news;
            case "search": return R.id.nav_search;
            case "notifications": return R.id.nav_notifications;
            case "profile": return R.id.nav_profile;
            case "issues": return R.id.nav_issues;
            case "trending": return R.id.nav_trending;
            case "bookmarks": return R.id.nav_bookmarks;
            case "repos": return R.id.nav_owned;
            case "starred": return R.id.nav_starred;
            case "public_news": return R.id.nav_public_news;
            case "collections": return R.id.nav_collections;
            case "topics": return R.id.nav_topics;
            case "history": return R.id.nav_trace;
            default: return R.id.nav_drafts;
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        updateBottomBar();
    }
    
    @Override
    protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        String tab = intent.getStringExtra("tab");
        if (tab != null) openTab(tab);
        handleDeepLink(intent);
    }

    private void handleDeepLink(Intent intent) {
        android.net.Uri uri = intent.getData();
        if (uri == null) return;
        intent.setData(null);
        BrowserFilterActivity.handleBrowserUri(this, uri);
    }
    
    public void openScreen(androidx.fragment.app.Fragment screen, String id) {
        closeScreens();
        screenNested = nextNested;
        nextNested = false;
        findViewById(R.id.screen_container).setVisibility(View.VISIBLE);
        getSupportFragmentManager().beginTransaction()
                .add(R.id.screen_container, screen)
                .addToBackStack(id)
                .commit();
    }
    
    public void pushScreen(androidx.fragment.app.Fragment screen, String id) {
        androidx.fragment.app.Fragment top = getSupportFragmentManager()
                .findFragmentById(R.id.screen_container);
        androidx.fragment.app.FragmentTransaction tx = getSupportFragmentManager()
                .beginTransaction()
                .add(R.id.screen_container, screen);
        if (top != null) tx.hide(top);
        findViewById(R.id.screen_container).setVisibility(View.VISIBLE);
        tx.addToBackStack(id).commit();
    }
    
    private boolean nextNested, screenNested;
    
    public void markNested() {
        nextNested = true;
    }
    
    private int startNavId() {
        int index = Arrays.asList(getResources().getStringArray(R.array.start_pages_id))
                .indexOf(PrefUtils.getStartPage());
        TypedArray ids = getResources().obtainTypedArray(R.array.start_pages_nav_id);
        int id = ids.getResourceId(Math.max(index, 0), R.id.nav_home);
        ids.recycle();
        return id;
    }
    
    private void closeScreens() {
        if (getSupportFragmentManager().isStateSaved()) return;
        getSupportFragmentManager().popBackStack(null,
                androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);
    }
    
    private void syncScreens() {
        boolean open = getSupportFragmentManager().getBackStackEntryCount() > 0;
        findViewById(R.id.screen_container).setVisibility(open ? View.VISIBLE : View.GONE);
        updateBottomBar();
        androidx.fragment.app.Fragment main = getSupportFragmentManager()
                .findFragmentById(R.id.frame_layout_content);
        if (!open && main instanceof com.maohub.ui.fragment.HomeFragment && main.getView() != null) {
            ((com.maohub.ui.fragment.HomeFragment) main).refresh();
        }
        int n = getSupportFragmentManager().getBackStackEntryCount();
        String top = n > 0 ? getSupportFragmentManager().getBackStackEntryAt(n - 1).getName() : null;
        setBehindStatusBar("profile".equals(top) || "repository".equals(top) || "user".equals(top));
    }
    
    public void openSettings() {
        SettingsActivity.show(this, SETTINGS_REQUEST_CODE);
    }
}
