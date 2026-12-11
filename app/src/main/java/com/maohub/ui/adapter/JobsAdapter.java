package com.maohub.ui.adapter;

import com.maohub.databinding.LayoutItemWorkflowRunBinding;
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

public class JobsAdapter extends BaseAdapter<JobsAdapter.ViewHolder, WorkflowJob> {

    @Inject
    public JobsAdapter(Context context, BaseFragment fragment) {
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
        WorkflowJob job = data.get(position);
        holder.binding.runTitle.setText(job.getName());

        StringBuilder steps = new StringBuilder();
        if (job.getSteps() != null) {
            for (WorkflowJob.Step step : job.getSteps()) {
                if (steps.length() > 0) steps.append('\n');
                steps.append(mark(step.getStatus(), step.getConclusion()))
                        .append("  ").append(step.getName());
            }
        }
        holder.binding.runInfo.setMaxLines(Integer.MAX_VALUE);
        holder.binding.runInfo.setText(steps);
        holder.binding.runBranch.setText("");

        String state = job.getConclusion() == null ? job.getStatus() : job.getConclusion();
        int color = "success".equals(state) ? 0xFF2EA043
                : "failure".equals(state) ? 0xFFF85149
                : job.getConclusion() == null ? 0xFFD29922 : 0xFF8B949E;
        holder.binding.runStatus.setText(state);
        holder.binding.runStatus.setTextColor(color);
        holder.binding.statusIcon.setColorFilter(color);
    }

    private String mark(String status, String conclusion) {
        if ("success".equals(conclusion)) return "\u2713";
        if ("failure".equals(conclusion)) return "\u2717";
        if ("skipped".equals(conclusion)) return "\u2013";
        return "in_progress".equals(status) ? "\u25CF" : "\u25CB";
    }

    class ViewHolder extends BaseViewHolder {

        LayoutItemWorkflowRunBinding binding;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            binding = LayoutItemWorkflowRunBinding.bind(itemView);
        }
    }
}
