package com.maohub.mvp.contract;

import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.mvp.contract.base.IBaseListContract;
import com.maohub.mvp.contract.base.IBasePagerContract;
import com.maohub.mvp.model.Artifact;
import com.maohub.mvp.model.CheckAnnotation;
import com.maohub.mvp.model.WorkflowJob;
import com.maohub.mvp.model.WorkflowRun;

import java.util.ArrayList;

public interface IJobsContract {

    interface View extends IBaseContract.View, IBasePagerContract.View, IBaseListContract.View {
        void onArtifactUrl(String url, String fileName);
        void onRunActionDone(int action);
        void showArtifacts(ArrayList<Artifact> artifacts);
        void showAnnotations(ArrayList<CheckAnnotation> annotations);
        void showJobs(ArrayList<WorkflowJob> jobs);
    	void showRun(WorkflowRun run);
    }

    interface Presenter extends IBasePagerContract.Presenter<IJobsContract.View> {
        void loadJobs();
        void runAction(int action);
        void downloadArtifact(Artifact artifact);
    }

}
