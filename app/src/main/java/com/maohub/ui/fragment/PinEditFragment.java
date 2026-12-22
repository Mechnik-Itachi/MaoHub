package com.maohub.ui.fragment;

import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.maohub.R;
import com.maohub.common.GlideApp;
import com.maohub.inject.component.AppComponent;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.PinnedRepos;
import com.maohub.util.PrefUtils;

import java.util.Collections;
import java.util.List;

public class PinEditFragment extends BaseFragment<IBaseContract.Presenter> {

    private RecyclerView list;
    private List<String> pins;
    private ItemTouchHelper helper;

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_pin_edit;
    }

    @Override
    protected void setupFragmentComponent(AppComponent appComponent) {
    }

    @Override
    protected void onBindViews(View root) {
        super.onBindViews(root);
        list = root.findViewById(R.id.pin_list);
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        pins = PinnedRepos.getAll();
        list.setLayoutManager(new LinearLayoutManager(getActivity()));
        list.setAdapter(new PinAdapter());

        helper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
            @Override
            public boolean onMove(RecyclerView rv, RecyclerView.ViewHolder from,
                                  RecyclerView.ViewHolder to) {
                int a = from.getBindingAdapterPosition();
                int b = to.getBindingAdapterPosition();
                Collections.swap(pins, a, b);
                rv.getAdapter().notifyItemMoved(a, b);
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

    public void save() {
        PinnedRepos.setOrder(pins);
    }

    private class PinAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
            View row = getLayoutInflater().inflate(R.layout.item_pin_edit, parent, false);
            RecyclerView.ViewHolder holder = new RecyclerView.ViewHolder(row) {};
            row.findViewById(R.id.drag_handle).setOnTouchListener((v, e) -> {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    helper.startDrag(holder);
                }
                return false;
            });
            row.findViewById(R.id.pin_remove).setOnClickListener(v -> {
                int position = holder.getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION) return;
                pins.remove(position);
                notifyItemRemoved(position);
            });
            return holder;
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            String fullName = pins.get(position);
            int slash = fullName.indexOf('/');
            String owner = fullName.substring(0, Math.max(slash, 0));
            ((TextView) holder.itemView.findViewById(R.id.repo_owner)).setText(owner);
            ((TextView) holder.itemView.findViewById(R.id.repo_name))
                    .setText(fullName.substring(slash + 1));
            GlideApp.with(PinEditFragment.this)
                    .load("https://github.com/" + owner + ".png")
                    .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                    .circleCrop()
                    .into((ImageView) holder.itemView.findViewById(R.id.repo_avatar));
                    holder.itemView.findViewById(R.id.pin_remove).setVisibility(editing ? View.VISIBLE : View.GONE);
                    holder.itemView.findViewById(R.id.drag_handle).setVisibility(editing ? View.VISIBLE : View.GONE);
                    int side = editing ? 0 : (int) (12 * getResources().getDisplayMetrics().density);
                    holder.itemView.setPaddingRelative(side, 0, side, 0);
                    holder.itemView.setOnClickListener(editing ? null : v ->
                            com.maohub.ui.activity.RepositoryActivity.show(getActivity(),
                                    owner, fullName.substring(slash + 1)));
                    holder.itemView.setClickable(!editing);
        }

        @Override
        public int getItemCount() {
            return pins.size();
        }
    }
    
    private boolean editing;
    
    public void setEditing(boolean editing) {
        this.editing = editing;
        list.getAdapter().notifyDataSetChanged();
    }
    
    @Override
    public void onResume() {
        super.onResume();
        if (!editing) {
            pins = com.maohub.util.PinnedRepos.getAll();
            list.getAdapter().notifyDataSetChanged();
        }
        android.widget.LinearLayout bar = getView().findViewById(R.id.bottom_bar);
        List<String> ids = com.maohub.util.HomeTiles.getBar();
        com.maohub.util.BottomBar.fill(bar, ids, com.maohub.util.HomeTiles.isAvatar(), -1);
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            bar.getChildAt(i).setOnClickListener(v -> startActivity(new android.content.Intent(
                    getActivity(), com.maohub.ui.activity.MainActivity.class).putExtra("tab", id)));
        }
    }
}