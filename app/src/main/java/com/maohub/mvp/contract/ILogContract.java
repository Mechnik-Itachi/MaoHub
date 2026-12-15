package com.maohub.mvp.contract;

import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.mvp.contract.base.IBaseListContract;
import com.maohub.mvp.contract.base.IBasePagerContract;
import java.util.ArrayList;
import com.maohub.mvp.model.LogLine;

public interface ILogContract {

    interface View extends IBaseContract.View, IBasePagerContract.View, IBaseListContract.View {
        void showLog(ArrayList<LogLine> lines);
    }

    interface Presenter extends IBasePagerContract.Presenter<ILogContract.View> {
        void loadLog();
    }

}
