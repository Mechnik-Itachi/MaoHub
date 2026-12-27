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
import android.widget.TextView;

import com.maohub.R;

public class CommitDialog {

    public interface OnMessage {
        void run(String message);
    }

    private final Dialog dialog;
    private final View root;
    private final String defaultMessage;

    public CommitDialog(Activity activity, int title, String note, String defaultMessage,
                        int okText, OnMessage onOk) {
        this.defaultMessage = defaultMessage;
        root = LayoutInflater.from(activity).inflate(R.layout.dialog_commit, null);
        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(root);

        ((TextView) root.findViewById(R.id.commit_title)).setText(title);
        TextView noteView = root.findViewById(R.id.commit_note);
        noteView.setText(note);
        noteView.setVisibility(note == null ? View.GONE : View.VISIBLE);
        ((EditText) root.findViewById(R.id.commit_input)).setText(defaultMessage);

        TextView ok = root.findViewById(R.id.commit_ok);
        ok.setText(okText);
        ok.setOnClickListener(v -> finish(onOk));
        root.findViewById(R.id.commit_cancel).setOnClickListener(v -> dialog.dismiss());
    }

    public CommitDialog danger() {
        root.findViewById(R.id.commit_ok).setBackgroundResource(R.drawable.bg_dialog_danger);
        return this;
    }

    public CommitDialog extra(int text, OnMessage onExtra) {
        TextView extra = root.findViewById(R.id.commit_extra);
        extra.setText(text);
        extra.setVisibility(View.VISIBLE);
        extra.setOnClickListener(v -> finish(onExtra));
        return this;
    }

    public void show() {
        dialog.show();
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        window.setGravity(Gravity.BOTTOM);
    }

    private void finish(OnMessage action) {
        String message = ((EditText) root.findViewById(R.id.commit_input)).getText().toString().trim();
        if (message.isEmpty()) message = defaultMessage;
        String desc = ((EditText) root.findViewById(R.id.commit_desc)).getText().toString().trim();
        if (!desc.isEmpty()) message += "\n\n" + desc;
        dialog.dismiss();
        action.run(message);
    }
}
