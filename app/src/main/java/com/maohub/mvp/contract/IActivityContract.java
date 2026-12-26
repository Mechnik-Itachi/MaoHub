

package com.maohub.mvp.contract;

import androidx.annotation.NonNull;

import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.mvp.contract.base.IBaseListContract;
import com.maohub.mvp.contract.base.IBasePagerContract;
import com.maohub.mvp.model.ActivityRedirectionModel;
import com.maohub.mvp.model.Event;

import java.util.ArrayList;

/**
 * Created by ThirtyDegreesRay on 2017/8/23 21:51:44
 */

public interface IActivityContract {

    interface View extends IBaseContract.View, IBasePagerContract.View, IBaseListContract.View {
        void showEvents(ArrayList<Event> events);
        void showContributions(com.google.gson.JsonObject calendar);
        void showMonth(String yearMonth, com.google.gson.JsonObject data);
    }

    interface Presenter extends IBasePagerContract.Presenter<IActivityContract.View>{
        void loadEvents(boolean isReload, int page);
        void loadMonth(String yearMonth);
        ArrayList<ActivityRedirectionModel> getRedirectionList(@NonNull Event event);
    }

}
