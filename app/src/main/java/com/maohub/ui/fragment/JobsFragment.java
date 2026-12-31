package com.maohub.ui.fragment;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import androidx.annotation.NonNull;

import com.google.gson.Gson;

import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.contract.IJobsContract;
import com.maohub.mvp.model.Artifact;
import com.maohub.mvp.model.CheckAnnotation;
import com.maohub.mvp.model.WorkflowRun;
import com.maohub.mvp.model.WorkflowJob;
import com.maohub.mvp.presenter.JobsPresenter;
import com.maohub.R;
import com.maohub.ui.activity.StepsActivity;
import com.maohub.ui.activity.RunActivity;
import com.maohub.ui.adapter.JobsAdapter;
import com.maohub.ui.fragment.base.ListFragment;
import com.maohub.util.AppOpener;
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
        if (!runSet) {
            adapter.setRun(new Gson().fromJson(mPresenter.getRunJson(), WorkflowRun.class));
            runSet = true;
        }
        adapter.setArtifactListener(new JobsAdapter.OnArtifactClickListener() {
            @Override
            public void onArtifactClick(Artifact artifact) {
                mPresenter.downloadArtifact(artifact);
            }
        });
        adapter.setData(jobs);
        postNotifyDataSetChanged();
        pollHandler.removeCallbacks(pollRunnable);
        boolean active = jobs.isEmpty();
        for (WorkflowJob job : jobs) {
            if (!"completed".equals(job.getStatus())) active = true;
        }
        if (active && pollCount++ < 120) pollHandler.postDelayed(pollRunnable, 5000);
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
        WorkflowJob job = adapter.getJobAt(position);
        if (job == null) return;
        StepsActivity.show(getActivity(), mPresenter.getUser(), mPresenter.getRepo(), job);
    }

    public void runAction(int action) {
        mPresenter.runAction(action);
    }

    @Override
    public void onRunActionDone(int action) {
        pollCount = 0;
        if (action == JobsPresenter.ACTION_DELETE) {
            if (getParentFragment() instanceof SimpleScreenFragment) {
                getParentFragment().getParentFragmentManager().popBackStack();
            } else {
                getActivity().finish();
            }
            return;
        }
        showInfoToast(getString(action == JobsPresenter.ACTION_RERUN
                ? R.string.run_rerun_started : R.string.run_cancel_requested));
        mPresenter.loadJobs();
    }
    
    @Override
    public void showArtifacts(ArrayList<Artifact> artifacts) {
        adapter.setArtifacts(artifacts);
        postNotifyDataSetChanged();
    }

    @Override
    public void showAnnotations(ArrayList<CheckAnnotation> annotations) {
        adapter.setAnnotations(annotations);
        postNotifyDataSetChanged();
    }

    @Override
    public void onArtifactUrl(String url, String fileName) {
        AppOpener.startDownload(getActivity(), url, fileName);
    }
    
    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private int pollCount;
    private boolean runSet;

    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (mPresenter != null) mPresenter.refreshJobs();
        }
    };

    private WorkflowRun shownRun;

    @Override
    public void onViewCreated(View view, @androidx.annotation.Nullable android.os.Bundle state) {
        super.onViewCreated(view, state);
        updateMenu(new Gson().fromJson(getArguments().getString("runJson"), WorkflowRun.class));
    }

    private void updateMenu(WorkflowRun run) {
        shownRun = run;
        if (!(getParentFragment() instanceof SimpleScreenFragment)) return;
        androidx.appcompat.widget.Toolbar toolbar =
                getParentFragment().getView().findViewById(R.id.toolbar);
        android.view.Menu menu = toolbar.getMenu();
        boolean canWrite = getArguments().getBoolean("canWrite");
        boolean completed = run != null && "completed".equals(run.getStatus());
        menu.findItem(R.id.action_rerun).setVisible(canWrite && completed);
        menu.findItem(R.id.action_cancel_run).setVisible(canWrite && !completed);
        menu.findItem(R.id.action_delete_run).setVisible(canWrite);
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_rerun) {
            runAction(JobsPresenter.ACTION_RERUN);
        } else if (id == R.id.action_cancel_run) {
            confirm(R.string.run_cancel_confirm, JobsPresenter.ACTION_CANCEL);
        } else if (id == R.id.action_delete_run) {
            confirm(R.string.run_delete_confirm, JobsPresenter.ACTION_DELETE);
        } else if (id == R.id.action_open_in_browser) {
            if (shownRun != null && shownRun.getHtmlUrl() != null) {
                AppOpener.openInCustomTabsOrBrowser(getActivity(), shownRun.getHtmlUrl());
            }
        } else {
            return super.onOptionsItemSelected(item);
        }
        return true;
    }

    private void confirm(int message, int action) {
        new androidx.appcompat.app.AlertDialog.Builder(getActivity())
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, (d, w) -> runAction(action))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    public void showRun(WorkflowRun run) {
        adapter.setRun(run);
        postNotifyDataSetChanged();
        if (getActivity() instanceof RunActivity) {
            ((RunActivity) getActivity()).onRunUpdated(run);
        }
        updateMenu(run);
    }

    @Override
    public void onDestroyView() {
        pollHandler.removeCallbacks(pollRunnable);
        super.onDestroyView();
    }
}
