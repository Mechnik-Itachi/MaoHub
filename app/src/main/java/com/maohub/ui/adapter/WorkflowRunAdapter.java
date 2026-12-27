package com.maohub.ui.adapter;

import com.maohub.databinding.LayoutItemWorkflowRunBinding;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatImageView;
import android.view.View;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.mvp.model.WorkflowRun;
import com.maohub.ui.adapter.base.BaseAdapter;
import com.maohub.ui.adapter.base.BaseViewHolder;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.StringUtils;

import javax.inject.Inject;


public class WorkflowRunAdapter extends BaseAdapter<WorkflowRunAdapter.ViewHolder, WorkflowRun> {

    private static final int COLOR_SUCCESS = 0xFF2EA043;
    private static final int COLOR_FAILURE = 0xFFF85149;
    private static final int COLOR_PENDING = 0xFFD29922;
    private static final int COLOR_NEUTRAL = 0xFF8B949E;
    public interface MenuListener {
        void onCancelRun(WorkflowRun run);

        void onDeleteRun(WorkflowRun run);
    }

    private MenuListener menuListener;

    private boolean canWrite;
    
    public void setCanWrite(boolean value) {
        canWrite = value;
        notifyDataSetChanged();
    }

    public void setMenuListener(MenuListener listener) {
        menuListener = listener;
    }

    @Inject
    public WorkflowRunAdapter(Context context, BaseFragment fragment) {
        super(context, fragment);
    }

    @Override
    protected int getLayoutId(int viewType) {
        return R.layout.layout_item_workflow_run;
    }

    @Override
    protected ViewHolder getViewHolder(View itemView, int viewType) {
        return new ViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        WorkflowRun run = data.get(position);

        String title = StringUtils.isBlank(run.getDisplayTitle()) ? run.getName() : run.getDisplayTitle();
        holder.title.setText(title);

        StringBuilder info = new StringBuilder();
        if (run.getName() != null) info.append(run.getName()).append(' ');
        info.append('#').append(run.getRunNumber());
        if (run.getEvent() != null) info.append(" \u00B7 ").append(run.getEvent());
        if (run.getCreatedAt() != null) {
            info.append(" \u00B7 ").append(StringUtils.getNewsTimeStr(context, run.getCreatedAt()));
        }
        holder.info.setText(info);

        holder.branch.setText(run.getHeadBranch() == null ? "" : run.getHeadBranch());

        int color;
        String statusText;
        String status = run.getStatus();
        String conclusion = run.getConclusion();
        if ("completed".equals(status) && conclusion != null) {
            switch (conclusion) {
                case "success":
                    color = COLOR_SUCCESS;
                    statusText = context.getString(R.string.workflow_status_success);
                    break;
                case "failure":
                case "timed_out":
                case "startup_failure":
                    color = COLOR_FAILURE;
                    statusText = context.getString(R.string.workflow_status_failure);
                    break;
                case "cancelled":
                    color = COLOR_NEUTRAL;
                    statusText = context.getString(R.string.workflow_status_cancelled);
                    break;
                case "skipped":
                    color = COLOR_NEUTRAL;
                    statusText = context.getString(R.string.workflow_status_skipped);
                    break;
                case "action_required":
                    color = COLOR_PENDING;
                    statusText = conclusion;
                    break;
                default:
                    color = COLOR_NEUTRAL;
                    statusText = conclusion;
                    break;
            }
        } else if ("in_progress".equals(status)) {
            color = COLOR_PENDING;
            statusText = context.getString(R.string.workflow_status_in_progress);
        } else if ("queued".equals(status) || "waiting".equals(status)
                || "pending".equals(status) || "requested".equals(status)) {
            color = COLOR_PENDING;
            statusText = context.getString(R.string.workflow_status_queued);
        } else {
            color = COLOR_NEUTRAL;
            statusText = status == null ? "" : status;
        }
        holder.statusText.setText(statusText);
        holder.statusText.setTextColor(color);
        holder.statusIcon.setColorFilter(color);
        final WorkflowRun item = run;
        final boolean completed = "completed".equals(status);
        holder.action.setImageResource(
                completed ? R.drawable.ic_run_delete : R.drawable.ic_run_cancel);
        holder.action.setContentDescription(context.getString(
                completed ? R.string.run_delete : R.string.run_cancel));
        holder.action.setVisibility(canWrite ? View.VISIBLE : View.GONE);
        holder.action.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (menuListener == null) return;
                if (completed) menuListener.onDeleteRun(item);
                else menuListener.onCancelRun(item);
            }
        });
    }

    class ViewHolder extends BaseViewHolder {

        AppCompatImageView statusIcon;
        TextView title;
        TextView info;
        TextView branch;
        TextView statusText;
        AppCompatImageView action;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            LayoutItemWorkflowRunBinding binding = LayoutItemWorkflowRunBinding.bind(itemView);
            statusIcon = binding.statusIcon;
            title = binding.runTitle;
            info = binding.runInfo;
            branch = binding.runBranch;
            statusText = binding.runStatus;
            action = binding.runAction;
        }
    }

}
