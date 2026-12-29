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
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.view.ViewCompat;

import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.BottomBar;
import com.maohub.util.HomeTiles;
import com.maohub.util.TileGrid;

import java.util.ArrayList;
import java.util.List;

public class TileEditFragment extends BaseFragment<IBaseContract.Presenter> {

    private LinearLayout bar;
    private LinearLayout list;
    private RadioGroup mode;
    private View add;
    private List<String> tiles;
    private List<String> barIds;
    private SwitchCompat avatar;
    private SwitchCompat history;
    private SwitchCompat pinned;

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
        avatar = root.findViewById(R.id.tile_avatar);
        history = root.findViewById(R.id.tile_history);
        pinned = root.findViewById(R.id.tile_pinned);
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        tiles = HomeTiles.getAll();
        barIds = HomeTiles.getBar();
        avatar.setChecked(HomeTiles.isAvatar());
        history.setChecked(HomeTiles.isHistoryShown());
        pinned.setChecked(HomeTiles.isPinnedShown());
        int columns = HomeTiles.getColumns();
        mode.check(columns == 1 ? R.id.tile_col1 : columns == 5 ? R.id.tile_col5 : R.id.tile_col2);
        mode.setOnCheckedChangeListener((group, id) -> render());
        avatar.setOnCheckedChangeListener((b, on) -> render());
        history.setOnCheckedChangeListener((b, on) -> {
            if (on) tiles.remove("history");
            render();
        });
        pinned.setOnCheckedChangeListener((b, on) -> {
            if (on) tiles.remove("pinned");
            render();
        });
        add.setOnClickListener(v -> showPicker());
        render();
    }
    
    private int columns() {
        int id = mode.getCheckedRadioButtonId();
        return id == R.id.tile_col1 ? 1 : id == R.id.tile_col5 ? 5 : 2;
    }
    
    private void render() {
        TileGrid.fill(getLayoutInflater(), bar, barIds, 5, (tile, id) -> {
            bindDrag(tile, id);
            if ("profile".equals(id) && avatar.isChecked()) {
                ImageView icon = tile.findViewById(R.id.tile_icon);
                androidx.core.widget.ImageViewCompat.setImageTintList(icon, null);
                com.maohub.common.GlideApp.with(this)
                        .load(com.maohub.AppData.INSTANCE.getLoggedUser().getAvatarUrl())
                        .onlyRetrieveFromCache(!com.maohub.util.PrefUtils.isLoadImageEnable())
                        .placeholder(R.drawable.ic_menu_person)
                        .circleCrop()
                        .into(icon);
            }
        });
        TileGrid.fill(getLayoutInflater(), list, tiles, columns(), this::bindDrag);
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
            if (!HomeTiles.canBeBar(inTiles)) {
                Toast.makeText(getActivity(), R.string.home_tiles_only, Toast.LENGTH_SHORT).show();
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
            if (HomeTiles.canBeTile(id) && !barIds.contains(id)
                    && !("history".equals(id) && history.isChecked())
                    && !("pinned".equals(id) && pinned.isChecked())) free.add(id);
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
        HomeTiles.save(tiles, columns(), barIds,
                avatar.isChecked(), history.isChecked(), pinned.isChecked());
    }
    
    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() != R.id.action_save) return false;
        save();
        requireParentFragment().getParentFragmentManager().popBackStack();
        return true;
    }
}
