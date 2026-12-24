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

public class MoveFileDialog {

    private final Activity activity;
    private final ViewerPresenter presenter;
    private final Dialog dialog;
    private final View root;
    private final String oldPath;
    private String folder;
    private String browse;

    public MoveFileDialog(Activity activity, ViewerPresenter presenter) {
        this.activity = activity;
        this.presenter = presenter;
        oldPath = presenter.getFileModel().getPath();
        int slash = oldPath.lastIndexOf('/');
        folder = slash < 0 ? "" : oldPath.substring(0, slash);
        browse = folder;

        root = LayoutInflater.from(activity).inflate(R.layout.dialog_move_file, null);
        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(root);

        ((EditText) root.findViewById(R.id.move_name)).setText(oldPath.substring(slash + 1));
        ((EditText) root.findViewById(R.id.move_message)).setHint("Move " + oldPath);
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
        presenter.loadDirs(path, dirs -> {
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
        String name = ((EditText) root.findViewById(R.id.move_name)).getText().toString().trim();
        String newPath = folder.isEmpty() ? name : folder + "/" + name;
        if (name.isEmpty() || name.contains("/") || newPath.equals(oldPath)) {
            ((EditText) root.findViewById(R.id.move_name))
                    .setError(activity.getString(R.string.new_file_name_hint));
            return;
        }
        String message = ((EditText) root.findViewById(R.id.move_message)).getText().toString().trim();
        if (message.isEmpty()) message = "Rename " + oldPath + " to " + newPath;
        dialog.dismiss();
        presenter.renameFile(newPath, message);
    }
}
