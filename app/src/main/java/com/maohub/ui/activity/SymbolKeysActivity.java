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
        View form = getLayoutInflater().inflate(R.layout.dialog_symbol_key, null);
    
        EditText name = form.findViewById(R.id.name);
        EditText text = form.findViewById(R.id.text);
        EditText longText = form.findViewById(R.id.long_text);
        name.setText(key == null ? "" : key.name);
        text.setText(key == null ? "" : key.text);
        longText.setText(key == null ? "" : key.longText);
    
        Spinner action = form.findViewById(R.id.action);
        Spinner longAction = form.findViewById(R.id.long_action);
        setupSpinner(action, key == null ? "insert" : key.action,
                form.findViewById(R.id.text_box), form.findViewById(R.id.text_chips));
        setupSpinner(longAction, key == null ? null : key.longAction,
                form.findViewById(R.id.long_box), form.findViewById(R.id.long_chips));
        setupChips(form.findViewById(R.id.text_chips), text);
        setupChips(form.findViewById(R.id.long_chips), longText);
    
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle(key == null ? R.string.ce_symbol_add : R.string.ce_symbol_edit)
                .setView(form)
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
        AlertDialog shown = dialog.create();
        android.view.Window window = shown.getWindow();
        window.setWindowAnimations(R.style.SymbolSheetAnimation);
        window.setGravity(android.view.Gravity.BOTTOM);
        shown.show();
        window.setBackgroundDrawableResource(R.drawable.bg_symbol_sheet);
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        View decor = window.getDecorView();
        decor.setVisibility(View.INVISIBLE);
        decor.post(() -> {
            decor.setTranslationY(decor.getHeight());
            decor.setVisibility(View.VISIBLE);
            decor.animate().translationY(0).setDuration(220).start();
        });
        for (int id : new int[]{AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL}) {
            shown.getButton(id).setTextColor(color(androidx.appcompat.R.attr.colorAccent));
        }
    }
    
    private void setupSpinner(Spinner spinner, String value, View box, View chips) {
        ArrayAdapter<String> items = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, titles);
        items.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(items);
        spinner.setSelection(indexOf(value));
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                int visibility = "insert".equals(ACTIONS[position]) ? View.VISIBLE : View.GONE;
                box.setVisibility(visibility);
                chips.setVisibility(visibility);
            }
    
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });
    }
    
    private void setupChips(ViewGroup row, EditText target) {
        for (int i = 0; i < row.getChildCount(); i++) {
            TextView chip = (TextView) row.getChildAt(i);
            chip.setOnClickListener(v -> {
                int a = Math.max(target.getSelectionStart(), 0);
                int b = Math.max(target.getSelectionEnd(), 0);
                target.getText().replace(Math.min(a, b), Math.max(a, b), chip.getText());
            });
        }
    }

    private void changed() {
        SymbolKey.save(keys);
        refreshPreview();
        adapter.notifyDataSetChanged();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
    
    private int color(int attr) {
        TypedValue v = new TypedValue();
        getTheme().resolveAttribute(attr, v, true);
        return v.resourceId != 0 ? androidx.core.content.ContextCompat.getColor(this, v.resourceId) : v.data;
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
