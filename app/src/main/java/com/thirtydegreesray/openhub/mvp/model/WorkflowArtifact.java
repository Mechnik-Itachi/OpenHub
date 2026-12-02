package com.thirtydegreesray.openhub.mvp.model;

import com.google.gson.annotations.SerializedName;

import java.util.Date;

/**
 * GitHub Actions artifact.
 * GET /repos/{owner}/{repo}/actions/runs/{run_id}/artifacts
 */
public class WorkflowArtifact {

    private long id;
    @SerializedName("node_id") private String nodeId;
    private String name;
    @SerializedName("size_in_bytes") private long sizeInBytes;
    private String url;
    @SerializedName("archive_download_url") private String archiveDownloadUrl;
    private boolean expired;
    @SerializedName("created_at") private Date createdAt;
    @SerializedName("updated_at") private Date updatedAt;
    @SerializedName("expires_at") private Date expiresAt;

    public long getId() { return id; }
    public String getNodeId() { return nodeId; }
    public String getName() { return name; }
    public long getSizeInBytes() { return sizeInBytes; }
    public String getUrl() { return url; }
    public String getArchiveDownloadUrl() { return archiveDownloadUrl; }
    public boolean isExpired() { return expired; }
    public Date getCreatedAt() { return createdAt; }
    public Date getUpdatedAt() { return updatedAt; }
    public Date getExpiresAt() { return expiresAt; }
}
