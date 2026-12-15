package com.maohub.mvp.contract;

import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.mvp.contract.base.IBaseListContract;
import com.maohub.mvp.contract.base.IBasePagerContract;
import java.util.ArrayList;
import com.maohub.mvp.model.WorkflowJob;

public interface IStepsContract {

    interface View extends IBaseContract.View, IBasePagerContract.View, IBaseListContract.View {
        void showSteps(ArrayList<WorkflowJob.Step> steps);
    }

    interface Presenter extends IBasePagerContract.Presenter<IStepsContract.View> {
        void loadSteps();
    }

}
