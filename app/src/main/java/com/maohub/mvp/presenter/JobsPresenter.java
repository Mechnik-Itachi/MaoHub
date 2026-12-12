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
import com.maohub.mvp.contract.IJobsContract;
import com.maohub.mvp.model.WorkflowJob;
import com.maohub.mvp.model.WorkflowJobsResponse;

public class JobsPresenter extends BasePagerPresenter<IJobsContract.View>
        implements IJobsContract.Presenter {

    @AutoAccess String user;
    @AutoAccess String repo;
    @AutoAccess long runId;
    @AutoAccess String runJson;

    @Inject
    public JobsPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    protected void loadData() {
        loadJobs();
    }

    @Override
    public void loadJobs() {
        mView.showLoading();
        HttpObserver<WorkflowJobsResponse> httpObserver = new HttpObserver<WorkflowJobsResponse>() {
            @Override
            public void onError(Throwable error) {
                mView.hideLoading();
                mView.showLoadError(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<WorkflowJobsResponse> response) {
                mView.hideLoading();
                ArrayList<WorkflowJob> jobs = response.body().getJobs();
                mView.showJobs(jobs == null ? new ArrayList<WorkflowJob>() : jobs);
            }
        };
        generalRxHttpExecute(new IObservableCreator<WorkflowJobsResponse>() {
            @Override
            public Observable<Response<WorkflowJobsResponse>> createObservable(boolean forceNetWork) {
                return getActionsService().getRunJobs(forceNetWork, user, repo, runId, 100);
            }
        }, httpObserver, false);
    }

    public String getUser() {
        return user;
    }

    public String getRepo() {
        return repo;
    }

    public String getRunJson() {
        return runJson;
    }
}
