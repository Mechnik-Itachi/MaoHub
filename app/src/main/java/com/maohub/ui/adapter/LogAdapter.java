package com.maohub.ui.adapter;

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
import com.maohub.databinding.LayoutItemLogLineBinding;
import com.maohub.mvp.model.LogLine;

public class LogAdapter extends BaseAdapter<LogAdapter.ViewHolder, LogLine> {

    @Inject
    public LogAdapter(Context context, BaseFragment fragment) {
        super(context, fragment);
    }

    @Override
    protected int getLayoutId(int viewType) {
        return R.layout.layout_item_log_line;
    }

    @Override
    protected ViewHolder getViewHolder(View itemView, int viewType) {
        return new ViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        LogLine line = data.get(position);
        String text = line.getText();
        int color = 0xFFC9D1D9;
        if (line.isGroup()) {
            color = 0xFF58A6FF;
            text = (line.isCollapsed() ? "\u25B6 " : "\u25BC ") + text;
        } else if (text.startsWith("##[error]")) {
            color = 0xFFF85149;
            text = text.substring(9);
        } else if (text.startsWith("##[warning]")) {
            color = 0xFFD29922;
            text = text.substring(11);
        }
        holder.binding.logNumber.setText(String.valueOf(line.getNumber()));
        holder.binding.logLine.setText(text);
        holder.binding.logLine.setTextColor(color);
    }

    class ViewHolder extends BaseViewHolder {

        LayoutItemLogLineBinding binding;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            binding = LayoutItemLogLineBinding.bind(itemView);
        }
    }
}
