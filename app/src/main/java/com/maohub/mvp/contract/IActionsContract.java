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
        void onRunChanged(boolean cancelled);
        void onWorkflowDispatched();
        void onWorkflowFileCreated();
        void showRunDialog(Workflow workflow, ArrayList<Branch> branches);
        void showWorkflowFile(FileModel file);
        void showWorkflowRuns(ArrayList<WorkflowRun> runs);
        void showWorkflows(ArrayList<Workflow> workflows);
    }

    interface Presenter extends IBasePagerContract.Presenter<IActionsContract.View> {
        void cancelRun(WorkflowRun run);
        void createWorkflowFile(String path, String text, String message, String ref);
        void deleteRun(WorkflowRun run);
        void loadWorkflowRuns(boolean isReload, int page);
        void loadWorkflows();
        void openWorkflowFile(Workflow workflow, String ref);
        void prepareRun(Workflow workflow);
        void runWorkflow(long workflowId, String ref);
        void setWorkflowFilter(long workflowId);
    }

}
