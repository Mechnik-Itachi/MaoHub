package com.maohub.mvp.model;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.Date;

public class WorkflowJob {

    private long id;
    private String name;
    private String status;
    private String conclusion;
    @SerializedName("started_at") private Date startedAt;
    @SerializedName("completed_at") private Date completedAt;
    private ArrayList<Step> steps;

    public long getId() { return id; }
    public String getName() { return name; }
    public String getStatus() { return status; }
    public String getConclusion() { return conclusion; }
    public Date getStartedAt() { return startedAt; }
    public Date getCompletedAt() { return completedAt; }
    public ArrayList<Step> getSteps() { return steps; }

    public static class Step {
        private int number;
        @SerializedName("started_at") private Date startedAt;
        @SerializedName("completed_at") private Date completedAt;
        private String name;
        private String status;
        private String conclusion;

        public static Step of(String name) {
            Step step = new Step();
            step.name = name;
            step.status = "completed";
            return step;
        }

        public int getNumber() { return number; }
        public Date getStartedAt() { return startedAt; }
        public Date getCompletedAt() { return completedAt; }
        public String getName() { return name; }
        public String getStatus() { return status; }
        public String getConclusion() { return conclusion; }
    }
}
