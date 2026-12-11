package com.maohub.ui.fragment;

import android.os.Bundle;
import androidx.annotation.NonNull;
import android.view.View;
import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.ui.fragment.base.ListFragment;
import com.maohub.util.BundleHelper;
import java.util.ArrayList;
import com.maohub.mvp.contract.ILogContract;
import com.maohub.mvp.presenter.LogPresenter;
import com.maohub.ui.adapter.LogAdapter;

public class LogFragment extends ListFragment<LogPresenter, LogAdapter>
        implements ILogContract.View {

    public static LogFragment create(@NonNull String user, @NonNull String repo, long jobId) {
        LogFragment fragment = new LogFragment();
        fragment.setArguments(BundleHelper.builder()
                .put("user", user).put("repo", repo).put("jobId", jobId).build());
        return fragment;
    }

    @Override
    public void showLog(ArrayList<String> lines) {
        adapter.setData(lines);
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
        mPresenter.loadLog();
    }

    @Override
    protected String getEmptyTip() {
        return getString(R.string.no_log);
    }
}
