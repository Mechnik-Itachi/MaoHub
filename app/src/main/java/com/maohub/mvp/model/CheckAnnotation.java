package com.maohub.mvp.model;

import com.google.gson.annotations.SerializedName;

public class CheckAnnotation {

    private String path;
    @SerializedName("start_line") private int startLine;
    @SerializedName("annotation_level") private String level;
    private String title;
    private String message;
    private transient String jobName;

    public String getPath() { return path; }
    public int getStartLine() { return startLine; }
    public String getLevel() { return level; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getJobName() { return jobName; }
    public void setJobName(String jobName) { this.jobName = jobName; }
}