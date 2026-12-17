package com.maohub.ui.fragment;

import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;

import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.HomeTiles;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TileEditFragment extends BaseFragment<IBaseContract.Presenter> {

    private RecyclerView list;
    private RadioGroup mode;
    private ChipGroup add;
    private List<String> tiles;
    private ItemTouchHelper helper;

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_tile_edit;
    }

    @Override
    protected void setupFragmentComponent(AppComponent appComponent) {
    }

    @Override
    protected void onBindViews(View root) {
        super.onBindViews(root);
        list = root.findViewById(R.id.tile_list);
        mode = root.findViewById(R.id.tile_mode);
        add = root.findViewById(R.id.tile_add);
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        tiles = HomeTiles.getAll();
        mode.check(HomeTiles.isGrid() ? R.id.tile_grid : R.id.tile_linear);
        list.setLayoutManager(new LinearLayoutManager(getActivity()));
        TileAdapter adapter = new TileAdapter();
        list.setAdapter(adapter);
        add.setOnClickListener(v -> showAdd(adapter));

        helper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
            @Override
            public boolean onMove(RecyclerView rv, RecyclerView.ViewHolder from,
                                  RecyclerView.ViewHolder to) {
                int a = from.getBindingAdapterPosition();
                int b = to.getBindingAdapterPosition();
                Collections.swap(tiles, a, b);
                adapter.notifyItemMoved(a, b);
                return true;
            }

            @Override
            public void onSwiped(RecyclerView.ViewHolder holder, int direction) {
            }

            @Override
            public boolean isLongPressDragEnabled() {
                return false;
            }
        });
        helper.attachToRecyclerView(list);
    }

    private void showAdd(TileAdapter adapter) {
        List<String> rest = new ArrayList<>(HomeTiles.ALL);
        rest.removeAll(tiles);
        if (rest.isEmpty()) return;
        String[] names = new String[rest.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = getString(HomeTiles.title(rest.get(i)));
        }
        new AlertDialog.Builder(getActivity())
                .setTitle(R.string.home_tiles_add)
                .setItems(names, (dialog, which) -> {
                    tiles.add(rest.get(which));
                    adapter.notifyItemInserted(tiles.size() - 1);
                })
                .show();
    }

    public void save() {
        HomeTiles.save(tiles, mode.getCheckedRadioButtonId() == R.id.tile_grid);
    }

    private class TileAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
            View row = getLayoutInflater().inflate(R.layout.item_tile_edit, parent, false);
            RecyclerView.ViewHolder holder = new RecyclerView.ViewHolder(row) {};
            row.findViewById(R.id.drag_handle).setOnTouchListener((v, e) -> {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) helper.startDrag(holder);
                return false;
            });
            row.findViewById(R.id.tile_remove).setOnClickListener(v -> {
                int position = holder.getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION) return;
                // без плиток не открыть настройку долгим нажатием
                if (tiles.size() == 1) {
                    Toast.makeText(getActivity(), R.string.home_tiles_last, Toast.LENGTH_SHORT).show();
                    return;
                }
                tiles.remove(position);
                notifyItemRemoved(position);
            });
            return holder;
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            String id = tiles.get(position);
            ((ImageView) holder.itemView.findViewById(R.id.tile_icon)).setImageResource(HomeTiles.icon(id));
            ((TextView) holder.itemView.findViewById(R.id.tile_title)).setText(HomeTiles.title(id));
        }

        @Override
        public int getItemCount() {
            return tiles.size();
        }
    }
}
