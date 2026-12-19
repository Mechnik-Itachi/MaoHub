package com.maohub.mvp.presenter;

import com.maohub.util.AutoAccess;
import com.maohub.AppConfig;
import com.maohub.common.Event;
import com.maohub.dao.BookMarkUser;
import com.maohub.dao.BookMarkUserDao;
import com.maohub.dao.DaoSession;
import com.maohub.dao.TraceUser;
import com.maohub.dao.TraceUserDao;
import com.maohub.http.core.HttpObserver;
import com.maohub.http.core.HttpResponse;
import com.maohub.http.error.HttpPageNoFoundError;
import com.maohub.mvp.contract.IUserListContract;
import com.maohub.mvp.model.filter.TrendingSince;
import com.maohub.mvp.model.SearchModel;
import com.maohub.mvp.model.SearchResult;
import com.maohub.mvp.model.TrendingLanguage;
import com.maohub.mvp.model.User;
import com.maohub.mvp.presenter.base.BasePagerPresenter;
import com.maohub.R;
import com.maohub.ui.fragment.UserListFragment;
import com.maohub.util.StringUtils;

import okhttp3.ResponseBody;

import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Document;


import retrofit2.Response;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.schedulers.Schedulers;

/**
 * Created by ThirtyDegreesRay on 2017/8/16 17:38:43
 */

public class UserListPresenter extends BasePagerPresenter<IUserListContract.View>
        implements IUserListContract.Presenter {

    @AutoAccess UserListFragment.UserListType type;
    @AutoAccess String user;
    @AutoAccess String repo;

    @AutoAccess SearchModel searchModel;

	@AutoAccess TrendingSince since;
	@AutoAccess TrendingLanguage language;

    private ArrayList<User> users;

    @Inject
    public UserListPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
        if (type.equals(UserListFragment.UserListType.SEARCH)) {
            setEventSubscriber(true);
        }
    }

    @Override
    protected void loadData() {
        if(UserListFragment.UserListType.SEARCH.equals(type)){
            if(searchModel != null) searchUsers(1);
        } else if(UserListFragment.UserListType.TRACE.equals(type)){
            loadTrace(1);
        } else if(UserListFragment.UserListType.BOOKMARK.equals(type)){
            loadBookmarks(1);
        } else {
            loadUsers(1, false);
        }
    }

    @Override
    public void loadUsers(final int page, final boolean isReload) {
        if (type.equals(UserListFragment.UserListType.SEARCH)) {
            searchUsers(page);
            return;
        }
        if(UserListFragment.UserListType.TRACE.equals(type)){
            loadTrace(page);
            return;
        }
        if(UserListFragment.UserListType.BOOKMARK.equals(type)){
            loadBookmarks(page);
            return;
        }
        if(UserListFragment.UserListType.TRENDING.equals(type)){
            loadTrending(isReload);
            return;
        }
        mView.showLoading();
        final boolean readCacheFirst = page == 1 && !isReload;
        HttpObserver<ArrayList<User>> httpObserver =
                new HttpObserver<ArrayList<User>>() {
                    @Override
                    public void onError(Throwable error) {
                        mView.hideLoading();
                        handleError(error);
                    }

                    @Override
                    public void onSuccess(HttpResponse<ArrayList<User>> response) {
                        mView.hideLoading();
                        if (isReload || users == null || readCacheFirst) {
                            users = response.body();
                        } else {
                            users.addAll(response.body());
                        }
                        if(response.body().size() == 0 && users.size() != 0){
                            mView.setCanLoadMore(false);
                        } else {
                            mView.showUsers(users);
                        }
                    }
                };
        generalRxHttpExecute(new IObservableCreator<ArrayList<User>>() {
            @Override
            public Observable<Response<ArrayList<User>>> createObservable(boolean forceNetWork) {
                if (type.equals(UserListFragment.UserListType.STARGAZERS)) {
                    return getRepoService().getStargazers(forceNetWork, user, repo, page);
                } else if (type.equals(UserListFragment.UserListType.WATCHERS)) {
                    return getRepoService().getWatchers(forceNetWork, user, repo, page);
                } else if (type.equals(UserListFragment.UserListType.FOLLOWERS)) {
                    return getUserService().getFollowers(forceNetWork, user, page);
                } else if (type.equals(UserListFragment.UserListType.FOLLOWING)) {
                    return getUserService().getFollowing(forceNetWork, user, page);
                } else if (type.equals(UserListFragment.UserListType.ORG_MEMBERS)) {
                    return getUserService().getOrgMembers(forceNetWork, user, page);
                } else {
                    throw new IllegalArgumentException(type.name());
                }
            }
        }, httpObserver, readCacheFirst);
    }

    private void searchUsers(final int page) {
        mView.showLoading();
        HttpObserver<SearchResult<User>> httpObserver =
                new HttpObserver<SearchResult<User>>() {
                    @Override
                    public void onError(Throwable error) {
                        mView.hideLoading();
                        handleError(error);
                    }

                    @Override
                    public void onSuccess(HttpResponse<SearchResult<User>> response) {
                        mView.hideLoading();
                        if (users == null || page == 1) {
                            users = response.body().getItems();
                        } else {
                            users.addAll(response.body().getItems());
                        }
                        if(response.body().getItems().size() == 0 && users.size() != 0){
                            mView.setCanLoadMore(false);
                        } else {
                            mView.showUsers(users);
                        }
                    }
                };
        generalRxHttpExecute(new IObservableCreator<SearchResult<User>>() {
            @Override
            public Observable<Response<SearchResult<User>>> createObservable(boolean forceNetWork) {
                return getSearchService().searchUsers(searchModel.getQuery(), searchModel.getSort(),
                        searchModel.getOrder(), page);
            }
        }, httpObserver);
    }

    @Subscribe
    public void onSearchEvent(Event.SearchEvent searchEvent) {
        if (!searchEvent.searchModel.getType().equals(SearchModel.SearchType.User)) return;
        setLoaded(false);
        this.searchModel = searchEvent.searchModel;
        prepareLoadData();
    }

    private void handleError(Throwable error){
        if(!StringUtils.isBlankList(users)){
            mView.showErrorToast(getErrorTip(error));
        } else if(error instanceof HttpPageNoFoundError){
            mView.showUsers(new ArrayList<User>());
        } else {
            mView.showLoadError(getErrorTip(error));
        }
    }

    private void loadTrace(int page){
        List<TraceUser> traceUsers = daoSession.getTraceUserDao().queryBuilder()
                .orderDesc(TraceUserDao.Properties.LatestTime)
                .offset((page - 1) * 30)
                .limit(page * 30)
                .list();
        ArrayList<User> queryUsers = new ArrayList<>();
        for(TraceUser traceUser : traceUsers){
            queryUsers.add(User.generateFromTrace(traceUser));
        }
        showQueryUsers(queryUsers, page);
    }

    private void loadBookmarks(int page){
        List<BookMarkUser> bookMarkUsers = daoSession.getBookMarkUserDao().queryBuilder()
                .orderDesc(BookMarkUserDao.Properties.MarkTime)
                .offset((page - 1) * 30)
                .limit(page * 30)
                .list();
        ArrayList<User> queryUsers = new ArrayList<>();
        for(BookMarkUser bookMarkUser : bookMarkUsers){
            queryUsers.add(User.generateFromBookmark(bookMarkUser));
        }
        showQueryUsers(queryUsers, page);
    }

    private void showQueryUsers(ArrayList<User> queryUsers, int page){
        if(users == null || page == 1){
            users = queryUsers;
        } else {
            users.addAll(queryUsers);
        }

        mView.showUsers(users);
        mView.hideLoading();
    }
    
	public void setLanguage(TrendingLanguage language) {
    	this.language = language;
	}

    public void setSince(TrendingSince since) {
        this.since = since;
    }

	private void loadTrending(boolean isReload){
    	mView.showLoading();
   	 HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
        	@Override
        	public void onError(Throwable error) {
            	mView.hideLoading();
            	mView.showLoadError(getErrorTip(error));
       	 }

        	@Override
       	 public void onSuccess(HttpResponse<ResponseBody> response) {
            	try {
                	parseTrendingDevelopers(response.body().string());
            	} catch (IOException e) {
               	 e.printStackTrace();
           	 }
       	 }
   	 };
    	generalRxHttpExecute(forceNetWork -> getGitHubWebPageService()
                    	.getTrendingDevelopers(forceNetWork, language.getSlug(), since.name()),
           	 httpObserver, !isReload);
	}

	private void parseTrendingDevelopers(String page){
    	Observable.just(page)
            	.map(s -> {
                	ArrayList<User> list = new ArrayList<>();
                    try {
                   	 Document doc = Jsoup.parse(s, AppConfig.GITHUB_BASE_URL);
                    	for (Element e : doc.select("article.Box-row")) {
                        	try {
                            	String login = e.select("h1.h3 > a").first().attr("href").substring(1);
                            	Element img = e.select("img.avatar-user").first();
                            	User u = new User();
                            	u.setLogin(login);
                            	u.setAvatarUrl(img == null ? null : img.attr("src"));
                            	list.add(u);
                            } catch (Exception ex) {
                                ex.printStackTrace();
                            }
                       }
                	} catch (Exception e) {
                    	e.printStackTrace();
                    	list = null;
                	}
                	return list;
            	})
            	.subscribeOn(Schedulers.io())
            	.observeOn(AndroidSchedulers.mainThread())
            	.subscribe(results -> {
                	if(mView == null) return;
                	mView.hideLoading();
                	if(results != null){
                    	users = results;
                    	mView.setCanLoadMore(false);
                    	mView.showUsers(users);
                	} else {
                    	mView.showLoadError(String.format(getString(R.string.github_page_parse_error),
                            	getString(R.string.trending)));
                	}
            	});
	}
}
