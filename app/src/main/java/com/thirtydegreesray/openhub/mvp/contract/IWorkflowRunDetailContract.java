package com.thirtydegreesray.openhub.mvp.contract;

import com.thirtydegreesray.openhub.mvp.contract.base.IBaseContract;
import com.thirtydegreesray.openhub.mvp.model.WorkflowArtifact;
import com.thirtydegreesray.openhub.mvp.model.WorkflowArtifactAnnotation;
import com.thirtydegreesray.openhub.mvp.model.WorkflowJob;
import com.thirtydegreesray.openhub.mvp.model.WorkflowRun;

import java.util.ArrayList;

public interface IWorkflowRunDetailContract {

    interface View extends IBaseContract.View {
        void showRun(WorkflowRun run);
        void showJobs(ArrayList<WorkflowJob> jobs);
        void showArtifacts(ArrayList<WorkflowArtifact> artifacts);
        void showAnnotations(ArrayList<WorkflowArtifactAnnotation> annotations);
        void showJobLogs(String logs);
        void onRunDeleted();
    }

    interface Presenter extends IBaseContract.Presenter<View> {
        void loadDetails();
    }
}
