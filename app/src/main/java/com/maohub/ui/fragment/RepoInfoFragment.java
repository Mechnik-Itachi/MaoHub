

package com.maohub.ui.fragment;

import com.maohub.databinding.FragmentRepoInfoBinding;

import android.content.Context;
import android.os.Bundle;
import androidx.core.widget.NestedScrollView;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.contract.IRepoInfoContract;
import com.maohub.mvp.model.Branch;
import com.maohub.mvp.model.Release;
import com.maohub.mvp.model.Repository;
import com.maohub.mvp.model.RepositoryPermissions;
import com.maohub.mvp.presenter.RepoInfoPresenter;
import com.maohub.ui.activity.IssuesActivity;
import com.maohub.ui.activity.ProfileActivity;
import com.maohub.ui.activity.RepoListActivity;
import com.maohub.ui.activity.RepositoryActivity;
import com.maohub.ui.activity.UserListActivity;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.ui.widget.webview.CodeWebView;
import com.maohub.util.BundleHelper;
import com.maohub.util.StringUtils;
import com.maohub.util.ViewUtils;


/**
 * Created by ThirtyDegreesRay on 2017/8/11 11:35:39
 */

public class RepoInfoFragment extends BaseFragment<RepoInfoPresenter>
        implements IRepoInfoContract.View,
        CodeWebView.ContentChangedListener,
        RepositoryActivity.RepositoryListener {

    public static RepoInfoFragment create(Repository repository) {
        RepoInfoFragment fragment = new RepoInfoFragment();
        fragment.setArguments(BundleHelper.builder().put("repository", repository).build());
        return fragment;
    }

    NestedScrollView nestedScrollView;
    TextView repoTitleText;
    TextView forkInfoText;
    TextView repoCreatedInfoText;
    TextView issuesNumText;
    View issueLay;
    TextView stargazersNumText;
    TextView forksNumText;
    TextView watchersNumText;

    TextView readmeTitle;
    ProgressBar readmeLoader;
    CodeWebView webView;

    private FragmentRepoInfoBinding binding;

    private boolean isReadmeSetted = false;

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_repo_info;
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
        webView.setContentChangedListener(this);
    }

    @Override
    public void showRepoInfo(Repository repository) {
//        repoDescText.setVisibility(View.GONE);

        issueLay.setVisibility(repository.isHasIssues() ? View.VISIBLE :View.GONE);
        issuesNumText.setText(String.valueOf(repository.getOpenIssuesCount()));
        stargazersNumText.setText(String.valueOf(repository.getStargazersCount()));
        forksNumText.setText(String.valueOf(repository.getForksCount()));
        watchersNumText.setText(String.valueOf(repository.getSubscribersCount()));
//        repoDescText.setText(repository.getDescription());

//        String language = StringUtils.isBlank(repository.getLanguage()) ?
//                getString(R.string.unknown) : repository.getLanguage();
//        repoCreatedInfoText.setText(String.format(Locale.getDefault(), "Language %s, size %s",
//                language, StringUtils.getSizeString(repository.getSize() * 1024)));

        String language = StringUtils.isBlank(repository.getLanguage()) ?
                getString(R.string.unknown) : repository.getLanguage();
        String text = "● " + language + " · "
                + StringUtils.getSizeString(repository.getSize() * 1024) + "\n"
                + (repository.isFork() ? getString(R.string.forked_at) : getString(R.string.created_at))
                + " " + StringUtils.getDateStr(repository.getCreatedAt());
        if (repository.getPushedAt() != null) {
            text += " · коммит " + android.text.format.DateUtils.getRelativeTimeSpanString(
                    repository.getPushedAt().getTime(), System.currentTimeMillis(),
                    android.text.format.DateUtils.MINUTE_IN_MILLIS,
                    android.text.format.DateUtils.FORMAT_ABBREV_RELATIVE);
        }
        repoCreatedInfoText.setText(text);

        if (repository.isFork() && repository.getParent() != null) {
            forkInfoText.setVisibility(View.VISIBLE);
            forkInfoText.setText(getString(R.string.forked_from)
                    .concat(" ").concat(repository.getParent().getFullName()));
        } else {
            forkInfoText.setVisibility(View.GONE);
        }

        String fullName = repository.getFullName();
        SpannableStringBuilder spannable = new SpannableStringBuilder(fullName);
        spannable.setSpan(new ForegroundColorSpan(ViewUtils.getAccentColor(getContext())),
                0, fullName.indexOf("/"), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        spannable.setSpan(new ClickableSpan() {
            @Override
            public void onClick(View widget) {
                ProfileActivity.show(getActivity(), mPresenter.getRepository().getOwner().getLogin(),
                        mPresenter.getRepository().getOwner().getAvatarUrl());
            }

            @Override
            public void updateDrawState(TextPaint ds) {

            }
        }, 0, fullName.indexOf("/"), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        repoTitleText.setMovementMethod(LinkMovementMethod.getInstance());
        repoTitleText.setText(spannable);
    }

    //TODO fix scroll conflict when have tables
    @Override
    public void showReadMe(String source, String baseUrl) {
        if (!isReadmeSetted) {
            isReadmeSetted = true;
            webView.setMdSource(source, baseUrl, true);
            readmeLoader.setVisibility(View.VISIBLE);
            readmeLoader.setIndeterminate(false);
            webView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void showReadMeLoader() {
        isReadmeSetted = false;
        readmeLoader.setVisibility(View.VISIBLE);
        readmeLoader.setIndeterminate(true);
        webView.setVisibility(View.GONE);
    }

    @Override
    public void showNoReadMe() {
        readmeTitle.setText(R.string.no_readme);
        readmeLoader.setVisibility(View.GONE);
    }

    public void onViewClicked(View view) {
        if (view.getId() == R.id.issues_lay) {
            IssuesActivity.showForRepo(getActivity(), mPresenter.getRepository().getOwner().getLogin(),
                    mPresenter.getRepository().getName());
//                showInfoToast(getString(R.string.developing));
        } else if (view.getId() == R.id.stargazers_lay) {
            if(mPresenter.getRepository().getStargazersCount() == 0) return;
            if(!canViewStargazers()) return;
            UserListActivity.show(getActivity(), UserListFragment.UserListType.STARGAZERS,
                    mPresenter.getRepository().getOwner().getLogin(),
                    mPresenter.getRepository().getName());
        } else if (view.getId() == R.id.froks_lay) {
            if(mPresenter.getRepository().getForksCount() == 0) return;
            RepoListActivity.showForks(getContext(),
                    mPresenter.getRepository().getOwner().getLogin(),
                    mPresenter.getRepository().getName());
        } else if (view.getId() == R.id.watchers_lay) {
            if(mPresenter.getRepository().getSubscribersCount() == 0) return;
            if(!canViewStargazers()) return;
            UserListActivity.show(getActivity(), UserListFragment.UserListType.WATCHERS,
                    mPresenter.getRepository().getOwner().getLogin(),
                    mPresenter.getRepository().getName());
        } else if (view.getId() == R.id.fork_info_text) {
            RepositoryActivity.show(getActivity(), mPresenter.getRepository().getParent());
        }
    }

    private boolean canViewStargazers() {
            RepositoryPermissions p = mPresenter.getRepository().getPermissions();
            return p != null && (p.isAdmin() || p.isPush());
    }

    @Override
    public void onContentChanged(int progress) {
        if (readmeLoader != null) {
            readmeLoader.setProgress(progress);
            if (progress == 100) {
                readmeLoader.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public void onScrollChanged(boolean reachedTop, int scroll) {

    }

    @Override
    public void onFragmentShowed() {
        super.onFragmentShowed();
        if(mPresenter != null) mPresenter.prepareLoadData();
    }

    @Override
    public void onRepositoryInfoUpdated(Repository repository) {
        if(mPresenter == null){
            getArguments().putParcelable("repository", repository);
        }else{
            mPresenter.setRepository(repository);
            mPresenter.setLoaded(false);
            mPresenter.prepareLoadData();
        }
    }

    @Override
    public void onBranchChanged(Branch branch) {
        if(mPresenter == null){
            getArguments().putString("curBranch", branch.getName());
        }else{
            mPresenter.setCurBranch(branch.getName());
            mPresenter.setLoaded(false);
            mPresenter.prepareLoadData();
        }
    }

    @Override
    public void scrollToTop() {
        super.scrollToTop();
        nestedScrollView.scrollTo(0, 0);
    }

    @Override
    protected void onBindViews(android.view.View root) {
        super.onBindViews(root);
        binding = FragmentRepoInfoBinding.bind(root);
        nestedScrollView = binding.scrollView;
        repoTitleText = binding.repoTitleText;
        forkInfoText = binding.forkInfoText;
        repoCreatedInfoText = binding.repoCreatedInfoText;
        android.view.View act = getParentFragment() != null ? getParentFragment().requireView()
                : requireActivity().findViewById(android.R.id.content);
        issuesNumText = act.findViewById(R.id.issues_num_text);
        issueLay = act.findViewById(R.id.issues_lay);
        stargazersNumText = act.findViewById(R.id.stargazers_num_text);
        forksNumText = act.findViewById(R.id.forks_num_text);
        watchersNumText = act.findViewById(R.id.watchers_num_text);
        for (int id : new int[]{R.id.issues_lay, R.id.stargazers_lay,
                R.id.froks_lay, R.id.watchers_lay}) {
            act.findViewById(id).setOnClickListener(this::onViewClicked);
        }
        readmeTitle = binding.readmeTitle;
        readmeLoader = binding.readmeLoader;
        webView = binding.webView;
        binding.forkInfoText.setOnClickListener(v -> onViewClicked(v));
    }
    
    @Override
    public void showReleases(Release latest, int tagsCount) {
        if (binding == null || (latest == null && tagsCount == 0)) return;
        binding.releasesBtn.setVisibility(View.VISIBLE);
        binding.releasesIcon.setColorFilter(binding.releasesName.getCurrentTextColor());
        boolean isLatest = latest != null && !latest.isPreRelease() && !latest.isDraft();
        binding.releasesLatest.setVisibility(isLatest ? View.VISIBLE : View.GONE);
        if (latest != null) {
            binding.releasesName.setText(StringUtils.isBlank(latest.getName())
                    ? latest.getTagName() : latest.getName());
            binding.releasesTime.setText(latest.getPublishedAt() == null ? "›"
                    : android.text.format.DateUtils.getRelativeTimeSpanString(
                            latest.getPublishedAt().getTime(), System.currentTimeMillis(),
                            android.text.format.DateUtils.MINUTE_IN_MILLIS,
                            android.text.format.DateUtils.FORMAT_ABBREV_RELATIVE) + " ›");
        } else {
            binding.releasesName.setText("Теги: " + (tagsCount >= 30 ? "30+" : tagsCount));
            binding.releasesTime.setText("›");
        }
        binding.releasesBtn.setOnClickListener(v -> {
            Repository repo = mPresenter.getRepository();
            if (latest != null) {
                com.maohub.ui.activity.ReleasesActivity.show(getActivity(),
                        repo.getOwner().getLogin(), repo.getName());
            } else {
                com.maohub.util.AppOpener.openInBrowser(getActivity(),
                        "https://github.com/" + repo.getFullName() + "/tags");
            }
        });
    }
}
