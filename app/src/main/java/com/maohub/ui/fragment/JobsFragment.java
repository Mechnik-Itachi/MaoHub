package com.maohub.ui.fragment;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;

import com.google.gson.Gson;

import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.model.WorkflowRun;
import com.maohub.mvp.contract.IJobsContract;
import com.maohub.mvp.model.WorkflowJob;
import com.maohub.mvp.presenter.JobsPresenter;
import com.maohub.ui.adapter.JobsAdapter;
import com.maohub.ui.activity.StepsActivity;
import com.maohub.ui.fragment.base.ListFragment;
import com.maohub.util.BundleHelper;

import java.util.ArrayList;

public class JobsFragment extends ListFragment<JobsPresenter, JobsAdapter>
        implements IJobsContract.View {

    public static JobsFragment create(@NonNull String user, @NonNull String repo, long runId, String runJson) {
        JobsFragment fragment = new JobsFragment();
        fragment.setArguments(BundleHelper.builder()
                .put("user", user).put("repo", repo).put("runId", runId).put("runJson", runJson).build());
        return fragment;
    }

    @Override
    public void showJobs(ArrayList<WorkflowJob> jobs) {
        adapter.setRun(new Gson().fromJson(mPresenter.getRunJson(), WorkflowRun.class));
        adapter.setData(jobs);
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
        mPresenter.loadJobs();
    }

    @Override
    protected String getEmptyTip() {
        return getString(R.string.no_jobs);
    }

    @Override
    public void onItemClick(int position, @NonNull View view) {
        super.onItemClick(position, view);
        if (position == 0) return;
        WorkflowJob job = adapter.getData().get(position - 1);
        StepsActivity.show(getActivity(), mPresenter.getUser(), mPresenter.getRepo(), job);
    }

    public void runAction(int action) {
        mPresenter.runAction(action);
    }

    @Override
    public void onRunActionDone(int action) {
        if (action == JobsPresenter.ACTION_DELETE) {
            getActivity().finish();
            return;
        }
        showInfoToast(getString(action == JobsPresenter.ACTION_RERUN
                ? R.string.run_rerun_started : R.string.run_cancel_requested));
        mPresenter.loadJobs();
    }
}
