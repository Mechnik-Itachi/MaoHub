package com.maohub.mvp.presenter;

import com.thirtydegreesray.dataautoaccess.annotation.AutoAccess;
import com.maohub.dao.DaoSession;
import com.maohub.http.core.HttpObserver;
import com.maohub.http.core.HttpResponse;
import com.maohub.mvp.presenter.base.BasePagerPresenter;
import com.maohub.util.StringUtils;
import java.util.ArrayList;
import javax.inject.Inject;
import retrofit2.Response;
import rx.Observable;
import com.maohub.mvp.model.WorkflowJob;
import com.maohub.mvp.contract.IStepsContract;
import com.google.gson.Gson;

public class StepsPresenter extends BasePagerPresenter<IStepsContract.View>
        implements IStepsContract.Presenter {

    @AutoAccess String user;
    @AutoAccess String repo;
    @AutoAccess long jobId;
    @AutoAccess String jobJson;

    @Inject
    public StepsPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    protected void loadData() {
        WorkflowJob job = new Gson().fromJson(jobJson, WorkflowJob.class);
        mView.hideLoading();
        mView.showSteps(job == null ? null : job.getSteps());
        fetchJob(true);
    }

    @Override
    public void loadSteps() {
        fetchJob(false);
    }

    public void refreshSteps() {
        fetchJob(true);
    }

    private void fetchJob(final boolean silent) {
        HttpObserver<WorkflowJob> httpObserver = new HttpObserver<WorkflowJob>() {
            @Override
            public void onError(Throwable error) {
                if (silent) return;
                mView.hideLoading();
                mView.showErrorToast(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<WorkflowJob> response) {
                if (!silent) mView.hideLoading();
                WorkflowJob job = response.body();
                if (job == null) return;
                jobJson = new Gson().toJson(job);
                mView.showSteps(job.getSteps());
            }
        };
        generalRxHttpExecute(new IObservableCreator<WorkflowJob>() {
            @Override
            public Observable<Response<WorkflowJob>> createObservable(boolean forceNetWork) {
                return getActionsService().getJob(forceNetWork, user, repo, jobId);
            }
        }, httpObserver, false);
    }

    public String getUser() { return user; }
    public String getRepo() { return repo; }
    public long getJobId() { return jobId; }
    public String getJobJson() { return jobJson; }
}
