package com.maohub.ui.adapter;

import android.content.Context;
import android.text.format.Formatter;;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatImageView;

import com.maohub.databinding.LayoutItemAnnotationBinding;
import com.maohub.databinding.LayoutItemArtifactBinding;
import com.maohub.databinding.LayoutItemJobBinding;
import com.maohub.databinding.LayoutRunHeaderBinding;
import com.maohub.databinding.LayoutSectionTitleBinding;
import com.maohub.mvp.model.Artifact;
import com.maohub.mvp.model.CheckAnnotation;
import com.maohub.mvp.model.WorkflowJob;
import com.maohub.mvp.model.WorkflowRun;
import com.maohub.R;
import com.maohub.ui.adapter.base.BaseAdapter;
import com.maohub.ui.adapter.base.BaseViewHolder;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import javax.inject.Inject;

public class JobsAdapter extends BaseAdapter<BaseViewHolder, WorkflowJob> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_JOB = 1;

    private static final int COLOR_SUCCESS = 0xFF2EA043;
    private static final int COLOR_FAILURE = 0xFFF85149;
    private static final int COLOR_PENDING = 0xFFD29922;
    private static final int COLOR_NEUTRAL = 0xFF8B949E;

    private WorkflowRun run;
    
    private static final int TYPE_SECTION = 2;
    private static final int TYPE_ANNOTATION = 3;
    private static final int TYPE_ARTIFACT = 4;

    private ArrayList<CheckAnnotation> annotations = new ArrayList<>();
    private ArrayList<Artifact> artifacts = new ArrayList<>();
    private OnArtifactClickListener artifactListener;

    public interface OnArtifactClickListener {
        void onArtifactClick(Artifact artifact);
    }

    public void setAnnotations(ArrayList<CheckAnnotation> list) {
        annotations = list == null ? new ArrayList<CheckAnnotation>() : list;
    }

    public void setArtifacts(ArrayList<Artifact> list) {
        artifacts = list == null ? new ArrayList<Artifact>() : list;
    }

    public void setArtifactListener(OnArtifactClickListener listener) {
        artifactListener = listener;
    }

    public WorkflowJob getJobAt(int position) {
        return getItemViewType(position) == TYPE_JOB ? data.get(position - headerCount()) : null;
    }

    private int headerCount() { return run != null ? 1 : 0; }
    private int annStart() { return headerCount() + super.getItemCount(); }
    private int annCount() { return annotations.isEmpty() ? 0 : 1 + annotations.size(); }
    private int artStart() { return annStart() + annCount(); }
    private int artCount() { return artifacts.isEmpty() ? 0 : 1 + artifacts.size(); }

    @Inject
    public JobsAdapter(Context context, BaseFragment fragment) {
        super(context, fragment);
    }

    public void setRun(WorkflowRun run) {
        this.run = run;
    }

    @Override
    public int getItemCount() {
        return artStart() + artCount();
    }

    @Override
    public int getItemViewType(int position) {
        if (run != null && position == 0) return TYPE_HEADER;
        if (position < annStart()) return TYPE_JOB;
        if (position < artStart()) return position == annStart() ? TYPE_SECTION : TYPE_ANNOTATION;
        return position == artStart() ? TYPE_SECTION : TYPE_ARTIFACT;
    }

    @Override
    protected int getLayoutId(int viewType) {
        switch (viewType) {
            case TYPE_HEADER: return R.layout.layout_run_header;
            case TYPE_SECTION: return R.layout.layout_section_title;
            case TYPE_ANNOTATION: return R.layout.layout_item_annotation;
            case TYPE_ARTIFACT: return R.layout.layout_item_artifact;
            default: return R.layout.layout_item_job;
        }
    }

    @Override
    protected BaseViewHolder getViewHolder(View itemView, int viewType) {
        switch (viewType) {
            case TYPE_HEADER: return new HeaderHolder(itemView);
            case TYPE_SECTION: return new SectionHolder(itemView);
            case TYPE_ANNOTATION: return new AnnotationHolder(itemView);
            case TYPE_ARTIFACT: return new ArtifactHolder(itemView);
            default: return new JobHolder(itemView);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull BaseViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        int type = getItemViewType(position);
        if (type == TYPE_HEADER) {
            bindHeader(((HeaderHolder) holder).binding);
        } else if (type == TYPE_JOB) {
            bindJob(((JobHolder) holder).binding, data.get(position - headerCount()));
        } else if (type == TYPE_SECTION) {
            boolean isAnnotations = position == annStart() && annCount() > 0;
            ((SectionHolder) holder).binding.sectionTitle.setText(
                    isAnnotations ? R.string.annotations_title : R.string.artifacts_title);
        } else if (type == TYPE_ANNOTATION) {
            bindAnnotation(((AnnotationHolder) holder).binding,
                    annotations.get(position - annStart() - 1));
        } else {
            bindArtifact(((ArtifactHolder) holder).binding,
                    artifacts.get(position - artStart() - 1));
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

    private void bindAnnotation(LayoutItemAnnotationBinding b, CheckAnnotation a) {
        String level = a.getLevel();
        int color = "failure".equals(level) ? COLOR_FAILURE
                : "warning".equals(level) ? COLOR_PENDING : COLOR_NEUTRAL;
        b.annotationIcon.setText("failure".equals(level) ? "\u2717"
                : "warning".equals(level) ? "\u26A0" : "\u2139");
        b.annotationIcon.setTextColor(color);
        b.annotationJob.setText(a.getJobName());
        b.annotationMessage.setText(StringUtils.isBlank(a.getMessage()) ? a.getTitle() : a.getMessage());
        String path = a.getPath();
        boolean hasPath = !StringUtils.isBlank(path) && !".github".equals(path);
        b.annotationPath.setVisibility(hasPath ? View.VISIBLE : View.GONE);
        if (hasPath) {
            b.annotationPath.setText(a.getStartLine() > 0 ? path + ":" + a.getStartLine() : path);
        }
    }

    private void bindArtifact(LayoutItemArtifactBinding b, final Artifact artifact) {
        b.artifactName.setText(artifact.getName());
        String info = Formatter.formatShortFileSize(context, artifact.getSizeInBytes());
        if (artifact.isExpired()) info += " \u00B7 " + context.getString(R.string.artifact_expired);
        b.artifactInfo.setText(info);
        b.artifactDownload.setVisibility(artifact.isExpired() ? View.GONE : View.VISIBLE);
        b.artifactDownload.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (artifactListener != null) artifactListener.onArtifactClick(artifact);
            }
        });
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
    
    class SectionHolder extends BaseViewHolder {

        LayoutSectionTitleBinding binding;

        public SectionHolder(@NonNull View itemView) {
            super(itemView);
            binding = LayoutSectionTitleBinding.bind(itemView);
        }
    }

    class AnnotationHolder extends BaseViewHolder {

        LayoutItemAnnotationBinding binding;

        public AnnotationHolder(@NonNull View itemView) {
            super(itemView);
            binding = LayoutItemAnnotationBinding.bind(itemView);
        }
    }

    class ArtifactHolder extends BaseViewHolder {

        LayoutItemArtifactBinding binding;

        public ArtifactHolder(@NonNull View itemView) {
            super(itemView);
            binding = LayoutItemArtifactBinding.bind(itemView);
        }
    }
}
