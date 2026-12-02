package com.thirtydegreesray.openhub.mvp.model;

import com.google.gson.annotations.SerializedName;

/**
 * Annotation attached to a GitHub Check Run.
 */
public class WorkflowArtifactAnnotation {

    private String path;
    @SerializedName("blob_href") private String blobHref;
    @SerializedName("start_line") private int startLine;
    @SerializedName("end_line") private int endLine;
    @SerializedName("start_column") private int startColumn;
    @SerializedName("end_column") private int endColumn;
    @SerializedName("annotation_level") private String annotationLevel;
    private String title;
    private String message;
    @SerializedName("raw_details") private String rawDetails;

    public String getPath() {
        return path;
    }

    public String getBlobHref() {
        return blobHref;
    }

    public int getStartLine() {
        return startLine;
    }

    public int getEndLine() {
        return endLine;
    }

    public int getStartColumn() {
        return startColumn;
    }

    public int getEndColumn() {
        return endColumn;
    }

    public String getAnnotationLevel() {
        return annotationLevel;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public String getRawDetails() {
        return rawDetails;
    }
}
