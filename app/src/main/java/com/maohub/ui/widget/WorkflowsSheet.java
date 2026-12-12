package com.maohub.ui.widget;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.maohub.R;
import com.maohub.mvp.model.Workflow;

import java.util.ArrayList;

public class WorkflowsSheet extends BottomSheetDialog {

    public interface Listener {
        void onWorkflowClick(Workflow workflow);
        void onNewWorkflow();
    }
    
        public WorkflowsSheet(@NonNull Context context, @NonNull ArrayList<Workflow> workflows,
                          @NonNull final Listener listener) {
        super(context);
        View view = LayoutInflater.from(context).inflate(R.layout.sheet_workflows, null);
        view.findViewById(R.id.workflows_empty)
                .setVisibility(workflows.isEmpty() ? View.VISIBLE : View.GONE);
        RecyclerView list = view.findViewById(R.id.workflows_list);
        list.setLayoutManager(new LinearLayoutManager(context));
        list.setAdapter(new Adapter(workflows, new Listener() {
            @Override
            public void onWorkflowClick(Workflow workflow) {
                dismiss();
                listener.onWorkflowClick(workflow);
            }
            
            @Override
            public void onNewWorkflow() {
            }
        }));
        view.findViewById(R.id.workflows_new).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
                listener.onNewWorkflow();
            }
        });
        setContentView(view);
        }

    private static class Adapter extends RecyclerView.Adapter<Adapter.Holder> {

        private final ArrayList<Workflow> items;
        private final Listener listener;

        Adapter(ArrayList<Workflow> items, Listener listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.layout_item_workflow, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            final Workflow workflow = items.get(position);
            holder.name.setText(workflow.getName());
            String state = "active".equals(workflow.getState()) ? "" : " \u00B7 " + workflow.getState();
            holder.path.setText(workflow.getPath() + state);
            holder.itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onWorkflowClick(workflow);
                }
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class Holder extends RecyclerView.ViewHolder {
            final TextView name;
            final TextView path;

            Holder(@NonNull View itemView) {
                super(itemView);
                name = itemView.findViewById(R.id.workflow_name);
                path = itemView.findViewById(R.id.workflow_path);
            }
        }
    }
}
