package com.maohub.ui.fragment;

import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.ViewGroup;

import androidx.appcompat.widget.Toolbar;

import com.maohub.R;
import com.maohub.common.GlideApp;
import com.maohub.databinding.ActivityReleaseInfoBinding;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.contract.IReleaseInfoContract;
import com.maohub.mvp.model.Release;
import com.maohub.mvp.presenter.ReleaseInfoPresenter;
import com.maohub.ui.activity.ProfileActivity;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.ui.widget.DownloadSourceDialog;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;
import com.maohub.util.ViewUtils;

public class ReleaseInfoScreenFragment extends BaseFragment<ReleaseInfoPresenter>
        implements IReleaseInfoContract.View {

    public static ReleaseInfoScreenFragment create(Bundle args) {
        ReleaseInfoScreenFragment screen = new ReleaseInfoScreenFragment();
        screen.setArguments(args);
        return screen;
    }

    private ActivityReleaseInfoBinding binding;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_release_info;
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
        binding = ActivityReleaseInfoBinding.bind(root);
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        Toolbar toolbar = binding.getRoot().findViewById(R.id.toolbar);
        toolbar.setTitle(mPresenter.getTagName());
        toolbar.setSubtitle(mPresenter.getOwner() + "/" + mPresenter.getRepoName());
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> getParentFragmentManager().popBackStack());

        binding.downloadBn.setVisibility(View.GONE);
        binding.downloadBn.setOnClickListener(v -> DownloadSourceDialog.show(requireActivity(),
                mPresenter.getRepoName(), mPresenter.getRelease().getTagName(),
                mPresenter.getRelease()));
        ViewGroup.MarginLayoutParams params =
                (ViewGroup.MarginLayoutParams) binding.downloadBn.getLayoutParams();
        params.bottomMargin += (int) (76 * getResources().getDisplayMetrics().density);

        binding.userName.setOnClickListener(v -> onUserClick());
        binding.userAvatar.setOnClickListener(v -> onUserClick());
        binding.webView.setVerticalScrollBarEnabled(false);
        binding.webView.setHorizontalScrollBarEnabled(false);
    }

    private void onUserClick() {
        Release release = mPresenter.getRelease();
        if (release == null) return;
        ProfileActivity.show(requireActivity(), binding.userAvatar,
                release.getAuthor().getLogin(), release.getAuthor().getAvatarUrl());
    }

    @Override
    public void showReleaseInfo(Release release) {
        if (getContext() == null) return;
        binding.downloadBn.setVisibility(View.VISIBLE);
        binding.webView.setMdSource(StringUtils.isBlank(release.getBodyHtml()) ?
                release.getBody() : release.getBodyHtml(), null);
        GlideApp.with(this)
                .load(release.getAuthor().getAvatarUrl())
                .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                .into(binding.userAvatar);

        String time = StringUtils.getNewsTimeStr(getContext(), release.getPublishedAt());
        String timeStr = getString(R.string.released_this)
                + (time.contains("-") ? " " + getString(R.string.on) : "") + " " + time;
        String login = release.getAuthor().getLogin();
        SpannableStringBuilder spannable = new SpannableStringBuilder(login + " " + timeStr);
        spannable.setSpan(new ForegroundColorSpan(ViewUtils.getAccentColor(getContext())),
                0, login.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        binding.userName.setText(spannable);
    }

    @Override
    public void showLoading() {
        super.showLoading();
        binding.loader.setVisibility(View.VISIBLE);
    }

    @Override
    public void hideLoading() {
        super.hideLoading();
        binding.loader.setVisibility(View.GONE);
    }
}