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
import com.maohub.mvp.model.LogLine;

public class LogFragment extends ListFragment<LogPresenter, LogAdapter>
        implements ILogContract.View {

    private ArrayList<LogLine> tops = new ArrayList<>();

    public static LogFragment create(@NonNull String user, @NonNull String repo, long jobId,
                                     String jobJson, int stepIndex) {
        LogFragment fragment = new LogFragment();
        fragment.setArguments(BundleHelper.builder()
                .put("user", user).put("repo", repo).put("jobId", jobId)
                .put("jobJson", jobJson).put("stepIndex", stepIndex).build());
        return fragment;
    }

    @Override
    public void showLog(ArrayList<LogLine> lines) {
        tops = lines;
        rebuild();
    }

    private void rebuild() {
        ArrayList<LogLine> flat = new ArrayList<>();
        for (LogLine line : tops) {
            flat.add(line);
            if (line.isGroup() && !line.isCollapsed()) flat.addAll(line.getChildren());
        }
        adapter.setData(flat);
        postNotifyDataSetChanged();
    }

    @Override
    public void onItemClick(int position, @NonNull View view) {
        super.onItemClick(position, view);
        LogLine line = adapter.getData().get(position);
        if (line.isGroup()) {
            line.setCollapsed(!line.isCollapsed());
            rebuild();
        }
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
