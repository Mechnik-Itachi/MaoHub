

package com.maohub.mvp.presenter;

import androidx.annotation.NonNull;

import com.maohub.util.AutoAccess;
import com.maohub.dao.DaoSession;
import com.maohub.http.core.HttpObserver;
import com.maohub.http.core.HttpResponse;
import com.maohub.http.error.HttpPageNoFoundError;
import com.maohub.mvp.contract.IActivityContract;
import com.maohub.mvp.model.ActivityRedirectionModel;
import com.maohub.mvp.model.Event;
import com.maohub.mvp.model.User;
import com.maohub.mvp.presenter.base.BasePagerPresenter;
import com.maohub.ui.fragment.ActivityFragment;
import com.maohub.util.StringUtils;

import java.util.ArrayList;

import javax.inject.Inject;

import retrofit2.Response;
import io.reactivex.rxjava3.core.Observable;

/**
 * Created by ThirtyDegreesRay on 2017/8/23 21:53:51
 */

public class ActivityPresenter extends BasePagerPresenter<IActivityContract.View>
        implements IActivityContract.Presenter{

    @AutoAccess ActivityFragment.ActivityType type ;
    @AutoAccess String user ;
    @AutoAccess String repo ;

    ArrayList<Event> events;

    @Inject
    public ActivityPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
    }

    @Override
    protected void loadData() {
        if (type == ActivityFragment.ActivityType.User) loadContributions();
        if(events != null){
            mView.showEvents(events);
            mView.hideLoading();
            return;
        }
        loadEvents(false, 1);
    }

    private void loadContributions() {
        final android.content.SharedPreferences cache = com.maohub.AppApplication.get()
                .getSharedPreferences("calendar", android.content.Context.MODE_PRIVATE);
        final com.google.gson.JsonObject body = new com.google.gson.JsonObject();
        body.addProperty("query", "query($login:String!){user(login:$login){contributionsCollection{"
                + "contributionCalendar{totalContributions weeks{contributionDays{"
                + "date weekday contributionLevel}}}}}}");
        com.google.gson.JsonObject variables = new com.google.gson.JsonObject();
        variables.addProperty("login", user);
        body.add("variables", variables);

        HttpObserver<okhttp3.ResponseBody> observer = new HttpObserver<okhttp3.ResponseBody>() {
            @Override
            public void onError(Throwable error) {
            }

            @Override
            public void onSuccess(HttpResponse<okhttp3.ResponseBody> response) {
                try {
                    String json = response.body().string();
                    showCalendar(json);
                    cache.edit().putString(user, json).apply();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        };
        String cached = cache.getString(user, null);
        if (cached != null) showCalendar(cached);
        generalRxHttpExecute(new IObservableCreator<okhttp3.ResponseBody>() {
            @Override
            public Observable<Response<okhttp3.ResponseBody>> createObservable(boolean forceNetWork) {
                return getUserService().graphql(body);
            }
        }, observer);
    }

    private void showCalendar(String json) {
        try {
            mView.showContributions(new com.google.gson.JsonParser().parse(json)
                    .getAsJsonObject().getAsJsonObject("data").getAsJsonObject("user")
                    .getAsJsonObject("contributionsCollection")
                    .getAsJsonObject("contributionCalendar"));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void loadMonth(final String yearMonth) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.clear();
        c.set(Integer.parseInt(yearMonth.substring(0, 4)),
                Integer.parseInt(yearMonth.substring(5)) - 1, 1);
        final com.google.gson.JsonObject body = new com.google.gson.JsonObject();
        body.addProperty("query", "query($login:String!,$from:DateTime!,$to:DateTime!){user(login:$login){"
                + "contributionsCollection(from:$from,to:$to){totalCommitContributions "
                + "totalPullRequestContributions totalIssueContributions totalRepositoryContributions "
                + "commitContributionsByRepository(maxRepositories:25){repository{nameWithOwner} "
                + "contributions{totalCount}}}}}");
        com.google.gson.JsonObject variables = new com.google.gson.JsonObject();
        variables.addProperty("login", user);
        variables.addProperty("from", yearMonth + "-01T00:00:00Z");
        variables.addProperty("to", yearMonth + "-"
                + c.getActualMaximum(java.util.Calendar.DAY_OF_MONTH) + "T23:59:59Z");
        body.add("variables", variables);

        HttpObserver<okhttp3.ResponseBody> observer = new HttpObserver<okhttp3.ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.showErrorToast(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<okhttp3.ResponseBody> response) {
                try {
                    mView.showMonth(yearMonth, new com.google.gson.JsonParser()
                            .parse(response.body().string()).getAsJsonObject()
                            .getAsJsonObject("data").getAsJsonObject("user")
                            .getAsJsonObject("contributionsCollection"));
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        };
        generalRxHttpExecute(new IObservableCreator<okhttp3.ResponseBody>() {
            @Override
            public Observable<Response<okhttp3.ResponseBody>> createObservable(boolean forceNetWork) {
                return getUserService().graphql(body);
            }
        }, observer);
    }

    @Override
    public void loadEvents(final boolean isReload, final int page) {
        mView.showLoading();
        final boolean readCacheFirst = !isReload && page == 1;
        HttpObserver<ArrayList<Event>> httpObserver = new HttpObserver<ArrayList<Event>>() {
            @Override
            public void onError(Throwable error) {
                mView.hideLoading();
                if(!StringUtils.isBlankList(events)){
                    mView.showErrorToast(getErrorTip(error));
                } else if(error instanceof HttpPageNoFoundError){
                    mView.showEvents(new ArrayList<Event>());
                }else{
                    mView.showLoadError(getErrorTip(error));
                }
            }

            @Override
            public void onSuccess(HttpResponse<ArrayList<Event>> response) {
                mView.hideLoading();
                correctEvent(response.body());
                if(events == null || isReload || readCacheFirst){
                    events = response.body();
                } else {
                    events.addAll(response.body());
                }
                if(response.body().size() == 0 && events.size() != 0){
                    mView.setCanLoadMore(false);
                } else {
                    mView.showEvents(events);
                }
            }
        };
        generalRxHttpExecute(new IObservableCreator<ArrayList<Event>>() {
            @Override
            public Observable<Response<ArrayList<Event>>> createObservable(boolean forceNetWork) {
                return getObservable(forceNetWork, page);
            }
        }, httpObserver, readCacheFirst);
    }

    @Override
    public ArrayList<ActivityRedirectionModel> getRedirectionList(@NonNull Event event) {
        ArrayList<ActivityRedirectionModel> list = new ArrayList<>();
        list.add(ActivityRedirectionModel.generateForUser(event));
        list.add(ActivityRedirectionModel.generateForRepo(event));
        switch (event.getType()){
            case ForkEvent:
                list.add(ActivityRedirectionModel.generateForFork(event));
                break;
            case ReleaseEvent:
                list.add(ActivityRedirectionModel.generateRepoInfo(event, ActivityRedirectionModel.Type.Releases));
                list.add(ActivityRedirectionModel.generateForRelease(event));
                break;
            case IssueCommentEvent:
            case IssuesEvent:
                list.add(ActivityRedirectionModel.generateRepoInfo(event, ActivityRedirectionModel.Type.Issues));
                list.add(ActivityRedirectionModel.generateForIssues(event));
                break;
            case PushEvent:
                list.add(ActivityRedirectionModel.generateForCommits(event));
                if(event.getPayload().getCommits() == null) break;
                if(event.getPayload().getCommits().size() != 1){
                    list.add(ActivityRedirectionModel.generateForCommitCompare(event));
                }
                for(int i = 0; i < event.getPayload().getCommits().size(); i++){
                    list.add(ActivityRedirectionModel.generateForCommit(event, i));
                }
                break;
        }
        return list;
    }

    private Observable<Response<ArrayList<Event>>> getObservable(boolean forceNetWork, int page){
        if(type.equals(ActivityFragment.ActivityType.News)){
            return getUserService().getNewsEvent(forceNetWork, user, page);
        } else if(type.equals(ActivityFragment.ActivityType.User)){
            return getUserService().getUserEvents(forceNetWork, user, page);
        } else if(type.equals(ActivityFragment.ActivityType.Repository)){
            return getRepoService().getRepoEvent(forceNetWork, user, repo, page);
        } else if(type.equals(ActivityFragment.ActivityType.PublicNews)){
            return getUserService().getPublicEvent(forceNetWork, page);
        } else {
            return null;
        }
    }

    private void correctEvent(ArrayList<Event> events){
        for(Event event : events){
            if(event.getActor() != null) event.getActor().setType(User.UserType.User);
            if(event.getOrg() != null) event.getOrg().setType(User.UserType.Organization);
            if(event.getRepo() != null){
                String fullName = event.getRepo().getName();
                event.getRepo().setFullName(fullName);
                event.getRepo().setName(fullName.substring(fullName.indexOf("/") + 1));
            }
        }
    }

}

