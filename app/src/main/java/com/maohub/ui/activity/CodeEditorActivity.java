package com.maohub.ui.activity;

import com.maohub.databinding.ActivityCodeEditorBinding;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import android.view.Menu;
import android.view.MenuItem;

import com.maohub.util.AutoAccess;
import com.maohub.R;
import com.maohub.dao.DaoSession;
import com.maohub.dao.EditDraft;
import com.maohub.inject.component.AppComponent;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.mvp.model.CommitFile;
import com.maohub.ui.activity.base.BaseActivity;
import com.maohub.util.AppUtils;
import com.maohub.util.CodeHighlighter;
import com.maohub.util.LineDiff;
import com.maohub.util.PrefUtils;

import io.github.rosemoe.sora.event.ContentChangeEvent;
import io.github.rosemoe.sora.event.SelectionChangeEvent;
import io.github.rosemoe.sora.widget.CodeEditor;
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme;

import java.util.Date;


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

    CodeEditor codeEdit;
    io.github.rosemoe.sora.widget.SymbolInputView symbolBar;
    android.view.View symbolContainer;
    android.view.View symbolDivider;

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
    private android.widget.PopupMenu searchMenu;
    private io.github.rosemoe.sora.widget.EditorSearcher.SearchOptions searchOptions =
        new io.github.rosemoe.sora.widget.EditorSearcher.SearchOptions(false, false);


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
        buildSymbolBar();
        codeEdit.getSearcher().setReplaceOptions(
        new io.github.rosemoe.sora.widget.EditorSearcher.ReplaceOptions(true));
        android.widget.EditText searchEditor = findViewById(R.id.search_editor);
        android.widget.EditText replaceEditor = findViewById(R.id.replace_editor);
        searchEditor.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(android.text.Editable s) { commitSearch(); }
        });
        searchMenu = new android.widget.PopupMenu(this, findViewById(R.id.search_options));
        searchMenu.inflate(R.menu.menu_search_options);
        searchMenu.setOnMenuItemClickListener(mi -> {
            mi.setChecked(!mi.isChecked());
            if (mi.isChecked()) {
                if (mi.getItemId() == R.id.search_option_regex)
                    searchMenu.getMenu().findItem(R.id.search_option_whole_word).setChecked(false);
                else if (mi.getItemId() == R.id.search_option_whole_word)
                    searchMenu.getMenu().findItem(R.id.search_option_regex).setChecked(false);
            }
            computeSearchOptions();
            commitSearch();
            return true;
        });
        findViewById(R.id.search_options).setOnClickListener(v -> searchMenu.show());
        findViewById(R.id.btn_goto_prev).setOnClickListener(v -> codeEdit.getSearcher().gotoPrevious());
        findViewById(R.id.btn_goto_next).setOnClickListener(v -> codeEdit.getSearcher().gotoNext());
        findViewById(R.id.btn_replace).setOnClickListener(v ->
                codeEdit.getSearcher().replaceCurrentMatch(replaceEditor.getText().toString()));
        findViewById(R.id.btn_replace_all).setOnClickListener(v ->
                codeEdit.getSearcher().replaceAll(replaceEditor.getText().toString()));
        codeEdit.subscribeEvent(io.github.rosemoe.sora.event.PublishSearchResultEvent.class,
                (e, u) -> codeEdit.post(this::updateSearchInfo));
        computeSearchOptions();
        codeEdit.subscribeEvent(ContentChangeEvent.class, (e, u) -> codeEdit.post(this::updateUndoRedo));
    }

    private void updateUndoRedo() {
        setItemEnabled(undoItem, codeEdit.canUndo());
        setItemEnabled(redoItem, codeEdit.canRedo());
    }

    private void computeSearchOptions() {
        boolean ci = !searchMenu.getMenu().findItem(R.id.search_option_match_case).isChecked();
        int type = io.github.rosemoe.sora.widget.EditorSearcher.SearchOptions.TYPE_NORMAL;
        if (searchMenu.getMenu().findItem(R.id.search_option_regex).isChecked())
            type = io.github.rosemoe.sora.widget.EditorSearcher.SearchOptions.TYPE_REGULAR_EXPRESSION;
        if (searchMenu.getMenu().findItem(R.id.search_option_whole_word).isChecked())
            type = io.github.rosemoe.sora.widget.EditorSearcher.SearchOptions.TYPE_WHOLE_WORD;
        searchOptions = new io.github.rosemoe.sora.widget.EditorSearcher.SearchOptions(
                type, ci, io.github.rosemoe.sora.util.regex.RegexBackrefGrammar.DEFAULT);
    }

    private void commitSearch() {
        CharSequence q = ((android.widget.EditText) findViewById(R.id.search_editor)).getText();
        if (q.length() > 0) {
            try {
                codeEdit.getSearcher().search(q.toString(), searchOptions);
            } catch (java.util.regex.PatternSyntaxException ignored) {}
        } else {
            codeEdit.getSearcher().stopSearch();
        }
    }

    private void updateSearchInfo() {
        io.github.rosemoe.sora.widget.EditorSearcher s = codeEdit.getSearcher();
        if (!s.hasQuery()) { setToolbarTitle(""); return; }
        int idx = s.getCurrentMatchedPositionIndex(), count = s.getMatchedPositionCount();
        String m = count == 0 ? "no match" : count == 1 ? "1 match" : count + " matches";
        setToolbarTitle(idx == -1 ? "(" + m + ")" : "(" + (idx + 1) + " of " + m + ")");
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
        symbolBar.bindEditor(codeEdit);
        symbolBar.removeSymbols();
        symbolBar.addSymbols(SYMBOLS, SYMBOL_INSERT_TEXT);
        symbolBar.setTextColor(fg);
        symbolBar.forEachButton(b -> b.setTypeface(codeEdit.getTypefaceText()));
    }

    private static final String[] SYMBOLS = {"->", "{", "}", "(", ")", ",", ".", ";", "\"", "?",
            "+", "-", "*", "/", "<", ">", "[", "]", ":"};
    private static final String[] SYMBOL_INSERT_TEXT = {"\t", "{}", "}", "(", ")", ",", ".", ";", "\"", "?",
            "+", "-", "*", "/", "<", ">", "[", "]", ":"};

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
        if (item.getItemId() == R.id.action_search) {
            codeEdit.getSearcher().stopSearch();
            codeEdit.beginSearchMode();
            return true;
    }
        if (item.getItemId() == R.id.action_search_panel) {
            android.view.View panel = findViewById(R.id.search_panel);
            boolean show = panel.getVisibility() != android.view.View.VISIBLE;
            ((android.widget.EditText) findViewById(R.id.search_editor)).setText("");
            ((android.widget.EditText) findViewById(R.id.replace_editor)).setText("");
            codeEdit.getSearcher().stopSearch();
            panel.setVisibility(show ? android.view.View.VISIBLE : android.view.View.GONE);
            item.setChecked(show);
            return true;
    }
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
        if (item.getItemId() == R.id.action_undo) {
            if (codeEdit.canUndo()) codeEdit.undo();
            return true;
        }
        if (item.getItemId() == R.id.action_redo) {
            if (codeEdit.canRedo()) codeEdit.redo();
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

    @Override
    protected void onBindViews() {
        super.onBindViews();
        ActivityCodeEditorBinding binding = ActivityCodeEditorBinding.bind(((android.view.ViewGroup) findViewById(android.R.id.content)).getChildAt(0));
        codeEdit = binding.codeEdit;
        symbolBar = binding.symbolBar;
        symbolContainer = binding.symbolContainer;
        symbolDivider = binding.symbolDivider;
    }
}
