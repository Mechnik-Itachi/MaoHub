package com.maohub.util;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.maohub.R;

import java.util.List;

public class TileGrid {

    public interface Bind {
        void bind(View tile, String id);
    }

    public static void fill(LayoutInflater inflater, LinearLayout list,
                            List<String> ids, int columns, Bind bind) {
        list.removeAllViews();
        LinearLayout row = null;
        for (String id : ids) {
            if (row == null || row.getChildCount() == columns) {
                row = new LinearLayout(list.getContext());
                list.addView(row);
            }
            LinearLayout tile = (LinearLayout) inflater.inflate(R.layout.item_home_tile, row, false);
            ((ImageView) tile.findViewById(R.id.tile_icon)).setImageResource(HomeTiles.icon(id));
            TextView title = tile.findViewById(R.id.tile_title);
            title.setText(HomeTiles.title(id));
            tile.setContentDescription(title.getText());
            if (columns == 5) {
                title.setVisibility(View.GONE);
                tile.setGravity(Gravity.CENTER);
                tile.setPadding(0, 0, 0, 0);
            }
            bind.bind(tile, id);
            row.addView(tile);
        }
        while (row != null && row.getChildCount() < columns) {
            View empty = inflater.inflate(R.layout.item_home_tile, row, false);
            empty.setVisibility(View.INVISIBLE);
            row.addView(empty);
        }
    }
}