package com.maohub.ui.widget;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.afollestad.materialdialogs.MaterialDialog;
import com.maohub.R;
import com.maohub.mvp.presenter.ViewerPresenter;

public class PathDialog {

    public interface DirLoader {
        void load(String path, ViewerPresenter.DirsCallback callback);
    }

    public interface OnDone {
        void run(String folder, String name, String message);
    }

    private final Activity activity;
    private final DirLoader loader;
    private final OnDone done;
    private final boolean hasName;
    private final Dialog dialog;
    private final View root;
    private String folder;
    private String browse;

    /** name == null: без имени; message == null: без сообщения; loader == null: без папки */
    public PathDialog(Activity activity, int title, String start, String name, String message,
                      int okText, DirLoader loader, OnDone done) {
        this.activity = activity;
        this.loader = loader;
        this.done = done;
        hasName = name != null;
        folder = start;
        browse = start;

        root = LayoutInflater.from(activity).inflate(R.layout.dialog_path, null);
        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(root);

        ((TextView) root.findViewById(R.id.path_title)).setText(title);
        ((TextView) root.findViewById(R.id.move_save)).setText(okText);
        if (name == null) hide(R.id.name_label, R.id.move_name);
        else ((EditText) root.findViewById(R.id.move_name)).setText(name);
        if (message == null) hide(R.id.message_label, R.id.move_message, R.id.commit_desc);
        else ((EditText) root.findViewById(R.id.move_message)).setText(message);
        if (loader == null) hide(R.id.folder_label, R.id.move_folder);
        showFolder();

        root.findViewById(R.id.move_folder).setOnClickListener(v -> openPicker(browse));
        root.findViewById(R.id.move_cancel).setOnClickListener(v -> dialog.dismiss());
        root.findViewById(R.id.move_save).setOnClickListener(v -> save());
        root.findViewById(R.id.pick_back).setOnClickListener(v -> showForm());
        root.findViewById(R.id.pick_ok).setOnClickListener(v -> {
            folder = browse;
            showForm();
        });
    }

    public PathDialog note(String text) {
        TextView view = root.findViewById(R.id.path_note);
        view.setText(text);
        view.setVisibility(View.VISIBLE);
        return this;
    }

    public void show() {
        dialog.show();
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        window.setGravity(Gravity.BOTTOM);
    }

    private void showFolder() {
        ((TextView) root.findViewById(R.id.move_folder)).setText(folder.isEmpty() ? "/" : folder);
    }

    private void showForm() {
        showFolder();
        root.findViewById(R.id.picker).setVisibility(View.GONE);
        root.findViewById(R.id.form).setVisibility(View.VISIBLE);
    }

    private void openPicker(final String path) {
        browse = path;
        root.findViewById(R.id.form).setVisibility(View.GONE);
        root.findViewById(R.id.picker).setVisibility(View.VISIBLE);
        ((TextView) root.findViewById(R.id.pick_path)).setText("/" + path);
        final LinearLayout list = root.findViewById(R.id.pick_list);
        list.removeAllViews();
        loader.load(path, dirs -> {
            if (!path.equals(browse)) return;
            list.removeAllViews();
            if (!path.isEmpty()) {
                int i = path.lastIndexOf('/');
                addRow(list, "..", R.drawable.ic_folder,
                        v -> openPicker(i < 0 ? "" : path.substring(0, i)));
            }
            for (String name : dirs) {
                addRow(list, name, R.drawable.ic_folder,
                        v -> openPicker(path.isEmpty() ? name : path + "/" + name));
            }
            addRow(list, activity.getString(R.string.move_new_folder), R.drawable.ic_add,
                    v -> askFolderName());
        });
    }

    private void addRow(LinearLayout list, String text, int icon, View.OnClickListener click) {
        View row = LayoutInflater.from(activity).inflate(R.layout.item_move_folder, list, false);
        ((ImageView) row.findViewById(R.id.row_icon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.row_text)).setText(text);
        row.setOnClickListener(click);
        list.addView(row);
    }

    private void askFolderName() {
        new MaterialDialog.Builder(activity)
                .title(R.string.move_new_folder)
                .input("", "", false, (d, input) -> {
                    String name = input.toString().trim().replaceAll("^/+|/+$", "");
                    if (name.isEmpty()) return;
                    folder = browse.isEmpty() ? name : browse + "/" + name;
                    showForm();
                })
                .positiveText(android.R.string.ok)
                .negativeText(android.R.string.cancel)
                .show();
    }

    private void save() {
        EditText nameView = root.findViewById(R.id.move_name);
        String name = nameView.getText().toString().trim();
        if (hasName && (name.isEmpty() || name.contains("/"))) {
            nameView.setError(activity.getString(R.string.new_file_name_hint));
            return;
        }
        String message = ((EditText) root.findViewById(R.id.move_message)).getText().toString().trim();
        String desc = ((EditText) root.findViewById(R.id.commit_desc)).getText().toString().trim();
        if (!message.isEmpty() && !desc.isEmpty()) message += "\n\n" + desc;
        dialog.dismiss();
        done.run(folder, name, message);
    }

    private void hide(int... ids) {
        for (int id : ids) root.findViewById(id).setVisibility(View.GONE);
    }
}
