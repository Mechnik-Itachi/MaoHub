package com.maohub.ui.fragment;

import android.os.Bundle;
import androidx.annotation.NonNull;
import android.view.View;

import com.maohub.R;
import com.maohub.ui.activity.RunActivity;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.contract.IActionsContract;
import com.maohub.mvp.model.Workflow;
import com.maohub.mvp.model.WorkflowRun;
import com.maohub.mvp.presenter.ActionsPresenter;
import com.maohub.ui.adapter.WorkflowRunAdapter;
import com.maohub.ui.fragment.base.ListFragment;
import com.maohub.ui.widget.WorkflowsSheet;
import com.maohub.util.AppOpener;
import com.maohub.util.BundleHelper;

import java.util.ArrayList;

/**
 * GitHub Actions tab of the repository: list of workflow runs.
 */
public class ActionsFragment extends ListFragment<ActionsPresenter, WorkflowRunAdapter>
        implements IActionsContract.View {

    public static ActionsFragment create(@NonNull String user, @NonNull String repo) {
        ActionsFragment fragment = new ActionsFragment();
        fragment.setArguments(BundleHelper.builder()
                .put("user", user).put("repo", repo).build());
        return fragment;
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        super.initFragment(savedInstanceState);
        setLoadMoreEnable(true);
    }

    @Override
    public void showWorkflowRuns(ArrayList<WorkflowRun> runs) {
        adapter.setData(runs);
        postNotifyDataSetChanged();
    }

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_list;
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
    protected void onReLoadData() {
        mPresenter.loadWorkflowRuns(true, 1);
    }

    @Override
    protected String getEmptyTip() {
        return getString(R.string.no_workflow_runs);
    }

    @Override
    protected void onLoadMore(int page) {
        super.onLoadMore(page);
        mPresenter.loadWorkflowRuns(false, page);
    }

    @Override
    public void onFragmentShowed() {
        super.onFragmentShowed();
        if (mPresenter != null) mPresenter.prepareLoadData();
        View fab = getActivity() == null ? null : getActivity().findViewById(R.id.workflows_fab);
        if (fab != null) {
            fab.setVisibility(View.VISIBLE);
            fab.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    mPresenter.loadWorkflows();
                }
            });
        }
    }

    @Override
    public void onItemClick(int position, @NonNull View view) {
        super.onItemClick(position, view);
        WorkflowRun run = adapter.getData().get(position);
        RunActivity.show(getActivity(), mPresenter.getUser(), mPresenter.getRepo(), run);
    }

    @Override
    public void showWorkflows(ArrayList<Workflow> workflows) {
        new WorkflowsSheet(getActivity(), workflows).show();
    }

    @Override
    public void onFragmentHided() {
        super.onFragmentHided();
        View fab = getActivity() == null ? null : getActivity().findViewById(R.id.workflows_fab);
        if (fab != null) fab.setVisibility(View.GONE);
    }
}
