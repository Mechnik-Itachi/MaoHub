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

    public static String pendingText;

    public static Intent createIntent(@NonNull Context context, @StringRes int title,
                                      @Nullable String text, @Nullable EditDraft draftInfo) {
        Intent intent = new Intent(context, CodeEditorActivity.class);
        intent.putExtra("title", title);
        pendingText = text;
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

    String text;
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
    private androidx.appcompat.widget.PopupMenu searchMenu;
    private io.github.rosemoe.sora.widget.EditorSearcher.SearchOptions searchOptions =
        new io.github.rosemoe.sora.widget.EditorSearcher.SearchOptions(false, false);
    private final Runnable editMarkerTask = this::updateEditMarker;
    private static final java.util.regex.Pattern HEX_COLOR =
            java.util.regex.Pattern.compile("#(?:[0-9a-fA-F]{8}|[0-9a-fA-F]{6})\\b");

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
        text = pendingText;
        if (text == null) { finish(); return; }
        initialText = text == null ? "" : text;
        codeEdit.setText(initialText);
        codeEdit.setTextSize(PrefUtils.getCodeFontSize());
        codeEdit.setWordwrap(PrefUtils.isCodeWrap());
        codeEdit.setLineNumberEnabled(PrefUtils.isCodeLineNumbers());
        codeEdit.setPinLineNumber(PrefUtils.isCodeLineNumbersPin());
        CodeHighlighter.apply(codeEdit, draftPath, AppUtils.isNightMode());
        applyEditorTheme();
        codeEdit.registerHighlightTextProvider(container -> {
            if (!PrefUtils.isCodeColorPreview()) return;
            for (int line = 0; line < codeEdit.getText().getLineCount(); line++) {
                java.util.regex.Matcher m = HEX_COLOR.matcher(codeEdit.getText().getLine(line));
                while (m.find()) {
                    int c = android.graphics.Color.parseColor(m.group());
                    container.add(new io.github.rosemoe.sora.lang.styling.HighlightTextContainer.HighlightText(
                            line, m.start(), line, m.end(),
                                new io.github.rosemoe.sora.lang.styling.color.ConstColor(c | 0xFF000000),
                                new io.github.rosemoe.sora.lang.styling.color.ConstColor(0)));
                }
            }
        });
        String path = draftPath == null ? "" : draftPath;
        ((android.widget.TextView) findViewById(R.id.file_name)).setText(path.substring(path.lastIndexOf('/') + 1));
        android.widget.TextView branchName = findViewById(R.id.branch_name);
        if (draftBranch == null || draftBranch.isEmpty()) {
            findViewById(R.id.branch_chip).setVisibility(android.view.View.GONE);
        } else {
            branchName.setText(draftBranch);
        }
        findViewById(R.id.edit_marker).setOnClickListener(v -> showChanges());
        codeEdit.getSearcher().setReplaceOptions(
        new io.github.rosemoe.sora.widget.EditorSearcher.ReplaceOptions(true));
        android.widget.EditText searchEditor = findViewById(R.id.search_editor);
        android.widget.EditText replaceEditor = findViewById(R.id.replace_editor);
        searchEditor.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(android.text.Editable s) { commitSearch(); }
        });
        android.util.TypedValue tv = new android.util.TypedValue();
        getTheme().resolveAttribute(R.attr.popup_theme, tv, true);
        searchMenu = new androidx.appcompat.widget.PopupMenu(
            new android.view.ContextThemeWrapper(this, tv.resourceId),
            findViewById(R.id.search_options));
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
        findViewById(R.id.btn_goto_prev).setOnClickListener(v -> {
            if (codeEdit.getSearcher().hasQuery()) codeEdit.getSearcher().gotoPrevious();
        });
        findViewById(R.id.btn_goto_next).setOnClickListener(v -> {
            if (codeEdit.getSearcher().hasQuery()) codeEdit.getSearcher().gotoNext();
        });
        findViewById(R.id.btn_replace_toggle).setOnClickListener(v -> {
            android.view.View row = findViewById(R.id.replace_row);
            boolean show = row.getVisibility() != android.view.View.VISIBLE;
            row.setVisibility(show ? android.view.View.VISIBLE : android.view.View.GONE);
            v.setRotation(show ? 0 : -90);
            (show ? replaceEditor : searchEditor).requestFocus();
        });
        findViewById(R.id.btn_replace).setOnClickListener(v -> {
            if (codeEdit.getSearcher().hasQuery())
                codeEdit.getSearcher().replaceCurrentMatch(replaceEditor.getText().toString());
        });
        findViewById(R.id.btn_replace_all).setOnClickListener(v -> {
            if (codeEdit.getSearcher().hasQuery())
                codeEdit.getSearcher().replaceAll(replaceEditor.getText().toString());
        });
        codeEdit.subscribeEvent(io.github.rosemoe.sora.event.PublishSearchResultEvent.class,
                (e, u) -> codeEdit.post(this::updatePositionText));
        codeEdit.subscribeEvent(io.github.rosemoe.sora.event.SelectionChangeEvent.class,
                (e, u) -> codeEdit.post(this::updatePositionText));
        updatePositionText();
        computeSearchOptions();
        codeEdit.subscribeEvent(ContentChangeEvent.class, (e, u) -> codeEdit.post(() -> {
            updateUndoRedo();
            updatePositionText();
            codeEdit.invalidateHighlightTexts();
            codeEdit.removeCallbacks(editMarkerTask);
            codeEdit.postDelayed(editMarkerTask, 250);
        }));
    }

    private void updateUndoRedo() {
        setItemEnabled(undoItem, codeEdit.canUndo());
        setItemEnabled(redoItem, codeEdit.canRedo());
    }

    private void updateEditMarker() {
        boolean changed = !initialText.contentEquals(codeEdit.getText());
        findViewById(R.id.edit_marker).setVisibility(changed ? android.view.View.VISIBLE : android.view.View.GONE);
    }
    
    private void showChanges() {
        String patch = LineDiff.unified(initialText, codeEdit.getText().toString());
        if (patch.isEmpty()) {
            showInfoToast(getString(R.string.no_changes));
        } else {
            CommitFile file = new CommitFile();
            file.setFileName(draftPath != null ? draftPath : getString(R.string.changes));
            file.setPatch(patch);
            ViewerActivity.showForDiff(getActivity(), file);
        }
    }

    private void updatePositionText() {
        io.github.rosemoe.sora.text.Cursor cursor = codeEdit.getCursor();
        ((android.widget.TextView) findViewById(R.id.position_display))
                .setText((cursor.getLeftLine() + 1) + ":" + cursor.getLeftColumn());
        io.github.rosemoe.sora.widget.EditorSearcher s = codeEdit.getSearcher();
        String found = "";
        if (s.hasQuery()) {
            int idx = s.getCurrentMatchedPositionIndex(), count = s.getMatchedPositionCount();
            found = idx == -1 ? String.valueOf(count) : (idx + 1) + "/" + count;
        }
        ((android.widget.TextView) findViewById(R.id.search_count)).setText(found);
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
            updatePositionText();
        }
    }

    private void setItemEnabled(MenuItem item, boolean enabled) {
        if (item == null) return;
        item.setEnabled(enabled);
        if (item.getIcon() != null) item.getIcon().mutate().setAlpha(enabled ? 255 : 90);
    }

    private void applyEditorTheme() {
        EditorColorScheme scheme = codeEdit.getColorScheme();
        int bg = scheme.getColor(EditorColorScheme.WHOLE_BACKGROUND);
        int fg = scheme.getColor(EditorColorScheme.TEXT_NORMAL);
        symbolContainer.setBackgroundColor(bg);
        symbolDivider.setBackgroundColor(scheme.getColor(EditorColorScheme.LINE_DIVIDER));
        symbolBar.bindEditor(codeEdit);
        symbolBar.removeSymbols();
        java.util.ArrayList<com.maohub.mvp.model.SymbolKey> keys = com.maohub.mvp.model.SymbolKey.load();
        String[] names = new String[keys.size()];
        for (int i = 0; i < names.length; i++) names[i] = keys.get(i).name;
        symbolBar.addSymbols(names, names);
        for (int i = 0; i < names.length; i++) {
            com.maohub.mvp.model.SymbolKey key = keys.get(i);
            android.view.View button = symbolBar.getChildAt(i);
            button.setOnClickListener(v -> com.maohub.mvp.model.SymbolKey.run(codeEdit, key.action, key.text));
            if (key.longAction != null) button.setOnLongClickListener(v -> {
                com.maohub.mvp.model.SymbolKey.run(codeEdit, key.longAction, key.longText);
                return true;
            });
        }
        symbolBar.setTextColor(fg);
        symbolBar.forEachButton(b -> b.setTypeface(codeEdit.getTypefaceText()));
            findViewById(R.id.search_panel).setBackgroundColor(bg);
        for (int id : new int[]{R.id.search_editor, R.id.replace_editor}) {
            android.widget.EditText et = findViewById(id);
            et.setTextColor(fg);
            et.setHintTextColor(scheme.getColor(EditorColorScheme.LINE_NUMBER));
        }
        for (int id : new int[]{R.id.btn_replace_toggle, R.id.btn_goto_prev, R.id.btn_goto_next,
                R.id.search_options, R.id.btn_replace, R.id.btn_replace_all}) {
            ((android.widget.ImageView) findViewById(id)).setColorFilter(fg);
        }
        ((android.widget.TextView) findViewById(R.id.search_count))
                .setTextColor(scheme.getColor(EditorColorScheme.LINE_NUMBER));
        android.util.TypedValue tv = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.colorPrimary, tv, true);
        findViewById(R.id.file_info_bar).setBackgroundColor(tv.data);
        getTheme().resolveAttribute(R.attr.title_color, tv, true);
        for (int id : new int[]{R.id.position_display, R.id.file_name, R.id.branch_name}) {
            ((android.widget.TextView) findViewById(id)).setTextColor(tv.data);
        }
    }

    private void ensureTextmateTheme() {
        if (!(codeEdit.getColorScheme() instanceof io.github.rosemoe.sora.langs.textmate.TextMateColorScheme)) {
            codeEdit.setColorScheme(io.github.rosemoe.sora.langs.textmate.TextMateColorScheme.create(
                    io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry.getInstance()));
        }
    }

    private void chooseTheme() {
        String[] themes = {"Default", "GitHub", "Eclipse", "Darcula", "VS2019", "NotepadXX",
                "QuietLight for TM(VSCode)", "Darcula for TM", "Ayu Dark for VSCode",
                "Solarized(Dark) for TM(VSCode)"};
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Color scheme")
                .setSingleChoiceItems(themes, -1, (dialog, which) -> {
                    try {
                        switch (which) {
                            case 0: codeEdit.setColorScheme(new EditorColorScheme()); break;
                            case 1: codeEdit.setColorScheme(new io.github.rosemoe.sora.widget.schemes.SchemeGitHub()); break;
                            case 2: codeEdit.setColorScheme(new io.github.rosemoe.sora.widget.schemes.SchemeEclipse()); break;
                            case 3: codeEdit.setColorScheme(new io.github.rosemoe.sora.widget.schemes.SchemeDarcula()); break;
                            case 4: codeEdit.setColorScheme(new io.github.rosemoe.sora.widget.schemes.SchemeVS2019()); break;
                            case 5: codeEdit.setColorScheme(new io.github.rosemoe.sora.widget.schemes.SchemeNotepadXX()); break;
                            default:
                                String[] tm = {"quietlight", "darcula", "ayu-dark", "solarized_dark"};
                                ensureTextmateTheme();
                                io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry.getInstance()
                                        .setTheme(tm[which - 6]);
                        }
                        codeEdit.setColorScheme(codeEdit.getColorScheme());
                        applyEditorTheme();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    dialog.dismiss();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void chooseTypeface() {
        String[] fonts = {"JetBrains Mono", "Ubuntu", "Roboto"};
        String[] paths = {"JetBrainsMono-Regular.ttf", "Ubuntu-Regular.ttf", "Roboto-Regular.ttf"};
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setSingleChoiceItems(fonts, -1, (dialog, which) -> {
                    try {
                        codeEdit.setTypefaceText(android.graphics.Typeface.createFromAsset(getAssets(), paths[which]));
                        symbolBar.forEachButton(b -> b.setTypeface(codeEdit.getTypefaceText()));
                    } catch (RuntimeException e) {
                        showInfoToast("Font not found: " + paths[which]);
                    }
                    dialog.dismiss();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void chooseLanguage() {
        String[] names = {"TextMate Java", "TextMate Kotlin", "TextMate Python", "TextMate Html",
                "TextMate JavaScript", "TextMate MarkDown", "Text"};
        String[] scopes = {"source.java", "source.kotlin", "source.python", "text.html.basic",
                "source.js", "text.html.markdown", null};
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Switch Language")
                .setSingleChoiceItems(names, -1, (dialog, which) -> {
                    try {
                        if (scopes[which] == null) {
                            codeEdit.setEditorLanguage(new io.github.rosemoe.sora.lang.EmptyLanguage());
                        } else {
                            ensureTextmateTheme();
                            io.github.rosemoe.sora.lang.Language cur = codeEdit.getEditorLanguage();
                            if (cur instanceof io.github.rosemoe.sora.langs.textmate.TextMateLanguage) {
                                ((io.github.rosemoe.sora.langs.textmate.TextMateLanguage) cur).updateLanguage(scopes[which]);
                                codeEdit.setEditorLanguage(cur);
                            } else {
                                codeEdit.setEditorLanguage(
                                        io.github.rosemoe.sora.langs.textmate.TextMateLanguage.create(scopes[which], true));
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    codeEdit.invalidateHighlightTexts();
                    dialog.dismiss();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_code_editor, menu);
        undoItem = menu.findItem(R.id.action_undo);
        redoItem = menu.findItem(R.id.action_redo);
        menu.findItem(R.id.ce_wordwrap).setChecked(codeEdit.isWordwrap());
        menu.findItem(R.id.ce_color_preview).setChecked(PrefUtils.isCodeColorPreview());
        menu.findItem(R.id.ce_line_number).setChecked(codeEdit.isLineNumberEnabled());
        menu.findItem(R.id.ce_pin_line_number).setChecked(codeEdit.isLineNumberPinned());
        menu.findItem(R.id.ce_magnifier).setChecked(
                codeEdit.getComponent(io.github.rosemoe.sora.widget.component.Magnifier.class).isEnabled());
        menu.findItem(R.id.ce_icu).setChecked(codeEdit.getProps().useICULibToSelectWords);
        menu.findItem(R.id.ce_completion_anim).setChecked(true);
        menu.findItem(R.id.ce_soft_kbd).setChecked(codeEdit.isSoftKeyboardEnabled());
        menu.findItem(R.id.ce_hide_kbd_hard).setChecked(codeEdit.isDisableSoftKbdIfHardKbdAvailable());
        updateUndoRedo();
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_search_panel) {
            toggleSearchPanel();
            return true;
        }
        
        int id = item.getItemId();
        if (id == R.id.ce_goto_end) {
            int last = codeEdit.getText().getLineCount() - 1;
            codeEdit.setSelection(last, codeEdit.getText().getColumnCount(last));
            return true;
        }
        if (id == R.id.ce_move_up) { codeEdit.moveSelection(io.github.rosemoe.sora.widget.SelectionMovement.UP); return true; }
        if (id == R.id.ce_move_down) { codeEdit.moveSelection(io.github.rosemoe.sora.widget.SelectionMovement.DOWN); return true; }
        if (id == R.id.ce_move_left) { codeEdit.moveSelection(io.github.rosemoe.sora.widget.SelectionMovement.LEFT); return true; }
        if (id == R.id.ce_move_right) { codeEdit.moveSelection(io.github.rosemoe.sora.widget.SelectionMovement.RIGHT); return true; }
        if (id == R.id.ce_home) { codeEdit.moveSelection(io.github.rosemoe.sora.widget.SelectionMovement.LINE_START); return true; }
        if (id == R.id.ce_end) { codeEdit.moveSelection(io.github.rosemoe.sora.widget.SelectionMovement.LINE_END); return true; }
        if (id == R.id.ce_wordwrap) {
            item.setChecked(!item.isChecked());
            codeEdit.setWordwrap(item.isChecked());
            return true;
        }
        if (id == R.id.ce_color_preview) {
            item.setChecked(!item.isChecked());
            PrefUtils.set(PrefUtils.CODE_COLOR_PREVIEW, item.isChecked());
            codeEdit.invalidateHighlightTexts();
            return true;
        }
        if (id == R.id.ce_line_number) {
            codeEdit.setLineNumberEnabled(!codeEdit.isLineNumberEnabled());
            item.setChecked(codeEdit.isLineNumberEnabled());
            return true;
        }
        if (id == R.id.ce_pin_line_number) {
            codeEdit.setPinLineNumber(!codeEdit.isLineNumberPinned());
            item.setChecked(codeEdit.isLineNumberPinned());
            return true;
        }
        if (id == R.id.ce_magnifier) {
            item.setChecked(!item.isChecked());
            codeEdit.getComponent(io.github.rosemoe.sora.widget.component.Magnifier.class).setEnabled(item.isChecked());
            return true;
        }
        if (id == R.id.ce_icu) {
            item.setChecked(!item.isChecked());
            codeEdit.getProps().useICULibToSelectWords = item.isChecked();
            return true;
        }
        if (id == R.id.ce_completion_anim) {
            item.setChecked(!item.isChecked());
            codeEdit.getComponent(io.github.rosemoe.sora.widget.component.EditorAutoCompletion.class)
                    .setEnabledAnimation(item.isChecked());
            return true;
        }
        if (id == R.id.ce_soft_kbd) {
            codeEdit.setSoftKeyboardEnabled(!codeEdit.isSoftKeyboardEnabled());
            item.setChecked(codeEdit.isSoftKeyboardEnabled());
            return true;
        }
        if (id == R.id.ce_hide_kbd_hard) {
            codeEdit.setDisableSoftKbdIfHardKbdAvailable(!codeEdit.isDisableSoftKbdIfHardKbdAvailable());
            item.setChecked(codeEdit.isDisableSoftKbdIfHardKbdAvailable());
            return true;
        }
        if (id == R.id.ce_switch_language) { chooseLanguage(); return true; }
        if (id == R.id.ce_switch_colors) { chooseTheme(); return true; }
        if (id == R.id.ce_switch_typeface) { chooseTypeface(); return true; }
        if (id == R.id.ce_symbol_panel) {
            startActivity(new Intent(this, SymbolKeysActivity.class));
            return true;
        }
        if (item.getItemId() == R.id.action_commit) {
            Intent data = new Intent();
            pendingText = codeEdit.getText().toString();
            setResult(RESULT_OK, data);
            finish();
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

    private void toggleSearchPanel() {
        android.view.View panel = findViewById(R.id.search_panel);
        boolean show = panel.getVisibility() != android.view.View.VISIBLE;
        android.widget.EditText se = findViewById(R.id.search_editor);
        se.setText("");
        android.widget.EditText re = findViewById(R.id.replace_editor);
        re.setText("");
        findViewById(R.id.replace_row).setVisibility(android.view.View.GONE);
        findViewById(R.id.btn_replace_toggle).setRotation(-90);
        codeEdit.getSearcher().stopSearch();
        panel.setVisibility(show ? android.view.View.VISIBLE : android.view.View.GONE);
        if (show) {
            se.requestFocus();
            se.post(() -> ((android.view.inputmethod.InputMethodManager)
                    getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(se, 0));
        }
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
        if (findViewById(R.id.search_panel).getVisibility() == android.view.View.VISIBLE) {
            toggleSearchPanel();
            return;
        }
        if (saveDraftIfChanged()) {
            showSuccessToast(getString(R.string.draft_saved));
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (codeEdit != null) codeEdit.release();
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
    
    @Override
    protected void onResume() {
        super.onResume();
        if (codeEdit != null) applyEditorTheme();
    }
}