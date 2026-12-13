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
import com.maohub.mvp.model.LogLine;
import com.maohub.mvp.model.WorkflowJob;
import com.google.gson.Gson;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class LogPresenter extends BasePagerPresenter<ILogContract.View>
        implements ILogContract.Presenter {

    private static final String TS = "^\\d{4}-\\d{2}-\\d{2}T[\\d:.]+Z ";

    @AutoAccess String user;
    @AutoAccess String repo;
    @AutoAccess long jobId;
    @AutoAccess String jobJson;
    @AutoAccess int stepIndex;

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
        if (stepIndex < 0 || jobJson == null) {
            loadLogText();
            return;
        }
        // перед нарезкой по шагам обновляем данные job: у шагов должно быть актуальное время
        HttpObserver<WorkflowJob> jobObserver = new HttpObserver<WorkflowJob>() {
            @Override
            public void onError(Throwable error) {
                loadLogText();
            }

            @Override
            public void onSuccess(HttpResponse<WorkflowJob> response) {
                if (response.body() != null) {
                    jobJson = new Gson().toJson(response.body());
                }
                loadLogText();
            }
        };
        generalRxHttpExecute(new IObservableCreator<WorkflowJob>() {
            @Override
            public Observable<Response<WorkflowJob>> createObservable(boolean forceNetWork) {
                return getActionsService().getJob(forceNetWork, user, repo, jobId);
            }
        }, jobObserver, false);
    }

    private void loadLogText() {
        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.hideLoading();
                mView.showLoadError(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                mView.hideLoading();
                try {
                    mView.showLog(parseLog(response.body().string()));
                } catch (IOException e) {
                    mView.showLoadError(getErrorTip(e));
                }
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return getActionsService().getJobLogs(forceNetWork, user, repo, jobId);
            }
        }, httpObserver, false);
    }

    private ArrayList<LogLine> parseLog(String text) {
        String[] raw = text.replace("\uFEFF", "").split("\\r?\\n");
        int[] owner = null;
        if (stepIndex >= 0 && jobJson != null) {
            WorkflowJob job = new Gson().fromJson(jobJson, WorkflowJob.class);
            if (job != null && job.getSteps() != null) owner = assignSteps(raw, job.getSteps());
        }
        ArrayList<LogLine> tops = new ArrayList<>();
        LogLine group = null;
        int number = 0;
        for (int i = 0; i < raw.length; i++) {
            if (owner != null && owner[i] != stepIndex) continue;
            String t = raw[i].replaceFirst(TS, "");
            number++;
            if (group == null && t.startsWith("##[group]")) {
                group = new LogLine(number, t.substring(9), true);
                tops.add(group);
            } else if (group != null && t.startsWith("##[endgroup]")) {
                group = null;
            } else {
                LogLine line = new LogLine(number, t, false);
                if (group != null) group.getChildren().add(line); else tops.add(line);
            }
        }
        for (LogLine top : tops) {
            if (!top.isGroup()) continue;
            boolean hasError = false;
            for (LogLine child : top.getChildren()) {
                if (child.getText().startsWith("##[error]")) hasError = true;
            }
            top.setCollapsed(!hasError);
        }
        return tops;
    }

    /** Лог job не размечен по шагам, поэтому делим по времени шагов. На стыке шагов возможна неточность в пару строк. */
    private int[] assignSteps(String[] raw, ArrayList<WorkflowJob.Step> steps) {
        int n = steps.size();
        String[] st = new String[n];
        String[] en = new String[n];
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        for (int i = 0; i < n; i++) {
            WorkflowJob.Step s = steps.get(i);
            if (s.getStartedAt() != null && s.getCompletedAt() != null) {
                st[i] = f.format(s.getStartedAt());
                en[i] = f.format(new Date(s.getCompletedAt().getTime() + 999));
            }
        }
        int cur = nextTimed(st, -1);
        if (cur < 0) return null;
        int[] owner = new int[raw.length];
        for (int i = 0; i < raw.length; i++) {
            String line = raw[i];
            if (line.length() > 24 && line.charAt(4) == '-' && line.charAt(10) == 'T') {
                String ts = line.substring(0, 23);
                while (true) {
                    int next = nextTimed(st, cur);
                    if (next < 0 || ts.compareTo(st[next]) < 0) break;
                    if (ts.compareTo(en[cur]) > 0 || isStepStart(line)) cur = next; else break;
                }
            }
            owner[i] = cur;
        }
        return owner;
    }

    private int nextTimed(String[] st, int from) {
        for (int j = from + 1; j < st.length; j++) {
            if (st[j] != null) return j;
        }
        return -1;
    }

    private boolean isStepStart(String line) {
        return line.contains("##[group]Run ") || line.contains("Post job cleanup.")
                || line.contains("Cleaning up orphan processes");
    }
}
