package com.maohub.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import androidx.core.widget.NestedScrollView;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.view.Menu;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.common.GlideApp;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerActivityComponent;
import com.maohub.inject.module.ActivityModule;
import com.maohub.mvp.contract.IReleaseInfoContract;
import com.maohub.mvp.model.Release;
import com.maohub.mvp.presenter.ReleaseInfoPresenter;
import com.maohub.ui.activity.base.BaseActivity;
import com.maohub.ui.widget.DownloadSourceDialog;
import com.maohub.ui.widget.webview.CodeWebView;
import com.maohub.util.BundleHelper;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;
import com.maohub.util.ViewUtils;

import com.maohub.databinding.ActivityReleaseInfoBinding;

/**
 * Created by ThirtyDegreesRay on 2017/9/16 13:13:46
 */

public class ReleaseInfoActivity extends BaseActivity<ReleaseInfoPresenter>
        implements IReleaseInfoContract.View {

    public static void show(Activity activity, @NonNull String owner, @NonNull String repoName,
                            @NonNull String tagName) {
        Intent intent = createIntent(activity, owner, repoName, tagName);
        open(activity, intent);
    }

    public static void show(Activity activity, @NonNull String owner,
                            @NonNull String repoName, @Nullable Release release) {
        Intent intent = new Intent(activity, ReleaseInfoActivity.class);
        intent.putExtras(BundleHelper.builder().put("release", release)
                .put("owner", owner).put("repoName", repoName).build());
        open(activity, intent);
    }

    public static Intent createIntent(Activity activity, @NonNull String owner, @NonNull String repoName,
                                      @NonNull String tagName) {
        return new Intent(activity, ReleaseInfoActivity.class)
                .putExtras(BundleHelper.builder()
                        .put("tagName", tagName)
                        .put("owner", owner)
                        .put("repoName", repoName).build());
    }

    NestedScrollView scrollView;
    CodeWebView webView;
    ImageView userAvatar;
    TextView userName;
    FloatingActionButton downloadBn;
    ProgressBar loader;

    private static void open(Activity activity, Intent intent) {
        if (activity instanceof MainActivity) {
            ((MainActivity) activity).pushScreen(com.maohub.ui.fragment.ReleaseInfoScreenFragment
                    .create(intent.getExtras()), "sub");
            return;
        }
        activity.startActivity(intent);
    }

    @Override
    public void showReleaseInfo(Release release) {
        downloadBn.setVisibility(View.VISIBLE);
        webView.setMdSource(StringUtils.isBlank(release.getBodyHtml()) ?
                release.getBody() : release.getBodyHtml(), null);

        GlideApp.with(getActivity())
                .load(release.getAuthor().getAvatarUrl())
                .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                .into(userAvatar);

        String time = StringUtils.getNewsTimeStr(getActivity(), release.getPublishedAt());
        String timeStr = "";
        if (time.contains("-")) {
            timeStr = getString(R.string.released_this)
                    .concat(" ").concat(getString(R.string.on))
                    .concat(" ").concat(time);
        } else {
            timeStr = getString(R.string.released_this)
                    .concat(" ").concat(time);
        }

        String str = release.getAuthor().getLogin().concat(" ").concat(timeStr);
        SpannableStringBuilder spannable = new SpannableStringBuilder(str);
        ForegroundColorSpan colorSpan = new ForegroundColorSpan(ViewUtils.getAccentColor(getActivity()));
        spannable.setSpan(colorSpan, 0, release.getAuthor().getLogin().length(),
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        userName.setText(spannable);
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
        return R.layout.activity_release_info;
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        ActivityReleaseInfoBinding binding = ActivityReleaseInfoBinding.bind(
                  ((android.view.ViewGroup) findViewById(android.R.id.content)).getChildAt(0));
        scrollView = binding.scrollView;
        webView = binding.webView;
        userAvatar = binding.userAvatar;
        userName = binding.userName;
        downloadBn = binding.downloadBn;
        loader = binding.loader;
        downloadBn.setOnClickListener(v -> showDownloadDialog());
        userName.setOnClickListener(v -> onUserClick());
        userAvatar.setOnClickListener(v -> onUserClick());
        setToolbarBackEnable();
        setToolbarTitle(mPresenter.getTagName(),
                mPresenter.getOwner().concat("/").concat(mPresenter.getRepoName()));
        downloadBn.setVisibility(View.GONE);
        setToolbarScrollAble(true);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        return super.onCreateOptionsMenu(menu);
    }

    public void showDownloadDialog() {
        DownloadSourceDialog.show(getActivity(), mPresenter.getRepoName(),
                mPresenter.getRelease().getTagName(), mPresenter.getRelease());
    }

    public void onUserClick() {
        ProfileActivity.show(getActivity(), userAvatar, mPresenter.getRelease().getAuthor().getLogin(),
                mPresenter.getRelease().getAuthor().getAvatarUrl());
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
    protected void onToolbarDoubleClick() {
        super.onToolbarDoubleClick();
        scrollView.scrollTo(0, 0);
    }
}
