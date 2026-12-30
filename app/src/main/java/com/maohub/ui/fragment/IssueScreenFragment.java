package com.maohub.ui.fragment;

import com.maohub.databinding.ActivityIssueDetailBinding;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import androidx.fragment.app.Fragment;
import androidx.appcompat.app.AlertDialog;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.maohub.AppData;
import com.maohub.R;
import com.maohub.common.GlideApp;
import com.maohub.inject.component.AppComponent;
import com.maohub.mvp.contract.IIssueDetailContract;
import com.maohub.mvp.model.Issue;
import com.maohub.mvp.model.IssueEvent;
import com.maohub.mvp.presenter.IssueDetailPresenter;
import com.maohub.ui.fragment.IssueTimelineFragment;
import com.maohub.ui.fragment.base.ListFragment;
import com.maohub.ui.widget.ZoomAbleFloatingActionButton;
import com.maohub.util.AppOpener;
import com.maohub.util.AppUtils;
import com.maohub.util.PrefUtils;
import androidx.appcompat.widget.Toolbar;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.ui.activity.IssueDetailActivity;
import com.maohub.ui.activity.EditIssueActivity;
import com.maohub.ui.activity.MarkdownEditorActivity;
import com.maohub.ui.activity.ProfileActivity;
import com.maohub.ui.fragment.base.BaseFragment;

public class IssueScreenFragment extends BaseFragment<IssueDetailPresenter>
        implements IIssueDetailContract.View, ListFragment.ListScrollListener {

    public static IssueScreenFragment create(Bundle args) {
        IssueScreenFragment f = new IssueScreenFragment();
        f.setArguments(args);
        return f;
    }

    private Toolbar toolbar;
    ImageView userImageView;
    TextView issueTitle;
    ImageView issueStateImg;
    TextView issueStateText;
    ZoomAbleFloatingActionButton commentBn;
    FloatingActionButton editBn;
    ProgressBar loader;
    TextView toolbarTitle;

    private IssueTimelineFragment issueTimelineFragment;

    private final int ADD_COMMENT_REQUEST_CODE = 100;
    private static final int EDIT_COMMENT_REQUEST_CODE = IssueDetailActivity.EDIT_COMMENT_REQUEST_CODE;
    private static final int EDIT_ISSUE_REQUEST_CODE = IssueDetailActivity.EDIT_ISSUE_REQUEST_CODE;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_issue_detail;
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
        issueTimelineFragment = (IssueTimelineFragment) getChildFragmentManager()
                .findFragmentById(R.id.container);
        if (issueTimelineFragment != null) issueTimelineFragment.setListScrollListener(this);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> getParentFragmentManager().popBackStack());
        toolbar.setOnMenuItemClickListener(this::onMenuClick);
        toolbarTitle.setText(getString(R.string.issue));
        commentBn.setVisibility(View.GONE);
        ((android.view.ViewGroup.MarginLayoutParams) commentBn.getLayoutParams()).bottomMargin =
                Math.round(92 * getResources().getDisplayMetrics().density);
    }

    @Override
    public void invalidateOptionsMenu() {
        if (toolbar == null || mPresenter.getIssue() == null) return;
        toolbar.getMenu().clear();
        toolbar.inflateMenu(R.menu.menu_issue_detail);
        Menu menu = toolbar.getMenu();
            boolean isCanToggle = AppData.INSTANCE.getLoggedUser().getLogin()
                    .equals(mPresenter.getIssue().getUser().getLogin()) ||
                    AppData.INSTANCE.getLoggedUser().getLogin()
                            .equals(mPresenter.getIssue().getRepoAuthorName());
            boolean isOpen = mPresenter.getIssue().getState().equals(Issue.IssueState.open);
            if (isCanToggle) {
                MenuItem item = menu.findItem(R.id.action_issue_toggle);
                item.setTitle(isOpen ? R.string.close : R.string.reopen);
            } else {
                menu.removeItem(R.id.action_issue_toggle);
            }
    }

    private boolean onMenuClick(MenuItem item) {
        if (item.getItemId() == R.id.action_open_in_browser) {
            AppOpener.openInCustomTabsOrBrowser(getActivity(), mPresenter.getIssue().getHtmlUrl());
            return true;
        } else if (item.getItemId() == R.id.action_share) {
            AppOpener.shareText(getActivity(), mPresenter.getIssue().getHtmlUrl());
            return true;
        } else if (item.getItemId() == R.id.action_copy_url) {
            AppUtils.copyToClipboard(getActivity(), mPresenter.getIssue().getHtmlUrl());
            return true;
        } else if (item.getItemId() == R.id.action_issue_toggle) {
            showToggleIssueWarning();
            return true;
        }

        return false;
    }

    @Override
    public void showIssue(final Issue issue) {
        toolbarTitle.setText(getString(R.string.issue).concat(" #").concat(String.valueOf(issue.getNumber())));
        GlideApp.with(getActivity())
                .load(issue.getUser().getAvatarUrl())
                .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                .into(userImageView);
        issueTitle.setText(issue.getTitle());
        commentBn.setVisibility(issue.isLocked() ? View.GONE : View.VISIBLE);

        String commentStr = String.valueOf(issue.getCommentNum()).concat(" ")
                .concat(getString(R.string.comments).toLowerCase());
        if (Issue.IssueState.open.equals(issue.getState())) {
            issueStateImg.setImageResource(R.drawable.ic_issues);
            issueStateText.setText(getString(R.string.open).concat("    ").concat(commentStr));
        } else {
            issueStateImg.setImageResource(R.drawable.ic_issues_closed);
            issueStateText.setText(getString(R.string.closed).concat("    ").concat(commentStr));
        }
        invalidateOptionsMenu();

        if (issueTimelineFragment == null) {
            issueTimelineFragment = IssueTimelineFragment.create(issue);
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (!isAdded()) return;
                    getChildFragmentManager()
                            .beginTransaction()
                            .add(R.id.container, issueTimelineFragment)
                            .commitAllowingStateLoss();
                }
            }, 500);
            issueTimelineFragment.setListScrollListener(this);
        }

        String loggedUser = AppData.INSTANCE.getLoggedUser().getLogin();
        boolean editAble = loggedUser.equals(issue.getUser().getLogin()) ||
                loggedUser.equals(issue.getRepoAuthorName());
        editBn.setVisibility(editAble ? View.VISIBLE : View.GONE);
        commentBn.setVisibility(View.VISIBLE);

    }

    @Override
    public void showAddedComment(@NonNull IssueEvent event) {
        issueTimelineFragment.addComment(event);
    }

    @Override
    public void showAddCommentPage(@Nullable String text) {
        MarkdownEditorActivity.show(getActivity(), R.string.comment, ADD_COMMENT_REQUEST_CODE,
                text, issueTimelineFragment == null ? null : issueTimelineFragment.getIssueUsersExceptMe());
    }

    public void onCommentBnClicked() {
        showAddCommentPage(null);
    }

    public void onEditBnClicked() {
        EditIssueActivity.showForEdit(getActivity(), mPresenter.getIssue(), EDIT_ISSUE_REQUEST_CODE);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (resultCode != android.app.Activity.RESULT_OK) return;
        if (requestCode == ADD_COMMENT_REQUEST_CODE) {
            String text = data.getExtras().getString("text");
            mPresenter.addComment(text);
            return;
        } else if (requestCode == EDIT_COMMENT_REQUEST_CODE) {
            String text = data.getExtras().getString("text");
            issueTimelineFragment.onEditComment(text);
            return;
        } else if (requestCode == EDIT_ISSUE_REQUEST_CODE) {
            Issue issue = data.getParcelableExtra("issue");
            mPresenter.setIssue(issue);
            issueTitle.setText(issue.getTitle());
            issueTimelineFragment.onEditIssue(issue);
        }
        super.onActivityResult(requestCode, resultCode, data);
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

    public void onUserAvatarClick() {
        if (mPresenter.getIssue() != null) {
            Issue issue = mPresenter.getIssue();
            ProfileActivity.show(getActivity(), userImageView,
                    issue.getUser().getLogin(), issue.getUser().getAvatarUrl());
        }
    }

    @Override
    public void onScrollUp() {
        commentBn.zoomIn();
    }

    @Override
    public void onScrollDown() {
        commentBn.zoomOut();
    }

    private void showToggleIssueWarning(){
        String msg = String.format(getString(R.string.toggle_issue_warning),
                mPresenter.getIssue().getState().equals(Issue.IssueState.open) ?
                getString(R.string.close) : getString(R.string.reopen));
        new AlertDialog.Builder(getActivity())
                .setTitle(R.string.warning_dialog_tile)
                .setMessage(msg)
                .setPositiveButton(R.string.confirm, (dialog, which) -> mPresenter.toggleIssueState())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }


    @Override
    protected void onBindViews(View view) {
        super.onBindViews(view);
        toolbar = view.findViewById(R.id.toolbar);
        ActivityIssueDetailBinding binding = ActivityIssueDetailBinding.bind(view);
        userImageView = binding.userAvatar;
        issueTitle = binding.issueTitle;
        issueStateImg = binding.issueStateImg;
        issueStateText = binding.issueStateText;
        commentBn = binding.commentBn;
        editBn = binding.editBn;
        loader = binding.loader;
        toolbarTitle = binding.toolbarTitle;
        binding.commentBn.setOnClickListener(v -> onCommentBnClicked());
        binding.editBn.setOnClickListener(v -> onEditBnClicked());
        binding.userAvatar.setOnClickListener(v -> onUserAvatarClick());
    }
}
