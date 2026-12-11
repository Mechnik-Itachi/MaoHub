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

public class RunActivity extends SingleFragmentActivity<IBaseContract.Presenter, JobsFragment> {

    public static void show(@NonNull Activity activity, @NonNull String user,
                            @NonNull String repo, long runId, int runNumber) {
        activity.startActivity(new Intent(activity, RunActivity.class)
                .putExtras(BundleHelper.builder()
                        .put("user", user)
                        .put("repo", repo)
                        .put("runId", runId)
                        .put("runNumber", runNumber)
                        .build()));
    }

    @AutoAccess String user;
    @AutoAccess String repo;
    @AutoAccess long runId;
    @AutoAccess int runNumber;

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarTitle("#" + runNumber, user + "/" + repo);
        setToolbarScrollAble(true);
    }

    @Override
    protected JobsFragment createFragment() {
        return JobsFragment.create(user, repo, runId);
    }
}
