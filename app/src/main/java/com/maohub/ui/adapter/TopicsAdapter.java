package com.maohub.ui.adapter;

import com.maohub.databinding.LayoutItemTopicBinding;

import android.content.Context;
import android.content.res.ColorStateList;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatImageView;
import android.view.View;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.common.GlideApp;
import com.maohub.mvp.model.Topic;
import com.maohub.ui.adapter.base.BaseAdapter;
import com.maohub.ui.adapter.base.BaseViewHolder;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;
import com.maohub.util.ViewUtils;
import com.maohub.util.WindowUtil;

import javax.inject.Inject;


/**
 * Created by ThirtyDegreesRay on 2017/12/29 11:11:24
 */

public class TopicsAdapter extends BaseAdapter<TopicsAdapter.ViewHolder, Topic> {

    @Inject
    public TopicsAdapter(Context context, BaseFragment fragment) {
        super(context, fragment);
    }

    @Override
    protected int getLayoutId(int viewType) {
        return R.layout.layout_item_topic;
    }

    @Override
    protected ViewHolder getViewHolder(View itemView, int viewType) {
        return new ViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        Topic model = data.get(position);
        holder.name.setText(model.getName());
        holder.desc.setText(model.getDesc());

        if(StringUtils.isBlank(model.getImage())){
            int padding = WindowUtil.dipToPx(context, 16);
            holder.image.setPadding(padding, padding, padding, padding);
            holder.image.setBackgroundColor(ViewUtils.getWindowBackground(context));
            holder.image.setImageTintList(ColorStateList.valueOf(ViewUtils.getSecondaryTextColor(context)));
            holder.image.setImageResource(R.drawable.ic_topic);
        } else {
            holder.image.setPadding(0, 0, 0, 0);
            int transparentColor = context.getResources().getColor(R.color.transparent);
            holder.image.setBackgroundColor(transparentColor);
            holder.image.setImageTintList(null);
            GlideApp.with(fragment)
                    .load(model.getImage())
                    .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                    .into(holder.image);
        }
    }

    class ViewHolder extends BaseViewHolder {
        AppCompatImageView image;
        TextView name;
        TextView desc;
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            LayoutItemTopicBinding binding = LayoutItemTopicBinding.bind(itemView);
            image = binding.image;
            name = binding.name;
            desc = binding.desc;
        }
    }

}
