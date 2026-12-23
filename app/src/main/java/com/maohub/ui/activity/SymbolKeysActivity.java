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

import com.maohub.mvp.model.SymbolKey;
import com.maohub.util.PrefUtils;
import com.maohub.util.ThemeHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

public class SymbolKeysActivity extends AppCompatActivity {

    private static final String[] ACTIONS = {null, "insert", "indent", "unindent", "undo", "redo",
            "copy", "cut", "paste", "selectAll", "selectWord", "duplicateLine"};
    private static final String[] TITLES = {"Нет", "Вставить текст", "Увеличить отступ",
            "Уменьшить отступ", "Отменить", "Повторить", "Копировать", "Вырезать", "Вставить из буфера",
            "Выделить всё", "Выделить слово", "Дублировать строку"};

    private ArrayList<SymbolKey> keys;
    private RecyclerView.Adapter<RecyclerView.ViewHolder> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(ThemeHelper.getTheme(PrefUtils.getTheme(), PrefUtils.getAccentColor()));
        super.onCreate(savedInstanceState);
        keys = SymbolKey.load();

        Toolbar toolbar = new Toolbar(this);
        TypedValue color = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.colorPrimary, color, true);
        toolbar.setBackgroundColor(color.data);
        toolbar.setTitle("Панель символов");
        TypedValue back = new TypedValue();
        getTheme().resolveAttribute(androidx.appcompat.R.attr.homeAsUpIndicator, back, true);
        toolbar.setNavigationIcon(back.resourceId);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.getMenu().add("Добавить").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        toolbar.setOnMenuItemClickListener(item -> {
            edit(-1);
            return true;
        });

        adapter = new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                View view = getLayoutInflater().inflate(android.R.layout.simple_list_item_2, parent, false);
                RecyclerView.ViewHolder holder = new RecyclerView.ViewHolder(view) {};
                view.setOnClickListener(v -> edit(holder.getBindingAdapterPosition()));
                return holder;
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                SymbolKey key = keys.get(position);
                ((TextView) holder.itemView.findViewById(android.R.id.text1)).setText(key.name);
                ((TextView) holder.itemView.findViewById(android.R.id.text2))
                        .setText(TITLES[indexOf(key.action)]);
            }

            @Override
            public int getItemCount() {
                return keys.size();
            }
        };

        RecyclerView list = new RecyclerView(this);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
            @Override
            public boolean onMove(@NonNull RecyclerView view, @NonNull RecyclerView.ViewHolder from,
                                  @NonNull RecyclerView.ViewHolder to) {
                int a = from.getBindingAdapterPosition();
                int b = to.getBindingAdapterPosition();
                Collections.swap(keys, a, b);
                adapter.notifyItemMoved(a, b);
                SymbolKey.save(keys);
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder holder, int direction) {
            }
        }).attachToRecyclerView(list);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.addView(toolbar);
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
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        form.setPadding(pad, pad, pad, 0);

        EditText name = field(form, "Название", key == null ? "" : key.name);
        Spinner action = spinner(form, "Нажатие", key == null ? "insert" : key.action);
        EditText text = field(form, "Текст", key == null ? "" : key.text);
        Spinner longAction = spinner(form, "Долгое нажатие", key == null ? null : key.longAction);
        EditText longText = field(form, "Текст", key == null ? "" : key.longText);
        TextView help = new TextView(this);
        help.setText("$$ знак $\n$S начало выделения\n$E конец выделения\n$T выделенный текст");
        form.addView(help);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle(key == null ? "Добавить" : "Изменить")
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
            dialog.setNeutralButton("Удалить", (d, w) -> {
                keys.remove(position);
                changed();
            });
        }
        dialog.show();
    }

    private void changed() {
        SymbolKey.save(keys);
        adapter.notifyDataSetChanged();
    }

    private EditText field(LinearLayout form, String hint, String value) {
        EditText view = new EditText(this);
        view.setHint(hint);
        view.setText(value);
        form.addView(view);
        return view;
    }

    private Spinner spinner(LinearLayout form, String label, String value) {
        TextView title = new TextView(this);
        title.setText(label);
        form.addView(title);
        Spinner view = new Spinner(this);
        view.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, TITLES));
        view.setSelection(indexOf(value));
        form.addView(view);
        return view;
    }
}
