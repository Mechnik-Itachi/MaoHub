package com.maohub.util;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import com.maohub.AppData;
import com.maohub.R;
import com.maohub.common.GlideApp;

import java.util.List;

public class BottomBar {

    public static void fill(LinearLayout bar, List<String> ids, boolean avatar, int active) {
        Context context = bar.getContext();
        bar.removeAllViews();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            ImageView view = (ImageView) LayoutInflater.from(context)
                    .inflate(R.layout.item_bar, bar, false);
            view.setContentDescription(context.getString(HomeTiles.title(id)));
            if (avatar && "profile".equals(id)) {
                int p = (int) (14 * context.getResources().getDisplayMetrics().density);
                view.setPadding(p, p, p, p);
                GlideApp.with(context)
                        .load(AppData.INSTANCE.getLoggedUser().getAvatarUrl())
                        .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                        .placeholder(R.drawable.ic_menu_person)
                        .circleCrop()
                        .into(view);
            } else {
                view.setImageResource(HomeTiles.icon(id));
                TypedValue value = new TypedValue();
                context.getTheme().resolveAttribute(i == active
                        ? androidx.appcompat.R.attr.colorAccent : R.attr.subtitle_color, value, true);
                int color = value.resourceId != 0
                        ? ContextCompat.getColor(context, value.resourceId) : value.data;
                ImageViewCompat.setImageTintList(view, ColorStateList.valueOf(color));
            }
            bar.addView(view);
        }
    }
}