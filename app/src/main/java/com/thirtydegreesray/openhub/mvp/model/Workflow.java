package com.thirtydegreesray.openhub.mvp.model;

import com.google.gson.annotations.SerializedName;

import java.util.Date;

/**
 * GitHub Actions workflow.
 * GET /repos/{owner}/{repo}/actions/workflows
 */
public class Workflow {

    private long id;
    @SerializedName("node_id") private String nodeId;
    private String name;
    private String path;
    // active, deleted, disabled_fork, disabled_inactivity, disabled_manually
    private String state;
    private String url;
    @SerializedName("html_url") private String htmlUrl;
    @SerializedName("badge_url") private String badgeUrl;
    @SerializedName("created_at") private Date createdAt;
    @SerializedName("updated_at") private Date updatedAt;

    public long getId() {
        return id;
    }

    public String getNodeId() {
        return nodeId;
    }

    public String getName() {
        return name;
    }

    public String getPath() {
        return path;
    }

    public String getState() {
        return state;
    }

    public String getUrl() {
        return url;
    }

    public String getHtmlUrl() {
        return htmlUrl;
    }

    public String getBadgeUrl() {
        return badgeUrl;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }
}
