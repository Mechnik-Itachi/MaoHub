package com.maohub.http;

import androidx.annotation.NonNull;

import com.maohub.mvp.model.ArtifactsResponse;
import com.maohub.mvp.model.CheckAnnotation;
import com.maohub.mvp.model.FileModel;
import com.maohub.mvp.model.WorkflowDispatchRequest;
import com.maohub.mvp.model.WorkflowJob;
import com.maohub.mvp.model.WorkflowJobsResponse;
import com.maohub.mvp.model.WorkflowsResponse;
import com.maohub.mvp.model.WorkflowRun;
import com.maohub.mvp.model.WorkflowRunsResponse;

import java.util.ArrayList;

import okhttp3.ResponseBody;

import retrofit2.Response;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Path;
import retrofit2.http.POST;
import retrofit2.http.Query;
import retrofit2.http.Streaming;

import io.reactivex.rxjava3.core.Observable;

/**
 * GitHub Actions API.
 */
public interface ActionsService {
    
    @NonNull @GET("repos/{owner}/{repo}/actions/runs/{run_id}")
    Observable<Response<WorkflowRun>> getRun(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("run_id") long runId
    );

    @NonNull @GET("repos/{owner}/{repo}/actions/runs")
    Observable<Response<WorkflowRunsResponse>> getWorkflowRuns(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Query("page") int page,
            @Query("per_page") int perPage
    );
    
    @NonNull @GET("repos/{owner}/{repo}/actions/runs/{run_id}/jobs")
    Observable<Response<WorkflowJobsResponse>> getRunJobs(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("run_id") long runId,
            @Query("per_page") int perPage
    );

    @NonNull @GET("repos/{owner}/{repo}/actions/jobs/{job_id}/logs")
    Observable<Response<ResponseBody>> getJobLogs(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("job_id") long jobId
    );

        @NonNull @POST("repos/{owner}/{repo}/actions/runs/{run_id}/rerun")
    Observable<Response<ResponseBody>> rerunRun(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("run_id") long runId
    );

    @NonNull @POST("repos/{owner}/{repo}/actions/runs/{run_id}/cancel")
    Observable<Response<ResponseBody>> cancelRun(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("run_id") long runId
    );

    @NonNull @DELETE("repos/{owner}/{repo}/actions/runs/{run_id}")
    Observable<Response<ResponseBody>> deleteRun(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("run_id") long runId
    );

    @NonNull @GET("repos/{owner}/{repo}/actions/workflows")
    Observable<Response<WorkflowsResponse>> getWorkflows(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Query("per_page") int perPage
    );

    @NonNull @GET("repos/{owner}/{repo}/actions/workflows/{workflow_id}/runs")
    Observable<Response<WorkflowRunsResponse>> getWorkflowRunsOf(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("workflow_id") long workflowId,
            @Query("page") int page,
            @Query("per_page") int perPage
    );

    @NonNull @POST("repos/{owner}/{repo}/actions/workflows/{workflow_id}/dispatches")
    Observable<Response<ResponseBody>> dispatchWorkflow(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("workflow_id") long workflowId,
            @Body WorkflowDispatchRequest body
    );

    @NonNull @GET("repos/{owner}/{repo}/contents/{path}")
    Observable<Response<FileModel>> getWorkflowFile(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path(value = "path", encoded = true) String path,
            @Query("ref") String ref
    );

	@NonNull @GET("repos/{owner}/{repo}/actions/runs/{run_id}/artifacts")
    Observable<Response<ArtifactsResponse>> getRunArtifacts(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("run_id") long runId,
            @Query("per_page") int perPage
    );

    @NonNull @GET("repos/{owner}/{repo}/check-runs/{job_id}/annotations")
    Observable<Response<ArrayList<CheckAnnotation>>> getJobAnnotations(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("job_id") long jobId
    );

    @Streaming
    @NonNull @GET("repos/{owner}/{repo}/actions/artifacts/{artifact_id}/zip")
    Observable<Response<ResponseBody>> getArtifactZip(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("artifact_id") long artifactId
    );

	@NonNull @GET("repos/{owner}/{repo}/actions/jobs/{job_id}")
    Observable<Response<WorkflowJob>> getJob(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("job_id") long jobId
    );
}
