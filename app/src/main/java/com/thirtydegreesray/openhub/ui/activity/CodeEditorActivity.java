package com.thirtydegreesray.openhub.ui.activity;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import android.view.Menu;
import android.view.MenuItem;

import com.thirtydegreesray.dataautoaccess.annotation.AutoAccess;
import com.thirtydegreesray.openhub.R;
import com.thirtydegreesray.openhub.dao.DaoSession;
import com.thirtydegreesray.openhub.dao.EditDraft;
import com.thirtydegreesray.openhub.inject.component.AppComponent;
import com.thirtydegreesray.openhub.mvp.contract.base.IBaseContract;
import com.thirtydegreesray.openhub.mvp.model.CommitFile;
import com.thirtydegreesray.openhub.ui.activity.base.BaseActivity;
import com.thirtydegreesray.openhub.util.AppUtils;
import com.thirtydegreesray.openhub.util.CodeHighlighter;
import com.thirtydegreesray.openhub.util.LineDiff;
import com.thirtydegreesray.openhub.util.PrefUtils;

import io.github.rosemoe.sora.event.ContentChangeEvent;
import io.github.rosemoe.sora.event.SelectionChangeEvent;
import io.github.rosemoe.sora.widget.CodeEditor;
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme;

import java.util.Date;

import butterknife.BindView;

public class CodeEditorActivity extends BaseActivity<IBaseContract.Presenter>
        implements IBaseContract.View {

    public static Intent createIntent(@NonNull Context context, @StringRes int title,
                                      @Nullable String text, @Nullable EditDraft draftInfo) {
        Intent intent = new Intent(context, CodeEditorActivity.class);
        intent.putExtra("title", title);
        intent.putExtra("text", text);
        if (draftInfo != null) {
            intent.putExtra("draftKey", draftInfo.getKey());
            intent.putExtra("draftOwner", draftInfo.getOwner());
            intent.putExtra("draftRepo", draftInfo.getRepo());
            intent.putExtra("draftBranch", draftInfo.getBranch());
            intent.putExtra("draftPath", draftInfo.getPath());
            intent.putExtra("draftBaseSha", draftInfo.getBaseSha());
        }
        return intent;
    }

    @BindView(R.id.code_edit) CodeEditor codeEdit;
    @BindView(R.id.search_bar) android.view.View searchBar;
    @BindView(R.id.search_input) android.widget.EditText searchInput;
    @BindView(R.id.replace_input) android.widget.EditText replaceInput;
    @BindView(R.id.search_case) android.widget.CheckBox searchCase;
    @BindView(R.id.symbol_bar) android.widget.LinearLayout symbolBar;
    @BindView(R.id.symbol_container) android.view.View symbolContainer;
    @BindView(R.id.symbol_divider) android.view.View symbolDivider;
    @BindView(R.id.file_info_bar) android.view.View fileInfoBar;
    @BindView(R.id.file_name) android.widget.TextView fileNameView;
    @BindView(R.id.cursor_info) android.widget.TextView cursorInfoView;

    @AutoAccess String text;
    @AutoAccess @StringRes int title;
    @AutoAccess String draftKey;
    @AutoAccess String draftOwner;
    @AutoAccess String draftRepo;
    @AutoAccess String draftBranch;
    @AutoAccess String draftPath;
    @AutoAccess String draftBaseSha;

    private DaoSession daoSession;
    private String initialText = "";
    private MenuItem undoItem;
    private MenuItem redoItem;

    @Override
    protected void setupActivityComponent(AppComponent appComponent) {
        daoSession = appComponent.getDaoSession();
    }

    @Override
    protected int getContentView() {
        return R.layout.activity_code_editor;
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarBackEnable();
        setToolbarTitle("");
        initialText = text == null ? "" : text;
        codeEdit.setText(initialText);
        codeEdit.setTextSize(PrefUtils.getCodeFontSize());
        codeEdit.setWordwrap(PrefUtils.isCodeWrap());
        codeEdit.setLineNumberEnabled(PrefUtils.isCodeLineNumbers());
        codeEdit.setPinLineNumber(PrefUtils.isCodeLineNumbersPin());
        CodeHighlighter.apply(codeEdit, draftPath, AppUtils.isNightMode());

        searchInput.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(android.text.Editable s) { runSearch(); }
        });
        searchCase.setOnCheckedChangeListener((b, checked) -> runSearch());
        findViewById(R.id.search_next).setOnClickListener(v -> codeEdit.getSearcher().gotoNext());
        findViewById(R.id.search_prev).setOnClickListener(v -> codeEdit.getSearcher().gotoPrevious());
        findViewById(R.id.replace_one).setOnClickListener(v ->
                codeEdit.getSearcher().replaceCurrentMatch(replaceInput.getText().toString()));
        findViewById(R.id.replace_all).setOnClickListener(v ->
                codeEdit.getSearcher().replaceAll(replaceInput.getText().toString()));
        buildSymbolBar();

        String path = draftPath == null ? "" : draftPath;
        fileNameView.setText(path.substring(path.lastIndexOf('/') + 1));
        codeEdit.subscribeEvent(SelectionChangeEvent.class, (e, u) -> codeEdit.post(this::updateCursorInfo));
        codeEdit.subscribeEvent(ContentChangeEvent.class, (e, u) -> codeEdit.post(() -> {
            updateCursorInfo();
            updateUndoRedo();
        }));
        updateCursorInfo();
    }

    private void updateCursorInfo() {
        io.github.rosemoe.sora.text.Cursor c = codeEdit.getCursor();
        cursorInfoView.setText((c.getLeftLine() + 1) + ":" + (c.getLeftColumn() + 1)
                + " / " + codeEdit.getLineCount());
    }

    private void updateUndoRedo() {
        setItemEnabled(undoItem, codeEdit.canUndo());
        setItemEnabled(redoItem, codeEdit.canRedo());
    }

    private void setItemEnabled(MenuItem item, boolean enabled) {
        if (item == null) return;
        item.setEnabled(enabled);
        if (item.getIcon() != null) item.getIcon().mutate().setAlpha(enabled ? 255 : 90);
    }

    private void buildSymbolBar() {
        EditorColorScheme scheme = codeEdit.getColorScheme();
        int bg = scheme.getColor(EditorColorScheme.WHOLE_BACKGROUND);
        int fg = scheme.getColor(EditorColorScheme.TEXT_NORMAL);
        symbolContainer.setBackgroundColor(bg);
        symbolDivider.setBackgroundColor(scheme.getColor(EditorColorScheme.LINE_DIVIDER));
        fileInfoBar.setBackgroundColor(bg);
        fileNameView.setTextColor(fg);
        cursorInfoView.setTextColor(fg);
        symbolBar.removeAllViews();
        String saved = PrefUtils.getCodeSymbols().trim();
        if (saved.isEmpty()) saved = PrefUtils.CODE_SYMBOLS_DEFAULT;
        for (String s : saved.split("\\s+")) {
            android.widget.Button b = new android.widget.Button(this, null, android.R.attr.borderlessButtonStyle);
            b.setText(s);
            b.setAllCaps(false);
            b.setTextColor(fg);
            b.setMinWidth(0);
            b.setMinimumWidth(0);
            b.setOnClickListener(v -> {
                boolean tab = "Tab".equals(s);
                codeEdit.insertText(tab ? "\t" : s, tab ? 1 : s.length());
            });
            symbolBar.addView(b);
        }
    }

    private void showSymbolsDialog() {
        new com.afollestad.materialdialogs.MaterialDialog.Builder(this)
                .title("Symbols")
                .content("Через пробел. Tab = табуляция.")
                .input("", PrefUtils.getCodeSymbols(), false, (dialog, input) -> {
                    PrefUtils.set(PrefUtils.CODE_SYMBOLS, input.toString().trim());
                    buildSymbolBar();
                })
                .positiveText(android.R.string.ok)
                .negativeText(android.R.string.cancel)
                .neutralText("Reset")
                .onNeutral((dialog, which) -> {
                    PrefUtils.set(PrefUtils.CODE_SYMBOLS, PrefUtils.CODE_SYMBOLS_DEFAULT);
                    buildSymbolBar();
                })
                .show();
    }

    private void runSearch() {
        String q = searchInput.getText().toString();
        if (q.isEmpty()) {
            codeEdit.getSearcher().stopSearch();
        } else {
            codeEdit.getSearcher().search(q,
                    new io.github.rosemoe.sora.widget.EditorSearcher.SearchOptions(!searchCase.isChecked(), false));
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_code_editor, menu);
        undoItem = menu.findItem(R.id.action_undo);
        redoItem = menu.findItem(R.id.action_redo);
        updateUndoRedo();
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_commit) {
            Intent data = new Intent();
            data.putExtra("text", codeEdit.getText().toString());
            setResult(RESULT_OK, data);
            finish();
            return true;
        }
        if (item.getItemId() == R.id.action_changes) {
            String patch = LineDiff.unified(initialText, codeEdit.getText().toString());
            if (patch.isEmpty()) {
                showInfoToast(getString(R.string.no_changes));
            } else {
                CommitFile file = new CommitFile();
                file.setFileName(draftPath != null ? draftPath : getString(R.string.changes));
                file.setPatch(patch);
                ViewerActivity.showForDiff(getActivity(), file);
            }
            return true;
        }
        if (item.getItemId() == R.id.action_search) {
            boolean show = searchBar.getVisibility() != android.view.View.VISIBLE;
            searchBar.setVisibility(show ? android.view.View.VISIBLE : android.view.View.GONE);
            if (show) {
                searchInput.requestFocus();
            } else {
                codeEdit.getSearcher().stopSearch();
            }
            return true;
        }
        if (item.getItemId() == R.id.action_undo) {
            if (codeEdit.canUndo()) codeEdit.undo();
            return true;
        }
        if (item.getItemId() == R.id.action_redo) {
            if (codeEdit.canRedo()) codeEdit.redo();
            return true;
        }
        if (item.getItemId() == R.id.action_symbols) {
            showSymbolsDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private boolean saveDraftIfChanged() {
        if (draftKey == null) return false;
        String now = codeEdit.getText().toString();
        if (now.equals(initialText)) return false;
        daoSession.getEditDraftDao().insertOrReplace(new EditDraft(draftKey, draftOwner,
                draftRepo, draftBranch, draftPath, draftBaseSha, now, new Date()));
        return true;
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveDraftIfChanged();
    }

    @Override
    public void onBackPressed() {
        if (saveDraftIfChanged()) {
            showSuccessToast(getString(R.string.draft_saved));
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        codeEdit.release();
        super.onDestroy();
    }
}