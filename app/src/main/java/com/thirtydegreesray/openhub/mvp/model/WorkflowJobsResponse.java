package com.thirtydegreesray.openhub.mvp.model;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;

/** Wrapper for the GitHub Actions jobs list response. */
public class WorkflowJobsResponse {

    @SerializedName("total_count") private int totalCount;
    private ArrayList<WorkflowJob> jobs;

    public int getTotalCount() { return totalCount; }
    public ArrayList<WorkflowJob> getJobs() { return jobs; }
}
