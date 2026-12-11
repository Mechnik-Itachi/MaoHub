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
import com.maohub.ui.fragment.LogFragment;

public class LogActivity extends SingleFragmentActivity<IBaseContract.Presenter, LogFragment> {

    /** stepIndex = -1: весь лог job. */
    public static void show(@NonNull Activity activity, @NonNull String user, @NonNull String repo,
                            long jobId, @Nullable String jobJson, int stepIndex, @Nullable String title) {
        activity.startActivity(new Intent(activity, LogActivity.class)
                .putExtras(BundleHelper.builder()
                        .put("user", user)
                        .put("repo", repo)
                        .put("jobId", jobId)
                        .put("jobJson", jobJson)
                        .put("stepIndex", stepIndex)
                        .put("title", title)
                        .build()));
    }

    @AutoAccess String user;
    @AutoAccess String repo;
    @AutoAccess long jobId;
    @AutoAccess String jobJson;
    @AutoAccess int stepIndex;
    @AutoAccess String title;

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarTitle(title, user + "/" + repo);
        setToolbarScrollAble(true);
    }

    @Override
    protected LogFragment createFragment() {
        return LogFragment.create(user, repo, jobId, jobJson, stepIndex);
    }
}
