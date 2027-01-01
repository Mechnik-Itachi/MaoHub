package com.maohub.ui.activity;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.maohub.util.AutoAccess;
import com.maohub.R;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.mvp.model.WorkflowRun;
import com.maohub.mvp.presenter.JobsPresenter;
import com.maohub.ui.activity.base.SingleFragmentActivity;
import com.maohub.ui.fragment.JobsFragment;
import com.maohub.util.AppOpener;
import com.maohub.util.BundleHelper;

import com.google.gson.Gson;

public class RunActivity extends SingleFragmentActivity<IBaseContract.Presenter, JobsFragment> {

    public static void show(@NonNull Activity activity, @NonNull String user,
                        @NonNull String repo, @NonNull WorkflowRun run, boolean canWrite) {
        if (activity instanceof MainActivity) {
            com.maohub.ui.fragment.JobsFragment jobs = com.maohub.ui.fragment.JobsFragment
                    .create(user, repo, run.getId(), new Gson().toJson(run));
            jobs.getArguments().putBoolean("canWrite", canWrite);
            ((MainActivity) activity).pushScreen(com.maohub.ui.fragment.SimpleScreenFragment
                    .create(R.string.app_name, jobs)
                    .withTitle("#" + run.getRunNumber())
                    .withSubtitle(user + "/" + repo)
                    .withMenu(R.menu.menu_run), "sub");
            return;
        }
        activity.startActivity(new Intent(activity, RunActivity.class)
                .putExtras(BundleHelper.builder()
                        .put("user", user)
                        .put("repo", repo)
                        .put("runId", run.getId())
                        .put("runNumber", run.getRunNumber())
                        .put("runJson", new Gson().toJson(run))
                        .put("canWrite", canWrite)
                        .build()));
    }

    @AutoAccess String user;
    @AutoAccess String repo;
    @AutoAccess long runId;
    @AutoAccess int runNumber;
    @AutoAccess String runJson;
    @AutoAccess boolean canWrite;

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarTitle("#" + runNumber, user + "/" + repo);
        setToolbarScrollAble(true);
    }

    @Override
    protected JobsFragment createFragment() {
        return JobsFragment.create(user, repo, runId, runJson);
    }

        @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_run, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        WorkflowRun run = new Gson().fromJson(runJson, WorkflowRun.class);
        boolean completed = run != null && "completed".equals(run.getStatus());
        menu.findItem(R.id.action_rerun).setVisible(canWrite && completed);
        menu.findItem(R.id.action_cancel_run).setVisible(canWrite && !completed);
        menu.findItem(R.id.action_delete_run).setVisible(canWrite);
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_rerun) {
            getFragment().runAction(JobsPresenter.ACTION_RERUN);
            return true;
        } else if (item.getItemId() == R.id.action_cancel_run) {
            confirm(R.string.run_cancel_confirm, JobsPresenter.ACTION_CANCEL);
            return true;
        } else if (item.getItemId() == R.id.action_delete_run) {
            confirm(R.string.run_delete_confirm, JobsPresenter.ACTION_DELETE);
            return true;
        } else if (item.getItemId() == R.id.action_open_in_browser) {
            WorkflowRun run = new Gson().fromJson(runJson, WorkflowRun.class);
            if (run != null && run.getHtmlUrl() != null) {
                AppOpener.openInCustomTabsOrBrowser(this, run.getHtmlUrl());
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void confirm(int message, final int action) {
        new AlertDialog.Builder(this)
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        getFragment().runAction(action);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
    
    public void onRunUpdated(WorkflowRun run) {
        runJson = new Gson().toJson(run);
        invalidateOptionsMenu();
    }
}
