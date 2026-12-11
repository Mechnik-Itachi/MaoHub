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

public class StepsAdapter extends BaseAdapter<StepsAdapter.ViewHolder, WorkflowJob.Step> {

    @Inject
    public StepsAdapter(Context context, BaseFragment fragment) {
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
        WorkflowJob.Step step = data.get(position);
        holder.binding.runTitle.setText(step.getName());
        holder.binding.runBranch.setText("");

        if (step.getNumber() == 0) {
            holder.binding.runInfo.setText("");
            holder.binding.runStatus.setText("");
            holder.binding.statusIcon.setColorFilter(0xFF8B949E);
            return;
        }

        String info = "";
        if (step.getStartedAt() != null && step.getCompletedAt() != null) {
            long sec = (step.getCompletedAt().getTime() - step.getStartedAt().getTime()) / 1000;
            info = sec + "s";
        }
        holder.binding.runInfo.setText(info);

        String state = step.getConclusion() == null ? step.getStatus() : step.getConclusion();
        int color = "success".equals(state) ? 0xFF2EA043
                : "failure".equals(state) ? 0xFFF85149
                : step.getConclusion() == null ? 0xFFD29922 : 0xFF8B949E;
        holder.binding.runStatus.setText(state);
        holder.binding.runStatus.setTextColor(color);
        holder.binding.statusIcon.setColorFilter(color);
    }

    class ViewHolder extends BaseViewHolder {

        LayoutItemWorkflowRunBinding binding;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            binding = LayoutItemWorkflowRunBinding.bind(itemView);
        }
    }
}
