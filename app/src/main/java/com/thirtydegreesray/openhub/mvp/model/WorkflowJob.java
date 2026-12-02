package com.thirtydegreesray.openhub.mvp.model;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.Date;

/** A GitHub Actions job, including its individual steps. */
public class WorkflowJob {

    private long id;
    @SerializedName("run_id") private long runId;
    private String name;
    private String status;
    private String conclusion;
    @SerializedName("started_at") private Date startedAt;
    @SerializedName("completed_at") private Date completedAt;
    @SerializedName("check_run_url") private String checkRunUrl;
    private ArrayList<WorkflowStep> steps;
    private ArrayList<String> labels;
    @SerializedName("runner_id") private long runnerId;
    @SerializedName("runner_name") private String runnerName;
    @SerializedName("runner_group_id") private long runnerGroupId;
    @SerializedName("runner_group_name") private String runnerGroupName;

    public long getId() { return id; }
    public long getRunId() { return runId; }
    public String getName() { return name; }
    public String getStatus() { return status; }
    public String getConclusion() { return conclusion; }
    public Date getStartedAt() { return startedAt; }
    public Date getCompletedAt() { return completedAt; }
    public String getCheckRunUrl() { return checkRunUrl; }
    public ArrayList<WorkflowStep> getSteps() { return steps; }
    public ArrayList<String> getLabels() { return labels; }
    public long getRunnerId() { return runnerId; }
    public String getRunnerName() { return runnerName; }
    public long getRunnerGroupId() { return runnerGroupId; }
    public String getRunnerGroupName() { return runnerGroupName; }
}
