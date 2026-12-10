package com.maohub.mvp.contract;

import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.mvp.contract.base.IBaseListContract;
import com.maohub.mvp.contract.base.IBasePagerContract;
import com.maohub.mvp.model.WorkflowRun;

import java.util.ArrayList;

public interface IActionsContract {

    interface View extends IBaseContract.View, IBasePagerContract.View, IBaseListContract.View {
        void showWorkflowRuns(ArrayList<WorkflowRun> runs);
    }

    interface Presenter extends IBasePagerContract.Presenter<IActionsContract.View> {
        void loadWorkflowRuns(boolean isReload, int page);
    }

}
