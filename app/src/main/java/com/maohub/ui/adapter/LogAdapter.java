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

public class LogAdapter extends BaseAdapter<LogAdapter.ViewHolder, String> {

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
        String line = data.get(position);
        int color = 0xFFC9D1D9;
        if (line.startsWith("##[error]")) {
            color = 0xFFF85149;
            line = line.substring(9);
        } else if (line.startsWith("##[warning]")) {
            color = 0xFFD29922;
            line = line.substring(11);
        } else if (line.startsWith("##[group]")) {
            color = 0xFF58A6FF;
            line = "\u25BC " + line.substring(9);
        }
        holder.line.setText(line);
        holder.line.setTextColor(color);
    }

    class ViewHolder extends BaseViewHolder {

        TextView line;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            line = LayoutItemLogLineBinding.bind(itemView).logLine;
        }
    }
}
