package com.maohub.ui.activity;

import android.os.Bundle;
import android.util.TypedValue;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.maohub.R;
import com.maohub.mvp.model.SymbolKey;
import com.maohub.util.PrefUtils;
import com.maohub.util.ThemeHelper;

import io.github.rosemoe.sora.widget.SymbolInputView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

public class SymbolKeysActivity extends AppCompatActivity {

    private static final String[] ACTIONS = {null, "insert", "indent", "unindent", "undo", "redo",
            "copy", "cut", "paste", "selectAll", "selectWord", "duplicateLine"};
    private static final int[] TITLE_IDS = {R.string.ce_symbol_none,
            R.string.ce_symbol_insert,
            R.string.ce_symbol_indent,
            R.string.ce_symbol_unindent,
            R.string.ce_undo,
            R.string.ce_redo,
            R.string.ce_symbol_copy,
            R.string.ce_symbol_cut,
            R.string.ce_symbol_paste,
            R.string.ce_symbol_select_all,
            R.string.ce_symbol_select_word,
            R.string.ce_symbol_duplicate};
    private final String[] titles = new String[TITLE_IDS.length];

    private ArrayList<SymbolKey> keys;
    private RecyclerView.Adapter<RecyclerView.ViewHolder> adapter;
    private ItemTouchHelper touchHelper;
    private SymbolInputView preview;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(ThemeHelper.getTheme(PrefUtils.getTheme(), PrefUtils.getAccentColor()));
        super.onCreate(savedInstanceState);
        keys = SymbolKey.load();
        for (int i = 0; i < titles.length; i++) titles[i] = getString(TITLE_IDS[i]);

        Toolbar toolbar = new Toolbar(this);
        TypedValue color = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.colorPrimary, color, true);
        toolbar.setBackgroundColor(color.data);
        toolbar.setTitle(R.string.ce_symbol_panel);
        TypedValue back = new TypedValue();
        getTheme().resolveAttribute(androidx.appcompat.R.attr.homeAsUpIndicator, back, true);
        toolbar.setNavigationIcon(back.resourceId);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.getMenu().add(R.string.ce_symbol_add)
                .setIcon(R.drawable.ic_add)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        toolbar.setOnMenuItemClickListener(item -> {
            edit(-1);
            return true;
        });

        adapter = new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                View view = getLayoutInflater().inflate(R.layout.item_symbol_key, parent, false);
                RecyclerView.ViewHolder holder = new RecyclerView.ViewHolder(view) {};
                view.setOnClickListener(v -> edit(holder.getBindingAdapterPosition()));
                holder.itemView.findViewById(R.id.drag_handle).setOnTouchListener((v, event) -> {
                    if (event.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                        touchHelper.startDrag(holder);
                    }
                    return false;
                });
                return holder;
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                SymbolKey key = keys.get(position);
                ((TextView) holder.itemView.findViewById(R.id.key_name)).setText(key.name);
                ((TextView) holder.itemView.findViewById(R.id.key_action))
                        .setText(titles[indexOf(key.action)]);
                TextView longView = holder.itemView.findViewById(R.id.key_long);
                longView.setVisibility(key.longAction == null ? View.GONE : View.VISIBLE);
                if (key.longAction != null) {
                    longView.setText(getString(R.string.ce_symbol_long_click) + ": " + titles[indexOf(key.longAction)]);
                }
            }

            @Override
            public int getItemCount() {
                return keys.size();
            }
        };

        RecyclerView list = new RecyclerView(this);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        touchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
            @Override
            public boolean onMove(@NonNull RecyclerView view, @NonNull RecyclerView.ViewHolder from,
                                  @NonNull RecyclerView.ViewHolder to) {
                int a = from.getBindingAdapterPosition();
                int b = to.getBindingAdapterPosition();
                Collections.swap(keys, a, b);
                adapter.notifyItemMoved(a, b);
                refreshPreview();
                SymbolKey.save(keys);
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder holder, int direction) {
            }
        });
        touchHelper.attachToRecyclerView(list);
        list.setPadding(dp(8), dp(8), dp(8), dp(8));
        list.setClipToPadding(false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.addView(toolbar);
        preview = new SymbolInputView(this);
        TypedValue card = new TypedValue();
        getTheme().resolveAttribute(R.attr.card_background, card, true);
        android.widget.HorizontalScrollView strip = new android.widget.HorizontalScrollView(this);
        strip.setBackgroundColor(card.data);
        preview.setBackgroundColor(card.data);
        strip.addView(preview, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));
        root.addView(strip);
        refreshPreview();
        root.addView(list);
        setContentView(root);
    }

    private static int indexOf(String action) {
        return Math.max(Arrays.asList(ACTIONS).indexOf(action), 0);
    }

    private void edit(int position) {
        SymbolKey key = position < 0 ? null : keys.get(position);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(12), dp(8), dp(12), 0);

        EditText name = field(form, R.string.ce_symbol_name, key == null ? "" : key.name);
        Spinner action = spinner(form, R.string.ce_symbol_click, key == null ? "insert" : key.action);
        EditText text = field(form, R.string.ce_symbol_text, key == null ? "" : key.text);
        Spinner longAction = spinner(form, R.string.ce_symbol_long_click, key == null ? null : key.longAction);
        EditText longText = field(form, R.string.ce_symbol_text, key == null ? "" : key.longText);
        TextView help = new TextView(this);
        help.setText(R.string.ce_symbol_help);
        help.setPadding(dp(16), dp(8), dp(16), 0);
        form.addView(help);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle(key == null ? R.string.ce_symbol_add : R.string.ce_symbol_edit)
                .setView(scroll)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    if (name.length() == 0) return;
                    SymbolKey result = new SymbolKey(name.getText().toString(),
                            ACTIONS[action.getSelectedItemPosition()], text.getText().toString());
                    result.longAction = ACTIONS[longAction.getSelectedItemPosition()];
                    result.longText = longText.getText().toString();
                    if (position < 0) keys.add(result);
                    else keys.set(position, result);
                    changed();
                });
        if (key != null) {
            dialog.setNeutralButton(R.string.ce_symbol_delete, (d, w) -> {
                keys.remove(position);
                changed();
            });
        }
        android.view.Window window = dialog.show().getWindow();
        TypedValue background = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.windowBackground, background, true);
        android.graphics.drawable.GradientDrawable sheet = new android.graphics.drawable.GradientDrawable();
        sheet.setColor(background.data);
        float corner = dp(20);
        sheet.setCornerRadii(new float[]{corner, corner, corner, corner, 0, 0, 0, 0});
        window.setBackgroundDrawable(sheet);
        window.setGravity(android.view.Gravity.BOTTOM);
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private void changed() {
        SymbolKey.save(keys);
        refreshPreview();
        adapter.notifyDataSetChanged();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout card(LinearLayout form, int label) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_home_card);
        card.setPadding(dp(12), dp(8), dp(12), dp(4));
        TextView title = new TextView(this);
        title.setText(label);
        title.setTextSize(12);
        card.addView(title);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, dp(4), 0, dp(4));
        form.addView(card, params);
        return card;
    }

    private EditText field(LinearLayout form, int label, String value) {
        EditText view = new EditText(this);
        view.setText(value);
        card(form, label).addView(view);
        return view;
    }

    private Spinner spinner(LinearLayout form, int label, String value) {
        Spinner view = new Spinner(this);
        TypedValue bg = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.windowBackground, bg, true);
        view.setPopupBackgroundDrawable(new android.graphics.drawable.ColorDrawable(bg.data));
        view.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, titles));
        view.setSelection(indexOf(value));
        card(form, label).addView(view);
        return view;
    }
    
    private void refreshPreview() {
        String[] names = new String[keys.size()];
        for (int i = 0; i < names.length; i++) names[i] = keys.get(i).name;
        preview.removeSymbols();
        preview.addSymbols(names, names);
        for (int i = 0; i < names.length; i++) {
            final int position = i;
            preview.getChildAt(i).setOnClickListener(v -> edit(position));
        }
        TypedValue text = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.textColorPrimary, text, true);
        preview.setTextColor(androidx.core.content.ContextCompat.getColor(this, text.resourceId));
    }
}
