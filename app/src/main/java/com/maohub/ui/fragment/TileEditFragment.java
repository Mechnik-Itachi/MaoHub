package com.maohub.ui.fragment;

import android.os.Bundle;
import android.view.DragEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;

import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.BottomBar;
import com.maohub.util.HomeTiles;

import java.util.ArrayList;
import java.util.List;

public class TileEditFragment extends BaseFragment<IBaseContract.Presenter> {

    private LinearLayout bar;
    private LinearLayout list;
    private RadioGroup mode;
    private View add;
    private List<String> tiles;
    private List<String> barIds;
    private boolean avatar;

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
        bar = root.findViewById(R.id.tile_bar);
        list = root.findViewById(R.id.tile_list);
        mode = root.findViewById(R.id.tile_mode);
        add = root.findViewById(R.id.tile_add);
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        tiles = HomeTiles.getAll();
        barIds = HomeTiles.getBar();
        avatar = HomeTiles.isAvatar();
        mode.check(HomeTiles.isGrid() ? R.id.tile_grid : R.id.tile_linear);
        mode.setOnCheckedChangeListener((group, id) -> render());
        add.setOnClickListener(v -> showPicker());
        render();
    }

    private void render() {
        BottomBar.fill(bar, barIds, avatar, barIds.indexOf("home"));
        for (int i = 0; i < barIds.size(); i++) {
            View item = bar.getChildAt(i);
            bindDrag(item, barIds.get(i));
            if ("profile".equals(barIds.get(i))) {
                item.setOnClickListener(v -> {
                    avatar = !avatar;
                    render();
                });
            }
        }

        list.removeAllViews();
        boolean grid = mode.getCheckedRadioButtonId() == R.id.tile_grid;
        int height = (int) (64 * getResources().getDisplayMetrics().density);
        LinearLayout row = null;
        for (String id : tiles) {
            if (row == null || !grid || row.getChildCount() == 2) {
                row = new LinearLayout(getActivity());
                list.addView(row);
            }
            View tile = getLayoutInflater().inflate(R.layout.item_home_tile, row, false);
            tile.getLayoutParams().height = height;
            ((ImageView) tile.findViewById(R.id.tile_icon)).setImageResource(HomeTiles.icon(id));
            TextView title = tile.findViewById(R.id.tile_title);
            title.setText(HomeTiles.title(id));
            title.setMaxLines(2);
            bindDrag(tile, id);
            row.addView(tile);
        }
        if (grid && row != null && row.getChildCount() == 1) {
            row.addView(new View(getActivity()), new LinearLayout.LayoutParams(0, 0, 1));
        }
    }

    private void bindDrag(View view, String id) {
        view.setOnLongClickListener(v ->
                ViewCompat.startDragAndDrop(v, null, new View.DragShadowBuilder(v), id, 0));
        view.setOnDragListener((v, e) -> {
            if (e.getAction() == DragEvent.ACTION_DROP) move((String) e.getLocalState(), id);
            return true;
        });
    }

    private void move(String from, String to) {
        if (from.equals(to)) return;
        boolean fromBar = barIds.contains(from);
        if (fromBar == barIds.contains(to)) {
            List<String> target = fromBar ? barIds : tiles;
            int position = target.indexOf(to);
            target.remove(from);
            target.add(position, from);
        } else {
            String inBar = fromBar ? from : to;
            String inTiles = fromBar ? to : from;
            if (!HomeTiles.canBeTile(inBar)) {
                Toast.makeText(getActivity(), R.string.home_tiles_pinned, Toast.LENGTH_SHORT).show();
                return;
            }
            barIds.set(barIds.indexOf(inBar), inTiles);
            tiles.set(tiles.indexOf(inTiles), inBar);
        }
        list.post(this::render);
    }

    private void showPicker() {
        List<String> free = new ArrayList<>();
        for (String id : HomeTiles.ALL) {
            if (HomeTiles.canBeTile(id) && !barIds.contains(id)) free.add(id);
        }
        CharSequence[] titles = new CharSequence[free.size()];
        boolean[] checked = new boolean[free.size()];
        for (int i = 0; i < free.size(); i++) {
            titles[i] = getString(HomeTiles.title(free.get(i)));
            checked[i] = tiles.contains(free.get(i));
        }
        new AlertDialog.Builder(getActivity())
                .setMultiChoiceItems(titles, checked, (d, which, on) -> checked[which] = on)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    List<String> result = new ArrayList<>(tiles);
                    for (int i = 0; i < free.size(); i++) {
                        if (!checked[i]) result.remove(free.get(i));
                        else if (!result.contains(free.get(i))) result.add(free.get(i));
                    }
                    if (result.isEmpty()) {
                        Toast.makeText(getActivity(), R.string.home_tiles_last, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    tiles = result;
                    render();
                })
                .show();
    }

    public void save() {
        HomeTiles.save(tiles, mode.getCheckedRadioButtonId() == R.id.tile_grid, barIds, avatar);
    }
}
