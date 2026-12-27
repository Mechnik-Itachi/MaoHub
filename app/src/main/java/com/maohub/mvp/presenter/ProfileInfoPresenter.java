

package com.maohub.mvp.presenter;

import com.maohub.AppConfig;

import com.maohub.dao.DaoSession;
import com.maohub.http.core.HttpObserver;
import com.maohub.http.core.HttpResponse;
import com.maohub.mvp.contract.IProfileInfoContract;
import com.maohub.mvp.model.User;
import com.maohub.mvp.presenter.base.BasePagerPresenter;
import com.maohub.util.AutoAccess;

import okhttp3.ResponseBody;

import java.io.IOException;
import java.util.ArrayList;
import javax.inject.Inject;

import retrofit2.Response;
import io.reactivex.rxjava3.core.Observable;

/**
 * Created by ThirtyDegreesRay on 2017/8/23 14:37:51
 */

public class ProfileInfoPresenter extends BasePagerPresenter<IProfileInfoContract.View>
        implements IProfileInfoContract.Presenter{

    @AutoAccess User user;
    private ArrayList<User> orgs;

    @Inject
    public ProfileInfoPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
    }

    @Override
    protected void loadData() {
        mView.showProfileInfo(user);
        if(user.isUser()) {
            loadOrgs();
            loadReadme();
            loadPinned();
            loadSocials();
        }
    }

    public User getUser() {
        return user;
    }

    private void loadOrgs(){
        if(orgs != null && orgs.size() != 0){
            mView.showUserOrgs(orgs);
            return;
        }
        HttpObserver<ArrayList<User>> httpObserver = new HttpObserver<ArrayList<User>>() {
            @Override
            public void onError(Throwable error) {
                mView.showErrorToast(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<ArrayList<User>> response) {
                if(response.body().size() != 0){
                    orgs = response.body();
                    mView.showUserOrgs(orgs);
                }
            }
        };
        generalRxHttpExecute(new IObservableCreator<ArrayList<User>>() {
            @Override
            public Observable<Response<ArrayList<User>>> createObservable(boolean forceNetWork) {
                return getUserService().getUserOrgs(forceNetWork, user.getLogin());
            }
        }, httpObserver, true);
    }

    public void setUser(User user) {
        this.user = user;
    }
    
    private void loadReadme() {
        String repo = user.getLogin() + "/" + user.getLogin();
        final String url = AppConfig.GITHUB_API_BASE_URL + "repos/" + repo + "/readme";
        final String baseUrl = AppConfig.GITHUB_BASE_URL + repo + "/blob/HEAD/README.md";
        HttpObserver<ResponseBody> observer = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                // README нет, карточка остаётся скрытой
            }
    
            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                try {
                    mView.showReadme(response.body().string(), baseUrl);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return getRepoService().getFileAsHtmlStream(forceNetWork, url);
            }
        }, observer, true);
    }
    
    private void loadPinned() {
        final com.google.gson.JsonObject body = new com.google.gson.JsonObject();
        body.addProperty("query", "query($login:String!){user(login:$login){"
                + "pinnedItems(first:6,types:REPOSITORY){nodes{... on Repository{"
                + "name owner{login} description stargazerCount primaryLanguage{name}}}}}}");
        com.google.gson.JsonObject variables = new com.google.gson.JsonObject();
        variables.addProperty("login", user.getLogin());
        body.add("variables", variables);

        HttpObserver<ResponseBody> observer = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                // блок остаётся скрытым
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                try {
                    String json = response.body().string();
                    showPinnedJson(json);
                    pinnedCache().edit().putString(user.getLogin(), json).apply();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        };
        String cached = pinnedCache().getString(user.getLogin(), null);
        if (cached != null) showPinnedJson(cached);
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return getUserService().graphql(body);
            }
        }, observer);
    }
    
    private void loadSocials() {
        HttpObserver<java.util.ArrayList<com.google.gson.JsonObject>> observer =
                new HttpObserver<java.util.ArrayList<com.google.gson.JsonObject>>() {
            @Override
            public void onError(Throwable error) {
            }

            @Override
            public void onSuccess(HttpResponse<java.util.ArrayList<com.google.gson.JsonObject>> response) {
                mView.showSocials(response.body());
            }
        };
        generalRxHttpExecute(new IObservableCreator<java.util.ArrayList<com.google.gson.JsonObject>>() {
            @Override
            public Observable<Response<java.util.ArrayList<com.google.gson.JsonObject>>> createObservable(
                    boolean forceNetWork) {
                return getUserService().getSocialAccounts(forceNetWork, user.getLogin());
            }
        }, observer, true);
    }
    
    private android.content.SharedPreferences pinnedCache() {
        return com.maohub.AppApplication.get()
                .getSharedPreferences("pinned", android.content.Context.MODE_PRIVATE);
    }

    private void showPinnedJson(String json) {
        try {
            mView.showPinned(new com.google.gson.JsonParser().parse(json)
                    .getAsJsonObject().getAsJsonObject("data").getAsJsonObject("user")
                    .getAsJsonObject("pinnedItems").getAsJsonArray("nodes"));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
