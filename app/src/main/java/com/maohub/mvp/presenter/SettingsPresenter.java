

package com.maohub.mvp.presenter;

import com.maohub.AppData;
import com.maohub.dao.DaoSession;
import com.maohub.mvp.contract.ISettingsContract;
import com.maohub.mvp.presenter.base.BasePresenter;

import javax.inject.Inject;

/**
 * Created on 2017/8/1.
 *
 * @author ThirtyDegreesRay
 */

public class SettingsPresenter extends BasePresenter<ISettingsContract.View>
        implements ISettingsContract.Presenter{

    @Inject
    public SettingsPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public void logout() {
        daoSession.getAuthUserDao().delete(AppData.INSTANCE.getAuthUser());
        AppData.INSTANCE.setAuthUser(null);
        AppData.INSTANCE.setLoggedUser(null);
        mView.showLoginPage();
    }

    public java.util.List<com.maohub.dao.AuthUser> getOtherAccounts() {
        java.util.List<com.maohub.dao.AuthUser> users = daoSession.getAuthUserDao().loadAll();
        for (int i = users.size() - 1; i >= 0; i--) {
            if (users.get(i).getLoginId().equals(AppData.INSTANCE.getLoggedUser().getLogin())) {
                users.remove(i);
            }
        }
        return users;
    }
    
    public void toggleAccount(String loginId) {
        daoSession.getAuthUserDao().unselectByLoginId(AppData.INSTANCE.getLoggedUser().getLogin());
        daoSession.getAuthUserDao().selectByLoginId(loginId);
        AppData.INSTANCE.setAuthUser(null);
        AppData.INSTANCE.setLoggedUser(null);
    }
}
