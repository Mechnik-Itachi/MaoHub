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
import com.maohub.mvp.contract.ILogContract;
import okhttp3.ResponseBody;
import java.io.IOException;

public class LogPresenter extends BasePagerPresenter<ILogContract.View>
        implements ILogContract.Presenter {

    @AutoAccess String user;
    @AutoAccess String repo;
    @AutoAccess long jobId;

    @Inject
    public LogPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    protected void loadData() {
        loadLog();
    }

    @Override
    public void loadLog() {
        mView.showLoading();
        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.hideLoading();
                mView.showLoadError(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                mView.hideLoading();
                ArrayList<String> lines = new ArrayList<>();
                try {
                    String text = response.body().string();
                    for (String line : text.split("\\r?\\n")) {
                        line = line.replace("\uFEFF", "")
                                .replaceFirst("^\\d{4}-\\d{2}-\\d{2}T[\\d:.]+Z ", "");
                        if (!line.startsWith("##[endgroup]")) lines.add(line);
                    }
                } catch (IOException e) {
                    mView.showLoadError(getErrorTip(e));
                    return;
                }
                mView.showLog(lines);
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return getActionsService().getJobLogs(forceNetWork, user, repo, jobId);
            }
        }, httpObserver, false);
    }
}
