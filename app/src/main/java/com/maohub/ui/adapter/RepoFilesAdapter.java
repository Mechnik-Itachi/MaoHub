

package com.maohub.ui.adapter;

import com.maohub.databinding.LayoutItemFileBinding;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatImageView;
import android.view.View;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.mvp.model.FileModel;
import com.maohub.ui.adapter.base.BaseAdapter;
import com.maohub.ui.adapter.base.BaseViewHolder;
import com.maohub.util.StringUtils;

import javax.inject.Inject;


/**
 * Created by ThirtyDegreesRay on 2017/8/14 15:53:21
 */

public class RepoFilesAdapter extends BaseAdapter<RepoFilesAdapter.ViewHolder, FileModel> {

    @Inject
    public RepoFilesAdapter(Context context) {
        super(context);
    }

    @Override
    protected int getLayoutId(int viewType) {
        return R.layout.layout_item_file;
    }

    @Override
    protected ViewHolder getViewHolder(View itemView, int viewType) {
        ViewHolder viewHolder = new ViewHolder(itemView);
        return viewHolder;
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        FileModel model = data.get(position);
        holder.fileName.setText(model.getName());
        if(model.isFile()){
            holder.fileType.setImageResource(R.drawable.ic_file);
            holder.fileSize.setText(StringUtils.getSizeString(model.getSize()));
        }else{
            holder.fileType.setImageResource(R.drawable.ic_folder);
            holder.fileSize.setText("");
        }
    }

    class ViewHolder extends BaseViewHolder {

        AppCompatImageView fileType;
        TextView fileName;
        TextView fileSize;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            LayoutItemFileBinding binding = LayoutItemFileBinding.bind(itemView);
            fileType = binding.fileType;
            fileName = binding.fileName;
            fileSize = binding.fileSize;
        }

    }

}
