package com.maohub.mvp.contract;

import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.mvp.contract.base.IBaseListContract;
import com.maohub.mvp.contract.base.IBasePagerContract;
import com.maohub.mvp.model.FileModel;
import com.maohub.mvp.model.Branch;
import com.maohub.mvp.model.Workflow;
import com.maohub.mvp.model.WorkflowRun;

import java.util.ArrayList;

public interface IActionsContract {

    interface View extends IBaseContract.View, IBasePagerContract.View, IBaseListContract.View {
        void showWorkflowRuns(ArrayList<WorkflowRun> runs);
        void showWorkflows(ArrayList<Workflow> workflows);
        void onWorkflowDispatched();
        void showRunDialog(Workflow workflow, ArrayList<Branch> branches);
        void showWorkflowFile(FileModel file);
    }

    interface Presenter extends IBasePagerContract.Presenter<IActionsContract.View> {
        void loadWorkflowRuns(boolean isReload, int page);
        void loadWorkflows();
        void runWorkflow(long workflowId, String ref);
        void prepareRun(Workflow workflow);
        void openWorkflowFile(Workflow workflow, String ref);
    }

}
