package com.maohub.mvp.model;

import com.maohub.util.JSONUtils;
import com.maohub.util.PrefUtils;
import com.google.gson.Gson;

import java.util.ArrayList;

import io.github.rosemoe.sora.text.CharPosition;
import io.github.rosemoe.sora.widget.CodeEditor;

public class SymbolKey {

    private static final String PREF_KEY = "symbolKeys";

    public String name;
    public String action;
    public String text;
    public String longAction;
    public String longText;

    public SymbolKey(String name, String action, String text) {
        this.name = name;
        this.action = action;
        this.text = text;
    }

    public static ArrayList<SymbolKey> load() {
        String json = PrefUtils.getDefaultSp().getString(PREF_KEY, null);
        return json == null ? defaults() : JSONUtils.jsonToArrayList(json, SymbolKey.class);
    }

    public static void save(ArrayList<SymbolKey> keys) {
        PrefUtils.set(PREF_KEY, new Gson().toJson(keys));
    }

    private static ArrayList<SymbolKey> defaults() {
        ArrayList<SymbolKey> keys = new ArrayList<>();
        keys.add(new SymbolKey("→", "indent", null));
        keys.add(new SymbolKey("←", "unindent", null));
        keys.add(new SymbolKey("{", "insert", "{$S$E}"));
        for (String s : new String[]{"}", "(", ")", ",", ".", ";", "\"", "?",
                "+", "-", "*", "/", "<", ">", "[", "]", ":"}) {
            keys.add(new SymbolKey(s, "insert", s));
        }
        return keys;
    }

    public static void run(CodeEditor editor, String action, String text) {
        if (action == null) return;
        switch (action) {
            case "copy": editor.copyText(); return;
            case "selectAll": editor.selectAll(); return;
            case "selectWord": editor.selectCurrentWord(); return;
        }
        if (!editor.isEditable()) return;
        switch (action) {
            case "insert": insert(editor, text); break;
            case "indent":
                if (editor.getSnippetController().isInSnippet()) {
                    editor.getSnippetController().shiftToNextTabStop();
                } else {
                    editor.indentOrCommitTab();
                }
                break;
            case "unindent": editor.unindentSelection(); break;
            case "undo": editor.undo(); break;
            case "redo": editor.redo(); break;
            case "cut": editor.cutText(); break;
            case "paste": editor.pasteText(); break;
            case "duplicateLine": editor.duplicateLine(); break;
        }
    }

    /** $$ = $, $S и $E = начало и конец выделения, $T = выделенный текст */
    private static void insert(CodeEditor editor, String template) {
        if (template == null) return;
        int left = editor.getCursor().getLeft();
        int right = editor.getCursor().getRight();
        String selected = editor.getText().subSequence(left, right).toString();
        StringBuilder out = new StringBuilder();
        int start = -1, end = -1;
        for (int i = 0; i < template.length(); i++) {
            char c = template.charAt(i);
            if (c == '$' && i + 1 < template.length()) {
                char n = template.charAt(i + 1);
                if (n == '$') { out.append('$'); i++; continue; }
                if (n == 'S') { start = out.length(); i++; continue; }
                if (n == 'E') { end = out.length(); i++; continue; }
                if (n == 'T') { out.append(selected); i++; continue; }
            }
            out.append(c);
        }
        editor.insertText(out.toString(), out.length());
        if (start < 0 && end < 0) return;
        if (start < 0) start = end;
        if (end < start) end = start;
        CharPosition from = editor.getText().getIndexer().getCharPosition(left + start);
        CharPosition to = editor.getText().getIndexer().getCharPosition(left + end);
        editor.setSelectionRegion(from.line, from.column, to.line, to.column);
    }
}
