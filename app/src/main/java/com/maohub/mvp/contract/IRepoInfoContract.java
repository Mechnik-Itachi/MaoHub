

package com.maohub.mvp.contract;

import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.mvp.contract.base.IBasePagerContract;
import com.maohub.mvp.model.Release;
import com.maohub.mvp.model.Repository;

/**
 * Created by ThirtyDegreesRay on 2017/8/11 11:33:00
 */

public interface IRepoInfoContract {

    interface View extends IBaseContract.View, IBasePagerContract.View{
        void showRepoInfo(Repository repository);
        void showReadMe(String content, String baseUrl);
        void showReadMeLoader();
        void showNoReadMe();
        void showReleases(Release latest, int tagsCount);
    }

    interface Presenter extends IBasePagerContract.Presenter<IRepoInfoContract.View>{
        void loadReadMe();
    }

}
