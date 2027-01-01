package com.maohub.ui.fragment;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import androidx.annotation.NonNull;

import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.contract.IStepsContract;
import com.maohub.mvp.model.WorkflowJob;
import com.maohub.mvp.presenter.StepsPresenter;
import com.maohub.ui.activity.LogActivity;
import com.maohub.ui.adapter.StepsAdapter;
import com.maohub.ui.fragment.base.ListFragment;
import com.maohub.util.BundleHelper;

import java.util.ArrayList;

public class StepsFragment extends ListFragment<StepsPresenter, StepsAdapter>
        implements IStepsContract.View {

    public static StepsFragment create(@NonNull String user, @NonNull String repo,
                                       long jobId, @NonNull String jobJson) {
        StepsFragment fragment = new StepsFragment();
        fragment.setArguments(BundleHelper.builder()
                .put("user", user).put("repo", repo)
                .put("jobId", jobId).put("jobJson", jobJson).build());
        return fragment;
    }

    @Override
    public void showSteps(ArrayList<WorkflowJob.Step> steps) {
        ArrayList<WorkflowJob.Step> list = new ArrayList<>();
        list.add(WorkflowJob.Step.of(getString(R.string.all_log)));
        if (steps != null) list.addAll(steps);
        adapter.setData(list);
        postNotifyDataSetChanged();
        pollHandler.removeCallbacks(pollRunnable);
        WorkflowJob job = new com.google.gson.Gson()
                .fromJson(mPresenter.getJobJson(), WorkflowJob.class);
        if (job != null && !"completed".equals(job.getStatus()) && pollCount++ < 120) {
            pollHandler.postDelayed(pollRunnable, 5000);
        }
    }

    @Override
    public void onItemClick(int position, @NonNull View view) {
        super.onItemClick(position, view);
        WorkflowJob job = new com.google.gson.Gson()
                .fromJson(mPresenter.getJobJson(), WorkflowJob.class);
        if (job == null || !"completed".equals(job.getStatus())) {
            showInfoToast(getString(R.string.log_not_ready));
            return;
        }
        WorkflowJob.Step step = adapter.getData().get(position);
        LogActivity.show(getActivity(), mPresenter.getUser(), mPresenter.getRepo(),
                mPresenter.getJobId(), mPresenter.getJobJson(), position - 1, step.getName());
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
        mPresenter.loadSteps();
    }

    @Override
    protected String getEmptyTip() {
        return getString(R.string.no_jobs);
    }
    
    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private int pollCount;

    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (mPresenter != null) mPresenter.refreshSteps();
        }
    };

    @Override
    public void onDestroyView() {
        pollHandler.removeCallbacks(pollRunnable);
        super.onDestroyView();
    }
}
