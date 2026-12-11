

package com.maohub.ui.adapter;

import com.maohub.databinding.LayoutItemBranchBinding;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatImageView;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.mvp.model.Branch;
import com.maohub.ui.adapter.base.BaseAdapter;
import com.maohub.ui.adapter.base.BaseViewHolder;
import com.maohub.util.ViewUtils;


/**
 * Created by ThirtyDegreesRay on 2017/8/15 22:50:29
 */

public class BranchesAdapter extends BaseAdapter<BranchesAdapter.ViewHolder, Branch> {

    private String curBranch;

    public BranchesAdapter(Context context, String curBranch) {
        super(context);
        this.curBranch = curBranch;
    }

    @Override
    protected int getLayoutId(int viewType) {
        return R.layout.layout_item_branch;
    }

    @Override
    protected ViewHolder getViewHolder(View itemView, int viewType) {
        return new ViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        Branch branch = data.get(position);
        holder.icon.setImageResource(branch.isBranch() ? R.drawable.ic_branch : R.drawable.ic_tag);
        holder.name.setText(branch.getName());
        if(branch.getName().equals(curBranch)){
            holder.rootLayout.setBackgroundColor(ViewUtils.getSelectedColor(context));
        }else{
            holder.rootLayout.setBackground(null);
        }
    }

    class ViewHolder extends BaseViewHolder {

        LinearLayout rootLayout;
        AppCompatImageView icon;
        TextView name;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            LayoutItemBranchBinding binding = LayoutItemBranchBinding.bind(itemView);
            rootLayout = binding.rootLayout;
            icon = binding.icon;
            name = binding.name;
        }
    }

}
