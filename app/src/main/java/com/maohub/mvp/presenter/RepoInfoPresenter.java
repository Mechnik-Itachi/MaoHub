

package com.maohub.mvp.presenter;

import com.maohub.util.AutoAccess;
import com.maohub.AppConfig;
import com.maohub.dao.DaoSession;
import com.maohub.http.core.HttpObserver;
import com.maohub.http.core.HttpResponse;
import com.maohub.http.error.HttpPageNoFoundError;
import com.maohub.mvp.contract.IRepoInfoContract;
import com.maohub.mvp.model.Branch;
import com.maohub.mvp.model.Release;
import com.maohub.mvp.model.Repository;
import com.maohub.mvp.presenter.base.BasePagerPresenter;
import com.maohub.util.StringUtils;

import java.io.IOException;
import java.util.ArrayList;
import javax.inject.Inject;

import okhttp3.ResponseBody;
import retrofit2.Response;
import io.reactivex.rxjava3.core.Observable;

/**
 * Created by ThirtyDegreesRay on 2017/8/11 11:34:31
 */

public class RepoInfoPresenter extends BasePagerPresenter<IRepoInfoContract.View>
        implements IRepoInfoContract.Presenter{

    @AutoAccess Repository repository;
    @AutoAccess String curBranch = "";
    private String readmeSource;

    @Inject
    public RepoInfoPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
    }

    @Override
    protected void loadData() {
        mView.showRepoInfo(repository);
        loadReleases();,
        if(readmeSource == null){
            loadReadMe();
        }
    }

    @Override
    public void loadReadMe() {
        final String readmeFileUrl = AppConfig.GITHUB_API_BASE_URL + "repos/" + repository.getFullName()
                + "/" + "readme" + (StringUtils.isBlank(curBranch) ? "" : "?ref=" + curBranch);

        String branch = StringUtils.isBlank(curBranch) ? repository.getDefaultBranch() : curBranch;
        final String baseUrl = AppConfig.GITHUB_BASE_URL + repository.getFullName()
                + "/blob/" + branch  + "/" + "README.md";

//        if(!StringUtils.isBlank(readmeSource)){
//            mView.showReadMe(readmeSource, baseUrl);
//            return;
//        }

        mView.showReadMeLoader();
        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                if(error instanceof HttpPageNoFoundError){
                    mView.showNoReadMe();
                } else {
                    mView.showErrorToast(getErrorTip(error));
                }
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                try {
                    readmeSource = response.body().string();
                    mView.showReadMe(readmeSource, baseUrl);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return getRepoService().getFileAsHtmlStream(forceNetWork, readmeFileUrl);
            }
        }, httpObserver, true);

    }

    public Repository getRepository() {
        return repository;
    }

    /**
     * check if the string size is too large to save
     */
    private void checkReadmeSourceSize(){
        if(readmeSource != null && readmeSource.getBytes().length > 128 * 1024){
            readmeSource = null;
        }
    }

    public void setRepository(Repository repository) {
        this.repository = repository;
    }

    public void setCurBranch(String curBranch) {
        this.curBranch = curBranch;
        readmeSource = null;
    }
    
    private void loadReleases() {
        HttpObserver<ArrayList<Release>> observer = new HttpObserver<ArrayList<Release>>() {
            @Override
            public void onError(Throwable error) {}
    
            @Override
            public void onSuccess(HttpResponse<ArrayList<Release>> response) {
                for (Release release : response.body()) {
                    if (!release.isDraft() && !release.isPreRelease()) {
                        mView.showReleases(release, 0);
                        return;
                    }
                }
                if (response.body().isEmpty()) loadTags();
                else mView.showReleases(response.body().get(0), 0);
            }
        };
        generalRxHttpExecute(new IObservableCreator<ArrayList<Release>>() {
            @Override
            public Observable<Response<ArrayList<Release>>> createObservable(boolean forceNetWork) {
                return getRepoService().getReleases(forceNetWork,
                        repository.getOwner().getLogin(), repository.getName(), 1);
            }
        }, observer, false);
    }
    
    private void loadTags() {
        HttpObserver<ArrayList<Branch>> observer = new HttpObserver<ArrayList<Branch>>() {
            @Override
            public void onError(Throwable error) {}
    
            @Override
            public void onSuccess(HttpResponse<ArrayList<Branch>> response) {
                mView.showReleases(null, response.body().size());
            }
        };
        generalRxHttpExecute(new IObservableCreator<ArrayList<Branch>>() {
            @Override
            public Observable<Response<ArrayList<Branch>>> createObservable(boolean forceNetWork) {
                return getRepoService().getTags(
                        repository.getOwner().getLogin(), repository.getName());
            }
        }, observer, false);
    }
}
