package com.maohub.ui.adapter;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatImageView;
import android.view.View;
import android.widget.TextView;
import com.maohub.R;
import com.maohub.ui.adapter.base.BaseAdapter;
import com.maohub.ui.adapter.base.BaseViewHolder;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.StringUtils;
import javax.inject.Inject;
import com.maohub.mvp.model.WorkflowJob;
import com.maohub.databinding.LayoutRunHeaderBinding;
import com.maohub.databinding.LayoutItemJobBinding;
import com.maohub.mvp.model.WorkflowRun;
import java.util.Date;

public class JobsAdapter extends BaseAdapter<BaseViewHolder, WorkflowJob> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_JOB = 1;

    private static final int COLOR_SUCCESS = 0xFF2EA043;
    private static final int COLOR_FAILURE = 0xFFF85149;
    private static final int COLOR_PENDING = 0xFFD29922;
    private static final int COLOR_NEUTRAL = 0xFF8B949E;

    private WorkflowRun run;

    @Inject
    public JobsAdapter(Context context, BaseFragment fragment) {
        super(context, fragment);
    }

    public void setRun(WorkflowRun run) {
        this.run = run;
    }

    @Override
    public int getItemCount() {
        return run == null ? super.getItemCount() : super.getItemCount() + 1;
    }

    @Override
    public int getItemViewType(int position) {
        return run != null && position == 0 ? TYPE_HEADER : TYPE_JOB;
    }

    @Override
    protected int getLayoutId(int viewType) {
        return viewType == TYPE_HEADER ? R.layout.layout_run_header : R.layout.layout_item_job;
    }

    @Override
    protected BaseViewHolder getViewHolder(View itemView, int viewType) {
        return viewType == TYPE_HEADER ? new HeaderHolder(itemView) : new JobHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull BaseViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        if (holder instanceof HeaderHolder) {
            bindHeader(((HeaderHolder) holder).binding);
        } else {
            bindJob(((JobHolder) holder).binding, data.get(run != null ? position - 1 : position));
        }
    }

    private void bindHeader(LayoutRunHeaderBinding b) {
        String title = StringUtils.isBlank(run.getDisplayTitle()) ? run.getName() : run.getDisplayTitle();
        b.runTitle.setText(title);
        b.runSubtitle.setText(run.getName() + " #" + run.getRunNumber());

        StringBuilder trigger = new StringBuilder();
        if (run.getEvent() != null) trigger.append(run.getEvent());
        if (run.getActor() != null && run.getActor().getLogin() != null) {
            trigger.append(" \u00B7 ").append(run.getActor().getLogin());
        }
        if (run.getCreatedAt() != null) {
            trigger.append(" \u00B7 ").append(StringUtils.getNewsTimeStr(context, run.getCreatedAt()));
        }
        b.runTrigger.setText(trigger);

        String sha = run.getHeadSha();
        b.runSha.setText(sha == null ? "" : sha.substring(0, Math.min(7, sha.length())));
        b.runBranch.setText(run.getHeadBranch() == null ? "" : run.getHeadBranch());

        b.runStatus.setText(statusText(run.getStatus(), run.getConclusion()));
        b.runStatus.setTextColor(statusColor(run.getStatus(), run.getConclusion()));
        b.runDuration.setText(duration(run.getCreatedAt(), run.getUpdatedAt()));
        b.jobsSummary.setText(jobsSummary());
    }

    private void bindJob(LayoutItemJobBinding b, WorkflowJob job) {
        b.jobName.setText(job.getName());
        String info = statusText(job.getStatus(), job.getConclusion());
        String time = duration(job.getStartedAt(), job.getCompletedAt());
        if (!time.isEmpty()) info += " \u00B7 " + time;
        b.jobInfo.setText(info);
        b.jobIcon.setColorFilter(statusColor(job.getStatus(), job.getConclusion()));
    }

    private String jobsSummary() {
        int ok = 0;
        int bad = 0;
        if (data != null) {
            for (WorkflowJob job : data) {
                if ("success".equals(job.getConclusion())) ok++;
                else if ("failure".equals(job.getConclusion())) bad++;
            }
        }
        StringBuilder sb = new StringBuilder();
        if (bad > 0) sb.append(context.getString(R.string.jobs_failed, bad));
        if (ok > 0) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(context.getString(R.string.jobs_passed, ok));
        }
        return sb.toString();
    }

    private String duration(Date from, Date to) {
        if (from == null || to == null) return "";
        long sec = (to.getTime() - from.getTime()) / 1000;
        if (sec < 0) return "";
        return sec >= 60 ? (sec / 60) + "m " + (sec % 60) + "s" : sec + "s";
    }

    private String statusText(String status, String conclusion) {
        if ("completed".equals(status) && conclusion != null) {
            switch (conclusion) {
                case "success":
                    return context.getString(R.string.workflow_status_success);
                case "failure":
                case "timed_out":
                case "startup_failure":
                    return context.getString(R.string.workflow_status_failure);
                case "cancelled":
                    return context.getString(R.string.workflow_status_cancelled);
                case "skipped":
                    return context.getString(R.string.workflow_status_skipped);
                default:
                    return conclusion;
            }
        }
        if ("in_progress".equals(status)) return context.getString(R.string.workflow_status_in_progress);
        if ("queued".equals(status) || "waiting".equals(status)
                || "pending".equals(status) || "requested".equals(status)) {
            return context.getString(R.string.workflow_status_queued);
        }
        return status == null ? "" : status;
    }

    private int statusColor(String status, String conclusion) {
        if ("completed".equals(status) && conclusion != null) {
            switch (conclusion) {
                case "success":
                    return COLOR_SUCCESS;
                case "failure":
                case "timed_out":
                case "startup_failure":
                    return COLOR_FAILURE;
                case "action_required":
                    return COLOR_PENDING;
                default:
                    return COLOR_NEUTRAL;
            }
        }
        if ("in_progress".equals(status) || "queued".equals(status) || "waiting".equals(status)
                || "pending".equals(status) || "requested".equals(status)) {
            return COLOR_PENDING;
        }
        return COLOR_NEUTRAL;
    }

    class HeaderHolder extends BaseViewHolder {

        LayoutRunHeaderBinding binding;

        public HeaderHolder(@NonNull View itemView) {
            super(itemView);
            binding = LayoutRunHeaderBinding.bind(itemView);
        }
    }

    class JobHolder extends BaseViewHolder {

        LayoutItemJobBinding binding;

        public JobHolder(@NonNull View itemView) {
            super(itemView);
            binding = LayoutItemJobBinding.bind(itemView);
        }
    }
}
