

package com.maohub.mvp.presenter;

import android.os.Handler;

import com.maohub.util.AutoAccess;
import com.maohub.AppData;
import com.maohub.dao.Bookmark;
import com.maohub.dao.BookmarkDao;
import com.maohub.dao.DaoSession;
import com.maohub.dao.LocalUser;
import com.maohub.dao.Trace;
import com.maohub.dao.TraceDao;
import com.maohub.http.core.HttpObserver;
import com.maohub.http.core.HttpResponse;
import com.maohub.mvp.contract.IProfileContract;
import com.maohub.mvp.model.User;
import com.maohub.mvp.presenter.base.BasePresenter;

import java.util.Date;
import java.util.UUID;

import javax.inject.Inject;

import retrofit2.Response;
import io.reactivex.rxjava3.core.Observable;

/**
 * Created on 2017/7/18.
 *
 * @author ThirtyDegreesRay
 */

public class ProfilePresenter extends BasePresenter<IProfileContract.View>
        implements IProfileContract.Presenter{

    @AutoAccess String loginId;
    @AutoAccess String userAvatar;
    private User user;
    private Boolean following;

    private boolean isTransitionComplete = false;
    private boolean isWaitForTransition = false;
    @AutoAccess boolean isTraceSaved = false;

    private boolean isBookmarkQueried = false;
    private boolean bookmarked = false;

    @Inject
    public ProfilePresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                if(mView == null) return;
                isTransitionComplete = true;
                if(isWaitForTransition) mView.showProfileInfo(user);
                isWaitForTransition = false;
                getProfileInfo();
                checkFollowingStatus();
            }
        }, 500);
    }

    private void getProfileInfo(){
        mView.showLoading();
        HttpObserver<User> httpObserver = new HttpObserver<User>() {
            @Override
            public void onError(Throwable error) {
                mView.showErrorToast(getErrorTip(error));
                mView.hideLoading();
            }

            @Override
            public void onSuccess(HttpResponse<User> response) {
                user = response.body();
                mView.hideLoading();
                if(isTransitionComplete){
                    mView.showProfileInfo(user);
                } else {
                    isWaitForTransition = true;
                }
                saveTrace();
            }
        };
        generalRxHttpExecute(new IObservableCreator<User>() {
            @Override
            public Observable<Response<User>> createObservable(boolean forceNetWork) {
                return getUserService().getUser(forceNetWork, loginId);
            }
        }, httpObserver, true);
    }

    public String getLoginId() {
        return loginId;
    }

    public String getUserAvatar() {
        return user != null ? user.getAvatarUrl() : userAvatar;
    }

    public User getUser() {
        return user;
    }

    public boolean isFollowing() {
        return Boolean.TRUE.equals(following);
    }
    
    public boolean isFollowingKnown() {
        return following != null;
    }

    public boolean isUser(){
        return user != null && user.isUser();
    }

    public boolean isMe(){
        return user != null && user.getLogin().equals(AppData.INSTANCE.getLoggedUser().getLogin());
    }

    private void checkFollowingStatus(){
        generalRxHttpExecute(getUserService().checkFollowing(loginId),
                new com.maohub.http.core.HttpSubscriber<>(new HttpObserver<okhttp3.ResponseBody>() {
                    @Override
                    public void onError(Throwable error) {
                    }
    
                    @Override
                    public void onSuccess(HttpResponse<okhttp3.ResponseBody> response) {
                        int code = response.getOriResponse().code();
                        // 204 = подписан, 404 = нет, остальное (лимит, 5xx) ничего не значит
                        if (code != 204 && code != 404) return;
                        following = code == 204;
                        mView.invalidateOptionsMenu();
                    }
                }));
    }

    @Override
    public void followUser(boolean follow) {
        following = follow;
        executeSimpleRequest(follow ?
                getUserService().followUser(loginId) : getUserService().unfollowUser(loginId));
    }

    @Override
    public boolean isBookmarked() {
        if(!isBookmarkQueried){
            bookmarked = daoSession.getBookmarkDao().findByUserId(user.getLogin()) != null;
            isBookmarkQueried = true;
        }
        return bookmarked;
    }

    @Override
    public void bookmark(boolean bookmark) {
        bookmarked = bookmark;
        Bookmark bookmarkModel = daoSession.getBookmarkDao().findByUserId(user.getLogin());
        if(bookmark && bookmarkModel == null){
            bookmarkModel = new Bookmark(UUID.randomUUID().toString());
            bookmarkModel.setType("user");
            bookmarkModel.setUserId(user.getLogin());
            bookmarkModel.setMarkTime(new Date());
            daoSession.getBookmarkDao().insert(bookmarkModel);
        } else if(!bookmark && bookmarkModel != null){
            daoSession.getBookmarkDao().delete(bookmarkModel);
        }
    }

    private void saveTrace(){
        daoSession.runInTx(() -> {

            if(!isTraceSaved){
                Trace trace = daoSession.getTraceDao().findByUserId(user.getLogin());

                if(trace == null){
                    trace = new Trace(UUID.randomUUID().toString());
                    trace.setType("user");
                    trace.setUserId(user.getLogin());
                    Date curDate = new Date();
                    trace.setStartTime(curDate);
                    trace.setLatestTime(curDate);
                    trace.setTraceNum(1);
                    daoSession.getTraceDao().insert(trace);
                } else {
                    trace.setTraceNum(trace.getTraceNum() + 1);
                    trace.setLatestTime(new Date());
                    daoSession.getTraceDao().update(trace);
                }
            }

            LocalUser localUser = daoSession.getLocalUserDao().load(user.getLogin());
            LocalUser updateUser = user.toLocalUser();
            if(localUser == null){
                daoSession.getLocalUserDao().insert(updateUser);
            } else {
                daoSession.getLocalUserDao().update(updateUser);
            }

        });
        isTraceSaved = true;
    }

}
