package com.maohub.mvp.presenter;

import android.net.Uri;

import com.thirtydegreesray.dataautoaccess.annotation.AutoAccess;
import com.maohub.dao.DaoSession;
import com.maohub.http.core.HttpObserver;
import com.maohub.http.core.HttpResponse;
import com.maohub.http.error.HttpPageNoFoundError;
import com.maohub.http.model.ContentsRequestModel;
import com.maohub.mvp.contract.IActionsContract;
import com.maohub.mvp.model.Branch;
import com.maohub.mvp.model.FileModel;
import com.maohub.mvp.model.Workflow;
import com.maohub.mvp.model.WorkflowDispatchRequest;
import com.maohub.mvp.model.WorkflowRun;
import com.maohub.mvp.model.WorkflowRunsResponse;
import com.maohub.mvp.model.WorkflowsResponse;
import com.maohub.mvp.presenter.base.BasePagerPresenter;
import com.maohub.util.StringUtils;

import java.util.ArrayList;

import javax.inject.Inject;

import okhttp3.ResponseBody;

import retrofit2.Response;
import rx.Observable;

public class ActionsPresenter extends BasePagerPresenter<IActionsContract.View>
        implements IActionsContract.Presenter {

    private static final int PER_PAGE = 30;

    @AutoAccess String user;
    @AutoAccess String repo;

    private ArrayList<WorkflowRun> runs;
    private long workflowFilter;

    @Inject
    public ActionsPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    protected void loadData() {
        loadWorkflowRuns(false, 1);
    }

        @Override
    public void loadWorkflowRuns(final boolean isReload, final int page) {
        loadWorkflowRuns(isReload, page, false);
    }

    public void refreshWorkflowRuns() {
        loadWorkflowRuns(true, 1, true);
    }

    @Override
    public void setWorkflowFilter(long workflowId) {
        workflowFilter = workflowId;
    }

    private void loadWorkflowRuns(final boolean isReload, final int page, final boolean silent) {
        if (!silent) mView.showLoading();
        HttpObserver<WorkflowRunsResponse> httpObserver = new HttpObserver<WorkflowRunsResponse>() {
            @Override
            public void onError(Throwable error) {
                if (silent) return;
                mView.hideLoading();
                if (!StringUtils.isBlankList(runs)) {
                    mView.showErrorToast(getErrorTip(error));
                } else if (error instanceof HttpPageNoFoundError) {
                    mView.showWorkflowRuns(new ArrayList<WorkflowRun>());
                } else {
                    mView.showLoadError(getErrorTip(error));
                }
            }

            @Override
            public void onSuccess(HttpResponse<WorkflowRunsResponse> response) {
                if (!silent) mView.hideLoading();
                ArrayList<WorkflowRun> list = response.body().getWorkflowRuns();
                if (list == null) {
                    list = new ArrayList<>();
                }
                if (runs == null || isReload || page == 1) {
                    runs = list;
                } else {
                    runs.addAll(list);
                }
                if (list.size() == 0 && runs.size() != 0) {
                    mView.setCanLoadMore(false);
                } else {
                    mView.showWorkflowRuns(runs);
                }
            }
        };
        //run statuses change quickly, so always read from network (readCacheFirst = false)
        generalRxHttpExecute(new IObservableCreator<WorkflowRunsResponse>() {
            @Override
            public Observable<Response<WorkflowRunsResponse>> createObservable(boolean forceNetWork) {
                return workflowFilter == 0
                        ? getActionsService().getWorkflowRuns(forceNetWork, user, repo, page, PER_PAGE)
                        : getActionsService().getWorkflowRunsOf(forceNetWork, user, repo,
                                workflowFilter, page, PER_PAGE);
            }
        }, httpObserver, false);
    }

    public String getUser() {
        return user;
    }

    public String getRepo() {
        return repo;
    }

    @Override
    public void loadWorkflows() {
        HttpObserver<WorkflowsResponse> httpObserver = new HttpObserver<WorkflowsResponse>() {
            @Override
            public void onError(Throwable error) {
                mView.showErrorToast(getErrorTip(error));
                mView.showWorkflows(null);
            }

            @Override
            public void onSuccess(HttpResponse<WorkflowsResponse> response) {
                ArrayList<Workflow> list = response.body().getWorkflows();
                mView.showWorkflows(list == null ? new ArrayList<Workflow>() : list);
            }
        };
        generalRxHttpExecute(new IObservableCreator<WorkflowsResponse>() {
            @Override
            public Observable<Response<WorkflowsResponse>> createObservable(boolean forceNetWork) {
                return getActionsService().getWorkflows(forceNetWork, user, repo, 100);
            }
        }, httpObserver, false);
    }

    @Override
    public void runWorkflow(final long workflowId, final String ref) {
        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.showErrorToast(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                mView.onWorkflowDispatched();
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return getActionsService().dispatchWorkflow(user, repo, workflowId,
                        new WorkflowDispatchRequest(ref));
            }
        }, httpObserver);
    }
    
    @Override
    public void createWorkflowFile(final String path, final String text,
                                   String message, final String ref) {
        final ContentsRequestModel body = ContentsRequestModel.forCommit(
                message, text, null, StringUtils.isBlank(ref) ? null : ref);
        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.showErrorToast(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                mView.onWorkflowFileCreated();
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return getRepoService().commitFile(user, repo, Uri.encode(path, "/"), body);
            }
        }, httpObserver, false);
    }
    
    @Override
    public void openWorkflowFile(final Workflow workflow, final String ref) {
        HttpObserver<FileModel> httpObserver = new HttpObserver<FileModel>() {
            @Override
            public void onError(Throwable error) {
                mView.showErrorToast(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<FileModel> response) {
                mView.showWorkflowFile(response.body());
            }
        };
        generalRxHttpExecute(new IObservableCreator<FileModel>() {
            @Override
            public Observable<Response<FileModel>> createObservable(boolean forceNetWork) {
                return getActionsService().getWorkflowFile(forceNetWork, user, repo,
                        Uri.encode(workflow.getPath(), "/"), ref);
            }
        }, httpObserver, false);
    }
    
    @Override
    public void prepareRun(final Workflow workflow) {
        HttpObserver<ArrayList<Branch>> httpObserver = new HttpObserver<ArrayList<Branch>>() {
            @Override
            public void onError(Throwable error) {
                mView.showErrorToast(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<ArrayList<Branch>> response) {
                ArrayList<Branch> list = response.body();
                mView.showRunDialog(workflow, list == null ? new ArrayList<Branch>() : list);
            }
        };
        generalRxHttpExecute(new IObservableCreator<ArrayList<Branch>>() {
            @Override
            public Observable<Response<ArrayList<Branch>>> createObservable(boolean forceNetWork) {
                return getRepoService().getBranches(user, repo);
            }
        }, httpObserver, false);
    }
    
    @Override
    public void cancelRun(WorkflowRun run) {
        executeRunAction(run, true);
    }

    @Override
    public void deleteRun(WorkflowRun run) {
        executeRunAction(run, false);
    }

    private void executeRunAction(final WorkflowRun run, final boolean cancel) {
        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.showErrorToast(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                mView.onRunChanged(cancel);
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return cancel
                        ? getActionsService().cancelRun(user, repo, run.getId())
                        : getActionsService().deleteRun(user, repo, run.getId());
            }
        }, httpObserver);
    }
}
