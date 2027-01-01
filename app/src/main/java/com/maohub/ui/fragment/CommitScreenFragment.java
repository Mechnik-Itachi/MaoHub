package com.maohub.ui.fragment;

import android.os.Bundle;
import androidx.annotation.NonNull;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import androidx.fragment.app.Fragment;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.maohub.R;
import com.maohub.common.GlideApp;
import com.maohub.inject.component.AppComponent;
import com.maohub.mvp.contract.ICommitDetailContract;
import com.maohub.mvp.model.RepoCommit;
import com.maohub.mvp.model.RepoCommitExt;
import com.maohub.mvp.presenter.CommitDetailPresenter;
import com.maohub.ui.fragment.CommitFilesFragment;
import com.maohub.util.AppOpener;
import com.maohub.util.AppUtils;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;
import com.maohub.databinding.ActivityCommitDetailBinding;
import de.hdodenhof.circleimageview.CircleImageView;
import androidx.appcompat.widget.Toolbar;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.ui.activity.ProfileActivity;
import com.maohub.ui.fragment.base.BaseFragment;

public class CommitScreenFragment extends BaseFragment<CommitDetailPresenter>
        implements ICommitDetailContract.View {

    public static CommitScreenFragment create(Bundle args) {
        CommitScreenFragment f = new CommitScreenFragment();
        f.setArguments(args);
        return f;
    }

    private Toolbar toolbar;
    CircleImageView userAvatar;
    TextView commitMessage;
    TextView changedFileCount;
    TextView addtionsCount;
    TextView deletionsCount;
    TextView toolbarTitle;

    ProgressBar loader;
    FloatingActionButton commentBn;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_commit_detail;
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
    protected void onBindViews(View view) {
        super.onBindViews(view);
        ActivityCommitDetailBinding binding =
                ActivityCommitDetailBinding.bind(view.findViewById(R.id.root_layout));
        toolbar = view.findViewById(R.id.toolbar);
        userAvatar = binding.userAvatar;
        commitMessage = binding.commitMessage;
        changedFileCount = binding.changedFilesCount;
        addtionsCount = binding.additionsCount;
        deletionsCount = binding.deletionsCount;
        toolbarTitle = binding.toolbarTitle;
        loader = binding.loader;
        commentBn = binding.commentBn;
        commitMessage.setOnClickListener(v -> onCommitMessageClick());
        userAvatar.setOnClickListener(v -> onUserAvatarClick());
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        commitFilesFragment = (CommitFilesFragment) getChildFragmentManager()
                .findFragmentById(R.id.container);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> getParentFragmentManager().popBackStack());
        toolbar.setOnMenuItemClickListener(this::onMenuClick);
        toolbarTitle.setText(getString(R.string.commit));
        commentBn.setVisibility(View.GONE);
    }

    public void invalidateOptionsMenu() {
        if (toolbar == null || mPresenter.getCommit() == null) return;
        toolbar.getMenu().clear();
        toolbar.inflateMenu(R.menu.menu_commit_detail);
    }

    @Override
    public void showCommit(RepoCommit commit) {
        toolbarTitle.setText(getString(R.string.commit).concat(" ").concat(commit.getShortSha()));
        if (commit.getAuthor() != null) {
            GlideApp.with(getActivity())
                    .load(commit.getAuthor().getAvatarUrl())
                    .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                    .into(userAvatar);
        } else {
            userAvatar.setImageResource(R.drawable.ic_question);
        }
        String commitDateStr = getString(R.string.committed).concat(" ").concat(
                StringUtils.getNewsTimeStr(getActivity(), commit.getCommit().getAuthor().getDate()));
        commitMessage.setText(commitDateStr.concat("\n").concat(commit.getCommit().getMessage()));
        invalidateOptionsMenu();
    }

    private CommitFilesFragment commitFilesFragment;

    @Override
    public void showCommitInfo(RepoCommitExt commitExt) {
        showCommit(commitExt);

        changedFileCount.setText(String.valueOf(commitExt.getFiles().size()));
        addtionsCount.setText(String.valueOf(commitExt.getStats().getAdditions()));
        deletionsCount.setText(String.valueOf(commitExt.getStats().getDeletions()));

        if (commitFilesFragment == null) {
            commitFilesFragment = CommitFilesFragment.create(commitExt.getFiles());
            getChildFragmentManager()
                    .beginTransaction()
                    .add(R.id.container, commitFilesFragment)
                    .commitAllowingStateLoss();
        } else {
            commitFilesFragment.showCommitFiles(commitExt.getFiles());
        }

    }

    @Override
    public void showUserAvatar(String userAvatarUrl) {
        GlideApp.with(getActivity())
                .load(userAvatarUrl)
                .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                .into(userAvatar);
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

    private boolean onMenuClick(MenuItem item) {
        if (item.getItemId() == R.id.action_open_in_browser) {
            AppOpener.openInCustomTabsOrBrowser(getActivity(), mPresenter.getCommit().getHtmlUrl());
            return true;
        } else if (item.getItemId() == R.id.action_share) {
            AppOpener.shareText(getActivity(), mPresenter.getCommit().getHtmlUrl());
            return true;
        } else if (item.getItemId() == R.id.action_copy_url) {
            AppUtils.copyToClipboard(getActivity(), mPresenter.getCommit().getHtmlUrl());
            return true;
        }
        return false;
    }

    public void onCommitMessageClick() {
        commitMessage.setMaxLines(commitMessage.getMaxLines() == 6 ? 20 : 6);
    }

    public void onUserAvatarClick() {
        if (mPresenter.getCommit() != null && mPresenter.getCommit().getAuthor() != null) {
            RepoCommit commit = mPresenter.getCommit();
            ProfileActivity.show(getActivity(), userAvatar,
                    commit.getAuthor().getLogin(), commit.getAuthor().getAvatarUrl());
        }
    }

    public void finishActivity() {
        getParentFragmentManager().popBackStack();
    }
}
