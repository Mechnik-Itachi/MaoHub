

package com.maohub.ui.activity;

import com.maohub.AppData;
import com.maohub.databinding.ActivityProfileBinding;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityOptionsCompat;
import androidx.fragment.app.Fragment;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.common.GlideApp;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerActivityComponent;
import com.maohub.inject.module.ActivityModule;
import com.maohub.mvp.contract.IProfileContract;
import com.maohub.mvp.model.User;
import com.maohub.mvp.presenter.ProfilePresenter;
import com.maohub.ui.activity.base.PagerActivity;
import com.maohub.ui.adapter.base.FragmentPagerModel;
import com.maohub.ui.fragment.ActivityFragment;
import com.maohub.ui.fragment.ProfileInfoFragment;
import com.maohub.ui.fragment.RepositoriesFragment;
import com.maohub.ui.fragment.UserListFragment;
import com.maohub.util.AppOpener;
import com.maohub.util.AppUtils;
import com.maohub.util.BundleHelper;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;


/**
 * Created by ThirtyDegreesRay on 2017/8/23 11:39:13
 */

public class ProfileActivity extends PagerActivity<ProfilePresenter>
        implements IProfileContract.View {

    public static void show(@NonNull Activity activity, @NonNull String loginId) {
        show(activity, loginId, null);
    }

    public static void show(@NonNull Activity activity,
                            @NonNull String loginId, @Nullable String userAvatar) {
        show(activity, null, loginId, userAvatar);
    }

    public static void show(@NonNull Activity activity, @Nullable View userAvatarView,
                            @NonNull String loginId, @Nullable String userAvatar) {
        if (activity instanceof MainActivity
                && loginId.equals(AppData.INSTANCE.getLoggedUser().getLogin())) {
            ((MainActivity) activity).openScreen(
                    com.maohub.ui.fragment.ProfileScreenFragment.create(loginId, userAvatar), "profile");
            return;
        }
        if (activity instanceof MainActivity) {
            ((MainActivity) activity).pushScreen(
                    com.maohub.ui.fragment.UserScreenFragment.create(loginId, userAvatar), "user");
            return;
        }
        Intent intent = createIntent(activity, loginId, userAvatar);
        if (userAvatarView != null) {
            ActivityOptionsCompat optionsCompat = ActivityOptionsCompat
                    .makeSceneTransitionAnimation(activity, userAvatarView, "userAvatar");
            activity.startActivity(intent, optionsCompat.toBundle());
        } else {
            activity.startActivity(intent);
        }

    }

    public static Intent createIntent(@NonNull Activity activity, @NonNull String loginId) {
        return createIntent(activity, loginId, null);
    }

    public static Intent createIntent(@NonNull Activity activity, @NonNull String loginId,
                                      @Nullable String userAvatar) {
        return new Intent(activity, ProfileActivity.class)
                .putExtras(BundleHelper.builder()
                        .put("loginId", loginId)
                        .put("userAvatar", userAvatar)
                        .build());
    }

    private boolean isAvatarSetted = false;

    @Override
    protected void setupActivityComponent(AppComponent appComponent) {
        DaggerActivityComponent.builder()
                .appComponent(appComponent)
                .activityModule(new ActivityModule(getActivity()))
                .build()
                .inject(this);
    }

    ImageView userImageViewBg;
    ImageView userImageView;
    ProgressBar loader;
    TextView headerName, headerLogin, headerBio;
    TextView membersCount, reposCount, gistsCount, followersCount, followingCount;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Nullable
    @Override
    protected int getContentView() {
        return R.layout.activity_profile;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (mPresenter.getUser() != null) {
            getMenuInflater().inflate(R.menu.menu_profile, menu);
            MenuItem followItem = menu.findItem(R.id.action_follow);
            MenuItem bookmark = menu.findItem(R.id.action_bookmark);
            followItem.setVisible(!mPresenter.isMe());
            followItem.setTitle(mPresenter.isFollowing() ? R.string.unfollow : R.string.follow);
            followItem.setShowAsAction(mPresenter.isFollowing()
                    ? MenuItem.SHOW_AS_ACTION_NEVER : MenuItem.SHOW_AS_ACTION_IF_ROOM);
            bookmark.setTitle(mPresenter.isBookmarked() ?
                    getString(R.string.remove_bookmark) : getString(R.string.bookmark));
        }
        return true;
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setTransparentStatusBar();
        setToolbarBackEnable();
        toolbar.setTitleTextAppearance(getActivity(), R.style.Toolbar_TitleText);
        android.content.res.TypedArray colors = obtainStyledAttributes(
                new int[]{android.R.attr.textColorPrimary});
        toolbar.setTitleTextColor(colors.getColor(0, 0));
        colors.recycle();
        getSupportActionBar().setTitle("");
        setUserAvatar();
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            float blur = 12 * getResources().getDisplayMetrics().density;
            userImageViewBg.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(
                    blur, blur, android.graphics.Shader.TileMode.CLAMP));
        }
        final float radius = 16 * getResources().getDisplayMetrics().density;
        View headerBg = findViewById(R.id.header_bg);
        headerBg.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, -(int) radius, view.getWidth(), view.getHeight(), radius);
            }
        });
        headerBg.setClipToOutline(true);
        ((android.view.ViewGroup) headerBg).getChildAt(1).setBackground(
                new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{windowColor() & 0x33FFFFFF, windowColor() & 0xE6FFFFFF}));
        android.content.res.TypedArray bg = obtainStyledAttributes(new int[]{android.R.attr.windowBackground});
        com.google.android.material.appbar.CollapsingToolbarLayout toolbarLayout =
                findViewById(R.id.toolbar_layout);
        toolbarLayout.setBackground(bg.getDrawable(0));
        toolbarLayout.setContentScrim(bg.getDrawable(0));
        bg.recycle();
        View counters = findViewById(R.id.counters_lay);
        counters.getBackground().mutate().setAlpha(140);
        counters.setClipToOutline(true);
        com.google.android.material.appbar.AppBarLayout appBar = findViewById(R.id.app_bar);
        androidx.appcompat.widget.Toolbar bar = findViewById(R.id.toolbar);
        appBar.addOnOffsetChangedListener((layout, offset) -> {
            int range = layout.getTotalScrollRange();
            float collapsed = range == 0 ? 0f : (float) -offset / range;
            bar.getBackground().mutate().setAlpha(140 + Math.round(115 * collapsed));
            getSupportActionBar().setTitle(collapsed > 0.9f ? mPresenter.getLoginId() : "");
        });
    }

    private int windowColor() {
        android.content.res.TypedArray a = obtainStyledAttributes(
                new int[]{android.R.attr.windowBackground});
        int color = a.getColor(0, 0xFF000000);
        a.recycle();
        return color;
    }

    private void setupTabs() {
        com.google.android.material.tabs.TabLayout tabs = findViewById(R.id.tab_layout);
        int[] icons = {R.drawable.ic_info_title, R.drawable.ic_activity, R.drawable.ic_star_title};
        android.content.res.TypedArray a = obtainStyledAttributes(new int[]{android.R.attr.textColorSecondary});
        int normal = a.getColor(0, 0);
        a.recycle();
        int selected = com.maohub.util.ViewUtils.getAccentColor(this);
        tabs.setTabTextColors(normal, selected);
        tabs.setTabIconTint(new android.content.res.ColorStateList(
                new int[][]{{android.R.attr.state_selected}, {}},
                new int[]{selected, normal}));
        int size = Math.round(16 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < icons.length && i < tabs.getTabCount(); i++) {
            android.graphics.drawable.LayerDrawable icon = new android.graphics.drawable.LayerDrawable(
                    new android.graphics.drawable.Drawable[]{getDrawable(icons[i]).mutate()});
            icon.setLayerSize(0, size, size);
            tabs.getTabAt(i).setIcon(icon);
        }
        tabs.setClipToOutline(true);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_follow) {
            mPresenter.followUser(!mPresenter.isFollowing());
            invalidateOptionsMenu();
            showSuccessToast(mPresenter.isFollowing() ?
                    getString(R.string.followed) : getString(R.string.unfollowed));
        } else if (item.getItemId() == R.id.action_bookmark) {
            mPresenter.bookmark(!mPresenter.isBookmarked());
            invalidateOptionsMenu();
            showSuccessToast(mPresenter.isBookmarked() ?
                    getString(R.string.bookmark_saved) : getString(R.string.bookmark_removed));
        } else if (item.getItemId() == R.id.action_share) {
            AppOpener.shareText(getActivity(), mPresenter.getUser().getHtmlUrl());
        } else if (item.getItemId() == R.id.action_open_in_browser) {
            AppOpener.openInCustomTabsOrBrowser(getActivity(), mPresenter.getUser().getHtmlUrl());
        } else if (item.getItemId() == R.id.action_copy_url) {
            AppUtils.copyToClipboard(getActivity(), mPresenter.getUser().getHtmlUrl());
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void showProfileInfo(User user) {
        invalidateOptionsMenu();
        setUserAvatar();
        boolean noName = StringUtils.isBlank(user.getName());
        String name = noName ? user.getLogin() : user.getName();
        headerName.setText(user.isUser() ? name : name.concat("(ORG)"));
        headerLogin.setText(user.getLogin());
        headerBio.setText(user.getBio());
        headerBio.setVisibility(StringUtils.isBlank(user.getBio()) ? View.GONE : View.VISIBLE);
        showCounters(user);

        if (pagerAdapter.getCount() == 0) {
            pagerAdapter.setPagerList(FragmentPagerModel.createProfilePagerList(getActivity(), user, getFragments()));
            tabLayout.setVisibility(View.VISIBLE);
            tabLayout.setupWithViewPager(viewPager);
            viewPager.setAdapter(pagerAdapter);
            setupTabs();
            showFirstPager();
        } else {
            notifyUserInfoUpdated(user);
        }
    }

    private void showCounters(User user) {
        findViewById(R.id.counters_lay).setVisibility(View.VISIBLE);
        membersCount.setText(R.string.view);
        reposCount.setText(String.valueOf(user.getPublicRepos()));
        gistsCount.setText(String.valueOf(user.getPublicGists()));
        followersCount.setText(String.valueOf(user.getFollowers()));
        followingCount.setText(String.valueOf(user.getFollowing()));
        ((View) membersCount.getParent()).setVisibility(user.isUser() ? View.GONE : View.VISIBLE);
        int userOnly = user.isUser() ? View.VISIBLE : View.GONE;
        ((View) gistsCount.getParent()).setVisibility(userOnly);
        ((View) followersCount.getParent()).setVisibility(userOnly);
        ((View) followingCount.getParent()).setVisibility(userOnly);
    }

    private void onCounterClick(View view) {
        User user = mPresenter.getUser();
        if (user == null) return;
        if (view == followersCount) {
            if (user.getFollowers() == 0) return;
            UserListActivity.show(getActivity(), UserListFragment.UserListType.FOLLOWERS, user.getLogin());
        } else if (view == followingCount) {
            if (user.getFollowing() == 0) return;
            UserListActivity.show(getActivity(), UserListFragment.UserListType.FOLLOWING, user.getLogin());
        } else if (view == reposCount) {
            if (user.getPublicRepos() == 0) return;
            RepositoriesFragment.RepositoriesType type =
                    AppData.INSTANCE.getLoggedUser().getLogin().equals(user.getLogin()) ?
                    RepositoriesFragment.RepositoriesType.OWNED : RepositoriesFragment.RepositoriesType.PUBLIC;
            RepoListActivity.show(getActivity(), type, user.getLogin());
        } else if (view == gistsCount) {
            showInfoToast(getString(R.string.developing));
        } else if (view == membersCount) {
            UserListActivity.show(getActivity(), UserListFragment.UserListType.ORG_MEMBERS, user.getLogin());
        }
    }

    private void notifyUserInfoUpdated(User user){
        for(Fragment fragment : getFragments()){
            if(fragment != null && fragment instanceof ProfileInfoFragment){
                ((ProfileInfoFragment)fragment).updateProfileInfo(user);
            }
        }
    }

    @Override
    public void showLoading() {
        super.showLoading();
        loader.setVisibility(View.VISIBLE);
    }

    @Override
    public void hideLoading() {
        super.hideLoading();
        loader.setVisibility(View.GONE);
    }

    @Override
    public void finishActivity() {
        supportFinishAfterTransition();
    }

    private void setUserAvatar() {
        if (isAvatarSetted || StringUtils.isBlank(mPresenter.getUserAvatar())) return;
        isAvatarSetted = true;
        GlideApp.with(getActivity())
                .load(mPresenter.getUserAvatar())
                .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                .into(userImageViewBg);
        GlideApp.with(getActivity())
                .load(mPresenter.getUserAvatar())
                .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                .into(userImageView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        //TODO Don't know why loader showImage automatic when resume from other page, conflict with screen transition
//        loader.setVisibility(View.GONE);
        androidx.core.view.WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(
                        androidx.core.graphics.ColorUtils.calculateLuminance(windowColor()) > 0.5);
    }

    @Override
    public int getPagerSize() {
        return 3;
    }

    @Override
    protected int getFragmentPosition(Fragment fragment) {
        if (fragment instanceof ProfileInfoFragment) {
            return 0;
        } else if (fragment instanceof ActivityFragment) {
            return 1;
        } else if (fragment instanceof RepositoriesFragment) {
            return 2;
        } else
            return -1;
    }

    public void onUserAvatarClick() {
        if (!StringUtils.isBlank(mPresenter.getUserAvatar())) {
            ViewerActivity.showImage(getActivity(), mPresenter.getLoginId(),
                    mPresenter.getUserAvatar());
        }
    }

    @Override
    protected boolean drawBehindStatusBar() {
        return true;
    }
    
    @Override
    protected void onStatusBarInset(int top) {
        setTopMargin(findViewById(R.id.toolbar), top);
        setTopMargin(findViewById(R.id.header_text),
                top + Math.round(86 * getResources().getDisplayMetrics().density));
    }
    
    private void setTopMargin(View view, int margin) {
        android.view.ViewGroup.MarginLayoutParams lp =
                (android.view.ViewGroup.MarginLayoutParams) view.getLayoutParams();
        lp.topMargin = margin;
        view.setLayoutParams(lp);
    }

    @Override
    protected void onBindViews() {
        super.onBindViews();
        ActivityProfileBinding binding = ActivityProfileBinding.bind(((android.view.ViewGroup) findViewById(android.R.id.content)).getChildAt(0));
        userImageViewBg = binding.userAvatarBg;
        userImageView = binding.userAvatar;
        loader = binding.loader;
        headerName = binding.headerName;
        headerLogin = binding.headerLogin;
        headerBio = binding.headerBio;
        membersCount = binding.membersCount;
        ((View) membersCount.getParent()).setOnClickListener(v -> onCounterClick(membersCount));
        reposCount = binding.reposCount;
        ((View) reposCount.getParent()).setOnClickListener(v -> onCounterClick(reposCount));
        gistsCount = binding.gistsCount;
        ((View) gistsCount.getParent()).setOnClickListener(v -> onCounterClick(gistsCount));
        followersCount = binding.followersCount;
        ((View) followersCount.getParent()).setOnClickListener(v -> onCounterClick(followersCount));
        followingCount = binding.followingCount;
        ((View) followingCount.getParent()).setOnClickListener(v -> onCounterClick(followingCount));
        binding.userAvatar.setOnClickListener(v -> onUserAvatarClick());
    }
}
