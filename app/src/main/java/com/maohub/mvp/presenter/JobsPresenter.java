package com.maohub.mvp.presenter;

import com.thirtydegreesray.dataautoaccess.annotation.AutoAccess;
import com.maohub.dao.DaoSession;
import com.maohub.http.core.HttpObserver;
import com.maohub.http.core.HttpResponse;
import com.maohub.mvp.contract.IJobsContract;
import com.maohub.mvp.model.Artifact;
import com.maohub.mvp.model.ArtifactsResponse;
import com.maohub.mvp.model.CheckAnnotation;
import com.maohub.mvp.model.WorkflowJob;
import com.maohub.mvp.model.WorkflowJobsResponse;
import com.maohub.mvp.model.WorkflowRun;
import com.maohub.mvp.presenter.base.BasePagerPresenter;
import com.maohub.util.StringUtils;

import java.util.ArrayList;
import javax.inject.Inject;

import okhttp3.ResponseBody;

import retrofit2.Response;
import rx.Observable;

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
        loadJobs(false);
    }

    public void refreshJobs() {
        loadJobs(true);
    }

    private void loadJobs(final boolean silent) {
        if (!silent) mView.showLoading();
        HttpObserver<WorkflowJobsResponse> httpObserver = new HttpObserver<WorkflowJobsResponse>() {
            @Override
            public void onError(Throwable error) {
                if (silent) return;
                mView.hideLoading();
                mView.showLoadError(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<WorkflowJobsResponse> response) {
                if (!silent) mView.hideLoading();
                ArrayList<WorkflowJob> jobs = response.body().getJobs();
                final ArrayList<WorkflowJob> list =
                        jobs == null ? new ArrayList<WorkflowJob>() : jobs;
                mView.showJobs(list);
                loadRun();
                boolean allDone = !list.isEmpty();
                for (WorkflowJob job : list) {
                    if (!"completed".equals(job.getStatus())) allDone = false;
                }
                if (allDone) {
                    loadArtifacts();
                    loadAnnotations(list, 0, new ArrayList<CheckAnnotation>());
                }
            }
        };
        generalRxHttpExecute(new IObservableCreator<WorkflowJobsResponse>() {
            @Override
            public Observable<Response<WorkflowJobsResponse>> createObservable(boolean forceNetWork) {
                return getActionsService().getRunJobs(forceNetWork, user, repo, runId, 100);
            }
        }, httpObserver, false);
    }

    private void loadRun() {
        HttpObserver<WorkflowRun> httpObserver = new HttpObserver<WorkflowRun>() {
            @Override
            public void onError(Throwable error) {
            }

            @Override
            public void onSuccess(HttpResponse<WorkflowRun> response) {
                if (response.body() != null) mView.showRun(response.body());
            }
        };
        generalRxHttpExecute(new IObservableCreator<WorkflowRun>() {
            @Override
            public Observable<Response<WorkflowRun>> createObservable(boolean forceNetWork) {
                return getActionsService().getRun(forceNetWork, user, repo, runId);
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

    public static final int ACTION_RERUN = 0;
    public static final int ACTION_CANCEL = 1;
    public static final int ACTION_DELETE = 2;

    @Override
    public void runAction(final int action) {
        final Observable<Response<ResponseBody>> observable =
                action == ACTION_RERUN ? getActionsService().rerunRun(user, repo, runId)
                : action == ACTION_CANCEL ? getActionsService().cancelRun(user, repo, runId)
                : getActionsService().deleteRun(user, repo, runId);
        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.showErrorToast(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                mView.onRunActionDone(action);
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return observable;
            }
        }, httpObserver);
    }
    
    private void loadArtifacts() {
        HttpObserver<ArtifactsResponse> httpObserver = new HttpObserver<ArtifactsResponse>() {
            @Override
            public void onError(Throwable error) {
                mView.showArtifacts(new ArrayList<Artifact>());
            }

            @Override
            public void onSuccess(HttpResponse<ArtifactsResponse> response) {
                ArrayList<Artifact> list = response.body().getArtifacts();
                mView.showArtifacts(list == null ? new ArrayList<Artifact>() : list);
            }
        };
        generalRxHttpExecute(new IObservableCreator<ArtifactsResponse>() {
            @Override
            public Observable<Response<ArtifactsResponse>> createObservable(boolean forceNetWork) {
                return getActionsService().getRunArtifacts(forceNetWork, user, repo, runId, 100);
            }
        }, httpObserver, false);
    }

    private void loadAnnotations(final ArrayList<WorkflowJob> jobs, final int index,
                                 final ArrayList<CheckAnnotation> acc) {
        if (index >= jobs.size()) {
            mView.showAnnotations(acc);
            return;
        }
        final WorkflowJob job = jobs.get(index);
        HttpObserver<ArrayList<CheckAnnotation>> httpObserver =
                new HttpObserver<ArrayList<CheckAnnotation>>() {
            @Override
            public void onError(Throwable error) {
                loadAnnotations(jobs, index + 1, acc);
            }

            @Override
            public void onSuccess(HttpResponse<ArrayList<CheckAnnotation>> response) {
                ArrayList<CheckAnnotation> list = response.body();
                if (list != null) {
                    for (CheckAnnotation annotation : list) {
                        annotation.setJobName(job.getName());
                        acc.add(annotation);
                    }
                }
                loadAnnotations(jobs, index + 1, acc);
            }
        };
        generalRxHttpExecute(new IObservableCreator<ArrayList<CheckAnnotation>>() {
            @Override
            public Observable<Response<ArrayList<CheckAnnotation>>> createObservable(boolean forceNetWork) {
                return getActionsService().getJobAnnotations(forceNetWork, user, repo, job.getId());
            }
        }, httpObserver, false);
    }

    @Override
    public void downloadArtifact(final Artifact artifact) {
        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.showErrorToast(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                String url = response.getOriResponse().raw().request().url().toString();
                final ResponseBody body = response.body();
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        body.close();
                    }
                }).start();
                mView.onArtifactUrl(url, artifact.getName() + ".zip");
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return getActionsService().getArtifactZip(user, repo, artifact.getId());
            }
        }, httpObserver);
    }
}
