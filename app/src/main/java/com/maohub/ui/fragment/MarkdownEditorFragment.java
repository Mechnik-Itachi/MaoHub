package com.maohub.ui.fragment;

import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import android.text.Editable;
import android.view.Gravity;
import android.view.Menu;
import android.view.View;
import android.widget.EditText;

import com.thirtydegreesray.dataautoaccess.annotation.AutoAccess;
import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.ui.activity.MarkdownEditorCallback;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.ui.widget.ToastAbleImageButton;
import com.maohub.util.BundleHelper;
import com.maohub.util.StringUtils;

import java.util.ArrayList;


/**
 * Created by ThirtyDegreesRay on 2017/9/29 11:52:17
 */

public class MarkdownEditorFragment extends BaseFragment
        implements MarkdownEditorCallback {

    public static MarkdownEditorFragment create(@Nullable String text, ArrayList<String> mentionUsers) {
        MarkdownEditorFragment fragment = new MarkdownEditorFragment();
        fragment.setArguments(BundleHelper.builder().put("text", text).put("mentionUsers", mentionUsers).build());
        return fragment;
    }

    EditText markdownEdit;
    ToastAbleImageButton addMention;
    @AutoAccess boolean isTextChanged = false;
    @AutoAccess String text;
    @AutoAccess ArrayList<String> mentionUsers;

    private PopupMenu popupMenu;

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_markdown_editor;
    }

    @Override
    protected void setupFragmentComponent(AppComponent appComponent) {

    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        if (!StringUtils.isBlank(text)) {
            isTextChanged = true;
            markdownEdit.setText(text);
            markdownEdit.setSelection(text.length());
        }
    }

    public void onTextChanged(CharSequence s, int start, int before, int count) {
        isTextChanged = true;
    }
    public void afterTextChanged(Editable s){
        int cursorIndex = markdownEdit.getSelectionStart();
        String curContent = markdownEdit.getText().toString();
        String preStr = curContent.substring(0, cursorIndex);
        if(preStr.endsWith("@")){
            showMentionView();
        }else{
            if(popupMenu != null) popupMenu.dismiss();
        }
    }

    @Override
    public String getText() {
        return markdownEdit == null ? null : markdownEdit.getText().toString();
    }

    @Override
    public boolean isTextChanged() {
        isTextChanged = !isTextChanged;
        return !isTextChanged;
    }

    public void onViewClicked(View view) {
        switch (view.getId()) {
            case R.id.add_large_head:
                addKeyWord("#");
                break;
            case R.id.add_medium_head:
                addKeyWord("##");
                break;
            case R.id.add_small_head:
                addKeyWord("###");
                break;
            case R.id.add_bold:
                addKeyWord("****", 2);
                break;
            case R.id.add_italic:
                addKeyWord("__", 1);
                break;
            case R.id.add_quote:
                addKeyWord(">");
                break;
            case R.id.insert_code:
                addKeyWord("``", 1);
                break;
            case R.id.add_link:
                addKeyWord("[](url)", 1);
                break;
            case R.id.add_bulleted_list:
                addKeyWord("-");
                break;
            case R.id.add_mention:
                addKeyWord("@", 1);
                afterTextChanged(markdownEdit.getText());
                break;
        }
    }

    private void addKeyWord(String keyWord){
        addKeyWord(keyWord, -1);
    }

    private void addKeyWord(String keyWord, int cursorPosition){
        addKeyWord(keyWord, cursorPosition, true);
    }

    private void addKeyWord(String keyWord, int cursorPosition, boolean preBlankEnable){
        int cursorIndex = markdownEdit.getSelectionStart();
        String curContent = markdownEdit.getText().toString();
        String preStr = curContent.substring(0, cursorIndex);
        String sufStr = curContent.substring(cursorIndex);
        boolean needPreBlank = preBlankEnable
                &&!StringUtils.isBlank(preStr)
                && preStr.charAt(preStr.length() - 1) != ' '
                && preStr.charAt(preStr.length() - 1) != '\n';
        String newStr = preStr;
        if(needPreBlank) {
            newStr = newStr.concat(" ");
        }
        newStr = newStr.concat(keyWord).concat(" ").concat(sufStr);
        int newCursorIndex = cursorIndex + (needPreBlank ? 1 : 0)
                + (cursorPosition == -1 ? keyWord.length() + 1 : cursorPosition);
        markdownEdit.setText(newStr);
        markdownEdit.setSelection(newCursorIndex);
    }

    private void showMentionView(){
        if(mentionUsers != null && mentionUsers.size() > 0){
            if(popupMenu == null){
                popupMenu = new PopupMenu(getActivity(), addMention, Gravity.BOTTOM,
                        R.attr.popup_menu_theme, 0);
                Menu menu = popupMenu.getMenu();
                for(String loginId : mentionUsers){
                    menu.add("@" + loginId);
                }
                popupMenu.setOnMenuItemClickListener(item -> {
                    String loginId = item.getTitle().toString().substring(1);
                    addKeyWord(loginId, -1, false);
                    return false;
                });
            }
            popupMenu.show();
        }
    }


    @Override
    protected void onBindViews(android.view.View root) {
        super.onBindViews(root);
        markdownEdit = root.findViewById(R.id.markdown_edit);
        addMention = root.findViewById(R.id.add_mention);
        android.view.View click1 = root.findViewById(R.id.add_large_head);
        if (click1 != null) click1.setOnClickListener(clicked -> onViewClicked(clicked));
        android.view.View click2 = root.findViewById(R.id.add_medium_head);
        if (click2 != null) click2.setOnClickListener(clicked -> onViewClicked(clicked));
        android.view.View click3 = root.findViewById(R.id.add_small_head);
        if (click3 != null) click3.setOnClickListener(clicked -> onViewClicked(clicked));
        android.view.View click4 = root.findViewById(R.id.add_bold);
        if (click4 != null) click4.setOnClickListener(clicked -> onViewClicked(clicked));
        android.view.View click5 = root.findViewById(R.id.add_italic);
        if (click5 != null) click5.setOnClickListener(clicked -> onViewClicked(clicked));
        android.view.View click6 = root.findViewById(R.id.add_quote);
        if (click6 != null) click6.setOnClickListener(clicked -> onViewClicked(clicked));
        android.view.View click7 = root.findViewById(R.id.insert_code);
        if (click7 != null) click7.setOnClickListener(clicked -> onViewClicked(clicked));
        android.view.View click8 = root.findViewById(R.id.add_link);
        if (click8 != null) click8.setOnClickListener(clicked -> onViewClicked(clicked));
        android.view.View click9 = root.findViewById(R.id.add_bulleted_list);
        if (click9 != null) click9.setOnClickListener(clicked -> onViewClicked(clicked));
        android.view.View click10 = root.findViewById(R.id.add_mention);
        if (click10 != null) click10.setOnClickListener(clicked -> onViewClicked(clicked));
        markdownEdit.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                MarkdownEditorFragment.this.onTextChanged(s, start, before, count);
            }
            @Override public void afterTextChanged(android.text.Editable s) {
                MarkdownEditorFragment.this.afterTextChanged(s);
            }
        });
    }
}
