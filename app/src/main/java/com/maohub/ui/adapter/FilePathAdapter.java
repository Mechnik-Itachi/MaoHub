

package com.maohub.ui.adapter;

import com.maohub.databinding.LayoutItemFilePathBinding;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatImageView;
import android.view.View;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.mvp.model.FilePath;
import com.maohub.ui.adapter.base.BaseAdapter;
import com.maohub.ui.adapter.base.BaseViewHolder;

import javax.inject.Inject;


/**
 * Created by ThirtyDegreesRay on 2017/8/27 12:05:09
 */

public class FilePathAdapter extends BaseAdapter<FilePathAdapter.ViewHolder, FilePath> {

    @Inject
    public FilePathAdapter(Context context) {
        super(context);
    }

    @Override
    protected int getLayoutId(int viewType) {
        return R.layout.layout_item_file_path;
    }

    @Override
    protected ViewHolder getViewHolder(View itemView, int viewType) {
        return new ViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        String name = data.get(position).getName();
        boolean root = name.equals("");
        boolean last = position == data.size() - 1;
        holder.path.setVisibility(root ? View.GONE : View.VISIBLE);
        holder.arrow.setVisibility(root || last ? View.GONE : View.VISIBLE);
        holder.path.setText(name);
        holder.path.setBackgroundResource(last ? R.drawable.bg_crumb : 0);
        if (!last) holder.path.setPadding(0, 0, 0, 0);
        holder.path.setTextColor(last
                ? com.maohub.util.ViewUtils.getAccentColor(holder.path.getContext())
                : holder.normalColor);

    }

    class ViewHolder extends BaseViewHolder {
        AppCompatImageView arrow;
        TextView path;
        int normalColor;
        
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            LayoutItemFilePathBinding binding = LayoutItemFilePathBinding.bind(itemView);
            arrow = binding.arrow;
            path = binding.path;
            normalColor = path.getCurrentTextColor();
        }
    }

}
