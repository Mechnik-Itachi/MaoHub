package com.maohub.mvp.contract;

import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.mvp.contract.base.IBaseListContract;
import com.maohub.mvp.contract.base.IBasePagerContract;
import java.util.ArrayList;
import com.maohub.mvp.model.WorkflowJob;

public interface IJobsContract {

    interface View extends IBaseContract.View, IBasePagerContract.View, IBaseListContract.View {
        void showJobs(ArrayList<WorkflowJob> jobs);
        void onRunActionDone(int action);
    }

    interface Presenter extends IBasePagerContract.Presenter<IJobsContract.View> {
        void loadJobs();
        void runAction(int action);
    }

}
