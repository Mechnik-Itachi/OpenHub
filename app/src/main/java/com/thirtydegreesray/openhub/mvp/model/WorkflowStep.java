package com.thirtydegreesray.openhub.mvp.model;

import com.google.gson.annotations.SerializedName;

import java.util.Date;

/** A single step inside a GitHub Actions job. */
public class WorkflowStep {

    private int number;
    private String name;
    // queued, in_progress, completed
    private String status;
    // success, failure, cancelled, skipped, timed_out, neutral, action_required
    private String conclusion;
    @SerializedName("started_at") private Date startedAt;
    @SerializedName("completed_at") private Date completedAt;

    public int getNumber() { return number; }
    public String getName() { return name; }
    public String getStatus() { return status; }
    public String getConclusion() { return conclusion; }
    public Date getStartedAt() { return startedAt; }
    public Date getCompletedAt() { return completedAt; }
}
