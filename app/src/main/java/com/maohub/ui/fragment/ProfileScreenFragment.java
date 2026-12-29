package com.maohub.ui.fragment;

import com.maohub.AppData;
import com.maohub.databinding.ActivityProfileBinding;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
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
import com.maohub.mvp.contract.IProfileContract;
import com.maohub.mvp.model.User;
import com.maohub.mvp.presenter.ProfilePresenter;
import com.maohub.ui.adapter.base.FragmentPagerModel;
import com.maohub.ui.fragment.ActivityFragment;
import com.maohub.ui.fragment.ProfileInfoFragment;
import com.maohub.ui.fragment.RepositoriesFragment;
import com.maohub.ui.fragment.UserListFragment;
import com.maohub.util.AppOpener;
import com.maohub.util.AppUtils;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;
import android.view.LayoutInflater;
import androidx.appcompat.widget.Toolbar;
import androidx.viewpager.widget.ViewPager;
import com.google.android.material.tabs.TabLayout;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.ui.activity.RepoListActivity;
import com.maohub.ui.activity.UserListActivity;
import com.maohub.ui.activity.ViewerActivity;
import com.maohub.ui.adapter.base.FragmentViewPagerAdapter;
import com.maohub.ui.fragment.base.BaseFragment;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ProfileScreenFragment extends BaseFragment<ProfilePresenter>
        implements IProfileContract.View {

    public static ProfileScreenFragment create(String loginId, String userAvatar) {
        ProfileScreenFragment f = new ProfileScreenFragment();
        Bundle args = new Bundle();
        args.putString("loginId", loginId);
        args.putString("userAvatar", userAvatar);
        f.setArguments(args);
        return f;
    }

    private boolean isAvatarSetted;
    private View root;
    private Toolbar toolbar;
    private TabLayout tabLayout;
    private ViewPager viewPager;
    private FragmentViewPagerAdapter pagerAdapter;
    private List<FragmentPagerModel> pages;

    ImageView userImageViewBg;
    ImageView userImageView;
    ProgressBar loader;
    TextView headerName, headerLogin, headerBio;
    TextView membersCount, reposCount, gistsCount, followersCount, followingCount;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_profile;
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
    protected void initFragment(Bundle savedInstanceState) {
        isAvatarSetted = false;
        pages = null;
        pagerAdapter = new FragmentViewPagerAdapter(getChildFragmentManager());
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> getParentFragmentManager().popBackStack());
        toolbar.setTitleTextAppearance(getActivity(), R.style.Toolbar_TitleText);
        android.content.res.TypedArray colors = requireContext().obtainStyledAttributes(
                new int[]{android.R.attr.textColorPrimary});
        toolbar.setTitleTextColor(colors.getColor(0, 0));
        colors.recycle();
        toolbar.setOnMenuItemClickListener(this::onMenuClick);
        setUserAvatar();
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            float blur = 12 * getResources().getDisplayMetrics().density;
            userImageViewBg.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(
                    blur, blur, android.graphics.Shader.TileMode.CLAMP));
        }
        final float radius = 16 * getResources().getDisplayMetrics().density;
        View headerBg = root.findViewById(R.id.header_bg);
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
        android.content.res.TypedArray bg = requireContext().obtainStyledAttributes(new int[]{android.R.attr.windowBackground});
        com.google.android.material.appbar.CollapsingToolbarLayout toolbarLayout =
                root.findViewById(R.id.toolbar_layout);
        toolbarLayout.setBackground(bg.getDrawable(0));
        toolbarLayout.setContentScrim(bg.getDrawable(0));
        bg.recycle();
        View counters = root.findViewById(R.id.counters_lay);
        counters.getBackground().mutate().setAlpha(140);
        counters.setClipToOutline(true);
        com.google.android.material.appbar.AppBarLayout appBar = root.findViewById(R.id.app_bar);
        androidx.appcompat.widget.Toolbar bar = root.findViewById(R.id.toolbar);
        appBar.addOnOffsetChangedListener((layout, offset) -> {
            int range = layout.getTotalScrollRange();
            float collapsed = range == 0 ? 0f : (float) -offset / range;
            bar.getBackground().mutate().setAlpha(140 + Math.round(115 * collapsed));
            toolbar.setTitle(collapsed > 0.9f ? mPresenter.getLoginId() : "");
        });
        androidx.core.view.WindowInsetsCompat insets = androidx.core.view.ViewCompat
                .getRootWindowInsets(requireActivity().getWindow().getDecorView());
        if (insets != null) {
            int top = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars()).top;
            ((android.view.ViewGroup.MarginLayoutParams) toolbar.getLayoutParams()).topMargin = top;
            ((android.view.ViewGroup.MarginLayoutParams) root.findViewById(R.id.header_text)
                    .getLayoutParams()).topMargin =
                    top + Math.round(86 * getResources().getDisplayMetrics().density);
        }
    }

    private int windowColor() {
        android.content.res.TypedArray a = requireContext().obtainStyledAttributes(
                new int[]{android.R.attr.windowBackground});
        int color = a.getColor(0, 0xFF000000);
        a.recycle();
        return color;
    }

    private void setupTabs() {
        com.google.android.material.tabs.TabLayout tabs = root.findViewById(R.id.tab_layout);
        int[] icons = {R.drawable.ic_info_title, R.drawable.ic_activity, R.drawable.ic_star_title};
        android.content.res.TypedArray a = requireContext().obtainStyledAttributes(new int[]{android.R.attr.textColorSecondary});
        int normal = a.getColor(0, 0);
        a.recycle();
        int selected = com.maohub.util.ViewUtils.getAccentColor(requireContext());
        tabs.setTabTextColors(normal, selected);
        tabs.setTabIconTint(new android.content.res.ColorStateList(
                new int[][]{{android.R.attr.state_selected}, {}},
                new int[]{selected, normal}));
        int size = Math.round(16 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < icons.length && i < tabs.getTabCount(); i++) {
            android.graphics.drawable.LayerDrawable icon = new android.graphics.drawable.LayerDrawable(
                    new android.graphics.drawable.Drawable[]{requireContext().getDrawable(icons[i]).mutate()});
            icon.setLayerSize(0, size, size);
            tabs.getTabAt(i).setIcon(icon);
        }
        tabs.setClipToOutline(true);
    }

    private boolean onMenuClick(MenuItem item) {
        if (item.getItemId() == R.id.nav_settings) {
            ((com.maohub.ui.activity.MainActivity) requireActivity()).openSettings();
            return true;
        }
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
        return true;
    }

    @Override
    public void invalidateOptionsMenu() {
        if (toolbar == null || mPresenter.getUser() == null) return;
        toolbar.getMenu().clear();
        toolbar.inflateMenu(R.menu.menu_profile);
        toolbar.getMenu().findItem(R.id.action_follow).setVisible(!mPresenter.isMe())
                .setTitle(mPresenter.isFollowing() ? R.string.unfollow : R.string.follow);
        toolbar.getMenu().findItem(R.id.action_bookmark).setTitle(mPresenter.isBookmarked()
                ? R.string.remove_bookmark : R.string.bookmark);
        MenuItem gear = toolbar.getMenu().add(0, R.id.nav_settings, 0, R.string.settings);
        gear.setIcon(R.drawable.ic_menu_settings);
        gear.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        android.content.res.TypedArray a = requireContext()
                .obtainStyledAttributes(new int[]{android.R.attr.textColorPrimary});
        gear.getIcon().mutate().setTint(a.getColor(0, 0));
        a.recycle();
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

        if (pages == null) {
            ArrayList<Fragment> fragments = new ArrayList<>(Arrays.asList(null, null, null));
            for (Fragment f : getChildFragmentManager().getFragments()) {
                if (f instanceof ProfileInfoFragment) fragments.set(0, f);
                if (f instanceof ActivityFragment) fragments.set(1, f);
                if (f instanceof RepositoriesFragment) fragments.set(2, f);
            }
            pages = FragmentPagerModel.createProfilePagerList(getActivity(), user, fragments);
            pagerAdapter.setPagerList(pages);
            tabLayout.setVisibility(View.VISIBLE);
            tabLayout.setupWithViewPager(viewPager);
            viewPager.setAdapter(pagerAdapter);
            setupTabs();
            viewPager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
                @Override
                public void onPageSelected(int position) {
                    pages.get(position).getFragment().onFragmentShowed();
                }
            });
            viewPager.postDelayed(() -> pages.get(viewPager.getCurrentItem())
                    .getFragment().onFragmentShowed(), 100);
        } else {
            notifyUserInfoUpdated(user);
        }
    }

    private void showCounters(User user) {
        root.findViewById(R.id.counters_lay).setVisibility(View.VISIBLE);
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
        for(Fragment fragment : getChildFragmentManager().getFragments()){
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

    public void onUserAvatarClick() {
        if (!StringUtils.isBlank(mPresenter.getUserAvatar())) {
            ViewerActivity.showImage(getActivity(), mPresenter.getLoginId(),
                    mPresenter.getUserAvatar());
        }
    }

    @Override
    protected void onBindViews(View view) {
        super.onBindViews(view);
        root = view;
        toolbar = view.findViewById(R.id.toolbar);
        tabLayout = view.findViewById(R.id.tab_layout);
        viewPager = view.findViewById(R.id.view_pager);
        ActivityProfileBinding binding = ActivityProfileBinding.bind(view);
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
