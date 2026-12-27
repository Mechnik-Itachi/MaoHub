

package com.maohub.mvp.contract;

import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.mvp.contract.base.IBasePagerContract;
import com.maohub.mvp.model.User;

import java.util.ArrayList;

/**
 * Created by ThirtyDegreesRay on 2017/8/23 14:33:59
 */

public interface IProfileInfoContract {

    interface View extends IBaseContract.View, IBasePagerContract.View{
        void showPinned(com.google.gson.JsonArray repos);
        void showProfileInfo(User user);
        void showReadme(String source, String baseUrl);
        void showUserOrgs(ArrayList<User> orgs);
        void showSocials(java.util.ArrayList<com.google.gson.JsonObject> accounts);
    }

    interface Presenter extends IBasePagerContract.Presenter<IProfileInfoContract.View>{

    }

}
