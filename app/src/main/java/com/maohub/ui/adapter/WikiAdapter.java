package com.maohub.ui.adapter;

import com.maohub.databinding.LayoutItemWikiBinding;

import android.content.Context;
import androidx.annotation.NonNull;
import android.view.View;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.mvp.model.WikiModel;
import com.maohub.ui.adapter.base.BaseAdapter;
import com.maohub.ui.adapter.base.BaseViewHolder;
import com.maohub.ui.fragment.base.BaseFragment;

import javax.inject.Inject;


/**
 * Created by ThirtyDegreesRay on 2017/12/6 16:22:59
 */

public class WikiAdapter extends BaseAdapter<WikiAdapter.ViewHolder, WikiModel> {

    @Inject
    public WikiAdapter(Context context, BaseFragment fragment) {
        super(context, fragment);
    }

    @Override
    protected int getLayoutId(int viewType) {
        return R.layout.layout_item_wiki;
    }

    @Override
    protected ViewHolder getViewHolder(View itemView, int viewType) {
        return new ViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        WikiModel model = data.get(position);
        holder.wikiTitle.setText(model.getName());
        String textContent = model.getSimpleTextContent();
        holder.wikiDesc.setText(textContent);
    }

    class ViewHolder extends BaseViewHolder {
        TextView wikiTitle;
        TextView wikiDesc;
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            LayoutItemWikiBinding binding = LayoutItemWikiBinding.bind(itemView);
            wikiTitle = binding.wikiTitle;
            wikiDesc = binding.wikiDesc;
        }
    }

}
