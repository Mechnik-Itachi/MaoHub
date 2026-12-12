package com.maohub.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.thirtydegreesray.dataautoaccess.annotation.AutoAccess;
import com.maohub.R;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.ui.activity.base.SingleFragmentActivity;
import com.maohub.util.BundleHelper;
import com.maohub.ui.fragment.JobsFragment;
import com.maohub.mvp.model.WorkflowRun;
import com.google.gson.Gson;

public class RunActivity extends SingleFragmentActivity<IBaseContract.Presenter, JobsFragment> {

    public static void show(@NonNull Activity activity, @NonNull String user,
                            @NonNull String repo, @NonNull WorkflowRun run) {
        activity.startActivity(new Intent(activity, RunActivity.class)
                .putExtras(BundleHelper.builder()
                        .put("user", user)
                        .put("repo", repo)
                        .put("runId", run.getId())
                        .put("runNumber", run.getRunNumber())
                        .put("runJson", new Gson().toJson(run))
                        .build()));
    }

    @AutoAccess String user;
    @AutoAccess String repo;
    @AutoAccess long runId;
    @AutoAccess int runNumber;
    @AutoAccess String runJson;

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
}
