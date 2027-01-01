package com.maohub.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.maohub.util.AutoAccess;
import com.maohub.R;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.ui.activity.base.SingleFragmentActivity;
import com.maohub.util.BundleHelper;
import com.maohub.ui.fragment.StepsFragment;
import com.maohub.mvp.model.WorkflowJob;
import com.google.gson.Gson;

public class StepsActivity extends SingleFragmentActivity<IBaseContract.Presenter, StepsFragment> {

    public static void show(@NonNull Activity activity, @NonNull String user,
                            @NonNull String repo, @NonNull WorkflowJob job) {
        if (activity instanceof MainActivity) {
            ((MainActivity) activity).pushScreen(com.maohub.ui.fragment.SimpleScreenFragment
                    .create(R.string.app_name, com.maohub.ui.fragment.StepsFragment
                            .create(user, repo, job.getId(), new Gson().toJson(job)))
                    .withTitle(job.getName())
                    .withSubtitle(user + "/" + repo), "sub");
            return;
        }
        activity.startActivity(new Intent(activity, StepsActivity.class)
                .putExtras(BundleHelper.builder()
                        .put("user", user)
                        .put("repo", repo)
                        .put("jobId", job.getId())
                        .put("jobName", job.getName())
                        .put("jobJson", new Gson().toJson(job))
                        .build()));
    }

    @AutoAccess String user;
    @AutoAccess String repo;
    @AutoAccess long jobId;
    @AutoAccess String jobName;
    @AutoAccess String jobJson;

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarTitle(jobName, user + "/" + repo);
        setToolbarScrollAble(true);
    }

    @Override
    protected StepsFragment createFragment() {
        return StepsFragment.create(user, repo, jobId, jobJson);
    }
}
