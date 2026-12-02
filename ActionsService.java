package com.thirtydegreesray.openhub.http;

import androidx.annotation.NonNull;

import com.thirtydegreesray.openhub.mvp.model.WorkflowRun;
import com.thirtydegreesray.openhub.mvp.model.WorkflowJobsResponse;
import com.thirtydegreesray.openhub.mvp.model.WorkflowRunsResponse;
import com.thirtydegreesray.openhub.mvp.model.WorkflowsResponse;

import retrofit2.Response;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Path;
import retrofit2.http.Query;
import rx.Observable;

/**
 * GitHub Actions API.
 */
public interface ActionsService {

    /**
     * Lists workflows in a repository.
     */
    @NonNull @GET("repos/{owner}/{repo}/actions/workflows")
    Observable<Response<WorkflowsResponse>> getWorkflows(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Query("page") int page,
            @Query("per_page") int perPage,
            @Query("state") String state
    );

    @NonNull @GET("repos/{owner}/{repo}/actions/runs")
    Observable<Response<WorkflowRunsResponse>> getWorkflowRuns(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Query("page") int page,
            @Query("per_page") int perPage,
            @Query("event") String event,
            @Query("status") String status,
            @Query("branch") String branch,
            @Query("actor") String actor
    );

    /**
     * Returns workflow runs for a specific workflow.
     * workflowId can be a numeric ID or a workflow file name (for example, android.yml).
     */
    @NonNull @GET("repos/{owner}/{repo}/actions/workflows/{workflow_id}/runs")
    Observable<Response<WorkflowRunsResponse>> getWorkflowRunsByWorkflow(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("workflow_id") String workflowId,
            @Query("page") int page,
            @Query("per_page") int perPage,
            @Query("event") String event,
            @Query("status") String status,
            @Query("branch") String branch,
            @Query("actor") String actor
    );

    /**
     * Lists jobs and their steps for a specific workflow run.
     * filter can be "latest" or "all"; null uses the API default.
     */
    @NonNull @GET("repos/{owner}/{repo}/actions/runs/{run_id}/jobs")
    Observable<Response<WorkflowJobsResponse>> getWorkflowRunJobs(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("run_id") long runId,
            @Query("page") int page,
            @Query("per_page") int perPage,
            @Query("filter") String filter
    );

    /**
     * Gets details of a specific workflow run.
     */
    @NonNull @GET("repos/{owner}/{repo}/actions/runs/{run_id}")
    Observable<Response<WorkflowRun>> getWorkflowRun(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("run_id") long runId
    );

}
