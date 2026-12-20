package com.maohub.util;

import android.content.Context;
import android.graphics.Typeface;

import io.github.rosemoe.sora.langs.textmate.TextMateColorScheme;
import io.github.rosemoe.sora.langs.textmate.TextMateLanguage;
import io.github.rosemoe.sora.langs.textmate.registry.FileProviderRegistry;
import io.github.rosemoe.sora.langs.textmate.registry.GrammarRegistry;
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry;
import io.github.rosemoe.sora.langs.textmate.registry.model.ThemeModel;
import io.github.rosemoe.sora.langs.textmate.registry.provider.AssetsFileResolver;
import io.github.rosemoe.sora.widget.CodeEditor;
import io.github.rosemoe.sora.widget.component.EditorAutoCompletion;
import io.github.rosemoe.sora.widget.ext.EditorSpanInteractionHandler;
import org.eclipse.tm4e.core.registry.IThemeSource;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class CodeHighlighter {

    private static final String THEME_DARK = "darcula";
    private static final String THEME_LIGHT = "quietlight";
    private static final Map<String, String> SCOPES = new HashMap<>();
    private static boolean inited = false;
    private static Typeface font;
    private static final java.util.Set<CodeEditor> HANDLED =
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    static {
        put("source.java", "java");
        put("source.kotlin", "kt", "kts");
        put("source.python", "py");
        put("text.xml", "xml", "svg", "xsd", "xsl", "plist");
        put("text.html.basic", "html", "htm", "xhtml");
        put("source.js", "js", "mjs", "cjs", "jsx");
        put("text.html.markdown", "md", "markdown");
        put("source.lua", "lua");
        put("source.yaml", "yml", "yaml");
        put("source.json", "json");
        put("source.shell", "sh", "bash", "zsh");
        put("source.groovy", "gradle", "groovy");
        put("source.css", "css");
        put("source.c", "c", "h");
        put("source.cpp", "cpp", "cc", "cxx", "hpp", "hh", "hxx");
        put("source.go", "go");
        put("source.rust", "rs");
        put("source.ts", "ts");
        put("source.tsx", "tsx");
    }

    private static void put(String scope, String... extensions) {
        for (String ext : extensions) SCOPES.put(ext, scope);
    }

    private CodeHighlighter() {}

    private static void applyStyle(CodeEditor editor) {
        if (font == null) {
            try {
                font = Typeface.createFromAsset(editor.getContext().getAssets(), "JetBrainsMono-Regular.ttf");
            } catch (RuntimeException e) {
                font = Typeface.MONOSPACE;
            }
        }
        editor.setTypefaceText(font);
        editor.getProps().stickyScroll = true;
        editor.setLineSpacing(2f, 1.1f);
        editor.setNonPrintablePaintingFlags(CodeEditor.FLAG_DRAW_WHITESPACE_LEADING
                | CodeEditor.FLAG_DRAW_LINE_SEPARATOR
                | CodeEditor.FLAG_DRAW_WHITESPACE_IN_SELECTION
                | CodeEditor.FLAG_DRAW_SOFT_WRAP);
        editor.getComponent(EditorAutoCompletion.class).setEnabledAnimation(true);
        if (HANDLED.add(editor)) new EditorSpanInteractionHandler(editor);
    }

    private static synchronized void init(Context context) {
        if (inited) return;
        try {
            FileProviderRegistry.getInstance().addFileProvider(
                    new AssetsFileResolver(context.getApplicationContext().getAssets()));
            ThemeRegistry themes = ThemeRegistry.getInstance();
            for (String name : new String[]{THEME_DARK, THEME_LIGHT}) {
                String path = "textmate/" + name + ".json";
                ThemeModel model = new ThemeModel(IThemeSource.fromInputStream(
                        FileProviderRegistry.getInstance().tryGetInputStream(path), path, null), name);
                model.setDark(THEME_DARK.equals(name));
                themes.loadTheme(model);
            }
            GrammarRegistry.getInstance().loadGrammars("textmate/languages.json");
            inited = true;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static String scopeFor(String fileName) {
        if (fileName == null) return null;
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) return null;
        return SCOPES.get(fileName.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    /** Ставит тему и язык по имени файла. Без грамматики остаётся обычный текст в цветах темы. */
    public static void apply(CodeEditor editor, String fileName, boolean night) {
        applyStyle(editor);
        init(editor.getContext());
        if (!inited) return;
        try {
            ThemeRegistry.getInstance().setTheme(night ? THEME_DARK : THEME_LIGHT);
            editor.setColorScheme(TextMateColorScheme.create(ThemeRegistry.getInstance()));
            String scope = scopeFor(fileName);
            editor.setEditorLanguage(scope == null ? null : TextMateLanguage.create(scope, true));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
